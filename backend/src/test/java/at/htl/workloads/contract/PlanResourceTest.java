package at.htl.workloads.contract;

import at.htl.model.contract.Contract;
import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.Map;
import java.util.UUID;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.notNullValue;

@QuarkusTest
class PlanResourceTest {

    @Inject
    EntityManager em;

    private static String unique(String prefix) {
        return prefix + "-" + UUID.randomUUID();
    }

    private static int createPlan(String name, String price) {
        return given()
                .contentType(ContentType.JSON)
                .body(Map.of("name", name, "monthlyPrice", price, "description", "Test"))
                .when().post("/api/plans")
                .then()
                .statusCode(201)
                .header("Location", notNullValue())
                .extract().path("id");
    }

    private static int createMember() {
        return given()
                .contentType(ContentType.JSON)
                .body(Map.of("firstName", "Paula", "lastName", "Plan",
                        "email", UUID.randomUUID() + "@test.at", "birthDate", "2000-01-01"))
                .when().post("/api/members")
                .then()
                .statusCode(201)
                .extract().path("id");
    }

    private static int createContract(int memberId, int planId, LocalDate startDate) {
        return given()
                .contentType(ContentType.JSON)
                .body(Map.of("memberId", memberId, "planId", planId, "startDate", startDate.toString()))
                .when().post("/api/contracts")
                .then()
                .statusCode(201)
                .extract().path("id");
    }

    private void endContract(int contractId, LocalDate endDate) {
        QuarkusTransaction.requiringNew().run(() -> {
            Contract contract = em.find(Contract.class, (long) contractId);
            contract.setEndDate(endDate);
        });
    }

    @Test
    void create_thenFindById_returnsPlan() {
        String name = unique("Basic");
        int id = createPlan(name, "30.00");

        given()
                .when().get("/api/plans/{id}", id)
                .then()
                .statusCode(200)
                .body("id", equalTo(id))
                .body("name", equalTo(name))
                .body("active", equalTo(true));
    }

    @Test
    void create_invalidInput_returns400() {
        given()
                .contentType(ContentType.JSON)
                .body(Map.of("name", "", "monthlyPrice", "0"))
                .when().post("/api/plans")
                .then()
                .statusCode(400)
                .body("status", equalTo(400))
                .body("message", notNullValue());
    }

    @Test
    void findById_unknownId_returns404() {
        given()
                .when().get("/api/plans/{id}", Long.MAX_VALUE)
                .then()
                .statusCode(404)
                .body("status", equalTo(404))
                .body("message", notNullValue());
    }

    @Test
    void update_unusedPlan_returns200() {
        int id = createPlan(unique("Basic"), "30.00");
        String newName = unique("Basic-neu");

        given()
                .contentType(ContentType.JSON)
                .body(Map.of("name", newName, "monthlyPrice", "35.00", "description", "geändert"))
                .when().put("/api/plans/{id}", id)
                .then()
                .statusCode(200)
                .body("name", equalTo(newName));
    }

    @Test
    void update_planUsedByActiveContract_returns409() {
        int planId = createPlan(unique("Basic"), "30.00");
        createContract(createMember(), planId, LocalDate.now().withDayOfMonth(1));

        given()
                .contentType(ContentType.JSON)
                .body(Map.of("name", unique("Basic"), "monthlyPrice", "40.00"))
                .when().put("/api/plans/{id}", planId)
                .then()
                .statusCode(409)
                .body("status", equalTo(409));
    }

    @Test
    void delete_unusedPlan_returns204_andPlanIsGone() {
        int id = createPlan(unique("Basic"), "30.00");

        given().when().delete("/api/plans/{id}", id).then().statusCode(204);
        given().when().get("/api/plans/{id}", id).then().statusCode(404);
    }

    @Test
    void delete_planUsedByActiveContract_returns409() {
        int planId = createPlan(unique("Basic"), "30.00");
        createContract(createMember(), planId, LocalDate.now().withDayOfMonth(1));

        given()
                .when().delete("/api/plans/{id}", planId)
                .then()
                .statusCode(409)
                .body("status", equalTo(409));
    }

    @Test
    void usedPlanWithoutActiveContract_updateIs409_deleteDeactivates() {
        String name = unique("Alt");
        int planId = createPlan(name, "30.00");
        LocalDate start = LocalDate.now().withDayOfMonth(1).minusMonths(3);
        int contractId = createContract(createMember(), planId, start);
        endContract(contractId, start.plusMonths(1).minusDays(1));

        given()
                .contentType(ContentType.JSON)
                .body(Map.of("name", name, "monthlyPrice", "40.00"))
                .when().put("/api/plans/{id}", planId)
                .then()
                .statusCode(409);

        given().when().delete("/api/plans/{id}", planId).then().statusCode(204);

        given()
                .when().get("/api/plans/{id}", planId)
                .then()
                .statusCode(200)
                .body("active", equalTo(false));
        given()
                .when().get("/api/plans")
                .then()
                .statusCode(200)
                .body("name", not(hasItem(name)));

        // deaktivierter Tarif kann für neue Verträge nicht gewählt werden
        given()
                .contentType(ContentType.JSON)
                .body(Map.of("memberId", createMember(), "planId", planId, "startDate", LocalDate.now().toString()))
                .when().post("/api/contracts")
                .then()
                .statusCode(409)
                .body("status", equalTo(409));
    }
}
