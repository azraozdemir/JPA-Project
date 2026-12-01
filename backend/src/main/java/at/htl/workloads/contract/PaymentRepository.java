package at.htl.workloads.contract;

import at.htl.model.contract.Payment;
import at.htl.model.contract.PaymentStatus;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.List;
import java.util.Optional;

@ApplicationScoped
public class PaymentRepository {

    private final EntityManager em;

    public PaymentRepository(EntityManager em) {
        this.em = em;
    }

    public List<Payment> findByContract(Long contractId) {
        return em.createQuery("""
                        SELECT p FROM Payment p JOIN FETCH p.plan
                        WHERE p.contract.id = :contractId
                        ORDER BY p.billingMonth, p.id
                        """, Payment.class)
                .setParameter("contractId", contractId)
                .getResultList();
    }

    public Optional<Payment> findByIdAndContract(Long paymentId, Long contractId) {
        return em.createQuery("""
                        SELECT p FROM Payment p JOIN FETCH p.plan
                        WHERE p.id = :paymentId AND p.contract.id = :contractId
                        """, Payment.class)
                .setParameter("paymentId", paymentId)
                .setParameter("contractId", contractId)
                .getResultStream()
                .findFirst();
    }

    public BigDecimal sumBookedAmount(Long contractId, YearMonth billingMonth) {
        BigDecimal sum = em.createQuery("""
                        SELECT SUM(p.amount) FROM Payment p
                        WHERE p.contract.id = :contractId
                          AND p.billingMonth = :billingMonth
                          AND p.status = :status
                        """, BigDecimal.class)
                .setParameter("contractId", contractId)
                .setParameter("billingMonth", billingMonth)
                .setParameter("status", PaymentStatus.BOOKED)
                .getSingleResult();
        if (sum == null) {
            return BigDecimal.ZERO;
        }
        return sum;
    }

    public boolean existsBookedFrom(Long contractId, YearMonth fromMonth) {
        return em.createQuery("""
                        SELECT COUNT(p) FROM Payment p
                        WHERE p.contract.id = :contractId
                          AND p.billingMonth >= :fromMonth
                          AND p.status = :status
                        """, Long.class)
                .setParameter("contractId", contractId)
                .setParameter("fromMonth", fromMonth)
                .setParameter("status", PaymentStatus.BOOKED)
                .getSingleResult() > 0;
    }

    public void persist(Payment payment) {
        em.persist(payment);
    }
}
