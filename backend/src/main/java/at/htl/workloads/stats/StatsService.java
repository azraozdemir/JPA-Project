package at.htl.workloads.stats;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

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
}
