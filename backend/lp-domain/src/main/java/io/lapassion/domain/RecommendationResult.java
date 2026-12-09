package io.lapassion.domain;

import java.util.List;
import java.util.UUID;

/** Complete recommendation response emitted by a ScoringEngine. */
public record RecommendationResult(
        UUID recommendationId,
        RecommendationStrategy strategy,
        String modelVersion,
        long latencyMs,
        List<ScoredRecommendation> recommendations) {

    public RecommendationResult {
        ValidationSupport.requireNonNull(recommendationId, "recommendationId");
        ValidationSupport.requireNonNull(strategy, "strategy");
        modelVersion = ValidationSupport.requireBoundedText(modelVersion, "modelVersion", 1, 64);
        if (latencyMs < 0) {
            throw new DomainValidationException("VALIDATION_ERROR", "latencyMs must be >= 0.");
        }
        recommendations = recommendations == null ? List.of() : List.copyOf(recommendations);
    }
}
