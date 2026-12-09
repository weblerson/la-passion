package io.lapassion.engine.smile;

import io.lapassion.engine.api.ScoringEngine;
import io.lapassion.engine.api.ScoringEngineContractTest;

class SmileScoringEngineContractTest extends ScoringEngineContractTest {

    private final ScoringEngine engine = new SmileScoringEngine();

    @Override
    protected ScoringEngine engine() {
        return engine;
    }
}
