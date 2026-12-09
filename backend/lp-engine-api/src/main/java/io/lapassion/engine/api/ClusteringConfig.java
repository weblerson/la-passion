package io.lapassion.engine.api;

/** Configuration parameters for deterministic spatio-temporal clustering. */
public record ClusteringConfig(
        double spatialClusterRadiusMeters,
        int minClusterPoints,
        double halfLifeDays,
        long randomSeed) {

    public static ClusteringConfig defaults() {
        return new ClusteringConfig(150.0, 2, 30.0, 42L);
    }
}
