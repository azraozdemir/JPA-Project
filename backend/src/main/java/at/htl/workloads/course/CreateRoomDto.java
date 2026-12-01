package at.htl.workloads.course;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;

/**
 * Eingabe-DTO zum Anlegen eines Raums. Verstöße gegen die Bean Validation → 400.
 */
public record CreateRoomDto(
        @NotBlank String name,
        @Positive int capacity) {
}
