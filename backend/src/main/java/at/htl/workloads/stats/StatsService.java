package at.htl.workloads.stats;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

import java.time.YearMonth;
import java.util.List;

@ApplicationScoped
public class StatsService {

    private final StatsRepository statsRepository;

    public StatsService(StatsRepository statsRepository) {
        this.statsRepository = statsRepository;
    }

    public List<CourseUtilizationDto> courseUtilization(@NotNull @PositiveOrZero Long min) {
        return statsRepository.findCourseUtilization(min);
    }
    public List<OpenPaymentDto> openPayments(@Min(1) @Max(9999) Integer year, @Min(1) @Max(12) Integer month) {
        YearMonth currentMonth = YearMonth.now();
        int selectedYear = currentMonth.getYear();
        if (year != null) {
            selectedYear = year;
        }
        int selectedMonth = currentMonth.getMonthValue();
        if (month != null) {
            selectedMonth = month;
        }
        YearMonth billingMonth = YearMonth.of(selectedYear, selectedMonth);
        return statsRepository.findOpenPayments(billingMonth).stream()
                .map(row -> row.withMonth(billingMonth, currentMonth))
                .toList();
    }
}
