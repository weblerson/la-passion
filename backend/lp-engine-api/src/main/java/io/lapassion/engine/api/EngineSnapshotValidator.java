package io.lapassion.engine.api;

import io.lapassion.domain.BehavioralEvent;
import io.lapassion.domain.CatalogItem;
import io.lapassion.domain.TenantIsolationViolationException;
import java.util.List;
import java.util.UUID;

/** Shared pure-Java tenant isolation checks across ScoringEngine and ClusteringProvider adapters. */
public final class EngineSnapshotValidator {

    private EngineSnapshotValidator() {}

    public static void verifyTenantIsolation(
            RecommendationQuery query,
            UserHistorySnapshot userSnapshot,
            TenantCohortSnapshot tenantSnapshot) {
        UUID expectedTenant = query.tenantId();
        if (!expectedTenant.equals(userSnapshot.tenantId())
                || !expectedTenant.equals(tenantSnapshot.tenantId())) {
            throw new TenantIsolationViolationException(
                    "Snapshot tenantId does not match query tenantId.");
        }
        verifyEventsTenant(expectedTenant, userSnapshot.events());
        verifyEventsTenant(expectedTenant, tenantSnapshot.cohortEvents());
        for (CatalogItem item : tenantSnapshot.popularItems()) {
            if (!expectedTenant.equals(item.tenantId())) {
                throw new TenantIsolationViolationException(
                        "CatalogItem crosses tenant boundary.");
            }
        }
    }

    public static void verifyEventsTenant(UUID expectedTenant, List<BehavioralEvent> events) {
        if (events == null) {
            return;
        }
        for (BehavioralEvent event : events) {
            if (!expectedTenant.equals(event.tenantId())) {
                throw new TenantIsolationViolationException(
                        "BehavioralEvent crosses tenant boundary.");
            }
        }
    }
}
