package at.htl.workloads.stats;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CourseUtilizationDtoTest {

    private static BigDecimal percent(long enrollments, int max) {
        return new CourseUtilizationDto(1L, "Yoga", null, enrollments, max).utilizationPercent();
    }

    @Test
    void utilization_usesDecimalDivision_roundedHalfUpToOneDecimal() {
        assertEquals(new BigDecimal("0.0"), percent(0, 3));
        assertEquals(new BigDecimal("33.3"), percent(1, 3));
        assertEquals(new BigDecimal("66.7"), percent(2, 3));
        assertEquals(new BigDecimal("100.0"), percent(3, 3));
        assertEquals(new BigDecimal("12.5"), percent(1, 8));
    }
}
