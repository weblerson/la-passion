# Pre-Planning Decision Drivers — La Passion 2.0

**Category:** Research  
**Date:** 2026-12-09 *(Updated with Stakeholder Alignment Inputs)*  

This document captures the product, architectural, modeling, and operational decisions for **La Passion 2.0**—tracking what has already been aligned and what awaits final ratification via `ADR-002+`.

---

## 0. Current Alignment Status

| Axis | Status | Current Direction / Reference |
| :--- | :---: | :--- |
| **1. Product Positioning** | **Ratified (`ADR-002`)** | Functional university **extension project** (*projeto de extensão*); non-commercial for now, engineered for **extensibility**. |
| **2. Domain Scope** | **Ratified (`ADR-002`)** | **Generic multi-vertical RaaS core** (mobility/ride-hailing as primary reference showcase). |
| **3. Backend & Storage Stack** | **Ratified (`ADR-002`)** | **Java 21/25 LTS + Quarkus 3.x LTS (JVM + Virtual Threads) + PostgreSQL/PostGIS + Flyway + SMILE (`smile-core`)** ([03-backend-stack-evaluation-2026.md](./03-backend-stack-evaluation-2026.md)). |
| **4. Repository Topology** | **Ratified (`ADR-002` / `ADR-003`)** | **Componentized Hexagonal Monorepo** (`la_passion`) with non-blocking change isolation ([componentization-and-change-protocol.md](../contracts/componentization-and-change-protocol.md)). |
| **5. Reference Client Strategy** | **Ratified (`ADR-002`)** | **Flutter (Dart)** unified codebase targeting **Web/Wasm PWA** + **Native Android/iOS Mobile** (no React/JS, VS Code DX) ([04-client-stack-flutter-vs-compose-vscode.md](./04-client-stack-flutter-vs-compose-vscode.md)). |

---

## 1. Product Scope & Target Positioning

1. **Primary Goal of La Passion 2.0:**
   - Is v2.0 primarily a **portfolio/reference production-grade system**, an **open-source/self-hostable RaaS engine**, or a **commercial SaaS MVP**?
2. **Domain Generality vs. Mobility Depth:**
   - **Option A (Generic RaaS Core + Mobility Adapter):** Core engine models generic `CatalogItem`s + `RequestContext` (time + optional geo + custom JSON attributes); mobility is a first-class showcase tenant.
   - **Option B (Mobility-First Spatio-Temporal Engine):** Optimize deeply for GPS trajectories, trip origin/destination pairs, and place clustering first, generalizing to e-commerce/health later.
3. **Multi-Tenancy Model:**
   - Single-deployment multi-tenant (tenant-scoped API keys and row-level isolation) vs. single-tenant self-hosted instance per client app.

---

## 2. Backend & Infrastructure Stack (`ADR-002` Candidate Axis)

Because v1.0 suffered from **cloud cost unsustainability (GCP AlloyDB)** and fragmented deployment configs, v2.0 must prioritize operational leanness and developer velocity:

| Decision Axis | Candidates to Weigh | Key Trade-offs |
| :--- | :--- | :--- |
| **Backend Language / Framework** | Python (**FastAPI**), **Rust** (Axum + dedicated ML/scoring crate), **Go** (net/http/Gin + Python ML worker), or **TypeScript** (NestJS/Fastify) | FastAPI maximizes synergy with Python's ML/clustering ecosystem (`scikit-learn`, `hdbscan`, `numpy`) and directly evolves v1.0's Python heritage; Rust/Go maximize serving throughput and low memory footprint. |
| **Primary Database** | **PostgreSQL 16+ (+ PostGIS)** vs. **SQLite/DuckDB** (embedded dev) + PostgreSQL (prod) | Standard PostgreSQL + PostGIS gives native geodesic spatial indexing (`GEOGRAPHY`) at a fraction of AlloyDB's cost, with zero vendor lock-in and painless Docker local setup. |
| **Caching & Async Jobs** | In-process/DB job queue (MVP) vs. **Redis / Valkey** + background worker (Celery/ARQ/Taskiq/Tokio) | Avoid over-engineering brokers in `M0`/`M1`; design the retraining/clustering trigger interface cleanly so async workers plug in when load demands it. |
| **Repository Topology** | **Monorepo** (`la_passion` holding backend, ML engine, SDK/simulator, and client app) vs. **Polyrepo** (`service` + `app` split like v1.0) | Monorepo keeps `.kb/` contracts, OpenAPI schemas, and end-to-end integration tests strictly synchronized across backend and client. |

---

## 3. Recommendation & Clustering Pipeline Design

1. **Algorithm Progression:**
   - Start with an explainable, zero-dependency **Tier 0** baseline (recency-weighted temporal-spatial frequency) + **Tier 1** spatio-temporal clustering (**HDBSCAN/DBSCAN** for physical place discovery + cyclical time-of-day/day-of-week clustering), and benchmark both on synthetic + realistic mobility traces before adding complex ML.
2. **Training & Update Cadence:**
   - **Lazy/On-Demand per user** (recompute user profile after every $N$ new events or on TTL expiry) vs. **Scheduled Batch** (nightly/hourly re-clustering). Per-user incremental/triggered updates keep memory tiny and make interactive demos feel immediately alive!
3. **Synthetic Data & Benchmark Harness:**
   - Build a deterministic **Synthetic User Routine Simulator** (commuter, student, night-shift worker, weekend explorer personas with GPS noise and habit drift) so we can prove Hit Rate@K, MRR, and latency quantitatively instead of relying on ad-hoc mocked tests.

---

## 4. Reference Client Application Strategy

In v1.0, maintaining a native Java Android app stalled before any HTTP integration was written. For v2.0, we should decide the highest-leverage showcase client(s):
- **Option A — Interactive Web App + Time-Travel Mobility Simulator** (e.g., mobile-viewport Uber-like PWA/Web UI with a live **"Simulate Clock / Day of Week / User Persona"** control bar + interactive map + live cluster inspector): Instant to run anywhere, dramatically easier to demo and test end-to-end.
- **Option B — Cross-Platform Mobile App** (Flutter / React Native / Kotlin Multiplatform): True mobile installability with real GPS.
- **Option C — Native Android (Kotlin + Jetpack Compose):** Modernized direct remake of `lapassion-app`.
- **Option D — Hybrid:** Web/PWA Mobility Demo + Developer Dashboard in Phase 1–2, optional native mobile client later via the exact same REST API contract.

---

## 5. Privacy, Security & Observability Baseline

- **Tenant Authentication:** API Key (hashed at rest, prefix-indexed) for server-to-server / app-key ingestion + scoped user tokens where client-direct calls are allowed.
- **Privacy (LGPD/GDPR):** Pseudonymous `external_user_id`, explicit user data deletion endpoint (`DELETE /v1/users/{external_user_id}`), configurable event retention TTL, and no raw PII required by the core recommendation engine.
- **Observability:** Structured JSON logs with request correlation IDs, `/healthz` & `/readyz` probes, and Prometheus/OpenTelemetry-compatible latency and acceptance-rate metrics.
