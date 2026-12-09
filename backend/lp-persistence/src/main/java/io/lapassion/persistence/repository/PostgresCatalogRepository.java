package io.lapassion.persistence.repository;

import io.lapassion.domain.CatalogItem;
import io.lapassion.domain.GeoPoint;
import io.lapassion.engine.api.CatalogRepositoryPort;
import io.lapassion.persistence.JsonMapCodec;
import io.lapassion.persistence.entity.CatalogItemEntity;
import io.quarkus.panache.common.Sort;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.transaction.Transactional;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.hibernate.query.NativeQuery;
import org.hibernate.type.StandardBasicTypes;

/** PostgreSQL + PostGIS repository adapter for CatalogItem aggregates. */
@ApplicationScoped
public class PostgresCatalogRepository implements CatalogRepositoryPort {

    private final EntityManager entityManager;
    private final JsonMapCodec jsonMapCodec;

    @Inject
    public PostgresCatalogRepository(EntityManager entityManager, JsonMapCodec jsonMapCodec) {
        this.entityManager = entityManager;
        this.jsonMapCodec = jsonMapCodec;
    }

    @Override
    @Transactional
    public UpsertCatalogOutcome upsert(UUID tenantId, CatalogItem item) {
        CatalogItem scoped =
                new CatalogItem(
                        item.itemId(),
                        tenantId,
                        item.externalItemId(),
                        item.name(),
                        item.subtitle(),
                        item.category(),
                        item.location(),
                        item.attributes());

        String locationExpr =
                scoped.location() != null
                        ? "ST_SetSRID(ST_MakePoint(:lon, :lat), 4326)::geography"
                        : "NULL";

        String conflictClause =
                scoped.externalItemId() != null
                        ? """
                          ON CONFLICT (tenant_id, external_item_id) DO UPDATE SET
                              name = EXCLUDED.name,
                              subtitle = COALESCE(EXCLUDED.subtitle, catalog_items.subtitle),
                              category = COALESCE(EXCLUDED.category, catalog_items.category),
                              location = COALESCE(EXCLUDED.location, catalog_items.location),
                              attributes = CASE
                                  WHEN EXCLUDED.attributes = '{}'::jsonb THEN catalog_items.attributes
                                  ELSE EXCLUDED.attributes
                              END
                          """
                        : "";

        String sql =
                """
                INSERT INTO catalog_items (
                    item_id, tenant_id, external_item_id, name, subtitle, category, location, attributes, created_at
                ) VALUES (
                    :itemId, :tenantId, :externalItemId, :name, :subtitle, :category,
                    %s,
                    CAST(:attributesJson AS jsonb),
                    :createdAt
                )
                %s
                RETURNING item_id, tenant_id, external_item_id, name, subtitle, category,
                          ST_Y(location::geometry) AS lat, ST_X(location::geometry) AS lon,
                          attributes::text, (xmax = 0) AS inserted
                """
                        .formatted(locationExpr, conflictClause);

        NativeQuery<?> query = entityManager.createNativeQuery(sql).unwrap(NativeQuery.class);
        query.setParameter("itemId", scoped.itemId(), StandardBasicTypes.UUID);
        query.setParameter("tenantId", scoped.tenantId(), StandardBasicTypes.UUID);
        query.setParameter("externalItemId", scoped.externalItemId(), StandardBasicTypes.STRING);
        query.setParameter("name", scoped.name(), StandardBasicTypes.STRING);
        query.setParameter("subtitle", scoped.subtitle(), StandardBasicTypes.STRING);
        query.setParameter("category", scoped.category(), StandardBasicTypes.STRING);
        query.setParameter("attributesJson", jsonMapCodec.toJson(scoped.attributes()), StandardBasicTypes.STRING);
        query.setParameter("createdAt", Instant.now(), StandardBasicTypes.INSTANT);
        if (scoped.location() != null) {
            query.setParameter("lon", scoped.location().lon(), StandardBasicTypes.DOUBLE);
            query.setParameter("lat", scoped.location().lat(), StandardBasicTypes.DOUBLE);
        }

        Object[] row = (Object[]) query.getSingleResult();
        GeoPoint point = PersistenceMappingSupport.toGeoPoint(row[6], row[7]);
        Map<String, Object> attrs = jsonMapCodec.fromJson((String) row[8]);
        CatalogItem saved =
                new CatalogItem(
                        PersistenceMappingSupport.toUuid(row[0]),
                        PersistenceMappingSupport.toUuid(row[1]),
                        (String) row[2],
                        (String) row[3],
                        (String) row[4],
                        (String) row[5],
                        point,
                        attrs);
        boolean created = PersistenceMappingSupport.toBoolean(row[9]);
        return new UpsertCatalogOutcome(saved, created);
    }

    @Override
    public Optional<CatalogItem> findById(UUID tenantId, UUID itemId) {
        if (itemId == null) {
            return Optional.empty();
        }
        return CatalogItemEntity.<CatalogItemEntity>find(
                        "tenantId = ?1 and itemId = ?2", tenantId, itemId)
                .firstResultOptional()
                .map(CatalogItemEntity::toDomain);
    }

    @Override
    public Optional<CatalogItem> findByExternalId(UUID tenantId, String externalItemId) {
        if (externalItemId == null || externalItemId.isBlank()) {
            return Optional.empty();
        }
        return CatalogItemEntity.<CatalogItemEntity>find(
                        "tenantId = ?1 and externalItemId = ?2", tenantId, externalItemId.trim())
                .firstResultOptional()
                .map(CatalogItemEntity::toDomain);
    }

    @Override
    public List<CatalogItem> list(UUID tenantId, String category, int limit, int offset) {
        if (limit <= 0) {
            return List.of();
        }
        int safeOffset = Math.max(0, offset);
        String normalizedCategory = normalizeCategory(category);
        if (normalizedCategory == null) {
            return CatalogItemEntity.<CatalogItemEntity>find(
                            "tenantId = ?1", Sort.descending("createdAt").and("name"), tenantId)
                    .range(safeOffset, safeOffset + limit - 1)
                    .stream()
                    .map(CatalogItemEntity::toDomain)
                    .toList();
        }
        return CatalogItemEntity.<CatalogItemEntity>find(
                        "tenantId = ?1 and category = ?2",
                        Sort.descending("createdAt").and("name"),
                        tenantId,
                        normalizedCategory)
                .range(safeOffset, safeOffset + limit - 1)
                .stream()
                .map(CatalogItemEntity::toDomain)
                .toList();
    }

    @Override
    public long count(UUID tenantId, String category) {
        String normalizedCategory = normalizeCategory(category);
        if (normalizedCategory == null) {
            return CatalogItemEntity.count("tenantId = ?1", tenantId);
        }
        return CatalogItemEntity.count("tenantId = ?1 and category = ?2", tenantId, normalizedCategory);
    }

    private static String normalizeCategory(String category) {
        if (category == null) {
            return null;
        }
        String trimmed = category.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
