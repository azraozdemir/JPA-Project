package at.htl.workloads.contract;

import at.htl.model.contract.MembershipPlan;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Optional;

@ApplicationScoped
public class PlanRepository {

    private final EntityManager em;

    public PlanRepository(EntityManager em) {
        this.em = em;
    }

    public List<MembershipPlan> findAllActive() {
        return em.createQuery(
                        "SELECT p FROM MembershipPlan p WHERE p.active = true ORDER BY p.name, p.id",
                        MembershipPlan.class)
                .getResultList();
    }

    public Optional<MembershipPlan> findById(Long id) {
        return Optional.ofNullable(em.find(MembershipPlan.class, id));
    }

    public boolean existsByName(String name, Long excludeId) {
        if (excludeId == null) {
            return em.createQuery("SELECT COUNT(p) FROM MembershipPlan p WHERE LOWER(p.name) = LOWER(:name)",
                            Long.class)
                    .setParameter("name", name)
                    .getSingleResult() > 0;
        }
        return em.createQuery("""
                        SELECT COUNT(p) FROM MembershipPlan p
                        WHERE LOWER(p.name) = LOWER(:name) AND p.id <> :excludeId
                        """, Long.class)
                .setParameter("name", name)
                .setParameter("excludeId", excludeId)
                .getSingleResult() > 0;
    }

    public boolean isUsed(Long planId) {
        long periods = em.createQuery("""
                        SELECT COUNT(c) FROM Contract c JOIN c.planPeriods pp
                        WHERE pp.plan.id = :planId
                        """, Long.class)
                .setParameter("planId", planId)
                .getSingleResult();
        if (periods > 0) {
            return true;
        }
        return em.createQuery("SELECT COUNT(p) FROM Payment p WHERE p.plan.id = :planId", Long.class)
                .setParameter("planId", planId)
                .getSingleResult() > 0;
    }

    public boolean isUsedByActiveContract(Long planId, LocalDate today) {
        return em.createQuery("""
                        SELECT COUNT(c) FROM Contract c JOIN c.planPeriods pp
                        WHERE pp.plan.id = :planId
                          AND c.startDate <= :today
                          AND (c.endDate IS NULL OR c.endDate >= :today)
                          AND (pp.validTo IS NULL OR pp.validTo >= :month)
                        """, Long.class)
                .setParameter("planId", planId)
                .setParameter("today", today)
                .setParameter("month", YearMonth.from(today))
                .getSingleResult() > 0;
    }

    public void persist(MembershipPlan plan) {
        em.persist(plan);
    }

    public void remove(MembershipPlan plan) {
        em.remove(plan);
    }

    public void flush() {
        em.flush();
    }
}
