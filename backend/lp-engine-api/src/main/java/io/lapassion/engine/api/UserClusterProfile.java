package io.lapassion.engine.api;

import io.lapassion.domain.UserClusterSummary;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/** Discovered behavioral cluster profile for one tenant-scoped user. */
public record UserClusterProfile(
        UUID tenantId,
        String externalUserId,
        String modelVersion,
        List<UserClusterSummary> clusters) {

    public UserClusterProfile {
        Objects.requireNonNull(tenantId, "tenantId must not be null.");
        Objects.requireNonNull(externalUserId, "externalUserId must not be null.");
        Objects.requireNonNull(modelVersion, "modelVersion must not be null.");
        clusters = clusters == null ? List.of() : List.copyOf(clusters);
    }
}
