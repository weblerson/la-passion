package io.lapassion.engine.api;

import io.lapassion.domain.BehavioralEvent;
import io.lapassion.domain.CatalogItem;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/** Immutable snapshot of a single end user's historical interactions within a tenant. */
public record UserHistorySnapshot(
        UUID tenantId,
        String externalUserId,
        String defaultTimezone,
        List<BehavioralEvent> events,
        Map<UUID, CatalogItem> catalogById) {

    public UserHistorySnapshot {
        Objects.requireNonNull(tenantId, "tenantId must not be null.");
        Objects.requireNonNull(externalUserId, "externalUserId must not be null.");
        events = events == null ? List.of() : List.copyOf(events);
        catalogById = catalogById == null ? Map.of() : Map.copyOf(catalogById);
    }
}
