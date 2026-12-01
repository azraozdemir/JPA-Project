package at.htl.workloads.registration;

import at.htl.error.BusinessException;
import at.htl.model.contract.ContractStatus;
import at.htl.model.contract.PaymentMethod;
import at.htl.workloads.contract.ContractDto;
import at.htl.workloads.contract.ContractService;
import at.htl.workloads.contract.CreateContractDto;
import at.htl.workloads.contract.CreatePaymentDto;
import at.htl.workloads.contract.PaymentService;
import at.htl.workloads.member.MemberDto;
import at.htl.workloads.member.MemberInputDto;
import at.htl.workloads.member.MemberService;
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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RegistrationServiceTest {

    @Mock
    MemberService memberService;

    @Mock
    ContractService contractService;

    @Mock
    PaymentService paymentService;

    @InjectMocks
    RegistrationService registrationService;

    private static final MemberInputDto MEMBER_INPUT =
            new MemberInputDto("Rita", "Register", "rita@test.at", LocalDate.of(2000, 1, 1));

    private static final MemberDto MEMBER = new MemberDto(1L, "Rita", "Register", "rita@test.at",
            LocalDate.of(2000, 1, 1), true, "M-00001", LocalDate.now());

    private static ContractDto contract(LocalDate start) {
        return new ContractDto(5L, 1L, "Rita Register", ContractStatus.ACTIVE, start, null,
                null, null, List.of(), List.of());
    }

    @Test
    void register_createsMemberContractAndFirstPaymentForStartMonth() {
        LocalDate start = LocalDate.of(2026, 3, 15);
        ContractDto reloaded = contract(start);
        when(memberService.create(MEMBER_INPUT)).thenReturn(MEMBER);
        when(contractService.create(any())).thenReturn(contract(start));
        when(contractService.findById(5L)).thenReturn(reloaded);

        RegistrationResponseDto response = registrationService.register(new RegistrationRequestDto(
                MEMBER_INPUT, 10L, start,
                new FirstPaymentDto(new BigDecimal("30.00"), null, PaymentMethod.CARD)));

        ArgumentCaptor<CreateContractDto> contractInput = ArgumentCaptor.forClass(CreateContractDto.class);
        verify(contractService).create(contractInput.capture());
        assertEquals(1L, contractInput.getValue().memberId());
        assertEquals(10L, contractInput.getValue().planId());
        assertEquals(start, contractInput.getValue().startDate());

        ArgumentCaptor<CreatePaymentDto> paymentInput = ArgumentCaptor.forClass(CreatePaymentDto.class);
        verify(paymentService).create(eq(5L), paymentInput.capture());
        assertEquals(YearMonth.of(2026, 3), paymentInput.getValue().billingMonth());
        assertEquals(new BigDecimal("30.00"), paymentInput.getValue().amount());
        assertEquals(PaymentMethod.CARD, paymentInput.getValue().method());

        assertSame(MEMBER, response.member());
        assertSame(reloaded, response.contract());
    }

    @Test
    void register_withoutStartDate_startsToday() {
        when(memberService.create(MEMBER_INPUT)).thenReturn(MEMBER);
        when(contractService.create(any())).thenReturn(contract(LocalDate.now()));
        when(contractService.findById(5L)).thenReturn(contract(LocalDate.now()));

        registrationService.register(new RegistrationRequestDto(MEMBER_INPUT, 10L, null,
                new FirstPaymentDto(new BigDecimal("30.00"), null, PaymentMethod.CASH)));

        ArgumentCaptor<CreateContractDto> contractInput = ArgumentCaptor.forClass(CreateContractDto.class);
        verify(contractService).create(contractInput.capture());
        assertEquals(LocalDate.now(), contractInput.getValue().startDate());

        ArgumentCaptor<CreatePaymentDto> paymentInput = ArgumentCaptor.forClass(CreatePaymentDto.class);
        verify(paymentService).create(eq(5L), paymentInput.capture());
        assertEquals(YearMonth.now(), paymentInput.getValue().billingMonth());
    }

    @Test
    void register_memberFails_noContractAndNoPayment() {
        when(memberService.create(MEMBER_INPUT)).thenThrow(new BusinessException("E-Mail wird bereits verwendet"));

        assertThrows(BusinessException.class, () -> registrationService.register(new RegistrationRequestDto(
                MEMBER_INPUT, 10L, null, new FirstPaymentDto(new BigDecimal("30.00"), null, PaymentMethod.CASH))));

        verify(contractService, never()).create(any());
        verify(paymentService, never()).create(any(), any());
    }

    @Test
    void register_paymentFails_exceptionIsPassedOn() {
        // Der Rollback selbst passiert über @Transactional, das prüft RegistrationResourceTest
        when(memberService.create(MEMBER_INPUT)).thenReturn(MEMBER);
        when(contractService.create(any())).thenReturn(contract(LocalDate.now()));
        when(paymentService.create(eq(5L), any())).thenThrow(new BusinessException("Betrag zu hoch"));

        assertThrows(BusinessException.class, () -> registrationService.register(new RegistrationRequestDto(
                MEMBER_INPUT, 10L, null, new FirstPaymentDto(new BigDecimal("999.00"), null, PaymentMethod.CASH))));

        verify(contractService, never()).findById(any());
    }
}
