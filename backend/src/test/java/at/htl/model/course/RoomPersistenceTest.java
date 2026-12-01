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

/**
 * VORLAGE Persistenztest (#4): {@code @QuarkusTest} mit direkt injiziertem {@link EntityManager},
 * <b>ohne REST-Aufruf</b>.
 * <p>
 * Nur für gezielte <b>Mapping- oder Constraint-Tests</b>, z. B. Vererbung über {@code Person} (#21),
 * Composite Key gegen Doppelbuchungen (#24), Cascade bei Zahlungen und {@code YearMonth}-Converter (#22).
 * <b>Fachliche Queries werden hier nicht getestet</b>, sondern über ihren REST-Endpoint.
 * <p>
 * Regeln:
 * <ul>
 *   <li>{@code @TestTransaction}: jeder Test läuft in einer Transaktion, die am Ende zurückgerollt wird –
 *       die Datenbank bleibt unverändert.</li>
 *   <li>Daten im Test selbst anlegen, nicht auf {@code import.sql} verlassen.</li>
 *   <li>{@code em.flush()} schickt das SQL wirklich an PostgreSQL (erst dann greifen DB-Constraints),
 *       {@code em.clear()} leert den Persistence Context, damit {@code em.find(...)} neu aus der
 *       Datenbank lädt und nicht das Objekt aus dem Cache zurückgibt.</li>
 *   <li>Constraint-Test: {@code persist(...)} <b>und</b> {@code flush()} gemeinsam in {@code assertThrows(PersistenceException.class, ...)}
 *       packen. Bei {@code IDENTITY}-IDs schickt Hibernate das INSERT schon beim {@code persist()} an die Datenbank,
 *       der Fehler kommt also dort und nicht erst beim {@code flush()}. Die eigentliche Ursache ist eine
 *       {@code org.hibernate.exception.ConstraintViolationException} (siehe Beispiel unten).
 *       Danach <b>{@code em.clear()}</b> aufrufen: {@code @TestTransaction} macht vor dem Rollback noch ein
 *       {@code flush()}, und der fehlgeschlagene Datensatz würde sonst einen zweiten Fehler auslösen.</li>
 * </ul>
 */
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
