package at.htl.workloads.course;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
public record CreateRoomDto(
        @NotBlank
        String name,
        @Positive
        int capacity) {
}
