package at.htl.workloads.course;

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.notNullValue;


@QuarkusTest
class RoomResourceTest {

    private static String unique(String prefix) {
        return prefix + "-" + UUID.randomUUID();
    }

    private static int createRoom(String name, int capacity) {
        return given()
                .contentType(ContentType.JSON)
                .body(new CreateRoomDto(name, capacity))
                .when().post("/api/rooms")
                .then()
                .statusCode(201)
                .header("Location", notNullValue())
                .extract().path("id");
    }

    @Test
    void create_thenFindById_returnsRoom() {
        String name = unique("Yoga");
        int id = createRoom(name, 20);

        given()
                .when().get("/api/rooms/{id}", id)
                .then()
                .statusCode(200)
                .contentType(ContentType.JSON)
                .body("id", equalTo(id))
                .body("name", equalTo(name))
                .body("capacity", equalTo(20));
    }

    @Test
    void findAll_containsCreatedRoom() {
        String name = unique("Spinning");
        createRoom(name, 15);

        given()
                .when().get("/api/rooms")
                .then()
                .statusCode(200)
                .body("name", hasItem(name));
    }

    @Test
    void findById_unknownId_returns404() {
        given()
                .when().get("/api/rooms/{id}", Long.MAX_VALUE)
                .then()
                .statusCode(404)
                .contentType(ContentType.JSON)
                .body("status", equalTo(404))
                .body("message", notNullValue());
    }

    @Test
    void create_invalidInput_returns400() {
        given()
                .contentType(ContentType.JSON)
                .body(new CreateRoomDto("", 0))
                .when().post("/api/rooms")
                .then()
                .statusCode(400)
                .body("status", equalTo(400));
    }

    @Test
    void create_duplicateName_returns409() {
        String name = unique("Pilates");
        createRoom(name, 10);

        given()
                .contentType(ContentType.JSON)
                .body(new CreateRoomDto(name, 10))
                .when().post("/api/rooms")
                .then()
                .statusCode(409)
                .body("status", equalTo(409));
    }
}
