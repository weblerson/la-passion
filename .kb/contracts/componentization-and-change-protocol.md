# Componentization & Non-Blocking Plan Modification Protocol Contract

**Status:** Active  
**Version:** 1.0.0  
**Last Updated:** 2026-12-09  
**Related ADRs:** [ADR-002](../architecture/adr/ADR-002-tech-stack.md), [ADR-003](../architecture/adr/ADR-003-componentized-hexagonal-and-change-isolation.md)

This contract defines **how the system is componentized** and **the exact operational protocol that humans and LLMs must follow whenever the plan, requirements, algorithms, or schemas change mid-development**—guaranteeing that modifications in one stage **never delay, block, or break subsequent stages**.

---

## 1. Core Design Law: "Replaceable Components, Stable Ports"

No milestone is allowed to depend directly on the *internal implementation* of another milestone. Milestones depend **only on Ports and Contracts**:

1. **Engine Hot-Swap Guarantee (`ScoringEngine` Port):**
   - `lp-api` never imports `lp-engine-smile` classes directly; it injects the `ScoringEngine` SPI defined in `lp-engine-api`.
   - `lp-engine-baseline` (deterministic recency-weighted frequency + cold-start ladder) is **permanently maintained** as a zero-dependency reference adapter.
   - *Resilience Effect:* If `lp-engine-smile` (`M2.3`) needs algorithm tuning, parameter changes, or replacement by an ONNX/Python adapter, `lp-api` (`M1`/`M4`) and `apps/client` (`M3`/`M4`) keep running at 100% functionality via `lapassion.engine.provider=baseline`.
2. **Persistence Isolation Guarantee (`Repository` Ports):**
   - Domain services and scoring engines interact with persistence strictly through repository interfaces in `lp-engine-api` (`EventRepositoryPort`, `CatalogRepositoryPort`, `ClusterProfileCachePort`).
   - *Resilience Effect:* Re-indexing PostGIS tables, normalizing SQL columns, or adding Redis/Caffeine caching in `lp-persistence` never touches `lp-domain`, `lp-engine-*`, or `apps/client`.
3. **Client-Backend Independence Guarantee (`OpenAPI` + `MockRecommendationGateway`):**
   - `apps/client` UI features (`feature_mobility`, `feature_simulator`, `feature_verticals`) depend exclusively on the Dart `RecommendationGateway` port (`lib/core_contracts/`).
   - Two implementations always coexist: `HttpRecommendationGateway` (talking to Quarkus `/v1`) and `MockRecommendationGateway` (deterministic in-memory personas, time-of-day shifts, and cluster fixtures).
   - *Resilience Effect:* `M3` (PWA & Time-Travel UI) and `M4` (Mobile UX) can be developed, widget-tested, and demonstrated **even if the backend is offline or undergoing mid-plan schema refactoring**.
4. **Feature-Plug Client Modularity:**
   - Each client capability (`feature_mobility`, `feature_simulator`, `feature_verticals`) is an isolated Dart package/directory under `lib/` registered via clean route/panel composition in `core_design`. Adding, modifying, or deferring a secondary vertical preset never destabilizes the flagship Mobility screen.

---

## 2. Change Blast-Radius Classification

Whenever a change to the plan, architecture, or requirements arises, classify it **before writing code**:

| Class | Scope of Change | Examples | Downstream Milestone Impact |
| :--- | :--- | :--- | :--- |
| **Class A: Component-Internal** | Inside a single adapter/feature; **zero** signature or wire-format change. | Tuning `HDBSCAN` `minPts` vs `DBSCAN` $\epsilon$; adding a SQL index; redesigning a Flutter card widget; refactoring private methods. | **Zero.** Sibling and future milestones continue untouched. |
| **Class B: Additive / Backward-Compatible** | Extends a Port, DTO, or OpenAPI schema with **optional/defaulted** fields or adds a new component module. | Adding optional `weather` to `RequestContext`; adding a new `lp-engine-onnx` module; splitting `M2.3` into `M2.3a`/`M2.3b`. | **Zero Breaking Impact.** Existing callers and mocks continue compiling and passing via defaults. |
| **Class C: Breaking Contract or Scope Pivot** | Alters/removes a required Port method, `/v1` field, database invariant, or reorders milestone deliverables. | Changing `/v1/recommendations/query` response shape; changing tenant auth mechanism; postponing or replacing a planned milestone slice. | **Contained via Compatibility Shim** using the 6-Step Non-Blocking Pivot Protocol below. |

---

## 3. The 6-Step Non-Blocking Plan Modification Protocol

When a **Class B** or **Class C** modification occurs mid-project, the developer or LLM **MUST** execute these 6 steps in order:

```mermaid
flowchart LR
    S1["1. Classify & Isolate<br/>(Map touched Port &<br/>unaffected tracks)"] --> S2["2. ADR / Contract First<br/>(Update .kb/contracts/<br/>& ADR if Class C)"]
    S2 --> S3["3. Compatibility Shim<br/>(Default fields, Adapter,<br/>or Mock/Baseline fallback)"]
    S3 --> S4["4. Scoped Re-Slice<br/>(Update M<X> milestone<br/>& development-plan.md)"]
    S4 --> S5["5. Atomic Docs Commit<br/>(docs(kb): ... synced<br/>with README & CHANGELOG)"]
    S5 --> S6["6. Atomic Code Commits<br/>(Implement inside target<br/>component + pass gates)"]
```

### Step 1 — Classify & Map the Milestone DAG
- Identify which single component(s) and contract(s) are affected.
- Verify which downstream tracks remain unblocked via existing Ports (`lp-engine-baseline` or `MockRecommendationGateway`). Never halt unrelated milestones.

### Step 2 — Update Contract (and ADR for `Class C`) First
- Edit the governing contract in `.kb/contracts/` (bumping SemVer `MINOR` for Class B, `MAJOR` or pre-1.0 breaking bump for Class C) and `contracts/openapi/openapi-v1.yaml` if wire payloads change.
- If an architectural decision changes, create a new `ADR-NNN` in `.kb/architecture/adr/` and mark any replaced decision `Superseded by ADR-NNN` (never erase historical ADRs).

### Step 3 — Install a Non-Blocking Compatibility Shim
To prevent cascading breakage or schedule delays across subsequent stages:
- **Wire / DTO changes:** Provide default field values or a deprecated alias mapper at the `lp-api` / `core_contracts` boundary until both sides adopt the new field.
- **Engine / Algorithm pivots:** Keep `lapassion.engine.provider=baseline` (or previous working engine bean) active by default while the new engine component is built in its own module (`lp-engine-<new>`). Switch the default only after `ScoringEngineContractTest` and benchmark gates pass.
- **Deferred sub-deliverables:** Encapsulate unfinished optional features behind a clean configuration flag or move them into a dedicated extension sub-milestone (`M<X>B`) rather than leaving half-wired code in `master`.

### Step 4 — Re-Slice the Roadmap Locally
- Update only the affected milestone specification in `.kb/roadmap/milestones/` and the status summary in `.kb/roadmap/development-plan.md`, documenting:
  - What changed and why (linking the ADR/Contract);
  - Which fallback/shim keeps downstream milestones `M(X+1)..M5` unblocked.

### Step 5 — Commit Governance, Diagram & Article Updates Atomically
- Update `.kb/history/CHANGELOG.md` and root `README.md`.
- If the change alters module topology, user flows, or service pipelines, update the matching `docs/diagrams/*.drawio.svg` diagrams ([`01-componentized-architecture.drawio.svg`](../../docs/diagrams/01-componentized-architecture.drawio.svg), [`02-end-user-and-demo-flow.drawio.svg`](../../docs/diagrams/02-end-user-and-demo-flow.drawio.svg), [`03-backend-service-and-clustering-flow.drawio.svg`](../../docs/diagrams/03-backend-service-and-clustering-flow.drawio.svg)) (`docs(diagrams): ...`) and synchronize [`docs/article/la-passion-2-artigo.md`](../../docs/article/la-passion-2-artigo.md) with the online Google Doc mirror (`13uSjBf5HrL5qaY6BzxeqGbD9JQCA3vQIQu3p654nM7M`) per [living-docs-article-and-diagrams-contract.md](./living-docs-article-and-diagrams-contract.md) (`docs(article): ...`).
- Create dedicated atomic documentation commit(s) **before** mixing in implementation code.

### Step 6 — Implement in Component-Scoped Atomic Commits
- Implement the code change strictly within the isolated component(s), updating `MockRecommendationGateway` / contract tests as needed, and commit in small atomic Conventional Commits (`feat(<scope>): ...` / `refactor(<scope>): ...`).

---

## 4. Mandatory LLM Pre-Change Checklist

Before an LLM executes any user request that alters existing behavior or deviates from a planned milestone:
- [ ] Did I classify the change as `Class A`, `Class B`, or `Class C`?
- [ ] Does my change preserve pure-Java isolation in `lp-domain` and `lp-engine-api` and `RecommendationGateway` isolation in `apps/client`?
- [ ] If `Class B` or `Class C`, did I update `.kb/contracts/` (and `.kb/roadmap/`, `CHANGELOG.md`, `README.md`) **first** in its own atomic `docs(...)` commit?
- [ ] Did I verify that `lp-engine-baseline` and `MockRecommendationGateway` still satisfy the contract so downstream stages suffer **zero delay**?
- [ ] Are all resulting Git commits atomic, scoped, and passing `.githooks/`?
