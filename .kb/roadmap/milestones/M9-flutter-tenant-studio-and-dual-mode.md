# Milestone M9: Flutter Multi-Tenant Configuration Studio, ONNX Model Inspector & Dual Demo/Production Mode

**Status:** Planned  
**Target Version:** `v1.4.0`  
**Parent Plan:** [development-plan.md](../development-plan.md)  
**Governing Contracts:** [ADR-002](../../architecture/adr/ADR-002-tech-stack.md), [ADR-004](../../architecture/adr/ADR-004-two-speed-ml-and-onnx-model-registry.md), [ADR-005](../../architecture/adr/ADR-005-google-cloud-serverless-and-dual-mode.md), [recommendation-api-contract-draft.md](../../contracts/recommendation-api-contract-draft.md)

---

## 1. Milestone Objective

Upgrade the unified Flutter application (`apps/client`, targeting Web/Wasm PWA + Android + iOS with zero React/JS and zero `dart:html`) so evaluators and real integrators can:
1. Switch cleanly between **Demo Sandbox Mode** (interactive *Time-Travel Lab* + pre-configured contrast tenants + *Reset Demo*) and **Cloud Production Mode** (live Google Cloud URL, real Tenant `X-API-Key`, real device clock & native GPS);
2. Dynamically create and configure **multiple real tenants** (`TenantConfig` sliders, spatial policies, exploration rates), trigger live **`.onnx` model training**, and inspect model accuracy (`HR@1`, `NDCG@5`, `MRR`) and **feature importances** visually.

---

## 2. Atomic Sub-Milestones

### M9.1 — Dynamic Runtime Tenant Session & Dual Mode Gateway (`apps/client/lib/core_contracts`)
- [ ] Replace single build-time `LAPASSION_API_KEY` binding in `HttpRecommendationGateway` and `infra/nginx/Dockerfile` with a dynamic `TenantSessionController` supporting runtime switching across multiple tenant credentials, custom `baseUrl` / same-origin cloud endpoints, and explicit `RuntimeEnvironmentMode` (`demoSandbox` vs `cloudProduction`).
- [ ] Extend `RecommendationGateway` (and `MockRecommendationGateway` fallback shim) with `fetchTenantConfig()`, `updateTenantConfig(...)`, `fetchTenantModels()`, `triggerModelTraining()`, `provisionTenant(...)`, and `resetDemoTenant()`.

### M9.2 — Multi-Tenant Configuration & ONNX Model Studio (`apps/client/lib/feature_tenant_studio`)
- [ ] Build `feature_tenant_studio` (bilingual `PT-BR` / `EN-US`, adaptive desktop split & mobile sheet):
  - **Live Tenant Switcher & "+ New Tenant" Provisioning Modal:** Switch between *Manaus Mobilidade*, *Igarapé Delivery*, *VitalFlow Saúde*, or create a brand-new custom tenant with its own vertical, catalog items, and generated `X-API-Key`;
  - **Interactive `TenantConfig` Editor:** Visual controls for `engine_tier` (`ONNX Two-Speed`, `SMILE`, `Baseline`), `spatial_policy` (`Strict GPS`, `Delivery Zone`, `Non-Spatial`), context weights, memory half-life (`1–90d`), exploration bonus (`alpha`), and cold-start policy, showing immediate ranking changes upon save;
  - **ONNX Model Registry & Feature Importance Inspector:** Displays active model version (`onnx-lgbm-v1` / `v2`), training status badge (`QUEUED` $\to$ `TRAINING` $\to$ `ACTIVE_CHAMPION`), holdout metrics (`HR@1`, `NDCG@5`, `MRR`, `AUC`), horizontal feature-importance bars, and **"Treinar Modelo Agora"** trigger button.

### M9.3 — Production Mode End-User View & Online Learning Indicator (`feature_mobility`, `feature_simulator`)
- [ ] When switched to **Production Mode**, lock out synthetic *Time-Travel* clock overrides on the end-user experience so the app operates strictly on real device time, local timezone, and native `geolocator` GPS, while displaying live user adaptation badges as `OnlinePreferenceLearner` learns from 1-tap accepts/dismissals.
- [ ] Keep **Demo Mode** 1-click accessible for academic presentations (*Time-Travel Lab*, persona switcher, sandbox reset).

### M9.4 — Widget Tests, Wasm Build Verification & 4-Surface Sync (`v1.4.0`)
- [ ] Add widget and gateway unit tests verifying multi-tenant switching, live `TenantConfig` editing, ONNX model training status polling, and Demo vs. Production mode UI guards.
- [ ] Verify `flutter analyze --fatal-infos`, `flutter test`, and `flutter build web --wasm`.
- [ ] Synchronize `README.md`, `.kb/history/CHANGELOG.md`, [`02-end-user-and-demo-flow.drawio.svg`](../../../docs/diagrams/02-end-user-and-demo-flow.drawio.svg) (+ `pt-br` mirror), and [`la-passion-2-artigo.md`](../../../docs/article/la-passion-2-artigo.md) $\leftrightarrow$ Google Docs.
