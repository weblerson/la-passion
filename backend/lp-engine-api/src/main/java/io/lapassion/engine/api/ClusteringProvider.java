package io.lapassion.engine.api;

import io.lapassion.domain.BehavioralEvent;
import java.util.List;
import java.util.UUID;

/** Offline/incremental clustering port discovering latent behavioral profiles. */
public interface ClusteringProvider {

    String providerId();

    /**
     * Discovers spatio-temporal clusters from a user's historical BehavioralEvents.
     * Pure deterministic function given a fixed random seed and event list.
     */
    UserClusterProfile buildUserProfile(
            UUID tenantId,
            String externalUserId,
            List<BehavioralEvent> events,
            ClusteringConfig config);
}
