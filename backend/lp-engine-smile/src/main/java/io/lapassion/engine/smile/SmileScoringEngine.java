package io.lapassion.engine.smile;

import io.lapassion.domain.BehavioralEvent;
import io.lapassion.domain.CatalogItem;
import io.lapassion.domain.ConfidenceLevel;
import io.lapassion.domain.GeoPoint;
import io.lapassion.domain.RecommendationResult;
import io.lapassion.domain.RecommendationStrategy;
import io.lapassion.domain.ScoredRecommendation;
import io.lapassion.domain.SpatioTemporalFeatures;
import io.lapassion.domain.SpatioTemporalFeatures.TemporalVector;
import io.lapassion.engine.api.ClusteringConfig;
import io.lapassion.engine.api.ColdStartLadder;
import io.lapassion.engine.api.EngineSnapshotValidator;
import io.lapassion.engine.api.RecommendationQuery;
import io.lapassion.engine.api.ScoringEngine;
import io.lapassion.engine.api.TenantCohortSnapshot;
import io.lapassion.engine.api.UserHistorySnapshot;
import io.lapassion.engine.smile.SmileClusteringProvider.DiscoveredCluster;
import io.lapassion.engine.smile.SmileClusteringProvider.DiscoveredProfile;
import io.lapassion.engine.smile.SpatialPlaceClusterer.SpatialResolution;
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
 * Tier 1 ScoringEngine backed by SMILE DBSCAN spatio-temporal routine discovery and
 * Haversine GPS venue coalescing, with transparent fallback to BaselineScoringEngine on sparse history.
 */
public final class SmileScoringEngine implements ScoringEngine {

    public static final String ENGINE_ID = "smile-st-cluster-v1";
    private static final double PROXIMITY_SCALE_METERS = 3_500.0;
    private static final double ORIGIN_PROXIMITY_REASON_METERS = 2_000.0;
    private static final int PERSONALIZED_MIN_EVENTS = 3;

    private final ClusteringConfig config;
    private final SmileClusteringProvider clusteringProvider;

    public SmileScoringEngine() {
        this(ClusteringConfig.defaults());
    }

    public SmileScoringEngine(ClusteringConfig config) {
        this.config = config == null ? ClusteringConfig.defaults() : config;
        this.clusteringProvider = new SmileClusteringProvider();
    }

    @Override
    public String engineId() {
        return ENGINE_ID;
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

        if (userSnapshot.events().size() < config.minClusterPoints()) {
            return ColdStartLadder.scoreSparseOrFallback(
                    ENGINE_ID, query, userSnapshot, tenantSnapshot, config.halfLifeDays(), startedNanos);
        }

        Map<UUID, CatalogItem> catalog = ColdStartLadder.mergeCatalog(userSnapshot, tenantSnapshot);
        TemporalVector queryTime =
                SpatioTemporalFeatures.encode(query.context(), userSnapshot.defaultTimezone());

        Map<UUID, Double> itemActivityWeights = new LinkedHashMap<>();
        for (BehavioralEvent event : userSnapshot.events()) {
            double decay =
                    SpatioTemporalFeatures.exponentialDecay(
                            event.context().occurredAt(),
                            query.context().occurredAt(),
                            config.halfLifeDays());
            itemActivityWeights.merge(event.itemId(), event.weight() * decay, Double::sum);
        }

        SpatialResolution spatialResolution =
                SpatialPlaceClusterer.coalesceCatalog(
                        catalog.values(), itemActivityWeights, config.spatialClusterRadiusMeters());

        DiscoveredProfile discovered =
                clusteringProvider.discoverDetailed(
                        query.tenantId(),
                        query.externalUserId(),
                        userSnapshot.events(),
                        catalog,
                        userSnapshot.defaultTimezone(),
                        query.context().occurredAt(),
                        config);

        if (discovered.clusters().isEmpty()) {
            return ColdStartLadder.scoreSparseOrFallback(
                    ENGINE_ID, query, userSnapshot, tenantSnapshot, config.halfLifeDays(), startedNanos);
        }

        Map<UUID, CandidateAccumulator> candidates = new LinkedHashMap<>();

        // 1. Score direct spatio-temporal evidence coalesced onto canonical spatial items
        for (BehavioralEvent event : userSnapshot.events()) {
            UUID canonicalId =
                    spatialResolution.canonicalItemByItemId().getOrDefault(event.itemId(), event.itemId());
            CatalogItem item = catalog.get(canonicalId);
            if (item == null) {
                continue;
            }
            TemporalVector eventTime =
                    SpatioTemporalFeatures.encode(event.context(), userSnapshot.defaultTimezone());
            double timeSim =
                    SpatioTemporalFeatures.cyclicalTimeSimilarity(
                            queryTime.minuteOfDay(), eventTime.minuteOfDay());
            double dowSim =
                    0.65
                                    * SpatioTemporalFeatures.cyclicalDaySimilarity(
                                            queryTime.dayOfWeek(), eventTime.dayOfWeek())
                            + 0.35
                                    * SpatioTemporalFeatures.weekendAffinity(
                                            queryTime.weekend(), eventTime.weekend());
            GeoPoint effectiveLocation =
                    spatialResolution.canonicalCentroidByItemId().getOrDefault(canonicalId, item.location());
            double originRouteAffinity =
                    (query.context().origin() != null && event.context().origin() != null)
                            ? SpatioTemporalFeatures.geodesicProximityScore(
                                    query.context().origin(), event.context().origin(), PROXIMITY_SCALE_METERS)
                            : SpatioTemporalFeatures.geodesicProximityScore(
                                    query.context().origin(), effectiveLocation, PROXIMITY_SCALE_METERS);
            double selfSpotDampening =
                    (effectiveLocation != null
                                    && query.context().origin() != null
                                    && query.context().origin().distanceMetersTo(effectiveLocation) < 120.0)
                            ? 0.20
                            : 1.0;
            double decay =
                    SpatioTemporalFeatures.exponentialDecay(
                            event.context().occurredAt(),
                            query.context().occurredAt(),
                            config.halfLifeDays());

            double directScore =
                    event.weight()
                            * (0.08 + 0.54 * Math.pow(timeSim, 1.35) + 0.20 * dowSim + 0.18 * originRouteAffinity)
                            * selfSpotDampening
                            * decay;

            CandidateAccumulator acc =
                    candidates.computeIfAbsent(canonicalId, ignored -> new CandidateAccumulator());
            acc.directScore += directScore;
            acc.supportCount++;
            acc.recent |= decay >= 0.65;
            acc.spatialAnchored |= !canonicalId.equals(event.itemId());
        }

        // 2. Add SMILE cluster routine affinity boost
        for (DiscoveredCluster cluster : discovered.clusters()) {
            double clusterHourSim =
                    Math.pow(
                            SpatioTemporalFeatures.cyclicalTimeSimilarity(
                                    queryTime.minuteOfDay(), cluster.meanMinuteOfDay()),
                            1.5);
            double clusterDowSim =
                    0.65
                                    * SpatioTemporalFeatures.cyclicalDaySimilarity(
                                            queryTime.dayOfWeek(), cluster.meanDayOfWeek())
                            + 0.35
                                    * SpatioTemporalFeatures.weekendAffinity(
                                            queryTime.weekend(), cluster.dominantWeekend());
            double clusterOriginSim =
                    SpatioTemporalFeatures.geodesicProximityScore(
                            query.context().origin(),
                            cluster.summary().centroid(),
                            PROXIMITY_SCALE_METERS);

            double clusterContextWeight =
                    0.68 * clusterHourSim + 0.22 * clusterDowSim + 0.10 * clusterOriginSim;

            double clusterTotalItemMass =
                    cluster.itemWeights().values().stream().mapToDouble(Double::doubleValue).sum();
            if (clusterTotalItemMass <= 0.0) {
                continue;
            }
            for (Map.Entry<UUID, Double> itemEntry : cluster.itemWeights().entrySet()) {
                UUID canonicalId =
                        spatialResolution
                                .canonicalItemByItemId()
                                .getOrDefault(itemEntry.getKey(), itemEntry.getKey());
                CandidateAccumulator acc = candidates.get(canonicalId);
                if (acc == null) {
                    continue;
                }
                double share = itemEntry.getValue() / clusterTotalItemMass;
                double boost = cluster.recencyWeightedMass() * share * clusterContextWeight * 0.85;
                acc.clusterScore += boost;
                if (clusterHourSim >= 0.72) {
                    acc.clusterMatched = true;
                }
            }
        }

        if (candidates.isEmpty()) {
            return ColdStartLadder.scoreSparseOrFallback(
                    ENGINE_ID, query, userSnapshot, tenantSnapshot, config.halfLifeDays(), startedNanos);
        }

        double maxScore =
                candidates.values().stream().mapToDouble(CandidateAccumulator::total).max().orElse(1.0);
        double normalizer = maxScore > 0.0 ? maxScore : 1.0;

        List<Map.Entry<UUID, CandidateAccumulator>> sorted =
                candidates.entrySet().stream()
                        .sorted(
                                Comparator.<Map.Entry<UUID, CandidateAccumulator>>comparingDouble(
                                                e -> -e.getValue().total())
                                        .thenComparing(Map.Entry::getKey))
                        .limit(query.topK())
                        .toList();

        List<ScoredRecommendation> recommendations = new ArrayList<>(sorted.size());
        int rank = 1;
        for (Map.Entry<UUID, CandidateAccumulator> entry : sorted) {
            CatalogItem item = catalog.get(entry.getKey());
            CandidateAccumulator acc = entry.getValue();
            double normalized = Math.min(1.0, Math.max(0.0, acc.total() / normalizer));
            ConfidenceLevel confidence =
                    (normalized >= 0.72 && acc.supportCount >= 2 && acc.clusterMatched)
                            ? ConfidenceLevel.HIGH
                            : (normalized >= 0.40 ? ConfidenceLevel.MEDIUM : ConfidenceLevel.LOW);

            Set<String> reasons = new LinkedHashSet<>();
            if (acc.clusterMatched) {
                reasons.add("cluster_routine_match");
            }
            if (queryTime.hourOfDay() >= 22 || queryTime.hourOfDay() < 5) {
                reasons.add("night_shift_continuity");
            } else {
                reasons.add(queryTime.weekend() ? "weekend_routine" : "weekday_routine");
            }
            if (acc.spatialAnchored) {
                reasons.add("spatial_cluster_anchor");
            }
            GeoPoint effectiveLocation =
                    spatialResolution.canonicalCentroidByItemId().getOrDefault(item.itemId(), item.location());
            double distMeters =
                    SpatioTemporalFeatures.distanceMetersOrUnset(
                            query.context().origin(), effectiveLocation);
            if (distMeters >= 0.0 && distMeters <= ORIGIN_PROXIMITY_REASON_METERS) {
                reasons.add("origin_proximity");
            }
            if (acc.recent) {
                reasons.add("recent_choice");
            }

            recommendations.add(
                    new ScoredRecommendation(
                            rank++,
                            item.itemId(),
                            item.externalItemId(),
                            item.name(),
                            item.subtitle(),
                            item.category(),
                            effectiveLocation,
                            normalized,
                            confidence,
                            List.copyOf(reasons)));
        }

        RecommendationStrategy strategy =
                userSnapshot.events().size() >= PERSONALIZED_MIN_EVENTS
                        ? RecommendationStrategy.PERSONALIZED_CLUSTER
                        : RecommendationStrategy.HYBRID_COHORT;

        long elapsedMs = Math.max(0L, (System.nanoTime() - startedNanos) / 1_000_000L);
        return new RecommendationResult(
                UUID.randomUUID(), strategy, ENGINE_ID, elapsedMs, recommendations);
    }

    private static final class CandidateAccumulator {
        double directScore;
        double clusterScore;
        int supportCount;
        boolean clusterMatched;
        boolean spatialAnchored;
        boolean recent;

        double total() {
            return directScore + clusterScore;
        }
    }
}
