package at.htl.workloads.course;

import at.htl.model.course.Room;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;

import java.util.List;
import java.util.Optional;

/**
 * Vorlage für ein Repository: {@code @ApplicationScoped}, {@link EntityManager} per Konstruktor,
 * Abfragen in JPQL als {@code TypedQuery} (Entity- und Feldnamen aus Java, nicht Tabellennamen).
 * Keine Criteria API, keine {@code @NamedQuery}, kein Panache.
 */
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

    public Optional<Room> findById(Long id) {
        return Optional.ofNullable(em.find(Room.class, id));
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
