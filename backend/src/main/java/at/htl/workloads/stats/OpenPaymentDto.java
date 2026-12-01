package at.htl.workloads.stats;

import java.math.BigDecimal;
import java.time.YearMonth;

public record OpenPaymentDto(
        Long memberId,
        String memberName,
        Long contractId,
        Long planId,
        String planName,
        BigDecimal owedAmount,
        BigDecimal paidAmount,
        BigDecimal openAmount,
        YearMonth billingMonth,
        OpenPaymentStatus status) {

    public OpenPaymentDto(Long memberId, String memberName, Long contractId, Long planId, String planName,
                          BigDecimal owedAmount, BigDecimal paidAmount) {
        this(memberId, memberName, contractId, planId, planName, owedAmount, paidAmount,
                owedAmount.subtract(paidAmount), null, null);
    }

    public OpenPaymentDto withMonth(YearMonth billingMonth, YearMonth currentMonth) {
        OpenPaymentStatus status = OpenPaymentStatus.OFFEN;
        if (billingMonth.isBefore(currentMonth)) {
            status = OpenPaymentStatus.UEBERFAELLIG;
        }
        return new OpenPaymentDto(memberId, memberName, contractId, planId, planName, owedAmount, paidAmount,
                openAmount, billingMonth, status);
    }
}
