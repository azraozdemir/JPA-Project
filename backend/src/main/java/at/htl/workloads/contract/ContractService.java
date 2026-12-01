package at.htl.workloads.contract;

import at.htl.error.BusinessException;
import at.htl.error.NotFoundException;
import at.htl.model.contract.Contract;
import at.htl.model.contract.ContractStatus;
import at.htl.model.contract.MembershipPlan;
import at.htl.model.member.Member;
import at.htl.workloads.member.MemberRepository;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

@ApplicationScoped
public class ContractService {

    private final ContractRepository contractRepository;
    private final PaymentRepository paymentRepository;
    private final PlanRepository planRepository;
    private final MemberRepository memberRepository;

    public ContractService(ContractRepository contractRepository, PaymentRepository paymentRepository,
                           PlanRepository planRepository, MemberRepository memberRepository) {
        this.contractRepository = contractRepository;
        this.paymentRepository = paymentRepository;
        this.planRepository = planRepository;
        this.memberRepository = memberRepository;
    }

    @Transactional
    public ContractDto findById(@NotNull Long id) {
        Contract contract = contractRepository.findByIdWithDetails(id)
                .orElseThrow(() -> NotFoundException.of("Vertrag", id));
        return ContractDto.from(contract, paymentRepository.findByContract(id), YearMonth.now());
    }

    @Transactional
    public ContractDto create(@Valid @NotNull CreateContractDto dto) {
        Member member = memberRepository.findById(dto.memberId())
                .orElseThrow(() -> NotFoundException.of("Mitglied", dto.memberId()));
        MembershipPlan plan = planRepository.findById(dto.planId())
                .orElseThrow(() -> NotFoundException.of("Tarif", dto.planId()));
        if (!member.isActive()) {
            throw new BusinessException("Mitglied ist nicht aktiv; Vertrag kann nicht abgeschlossen werden");
        }
        if (!plan.isActive()) {
            throw new BusinessException("Tarif ist nicht aktiv; Vertrag kann nicht abgeschlossen werden");
        }
        Contract contract = new Contract(member, plan, dto.startDate());
        contractRepository.persist(contract);
        return ContractDto.from(contract, List.of(), YearMonth.now());
    }

    @Transactional
    public ContractDto changePlan(@NotNull Long id, @Valid @NotNull ChangePlanDto dto) {
        Contract contract = getContractWithDetails(id);
        MembershipPlan plan = planRepository.findById(dto.planId())
                .orElseThrow(() -> NotFoundException.of("Tarif", dto.planId()));
        ensureNotCancelled(contract);
        if (!plan.isActive()) {
            throw new BusinessException("Wechsel auf einen deaktivierten Tarif ist nicht erlaubt");
        }

        YearMonth fromMonth = YearMonth.now().plusMonths(1);
        YearMonth startMonth = YearMonth.from(contract.getStartDate());
        if (fromMonth.isBefore(startMonth)) {
            fromMonth = startMonth;
        }
        if (paymentRepository.existsBookedFrom(id, fromMonth)) {
            throw new BusinessException("Für " + fromMonth + " oder später liegt bereits eine Zahlung vor; "
                    + "der Tarif kann nicht mehr geändert werden");
        }

        contract.changePlan(plan, fromMonth);
        return ContractDto.from(contract, paymentRepository.findByContract(id), YearMonth.now());
    }

    @Transactional
    public ContractDto cancel(@NotNull Long id, @Valid @NotNull CancelContractDto dto) {
        Contract contract = getContractWithDetails(id);
        ensureNotCancelled(contract);
        LocalDate endDate = dto.endDate();
        if (endDate.isBefore(contract.getStartDate())) {
            throw new BusinessException("Vertragsende " + endDate + " liegt vor dem Vertragsbeginn "
                    + contract.getStartDate());
        }
        YearMonth endMonth = YearMonth.from(endDate);
        if (paymentRepository.existsBookedFrom(id, endMonth.plusMonths(1))) {
            throw new BusinessException("Es gibt nicht stornierte Zahlungen nach " + endMonth
                    + "; diese müssen zuerst storniert werden");
        }

        contract.cancel(endDate);
        return ContractDto.from(contract, paymentRepository.findByContract(id), YearMonth.now());
    }

    private Contract getContractWithDetails(Long id) {
        return contractRepository.findByIdWithDetails(id)
                .orElseThrow(() -> NotFoundException.of("Vertrag", id));
    }

    private static void ensureNotCancelled(Contract contract) {
        if (contract.getStatus() == ContractStatus.CANCELLED) {
            throw new BusinessException("Gekündigter Vertrag kann nicht mehr geändert werden");
        }
    }
}
