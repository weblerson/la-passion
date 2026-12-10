# Milestone M10: Google Cloud Infrastructure (Terraform + `gcloud`), FinOps Controls, Cloud E2E Gate & `v2.0.0` Release

**Status:** Planned  
**Target Version:** `v2.0.0`  
**Parent Plan:** [development-plan.md](../development-plan.md)  
**Governing Contracts:** [ADR-004](../../architecture/adr/ADR-004-two-speed-ml-and-onnx-model-registry.md), [ADR-005](../../architecture/adr/ADR-005-google-cloud-serverless-and-dual-mode.md), All `.kb/contracts/*` promoted to `Active v2.0.0`

---

## 1. Milestone Objective

Deploy **La Passion 2.0 (`v2.0.0`)** end-to-end on **Google Cloud**—including the WebAssembly PWA, the Multi-Tenant Quarkus + ONNX Runtime API, Cloud SQL for PostgreSQL/PostGIS, Cloud Storage Model Registry, and the Cloud Run Job ML Training pipeline—with automated **FinOps pause/resume controls** (`academic-lean` profile), keyless CI/CD support, live cloud E2E verification, and final synchronization of the academic paper and diagrams.

---

## 2. Atomic Sub-Milestones

### M10.1 — Google Cloud Infrastructure as Code & FinOps Runbooks (`infra/gcp/`)
- [ ] Author modular Terraform (`infra/gcp/terraform/`) supporting `profile = "academic-lean"` (default) and `profile = "prod-ha"`:
  - **Artifact Registry** repository (`lapassion`) for `lp-api`, `lp-pwa`, and `lp-ml-trainer` container images;
  - **Cloud Storage** versioned model registry bucket (`<project>-lapassion-models`) with least-privilege IAM bindings (`roles/storage.objectAdmin` for trainer, `roles/storage.objectViewer` for API);
  - **Secret Manager** secrets for Cloud SQL credentials and `LP_ADMIN_BOOTSTRAP_KEY`;
  - **Cloud SQL for PostgreSQL (`POSTGRES_18` + `postgis`)** with Cloud SQL Auth Proxy connectivity (and optional Regional HA + Private Service Connect + Cloud NGFW rules in `prod-ha`);
  - **Cloud Run Services:** `lapassion-api` (`0.0.0.0:$PORT`, startup `--cpu-boost`, `min-instances=0`, Cloud SQL mount, GCS bucket env) and `lapassion-pwa` (`min-instances=0`, `COOP`/`COEP` Wasm headers, API routing);
  - **Cloud Run Job + Cloud Scheduler:** `lapassion-ml-trainer` (ephemeral CPU job scaling to zero immediately after `.onnx` export) + scheduled periodic retraining trigger.
- [ ] Author deterministic `gcloud` CLI scripts & `Makefile` targets (`make gcp-deploy`, `make gcp-pause`, `make gcp-resume`, `make gcp-status`) enabling 1-command pause (`--activation-policy=NEVER`) and resume (`--activation-policy=ALWAYS`) of Cloud SQL to protect credits when idle.

### M10.2 — CI/CD Cloud Workflow & Dual Local/Cloud Parity (`ci`, `infra`)
- [ ] Add GitHub Actions deployment workflow (`.github/workflows/deploy-gcp.yml`, manual `workflow_dispatch` + release tag trigger using keyless *Workload Identity Federation* OIDC) alongside existing local `verify-backend`, `verify-ml`, and `verify-client` checks.
- [ ] Verify local `make up-demo && make verify-e2e && make down-demo` continues running 100% offline with all 4 local containers (`postgis`, `lp-api`, `lp-ml-trainer`, `pwa`).

### M10.3 — Live Google Cloud Deployment & Automated Cloud E2E Benchmark (`verify_cloud_e2e.py`)
- [ ] Deploy the stack to the target Google Cloud project and execute `infra/gcp/scripts/verify_cloud_e2e.py` asserting:
  - Public HTTPS PWA & Swagger UI reachability;
  - Provisioning 2+ isolated tenants with contrasting `TenantConfig` policies (`STRICT_GEODESIC` vs `NON_SPATIAL`);
  - Event + feedback ingestion -> real-time `OnlinePreferenceLearner` rank adaptation -> triggering `POST /v1/tenant/models/train` (**Cloud Run Job**) -> `.onnx` artifact written to **Cloud Storage** -> `lapassion-api` hot-loading the new `.onnx` model -> verifying improved ranking scores, `p50`/`p95` Cloud Run latency, and LGPD user erasure (`204` $\to$ `404`).

### M10.4 — `v2.0.0` Contract Freeze, Release Notes & Full 4-Surface Academic Synchronization
- [ ] Promote `.kb/contracts/*` and `contracts/openapi/openapi-v1.yaml` to **`Active v2.0.0`** and publish `.kb/history/releases/v2.0.0.md`.
- [ ] Finalize all 3 `drawio.svg` diagrams and their `PT-BR` mirrors (`01`, `02`, `03`) reflecting the deployed Google Cloud + ONNX Two-Speed ML + Multi-Tenant Control Studio architecture.
- [ ] Expand [`docs/article/la-passion-2-artigo.md`](../../../docs/article/la-passion-2-artigo.md) (Sections `2.1.2`, `2.2`, `2.3`, `3`, `4` empirical ONNX & Cloud Run results, and `5`), 3-way sync to Google Docs (`13uSjBf5HrL5qaY6BzxeqGbD9JQCA3vQIQu3p654nM7M`), refresh `PT-BR` high-DPI figures, enforce ABNT `3, 2, 3, 2` margins + `Times New Roman`, and tag `v2.0.0` locally on `master`.
