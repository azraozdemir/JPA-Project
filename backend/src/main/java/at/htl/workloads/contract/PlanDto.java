package at.htl.workloads.contract;

import at.htl.model.contract.MembershipPlan;

import java.math.BigDecimal;

public record PlanDto(
        Long id,
        String name,
        BigDecimal monthlyPrice,
        String description,
        boolean active) {

    public static PlanDto from(MembershipPlan plan) {
        return new PlanDto(plan.getId(), plan.getName(), plan.getMonthlyPrice(), plan.getDescription(),
                plan.isActive());
    }
}
