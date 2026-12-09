package io.lapassion.domain;

import java.time.Instant;
import java.util.UUID;
import java.util.regex.Pattern;

/** Integrating client application isolated across data, models, and credentials. */
public record Tenant(
        UUID tenantId,
        String slug,
        String name,
        TenantVertical vertical,
        TenantStatus status,
        int retentionDays,
        Instant createdAt) {

    private static final Pattern SLUG_PATTERN = Pattern.compile("^[a-z0-9][a-z0-9-]{2,63}$");

    public Tenant {
        ValidationSupport.requireNonNull(tenantId, "tenantId");
        slug = ValidationSupport.requireBoundedText(slug, "slug", 3, 64);
        if (!SLUG_PATTERN.matcher(slug).matches()) {
            throw new DomainValidationException(
                    "VALIDATION_ERROR",
                    "slug must be lowercase kebab-case (3..64 chars): " + slug);
        }
        name = ValidationSupport.requireBoundedText(name, "name", 1, 128);
        ValidationSupport.requireNonNull(vertical, "vertical");
        ValidationSupport.requireNonNull(status, "status");
        if (retentionDays < 7) {
            throw new DomainValidationException("VALIDATION_ERROR", "retentionDays must be >= 7.");
        }
        ValidationSupport.requireNonNull(createdAt, "createdAt");
    }
}
