# ADR-002: Technology Stack — Quarkus (Java), PostgreSQL/PostGIS, SMILE & Unified Flutter Client

- **Status:** `Accepted`
- **Date:** 2026-12-09
- **Decision Makers:** Project Founder & Architecture
- **Related Research:** [01-legacy-v1-audit.md](../../research/01-legacy-v1-audit.md), [03-backend-stack-evaluation-2026.md](../../research/03-backend-stack-evaluation-2026.md), [04-client-stack-flutter-vs-compose-vscode.md](../../research/04-client-stack-flutter-vs-compose-vscode.md)
- **Related Contracts:** [coding-standards.md](../../contracts/coding-standards.md), [scoring-engine-port-contract.md](../../contracts/scoring-engine-port-contract.md)

---

## Context & Problem Statement
**La Passion 2.0** is being engineered as a functional, extensible university extension project (*projeto de extensão*) delivering a generic, multi-vertical **Recommendation-as-a-Service (RaaS)** platform paired with an interactive demonstration **PWA** and a **cross-platform native mobile app** (strictly without React or JavaScript authoring), developed inside **VS Code** in a **single monorepo**.

We needed to select a backend, persistence, clustering/ML, and client stack that:
1. Supports strict multi-tenancy (dedicated company/tenant and end-user profiles) and clean containerization;
2. Avoids the cloud-cost unsustainability of v1.0's GCP AlloyDB deployment;
3. Executes spatio-temporal behavioral clustering fast and deterministically while remaining extensible to advanced ML models;
4. Provides a Tier-1 developer experience inside **VS Code** across both backend and client.

## Options Considered
1. **Option A (Selected):** Monorepo with **Java 21/25 LTS + Quarkus 3.x LTS** (JVM mode + Virtual Threads, Maven Wrapper `./mvnw`), **PostgreSQL 16/17 + PostGIS + Flyway**, **SMILE (`smile-core`)** behind a hexagonal `ScoringEngine` port, and a unified **Flutter (Dart)** client targeting **Web/Wasm PWA + Android + iOS**.
2. **Option B:** Python 3.12+ + FastAPI + SQLAlchemy + `scikit-learn` + Flutter client. Strong for ad-hoc ML notebooks, but weaker built-in multi-tenancy (`@TenantId`), higher multi-worker container RAM overhead, and less structural compile-time enforcement.
3. **Option C:** Quarkus backend + **Kotlin Multiplatform / Compose Multiplatform** client. Rejected because Kotlin/CMP tooling in VS Code remains Alpha-grade (no native `@Preview`, manual Gradle source-set friction, weaker mobile hot-reload wiring in VS Code compared to IntelliJ/Android Studio).

## Decision
Adopt **Option A**:
- **Repository Topology:** Single monorepo (`la_passion`).
- **Backend (`backend/`):** **Java 21+ LTS + Quarkus 3.x LTS** running in JVM mode with Project Loom Virtual Threads (`quarkus.virtual-threads.enabled=true`), managed via multi-module Maven (`./mvnw` committed so no global Maven install is required).
- **Multi-Tenancy & Persistence:** **PostgreSQL 16/17 + PostGIS** mapped via Hibernate ORM Panache (`@TenantId` discriminator isolation) + Hibernate Spatial (JTS WGS84 `GEOGRAPHY(Point, 4326)`) + **Flyway** forward-only SQL migrations + **Quarkus Dev Services** for zero-config local/test containers.
- **Clustering & Intelligence:** Pure-Java **Tier 0** baseline + **SMILE (`smile-core`)** in-process **Tier 1** unsupervised clustering (`DBSCAN`, `HDBSCAN`, `KMeans`) encapsulated behind a framework-agnostic `ScoringEngine` SPI (preserving drop-in extensibility for **ONNX Runtime JVM** or external ML sidecars in Tier 2+).
- **Unified Client (`apps/client/`):** **Flutter (Dart)** single codebase compiling to **Web/Wasm PWA** (`flutter build web --wasm` with automatic Safari/WebKit fallback) for zero-install browser/QR-code demonstrations and time-travel simulation, and **Native ARM Mobile Apps** (Android & iOS) with zero React/JavaScript authoring.

## Consequences
### Positive
- **First-class VS Code DX** across the entire monorepo (`redhat.vscode-quarkus` + `vscjava.vscode-java-pack` on backend; `Dart-Code.flutter` with sub-second Stateful Hot Reload and embedded Widget Inspector on client).
- **Single-codebase client leverage:** 90–95%+ shared Dart code delivers both the interactive presentation PWA and the native cross-platform mobile application.
- **Lean, vendor-neutral operations:** Standard PostgreSQL + PostGIS + JVM Quarkus containers run locally for free and deploy on low-cost VPS/university infrastructure within `< 350 MB` total stack RAM.
- **Single-runtime simplicity in MVP:** In-process SMILE clustering eliminates inter-container RPC overhead while keeping ML extensible via the `ScoringEngine` port.

### Negative / Trade-offs & Mitigations
- **JVM vs. GraalVM Native Image:** Numerical/spatial libraries (SMILE, JTS) require reflection tuning under GraalVM native builds. *Mitigation:* Standardize on **Quarkus JVM mode (Java 21/25 + Virtual Threads)** by default (~80–120 MB RAM, `< 2 s` startup), treating GraalVM native compilation as an optional future optimization.
- **Flutter Web Canvas Bundle & Interop:** Flutter Web renders to `<canvas>` (no SEO) and requires Wasm-safe dependencies. *Mitigation:* SEO is irrelevant for an interactive demo/simulator PWA; enforce zero `dart:html` imports (`package:web` / Wasm-compatible packages only) in CI.
