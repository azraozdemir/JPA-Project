package at.htl.workloads.enrollment;

import java.time.LocalDateTime;

public record MemberEnrollmentDto(
        Long sessionId,
        String courseName,
        String trainerName,
        String roomName,
        LocalDateTime startTime,
        LocalDateTime endTime,
        LocalDateTime enrolledAt) {
}
