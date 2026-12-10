# Milestone M2: Spatio-Temporal Clustering Engine & Benchmark Harness

**Status:** Completed (`2026-12-09`)  
**Target Version:** `v0.2.0` ([Release Notes](../../history/releases/v0.2.0.md) • [Benchmark Report](../../research/spikes/M2-benchmark-results.md))  
**Parent Plan:** [development-plan.md](../development-plan.md)  
**Governing Contracts:** [scoring-engine-port-contract.md](../../contracts/scoring-engine-port-contract.md) (`v0.1.0`), [02-contextual-clustering-and-rec-theory.md](../../domain/02-contextual-clustering-and-rec-theory.md), [componentization-and-change-protocol.md](../../contracts/componentization-and-change-protocol.md)

---

## 1. Milestone Objective

Deliver the missing core of La Passion v1.0—a **real, benchmarked, explainable contextual recommendation & clustering engine** in pure Java (`lp-engine-baseline` + `lp-engine-smile` + `lp-simulator`), complete with chronological evaluation (`HR@K`, `MRR`, `NDCG@K`) and `/v1/recommendations/query` + `/v1/users/{id}/clusters`.

---

## 2. Atomic Sub-Milestones

### M2.1 — Spatio-Temporal Feature Builder (`lp-domain` / `lp-engine-api`)
- [x] Implement local-clock conversion from `(occurred_at UTC, timezone / utc_offset_minutes)` so habits align with user local time.
- [x] Implement cyclical temporal encoding ($\sin/\cos$ for minute-of-day `[0..1440)` and day-of-week `[0..7)`, plus `is_weekend` indicator) verifying wrap-around continuity (`23:55` $\leftrightarrow$ `00:05`).
- [x] Implement Haversine geodesic distance (meters), spatial venue deduplication/snapping, and exponential recency-decay weights $w(\Delta t) = e^{-\lambda \Delta t}$.

### M2.2 — Tier 0 Baseline Engine & Cold-Start Ladder (`lp-engine-baseline`)
- [x] Implement `BaselineScoringEngine` (zero external ML dependencies):
  - Blends recency-decayed per-user time-window affinity $\to$ tenant cohort time-window popularity $\to$ global tenant fallback (`personalized` $\to$ `hybrid_cohort` $\to$ `fallback_popular`).
  - Emits calibrated confidence levels (`high | medium | low`) and human-readable `reason_codes` (`weekday_morning_routine`, `recent_choice`, `popular_now`).
- [x] Pass full `ScoringEngineContractTest` suite.

### M2.3 — Tier 1 Unsupervised Clustering Adapter via SMILE (`lp-engine-smile` + `lp-api`)
- [x] Integrate `smile-core` inside `lp-engine-smile`:
  - **Spatial Place Clustering (Mobility items with `GeoPoint`):** `DBSCAN` / `HDBSCAN` over Haversine distance matrix to coalesce noisy GPS pins around physical destinations (e.g., `150 m` radius) while isolating one-off noise outliers (`Clustering.OUTLIER`).
  - **Temporal & Behavioral Routine Clustering (All Verticals):** Unsupervised clustering over normalized `(sin_hour, cos_hour, sin_dow, cos_dow, category/item affinity)` vectors to discover routine clusters (e.g., *"Weekday Morning Commute"*, *"Weekend Evening Leisure"*).
- [x] Wire `/v1/recommendations/query` and `/v1/users/{external_user_id}/clusters` in `lp-api` with resilient fallback decorator (`lapassion.engine.provider=smile`, falling back to `baseline` on cold-start or sparse data $< N_{\min}$ events).

### M2.4 — Synthetic Routine Simulator & Chronological Benchmark CLI (`lp-simulator`)
- [x] Build deterministic `RoutineSimulator` generating multi-week event streams across diverse personas:
  - *Manaus Student/Commuter* (home $\to$ Fundação Matias Machline mornings, gym/home evenings, Studio 5 weekends, with realistic $\pm 60\text{ m}$ GPS jitter and $\pm 25\text{ min}$ clock variance);
  - *Night-Shift Healthcare Worker* (crossing midnight `23:30`–`00:30` boundary—testing cyclical time);
  - *Multi-Vertical Food Delivery User* (weekday lunch bowls vs. Friday night pizza);
  - *Habit-Drift User* (changing workplace mid-quarter—testing recency decay).
- [x] Implement chronological split evaluator computing `HR@1`, `HR@3`, `MRR`, `NDCG@5`, coverage, and `p95` query latency, saving reproducible benchmark summaries under `.kb/research/spikes/`.

---

## 3. Non-Blocking Isolation, `draw.io` & Living Paper Deliverables
- `lp-engine-baseline` (`M2.2`) permanently satisfies `ScoringEngine`, allowing `lp-api` and `apps/client` to function end-to-end even while `lp-engine-smile` (`M2.3`) is tuned or extended.
- **`draw.io` Sync (`docs(diagrams)`):** Update Architecture (`lp-engine-*` & `lp-simulator` in [`01-componentized-architecture.drawio.svg`](../../../docs/diagrams/01-componentized-architecture.drawio.svg)) and Service Flow (`Pipeline B — SMILE Contextual Cluster Ranker & Cold-Start Ladder` in [`03-backend-service-and-clustering-flow.drawio.svg`](../../../docs/diagrams/03-backend-service-and-clustering-flow.drawio.svg)).
- **Article & Google Docs Sync (`docs(article)`):** Populate Sections `2.1.2` (*Clustering e Modelagem Espaço-Temporal*) and `4. Resultados` of [`la-passion-2-artigo.md`](../../../docs/article/la-passion-2-artigo.md) with empirical chronological tables (`HR@1`, `HR@3`, `MRR`, `NDCG@5`, latency) comparing `lp-engine-smile` vs. `lp-engine-baseline` vs. v1.0's 63% mock reference, then 3-way sync to Google Docs.
