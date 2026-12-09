package io.lapassion.domain;

import java.time.Instant;
import java.time.ZoneId;
import java.util.UUID;

/** Pseudonymous end user strictly scoped to a single Tenant. */
public record EndUser(
        UUID userId,
        UUID tenantId,
        String externalUserId,
        String displayLabel,
        String defaultTimezone,
        Instant createdAt) {

    public EndUser {
        ValidationSupport.requireNonNull(userId, "userId");
        ValidationSupport.requireNonNull(tenantId, "tenantId");
        externalUserId = ValidationSupport.requireBoundedText(externalUserId, "externalUserId", 1, 128);
        displayLabel = ValidationSupport.optionalBoundedText(displayLabel, "displayLabel", 128);
        defaultTimezone = ValidationSupport.optionalBoundedText(defaultTimezone, "defaultTimezone", 64);
        if (defaultTimezone != null) {
            try {
                ZoneId.of(defaultTimezone);
            } catch (Exception ex) {
                throw new DomainValidationException("VALIDATION_ERROR", "Invalid IANA timezone: " + defaultTimezone);
            }
        }
        ValidationSupport.requireNonNull(createdAt, "createdAt");
    }
}
