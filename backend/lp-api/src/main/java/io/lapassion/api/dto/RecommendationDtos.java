package io.lapassion.api.dto;

import io.lapassion.domain.RecommendationResult;
import io.lapassion.domain.ScoredRecommendation;
import io.lapassion.domain.UserClusterSummary;
import io.lapassion.engine.api.UserClusterProfile;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/** Recommendation query & user cluster inspection DTOs matching OpenAPI 3.1 contract. */
public final class RecommendationDtos {

    private RecommendationDtos() {}

    public record RecommendationQueryRequest(
            @NotBlank @Size(max = 128) String externalUserId,
            @Min(1) @Max(50) Integer topK,
            @Valid @NotNull EventDtos.RequestContextInput context) {

        public int effectiveTopK() {
            return topK == null ? 5 : topK;
        }
    }

    public record ScoredRecommendationItem(
            int rank,
            UUID itemId,
            String externalItemId,
            String name,
            String subtitle,
            String category,
            GeoPointDto location,
            double score,
            String confidence,
            List<String> reasonCodes) {

        public static ScoredRecommendationItem fromDomain(ScoredRecommendation rec) {
            return new ScoredRecommendationItem(
                    rec.rank(),
                    rec.itemId(),
                    rec.externalItemId(),
                    rec.name(),
                    rec.subtitle(),
                    rec.category(),
                    GeoPointDto.fromDomain(rec.location()),
                    rec.score(),
                    rec.confidence().name().toLowerCase(Locale.ROOT),
                    rec.reasonCodes());
        }
    }

    public record RecommendationQueryResponse(
            UUID recommendationId,
            String strategy,
            String modelVersion,
            long latencyMs,
            List<ScoredRecommendationItem> recommendations) {

        public static RecommendationQueryResponse fromDomain(RecommendationResult result) {
            return new RecommendationQueryResponse(
                    result.recommendationId(),
                    result.strategy().name().toLowerCase(Locale.ROOT),
                    result.modelVersion(),
                    result.latencyMs(),
                    result.recommendations().stream()
                            .map(ScoredRecommendationItem::fromDomain)
                            .toList());
        }
    }

    public record ClusterSummaryItem(
            String clusterId,
            String label,
            int eventCount,
            int dominantHourLocal,
            int dominantDayOfWeek,
            GeoPointDto centroid,
            List<UUID> topItemIds) {

        public static ClusterSummaryItem fromDomain(UserClusterSummary summary) {
            return new ClusterSummaryItem(
                    summary.clusterId(),
                    summary.label(),
                    summary.eventCount(),
                    summary.dominantHourLocal(),
                    summary.dominantDayOfWeek(),
                    GeoPointDto.fromDomain(summary.centroid()),
                    summary.topItemIds());
        }
    }

    public record UserClustersResponse(
            String externalUserId, String modelVersion, List<ClusterSummaryItem> clusters) {

        public static UserClustersResponse fromDomain(UserClusterProfile profile) {
            return new UserClustersResponse(
                    profile.externalUserId(),
                    profile.modelVersion(),
                    profile.clusters().stream().map(ClusterSummaryItem::fromDomain).toList());
        }
    }
}
