package io.lapassion.api;

import io.lapassion.api.dto.CatalogDtos;
import io.lapassion.api.service.ServingProfileCache;
import io.lapassion.engine.api.CatalogRepositoryPort;
import io.lapassion.persistence.TenantContext;
import io.smallrye.common.annotation.RunOnVirtualThread;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DefaultValue;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import java.util.List;
import java.util.UUID;

/** Tenant-scoped catalog item management endpoints (/v1/items). */
@Path("/v1/items")
@Consumes(MediaType.APPLICATION_JSON)
@Produces(MediaType.APPLICATION_JSON)
public class CatalogResource {

    private final TenantContext tenantContext;
    private final CatalogRepositoryPort catalogRepository;
    private final ServingProfileCache profileCache;

    @Inject
    public CatalogResource(
            TenantContext tenantContext,
            CatalogRepositoryPort catalogRepository,
            ServingProfileCache profileCache) {
        this.tenantContext = tenantContext;
        this.catalogRepository = catalogRepository;
        this.profileCache = profileCache;
    }

    @POST
    @RunOnVirtualThread
    public Response upsertItem(@NotNull @Valid CatalogDtos.CatalogItemInput request) {
        UUID tenantId = tenantContext.requireTenantId();
        CatalogRepositoryPort.UpsertCatalogOutcome outcome =
                catalogRepository.upsert(tenantId, request.toDomain(tenantId));
        profileCache.invalidateTenantCohort(tenantId);
        int status = outcome.created() ? 201 : 200;
        return Response.status(status)
                .entity(CatalogDtos.CatalogItemResponse.fromDomain(outcome.item()))
                .build();
    }

    @GET
    @RunOnVirtualThread
    public CatalogDtos.PaginatedCatalogItemsResponse listItems(
            @QueryParam("limit") @DefaultValue("50") @Min(1) @Max(200) int limit,
            @QueryParam("offset") @DefaultValue("0") @Min(0) int offset,
            @QueryParam("category") String category) {
        UUID tenantId = tenantContext.requireTenantId();
        List<CatalogDtos.CatalogItemResponse> items =
                catalogRepository.list(tenantId, category, limit, offset).stream()
                        .map(CatalogDtos.CatalogItemResponse::fromDomain)
                        .toList();
        long total = catalogRepository.count(tenantId, category);
        return new CatalogDtos.PaginatedCatalogItemsResponse(items, limit, offset, total);
    }
}
