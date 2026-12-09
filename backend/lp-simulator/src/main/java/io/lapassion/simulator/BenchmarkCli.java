package io.lapassion.simulator;

import io.lapassion.engine.api.ScoringEngine;
import io.lapassion.engine.baseline.BaselineScoringEngine;
import io.lapassion.engine.smile.SmileScoringEngine;
import io.lapassion.simulator.ChronologicalEvaluator.EvaluationReport;
import io.lapassion.simulator.ChronologicalEvaluator.GlobalPopularityControlEngine;
import io.lapassion.simulator.RoutineSimulator.PersonaType;
import io.lapassion.simulator.RoutineSimulator.SimulatedDataset;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;

/**
 * Reproducible chronological benchmark runner comparing Uncontextual Control,
 * Tier 0 Baseline, and Tier 1 SMILE Clustering across frozen and prequential regimes.
 */
public final class BenchmarkCli {

    private BenchmarkCli() {}

    public static void main(String[] args) throws IOException {
        long seed = 20261209L;
        int weeks = 8;
        Path reportPath = null;

        for (String arg : args) {
            if (arg.startsWith("--seed=")) {
                seed = Long.parseLong(arg.substring("--seed=".length()));
            } else if (arg.startsWith("--weeks=")) {
                weeks = Integer.parseInt(arg.substring("--weeks=".length()));
            } else if (arg.startsWith("--write-report=")) {
                reportPath = Path.of(arg.substring("--write-report=".length()));
            }
        }

        String markdown = runAndFormatMarkdown(seed, weeks);
        System.out.println(markdown);

        if (reportPath != null) {
            if (reportPath.getParent() != null) {
                Files.createDirectories(reportPath.getParent());
            }
            Files.writeString(reportPath, markdown, StandardCharsets.UTF_8);
            System.out.println("Benchmark report written to: " + reportPath);
        }
    }

    public static String runAndFormatMarkdown(long seed, int weeks) {
        SimulatedDataset dataset = RoutineSimulator.generate(seed, weeks);
        int totalEvents =
                dataset.users().stream().mapToInt(u -> u.chronologicalEvents().size()).sum();

        List<ScoringEngine> engines =
                List.of(
                        new GlobalPopularityControlEngine(),
                        new BaselineScoringEngine(),
                        new SmileScoringEngine());

        List<EvaluationReport> frozenReports =
                engines.stream()
                        .map(engine -> ChronologicalEvaluator.evaluate(engine, dataset, 0.70))
                        .toList();
        List<EvaluationReport> onlineReports =
                engines.stream()
                        .map(
                                engine ->
                                        ChronologicalEvaluator.evaluateOnlineChronological(
                                                engine, dataset, 0.30))
                        .toList();

        StringBuilder sb = new StringBuilder();
        sb.append("# Milestone M2 — Chronological Spatio-Temporal Benchmark Report\n\n");
        sb.append(
                String.format(
                        Locale.US,
                        "- **Seed:** `%d` | **Window:** `%d` weeks | **Synthetic Users:** `%d` | **Total Events:** `%d`%n%n",
                        seed, weeks, dataset.users().size(), totalEvents));

        appendRegime(sb, "Regime 1: Frozen Chronological Holdout (70% Train / 30% Test)", frozenReports);
        sb.append('\n');
        appendRegime(
                sb,
                "Regime 2: Online Prequential Replay (30% Warm-up / 70% Streaming Replay)",
                onlineReports);
        return sb.toString();
    }

    private static void appendRegime(
            StringBuilder sb, String title, List<EvaluationReport> reports) {
        sb.append("## ").append(title).append("\n\n");
        sb.append(
                "| Engine | Queries | HR@1 | HR@3 | HR@5 | MRR | NDCG@5 | Coverage | Mean Latency (ms) | p95 Latency (ms) |\n");
        sb.append("| :--- | ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: |\n");
        for (EvaluationReport r : reports) {
            sb.append(
                    String.format(
                            Locale.US,
                            "| `%s` | %d | %.2f%% | %.2f%% | %.2f%% | %.4f | %.4f | %.2f%% | %.3f | %.3f |%n",
                            r.engineId(),
                            r.totalQueries(),
                            r.hrAt1() * 100.0,
                            r.hrAt3() * 100.0,
                            r.hrAt5() * 100.0,
                            r.mrr(),
                            r.ndcgAt5(),
                            r.coverage() * 100.0,
                            r.meanLatencyMs(),
                            r.p95LatencyMs()));
        }

        sb.append("\n### HR@1 Breakdown by Persona Archetype\n\n");
        sb.append("| Engine | Manaus Commuter | Night Shift (Midnight) | Food Delivery | Habit Drift |\n");
        sb.append("| :--- | ---: | ---: | ---: | ---: |\n");
        for (EvaluationReport r : reports) {
            sb.append(
                    String.format(
                            Locale.US,
                            "| `%s` | %.2f%% | %.2f%% | %.2f%% | %.2f%% |%n",
                            r.engineId(),
                            r.hrAt1ByPersona().getOrDefault(PersonaType.MANA_COMMUTER, 0.0) * 100.0,
                            r.hrAt1ByPersona().getOrDefault(PersonaType.NIGHT_SHIFT, 0.0) * 100.0,
                            r.hrAt1ByPersona().getOrDefault(PersonaType.FOOD_DELIVERY, 0.0) * 100.0,
                            r.hrAt1ByPersona().getOrDefault(PersonaType.HABIT_DRIFT, 0.0) * 100.0));
        }
    }
}
