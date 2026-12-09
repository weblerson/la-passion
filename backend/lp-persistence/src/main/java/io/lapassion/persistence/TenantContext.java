package io.lapassion.persistence;

import io.lapassion.domain.Tenant;
import io.lapassion.domain.TenantIsolationViolationException;
import jakarta.enterprise.context.RequestScoped;
import java.util.Optional;
import java.util.UUID;

/** Request-scoped holder for the authenticated tenant identity resolved by the API security filter. */
@RequestScoped
public class TenantContext {

    private Tenant activeTenant;

    public void setActiveTenant(Tenant tenant) {
        this.activeTenant = tenant;
    }

    public Optional<Tenant> currentTenant() {
        return Optional.ofNullable(activeTenant);
    }

    public Tenant requireTenant() {
        if (activeTenant == null) {
            throw new TenantIsolationViolationException(
                    "Active tenant context is required for tenant-scoped operations.");
        }
        return activeTenant;
    }

    public UUID requireTenantId() {
        return requireTenant().tenantId();
    }

    public void clear() {
        this.activeTenant = null;
    }
}
