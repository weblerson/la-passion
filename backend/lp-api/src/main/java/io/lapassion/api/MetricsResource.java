package io.lapassion.api;

import io.lapassion.api.dto.MetricsDtos;
import io.lapassion.api.service.RecommendationMetricsCollector;
import io.lapassion.api.service.RecommendationMetricsCollector.TenantTelemetrySnapshot;
import io.lapassion.engine.api.FeedbackRepositoryPort;
import io.lapassion.engine.api.FeedbackRepositoryPort.FeedbackMetricsSnapshot;
import io.lapassion.persistence.TenantContext;
import io.smallrye.common.annotation.RunOnVirtualThread;
import jakarta.inject.Inject;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.ws.rs.DefaultValue;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

/** Tenant-scoped online recommendation acceptance and serving latency summary endpoint (/v1/metrics/summary). */
@Path("/v1/metrics")
@Produces(MediaType.APPLICATION_JSON)
public class MetricsResource {

    private final TenantContext tenantContext;
    private final FeedbackRepositoryPort feedbackRepository;
    private final RecommendationMetricsCollector metricsCollector;

    @Inject
    public MetricsResource(
            TenantContext tenantContext,
            FeedbackRepositoryPort feedbackRepository,
            RecommendationMetricsCollector metricsCollector) {
        this.tenantContext = tenantContext;
        this.feedbackRepository = feedbackRepository;
        this.metricsCollector = metricsCollector;
    }

    @GET
    @Path("/summary")
    @RunOnVirtualThread
    public MetricsDtos.MetricsSummaryResponse summary(
            @QueryParam("window_hours") @DefaultValue("24") @Min(1) @Max(720) int windowHours) {
        UUID tenantId = tenantContext.requireTenantId();
        Instant since = Instant.now().minus(windowHours, ChronoUnit.HOURS);

        FeedbackMetricsSnapshot feedback = feedbackRepository.summarizeForTenant(tenantId, since);
        TenantTelemetrySnapshot telemetry = metricsCollector.snapshotForTenant(tenantId);

        long denominator = Math.max(feedback.impressions(), feedback.totalDecisions());
        double acceptAt1 =
                denominator == 0L
                        ? 0.0
                        : clampAndRound4((double) feedback.acceptedAt1Count() / denominator);
        double acceptAtK =
                denominator == 0L
                        ? 0.0
                        : clampAndRound4((double) feedback.acceptedCount() / denominator);

        return new MetricsDtos.MetricsSummaryResponse(
                windowHours,
                telemetry.totalQueries(),
                feedback.impressions(),
                feedback.acceptedCount(),
                feedback.dismissedCount(),
                feedback.overriddenCount(),
                acceptAt1,
                acceptAtK,
                telemetry.fallbackRatio(),
                telemetry.cacheHitRatio(),
                telemetry.latencyP50Ms(),
                telemetry.latencyP95Ms());
    }

    private static double clampAndRound4(double value) {
        double clamped = Math.max(0.0, Math.min(1.0, value));
        return Math.round(clamped * 10_000.0) / 10_000.0;
    }
}
