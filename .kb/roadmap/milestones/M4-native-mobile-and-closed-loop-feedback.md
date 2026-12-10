# Milestone M4: Native Cross-Platform Mobile, Live Sync & Closed-Loop Feedback

**Status:** Completed (2026-12-09)  
**Target Version:** `v0.4.0`  
**Parent Plan:** [development-plan.md](../development-plan.md)  
**Governing Contracts:** [recommendation-api-contract-draft.md](../../contracts/recommendation-api-contract-draft.md) (`v0.4.0`), [scoring-engine-port-contract.md](../../contracts/scoring-engine-port-contract.md), [componentization-and-change-protocol.md](../../contracts/componentization-and-change-protocol.md)

---

## 1. Milestone Objective

Complete the closed-loop recommendation lifecycle (`Impression` $\to$ `Accept / Dismiss / Override` $\to$ online quality metrics & profile cache updates) and harden the **same unified Flutter codebase** (`apps/client`) as a **native cross-platform mobile application (Android & iOS)** with real GPS context and offline-resilient telemetry queueing.

---

## 2. Atomic Sub-Milestones

### M4.1 — Closed-Loop Feedback Ingestion & Online Metrics (`lp-persistence` + `lp-api`)
- [x] Implement `POST /v1/feedback` linked to `recommendation_id` (`impression`, `accepted`, `dismissed`, `overridden`).
- [x] Expose tenant-scoped online evaluation metrics (`GET /v1/metrics/summary` + Micrometer `/q/metrics`: impressions, acceptance rate `@1` / `@K`, fallback ratio, and `p50`/`p95` serving latency).

### M4.2 — Serving Profile Cache & Feedback-Aware Score Blending (`lp-engine-*` + `lp-api`)
- [x] Add bounded in-memory profile caching (`quarkus-cache` / Caffeine keyed by `(tenant_id, user_id)`) with instant invalidation/incremental refresh when new `BehavioralEvent`s arrive, guaranteeing `< 25 ms` warm queries.
- [x] Incorporate recent `FeedbackEvent` signals (e.g., temporary cooldown on explicitly `dismissed` suggestions within the current session window) inside a clean `FeedbackAdjuster` decorator around `ScoringEngine`.

### M4.3 — Native Mobile Device Adapters (`apps/client` — Android & iOS)
- [x] Abstract location acquisition behind a `LocationContextPort`:
  - Native mobile (`Android` / `iOS`): real GPS coordinates via Wasm-safe `geolocator` with explicit permission rationale and manual fallback if denied;
  - Simulator / Demo override: seamlessly yields to the `feature_simulator` Time-Travel origin pin when demo mode is active.
- [x] Add lightweight offline event/feedback outbox queue (persisting events locally when mobile connectivity drops and flushing idempotently via `idempotency_key` upon reconnection).
- [x] Configure Android (`.apk` release/debug signing, adaptive icons, network security config) and iOS project targets (`Info.plist` location permission strings) and verify clean builds alongside `flutter build web --wasm`.

---

## 3. Non-Blocking Isolation, `draw.io` & Living Paper Deliverables
- Native hardware plugins (`LocationContextPort`, offline outbox) sit behind abstract Dart interfaces so Web/Wasm PWA builds remain untouched; feedback adjustments wrap `ScoringEngine` via the Decorator pattern.
- **`draw.io` Sync (`docs(diagrams)`):** Update UX Flow (`Offline Outbox & Native GPS` in [`02-end-user-and-demo-flow.drawio.svg`](../../../docs/diagrams/02-end-user-and-demo-flow.drawio.svg)) and Service Flow (`Pipeline C — Closed-Loop Feedback & Caffeine Cache` in [`03-backend-service-and-clustering-flow.drawio.svg`](../../../docs/diagrams/03-backend-service-and-clustering-flow.drawio.svg)).
- **Article & Google Docs Sync (`docs(article)`):** Expand Sections `2.2` and `4. Resultados` of [`la-passion-2-artigo.md`](../../../docs/article/la-passion-2-artigo.md) with closed-loop online acceptance metrics, warm cache `< 25 ms` latency measurements, and native mobile execution results, syncing via `gdocs mutate sync`.
