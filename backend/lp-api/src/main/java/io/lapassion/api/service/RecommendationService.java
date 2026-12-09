package io.lapassion.api.service;

import io.lapassion.api.dto.RecommendationDtos;
import io.lapassion.api.http.ApiException;
import io.lapassion.domain.BehavioralEvent;
import io.lapassion.domain.CatalogItem;
import io.lapassion.domain.EndUser;
import io.lapassion.domain.RecommendationResult;
import io.lapassion.engine.api.CatalogRepositoryPort;
import io.lapassion.engine.api.ClusteringConfig;
import io.lapassion.engine.api.ClusteringProvider;
import io.lapassion.engine.api.EventRepositoryPort;
import io.lapassion.engine.api.RecommendationQuery;
import io.lapassion.engine.api.ScoringEngine;
import io.lapassion.engine.api.TenantCohortSnapshot;
import io.lapassion.engine.api.UserClusterProfile;
import io.lapassion.engine.api.UserHistorySnapshot;
import io.lapassion.engine.api.UserRepositoryPort;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** Application service orchestrating contextual recommendations and behavioral cluster inspection. */
@ApplicationScoped
public class RecommendationService {

    private static final int USER_EVENT_LIMIT = 500;
    private static final int COHORT_EVENT_LIMIT = 200;
    private static final int POPULAR_ITEM_LIMIT = 50;
    private static final int SPARSE_THRESHOLD = 4;

    private final ScoringEngine scoringEngine;
    private final ClusteringProvider clusteringProvider;
    private final UserRepositoryPort userRepository;
    private final CatalogRepositoryPort catalogRepository;
    private final EventRepositoryPort eventRepository;

    @Inject
    public RecommendationService(
            ScoringEngine scoringEngine,
            ClusteringProvider clusteringProvider,
            UserRepositoryPort userRepository,
            CatalogRepositoryPort catalogRepository,
            EventRepositoryPort eventRepository) {
        this.scoringEngine = scoringEngine;
        this.clusteringProvider = clusteringProvider;
        this.userRepository = userRepository;
        this.catalogRepository = catalogRepository;
        this.eventRepository = eventRepository;
    }

    public RecommendationDtos.RecommendationQueryResponse queryRecommendations(
            UUID tenantId, RecommendationDtos.RecommendationQueryRequest request) {
        Optional<EndUser> userOpt =
                userRepository.findByExternalId(tenantId, request.externalUserId());
        String defaultTimezone = userOpt.map(EndUser::defaultTimezone).orElse(null);

        List<BehavioralEvent> userEvents =
                eventRepository.listRecentForUser(
                        tenantId, request.externalUserId(), USER_EVENT_LIMIT);
        List<CatalogItem> popularItems =
                catalogRepository.list(tenantId, null, POPULAR_ITEM_LIMIT, 0);
        List<BehavioralEvent> cohortEvents =
                userEvents.size() < SPARSE_THRESHOLD
                        ? eventRepository.listRecentForTenant(tenantId, COHORT_EVENT_LIMIT)
                        : List.of();

        Map<UUID, CatalogItem> catalogById =
                resolveCatalogLookup(tenantId, popularItems, userEvents, cohortEvents);

        RecommendationQuery query =
                new RecommendationQuery(
                        tenantId,
                        request.externalUserId(),
                        request.effectiveTopK(),
                        request.context().toDomain());

        UserHistorySnapshot userSnapshot =
                new UserHistorySnapshot(
                        tenantId,
                        query.externalUserId(),
                        defaultTimezone,
                        userEvents,
                        catalogById);
        TenantCohortSnapshot cohortSnapshot =
                new TenantCohortSnapshot(tenantId, popularItems, cohortEvents);

        RecommendationResult result =
                scoringEngine.recommend(query, userSnapshot, cohortSnapshot);
        return RecommendationDtos.RecommendationQueryResponse.fromDomain(result);
    }

    public RecommendationDtos.UserClustersResponse inspectUserClusters(
            UUID tenantId, String externalUserId) {
        EndUser user =
                userRepository
                        .findByExternalId(tenantId, externalUserId)
                        .orElseThrow(
                                () -> ApiException.notFound("User not found: " + externalUserId));

        List<BehavioralEvent> userEvents =
                eventRepository.listRecentForUser(
                        tenantId, user.externalUserId(), USER_EVENT_LIMIT);
        Map<UUID, CatalogItem> catalogById =
                resolveCatalogLookup(tenantId, List.of(), userEvents, List.of());

        UserClusterProfile profile =
                clusteringProvider.buildUserProfile(
                        tenantId,
                        user.externalUserId(),
                        userEvents,
                        catalogById,
                        user.defaultTimezone(),
                        ClusteringConfig.defaults());
        return RecommendationDtos.UserClustersResponse.fromDomain(profile);
    }

    private Map<UUID, CatalogItem> resolveCatalogLookup(
            UUID tenantId,
            List<CatalogItem> popularItems,
            List<BehavioralEvent> userEvents,
            List<BehavioralEvent> cohortEvents) {
        Map<UUID, CatalogItem> catalogById = new LinkedHashMap<>();
        for (CatalogItem item : popularItems) {
            catalogById.put(item.itemId(), item);
        }
        resolveEventItems(tenantId, userEvents, catalogById);
        resolveEventItems(tenantId, cohortEvents, catalogById);
        return Map.copyOf(catalogById);
    }

    private void resolveEventItems(
            UUID tenantId, List<BehavioralEvent> events, Map<UUID, CatalogItem> target) {
        for (BehavioralEvent event : events) {
            if (!target.containsKey(event.itemId())) {
                catalogRepository
                        .findById(tenantId, event.itemId())
                        .ifPresent(item -> target.put(item.itemId(), item));
            }
        }
    }
}
