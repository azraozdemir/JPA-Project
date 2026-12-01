package at.htl.workloads.stats;

import jakarta.ws.rs.BadRequestException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RevenueServiceTest {

    @Mock
    RevenueRepository revenueRepository;

    @InjectMocks
    RevenueService revenueService;

    @Test
    void revenuePerPlan_passesPeriodToRepository() {
        LocalDate from = LocalDate.of(2030, 6, 1);
        LocalDate to = LocalDate.of(2030, 6, 30);
        List<RevenuePerPlanDto> expected = List.of(new RevenuePerPlanDto("Basic", 2, new BigDecimal("60.00")));
        when(revenueRepository.findRevenuePerPlan(from, to)).thenReturn(expected);

        assertEquals(expected, revenueService.revenuePerPlan(from, to));
    }

    @Test
    void revenuePerPlan_withoutPeriod_isAllowed() {
        when(revenueRepository.findRevenuePerPlan(null, null)).thenReturn(List.of());

        assertEquals(List.of(), revenueService.revenuePerPlan(null, null));
    }

    @Test
    void revenuePerPlan_fromAfterTo_throwsBadRequest() {
        assertThrows(BadRequestException.class,
                () -> revenueService.revenuePerPlan(LocalDate.of(2030, 6, 30), LocalDate.of(2030, 6, 1)));
        verify(revenueRepository, never()).findRevenuePerPlan(org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any());
    }
}
