# Milestone M5: Lean Production Containers, E2E Verification & `v1.0.0` Extension Kit

**Status:** Completed (2026-12-09)  
**Target Version:** `v1.0.0`  
**Parent Plan:** [development-plan.md](../development-plan.md)  
**Governing Contracts:** All `.kb/contracts/*` promoted to `Active v1.0.0`

---

## 1. Milestone Objective

Package **La Passion 2.0** for effortless 1-command deployment on any low-cost VPS, university lab machine, or laptop; prove end-to-end latency, memory footprint, and clustering accuracy; freeze `/v1` contracts at `v1.0.0`; and deliver complete documentation for presenting and extending the project.

---

## 2. Atomic Sub-Milestones

### M5.1 — Lean Production Container Stack & 1-Command Demo Seeder (`infra/`)
- [x] Author multi-stage `backend/Dockerfile` (slim `eclipse-temurin:21-jre-alpine` image running Quarkus fast-jar with tuned heap `-Xmx160m`, SerialGC, and Virtual Threads).
- [x] Author multi-stage `infra/nginx/Dockerfile` & `nginx.conf` serving the compiled Flutter Web/Wasm PWA (`COOP`/`COEP` headers enabled for multithreaded `skwasm` + gzip caching) and reverse-proxying `/v1/*` to `lp-api`.
- [x] Add `infra/docker-compose.prod.yml` + automated idempotent **Demo Tenant & Persona Seeder** (`make up-demo`) pre-populating Mobility, Delivery, and Wellness tenants so a fresh environment is presentation-ready in `< 60 s`.

### M5.2 — End-to-End Smoke, Latency & Resource Budget Verification
- [x] Build automated E2E verification script (`make verify-e2e`) asserting:
  - Cold-start / hybrid cohort $\to$ batch event ingestion $\to$ cluster discovery $\to$ morning vs. evening recommendation shift $\to$ feedback acceptance & cooldown metric update $\to$ LGPD user deletion;
  - Warm `/v1/recommendations/query` latency **`p95 < 100 ms`** (measured **`p50 = 4.76 ms`**, **`p95 = 6.12 ms`**);
  - Total idle/demo container stack memory **`< 350 MB` RAM** (measured **`290.43 MiB`** combined across `postgis`, `lp-api`, and `pwa`).

### M5.3 — Extension Project Presentation Kit, Extensibility Guide & `v1.0.0` Release
- [x] Promote `domain-and-event-contract`, `recommendation-api-contract`, and `scoring-engine-port-contract` to **`Active v1.0.0`**.
- [x] Author the **Extension Project & Extensibility Guide** (`.kb/architecture/01-extensibility-and-onboarding.md`):
  - *5-Minute External App Onboarding:* How any student or partner app creates a Tenant API key and integrates `/v1/events` + `/v1/recommendations/query`;
  - *Adding a New Scoring Engine:* Step-by-step recipe to plug in a new `ScoringEngine` module (e.g., ONNX Runtime or Python ML sidecar) without touching `lp-api` or `apps/client`;
  - *v1.0 vs. v2.0 Evolution Report:* Quantitative comparison table (architecture, accuracy `HR@K`/`MRR` vs. v1.0's 63% mock baseline, memory/cost footprint, multi-vertical capability) ready for academic reports and slides.
- [x] Cut `.kb/history/releases/v1.0.0.md`, finalize all diagrams ([`01-componentized-architecture.drawio.svg`](../../../docs/diagrams/01-componentized-architecture.drawio.svg), [`02-end-user-and-demo-flow.drawio.svg`](../../../docs/diagrams/02-end-user-and-demo-flow.drawio.svg), [`03-backend-service-and-clustering-flow.drawio.svg`](../../../docs/diagrams/03-backend-service-and-clustering-flow.drawio.svg)) at `v1.0.0`, finalize Sections `4. Resultados` (`290.43 MiB` RAM & `6.12 ms` p95 container proof) and `5. Conclusão` of [`la-passion-2-artigo.md`](../../../docs/article/la-passion-2-artigo.md) + 3-way sync to Google Docs (`13uSjBf5HrL5qaY6BzxeqGbD9JQCA3vQIQu3p654nM7M`), update `CHANGELOG.md`, and synchronize root `README.md`.
