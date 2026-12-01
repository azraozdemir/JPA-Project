package at.htl.workloads.contract;

import at.htl.error.BusinessException;
import at.htl.error.NotFoundException;
import at.htl.model.contract.MembershipPlan;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PlanServiceTest {

    @Mock
    PlanRepository planRepository;

    @InjectMocks
    PlanService planService;

    private final MembershipPlan basic = new MembershipPlan("Basic", new BigDecimal("30.00"), "Basis");

    @Test
    void findById_unknownId_throwsNotFound() {
        when(planRepository.findById(42L)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> planService.findById(42L));
    }

    @Test
    void create_duplicateName_throwsBusinessException() {
        when(planRepository.existsByName("Basic", null)).thenReturn(true);

        assertThrows(BusinessException.class,
                () -> planService.create(new PlanInputDto("Basic", new BigDecimal("30.00"), null)));
        verify(planRepository, never()).persist(any());
    }

    @Test
    void update_unusedPlan_changesFields() {
        when(planRepository.findById(1L)).thenReturn(Optional.of(basic));
        when(planRepository.isUsed(1L)).thenReturn(false);
        when(planRepository.existsByName("Basic Plus", 1L)).thenReturn(false);

        PlanDto updated = planService.update(1L, new PlanInputDto("Basic Plus", new BigDecimal("35.00"), "neu"));

        assertEquals("Basic Plus", updated.name());
        assertEquals(new BigDecimal("35.00"), basic.getMonthlyPrice());
    }

    @Test
    void update_usedPlan_throwsBusinessException() {
        when(planRepository.findById(1L)).thenReturn(Optional.of(basic));
        when(planRepository.isUsed(1L)).thenReturn(true);

        assertThrows(BusinessException.class,
                () -> planService.update(1L, new PlanInputDto("Basic", new BigDecimal("40.00"), null)));
        assertEquals(new BigDecimal("30.00"), basic.getMonthlyPrice());
    }

    @Test
    void delete_unusedPlan_removesPlan() {
        when(planRepository.findById(1L)).thenReturn(Optional.of(basic));
        when(planRepository.isUsedByActiveContract(eq(1L), any())).thenReturn(false);
        when(planRepository.isUsed(1L)).thenReturn(false);

        planService.delete(1L);

        verify(planRepository).remove(basic);
    }

    @Test
    void delete_usedPlanWithoutActiveContract_deactivatesPlan() {
        when(planRepository.findById(1L)).thenReturn(Optional.of(basic));
        when(planRepository.isUsedByActiveContract(eq(1L), any())).thenReturn(false);
        when(planRepository.isUsed(1L)).thenReturn(true);

        planService.delete(1L);

        assertFalse(basic.isActive());
        verify(planRepository, never()).remove(any());
    }

    @Test
    void delete_planOfActiveContract_throwsBusinessException() {
        when(planRepository.findById(1L)).thenReturn(Optional.of(basic));
        when(planRepository.isUsedByActiveContract(eq(1L), any())).thenReturn(true);

        assertThrows(BusinessException.class, () -> planService.delete(1L));
        assertTrue(basic.isActive());
        verify(planRepository, never()).remove(any());
    }
}
