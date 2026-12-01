package at.htl.workloads.contract;

import at.htl.model.member.Member;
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
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.nullValue;

@QuarkusTest
class ContractResourceTest {

    @Inject
    EntityManager em;

    private static final LocalDate START = LocalDate.now().withDayOfMonth(1).minusMonths(2);
    private static final YearMonth LAST_MONTH = YearMonth.now().minusMonths(1);

    private static int createPlan(String price) {
        return given()
                .contentType(ContentType.JSON)
                .body(Map.of("name", "Tarif-" + UUID.randomUUID(), "monthlyPrice", price))
                .when().post("/api/plans")
                .then()
                .statusCode(201)
                .extract().path("id");
    }

    private static int createMember() {
        return given()
                .contentType(ContentType.JSON)
                .body(Map.of("firstName", "Carl", "lastName", "Contract",
                        "email", UUID.randomUUID() + "@test.at", "birthDate", "2000-01-01"))
                .when().post("/api/members")
                .then()
                .statusCode(201)
                .extract().path("id");
    }

    private static int createContract(int planId) {
        return given()
                .contentType(ContentType.JSON)
                .body(Map.of("memberId", createMember(), "planId", planId, "startDate", START.toString()))
                .when().post("/api/contracts")
                .then()
                .statusCode(201)
                .extract().path("id");
    }

    private static Map<String, Object> payment(String amount, YearMonth billingMonth) {
        Map<String, Object> body = new HashMap<>();
        body.put("amount", amount);
        body.put("billingMonth", billingMonth.toString());
        body.put("method", "CASH");
        return body;
    }

    private static int createPayment(int contractId, String amount, YearMonth billingMonth) {
        return given()
                .contentType(ContentType.JSON)
                .body(payment(amount, billingMonth))
                .when().post("/api/contracts/{id}/payments", contractId)
                .then()
                .statusCode(201)
                .extract().path("id");
    }

    @Test
    void create_thenFindById_returnsContractWithPlanAndPeriods() {
        int planId = createPlan("30.00");
        int memberId = createMember();

        int id = given()
                .contentType(ContentType.JSON)
                .body(Map.of("memberId", memberId, "planId", planId, "startDate", START.toString()))
                .when().post("/api/contracts")
                .then()
                .statusCode(201)
                .header("Location", notNullValue())
                .extract().path("id");

        given()
                .when().get("/api/contracts/{id}", id)
                .then()
                .statusCode(200)
                .body("id", equalTo(id))
                .body("memberId", equalTo(memberId))
                .body("status", equalTo("ACTIVE"))
                .body("currentPlan.id", equalTo(planId))
                .body("nextPlan", nullValue())
                .body("planPeriods[0].planId", equalTo(planId))
                .body("planPeriods[0].validFrom", equalTo(YearMonth.from(START).toString()))
                .body("planPeriods[0].validTo", nullValue())
                .body("payments", empty());
    }

    @Test
    void create_unknownMemberOrPlan_returns404() {
        int planId = createPlan("30.00");

        given()
                .contentType(ContentType.JSON)
                .body(Map.of("memberId", Long.MAX_VALUE, "planId", planId, "startDate", START.toString()))
                .when().post("/api/contracts")
                .then()
                .statusCode(404)
                .body("status", equalTo(404));

        given()
                .contentType(ContentType.JSON)
                .body(Map.of("memberId", createMember(), "planId", Long.MAX_VALUE, "startDate", START.toString()))
                .when().post("/api/contracts")
                .then()
                .statusCode(404)
                .body("status", equalTo(404));
    }

    @Test
    void create_inactiveMember_returns409() {
        int memberId = createMember();
        QuarkusTransaction.requiringNew().run(() -> em.find(Member.class, (long) memberId).setActive(false));

        given()
                .contentType(ContentType.JSON)
                .body(Map.of("memberId", memberId, "planId", createPlan("30.00"), "startDate", START.toString()))
                .when().post("/api/contracts")
                .then()
                .statusCode(409)
                .body("status", equalTo(409));
    }

    @Test
    void create_missingFields_returns400() {
        given()
                .contentType(ContentType.JSON)
                .body(Map.of())
                .when().post("/api/contracts")
                .then()
                .statusCode(400)
                .body("status", equalTo(400));
    }

    @Test
    void findById_unknownId_returns404() {
        given()
                .when().get("/api/contracts/{id}", Long.MAX_VALUE)
                .then()
                .statusCode(404)
                .body("status", equalTo(404))
                .body("message", notNullValue());
    }

    @Test
    void createPayment_returns201_andIsListedInNextRequest() {
        int planId = createPlan("30.00");
        int contractId = createContract(planId);

        int paymentId = given()
                .contentType(ContentType.JSON)
                .body(payment("30.00", LAST_MONTH))
                .when().post("/api/contracts/{id}/payments", contractId)
                .then()
                .statusCode(201)
                .header("Location", notNullValue())
                .body("id", notNullValue())
                .body("billingMonth", equalTo(LAST_MONTH.toString()))
                .body("planId", equalTo(planId))
                .body("status", equalTo("BOOKED"))
                .extract().path("id");

        given()
                .when().get("/api/contracts/{id}/payments", contractId)
                .then()
                .statusCode(200)
                .body("id", hasItem(paymentId));
    }

    @Test
    void createPayment_partialPayments_upToOpenClaim_thenRejected() {
        int contractId = createContract(createPlan("30.00"));

        createPayment(contractId, "10.00", LAST_MONTH);
        createPayment(contractId, "20.00", LAST_MONTH);

        given()
                .contentType(ContentType.JSON)
                .body(payment("1.00", LAST_MONTH))
                .when().post("/api/contracts/{id}/payments", contractId)
                .then()
                .statusCode(409)
                .body("status", equalTo(409));
    }

    @Test
    void createPayment_invalidAmountOrMissingBillingMonth_returns400() {
        int contractId = createContract(createPlan("30.00"));

        given()
                .contentType(ContentType.JSON)
                .body(payment("0", LAST_MONTH))
                .when().post("/api/contracts/{id}/payments", contractId)
                .then()
                .statusCode(400)
                .body("status", equalTo(400));

        Map<String, Object> withoutMonth = payment("10.00", LAST_MONTH);
        withoutMonth.remove("billingMonth");
        given()
                .contentType(ContentType.JSON)
                .body(withoutMonth)
                .when().post("/api/contracts/{id}/payments", contractId)
                .then()
                .statusCode(400)
                .body("status", equalTo(400));
    }

    @Test
    void createPayment_billingMonthBeforeContractStart_returns409() {
        int contractId = createContract(createPlan("30.00"));

        given()
                .contentType(ContentType.JSON)
                .body(payment("30.00", YearMonth.from(START).minusMonths(1)))
                .when().post("/api/contracts/{id}/payments", contractId)
                .then()
                .statusCode(409)
                .body("status", equalTo(409));
    }

    @Test
    void cancelPayment_staysVisible_secondCancelIs409_andClaimIsOpenAgain() {
        int contractId = createContract(createPlan("30.00"));
        int paymentId = createPayment(contractId, "30.00", LAST_MONTH);

        given()
                .when().put("/api/contracts/{id}/payments/{paymentId}/cancel", contractId, paymentId)
                .then()
                .statusCode(200)
                .body("status", equalTo("CANCELLED"))
                .body("cancelledAt", notNullValue());

        given()
                .when().get("/api/contracts/{id}/payments", contractId)
                .then()
                .statusCode(200)
                .body("find { it.id == " + paymentId + " }.status", equalTo("CANCELLED"));

        given()
                .when().put("/api/contracts/{id}/payments/{paymentId}/cancel", contractId, paymentId)
                .then()
                .statusCode(409)
                .body("status", equalTo(409));

        // stornierte Zahlung zählt nicht mehr zur Begleichung
        createPayment(contractId, "30.00", LAST_MONTH);
    }

    @Test
    void unknownContractOrPayment_returns404() {
        given().when().get("/api/contracts/{id}/payments", Long.MAX_VALUE)
                .then().statusCode(404).body("status", equalTo(404));

        given()
                .contentType(ContentType.JSON)
                .body(payment("30.00", LAST_MONTH))
                .when().post("/api/contracts/{id}/payments", Long.MAX_VALUE)
                .then().statusCode(404).body("status", equalTo(404));

        int contractId = createContract(createPlan("30.00"));
        given().when().put("/api/contracts/{id}/payments/{paymentId}/cancel", contractId, Long.MAX_VALUE)
                .then().statusCode(404).body("status", equalTo(404));
    }
}
