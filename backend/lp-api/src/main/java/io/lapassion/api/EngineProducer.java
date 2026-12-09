package io.lapassion.api;

import io.lapassion.engine.api.ClusteringProvider;
import io.lapassion.engine.api.FeedbackAdjuster;
import io.lapassion.engine.api.ResilientScoringEngine;
import io.lapassion.engine.api.ScoringEngine;
import io.lapassion.engine.baseline.BaselineScoringEngine;
import io.lapassion.engine.smile.SmileClusteringProvider;
import io.lapassion.engine.smile.SmileScoringEngine;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Produces;
import org.eclipse.microprofile.config.inject.ConfigProperty;

/** CDI wiring exposing the configured ScoringEngine (wrapped with FeedbackAdjuster and fallback) and ClusteringProvider. */
@ApplicationScoped
public class EngineProducer {

    @ConfigProperty(name = "lapassion.engine.provider", defaultValue = "smile")
    String engineProvider;

    @ConfigProperty(name = "lapassion.engine.fallback-on-error", defaultValue = "true")
    boolean fallbackOnError;

    @Produces
    @ApplicationScoped
    public ScoringEngine scoringEngine() {
        BaselineScoringEngine baseline = new BaselineScoringEngine();
        ScoringEngine activeEngine =
                "baseline".equalsIgnoreCase(engineProvider)
                        ? baseline
                        : new ResilientScoringEngine(
                                new SmileScoringEngine(), baseline, fallbackOnError);
        return new FeedbackAdjuster(activeEngine);
    }

    @Produces
    @ApplicationScoped
    public ClusteringProvider clusteringProvider() {
        return new SmileClusteringProvider();
    }
}
