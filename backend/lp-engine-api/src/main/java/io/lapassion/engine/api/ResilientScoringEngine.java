package io.lapassion.engine.api;

import io.lapassion.domain.RecommendationResult;
import io.lapassion.domain.TenantIsolationViolationException;
import java.util.Objects;

/**
 * ADR-003 resilient decorator wrapping an active ScoringEngine with a fallback engine.
 * Tenant isolation violations are never suppressed.
 */
public final class ResilientScoringEngine implements ScoringEngine {

    private final ScoringEngine primary;
    private final ScoringEngine fallback;
    private final boolean fallbackOnError;

    public ResilientScoringEngine(
            ScoringEngine primary, ScoringEngine fallback, boolean fallbackOnError) {
        this.primary = Objects.requireNonNull(primary, "primary engine must not be null.");
        this.fallback = Objects.requireNonNull(fallback, "fallback engine must not be null.");
        this.fallbackOnError = fallbackOnError;
    }

    @Override
    public String engineId() {
        return primary.engineId();
    }

    @Override
    public RecommendationResult recommend(
            RecommendationQuery query,
            UserHistorySnapshot userSnapshot,
            TenantCohortSnapshot tenantSnapshot) {
        try {
            return primary.recommend(query, userSnapshot, tenantSnapshot);
        } catch (TenantIsolationViolationException ex) {
            throw ex;
        } catch (RuntimeException ex) {
            if (!fallbackOnError) {
                throw ex;
            }
            return fallback.recommend(query, userSnapshot, tenantSnapshot);
        }
    }
}
