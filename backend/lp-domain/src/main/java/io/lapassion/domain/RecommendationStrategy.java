package io.lapassion.domain;

/** Strategy tier used to produce a contextual recommendation set. */
public enum RecommendationStrategy {
    PERSONALIZED_CLUSTER,
    HYBRID_COHORT,
    FALLBACK_POPULAR
}
