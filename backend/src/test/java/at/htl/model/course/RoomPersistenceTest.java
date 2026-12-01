package at.htl.model.course;

import io.quarkus.test.TestTransaction;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceException;
import org.hibernate.exception.ConstraintViolationException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;


@QuarkusTest
class RoomPersistenceTest {

    @Inject
    EntityManager em;

    @Test
    @TestTransaction
    void persist_generatesIdAndMapsAllFields() {
        Room room = new Room("Mapping-Test-Raum", 25);

        em.persist(room);
        em.flush();
        em.clear();

        assertNotNull(room.getId(), "IDENTITY-ID wird beim Einfügen vergeben");
        Room loaded = em.find(Room.class, room.getId());
        assertNotSame(room, loaded, "nach em.clear() kommt ein neu geladenes Objekt");
        assertEquals("Mapping-Test-Raum", loaded.getName());
        assertEquals(25, loaded.getCapacity());
    }

    @Test
    @TestTransaction
    void duplicateName_violatesUniqueConstraint() {
        em.persist(new Room("Constraint-Test-Raum", 10));
        em.flush();

        // Die Datenbank selbst lehnt den doppelten Namen ab – auch ohne die Prüfung im Service
        PersistenceException e = assertThrows(PersistenceException.class, () -> {
            em.persist(new Room("Constraint-Test-Raum", 12));
            em.flush();
        });
        ConstraintViolationException violation = assertInstanceOf(ConstraintViolationException.class, e.getCause());
        assertEquals("room_name_key", violation.getConstraintName());

        em.clear(); // fehlgeschlagenen Datensatz verwerfen, sonst scheitert der Rollback von @TestTransaction
    }
}
