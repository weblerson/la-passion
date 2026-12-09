package io.lapassion.persistence.entity;

import io.quarkus.hibernate.orm.panache.PanacheEntityBase;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** JPA entity storing hashed SHA-256 tenant API credentials. */
@Entity
@Table(name = "tenant_api_keys")
public class TenantApiKeyEntity extends PanacheEntityBase {

    @Id
    @Column(name = "key_id", nullable = false, updatable = false)
    public UUID keyId;

    @Column(name = "tenant_id", nullable = false, updatable = false)
    public UUID tenantId;

    @Column(name = "key_prefix", nullable = false, length = 24)
    public String keyPrefix;

    @Column(name = "key_hash", nullable = false, unique = true, length = 64, columnDefinition = "CHAR(64)")
    public String keyHash;

    @Column(name = "label", length = 128)
    public String label;

    @Column(name = "status", nullable = false, length = 16)
    public String status;

    @Column(name = "created_at", nullable = false)
    public Instant createdAt;
}
