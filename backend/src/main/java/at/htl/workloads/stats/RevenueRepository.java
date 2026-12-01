package at.htl.workloads.stats;

import at.htl.model.contract.PaymentStatus;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;

import java.time.LocalDate;
import java.util.List;

@ApplicationScoped
public class RevenueRepository {

    private final EntityManager em;

    public RevenueRepository(EntityManager em) {
        this.em = em;
    }

    public List<RevenuePerPlanDto> findRevenuePerPlan(LocalDate from, LocalDate to) {
        StringBuilder jpql = new StringBuilder("""
                SELECT new at.htl.workloads.stats.RevenuePerPlanDto(pl.name, COUNT(DISTINCT p.contract.id), SUM(p.amount))
                FROM Payment p JOIN p.plan pl
                WHERE p.status = :status
                """);
        if (from != null) {
            jpql.append(" AND p.paymentDate >= :from");
        }
        if (to != null) {
            jpql.append(" AND p.paymentDate <= :to");
        }
        jpql.append("""

                GROUP BY pl.id, pl.name
                ORDER BY pl.name
                """);

        TypedQuery<RevenuePerPlanDto> query = em.createQuery(jpql.toString(), RevenuePerPlanDto.class)
                .setParameter("status", PaymentStatus.BOOKED);
        if (from != null) {
            query.setParameter("from", from);
        }
        if (to != null) {
            query.setParameter("to", to);
        }
        return query.getResultList();
    }
}
