# La Passion 2.0

A context-aware, multi-vertical **Behavioral Recommendation Service (Recommendation-as-a-Service / RaaS)** and unified demonstration/mobile client ecosystem built as an extensible university extension project (*projeto de extensão*).

Engineered as a **Componentized Hexagonal Monorepo**:
- **Backend (`backend/`):** **Java 21/25 LTS + Quarkus 3.x LTS** (JVM Virtual Threads), **PostgreSQL + PostGIS + Flyway** (`@TenantId` multi-tenancy), and **SMILE** spatio-temporal clustering behind a pluggable pure-Java `ScoringEngine` SPI.
- **Unified Client (`apps/client/`):** **Flutter (Dart)** single codebase (100% zero-React, zero-JavaScript authoring, VS Code native workflow) compiling to both an **Interactive Web/Wasm Demonstration PWA** (with live Time-Travel Clock & Multi-Vertical Lab) and **Native Cross-Platform Mobile Apps (Android & iOS)**.

---

## Status

**Current Stage:** **Phase 1 Completed (`v1.0.0`, `M0`–`M5`) • Phase 2 Planned (`M6`–`M10` $\to$ `v2.0.0`: Two-Speed `.ONNX` ML, Configurable Multi-Tenancy & Google Cloud Production)** ([Roadmap](.kb/roadmap/development-plan.md))

- [x] **Discovery & Legacy v1.0 Audit:** Audited [`weblerson/lapassion-service`](https://github.com/weblerson/lapassion-service), [`weblerson/lapassion-app`](https://github.com/weblerson/lapassion-app), and [`docs/La Passion.docx`](docs/La%20Passion.docx) ([Audit Report](.kb/research/01-legacy-v1-audit.md))
- [x] **Architecture, Contracts & Git Hooks Locked:** Ratified [ADR-001](.kb/architecture/adr/ADR-001-kb-governance.md), [ADR-002 (Tech Stack)](.kb/architecture/adr/ADR-002-tech-stack.md), [ADR-003 (Componentization & Change Isolation)](.kb/architecture/adr/ADR-003-componentized-hexagonal-and-change-isolation.md), [Componentization & Pivot Protocol](.kb/contracts/componentization-and-change-protocol.md), and enforced `.githooks/` (`commit-msg`, `pre-commit`, `pre-push`)
- [x] **Living Academic Paper (Google Docs) & `drawio.svg` Diagrams Active:** Created standalone dual SVG+`<mxfile>` diagrams ([`01-componentized-architecture.drawio.svg`](docs/diagrams/01-componentized-architecture.drawio.svg), [`02-end-user-and-demo-flow.drawio.svg`](docs/diagrams/02-end-user-and-demo-flow.drawio.svg), [`03-backend-service-and-clustering-flow.drawio.svg`](docs/diagrams/03-backend-service-and-clustering-flow.drawio.svg)) and [`la-passion-2-artigo.md`](docs/article/la-passion-2-artigo.md) mirrored via 3-way sync to [Google Docs (`13uSjBf5HrL5qaY6BzxeqGbD9JQCA3vQIQu3p654nM7M`)](https://docs.google.com/document/d/13uSjBf5HrL5qaY6BzxeqGbD9JQCA3vQIQu3p654nM7M/edit) ([Living Docs Contract](.kb/contracts/living-docs-article-and-diagrams-contract.md))
- [x] **`M0` (`v0.0.1`) — Monorepo Foundation & Contracts:** Multi-module Maven backend (`./backend/mvnw`), pure-Java `lp-domain` & `lp-engine-api` + `lp-engine-baseline`, `openapi-v1.yaml`, Flutter client shell, Quarkus `/healthz` + `/readyz` probes, PostGIS Compose, VS Code configs & path-filtered CI ([M0 spec](.kb/roadmap/milestones/M0-monorepo-foundation-and-contracts.md) • [v0.0.1 notes](.kb/history/releases/v0.0.1.md))
- [x] **`M1` (`v0.1.0`) — Multi-Tenant PostGIS Core & Ingestion:** Flyway PostGIS `V1` schema, `@TenantId` UUID isolation, SHA-256 `X-API-Key`/`Bearer` auth filter, `X-Request-Id` & `ErrorEnvelope`, LGPD user erasure, paginated catalog & atomic/idempotent `/v1/events(/batch)` verified via `@QuarkusTest` ([M1 spec](.kb/roadmap/milestones/M1-multitenant-core-and-ingestion.md) • [v0.1.0 notes](.kb/history/releases/v0.1.0.md))
- [x] **`M2` (`v0.2.0`) — Spatio-Temporal Clustering & Benchmark Harness:** Pure-Java `SpatioTemporalFeatures`, upgraded `lp-engine-baseline`, SMILE DBSCAN (`lp-engine-smile`), `/v1/recommendations/query` + `/v1/users/{id}/clusters`, and chronological `lp-simulator` achieving `88.75% HR@1` & `1.024 ms` p95 ([M2 spec](.kb/roadmap/milestones/M2-clustering-engine-and-benchmark-harness.md) • [v0.2.0 notes](.kb/history/releases/v0.2.0.md) • [Benchmark](.kb/research/spikes/M2-benchmark-results.md))
- [x] **`M3` (`v0.3.0`) — Flutter Wasm PWA, Mobility Showcase & Time-Travel Lab:** Bilingual (`PT-BR`/`EN-US`) adaptive shell, `flutter_map` OpenStreetMap pins & cluster halos, `00:00–23:59` Time-Travel Clock, Multi-Vertical Switcher, Cluster Inspector, and `flutter build web --wasm` PWA bundle ([M3 spec](.kb/roadmap/milestones/M3-flutter-pwa-and-time-travel-demo.md) • [v0.3.0 notes](.kb/history/releases/v0.3.0.md))
- [x] **`M4` (`v0.4.0`) — Native Mobile & Closed-Loop Feedback:** `/v1/feedback` + `/v1/metrics/summary` + `/q/metrics`, Caffeine `< 25 ms` profile cache & `FeedbackAdjuster`, real device GPS (`LocationContextPort`) & offline idempotent outbox for Android/iOS + Wasm PWA ([M4 spec](.kb/roadmap/milestones/M4-native-mobile-and-closed-loop-feedback.md) • [v0.4.0 notes](.kb/history/releases/v0.4.0.md))
- [x] **`M5` (`v1.0.0`) — Lean Production Stack & Extension Presentation Kit:** One-command Docker/Podman Compose (`make up-demo`), E2E gate **`p95 = 6.12 ms` & `290.43 MiB` RAM** (`make verify-e2e`), `v1.0.0` contract freeze & 5-minute external tenant onboarding guide ([M5 spec](.kb/roadmap/milestones/M5-deployment-docs-and-extension-release.md) • [Onboarding Guide](.kb/architecture/01-extensibility-and-onboarding.md) • [v1.0.0 notes](.kb/history/releases/v1.0.0.md))
- [ ] **`M6` (`v1.1.0`) — `v2.0` Contracts, Dynamic `TenantConfig` & Model Registry Ports:** Additive OpenAPI `1.1.0` Control Plane (`/v1/admin/tenants`, `/v1/tenant/config`, `/v1/tenant/models`), pure-Java `TenantConfig` & `LearnedUserProfile` ports, and Flyway `V3` schema ([M6 spec](.kb/roadmap/milestones/M6-v2-contracts-tenant-config-and-model-ports.md) • [ADR-004](.kb/architecture/adr/ADR-004-two-speed-ml-and-onnx-model-registry.md) • [ADR-005](.kb/architecture/adr/ADR-005-google-cloud-serverless-and-dual-mode.md))
- [ ] **`M7` (`v1.2.0`) — Python `lp-ml-trainer`, `lp-engine-onnx` & Online Per-User Learning:** Supervised LightGBM/GBDT `.onnx` trainer with Champion/Challenger gate, Tier 2 ONNX Runtime JVM engine, and real-time per-user `OnlinePreferenceLearner` (`LinUCB`/SGD) ([M7 spec](.kb/roadmap/milestones/M7-ml-trainer-onnx-engine-and-online-learning.md))
- [ ] **`M8` (`v1.3.0`) — Multi-Tenant Control Plane API & Training Orchestration:** Dynamic tenant provisioning (`X-Admin-Key`), per-tenant spatial/decay/exploration routing (`STRICT_GEODESIC`, `DELIVERY_ZONE`, `NON_SPATIAL`), and local + Cloud Run Job training triggers ([M8 spec](.kb/roadmap/milestones/M8-multitenant-control-plane-and-orchestration.md))
- [ ] **`M9` (`v1.4.0`) — Flutter Multi-Tenant Studio, ONNX Inspector & Demo/Prod Modes:** Dynamic runtime tenant switching, interactive `TenantConfig` editor, `.onnx` metrics & feature-importance visualizer, and clean **Demo Sandbox** vs. **Cloud Production** mode toggle ([M9 spec](.kb/roadmap/milestones/M9-flutter-tenant-studio-and-dual-mode.md))
- [ ] **`M10` (`v2.0.0`) — Google Cloud Serverless Deploy, FinOps & `v2.0.0` Release:** Terraform & `gcloud` deployment (Cloud Run Services/Jobs, Cloud SQL PostGIS with `academic-lean` `make gcp-pause`/`gcp-resume` FinOps controls, Cloud Storage Model Registry, Secret Manager), Cloud E2E benchmark & `v2.0.0` academic paper sync ([M10 spec](.kb/roadmap/milestones/M10-google-cloud-deploy-finops-and-v2-release.md))

---

## Planned Componentized Architecture

Every component communicates strictly through versioned **Ports and Contracts** ([ADR-003](.kb/architecture/adr/ADR-003-componentized-hexagonal-and-change-isolation.md)) so mid-project modifications never block sibling or downstream milestones:

| Component | Layer / Tech | Responsibility & Isolation Boundary |
| :--- | :--- | :--- |
| `backend/lp-domain` | Pure Java 21+ | Canonical entities, WGS84 `GeoPoint`, local-timezone cyclical ($\sin/\cos$) & Haversine math (zero framework imports). |
| `backend/lp-engine-api` | Pure Java 21+ | Hexagonal SPI ports (`ScoringEngine`, `ClusteringProvider`, repository ports) & `ScoringEngineContractTest`. |
| `backend/lp-engine-baseline` | Pure Java 21+ | Permanent zero-dependency Tier 0 baseline & cold-start fallback engine. |
| `backend/lp-engine-smile` | Java + SMILE | Pluggable Tier 1 `DBSCAN`/temporal clustering adapter (`lapassion.engine.provider=smile`). |
| `backend/lp-engine-onnx` *(M7)* | Java + ONNX Runtime | Planned Tier 2 `.onnx` hot-reload inference engine fused with per-user `OnlinePreferenceLearner`. |
| `ml/lp-ml-trainer` *(M7)* | Python 3.12 + LightGBM | Ephemeral batch / Cloud Run Job trainer exporting validated `.onnx` + `model_card.json` artifacts. |
| `backend/lp-persistence` | Quarkus + PostGIS | Hibernate Panache `@TenantId`, Hibernate Spatial (JTS), and Flyway SQL migrations. |
| `backend/lp-api` | Quarkus 3.x LTS | `/v1` REST controllers, tenant control plane (`/v1/tenant/config`, `/v1/tenant/models`), Virtual Threads & telemetry. |
| `backend/lp-simulator` | Pure Java CLI | Deterministic synthetic persona generator & chronological `HR@K` / `MRR` / latency benchmark runner. |
| `contracts/openapi/` | OpenAPI 3.1 | Wire firewall (`openapi-v1.yaml`) decoupling backend internals from client platforms. |
| `apps/client` | Flutter (Dart) | Feature-modular client (`core_contracts`, `core_design`, `feature_mobility`, `feature_simulator`, `feature_verticals`, plus `feature_tenant_studio` in `M9`) targeting Web/Wasm PWA + Android/iOS in Demo & Cloud Production modes. |
| `infra/` | Compose + GCP Terraform | Local 1-command Demo Mode (`make up-demo`) + Google Cloud serverless production (`infra/gcp/`, `M10`). |

---

## Prerequisites

- **Git `2.40+`**, **GNU Make**, **Python `3.10+`** (used by `.githooks/` & `make check-kb`)
- **Docker** or **Podman** (for PostgreSQL + PostGIS and Quarkus Dev Services)
- **JDK `21+` LTS** (verified compatible with Java 21/25+; Maven Wrapper `./backend/mvnw` is committed in `M0.1` so global Maven is not required)
- **Flutter SDK `3.24+`** (with Dart Wasm web support for `apps/client` from `M0.3`/`M3` onward)
- **VS Code Reproducible Onboarding:**
  - Open the workspace and click **Install Recommended Extensions** (from [`.vscode/extensions.json`](.vscode/extensions.json)), or run `make setup-vscode`;
  - **Zero-Setup Dev Container:** Use **Dev Containers: Reopen in Container** ([`.devcontainer/devcontainer.json`](.devcontainer/devcontainer.json)) to automatically provision Java 21, Flutter SDK, Docker CLI, Git hooks, and all VS Code extensions (`redhat.vscode-quarkus`, `vscjava.vscode-java-pack`, `Dart-Code.flutter`, `hediet.vscode-drawio`, `42Crunch.vscode-openapi`, `ms-azuretools.vscode-docker`).

---

## Living Academic Paper & Visual Architecture Diagrams

Every project iteration automatically updates both visual diagrams and the co-authored academic paper ([Contract](.kb/contracts/living-docs-article-and-diagrams-contract.md)):

- **Online Collaborative Paper (Google Docs):** [La Passion 2.0 - Artigo (Projeto de Extensão)](https://docs.google.com/document/d/13uSjBf5HrL5qaY6BzxeqGbD9JQCA3vQIQu3p654nM7M/edit) (`13uSjBf5HrL5qaY6BzxeqGbD9JQCA3vQIQu3p654nM7M` — ABNT `3, 2, 3, 2` cm margins & `Times New Roman`)
- **Local Article Source (`PT-BR`):** [`docs/article/la-passion-2-artigo.md`](docs/article/la-passion-2-artigo.md) *(baseline archive: [`docs/La Passion.docx`](docs/La%20Passion.docx))*
- **`drawio.svg` Architecture, User & Service Flows (`docs/diagrams/*.drawio.svg`):**
  - [`01-componentized-architecture.drawio.svg`](docs/diagrams/01-componentized-architecture.drawio.svg)
  - [`02-end-user-and-demo-flow.drawio.svg`](docs/diagrams/02-end-user-and-demo-flow.drawio.svg)
  - [`03-backend-service-and-clustering-flow.drawio.svg`](docs/diagrams/03-backend-service-and-clustering-flow.drawio.svg)

---

## Running Each Service Locally

You can launch each component via **Make**, direct CLI commands, or VS Code **Run & Debug** / **Tasks** (`.vscode/launch.json` and `.vscode/tasks.json`).

### 1. Environment Variables (Optional `.env`)
```bash
cp .env.example .env
```

### 2. PostgreSQL + PostGIS (`infra/docker-compose.yml`)
```bash
# Start PostGIS on localhost:5432 (supports Docker or Podman)
make db-up

# Stop the container
make db-down
```
> Note: When running Quarkus in dev/test mode (`quarkus:dev` / `./mvnw test`), **Quarkus Dev Services** can also provision `postgis/postgis:16-3.4-alpine` automatically if Docker or rootless Podman (`systemctl --user start podman.socket`) is active.

### 3. Quarkus REST API (`backend/lp-api`, Port `8080`)
```bash
# Option A — Quarkus Dev Mode with live coding & automatic PostGIS Dev Services:
make run-api

# Option B — Connect Quarkus Dev Mode directly to the Compose DB (`make db-up` first):
cd backend
QUARKUS_DATASOURCE_JDBC_URL=jdbc:postgresql://localhost:5432/lapassion \
QUARKUS_DATASOURCE_USERNAME=lapassion \
QUARKUS_DATASOURCE_PASSWORD=lapassion_dev_password \
./mvnw -pl lp-api quarkus:dev -Dquarkus.datasource.devservices.enabled=false
```
Useful local URLs once running:
- **Liveness / Readiness:** `http://localhost:8080/healthz` and `http://localhost:8080/readyz`
- **Metrics (Prometheus):** `http://localhost:8080/q/metrics` (plus tenant-scoped `GET /v1/metrics/summary`)
- **Swagger UI:** `http://localhost:8080/q/swagger-ui`
- **OpenAPI 3.1 Schema:** `http://localhost:8080/q/openapi`
- **Quarkus Dev UI:** `http://localhost:8080/q/dev-ui`

*(All `/v1/*` routes require `X-API-Key: <raw_key>` or `Authorization: Bearer <raw_key>`, backed by SHA-256 hashes in `tenant_api_keys`.)*

### 4. Flutter Unified Client (`apps/client` — Web/Wasm PWA & Native Android/iOS)
Runs standalone against stateful `MockRecommendationGateway` by default, or binds live to `lp-api` via `--dart-define`:
```bash
# Run Web/Wasm PWA in Chrome:
make run-pwa

# Or directly from apps/client/:
cd apps/client
flutter run -d chrome --wasm   # WebAssembly PWA (standalone demo mode)
flutter run                    # Connected Android/iOS device or emulator

# Connect live to Quarkus API (with automatic offline outbox fallback):
flutter run -d chrome --wasm \
  --dart-define=LAPASSION_API_URL=http://localhost:8080 \
  --dart-define=LAPASSION_API_KEY=<your_tenant_api_key>
```

### 5. One-Command Production & Extension Demo Stack (`make up-demo`)
```bash
# Build & launch PostGIS + Quarkus API + Nginx Wasm PWA (< 350 MB RAM) and seed 3 demo tenants:
make up-demo

# Verify full HTTP E2E lifecycle, warm p95 < 100 ms latency, and < 350 MB RAM budget:
make verify-e2e

# Tear down demo containers:
make down-demo
```
- **Live Demo URL:** `http://localhost:8088/` (PWA + `/v1/*` proxy + `/q/swagger-ui` + `/q/metrics`)
- **Partner Integration & Adding Engines:** See [01-extensibility-and-onboarding.md](.kb/architecture/01-extensibility-and-onboarding.md).

---

## Development Commands

```bash
# Show all available workspace shortcuts
make help

# Activate repository-local Git hooks (Conventional Commits + atomicity + hexagonal/Wasm/drawio/article guards)
make setup-hooks

# Install all recommended VS Code extensions via CLI (when 'code' is in PATH)
make setup-vscode

# Validate knowledgebase links, draw.io XML graphs, and Google-Docs-safe article formatting
make check-kb
make check-diagrams
make check-article

# Run all decoupled quality gates
make check
```

---

## Knowledgebase & Project Governance

All architectural decisions, research reports, LLM/component contracts, and milestone specifications live in [`.kb/`](.kb/README.md):

- **Portal & Taxonomy:** [Knowledgebase Index](.kb/README.md) • [Taxonomy](.kb/TAXONOMY.md)
- **Domain:** [Product Vision & Domain](.kb/domain/01-product-vision-and-domain.md) • [Contextual Clustering & Theory](.kb/domain/02-contextual-clustering-and-rec-theory.md)
- **Research:** [Legacy v1.0 Audit](.kb/research/01-legacy-v1-audit.md) • [Decision Drivers](.kb/research/02-planning-decision-drivers.md) • [Backend Evaluation (Java/Quarkus)](.kb/research/03-backend-stack-evaluation-2026.md) • [Client Evaluation (Flutter vs. Compose in VS Code)](.kb/research/04-client-stack-flutter-vs-compose-vscode.md)
- **Architecture & ADRs:** [System Overview](.kb/architecture/00-system-overview.md) • [Extensibility & Onboarding (`v1.0.0`)](.kb/architecture/01-extensibility-and-onboarding.md) • [ADR-001 KB](.kb/architecture/adr/ADR-001-kb-governance.md) • [ADR-002 Tech Stack](.kb/architecture/adr/ADR-002-tech-stack.md) • [ADR-003 Componentization & Change Isolation](.kb/architecture/adr/ADR-003-componentized-hexagonal-and-change-isolation.md)
- **Contracts:** [Contracts Index](.kb/contracts/README.md) • [Coding & Atomic Commit Standards](.kb/contracts/coding-standards.md) • [Componentization & Non-Blocking Change Protocol](.kb/contracts/componentization-and-change-protocol.md) • [Living Paper (Google Docs) & `draw.io` Contract](.kb/contracts/living-docs-article-and-diagrams-contract.md) • [Scoring Engine SPI](.kb/contracts/scoring-engine-port-contract.md) • [Domain & Event Contract](.kb/contracts/domain-and-event-contract-draft.md) • [Recommendation API Contract](.kb/contracts/recommendation-api-contract-draft.md)
- **Roadmap & History:** [End-to-End Development Plan](.kb/roadmap/development-plan.md) (`M0`–`M5`) • [Changelog](.kb/history/CHANGELOG.md)
- **LLM & Contributor Guardrails:** [AGENTS.md](AGENTS.md)

---

## Branching & Contribution Rules

- Primary branch: **`master`** (never `main`)
- Commits: **Mandatory Atomic Conventional Commits** (`<type>(<scope>): <imperative lowercase summary in English>`, enforced by `.githooks/`)
- Plan changes: Must follow the **6-Step Non-Blocking Protocol** in [componentization-and-change-protocol.md](.kb/contracts/componentization-and-change-protocol.md)
- Code, comments, commits, and documentation: **English only**
- Root `README.md` and `.kb/history/CHANGELOG.md` must stay synchronized with every modification.
