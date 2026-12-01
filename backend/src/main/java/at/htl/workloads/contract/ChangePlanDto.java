package at.htl.workloads.contract;

import jakarta.validation.constraints.NotNull;

public record ChangePlanDto(
        @NotNull
        Long planId) {
}
