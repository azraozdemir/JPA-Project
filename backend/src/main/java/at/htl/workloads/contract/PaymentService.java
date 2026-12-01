package at.htl.workloads.contract;

import at.htl.error.BusinessException;
import at.htl.error.NotFoundException;
import at.htl.model.contract.Contract;
import at.htl.model.contract.Payment;
import at.htl.model.contract.PlanPeriod;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.List;

@ApplicationScoped
public class PaymentService {

    private final ContractRepository contractRepository;
    private final PaymentRepository paymentRepository;

    public PaymentService(ContractRepository contractRepository, PaymentRepository paymentRepository) {
        this.contractRepository = contractRepository;
        this.paymentRepository = paymentRepository;
    }

    public List<PaymentDto> findByContract(@NotNull Long contractId) {
        getContract(contractId);
        return paymentRepository.findByContract(contractId).stream()
                .map(PaymentDto::from)
                .toList();
    }

    @Transactional
    public PaymentDto create(@NotNull Long contractId, @Valid @NotNull CreatePaymentDto dto) {
        Contract contract = getContract(contractId);
        YearMonth billingMonth = dto.billingMonth();

        if (!contract.isActiveIn(billingMonth)) {
            throw new BusinessException("Abrechnungsmonat " + billingMonth + " liegt außerhalb der Vertragslaufzeit");
        }
        PlanPeriod period = contract.findPlanPeriod(billingMonth);
        if (period == null) {
            throw new BusinessException("Für " + billingMonth + " ist kein Tarif hinterlegt");
        }

        BigDecimal owed = period.getPlan().getMonthlyPrice();
        BigDecimal paid = paymentRepository.sumBookedAmount(contractId, billingMonth);
        BigDecimal open = owed.subtract(paid);
        if (dto.amount().compareTo(open) > 0) {
            throw new BusinessException("Betrag " + dto.amount() + " übersteigt die offene Forderung von "
                    + open + " für " + billingMonth);
        }

        LocalDate paymentDate = dto.paymentDate();
        if (paymentDate == null) {
            paymentDate = LocalDate.now();
        }
        Payment payment = new Payment(dto.amount(), paymentDate, billingMonth, dto.method());
        contract.addPayment(payment);
        paymentRepository.persist(payment);
        return PaymentDto.from(payment);
    }

    @Transactional
    public PaymentDto cancel(@NotNull Long contractId, @NotNull Long paymentId) {
        getContract(contractId);
        Payment payment = paymentRepository.findByIdAndContract(paymentId, contractId)
                .orElseThrow(() -> NotFoundException.of("Zahlung", paymentId));
        if (payment.isCancelled()) {
            throw new BusinessException("Zahlung ist bereits storniert");
        }
        payment.cancel(LocalDateTime.now());
        return PaymentDto.from(payment);
    }

    private Contract getContract(Long id) {
        return contractRepository.findById(id).orElseThrow(() -> NotFoundException.of("Vertrag", id));
    }
}
