package io.lapassion.simulator;

import static org.assertj.core.api.Assertions.assertThat;

import io.lapassion.engine.baseline.BaselineScoringEngine;
import io.lapassion.engine.smile.SmileScoringEngine;
import io.lapassion.simulator.ChronologicalEvaluator.EvaluationReport;
import io.lapassion.simulator.ChronologicalEvaluator.GlobalPopularityControlEngine;
import io.lapassion.simulator.RoutineSimulator.PersonaType;
import io.lapassion.simulator.RoutineSimulator.SimulatedDataset;
import org.junit.jupiter.api.Test;

class ChronologicalEvaluatorTest {

    @Test
    void smileAndBaselineOutperformUncontextualPopularityWithinLatencySla() {
        SimulatedDataset dataset = RoutineSimulator.generate(20261209L, 8);

        EvaluationReport control =
                ChronologicalEvaluator.evaluate(new GlobalPopularityControlEngine(), dataset, 0.70);
        EvaluationReport baseline =
                ChronologicalEvaluator.evaluate(new BaselineScoringEngine(), dataset, 0.70);
        EvaluationReport smile =
                ChronologicalEvaluator.evaluate(new SmileScoringEngine(), dataset, 0.70);

        EvaluationReport smileOnline =
                ChronologicalEvaluator.evaluateOnlineChronological(
                        new SmileScoringEngine(), dataset, 0.30);

        // Determinism verification
        EvaluationReport smileRepeat =
                ChronologicalEvaluator.evaluate(new SmileScoringEngine(), dataset, 0.70);
        assertThat(smile.hrAt1()).isEqualTo(smileRepeat.hrAt1());
        assertThat(smile.mrr()).isEqualTo(smileRepeat.mrr());

        // Frozen holdout SLA checks
        assertThat(baseline.hrAt1()).isGreaterThan(control.hrAt1() + 0.45);
        assertThat(smile.hrAt1()).isGreaterThan(0.75);
        assertThat(smile.hrAt3()).isGreaterThan(0.95);
        assertThat(smile.mrr()).isGreaterThan(0.85);
        assertThat(smile.hrAt1ByPersona().get(PersonaType.NIGHT_SHIFT)).isEqualTo(1.0);
        assertThat(smile.hrAt1ByPersona().get(PersonaType.FOOD_DELIVERY)).isEqualTo(1.0);
        assertThat(smile.p95LatencyMs()).isLessThan(100.0);

        // Prequential streaming adaptation check (including habit drift)
        assertThat(smileOnline.hrAt1()).isGreaterThan(0.80);
        assertThat(smileOnline.hrAt1ByPersona().get(PersonaType.HABIT_DRIFT)).isGreaterThan(0.70);
        assertThat(smileOnline.p95LatencyMs()).isLessThan(100.0);
    }
}
