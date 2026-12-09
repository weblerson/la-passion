package io.lapassion.persistence.repository;

import io.lapassion.domain.FeedbackEvent;
import io.lapassion.engine.api.FeedbackRepositoryPort;
import io.lapassion.engine.api.UserRepositoryPort;
import io.lapassion.persistence.entity.FeedbackEventEntity;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.transaction.Transactional;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.hibernate.query.NativeQuery;
import org.hibernate.type.StandardBasicTypes;

/** PostgreSQL + Panache @TenantId repository adapter for FeedbackEvent outcomes. */
@ApplicationScoped
public class PostgresFeedbackRepository implements FeedbackRepositoryPort {

    private final EntityManager entityManager;
    private final UserRepositoryPort userRepository;

    @Inject
    public PostgresFeedbackRepository(
            EntityManager entityManager, UserRepositoryPort userRepository) {
        this.entityManager = entityManager;
        this.userRepository = userRepository;
    }

    @Override
    @Transactional
    public FeedbackEvent record(FeedbackEvent feedback) {
        UUID userId =
                userRepository
                        .upsert(feedback.tenantId(), feedback.externalUserId(), null, null)
                        .user()
                        .userId();

        FeedbackEventEntity entity = new FeedbackEventEntity();
        entity.feedbackId = feedback.feedbackId();
        entity.tenantId = feedback.tenantId();
        entity.recommendationId = feedback.recommendationId();
        entity.userId = userId;
        entity.externalUserId = feedback.externalUserId();
        entity.itemId = feedback.itemId();
        entity.rankPosition = feedback.rankPosition();
        entity.outcome = feedback.outcome();
        entity.occurredAt = feedback.occurredAt();
        entityManager.persist(entity);
        entityManager.flush();

        return entity.toDomain();
    }

    @Override
    @Transactional
    public List<FeedbackEvent> listRecentForUser(
            UUID tenantId, String externalUserId, Instant since, int limit) {
        int clampedLimit = Math.max(1, Math.min(limit, 500));
        return entityManager
                .createQuery(
                        """
                        SELECT f FROM FeedbackEventEntity f
                        WHERE f.tenantId = :tenantId
                          AND f.externalUserId = :externalUserId
                          AND f.occurredAt >= :since
                        ORDER BY f.occurredAt DESC
                        """,
                        FeedbackEventEntity.class)
                .setParameter("tenantId", tenantId)
                .setParameter("externalUserId", externalUserId)
                .setParameter("since", since)
                .setMaxResults(clampedLimit)
                .getResultList()
                .stream()
                .map(FeedbackEventEntity::toDomain)
                .toList();
    }

    @Override
    @Transactional
    public FeedbackMetricsSnapshot summarizeForTenant(UUID tenantId, Instant since) {
        String sql =
                """
                SELECT
                    COUNT(*) FILTER (WHERE outcome = 'IMPRESSION') AS impressions,
                    COUNT(*) FILTER (WHERE outcome = 'ACCEPTED') AS accepted_count,
                    COUNT(*) FILTER (WHERE outcome = 'ACCEPTED' AND rank_position = 1) AS accepted_at_1_count,
                    COUNT(*) FILTER (WHERE outcome = 'DISMISSED') AS dismissed_count,
                    COUNT(*) FILTER (WHERE outcome = 'OVERRIDDEN') AS overridden_count
                FROM feedback_events
                WHERE tenant_id = :tenantId
                  AND occurred_at >= :since
                """;
        NativeQuery<?> query = entityManager.createNativeQuery(sql).unwrap(NativeQuery.class);
        query.setParameter("tenantId", tenantId, StandardBasicTypes.UUID);
        query.setParameter("since", since, StandardBasicTypes.INSTANT);
        Object[] row = (Object[]) query.getSingleResult();
        return new FeedbackMetricsSnapshot(
                ((Number) row[0]).longValue(),
                ((Number) row[1]).longValue(),
                ((Number) row[2]).longValue(),
                ((Number) row[3]).longValue(),
                ((Number) row[4]).longValue());
    }
}
