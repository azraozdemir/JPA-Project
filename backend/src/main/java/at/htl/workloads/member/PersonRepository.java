package at.htl.workloads.member;

import at.htl.model.member.Person;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;

import java.util.Optional;

@ApplicationScoped
public class PersonRepository {

    private final EntityManager em;

    public PersonRepository(EntityManager em) {
        this.em = em;
    }

    public Optional<Person> findByEmail(String email) {
        return em.createQuery("SELECT p FROM Person p WHERE LOWER(p.email) = LOWER(:email)", Person.class)
                .setParameter("email", email)
                .setMaxResults(1)
                .getResultStream()
                .findFirst();
    }
}
