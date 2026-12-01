package at.htl.workloads.course;

import at.htl.model.course.Course;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;

import java.util.List;
import java.util.Optional;

@ApplicationScoped
public class CourseRepository {

    private final EntityManager em;

    public CourseRepository(EntityManager em) {
        this.em = em;
    }

    public List<Course> findAll() {
        return em.createQuery("SELECT c FROM Course c ORDER BY c.name", Course.class)
                .getResultList();
    }

    public Optional<Course> findById(Long id) {
        return Optional.ofNullable(em.find(Course.class, id));
    }

    public boolean existsByName(String name) {
        return em.createQuery("SELECT COUNT(c) FROM Course c WHERE c.name = :name", Long.class)
                .setParameter("name", name)
                .getSingleResult() > 0;
    }

    public void persist(Course course) {
        em.persist(course);
    }
}
