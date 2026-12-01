package at.htl.workloads.contract;

import at.htl.model.contract.Payment;
import at.htl.model.contract.PaymentMethod;
import at.htl.model.contract.PaymentStatus;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;

public record PaymentDto(
        Long id,
        BigDecimal amount,
        LocalDate paymentDate,
        YearMonth billingMonth,
        PaymentMethod method,
        PaymentStatus status,
        LocalDateTime cancelledAt,
        Long planId,
        String planName) {

    public static PaymentDto from(Payment payment) {
        return new PaymentDto(payment.getId(), payment.getAmount(), payment.getPaymentDate(),
                payment.getBillingMonth(), payment.getMethod(), payment.getStatus(), payment.getCancelledAt(),
                payment.getPlan().getId(), payment.getPlan().getName());
    }
}
