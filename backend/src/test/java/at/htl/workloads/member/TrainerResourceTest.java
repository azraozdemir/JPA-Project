package at.htl.workloads.member;

import at.htl.model.course.Course;
import at.htl.model.course.CourseSession;
import at.htl.model.course.Room;
import at.htl.model.member.Trainer;
import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.notNullValue;

@QuarkusTest
class TrainerResourceTest {

    @Inject
    EntityManager em;

    private static String uniqueEmail() {
        return "trainer-" + UUID.randomUUID() + "@test.at";
    }

    private static Map<String, Object> trainerBody(String email, String specialization) {
        Map<String, Object> body = new HashMap<>();
        body.put("firstName", "Tara");
        body.put("lastName", "Trainer");
        body.put("email", email);
        body.put("birthDate", "1990-01-01");
        body.put("specialization", specialization);
        return body;
    }

    private static int createTrainer(String email) {
        return given()
                .contentType(ContentType.JSON)
                .body(trainerBody(email, "Yoga"))
                .when().post("/api/trainers")
                .then()
                .statusCode(201)
                .header("Location", notNullValue())
                .extract().path("id");
    }

    /** Legt einen Kurstermin für den Trainer an, in der Vergangenheit oder Zukunft. */
    private void createSession(long trainerId, LocalDateTime start) {
        QuarkusTransaction.requiringNew().run(() -> {
            String id = UUID.randomUUID().toString();
            Course course = new Course("Kurs-" + id, null, 60);
            Room room = new Room("Raum-" + id, 15);
            em.persist(course);
            em.persist(room);
            em.persist(new CourseSession(course, em.find(Trainer.class, trainerId), room,
                    start, start.plusHours(1), 10));
        });
    }

    @Test
    void create_thenFindById_returnsTrainer() {
        String email = uniqueEmail();
        int id = createTrainer(email);

        given()
                .when().get("/api/trainers/{id}", id)
                .then()
                .statusCode(200)
                .body("id", equalTo(id))
                .body("email", equalTo(email))
                .body("specialization", equalTo("Yoga"))
                .body("active", equalTo(true));
    }

    @Test
    void findAll_containsCreatedTrainer() {
        String email = uniqueEmail();
        createTrainer(email);

        given()
                .when().get("/api/trainers")
                .then()
                .statusCode(200)
                .body("email", hasItem(email));
    }

    @Test
    void update_changesSpecialization() {
        String email = uniqueEmail();
        int id = createTrainer(email);

        given()
                .contentType(ContentType.JSON)
                .body(trainerBody(email, "Pilates"))
                .when().put("/api/trainers/{id}", id)
                .then()
                .statusCode(200)
                .body("specialization", equalTo("Pilates"));
    }

    @Test
    void unknownId_returns404() {
        given()
                .when().get("/api/trainers/{id}", Long.MAX_VALUE)
                .then()
                .statusCode(404)
                .body("status", equalTo(404))
                .body("message", notNullValue());

        given()
                .when().delete("/api/trainers/{id}", Long.MAX_VALUE)
                .then()
                .statusCode(404);
    }

    @Test
    void create_invalidInput_returns400() {
        given()
                .contentType(ContentType.JSON)
                .body(trainerBody("keine-email", "Yoga"))
                .when().post("/api/trainers")
                .then()
                .statusCode(400)
                .body("status", equalTo(400));
    }

    @Test
    void create_emailOfExistingMember_returns409() {
        String email = "shared-" + UUID.randomUUID() + "@test.at";
        given()
                .contentType(ContentType.JSON)
                .body(Map.of("firstName", "Max", "lastName", "Muster", "email", email))
                .when().post("/api/members")
                .then()
                .statusCode(201);

        given()
                .contentType(ContentType.JSON)
                .body(trainerBody(email, "Yoga"))
                .when().post("/api/trainers")
                .then()
                .statusCode(409)
                .body("status", equalTo(409));
    }

    @Test
    void delete_withoutSessions_deletesTrainer() {
        int id = createTrainer(uniqueEmail());

        given().when().delete("/api/trainers/{id}", id).then().statusCode(204);

        given().when().get("/api/trainers/{id}", id).then().statusCode(404);
    }

    @Test
    void delete_withFutureSession_returns409() {
        int id = createTrainer(uniqueEmail());
        createSession(id, LocalDateTime.now().plusDays(2));

        given()
                .when().delete("/api/trainers/{id}", id)
                .then()
                .statusCode(409)
                .body("status", equalTo(409));
    }

    @Test
    void delete_withOnlyPastSessions_deactivatesTrainer() {
        String email = uniqueEmail();
        int id = createTrainer(email);
        createSession(id, LocalDateTime.now().minusDays(7));

        given().when().delete("/api/trainers/{id}", id).then().statusCode(204);

        given()
                .when().get("/api/trainers")
                .then()
                .statusCode(200)
                .body("email", not(hasItem(email)));
        given()
                .when().get("/api/trainers/{id}", id)
                .then()
                .statusCode(200)
                .body("active", equalTo(false));
    }
}
