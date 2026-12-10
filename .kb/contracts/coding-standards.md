# Engineering, Quality, Testing & Atomic Commit Standards Contract

**Status:** Active  
**Version:** 1.1.0  
**Last Updated:** 2026-12-09  
**Related ADRs:** [ADR-001](../architecture/adr/ADR-001-kb-governance.md), [ADR-002](../architecture/adr/ADR-002-tech-stack.md), [ADR-003](../architecture/adr/ADR-003-componentized-hexagonal-and-change-isolation.md), [ADR-004](../architecture/adr/ADR-004-two-speed-ml-and-onnx-model-registry.md), [ADR-005](../architecture/adr/ADR-005-google-cloud-serverless-and-dual-mode.md)

This contract establishes the engineering, testing, and Git commit invariants enforced across the **La Passion 2.0** monorepo for both human developers and LLM coding agents.

---

## 1. Non-Negotiable Architectural & Stack Invariants

1. **Hexagonal Purity in Core Backend Modules:**
   - `backend/lp-domain` and `backend/lp-engine-api` must compile with **zero** Quarkus, Jakarta Persistence/Hibernate, Vert.x, or HTTP dependencies.
   - All domain rules, cyclical temporal math, geodesic distances, and scoring engines must run headless in pure JUnit 5 in milliseconds.
2. **Zero-React / Zero-JS Unified Flutter Client:**
   - `apps/client` is authored strictly in sound null-safe **Dart / Flutter**, targeting **Web/Wasm PWA** (`flutter build web --wasm`) and **Native Mobile (Android & iOS)**.
   - Legacy `dart:html`, `dart:js`, and `package:js` imports are **strictly forbidden** so WasmGC compilation never breaks; only `package:web`-compatible packages are permitted.
3. **Boundary Validation & Deterministic Error Envelopes:**
   - All `/v1` inputs are validated via Jakarta Bean Validation (`@Valid`) and strongly typed Java `record` DTOs, returning standardized JSON error envelopes (`4xx`)—never raw stack traces.
4. **Reproducible 1-Command Local Setup (VS Code First):**
   - Commit Maven Wrapper (`backend/mvnw`), Flyway SQL migrations, `.env.example`, Nginx configs, and `.vscode/` workspace recommendations so a fresh clone runs cleanly in VS Code without undocumented global setup.
5. **Privacy & Multi-Tenant Safety by Construction:**
   - Every tenant-owned entity enforces `tenant_id` isolation (`@TenantId` / explicit tenant-scoped repository ports). Never log raw API keys or PII.

---

## 2. Atomic Commits & Conventional Commits Contract

Large, multi-purpose commits obscure regressions, break `git bisect`, and complicate mid-plan pivots. **Atomic Conventional Commits are mandatory and enforced via `.githooks/`.**

### 2.1 Definition of an Atomic Commit
A commit is **atomic** if and only if:
1. **Single Responsibility:** It does **one** coherent thing (e.g., adds one Flyway migration, implements one SPI adapter, updates one contract/milestone doc, or builds one UI widget slice).
2. **Self-Contained Green State:** Checking out that exact commit leaves the repository buildable and passing all existing tests and markdown link checks.
3. **Component-Bounded Blast Radius:** Whenever a feature spans multiple components, split it into an ordered chain of small atomic commits following the dependency DAG:
   - *Commit 1:* `docs(contracts): add batch event ingestion schema to api contract`
   - *Commit 2:* `feat(domain): add idempotency key validation on BehavioralEvent`
   - *Commit 3:* `feat(persistence): implement batch upsert with RETURNING in PostGIS repo`
   - *Commit 4:* `feat(api): expose POST /v1/events/batch endpoint and update README`

### 2.2 Forbidden Commit Anti-Patterns (For Humans & LLMs)
- **Forbidden:** Mixing `.kb/` roadmap re-planning, backend Java code, and Flutter Dart UI changes in a single commit.
- **Forbidden:** `"WIP"`, `"fix stuff"`, `"updates"`, Portuguese commit messages, or headers exceeding `72` characters.
- **Forbidden:** Amending or rewriting commits that have already been shared remotely (unless explicitly requested by the project owner on a local feature branch).

### 2.3 Conventional Commits Grammar
```text
<type>(<scope>): <imperative lowercase summary in English>

[optional body explaining WHY, wrapped at 72-100 chars]

[optional footer, e.g. Refs: ADR-003, M2.3]
```

- **Allowed `<type>`:**
  - `feat` — New user-facing or component-level capability
  - `fix` — Bug fix or defect resolution
  - `docs` — `.kb/`, ADRs, contracts, `README.md`, or code comments only
  - `refactor` — Internal restructuring without external behavior change
  - `perf` — Measurable latency, memory, or query optimization
  - `test` — Adding or hardening unit, integration, or benchmark tests
  - `build` — Maven `pom.xml`, Flutter `pubspec.yaml`, Dockerfiles, `Makefile`
  - `ci` — GitHub Actions workflows and automation pipelines
  - `chore` — `.gitignore`, `.editorconfig`, `.githooks`, formatting, maintenance
- **Mandatory `<scope>` (Mapped 1-to-1 to Monorepo Components & Living Deliverables):**
  - Governance, Paper, Diagrams & Infra: `kb`, `repo`, `ci`, `infra`, `contracts`, `article`, `diagrams`
  - Backend & ML Modules: `domain`, `engine`, `ml`, `persistence`, `api`, `sim`
  - Client Modules: `client`, `pwa`

---

## 3. Automated Testing & Quality Pyramid

| Layer | Component Target | Tooling | Mandatory Gate |
| :--- | :--- | :--- | :--- |
| **KB & Contract Integrity** | `.kb/`, `README.md`, `contracts/openapi/` | Python/Make link & OpenAPI validator + `.githooks/pre-commit` | `0` broken relative links; valid OpenAPI 3.1 YAML. |
| **Domain & SPI Unit Tests** | `lp-domain`, `lp-engine-api`, `lp-engine-baseline`, `lp-engine-smile` | JUnit 5 + AssertJ (pure JVM, zero containers) | $\ge 85\%$ line/branch coverage; executes in $< 5\text{ s}$. |
| **SPI Contract Compliance** | Every `ScoringEngine` implementation | Shared abstract `ScoringEngineContractTest` | `baseline`, `smile`, and `onnx` pass identical cold-start, determinism & bounds invariants. |
| **Python ML Trainer & ONNX Parity** | `ml/lp-ml-trainer` | `pytest` + ONNX Runtime numerical validation | Trained `.onnx` exports validate cleanly, enforce Champion/Challenger gate & match JVM inference outputs. |
| **API & PostGIS Integration** | `lp-persistence`, `lp-api` | `@QuarkusTest` + REST Assured + Quarkus Dev Services (`postgis/postgis`) | Verifies `@TenantId` isolation, Flyway migrations, atomic `RETURNING`, LGPD erasure & RFC 9457 errors. |
| **Chronological ML Benchmark** | `lp-simulator` | Synthetic personas + chronological split runner | `Tier 1 (SMILE)` beats `Tier 0 (Baseline)` on `HR@3` and `MRR`; warm query `p95 < 100 ms`. |
| **Client Widget & Gateway Tests** | `apps/client` | `flutter analyze --fatal-infos`, `flutter test`, `flutter build web --wasm` | Zero analyzer warnings, passing widget/gateway tests against `MockRecommendationGateway`, Wasm-clean build. |
