package io.lapassion.api.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

/** Online recommendation quality and serving telemetry DTOs matching OpenAPI 3.1 contract. */
public final class MetricsDtos {

    private MetricsDtos() {}

    public record MetricsSummaryResponse(
            int windowHours,
            long totalQueries,
            long impressions,
            long acceptedCount,
            long dismissedCount,
            long overriddenCount,
            @JsonProperty("acceptance_rate_at_1") double acceptanceRateAt1,
            double acceptanceRateAtK,
            double fallbackRatio,
            double cacheHitRatio,
            double latencyP50Ms,
            double latencyP95Ms) {}
}
