# Knowledgebase & Governance — La Passion 2.0 (`.kb`)

Welcome to the central knowledgebase (`.kb`) of **La Passion 2.0**. This directory is the **Single Source of Truth** for domain research, legacy v1.0 audits, technology evaluations, architectural decision records (ADRs), LLM & component contracts, and the project's end-to-end roadmap and version history.

---

## Quick Navigation Map

### 1. Governance, Living Paper (Google Docs) & Visual Diagrams
- [TAXONOMY.md](./TAXONOMY.md) — Structural plan for `.kb`, naming conventions, document lifecycle, and maintenance protocols.
- **Online Co-Authored Academic Paper (Google Docs):** [La Passion 2.0 - Artigo (Projeto de Extensão)](https://docs.google.com/document/d/13uSjBf5HrL5qaY6BzxeqGbD9JQCA3vQIQu3p654nM7M/edit) (`DOC_ID: 13uSjBf5HrL5qaY6BzxeqGbD9JQCA3vQIQu3p654nM7M`) $\leftrightarrow$ Local 3-way mirror [`docs/article/la-passion-2-artigo.md`](../docs/article/la-passion-2-artigo.md) (baseline: [`docs/La Passion.docx`](../docs/La%20Passion.docx)).
- **Living `drawio.svg` Architecture & Flow Diagrams:** Standalone dual SVG + embedded `<mxfile>` diagrams ([`01-componentized-architecture.drawio.svg`](../docs/diagrams/01-componentized-architecture.drawio.svg), [`02-end-user-and-demo-flow.drawio.svg`](../docs/diagrams/02-end-user-and-demo-flow.drawio.svg), and [`03-backend-service-and-clustering-flow.drawio.svg`](../docs/diagrams/03-backend-service-and-clustering-flow.drawio.svg)).

### 2. Domain Knowledge (`domain/`)
- [01-product-vision-and-domain.md](./domain/01-product-vision-and-domain.md) — Product vision, Recommendation-as-a-Service (RaaS) value proposition, core ubiquitous language, target verticals, and v1.0 $\to$ v2.0 evolution.
- [02-contextual-clustering-and-rec-theory.md](./domain/02-contextual-clustering-and-rec-theory.md) — Temporal & spatial behavioral clustering fundamentals, cold-start handling, evaluation metrics (`HR@K`, `MRR`, `NDCG@K`), privacy-by-design, and recommendation UX agency.

### 3. Engineering Research & Audits (`research/`)
- [01-legacy-v1-audit.md](./research/01-legacy-v1-audit.md) — Complete technical audit of legacy v1.0 (`lapassion-service`, `lapassion-app`, and `docs/La Passion.docx`), gap inventory, defects, and lessons learned.
- [02-planning-decision-drivers.md](./research/02-planning-decision-drivers.md) — Stakeholder alignment record across all 5 foundational axes (ratified in `ADR-002` & `ADR-003`).
- [03-backend-stack-evaluation-2026.md](./research/03-backend-stack-evaluation-2026.md) — Comparative evaluation of **Java 21/25 + Quarkus 3.x LTS** (+ PostgreSQL/PostGIS + SMILE/Tribuo) vs. Python/FastAPI, Kotlin, and Go/Rust.
- [04-client-stack-flutter-vs-compose-vscode.md](./research/04-client-stack-flutter-vs-compose-vscode.md) — Comparative evaluation of **Flutter (Dart)** vs. **Kotlin Compose Multiplatform** for VS Code DX, native cross-platform mobile (no React/JS), and single-codebase Web/Wasm PWA delivery.

### 4. Architecture & Decisions (`architecture/`)
- [00-system-overview.md](./architecture/00-system-overview.md) — *(Accepted)* Componentized Hexagonal Monorepo Architecture, target directory layout, and one-way dependency matrix.
- [ADR-000-template.md](./architecture/adr/ADR-000-template.md) — Standard template for Architecture Decision Records.
- [ADR-001-kb-governance.md](./architecture/adr/ADR-001-kb-governance.md) — *(Accepted)* Adoption of `.kb` for continuous governance, contracts, and version history.
- [ADR-002-tech-stack.md](./architecture/adr/ADR-002-tech-stack.md) — *(Accepted)* Monorepo stack: Java 21/25 + Quarkus 3.x LTS + PostgreSQL/PostGIS + SMILE + Unified Flutter (Web/Wasm PWA + Native Mobile).
- [ADR-003-componentized-hexagonal-and-change-isolation.md](./architecture/adr/ADR-003-componentized-hexagonal-and-change-isolation.md) — *(Accepted)* Componentized Hexagonal ports/adapters, OpenAPI firewall, and non-blocking mid-plan change isolation.
- [ADR-004-two-speed-ml-and-onnx-model-registry.md](./architecture/adr/ADR-004-two-speed-ml-and-onnx-model-registry.md) — *(Accepted)* Two-Speed ML architecture: real-time per-user `OnlinePreferenceLearner` + Python `lp-ml-trainer` exporting `.onnx` models served via `lp-engine-onnx`.
- [ADR-005-google-cloud-serverless-and-dual-mode.md](./architecture/adr/ADR-005-google-cloud-serverless-and-dual-mode.md) — *(Accepted)* Google Cloud scale-to-zero topology (Cloud Run Services/Jobs, Cloud SQL PostGIS with `academic-lean` FinOps pause/resume, GCS Model Registry) coexisting with Demo Mode.
- [01-extensibility-and-onboarding.md](./architecture/01-extensibility-and-onboarding.md) — *(Active v1.0.0)* 5-minute external tenant onboarding guide, `ScoringEngine` plugin recipe, and v1.0 vs. v2.0 evolution report.

### 5. Development & LLM Contracts (`contracts/`)
- [contracts/README.md](./contracts/README.md) — *(Active v1.1.0)* Contract governance, protected boundaries, and compatibility rules.
- [coding-standards.md](./contracts/coding-standards.md) — *(Active v1.1.0)* Engineering quality, testing pyramid, **Atomic Conventional Commits** (including `ml` scope), stack lints, and CI gates.
- [componentization-and-change-protocol.md](./contracts/componentization-and-change-protocol.md) — *(Active v1.0.0)* Component isolation invariants, fallback shims (`lp-engine-baseline`, `MockRecommendationGateway`), Blast-Radius Classification (`Class A/B/C`), and the **6-Step Non-Blocking Plan Modification Protocol**.
- [living-docs-article-and-diagrams-contract.md](./contracts/living-docs-article-and-diagrams-contract.md) — *(Active v1.0.0)* Mandatory per-iteration synchronization rules for the `PT-BR` academic paper, non-destructive 3-way **Google Docs** sync (`13uSjBf5HrL5qaY6BzxeqGbD9JQCA3vQIQu3p654nM7M`), and bilingual (`EN` + `PT-BR`) **`drawio.svg`** diagrams.
- [scoring-engine-port-contract.md](./contracts/scoring-engine-port-contract.md) — *(Active v1.1.0)* Pure-Java `ScoringEngine`, `OnlinePreferenceLearner`, `ModelRegistryPort` & `TrainingTriggerPort` SPI.
- [domain-and-event-contract-draft.md](./contracts/domain-and-event-contract-draft.md) — *(Active v1.1.0)* Canonical multi-tenant entities (`Tenant`, `TenantConfig`, `TenantModelRecord`, `LearnedUserProfile`, `EndUser`, `CatalogItem`, `BehavioralEvent`, `FeedbackEvent`).
- [recommendation-api-contract-draft.md](./contracts/recommendation-api-contract-draft.md) — *(Active v1.1.0)* Canonical `/v1` REST/JSON OpenAPI firewall contract including Multi-Tenant Control Plane (`/v1/admin/tenants`, `/v1/tenant/config`, `/v1/tenant/models`).

### 6. End-to-End Planning & History (`roadmap/` & `history/`)
- [development-plan.md](./roadmap/development-plan.md) — *(Active v2.0 Roadmap)* End-to-end componentized roadmap (`M0`–`M5` completed at `v1.0.0`; `M6`–`M10` planned for `v2.0.0`) & non-blocking dependency DAG.
- [M0-monorepo-foundation-and-contracts.md](./roadmap/milestones/M0-monorepo-foundation-and-contracts.md) — *(Completed — `v0.0.1`)* Monorepo skeleton, Maven Wrapper (`./mvnw`), pure-Java ports, OpenAPI `/v1`, Flutter shell & path-filtered CI.
- [M1-multitenant-core-and-ingestion.md](./roadmap/milestones/M1-multitenant-core-and-ingestion.md) — *(Completed — `v0.1.0`)* Multi-tenant PostGIS Flyway schema, `@TenantId` API key auth, LGPD user erasure & idempotent event ingestion.
- [M2-clustering-engine-and-benchmark-harness.md](./roadmap/milestones/M2-clustering-engine-and-benchmark-harness.md) — *(Completed — `v0.2.0`)* Cyclical/geodesic features, `lp-engine-baseline`, `lp-engine-smile` (`DBSCAN`), and `lp-simulator` chronological `HR@K`/`MRR` benchmarks.
- [M3-flutter-pwa-and-time-travel-demo.md](./roadmap/milestones/M3-flutter-pwa-and-time-travel-demo.md) — *(Completed — `v0.3.0`)* Unified Flutter Web/Wasm PWA, Uber-like Mobility showcase, Time-Travel Clock simulator, Multi-Vertical switcher & Cluster Inspector.
- [M4-native-mobile-and-closed-loop-feedback.md](./roadmap/milestones/M4-native-mobile-and-closed-loop-feedback.md) — *(Completed — `v0.4.0`)* Closed-loop `/v1/feedback` metrics, Caffeine profile cache, real mobile GPS & offline outbox sync for Android/iOS.
- [M5-deployment-docs-and-extension-release.md](./roadmap/milestones/M5-deployment-docs-and-extension-release.md) — *(Completed — `v1.0.0`)* Lean `< 350 MB` production containers, E2E `< 100 ms` p95 gate, `v1.0.0` contract freeze & Extension Project Presentation Kit.
- [M6-v2-contracts-tenant-config-and-model-ports.md](./roadmap/milestones/M6-v2-contracts-tenant-config-and-model-ports.md) — *(Planned — `v1.1.0`)* OpenAPI `1.1.0`, `TenantConfig` & `LearnedUserProfile` domain/SPI ports, and Flyway `V3` schema.
- [M7-ml-trainer-onnx-engine-and-online-learning.md](./roadmap/milestones/M7-ml-trainer-onnx-engine-and-online-learning.md) — *(Planned — `v1.2.0`)* Python `ml/lp-ml-trainer` (`.onnx` LightGBM ranker + Champion/Challenger gate), `lp-engine-onnx`, and real-time `OnlinePreferenceLearner`.
- [M8-multitenant-control-plane-and-orchestration.md](./roadmap/milestones/M8-multitenant-control-plane-and-orchestration.md) — *(Planned — `v1.3.0`)* Tenant provisioning (`X-Admin-Key`), per-tenant dynamic config routing, and local/Cloud Run Job training triggers.
- [M9-flutter-tenant-studio-and-dual-mode.md](./roadmap/milestones/M9-flutter-tenant-studio-and-dual-mode.md) — *(Planned — `v1.4.0`)* Flutter `feature_tenant_studio`, ONNX feature-importance inspector, and dynamic Demo Sandbox vs. Cloud Production switcher.
- [M10-google-cloud-deploy-finops-and-v2-release.md](./roadmap/milestones/M10-google-cloud-deploy-finops-and-v2-release.md) — *(Planned — `v2.0.0`)* Google Cloud Terraform & `gcloud` deployment (Cloud Run Services/Jobs, Cloud SQL PostGIS + `gcp-pause`/`gcp-resume` FinOps, GCS Model Registry), Cloud E2E gate & `v2.0.0` release.
- [CHANGELOG.md](./history/CHANGELOG.md) — Chronological semantic changelog for the software and its specifications.

---

## Golden Rules of `.kb`

1. **Researched Means Documented:** Every relevant finding on clustering algorithms, recommendation metrics, privacy rules, cloud costs, or framework trade-offs must be synthesized in `domain/` or `research/` with dates and sources.
2. **Contract Before Code:** No core subsystem (API endpoints, domain schemas, `ScoringEngine` SPI, persistence models, or client `RecommendationGateway`) may alter public interfaces without updating its contract in `contracts/` first.
3. **Non-Blocking Pivots via Componentization:** Mid-plan modifications must follow [componentization-and-change-protocol.md](./contracts/componentization-and-change-protocol.md) and record `ADR-NNN` entries so sibling/subsequent milestones never stall.
4. **Atomic Commits & 4-Surface Living Sync:** Every milestone slice or structural change is committed atomically (enforced by `.githooks/`) and synchronizes `history/CHANGELOG.md`, root [README.md](../README.md), [`docs/diagrams/*.drawio.svg`](../docs/diagrams/01-componentized-architecture.drawio.svg), and [`la-passion-2-artigo.md`](../docs/article/la-passion-2-artigo.md) $\leftrightarrow$ [Google Docs](https://docs.google.com/document/d/13uSjBf5HrL5qaY6BzxeqGbD9JQCA3vQIQu3p654nM7M/edit).
