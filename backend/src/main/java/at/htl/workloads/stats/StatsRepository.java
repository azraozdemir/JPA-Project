package at.htl.workloads.stats;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;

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
}
