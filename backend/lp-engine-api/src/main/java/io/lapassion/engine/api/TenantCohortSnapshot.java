package io.lapassion.engine.api;

import io.lapassion.domain.BehavioralEvent;
import io.lapassion.domain.CatalogItem;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/** Tenant-scoped contextual popularity and cohort priors for cold-start fallback. */
public record TenantCohortSnapshot(
        UUID tenantId,
        List<CatalogItem> popularItems,
        List<BehavioralEvent> cohortEvents) {

    public TenantCohortSnapshot(UUID tenantId, List<CatalogItem> popularItems) {
        this(tenantId, popularItems, List.of());
    }

    public TenantCohortSnapshot {
        Objects.requireNonNull(tenantId, "tenantId must not be null.");
        popularItems = popularItems == null ? List.of() : List.copyOf(popularItems);
        cohortEvents = cohortEvents == null ? List.of() : List.copyOf(cohortEvents);
    }
}
