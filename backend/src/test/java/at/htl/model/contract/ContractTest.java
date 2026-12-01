package at.htl.model.contract;

import at.htl.error.BusinessException;
import at.htl.model.member.Member;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ContractTest {

    private final MembershipPlan basic = new MembershipPlan("Basic", new BigDecimal("30.00"), null);
    private final MembershipPlan premium = new MembershipPlan("Premium", new BigDecimal("50.00"), null);
    private final MembershipPlan gold = new MembershipPlan("Gold", new BigDecimal("70.00"), null);
    private final Contract contract = new Contract(
            new Member("Max", "Muster", "max@test.at", LocalDate.of(2000, 1, 1), "M-1", LocalDate.of(2026, 1, 1)),
            basic, LocalDate.of(2026, 3, 10));

    @Test
    void changePlan_endsCurrentPeriodAndAddsNewPeriodFromNextMonth() {
        contract.changePlan(premium, YearMonth.of(2026, 6));

        assertEquals(2, contract.getPlanPeriods().size());
        assertEquals(YearMonth.of(2026, 5), contract.findPlanPeriod(YearMonth.of(2026, 5)).getValidTo());
        assertSame(basic, contract.findPlanPeriod(YearMonth.of(2026, 5)).getPlan());
        assertSame(premium, contract.findPlanPeriod(YearMonth.of(2026, 6)).getPlan());
        assertNull(contract.findPlanPeriod(YearMonth.of(2026, 6)).getValidTo());
        assertSame(premium, contract.getPlan());
    }

    @Test
    void secondChangeInSameMonth_replacesPlannedPeriod() {
        contract.changePlan(premium, YearMonth.of(2026, 6));
        contract.changePlan(gold, YearMonth.of(2026, 6));

        assertEquals(2, contract.getPlanPeriods().size());
        assertSame(basic, contract.findPlanPeriod(YearMonth.of(2026, 5)).getPlan());
        assertSame(gold, contract.findPlanPeriod(YearMonth.of(2026, 6)).getPlan());
    }

    @Test
    void changeBackToCurrentPlan_extendsCurrentPeriodAgain() {
        contract.changePlan(premium, YearMonth.of(2026, 6));
        contract.changePlan(basic, YearMonth.of(2026, 6));

        assertEquals(1, contract.getPlanPeriods().size());
        assertNull(contract.getPlanPeriods().getFirst().getValidTo());
        assertSame(basic, contract.getPlan());
    }

    @Test
    void changePlan_toSamePlan_throwsBusinessException() {
        assertThrows(BusinessException.class, () -> contract.changePlan(basic, YearMonth.of(2026, 6)));
    }

    @Test
    void cancel_removesLaterPeriodsAndEndsLastPeriodInEndMonth() {
        contract.changePlan(premium, YearMonth.of(2026, 6));

        contract.cancel(LocalDate.of(2026, 5, 15));

        assertEquals(ContractStatus.CANCELLED, contract.getStatus());
        assertEquals(LocalDate.of(2026, 5, 15), contract.getEndDate());
        assertEquals(1, contract.getPlanPeriods().size());
        assertEquals(YearMonth.of(2026, 5), contract.getPlanPeriods().getFirst().getValidTo());
        assertSame(basic, contract.getPlan());
    }

    @Test
    void cancelledContract_cannotBeChangedOrCancelledAgain() {
        contract.cancel(LocalDate.of(2026, 5, 31));

        assertThrows(BusinessException.class, () -> contract.changePlan(premium, YearMonth.of(2026, 6)));
        assertThrows(BusinessException.class, () -> contract.cancel(LocalDate.of(2026, 6, 30)));
    }
}
