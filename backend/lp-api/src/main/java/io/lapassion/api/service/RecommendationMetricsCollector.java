package io.lapassion.api.service;

import io.lapassion.domain.FeedbackOutcome;
import io.lapassion.domain.RecommendationStrategy;
import io.micrometer.core.instrument.MeterRegistry;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.util.Arrays;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Records per-tenant serving latency, fallback rate, cache hit rate, and closed-loop feedback
 * counters both in Micrometer (/q/metrics) and bounded per-tenant sliding windows (/v1/metrics/summary).
 */
@ApplicationScoped
public class RecommendationMetricsCollector {

    private final MeterRegistry meterRegistry;
    private final ConcurrentHashMap<UUID, TenantTelemetryWindow> tenantWindows =
            new ConcurrentHashMap<>();

    @Inject
    public RecommendationMetricsCollector(MeterRegistry meterRegistry) {
        this.meterRegistry = meterRegistry;
    }

    public void recordQuery(
            UUID tenantId, RecommendationStrategy strategy, boolean cacheHit, long durationNanos) {
        boolean isFallback = strategy == RecommendationStrategy.FALLBACK_POPULAR;
        String strategyTag = strategy.name().toLowerCase(Locale.ROOT);
        String cacheTag = cacheHit ? "hit" : "miss";

        meterRegistry
                .counter("lapassion.recommendations.queries", "strategy", strategyTag, "cache", cacheTag)
                .increment();
        meterRegistry
                .timer("lapassion.recommendations.latency", "strategy", strategyTag, "cache", cacheTag)
                .record(durationNanos, TimeUnit.NANOSECONDS);
        if (isFallback) {
            meterRegistry.counter("lapassion.recommendations.fallback").increment();
        }
        meterRegistry.counter("lapassion.recommendations.cache", "result", cacheTag).increment();

        double latencyMs = durationNanos / 1_000_000.0;
        tenantWindows
                .computeIfAbsent(tenantId, ignored -> new TenantTelemetryWindow())
                .recordQuery(isFallback, cacheHit, latencyMs);
    }

    public void recordFeedback(FeedbackOutcome outcome) {
        meterRegistry
                .counter(
                        "lapassion.feedback.events",
                        "outcome",
                        outcome.name().toLowerCase(Locale.ROOT))
                .increment();
    }

    public TenantTelemetrySnapshot snapshotForTenant(UUID tenantId) {
        TenantTelemetryWindow window = tenantWindows.get(tenantId);
        return window == null ? TenantTelemetrySnapshot.EMPTY : window.snapshot();
    }

    public record TenantTelemetrySnapshot(
            long totalQueries,
            double fallbackRatio,
            double cacheHitRatio,
            double latencyP50Ms,
            double latencyP95Ms) {
        static final TenantTelemetrySnapshot EMPTY =
                new TenantTelemetrySnapshot(0L, 0.0, 0.0, 0.0, 0.0);
    }

    private static final class TenantTelemetryWindow {
        private static final int BUFFER_CAPACITY = 1024;

        private final AtomicLong totalQueries = new AtomicLong();
        private final AtomicLong fallbackQueries = new AtomicLong();
        private final AtomicLong cacheHits = new AtomicLong();
        private final double[] latenciesMs = new double[BUFFER_CAPACITY];
        private int writeIndex = 0;
        private int count = 0;

        synchronized void recordQuery(boolean fallback, boolean cacheHit, double latencyMs) {
            totalQueries.incrementAndGet();
            if (fallback) {
                fallbackQueries.incrementAndGet();
            }
            if (cacheHit) {
                cacheHits.incrementAndGet();
            }
            latenciesMs[writeIndex] = latencyMs;
            writeIndex = (writeIndex + 1) % BUFFER_CAPACITY;
            if (count < BUFFER_CAPACITY) {
                count++;
            }
        }

        synchronized TenantTelemetrySnapshot snapshot() {
            long total = totalQueries.get();
            if (total == 0L || count == 0) {
                return TenantTelemetrySnapshot.EMPTY;
            }
            double[] copy = Arrays.copyOf(latenciesMs, count);
            Arrays.sort(copy);
            double p50 = percentile(copy, 0.50);
            double p95 = percentile(copy, 0.95);
            return new TenantTelemetrySnapshot(
                    total,
                    round4((double) fallbackQueries.get() / total),
                    round4((double) cacheHits.get() / total),
                    round2(p50),
                    round2(p95));
        }

        private static double percentile(double[] sorted, double p) {
            if (sorted.length == 0) {
                return 0.0;
            }
            int idx = (int) Math.ceil(p * sorted.length) - 1;
            int clamped = Math.max(0, Math.min(sorted.length - 1, idx));
            return sorted[clamped];
        }

        private static double round2(double value) {
            return Math.round(value * 100.0) / 100.0;
        }

        private static double round4(double value) {
            return Math.round(value * 10_000.0) / 10_000.0;
        }
    }
}
