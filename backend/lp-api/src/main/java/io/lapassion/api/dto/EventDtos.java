package io.lapassion.api.dto;

import io.lapassion.api.http.ApiException;
import io.lapassion.domain.EventType;
import io.lapassion.domain.RequestContext;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/** Behavioral event ingestion DTOs matching OpenAPI 3.1 contract. */
public final class EventDtos {

    private EventDtos() {}

    public record RequestContextInput(
            Instant occurredAt,
            @Size(max = 64) String timezone,
            @Min(-720) @Max(840) Integer utcOffsetMinutes,
            @Valid GeoPointDto origin,
            @Size(max = 64) String channel,
            Map<String, Object> extra) {

        public RequestContext toDomain() {
            return new RequestContext(
                    occurredAt,
                    timezone,
                    utcOffsetMinutes,
                    origin == null ? null : origin.toDomain(),
                    channel,
                    extra);
        }
    }

    public record IngestEventRequest(
            @Size(max = 128) String idempotencyKey,
            @NotBlank @Size(max = 128) String externalUserId,
            @NotBlank String eventType,
            UUID itemId,
            @Valid CatalogDtos.CatalogItemInput item,
            @Valid @NotNull RequestContextInput context,
            Double weight) {

        public EventType parseEventType() {
            if (eventType == null || eventType.isBlank()) {
                throw ApiException.validation("event_type must not be blank.");
            }
            try {
                return EventType.valueOf(eventType.trim().toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException ex) {
                throw ApiException.validation("Unsupported event_type: " + eventType);
            }
        }
    }

    public record IngestEventResponse(
            UUID eventId, UUID itemId, boolean deduplicated, Instant acceptedAt) {}

    public record BatchIngestEventsRequest(
            @NotNull @Size(min = 1, max = 500) List<@Valid IngestEventRequest> events) {}

    public record BatchIngestEventsResponse(
            int acceptedCount, int deduplicatedCount, List<IngestEventResponse> results) {}
}
