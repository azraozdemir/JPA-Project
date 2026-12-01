package at.htl.workloads.stats;

import at.htl.model.contract.Contract;
import at.htl.model.contract.MembershipPlan;
import at.htl.model.contract.Payment;
import at.htl.model.contract.PaymentMethod;
import at.htl.model.contract.PlanPeriod;
import at.htl.model.member.Member;
import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.UUID;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;

@QuarkusTest
class RevenueResourceTest {

    private static final String URL = "/api/stats/revenue-per-plan";

    @Inject
    EntityManager em;

    private static String unique() {
        return UUID.randomUUID().toString().substring(0, 8);
    }

    private static Payment payment(String amount, LocalDate paymentDate, YearMonth billingMonth) {
        return new Payment(new BigDecimal(amount), paymentDate, billingMonth, PaymentMethod.CARD);
    }

    private MembershipPlan createPlan(String prefix, String price) {
        MembershipPlan plan = new MembershipPlan(prefix + "-" + unique(), new BigDecimal(price), null);
        em.persist(plan);
        return plan;
    }

    private Member createMember() {
        Member member = new Member("M", "M", "m." + unique() + "@test.at", null, "X-" + unique(), LocalDate.now());
        em.persist(member);
        return member;
    }

    private static String row(String planName, String field) {
        return "find { it.planName == '" + planName + "' }." + field;
    }

    @Test
    void paymentCountsForPlanOfItsBillingMonth_evenAfterPlanChange() {
        YearMonth may = YearMonth.of(2090, 5);
        YearMonth june = YearMonth.of(2090, 6);
        String[] names = new String[2];
        QuarkusTransaction.requiringNew().run(() -> {
            MembershipPlan basic = createPlan("Basic", "30.00");
            MembershipPlan premium = createPlan("Premium", "50.00");
            names[0] = basic.getName();
            names[1] = premium.getName();
            Contract contract = new Contract(createMember(), basic, LocalDate.of(2090, 5, 1));
            contract.getPlanPeriods().getFirst().setValidTo(may);
            contract.getPlanPeriods().add(new PlanPeriod(premium, june, null));
            contract.setPlan(premium);
            contract.addPayment(payment("30.00", LocalDate.of(2090, 6, 10), may));
            contract.addPayment(payment("50.00", LocalDate.of(2090, 6, 11), june));
            em.persist(contract);
        });

        given().get(URL + "?from=2090-06-01&to=2090-06-30")
                .then().statusCode(200)
                .body(row(names[0], "revenue"), is(30.0f))
                .body(row(names[0], "contractCount"), is(1))
                .body(row(names[1], "revenue"), is(50.0f))
                .body(row(names[1], "contractCount"), is(1));
    }

    @Test
    void cancelledPaymentDoesNotCount() {
        String[] name = new String[1];
        QuarkusTransaction.requiringNew().run(() -> {
            MembershipPlan plan = createPlan("Cancel", "30.00");
            name[0] = plan.getName();
            Contract contract = new Contract(createMember(), plan, LocalDate.of(2090, 1, 1));
            Payment cancelled = payment("30.00", LocalDate.of(2090, 1, 5), YearMonth.of(2090, 1));
            contract.addPayment(cancelled);
            contract.addPayment(payment("10.00", LocalDate.of(2090, 2, 5), YearMonth.of(2090, 2)));
            em.persist(contract);
            cancelled.cancel(LocalDateTime.now());
        });

        given().get(URL + "?from=2090-01-01&to=2090-12-31")
                .then().statusCode(200)
                .body(row(name[0], "revenue"), is(10.0f));
    }

    @Test
    void contractWithSeveralPaymentsIsCountedOncePerPlan() {
        String[] name = new String[1];
        QuarkusTransaction.requiringNew().run(() -> {
            MembershipPlan plan = createPlan("Once", "30.00");
            name[0] = plan.getName();
            Contract contract = new Contract(createMember(), plan, LocalDate.of(2090, 3, 1));
            contract.addPayment(payment("10.00", LocalDate.of(2090, 3, 5), YearMonth.of(2090, 3)));
            contract.addPayment(payment("20.00", LocalDate.of(2090, 3, 6), YearMonth.of(2090, 3)));
            contract.addPayment(payment("30.00", LocalDate.of(2090, 4, 5), YearMonth.of(2090, 4)));
            em.persist(contract);
        });

        given().get(URL + "?from=2090-03-01&to=2090-04-30")
                .then().statusCode(200)
                .body(row(name[0], "contractCount"), is(1))
                .body(row(name[0], "revenue"), is(60.0f));
    }

    @Test
    void periodFilterUsesPaymentDate_withoutPeriodAllPaymentsCount() {
        String[] name = new String[1];
        QuarkusTransaction.requiringNew().run(() -> {
            MembershipPlan plan = createPlan("Period", "30.00");
            name[0] = plan.getName();
            Contract contract = new Contract(createMember(), plan, LocalDate.of(2090, 7, 1));
            contract.addPayment(payment("10.00", LocalDate.of(2090, 7, 31), YearMonth.of(2090, 7)));
            contract.addPayment(payment("20.00", LocalDate.of(2090, 8, 1), YearMonth.of(2090, 7)));
            em.persist(contract);
        });

        given().get(URL + "?from=2090-07-01&to=2090-07-31")
                .then().statusCode(200).body(row(name[0], "revenue"), is(10.0f));
        given().get(URL + "?from=2090-08-01&to=2090-08-31")
                .then().statusCode(200).body(row(name[0], "revenue"), is(20.0f));
        given().get(URL + "?from=2090-08-02&to=2090-12-31")
                .then().statusCode(200).body("planName", not(org.hamcrest.Matchers.hasItem(name[0])));
        given().get(URL)
                .then().statusCode(200).body(row(name[0], "revenue"), is(30.0f));
        given().get(URL + "?from=2090-07-31&to=2090-08-01")
                .then().statusCode(200).body(row(name[0], "revenue"), is(30.0f));
    }

    @Test
    void emptyPeriodReturnsEmptyList() {
        given().get(URL + "?from=2200-01-01&to=2200-12-31")
                .then().statusCode(200).body("$", empty());
    }

    @Test
    void invalidPeriod_returns400() {
        given().get(URL + "?from=2090-06-30&to=2090-06-01")
                .then().statusCode(400).body("status", is(400)).body("message", containsString("from"));
        given().get(URL + "?from=abc")
                .then().statusCode(400).body("message", containsString("from"));
        given().get(URL + "?to=2090-13-01")
                .then().statusCode(400).body("message", containsString("to"));
    }
}
