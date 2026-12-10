# Milestone M8: Multi-Tenant Control Plane API, Per-Tenant Engine Orchestration & Live Training Triggers

**Status:** Planned  
**Target Version:** `v1.3.0`  
**Parent Plan:** [development-plan.md](../development-plan.md)  
**Governing Contracts:** [ADR-004](../../architecture/adr/ADR-004-two-speed-ml-and-onnx-model-registry.md), [ADR-005](../../architecture/adr/ADR-005-google-cloud-serverless-and-dual-mode.md), [recommendation-api-contract-draft.md](../../contracts/recommendation-api-contract-draft.md)

---

## 1. Milestone Objective

Turn **La Passion 2.0** into a genuinely configurable multi-tenant platform where distinct organizations/verticals configure completely different spatial policies, feature weights, memory decay windows, exploration rates, and model tiers—and can trigger and monitor dedicated `.onnx` model training runs over `/v1` both locally (Demo Mode) and on Google Cloud (Production Mode).

---

## 2. Atomic Sub-Milestones

### M8.1 — Platform Admin & Tenant Provisioning Endpoints (`backend/lp-api`)
- [ ] Add `AdminAuthFilter` validating `X-Admin-Key` (constant-time comparison against configured secret / GCP Secret Manager environment variable) on `/v1/admin/*`.
- [ ] Implement `POST /v1/admin/tenants`, `GET /v1/admin/tenants`, and `POST /v1/admin/tenants/{tenant_id}/keys`:
  - Dynamically creates a new isolated tenant (`is_sandbox` selectable), persists its initial `TenantConfig`, generates a cryptographic `lp_<env>_<slug>_<random>` API key, stores only its SHA-256 hash, and returns the raw key once.
- [ ] Implement `POST /v1/demo/reset` clearing ephemeral user events/learned profiles strictly when `tenant.isSandbox() == true` (`403 Forbidden` for production tenants).

### M8.2 — Dynamic Per-Tenant Configuration & Engine Routing (`backend/lp-api`)
- [ ] Implement `GET /v1/tenant/config` and `PUT /v1/tenant/config` (cached in Caffeine with instant invalidation on update).
- [ ] Wire `RecommendationService`, `EventService`, and `FeedbackService` to:
  - Resolve the calling tenant's `TenantConfig` and active `TenantModelRecord`;
  - Apply `OnlinePreferenceLearner` synchronously upon `POST /v1/events` and `POST /v1/feedback` to persist updated `user_learned_profiles`;
  - Route `/v1/recommendations/query` dynamically to the tenant's configured `engine_tier` (`onnx_learning`, `smile`, or `baseline`) and `spatial_policy` (`STRICT_GEODESIC`, `DELIVERY_ZONE`, `NON_SPATIAL`).

### M8.3 — Model Registry Storage & Training Trigger Adapters (Local Demo + GCP Cloud Run Jobs)
- [ ] Implement `ModelRegistryPort` adapters:
  - `FileSystemModelRegistryAdapter` (shared volume `/var/lib/lapassion/models` for `make up-demo`);
  - `GcsModelRegistryAdapter` (fetching & caching `gs://<bucket>/models/<tenant_id>/<version>/model.onnx` via Google Cloud Storage HTTP/SDK in Cloud Production).
- [ ] Implement `GET /v1/tenant/models` and `POST /v1/tenant/models/train` (`202 Accepted`) backed by `TrainingTriggerPort`:
  - `LocalWorkerTrainingTrigger` (invokes `lp-ml-trainer` container/worker in local Compose);
  - `CloudRunJobTrainingTrigger` (triggers `lapassion-ml-trainer` Cloud Run Job with `TENANT_ID` override via GCP REST API using the Cloud Run service account token).
- [ ] Upgrade `infra/docker-compose.prod.yml` & `infra/seed/seed_demo.py` so `make up-demo` seeds 3 contrasting demo tenants (*Manaus Mobilidade* `STRICT_GEODESIC` `150m`, *Igarapé Delivery* `DELIVERY_ZONE` `6km` exploratory, *VitalFlow Saúde* `NON_SPATIAL` `30d`) AND trains initial `.onnx` `v1` champion models out of the box.

### M8.4 — Multi-Tenant Isolation & Config Differentiation `@QuarkusTest` Suite + 4-Surface Sync (`v1.3.0`)
- [ ] Add end-to-end `@QuarkusTest` proving two tenants with different `TenantConfig` policies (`STRICT_GEODESIC` vs `NON_SPATIAL`, fast vs slow decay) and separate `.onnx` models produce completely isolated, policy-accurate rankings and reject cross-tenant access.
- [ ] Synchronize `README.md`, `.kb/history/CHANGELOG.md`, `drawio.svg` diagrams (`EN` + `PT-BR`), and `la-passion-2-artigo.md` $\leftrightarrow$ Google Docs.
