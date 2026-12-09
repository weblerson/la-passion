package io.lapassion.domain;

import java.time.Instant;
import java.util.UUID;

/** Closed-loop outcome linked to a served RecommendationResult. */
public record FeedbackEvent(
        UUID feedbackId,
        UUID tenantId,
        UUID recommendationId,
        String externalUserId,
        UUID itemId,
        Integer rankPosition,
        FeedbackOutcome outcome,
        Instant occurredAt) {

    public FeedbackEvent {
        ValidationSupport.requireNonNull(feedbackId, "feedbackId");
        ValidationSupport.requireNonNull(tenantId, "tenantId");
        ValidationSupport.requireNonNull(recommendationId, "recommendationId");
        externalUserId = ValidationSupport.requireBoundedText(externalUserId, "externalUserId", 1, 128);
        if (rankPosition != null && rankPosition < 1) {
            throw new DomainValidationException("VALIDATION_ERROR", "rankPosition must be >= 1.");
        }
        ValidationSupport.requireNonNull(outcome, "outcome");
        occurredAt = occurredAt == null ? Instant.now() : occurredAt;
    }
}
