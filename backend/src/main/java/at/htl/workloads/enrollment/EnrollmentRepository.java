package at.htl.workloads.enrollment;

import at.htl.model.course.CourseSession;
import at.htl.model.enrollment.Enrollment;
import at.htl.model.enrollment.EnrollmentId;
import at.htl.model.member.Member;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@ApplicationScoped
public class EnrollmentRepository {

    private final EntityManager em;

    public EnrollmentRepository(EntityManager em) {
        this.em = em;
    }

    public Optional<CourseSession> findSession(Long sessionId) {
        return Optional.ofNullable(em.find(CourseSession.class, sessionId));
    }

    public Optional<Member> findMember(Long memberId) {
        return Optional.ofNullable(em.find(Member.class, memberId));
    }

    public Optional<Enrollment> findById(Long memberId, Long sessionId) {
        return Optional.ofNullable(em.find(Enrollment.class, new EnrollmentId(memberId, sessionId)));
    }

    public boolean exists(Long memberId, Long sessionId) {
        return em.createQuery("""
                        SELECT COUNT(e.id.memberId) FROM Enrollment e
                        WHERE e.id.memberId = :memberId AND e.id.sessionId = :sessionId
                        """, Long.class)
                .setParameter("memberId", memberId)
                .setParameter("sessionId", sessionId)
                .getSingleResult() > 0;
    }

    public long countBySession(Long sessionId) {
        return em.createQuery("SELECT COUNT(e.id.memberId) FROM Enrollment e WHERE e.id.sessionId = :sessionId",
                        Long.class)
                .setParameter("sessionId", sessionId)
                .getSingleResult();
    }

    public boolean hasContractActiveOn(Long memberId, LocalDate day) {
        return em.createQuery("""
                        SELECT COUNT(c) FROM Contract c
                        WHERE c.member.id = :memberId
                          AND c.startDate <= :day
                          AND (c.endDate IS NULL OR c.endDate >= :day)
                        """, Long.class)
                .setParameter("memberId", memberId)
                .setParameter("day", day)
                .getSingleResult() > 0;
    }

    public List<MemberEnrollmentDto> findByMember(Long memberId) {
        return em.createQuery("""
                        SELECT new at.htl.workloads.enrollment.MemberEnrollmentDto(
                            s.id, c.name, CONCAT(t.firstName, ' ', t.lastName), r.name,
                            s.startTime, s.endTime, e.enrolledAt)
                        FROM Enrollment e
                            JOIN e.session s
                            JOIN s.course c
                            JOIN s.trainer t
                            JOIN s.room r
                        WHERE e.id.memberId = :memberId
                        ORDER BY s.startTime, s.id
                        """, MemberEnrollmentDto.class)
                .setParameter("memberId", memberId)
                .getResultList();
    }

    public void persist(Enrollment enrollment) {
        em.persist(enrollment);
    }

    public void remove(Enrollment enrollment) {
        em.remove(enrollment);
    }

    public void flush() {
        em.flush();
    }
}
