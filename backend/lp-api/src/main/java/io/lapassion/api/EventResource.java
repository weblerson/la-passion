package io.lapassion.api;

import io.lapassion.api.dto.EventDtos;
import io.lapassion.api.service.EventIngestionService;
import io.lapassion.engine.api.EventRepositoryPort;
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

/** Idempotent single and batch spatio-temporal behavioral event ingestion endpoints (/v1/events). */
@Path("/v1/events")
@Consumes(MediaType.APPLICATION_JSON)
@Produces(MediaType.APPLICATION_JSON)
public class EventResource {

    private final TenantContext tenantContext;
    private final EventIngestionService ingestionService;

    @Inject
    public EventResource(TenantContext tenantContext, EventIngestionService ingestionService) {
        this.tenantContext = tenantContext;
        this.ingestionService = ingestionService;
    }

    @POST
    @RunOnVirtualThread
    public Response ingestEvent(@NotNull @Valid EventDtos.IngestEventRequest request) {
        UUID tenantId = tenantContext.requireTenantId();
        EventRepositoryPort.IngestionOutcome outcome =
                ingestionService.ingestSingle(tenantId, request);
        int status = outcome.deduplicated() ? 200 : 201;
        EventDtos.IngestEventResponse body =
                new EventDtos.IngestEventResponse(
                        outcome.event().eventId(),
                        outcome.event().itemId(),
                        outcome.deduplicated(),
                        outcome.acceptedAt());
        return Response.status(status).entity(body).build();
    }

    @POST
    @Path("/batch")
    @RunOnVirtualThread
    public EventDtos.BatchIngestEventsResponse ingestBatch(
            @NotNull @Valid EventDtos.BatchIngestEventsRequest request) {
        UUID tenantId = tenantContext.requireTenantId();
        return ingestionService.ingestBatch(tenantId, request);
    }
}
