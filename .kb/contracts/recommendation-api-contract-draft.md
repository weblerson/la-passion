# Recommendation Service REST API Contract

**Status:** Active (`v1.1.0` — Additive Multi-Tenant Control Plane & ML Model Lifecycle Extension)  
**Version:** 1.1.0  
**Last Updated:** 2026-12-09  
**Related ADRs:** [ADR-002](../architecture/adr/ADR-002-tech-stack.md), [ADR-003](../architecture/adr/ADR-003-componentized-hexagonal-and-change-isolation.md), [ADR-004](../architecture/adr/ADR-004-two-speed-ml-and-onnx-model-registry.md), [ADR-005](../architecture/adr/ADR-005-google-cloud-serverless-and-dual-mode.md)  
**Related Contracts:** [domain-and-event-contract-draft.md](./domain-and-event-contract-draft.md), [componentization-and-change-protocol.md](./componentization-and-change-protocol.md)

This contract defines the HTTP/JSON interface for **La Passion 2.0** (`/v1`, materialized as `contracts/openapi/openapi-v1.yaml` in `M0.2`), acting as the **decoupling firewall** between the Quarkus backend (`backend/lp-api`) and the unified Flutter PWA/Mobile client (`apps/client`) as well as third-party tenant applications.

---

## 1. Transport, Versioning & Authentication Conventions

- **Base Path:** `/v1` (operational probes exposed at `/healthz`, `/readyz`, and Quarkus standard `/q/health/*`, `/q/openapi`, `/q/swagger-ui` in dev/demo profiles)
- **Content Type:** `application/json; charset=utf-8`
- **Timestamps:** ISO-8601 UTC with `Z` or explicit offset (e.g., `2026-12-09T11:30:00Z`).
- **Authentication:**
  - **Tenant Data & Tenant Config Plane (`/v1/*`):** Tenant-scoped API key passed via `X-API-Key: lp_<env>_<prefix>_<secret>` (with `Authorization: Bearer <key>` accepted as an alias), resolved once at the HTTP filter boundary into the request-scoped `TenantContext` (`@TenantId`).
  - **Platform Admin Plane (`/v1/admin/*`):** Master administrative token passed via `X-Admin-Key` (backed by Secret Manager in Google Cloud Production; pre-configured demo key in local `make up-demo`), used exclusively to provision/list tenants and issue or rotate tenant API keys.
- **Correlation:** Clients may send `X-Request-Id`; server always echoes `X-Request-Id` in responses and structured logs.
- **Pagination:** All list endpoints support `limit`/`offset` (and optional `cursor`) pagination (default `limit = 50`, max `limit = 200`); full-table unpaginated dumps are forbidden.

---

## 2. Endpoint Inventory (Draft `/v1`)

| Endpoint | Method | Purpose | Success Status |
| :--- | :---: | :--- | :---: |
| `/healthz` | `GET` | Liveness probe (unauthenticated, no DB query). | `200 OK` |
| `/readyz` | `GET` | Readiness probe verifying DB/engine connectivity. | `200 OK` / `503` |
| `/v1/users` | `POST` / `GET` | Upsert or list tenant-scoped `EndUser`s (paginated). | `200` / `201` |
| `/v1/users/{external_user_id}` | `GET` / `DELETE` | Fetch user profile summary or erase user data (LGPD/GDPR). | `200` / `204` |
| `/v1/items` | `POST` / `GET` | Upsert or list tenant `CatalogItem`s (places, products, actions). | `200` / `201` |
| `/v1/events` | `POST` | Ingest a single `BehavioralEvent` (idempotent). | `201` / `200` |
| `/v1/events/batch` | `POST` | Ingest up to `500` historical/buffered events atomically or with per-item status. | `200` / `201` |
| `/v1/recommendations/query` | `POST` | Compute ranked top-$K$ contextual recommendations in real time. | `200 OK` |
| `/v1/feedback` | `POST` | Record `impression`, `accepted`, `dismissed`, or `overridden` outcome. | `201 Created` |
| `/v1/metrics/summary` | `GET` | Read tenant-scoped online acceptance (`@1`/`@K`), fallback, cache hit, and latency summary (`?window_hours=24`). | `200 OK` |
| `/v1/users/{external_user_id}/clusters` | `GET` | Inspect discovered behavioral/temporal clusters & online learned profile summary. | `200 OK` |
| `/v1/tenant/config` | `GET` / `PUT` | Read or update the calling tenant's `TenantConfig` (spatial policy, weights, decay, exploration, engine tier). | `200 OK` |
| `/v1/tenant/models` | `GET` | List trained `.onnx` model versions, active champion status, holdout metrics, and feature importances for the calling tenant. | `200 OK` |
| `/v1/tenant/models/train` | `POST` | Trigger an asynchronous `.onnx` model training job (`lp-ml-trainer` local worker or GCP Cloud Run Job) for the calling tenant. | `202 Accepted` |
| `/v1/admin/tenants` | `POST` / `GET` | Provision a new tenant (with initial `TenantConfig` + raw `X-API-Key` returned once) or list registered tenants (`X-Admin-Key`). | `201` / `200` |
| `/v1/admin/tenants/{tenant_id}/keys` | `POST` | Issue/rotate a hashed API key for an existing tenant (`X-Admin-Key`). | `201 Created` |
| `/v1/demo/reset` | `POST` | Reset ephemeral events/learned weights on a `is_sandbox = true` demo tenant (`403 Forbidden` on non-sandbox production tenants). | `200 OK` |

---

## 3. Core Payload Examples (Mobility Showcase)

### 3.1 Ingest Behavioral Event — `POST /v1/events`

**Request:**
```json
{
  "idempotency_key": "evt_20261209_0732_u42",
  "external_user_id": "user_42",
  "event_type": "destination_selected",
  "item": {
    "external_item_id": "place_fmm_manaus",
    "name": "Fundação Matias Machline",
    "subtitle": "Av. Ministro Mário Andreazza, 916 - Distrito Industrial",
    "category": "education",
    "location": { "lat": -3.13421, "lon": -59.97942 }
  },
  "context": {
    "occurred_at": "2026-12-09T11:32:00Z",
    "timezone": "America/Manaus",
    "origin": { "lat": -3.09145, "lon": -60.02310 },
    "channel": "rides"
  }
}
```

**Response (`201 Created`):**
```json
{
  "event_id": "0193f4b2-7b4d-7c01-a111-123456789abc",
  "item_id": "0193f4b2-7b4d-7c02-b222-abcdef012345",
  "deduplicated": false,
  "accepted_at": "2026-12-09T11:32:01Z"
}
```

### 3.2 Query Contextual Recommendations — `POST /v1/recommendations/query`

Using `POST` for contextual queries allows structured geo/time/custom context payloads without URL length limits or leaking coordinates into proxy access logs.

**Request:**
```json
{
  "external_user_id": "user_42",
  "top_k": 5,
  "context": {
    "occurred_at": "2026-12-10T11:25:00Z",
    "timezone": "America/Manaus",
    "origin": { "lat": -3.09150, "lon": -60.02305 },
    "channel": "rides"
  }
}
```

**Response (`200 OK`):**
```json
{
  "recommendation_id": "0193fa01-3310-7d10-9f00-001122334455",
  "strategy": "personalized_cluster",
  "model_version": "st-cluster-v1",
  "latency_ms": 14,
  "recommendations": [
    {
      "rank": 1,
      "item_id": "0193f4b2-7b4d-7c02-b222-abcdef012345",
      "external_item_id": "place_fmm_manaus",
      "name": "Fundação Matias Machline",
      "subtitle": "Av. Ministro Mário Andreazza, 916 - Distrito Industrial",
      "category": "education",
      "location": { "lat": -3.13421, "lon": -59.97942 },
      "score": 0.91,
      "confidence": "high",
      "reason_codes": ["weekday_morning_routine", "origin_match"]
    },
    {
      "rank": 2,
      "item_id": "0193f4b2-7b4d-7c09-c333-fedcba987654",
      "external_item_id": "place_studio5",
      "name": "Studio 5 Shopping e Convenções",
      "subtitle": "Av. Rodrigo Otávio, 3555 - Distrito Industrial",
      "category": "shopping",
      "location": { "lat": -3.12801, "lon": -59.98255 },
      "score": 0.34,
      "confidence": "medium",
      "reason_codes": ["recent_destination"]
    }
  ]
}
```

### 3.3 Record Recommendation Feedback — `POST /v1/feedback`

**Request:**
```json
{
  "recommendation_id": "0193fa01-3310-7d10-9f00-001122334455",
  "external_user_id": "user_42",
  "item_id": "0193f4b2-7b4d-7c02-b222-abcdef012345",
  "rank_position": 1,
  "outcome": "accepted",
  "occurred_at": "2026-12-10T11:25:12Z"
}
```

### 3.4 Online Metrics Summary — `GET /v1/metrics/summary?window_hours=24`

**Response (`200 OK`):**
```json
{
  "window_hours": 24,
  "total_queries": 42,
  "impressions": 40,
  "accepted_count": 28,
  "dismissed_count": 4,
  "overridden_count": 8,
  "acceptance_rate_at_1": 0.55,
  "acceptance_rate_at_k": 0.70,
  "fallback_ratio": 0.05,
  "cache_hit_ratio": 0.88,
  "latency_p50_ms": 2.4,
  "latency_p95_ms": 6.1
}
```

---

## 4. Standard Error Envelope

All `4xx`/`5xx` API responses must follow a consistent machine-readable structure (RFC 9457 / Problem-compatible JSON):

```json
{
  "error": {
    "code": "INVALID_COORDINATES",
    "message": "Latitude must be between -90.0 and 90.0.",
    "request_id": "req_0193fa01",
    "details": [
      { "field": "item.location.lat", "issue": "value 120.5 out of range [-90, 90]" }
    ]
  }
}
```

Standard error codes include: `UNAUTHORIZED`, `FORBIDDEN`, `VALIDATION_ERROR`, `INVALID_COORDINATES`, `NOT_FOUND`, `CONFLICT`, `RATE_LIMITED`, and `INTERNAL_ERROR`.
