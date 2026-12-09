package io.lapassion.engine.api;

import io.lapassion.domain.EndUser;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Persistence port for tenant-scoped end users (implemented in lp-persistence). */
public interface UserRepositoryPort {
    record UpsertUserOutcome(EndUser user, boolean created) {}

    UpsertUserOutcome upsert(UUID tenantId, String externalUserId, String displayLabel, String defaultTimezone);

    Optional<EndUser> findByExternalId(UUID tenantId, String externalUserId);

    List<EndUser> list(UUID tenantId, int limit, int offset);

    long count(UUID tenantId);

    boolean deleteAllUserData(UUID tenantId, String externalUserId);
}
