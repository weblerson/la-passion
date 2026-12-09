package io.lapassion.domain;

import java.util.List;
import java.util.UUID;

/** Explainable summary of a discovered spatio-temporal behavioral cluster. */
public record UserClusterSummary(
        String clusterId,
        String label,
        int eventCount,
        int dominantHourLocal,
        int dominantDayOfWeek,
        GeoPoint centroid,
        List<UUID> topItemIds) {

    public UserClusterSummary {
        clusterId = ValidationSupport.requireBoundedText(clusterId, "clusterId", 1, 64);
        label = ValidationSupport.requireBoundedText(label, "label", 1, 128);
        if (eventCount < 1) {
            throw new DomainValidationException("VALIDATION_ERROR", "eventCount must be >= 1.");
        }
        if (dominantHourLocal < 0 || dominantHourLocal > 23) {
            throw new DomainValidationException("VALIDATION_ERROR", "dominantHourLocal must be in [0, 23].");
        }
        if (dominantDayOfWeek < 1 || dominantDayOfWeek > 7) {
            throw new DomainValidationException("VALIDATION_ERROR", "dominantDayOfWeek must be in [1, 7].");
        }
        topItemIds = topItemIds == null ? List.of() : List.copyOf(topItemIds);
    }
}
