package io.lapassion.engine.smile;

import static org.assertj.core.api.Assertions.assertThat;

import io.lapassion.domain.BehavioralEvent;
import io.lapassion.domain.CatalogItem;
import io.lapassion.domain.ConfidenceLevel;
import io.lapassion.domain.EventType;
import io.lapassion.domain.GeoPoint;
import io.lapassion.domain.RecommendationResult;
import io.lapassion.domain.RecommendationStrategy;
import io.lapassion.domain.RequestContext;
import io.lapassion.domain.ScoredRecommendation;
import io.lapassion.engine.api.ClusteringConfig;
import io.lapassion.engine.api.RecommendationQuery;
import io.lapassion.engine.api.TenantCohortSnapshot;
import io.lapassion.engine.api.UserClusterProfile;
import io.lapassion.engine.api.UserHistorySnapshot;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class SmileClusteringEngineTest {

    @Test
    void mergesNearbyGpsPinsWithin150MetersAndDiscoversRoutineClusters() {
        UUID tenantId = UUID.randomUUID();
        UUID fmmGateAId = UUID.randomUUID();
        UUID fmmGateBId = UUID.randomUUID();
        UUID pontaNegraId = UUID.randomUUID();

        // Gate A & Gate B are ~45 meters apart on the same campus -> DBSCAN coalesces them
        CatalogItem fmmGateA = new CatalogItem(
                fmmGateAId,
                tenantId,
                "fmm-a",
                "Fundacao Matias Machline - Portao A",
                "Distrito Industrial",
                "education",
                new GeoPoint(-3.13421, -59.97942),
                Map.of());
        CatalogItem fmmGateB = new CatalogItem(
                fmmGateBId,
                tenantId,
                "fmm-b",
                "Fundacao Matias Machline - Portao B",
                "Distrito Industrial",
                "education",
                new GeoPoint(-3.13455, -59.97960),
                Map.of());
        CatalogItem pontaNegra = new CatalogItem(
                pontaNegraId,
                tenantId,
                "ponta-negra",
                "Praia da Ponta Negra",
                "Zona Oeste",
                "leisure",
                new GeoPoint(-3.06639, -60.10514),
                Map.of());

        List<BehavioralEvent> events = List.of(
                // Weekday morning commutes (~07:30 Manaus = 11:30Z)
                ev(tenantId, "student", "m1", fmmGateAId, "2026-12-07T11:25:00Z"),
                ev(tenantId, "student", "m2", fmmGateBId, "2026-12-08T11:32:00Z"),
                ev(tenantId, "student", "m3", fmmGateAId, "2026-12-09T11:40:00Z"),
                ev(tenantId, "student", "m4", fmmGateAId, "2026-12-10T11:28:00Z"),
                // Saturday evening leisure (~19:30 Manaus = 23:30Z)
                ev(tenantId, "student", "w1", pontaNegraId, "2026-12-05T23:30:00Z"),
                ev(tenantId, "student", "w2", pontaNegraId, "2026-12-12T23:45:00Z"));

        Map<UUID, CatalogItem> catalog = Map.of(
                fmmGateAId, fmmGateA,
                fmmGateBId, fmmGateB,
                pontaNegraId, pontaNegra);

        SmileClusteringProvider provider = new SmileClusteringProvider();
        UserClusterProfile profile = provider.buildUserProfile(
                tenantId, "student", events, catalog, "America/Manaus", ClusteringConfig.defaults());

        assertThat(profile.clusters()).hasSize(2);
        assertThat(profile.clusters().getFirst().eventCount()).isGreaterThanOrEqualTo(2);

        SmileScoringEngine engine = new SmileScoringEngine();

        // Weekday 07:35 Manaus -> canonical FMM once (Gate B merged), high confidence
        RecommendationResult morning = engine.recommend(
                new RecommendationQuery(
                        tenantId,
                        "student",
                        5,
                        new RequestContext(
                                Instant.parse("2026-12-14T11:35:00Z"),
                                "America/Manaus",
                                null,
                                new GeoPoint(-3.11000, -60.01000),
                                "rides",
                                null)),
                new UserHistorySnapshot(tenantId, "student", "America/Manaus", events, catalog),
                new TenantCohortSnapshot(tenantId, List.of(fmmGateA, fmmGateB, pontaNegra)));

        assertThat(morning.strategy()).isEqualTo(RecommendationStrategy.PERSONALIZED_CLUSTER);
        assertThat(morning.recommendations().getFirst().confidence()).isEqualTo(ConfidenceLevel.HIGH);
        assertThat(morning.recommendations().getFirst().itemId()).isEqualTo(fmmGateAId);
        assertThat(morning.recommendations())
                .extracting(ScoredRecommendation::itemId)
                .doesNotContain(fmmGateBId);
        assertThat(morning.recommendations().getFirst().reasonCodes())
                .contains("cluster_routine_match", "spatial_cluster_anchor");

        // Saturday 19:40 Manaus -> Ponta Negra ranks #1
        RecommendationResult weekendEvening = engine.recommend(
                new RecommendationQuery(
                        tenantId,
                        "student",
                        5,
                        new RequestContext(
                                Instant.parse("2026-12-19T23:40:00Z"),
                                "America/Manaus",
                                null,
                                null,
                                "rides",
                                null)),
                new UserHistorySnapshot(tenantId, "student", "America/Manaus", events, catalog),
                new TenantCohortSnapshot(tenantId, List.of(fmmGateA, pontaNegra)));

        assertThat(weekendEvening.recommendations().getFirst().itemId()).isEqualTo(pontaNegraId);
    }

    private static BehavioralEvent ev(
            UUID tenantId, String user, String key, UUID itemId, String isoUtc) {
        return new BehavioralEvent(
                UUID.randomUUID(),
                tenantId,
                user,
                key,
                EventType.DESTINATION_SELECTED,
                itemId,
                new RequestContext(Instant.parse(isoUtc), "America/Manaus", null, null, "rides", null),
                1.0);
    }
}
