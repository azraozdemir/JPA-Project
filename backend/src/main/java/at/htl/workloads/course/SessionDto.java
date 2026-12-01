package at.htl.workloads.course;

import java.time.LocalDateTime;

public record SessionDto(
        Long id,
        Long courseId,
        String courseName,
        Long trainerId,
        String trainerName,
        Long roomId,
        String roomName,
        LocalDateTime startTime,
        LocalDateTime endTime,
        int maxParticipants,
        long enrolledCount,
        long freeSlots) {
}
