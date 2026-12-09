# Backend Stack Evaluation — Java + Quarkus vs. Alternatives (2026)

**Category:** Research  
**Date:** 2026-12-09  
**Decision Context:** Selecting the backend service, persistence, and clustering/recommendation runtime for **La Passion 2.0** (university extension project, non-commercial for now, generic multi-vertical RaaS, containerized, multi-tenant with dedicated company/user profiles, monorepo, developed in **VS Code**).

---

## 1. Requirements & Evaluation Criteria

Derived from the v1.0 audit ([01-legacy-v1-audit.md](./01-legacy-v1-audit.md)) and project alignment:
1. **Multi-Tenancy & Domain Robustness:** Native support for strict tenant/company isolation, dedicated user profiles, transactional integrity, and schema migrations.
2. **Container & Cost Efficiency:** Lean RAM/CPU footprint in Docker/OCI containers with zero proprietary managed-database lock-in (avoiding v1.0's GCP AlloyDB cost barrier).
3. **Clustering & Extensible ML Pipeline:** Must execute **Tier 0** (recency-weighted contextual frequency) and **Tier 1** (DBSCAN/HDBSCAN, K-Means, cyclical time features) cleanly and fast, while remaining open to **Tier 2+** advanced ML models later.
4. **VS Code Developer Experience (DX):** First-class LSP, live reload, debugging, and local container orchestration inside VS Code.
5. **Academic / Extension Maintainability:** Clean, strongly typed, well-documented architecture that is easy to present, test, and hand off or extend.

---

## 2. Deep Dive: Java 21/25 LTS + Quarkus 3.x LTS

### 2.1 Why Quarkus Fits La Passion 2.0 Exceptionally Well
- **Modern Cloud-Native Java ("Supersonic Subatomic Java"):**
  - **Quarkus 3.x LTS** (e.g., 3.40 LTS, supported into late 2027) runs cleanly on **Java 21 LTS** and **Java 25 LTS** with build-time dependency injection (`ArC`) and metadata optimization.
  - **Virtual Threads (Project Loom):** Routing blocking HTTP/JDBC handlers onto virtual threads (`@RunOnVirtualThread` / `quarkus.virtual-threads.enabled=true`) yields high concurrency with clean, readable imperative code—no reactive callback complexity needed.
  - **Container Footprint:** ~60–120 MB RAM and sub-second startup in standard JVM container mode (and ~25–40 MB with GraalVM native compilation when needed).
- **First-Class Multi-Tenancy ("Dedicated Company & User Profiles"):**
  - **Hibernate ORM with Panache** supports native **discriminator-based multi-tenancy (`@TenantId`)** as well as schema-per-tenant and database-per-tenant strategies out of the box—automatically enforcing `tenant_id` scoping on every query and mutation.
  - **Quarkiverse Multi-Tenancy** (`quarkus-multitenancy-http` + `orm`) cleanly resolves tenants from headers/API keys/paths into a request-scoped `TenantContext`.
  - **Flyway (`quarkus-flyway`)** guarantees deterministic, version-controlled SQL migrations (eliminating v1.0's missing `init.sql` issue).
- **Zero-Friction Local & VS Code DX:**
  - **Quarkus Tools for VS Code** (`redhat.vscode-quarkus`) + Red Hat Java Extension Pack deliver full IntelliSense, debugging, and live coding (`quarkus:dev` / `./mvnw quarkus:dev` or `./gradlew quarkusDev`) with automatic continuous testing.
  - **Quarkus Dev Services:** Automatically spins up isolated **PostgreSQL / PostGIS** containers on dev/test startup via Docker/Podman with zero manual connection-string setup.
  - **Built-in Dev UI (`/q/dev`) + SmallRye OpenAPI / Swagger UI:** Instant interactive API explorer—ideal for live extension-project demonstrations and contract verification.
- **PostgreSQL + PostGIS (Replacing GCP AlloyDB):**
  - `quarkus-jdbc-postgresql` + `quarkus-hibernate-orm-panache` + **Hibernate Spatial (JTS `Point`)** natively map WGS84 coordinates to PostGIS `GEOGRAPHY(Point, 4326)` columns with geodesic spatial indexing (`ST_DWithin`, `ST_Distance`), running free locally and cheaply on any commodity PostgreSQL host.

### 2.2 Addressing the Critical Question: Clustering & ML in Java/Quarkus
A common concern when picking Java over Python for a recommendation engine is: *"Can Java handle clustering and ML well?"*

**Answer: Yes—especially for La Passion's core spatio-temporal clustering tiers!**

| Intelligence Tier | Java / Quarkus Native Capability | Notes & Trade-offs |
| :--- | :--- | :--- |
| **Tier 0 (Recency-Weighted Temporal-Spatial Baseline)** | **Pure Java domain module** (zero external ML deps) | Deterministic, microsecond-level scoring, 100% unit-testable. |
| **Tier 1 (Unsupervised Clustering: DBSCAN, HDBSCAN, K-Means, X-Means, GMM)** | **SMILE (`smile-core`)** or **Oracle Tribuo** (pure JVM) | **SMILE** provides production-grade `KMeans`, `XMeans`, `GMeans`, `DBSCAN`, `HDBSCAN`, and `DENCLUE` in-process with high JVM throughput. **Tribuo** adds enterprise model provenance and `ClusteringEvaluator`. |
| **Tier 2+ (Future Advanced ML / Gradient Boosting / Embeddings)** | **ONNX Runtime (`onnxruntime` JVM)** or **optional Python ML sidecar** behind a hexagonal `ScoringEngine` interface | Models can be trained offline in Python notebooks and executed natively inside Quarkus via ONNX, or delegated to an external service without changing REST contracts. |

**Important Operational Caveat (JVM Mode vs. GraalVM Native Image):**
- Numerical and spatial libraries (SMILE, JTS/Hibernate Spatial) can require extra reflection/JNI metadata under GraalVM native compilation.
- **Recommendation:** Target **Quarkus JVM mode (Java 21/25 LTS + Virtual Threads)** in slim `eclipse-temurin:21-jre-alpine` / distroless containers. Startup is still `< 1–2s`, RAM stays lean (~80–120 MB), builds stay fast, and all clustering/spatial libraries work without native-image friction.

---

## 3. Comparative Matrix: Candidate Backend Stacks

| Criterion | **Java 21/25 + Quarkus 3.x LTS** | **Python 3.12+ + FastAPI** | **Kotlin + Quarkus / Ktor** | **Go (Chi/Echo) / Rust (Axum)** |
| :--- | :---: | :---: | :---: | :---: |
| **Multi-Tenancy & Enterprise Structure** | **Excellent** (`@TenantId`, Flyway, CDI, Panache) | Moderate (manual middleware + SQLAlchemy filters) | Strong (on Quarkus) / Manual (on Ktor) | Manual plumbing |
| **Container Footprint & Concurrency** | **Very Good** (Virtual Threads, ~80–120 MB JVM) | Moderate (multi-worker RAM multiplies; GIL limits CPU-bound clustering) | Very Good (JVM) | **Best** (~15–40 MB static binary) |
| **Tier 0 & Tier 1 Clustering (DBSCAN/HDBSCAN/K-Means)** | **Strong** (SMILE / Tribuo in-process, fast JVM math) | **Best** (`scikit-learn`, `hdbscan`, `numpy`) | Strong (JVM libraries) | Limited mature HDBSCAN/ML crates/packages |
| **Future Tier 2+ ML Extensibility** | **Strong** (ONNX Runtime JVM or optional sidecar) | **Best** (native PyTorch/LightGBM/sklearn) | Strong (ONNX / sidecar) | Good via ONNX / sidecar |
| **VS Code Developer Experience** | **Excellent** (official Red Hat Quarkus + Java packs, Dev Services, live coding) | **Excellent** (Pylance, pytest, ruff) | **Weak / Alpha** (Kotlin VS Code extension lags IntelliJ) | **Excellent** (gopls / rust-analyzer) |
| **OpenAPI & Contract-First Tooling** | **Excellent** (SmallRye OpenAPI + Swagger UI built-in) | **Excellent** (Pydantic v2 + FastAPI auto-OpenAPI) | Good | Moderate (extra codegen/annotations) |
| **Academic / Extension Showcase Appeal** | **Very High** (modern cloud-native enterprise architecture + clean OOP/Hexagonal core) | High (familiar data science stack) | Moderate (IDE lock-in hurts contributor onboarding) | High (systems appeal, steeper curve for contributors) |

---

## 4. Recommendation

**Adopt Java 21 LTS (or 25 LTS) + Quarkus 3.x LTS (JVM mode with Virtual Threads) + PostgreSQL 16/17 + PostGIS + Flyway + SMILE (`smile-core`)**, organized as a **Clean / Hexagonal multi-module backend** inside the monorepo:
- **`core-domain` (Pure Java, zero Quarkus/JPA imports):** Domain entities, cyclical time feature extraction, Haversine/spatial grouping, SMILE clustering adapters, cold-start ladder, synthetic routine simulator, and offline evaluation harness (`HR@K`, `MRR`, `NDCG@K`).
- **`api-service` (Quarkus):** REST `/v1` controllers, SmallRye OpenAPI, tenant API key security, Hibernate Panache + PostGIS persistence, Flyway migrations, Quarkus Dev Services, and observability (`/q/health`, `/q/metrics`).

**Why this beats Python/FastAPI for La Passion 2.0:**
1. Validates the intuition that a multi-tenant, containerized RaaS platform benefits hugely from **Quarkus's built-in multi-tenancy, strict typing, Virtual Threads, Dev Services, and low operational cost**.
2. Avoids microservice sprawl in the extension-project MVP by running **Tier 0 & Tier 1 clustering natively inside the JVM** via SMILE/pure Java—fast, deterministic, and single-container deployable.
3. Preserves a clean **extensibility boundary (`ScoringEngine` port)** so future contributors can drop in **ONNX Runtime** or a Python ML worker seamlessly when advanced deep/GBDT models become justified.

---

## 5. References
- Quarkus Official Documentation (3.x LTS, Virtual Threads, Dev Services, Hibernate ORM Panache & Multi-Tenancy): `https://quarkus.io/guides/`
- SMILE (Statistical Machine Intelligence and Learning Engine — `smile.clustering`): `https://haifengl.github.io/clustering.html`
- Oracle Tribuo (Java ML with Model Provenance & Clustering Evaluation): `https://tribuo.org/`
- PostGIS & Hibernate Spatial Documentation: `https://postgis.net/`
