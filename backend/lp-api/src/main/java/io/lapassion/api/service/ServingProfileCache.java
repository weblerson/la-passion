package io.lapassion.api.service;

import io.lapassion.domain.BehavioralEvent;
import io.lapassion.domain.CatalogItem;
import io.lapassion.domain.EndUser;
import io.lapassion.domain.FeedbackEvent;
import io.lapassion.engine.api.CatalogRepositoryPort;
import io.lapassion.engine.api.EventRepositoryPort;
import io.lapassion.engine.api.FeedbackAdjuster;
import io.lapassion.engine.api.FeedbackRepositoryPort;
import io.lapassion.engine.api.UserRepositoryPort;
import io.quarkus.cache.CacheName;
import io.quarkus.cache.CaffeineCache;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Bounded Caffeine cache backing serving queries (< 25 ms warm path) with explicit invalidation
 * hooks on event ingestion, catalog updates, feedback recording, and LGPD user erasure.
 */
@ApplicationScoped
public class ServingProfileCache {

    private static final int USER_EVENT_LIMIT = 500;
    private static final int USER_FEEDBACK_LIMIT = 100;
    private static final int COHORT_EVENT_LIMIT = 200;
    private static final int POPULAR_ITEM_LIMIT = 50;

    private final CaffeineCache userProfileCache;
    private final CaffeineCache tenantCohortCache;
    private final CaffeineCache userFeedbackCache;
    private final UserRepositoryPort userRepository;
    private final CatalogRepositoryPort catalogRepository;
    private final EventRepositoryPort eventRepository;
    private final FeedbackRepositoryPort feedbackRepository;

    @Inject
    public ServingProfileCache(
            @CacheName("user-serving-profile") io.quarkus.cache.Cache userProfileCache,
            @CacheName("tenant-cohort-snapshot") io.quarkus.cache.Cache tenantCohortCache,
            @CacheName("user-feedback-window") io.quarkus.cache.Cache userFeedbackCache,
            UserRepositoryPort userRepository,
            CatalogRepositoryPort catalogRepository,
            EventRepositoryPort eventRepository,
            FeedbackRepositoryPort feedbackRepository) {
        this.userProfileCache = userProfileCache.as(CaffeineCache.class);
        this.tenantCohortCache = tenantCohortCache.as(CaffeineCache.class);
        this.userFeedbackCache = userFeedbackCache.as(CaffeineCache.class);
        this.userRepository = userRepository;
        this.catalogRepository = catalogRepository;
        this.eventRepository = eventRepository;
        this.feedbackRepository = feedbackRepository;
    }

    public LookupResult<UserServingSnapshot> getOrLoadUserProfile(
            UUID tenantId, String externalUserId) {
        UserProfileKey key = new UserProfileKey(tenantId, externalUserId);
        AtomicBoolean loaded = new AtomicBoolean(false);
        UserServingSnapshot snapshot =
                userProfileCache
                        .get(
                                key,
                                ignored -> {
                                    loaded.set(true);
                                    return loadUserProfile(tenantId, externalUserId);
                                })
                        .await()
                        .indefinitely();
        return new LookupResult<>(snapshot, !loaded.get());
    }

    public TenantCohortCacheEntry getOrLoadTenantCohort(
            UUID tenantId, boolean includeCohortEvents) {
        TenantCohortCacheEntry existing =
                tenantCohortCache.get(tenantId, ignored -> loadTenantCohort(tenantId, includeCohortEvents))
                        .await()
                        .indefinitely();
        if (includeCohortEvents && !existing.cohortLoaded()) {
            TenantCohortCacheEntry upgraded = loadTenantCohort(tenantId, true);
            tenantCohortCache.invalidate(tenantId).await().indefinitely();
            return tenantCohortCache.get(tenantId, ignored -> upgraded).await().indefinitely();
        }
        return existing;
    }

    public List<FeedbackEvent> getOrLoadRecentFeedback(UUID tenantId, String externalUserId) {
        UserProfileKey key = new UserProfileKey(tenantId, externalUserId);
        return userFeedbackCache
                .get(
                        key,
                        ignored ->
                                feedbackRepository.listRecentForUser(
                                        tenantId,
                                        externalUserId,
                                        Instant.EPOCH,
                                        USER_FEEDBACK_LIMIT))
                .await()
                .indefinitely();
    }

    public void invalidateUserProfile(UUID tenantId, String externalUserId) {
        if (tenantId == null || externalUserId == null) {
            return;
        }
        userProfileCache.invalidate(new UserProfileKey(tenantId, externalUserId)).await().indefinitely();
    }

    public void invalidateUserFeedback(UUID tenantId, String externalUserId) {
        if (tenantId == null || externalUserId == null) {
            return;
        }
        userFeedbackCache.invalidate(new UserProfileKey(tenantId, externalUserId)).await().indefinitely();
    }

    public void invalidateTenantCohort(UUID tenantId) {
        if (tenantId == null) {
            return;
        }
        tenantCohortCache.invalidate(tenantId).await().indefinitely();
    }

    private UserServingSnapshot loadUserProfile(UUID tenantId, String externalUserId) {
        Optional<EndUser> userOpt = userRepository.findByExternalId(tenantId, externalUserId);
        String defaultTimezone = userOpt.map(EndUser::defaultTimezone).orElse(null);
        List<BehavioralEvent> events =
                eventRepository.listRecentForUser(tenantId, externalUserId, USER_EVENT_LIMIT);
        Map<UUID, CatalogItem> catalogById = resolveCatalogForEvents(tenantId, events);
        return new UserServingSnapshot(defaultTimezone, events, catalogById);
    }

    private TenantCohortCacheEntry loadTenantCohort(UUID tenantId, boolean includeCohortEvents) {
        List<CatalogItem> popularItems =
                catalogRepository.list(tenantId, null, POPULAR_ITEM_LIMIT, 0);
        List<BehavioralEvent> cohortEvents =
                includeCohortEvents
                        ? eventRepository.listRecentForTenant(tenantId, COHORT_EVENT_LIMIT)
                        : List.of();
        Map<UUID, CatalogItem> catalog = new LinkedHashMap<>();
        for (CatalogItem item : popularItems) {
            catalog.put(item.itemId(), item);
        }
        catalog.putAll(resolveCatalogForEvents(tenantId, cohortEvents));
        return new TenantCohortCacheEntry(popularItems, cohortEvents, Map.copyOf(catalog), includeCohortEvents);
    }

    private Map<UUID, CatalogItem> resolveCatalogForEvents(
            UUID tenantId, List<BehavioralEvent> events) {
        Map<UUID, CatalogItem> target = new LinkedHashMap<>();
        for (BehavioralEvent event : events) {
            if (!target.containsKey(event.itemId())) {
                catalogRepository
                        .findById(tenantId, event.itemId())
                        .ifPresent(item -> target.put(item.itemId(), item));
            }
        }
        return Map.copyOf(target);
    }

    public record UserProfileKey(UUID tenantId, String externalUserId) {}

    public record UserServingSnapshot(
            String defaultTimezone,
            List<BehavioralEvent> events,
            Map<UUID, CatalogItem> catalogById) {}

    public record TenantCohortCacheEntry(
            List<CatalogItem> popularItems,
            List<BehavioralEvent> cohortEvents,
            Map<UUID, CatalogItem> catalogById,
            boolean cohortLoaded) {}

    public record LookupResult<T>(T value, boolean cacheHit) {}
}
