package io.lapassion.engine.smile;

import io.lapassion.domain.BehavioralEvent;
import io.lapassion.domain.CatalogItem;
import io.lapassion.domain.GeoPoint;
import io.lapassion.domain.SpatioTemporalFeatures;
import io.lapassion.domain.SpatioTemporalFeatures.TemporalVector;
import io.lapassion.domain.UserClusterSummary;
import io.lapassion.engine.api.ClusteringConfig;
import io.lapassion.engine.api.ClusteringProvider;
import io.lapassion.engine.api.EngineSnapshotValidator;
import io.lapassion.engine.api.UserClusterProfile;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import smile.clustering.Clustering;
import smile.clustering.DBSCAN;

/**
 * Deterministic Tier 1 unsupervised spatio-temporal clustering provider powered by SMILE DBSCAN.
 * Encodes local clock routines over unit-circle (sin/cos hour &amp; day-of-week) vectors while isolating
 * one-off outlier events and summarizing spatial destination centroids.
 */
public final class SmileClusteringProvider implements ClusteringProvider {

    public static final String PROVIDER_ID = "smile-st-cluster-v1";
    private static final double TEMPORAL_CLUSTER_RADIUS = 0.58;
    private static final double DOW_SCALE = 0.30;
    private static final double WEEKEND_SEPARATION = 0.65;

    @Override
    public String providerId() {
        return PROVIDER_ID;
    }

    @Override
    public UserClusterProfile buildUserProfile(
            UUID tenantId,
            String externalUserId,
            List<BehavioralEvent> events,
            ClusteringConfig config) {
        return buildUserProfile(tenantId, externalUserId, events, Map.of(), null, config);
    }

    @Override
    public UserClusterProfile buildUserProfile(
            UUID tenantId,
            String externalUserId,
            List<BehavioralEvent> events,
            Map<UUID, CatalogItem> catalogById,
            String defaultTimezone,
            ClusteringConfig config) {
        DiscoveredProfile discovered =
                discoverDetailed(
                        tenantId,
                        externalUserId,
                        events,
                        catalogById,
                        defaultTimezone,
                        Instant.now(),
                        config);
        return discovered.profile();
    }

    record DiscoveredCluster(
            UserClusterSummary summary,
            int meanMinuteOfDay,
            int meanDayOfWeek,
            boolean dominantWeekend,
            double recencyWeightedMass,
            Map<UUID, Double> itemWeights) {}

    record DiscoveredProfile(
            UserClusterProfile profile, List<DiscoveredCluster> clusters) {}

    DiscoveredProfile discoverDetailed(
            UUID tenantId,
            String externalUserId,
            List<BehavioralEvent> events,
            Map<UUID, CatalogItem> catalogById,
            String defaultTimezone,
            Instant referenceTime,
            ClusteringConfig config) {
        Objects.requireNonNull(tenantId, "tenantId must not be null.");
        Objects.requireNonNull(externalUserId, "externalUserId must not be null.");
        ClusteringConfig cfg = config == null ? ClusteringConfig.defaults() : config;
        List<BehavioralEvent> safeEvents = events == null ? List.of() : events;
        Map<UUID, CatalogItem> catalog = catalogById == null ? Map.of() : catalogById;
        Instant refTime = referenceTime == null ? Instant.now() : referenceTime;

        EngineSnapshotValidator.verifyEventsTenant(tenantId, safeEvents);

        int minPts = Math.max(2, cfg.minClusterPoints());
        if (safeEvents.size() < minPts) {
            return new DiscoveredProfile(
                    new UserClusterProfile(tenantId, externalUserId, PROVIDER_ID, List.of()),
                    List.of());
        }

        // Deterministic event ordering prior to density clustering
        List<BehavioralEvent> ordered =
                safeEvents.stream()
                        .sorted(
                                Comparator.comparing((BehavioralEvent e) -> e.context().occurredAt())
                                        .thenComparing(BehavioralEvent::eventId))
                        .toList();

        double[][] featureVectors = new double[ordered.size()][5];
        TemporalVector[] temporalVectors = new TemporalVector[ordered.size()];
        for (int i = 0; i < ordered.size(); i++) {
            TemporalVector tv =
                    SpatioTemporalFeatures.encode(ordered.get(i).context(), defaultTimezone);
            temporalVectors[i] = tv;
            featureVectors[i][0] = tv.sinTime();
            featureVectors[i][1] = tv.cosTime();
            featureVectors[i][2] = tv.sinDow() * DOW_SCALE;
            featureVectors[i][3] = tv.cosDow() * DOW_SCALE;
            featureVectors[i][4] = tv.weekend() ? WEEKEND_SEPARATION : -WEEKEND_SEPARATION;
        }

        // SMILE DBSCAN's minPts excludes self; minNeighbors = minPts - 1 forms clusters of >= minPts points
        int minNeighbors = Math.max(1, minPts - 1);
        DBSCAN<double[]> dbscan = DBSCAN.fit(featureVectors, minNeighbors, TEMPORAL_CLUSTER_RADIUS);
        int[] labels = dbscan.group();

        Map<Integer, List<Integer>> memberIndicesByCluster = new HashMap<>();
        for (int i = 0; i < labels.length; i++) {
            if (labels[i] != Clustering.OUTLIER) {
                memberIndicesByCluster.computeIfAbsent(labels[i], ignored -> new ArrayList<>()).add(i);
            }
        }

        List<DiscoveredCluster> rawClusters = new ArrayList<>();
        for (List<Integer> memberIndices : memberIndicesByCluster.values()) {
            double totalMass = 0.0;
            double sinTimeSum = 0.0;
            double cosTimeSum = 0.0;
            double sinDowSum = 0.0;
            double cosDowSum = 0.0;
            double latSum = 0.0;
            double lonSum = 0.0;
            double geoWeight = 0.0;
            Map<UUID, Double> itemWeights = new LinkedHashMap<>();

            for (int idx : memberIndices) {
                BehavioralEvent event = ordered.get(idx);
                TemporalVector tv = temporalVectors[idx];
                double decay =
                        SpatioTemporalFeatures.exponentialDecay(
                                event.context().occurredAt(), refTime, cfg.halfLifeDays());
                double w = event.weight() * decay;

                totalMass += w;
                sinTimeSum += tv.sinTime() * w;
                cosTimeSum += tv.cosTime() * w;
                sinDowSum += tv.sinDow() * w;
                cosDowSum += tv.cosDow() * w;
                itemWeights.merge(event.itemId(), w, Double::sum);

                CatalogItem item = catalog.get(event.itemId());
                GeoPoint point =
                        (item != null && item.location() != null)
                                ? item.location()
                                : event.context().origin();
                if (point != null) {
                    latSum += point.lat() * w;
                    lonSum += point.lon() * w;
                    geoWeight += w;
                }
            }

            int dominantHour = SpatioTemporalFeatures.circularMeanHour(sinTimeSum, cosTimeSum);
            int dominantDow = SpatioTemporalFeatures.circularMeanDayOfWeek(sinDowSum, cosDowSum);
            boolean weekend = dominantDow >= 6;
            int meanMinute = dominantHour * 60 + 30;
            GeoPoint centroid =
                    geoWeight > 0.0 ? new GeoPoint(latSum / geoWeight, lonSum / geoWeight) : null;

            List<UUID> topItems =
                    itemWeights.entrySet().stream()
                            .sorted(
                                    Map.Entry.<UUID, Double>comparingByValue(
                                                    Comparator.reverseOrder())
                                            .thenComparing(Map.Entry::getKey))
                            .limit(5)
                            .map(Map.Entry::getKey)
                            .toList();

            String label = buildRoutineLabel(dominantHour, weekend);
            UserClusterSummary tempSummary =
                    new UserClusterSummary(
                            "temp",
                            label,
                            memberIndices.size(),
                            dominantHour,
                            dominantDow,
                            centroid,
                            topItems);
            rawClusters.add(
                    new DiscoveredCluster(
                            tempSummary,
                            meanMinute,
                            dominantDow,
                            weekend,
                            totalMass,
                            Map.copyOf(itemWeights)));
        }

        // Sort deterministically by mass desc, event count desc, hour asc, dow asc
        rawClusters.sort(
                Comparator.comparingDouble((DiscoveredCluster c) -> -c.recencyWeightedMass())
                        .thenComparingInt(c -> -c.summary().eventCount())
                        .thenComparingInt(c -> c.summary().dominantHourLocal())
                        .thenComparingInt(c -> c.summary().dominantDayOfWeek()));

        List<DiscoveredCluster> numberedClusters = new ArrayList<>(rawClusters.size());
        List<UserClusterSummary> summaries = new ArrayList<>(rawClusters.size());
        int seq = 1;
        for (DiscoveredCluster cluster : rawClusters) {
            UserClusterSummary s = cluster.summary();
            UserClusterSummary named =
                    new UserClusterSummary(
                            "cluster-" + seq++,
                            s.label(),
                            s.eventCount(),
                            s.dominantHourLocal(),
                            s.dominantDayOfWeek(),
                            s.centroid(),
                            s.topItemIds());
            summaries.add(named);
            numberedClusters.add(
                    new DiscoveredCluster(
                            named,
                            cluster.meanMinuteOfDay(),
                            cluster.meanDayOfWeek(),
                            cluster.dominantWeekend(),
                            cluster.recencyWeightedMass(),
                            cluster.itemWeights()));
        }

        return new DiscoveredProfile(
                new UserClusterProfile(tenantId, externalUserId, PROVIDER_ID, summaries),
                List.copyOf(numberedClusters));
    }

    private static String buildRoutineLabel(int hourLocal, boolean weekend) {
        String dayPart = weekend ? "Weekend" : "Weekday";
        String period;
        if (hourLocal >= 5 && hourLocal < 12) {
            period = "Morning";
        } else if (hourLocal >= 12 && hourLocal < 18) {
            period = "Afternoon";
        } else if (hourLocal >= 18 && hourLocal < 22) {
            period = "Evening";
        } else {
            period = "Night Shift";
        }
        return "%s %s Routine (%02dh)".formatted(dayPart, period, hourLocal);
    }
}
