package at.htl.workloads.contract;

import at.htl.model.contract.MembershipPlan;
import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Map;
import java.util.UUID;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.notNullValue;

@QuarkusTest
class ContractUpdateResourceTest {

    @Inject
    EntityManager em;

    private static final LocalDate START = LocalDate.now().withDayOfMonth(1).minusMonths(2);
    private static final YearMonth CURRENT = YearMonth.now();
    private static final YearMonth NEXT = CURRENT.plusMonths(1);

    private static int createPlan(String price) {
        return given()
                .contentType(ContentType.JSON)
                .body(Map.of("name", "Tarif-" + UUID.randomUUID(), "monthlyPrice", price))
                .when().post("/api/plans")
                .then()
                .statusCode(201)
                .extract().path("id");
    }

    private static int createContract(int planId) {
        int memberId = given()
                .contentType(ContentType.JSON)
                .body(Map.of("firstName", "Uwe", "lastName", "Update",
                        "email", UUID.randomUUID() + "@test.at", "birthDate", "2000-01-01"))
                .when().post("/api/members")
                .then()
                .statusCode(201)
                .extract().path("id");
        return given()
                .contentType(ContentType.JSON)
                .body(Map.of("memberId", memberId, "planId", planId, "startDate", START.toString()))
                .when().post("/api/contracts")
                .then()
                .statusCode(201)
                .extract().path("id");
    }

    private static io.restassured.response.ValidatableResponse changePlan(int contractId, long planId) {
        return given()
                .contentType(ContentType.JSON)
                .body(Map.of("planId", planId))
                .when().put("/api/contracts/{id}/plan", contractId)
                .then();
    }

    private static io.restassured.response.ValidatableResponse cancel(int contractId, LocalDate endDate) {
        return given()
                .contentType(ContentType.JSON)
                .body(Map.of("endDate", endDate.toString()))
                .when().put("/api/contracts/{id}/cancel", contractId)
                .then();
    }

    private static io.restassured.response.ValidatableResponse pay(int contractId, String amount, YearMonth month) {
        return given()
                .contentType(ContentType.JSON)
                .body(Map.of("amount", amount, "billingMonth", month.toString(), "method", "CASH"))
                .when().post("/api/contracts/{id}/payments", contractId)
                .then();
    }

    @Test
    void changePlan_newPlanValidFromNextMonth_currentPlanUnchanged() {
        int basicId = createPlan("30.00");
        int premiumId = createPlan("50.00");
        int contractId = createContract(basicId);

        changePlan(contractId, premiumId).statusCode(200);

        given()
                .when().get("/api/contracts/{id}", contractId)
                .then()
                .statusCode(200)
                .body("currentPlan.id", equalTo(basicId))
                .body("nextPlan.id", equalTo(premiumId))
                .body("planPeriods", hasSize(2))
                .body("planPeriods[0].planId", equalTo(basicId))
                .body("planPeriods[0].validTo", equalTo(CURRENT.toString()))
                .body("planPeriods[1].planId", equalTo(premiumId))
                .body("planPeriods[1].validFrom", equalTo(NEXT.toString()));
    }

    @Test
    void changePlan_openClaimOfCurrentMonthStaysOldPrice() {
        int contractId = createContract(createPlan("30.00"));
        changePlan(contractId, createPlan("50.00")).statusCode(200);

        // laufender Monat schuldet weiterhin 30 €, nicht 50 €
        pay(contractId, "30.00", CURRENT).statusCode(201).body("planId", notNullValue());
        pay(contractId, "1.00", CURRENT).statusCode(409);
    }

    @Test
    void secondChange_withoutPayment_replacesPlannedPlan() {
        int basicId = createPlan("30.00");
        int goldId = createPlan("70.00");
        int contractId = createContract(basicId);

        changePlan(contractId, createPlan("50.00")).statusCode(200);
        changePlan(contractId, goldId)
                .statusCode(200)
                .body("planPeriods", hasSize(2))
                .body("planPeriods[1].planId", equalTo(goldId))
                .body("planPeriods[1].validFrom", equalTo(NEXT.toString()));
    }

    @Test
    void secondChange_withPaymentForChangedMonth_returns409() {
        int contractId = createContract(createPlan("30.00"));
        changePlan(contractId, createPlan("50.00")).statusCode(200);
        pay(contractId, "10.00", NEXT).statusCode(201);

        changePlan(contractId, createPlan("70.00"))
                .statusCode(409)
                .body("status", equalTo(409))
                .body("message", notNullValue());
    }

    @Test
    void changePlan_deactivatedPlan_returns409() {
        int contractId = createContract(createPlan("30.00"));
        int inactiveId = createPlan("50.00");
        QuarkusTransaction.requiringNew().run(() -> em.find(MembershipPlan.class, (long) inactiveId).setActive(false));

        changePlan(contractId, inactiveId).statusCode(409).body("status", equalTo(409));
    }

    @Test
    void changePlan_unknownContractOrPlan_returns404() {
        int planId = createPlan("30.00");
        given()
                .contentType(ContentType.JSON)
                .body(Map.of("planId", planId))
                .when().put("/api/contracts/{id}/plan", Long.MAX_VALUE)
                .then()
                .statusCode(404)
                .body("status", equalTo(404));

        int contractId = createContract(planId);
        changePlan(contractId, Long.MAX_VALUE).statusCode(404).body("status", equalTo(404));
    }

    @Test
    void cancel_setsStatusAndEndDate_removesLaterPeriods() {
        int basicId = createPlan("30.00");
        int contractId = createContract(basicId);
        changePlan(contractId, createPlan("50.00")).statusCode(200);
        LocalDate endDate = CURRENT.atDay(15);

        cancel(contractId, endDate).statusCode(200);

        given()
                .when().get("/api/contracts/{id}", contractId)
                .then()
                .statusCode(200)
                .body("status", equalTo("CANCELLED"))
                .body("endDate", equalTo(endDate.toString()))
                .body("planPeriods", hasSize(1))
                .body("planPeriods[0].planId", equalTo(basicId))
                .body("planPeriods[0].validTo", equalTo(CURRENT.toString()));
    }

    @Test
    void cancel_withBookedPaymentAfterEndMonth_returns409_untilPaymentIsCancelled() {
        int contractId = createContract(createPlan("30.00"));
        int paymentId = pay(contractId, "30.00", NEXT).statusCode(201).extract().path("id");

        cancel(contractId, CURRENT.atEndOfMonth()).statusCode(409).body("status", equalTo(409));

        given().when().put("/api/contracts/{id}/payments/{paymentId}/cancel", contractId, paymentId)
                .then().statusCode(200);
        cancel(contractId, CURRENT.atEndOfMonth()).statusCode(200);
    }

    @Test
    void cancel_endDateBeforeStart_returns409_missingEndDate_returns400() {
        int contractId = createContract(createPlan("30.00"));

        cancel(contractId, START.minusDays(1)).statusCode(409).body("status", equalTo(409));

        given()
                .contentType(ContentType.JSON)
                .body(Map.of())
                .when().put("/api/contracts/{id}/cancel", contractId)
                .then()
                .statusCode(400)
                .body("status", equalTo(400));
    }

    @Test
    void cancelledContract_changeOrCancelAgain_returns409() {
        int contractId = createContract(createPlan("30.00"));
        cancel(contractId, CURRENT.atEndOfMonth()).statusCode(200);

        changePlan(contractId, createPlan("50.00")).statusCode(409).body("status", equalTo(409));
        cancel(contractId, CURRENT.atEndOfMonth()).statusCode(409).body("status", equalTo(409));
    }

    @Test
    void cancel_unknownContract_returns404() {
        cancel(Integer.MAX_VALUE, CURRENT.atEndOfMonth()).statusCode(404).body("status", equalTo(404));
    }
}
