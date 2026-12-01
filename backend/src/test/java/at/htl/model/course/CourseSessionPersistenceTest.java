package at.htl.model.course;

import at.htl.model.member.Trainer;
import io.quarkus.test.TestTransaction;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.validation.ConstraintViolationException;
import org.hibernate.Hibernate;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@QuarkusTest
class CourseSessionPersistenceTest {

    @Inject
    EntityManager em;

    private CourseSession newSession(int maxParticipants) {
        Course course = new Course("Yoga-Test", "Entspannung", 60);
        Trainer trainer = new Trainer("Tina", "Test", "tina.session@test.at",
                LocalDate.of(1990, 1, 1), "Yoga");
        Room room = new Room("Session-Test-Raum", 20);
        em.persist(course);
        em.persist(trainer);
        em.persist(room);

        LocalDateTime start = LocalDateTime.of(2026, 12, 7, 18, 0);
        return new CourseSession(course, trainer, room, start, start.plusMinutes(60), maxParticipants);
    }

    @Test
    void schema_hasForeignKeysToCourseTrainerAndRoom() {
        @SuppressWarnings("unchecked")
        List<String> referencedTables = em.createNativeQuery(
                        "SELECT ccu.table_name FROM information_schema.table_constraints tc " +
                        "JOIN information_schema.constraint_column_usage ccu " +
                        "  ON tc.constraint_name = ccu.constraint_name AND tc.table_schema = ccu.table_schema " +
                        "WHERE tc.constraint_type = 'FOREIGN KEY' " +
                        "  AND tc.table_schema = 'gymflow' AND tc.table_name = 'course_session'")
                .getResultList();

        assertTrue(referencedTables.contains("course"));
        assertTrue(referencedTables.contains("trainer"));
        assertTrue(referencedTables.contains("room"));
    }

    @Test
    @TestTransaction
    void maxParticipantsZero_isRejectedByBeanValidation() {
        CourseSession session = newSession(0);

        assertThrows(ConstraintViolationException.class, () -> {
            em.persist(session);
            em.flush();
        });
        em.clear();
    }

    @Test
    @TestTransaction
    void load_relationsAreLazy() {
        CourseSession session = newSession(12);
        em.persist(session);
        em.flush();
        em.clear();

        CourseSession loaded = em.find(CourseSession.class, session.getId());
        assertNotNull(loaded);
        assertFalse(Hibernate.isInitialized(loaded.getCourse()), "Course erst bei Zugriff laden");
        assertFalse(Hibernate.isInitialized(loaded.getTrainer()), "Trainer erst bei Zugriff laden");
        assertFalse(Hibernate.isInitialized(loaded.getRoom()), "Room erst bei Zugriff laden");

        assertEquals("Yoga-Test", loaded.getCourse().getName());
        assertTrue(Hibernate.isInitialized(loaded.getCourse()));
        assertEquals(12, loaded.getMaxParticipants());
    }
}
