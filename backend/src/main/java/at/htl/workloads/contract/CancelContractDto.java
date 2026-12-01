package at.htl.workloads.contract;

import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

public record CancelContractDto(
        @NotNull
        LocalDate endDate) {
}
