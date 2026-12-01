package at.htl.model.contract;

import at.htl.model.member.Member;
import io.quarkus.test.TestTransaction;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceException;
import jakarta.validation.ConstraintViolationException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@QuarkusTest
class ContractPaymentPersistenceTest {

    @Inject
    EntityManager em;

    private MembershipPlan basic;
    private MembershipPlan premium;

    /** Mitglied und Tarife Basic (30 €) und Premium (50 €) anlegen, Vertrag ab 10.03.2026 mit Basic. */
    private Contract newContract() {
        Member member = new Member("Max", "Muster", "max.contract@test.at", LocalDate.of(2000, 1, 1),
                "M-CONTRACT-1", LocalDate.of(2026, 3, 1));
        basic = new MembershipPlan("Basic-Test", new BigDecimal("30.00"), "Basis");
        premium = new MembershipPlan("Premium-Test", new BigDecimal("50.00"), "Alles inklusive");
        em.persist(member);
        em.persist(basic);
        em.persist(premium);
        return new Contract(member, basic, LocalDate.of(2026, 3, 10));
    }

    /** Tarifwechsel ab Juni: Basic bis einschließlich Mai, Premium ab Juni unbefristet. */
    private void switchToPremiumFromJune(Contract contract) {
        contract.getPlanPeriods().get(0).setValidTo(YearMonth.of(2026, 5));
        contract.getPlanPeriods().add(new PlanPeriod(premium, YearMonth.of(2026, 6), null));
        contract.setPlan(premium);
    }

    private Payment payment(String amount, LocalDate paymentDate, YearMonth billingMonth) {
        return new Payment(new BigDecimal(amount), paymentDate, billingMonth, PaymentMethod.BANK_TRANSFER);
    }

    @Test
    @TestTransaction
    void addPayment_isPersistedWithNewContract() {
        Contract contract = newContract();
        contract.addPayment(payment("30.00", LocalDate.of(2026, 3, 10), YearMonth.of(2026, 3)));

        em.persist(contract); // Zahlung wird nicht extra persistiert (cascade PERSIST)
        em.flush();
        em.clear();

        Contract loaded = em.find(Contract.class, contract.getId());
        assertEquals(1, loaded.getPayments().size());
        Payment p = loaded.getPayments().get(0);
        assertNotNull(p.getId());
        assertEquals(PaymentStatus.BOOKED, p.getStatus());
        assertEquals(loaded.getId(), p.getContract().getId());
    }

    @Test
    @TestTransaction
    void yearMonth_isStoredAsDateFirstOfMonth_andReadAsYearMonth() {
        Contract contract = newContract();
        switchToPremiumFromJune(contract);
        Payment p = payment("30.00", LocalDate.of(2026, 5, 20), YearMonth.of(2026, 5));
        contract.addPayment(p);
        em.persist(contract);
        em.flush();
        em.clear();

        // Spaltentyp DATE
        @SuppressWarnings("unchecked")
        List<Object[]> types = em.createNativeQuery(
                        "SELECT table_name, column_name, data_type FROM information_schema.columns " +
                        "WHERE table_schema = 'gymflow' AND column_name IN ('billing_month', 'valid_from', 'valid_to')")
                .getResultList();
        assertEquals(3, types.size());
        for (Object[] row : types) {
            assertEquals("date", row[2], row[0] + "." + row[1]);
        }

        // gespeicherter Wert = Monatserster
        Object billing = em.createNativeQuery(
                        "SELECT CAST(billing_month AS varchar) FROM gymflow.payment WHERE id = :id")
                .setParameter("id", p.getId())
                .getSingleResult();
        assertEquals("2026-05-01", billing);

        @SuppressWarnings("unchecked")
        List<Object[]> periods = em.createNativeQuery(
                        "SELECT CAST(valid_from AS varchar), CAST(valid_to AS varchar) FROM gymflow.contract_plan_period " +
                        "WHERE contract_id = :id ORDER BY valid_from")
                .setParameter("id", contract.getId())
                .getResultList();
        assertEquals("2026-03-01", periods.get(0)[0]);
        assertEquals("2026-05-01", periods.get(0)[1]);
        assertEquals("2026-06-01", periods.get(1)[0]);
        assertNull(periods.get(1)[1]);

        // gelesen als YearMonth
        Payment loaded = em.find(Payment.class, p.getId());
        assertEquals(YearMonth.of(2026, 5), loaded.getBillingMonth());
        Contract loadedContract = em.find(Contract.class, contract.getId());
        PlanPeriod first = loadedContract.findPlanPeriod(YearMonth.of(2026, 3));
        assertEquals(YearMonth.of(2026, 3), first.getValidFrom());
        assertEquals(YearMonth.of(2026, 5), first.getValidTo());
    }

    @Test
    @TestTransaction
    void planPeriods_returnExactlyOnePlanPerMonth_validToIsInclusive() {
        Contract contract = newContract();
        switchToPremiumFromJune(contract);
        contract.setEndDate(LocalDate.of(2026, 9, 30));
        em.persist(contract);
        em.flush();
        em.clear();

        Contract loaded = em.find(Contract.class, contract.getId());
        for (YearMonth m = YearMonth.of(2026, 3); !m.isAfter(YearMonth.of(2026, 9)); m = m.plusMonths(1)) {
            long matching = 0;
            for (PlanPeriod period : loaded.getPlanPeriods()) {
                if (period.contains(m)) {
                    matching++;
                }
            }
            assertEquals(1, matching, "genau ein Tarif im Monat " + m);
        }
        assertEquals(basic.getId(), loaded.findPlanPeriod(YearMonth.of(2026, 5)).getPlan().getId(), "validTo gehört noch dazu");
        assertEquals(premium.getId(), loaded.findPlanPeriod(YearMonth.of(2026, 6)).getPlan().getId());
        assertNull(loaded.findPlanPeriod(YearMonth.of(2026, 2)), "vor Vertragsbeginn kein Tarif");
    }

    @Test
    @TestTransaction
    void payment_referencesPlanOfBillingMonth_notOfPaymentDate() {
        Contract contract = newContract();
        switchToPremiumFromJune(contract);

        // Mai-Rate wird erst im Juni bezahlt → Basic
        Payment mayRate = payment("30.00", LocalDate.of(2026, 6, 5), YearMonth.of(2026, 5));
        contract.addPayment(mayRate);
        em.persist(contract);
        em.flush();
        em.clear();

        assertEquals(basic.getId(), em.find(Payment.class, mayRate.getId()).getPlan().getId());
    }

    @Test
    @TestTransaction
    void laterPlanChange_doesNotChangePlanOfExistingPayment() {
        Contract contract = newContract();
        Payment mayRate = payment("30.00", LocalDate.of(2026, 5, 3), YearMonth.of(2026, 5));
        contract.addPayment(mayRate);
        em.persist(contract);
        em.flush();
        em.clear();

        Contract loaded = em.find(Contract.class, contract.getId());
        premium = em.find(MembershipPlan.class, premium.getId());
        switchToPremiumFromJune(loaded);
        em.flush();
        em.clear();

        assertEquals(basic.getId(), em.find(Payment.class, mayRate.getId()).getPlan().getId());
    }

    @Test
    @TestTransaction
    void deleteContractWithPayments_isRejectedByForeignKey() {
        Contract contract = newContract();
        contract.addPayment(payment("30.00", LocalDate.of(2026, 3, 10), YearMonth.of(2026, 3)));
        em.persist(contract);
        em.flush();
        em.clear();

        Contract loaded = em.find(Contract.class, contract.getId());
        PersistenceException e = assertThrows(PersistenceException.class, () -> {
            em.remove(loaded);
            em.flush();
        });
        assertTrue(isConstraintViolation(e), "Fremdschlüssel von payment auf contract verhindert das Löschen");

        em.clear(); // fehlgeschlagenen Zustand verwerfen, sonst scheitert der Rollback von @TestTransaction
    }

    /** Sucht in der Exception und ihren Causes nach einer Constraint-Verletzung der Datenbank. */
    private boolean isConstraintViolation(Throwable e) {
        Throwable current = e;
        while (current != null) {
            if (current instanceof org.hibernate.exception.ConstraintViolationException) {
                return true;
            }
            current = current.getCause();
        }
        return false;
    }

    @Test
    @TestTransaction
    void cancelledPayment_staysInDatabase() {
        Contract contract = newContract();
        Payment p = payment("30.00", LocalDate.of(2026, 3, 10), YearMonth.of(2026, 3));
        contract.addPayment(p);
        em.persist(contract);
        em.flush();
        em.clear();

        Payment loaded = em.find(Payment.class, p.getId());
        loaded.cancel(LocalDateTime.of(2026, 3, 12, 9, 30));
        em.flush();
        em.clear();

        Payment cancelled = em.find(Payment.class, p.getId());
        assertNotNull(cancelled, "Zahlung wird nicht gelöscht");
        assertEquals(PaymentStatus.CANCELLED, cancelled.getStatus());
        assertEquals(LocalDateTime.of(2026, 3, 12, 9, 30), cancelled.getCancelledAt());
    }

    @Test
    @TestTransaction
    void amountZero_isRejectedByBeanValidation() {
        Contract contract = newContract();
        contract.addPayment(payment("0.00", LocalDate.of(2026, 3, 10), YearMonth.of(2026, 3)));

        assertThrows(ConstraintViolationException.class, () -> {
            em.persist(contract);
            em.flush();
        });
        em.clear();
    }
}
