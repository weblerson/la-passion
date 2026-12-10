# ADR-005: Google Cloud Scale-to-Zero Topology, FinOps Guardrails & Dual Demo/Production Runtime

- **Status:** `Accepted`
- **Date:** 2026-12-09
- **Decision Makers:** Project Co-Authors & Architecture
- **Related ADRs:** [ADR-002](./ADR-002-tech-stack.md), [ADR-003](./ADR-003-componentized-hexagonal-and-change-isolation.md), [ADR-004](./ADR-004-two-speed-ml-and-onnx-model-registry.md)
- **Related Contracts:** [recommendation-api-contract-draft.md](../../contracts/recommendation-api-contract-draft.md), [componentization-and-change-protocol.md](../../contracts/componentization-and-change-protocol.md)

---

## Context & Problem Statement

The legacy *La Passion 1.0* prototype stalled primarily because its Google Cloud AlloyDB deployment exhausted trial credits rapidly under idle load. For **La Passion 2.0 (`v2.0.0`)**, we require:

1. A real **Google Cloud production deployment** hosting the Flutter WebAssembly PWA/Control Studio, the Multi-Tenant Quarkus API + ONNX inference engine, PostgreSQL/PostGIS persistence, and the Python ML training pipeline;
2. Strict **FinOps cost guardrails** so idle compute scales to zero and database spend can be paused/resumed cleanly without losing data;
3. Seamless coexistence of **Demo Mode** (both local `make up-demo` and isolated cloud sandbox tenants with *Time-Travel Lab* for academic evaluators) and **Production Mode** (real tenant `X-API-Key` credentials, configurable per-tenant policies, real device GPS/clock, and live `.onnx` model training).

## Options Considered

1. **Option A (Selected) — Cloud Run Services (`lapassion-pwa`, `lapassion-api`) + Cloud Run Jobs (`lapassion-ml-trainer` + Cloud Scheduler) + Cloud Storage Model Registry + Cloud SQL for PostgreSQL/PostGIS (`academic-lean` & `prod-ha` Terraform profiles):**
   - Serverless HTTP tiers scale `0..N` (`min-instances=0` by default); ML training runs as an on-demand or scheduled **Cloud Run Job** billing only for active training seconds; Cloud SQL for PostgreSQL supports native `postgis` and `--activation-policy=NEVER|ALWAYS` pause/resume automation.
2. **Option B — Google Kubernetes Engine (GKE) + Vertex AI Online Endpoints + AlloyDB:**
   - Enterprise-scale throughput, but continuous cluster management, always-on Vertex node billing, and high AlloyDB base cost make it financially unsustainable for an extensible university project.
3. **Option C — Single Compute Engine VM running Docker Compose:**
   - Simple lift-and-shift, but lacks managed serverless autoscaling, managed TLS, native Cloud Run Job isolation for ML training bursts, and zero-downtime revision rollouts.

## Decision

Adopt **Option A** across `infra/gcp/` while preserving local Docker/Podman parity (`infra/docker-compose.prod.yml`):

1. **Google Cloud Topology (`infra/gcp/terraform/` & `infra/gcp/scripts/`):**
   - **`lapassion-pwa` (Cloud Run Service):** Public HTTPS entry point serving the compiled Flutter Wasm application (`COOP`/`COEP` headers) and routing API requests; `min-instances=0`.
   - **`lapassion-api` (Cloud Run Service):** Quarkus 3.x JVM + Virtual Threads + `lp-engine-onnx`, listening on `0.0.0.0:$PORT`, startup CPU boost enabled, connected to Cloud SQL via Cloud SQL Auth Proxy / VPC and reading `.onnx` artifacts from Cloud Storage.
   - **`lapassion-ml-trainer` (Cloud Run Job + Cloud Scheduler):** Executes Python model training per tenant, writes versioned `.onnx` + `model_card.json` to **Cloud Storage (`gs://<project>-lapassion-models`)**, updates `tenant_models` in Cloud SQL, and exits cleanly (`$0` idle cost). Triggerable both on schedule and on-demand from `POST /v1/tenant/models/train` via least-privilege IAM (`roles/run.developer` / Jobs Run permission on `sa-lp-api`).
   - **`Cloud SQL for PostgreSQL` (`POSTGRES_18` / `postgis`):** Managed relational + spatial persistence with two Terraform profiles:
     - `academic-lean` *(default)*: Compact shared-core Enterprise instance paired with `make gcp-pause` / `make gcp-resume` (`--activation-policy=NEVER|ALWAYS`) to protect credits between sessions.
     - `prod-ha`: Regional HA Enterprise `2 vCPU` with Private Service Connect (`psc_enabled = true`) and Cloud NGFW egress policies.
   - **Security & Supply Chain:** **Artifact Registry** for container images, **Secret Manager** for DB credentials and `LP_ADMIN_BOOTSTRAP_KEY`, dedicated per-workload service accounts (`sa-lp-pwa`, `sa-lp-api`, `sa-lp-trainer`), and keyless GitHub Actions OIDC (*Workload Identity Federation*).
2. **Dual Runtime Modes (`Demo Sandbox` vs. `Cloud Production`):**
   - Tenants carry `is_sandbox` (`boolean`) and a dedicated `TenantConfig` (`spatial_policy`, weights, decay, exploration, cold-start, active engine/model).
   - **Demo Mode:** Targets `is_sandbox = true` tenants, exposes the *Time-Travel Lab*, persona presets, Multi-Tenant Configuration Studio, and `POST /v1/demo/reset` (while keeping `make up-demo` working 100% offline with local `postgis`, `lp-api`, `lp-ml-trainer`, and `pwa` containers).
   - **Production Mode:** Targets non-sandbox tenants via dynamic runtime `X-API-Key` configuration in Flutter/REST clients, disabling artificial clock overrides on the end-user view and operating exclusively on real device clock, native GPS, and live trained models.

## Consequences

### Positive
- **True Cloud-Native Production + Zero Credit Burnout:** Demonstrates real multi-service & ML cloud engineering on Google Cloud while keeping idle monthly compute near zero.
- **Live Multi-Tenant Configurability:** Evaluators and partner developers can provision distinct tenants with contrasting spatial/temporal configurations and train dedicated `.onnx` models live in the cloud or locally.

### Negative / Trade-offs & Mitigations
- **Cold-start latency when `min-instances=0`:** First request after idle periods incurs ~1.5–3.0 s Quarkus JVM cold start on Cloud Run. *Mitigation:* Enable Cloud Run `--cpu-boost` on startup and allow temporary `min-instances=1` via Terraform variable during live defense presentations.
