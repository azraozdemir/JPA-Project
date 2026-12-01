package at.htl.workloads.member;

import at.htl.model.member.Trainer;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@ApplicationScoped
public class TrainerRepository {

    private final EntityManager em;

    public TrainerRepository(EntityManager em) {
        this.em = em;
    }

    public List<Trainer> findAllActive() {
        return em.createQuery(
                        "SELECT t FROM Trainer t WHERE t.active = true ORDER BY t.lastName, t.firstName, t.id",
                        Trainer.class)
                .getResultList();
    }

    public Optional<Trainer> findById(Long id) {
        return Optional.ofNullable(em.find(Trainer.class, id));
    }

    public Optional<Trainer> findByIdForUpdate(Long id) {
        return Optional.ofNullable(em.find(Trainer.class, id, LockModeType.PESSIMISTIC_WRITE));
    }

    public void persist(Trainer trainer) {
        em.persist(trainer);
    }

    public void remove(Trainer trainer) {
        em.remove(trainer);
    }

    public void flush() {
        em.flush();
    }

    public boolean hasFutureSessions(Long trainerId, LocalDateTime now) {
        return em.createQuery("""
                        SELECT COUNT(s) FROM CourseSession s
                        WHERE s.trainer.id = :trainerId AND s.startTime > :now
                        """, Long.class)
                .setParameter("trainerId", trainerId)
                .setParameter("now", now)
                .getSingleResult() > 0;
    }

    public boolean hasSessions(Long trainerId) {
        return em.createQuery("SELECT COUNT(s) FROM CourseSession s WHERE s.trainer.id = :trainerId", Long.class)
                .setParameter("trainerId", trainerId)
                .getSingleResult() > 0;
    }
}
