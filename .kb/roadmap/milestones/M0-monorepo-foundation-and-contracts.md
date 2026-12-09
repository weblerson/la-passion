# Milestone M0: Monorepo Foundation, Pure Ports & Contract Firewall

**Status:** Planned (Next Up)  
**Target Version:** `v0.0.1`  
**Parent Plan:** [development-plan.md](../development-plan.md)  
**Governing ADRs & Contracts:** [ADR-002](../../architecture/adr/ADR-002-tech-stack.md), [ADR-003](../../architecture/adr/ADR-003-componentized-hexagonal-and-change-isolation.md), [coding-standards.md](../../contracts/coding-standards.md), [componentization-and-change-protocol.md](../../contracts/componentization-and-change-protocol.md)

---

## 1. Milestone Objective

Establish the reproducible VS Code monorepo, decoupled multi-module build skeletons, canonical OpenAPI `/v1` contract firewall, pure-Java domain/engine ports, and path-filtered CI—unlocking independent, non-blocking execution across `M1`, `M2`, and `M3`.

---

## 2. Atomic Sub-Milestones & Planned Commits

```mermaid
flowchart LR
    M01["M0.1: Backend Multi-Module<br/>Maven Wrapper & Infra Compose"] --> M02["M0.2: Pure-Java lp-domain,<br/>lp-engine-api & OpenAPI v1"]
    M02 --> M03["M0.3: Flutter Client Shell<br/>& VS Code Workspace Config"]
    M03 --> M04["M0.4: Decoupled GitHub Actions<br/>CI & Health Probe Smoke Test"]
```

### M0.1 — Multi-Module Backend Skeleton (`./mvnw`) & Local PostGIS Compose
- [ ] Create `backend/pom.xml` (Java 21+ LTS target, Quarkus 3.x LTS BOM, JUnit 5, AssertJ, strict `-Xlint:all` compiler flags) and commit Maven Wrapper (`backend/mvnw` + `.mvn/wrapper/`) so global Maven is never required.
- [ ] Scaffold the 7 isolated Maven modules enforcing the one-way dependency DAG in [00-system-overview.md](../../architecture/00-system-overview.md): `lp-domain`, `lp-engine-api`, `lp-engine-baseline`, `lp-engine-smile`, `lp-persistence`, `lp-api`, `lp-simulator`.
- [ ] Add `infra/docker-compose.yml` (standard `postgis/postgis:16-3.4-alpine` with healthcheck and named volume) + `.env.example`.
- *Expected Atomic Commits:* `build(repo): ...`, `chore(infra): ...`

### M0.2 — Pure-Java Domain, `ScoringEngine` SPI & Canonical OpenAPI `/v1`
- [ ] Implement core immutable Java `record`s and validation invariants in `lp-domain` (`GeoPoint` WGS84 bounds `[-90,90]`/`[-180,180]`, `Tenant`, `EndUser`, `CatalogItem`, `RequestContext`, `BehavioralEvent`, `FeedbackEvent`) with pure JUnit 5 unit tests.
- [ ] Define hexagonal ports in `lp-engine-api` (`ScoringEngine`, `ClusteringProvider`, repository port interfaces) + shared abstract `ScoringEngineContractTest`.
- [ ] Author `contracts/openapi/openapi-v1.yaml` matching [recommendation-api-contract-draft.md](../../contracts/recommendation-api-contract-draft.md) (`v0.2.0`).
- *Expected Atomic Commits:* `docs(contracts): ...`, `feat(domain): ...`, `feat(engine): ...`

### M0.3 — Unified Flutter Workspace (`apps/client`) & VS Code Integration
- [ ] Scaffold `apps/client` (sound null-safe Dart, Wasm-clean `analysis_options.yaml` banning `dart:html`/`dart:js`) with modular `lib/{core_contracts,core_design,feature_mobility,feature_simulator,feature_verticals}` package layout.
- [ ] Add `.vscode/extensions.json` (`redhat.vscode-quarkus`, `vscjava.vscode-java-pack`, `Dart-Code.flutter`, `hediet.vscode-drawio`) and `.vscode/settings.json` / `launch.json` for 1-click Quarkus Live Coding and Flutter Web/Mobile debugging.
- *Isolation Note:* If Flutter SDK is not yet installed on a contributor's machine, `M0.1`/`M0.2`/`M1`/`M2` remain 100% runnable via `make check-backend`.
- *Expected Atomic Commits:* `feat(client): ...`, `chore(repo): ...`

### M0.4 — Quarkus Liveness Shell & Path-Filtered GitHub Actions CI
- [ ] Expose `/healthz` and `/readyz` in `lp-api` with `@QuarkusTest` verification.
- [ ] Create `.github/workflows/ci.yml` targeting `master` with **independent jobs** (`verify-kb`, `verify-backend`, `verify-client`) using path filters so backend, client, and documentation commits never block one another unnecessarily.
- *Expected Atomic Commits:* `feat(api): ...`, `ci(repo): ...`

---

## 3. Definition of Done & Change-Isolation Check
1. `./backend/mvnw test` passes headless in `< 30 s` with zero Quarkus/JPA imports inside `lp-domain` and `lp-engine-api`.
2. `contracts/openapi/openapi-v1.yaml` validates cleanly and locks the wire contract for `M1` and `M3`.
3. **Living `draw.io` & Google Docs Sync:** Update Tab 1 (`1. Componentized Architecture`) in [`la-passion-architecture-and-flows.drawio`](../../../docs/diagrams/la-passion-architecture-and-flows.drawio) marking `M0` modules scaffolded, refine Sections `2.1`–`2.2` of [`la-passion-2-artigo.md`](../../../docs/article/la-passion-2-artigo.md) with verified module/OpenAPI details, and run `gdocs` 3-way sync (after reading remote co-author comments).
4. `make check` runs all local gates cleanly and `README.md` + `CHANGELOG.md` reflect `v0.0.1`.
