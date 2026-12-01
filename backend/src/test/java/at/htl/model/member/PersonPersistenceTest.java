package at.htl.model.member;

import io.quarkus.test.TestTransaction;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceException;
import org.hibernate.exception.ConstraintViolationException;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;


@QuarkusTest
class PersonPersistenceTest {

    @Inject
    EntityManager em;

    @Test
    @TestTransaction
    void personQuery_returnsMemberAndTrainerWithCorrectSubtype() {
        Member member = new Member("Mia", "Mitglied", "vererbung-member@test.at",
                LocalDate.of(2000, 1, 1), "M-TEST-1", LocalDate.now());
        Trainer trainer = new Trainer("Theo", "Trainer", "vererbung-trainer@test.at",
                LocalDate.of(1990, 1, 1), "Yoga");
        em.persist(member);
        em.persist(trainer);
        em.flush();
        em.clear();

        List<Person> persons = em.createQuery(
                        "SELECT p FROM Person p WHERE p.email IN :emails ORDER BY p.email", Person.class)
                .setParameter("emails", List.of("vererbung-member@test.at", "vererbung-trainer@test.at"))
                .getResultList();

        assertEquals(2, persons.size());
        Member loadedMember = assertInstanceOf(Member.class, persons.get(0));
        Trainer loadedTrainer = assertInstanceOf(Trainer.class, persons.get(1));
        assertEquals("M-TEST-1", loadedMember.getMemberNumber());
        assertEquals("Yoga", loadedTrainer.getSpecialization());
    }

    @Test
    @TestTransaction
    void joinedInheritance_memberAndTrainerShareIdsFromPerson() {
        Member member = new Member("Mia", "Mitglied", "ids-member@test.at",
                null, "M-TEST-2", LocalDate.now());
        Trainer trainer = new Trainer("Theo", "Trainer", "ids-trainer@test.at", null, null);
        em.persist(member);
        em.persist(trainer);
        em.flush();

        assertNotNull(member.getId());
        assertNotNull(trainer.getId());
        // Bei JOINED hat jede Person genau eine ID aus der Tabelle person
        assertEquals(member, em.find(Person.class, member.getId()));
        assertEquals(trainer, em.find(Person.class, trainer.getId()));
    }

    @Test
    @TestTransaction
    void duplicateEmail_memberAndTrainer_violatesUniqueConstraint() {
        em.persist(new Member("Mia", "Mitglied", "doppelt@test.at", null, "M-TEST-3", LocalDate.now()));
        em.flush();

        // Die E-Mail liegt in person, deshalb darf auch ein Trainer sie nicht nochmal haben
        PersistenceException e = assertThrows(PersistenceException.class, () -> {
            em.persist(new Trainer("Theo", "Trainer", "doppelt@test.at", null, null));
            em.flush();
        });
        assertInstanceOf(ConstraintViolationException.class, e.getCause());

        em.clear();
    }
}
