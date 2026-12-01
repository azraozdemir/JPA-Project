package at.htl.workloads.course;

import at.htl.model.course.CourseSession;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@ApplicationScoped
public class SessionRepository {

    private static final String SESSION_DTO_QUERY = """
            SELECT new at.htl.workloads.course.SessionDto(
                s.id, c.id, c.name, t.id, CONCAT(t.firstName, ' ', t.lastName), r.id, r.name,
                s.startTime, s.endTime, s.maxParticipants, COUNT(e.id.memberId), s.maxParticipants - COUNT(e.id.memberId))
            FROM CourseSession s
                JOIN s.course c
                JOIN s.trainer t
                JOIN s.room r
                LEFT JOIN Enrollment e ON e.session = s
            %s
            GROUP BY s.id, c.id, c.name, t.id, t.firstName, t.lastName, r.id, r.name,
                s.startTime, s.endTime, s.maxParticipants
            ORDER BY s.startTime, s.id
            """;

    private final EntityManager em;

    public SessionRepository(EntityManager em) {
        this.em = em;
    }

    public List<SessionDto> findSessions(LocalDateTime from, LocalDateTime to) {
        StringBuilder where = new StringBuilder();
        if (from != null) {
            where.append("WHERE s.startTime >= :from ");
        }
        if (to != null) {
            where.append(from != null ? "AND " : "WHERE ").append("s.startTime < :to ");
        }
        TypedQuery<SessionDto> query = em.createQuery(SESSION_DTO_QUERY.formatted(where), SessionDto.class);
        if (from != null) {
            query.setParameter("from", from);
        }
        if (to != null) {
            query.setParameter("to", to);
        }
        return query.getResultList();
    }

    public Optional<SessionDto> findSessionById(Long id) {
        return em.createQuery(SESSION_DTO_QUERY.formatted("WHERE s.id = :id"), SessionDto.class)
                .setParameter("id", id)
                .getResultStream()
                .findFirst();
    }

    public boolean roomIsBusy(Long roomId, LocalDateTime start, LocalDateTime end) {
        return em.createQuery("""
                        SELECT COUNT(s) FROM CourseSession s
                        WHERE s.room.id = :roomId AND s.startTime < :end AND s.endTime > :start
                        """, Long.class)
                .setParameter("roomId", roomId)
                .setParameter("start", start)
                .setParameter("end", end)
                .getSingleResult() > 0;
    }

    public boolean trainerIsBusy(Long trainerId, LocalDateTime start, LocalDateTime end) {
        return em.createQuery("""
                        SELECT COUNT(s) FROM CourseSession s
                        WHERE s.trainer.id = :trainerId AND s.startTime < :end AND s.endTime > :start
                        """, Long.class)
                .setParameter("trainerId", trainerId)
                .setParameter("start", start)
                .setParameter("end", end)
                .getSingleResult() > 0;
    }

    public void persist(CourseSession session) {
        em.persist(session);
    }
}
