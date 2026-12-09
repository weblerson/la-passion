package io.lapassion.api;

import io.lapassion.engine.api.ScoringEngine;
import io.lapassion.engine.baseline.BaselineScoringEngine;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Produces;

/** CDI wiring exposing the active ScoringEngine implementation behind the SPI port. */
@ApplicationScoped
public class EngineProducer {

    @Produces
    @ApplicationScoped
    public ScoringEngine scoringEngine() {
        return new BaselineScoringEngine();
    }
}
