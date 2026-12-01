package at.htl.workloads.contract;

import at.htl.error.BusinessException;
import at.htl.error.NotFoundException;
import at.htl.model.contract.MembershipPlan;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;
import java.util.List;

@ApplicationScoped
public class PlanService {

    private final PlanRepository planRepository;

    public PlanService(PlanRepository planRepository) {
        this.planRepository = planRepository;
    }

    public List<PlanDto> findAll() {
        return planRepository.findAllActive().stream()
                .map(PlanDto::from)
                .toList();
    }

    public PlanDto findById(@NotNull Long id) {
        return PlanDto.from(getPlan(id));
    }

    @Transactional
    public PlanDto create(@Valid @NotNull PlanInputDto dto) {
        String name = dto.name().trim();
        ensureNameFree(name, null);
        MembershipPlan plan = new MembershipPlan(name, dto.monthlyPrice(), dto.description());
        planRepository.persist(plan);
        return PlanDto.from(plan);
    }

    @Transactional
    public PlanDto update(@NotNull Long id, @Valid @NotNull PlanInputDto dto) {
        MembershipPlan plan = getPlan(id);
        if (planRepository.isUsed(id)) {
            throw new BusinessException("Tarif wird bereits verwendet und kann nicht geändert werden; "
                    + "für eine Preisänderung einen neuen Tarif anlegen");
        }
        String name = dto.name().trim();
        ensureNameFree(name, id);
        plan.setName(name);
        plan.setMonthlyPrice(dto.monthlyPrice());
        plan.setDescription(dto.description());
        planRepository.flush();
        return PlanDto.from(plan);
    }

    @Transactional
    public void delete(@NotNull Long id) {
        MembershipPlan plan = getPlan(id);
        if (planRepository.isUsedByActiveContract(id, LocalDate.now())) {
            throw new BusinessException("Tarif wird von einem aktiven Vertrag verwendet und kann nicht gelöscht werden");
        }
        if (planRepository.isUsed(id)) {
            plan.setActive(false);
        } else {
            planRepository.remove(plan);
        }
    }

    private MembershipPlan getPlan(Long id) {
        return planRepository.findById(id).orElseThrow(() -> NotFoundException.of("Tarif", id));
    }

    private void ensureNameFree(String name, Long ownId) {
        if (planRepository.existsByName(name, ownId)) {
            throw new BusinessException("Tarif '" + name + "' existiert bereits");
        }
    }
}
