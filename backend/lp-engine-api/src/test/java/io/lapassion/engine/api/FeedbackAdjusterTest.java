package io.lapassion.engine.api;

import static org.assertj.core.api.Assertions.assertThat;

import io.lapassion.domain.CatalogItem;
import io.lapassion.domain.ConfidenceLevel;
import io.lapassion.domain.FeedbackEvent;
import io.lapassion.domain.FeedbackOutcome;
import io.lapassion.domain.GeoPoint;
import io.lapassion.domain.RecommendationResult;
import io.lapassion.domain.RecommendationStrategy;
import io.lapassion.domain.RequestContext;
import io.lapassion.domain.ScoredRecommendation;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class FeedbackAdjusterTest {

    @Test
    void appliesSessionDismissCooldownAndRecoversAfterExpiryOrLaterAccept() {
        UUID tenantId = UUID.randomUUID();
        UUID firstItemId = UUID.randomUUID();
        UUID secondItemId = UUID.randomUUID();
        Instant queryTime = Instant.parse("2026-12-09T14:00:00Z");

        ScoringEngine stubEngine =
                new ScoringEngine() {
                    @Override
                    public String engineId() {
                        return "stub-v1";
                    }

                    @Override
                    public RecommendationResult recommend(
                            RecommendationQuery query,
                            UserHistorySnapshot userSnapshot,
                            TenantCohortSnapshot tenantSnapshot) {
                        return new RecommendationResult(
                                UUID.randomUUID(),
                                RecommendationStrategy.PERSONALIZED_CLUSTER,
                                engineId(),
                                2L,
                                List.of(
                                        new ScoredRecommendation(
                                                1,
                                                firstItemId,
                                                "item-a",
                                                "Item Alpha",
                                                null,
                                                "mobility",
                                                new GeoPoint(-3.13, -59.98),
                                                0.90,
                                                ConfidenceLevel.HIGH,
                                                List.of("weekday_morning_routine")),
                                        new ScoredRecommendation(
                                                2,
                                                secondItemId,
                                                "item-b",
                                                "Item Beta",
                                                null,
                                                "mobility",
                                                new GeoPoint(-3.12, -59.99),
                                                0.55,
                                                ConfidenceLevel.MEDIUM,
                                                List.of("recent_destination"))));
                    }
                };

        FeedbackAdjuster adjuster = new FeedbackAdjuster(stubEngine);
        RecommendationQuery query =
                new RecommendationQuery(
                        tenantId,
                        "user-42",
                        5,
                        new RequestContext(queryTime, "America/Manaus", -240, null, "rides", Map.of()));
        TenantCohortSnapshot cohort = new TenantCohortSnapshot(tenantId, List.<CatalogItem>of(), List.of());

        // 1. Recent DISMISSED pushes Item Alpha below Item Beta with cooldown reason code
        FeedbackEvent recentDismiss =
                new FeedbackEvent(
                        UUID.randomUUID(),
                        tenantId,
                        UUID.randomUUID(),
                        "user-42",
                        firstItemId,
                        1,
                        FeedbackOutcome.DISMISSED,
                        queryTime.minusSeconds(300));
        RecommendationResult afterDismiss =
                adjuster.recommend(
                        query,
                        new UserHistorySnapshot(
                                tenantId, "user-42", "America/Manaus", List.of(), Map.of(), List.of(recentDismiss)),
                        cohort);

        assertThat(afterDismiss.recommendations()).hasSize(2);
        assertThat(afterDismiss.recommendations().get(0).itemId()).isEqualTo(secondItemId);
        assertThat(afterDismiss.recommendations().get(0).rank()).isEqualTo(1);
        assertThat(afterDismiss.recommendations().get(1).itemId()).isEqualTo(firstItemId);
        assertThat(afterDismiss.recommendations().get(1).rank()).isEqualTo(2);
        assertThat(afterDismiss.recommendations().get(1).score()).isEqualTo(0.225);
        assertThat(afterDismiss.recommendations().get(1).confidence()).isEqualTo(ConfidenceLevel.MEDIUM);
        assertThat(afterDismiss.recommendations().get(1).reasonCodes())
                .contains("feedback_dismiss_cooldown");

        // 2. Subsequent ACCEPTED overrides the earlier DISMISSED signal
        FeedbackEvent laterAccept =
                new FeedbackEvent(
                        UUID.randomUUID(),
                        tenantId,
                        UUID.randomUUID(),
                        "user-42",
                        firstItemId,
                        2,
                        FeedbackOutcome.ACCEPTED,
                        queryTime.minusSeconds(60));
        RecommendationResult afterAccept =
                adjuster.recommend(
                        query,
                        new UserHistorySnapshot(
                                tenantId,
                                "user-42",
                                "America/Manaus",
                                List.of(),
                                Map.of(),
                                List.of(recentDismiss, laterAccept)),
                        cohort);

        assertThat(afterAccept.recommendations().get(0).itemId()).isEqualTo(firstItemId);
        assertThat(afterAccept.recommendations().get(0).score()).isEqualTo(0.95);
        assertThat(afterAccept.recommendations().get(0).reasonCodes())
                .contains("feedback_accepted_boost");

        // 3. Stale DISMISSED outside cooldown window (e.g. 8 hours ago) does not penalize
        FeedbackEvent expiredDismiss =
                new FeedbackEvent(
                        UUID.randomUUID(),
                        tenantId,
                        UUID.randomUUID(),
                        "user-42",
                        firstItemId,
                        1,
                        FeedbackOutcome.DISMISSED,
                        queryTime.minusSeconds(8 * 3600L));
        RecommendationResult afterExpiry =
                adjuster.recommend(
                        query,
                        new UserHistorySnapshot(
                                tenantId, "user-42", "America/Manaus", List.of(), Map.of(), List.of(expiredDismiss)),
                        cohort);

        assertThat(afterExpiry.recommendations().get(0).itemId()).isEqualTo(firstItemId);
        assertThat(afterExpiry.recommendations().get(0).score()).isEqualTo(0.90);
    }
}
