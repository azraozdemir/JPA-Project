package at.htl.workloads.course;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.time.LocalDateTime;

public record CreateSessionDto(
        @NotNull
        Long courseId,
        @NotNull
        Long trainerId,
        @NotNull
        Long roomId,
        @NotNull
        LocalDateTime startTime,
        @NotNull
        LocalDateTime endTime,
        @NotNull
        @Positive
        Integer maxParticipants) {

    @JsonIgnore
    @AssertTrue(message = "endTime muss nach startTime liegen")
    public boolean isEndAfterStart() {
        return startTime == null || endTime == null || endTime.isAfter(startTime);
    }
}
