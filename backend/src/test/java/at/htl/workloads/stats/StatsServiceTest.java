package at.htl.workloads.stats;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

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
}
