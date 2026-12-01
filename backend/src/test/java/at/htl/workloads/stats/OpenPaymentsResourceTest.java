package at.htl.workloads.stats;

import at.htl.model.contract.Contract;
import at.htl.model.contract.MembershipPlan;
import at.htl.model.contract.Payment;
import at.htl.model.contract.PaymentMethod;
import at.htl.model.member.Member;
import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.response.ValidatableResponse;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.UUID;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;

@QuarkusTest
class OpenPaymentsResourceTest {

    private static final YearMonth MAY = YearMonth.of(2025, 5);
    private static final YearMonth JUNE = YearMonth.of(2025, 6);

    @Inject
    EntityManager em;

    private String basicName;
    private long noPayment;
    private long partialAndOther;
    private long paidAfterPlanChange;
    private long planChangeNoPayment;
    private long fullyPaid;
    private long endedBefore;
    private long endsMidMonth;
    private long startsLater;
    private long currentMonth;

    @BeforeEach
    void createData() {
        QuarkusTransaction.requiringNew().run(() -> {
            String id = UUID.randomUUID().toString();
            basicName = "Basic-" + id;
            MembershipPlan basic = new MembershipPlan(basicName, new BigDecimal("30.00"), null);
            MembershipPlan premium = new MembershipPlan("Premium-" + id, new BigDecimal("50.00"), null);
            em.persist(basic);
            em.persist(premium);

            // Beginn mitten im Mai, keine Zahlung → voller Beitrag offen
            noPayment = contract(id, "a", basic, LocalDate.of(2025, 5, 15)).getId();

            // Teilzahlung 10 für Mai, April-Rate im Mai bezahlt, stornierte Mai-Zahlung
            Contract b = contract(id, "b", basic, LocalDate.of(2025, 1, 1));
            pay(b, "10.00", LocalDate.of(2025, 5, 3), MAY);
            pay(b, "30.00", LocalDate.of(2025, 5, 3), YearMonth.of(2025, 4));
            pay(b, "15.00", LocalDate.of(2025, 5, 4), MAY).cancel(LocalDateTime.of(2025, 5, 5, 9, 0));
            partialAndOther = b.getId();

            // Wechsel zu Premium ab Juni, Mai-Rate (10) erst im Juni bezahlt → Basic
            Contract c = contract(id, "c", basic, LocalDate.of(2025, 1, 1));
            c.changePlan(premium, JUNE);
            pay(c, "10.00", LocalDate.of(2025, 6, 2), MAY);
            paidAfterPlanChange = c.getId();

            // Wechsel zu Premium ab Juni, keine Zahlungen
            Contract d = contract(id, "d", basic, LocalDate.of(2025, 1, 1));
            d.changePlan(premium, JUNE);
            planChangeNoPayment = d.getId();

            // Mai vollständig bezahlt
            Contract e = contract(id, "e", basic, LocalDate.of(2025, 1, 1));
            pay(e, "30.00", LocalDate.of(2025, 5, 1), MAY);
            fullyPaid = e.getId();

            // Ende vor dem Mai
            Contract f = contract(id, "f", basic, LocalDate.of(2025, 1, 1));
            f.cancel(LocalDate.of(2025, 4, 30));
            endedBefore = f.getId();

            // Ende mitten im Mai → voller Beitrag
            Contract g = contract(id, "g", basic, LocalDate.of(2025, 1, 1));
            g.cancel(LocalDate.of(2025, 5, 10));
            endsMidMonth = g.getId();

            // Beginn erst im Juni
            startsLater = contract(id, "h", basic, LocalDate.of(2025, 6, 1)).getId();

            // laufender Monat, keine Zahlung
            currentMonth = contract(id, "i", basic, YearMonth.now().atDay(1)).getId();

            em.flush();
        });
    }

    private Contract contract(String id, String suffix, MembershipPlan plan, LocalDate start) {
        Member member = new Member("Olga", "Offen-" + suffix, suffix + "-" + id + "@test.at",
                LocalDate.of(2000, 1, 1), "O-" + suffix + "-" + id, LocalDate.of(2025, 1, 1));
        em.persist(member);
        Contract contract = new Contract(member, plan, start);
        em.persist(contract);
        return contract;
    }

    private Payment pay(Contract contract, String amount, LocalDate paymentDate, YearMonth billingMonth) {
        Payment payment = new Payment(new BigDecimal(amount), paymentDate, billingMonth, PaymentMethod.CASH);
        contract.addPayment(payment);
        em.persist(payment);
        return payment;
    }

    private static ValidatableResponse openPayments(YearMonth month) {
        return given()
                .when().get("/api/stats/open-payments?year=" + month.getYear() + "&month=" + month.getMonthValue())
                .then()
                .statusCode(200);
    }

    private static String row(long contractId) {
        return "find { it.contractId == " + contractId + " }";
    }

    private static String count(long contractId) {
        return "findAll { it.contractId == " + contractId + " }.size()";
    }

    @Test
    void contractWithoutPayment_startingMidMonth_owesFullPlanPrice() {
        openPayments(MAY)
                .body(row(noPayment) + ".owedAmount", equalTo(30.0f))
                .body(row(noPayment) + ".paidAmount", equalTo(0))
                .body(row(noPayment) + ".openAmount", equalTo(30.0f));
    }

    @Test
    void partialPaymentsCount_otherBillingMonthsAndCancelledPaymentsDoNot() {
        openPayments(MAY)
                .body(row(partialAndOther) + ".paidAmount", equalTo(10.0f))
                .body(row(partialAndOther) + ".openAmount", equalTo(20.0f));
    }

    @Test
    void owedAmountComesFromPlanOfBillingMonth_notFromLaterPlanChange() {
        openPayments(MAY)
                .body(row(paidAfterPlanChange) + ".planName", equalTo(basicName))
                .body(row(paidAfterPlanChange) + ".owedAmount", equalTo(30.0f))
                .body(row(paidAfterPlanChange) + ".paidAmount", equalTo(10.0f))
                .body(row(planChangeNoPayment) + ".owedAmount", equalTo(30.0f));

        openPayments(JUNE)
                .body(row(planChangeNoPayment) + ".owedAmount", equalTo(50.0f));
    }

    @Test
    void contractEndingMidMonth_owesFullPlanPrice() {
        openPayments(MAY)
                .body(row(endsMidMonth) + ".owedAmount", equalTo(30.0f))
                .body(row(endsMidMonth) + ".openAmount", equalTo(30.0f));
    }

    @Test
    void fullyPaidOrInactiveContracts_doNotAppear() {
        openPayments(MAY)
                .body(count(fullyPaid), equalTo(0))
                .body(count(endedBefore), equalTo(0))
                .body(count(startsLater), equalTo(0))
                .body(count(noPayment), equalTo(1));
    }

    @Test
    void pastMonthIsOverdue_currentMonthIsOpen_defaultIsCurrentMonth() {
        openPayments(MAY)
                .body(row(noPayment) + ".status", equalTo("UEBERFAELLIG"));

        given()
                .when().get("/api/stats/open-payments")
                .then()
                .statusCode(200)
                .body(row(currentMonth) + ".status", equalTo("OFFEN"))
                .body(row(currentMonth) + ".billingMonth", equalTo(YearMonth.now().toString()));
    }

    @Test
    void invalidMonth_returns400() {
        given()
                .when().get("/api/stats/open-payments?year=2025&month=13")
                .then()
                .statusCode(400)
                .body("status", equalTo(400));
    }
}
