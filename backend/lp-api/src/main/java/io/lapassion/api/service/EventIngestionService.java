package io.lapassion.api.service;

import io.lapassion.api.dto.EventDtos;
import io.lapassion.api.http.ApiException;
import io.lapassion.domain.BehavioralEvent;
import io.lapassion.domain.EventType;
import io.lapassion.domain.RequestContext;
import io.lapassion.engine.api.CatalogRepositoryPort;
import io.lapassion.engine.api.EventRepositoryPort;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Application service coordinating single and batch idempotent behavioral event ingestion. */
@ApplicationScoped
public class EventIngestionService {

    private final CatalogRepositoryPort catalogRepository;
    private final EventRepositoryPort eventRepository;
    private final ServingProfileCache profileCache;

    @Inject
    public EventIngestionService(
            CatalogRepositoryPort catalogRepository,
            EventRepositoryPort eventRepository,
            ServingProfileCache profileCache) {
        this.catalogRepository = catalogRepository;
        this.eventRepository = eventRepository;
        this.profileCache = profileCache;
    }

    @Transactional
    public EventRepositoryPort.IngestionOutcome ingestSingle(
            UUID tenantId, EventDtos.IngestEventRequest request) {
        if (request.itemId() == null && request.item() == null) {
            throw ApiException.validation("Either item_id or inline item must be supplied.");
        }

        UUID resolvedItemId =
                request.itemId() != null
                        ? request.itemId()
                        : catalogRepository
                                .upsert(tenantId, request.item().toDomain(tenantId))
                                .item()
                                .itemId();

        EventType eventType = request.parseEventType();
        RequestContext context = request.context().toDomain();
        double weight = request.weight() == null ? 1.0 : request.weight();

        BehavioralEvent domainEvent =
                new BehavioralEvent(
                        UUID.randomUUID(),
                        tenantId,
                        request.externalUserId(),
                        request.idempotencyKey(),
                        eventType,
                        resolvedItemId,
                        context,
                        weight);

        EventRepositoryPort.IngestionOutcome outcome = eventRepository.appendIdempotent(domainEvent);
        if (!outcome.deduplicated()) {
            profileCache.invalidateUserProfile(tenantId, request.externalUserId());
            profileCache.invalidateTenantCohort(tenantId);
        }
        return outcome;
    }

    @Transactional
    public EventDtos.BatchIngestEventsResponse ingestBatch(
            UUID tenantId, EventDtos.BatchIngestEventsRequest request) {
        int acceptedCount = 0;
        int deduplicatedCount = 0;
        List<EventDtos.IngestEventResponse> results = new ArrayList<>(request.events().size());

        for (EventDtos.IngestEventRequest itemRequest : request.events()) {
            EventRepositoryPort.IngestionOutcome outcome = ingestSingle(tenantId, itemRequest);
            if (outcome.deduplicated()) {
                deduplicatedCount++;
            } else {
                acceptedCount++;
            }
            results.add(
                    new EventDtos.IngestEventResponse(
                            outcome.event().eventId(),
                            outcome.event().itemId(),
                            outcome.deduplicated(),
                            outcome.acceptedAt()));
        }

        return new EventDtos.BatchIngestEventsResponse(
                acceptedCount, deduplicatedCount, List.copyOf(results));
    }
}
