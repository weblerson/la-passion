package io.lapassion.engine.api;

import io.lapassion.domain.ConfidenceLevel;
import io.lapassion.domain.FeedbackEvent;
import io.lapassion.domain.FeedbackOutcome;
import io.lapassion.domain.RecommendationResult;
import io.lapassion.domain.ScoredRecommendation;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * Pure-Java ScoringEngine decorator incorporating closed-loop FeedbackEvent signals.
 * Applies a bounded session cooldown to explicitly dismissed suggestions and a mild confirmation
 * boost to recently accepted/overridden items without altering underlying engine isolation.
 */
public final class FeedbackAdjuster implements ScoringEngine {

    public static final Duration DEFAULT_COOLDOWN_WINDOW = Duration.ofHours(6);
    public static final double DEFAULT_DISMISS_MULTIPLIER = 0.25;
    public static final double DEFAULT_ACCEPTED_BOOST = 0.05;
    private static final Duration FUTURE_CLOCK_SKEW = Duration.ofMinutes(5);

    private final ScoringEngine delegate;
    private final Duration cooldownWindow;
    private final double dismissMultiplier;
    private final double acceptedBoost;

    public FeedbackAdjuster(ScoringEngine delegate) {
        this(
                delegate,
                DEFAULT_COOLDOWN_WINDOW,
                DEFAULT_DISMISS_MULTIPLIER,
                DEFAULT_ACCEPTED_BOOST);
    }

    public FeedbackAdjuster(
            ScoringEngine delegate,
            Duration cooldownWindow,
            double dismissMultiplier,
            double acceptedBoost) {
        this.delegate = Objects.requireNonNull(delegate, "delegate engine must not be null.");
        this.cooldownWindow =
                Objects.requireNonNull(cooldownWindow, "cooldownWindow must not be null.");
        if (cooldownWindow.isNegative() || cooldownWindow.isZero()) {
            throw new IllegalArgumentException("cooldownWindow must be positive.");
        }
        if (dismissMultiplier < 0.0 || dismissMultiplier > 1.0) {
            throw new IllegalArgumentException("dismissMultiplier must be in [0.0, 1.0].");
        }
        if (acceptedBoost < 0.0 || acceptedBoost > 0.5) {
            throw new IllegalArgumentException("acceptedBoost must be in [0.0, 0.5].");
        }
        this.dismissMultiplier = dismissMultiplier;
        this.acceptedBoost = acceptedBoost;
    }

    @Override
    public String engineId() {
        return delegate.engineId();
    }

    @Override
    public RecommendationResult recommend(
            RecommendationQuery query,
            UserHistorySnapshot userSnapshot,
            TenantCohortSnapshot tenantSnapshot) {
        RecommendationResult base = delegate.recommend(query, userSnapshot, tenantSnapshot);
        List<FeedbackEvent> recentFeedback = userSnapshot.recentFeedback();
        if (recentFeedback.isEmpty() || base.recommendations().isEmpty()) {
            return base;
        }

        Instant referenceTime = query.context().occurredAt();
        Instant windowStart = referenceTime.minus(cooldownWindow);
        Instant windowEnd = referenceTime.plus(FUTURE_CLOCK_SKEW);

        Map<UUID, FeedbackEvent> latestByItem = new LinkedHashMap<>();
        for (FeedbackEvent event : recentFeedback) {
            if (event.itemId() == null
                    || !event.tenantId().equals(query.tenantId())
                    || !event.externalUserId().equals(query.externalUserId())) {
                continue;
            }
            if (event.occurredAt().isBefore(windowStart) || event.occurredAt().isAfter(windowEnd)) {
                continue;
            }
            if (event.outcome() == FeedbackOutcome.IMPRESSION) {
                continue;
            }
            latestByItem.merge(
                    event.itemId(),
                    event,
                    (existing, candidate) ->
                            candidate.occurredAt().isAfter(existing.occurredAt())
                                    ? candidate
                                    : existing);
        }

        if (latestByItem.isEmpty()) {
            return base;
        }

        List<AdjustedCandidate> adjusted = new ArrayList<>(base.recommendations().size());
        boolean changed = false;
        for (ScoredRecommendation rec : base.recommendations()) {
            FeedbackEvent signal = latestByItem.get(rec.itemId());
            if (signal == null) {
                adjusted.add(new AdjustedCandidate(rec.rank(), rec));
                continue;
            }

            changed = true;
            Set<String> reasons = new LinkedHashSet<>(rec.reasonCodes());
            double adjustedScore = rec.score();
            ConfidenceLevel confidence = rec.confidence();

            if (signal.outcome() == FeedbackOutcome.DISMISSED) {
                adjustedScore = clamp01(rec.score() * dismissMultiplier);
                reasons.add("feedback_dismiss_cooldown");
                confidence = downgradeConfidence(confidence);
            } else if (signal.outcome() == FeedbackOutcome.ACCEPTED
                    || signal.outcome() == FeedbackOutcome.OVERRIDDEN) {
                adjustedScore = clamp01(rec.score() + acceptedBoost);
                reasons.add("feedback_accepted_boost");
            }

            ScoredRecommendation updated =
                    new ScoredRecommendation(
                            rec.rank(),
                            rec.itemId(),
                            rec.externalItemId(),
                            rec.name(),
                            rec.subtitle(),
                            rec.category(),
                            rec.location(),
                            round4(adjustedScore),
                            confidence,
                            List.copyOf(reasons));
            adjusted.add(new AdjustedCandidate(rec.rank(), updated));
        }

        if (!changed) {
            return base;
        }

        adjusted.sort(
                Comparator.comparingDouble((AdjustedCandidate c) -> c.rec().score())
                        .reversed()
                        .thenComparingInt(AdjustedCandidate::originalRank));

        List<ScoredRecommendation> reranked = new ArrayList<>(adjusted.size());
        for (int i = 0; i < adjusted.size(); i++) {
            ScoredRecommendation src = adjusted.get(i).rec();
            reranked.add(
                    new ScoredRecommendation(
                            i + 1,
                            src.itemId(),
                            src.externalItemId(),
                            src.name(),
                            src.subtitle(),
                            src.category(),
                            src.location(),
                            src.score(),
                            src.confidence(),
                            src.reasonCodes()));
        }

        return new RecommendationResult(
                base.recommendationId(),
                base.strategy(),
                base.modelVersion(),
                base.latencyMs(),
                reranked);
    }

    private static ConfidenceLevel downgradeConfidence(ConfidenceLevel level) {
        return switch (level) {
            case HIGH -> ConfidenceLevel.MEDIUM;
            case MEDIUM, LOW -> ConfidenceLevel.LOW;
        };
    }

    private static double clamp01(double value) {
        return Math.max(0.0, Math.min(1.0, value));
    }

    private static double round4(double value) {
        return Math.round(value * 10_000.0) / 10_000.0;
    }

    private record AdjustedCandidate(int originalRank, ScoredRecommendation rec) {}
}
