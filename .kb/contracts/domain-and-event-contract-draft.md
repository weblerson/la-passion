# Domain Entities & Behavioral Event Contract

**Status:** Active (`v1.1.0` — Additive Extension for `v2.0.0` Configurable Multi-Tenancy & Two-Speed ML)  
**Version:** 1.1.0  
**Last Updated:** 2026-12-09  
**Related ADRs:** [ADR-002](../architecture/adr/ADR-002-tech-stack.md), [ADR-003](../architecture/adr/ADR-003-componentized-hexagonal-and-change-isolation.md), [ADR-004](../architecture/adr/ADR-004-two-speed-ml-and-onnx-model-registry.md), [ADR-005](../architecture/adr/ADR-005-google-cloud-serverless-and-dual-mode.md)

This contract specifies the canonical multi-tenant domain entities (`backend/lp-domain`), spatio-temporal context representation, and data integrity invariants (`backend/lp-persistence` via Hibernate Panache `@TenantId` + PostGIS) for **La Passion 2.0**, resolving the data-modeling limitations of v1.0 (`tb_users` / integer `tb_location`).

---

## 1. Core Domain Entities

### 1.1 `Tenant`
Represents an integrating client application (e.g., `"lapassion-mobility-demo"`, `"acme-delivery"`).

| Field | Type | Constraints / Semantics |
| :--- | :--- | :--- |
| `tenant_id` | `UUID` | Primary immutable identifier. |
| `slug` | `string` | Unique lowercase kebab-case identifier (`3..64` chars). |
| `name` | `string` | Human-readable application name. |
| `vertical` | `enum` | `mobility \| food_delivery \| retail \| healthcare \| generic`. |
| `status` | `enum` | `active \| suspended`. |
| `retention_days` | `integer` | Configurable behavioral event retention window (default `365`, min `7`). |
| `is_sandbox` | `boolean` | `true` for Demo Mode showcase/playground tenants (`Time-Travel` & `POST /v1/demo/reset` allowed); `false` for Cloud Production tenants. |
| `created_at` | `datetime (UTC)` | ISO-8601 UTC creation timestamp. |

### 1.1b `TenantConfig` (`v1.1.0` — Per-Tenant Engine & Learning Configuration)
Dedicated per-tenant policy controlling engine selection, spatial handling, scoring weights, and learning dynamics (`tenant_configs` table):

| Field | Type | Constraints / Semantics |
| :--- | :--- | :--- |
| `tenant_id` | `UUID` | Primary key & foreign key to `Tenant` (`1:1`). |
| `engine_tier` | `enum` | `onnx_learning \| smile \| baseline` (defaults to `onnx_learning` with automatic fallback ladder). |
| `spatial_policy` | `enum` | `STRICT_GEODESIC` (cluster radius `50..1000 m`), `DELIVERY_ZONE` (max radius `1000..25000 m`), or `NON_SPATIAL` (ignores GPS; pure temporal/sequential/category affinity). |
| `spatial_radius_meters` | `float64` | Geodesic radius parameter interpreted by `spatial_policy` (default `150.0`, range `[25.0, 50000.0]`). |
| `temporal_weight` | `float64` | Relative weight `[0.0, 1.0]` on cyclical local time alignment. |
| `spatial_weight` | `float64` | Relative weight `[0.0, 1.0]` on origin-destination / proximity affinity (`0.0` when `NON_SPATIAL`). |
| `sequence_weight` | `float64` | Relative weight `[0.0, 1.0]` on sequential item transition & category momentum. |
| `popularity_weight` | `float64` | Relative weight `[0.0, 1.0]` on cohort/tenant contextual prior. |
| `half_life_days` | `float64` | Exponential memory decay half-life in days (`[1.0, 90.0]`, default `14.0`). |
| `exploration_alpha` | `float64` | Online bandit exploration bonus `[0.0, 1.0]` (`0.0` conservative, `1.0` highly exploratory). |
| `min_events_for_personalization` | `integer` | Minimum user history before leaving cold-start ladder (`[1, 50]`, default `2`). |
| `dismiss_cooldown_hours` | `float64` | Temporary penalty window on explicitly dismissed items (`[0.5, 168.0]`, default `6.0`). |
| `cold_start_strategy` | `enum` | `COHORT_TIME_WINDOW \| TENANT_POPULAR \| EXPLORATORY_DIVERSE`. |
| `updated_at` | `datetime (UTC)` | ISO-8601 UTC last configuration change timestamp. |

### 1.2 `EndUser`
Represents a pseudonymous end user scoped strictly to one `Tenant`.

| Field | Type | Constraints / Semantics |
| :--- | :--- | :--- |
| `user_id` | `UUID` | Internal La Passion identifier. |
| `tenant_id` | `UUID` | Owning tenant (composite unique constraint with `external_user_id`). |
| `external_user_id` | `string` | Caller-supplied pseudonymous user ID (`1..128` chars; avoid raw email/CPF). |
| `display_label` | `string?` | Optional non-PII label for demo/sandbox environments. |
| `default_timezone` | `string?` | Optional IANA timezone (e.g., `America/Manaus`). |
| `created_at` | `datetime (UTC)` | ISO-8601 UTC timestamp. |

### 1.3 `CatalogItem` (Recommendable Target / Destination)
Represents an entity that can be interacted with and recommended—generalizing v1.0's raw coordinates into a rich, vertical-agnostic target.

| Field | Type | Constraints / Semantics |
| :--- | :--- | :--- |
| `item_id` | `UUID` | Internal La Passion identifier. |
| `tenant_id` | `UUID` | Owning tenant. |
| `external_item_id` | `string?` | Optional caller-managed stable ID (e.g., place ID, SKU, restaurant ID). |
| `name` | `string` | Human-readable title (e.g., `"Fundação Matias Machline"`). |
| `subtitle` | `string?` | Secondary display line (e.g., street address or category subtitle). |
| `category` | `string?` | Domain category (e.g., `education`, `shopping`, `work`, `home`, `restaurant`). |
| `location` | `GeoPoint?` | Optional WGS84 coordinates (`lat: float64`, `lon: float64`). Required when `vertical = mobility`. |
| `attributes` | `map<string, any>` | Bounded JSON metadata (max `4 KB`) for tenant-specific fields. |

### 1.4 `GeoPoint` (WGS84 Coordinate Value Object)
Fixes v1.0's critical `lat: int, lon: int` defect:
- `lat`: `float64`, strictly within `[-90.0, 90.0]` (finite, non-NaN).
- `lon`: `float64`, strictly within `[-180.0, 180.0]` (finite, non-NaN).

### 1.5 `RequestContext` (Temporal & Situational Context)
Attached to both `BehavioralEvent` (historical) and recommendation queries (live):

| Field | Type | Constraints / Semantics |
| :--- | :--- | :--- |
| `occurred_at` | `datetime (UTC)` | ISO-8601 UTC timestamp (defaults to server UTC `now()` if omitted on ingestion/query). |
| `timezone` | `string?` | Optional IANA timezone (e.g., `America/Manaus`, `UTC`); falls back to `EndUser.default_timezone` or `utc_offset_minutes`. |
| `utc_offset_minutes` | `integer?` | Optional explicit offset (`-720..+840`) when IANA timezone is unavailable. |
| `origin` | `GeoPoint?` | Optional user origin coordinates at the time of action/query (key signal for mobility). |
| `channel` | `string?` | Optional app surface or tab (e.g., `"rides"`, `"orders"`, `"home_feed"`). |
| `extra` | `map<string, any>` | Optional bounded context attributes (e.g., `weather`, `device_type`, max `2 KB`). |

### 1.6 `BehavioralEvent`
Immutable record of a user interacting with a target under a given context.

| Field | Type | Constraints / Semantics |
| :--- | :--- | :--- |
| `event_id` | `UUID` | Server-generated immutable identifier. |
| `tenant_id` | `UUID` | Owning tenant. |
| `external_user_id` | `string` | Acting end user (auto-provisioned or validated per tenant policy). |
| `idempotency_key` | `string?` | Optional client deduplication token (`<= 128` chars, unique per tenant). |
| `event_type` | `enum` | `destination_selected \| trip_completed \| item_viewed \| item_purchased \| action_triggered`. |
| `item_ref` | `ItemRef` | Either an existing `item_id`/`external_item_id` or inline `CatalogItem` payload (for ad-hoc GPS destinations). |
| `context` | `RequestContext` | Temporal and situational snapshot when the event occurred. |
| `weight` | `float64` | Optional positive interaction strength (default `1.0`, range `(0.0, 100.0]`). |

### 1.7 `FeedbackEvent`
Closed-loop outcome linked to a prior `RecommendationSet`.

| Field | Type | Constraints / Semantics |
| :--- | :--- | :--- |
| `feedback_id` | `UUID` | Server-generated identifier. |
| `tenant_id` | `UUID` | Owning tenant. |
| `recommendation_id` | `UUID` | Reference to the served recommendation response. |
| `external_user_id` | `string` | Acting end user. |
| `item_id` | `UUID?` | Recommended item acted upon (null when `outcome = overridden` with an unrecommended target). |
| `rank_position` | `integer?` | 1-based rank position shown to the user (`>= 1`). |
| `outcome` | `enum` | `impression \| accepted \| dismissed \| overridden`. |
| `occurred_at` | `datetime (UTC)` | ISO-8601 UTC timestamp. |

### 1.8 `TenantModelRecord` (`v1.1.0` — Versioned `.onnx` Model Registry)
Tracks trained supervised ranking models per tenant (`tenant_models` table + local/GCS artifact storage):

| Field | Type | Constraints / Semantics |
| :--- | :--- | :--- |
| `model_id` | `UUID` | Immutable model build identifier. |
| `tenant_id` | `UUID` | Owning tenant (`@TenantId` isolated). |
| `model_version` | `string` | Monotonic semantic/revision label (e.g., `"onnx-lgbm-v1"`, `"onnx-lgbm-v2"`). |
| `status` | `enum` | `QUEUED \| TRAINING \| ACTIVE_CHAMPION \| REJECTED_CHALLENGER \| ARCHIVED \| FAILED`. |
| `artifact_uri` | `string?` | Local path or `gs://<bucket>/models/<tenant_id>/<version>/model.onnx`. |
| `training_samples` | `integer` | Chronological `(query, candidate)` sample rows used in training. |
| `metrics` | `map<string, float64>` | Holdout evaluation metrics (`hr_at_1`, `hr_at_3`, `ndcg_at_5`, `mrr`, `auc`). |
| `feature_importances` | `map<string, float64>` | Normalized `[0, 1]` feature importance dictionary for UI explainability. |
| `trained_at` | `datetime (UTC)` | Completion timestamp. |

### 1.9 `LearnedUserProfile` (`v1.1.0` — Online Per-User Incremental State)
Persists fast-loop online contextual preference weights per `(tenant_id, user_id)` (`user_learned_profiles` table):

| Field | Type | Constraints / Semantics |
| :--- | :--- | :--- |
| `tenant_id` | `UUID` | Owning tenant. |
| `user_id` | `UUID` | Owning `EndUser` (cascades on LGPD `DELETE /v1/users/{id}`). |
| `feature_weights` | `float64[]` | Fixed-dimension learned contextual weight vector + item/category affinity deltas. |
| `covariance_diag` | `float64[]` | Diagonal uncertainty estimates for LinUCB exploration bonus (`exploration_alpha`). |
| `interaction_count` | `integer` | Total events + feedback updates folded into this user profile. |
| `updated_at` | `datetime (UTC)` | Last online learning step timestamp. |

---

## 2. Non-Negotiable Data Invariants

1. **Strict Tenant Isolation:** Every query, cluster model, and cache key must include `tenant_id`.
2. **Atomic Persistence:** All insert operations must return the created record atomically (e.g., `RETURNING *` or deterministic client/server UUIDs)—never via `ORDER BY id DESC LIMIT 1`.
3. **Idempotent Ingestion:** Submitting the same `(tenant_id, idempotency_key)` twice must not duplicate behavioral events or bias cluster frequencies.
4. **Local-Time Derivation:** Cyclical temporal features (`hour_of_day`, `day_of_week`, `is_weekend`) must always be computed in the resolved **local time** of the event/query, never raw UTC when timezone metadata is present.
5. **Cascading User Erasure:** Deleting an `EndUser` must delete or irreversibly anonymize their `BehavioralEvent`s, `FeedbackEvent`s, and cached behavioral profiles within the configured SLA.
