package io.lapassion.api;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;

import io.quarkus.test.junit.QuarkusTest;
import org.junit.jupiter.api.Test;

@QuarkusTest
class HealthResourceTest {

    @Test
    void livenessAndReadinessReturnUp() {
        given()
                .when().get("/healthz")
                .then()
                .statusCode(200)
                .body("status", equalTo("UP"))
                .body("service", equalTo("la-passion-api"));

        given()
                .when().get("/readyz")
                .then()
                .statusCode(200)
                .body("status", equalTo("UP"));
    }

    @Test
    void smallRyeHealthAndOpenApiEndpointsRespond() {
        given()
                .when().get("/q/health/live")
                .then()
                .statusCode(200)
                .body("status", equalTo("UP"));

        given()
                .when().get("/q/openapi")
                .then()
                .statusCode(200);

        given()
                .when().get("/q/metrics")
                .then()
                .statusCode(200);
    }
}
