package io.lapassion.api;

import io.lapassion.api.dto.FeedbackDtos;
import io.lapassion.api.service.RecommendationMetricsCollector;
import io.lapassion.api.service.ServingProfileCache;
import io.lapassion.domain.FeedbackEvent;
import io.lapassion.engine.api.FeedbackRepositoryPort;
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
import jakarta.ws.rs.core.Response;
import java.util.UUID;

/** Closed-loop recommendation feedback ingestion endpoint (/v1/feedback). */
@Path("/v1/feedback")
@Consumes(MediaType.APPLICATION_JSON)
@Produces(MediaType.APPLICATION_JSON)
public class FeedbackResource {

    private final TenantContext tenantContext;
    private final FeedbackRepositoryPort feedbackRepository;
    private final RecommendationMetricsCollector metricsCollector;
    private final ServingProfileCache profileCache;

    @Inject
    public FeedbackResource(
            TenantContext tenantContext,
            FeedbackRepositoryPort feedbackRepository,
            RecommendationMetricsCollector metricsCollector,
            ServingProfileCache profileCache) {
        this.tenantContext = tenantContext;
        this.feedbackRepository = feedbackRepository;
        this.metricsCollector = metricsCollector;
        this.profileCache = profileCache;
    }

    @POST
    @RunOnVirtualThread
    public Response recordFeedback(@NotNull @Valid FeedbackDtos.FeedbackEventRequest request) {
        UUID tenantId = tenantContext.requireTenantId();
        FeedbackEvent recorded = feedbackRepository.record(request.toDomain(tenantId));
        metricsCollector.recordFeedback(recorded.outcome());
        profileCache.invalidateUserFeedback(tenantId, recorded.externalUserId());
        return Response.status(201)
                .entity(FeedbackDtos.FeedbackEventResponse.fromDomain(recorded))
                .build();
    }
}
