package io.lapassion.persistence.repository;

import io.lapassion.domain.BehavioralEvent;
import io.lapassion.domain.DomainValidationException;
import io.lapassion.domain.EventType;
import io.lapassion.domain.GeoPoint;
import io.lapassion.domain.RequestContext;
import io.lapassion.engine.api.CatalogRepositoryPort;
import io.lapassion.engine.api.EventRepositoryPort;
import io.lapassion.engine.api.UserRepositoryPort;
import io.lapassion.persistence.JsonMapCodec;
import io.lapassion.persistence.entity.BehavioralEventEntity;
import io.quarkus.panache.common.Sort;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.transaction.Transactional;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.hibernate.query.NativeQuery;
import org.hibernate.type.StandardBasicTypes;

/**
 * PostgreSQL + PostGIS repository adapter for BehavioralEvent ingestion and lookup.
 * Uses atomic ON CONFLICT (tenant_id, idempotency_key) DO NOTHING RETURNING * to eliminate duplicate race conditions.
 */
@ApplicationScoped
public class PostgresEventRepository implements EventRepositoryPort {

    private final EntityManager entityManager;
    private final UserRepositoryPort userRepository;
    private final CatalogRepositoryPort catalogRepository;
    private final JsonMapCodec jsonMapCodec;

    @Inject
    public PostgresEventRepository(
            EntityManager entityManager,
            UserRepositoryPort userRepository,
            CatalogRepositoryPort catalogRepository,
            JsonMapCodec jsonMapCodec) {
        this.entityManager = entityManager;
        this.userRepository = userRepository;
        this.catalogRepository = catalogRepository;
        this.jsonMapCodec = jsonMapCodec;
    }

    @Override
    @Transactional
    public IngestionOutcome appendIdempotent(BehavioralEvent event) {
        catalogRepository
                .findById(event.tenantId(), event.itemId())
                .orElseThrow(
                        () ->
                                new DomainValidationException(
                                        "NOT_FOUND",
                                        "Catalog item not found for tenant: " + event.itemId()));

        UUID userId =
                userRepository
                        .upsert(
                                event.tenantId(),
                                event.externalUserId(),
                                null,
                                event.context().timezone())
                        .user()
                        .userId();

        RequestContext ctx = event.context();
        String originExpr =
                ctx.origin() != null
                        ? "ST_SetSRID(ST_MakePoint(:lon, :lat), 4326)::geography"
                        : "NULL";

        String sql =
                """
                INSERT INTO behavioral_events (
                    event_id, tenant_id, user_id, external_user_id, idempotency_key,
                    event_type, item_id, occurred_at, timezone, utc_offset_minutes,
                    origin, channel, extra, weight
                ) VALUES (
                    :eventId, :tenantId, :userId, :externalUserId, :idempotencyKey,
                    :eventType, :itemId, :occurredAt, :timezone, :utcOffsetMinutes,
                    %s,
                    :channel, CAST(:extraJson AS jsonb), :weight
                )
                ON CONFLICT (tenant_id, idempotency_key) DO NOTHING
                RETURNING event_id, accepted_at
                """
                        .formatted(originExpr);

        NativeQuery<?> insertQuery = entityManager.createNativeQuery(sql).unwrap(NativeQuery.class);
        insertQuery.setParameter("eventId", event.eventId(), StandardBasicTypes.UUID);
        insertQuery.setParameter("tenantId", event.tenantId(), StandardBasicTypes.UUID);
        insertQuery.setParameter("userId", userId, StandardBasicTypes.UUID);
        insertQuery.setParameter("externalUserId", event.externalUserId(), StandardBasicTypes.STRING);
        insertQuery.setParameter("idempotencyKey", event.idempotencyKey(), StandardBasicTypes.STRING);
        insertQuery.setParameter("eventType", event.eventType().name(), StandardBasicTypes.STRING);
        insertQuery.setParameter("itemId", event.itemId(), StandardBasicTypes.UUID);
        insertQuery.setParameter("occurredAt", ctx.occurredAt(), StandardBasicTypes.INSTANT);
        insertQuery.setParameter("timezone", ctx.timezone(), StandardBasicTypes.STRING);
        insertQuery.setParameter("utcOffsetMinutes", ctx.utcOffsetMinutes(), StandardBasicTypes.INTEGER);
        insertQuery.setParameter("channel", ctx.channel(), StandardBasicTypes.STRING);
        insertQuery.setParameter("extraJson", jsonMapCodec.toJson(ctx.extra()), StandardBasicTypes.STRING);
        insertQuery.setParameter("weight", event.weight(), StandardBasicTypes.DOUBLE);
        if (ctx.origin() != null) {
            insertQuery.setParameter("lon", ctx.origin().lon(), StandardBasicTypes.DOUBLE);
            insertQuery.setParameter("lat", ctx.origin().lat(), StandardBasicTypes.DOUBLE);
        }

        List<?> insertedRows = insertQuery.getResultList();
        if (!insertedRows.isEmpty()) {
            Object[] row = (Object[]) insertedRows.getFirst();
            Instant acceptedAt = PersistenceMappingSupport.toInstant(row[1]);
            return new IngestionOutcome(event, acceptedAt, false);
        }

        return findExistingByIdempotencyKey(event.tenantId(), event.idempotencyKey());
    }

    @Override
    public List<BehavioralEvent> listRecentForUser(UUID tenantId, String externalUserId, int limit) {
        if (limit <= 0 || externalUserId == null || externalUserId.isBlank()) {
            return List.of();
        }
        return BehavioralEventEntity.<BehavioralEventEntity>find(
                        "tenantId = ?1 and externalUserId = ?2",
                        Sort.descending("occurredAt").and("acceptedAt"),
                        tenantId,
                        externalUserId.trim())
                .range(0, limit - 1)
                .stream()
                .map(BehavioralEventEntity::toDomain)
                .toList();
    }

    @Override
    public List<BehavioralEvent> listRecentForTenant(UUID tenantId, int limit) {
        if (limit <= 0) {
            return List.of();
        }
        return BehavioralEventEntity.<BehavioralEventEntity>find(
                        "tenantId = ?1",
                        Sort.descending("occurredAt").and("acceptedAt"),
                        tenantId)
                .range(0, limit - 1)
                .stream()
                .map(BehavioralEventEntity::toDomain)
                .toList();
    }

    private IngestionOutcome findExistingByIdempotencyKey(UUID tenantId, String idempotencyKey) {
        Object[] row =
                (Object[])
                        entityManager
                                .createNativeQuery(
                                        """
                                        SELECT event_id, tenant_id, external_user_id, idempotency_key,
                                               event_type, item_id, occurred_at, timezone, utc_offset_minutes,
                                               ST_Y(origin::geometry) AS lat, ST_X(origin::geometry) AS lon,
                                               channel, extra::text, weight, accepted_at
                                        FROM behavioral_events
                                        WHERE tenant_id = :tenantId AND idempotency_key = :idempotencyKey
                                        """)
                                .unwrap(NativeQuery.class)
                                .setParameter("tenantId", tenantId, StandardBasicTypes.UUID)
                                .setParameter("idempotencyKey", idempotencyKey, StandardBasicTypes.STRING)
                                .getSingleResult();

        GeoPoint origin = PersistenceMappingSupport.toGeoPoint(row[9], row[10]);
        Map<String, Object> extra = jsonMapCodec.fromJson((String) row[12]);
        RequestContext existingContext =
                new RequestContext(
                        PersistenceMappingSupport.toInstant(row[6]),
                        (String) row[7],
                        PersistenceMappingSupport.toInteger(row[8]),
                        origin,
                        (String) row[11],
                        extra);

        BehavioralEvent existing =
                new BehavioralEvent(
                        PersistenceMappingSupport.toUuid(row[0]),
                        PersistenceMappingSupport.toUuid(row[1]),
                        (String) row[2],
                        (String) row[3],
                        EventType.valueOf((String) row[4]),
                        PersistenceMappingSupport.toUuid(row[5]),
                        existingContext,
                        PersistenceMappingSupport.toDouble(row[13]));

        Instant acceptedAt = PersistenceMappingSupport.toInstant(row[14]);
        return new IngestionOutcome(existing, acceptedAt, true);
    }
}
