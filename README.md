# La Passion 2.0

A context-aware, multi-vertical **Behavioral Recommendation Service (Recommendation-as-a-Service / RaaS)** and unified demonstration/mobile client ecosystem built as an extensible university extension project (*projeto de extensão*).

Engineered as a **Componentized Hexagonal Monorepo**:
- **Backend (`backend/`):** **Java 21/25 LTS + Quarkus 3.x LTS** (JVM Virtual Threads), **PostgreSQL + PostGIS + Flyway** (`@TenantId` multi-tenancy), and **SMILE** spatio-temporal clustering behind a pluggable pure-Java `ScoringEngine` SPI.
- **Unified Client (`apps/client/`):** **Flutter (Dart)** single codebase (100% zero-React, zero-JavaScript authoring, VS Code native workflow) compiling to both an **Interactive Web/Wasm Demonstration PWA** (with live Time-Travel Clock & Multi-Vertical Lab) and **Native Cross-Platform Mobile Apps (Android & iOS)**.

---

## Status

**Current Stage:** **End-to-End Architecture, Contracts & Roadmap Ratified** • Next: **Milestone `M0` — Monorepo Foundation, Pure Ports & OpenAPI `/v1` Firewall (`v0.0.1`)**

- [x] **Discovery & Legacy v1.0 Audit:** Audited [`weblerson/lapassion-service`](https://github.com/weblerson/lapassion-service), [`weblerson/lapassion-app`](https://github.com/weblerson/lapassion-app), and [`docs/La Passion.docx`](docs/La%20Passion.docx) ([Audit Report](.kb/research/01-legacy-v1-audit.md))
- [x] **Architecture, Contracts & Git Hooks Locked:** Ratified [ADR-001](.kb/architecture/adr/ADR-001-kb-governance.md), [ADR-002 (Tech Stack)](.kb/architecture/adr/ADR-002-tech-stack.md), [ADR-003 (Componentization & Change Isolation)](.kb/architecture/adr/ADR-003-componentized-hexagonal-and-change-isolation.md), [Componentization & Pivot Protocol](.kb/contracts/componentization-and-change-protocol.md), and enforced `.githooks/` (`commit-msg`, `pre-commit`, `pre-push`)
- [ ] **`M0` (`v0.0.1`) — Monorepo Foundation & Contracts:** Multi-module Maven backend (`./mvnw`), pure-Java `lp-domain` & `lp-engine-api`, `openapi-v1.yaml`, Flutter client shell, PostGIS Compose & path-filtered CI ([M0 spec](.kb/roadmap/milestones/M0-monorepo-foundation-and-contracts.md))
- [ ] **`M1` (`v0.1.0`) — Multi-Tenant PostGIS Core & Ingestion:** Flyway migrations, `@TenantId` API key auth, LGPD user erasure, paginated catalog & atomic/idempotent `/v1/events` ([M1 spec](.kb/roadmap/milestones/M1-multitenant-core-and-ingestion.md))
- [ ] **`M2` (`v0.2.0`) — Spatio-Temporal Clustering & Benchmark Harness:** Cyclical/geodesic features, `lp-engine-baseline`, `lp-engine-smile` (`DBSCAN`/`HDBSCAN`), `/v1/recommendations/query` & `lp-simulator` `HR@K`/`MRR` CLI ([M2 spec](.kb/roadmap/milestones/M2-clustering-engine-and-benchmark-harness.md))
- [ ] **`M3` (`v0.3.0`) — Flutter Wasm PWA, Mobility Showcase & Time-Travel Lab:** `RecommendationGateway` (`Http` + `Mock`), Uber-like destination UX + OpenStreetMap, Time-Travel Clock, Multi-Vertical switcher & Cluster Inspector ([M3 spec](.kb/roadmap/milestones/M3-flutter-pwa-and-time-travel-demo.md))
- [ ] **`M4` (`v0.4.0`) — Native Mobile & Closed-Loop Feedback:** `/v1/feedback` acceptance metrics, Caffeine profile cache, real device GPS & offline event outbox for Android/iOS ([M4 spec](.kb/roadmap/milestones/M4-native-mobile-and-closed-loop-feedback.md))
- [ ] **`M5` (`v1.0.0`) — Lean Production Stack & Extension Presentation Kit:** `< 350 MB` production Compose stack (`Quarkus` + `PostGIS` + `Nginx` Wasm PWA), `< 100 ms` p95 E2E gate, `v1.0.0` contract freeze & 5-minute external tenant onboarding guide ([M5 spec](.kb/roadmap/milestones/M5-deployment-docs-and-extension-release.md))

---

## Planned Componentized Architecture

Every component communicates strictly through versioned **Ports and Contracts** ([ADR-003](.kb/architecture/adr/ADR-003-componentized-hexagonal-and-change-isolation.md)) so mid-project modifications never block sibling or downstream milestones:

| Component | Layer / Tech | Responsibility & Isolation Boundary |
| :--- | :--- | :--- |
| `backend/lp-domain` | Pure Java 21+ | Canonical entities, WGS84 `GeoPoint`, local-timezone cyclical ($\sin/\cos$) & Haversine math (zero framework imports). |
| `backend/lp-engine-api` | Pure Java 21+ | Hexagonal SPI ports (`ScoringEngine`, `ClusteringProvider`, repository ports) & `ScoringEngineContractTest`. |
| `backend/lp-engine-baseline` | Pure Java 21+ | Permanent zero-dependency Tier 0 baseline & cold-start fallback engine. |
| `backend/lp-engine-smile` | Java + SMILE | Pluggable Tier 1 `DBSCAN`/`HDBSCAN`/temporal clustering adapter (`lapassion.engine.provider=smile`). |
| `backend/lp-persistence` | Quarkus + PostGIS | Hibernate Panache `@TenantId`, Hibernate Spatial (JTS), and Flyway SQL migrations. |
| `backend/lp-api` | Quarkus 3.x LTS | `/v1` REST controllers, hashed API key filter, SmallRye OpenAPI, Virtual Threads & health/metrics probes. |
| `backend/lp-simulator` | Pure Java CLI | Deterministic synthetic persona generator & chronological `HR@K` / `MRR` / latency benchmark runner. |
| `contracts/openapi/` | OpenAPI 3.1 | Wire firewall (`openapi-v1.yaml`) decoupling backend internals from client platforms. |
| `apps/client` | Flutter (Dart) | Feature-modular client (`core_contracts` with `Http` + `Mock` gateways, `core_design`, `feature_mobility`, `feature_simulator`, `feature_verticals`) targeting Web/Wasm PWA + Android/iOS. |

---

## Prerequisites

- **Git `2.40+`**, **GNU Make**, **Python `3.10+`** (used by `.githooks/` & `make check-kb`)
- **Docker** or **Podman** (for PostgreSQL + PostGIS and Quarkus Dev Services)
- **JDK `21+` LTS** (verified compatible with Java 21/25+; Maven Wrapper `./backend/mvnw` is committed in `M0.1` so global Maven is not required)
- **Flutter SDK `3.24+`** (with Dart Wasm web support for `apps/client` from `M0.3`/`M3` onward)
- **VS Code Recommended Extensions:** `redhat.vscode-quarkus`, `vscjava.vscode-java-pack`, `Dart-Code.flutter`

---

## Development Commands

```bash
# Show all available workspace shortcuts
make help

# Activate repository-local Git hooks (Conventional Commits + atomicity + hexagonal/Wasm guards)
make setup-hooks

# Validate knowledgebase & relative markdown links
make check-kb

# Run decoupled quality gates (automatically activates backend/client checks as M0 scaffolds land)
make check
```

---

## Knowledgebase & Project Governance

All architectural decisions, research reports, LLM/component contracts, and milestone specifications live in [`.kb/`](.kb/README.md):

- **Portal & Taxonomy:** [Knowledgebase Index](.kb/README.md) • [Taxonomy](.kb/TAXONOMY.md)
- **Domain:** [Product Vision & Domain](.kb/domain/01-product-vision-and-domain.md) • [Contextual Clustering & Theory](.kb/domain/02-contextual-clustering-and-rec-theory.md)
- **Research:** [Legacy v1.0 Audit](.kb/research/01-legacy-v1-audit.md) • [Decision Drivers](.kb/research/02-planning-decision-drivers.md) • [Backend Evaluation (Java/Quarkus)](.kb/research/03-backend-stack-evaluation-2026.md) • [Client Evaluation (Flutter vs. Compose in VS Code)](.kb/research/04-client-stack-flutter-vs-compose-vscode.md)
- **Architecture & ADRs:** [System Overview](.kb/architecture/00-system-overview.md) • [ADR-001 KB](.kb/architecture/adr/ADR-001-kb-governance.md) • [ADR-002 Tech Stack](.kb/architecture/adr/ADR-002-tech-stack.md) • [ADR-003 Componentization & Change Isolation](.kb/architecture/adr/ADR-003-componentized-hexagonal-and-change-isolation.md)
- **Contracts:** [Contracts Index](.kb/contracts/README.md) • [Coding & Atomic Commit Standards](.kb/contracts/coding-standards.md) • [Componentization & Non-Blocking Change Protocol](.kb/contracts/componentization-and-change-protocol.md) • [Scoring Engine SPI](.kb/contracts/scoring-engine-port-contract.md) • [Domain & Event Contract](.kb/contracts/domain-and-event-contract-draft.md) • [Recommendation API Contract](.kb/contracts/recommendation-api-contract-draft.md)
- **Roadmap & History:** [End-to-End Development Plan](.kb/roadmap/development-plan.md) (`M0`–`M5`) • [Changelog](.kb/history/CHANGELOG.md)
- **LLM & Contributor Guardrails:** [AGENTS.md](AGENTS.md)

---

## Branching & Contribution Rules

- Primary branch: **`master`** (never `main`)
- Commits: **Mandatory Atomic Conventional Commits** (`<type>(<scope>): <imperative lowercase summary in English>`, enforced by `.githooks/`)
- Plan changes: Must follow the **6-Step Non-Blocking Protocol** in [componentization-and-change-protocol.md](.kb/contracts/componentization-and-change-protocol.md)
- Code, comments, commits, and documentation: **English only**
- Root `README.md` and `.kb/history/CHANGELOG.md` must stay synchronized with every modification.
