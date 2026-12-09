package io.lapassion.persistence;

import io.lapassion.domain.Tenant;
import io.quarkus.arc.Arc;
import io.quarkus.arc.ArcContainer;
import java.util.UUID;
import org.hibernate.context.spi.CurrentTenantIdentifierResolver;

/**
 * Hibernate 7 UUID-typed tenant identifier resolver matching @TenantId UUID entity fields
 * and PostgreSQL UUID tenant_id columns without string conversion.
 */
public class UuidTenantIdentifierResolver implements CurrentTenantIdentifierResolver<UUID> {

    public static final UUID ANONYMOUS_TENANT_UUID =
            UUID.fromString("00000000-0000-0000-0000-000000000000");

    @Override
    public UUID resolveCurrentTenantIdentifier() {
        ArcContainer container = Arc.container();
        if (container == null || !container.requestContext().isActive()) {
            return ANONYMOUS_TENANT_UUID;
        }
        TenantContext context = container.instance(TenantContext.class).get();
        if (context == null) {
            return ANONYMOUS_TENANT_UUID;
        }
        return context.currentTenant().map(Tenant::tenantId).orElse(ANONYMOUS_TENANT_UUID);
    }

    @Override
    public boolean validateExistingCurrentSessions() {
        return false;
    }
}
