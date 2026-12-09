package io.lapassion.engine.smile;

import io.lapassion.domain.CatalogItem;
import io.lapassion.domain.GeoPoint;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import smile.clustering.Clustering;
import smile.clustering.DBSCAN;
import smile.math.distance.Distance;

/**
 * Uses SMILE DBSCAN with geodesic Haversine distance to merge nearby GPS coordinates
 * (e.g., repeated pickups/dropoffs within 150 m) into canonical physical venue clusters.
 */
final class SpatialPlaceClusterer {

    private static final Distance<CatalogItem> HAVERSINE_ITEM_DISTANCE =
            (a, b) -> a.location().distanceMetersTo(b.location());

    private SpatialPlaceClusterer() {}

    record SpatialResolution(
            Map<UUID, UUID> canonicalItemByItemId,
            Map<UUID, GeoPoint> canonicalCentroidByItemId,
            int spatialClusterCount) {}

    static SpatialResolution coalesceCatalog(
            Collection<CatalogItem> items,
            Map<UUID, Double> itemActivityWeights,
            double radiusMeters) {
        List<CatalogItem> geoItems =
                items.stream()
                        .filter(item -> item.location() != null)
                        .sorted(Comparator.comparing(CatalogItem::itemId))
                        .toList();

        Map<UUID, UUID> canonicalByItem = new LinkedHashMap<>();
        Map<UUID, GeoPoint> centroidByItem = new LinkedHashMap<>();
        if (geoItems.size() < 2 || radiusMeters <= 0.0) {
            for (CatalogItem item : items) {
                canonicalByItem.put(item.itemId(), item.itemId());
                if (item.location() != null) {
                    centroidByItem.put(item.itemId(), item.location());
                }
            }
            return new SpatialResolution(canonicalByItem, centroidByItem, 0);
        }

        CatalogItem[] array = geoItems.toArray(CatalogItem[]::new);
        // SMILE DBSCAN's minPts excludes the query point itself, so minNeighbors=1 merges >= 2 pins within radius
        DBSCAN<CatalogItem> dbscan = DBSCAN.fit(array, HAVERSINE_ITEM_DISTANCE, 1, radiusMeters);
        int[] labels = dbscan.group();

        Map<Integer, List<CatalogItem>> groups = new HashMap<>();
        for (int i = 0; i < array.length; i++) {
            int cluster = labels[i];
            if (cluster != Clustering.OUTLIER) {
                groups.computeIfAbsent(cluster, ignored -> new ArrayList<>()).add(array[i]);
            } else {
                CatalogItem single = array[i];
                canonicalByItem.put(single.itemId(), single.itemId());
                centroidByItem.put(single.itemId(), single.location());
            }
        }

        int spatialClusters = 0;
        for (List<CatalogItem> members : groups.values()) {
            spatialClusters++;
            CatalogItem representative =
                    members.stream()
                            .max(
                                    Comparator.<CatalogItem>comparingDouble(
                                                    item ->
                                                            itemActivityWeights.getOrDefault(
                                                                    item.itemId(), 0.0))
                                            .thenComparing(CatalogItem::itemId))
                            .orElse(members.getFirst());

            double weightSum = 0.0;
            double latSum = 0.0;
            double lonSum = 0.0;
            for (CatalogItem member : members) {
                double w = Math.max(1.0, itemActivityWeights.getOrDefault(member.itemId(), 1.0));
                latSum += member.location().lat() * w;
                lonSum += member.location().lon() * w;
                weightSum += w;
            }
            GeoPoint centroid = new GeoPoint(latSum / weightSum, lonSum / weightSum);
            for (CatalogItem member : members) {
                canonicalByItem.put(member.itemId(), representative.itemId());
                centroidByItem.put(member.itemId(), centroid);
            }
        }

        for (CatalogItem item : items) {
            canonicalByItem.putIfAbsent(item.itemId(), item.itemId());
        }
        return new SpatialResolution(canonicalByItem, centroidByItem, spatialClusters);
    }
}
