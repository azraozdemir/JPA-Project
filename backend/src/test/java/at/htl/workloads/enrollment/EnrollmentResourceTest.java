package at.htl.workloads.enrollment;

import at.htl.model.course.Course;
import at.htl.model.course.CourseSession;
import at.htl.model.course.Room;
import at.htl.model.member.Member;
import at.htl.model.member.Trainer;
import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import io.restassured.response.ValidatableResponse;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.notNullValue;

@QuarkusTest
class EnrollmentResourceTest {

    @Inject
    EntityManager em;

    private static final LocalDateTime SESSION_START = LocalDate.now().plusDays(7).atTime(10, 0);
    private static final LocalDate CONTRACT_START = LocalDate.now().withDayOfMonth(1);

    private long createSession(int maxParticipants) {
        return QuarkusTransaction.requiringNew().call(() -> {
            String id = UUID.randomUUID().toString();
            Course course = new Course("Pilates-" + id, "Test", 60);
            Trainer trainer = new Trainer("Erik", "Enroll", "trainer-" + id + "@test.at",
                    LocalDate.of(1990, 1, 1), "Pilates");
            Room room = new Room("Enroll-Raum-" + id, 20);
            em.persist(course);
            em.persist(trainer);
            em.persist(room);
            CourseSession session = new CourseSession(course, trainer, room,
                    SESSION_START, SESSION_START.plusHours(1), maxParticipants);
            em.persist(session);
            return session.getId();
        });
    }

    private static int createMember() {
        return given()
                .contentType(ContentType.JSON)
                .body(Map.of("firstName", "Berta", "lastName", "Buchung",
                        "email", UUID.randomUUID() + "@test.at", "birthDate", "2000-01-01"))
                .when().post("/api/members")
                .then()
                .statusCode(201)
                .extract().path("id");
    }

    private static int createContract(int memberId) {
        int planId = given()
                .contentType(ContentType.JSON)
                .body(Map.of("name", "Tarif-" + UUID.randomUUID(), "monthlyPrice", "30.00"))
                .when().post("/api/plans")
                .then()
                .statusCode(201)
                .extract().path("id");
        return given()
                .contentType(ContentType.JSON)
                .body(Map.of("memberId", memberId, "planId", planId, "startDate", CONTRACT_START.toString()))
                .when().post("/api/contracts")
                .then()
                .statusCode(201)
                .extract().path("id");
    }

    private static int memberWithContract() {
        int memberId = createMember();
        createContract(memberId);
        return memberId;
    }

    private static ValidatableResponse book(long sessionId, long memberId) {
        return given()
                .contentType(ContentType.JSON)
                .body(Map.of("memberId", memberId))
                .when().post("/api/sessions/{id}/enrollments", sessionId)
                .then();
    }

    @Test
    void book_isListedForMember_cancelRemovesIt() {
        long sessionId = createSession(5);
        int memberId = memberWithContract();

        book(sessionId, memberId)
                .statusCode(201)
                .header("Location", notNullValue())
                .body("sessionId", equalTo((int) sessionId))
                .body("memberId", equalTo(memberId))
                .body("enrolledAt", notNullValue());

        given()
                .when().get("/api/members/{id}/enrollments", memberId)
                .then()
                .statusCode(200)
                .body("sessionId", hasItem((int) sessionId));

        given()
                .when().delete("/api/sessions/{id}/enrollments/{memberId}", sessionId, memberId)
                .then()
                .statusCode(204);

        given()
                .when().get("/api/members/{id}/enrollments", memberId)
                .then()
                .statusCode(200)
                .body("sessionId", not(hasItem((int) sessionId)));
    }

    @Test
    void doubleBooking_returns409() {
        long sessionId = createSession(5);
        int memberId = memberWithContract();
        book(sessionId, memberId).statusCode(201);

        book(sessionId, memberId)
                .statusCode(409)
                .body("status", equalTo(409))
                .body("message", notNullValue());
    }

    @Test
    void fullSession_returns409() {
        long sessionId = createSession(1);
        book(sessionId, memberWithContract()).statusCode(201);

        book(sessionId, memberWithContract()).statusCode(409).body("status", equalTo(409));
    }

    @Test
    void inactiveMember_returns409() {
        long sessionId = createSession(5);
        int memberId = memberWithContract();
        QuarkusTransaction.requiringNew().run(() -> em.find(Member.class, (long) memberId).setActive(false));

        book(sessionId, memberId).statusCode(409).body("status", equalTo(409));
    }

    @Test
    void memberWithoutContract_returns409() {
        long sessionId = createSession(5);

        book(sessionId, createMember()).statusCode(409).body("status", equalTo(409));
    }

    @Test
    void cancelledContract_countsUntilEndDate() {
        long sessionId = createSession(5);

        int stillActive = createMember();
        int contractA = createContract(stillActive);
        cancelContract(contractA, SESSION_START.toLocalDate());
        book(sessionId, stillActive).statusCode(201);

        int alreadyEnded = createMember();
        int contractB = createContract(alreadyEnded);
        cancelContract(contractB, SESSION_START.toLocalDate().minusDays(1));
        book(sessionId, alreadyEnded).statusCode(409).body("status", equalTo(409));
    }

    private static void cancelContract(int contractId, LocalDate endDate) {
        given()
                .contentType(ContentType.JSON)
                .body(Map.of("endDate", endDate.toString()))
                .when().put("/api/contracts/{id}/cancel", contractId)
                .then()
                .statusCode(200);
    }

    @Test
    void unknownSessionOrMember_returns404() {
        book(Long.MAX_VALUE, memberWithContract()).statusCode(404).body("status", equalTo(404));
        book(createSession(5), Long.MAX_VALUE).statusCode(404).body("status", equalTo(404));

        given()
                .when().get("/api/members/{id}/enrollments", Long.MAX_VALUE)
                .then()
                .statusCode(404)
                .body("status", equalTo(404));
    }

    @Test
    void cancel_notExistingEnrollment_returns404() {
        long sessionId = createSession(5);
        int memberId = memberWithContract();

        given()
                .when().delete("/api/sessions/{id}/enrollments/{memberId}", sessionId, memberId)
                .then()
                .statusCode(404)
                .body("status", equalTo(404));
    }

    @Test
    void book_missingMemberId_returns400() {
        given()
                .contentType(ContentType.JSON)
                .body(Map.of())
                .when().post("/api/sessions/{id}/enrollments", createSession(5))
                .then()
                .statusCode(400)
                .body("status", equalTo(400));
    }
}
