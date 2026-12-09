package io.lapassion.persistence.entity;

import io.lapassion.domain.BehavioralEvent;
import io.lapassion.domain.EventType;
import io.lapassion.domain.RequestContext;
import io.lapassion.persistence.GeometrySupport;
import io.quarkus.hibernate.orm.panache.PanacheEntityBase;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.TenantId;
import org.hibernate.type.SqlTypes;
import org.locationtech.jts.geom.Point;

/** Tenant-isolated JPA entity storing idempotent spatio-temporal behavioral events. */
@Entity
@Table(name = "behavioral_events")
public class BehavioralEventEntity extends PanacheEntityBase {

    @Id
    @Column(name = "event_id", nullable = false, updatable = false)
    public UUID eventId;

    @TenantId
    @Column(name = "tenant_id", nullable = false, updatable = false)
    public UUID tenantId;

    @Column(name = "user_id", nullable = false)
    public UUID userId;

    @Column(name = "external_user_id", nullable = false, length = 128)
    public String externalUserId;

    @Column(name = "idempotency_key", length = 128)
    public String idempotencyKey;

    @Enumerated(EnumType.STRING)
    @Column(name = "event_type", nullable = false, length = 32)
    public EventType eventType;

    @Column(name = "item_id", nullable = false)
    public UUID itemId;

    @Column(name = "occurred_at", nullable = false)
    public Instant occurredAt;

    @Column(name = "timezone", length = 64)
    public String timezone;

    @Column(name = "utc_offset_minutes")
    public Integer utcOffsetMinutes;

    @JdbcTypeCode(SqlTypes.GEOGRAPHY)
    @Column(name = "origin", columnDefinition = "geography(Point, 4326)")
    public Point origin;

    @Column(name = "channel", length = 64)
    public String channel;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "extra", nullable = false, columnDefinition = "jsonb")
    public Map<String, Object> extra;

    @Column(name = "weight", nullable = false)
    public double weight;

    @Column(name = "accepted_at", nullable = false)
    public Instant acceptedAt;

    public BehavioralEvent toDomain() {
        return new BehavioralEvent(
                eventId,
                tenantId,
                externalUserId,
                idempotencyKey,
                eventType,
                itemId,
                new RequestContext(
                        occurredAt,
                        timezone,
                        utcOffsetMinutes,
                        GeometrySupport.toGeoPoint(origin),
                        channel,
                        extra),
                weight);
    }
}
