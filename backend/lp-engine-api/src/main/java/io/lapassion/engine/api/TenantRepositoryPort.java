package io.lapassion.engine.api;

import io.lapassion.domain.Tenant;
import java.util.Optional;

/** Persistence port for resolving and provisioning tenant API keys. */
public interface TenantRepositoryPort {
    record ApiKeyResolution(Tenant tenant, boolean keyActive) {}

    Optional<ApiKeyResolution> resolveApiKeyHash(String sha256Hex);

    Tenant provisionTenant(Tenant tenant, String rawApiKey, String keyLabel);
}
