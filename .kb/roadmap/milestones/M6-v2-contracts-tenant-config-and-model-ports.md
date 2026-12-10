# Milestone M6: `v2.0` Contracts, Dynamic Tenant Configuration Schema & Model Registry Ports

**Status:** Planned  
**Target Version:** `v1.1.0`  
**Parent Plan:** [development-plan.md](../development-plan.md)  
**Governing Contracts:** [ADR-004](../../architecture/adr/ADR-004-two-speed-ml-and-onnx-model-registry.md), [ADR-005](../../architecture/adr/ADR-005-google-cloud-serverless-and-dual-mode.md), [domain-and-event-contract-draft.md](../../contracts/domain-and-event-contract-draft.md), [recommendation-api-contract-draft.md](../../contracts/recommendation-api-contract-draft.md), [scoring-engine-port-contract.md](../../contracts/scoring-engine-port-contract.md)

---

## 1. Milestone Objective

Establish the backward-compatible (`Class B`) domain, OpenAPI `/v1`, persistence, and pure-Java hexagonal SPI foundations required for **real machine learning models (`.onnx` + online user learning)**, **per-tenant dynamic configurations**, and **dual Demo/Cloud Production runtime modes**—unlocking independent execution of `M7` (ML & ONNX), `M8` (Multi-Tenant Control Plane), and `M9` (Flutter Multi-Tenant Studio) with zero disruption to `v1.0.0` callers.

---

## 2. Atomic Sub-Milestones

### M6.1 — OpenAPI `1.1.0` Additive Extension (`contracts/openapi/openapi-v1.yaml`)
- [ ] Extend `contracts/openapi/openapi-v1.yaml` to `1.1.0` with `X-Admin-Key` security scheme and schemas/paths for:
  - `GET /v1/tenant/config` & `PUT /v1/tenant/config` (`TenantConfigPayload`);
  - `GET /v1/tenant/models` & `POST /v1/tenant/models/train` (`TenantModelSummary`, `TrainJobAcceptedResponse`);
  - `GET /v1/admin/tenants`, `POST /v1/admin/tenants`, and `POST /v1/admin/tenants/{tenant_id}/keys` (`ProvisionTenantRequest`, `ProvisionedTenantResponse`);
  - `POST /v1/demo/reset` (restricted to `is_sandbox = true` tenants).
- [ ] Verify existing `v1.0.0` request/response schemas remain 100% backward-compatible.

### M6.2 — Pure-Java Domain & Hexagonal ML/Config Ports (`backend/lp-domain`, `backend/lp-engine-api`)
- [ ] Add `SpatialPolicy` (`STRICT_GEODESIC`, `DELIVERY_ZONE`, `NON_SPATIAL`), `ColdStartStrategy`, `EngineTier`, `TenantConfig` (with strict range validation invariants), `LearnedUserProfile`, and `TenantModelRecord` to `lp-domain` (100% pure Java).
- [ ] Extend `Tenant` value object with `boolean isSandbox` (default `false` via backward-compatible constructor overload).
- [ ] Add `ModelRegistryPort`, `TrainingTriggerPort`, `TenantConfigRepositoryPort`, and `LearnedProfileRepositoryPort` to `lp-engine-api`, plus optional `TenantConfig` & `LearnedUserProfile` fields on `RecommendationQuery` / `UserHistorySnapshot` (with safe defaults so `BaselineScoringEngine` and `SmileScoringEngine` remain green without breaking callers).
- [ ] Add pure-Java unit tests verifying `TenantConfig` bounds and `NON_SPATIAL` validation invariants.

### M6.3 — Flyway `V3` Schema Migration & Persistence Repositories (`backend/lp-persistence`)
- [ ] Author `V3__tenant_configs_and_ml_registry.sql`:
  - Add `is_sandbox BOOLEAN NOT NULL DEFAULT FALSE` to `tenants`;
  - Create `tenant_configs` (`tenant_id` PK/FK, `engine_tier`, `spatial_policy`, `spatial_radius_meters`, weights, `half_life_days`, `exploration_alpha`, `min_events_for_personalization`, `dismiss_cooldown_hours`, `cold_start_strategy`, `updated_at`);
  - Create `tenant_models` (`model_id` PK, `tenant_id` FK, `model_version`, `status`, `artifact_uri`, `training_samples`, `metrics_json`, `feature_importances_json`, `trained_at`);
  - Create `user_learned_profiles` (`tenant_id`, `user_id` composite PK with `ON DELETE CASCADE` for automatic LGPD erasure compliance, `weights_json`, `covariance_json`, `interaction_count`, `updated_at`).
- [ ] Implement Hibernate/JDBC repository adapters in `lp-persistence` and verify `@TenantId` isolation + LGPD cascading deletion in integration tests.

### M6.4 — 4-Surface Living Sync (`v1.1.0`)
- [ ] Update `README.md` & `.kb/history/CHANGELOG.md`, update status badges in [`01-componentized-architecture.drawio.svg`](../../../docs/diagrams/01-componentized-architecture.drawio.svg) (+ `pt-br` mirror), and synchronize [`la-passion-2-artigo.md`](../../../docs/article/la-passion-2-artigo.md) with Google Docs (`13uSjBf5HrL5qaY6BzxeqGbD9JQCA3vQIQu3p654nM7M`).
