# Extension Presentation Kit, Extensibility & Partner Onboarding Guide

**Category:** Architecture & Developer Guide (`M5.3` Deliverable)  
**Status:** Active (`v1.0.0`)  
**Last Updated:** 2026-12-09  
**Contracts:** [openapi-v1.yaml](../../contracts/openapi/openapi-v1.yaml), [domain-and-event-contract-draft.md](../contracts/domain-and-event-contract-draft.md), [scoring-engine-port-contract.md](../contracts/scoring-engine-port-contract.md)

---

## 1. 5-Minute External Application Onboarding (Tenant RaaS Integration)

Any university project team, partner startup, or student application can consume **La Passion 2.0** as a multi-tenant **Recommendation-as-a-Service (RaaS)** without modifying a single line of backend or client source code.

### Step 1 — Start the Self-Contained Demo Stack (`< 60 s`)
```bash
make up-demo
```
This boots three lean containers (`postgis`, `lp-api`, `pwa`), runs Flyway migrations, seeds three isolated verticals (`demo-mobility`, `demo-delivery`, `demo-wellness`), and exposes:
- **Interactive Wasm PWA:** `http://localhost:8088/`
- **Swagger UI & OpenAPI 3.1:** `http://localhost:8088/q/swagger-ui`
- **Prometheus Metrics:** `http://localhost:8088/q/metrics`

### Step 2 — Provision a Tenant & Hashed API Key
Generate a raw secret key (`lp_<env>_<prefix>_<secret>`), compute its SHA-256 hex digest, and insert one tenant row + key hash into PostgreSQL (`tenants` and `tenant_api_keys`):

```bash
python3 - <<'PY'
import hashlib, uuid
raw_key = "lp_ext_campus_secret_2026"
print("tenant_id:", uuid.uuid4())
print("key_hash :", hashlib.sha256(raw_key.encode()).hexdigest())
PY
```

### Step 3 — Upsert Catalog Items (`POST /v1/items`)
```bash
curl -X POST http://localhost:8088/v1/items \
  -H "X-API-Key: lp_demo_mob_key_2026" \
  -H "Content-Type: application/json" \
  -d '{
    "external_item_id": "campus-library",
    "name": "Biblioteca Central UFAM",
    "category": "study",
    "location": { "lat": -3.09020, "lon": -59.96380 }
  }'
```

### Step 4 — Ingest Behavioral Events (`POST /v1/events`)
Pass pseudonymous `external_user_id` values alongside an `idempotency_key` (guarantees safe retries from mobile offline queues):

```bash
curl -X POST http://localhost:8088/v1/events \
  -H "X-API-Key: lp_demo_mob_key_2026" \
  -H "Content-Type: application/json" \
  -d '{
    "idempotency_key": "ext-evt-001",
    "external_user_id": "student_01",
    "event_type": "destination_selected",
    "item": {
      "external_item_id": "campus-library",
      "name": "Biblioteca Central UFAM",
      "category": "study",
      "location": { "lat": -3.09020, "lon": -59.96380 }
    },
    "context": {
      "occurred_at": "2026-12-09T18:00:00Z",
      "timezone": "America/Manaus",
      "channel": "rides"
    }
  }'
```

### Step 5 — Query Contextual Rankings & Close the Loop (`POST /v1/recommendations/query` & `/v1/feedback`)
```bash
curl -X POST http://localhost:8088/v1/recommendations/query \
  -H "X-API-Key: lp_demo_mob_key_2026" \
  -H "Content-Type: application/json" \
  -d '{
    "external_user_id": "student_01",
    "top_k": 5,
    "context": { "occurred_at": "2026-12-10T18:05:00Z", "timezone": "America/Manaus" }
  }'
```
Then report `accepted` or `dismissed` back to `POST /v1/feedback` and inspect real-time acceptance rates at `GET /v1/metrics/summary`. Erase all user data at any time via `DELETE /v1/users/{external_user_id}` (`204 No Content`, LGPD-compliant).

---

## 2. Adding a New `ScoringEngine` Module (e.g., ONNX Runtime / External Sidecar)

Because `lp-domain` and `lp-engine-api` are 100% framework-agnostic Java modules (`ADR-003`), introducing a new ranking algorithm requires zero changes to persistence schemas, HTTP controllers, or Flutter clients:

1. **Create a Maven Module (`backend/lp-engine-<name>`):** Depend strictly on `lp-domain` and `lp-engine-api` (plus your inference library, e.g., `com.microsoft.onnxruntime:onnxruntime`). Never import Quarkus, JPA, or HTTP classes.
2. **Implement `ScoringEngine` (and optionally `ClusteringProvider`):**
   - Call `EngineSnapshotValidator.verifyTenantIsolation(query, userSnapshot, tenantSnapshot)` as the first guard.
   - Delegate sparse users (`events < minClusterPoints`) to `ColdStartLadder.scoreSparseOrFallback(...)`.
   - Clamp all output scores to `[0.0, 1.0]` and provide human-readable `reason_codes`.
3. **Pass the Contract Test Suite:** Subclass `ScoringEngineContractTest` from `lp-engine-api` (`test-jar`) to automatically verify cold-start safety, `topK` bounds, `[0, 1]` scores, and cross-tenant isolation rejection.
4. **Register in `lp-api` (`EngineProducer`):** Wire the new implementation behind a `lapassion.engine.provider=<name>` branch inside `ResilientScoringEngine` + `FeedbackAdjuster`, keeping `BaselineScoringEngine` active as an automatic fallback shim.
5. **Benchmark Chronologically:** Add the engine to `lp-simulator`'s `BenchmarkCli` and compare `HR@1`, `MRR`, `NDCG@5`, and `p95` latency against `baseline-v1` and `smile-st-cluster-v1`.

---

## 3. Evolution Report: La Passion `1.0` vs. `2.0` (`v1.0.0`)

| Technical & Academic Dimension | Legacy `La Passion 1.0` (2025) | `La Passion 2.0` (`v1.0.0`, 2026) |
| :--- | :--- | :--- |
| **Architecture & Decoupling** | Unfinished multi-repo Java/Android prototype lacking shared contracts | Componentized Hexagonal Monorepo; OpenAPI 3.1 `/v1` firewall + pure-Java `ScoringEngine` SPI |
| **Multi-Tenancy & Privacy (LGPD)** | Single global table (`tb_users`), plain credentials, no erasure path | Hibernate `@TenantId` UUID row isolation, SHA-256 `X-API-Key` auth, `DELETE /v1/users/{id}` cascading erasure |
| **Spatio-Temporal Modeling** | Integer coordinates (`int`), unanchored local hours without timezone | WGS84 `float64` (`PostGIS` `GEOGRAPHY(Point, 4326)`), cyclical 5D `sin/cos` local time, `14d` exponential decay |
| **Recommendation Intelligence** | ~63% ad-hoc mock experiment without reproducible evaluation | Deterministic **SMILE DBSCAN** spatial (`150 m`) + temporal clustering + `FeedbackAdjuster` cooldown (`0.10x`), **88.75% HR@1 / 0.9215 MRR** online |
| **Latency & Profile Caching** | Unmeasured / uncached blocking queries | Bounded **Caffeine** caches yielding **p50 = 4.76 ms / p95 = 6.12 ms** HTTP E2E over Nginx + Quarkus (`< 100 ms` SLA) |
| **Client & Extension Demo UX** | Incomplete native Android UI without browser preview | Unified **Flutter** codebase targeting **Web/Wasm PWA** (`Time-Travel Lab` + `flutter_map` + multi-vertical switcher) and **Android/iOS** (`geolocator` GPS + `SharedPreferences` idempotent offline outbox) |
| **Cloud / Operations Budget** | GCP **AlloyDB** (unsustainable cost once university trial credits expired) | Vendor-neutral **PostGIS (32.6 MiB) + Quarkus JVM (244.5 MiB) + Nginx (13.4 MiB)** = **290.4 MiB RAM** total (`< 350 MiB` budget) |
