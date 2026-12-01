package at.htl.workloads.course;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;

public record CreateCourseDto(
        @NotBlank
        String name,
        String description,
        @Positive
        int durationMinutes) {
}
