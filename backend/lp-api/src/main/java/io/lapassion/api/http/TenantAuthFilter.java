package io.lapassion.api.http;

import io.lapassion.domain.TenantStatus;
import io.lapassion.engine.api.TenantRepositoryPort;
import io.lapassion.persistence.ApiKeyHasher;
import io.lapassion.persistence.TenantContext;
import jakarta.inject.Inject;
import jakarta.ws.rs.Priorities;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.Provider;
import java.util.List;
import java.util.Optional;
import org.jboss.resteasy.reactive.server.ServerRequestFilter;

/** Authenticates /v1/* requests via X-API-Key or Bearer token and populates TenantContext. */
@Provider
public class TenantAuthFilter {

    public static final String HEADER_API_KEY = "X-API-Key";
    private static final String HEADER_AUTHORIZATION = "Authorization";
    private static final String BEARER_PREFIX = "Bearer ";

    private final TenantRepositoryPort tenantRepository;
    private final TenantContext tenantContext;
    private final RequestCorrelationContext correlationContext;

    @Inject
    public TenantAuthFilter(
            TenantRepositoryPort tenantRepository,
            TenantContext tenantContext,
            RequestCorrelationContext correlationContext) {
        this.tenantRepository = tenantRepository;
        this.tenantContext = tenantContext;
        this.correlationContext = correlationContext;
    }

    @ServerRequestFilter(priority = Priorities.AUTHENTICATION)
    public Optional<Response> authenticate(ContainerRequestContext requestContext) {
        String path = requestContext.getUriInfo().getPath();
        String normalizedPath = path.startsWith("/") ? path : "/" + path;
        if (!normalizedPath.equals("/v1") && !normalizedPath.startsWith("/v1/")) {
            return Optional.empty();
        }

        String rawKey = extractCredential(requestContext);
        if (rawKey == null || rawKey.isBlank()) {
            return Optional.of(abort(401, "UNAUTHORIZED", "Missing X-API-Key or Bearer credential."));
        }

        String hash = ApiKeyHasher.sha256Hex(rawKey);
        Optional<TenantRepositoryPort.ApiKeyResolution> resolved =
                tenantRepository.resolveApiKeyHash(hash);
        if (resolved.isEmpty()) {
            return Optional.of(abort(401, "UNAUTHORIZED", "Invalid API key credential."));
        }

        TenantRepositoryPort.ApiKeyResolution resolution = resolved.get();
        if (!resolution.keyActive() || resolution.tenant().status() != TenantStatus.ACTIVE) {
            return Optional.of(abort(403, "FORBIDDEN", "Tenant or API key is suspended."));
        }

        tenantContext.setActiveTenant(resolution.tenant());
        return Optional.empty();
    }

    private static String extractCredential(ContainerRequestContext requestContext) {
        String apiKey = requestContext.getHeaderString(HEADER_API_KEY);
        if (apiKey != null && !apiKey.isBlank()) {
            return apiKey.trim();
        }
        String authHeader = requestContext.getHeaderString(HEADER_AUTHORIZATION);
        if (authHeader != null && authHeader.regionMatches(true, 0, BEARER_PREFIX, 0, BEARER_PREFIX.length())) {
            String token = authHeader.substring(BEARER_PREFIX.length()).trim();
            return token.isEmpty() ? null : token;
        }
        return null;
    }

    private Response abort(int status, String code, String message) {
        String requestId = correlationContext.requestId();
        return Response.status(status)
                .type(MediaType.APPLICATION_JSON)
                .header(RequestCorrelationFilter.HEADER_REQUEST_ID, requestId)
                .entity(ErrorEnvelope.of(code, message, requestId, List.of()))
                .build();
    }
}
