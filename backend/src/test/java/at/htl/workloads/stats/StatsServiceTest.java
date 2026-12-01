package at.htl.workloads.stats;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StatsServiceTest {

    @Mock
    StatsRepository statsRepository;

    @InjectMocks
    StatsService statsService;

    @Test
    void courseUtilization_returnsRowsOfRepository() {
        CourseUtilizationDto row = new CourseUtilizationDto(1L, "Yoga", null, 2L, 3);
        when(statsRepository.findCourseUtilization(2L)).thenReturn(List.of(row));

        List<CourseUtilizationDto> result = statsService.courseUtilization(2L);

        assertEquals(List.of(row), result);
    }
    private final OpenPaymentDto openRow = new OpenPaymentDto(1L, "Max Muster", 2L, 3L, "Basic",
            new BigDecimal("30.00"), new BigDecimal("10.00"));

    @Test
    void openPayments_pastMonth_isOverdue() {
        when(statsRepository.findOpenPayments(YearMonth.of(2025, 5))).thenReturn(List.of(openRow));

        OpenPaymentDto result = statsService.openPayments(2025, 5).getFirst();

        assertEquals(OpenPaymentStatus.UEBERFAELLIG, result.status());
        assertEquals(new BigDecimal("20.00"), result.openAmount());
        assertEquals(YearMonth.of(2025, 5), result.billingMonth());
    }

    @Test
    void openPayments_withoutParameters_usesCurrentMonth_andIsOpen() {
        YearMonth current = YearMonth.now();
        when(statsRepository.findOpenPayments(current)).thenReturn(List.of(openRow));

        OpenPaymentDto result = statsService.openPayments(null, null).getFirst();

        assertEquals(OpenPaymentStatus.OFFEN, result.status());
        assertEquals(current, result.billingMonth());
    }
}
