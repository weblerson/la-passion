package io.lapassion.persistence.entity;

import io.lapassion.domain.EndUser;
import io.quarkus.hibernate.orm.panache.PanacheEntityBase;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.TenantId;

/** Tenant-isolated JPA entity representing an end user tracked for a tenant. */
@Entity
@Table(
        name = "end_users",
        uniqueConstraints =
                @UniqueConstraint(
                        name = "uq_end_users_tenant_external",
                        columnNames = {"tenant_id", "external_user_id"}))
public class EndUserEntity extends PanacheEntityBase {

    @Id
    @Column(name = "user_id", nullable = false, updatable = false)
    public UUID userId;

    @TenantId
    @Column(name = "tenant_id", nullable = false, updatable = false)
    public UUID tenantId;

    @Column(name = "external_user_id", nullable = false, length = 128)
    public String externalUserId;

    @Column(name = "display_label", length = 128)
    public String displayLabel;

    @Column(name = "default_timezone", length = 64)
    public String defaultTimezone;

    @Column(name = "created_at", nullable = false)
    public Instant createdAt;

    public EndUser toDomain() {
        return new EndUser(userId, tenantId, externalUserId, displayLabel, defaultTimezone, createdAt);
    }
}
