package io.lapassion.simulator;

import io.lapassion.domain.BehavioralEvent;
import io.lapassion.domain.CatalogItem;
import io.lapassion.domain.ConfidenceLevel;
import io.lapassion.domain.RecommendationResult;
import io.lapassion.domain.RecommendationStrategy;
import io.lapassion.domain.ScoredRecommendation;
import io.lapassion.engine.api.RecommendationQuery;
import io.lapassion.engine.api.ScoringEngine;
import io.lapassion.engine.api.TenantCohortSnapshot;
import io.lapassion.engine.api.UserHistorySnapshot;
import io.lapassion.simulator.RoutineSimulator.PersonaType;
import io.lapassion.simulator.RoutineSimulator.SimulatedDataset;
import io.lapassion.simulator.RoutineSimulator.SimulatedUser;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Strictly chronological (zero-leakage) offline evaluator computing HR@1, HR@3, HR@5,
 * MRR, NDCG@5, coverage, and query latency percentiles across synthetic personas.
 */
public final class ChronologicalEvaluator {

    public record EvaluationReport(
            String engineId,
            int totalQueries,
            double hrAt1,
            double hrAt3,
            double hrAt5,
            double mrr,
            double ndcgAt5,
            double coverage,
            double meanLatencyMs,
            double p95LatencyMs,
            Map<PersonaType, Double> hrAt1ByPersona) {}

    private ChronologicalEvaluator() {}

    public static EvaluationReport evaluate(
            ScoringEngine engine, SimulatedDataset dataset, double trainRatio) {
        return runEvaluation(engine, dataset, trainRatio, false);
    }

    /**
     * Prequential online chronological evaluation: warms up on the initial prefix, then queries
     * each subsequent event right before appending it to the user's rolling history (measuring
     * real-world adaptation on habit-drift cohorts without future leakage).
     */
    public static EvaluationReport evaluateOnlineChronological(
            ScoringEngine engine, SimulatedDataset dataset, double warmupRatio) {
        return runEvaluation(engine, dataset, warmupRatio, true);
    }

    private static EvaluationReport runEvaluation(
            ScoringEngine engine, SimulatedDataset dataset, double trainRatio, boolean onlineUpdate) {
        List<BehavioralEvent> globalTrainEvents = new ArrayList<>();
        Map<String, SplitUser> splits = new LinkedHashMap<>();

        for (SimulatedUser user : dataset.users()) {
            List<BehavioralEvent> events = user.chronologicalEvents();
            int splitIdx = Math.max(1, (int) Math.floor(events.size() * trainRatio));
            List<BehavioralEvent> train = events.subList(0, splitIdx);
            List<BehavioralEvent> test = events.subList(splitIdx, events.size());
            globalTrainEvents.addAll(train);
            splits.put(user.externalUserId(), new SplitUser(user, train, test));
        }

        // Compute popularity from initial window only (zero future leakage)
        Map<UUID, Long> trainCounts = new LinkedHashMap<>();
        for (BehavioralEvent ev : globalTrainEvents) {
            trainCounts.merge(ev.itemId(), 1L, Long::sum);
        }
        List<CatalogItem> popularByTrain =
                dataset.catalogItems().stream()
                        .sorted(
                                Comparator.<CatalogItem>comparingLong(
                                                i -> -trainCounts.getOrDefault(i.itemId(), 0L))
                                        .thenComparing(CatalogItem::itemId))
                        .toList();

        TenantCohortSnapshot cohortSnapshot =
                new TenantCohortSnapshot(dataset.tenantId(), popularByTrain, globalTrainEvents);

        int totalQueries = 0;
        int hits1 = 0;
        int hits3 = 0;
        int hits5 = 0;
        int nonEmptyResponses = 0;
        double mrrSum = 0.0;
        double ndcg5Sum = 0.0;

        List<Double> latenciesMs = new ArrayList<>();
        Map<PersonaType, int[]> personaStats = new EnumMap<>(PersonaType.class);

        for (SplitUser split : splits.values()) {
            SimulatedUser user = split.user();
            List<BehavioralEvent> rollingHistory = new ArrayList<>(split.train());
            UserHistorySnapshot userSnapshot =
                    new UserHistorySnapshot(
                            dataset.tenantId(),
                            user.externalUserId(),
                            user.timezone(),
                            rollingHistory,
                            dataset.catalogById());

            int[] pStats = personaStats.computeIfAbsent(user.persona(), ignored -> new int[2]);
            for (BehavioralEvent holdout : split.test()) {
                RecommendationQuery query =
                        new RecommendationQuery(
                                dataset.tenantId(),
                                user.externalUserId(),
                                5,
                                holdout.context());

                long t0 = System.nanoTime();
                RecommendationResult result = engine.recommend(query, userSnapshot, cohortSnapshot);
                double latencyMs = (System.nanoTime() - t0) / 1_000_000.0;
                latenciesMs.add(latencyMs);

                totalQueries++;
                pStats[1]++;
                if (!result.recommendations().isEmpty()) {
                    nonEmptyResponses++;
                }

                int foundRank = findRank(result.recommendations(), holdout.itemId());
                if (foundRank == 1) {
                    hits1++;
                    pStats[0]++;
                }
                if (foundRank > 0 && foundRank <= 3) {
                    hits3++;
                }
                if (foundRank > 0 && foundRank <= 5) {
                    hits5++;
                    ndcg5Sum += 1.0 / (Math.log(foundRank + 1.0) / Math.log(2.0));
                }
                if (foundRank > 0) {
                    mrrSum += 1.0 / foundRank;
                }

                if (onlineUpdate) {
                    rollingHistory.add(holdout);
                    userSnapshot =
                            new UserHistorySnapshot(
                                    dataset.tenantId(),
                                    user.externalUserId(),
                                    user.timezone(),
                                    rollingHistory,
                                    dataset.catalogById());
                }
            }
        }

        double[] sortedLatencies = latenciesMs.stream().mapToDouble(Double::doubleValue).sorted().toArray();
        double meanLatency =
                sortedLatencies.length == 0
                        ? 0.0
                        : Arrays.stream(sortedLatencies).average().orElse(0.0);
        double p95Latency =
                sortedLatencies.length == 0
                        ? 0.0
                        : sortedLatencies[
                                Math.min(
                                        sortedLatencies.length - 1,
                                        (int) Math.ceil(0.95 * sortedLatencies.length) - 1)];

        Map<PersonaType, Double> hr1Persona = new EnumMap<>(PersonaType.class);
        for (Map.Entry<PersonaType, int[]> entry : personaStats.entrySet()) {
            int[] st = entry.getValue();
            hr1Persona.put(entry.getKey(), st[1] == 0 ? 0.0 : (double) st[0] / st[1]);
        }

        double denom = Math.max(1, totalQueries);
        return new EvaluationReport(
                engine.engineId(),
                totalQueries,
                hits1 / denom,
                hits3 / denom,
                hits5 / denom,
                mrrSum / denom,
                ndcg5Sum / denom,
                nonEmptyResponses / denom,
                meanLatency,
                p95Latency,
                Map.copyOf(hr1Persona));
    }

    private static int findRank(List<ScoredRecommendation> recs, UUID targetId) {
        for (ScoredRecommendation rec : recs) {
            if (targetId.equals(rec.itemId())) {
                return rec.rank();
            }
        }
        return -1;
    }

    private record SplitUser(
            SimulatedUser user, List<BehavioralEvent> train, List<BehavioralEvent> test) {}

    /** Naive uncontextual global frequency control simulating v1.0 static popularity ranking. */
    public static final class GlobalPopularityControlEngine implements ScoringEngine {

        @Override
        public String engineId() {
            return "uncontextual-popularity-control";
        }

        @Override
        public RecommendationResult recommend(
                RecommendationQuery query,
                UserHistorySnapshot userSnapshot,
                TenantCohortSnapshot tenantSnapshot) {
            long started = System.nanoTime();
            List<CatalogItem> popular = tenantSnapshot.popularItems();
            int limit = Math.min(query.topK(), popular.size());
            List<ScoredRecommendation> recs = new ArrayList<>(limit);
            for (int i = 0; i < limit; i++) {
                CatalogItem item = popular.get(i);
                recs.add(
                        new ScoredRecommendation(
                                i + 1,
                                item.itemId(),
                                item.externalItemId(),
                                item.name(),
                                item.subtitle(),
                                item.category(),
                                item.location(),
                                Math.max(0.05, 0.90 - i * 0.15),
                                ConfidenceLevel.LOW,
                                List.of("global_popularity")));
            }
            return new RecommendationResult(
                    UUID.randomUUID(),
                    RecommendationStrategy.FALLBACK_POPULAR,
                    engineId(),
                    Math.max(0L, (System.nanoTime() - started) / 1_000_000L),
                    recs);
        }
    }
}
