package io.lapassion.domain;

/** Closed-loop outcome linked to a prior RecommendationResult. */
public enum FeedbackOutcome {
    IMPRESSION,
    ACCEPTED,
    DISMISSED,
    OVERRIDDEN
}
