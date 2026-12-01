package at.htl.workloads.contract;

import at.htl.error.BusinessException;
import at.htl.error.NotFoundException;
import at.htl.model.contract.Contract;
import at.htl.model.contract.MembershipPlan;
import at.htl.model.contract.Payment;
import at.htl.model.contract.PaymentMethod;
import at.htl.model.contract.PaymentStatus;
import at.htl.model.contract.PlanPeriod;
import at.htl.model.member.Member;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PaymentServiceTest {

    @Mock
    ContractRepository contractRepository;

    @Mock
    PaymentRepository paymentRepository;

    @InjectMocks
    PaymentService paymentService;

    private final MembershipPlan basic = new MembershipPlan("Basic", new BigDecimal("30.00"), "Basis");
    private final MembershipPlan premium = new MembershipPlan("Premium", new BigDecimal("50.00"), "Alles");
    private final Contract contract = new Contract(
            new Member("Max", "Muster", "max@test.at", LocalDate.of(2000, 1, 1), "M-00001", LocalDate.of(2026, 1, 1)),
            basic, LocalDate.of(2026, 3, 10));

    private void switchToPremiumFromJune() {
        contract.getPlanPeriods().getFirst().setValidTo(YearMonth.of(2026, 5));
        contract.getPlanPeriods().add(new PlanPeriod(premium, YearMonth.of(2026, 6), null));
        contract.setPlan(premium);
    }

    private CreatePaymentDto dto(String amount, LocalDate paymentDate, YearMonth billingMonth) {
        return new CreatePaymentDto(new BigDecimal(amount), paymentDate, billingMonth, PaymentMethod.CASH);
    }

    @Test
    void create_persistsPaymentExplicitly() {
        when(contractRepository.findById(1L)).thenReturn(Optional.of(contract));
        when(paymentRepository.sumBookedAmount(1L, YearMonth.of(2026, 3))).thenReturn(BigDecimal.ZERO);

        PaymentDto created = paymentService.create(1L, dto("30.00", LocalDate.of(2026, 3, 10), YearMonth.of(2026, 3)));

        ArgumentCaptor<Payment> saved = ArgumentCaptor.forClass(Payment.class);
        verify(paymentRepository).persist(saved.capture());
        assertEquals(contract, saved.getValue().getContract());
        assertEquals(PaymentStatus.BOOKED, created.status());
        assertEquals(1, contract.getPayments().size());
    }

    @Test
    void create_afterPlanChange_paymentForEarlierMonthReferencesOldPlan() {
        switchToPremiumFromJune();
        when(contractRepository.findById(1L)).thenReturn(Optional.of(contract));
        when(paymentRepository.sumBookedAmount(1L, YearMonth.of(2026, 5))).thenReturn(BigDecimal.ZERO);

        PaymentDto created = paymentService.create(1L, dto("30.00", LocalDate.of(2026, 6, 5), YearMonth.of(2026, 5)));

        assertEquals("Basic", created.planName());
    }

    @Test
    void create_partialPayment_upToOpenClaim_isAllowed() {
        when(contractRepository.findById(1L)).thenReturn(Optional.of(contract));
        when(paymentRepository.sumBookedAmount(1L, YearMonth.of(2026, 4))).thenReturn(new BigDecimal("10.00"));

        PaymentDto created = paymentService.create(1L, dto("20.00", null, YearMonth.of(2026, 4)));

        assertNotNull(created.paymentDate());
    }

    @Test
    void create_amountAboveOpenClaim_throwsBusinessException() {
        when(contractRepository.findById(1L)).thenReturn(Optional.of(contract));
        when(paymentRepository.sumBookedAmount(1L, YearMonth.of(2026, 4))).thenReturn(new BigDecimal("20.00"));

        assertThrows(BusinessException.class,
                () -> paymentService.create(1L, dto("15.00", LocalDate.of(2026, 4, 1), YearMonth.of(2026, 4))));
        verify(paymentRepository, never()).persist(any());
    }

    @Test
    void create_billingMonthOutsideContract_throwsBusinessException() {
        when(contractRepository.findById(1L)).thenReturn(Optional.of(contract));

        assertThrows(BusinessException.class,
                () -> paymentService.create(1L, dto("30.00", LocalDate.of(2026, 2, 1), YearMonth.of(2026, 2))));
        verify(paymentRepository, never()).persist(any());
    }

    @Test
    void create_unknownContract_throwsNotFound() {
        when(contractRepository.findById(1L)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class,
                () -> paymentService.create(1L, dto("30.00", LocalDate.of(2026, 3, 1), YearMonth.of(2026, 3))));
    }

    @Test
    void cancel_bookedPayment_setsStatusCancelled() {
        Payment payment = new Payment(new BigDecimal("30.00"), LocalDate.of(2026, 3, 10), YearMonth.of(2026, 3),
                PaymentMethod.CASH);
        contract.addPayment(payment);
        when(contractRepository.findById(1L)).thenReturn(Optional.of(contract));
        when(paymentRepository.findByIdAndContract(5L, 1L)).thenReturn(Optional.of(payment));

        PaymentDto cancelled = paymentService.cancel(1L, 5L);

        assertEquals(PaymentStatus.CANCELLED, cancelled.status());
        assertNotNull(cancelled.cancelledAt());
    }

    @Test
    void cancel_alreadyCancelled_throwsBusinessException() {
        Payment payment = new Payment(new BigDecimal("30.00"), LocalDate.of(2026, 3, 10), YearMonth.of(2026, 3),
                PaymentMethod.CASH);
        contract.addPayment(payment);
        payment.cancel(LocalDateTime.of(2026, 3, 11, 8, 0));
        when(contractRepository.findById(1L)).thenReturn(Optional.of(contract));
        when(paymentRepository.findByIdAndContract(5L, 1L)).thenReturn(Optional.of(payment));

        assertThrows(BusinessException.class, () -> paymentService.cancel(1L, 5L));
    }

    @Test
    void cancel_unknownPayment_throwsNotFound() {
        when(contractRepository.findById(1L)).thenReturn(Optional.of(contract));
        when(paymentRepository.findByIdAndContract(5L, 1L)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> paymentService.cancel(1L, 5L));
    }
}
