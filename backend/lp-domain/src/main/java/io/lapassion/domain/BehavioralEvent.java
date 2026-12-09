package io.lapassion.domain;

import java.util.UUID;

/** Immutable timestamped interaction between an EndUser and a CatalogItem under RequestContext. */
public record BehavioralEvent(
        UUID eventId,
        UUID tenantId,
        String externalUserId,
        String idempotencyKey,
        EventType eventType,
        UUID itemId,
        RequestContext context,
        double weight) {

    public BehavioralEvent {
        ValidationSupport.requireNonNull(eventId, "eventId");
        ValidationSupport.requireNonNull(tenantId, "tenantId");
        externalUserId = ValidationSupport.requireBoundedText(externalUserId, "externalUserId", 1, 128);
        idempotencyKey = ValidationSupport.optionalBoundedText(idempotencyKey, "idempotencyKey", 128);
        ValidationSupport.requireNonNull(eventType, "eventType");
        ValidationSupport.requireNonNull(itemId, "itemId");
        ValidationSupport.requireNonNull(context, "context");
        if (!Double.isFinite(weight) || weight <= 0.0 || weight > 100.0) {
            throw new DomainValidationException("VALIDATION_ERROR", "weight must be finite in (0.0, 100.0]: " + weight);
        }
    }
}
