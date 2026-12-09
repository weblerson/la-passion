package io.lapassion.persistence.repository;

import io.lapassion.domain.DomainValidationException;
import io.lapassion.domain.Tenant;
import io.lapassion.domain.TenantStatus;
import io.lapassion.domain.TenantVertical;
import io.lapassion.engine.api.TenantRepositoryPort;
import io.lapassion.persistence.ApiKeyHasher;
import io.lapassion.persistence.entity.TenantApiKeyEntity;
import io.lapassion.persistence.entity.TenantEntity;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.transaction.Transactional;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import javax.sql.DataSource;

/**
 * PostgreSQL implementation of TenantRepositoryPort.
 * API key resolution uses direct JDBC via DataSource so Hibernate's request-scoped Session
 * is never initialized before TenantAuthFilter binds the active TenantContext.
 */
@ApplicationScoped
public class PostgresTenantRepository implements TenantRepositoryPort {

    private static final String RESOLVE_API_KEY_SQL =
            """
            SELECT t.tenant_id, t.slug, t.name, t.vertical, t.status, t.retention_days, t.created_at, k.status
            FROM tenant_api_keys k
            JOIN tenants t ON t.tenant_id = k.tenant_id
            WHERE k.key_hash = ?
            LIMIT 1
            """;

    private final DataSource dataSource;
    private final EntityManager entityManager;

    @Inject
    public PostgresTenantRepository(DataSource dataSource, EntityManager entityManager) {
        this.dataSource = dataSource;
        this.entityManager = entityManager;
    }

    @Override
    public Optional<ApiKeyResolution> resolveApiKeyHash(String sha256Hex) {
        if (sha256Hex == null || sha256Hex.isBlank()) {
            return Optional.empty();
        }
        try (Connection connection = dataSource.getConnection();
                PreparedStatement statement = connection.prepareStatement(RESOLVE_API_KEY_SQL)) {
            statement.setString(1, sha256Hex);
            try (ResultSet rs = statement.executeQuery()) {
                if (!rs.next()) {
                    return Optional.empty();
                }
                Tenant tenant =
                        new Tenant(
                                rs.getObject(1, UUID.class),
                                rs.getString(2),
                                rs.getString(3),
                                TenantVertical.valueOf(rs.getString(4)),
                                TenantStatus.valueOf(rs.getString(5)),
                                rs.getInt(6),
                                rs.getTimestamp(7).toInstant());
                boolean keyActive = "ACTIVE".equalsIgnoreCase(rs.getString(8));
                return Optional.of(new ApiKeyResolution(tenant, keyActive));
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Failed to resolve tenant API key", ex);
        }
    }

    @Override
    @Transactional
    public Tenant provisionTenant(Tenant tenant, String rawApiKey, String keyLabel) {
        if (rawApiKey == null || rawApiKey.isBlank()) {
            throw new DomainValidationException("VALIDATION_ERROR", "rawApiKey must not be blank.");
        }
        long slugCount = TenantEntity.count("slug = ?1", tenant.slug());
        if (slugCount > 0) {
            throw new DomainValidationException("CONFLICT", "Tenant slug already exists: " + tenant.slug());
        }
        TenantEntity tenantEntity = TenantEntity.fromDomain(tenant);
        entityManager.persist(tenantEntity);

        TenantApiKeyEntity keyEntity = new TenantApiKeyEntity();
        keyEntity.keyId = UUID.randomUUID();
        keyEntity.tenantId = tenant.tenantId();
        keyEntity.keyPrefix = ApiKeyHasher.extractPrefix(rawApiKey);
        keyEntity.keyHash = ApiKeyHasher.sha256Hex(rawApiKey);
        keyEntity.label = keyLabel;
        keyEntity.status = "ACTIVE";
        keyEntity.createdAt = Instant.now();
        entityManager.persist(keyEntity);
        entityManager.flush();

        return tenantEntity.toDomain();
    }
}
