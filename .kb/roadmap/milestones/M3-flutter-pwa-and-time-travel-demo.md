# Milestone M3: Unified Flutter Wasm PWA, Mobility Showcase & Time-Travel Lab

**Status:** Completed (`2026-12-09`)  
**Target Version:** `v0.3.0` ([Release Notes](../../history/releases/v0.3.0.md))  
**Parent Plan:** [development-plan.md](../development-plan.md)  
**Governing Contracts:** [recommendation-api-contract-draft.md](../../contracts/recommendation-api-contract-draft.md) (`v0.2.0`), [04-client-stack-flutter-vs-compose-vscode.md](../../research/04-client-stack-flutter-vs-compose-vscode.md), [componentization-and-change-protocol.md](../../contracts/componentization-and-change-protocol.md)

---

## 1. Milestone Objective

Deliver an interactive, presentation-ready **Web/Wasm PWA** built from the unified **Flutter (Dart)** codebase (`apps/client` — zero React, zero JavaScript written, Tier-1 VS Code workflow), showcasing both a polished **Uber-inspired Mobility experience** and an interactive **Time-Travel & Multi-Vertical Extension Demo Lab**.

---

## 2. Atomic Sub-Milestones

### M3.1 — Core Design System, Localization & Adaptive Shell (`lib/core_design`)
- [x] Implement theme tokens (sleek dark mobility palette + high-contrast light mode), responsive layout shell (mobile phone viewport on narrow screens; side-by-side *Mobile App Preview + Live Inspector Lab* on desktop/projector screens for presentations!).
- [x] Implement `PT-BR` and `EN-US` localization catalogs without hardcoded UI strings.

### M3.2 — `RecommendationGateway` Port, HTTP Client & Offline Mock Adapter (`lib/core_contracts`)
- [x] Define typed Dart DTOs mirroring `contracts/openapi/openapi-v1.yaml` and the abstract `RecommendationGateway` interface (`queryRecommendations`, `recordEvent`, `recordFeedback`, `fetchUserClusters`).
- [x] Implement `HttpRecommendationGateway` (REST/JSON client with `X-API-Key` & `X-Request-Id`) and `MockRecommendationGateway` (rich deterministic offline personas so the PWA works standalone even without network access).

### M3.3 — Flagship Mobility Recommendation Screen (`lib/feature_mobility`)
- [x] Build the modernized ride-hailing main view (*Rides* / *Orders* switcher, *"Where to?"* instant search, ranked contextual destination cards displaying confidence indicator and subtle reason pills like *"Routine • Tue 07:30"*).
- [x] Integrate lightweight interactive map preview via `flutter_map` + OpenStreetMap tiles (100% Wasm-compatible, zero paid Google Maps billing key required) plotting user origin, ranked destination pins, and discovered spatial cluster radii.
- [x] Wire 1-tap destination selection to emit `BehavioralEvent` + `FeedbackEvent(accepted)` and visibly adapt recommendations.

### M3.4 — Extension-Project Time-Travel Simulator, Multi-Vertical Switcher & Wasm PWA Build (`lib/feature_simulator` + `lib/feature_verticals`)
- [x] **Interactive Time-Travel Control Drawer:** Scrub simulated **Hour of Day (`00:00`–`23:59`)**, **Day of Week (`Mon`–`Sun`)**, **Origin Location**, and **Active Persona** (*Commuter*, *Night-Shift*, *Cold-Start New User*) and watch top-$K$ rankings and confidence scores shift live!
- [x] **Multi-Vertical Tenant Switcher:** Toggle active tenant between **Mobility (Uber-like)**, **Food Delivery**, and **Health/Wellness Routine** to prove live in front of evaluators that La Passion 2.0 is a generic, domain-agnostic RaaS engine.
- [x] **Cluster Inspector Panel:** Visual summary of the active user's discovered spatio-temporal clusters (`/v1/users/{id}/clusters`), active strategy (`personalized_cluster` vs. `fallback_popular`), and API latency in `ms`.
- [x] Configure PWA manifest, icons, offline shell caching, and verify `flutter build web --wasm` compiles with zero legacy `dart:html` warnings.

---

## 3. Non-Blocking Isolation, `draw.io` & Living Paper Deliverables
- Because every UI feature consumes `RecommendationGateway`, `M3` runs standalone via `MockRecommendationGateway` or live against Quarkus `/v1`.
- **`draw.io` Sync (`docs(diagrams)`):** Update Architecture (`apps/client` modules in [`01-componentized-architecture.drawio.svg`](../../../docs/diagrams/01-componentized-architecture.drawio.svg)) and UX Flow ([`02-end-user-and-demo-flow.drawio.svg`](../../../docs/diagrams/02-end-user-and-demo-flow.drawio.svg)) reflecting the final Time-Travel & Multi-Vertical UX flow.
- **Article & Google Docs Sync (`docs(article)`):** Update Sections `2.2` and `2.4.2` (*UX Design e Agência*) of [`la-passion-2-artigo.md`](../../../docs/article/la-passion-2-artigo.md) with real PWA screenshots (`.png`, auto-uploaded inline via `gdocs mutate sync`) demonstrating destination shifts across simulated hours and verticals.
