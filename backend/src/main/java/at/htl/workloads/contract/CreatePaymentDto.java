package at.htl.workloads.contract;

import at.htl.model.contract.PaymentMethod;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;

public record CreatePaymentDto(
        @NotNull
        @Positive
        BigDecimal amount,
        LocalDate paymentDate,
        @NotNull
        YearMonth billingMonth,
        @NotNull
        PaymentMethod method) {
}
