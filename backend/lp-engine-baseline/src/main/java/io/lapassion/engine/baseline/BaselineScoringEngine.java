package io.lapassion.engine.baseline;

import io.lapassion.domain.BehavioralEvent;
import io.lapassion.domain.CatalogItem;
import io.lapassion.domain.ConfidenceLevel;
import io.lapassion.domain.RecommendationResult;
import io.lapassion.domain.RecommendationStrategy;
import io.lapassion.domain.RequestContext;
import io.lapassion.domain.ScoredRecommendation;
import io.lapassion.domain.TenantIsolationViolationException;
import io.lapassion.engine.api.RecommendationQuery;
import io.lapassion.engine.api.ScoringEngine;
import io.lapassion.engine.api.TenantCohortSnapshot;
import io.lapassion.engine.api.UserHistorySnapshot;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Deterministic Tier 0 baseline ScoringEngine combining cyclical local-time affinity,
 * exponential recency decay, and tenant cold-start fallback.
 */
public final class BaselineScoringEngine implements ScoringEngine {

    private static final String MODEL_VERSION = "baseline-v1";
    private static final double RECENCY_HALF_LIFE_DAYS = 30.0;
    private static final double MINUTES_IN_DAY = 1440.0;

    @Override
    public String engineId() {
        return MODEL_VERSION;
    }

    @Override
    public RecommendationResult recommend(
            RecommendationQuery query,
            UserHistorySnapshot userSnapshot,
            TenantCohortSnapshot tenantSnapshot) {
        long startedNanos = System.nanoTime();
        Objects.requireNonNull(query, "query must not be null.");
        Objects.requireNonNull(userSnapshot, "userSnapshot must not be null.");
        Objects.requireNonNull(tenantSnapshot, "tenantSnapshot must not be null.");

        verifyTenantIsolation(query, userSnapshot, tenantSnapshot);

        if (userSnapshot.events().isEmpty()) {
            return buildFallbackResult(query, tenantSnapshot, startedNanos);
        }

        Map<UUID, Double> itemScores = new LinkedHashMap<>();
        int queryMinute = query.context().minuteOfDay(userSnapshot.defaultTimezone());

        for (BehavioralEvent event : userSnapshot.events()) {
            CatalogItem item = userSnapshot.catalogById().get(event.itemId());
            if (item == null) {
                continue;
            }
            double timeAffinity = cyclicalMinuteSimilarity(
                    queryMinute,
                    event.context().minuteOfDay(userSnapshot.defaultTimezone()));
            double decay = recencyDecay(event.context(), query.context());
            double contribution = event.weight() * (0.25 + 0.75 * timeAffinity) * decay;
            itemScores.merge(item.itemId(), contribution, Double::sum);
        }

        if (itemScores.isEmpty()) {
            return buildFallbackResult(query, tenantSnapshot, startedNanos);
        }

        double maxScore = itemScores.values().stream().mapToDouble(Double::doubleValue).max().orElse(1.0);
        double normalizer = maxScore > 0.0 ? maxScore : 1.0;

        List<Map.Entry<UUID, Double>> sorted = itemScores.entrySet().stream()
                .sorted(Map.Entry.<UUID, Double>comparingByValue(Comparator.reverseOrder())
                        .thenComparing(Map.Entry::getKey))
                .limit(query.topK())
                .toList();

        List<ScoredRecommendation> results = new ArrayList<>(sorted.size());
        int rank = 1;
        for (Map.Entry<UUID, Double> entry : sorted) {
            CatalogItem item = userSnapshot.catalogById().get(entry.getKey());
            double normalized = Math.min(1.0, Math.max(0.0, entry.getValue() / normalizer));
            ConfidenceLevel confidence = normalized >= 0.75
                    ? ConfidenceLevel.HIGH
                    : (normalized >= 0.40 ? ConfidenceLevel.MEDIUM : ConfidenceLevel.LOW);
            results.add(new ScoredRecommendation(
                    rank++,
                    item.itemId(),
                    item.externalItemId(),
                    item.name(),
                    item.subtitle(),
                    item.category(),
                    item.location(),
                    normalized,
                    confidence,
                    List.of("cyclical_time_frequency")));
        }

        long elapsedMs = Math.max(0L, (System.nanoTime() - startedNanos) / 1_000_000L);
        return new RecommendationResult(
                UUID.randomUUID(),
                RecommendationStrategy.HYBRID_COHORT,
                MODEL_VERSION,
                elapsedMs,
                results);
    }

    private static void verifyTenantIsolation(
            RecommendationQuery query,
            UserHistorySnapshot userSnapshot,
            TenantCohortSnapshot tenantSnapshot) {
        UUID expectedTenant = query.tenantId();
        if (!expectedTenant.equals(userSnapshot.tenantId())
                || !expectedTenant.equals(tenantSnapshot.tenantId())) {
            throw new TenantIsolationViolationException("Snapshot tenantId does not match query tenantId.");
        }
        for (BehavioralEvent event : userSnapshot.events()) {
            if (!expectedTenant.equals(event.tenantId())) {
                throw new TenantIsolationViolationException("BehavioralEvent crosses tenant boundary.");
            }
        }
        for (CatalogItem item : tenantSnapshot.popularItems()) {
            if (!expectedTenant.equals(item.tenantId())) {
                throw new TenantIsolationViolationException("CatalogItem crosses tenant boundary.");
            }
        }
    }

    private static RecommendationResult buildFallbackResult(
            RecommendationQuery query,
            TenantCohortSnapshot tenantSnapshot,
            long startedNanos) {
        List<CatalogItem> popular = tenantSnapshot.popularItems();
        List<ScoredRecommendation> results = new ArrayList<>();
        int limit = Math.min(query.topK(), popular.size());
        for (int i = 0; i < limit; i++) {
            CatalogItem item = popular.get(i);
            double score = Math.max(0.05, 0.50 - (i * 0.08));
            results.add(new ScoredRecommendation(
                    i + 1,
                    item.itemId(),
                    item.externalItemId(),
                    item.name(),
                    item.subtitle(),
                    item.category(),
                    item.location(),
                    score,
                    ConfidenceLevel.LOW,
                    List.of("fallback_popular")));
        }
        long elapsedMs = Math.max(0L, (System.nanoTime() - startedNanos) / 1_000_000L);
        return new RecommendationResult(
                UUID.randomUUID(),
                RecommendationStrategy.FALLBACK_POPULAR,
                MODEL_VERSION,
                elapsedMs,
                results);
    }

    private static double cyclicalMinuteSimilarity(int minuteA, int minuteB) {
        double thetaA = 2.0 * Math.PI * (minuteA / MINUTES_IN_DAY);
        double thetaB = 2.0 * Math.PI * (minuteB / MINUTES_IN_DAY);
        double cosine = Math.cos(thetaA - thetaB);
        return (cosine + 1.0) / 2.0;
    }

    private static double recencyDecay(RequestContext eventContext, RequestContext queryContext) {
        long seconds = Math.max(0L, Duration.between(eventContext.occurredAt(), queryContext.occurredAt()).toSeconds());
        double days = seconds / 86_400.0;
        double lambda = Math.log(2.0) / RECENCY_HALF_LIFE_DAYS;
        return Math.exp(-lambda * days);
    }
}
