package at.htl.workloads.stats;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;

public record CourseUtilizationDto(
        Long sessionId,
        String courseName,
        LocalDateTime startTime,
        long enrollmentCount,
        int maxParticipants,
        BigDecimal utilizationPercent) {

    public CourseUtilizationDto(Long sessionId, String courseName, LocalDateTime startTime,
                                Long enrollmentCount, Integer maxParticipants) {
        this(sessionId, courseName, startTime, enrollmentCount, maxParticipants,
                utilization(enrollmentCount, maxParticipants));
    }

    static BigDecimal utilization(long enrollmentCount, int maxParticipants) {
        if (maxParticipants <= 0) {
            return BigDecimal.ZERO.setScale(1);
        }
        return BigDecimal.valueOf(enrollmentCount)
                .multiply(BigDecimal.valueOf(100))
                .divide(BigDecimal.valueOf(maxParticipants), 1, RoundingMode.HALF_UP);
    }
}
