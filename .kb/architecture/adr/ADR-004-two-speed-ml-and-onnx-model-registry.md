# ADR-004: Two-Speed Machine Learning — Online Per-User Bandit & Batch ONNX Model Registry

- **Status:** `Accepted`
- **Date:** 2026-12-09
- **Decision Makers:** Project Co-Authors & Architecture
- **Related ADRs:** [ADR-002](./ADR-002-tech-stack.md), [ADR-003](./ADR-003-componentized-hexagonal-and-change-isolation.md), [ADR-005](./ADR-005-google-cloud-serverless-and-dual-mode.md)
- **Related Contracts:** [scoring-engine-port-contract.md](../../contracts/scoring-engine-port-contract.md), [domain-and-event-contract-draft.md](../../contracts/domain-and-event-contract-draft.md)

---

## Context & Problem Statement

In `v1.0.0` (`M0`–`M5`), **La Passion 2.0** delivered a deterministic hexagonal baseline (`lp-engine-baseline`, Tier 0) and an in-memory unsupervised clustering engine (`lp-engine-smile`, Tier 1 DBSCAN + fixed decay/cooldown heuristics). While this established sub-10 ms latency and reproducible benchmarks, it left two core functional gaps:

1. **No Persisted Trained ML Model:** `SmileScoringEngine` recomputes heuristic formulas with global constants rather than training, versioning, validating, and serving learned model parameters per tenant.
2. **No Continuous Per-User Parameter Learning:** Apart from a 6-hour dismiss cooldown (`FeedbackAdjuster`), user interactions (`events` and `feedback`) do not incrementally update a persisted learned preference vector per user.

We need a real machine learning architecture that:
- Learns a user's individual routine and preferences **immediately** over a handful of interactions (essential both for real day-1 UX and live demonstrations);
- Trains, evaluates, versions, and serves **real supervised ranking models per tenant** respecting each tenant's custom `TenantConfig`;
- Preserves `ADR-003` hexagonal isolation (`ScoringEngine` SPI) and scales to zero cost on Google Cloud (`ADR-005`).

## Options Considered

1. **Option A (Selected) — Two-Speed Hybrid Architecture (Online Per-User Contextual Learner + Python LightGBM/GBDT Trainer exporting `.onnx` to Model Registry + JVM `lp-engine-onnx` Inference):**
   - *Fast Loop (Online):* Pure-Java `OnlinePreferenceLearner` (contextual LinUCB / regularized SGD) updates per-user learned feature weights stored in PostgreSQL (`user_learned_profiles`) in `< 5 ms` upon every event/feedback.
   - *Slow Loop (Batch / On-Demand Training):* `ml/lp-ml-trainer` (Python 3.12 + `LightGBM`/`scikit-learn` + `onnxmltools`) trains tenant-specific ranking models on chronological `(context, candidate, user_features) -> outcome` datasets, enforces a **Champion/Challenger holdout gate** (`NDCG@5`, `HR@1`, `MRR`, `AUC`), and publishes `.onnx` + `model_card.json` artifacts to local disk (Demo) or **Google Cloud Storage** (Cloud Prod).
   - *Serving (`lp-engine-onnx`, Tier 2):* Microsoft ONNX Runtime JVM (`onnxruntime`) hot-loads each tenant's active `.onnx` artifact into memory (`< 2 ms` CPU inference), fused with the user's online learned weights and protected by `ResilientScoringEngine` (`Tier 2 ONNX -> Tier 1 SMILE -> Tier 0 Baseline`).
2. **Option B — External Always-On Python Model Server / Vertex AI Dedicated Online Endpoint:**
   - Adds inter-service network latency on every query and incurs continuous `24/7` VM/endpoint billing on Google Cloud even at zero traffic.
3. **Option C — Pure Java Training Only (No Python / No ONNX):**
   - Limits ecosystem interoperability, feature-importance tooling, and future neural/tree model experimentation in Python notebooks or Cloud Run Jobs.

## Decision

Adopt **Option A (Two-Speed Hybrid ML with ONNX Runtime JVM + Online Per-User Contextual Bandit)**:

1. **Pure-Java Fast Loop (`OnlinePreferenceLearner`):** Pertains to `lp-engine-api` / `lp-engine-onnx`; maintains per-user contextual weight vectors + configurable exploration bonus (`exploration_alpha` from `TenantConfig`), persisted in `user_learned_profiles` and invalidated/refreshed in Caffeine on every `/v1/events` and `/v1/feedback` call.
2. **Containerized Python Trainer (`ml/lp-ml-trainer`):** Independent monorepo component (`ml` commit scope) producing portable Opset-compliant `.onnx` artifacts and structured `model_card.json` metadata (metrics, training window, feature importances) registered in `tenant_models` and stored in local volume or GCS (`gs://<bucket>/models/<tenant_id>/<version>/model.onnx`).
3. **Tier 2 JVM Engine (`backend/lp-engine-onnx`):** Implements `ScoringEngine`, passes `ScoringEngineContractTest`, caches active `OrtSession` instances per `(tenantId, modelVersion)`, and degrades gracefully to `lp-engine-smile` and `lp-engine-baseline` whenever a new tenant has not yet trained its first `.onnx` model.

## Consequences

### Positive
- **True immediate + structural learning:** Users experience instant adaptation within 3–5 interactions (Fast Loop) backed by high-accuracy gradient-boosted `.onnx` ranking across cohorts and spatio-temporal interactions (Slow Loop).
- **Zero idle ML serving cost:** In-process ONNX Runtime JVM runs inside `lapassion-api` with `< 2 ms` inference and zero dedicated GPU/endpoint idle charges, while `lp-ml-trainer` runs as an ephemeral Cloud Run Job (`ADR-005`).
- **Full explainability for academic defense (*banca*):** Every trained `.onnx` model publishes exact `HR@1`, `NDCG@5`, `MRR`, `AUC`, and normalized feature importances viewable in the Multi-Tenant Studio UI.

### Negative / Trade-offs & Mitigations
- **Native ONNX Runtime JNI library in container image:** `onnxruntime` bundles native Linux shared libraries (`glibc` / `musl`). *Mitigation:* Use `eclipse-temurin:21-jre` (glibc-compatible slim base or matching musl build) in `backend/Dockerfile` and verify in `make verify-e2e`.
