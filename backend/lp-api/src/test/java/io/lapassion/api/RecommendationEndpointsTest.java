package io.lapassion.api;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.greaterThan;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.lessThan;
import static org.hamcrest.Matchers.notNullValue;

import io.lapassion.domain.Tenant;
import io.lapassion.domain.TenantStatus;
import io.lapassion.domain.TenantVertical;
import io.lapassion.engine.api.TenantRepositoryPort;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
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
class RecommendationEndpointsTest {

    private static final String KEY_A = "lp_rec_a_key_111";
    private static final String KEY_B = "lp_rec_b_key_222";

    @Inject TenantRepositoryPort tenantRepository;
    @Inject EntityManager entityManager;

    @BeforeEach
    @Transactional
    void setupTenants() {
        entityManager.createNativeQuery(
                        "TRUNCATE TABLE feedback_events, user_cluster_profiles, behavioral_events, catalog_items, end_users, tenant_api_keys, tenants CASCADE")
                .executeUpdate();

        tenantRepository.provisionTenant(
                new Tenant(
                        UUID.randomUUID(),
                        "rec-alpha",
                        "Rec Alpha",
                        TenantVertical.MOBILITY,
                        TenantStatus.ACTIVE,
                        90,
                        Instant.now()),
                KEY_A,
                "rec-a");

        tenantRepository.provisionTenant(
                new Tenant(
                        UUID.randomUUID(),
                        "rec-beta",
                        "Rec Beta",
                        TenantVertical.MOBILITY,
                        TenantStatus.ACTIVE,
                        90,
                        Instant.now()),
                KEY_B,
                "rec-b");
    }

    @Test
    void servesPersonalizedSmileRecommendationsAndClusterInspectionOverPostgis() {
        // Seed 2 catalog places for Tenant A
        String ufamId =
                given()
                        .header("X-API-Key", KEY_A)
                        .contentType(ContentType.JSON)
                        .body(
                                Map.of(
                                        "external_item_id", "ufam",
                                        "name", "UFAM Setor Norte",
                                        "category", "education",
                                        "location", Map.of("lat", -3.08941, "lon", -59.96452)))
                        .when()
                        .post("/v1/items")
                        .then()
                        .statusCode(201)
                        .extract()
                        .path("item_id");

        String pontaNegraId =
                given()
                        .header("X-API-Key", KEY_A)
                        .contentType(ContentType.JSON)
                        .body(
                                Map.of(
                                        "external_item_id", "ponta-negra",
                                        "name", "Praia da Ponta Negra",
                                        "category", "leisure",
                                        "location", Map.of("lat", -3.06639, "lon", -60.10514)))
                        .when()
                        .post("/v1/items")
                        .then()
                        .statusCode(201)
                        .extract()
                        .path("item_id");

        // 1. Cold-start query for brand-new user degrades gracefully to fallback_popular
        given()
                .header("X-API-Key", KEY_A)
                .contentType(ContentType.JSON)
                .body(
                        Map.of(
                                "external_user_id", "cold-user",
                                "top_k", 3,
                                "context",
                                        Map.of(
                                                "occurred_at", "2026-12-09T11:30:00Z",
                                                "timezone", "America/Manaus")))
                .when()
                .post("/v1/recommendations/query")
                .then()
                .statusCode(200)
                .body("strategy", equalTo("fallback_popular"))
                .body("model_version", equalTo("smile-st-cluster-v1"))
                .body("recommendations", hasSize(2));

        // 2. Ingest commuter morning trips (07:30 local = 11:30Z) and Saturday leisure (19:30 local = 23:30Z)
        given()
                .header("X-API-Key", KEY_A)
                .contentType(ContentType.JSON)
                .body(
                        Map.of(
                                "events",
                                List.of(
                                        batchEvent("c1", ufamId, "2026-12-01T11:25:00Z"),
                                        batchEvent("c2", ufamId, "2026-12-02T11:32:00Z"),
                                        batchEvent("c3", ufamId, "2026-12-03T11:40:00Z"),
                                        batchEvent("c4", ufamId, "2026-12-04T11:28:00Z"),
                                        batchEvent("w1", pontaNegraId, "2026-12-05T23:30:00Z"),
                                        batchEvent("w2", pontaNegraId, "2026-12-12T23:45:00Z"))))
                .when()
                .post("/v1/events/batch")
                .then()
                .statusCode(200)
                .body("accepted_count", equalTo(6));

        // 3. Weekday morning query -> personalized_cluster ranking UFAM #1
        given()
                .header("X-API-Key", KEY_A)
                .contentType(ContentType.JSON)
                .body(
                        Map.of(
                                "external_user_id", "commuter-br",
                                "top_k", 5,
                                "context",
                                        Map.of(
                                                "occurred_at", "2026-12-14T11:35:00Z",
                                                "timezone", "America/Manaus",
                                                "origin",
                                                        Map.of("lat", -3.11000, "lon", -60.01000))))
                .when()
                .post("/v1/recommendations/query")
                .then()
                .statusCode(200)
                .body("strategy", equalTo("personalized_cluster"))
                .body("recommendations[0].item_id", equalTo(ufamId))
                .body("recommendations[0].confidence", equalTo("high"))
                .body("recommendations[0].reason_codes", hasItem("cluster_routine_match"));

        // 4. Saturday evening query -> Ponta Negra shifts to #1
        given()
                .header("X-API-Key", KEY_A)
                .contentType(ContentType.JSON)
                .body(
                        Map.of(
                                "external_user_id", "commuter-br",
                                "top_k", 5,
                                "context",
                                        Map.of(
                                                "occurred_at", "2026-12-19T23:40:00Z",
                                                "timezone", "America/Manaus")))
                .when()
                .post("/v1/recommendations/query")
                .then()
                .statusCode(200)
                .body("recommendations[0].item_id", equalTo(pontaNegraId));

        // 5. Inspect discovered SMILE clusters for Tenant A -> 2 clusters; Tenant B -> 404
        given()
                .header("X-API-Key", KEY_A)
                .when()
                .get("/v1/users/commuter-br/clusters")
                .then()
                .statusCode(200)
                .body("external_user_id", equalTo("commuter-br"))
                .body("model_version", equalTo("smile-st-cluster-v1"))
                .body("clusters", hasSize(2))
                .body("clusters[0].event_count", greaterThanOrEqualTo(2))
                .body("clusters[0].centroid", notNullValue());

        given()
                .header("X-API-Key", KEY_B)
                .when()
                .get("/v1/users/commuter-br/clusters")
                .then()
                .statusCode(404)
                .body("error.code", equalTo("NOT_FOUND"));

        // 6. Closed-loop feedback ingestion + tenant-scoped online metrics summary
        String recId =
                given()
                        .header("X-API-Key", KEY_A)
                        .contentType(ContentType.JSON)
                        .body(
                                Map.of(
                                        "external_user_id", "commuter-br",
                                        "top_k", 5,
                                        "context",
                                                Map.of(
                                                        "occurred_at", "2026-12-14T11:35:00Z",
                                                        "timezone", "America/Manaus")))
                        .when()
                        .post("/v1/recommendations/query")
                        .then()
                        .statusCode(200)
                        .extract()
                        .path("recommendation_id");

        String nowIso = Instant.now().toString();
        given()
                .header("X-API-Key", KEY_A)
                .contentType(ContentType.JSON)
                .body(
                        Map.of(
                                "recommendation_id", recId,
                                "external_user_id", "commuter-br",
                                "item_id", ufamId,
                                "rank_position", 1,
                                "outcome", "impression",
                                "occurred_at", nowIso))
                .when()
                .post("/v1/feedback")
                .then()
                .statusCode(201)
                .body("feedback_id", notNullValue());

        given()
                .header("X-API-Key", KEY_A)
                .contentType(ContentType.JSON)
                .body(
                        Map.of(
                                "recommendation_id", recId,
                                "external_user_id", "commuter-br",
                                "item_id", ufamId,
                                "rank_position", 1,
                                "outcome", "accepted",
                                "occurred_at", nowIso))
                .when()
                .post("/v1/feedback")
                .then()
                .statusCode(201)
                .body("feedback_id", notNullValue());

        given()
                .header("X-API-Key", KEY_A)
                .when()
                .get("/v1/metrics/summary?window_hours=24")
                .then()
                .statusCode(200)
                .body("impressions", equalTo(1))
                .body("accepted_count", equalTo(1))
                .body("acceptance_rate_at_1", equalTo(1.0F))
                .body("acceptance_rate_at_k", equalTo(1.0F))
                .body("cache_hit_ratio", greaterThan(0.0F))
                .body("latency_p50_ms", lessThan(25.0F))
                .body("total_queries", greaterThanOrEqualTo(4));

        // 7. FeedbackAdjuster cooldown: dismissing #1 (UFAM) demotes it on the next query
        given()
                .header("X-API-Key", KEY_A)
                .contentType(ContentType.JSON)
                .body(
                        Map.of(
                                "recommendation_id", recId,
                                "external_user_id", "commuter-br",
                                "item_id", ufamId,
                                "rank_position", 1,
                                "outcome", "dismissed",
                                "occurred_at", "2026-12-14T11:36:00Z"))
                .when()
                .post("/v1/feedback")
                .then()
                .statusCode(201);

        given()
                .header("X-API-Key", KEY_A)
                .contentType(ContentType.JSON)
                .body(
                        Map.of(
                                "external_user_id", "commuter-br",
                                "top_k", 5,
                                "context",
                                        Map.of(
                                                "occurred_at", "2026-12-14T11:37:00Z",
                                                "timezone", "America/Manaus")))
                .when()
                .post("/v1/recommendations/query")
                .then()
                .statusCode(200)
                .body("recommendations[0].item_id", equalTo(pontaNegraId))
                .body("recommendations[1].item_id", equalTo(ufamId))
                .body("recommendations[1].reason_codes", hasItem("feedback_dismiss_cooldown"));

        // Tenant B sees isolated zero metrics
        given()
                .header("X-API-Key", KEY_B)
                .when()
                .get("/v1/metrics/summary?window_hours=24")
                .then()
                .statusCode(200)
                .body("total_queries", equalTo(0))
                .body("accepted_count", equalTo(0));
    }

    private static Map<String, Object> batchEvent(String key, String itemId, String isoUtc) {
        return Map.of(
                "idempotency_key", key,
                "external_user_id", "commuter-br",
                "event_type", "destination_selected",
                "item_id", itemId,
                "context",
                        Map.of(
                                "occurred_at", isoUtc,
                                "timezone", "America/Manaus"));
    }
}
