package at.htl.workloads.contract;

import at.htl.error.BusinessException;
import at.htl.error.NotFoundException;
import at.htl.model.contract.Contract;
import at.htl.model.contract.MembershipPlan;
import at.htl.model.member.Member;
import at.htl.workloads.member.MemberRepository;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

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
}
