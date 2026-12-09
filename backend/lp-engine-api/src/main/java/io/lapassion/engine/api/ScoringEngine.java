package io.lapassion.engine.api;

import io.lapassion.domain.RecommendationResult;

/**
 * Primary online serving port for contextual recommendations.
 * Implementations MUST satisfy all invariants in ScoringEngineContractTest.
 */
public interface ScoringEngine {

    /** Unique stable identifier, e.g., "baseline-v1" or "smile-st-cluster-v1". */
    String engineId();

    /**
     * Produces a ranked, bounded RecommendationResult for a tenant-scoped query.
     * Must never throw on cold-start (0 prior events) and must respect query.topK().
     */
    RecommendationResult recommend(
            RecommendationQuery query,
            UserHistorySnapshot userSnapshot,
            TenantCohortSnapshot tenantSnapshot);
}
