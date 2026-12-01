package at.htl.workloads.member;

import at.htl.model.course.Course;
import at.htl.model.course.CourseSession;
import at.htl.model.course.Room;
import at.htl.model.enrollment.Enrollment;
import at.htl.model.member.Member;
import at.htl.model.member.Trainer;
import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.startsWith;

@QuarkusTest
class MemberResourceTest {

    @Inject
    EntityManager em;

    private static String uniqueEmail() {
        return "member-" + UUID.randomUUID() + "@test.at";
    }

    private static Map<String, Object> memberBody(String email) {
        Map<String, Object> body = new HashMap<>();
        body.put("firstName", "Max");
        body.put("lastName", "Muster");
        body.put("email", email);
        body.put("birthDate", "2000-01-01");
        return body;
    }

    private static int createMember(String email) {
        return given()
                .contentType(ContentType.JSON)
                .body(memberBody(email))
                .when().post("/api/members")
                .then()
                .statusCode(201)
                .header("Location", notNullValue())
                .extract().path("id");
    }

    private static int createPlan() {
        return given()
                .contentType(ContentType.JSON)
                .body(Map.of("name", "Tarif-" + UUID.randomUUID(), "monthlyPrice", "30.00"))
                .when().post("/api/plans")
                .then()
                .statusCode(201)
                .extract().path("id");
    }

    private static int createContract(int memberId, int planId, LocalDate start) {
        return given()
                .contentType(ContentType.JSON)
                .body(Map.of("memberId", memberId, "planId", planId, "startDate", start.toString()))
                .when().post("/api/contracts")
                .then()
                .statusCode(201)
                .extract().path("id");
    }

    @Test
    void create_thenFindById_returnsMemberWithNumberAndEmptyContracts() {
        String email = uniqueEmail();
        int id = createMember(email);

        given()
                .when().get("/api/members/{id}", id)
                .then()
                .statusCode(200)
                .body("id", equalTo(id))
                .body("email", equalTo(email))
                .body("active", equalTo(true))
                .body("memberNumber", startsWith("M-"))
                .body("joinDate", equalTo(LocalDate.now().toString()))
                .body("contracts", empty());
    }

    @Test
    void findAll_containsCreatedMember() {
        String email = uniqueEmail();
        createMember(email);

        given()
                .when().get("/api/members")
                .then()
                .statusCode(200)
                .body("email", hasItem(email));
    }

    @Test
    void findById_withContract_returnsContractOverview() {
        int memberId = createMember(uniqueEmail());
        int planId = createPlan();
        int contractId = createContract(memberId, planId, LocalDate.now().withDayOfMonth(1));

        given()
                .when().get("/api/members/{id}", memberId)
                .then()
                .statusCode(200)
                .body("contracts", hasSize(1))
                .body("contracts[0].id", equalTo(contractId))
                .body("contracts[0].status", equalTo("ACTIVE"))
                .body("contracts[0].planId", equalTo(planId));
    }

    @Test
    void update_changesMember() {
        int id = createMember(uniqueEmail());
        String newEmail = uniqueEmail();
        Map<String, Object> body = memberBody(newEmail);
        body.put("lastName", "Neu");

        given()
                .contentType(ContentType.JSON)
                .body(body)
                .when().put("/api/members/{id}", id)
                .then()
                .statusCode(200)
                .body("lastName", equalTo("Neu"))
                .body("email", equalTo(newEmail));

        given()
                .when().get("/api/members/{id}", id)
                .then()
                .statusCode(200)
                .body("lastName", equalTo("Neu"));
    }

    @Test
    void unknownId_returns404OnGetPutAndDelete() {
        given()
                .when().get("/api/members/{id}", Long.MAX_VALUE)
                .then()
                .statusCode(404)
                .contentType(ContentType.JSON)
                .body("status", equalTo(404))
                .body("message", notNullValue());

        given()
                .contentType(ContentType.JSON)
                .body(memberBody(uniqueEmail()))
                .when().put("/api/members/{id}", Long.MAX_VALUE)
                .then()
                .statusCode(404);

        given()
                .when().delete("/api/members/{id}", Long.MAX_VALUE)
                .then()
                .statusCode(404);
    }

    @Test
    void create_invalidInput_returns400() {
        Map<String, Object> body = memberBody("keine-email");
        body.put("firstName", "");

        given()
                .contentType(ContentType.JSON)
                .body(body)
                .when().post("/api/members")
                .then()
                .statusCode(400)
                .body("status", equalTo(400))
                .body("message", notNullValue());
    }

    @Test
    void create_birthDateInFuture_returns400() {
        Map<String, Object> body = memberBody(uniqueEmail());
        body.put("birthDate", LocalDate.now().plusDays(1).toString());

        given()
                .contentType(ContentType.JSON)
                .body(body)
                .when().post("/api/members")
                .then()
                .statusCode(400);
    }

    @Test
    void create_duplicateEmail_returns409_alsoWithOtherCase() {
        String email = uniqueEmail();
        createMember(email);

        given()
                .contentType(ContentType.JSON)
                .body(memberBody(email.toUpperCase()))
                .when().post("/api/members")
                .then()
                .statusCode(409)
                .body("status", equalTo(409))
                .body("message", notNullValue());
    }

    @Test
    void update_emailOfOtherMember_returns409() {
        String otherEmail = uniqueEmail();
        createMember(otherEmail);
        int id = createMember(uniqueEmail());

        given()
                .contentType(ContentType.JSON)
                .body(memberBody(otherEmail))
                .when().put("/api/members/{id}", id)
                .then()
                .statusCode(409);
    }

    @Test
    void delete_withoutHistory_deletesMemberPhysically() {
        int id = createMember(uniqueEmail());

        given().when().delete("/api/members/{id}", id).then().statusCode(204);

        given().when().get("/api/members/{id}", id).then().statusCode(404);
    }

    @Test
    void delete_withActiveContract_returns409() {
        int memberId = createMember(uniqueEmail());
        createContract(memberId, createPlan(), LocalDate.now().withDayOfMonth(1));

        given()
                .when().delete("/api/members/{id}", memberId)
                .then()
                .statusCode(409)
                .body("status", equalTo(409));
    }

    @Test
    void delete_withEndedContract_deactivatesMember_detailsAndPaymentsStayVisible() {
        String email = uniqueEmail();
        int memberId = createMember(email);
        LocalDate start = LocalDate.now().withDayOfMonth(1).minusMonths(3);
        int contractId = createContract(memberId, createPlan(), start);
        given()
                .contentType(ContentType.JSON)
                .body(Map.of("amount", "30.00", "billingMonth", start.toString().substring(0, 7), "method", "CASH"))
                .when().post("/api/contracts/{id}/payments", contractId)
                .then()
                .statusCode(201);
        LocalDate lastMonthEnd = LocalDate.now().withDayOfMonth(1).minusDays(1);
        given()
                .contentType(ContentType.JSON)
                .body(Map.of("endDate", lastMonthEnd.toString()))
                .when().put("/api/contracts/{id}/cancel", contractId)
                .then()
                .statusCode(200);

        given().when().delete("/api/members/{id}", memberId).then().statusCode(204);

        given()
                .when().get("/api/members")
                .then()
                .statusCode(200)
                .body("email", not(hasItem(email)));
        given()
                .when().get("/api/members/{id}", memberId)
                .then()
                .statusCode(200)
                .body("active", equalTo(false))
                .body("contracts", hasSize(1))
                .body("contracts[0].status", equalTo("CANCELLED"));
        given()
                .when().get("/api/contracts/{id}/payments", contractId)
                .then()
                .statusCode(200)
                .body("$", hasSize(1));
    }

    @Test
    void delete_withFutureEnrollment_returns409() {
        long memberId = QuarkusTransaction.requiringNew().call(() -> {
            String id = UUID.randomUUID().toString();
            Member member = new Member("Fritz", "Future", "future-" + id + "@test.at", null,
                    "M-" + id, LocalDate.now());
            Course course = new Course("Zumba-" + id, null, 60);
            Trainer trainer = new Trainer("Tina", "Trainer", "trainer-" + id + "@test.at", null, "Zumba");
            Room room = new Room("Raum-" + id, 20);
            LocalDateTime start = LocalDate.now().plusDays(3).atTime(18, 0);
            CourseSession session = new CourseSession(course, trainer, room, start, start.plusHours(1), 10);
            em.persist(member);
            em.persist(course);
            em.persist(trainer);
            em.persist(room);
            em.persist(session);
            em.persist(new Enrollment(member, session, LocalDateTime.now()));
            return member.getId();
        });

        given()
                .when().delete("/api/members/{id}", memberId)
                .then()
                .statusCode(409)
                .body("status", equalTo(409));
    }
}
