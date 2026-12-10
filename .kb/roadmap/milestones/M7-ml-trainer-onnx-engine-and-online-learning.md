# Milestone M7: Real ML Training Pipeline (`lp-ml-trainer`), ONNX Runtime Engine (`lp-engine-onnx`) & Online Per-User Learner

**Status:** Planned  
**Target Version:** `v1.2.0`  
**Parent Plan:** [development-plan.md](../development-plan.md)  
**Governing Contracts:** [ADR-004](../../architecture/adr/ADR-004-two-speed-ml-and-onnx-model-registry.md), [scoring-engine-port-contract.md](../../contracts/scoring-engine-port-contract.md)

---

## 1. Milestone Objective

Deliver the **Two-Speed Machine Learning core** of **La Passion 2.0**:
1. A containerized Python training pipeline (`ml/lp-ml-trainer`) that extracts chronological behavioral + feedback histories per tenant, trains a supervised **LightGBM / GBDT Contextual Ranking Model**, enforces a **Champion/Challenger holdout gate**, and publishes portable **`.onnx` + `model_card.json`** artifacts to local storage (Demo) or **Google Cloud Storage** (Cloud Prod);
2. A pure-Java Tier 2 **`lp-engine-onnx`** module (`com.microsoft.onnxruntime:onnxruntime`) fused with a real-time per-user **`OnlinePreferenceLearner`** (contextual LinUCB / SGD) so recommendations adapt both immediately per user and structurally per tenant.

---

## 2. Atomic Sub-Milestones

### M7.1 — Canonical Feature Vectorizer & Real-Time `OnlinePreferenceLearner` (`lp-domain`, `lp-engine-api`)
- [ ] Define the fixed-order numeric `CandidateFeatureVector` in `lp-domain` shared 1:1 between Java inference and Python training (cyclical 5D local time alignment, Haversine distance & O-D route transition score gated by `TenantConfig.spatialPolicy()`, cluster membership affinity, recency-decayed item/category frequency using `TenantConfig.halfLifeDays()`, and empirical item acceptance prior).
- [ ] Implement pure-Java `OnlinePreferenceLearner` updating `LearnedUserProfile` weights & diagonal LinUCB uncertainty in `< 2 ms` on `accepted`, `overridden`, and `dismissed` signals, controlled by `TenantConfig.explorationAlpha()`.
- [ ] Verify monotonic preference learning over 3–5 interactions in deterministic unit tests.

### M7.2 — Python Supervised Trainer & ONNX Exporter (`ml/lp-ml-trainer`)
- [ ] Scaffold `ml/lp-ml-trainer/` (`pyproject.toml` / `requirements.txt`, `Dockerfile`, `pytest` suite, `Makefile` target `check-ml`):
  - Chronological dataset builder reading `(behavioral_events, feedback_events, catalog_items, tenant_configs)` for a target `tenant_id` without temporal leakage;
  - LightGBM / Gradient-Boosted binary & ranking trainer producing calibrated acceptance probabilities $P(\text{accept} \mid x)$;
  - Chronological holdout evaluator (`HR@1`, `HR@3`, `NDCG@5`, `MRR`, `AUC`) + **Champion/Challenger Gate** (promotes to `ACTIVE_CHAMPION` only when quality meets or exceeds current champion and minimum sample threshold);
  - Exporter writing Opset-compatible `model.onnx` + `model_card.json` (including normalized `feature_importances`) via pluggable `ArtifactStore` (`file://` local directory for Demo Mode and `gs://` Google Cloud Storage for Cloud Production) and updating `tenant_models`.
- [ ] Add `pytest` tests validating `.onnx` export, numerical parity under `onnxruntime`, and Champion/Challenger promotion/rejection rules.

### M7.3 — Tier 2 `lp-engine-onnx` JVM Adapter & Resilient Ladder (`backend/lp-engine-onnx`)
- [ ] Create Maven module `backend/lp-engine-onnx` implementing `ScoringEngine` (`engineId = "onnx-twospeed-v2"`):
  - Bounded `OrtEnvironment` / `OrtSession` cache keyed by `(tenantId, modelVersion)` with hot-reload when `ModelRegistryPort` reports a newer `ACTIVE_CHAMPION` model;
  - Combines `.onnx` structural score + `OnlinePreferenceLearner` user personalization score + `TenantConfig` policy weights, generating clear explainability `reason_codes` (e.g., `onnx_learned_routine`, `online_user_preference`, `exploratory_discovery`);
  - Delegates seamlessly via `ResilientScoringEngine` (`lp-engine-onnx` $\to$ `lp-engine-smile` $\to$ `lp-engine-baseline`) when a tenant has zero trained `.onnx` artifacts yet.
- [ ] Subclass and pass `ScoringEngineContractTest` (`100%` contract compliance).

### M7.4 — Two-Speed Learning Benchmark in `lp-simulator` & 4-Surface Sync (`v1.2.0`)
- [ ] Extend `lp-simulator` benchmark CLI to evaluate `onnx-twospeed-v2` + `OnlinePreferenceLearner` alongside `smile-st-cluster-v1` and `baseline-v1` across multi-vertical and habit-drift scenarios.
- [ ] Synchronize `README.md`, `.kb/history/CHANGELOG.md`, [`01-componentized-architecture.drawio.svg`](../../../docs/diagrams/01-componentized-architecture.drawio.svg) & [`03-backend-service-and-clustering-flow.drawio.svg`](../../../docs/diagrams/03-backend-service-and-clustering-flow.drawio.svg) (+ `pt-br` mirrors), and [`la-passion-2-artigo.md`](../../../docs/article/la-passion-2-artigo.md) $\leftrightarrow$ Google Docs.
