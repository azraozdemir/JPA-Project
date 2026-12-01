package at.htl.workloads.stats;

import at.htl.model.contract.PaymentStatus;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;

import java.time.YearMonth;
import java.util.List;

@ApplicationScoped
public class StatsRepository {

    private final EntityManager em;

    public StatsRepository(EntityManager em) {
        this.em = em;
    }

    public List<CourseUtilizationDto> findCourseUtilization(long min) {
        return em.createQuery("""
                        SELECT new at.htl.workloads.stats.CourseUtilizationDto(
                            s.id, c.name, s.startTime, COUNT(e.member.id), s.maxParticipants)
                        FROM CourseSession s
                        JOIN s.course c
                        LEFT JOIN Enrollment e ON e.session = s
                        GROUP BY s.id, c.name, s.startTime, s.maxParticipants
                        HAVING COUNT(e.member.id) >= :min
                        ORDER BY s.startTime, s.id
                        """, CourseUtilizationDto.class)
                .setParameter("min", min)
                .getResultList();
    }

    public List<OpenPaymentDto> findOpenPayments(YearMonth billingMonth) {
        return em.createQuery("""
                        SELECT new at.htl.workloads.stats.OpenPaymentDto(
                            m.id, CONCAT(m.firstName, ' ', m.lastName), c.id, pl.id, pl.name,
                            pl.monthlyPrice, COALESCE(SUM(p.amount), 0))
                        FROM Contract c
                            JOIN c.member m
                            JOIN c.planPeriods pp
                            JOIN pp.plan pl
                            LEFT JOIN Payment p ON p.contract = c
                                AND p.billingMonth = :paymentMonth
                                AND p.status = :booked
                        WHERE pp.validFrom <= :periodFrom
                          AND (pp.validTo IS NULL OR pp.validTo >= :periodTo)
                          AND c.startDate <= :monthEnd
                          AND (c.endDate IS NULL OR c.endDate >= :monthStart)
                        GROUP BY c.id, m.id, m.firstName, m.lastName, pl.id, pl.name, pl.monthlyPrice
                        HAVING COALESCE(SUM(p.amount), 0) < pl.monthlyPrice
                        ORDER BY m.lastName, m.firstName, c.id
                        """, OpenPaymentDto.class)
                .setParameter("paymentMonth", billingMonth)
                .setParameter("periodFrom", billingMonth)
                .setParameter("periodTo", billingMonth)
                .setParameter("booked", PaymentStatus.BOOKED)
                .setParameter("monthStart", billingMonth.atDay(1))
                .setParameter("monthEnd", billingMonth.atEndOfMonth())
                .getResultList();
    }
}
