package io.lapassion.engine.api;

import io.lapassion.domain.BehavioralEvent;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Persistence port for idempotent behavioral events (implemented in lp-persistence). */
public interface EventRepositoryPort {
    record IngestionOutcome(BehavioralEvent event, Instant acceptedAt, boolean deduplicated) {}

    IngestionOutcome appendIdempotent(BehavioralEvent event);

    List<BehavioralEvent> listRecentForUser(UUID tenantId, String externalUserId, int limit);

    default List<BehavioralEvent> listRecentForTenant(UUID tenantId, int limit) {
        return List.of();
    }
}
