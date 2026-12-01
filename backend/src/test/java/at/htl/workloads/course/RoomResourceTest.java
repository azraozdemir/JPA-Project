package at.htl.workloads.course;

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.notNullValue;

/**
 * VORLAGE Integrationstest (#4): {@code @QuarkusTest} startet die Anwendung gegen die lokale
 * PostgreSQL-Datenbank, REST Assured ruft echte Endpoints unter {@code /api/...} auf.
 * <p>
 * Hier werden <b>fachliche JPQL-Queries über ihren REST-Endpoint</b> getestet
 * (Statistiken, freie Räume, Terminliste mit freien Plätzen …) – nicht im Persistenztest.
 * <p>
 * Regeln:
 * <ul>
 *   <li>Jeder Test legt seine Daten selbst an (über die API) und verlässt sich nicht auf {@code import.sql}.</li>
 *   <li>REST-Aufrufe laufen nicht in einer Test-Transaktion, die Daten bleiben bis zum nächsten Start
 *       in der Datenbank. Deshalb <b>eindeutige Testwerte</b> verwenden ({@link #unique(String)}),
 *       damit sich Tests nicht gegenseitig stören.</li>
 *   <li>Bei Listen nicht auf eine exakte Anzahl prüfen, sondern ob die eigenen Daten enthalten sind.</li>
 *   <li>Fehlerfälle prüfen Statuscode <b>und</b> das JSON-Format {@code {status, message}}.</li>
 * </ul>
 */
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
