package io.lapassion.persistence.entity;

import io.lapassion.domain.Tenant;
import io.lapassion.domain.TenantStatus;
import io.lapassion.domain.TenantVertical;
import io.quarkus.hibernate.orm.panache.PanacheEntityBase;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** JPA entity for integrating application tenants (system-level table, not @TenantId-scoped). */
@Entity
@Table(name = "tenants")
public class TenantEntity extends PanacheEntityBase {

    @Id
    @Column(name = "tenant_id", nullable = false, updatable = false)
    public UUID tenantId;

    @Column(name = "slug", nullable = false, unique = true, length = 64)
    public String slug;

    @Column(name = "name", nullable = false, length = 128)
    public String name;

    @Enumerated(EnumType.STRING)
    @Column(name = "vertical", nullable = false, length = 32)
    public TenantVertical vertical;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 16)
    public TenantStatus status;

    @Column(name = "retention_days", nullable = false)
    public int retentionDays;

    @Column(name = "created_at", nullable = false)
    public Instant createdAt;

    public Tenant toDomain() {
        return new Tenant(tenantId, slug, name, vertical, status, retentionDays, createdAt);
    }

    public static TenantEntity fromDomain(Tenant tenant) {
        TenantEntity entity = new TenantEntity();
        entity.tenantId = tenant.tenantId();
        entity.slug = tenant.slug();
        entity.name = tenant.name();
        entity.vertical = tenant.vertical();
        entity.status = tenant.status();
        entity.retentionDays = tenant.retentionDays();
        entity.createdAt = tenant.createdAt();
        return entity;
    }
}
