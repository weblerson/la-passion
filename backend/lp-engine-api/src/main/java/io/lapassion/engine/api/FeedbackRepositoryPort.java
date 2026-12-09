package io.lapassion.engine.api;

import io.lapassion.domain.FeedbackEvent;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Persistence port for closed-loop recommendation feedback (implemented in lp-persistence). */
public interface FeedbackRepositoryPort {

    /** Tenant-scoped online recommendation feedback aggregate within an observation window. */
    record FeedbackMetricsSnapshot(
            long impressions,
            long acceptedCount,
            long acceptedAt1Count,
            long dismissedCount,
            long overriddenCount) {

        public long totalDecisions() {
            return acceptedCount + dismissedCount + overriddenCount;
        }
    }

    FeedbackEvent record(FeedbackEvent feedback);

    List<FeedbackEvent> listRecentForUser(
            UUID tenantId, String externalUserId, Instant since, int limit);

    FeedbackMetricsSnapshot summarizeForTenant(UUID tenantId, Instant since);
}
