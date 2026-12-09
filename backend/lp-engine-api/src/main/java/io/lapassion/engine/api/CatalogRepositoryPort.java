package io.lapassion.engine.api;

import io.lapassion.domain.CatalogItem;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Persistence port for tenant-scoped catalog items (implemented in lp-persistence). */
public interface CatalogRepositoryPort {
    CatalogItem upsert(UUID tenantId, CatalogItem item);

    Optional<CatalogItem> findById(UUID tenantId, UUID itemId);

    List<CatalogItem> list(UUID tenantId, String category, int limit, int offset);

    long count(UUID tenantId, String category);
}
