# System Architecture Overview — La Passion 2.0

**Category:** Architecture  
**Status:** Accepted (Componentized Hexagonal Monorepo — Quarkus + PostGIS + SMILE/ONNX + Python ML Trainer + Flutter + Google Cloud)  
**Last Updated:** 2026-12-09 *(Rev. 3 — `v2.0.0` Two-Speed ML & Google Cloud Topology Added via `ADR-004` & `ADR-005`)*  

**La Passion 2.0** uses a **Componentized Hexagonal Monorepo Architecture** combining a multi-module **Java 21/25 + Quarkus 3.x LTS** backend, **PostgreSQL + PostGIS** persistence, in-process **SMILE** spatio-temporal clustering behind a pluggable SPI, and a unified **Flutter (Dart)** client compiling simultaneously to a **Web/Wasm Demonstration PWA** and **Native Cross-Platform Mobile Apps (Android & iOS)**.

---

## 1. Componentized Architecture & Decoupling Firewalls

```mermaid
flowchart TD
    subgraph Client["apps/client — Unified Flutter App (Web/Wasm PWA + Native Android/iOS)"]
        Design["core_design<br/>(Adaptive Shell, Theme, i18n)"]
        MobUI["feature_mobility<br/>(Uber-Like Destination UX + Map)"]
        SimUI["feature_simulator<br/>(Time-Travel Clock, Persona & Cluster Lab)"]
        VertUI["feature_verticals<br/>(Delivery / Retail / Routine Presets)"]
        GWPort["core_contracts: RecommendationGateway (Port)"]
        HttpGW["HttpRecommendationGateway<br/>(Live /v1 REST Client)"]
        MockGW["MockRecommendationGateway<br/>(Offline Contract Fixture)"]
    end

    subgraph Firewall["Contract Firewall"]
        OAS["contracts/openapi/openapi-v1.yaml<br/>(SemVer REST & Error Contract)"]
    end

    subgraph Backend["backend — Multi-Module Java 21/25 + Quarkus 3.x LTS"]
        API["lp-api (Quarkus REST /v1)<br/>(Auth Filter, Validation, OpenAPI, Health/Metrics)"]
        Dom["lp-domain (Pure Java)<br/>(Entities, GeoPoint, Cyclical Time & Decay Math)"]
        EngPort["lp-engine-api (Pure Java SPI)<br/>(ScoringEngine, ClusteringProvider, Repo Ports)"]
        BaseEng["lp-engine-baseline (Tier 0)<br/>(Deterministic Frequency & Cold-Start Ladder)"]
        SmileEng["lp-engine-smile (Tier 1)<br/>(SMILE DBSCAN/HDBSCAN/KMeans Adapter)"]
        Persist["lp-persistence (Adapter)<br/>(Hibernate Panache @TenantId + PostGIS + Flyway)"]
        SimCLI["lp-simulator (Standalone Harness)<br/>(Synthetic Personas & Chronological HR@K / MRR)"]
    end

    subgraph Infra["infra — Lean Container Runtime"]
        PG[("PostgreSQL 16/17 + PostGIS<br/>(Multi-Tenant Row Isolation + Spatial Index)")]
    end

    MobUI --> Design
    SimUI --> Design
    VertUI --> Design
    MobUI --> GWPort
    SimUI --> GWPort
    VertUI --> GWPort
    HttpGW -.->|"implements"| GWPort
    MockGW -.->|"implements"| GWPort
    HttpGW <-->|"JSON / HTTP"| OAS
    OAS <--> API

    API --> EngPort
    API --> Dom
    EngPort --> Dom
    BaseEng -.->|"implements"| EngPort
    SmileEng -.->|"implements"| EngPort
    Persist -.->|"implements Repo Ports"| EngPort
    Persist <--> PG
    SimCLI --> BaseEng
    SimCLI --> SmileEng
```

---

## 2. Target Monorepo Directory Structure

```text
la_passion/
├── AGENTS.md                                  # Mandatory LLM & contributor guardrails
├── README.md                                  # Synchronized root engineering portal
├── Makefile                                   # Unified developer & CI task shortcuts
├── .editorconfig                              # Cross-language formatting rules (Java/Dart/YAML)
├── .gitignore                                 # Clean workspace ignores
├── .githooks/                                 # Enforced local Git hooks (Conventional Commits & guards)
│   ├── commit-msg                             # Validates <type>(<scope>): <English imperative summary>
│   ├── pre-commit                             # Branch, secret, atomicity & .kb markdown link checks
│   └── pre-push                               # Pre-push master branch & integrity verification
├── .kb/                                       # Single Source of Truth knowledgebase & contracts
├── docs/
│   ├── La Passion.docx                        # Read-only legacy v1.0 baseline article
│   ├── article/
│   │   └── la-passion-2-artigo.md             # Living PT-BR academic paper (3-way synced to Google Docs)
│   └── diagrams/
│       ├── 01-componentized-architecture.drawio.svg
│       ├── 02-end-user-and-demo-flow.drawio.svg
│       └── 03-backend-service-and-clustering-flow.drawio.svg
├── contracts/
│   └── openapi/
│       └── openapi-v1.yaml                    # Canonical OpenAPI 3.1 contract firewall (M0+)
├── backend/                                   # Multi-module Maven workspace (./mvnw wrapper committed)
│   ├── pom.xml                                # Parent BOM (Java 21/25, Quarkus 3.x LTS, strict compiler flags)
│   ├── lp-domain/                             # Pure Java domain entities, invariants & spatio-temporal math
│   ├── lp-engine-api/                         # Pure Java Hexagonal Ports (ScoringEngine, Repositories)
│   ├── lp-engine-baseline/                    # Tier 0 zero-dependency contextual baseline & fallback engine
│   ├── lp-engine-smile/                       # Tier 1 SMILE DBSCAN/HDBSCAN/K-Means clustering adapter
│   ├── lp-engine-onnx/                        # Tier 2 ONNX Runtime JVM + OnlinePreferenceLearner (M7)
│   ├── lp-persistence/                        # Hibernate Panache @TenantId + PostGIS + Flyway migrations
│   ├── lp-api/                                # Quarkus HTTP /v1 deliverable, tenant control plane, metrics
│   └── lp-simulator/                          # Deterministic synthetic routine generator & HR@K/MRR benchmark CLI
├── ml/
│   └── lp-ml-trainer/                         # Python LightGBM/GBDT trainer -> .onnx + model_card.json (M7)
├── apps/
│   └── client/                                # Unified Flutter (Dart) app -> Web/Wasm PWA + Android/iOS
│       ├── pubspec.yaml
│       └── lib/
│           ├── core_contracts/                # DTOs, RecommendationGateway port, dynamic tenant/mode session
│           ├── core_design/                   # Theme, adaptive mobile/PWA layout, PT-BR/EN-US i18n
│           ├── feature_mobility/              # Flagship Uber-like destination recommendation module
│           ├── feature_simulator/             # Extension-project Time-Travel Clock & Cluster Inspector
│           ├── feature_verticals/             # Multi-vertical presets (Delivery, Retail, Routine)
│           └── feature_tenant_studio/         # Multi-Tenant Config Editor, ONNX Inspector & Demo/Prod Mode (M9)
└── infra/
    ├── docker-compose.yml                     # Local PostgreSQL + PostGIS dev services
    ├── docker-compose.prod.yml                # 1-command local full-stack Demo Mode (make up-demo)
    ├── nginx/                                 # Static Wasm PWA host (COOP/COEP headers) + /v1 proxy
    └── gcp/                                   # Google Cloud Terraform & FinOps gcloud scripts (M10)
```

---

## 3. Component Isolation & Dependency Matrix

To guarantee that modifying any single component never destabilizes or stalls unrelated milestones ([ADR-003](./adr/ADR-003-componentized-hexagonal-and-change-isolation.md)), compile-time dependencies are strictly one-way:

| Component | Allowed Internal Dependencies | Quarkus / DB Imports Allowed? | Replacement / Change Blast Radius |
| :--- | :--- | :---: | :--- |
| `lp-domain` | None (Java standard library only) | **Forbidden** | Governed by [domain-and-event-contract-draft.md](../contracts/domain-and-event-contract-draft.md) |
| `lp-engine-api` | `lp-domain` | **Forbidden** | Governed by [scoring-engine-port-contract.md](../contracts/scoring-engine-port-contract.md) |
| `lp-engine-baseline` | `lp-domain`, `lp-engine-api` | **Forbidden** | **Isolated:** Permanent fallback & contract test reference |
| `lp-engine-smile` | `lp-domain`, `lp-engine-api`, `smile-core` | **Forbidden** | **Isolated:** Tier 1 unsupervised clustering fallback |
| `lp-engine-onnx` *(M7)* | `lp-domain`, `lp-engine-api`, `onnxruntime` | **Forbidden** | **Isolated:** Tier 2 ONNX inference + pure-Java `OnlinePreferenceLearner` |
| `ml/lp-ml-trainer` *(M7)* | PostgreSQL read/registry + `.onnx` artifact output | Python 3.12 (`LightGBM`/`onnxmltools`) | **Isolated:** Ephemeral batch/Cloud Run Job trainer; communicates strictly via `.onnx` + `tenant_models` |
| `lp-persistence` | `lp-domain`, `lp-engine-api` | Hibernate / PostGIS / Flyway | **Isolated:** Schema/index tuning invisible to engines and client |
| `lp-api` | `lp-domain`, `lp-engine-api` *(wires adapters via CDI)* | Quarkus REST / Security / OpenAPI | Bound to `contracts/openapi/openapi-v1.yaml` |
| `lp-simulator` | `lp-domain`, `lp-engine-api`, `lp-engine-*` | **Forbidden** | **Isolated:** Offline benchmark harness runs headless in seconds |
| `apps/client` | `contracts/openapi/openapi-v1.yaml` *(schema sync only)* | **Forbidden** (100% Dart/Flutter) | **Isolated:** Runs live against `lp-api` OR offline against `MockRecommendationGateway` |
