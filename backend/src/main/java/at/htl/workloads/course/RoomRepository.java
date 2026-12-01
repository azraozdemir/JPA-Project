package at.htl.workloads.course;

import at.htl.model.course.Room;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@ApplicationScoped
public class RoomRepository {

    private final EntityManager em;

    public RoomRepository(EntityManager em) {
        this.em = em;
    }

    public List<Room> findAll() {
        return em.createQuery("SELECT r FROM Room r ORDER BY r.name", Room.class)
                .getResultList();
    }

    public List<Room> findAvailable(LocalDateTime start, LocalDateTime end, int minCapacity) {
        return em.createQuery("""
                        SELECT r FROM Room r
                        WHERE r.capacity >= :minCapacity
                          AND NOT EXISTS (
                              SELECT 1 FROM CourseSession s
                              WHERE s.room = r AND s.startTime < :end AND s.endTime > :start)
                        ORDER BY r.name
                        """, Room.class)
                .setParameter("minCapacity", minCapacity)
                .setParameter("start", start)
                .setParameter("end", end)
                .getResultList();
    }

    public Optional<Room> findById(Long id) {
        return Optional.ofNullable(em.find(Room.class, id));
    }

    public Optional<Room> findByIdForUpdate(Long id) {
        return Optional.ofNullable(em.find(Room.class, id, LockModeType.PESSIMISTIC_WRITE));
    }

    public boolean existsByName(String name) {
        Long count = em.createQuery(
                        "SELECT COUNT(r) FROM Room r WHERE r.name = :name", Long.class)
                .setParameter("name", name)
                .getSingleResult();
        return count > 0;
    }

    public void persist(Room room) {
        em.persist(room);
    }
}
