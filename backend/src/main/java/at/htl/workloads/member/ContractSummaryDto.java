package at.htl.workloads.member;

import at.htl.model.contract.ContractStatus;

import java.math.BigDecimal;
import java.time.LocalDate;

public record ContractSummaryDto(
        Long id,
        ContractStatus status,
        LocalDate startDate,
        LocalDate endDate,
        Long planId,
        String planName,
        BigDecimal planMonthlyPrice) {
}
