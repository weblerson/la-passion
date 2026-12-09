package io.lapassion.persistence.repository;

import io.lapassion.domain.DomainValidationException;
import io.lapassion.domain.FeedbackEvent;
import io.lapassion.engine.api.FeedbackRepositoryPort;
import io.lapassion.engine.api.UserRepositoryPort;
import io.lapassion.persistence.entity.FeedbackEventEntity;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.transaction.Transactional;
import java.util.UUID;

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
                        .findByExternalId(feedback.tenantId(), feedback.externalUserId())
                        .orElseThrow(
                                () ->
                                        new DomainValidationException(
                                                "NOT_FOUND",
                                                "End user not found for tenant: " + feedback.externalUserId()))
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
}
