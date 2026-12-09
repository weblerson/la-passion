package io.lapassion.persistence.entity;

import io.lapassion.domain.FeedbackEvent;
import io.lapassion.domain.FeedbackOutcome;
import io.quarkus.hibernate.orm.panache.PanacheEntityBase;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.TenantId;

/** Tenant-isolated JPA entity recording closed-loop recommendation outcomes. */
@Entity
@Table(name = "feedback_events")
public class FeedbackEventEntity extends PanacheEntityBase {

    @Id
    @Column(name = "feedback_id", nullable = false, updatable = false)
    public UUID feedbackId;

    @TenantId
    @Column(name = "tenant_id", nullable = false, updatable = false)
    public UUID tenantId;

    @Column(name = "recommendation_id", nullable = false)
    public UUID recommendationId;

    @Column(name = "user_id", nullable = false)
    public UUID userId;

    @Column(name = "external_user_id", nullable = false, length = 128)
    public String externalUserId;

    @Column(name = "item_id")
    public UUID itemId;

    @Column(name = "rank_position")
    public Integer rankPosition;

    @Enumerated(EnumType.STRING)
    @Column(name = "outcome", nullable = false, length = 32)
    public FeedbackOutcome outcome;

    @Column(name = "occurred_at", nullable = false)
    public Instant occurredAt;

    public FeedbackEvent toDomain() {
        return new FeedbackEvent(
                feedbackId,
                tenantId,
                recommendationId,
                externalUserId,
                itemId,
                rankPosition,
                outcome,
                occurredAt);
    }
}
