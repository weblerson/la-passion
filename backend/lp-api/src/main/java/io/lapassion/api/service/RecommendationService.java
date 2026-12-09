package io.lapassion.api.service;

import io.lapassion.api.dto.RecommendationDtos;
import io.lapassion.api.http.ApiException;
import io.lapassion.api.service.ServingProfileCache.LookupResult;
import io.lapassion.api.service.ServingProfileCache.TenantCohortCacheEntry;
import io.lapassion.api.service.ServingProfileCache.UserServingSnapshot;
import io.lapassion.domain.CatalogItem;
import io.lapassion.domain.EndUser;
import io.lapassion.domain.FeedbackEvent;
import io.lapassion.domain.RecommendationResult;
import io.lapassion.engine.api.ClusteringConfig;
import io.lapassion.engine.api.ClusteringProvider;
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
import java.util.UUID;

/** Application service orchestrating contextual recommendations and behavioral cluster inspection. */
@ApplicationScoped
public class RecommendationService {

    private static final int SPARSE_THRESHOLD = 4;

    private final ScoringEngine scoringEngine;
    private final ClusteringProvider clusteringProvider;
    private final UserRepositoryPort userRepository;
    private final ServingProfileCache profileCache;
    private final RecommendationMetricsCollector metricsCollector;

    @Inject
    public RecommendationService(
            ScoringEngine scoringEngine,
            ClusteringProvider clusteringProvider,
            UserRepositoryPort userRepository,
            ServingProfileCache profileCache,
            RecommendationMetricsCollector metricsCollector) {
        this.scoringEngine = scoringEngine;
        this.clusteringProvider = clusteringProvider;
        this.userRepository = userRepository;
        this.profileCache = profileCache;
        this.metricsCollector = metricsCollector;
    }

    public RecommendationDtos.RecommendationQueryResponse queryRecommendations(
            UUID tenantId, RecommendationDtos.RecommendationQueryRequest request) {
        long startedNanos = System.nanoTime();
        LookupResult<UserServingSnapshot> userLookup =
                profileCache.getOrLoadUserProfile(tenantId, request.externalUserId());
        UserServingSnapshot userProfile = userLookup.value();

        boolean needsCohort = userProfile.events().size() < SPARSE_THRESHOLD;
        TenantCohortCacheEntry cohortEntry =
                profileCache.getOrLoadTenantCohort(tenantId, needsCohort);

        Map<UUID, CatalogItem> combinedCatalog = new LinkedHashMap<>(cohortEntry.catalogById());
        combinedCatalog.putAll(userProfile.catalogById());

        RecommendationQuery query =
                new RecommendationQuery(
                        tenantId,
                        request.externalUserId(),
                        request.effectiveTopK(),
                        request.context().toDomain());

        List<FeedbackEvent> recentFeedback =
                profileCache.getOrLoadRecentFeedback(tenantId, request.externalUserId());

        UserHistorySnapshot userSnapshot =
                new UserHistorySnapshot(
                        tenantId,
                        query.externalUserId(),
                        userProfile.defaultTimezone(),
                        userProfile.events(),
                        combinedCatalog,
                        recentFeedback);
        TenantCohortSnapshot cohortSnapshot =
                new TenantCohortSnapshot(
                        tenantId, cohortEntry.popularItems(), cohortEntry.cohortEvents());

        RecommendationResult result =
                scoringEngine.recommend(query, userSnapshot, cohortSnapshot);
        metricsCollector.recordQuery(
                tenantId, result.strategy(), userLookup.cacheHit(), System.nanoTime() - startedNanos);
        return RecommendationDtos.RecommendationQueryResponse.fromDomain(result);
    }

    public RecommendationDtos.UserClustersResponse inspectUserClusters(
            UUID tenantId, String externalUserId) {
        EndUser user =
                userRepository
                        .findByExternalId(tenantId, externalUserId)
                        .orElseThrow(
                                () -> ApiException.notFound("User not found: " + externalUserId));

        UserServingSnapshot userProfile =
                profileCache.getOrLoadUserProfile(tenantId, user.externalUserId()).value();

        UserClusterProfile profile =
                clusteringProvider.buildUserProfile(
                        tenantId,
                        user.externalUserId(),
                        userProfile.events(),
                        userProfile.catalogById(),
                        user.defaultTimezone(),
                        ClusteringConfig.defaults());
        return RecommendationDtos.UserClustersResponse.fromDomain(profile);
    }
}
