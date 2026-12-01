package at.htl.workloads.course;

import at.htl.model.course.Course;
import at.htl.model.course.CourseSession;
import at.htl.model.course.Room;
import at.htl.model.enrollment.Enrollment;
import at.htl.model.member.Member;
import at.htl.model.member.Trainer;
import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import io.restassured.response.ValidatableResponse;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;

@QuarkusTest
class SessionResourceTest {

    @Inject
    EntityManager em;
    @Inject
    SessionFactory sessionFactory;

    private static String unique() {
        return UUID.randomUUID().toString().substring(0, 8);
    }

    private static LocalDateTime at(int daysAhead, int hour) {
        return LocalDate.now().plusDays(800 + daysAhead).atTime(hour, 0);
    }

    private long createRoom(int capacity) {
        return QuarkusTransaction.requiringNew().call(() -> {
            Room room = new Room("R-" + unique(), capacity);
            em.persist(room);
            return room.getId();
        });
    }

    private long createTrainer(boolean active) {
        return QuarkusTransaction.requiringNew().call(() -> {
            Trainer trainer = new Trainer("Tom", "Coach", "t." + unique() + "@test.at", null, null);
            trainer.setActive(active);
            em.persist(trainer);
            return trainer.getId();
        });
    }

    private long createCourse() {
        return QuarkusTransaction.requiringNew().call(() -> {
            Course course = new Course("C-" + unique(), null, 60);
            em.persist(course);
            return course.getId();
        });
    }

    private static Map<String, Object> body(long course, long trainer, long room,
                                            LocalDateTime start, LocalDateTime end, Object maxParticipants) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("courseId", course);
        body.put("trainerId", trainer);
        body.put("roomId", room);
        body.put("startTime", start.toString());
        body.put("endTime", end.toString());
        body.put("maxParticipants", maxParticipants);
        return body;
    }

    private static ValidatableResponse post(Map<String, Object> body) {
        return given().contentType(ContentType.JSON).body(body).post("/api/sessions").then();
    }

    @Test
    void create_returnsSessionWithFreeSlots() {
        long course = createCourse();
        long trainer = createTrainer(true);
        long room = createRoom(10);

        post(body(course, trainer, room, at(0, 10), at(0, 11), 8))
                .statusCode(201)
                .body("id", is(org.hamcrest.Matchers.notNullValue()))
                .body("courseId", is((int) course))
                .body("trainerName", is("Tom Coach"))
                .body("maxParticipants", is(8))
                .body("enrolledCount", is(0))
                .body("freeSlots", is(8));
    }

    @Test
    void create_overlappingInSameRoom_returns409() {
        long course = createCourse();
        long room = createRoom(10);
        post(body(course, createTrainer(true), room, at(1, 10), at(1, 12), 5)).statusCode(201);

        post(body(course, createTrainer(true), room, at(1, 11), at(1, 13), 5))
                .statusCode(409)
                .body("status", is(409))
                .body("message", containsString("Raum"));
    }

    @Test
    void create_overlappingForSameTrainer_returns409() {
        long course = createCourse();
        long trainer = createTrainer(true);
        post(body(course, trainer, createRoom(10), at(2, 10), at(2, 12), 5)).statusCode(201);

        post(body(course, trainer, createRoom(10), at(2, 11), at(2, 13), 5))
                .statusCode(409)
                .body("message", containsString("Trainer"));
    }

    @Test
    void create_directlyAfterAnotherSession_isAllowed() {
        long course = createCourse();
        long trainer = createTrainer(true);
        long room = createRoom(10);
        post(body(course, trainer, room, at(3, 10), at(3, 11), 5)).statusCode(201);

        post(body(course, trainer, room, at(3, 11), at(3, 12), 5)).statusCode(201);
    }

    @Test
    void create_moreParticipantsThanRoomCapacity_returns409() {
        post(body(createCourse(), createTrainer(true), createRoom(10), at(4, 10), at(4, 11), 11))
                .statusCode(409)
                .body("message", containsString("Kapazität"));
    }

    @Test
    void create_inactiveTrainer_returns409() {
        post(body(createCourse(), createTrainer(false), createRoom(10), at(5, 10), at(5, 11), 5))
                .statusCode(409)
                .body("message", containsString("deaktiviert"));
    }

    @Test
    void create_invalidInput_returns400() {
        long course = createCourse();
        long trainer = createTrainer(true);
        long room = createRoom(10);

        post(body(course, trainer, room, at(6, 10), at(6, 11), 0)).statusCode(400);
        post(body(course, trainer, room, at(6, 10), at(6, 11), null)).statusCode(400);
        post(body(course, trainer, room, at(6, 11), at(6, 10), 5)).statusCode(400)
                .body("message", containsString("endTime"));
        given().contentType(ContentType.JSON).post("/api/sessions").then().statusCode(400);
    }

    @Test
    void create_unknownReferences_return404() {
        long course = createCourse();
        long trainer = createTrainer(true);
        long room = createRoom(10);

        post(body(999_999_999L, trainer, room, at(7, 10), at(7, 11), 5)).statusCode(404);
        post(body(course, 999_999_999L, room, at(7, 10), at(7, 11), 5)).statusCode(404);
        post(body(course, trainer, 999_999_999L, at(7, 10), at(7, 11), 5)).statusCode(404);
    }

    @Test
    void list_filtersByRangeAndShowsFreeSlotsWithSingleQuery() {
        long course = createCourse();
        long trainer = createTrainer(true);
        long room = createRoom(20);
        int inRange1 = post(body(course, trainer, room, at(20, 9), at(20, 10), 5)).statusCode(201).extract().path("id");
        int inRange2 = post(body(course, trainer, room, at(21, 9), at(21, 10), 3)).statusCode(201).extract().path("id");
        int outside = post(body(course, trainer, room, at(30, 9), at(30, 10), 3)).statusCode(201).extract().path("id");
        QuarkusTransaction.requiringNew().run(() -> {
            CourseSession session = em.find(CourseSession.class, (long) inRange1);
            for (int i = 0; i < 2; i++) {
                Member member = new Member("M", "M", "m." + unique() + "@test.at", null, "X-" + unique(), LocalDate.now());
                em.persist(member);
                em.persist(new Enrollment(member, session, LocalDateTime.now()));
            }
        });

        Statistics statistics = sessionFactory.getStatistics();
        statistics.setStatisticsEnabled(true);
        statistics.clear();
        given().get("/api/sessions?from={from}&to={to}",
                        LocalDate.now().plusDays(820), LocalDate.now().plusDays(821))
                .then()
                .statusCode(200)
                .body("id", contains(inRange1, inRange2))
                .body("[0].enrolledCount", is(2))
                .body("[0].freeSlots", is(3))
                .body("[1].enrolledCount", is(0))
                .body("[1].freeSlots", is(3));
        assertEquals(1, statistics.getPrepareStatementCount(), "keine zusätzliche Abfrage pro Termin");

        given().get("/api/sessions?from={from}", LocalDate.now().plusDays(830))
                .then().statusCode(200)
                .body("id", hasItem(outside))
                .body("id", not(hasItem(inRange1)));
    }

    @Test
    void list_invalidRange_returns400() {
        given().get("/api/sessions?from=2030-01-02&to=2030-01-01").then().statusCode(400).body("status", is(400));
        given().get("/api/sessions?from=abc").then().statusCode(400).body("message", containsString("from"));
    }
}
