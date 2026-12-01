package at.htl.workloads.stats;

import at.htl.model.course.Course;
import at.htl.model.course.CourseSession;
import at.htl.model.course.Room;
import at.htl.model.enrollment.Enrollment;
import at.htl.model.member.Member;
import at.htl.model.member.Trainer;
import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.response.ValidatableResponse;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;

@QuarkusTest
class StatsResourceTest {

    @Inject
    EntityManager em;

    private long session0of3;
    private long session1of3;
    private long session2of3;
    private long session3of3;
    private long session1of8;
    private String courseName;

    @BeforeEach
    void createData() {
        QuarkusTransaction.requiringNew().run(() -> {
            String id = UUID.randomUUID().toString();
            courseName = "Yoga-" + id;
            Course yoga = new Course(courseName, "Test", 60);
            Course spinning = new Course("Spinning-" + id, "Test", 45);
            Trainer trainer = new Trainer("Sam", "Stats", "trainer-" + id + "@test.at", LocalDate.of(1990, 1, 1), "Yoga");
            Room room = new Room("Stats-Raum-" + id, 20);
            em.persist(yoga);
            em.persist(spinning);
            em.persist(trainer);
            em.persist(room);

            List<Member> members = new ArrayList<>();
            for (int i = 0; i < 3; i++) {
                Member member = new Member("Mia", "Member" + i, "member-" + i + "-" + id + "@test.at",
                        LocalDate.of(2000, 1, 1), "S-" + i + "-" + id, LocalDate.of(2026, 1, 1));
                em.persist(member);
                members.add(member);
            }

            LocalDateTime base = LocalDateTime.of(2027, 1, 4, 8, 0);
            session0of3 = session(yoga, trainer, room, base, 3, members, 0);
            session1of3 = session(yoga, trainer, room, base.plusDays(1), 3, members, 1);
            session2of3 = session(yoga, trainer, room, base.plusDays(2), 3, members, 2);
            session3of3 = session(spinning, trainer, room, base.plusDays(3), 3, members, 3);
            session1of8 = session(spinning, trainer, room, base.plusDays(4), 8, members, 1);
        });
    }

    private long session(Course course, Trainer trainer, Room room, LocalDateTime start, int max,
                         List<Member> members, int enrollments) {
        CourseSession session = new CourseSession(course, trainer, room, start, start.plusHours(1), max);
        em.persist(session);
        em.flush();
        for (int i = 0; i < enrollments; i++) {
            em.persist(new Enrollment(members.get(i), session, start.minusDays(7)));
        }
        return session.getId();
    }

    private static ValidatableResponse utilization(int min) {
        return given()
                .when().get("/api/stats/course-utilization?min=" + min)
                .then()
                .statusCode(200);
    }

    private static String row(long sessionId) {
        return "find { it.sessionId == " + sessionId + " }";
    }

    private static String count(long sessionId) {
        return "findAll { it.sessionId == " + sessionId + " }.size()";
    }

    @Test
    void minZero_containsAllSessionsOnce_withCountAndUtilization() {
        ValidatableResponse response = utilization(0);

        response.body(count(session0of3), equalTo(1))
                .body(count(session1of3), equalTo(1))
                .body(count(session2of3), equalTo(1))
                .body(count(session3of3), equalTo(1))
                .body(count(session1of8), equalTo(1));

        response.body(row(session0of3) + ".enrollmentCount", equalTo(0))
                .body(row(session0of3) + ".utilizationPercent", equalTo(0.0f))
                .body(row(session1of3) + ".enrollmentCount", equalTo(1))
                .body(row(session1of3) + ".utilizationPercent", equalTo(33.3f))
                .body(row(session2of3) + ".utilizationPercent", equalTo(66.7f))
                .body(row(session3of3) + ".enrollmentCount", equalTo(3))
                .body(row(session3of3) + ".utilizationPercent", equalTo(100.0f))
                .body(row(session1of8) + ".maxParticipants", equalTo(8))
                .body(row(session1of8) + ".utilizationPercent", equalTo(12.5f));
    }

    @Test
    void sessionsOfSameCourse_areSeparateRows() {
        utilization(0)
                .body("findAll { it.courseName == '" + courseName + "' }.size()", equalTo(3));
    }

    @Test
    void minTwo_containsOnlySessionsWithAtLeastTwoEnrollments() {
        utilization(2)
                .body(count(session0of3), equalTo(0))
                .body(count(session1of3), equalTo(0))
                .body(count(session1of8), equalTo(0))
                .body(count(session2of3), equalTo(1))
                .body(count(session3of3), equalTo(1));
    }

    @Test
    void missingOrNegativeMin_returns400() {
        given()
                .when().get("/api/stats/course-utilization")
                .then()
                .statusCode(400)
                .body("status", equalTo(400));

        given()
                .when().get("/api/stats/course-utilization?min=-1")
                .then()
                .statusCode(400)
                .body("status", equalTo(400));
    }
}
