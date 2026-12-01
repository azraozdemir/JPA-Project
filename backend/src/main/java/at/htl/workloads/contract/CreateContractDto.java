package at.htl.workloads.contract;

import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

public record CreateContractDto(
        @NotNull
        Long memberId,
        @NotNull
        Long planId,
        @NotNull
        LocalDate startDate) {
}
