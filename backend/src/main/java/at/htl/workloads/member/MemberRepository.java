package at.htl.workloads.member;

import at.htl.model.member.Member;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@ApplicationScoped
public class MemberRepository {

    private final EntityManager em;

    public MemberRepository(EntityManager em) {
        this.em = em;
    }

    public List<Member> findAllActive() {
        return em.createQuery(
                        "SELECT m FROM Member m WHERE m.active = true ORDER BY m.lastName, m.firstName, m.id",
                        Member.class)
                .getResultList();
    }

    public Optional<Member> findById(Long id) {
        return Optional.ofNullable(em.find(Member.class, id));
    }

    public Optional<Member> findByEmail(String email) {
        return em.createQuery("SELECT m FROM Member m WHERE LOWER(m.email) = LOWER(:email)", Member.class)
                .setParameter("email", email)
                .setMaxResults(1)
                .getResultStream()
                .findFirst();
    }

    public void persist(Member member) {
        em.persist(member);
    }

    public void remove(Member member) {
        em.remove(member);
    }

    public void flush() {
        em.flush();
    }

    public long count() {
        return em.createQuery("SELECT COUNT(m) FROM Member m", Long.class).getSingleResult();
    }

    public boolean existsByMemberNumber(String memberNumber) {
        return em.createQuery("SELECT COUNT(m) FROM Member m WHERE m.memberNumber = :number", Long.class)
                .setParameter("number", memberNumber)
                .getSingleResult() > 0;
    }

    public boolean hasContractNotEnded(Long memberId, LocalDate today) {
        return em.createQuery("""
                        SELECT COUNT(c) FROM Contract c
                        WHERE c.member.id = :memberId AND (c.endDate IS NULL OR c.endDate >= :today)
                        """, Long.class)
                .setParameter("memberId", memberId)
                .setParameter("today", today)
                .getSingleResult() > 0;
    }

    public boolean hasFutureEnrollment(Long memberId, LocalDateTime now) {
        return em.createQuery("""
                        SELECT COUNT(e) FROM Enrollment e
                        WHERE e.member.id = :memberId AND e.session.startTime > :now
                        """, Long.class)
                .setParameter("memberId", memberId)
                .setParameter("now", now)
                .getSingleResult() > 0;
    }

    public boolean hasHistory(Long memberId) {
        long contracts = em.createQuery("SELECT COUNT(c) FROM Contract c WHERE c.member.id = :memberId", Long.class)
                .setParameter("memberId", memberId)
                .getSingleResult();
        if (contracts > 0) {
            return true;
        }
        return em.createQuery("SELECT COUNT(e) FROM Enrollment e WHERE e.member.id = :memberId", Long.class)
                .setParameter("memberId", memberId)
                .getSingleResult() > 0;
    }

    public List<ContractPeriodRow> findContractPeriods(Long memberId) {
        return em.createQuery("""
                        SELECT new at.htl.workloads.member.ContractPeriodRow(
                            c.id, c.status, c.startDate, c.endDate,
                            pp.plan.id, pp.plan.name, pp.plan.monthlyPrice, pp.validFrom, pp.validTo)
                        FROM Contract c JOIN c.planPeriods pp
                        WHERE c.member.id = :memberId
                        ORDER BY c.startDate, c.id, pp.validFrom
                        """, ContractPeriodRow.class)
                .setParameter("memberId", memberId)
                .getResultList();
    }
}