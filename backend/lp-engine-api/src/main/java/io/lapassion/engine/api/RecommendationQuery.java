package io.lapassion.engine.api;

import io.lapassion.domain.DomainValidationException;
import io.lapassion.domain.RequestContext;
import java.util.Objects;
import java.util.UUID;

/** Contextual recommendation query scoped to one tenant and one end user. */
public record RecommendationQuery(
        UUID tenantId,
        String externalUserId,
        int topK,
        RequestContext context) {

    public RecommendationQuery {
        Objects.requireNonNull(tenantId, "tenantId must not be null.");
        if (externalUserId == null || externalUserId.isBlank()) {
            throw new DomainValidationException("VALIDATION_ERROR", "externalUserId must not be blank.");
        }
        externalUserId = externalUserId.trim();
        topK = Math.clamp(topK, 1, 50);
        Objects.requireNonNull(context, "context must not be null.");
    }
}
