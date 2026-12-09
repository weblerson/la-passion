package io.lapassion.engine.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.lapassion.domain.BehavioralEvent;
import io.lapassion.domain.CatalogItem;
import io.lapassion.domain.ConfidenceLevel;
import io.lapassion.domain.EventType;
import io.lapassion.domain.GeoPoint;
import io.lapassion.domain.RecommendationResult;
import io.lapassion.domain.RecommendationStrategy;
import io.lapassion.domain.RequestContext;
import io.lapassion.domain.ScoredRecommendation;
import io.lapassion.domain.TenantIsolationViolationException;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/**
 * Shared contract test suite every ScoringEngine implementation MUST pass.
 * Enforces all behavioral invariants from .kb/contracts/scoring-engine-port-contract.md.
 */
public abstract class ScoringEngineContractTest {

    protected abstract ScoringEngine engine();

    @Test
    void handlesEmptyColdStartWithoutExceptions() {
        UUID tenantId = UUID.randomUUID();
        RecommendationQuery query = new RecommendationQuery(
                tenantId,
                "new_user",
                5,
                new RequestContext(Instant.parse("2026-12-09T11:30:00Z"), "America/Manaus", null, null, "rides", null));

        RecommendationResult result = engine().recommend(
                query,
                new UserHistorySnapshot(tenantId, "new_user", "America/Manaus", List.of(), Map.of()),
                new TenantCohortSnapshot(tenantId, List.of()));

        assertThat(result.recommendations()).isEmpty();
        assertThat(result.strategy()).isEqualTo(RecommendationStrategy.FALLBACK_POPULAR);
    }

    @Test
    void degradesGracefullyToTenantPopularItemsOnNewUser() {
        UUID tenantId = UUID.randomUUID();
        CatalogItem fmm = new CatalogItem(
                UUID.randomUUID(),
                tenantId,
                "place_fmm",
                "Fundacao Matias Machline",
                "Distrito Industrial",
                "education",
                new GeoPoint(-3.13421, -59.97942),
                Map.of());
        CatalogItem studio5 = new CatalogItem(
                UUID.randomUUID(),
                tenantId,
                "place_studio5",
                "Studio 5 Shopping",
                "Distrito Industrial",
                "shopping",
                new GeoPoint(-3.12801, -59.98255),
                Map.of());

        RecommendationQuery query = new RecommendationQuery(
                tenantId,
                "brand_new",
                1,
                new RequestContext(Instant.parse("2026-12-09T11:30:00Z"), "America/Manaus", null, null, "rides", null));

        RecommendationResult result = engine().recommend(
                query,
                new UserHistorySnapshot(tenantId, "brand_new", "America/Manaus", List.of(), Map.of()),
                new TenantCohortSnapshot(tenantId, List.of(fmm, studio5)));

        assertThat(result.recommendations()).hasSize(1);
        assertThat(result.strategy()).isEqualTo(RecommendationStrategy.FALLBACK_POPULAR);
        assertThat(result.recommendations().getFirst().confidence()).isEqualTo(ConfidenceLevel.LOW);
        assertThat(result.recommendations().getFirst().score()).isBetween(0.0, 1.0);
    }

    @Test
    void enforcesStrictTenantIsolationFence() {
        UUID tenantA = UUID.randomUUID();
        UUID tenantB = UUID.randomUUID();
        RecommendationQuery query = new RecommendationQuery(
                tenantA,
                "user_1",
                5,
                new RequestContext(Instant.parse("2026-12-09T11:30:00Z"), "UTC", null, null, null, null));

        assertThatThrownBy(() -> engine().recommend(
                query,
                new UserHistorySnapshot(tenantB, "user_1", "UTC", List.of(), Map.of()),
                new TenantCohortSnapshot(tenantA, List.of())))
                .isInstanceOf(TenantIsolationViolationException.class);
    }

    @Test
    void respectsCyclicalMidnightContinuityTopKAndDeterminism() {
        UUID tenantId = UUID.randomUUID();
        UUID latePlaceId = UUID.randomUUID();
        UUID noonPlaceId = UUID.randomUUID();

        CatalogItem latePlace = new CatalogItem(
                latePlaceId, tenantId, "home", "Home", "Manaus", "home", new GeoPoint(-3.09145, -60.02310), Map.of());
        CatalogItem noonPlace = new CatalogItem(
                noonPlaceId, tenantId, "lunch", "Lunch", "Centro", "food", new GeoPoint(-3.11900, -60.02170), Map.of());

        List<BehavioralEvent> events = List.of(
                new BehavioralEvent(
                        UUID.randomUUID(),
                        tenantId,
                        "shift_worker",
                        "k1",
                        EventType.DESTINATION_SELECTED,
                        latePlaceId,
                        new RequestContext(Instant.parse("2026-12-08T03:55:00Z"), "America/Manaus", null, null, "rides", null), // 23:55 local
                        1.0),
                new BehavioralEvent(
                        UUID.randomUUID(),
                        tenantId,
                        "shift_worker",
                        "k2",
                        EventType.DESTINATION_SELECTED,
                        noonPlaceId,
                        new RequestContext(Instant.parse("2026-12-08T16:00:00Z"), "America/Manaus", null, null, "rides", null), // 12:00 local
                        1.0));

        // Query at 00:05 local time (2026-12-09T04:05:00Z in America/Manaus) -> 10 min from 23:55
        RecommendationQuery query = new RecommendationQuery(
                tenantId,
                "shift_worker",
                5,
                new RequestContext(Instant.parse("2026-12-09T04:05:00Z"), "America/Manaus", null, null, "rides", null));

        UserHistorySnapshot snapshot = new UserHistorySnapshot(
                tenantId,
                "shift_worker",
                "America/Manaus",
                events,
                Map.of(latePlaceId, latePlace, noonPlaceId, noonPlace));

        RecommendationResult first = engine().recommend(query, snapshot, new TenantCohortSnapshot(tenantId, List.of()));
        RecommendationResult second = engine().recommend(query, snapshot, new TenantCohortSnapshot(tenantId, List.of()));

        assertThat(first.recommendations()).isNotEmpty();
        assertThat(first.recommendations().getFirst().itemId()).isEqualTo(latePlaceId);
        assertThat(first.recommendations())
                .extracting(ScoredRecommendation::itemId)
                .doesNotHaveDuplicates();
        assertThat(first.recommendations())
                .allSatisfy(rec -> assertThat(rec.score()).isFinite().isBetween(0.0, 1.0));
        assertThat(first.recommendations())
                .extracting(ScoredRecommendation::itemId)
                .containsExactlyElementsOf(
                        second.recommendations().stream().map(ScoredRecommendation::itemId).toList());
    }
}
