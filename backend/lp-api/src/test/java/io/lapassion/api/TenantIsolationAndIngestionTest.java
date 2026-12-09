package io.lapassion.api;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.notNullValue;
import static org.junit.jupiter.api.Assertions.assertEquals;

import io.lapassion.domain.Tenant;
import io.lapassion.domain.TenantStatus;
import io.lapassion.domain.TenantVertical;
import io.lapassion.engine.api.TenantRepositoryPort;
import io.lapassion.persistence.TenantContext;
import io.lapassion.persistence.entity.EndUserEntity;
import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import jakarta.enterprise.context.control.ActivateRequestContext;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.transaction.Transactional;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

@QuarkusTest
class TenantIsolationAndIngestionTest {

    private static final String KEY_TENANT_A = "lp_test_a_secret_key_123";
    private static final String KEY_TENANT_B = "lp_test_b_secret_key_456";
    private static final String KEY_SUSPENDED = "lp_test_suspended_key_789";

    @Inject TenantRepositoryPort tenantRepository;
    @Inject TenantContext tenantContext;
    @Inject EntityManager entityManager;

    private Tenant tenantA;
    private Tenant tenantB;
    private UUID tenantAId;
    private UUID tenantBId;

    @BeforeEach
    @Transactional
    void resetAndSeedTenants() {
        entityManager.createNativeQuery(
                        "TRUNCATE TABLE feedback_events, user_cluster_profiles, behavioral_events, catalog_items, end_users, tenant_api_keys, tenants CASCADE")
                .executeUpdate();

        tenantAId = UUID.randomUUID();
        tenantBId = UUID.randomUUID();
        UUID suspendedId = UUID.randomUUID();

        tenantA =
                tenantRepository.provisionTenant(
                        new Tenant(
                                tenantAId,
                                "tenant-alpha",
                                "Alpha Mobility",
                                TenantVertical.MOBILITY,
                                TenantStatus.ACTIVE,
                                90,
                                Instant.now()),
                        KEY_TENANT_A,
                        "alpha-primary");

        tenantB =
                tenantRepository.provisionTenant(
                        new Tenant(
                                tenantBId,
                                "tenant-beta",
                                "Beta Commerce",
                                TenantVertical.RETAIL,
                                TenantStatus.ACTIVE,
                                90,
                                Instant.now()),
                        KEY_TENANT_B,
                        "beta-primary");

        tenantRepository.provisionTenant(
                new Tenant(
                        suspendedId,
                        "tenant-suspended",
                        "Suspended Org",
                        TenantVertical.GENERIC,
                        TenantStatus.SUSPENDED,
                        90,
                        Instant.now()),
                KEY_SUSPENDED,
                "suspended-key");
    }

    @Test
    void enforcesApiKeyAuthenticationAndRequestCorrelation() {
        given()
                .header("X-Request-Id", "req-unauth-01")
                .when()
                .get("/v1/users")
                .then()
                .statusCode(401)
                .header("X-Request-Id", equalTo("req-unauth-01"))
                .body("error.code", equalTo("UNAUTHORIZED"))
                .body("error.request_id", equalTo("req-unauth-01"));

        given()
                .header("X-API-Key", "lp_unknown_key")
                .when()
                .get("/v1/items")
                .then()
                .statusCode(401)
                .header("X-Request-Id", notNullValue())
                .body("error.code", equalTo("UNAUTHORIZED"));

        given()
                .header("X-API-Key", KEY_SUSPENDED)
                .when()
                .get("/v1/users")
                .then()
                .statusCode(403)
                .body("error.code", equalTo("FORBIDDEN"));
    }

    @Test
    void isolatesUsersAndCatalogAcrossTenantsAndValidatesWgs84Coords() {
        // Tenant A creates user via X-API-Key -> 201, then updates -> 200
        given()
                .header("X-API-Key", KEY_TENANT_A)
                .contentType(ContentType.JSON)
                .body(
                        Map.of(
                                "external_user_id", "usr-shared-01",
                                "display_label", "Passenger One",
                                "default_timezone", "America/Manaus"))
                .when()
                .post("/v1/users")
                .then()
                .statusCode(201)
                .body("external_user_id", equalTo("usr-shared-01"))
                .body("default_timezone", equalTo("America/Manaus"));

        given()
                .header("Authorization", "Bearer " + KEY_TENANT_A)
                .contentType(ContentType.JSON)
                .body(
                        Map.of(
                                "external_user_id", "usr-shared-01",
                                "display_label", "Passenger One Updated"))
                .when()
                .post("/v1/users")
                .then()
                .statusCode(200)
                .body("display_label", equalTo("Passenger One Updated"));

        // Tenant A sees its own user via GET /v1/users and GET /v1/users/{id}
        given()
                .header("X-API-Key", KEY_TENANT_A)
                .when()
                .get("/v1/users/usr-shared-01")
                .then()
                .statusCode(200)
                .body("display_label", equalTo("Passenger One Updated"));

        given()
                .header("X-API-Key", KEY_TENANT_A)
                .when()
                .get("/v1/users")
                .then()
                .statusCode(200)
                .body("total", equalTo(1))
                .body("items", hasSize(1));

        // Tenant B cannot see Tenant A's user
        given()
                .header("X-API-Key", KEY_TENANT_B)
                .when()
                .get("/v1/users/usr-shared-01")
                .then()
                .statusCode(404)
                .body("error.code", equalTo("NOT_FOUND"));

        given()
                .header("X-API-Key", KEY_TENANT_B)
                .when()
                .get("/v1/users")
                .then()
                .statusCode(200)
                .body("total", equalTo(0))
                .body("items", hasSize(0));

        // Tenant A upserts catalog item with Manaus WGS84 decimal coords
        String itemId =
                given()
                        .header("X-API-Key", KEY_TENANT_A)
                        .contentType(ContentType.JSON)
                        .body(
                                Map.of(
                                        "external_item_id", "ufam-campus",
                                        "name", "UFAM Setor Norte",
                                        "category", "education",
                                        "location", Map.of("lat", -3.08941, "lon", -59.96452),
                                        "attributes", Map.of("city", "Manaus")))
                        .when()
                        .post("/v1/items")
                        .then()
                        .statusCode(201)
                        .body("name", equalTo("UFAM Setor Norte"))
                        .body("location.lat", equalTo(-3.08941f))
                        .body("location.lon", equalTo(-59.96452f))
                        .extract()
                        .path("item_id");

        // Tenant B sees 0 items and cannot ingest an event referencing Tenant A's itemId
        given()
                .header("X-API-Key", KEY_TENANT_B)
                .when()
                .get("/v1/items")
                .then()
                .statusCode(200)
                .body("total", equalTo(0));

        given()
                .header("X-API-Key", KEY_TENANT_B)
                .contentType(ContentType.JSON)
                .body(
                        Map.of(
                                "external_user_id", "usr-b-1",
                                "event_type", "destination_selected",
                                "item_id", itemId,
                                "context", Map.of("occurred_at", "2026-06-15T12:00:00Z")))
                .when()
                .post("/v1/events")
                .then()
                .statusCode(404)
                .body("error.code", equalTo("NOT_FOUND"));

        // Invalid WGS84 coordinate triggers INVALID_COORDINATES (400)
        given()
                .header("X-API-Key", KEY_TENANT_A)
                .contentType(ContentType.JSON)
                .body(
                        Map.of(
                                "name", "Broken Place",
                                "location", Map.of("lat", 95.0, "lon", -59.97942)))
                .when()
                .post("/v1/items")
                .then()
                .statusCode(400)
                .body("error.code", equalTo("INVALID_COORDINATES"));

        // Category filter and pagination bounds work cleanly
        given()
                .header("X-API-Key", KEY_TENANT_A)
                .queryParam("category", "education")
                .queryParam("limit", 10)
                .queryParam("offset", 0)
                .when()
                .get("/v1/items")
                .then()
                .statusCode(200)
                .body("total", equalTo(1))
                .body("items[0].external_item_id", equalTo("ufam-campus"));

        given()
                .header("X-API-Key", KEY_TENANT_A)
                .queryParam("limit", 500)
                .when()
                .get("/v1/users")
                .then()
                .statusCode(400)
                .body("error.code", equalTo("VALIDATION_ERROR"));

        // Event without item_id or inline item returns 400 VALIDATION_ERROR
        given()
                .header("X-API-Key", KEY_TENANT_A)
                .contentType(ContentType.JSON)
                .body(
                        Map.of(
                                "external_user_id", "usr-shared-01",
                                "event_type", "destination_selected",
                                "context", Map.of("occurred_at", "2026-06-15T12:00:00Z")))
                .when()
                .post("/v1/events")
                .then()
                .statusCode(400)
                .body("error.code", equalTo("VALIDATION_ERROR"));
    }

    @Test
    void ingestsIdempotentEventsBatchAndCascadesLgpdDeletion() {
        Map<String, Object> inlineEvent =
                Map.of(
                        "idempotency_key", "ride-001",
                        "external_user_id", "driver-ana",
                        "event_type", "destination_selected",
                        "item",
                                Map.of(
                                        "external_item_id", "teatro-amazonas",
                                        "name", "Teatro Amazonas",
                                        "category", "landmark",
                                        "location", Map.of("lat", -3.13029, "lon", -60.02342)),
                        "context",
                                Map.of(
                                        "occurred_at", "2026-06-15T12:15:00Z",
                                        "timezone", "America/Manaus",
                                        "origin", Map.of("lat", -3.13421, "lon", -59.97942)),
                        "weight", 2.5);

        String firstEventId =
                given()
                        .header("X-API-Key", KEY_TENANT_A)
                        .contentType(ContentType.JSON)
                        .body(inlineEvent)
                        .when()
                        .post("/v1/events")
                        .then()
                        .statusCode(201)
                        .body("deduplicated", equalTo(false))
                        .extract()
                        .path("event_id");

        // Replay exact same idempotency key for Tenant A -> 200 OK, deduplicated = true, same event_id
        given()
                .header("X-API-Key", KEY_TENANT_A)
                .contentType(ContentType.JSON)
                .body(inlineEvent)
                .when()
                .post("/v1/events")
                .then()
                .statusCode(200)
                .body("deduplicated", equalTo(true))
                .body("event_id", equalTo(firstEventId));

        // Same idempotency key in Tenant B is isolated and inserted -> 201 Created
        given()
                .header("X-API-Key", KEY_TENANT_B)
                .contentType(ContentType.JSON)
                .body(inlineEvent)
                .when()
                .post("/v1/events")
                .then()
                .statusCode(201)
                .body("deduplicated", equalTo(false));

        // Batch ingestion mixing 1 duplicate + 2 new events for Tenant A
        given()
                .header("X-API-Key", KEY_TENANT_A)
                .contentType(ContentType.JSON)
                .body(
                        Map.of(
                                "events",
                                List.of(
                                        inlineEvent,
                                        Map.of(
                                                "idempotency_key", "ride-002",
                                                "external_user_id", "driver-ana",
                                                "event_type", "trip_completed",
                                                "item",
                                                        Map.of(
                                                                "external_item_id", "ponta-negra",
                                                                "name", "Praia da Ponta Negra",
                                                                "category", "leisure",
                                                                "location",
                                                                        Map.of(
                                                                                "lat", -3.06639,
                                                                                "lon", -60.10514)),
                                                "context",
                                                        Map.of(
                                                                "occurred_at",
                                                                "2026-06-15T22:10:00Z")),
                                        Map.of(
                                                "idempotency_key", "ride-003",
                                                "external_user_id", "driver-ana",
                                                "event_type", "action_triggered",
                                                "item",
                                                        Map.of(
                                                                "external_item_id", "ponta-negra",
                                                                "name", "Praia da Ponta Negra"),
                                                "context",
                                                        Map.of(
                                                                "occurred_at",
                                                                "2026-06-16T10:00:00Z")))))
                .when()
                .post("/v1/events/batch")
                .then()
                .statusCode(200)
                .body("accepted_count", equalTo(2))
                .body("deduplicated_count", equalTo(1))
                .body("results", hasSize(3));

        assertEquals(3L, countEventsInDb(tenantAId));
        assertEquals(1L, countEventsInDb(tenantBId));

        // Verify Hibernate @TenantId automatic discriminator filter without WHERE clause
        verifyHibernateTenantIdFilter(tenantA, 1L);
        verifyHibernateTenantIdFilter(tenantB, 1L);

        // LGPD cascading delete on Tenant A removes driver-ana and all events, leaving Tenant B untouched
        given()
                .header("X-API-Key", KEY_TENANT_A)
                .when()
                .delete("/v1/users/driver-ana")
                .then()
                .statusCode(204);

        given()
                .header("X-API-Key", KEY_TENANT_A)
                .when()
                .get("/v1/users/driver-ana")
                .then()
                .statusCode(404);

        assertEquals(0L, countEventsInDb(tenantAId));
        assertEquals(1L, countEventsInDb(tenantBId));
    }

    private long countEventsInDb(UUID tenantId) {
        return ((Number)
                        entityManager
                                .createNativeQuery(
                                        "SELECT COUNT(*) FROM behavioral_events WHERE tenant_id = :tenantId")
                                .setParameter("tenantId", tenantId)
                                .getSingleResult())
                .longValue();
    }

    @ActivateRequestContext
    void verifyHibernateTenantIdFilter(Tenant tenant, long expectedUsers) {
        QuarkusTransaction.requiringNew()
                .run(
                        () -> {
                            tenantContext.setActiveTenant(tenant);
                            try {
                                assertEquals(expectedUsers, EndUserEntity.count());
                            } finally {
                                tenantContext.clear();
                            }
                        });
    }
}
