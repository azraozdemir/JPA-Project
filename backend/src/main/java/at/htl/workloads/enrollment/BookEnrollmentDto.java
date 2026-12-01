package at.htl.workloads.enrollment;

import jakarta.validation.constraints.NotNull;

public record BookEnrollmentDto(
        @NotNull
        Long memberId) {
}
