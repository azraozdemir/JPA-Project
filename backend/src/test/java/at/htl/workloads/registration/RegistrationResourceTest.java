package at.htl.workloads.registration;

import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.nullValue;
import static org.junit.jupiter.api.Assertions.assertEquals;

@QuarkusTest
class RegistrationResourceTest {

    @Inject
    EntityManager em;

    private static int createPlan(String price) {
        return given()
                .contentType(ContentType.JSON)
                .body(Map.of("name", "Tarif-" + UUID.randomUUID(), "monthlyPrice", price))
                .when().post("/api/plans")
                .then()
                .statusCode(201)
                .extract().path("id");
    }

    private static Map<String, Object> request(String email, Object planId, String amount) {
        Map<String, Object> member = new HashMap<>();
        member.put("firstName", "Rita");
        member.put("lastName", "Register");
        member.put("email", email);
        member.put("birthDate", "2000-01-01");

        Map<String, Object> payment = new HashMap<>();
        payment.put("amount", amount);
        payment.put("method", "CARD");

        Map<String, Object> body = new HashMap<>();
        body.put("member", member);
        body.put("planId", planId);
        body.put("firstPayment", payment);
        return body;
    }

    private long countPersonsWithEmail(String email) {
        return QuarkusTransaction.requiringNew().call(() -> em.createQuery(
                        "SELECT COUNT(p) FROM Person p WHERE LOWER(p.email) = LOWER(:email)", Long.class)
                .setParameter("email", email)
                .getSingleResult());
    }

    @Test
    void register_createsMemberContractWithPlanPeriodAndFirstPayment() {
        int planId = createPlan("30.00");
        String email = "reg-" + UUID.randomUUID() + "@test.at";
        String thisMonth = YearMonth.now().toString();

        int memberId = given()
                .contentType(ContentType.JSON)
                .body(request(email, planId, "30.00"))
                .when().post("/api/registrations")
                .then()
                .statusCode(201)
                .header("Location", notNullValue())
                .body("member.email", equalTo(email))
                .body("member.active", equalTo(true))
                .body("contract.status", equalTo("ACTIVE"))
                .body("contract.startDate", equalTo(LocalDate.now().toString()))
                .body("contract.currentPlan.id", equalTo(planId))
                .body("contract.planPeriods", hasSize(1))
                .body("contract.planPeriods[0].planId", equalTo(planId))
                .body("contract.planPeriods[0].validFrom", equalTo(thisMonth))
                .body("contract.planPeriods[0].validTo", nullValue())
                .body("contract.payments", hasSize(1))
                .body("contract.payments[0].billingMonth", equalTo(thisMonth))
                .body("contract.payments[0].status", equalTo("BOOKED"))
                .body("contract.payments[0].planId", equalTo(planId))
                .extract().path("member.id");

        given()
                .when().get("/api/members/{id}", memberId)
                .then()
                .statusCode(200)
                .body("contracts", hasSize(1))
                .body("contracts[0].planId", equalTo(planId));
    }

    @Test
    void register_withStartDate_firstPaymentBelongsToStartMonth() {
        int planId = createPlan("40.00");
        LocalDate start = LocalDate.now().plusMonths(1).withDayOfMonth(15);
        Map<String, Object> body = request("reg-" + UUID.randomUUID() + "@test.at", planId, "40.00");
        body.put("startDate", start.toString());

        given()
                .contentType(ContentType.JSON)
                .body(body)
                .when().post("/api/registrations")
                .then()
                .statusCode(201)
                .body("contract.startDate", equalTo(start.toString()))
                .body("contract.payments[0].billingMonth", equalTo(YearMonth.from(start).toString()));
    }

    @Test
    void register_paymentTooHigh_returns409_andSavesNothing() {
        int planId = createPlan("30.00");
        String email = "reg-fail-" + UUID.randomUUID() + "@test.at";

        given()
                .contentType(ContentType.JSON)
                .body(request(email, planId, "999.00"))
                .when().post("/api/registrations")
                .then()
                .statusCode(409)
                .body("status", equalTo(409))
                .body("message", notNullValue());

        // Mitglied wurde vor der Zahlung angelegt, muss aber mit zurückgerollt worden sein
        assertEquals(0, countPersonsWithEmail(email));
    }

    @Test
    void register_unknownPlan_returns404_andSavesNothing() {
        String email = "reg-noplan-" + UUID.randomUUID() + "@test.at";

        given()
                .contentType(ContentType.JSON)
                .body(request(email, Long.MAX_VALUE, "30.00"))
                .when().post("/api/registrations")
                .then()
                .statusCode(404)
                .body("status", equalTo(404));

        assertEquals(0, countPersonsWithEmail(email));
    }

    @Test
    void register_emailAlreadyUsed_returns409() {
        int planId = createPlan("30.00");
        String email = "reg-dup-" + UUID.randomUUID() + "@test.at";
        given()
                .contentType(ContentType.JSON)
                .body(request(email, planId, "30.00"))
                .when().post("/api/registrations")
                .then()
                .statusCode(201);

        given()
                .contentType(ContentType.JSON)
                .body(request(email, planId, "30.00"))
                .when().post("/api/registrations")
                .then()
                .statusCode(409);

        assertEquals(1, countPersonsWithEmail(email));
    }

    @Test
    void register_invalidInput_returns400() {
        int planId = createPlan("30.00");
        String email = "reg-invalid-" + UUID.randomUUID() + "@test.at";

        given()
                .contentType(ContentType.JSON)
                .body(request(email, planId, "0"))
                .when().post("/api/registrations")
                .then()
                .statusCode(400)
                .body("status", equalTo(400));

        Map<String, Object> withoutMember = request(email, planId, "30.00");
        withoutMember.remove("member");
        given()
                .contentType(ContentType.JSON)
                .body(withoutMember)
                .when().post("/api/registrations")
                .then()
                .statusCode(400);

        assertEquals(0, countPersonsWithEmail(email));
    }
}
