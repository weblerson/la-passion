package io.lapassion.domain;

import java.util.List;
import java.util.UUID;

/** Single ranked candidate returned by a ScoringEngine. */
public record ScoredRecommendation(
        int rank,
        UUID itemId,
        String externalItemId,
        String name,
        String subtitle,
        String category,
        GeoPoint location,
        double score,
        ConfidenceLevel confidence,
        List<String> reasonCodes) {

    public ScoredRecommendation {
        if (rank < 1) {
            throw new DomainValidationException("VALIDATION_ERROR", "rank must be >= 1.");
        }
        ValidationSupport.requireNonNull(itemId, "itemId");
        name = ValidationSupport.requireBoundedText(name, "name", 1, 200);
        if (!Double.isFinite(score) || score < 0.0 || score > 1.0) {
            throw new DomainValidationException("VALIDATION_ERROR", "score must be finite in [0.0, 1.0]: " + score);
        }
        ValidationSupport.requireNonNull(confidence, "confidence");
        reasonCodes = reasonCodes == null ? List.of() : List.copyOf(reasonCodes);
    }
}
