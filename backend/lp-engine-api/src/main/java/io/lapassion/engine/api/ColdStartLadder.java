package io.lapassion.engine.api;

import io.lapassion.domain.BehavioralEvent;
import io.lapassion.domain.CatalogItem;
import io.lapassion.domain.ConfidenceLevel;
import io.lapassion.domain.RecommendationResult;
import io.lapassion.domain.RecommendationStrategy;
import io.lapassion.domain.ScoredRecommendation;
import io.lapassion.domain.SpatioTemporalFeatures;
import io.lapassion.domain.SpatioTemporalFeatures.TemporalVector;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Shared pure-Java Tier 0 cold-start ladder (sparse personal history -> cohort time-window -> popular).
 * Prevents duplicated fallback code across ScoringEngine implementations.
 */
public final class ColdStartLadder {

    private static final double PROXIMITY_SCALE_METERS = 3_000.0;

    private ColdStartLadder() {}

    public static Map<UUID, CatalogItem> mergeCatalog(
            UserHistorySnapshot userSnapshot, TenantCohortSnapshot tenantSnapshot) {
        Map<UUID, CatalogItem> combined = new LinkedHashMap<>(userSnapshot.catalogById());
        for (CatalogItem item : tenantSnapshot.popularItems()) {
            combined.putIfAbsent(item.itemId(), item);
        }
        return combined;
    }

    public static RecommendationResult scoreSparseOrFallback(
            String modelVersion,
            RecommendationQuery query,
            UserHistorySnapshot userSnapshot,
            TenantCohortSnapshot tenantSnapshot,
            double halfLifeDays,
            long startedNanos) {
        Map<UUID, CatalogItem> catalog = mergeCatalog(userSnapshot, tenantSnapshot);
        TemporalVector queryTime =
                SpatioTemporalFeatures.encode(query.context(), userSnapshot.defaultTimezone());

        Map<UUID, Double> scores = new LinkedHashMap<>();
        for (BehavioralEvent event : userSnapshot.events()) {
            CatalogItem item = catalog.get(event.itemId());
            if (item == null) {
                continue;
            }
            TemporalVector eventTime =
                    SpatioTemporalFeatures.encode(event.context(), userSnapshot.defaultTimezone());
            double timeSim =
                    SpatioTemporalFeatures.cyclicalTimeSimilarity(
                            queryTime.minuteOfDay(), eventTime.minuteOfDay());
            double spatialSim =
                    SpatioTemporalFeatures.geodesicProximityScore(
                            query.context().origin(), item.location(), PROXIMITY_SCALE_METERS);
            double decay =
                    SpatioTemporalFeatures.exponentialDecay(
                            event.context().occurredAt(),
                            query.context().occurredAt(),
                            halfLifeDays);
            scores.merge(
                    item.itemId(),
                    event.weight() * (0.20 + 0.65 * timeSim + 0.15 * spatialSim) * decay,
                    Double::sum);
        }

        if (scores.isEmpty() && !tenantSnapshot.cohortEvents().isEmpty()) {
            for (BehavioralEvent event : tenantSnapshot.cohortEvents()) {
                CatalogItem item = catalog.get(event.itemId());
                if (item == null) {
                    continue;
                }
                TemporalVector eventTime =
                        SpatioTemporalFeatures.encode(event.context(), query.context().timezone());
                double timeSim =
                        SpatioTemporalFeatures.cyclicalTimeSimilarity(
                                queryTime.minuteOfDay(), eventTime.minuteOfDay());
                double decay =
                        SpatioTemporalFeatures.exponentialDecay(
                                event.context().occurredAt(),
                                query.context().occurredAt(),
                                halfLifeDays);
                scores.merge(item.itemId(), event.weight() * (0.25 + 0.75 * timeSim) * decay, Double::sum);
            }
            if (!scores.isEmpty()) {
                return rankEntries(
                        modelVersion,
                        RecommendationStrategy.HYBRID_COHORT,
                        query.topK(),
                        scores,
                        catalog,
                        List.of("cohort_time_window"),
                        0.75,
                        startedNanos);
            }
        }

        if (!scores.isEmpty()) {
            return rankEntries(
                    modelVersion,
                    RecommendationStrategy.HYBRID_COHORT,
                    query.topK(),
                    scores,
                    catalog,
                    List.of("cyclical_time_frequency"),
                    1.0,
                    startedNanos);
        }

        return fallbackPopular(modelVersion, query, tenantSnapshot, startedNanos);
    }

    public static RecommendationResult fallbackPopular(
            String modelVersion,
            RecommendationQuery query,
            TenantCohortSnapshot tenantSnapshot,
            long startedNanos) {
        List<CatalogItem> popular = tenantSnapshot.popularItems();
        List<ScoredRecommendation> results = new ArrayList<>();
        int limit = Math.min(query.topK(), popular.size());
        for (int i = 0; i < limit; i++) {
            CatalogItem item = popular.get(i);
            double score = Math.max(0.05, 0.50 - (i * 0.08));
            results.add(
                    new ScoredRecommendation(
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
                modelVersion,
                elapsedMs,
                results);
    }

    private static RecommendationResult rankEntries(
            String modelVersion,
            RecommendationStrategy strategy,
            int topK,
            Map<UUID, Double> scores,
            Map<UUID, CatalogItem> catalog,
            List<String> reasonCodes,
            double cap,
            long startedNanos) {
        double max = scores.values().stream().mapToDouble(Double::doubleValue).max().orElse(1.0);
        double normalizer = max > 0.0 ? max : 1.0;

        List<Map.Entry<UUID, Double>> sorted =
                scores.entrySet().stream()
                        .sorted(
                                Map.Entry.<UUID, Double>comparingByValue(Comparator.reverseOrder())
                                        .thenComparing(Map.Entry::getKey))
                        .limit(topK)
                        .toList();

        List<ScoredRecommendation> results = new ArrayList<>(sorted.size());
        int rank = 1;
        for (Map.Entry<UUID, Double> entry : sorted) {
            CatalogItem item = catalog.get(entry.getKey());
            double score = Math.min(1.0, Math.max(0.0, cap * (entry.getValue() / normalizer)));
            ConfidenceLevel confidence =
                    score >= 0.72
                            ? ConfidenceLevel.HIGH
                            : (score >= 0.38 ? ConfidenceLevel.MEDIUM : ConfidenceLevel.LOW);
            results.add(
                    new ScoredRecommendation(
                            rank++,
                            item.itemId(),
                            item.externalItemId(),
                            item.name(),
                            item.subtitle(),
                            item.category(),
                            item.location(),
                            score,
                            confidence,
                            reasonCodes));
        }

        long elapsedMs = Math.max(0L, (System.nanoTime() - startedNanos) / 1_000_000L);
        return new RecommendationResult(
                UUID.randomUUID(), strategy, modelVersion, elapsedMs, results);
    }
}
