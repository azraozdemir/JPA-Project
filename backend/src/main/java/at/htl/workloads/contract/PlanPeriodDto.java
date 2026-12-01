package at.htl.workloads.contract;

import at.htl.model.contract.PlanPeriod;

import java.math.BigDecimal;
import java.time.YearMonth;

public record PlanPeriodDto(
        Long planId,
        String planName,
        BigDecimal monthlyPrice,
        YearMonth validFrom,
        YearMonth validTo) {

    public static PlanPeriodDto from(PlanPeriod period) {
        return new PlanPeriodDto(period.getPlan().getId(), period.getPlan().getName(),
                period.getPlan().getMonthlyPrice(), period.getValidFrom(), period.getValidTo());
    }
}
