package io.lapassion.persistence.repository;

import io.lapassion.domain.EndUser;
import io.lapassion.engine.api.UserRepositoryPort;
import io.lapassion.persistence.entity.EndUserEntity;
import io.quarkus.panache.common.Sort;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.transaction.Transactional;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.hibernate.query.NativeQuery;
import org.hibernate.type.StandardBasicTypes;

/** PostgreSQL + Panache @TenantId repository adapter for EndUser aggregates. */
@ApplicationScoped
public class PostgresUserRepository implements UserRepositoryPort {

    private final EntityManager entityManager;

    @Inject
    public PostgresUserRepository(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    @Override
    @Transactional
    public UpsertUserOutcome upsert(
            UUID tenantId, String externalUserId, String displayLabel, String defaultTimezone) {
        EndUser validated =
                new EndUser(
                        UUID.randomUUID(),
                        tenantId,
                        externalUserId,
                        displayLabel,
                        defaultTimezone,
                        Instant.now());

        NativeQuery<?> query =
                entityManager
                        .createNativeQuery(
                                """
                                INSERT INTO end_users (
                                    user_id, tenant_id, external_user_id, display_label, default_timezone, created_at
                                ) VALUES (
                                    :userId, :tenantId, :externalUserId, :displayLabel, :defaultTimezone, :createdAt
                                )
                                ON CONFLICT (tenant_id, external_user_id) DO UPDATE SET
                                    display_label = COALESCE(EXCLUDED.display_label, end_users.display_label),
                                    default_timezone = COALESCE(EXCLUDED.default_timezone, end_users.default_timezone)
                                RETURNING user_id, tenant_id, external_user_id, display_label, default_timezone, created_at, (xmax = 0) AS inserted
                                """)
                        .unwrap(NativeQuery.class);

        query.setParameter("userId", validated.userId(), StandardBasicTypes.UUID);
        query.setParameter("tenantId", validated.tenantId(), StandardBasicTypes.UUID);
        query.setParameter("externalUserId", validated.externalUserId(), StandardBasicTypes.STRING);
        query.setParameter("displayLabel", validated.displayLabel(), StandardBasicTypes.STRING);
        query.setParameter("defaultTimezone", validated.defaultTimezone(), StandardBasicTypes.STRING);
        query.setParameter("createdAt", validated.createdAt(), StandardBasicTypes.INSTANT);

        Object[] row = (Object[]) query.getSingleResult();
        EndUser saved =
                new EndUser(
                        PersistenceMappingSupport.toUuid(row[0]),
                        PersistenceMappingSupport.toUuid(row[1]),
                        (String) row[2],
                        (String) row[3],
                        (String) row[4],
                        PersistenceMappingSupport.toInstant(row[5]));
        boolean created = PersistenceMappingSupport.toBoolean(row[6]);
        return new UpsertUserOutcome(saved, created);
    }

    @Override
    public Optional<EndUser> findByExternalId(UUID tenantId, String externalUserId) {
        if (externalUserId == null || externalUserId.isBlank()) {
            return Optional.empty();
        }
        return EndUserEntity.<EndUserEntity>find(
                        "tenantId = ?1 and externalUserId = ?2", tenantId, externalUserId.trim())
                .firstResultOptional()
                .map(EndUserEntity::toDomain);
    }

    @Override
    public List<EndUser> list(UUID tenantId, int limit, int offset) {
        if (limit <= 0) {
            return List.of();
        }
        int safeOffset = Math.max(0, offset);
        return EndUserEntity.<EndUserEntity>find(
                        "tenantId = ?1", Sort.descending("createdAt").and("externalUserId"), tenantId)
                .range(safeOffset, safeOffset + limit - 1)
                .stream()
                .map(EndUserEntity::toDomain)
                .toList();
    }

    @Override
    public long count(UUID tenantId) {
        return EndUserEntity.count("tenantId = ?1", tenantId);
    }

    @Override
    @Transactional
    public boolean deleteAllUserData(UUID tenantId, String externalUserId) {
        if (externalUserId == null || externalUserId.isBlank()) {
            return false;
        }
        entityManager.flush();
        int deleted =
                entityManager
                        .createNativeQuery(
                                "DELETE FROM end_users WHERE tenant_id = :tenantId AND external_user_id = :externalUserId")
                        .unwrap(NativeQuery.class)
                        .setParameter("tenantId", tenantId, StandardBasicTypes.UUID)
                        .setParameter("externalUserId", externalUserId.trim(), StandardBasicTypes.STRING)
                        .executeUpdate();
        entityManager.clear();
        return deleted > 0;
    }
}
