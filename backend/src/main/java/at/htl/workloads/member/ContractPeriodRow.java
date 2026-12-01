package at.htl.workloads.member;

import at.htl.model.contract.ContractStatus;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;

public record ContractPeriodRow(
        Long contractId,
        ContractStatus status,
        LocalDate startDate,
        LocalDate endDate,
        Long planId,
        String planName,
        BigDecimal planMonthlyPrice,
        YearMonth validFrom,
        YearMonth validTo) {

    boolean contains(YearMonth month) {
        return !month.isBefore(validFrom) && (validTo == null || !month.isAfter(validTo));
    }
}
