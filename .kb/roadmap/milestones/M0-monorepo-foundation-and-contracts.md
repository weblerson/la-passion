# Milestone M0: Monorepo Foundation, Pure Ports & Contract Firewall

**Status:** Completed (`v0.0.1` — 2026-12-09)  
**Target Version:** `v0.0.1`  
**Parent Plan:** [development-plan.md](../development-plan.md)  
**Governing ADRs & Contracts:** [ADR-002](../../architecture/adr/ADR-002-tech-stack.md), [ADR-003](../../architecture/adr/ADR-003-componentized-hexagonal-and-change-isolation.md), [coding-standards.md](../../contracts/coding-standards.md), [componentization-and-change-protocol.md](../../contracts/componentization-and-change-protocol.md)

---

## 1. Milestone Objective

Establish the reproducible VS Code monorepo, decoupled multi-module build skeletons, canonical OpenAPI `/v1` contract firewall, pure-Java domain/engine ports, and path-filtered CI—unlocking independent, non-blocking execution across `M1`, `M2`, and `M3`.

---

## 2. Atomic Sub-Milestones & Delivered Commits

```mermaid
flowchart LR
    M01["M0.1: Backend Multi-Module<br/>Maven Wrapper & Infra Compose"] --> M02["M0.2: Pure-Java lp-domain,<br/>lp-engine-api & OpenAPI v1"]
    M02 --> M03["M0.3: Flutter Client Shell<br/>& VS Code Workspace Config"]
    M03 --> M04["M0.4: Decoupled GitHub Actions<br/>CI & Health Probe Smoke Test"]
```

### M0.1 — Multi-Module Backend Skeleton (`./mvnw`) & Local PostGIS Compose *(Completed)*
- [x] Created `backend/pom.xml` (Java 21 bytecode target, Quarkus `3.40.2` LTS BOM, SMILE `7.4.0`, JUnit 5, AssertJ `3.27.7`, strict `-Xlint:all,-serial` compiler flags) and committed Apache Maven Wrapper (`backend/mvnw`, `mvnw.cmd`, `.mvn/wrapper/`).
- [x] Scaffolded the 7 isolated Maven modules enforcing the one-way dependency DAG in [00-system-overview.md](../../architecture/00-system-overview.md): `lp-domain`, `lp-engine-api`, `lp-engine-baseline`, `lp-engine-smile`, `lp-persistence`, `lp-api`, `lp-simulator`.
- [x] Added `infra/docker-compose.yml` (`postgis/postgis:16-3.4-alpine` with healthcheck and named volume) + `.env.example`.

### M0.2 — Pure-Java Domain, `ScoringEngine` SPI & Canonical OpenAPI `/v1` *(Completed)*
- [x] Implemented immutable Java `record`s and validation invariants in `lp-domain` (`GeoPoint` WGS84 bounds + Haversine geodesic distance, `Tenant`, `EndUser`, `CatalogItem`, `RequestContext` local timezone resolution, `BehavioralEvent`, `FeedbackEvent`, `ScoredRecommendation`, `RecommendationResult`, `UserClusterSummary`) with unit tests (`GeoPointTest`, `DomainValidationTest`).
- [x] Defined pure-Java hexagonal ports in `lp-engine-api` (`ScoringEngine`, `ClusteringProvider`, repository ports), shared `ScoringEngineContractTest` (`test-jar`), and deterministic `BaselineScoringEngine` in `lp-engine-baseline` passing all contract invariants.
- [x] Authored canonical `contracts/openapi/openapi-v1.yaml` (OpenAPI 3.1.0) matching [recommendation-api-contract-draft.md](../../contracts/recommendation-api-contract-draft.md) (`v0.2.0`).

### M0.3 — Unified Flutter Workspace (`apps/client`) & VS Code Integration *(Completed)*
- [x] Scaffolded `apps/client` (sound null-safe Dart, Wasm-clean `analysis_options.yaml` banning `dart:html`/`dart:js`, PWA `web/manifest.json` + `web/index.html`) with modular `lib/{core_contracts,core_design,feature_mobility,feature_simulator,feature_verticals}`, `RecommendationGateway` port (`MockRecommendationGateway` + `HttpRecommendationGateway`), and `test/gateway_contract_test.dart`.
- [x] Added `.vscode/extensions.json` (`redhat.vscode-quarkus`, `vscjava.vscode-java-pack`, `Dart-Code.flutter`, `hediet.vscode-drawio`, `42Crunch.vscode-openapi`) and `.vscode/settings.json` / `launch.json`.

### M0.4 — Quarkus Liveness Shell & Path-Filtered GitHub Actions CI *(Completed)*
- [x] Exposed `/healthz` and `/readyz` on Virtual Threads (`@RunOnVirtualThread`) plus `/q/health/live` and `/q/openapi` in `lp-api`, verified via `@QuarkusTest` (`HealthResourceTest`).
- [x] Created `.github/workflows/ci.yml` targeting `master` with **independent path-filtered jobs** (`verify-kb`, `verify-backend`, `verify-client`).

---

## 3. Definition of Done & Change-Isolation Verification
1. `./backend/mvnw test` passed cleanly across all 8 Maven reactor modules (10 tests: 4 `lp-domain`, 4 `lp-engine-baseline` contract tests, 2 `lp-api` `@QuarkusTest`) with zero Quarkus/JPA imports inside `lp-domain` and `lp-engine-api`.
2. `contracts/openapi/openapi-v1.yaml` locks the wire contract for `M1` and `M3`.
3. **Living `draw.io` & Google Docs Sync:** Updated Diagram 1 (`Componentized Architecture`, now [`01-componentized-architecture.drawio.svg`](../../../docs/diagrams/01-componentized-architecture.drawio.svg)), updated [`la-passion-2-artigo.md`](../../../docs/article/la-passion-2-artigo.md), and ran `gdocs` 3-way sync + ABNT `3, 2, 3, 2` / `Times New Roman` verification.
4. `make check` passed and `README.md`, `CHANGELOG.md`, and [v0.0.1.md](../../history/releases/v0.0.1.md) reflect `v0.0.1`.
