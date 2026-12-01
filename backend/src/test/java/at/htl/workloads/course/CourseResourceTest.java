package at.htl.workloads.course;

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.UUID;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.notNullValue;

@QuarkusTest
class CourseResourceTest {

    private static Map<String, Object> course(String name, int durationMinutes) {
        return Map.of("name", name, "description", "Testkurs", "durationMinutes", durationMinutes);
    }

    @Test
    void create_thenListContainsCourse() {
        String name = "Yoga-" + UUID.randomUUID();

        given().contentType(ContentType.JSON).body(course(name, 60))
                .post("/api/courses")
                .then().statusCode(201)
                .body("id", notNullValue())
                .body("name", is(name))
                .body("durationMinutes", is(60));

        given().get("/api/courses").then().statusCode(200).body("name", hasItem(name));
    }

    @Test
    void create_duplicateName_returns409() {
        String name = "Spinning-" + UUID.randomUUID();
        given().contentType(ContentType.JSON).body(course(name, 45)).post("/api/courses").then().statusCode(201);

        given().contentType(ContentType.JSON).body(course(name, 45))
                .post("/api/courses")
                .then().statusCode(409).body("status", is(409));
    }

    @Test
    void create_invalidInput_returns400() {
        given().contentType(ContentType.JSON).body(course("", 0))
                .post("/api/courses")
                .then().statusCode(400).body("status", is(400));
    }
}
