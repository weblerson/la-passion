package io.lapassion.engine.baseline;

import io.lapassion.engine.api.ScoringEngine;
import io.lapassion.engine.api.ScoringEngineContractTest;

class BaselineScoringEngineContractTest extends ScoringEngineContractTest {

    private final ScoringEngine engine = new BaselineScoringEngine();

    @Override
    protected ScoringEngine engine() {
        return engine;
    }
}
