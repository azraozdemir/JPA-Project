package at.htl.workloads.contract;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;

public record PlanInputDto(
        @NotBlank
        String name,
        @NotNull
        @Positive
        BigDecimal monthlyPrice,
        String description) {
}
