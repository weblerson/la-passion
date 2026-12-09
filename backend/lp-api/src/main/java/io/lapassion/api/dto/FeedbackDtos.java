package io.lapassion.api.dto;

import io.lapassion.api.http.ApiException;
import io.lapassion.domain.FeedbackEvent;
import io.lapassion.domain.FeedbackOutcome;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.Locale;
import java.util.UUID;

/** Closed-loop feedback request/response DTOs matching OpenAPI 3.1 contract. */
public final class FeedbackDtos {

    private FeedbackDtos() {}

    public record FeedbackEventRequest(
            @NotNull UUID recommendationId,
            @NotBlank @Size(max = 128) String externalUserId,
            UUID itemId,
            @Min(1) Integer rankPosition,
            @NotBlank String outcome,
            Instant occurredAt) {

        public FeedbackOutcome parseOutcome() {
            String normalized = outcome.trim().toUpperCase(Locale.ROOT);
            try {
                return FeedbackOutcome.valueOf(normalized);
            } catch (IllegalArgumentException ex) {
                throw ApiException.validation("Unsupported feedback outcome: " + outcome);
            }
        }

        public FeedbackEvent toDomain(UUID tenantId) {
            return new FeedbackEvent(
                    UUID.randomUUID(),
                    tenantId,
                    recommendationId,
                    externalUserId,
                    itemId,
                    rankPosition,
                    parseOutcome(),
                    occurredAt == null ? Instant.now() : occurredAt);
        }
    }

    public record FeedbackEventResponse(UUID feedbackId, Instant recordedAt) {

        public static FeedbackEventResponse fromDomain(FeedbackEvent event) {
            return new FeedbackEventResponse(event.feedbackId(), event.occurredAt());
        }
    }
}
