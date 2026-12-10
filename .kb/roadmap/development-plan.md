# Development Plan — La Passion 2.0 (End-to-End Componentized Roadmap)

**Status:** Active (`v2.0` Roadmap — `M0`–`M5` Completed at `v1.0.0`; `M6`–`M10` Planned for Two-Speed ML, Configurable Multi-Tenancy & Google Cloud Production)  
**Last Updated:** 2026-12-09  
**Target Stack:** Java 21/25 LTS + Quarkus 3.x LTS + PostgreSQL/PostGIS + SMILE + ONNX Runtime (`lp-engine-onnx`) + Python `lp-ml-trainer` + Unified Flutter + Google Cloud Serverless ([ADR-002](../architecture/adr/ADR-002-tech-stack.md), [ADR-004](../architecture/adr/ADR-004-two-speed-ml-and-onnx-model-registry.md), [ADR-005](../architecture/adr/ADR-005-google-cloud-serverless-and-dual-mode.md))  
**Change & Isolation Protocol:** [componentization-and-change-protocol.md](../contracts/componentization-and-change-protocol.md) (`ADR-003`)

---

## 1. Execution Philosophy: "Atomic Bricks, Stable Ports, Zero Cascade Delays"

To guarantee a rock-solid, demonstrable university extension project (*projeto de extensão*) that remains easy to extend and immune to mid-project stalls:
1. **Contract & Port First (`M0`):** Lock the pure-Java domain/engine SPI (`lp-domain`, `lp-engine-api`) and the canonical OpenAPI `/v1` firewall (`contracts/openapi/openapi-v1.yaml`) first.
2. **Decoupled Parallel Tracks:** Because `lp-engine-baseline` (backend) and `MockRecommendationGateway` (Flutter client) exist as permanent contract-compliant shims, **Persistence (`M1`), Clustering Intelligence (`M2`), and Flutter PWA/Mobile (`M3`–`M4`) never block one another**.
3. **Atomic Conventional Commits Only:** Every sub-milestone (`Mx.y`) is delivered via small, self-contained atomic commits (`<type>(<scope>): <summary>`) validated by `.githooks/`.
4. **Controlled Mid-Plan Pivots:** Any change to an algorithm, schema, or screen follows the 6-Step Non-Blocking Protocol in [componentization-and-change-protocol.md](../contracts/componentization-and-change-protocol.md).
5. **Continuous Co-Authored Paper (Google Docs) & `drawio.svg` Synchronization:** Every milestone (`M0`–`M5`) updates [`docs/diagrams/*.drawio.svg`](../../docs/diagrams/01-componentized-architecture.drawio.svg) and synchronizes [`docs/article/la-passion-2-artigo.md`](../../docs/article/la-passion-2-artigo.md) with the shared [Google Doc (`13uSjBf5HrL5qaY6BzxeqGbD9JQCA3vQIQu3p654nM7M`)](https://docs.google.com/document/d/13uSjBf5HrL5qaY6BzxeqGbD9JQCA3vQIQu3p654nM7M/edit) per [living-docs-article-and-diagrams-contract.md](../contracts/living-docs-article-and-diagrams-contract.md).

---

## 2. Non-Blocking Milestone Dependency DAG (`M0` to `M5`)

Notice how **`M1`, `M2`, and `M3` branch directly off `M0`'s contracts**—meaning a schema tweak in `M1` or a clustering parameter pivot in `M2` never blocks `M3` (PWA UI), and vice versa:

```mermaid
flowchart LR
    Disc["Discovery (Done)<br/>v1.0 Audit, .kb,<br/>ADRs & Git Hooks"] --> M0["M0 (v0.0.1)<br/>Monorepo, Pure Ports,<br/>OpenAPI v1 & CI"]

    M0 --> M1["M1 (v0.1.0)<br/>Multi-Tenant PostGIS,<br/>Auth & Event Ingestion"]
    M0 --> M2["M2 (v0.2.0)<br/>Pure-Java Features, SMILE<br/>Clustering & Benchmark CLI"]
    M0 --> M3["M3 (v0.3.0)<br/>Flutter Wasm PWA,<br/>Mobility UX & Time-Travel Lab"]

    M1 --> M4["M4 (v0.4.0)<br/>Live API Integration, Closed-Loop<br/>Feedback & Native Mobile"]
    M2 --> M4
    M3 --> M4

    M4 --> M5["M5 (v1.0.0)<br/>Lean Prod Containers, E2E Load<br/>Gate & Extension Presentation Kit"]

    M5 --> M6["M6 (v1.1.0)<br/>v2 Contracts, Dynamic TenantConfig<br/>& Model Registry Ports"]
    M6 --> M7["M7 (v1.2.0)<br/>Python lp-ml-trainer, ONNX Engine<br/>& Online Per-User Learner"]
    M6 --> M8["M8 (v1.3.0)<br/>Multi-Tenant Control Plane API<br/>& Live Training Triggers"]
    M6 --> M9["M9 (v1.4.0)<br/>Flutter Multi-Tenant Studio,<br/>ONNX Inspector & Demo/Prod Mode"]
    M7 --> M10["M10 (v2.0.0)<br/>Google Cloud (Cloud Run + Jobs + SQL<br/>+ GCS), FinOps & v2.0.0 Release"]
    M8 --> M10
    M9 --> M10
```

---

## 3. End-to-End Phases & Milestones Summary

### Milestone `M0`: Monorepo Foundation, Pure Ports & Contract Firewall (`v0.0.1`) *(Completed — 2026-12-09)*
- **Spec:** [M0-monorepo-foundation-and-contracts.md](./milestones/M0-monorepo-foundation-and-contracts.md)
- **Goal:** Scaffold the VS Code monorepo, Maven multi-module backend (`./mvnw`), canonical `openapi-v1.yaml`, pure-Java `lp-domain` & `lp-engine-api`, Flutter client workspace (`apps/client`), Docker Compose (`PostgreSQL + PostGIS`), and decoupled GitHub Actions CI.
- **Isolation Output:** Produces the immutable ports (`ScoringEngine`, `RecommendationGateway`, `openapi-v1.yaml`) that unlock independent work across `M1`, `M2`, and `M3`.

### Milestone `M1`: Multi-Tenant Persistence, Auth & Event Ingestion (`v0.1.0`) *(Completed — 2026-12-09)*
- **Spec:** [M1-multitenant-core-and-ingestion.md](./milestones/M1-multitenant-core-and-ingestion.md)
- **Goal:** Deliver production-grade multi-tenant data isolation (`@TenantId`), hashed API keys, Flyway PostGIS migrations, paginated `/v1/users` & `/v1/items`, LGPD user erasure, and atomic/idempotent `/v1/events` (+ `/batch`) backed by `@QuarkusTest` Dev Services.
- **Isolation Guarantee:** Encapsulated inside `lp-persistence` and `lp-api`; already serves valid `/v1/recommendations/query` responses by delegating to `lp-engine-baseline` if `M2.3` is not yet wired.

### Milestone `M2`: Spatio-Temporal Clustering Engine & Benchmark Harness (`v0.2.0`) *(Completed — 2026-12-09)*
- **Spec:** [M2-clustering-engine-and-benchmark-harness.md](./milestones/M2-clustering-engine-and-benchmark-harness.md)
- **Goal:** Build the pure-Java intelligence core: cyclical time ($\sin/\cos$) & Haversine feature builder, **Tier 0** `lp-engine-baseline` (cold-start ladder), **Tier 1** `lp-engine-smile` (`DBSCAN`/`HDBSCAN` + temporal clustering), `/v1/users/{id}/clusters` explainability, and `lp-simulator` chronological evaluation (`HR@K`, `MRR`, `NDCG@K`, `p95 < 100 ms`).
- **Isolation Guarantee:** Zero DB/HTTP coupling; runs headless in seconds. Swapping or tuning clustering models inside `lp-engine-smile` has zero impact on `M1` schemas or `M3` Flutter code.

### Milestone `M3`: Unified Flutter Wasm PWA, Mobility Showcase & Time-Travel Lab (`v0.3.0`) *(Completed — 2026-12-09)*
- **Spec:** [M3-flutter-pwa-and-time-travel-demo.md](./milestones/M3-flutter-pwa-and-time-travel-demo.md)
- **Goal:** Build the modular Flutter application (`core_design`, `core_contracts`, `feature_mobility`, `feature_simulator`, `feature_verticals`) compiling to a fast **Web/Wasm PWA** (`flutter build web --wasm`), featuring an Uber-like destination recommender with OpenStreetMap preview, **Time-Travel Clock & Day-of-Week Simulator**, **Multi-Vertical Switcher** (Mobility, Delivery, Routine), and **Cluster Inspector**.
- **Isolation Guarantee:** Built against `RecommendationGateway` (`MockRecommendationGateway` + `HttpRecommendationGateway`), allowing 100% standalone UI iteration and offline demo fallback even without a running backend.

### Milestone `M4`: Native Mobile Targets, Live End-to-End Sync & Closed-Loop Feedback (`v0.4.0`) *(Completed — 2026-12-09)*
- **Spec:** [M4-native-mobile-and-closed-loop-feedback.md](./milestones/M4-native-mobile-and-closed-loop-feedback.md)
- **Goal:** Connect the live Quarkus + SMILE backend to the Flutter client end-to-end, add `POST /v1/feedback` online acceptance metrics & Caffeine profile caching, and activate native Android/iOS capabilities (device GPS via `geolocator`, offline event queue & background retry sync, mobile build artifacts).
- **Isolation Guarantee:** Native platform plugins (`geolocator`, local storage) sit behind capability adapters in `apps/client` so Web/Wasm PWA builds remain untouched and Wasm-clean.

### Milestone `M5`: Lean Production Containers, Load Verification & `v1.0.0` Extension Kit (`v1.0.0`) *(Completed — 2026-12-09)*
- **Spec:** [M5-deployment-docs-and-extension-release.md](./milestones/M5-deployment-docs-and-extension-release.md)
- **Goal:** Ship a 1-command production Docker Compose deployment (`PostgreSQL/PostGIS` + `Quarkus JVM` + `Nginx` serving the Wasm PWA with `COOP`/`COEP` headers + automated demo persona seeder), verify `< 350 MB` RAM & `< 100 ms` p95 SLA, freeze `/v1` contracts at `1.0.0`, and publish the **Extension Project Presentation & External Tenant Integration Kit**.

---

## 3B. Phase 2 Evolution (`M6` to `M10` $\to$ `v2.0.0`): Real ML Models, Configurable Multi-Tenancy & Google Cloud Production

Notice how **`M7` (ML Trainer & ONNX Engine), `M8` (Multi-Tenant Control Plane API), and `M9` (Flutter Multi-Tenant Studio & Dual Mode)** branch independently off **`M6`'s additive `v1.1.0` contracts**, keeping `v1.0.0` baseline/SMILE/Mock shims green throughout:

### Milestone `M6`: `v2.0` Contracts, Dynamic Tenant Configuration Schema & Model Registry Ports (`v1.1.0`) *(Planned)*
- **Spec:** [M6-v2-contracts-tenant-config-and-model-ports.md](./milestones/M6-v2-contracts-tenant-config-and-model-ports.md)
- **Goal:** Author OpenAPI `1.1.0` additive endpoints (`/v1/admin/tenants`, `/v1/tenant/config`, `/v1/tenant/models`, `/v1/tenant/models/train`, `/v1/demo/reset`), pure-Java `TenantConfig`, `LearnedUserProfile`, `ModelRegistryPort` & `TrainingTriggerPort`, and Flyway `V3__tenant_configs_and_ml_registry.sql`.
- **Isolation Output:** Unlocks `M7`, `M8`, and `M9` in parallel without breaking any `v1.0.0` tests or clients.

### Milestone `M7`: Real ML Training Pipeline (`lp-ml-trainer`), ONNX Runtime Engine (`lp-engine-onnx`) & Online Per-User Learner (`v1.2.0`) *(Planned)*
- **Spec:** [M7-ml-trainer-onnx-engine-and-online-learning.md](./milestones/M7-ml-trainer-onnx-engine-and-online-learning.md)
- **Goal:** Build containerized Python `ml/lp-ml-trainer` (LightGBM/GBDT contextual ranker -> Champion/Challenger holdout gate -> `.onnx` + `model_card.json` export to local disk or GCS), pure-Java `backend/lp-engine-onnx` (`onnxruntime` hot-reload Tier 2 `ScoringEngine`), and real-time per-user `OnlinePreferenceLearner` (`LinUCB`/SGD).
- **Isolation Guarantee:** Encapsulated behind `ScoringEngine`; falls back automatically via `ResilientScoringEngine` (`ONNX -> SMILE -> Baseline`) for cold-start tenants.

### Milestone `M8`: Multi-Tenant Control Plane API, Per-Tenant Engine Orchestration & Live Training Triggers (`v1.3.0`) *(Planned)*
- **Spec:** [M8-multitenant-control-plane-and-orchestration.md](./milestones/M8-multitenant-control-plane-and-orchestration.md)
- **Goal:** Deliver `X-Admin-Key` tenant provisioning & key rotation, per-tenant dynamic `TenantConfig` routing (`STRICT_GEODESIC`, `DELIVERY_ZONE`, `NON_SPATIAL`, custom weights, decay, exploration), local & GCP Cloud Run Job training triggers, and updated `make up-demo` seeding 3 differently configured tenants with trained `.onnx` models.
- **Isolation Guarantee:** Contained inside `lp-api`, `lp-persistence`, and `infra/seed/`; client UI can iterate independently via `MockRecommendationGateway`.

### Milestone `M9`: Flutter Multi-Tenant Configuration Studio, ONNX Model Inspector & Dual Demo/Production Mode (`v1.4.0`) *(Planned)*
- **Spec:** [M9-flutter-tenant-studio-and-dual-mode.md](./milestones/M9-flutter-tenant-studio-and-dual-mode.md)
- **Goal:** Replace single build-time API key binding with dynamic runtime tenant switching and explicit **Demo Sandbox Mode** vs. **Cloud Production Mode**, adding `feature_tenant_studio` to create/configure tenants, trigger live `.onnx` model training, and inspect model metrics & feature importances.
- **Isolation Guarantee:** Built against extended `RecommendationGateway` (`Http` + `Mock`), keeping Wasm PWA and native mobile builds decoupled from backend deployment state.

### Milestone `M10`: Google Cloud Infrastructure (Terraform + `gcloud`), FinOps Controls, Cloud E2E Gate & `v2.0.0` Release (`v2.0.0`) *(Planned)*
- **Spec:** [M10-google-cloud-deploy-finops-and-v2-release.md](./milestones/M10-google-cloud-deploy-finops-and-v2-release.md)
- **Goal:** Provision Google Cloud production (`infra/gcp/terraform/`: Cloud Run Services `lapassion-pwa` & `lapassion-api`, Cloud Run Job `lapassion-ml-trainer` + Cloud Scheduler, Cloud Storage Model Registry, Cloud SQL PostGIS with `academic-lean` `make gcp-pause`/`gcp-resume` FinOps guardrails, Secret Manager, Artifact Registry), execute live Cloud E2E verification, synchronize all 4 living surfaces (EN/`PT-BR` diagrams + Google Docs academic paper), and cut `v2.0.0`.

---

## 4. Technical Risk & Pivot Matrix

| Risk / Potential Mid-Plan Change | Protected Component | Non-Blocking Mitigation (Zero Downstream Delay) |
| :--- | :--- | :--- |
| **Flutter SDK not yet installed on a dev machine during `M0`–`M2`** | `apps/client`, CI | `Makefile` and GitHub Actions decouple `check-backend` and `check-client`; backend milestones run 100% independently via `./mvnw`. |
| **SMILE `HDBSCAN` needs parameter tuning or alternative distance kernel** | `lp-engine-smile` | `Class A` change isolated behind `ScoringEngine`; `lp-engine-baseline` keeps `/v1/recommendations/query` active continuously. |
| **Desire to test an external Python/ONNX model later in the extension project** | New `lp-engine-onnx` module | `Class B` additive module implementing `ScoringEngine`; toggled via `lapassion.engine.provider=onnx` with zero API or client edits. |
| **Adding a new showcase vertical (e.g., Campus Library / Healthcare)** | `CatalogItem.attributes` + `feature_verticals` | Generic schema already supports `vertical` + JSON `attributes`; adding a preset is a `Class B` data/UI plug-in. |
| **iOS Safari lacks WasmGC multithreading during live QR-code audience demo** | `apps/client` (`pwa`) | `flutter build web --wasm` automatically emits dual Wasm + JS fallback bundles; verified in `M3.4` & `M5.2`. |
