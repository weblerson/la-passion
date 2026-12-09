package io.lapassion.api;

import io.lapassion.api.dto.RecommendationDtos;
import io.lapassion.api.service.RecommendationService;
import io.lapassion.persistence.TenantContext;
import io.smallrye.common.annotation.RunOnVirtualThread;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import java.util.UUID;

/** Contextual top-K recommendation endpoint (/v1/recommendations/query). */
@Path("/v1/recommendations")
@Consumes(MediaType.APPLICATION_JSON)
@Produces(MediaType.APPLICATION_JSON)
public class RecommendationResource {

    private final TenantContext tenantContext;
    private final RecommendationService recommendationService;

    @Inject
    public RecommendationResource(
            TenantContext tenantContext, RecommendationService recommendationService) {
        this.tenantContext = tenantContext;
        this.recommendationService = recommendationService;
    }

    @POST
    @Path("/query")
    @RunOnVirtualThread
    public RecommendationDtos.RecommendationQueryResponse queryRecommendations(
            @NotNull @Valid RecommendationDtos.RecommendationQueryRequest request) {
        UUID tenantId = tenantContext.requireTenantId();
        return recommendationService.queryRecommendations(tenantId, request);
    }
}
