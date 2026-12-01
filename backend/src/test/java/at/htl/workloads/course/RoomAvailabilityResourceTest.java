package at.htl.workloads.course;

import at.htl.model.course.Course;
import at.htl.model.course.CourseSession;
import at.htl.model.course.Room;
import at.htl.model.member.Trainer;
import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;

@QuarkusTest
class RoomAvailabilityResourceTest {

    @Inject
    EntityManager em;

    private static String unique() {
        return UUID.randomUUID().toString().substring(0, 8);
    }

    private record Rooms(long overlappingEnd, long inside, long endsAtStart, long startsAtEnd, long free, long big) {
    }

    private Rooms rooms;
    private final LocalDateTime day = LocalDate.now().plusDays(900).atStartOfDay();
    private final String start = day.withHour(10).toString();
    private final String end = day.withHour(12).toString();

    private void createRooms() {
        rooms = QuarkusTransaction.requiringNew().call(() -> {
            Room overlappingEnd = new Room("overlap-" + unique(), 20);
            Room inside = new Room("inside-" + unique(), 20);
            Room endsAtStart = new Room("before-" + unique(), 10);
            Room startsAtEnd = new Room("after-" + unique(), 10);
            Room free = new Room("free-" + unique(), 5);
            Room big = new Room("big-" + unique(), 50);
            for (Room room : new Room[]{overlappingEnd, inside, endsAtStart, startsAtEnd, free, big}) {
                em.persist(room);
            }
            Course course = new Course("C-" + unique(), null, 60);
            em.persist(course);
            Trainer trainer = new Trainer("T", "T", "t." + unique() + "@test.at", null, null);
            em.persist(trainer);
            em.persist(new CourseSession(course, trainer, overlappingEnd, day.withHour(11), day.withHour(13), 5));
            em.persist(new CourseSession(course, trainer, inside, day.withHour(10).withMinute(30), day.withHour(11), 5));
            em.persist(new CourseSession(course, trainer, endsAtStart, day.withHour(8), day.withHour(10), 5));
            em.persist(new CourseSession(course, trainer, startsAtEnd, day.withHour(12), day.withHour(14), 5));
            return new Rooms(overlappingEnd.getId(), inside.getId(), endsAtStart.getId(), startsAtEnd.getId(),
                    free.getId(), big.getId());
        });
    }

    @Test
    void busyRoomsAreMissingAndFreeRoomsAreListed() {
        createRooms();

        given().get("/api/rooms/available?start=" + start + "&end=" + end)
                .then().statusCode(200)
                .body("id", not(hasItem((int) rooms.overlappingEnd)))
                .body("id", not(hasItem((int) rooms.inside)))
                .body("id", hasItem((int) rooms.endsAtStart))
                .body("id", hasItem((int) rooms.startsAtEnd))
                .body("id", hasItem((int) rooms.free))
                .body("id", hasItem((int) rooms.big));
    }

    @Test
    void minCapacityFiltersSmallRooms() {
        createRooms();

        given().get("/api/rooms/available?start=" + start + "&end=" + end + "&minCapacity=30")
                .then().statusCode(200)
                .body("id", hasItem((int) rooms.big))
                .body("id", not(hasItem((int) rooms.free)))
                .body("id", not(hasItem((int) rooms.endsAtStart)));

        given().get("/api/rooms/available?start=" + start + "&end=" + end + "&minCapacity=0")
                .then().statusCode(200)
                .body("id", hasItem((int) rooms.free));
    }

    @Test
    void invalidParameters_return400() {
        String url = "/api/rooms/available";
        given().get(url + "?start=" + start + "&end=" + end + "&minCapacity=-1")
                .then().statusCode(400).body("status", is(400)).body("message", containsString("minCapacity"));
        given().get(url + "?start=" + start + "&end=" + start)
                .then().statusCode(400);
        given().get(url + "?start=" + end + "&end=" + start)
                .then().statusCode(400).body("message", containsString("vor end"));
        given().get(url + "?end=" + end)
                .then().statusCode(400).body("message", containsString("Pflicht"));
        given().get(url + "?start=" + start)
                .then().statusCode(400);
        given().get(url).then().statusCode(400);
        given().get(url + "?start=abc&end=" + end)
                .then().statusCode(400).body("message", containsString("start"));
        given().get(url + "?start=" + start + "&end=" + end + "&minCapacity=x")
                .then().statusCode(400);
    }
}
