package at.htl.workloads.enrollment;

import at.htl.model.enrollment.Enrollment;

import java.time.LocalDateTime;

public record EnrollmentDto(
        Long sessionId,
        Long memberId,
        String courseName,
        LocalDateTime startTime,
        LocalDateTime enrolledAt) {

    public static EnrollmentDto from(Enrollment enrollment) {
        return new EnrollmentDto(enrollment.getSession().getId(), enrollment.getMember().getId(),
                enrollment.getSession().getCourse().getName(), enrollment.getSession().getStartTime(),
                enrollment.getEnrolledAt());
    }
}
