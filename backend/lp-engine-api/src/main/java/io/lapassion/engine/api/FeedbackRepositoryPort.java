package io.lapassion.engine.api;

import io.lapassion.domain.FeedbackEvent;

/** Persistence port for closed-loop recommendation feedback (implemented in lp-persistence). */
public interface FeedbackRepositoryPort {
    FeedbackEvent record(FeedbackEvent feedback);
}
