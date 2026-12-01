package at.htl.model.enrollment;

import at.htl.model.course.Course;
import at.htl.model.course.CourseSession;
import at.htl.model.course.Room;
import at.htl.model.member.Member;
import at.htl.model.member.Trainer;
import io.quarkus.test.TestTransaction;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceException;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@QuarkusTest
class EnrollmentPersistenceTest {

    @Inject
    EntityManager em;

    private Member member;
    private CourseSession session;

    private void createMemberAndSession() {
        member = new Member("Eva", "Enroll", "eva.enroll@test.at", LocalDate.of(1999, 5, 5),
                "M-ENROLL-1", LocalDate.of(2026, 1, 1));
        Trainer trainer = new Trainer("Tom", "Trainer", "tom.enroll@test.at", LocalDate.of(1985, 2, 2), "Spinning");
        Course course = new Course("Spinning-Enroll-Test", "Radfahren", 45);
        Room room = new Room("Enroll-Test-Raum", 15);
        em.persist(member);
        em.persist(trainer);
        em.persist(course);
        em.persist(room);

        LocalDateTime start = LocalDateTime.of(2026, 12, 8, 17, 0);
        session = new CourseSession(course, trainer, room, start, start.plusMinutes(45), 10);
        em.persist(session);
        em.flush();
    }

    @Test
    void schema_primaryKeyIsMemberIdAndSessionId_bothAreForeignKeys() {
        @SuppressWarnings("unchecked")
        List<String> pkColumns = em.createNativeQuery(
                        "SELECT kcu.column_name FROM information_schema.table_constraints tc " +
                        "JOIN information_schema.key_column_usage kcu " +
                        "  ON tc.constraint_name = kcu.constraint_name AND tc.table_schema = kcu.table_schema " +
                        "WHERE tc.constraint_type = 'PRIMARY KEY' " +
                        "  AND tc.table_schema = 'gymflow' AND tc.table_name = 'enrollment' " +
                        "ORDER BY kcu.column_name")
                .getResultList();
        assertEquals(List.of("member_id", "session_id"), pkColumns);

        @SuppressWarnings("unchecked")
        List<String> fkColumns = em.createNativeQuery(
                        "SELECT kcu.column_name FROM information_schema.table_constraints tc " +
                        "JOIN information_schema.key_column_usage kcu " +
                        "  ON tc.constraint_name = kcu.constraint_name AND tc.table_schema = kcu.table_schema " +
                        "WHERE tc.constraint_type = 'FOREIGN KEY' " +
                        "  AND tc.table_schema = 'gymflow' AND tc.table_name = 'enrollment' " +
                        "ORDER BY kcu.column_name")
                .getResultList();
        assertEquals(List.of("member_id", "session_id"), fkColumns);
    }

    @Test
    @TestTransaction
    void persist_storesEnrollmentWithCompositeKey() {
        createMemberAndSession();
        em.persist(new Enrollment(member, session, LocalDateTime.of(2026, 12, 1, 10, 0)));
        em.flush();
        em.clear();

        Enrollment loaded = em.find(Enrollment.class, new EnrollmentId(member.getId(), session.getId()));
        assertNotNull(loaded);
        assertEquals(member.getId(), loaded.getMember().getId());
        assertEquals(session.getId(), loaded.getSession().getId());
        assertEquals(LocalDateTime.of(2026, 12, 1, 10, 0), loaded.getEnrolledAt());
    }

    @Test
    @TestTransaction
    void secondPersistWithSameKey_isRejectedByDatabase() {
        createMemberAndSession();
        em.persist(new Enrollment(member, session, LocalDateTime.of(2026, 12, 1, 10, 0)));
        em.flush();
        em.clear(); // ohne clear würde schon Hibernate ablehnen – wir wollen den DB-Constraint prüfen

        Member sameMember = em.find(Member.class, member.getId());
        CourseSession sameSession = em.find(CourseSession.class, session.getId());
        PersistenceException e = assertThrows(PersistenceException.class, () -> {
            em.persist(new Enrollment(sameMember, sameSession, LocalDateTime.of(2026, 12, 2, 11, 0)));
            em.flush();
        });
        assertTrue(isConstraintViolation(e), "Primärschlüssel (member_id, session_id) verhindert die Doppelbuchung");

        em.clear(); // fehlgeschlagenen Datensatz verwerfen, sonst scheitert der Rollback von @TestTransaction
    }

    @Test
    void enrollmentId_equalsAndHashCode_useBothValues() {
        EnrollmentId a = new EnrollmentId(1L, 2L);
        EnrollmentId b = new EnrollmentId(1L, 2L);
        EnrollmentId c = new EnrollmentId(1L, 3L);

        assertEquals(a, b);
        assertEquals(a.hashCode(), b.hashCode());
        assertNotEquals(a, c);
    }

    /** Sucht in der Exception und ihren Causes nach einer Constraint-Verletzung der Datenbank. */
    private boolean isConstraintViolation(Throwable e) {
        Throwable current = e;
        while (current != null) {
            if (current instanceof org.hibernate.exception.ConstraintViolationException) {
                return true;
            }
            current = current.getCause();
        }
        return false;
    }
}
