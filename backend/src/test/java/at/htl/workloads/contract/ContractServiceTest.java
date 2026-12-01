package at.htl.workloads.contract;

import at.htl.error.BusinessException;
import at.htl.error.NotFoundException;
import at.htl.model.contract.Contract;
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
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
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
}
