package io.lapassion.engine.baseline;

import io.lapassion.domain.BehavioralEvent;
import io.lapassion.domain.CatalogItem;
import io.lapassion.domain.ConfidenceLevel;
import io.lapassion.domain.RecommendationResult;
import io.lapassion.domain.RecommendationStrategy;
import io.lapassion.domain.ScoredRecommendation;
import io.lapassion.domain.SpatioTemporalFeatures;
import io.lapassion.domain.SpatioTemporalFeatures.TemporalVector;
import io.lapassion.engine.api.EngineSnapshotValidator;
import io.lapassion.engine.api.RecommendationQuery;
import io.lapassion.engine.api.ScoringEngine;
import io.lapassion.engine.api.TenantCohortSnapshot;
import io.lapassion.engine.api.UserHistorySnapshot;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * Deterministic Tier 0 baseline ScoringEngine combining cyclical local-time affinity,
 * day-of-week recurrence, geodesic origin proximity, exponential recency decay,
 * and a 3-tier cold-start ladder (user history -> cohort time-window -> tenant popularity).
 */
public final class BaselineScoringEngine implements ScoringEngine {

    private static final String MODEL_VERSION = "baseline-v1";
    private static final double RECENCY_HALF_LIFE_DAYS = 30.0;
    private static final double PROXIMITY_SCALE_METERS = 3_000.0;
    private static final double ORIGIN_PROXIMITY_REASON_METERS = 2_000.0;
    private static final int SPARSE_HISTORY_THRESHOLD = 4;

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

        EngineSnapshotValidator.verifyTenantIsolation(query, userSnapshot, tenantSnapshot);

        Map<UUID, CatalogItem> combinedCatalog = buildCatalogLookup(userSnapshot, tenantSnapshot);
        TemporalVector queryTime =
                SpatioTemporalFeatures.encode(query.context(), userSnapshot.defaultTimezone());

        Map<UUID, ScoreAccumulator> personalScores = new LinkedHashMap<>();
        for (BehavioralEvent event : userSnapshot.events()) {
            CatalogItem item = combinedCatalog.get(event.itemId());
            if (item == null) {
                continue;
            }
            TemporalVector eventTime =
                    SpatioTemporalFeatures.encode(event.context(), userSnapshot.defaultTimezone());
            double timeAffinity =
                    SpatioTemporalFeatures.cyclicalTimeSimilarity(
                            queryTime.minuteOfDay(), eventTime.minuteOfDay());
            double dowAffinity =
                    0.65
                                    * SpatioTemporalFeatures.cyclicalDaySimilarity(
                                            queryTime.dayOfWeek(), eventTime.dayOfWeek())
                            + 0.35
                                    * SpatioTemporalFeatures.weekendAffinity(
                                            queryTime.weekend(), eventTime.weekend());
            double originMatch =
                    (query.context().origin() != null && event.context().origin() != null)
                            ? SpatioTemporalFeatures.geodesicProximityScore(
                                    query.context().origin(), event.context().origin(), PROXIMITY_SCALE_METERS)
                            : SpatioTemporalFeatures.geodesicProximityScore(
                                    query.context().origin(), item.location(), PROXIMITY_SCALE_METERS);
            double selfLocationDampening =
                    (item.location() != null
                                    && query.context().origin() != null
                                    && query.context().origin().distanceMetersTo(item.location()) < 120.0)
                            ? 0.25
                            : 1.0;
            double decay =
                    SpatioTemporalFeatures.exponentialDecay(
                            event.context().occurredAt(),
                            query.context().occurredAt(),
                            RECENCY_HALF_LIFE_DAYS);

            double contribution =
                    event.weight()
                            * (0.10 + 0.56 * timeAffinity + 0.16 * dowAffinity + 0.18 * originMatch)
                            * selfLocationDampening
                            * decay;

            ScoreAccumulator acc =
                    personalScores.computeIfAbsent(item.itemId(), ignored -> new ScoreAccumulator());
            acc.add(contribution, timeAffinity >= 0.80, decay >= 0.70);
        }

        if (personalScores.isEmpty()) {
            if (!tenantSnapshot.cohortEvents().isEmpty()) {
                return scoreCohortTimeWindow(
                        query, queryTime, tenantSnapshot, combinedCatalog, startedNanos);
            }
            return buildFallbackResult(query, tenantSnapshot, startedNanos);
        }

        // Blend cohort contextual priors when user history is still sparse
        if (userSnapshot.events().size() < SPARSE_HISTORY_THRESHOLD
                && !tenantSnapshot.cohortEvents().isEmpty()) {
            Map<UUID, Double> cohortPriors =
                    computeCohortScores(query, queryTime, tenantSnapshot, combinedCatalog, null);
            double maxCohort =
                    cohortPriors.values().stream().mapToDouble(Double::doubleValue).max().orElse(0.0);
            if (maxCohort > 0.0) {
                for (Map.Entry<UUID, Double> entry : cohortPriors.entrySet()) {
                    double prior = 0.25 * (entry.getValue() / maxCohort);
                    ScoreAccumulator acc =
                            personalScores.computeIfAbsent(
                                    entry.getKey(), ignored -> new ScoreAccumulator());
                    acc.score += prior;
                    acc.cohortSupported = true;
                }
            }
        }

        double maxScore =
                personalScores.values().stream()
                        .mapToDouble(acc -> acc.score)
                        .max()
                        .orElse(1.0);
        double normalizer = maxScore > 0.0 ? maxScore : 1.0;

        List<Map.Entry<UUID, ScoreAccumulator>> sorted =
                personalScores.entrySet().stream()
                        .sorted(
                                Comparator.<Map.Entry<UUID, ScoreAccumulator>>comparingDouble(
                                                e -> -e.getValue().score)
                                        .thenComparing(Map.Entry::getKey))
                        .limit(query.topK())
                        .toList();

        List<ScoredRecommendation> results = new ArrayList<>(sorted.size());
        int rank = 1;
        for (Map.Entry<UUID, ScoreAccumulator> entry : sorted) {
            CatalogItem item = combinedCatalog.get(entry.getKey());
            ScoreAccumulator acc = entry.getValue();
            double normalized = Math.min(1.0, Math.max(0.0, acc.score / normalizer));
            ConfidenceLevel confidence =
                    (normalized >= 0.72 && acc.count >= 2)
                            ? ConfidenceLevel.HIGH
                            : (normalized >= 0.38 ? ConfidenceLevel.MEDIUM : ConfidenceLevel.LOW);

            Set<String> reasons = new LinkedHashSet<>();
            if (acc.strongTimeMatch) {
                reasons.add(queryTime.weekend() ? "weekend_routine" : "weekday_routine");
            }
            if (acc.recent) {
                reasons.add("recent_choice");
            }
            double distMeters =
                    SpatioTemporalFeatures.distanceMetersOrUnset(
                            query.context().origin(), item.location());
            if (distMeters >= 0.0 && distMeters <= ORIGIN_PROXIMITY_REASON_METERS) {
                reasons.add("origin_proximity");
            }
            if (acc.cohortSupported) {
                reasons.add("cohort_time_window");
            }
            if (reasons.isEmpty()) {
                reasons.add("cyclical_time_frequency");
            }

            results.add(
                    new ScoredRecommendation(
                            rank++,
                            item.itemId(),
                            item.externalItemId(),
                            item.name(),
                            item.subtitle(),
                            item.category(),
                            item.location(),
                            normalized,
                            confidence,
                            List.copyOf(reasons)));
        }

        long elapsedMs = Math.max(0L, (System.nanoTime() - startedNanos) / 1_000_000L);
        return new RecommendationResult(
                UUID.randomUUID(),
                RecommendationStrategy.HYBRID_COHORT,
                MODEL_VERSION,
                elapsedMs,
                results);
    }

    private static RecommendationResult scoreCohortTimeWindow(
            RecommendationQuery query,
            TemporalVector queryTime,
            TenantCohortSnapshot tenantSnapshot,
            Map<UUID, CatalogItem> catalog,
            long startedNanos) {
        Map<UUID, Double> cohortScores =
                computeCohortScores(
                        query, queryTime, tenantSnapshot, catalog, query.context().timezone());
        if (cohortScores.isEmpty()) {
            return buildFallbackResult(query, tenantSnapshot, startedNanos);
        }

        double maxScore =
                cohortScores.values().stream().mapToDouble(Double::doubleValue).max().orElse(1.0);
        double normalizer = maxScore > 0.0 ? maxScore : 1.0;

        List<Map.Entry<UUID, Double>> sorted =
                cohortScores.entrySet().stream()
                        .sorted(
                                Map.Entry.<UUID, Double>comparingByValue(Comparator.reverseOrder())
                                        .thenComparing(Map.Entry::getKey))
                        .limit(query.topK())
                        .toList();

        List<ScoredRecommendation> results = new ArrayList<>(sorted.size());
        int rank = 1;
        for (Map.Entry<UUID, Double> entry : sorted) {
            CatalogItem item = catalog.get(entry.getKey());
            double normalized =
                    Math.min(0.80, Math.max(0.10, 0.75 * (entry.getValue() / normalizer)));
            results.add(
                    new ScoredRecommendation(
                            rank++,
                            item.itemId(),
                            item.externalItemId(),
                            item.name(),
                            item.subtitle(),
                            item.category(),
                            item.location(),
                            normalized,
                            normalized >= 0.50 ? ConfidenceLevel.MEDIUM : ConfidenceLevel.LOW,
                            List.of("cohort_time_window")));
        }

        long elapsedMs = Math.max(0L, (System.nanoTime() - startedNanos) / 1_000_000L);
        return new RecommendationResult(
                UUID.randomUUID(),
                RecommendationStrategy.HYBRID_COHORT,
                MODEL_VERSION,
                elapsedMs,
                results);
    }

    private static Map<UUID, Double> computeCohortScores(
            RecommendationQuery query,
            TemporalVector queryTime,
            TenantCohortSnapshot tenantSnapshot,
            Map<UUID, CatalogItem> catalog,
            String fallbackTimezone) {
        Map<UUID, Double> scores = new LinkedHashMap<>();
        for (BehavioralEvent event : tenantSnapshot.cohortEvents()) {
            CatalogItem item = catalog.get(event.itemId());
            if (item == null) {
                continue;
            }
            TemporalVector eventTime = SpatioTemporalFeatures.encode(event.context(), fallbackTimezone);
            double timeAffinity =
                    SpatioTemporalFeatures.cyclicalTimeSimilarity(
                            queryTime.minuteOfDay(), eventTime.minuteOfDay());
            double decay =
                    SpatioTemporalFeatures.exponentialDecay(
                            event.context().occurredAt(),
                            query.context().occurredAt(),
                            RECENCY_HALF_LIFE_DAYS);
            scores.merge(item.itemId(), event.weight() * (0.25 + 0.75 * timeAffinity) * decay, Double::sum);
        }
        return scores;
    }

    private static Map<UUID, CatalogItem> buildCatalogLookup(
            UserHistorySnapshot userSnapshot, TenantCohortSnapshot tenantSnapshot) {
        Map<UUID, CatalogItem> combined = new LinkedHashMap<>(userSnapshot.catalogById());
        for (CatalogItem item : tenantSnapshot.popularItems()) {
            combined.putIfAbsent(item.itemId(), item);
        }
        return combined;
    }

    private static RecommendationResult buildFallbackResult(
            RecommendationQuery query, TenantCohortSnapshot tenantSnapshot, long startedNanos) {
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
                MODEL_VERSION,
                elapsedMs,
                results);
    }

    private static final class ScoreAccumulator {
        double score;
        int count;
        boolean strongTimeMatch;
        boolean recent;
        boolean cohortSupported;

        void add(double delta, boolean strongTimeMatch, boolean recent) {
            this.score += delta;
            this.count++;
            this.strongTimeMatch |= strongTimeMatch;
            this.recent |= recent;
        }
    }
}
