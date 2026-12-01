package at.htl.workloads.registration;

import at.htl.model.contract.PaymentMethod;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;
import java.time.LocalDate;

public record FirstPaymentDto(
        @NotNull @Positive
        BigDecimal amount,
        LocalDate paymentDate,
        @NotNull PaymentMethod method) {
}
