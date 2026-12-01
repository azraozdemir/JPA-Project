package at.htl.workloads.contract;

import at.htl.error.BusinessException;
import at.htl.error.NotFoundException;
import at.htl.model.contract.Contract;
import at.htl.model.contract.ContractStatus;
import at.htl.model.contract.MembershipPlan;
import at.htl.model.member.Member;
import at.htl.workloads.member.MemberRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ContractServiceTest {

    @Mock
    ContractRepository contractRepository;

    @Mock
    PaymentRepository paymentRepository;

    @Mock
    PlanRepository planRepository;

    @Mock
    MemberRepository memberRepository;

    @InjectMocks
    ContractService contractService;

    private final Member member = new Member("Max", "Muster", "max@test.at", LocalDate.of(2000, 1, 1),
            "M-00001", LocalDate.of(2026, 1, 1));
    private final MembershipPlan basic = new MembershipPlan("Basic", new BigDecimal("30.00"), "Basis");

    @Test
    void create_valid_persistsContractWithFirstPlanPeriod() {
        when(memberRepository.findById(1L)).thenReturn(Optional.of(member));
        when(planRepository.findById(2L)).thenReturn(Optional.of(basic));

        contractService.create(new CreateContractDto(1L, 2L, LocalDate.of(2026, 3, 15)));

        ArgumentCaptor<Contract> saved = ArgumentCaptor.forClass(Contract.class);
        verify(contractRepository).persist(saved.capture());
        Contract contract = saved.getValue();
        assertEquals(1, contract.getPlanPeriods().size());
        assertEquals(YearMonth.of(2026, 3), contract.getPlanPeriods().getFirst().getValidFrom());
        assertNull(contract.getPlanPeriods().getFirst().getValidTo());
        assertEquals(basic, contract.getPlan());
    }

    @Test
    void create_inactiveMember_throwsBusinessException() {
        member.setActive(false);
        when(memberRepository.findById(1L)).thenReturn(Optional.of(member));
        when(planRepository.findById(2L)).thenReturn(Optional.of(basic));

        assertThrows(BusinessException.class,
                () -> contractService.create(new CreateContractDto(1L, 2L, LocalDate.of(2026, 3, 1))));
        verify(contractRepository, never()).persist(any());
    }

    @Test
    void create_inactivePlan_throwsBusinessException() {
        basic.setActive(false);
        when(memberRepository.findById(1L)).thenReturn(Optional.of(member));
        when(planRepository.findById(2L)).thenReturn(Optional.of(basic));

        assertThrows(BusinessException.class,
                () -> contractService.create(new CreateContractDto(1L, 2L, LocalDate.of(2026, 3, 1))));
        verify(contractRepository, never()).persist(any());
    }

    @Test
    void create_unknownMember_throwsNotFound() {
        when(memberRepository.findById(1L)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class,
                () -> contractService.create(new CreateContractDto(1L, 2L, LocalDate.of(2026, 3, 1))));
    }

    @Test
    void findById_unknownId_throwsNotFound() {
        when(contractRepository.findByIdWithDetails(9L)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> contractService.findById(9L));
    }
    private final MembershipPlan premium = new MembershipPlan("Premium", new BigDecimal("50.00"), "Alles");
    private final LocalDate start = LocalDate.now().withDayOfMonth(1).minusMonths(2);
    private final YearMonth currentMonth = YearMonth.now();

    private Contract existingContract() {
        Contract contract = new Contract(member, basic, start);
        when(contractRepository.findByIdWithDetails(1L)).thenReturn(Optional.of(contract));
        return contract;
    }

    @Test
    void changePlan_newPlanFromNextMonth_currentMonthUnchanged_noPersistOrMerge() {
        Contract contract = existingContract();
        when(planRepository.findById(3L)).thenReturn(Optional.of(premium));
        when(paymentRepository.existsBookedFrom(1L, currentMonth.plusMonths(1))).thenReturn(false);
        when(paymentRepository.findByContract(1L)).thenReturn(List.of());

        ContractDto dto = contractService.changePlan(1L, new ChangePlanDto(3L));

        assertSame(basic, contract.findPlanPeriod(currentMonth).getPlan());
        assertEquals(currentMonth, contract.findPlanPeriod(currentMonth).getValidTo());
        assertSame(premium, contract.findPlanPeriod(currentMonth.plusMonths(1)).getPlan());
        assertEquals("Basic", dto.currentPlan().name());
        assertEquals("Premium", dto.nextPlan().name());
        verify(contractRepository, never()).persist(any());
        verify(paymentRepository, never()).persist(any());
    }

    @Test
    void changePlan_withPaymentForChangedMonth_throwsBusinessException() {
        Contract contract = existingContract();
        when(planRepository.findById(3L)).thenReturn(Optional.of(premium));
        when(paymentRepository.existsBookedFrom(1L, currentMonth.plusMonths(1))).thenReturn(true);

        assertThrows(BusinessException.class, () -> contractService.changePlan(1L, new ChangePlanDto(3L)));
        assertSame(basic, contract.getPlan());
        assertEquals(1, contract.getPlanPeriods().size());
    }

    @Test
    void changePlan_inactivePlan_throwsBusinessException() {
        existingContract();
        premium.setActive(false);
        when(planRepository.findById(3L)).thenReturn(Optional.of(premium));

        assertThrows(BusinessException.class, () -> contractService.changePlan(1L, new ChangePlanDto(3L)));
    }

    @Test
    void changePlan_cancelledContract_throwsBusinessException() {
        Contract contract = existingContract();
        contract.cancel(currentMonth.atEndOfMonth());
        when(planRepository.findById(3L)).thenReturn(Optional.of(premium));

        assertThrows(BusinessException.class, () -> contractService.changePlan(1L, new ChangePlanDto(3L)));
    }

    @Test
    void changePlan_unknownPlan_throwsNotFound() {
        existingContract();
        when(planRepository.findById(3L)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> contractService.changePlan(1L, new ChangePlanDto(3L)));
    }

    @Test
    void cancel_setsEndDateAndStatus_noPersistOrMerge() {
        Contract contract = existingContract();
        LocalDate endDate = currentMonth.atDay(15);
        when(paymentRepository.existsBookedFrom(1L, currentMonth.plusMonths(1))).thenReturn(false);
        when(paymentRepository.findByContract(1L)).thenReturn(List.of());

        ContractDto dto = contractService.cancel(1L, new CancelContractDto(endDate));

        assertEquals(ContractStatus.CANCELLED, dto.status());
        assertEquals(endDate, contract.getEndDate());
        assertEquals(currentMonth, contract.getPlanPeriods().getFirst().getValidTo());
        verify(contractRepository, never()).persist(any());
    }

    @Test
    void cancel_withBookedPaymentAfterEndMonth_throwsBusinessException() {
        Contract contract = existingContract();
        when(paymentRepository.existsBookedFrom(1L, currentMonth.plusMonths(1))).thenReturn(true);

        assertThrows(BusinessException.class,
                () -> contractService.cancel(1L, new CancelContractDto(currentMonth.atEndOfMonth())));
        assertEquals(ContractStatus.ACTIVE, contract.getStatus());
    }

    @Test
    void cancel_endDateBeforeStart_throwsBusinessException() {
        existingContract();

        assertThrows(BusinessException.class,
                () -> contractService.cancel(1L, new CancelContractDto(start.minusDays(1))));
    }
}
