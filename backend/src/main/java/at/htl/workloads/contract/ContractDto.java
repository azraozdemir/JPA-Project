package at.htl.workloads.contract;

import at.htl.model.contract.Contract;
import at.htl.model.contract.ContractStatus;
import at.htl.model.contract.Payment;
import at.htl.model.contract.PlanPeriod;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Comparator;
import java.util.List;

public record ContractDto(
        Long id,
        Long memberId,
        String memberName,
        ContractStatus status,
        LocalDate startDate,
        LocalDate endDate,
        PlanDto currentPlan,
        PlanDto nextPlan,
        List<PlanPeriodDto> planPeriods,
        List<PaymentDto> payments) {

    public static ContractDto from(Contract contract, List<Payment> payments, YearMonth currentMonth) {
        List<PlanPeriod> periods = contract.getPlanPeriods().stream()
                .sorted(Comparator.comparing(PlanPeriod::getValidFrom))
                .toList();

        PlanPeriod current = findCurrentPeriod(contract, periods, currentMonth);
        PlanDto currentPlan = null;
        if (current != null) {
            currentPlan = PlanDto.from(current.getPlan());
        }

        PlanDto nextPlan = null;
        PlanPeriod next = contract.findPlanPeriod(currentMonth.plusMonths(1));
        if (next != null && next != current) {
            nextPlan = PlanDto.from(next.getPlan());
        }

        return new ContractDto(
                contract.getId(),
                contract.getMember().getId(),
                contract.getMember().getFirstName() + " " + contract.getMember().getLastName(),
                contract.getStatus(),
                contract.getStartDate(),
                contract.getEndDate(),
                currentPlan,
                nextPlan,
                periods.stream().map(PlanPeriodDto::from).toList(),
                payments.stream().map(PaymentDto::from).toList());
    }

    private static PlanPeriod findCurrentPeriod(Contract contract, List<PlanPeriod> periods, YearMonth month) {
        PlanPeriod current = contract.findPlanPeriod(month);
        if (current != null) {
            return current;
        }
        if (periods.isEmpty()) {
            return null;
        }
        if (month.isBefore(periods.getFirst().getValidFrom())) {
            return periods.getFirst();
        }
        return periods.getLast();
    }
}
