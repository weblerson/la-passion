# Development Contracts Governance

**Status:** Active  
**Version:** 1.1.0  
**Last Updated:** 2026-12-09  

This directory holds the formal **Development & LLM Execution Contracts** of **La Passion 2.0**—versioned agreements governing component boundaries, plan-change isolation, domain entities, REST APIs, clustering ports, and engineering quality.

---

## 1. Contract Inventory & Protected Boundaries

La Passion 2.0 enforces **six decoupled boundaries** so that any subsystem can evolve or pivot without delaying downstream milestones:

1. **Componentization & Non-Blocking Change Boundary:** Strict module dependency rules, fallback shims (`lp-engine-baseline`, `MockRecommendationGateway`), Blast-Radius Classification (`Class A/B/C`), and the 6-Step Plan Modification Protocol ([componentization-and-change-protocol.md](./componentization-and-change-protocol.md));
2. **Quality, Atomic Commits & LLM Execution Boundary:** Stack-specific quality gates (Java/Quarkus + Flutter/Dart), testing pyramid, Conventional Commits scopes, and `.githooks/` enforcement ([coding-standards.md](./coding-standards.md));
3. **Domain & Telemetry Boundary:** Multi-tenant entities (`Tenant`, `EndUser`, `CatalogItem`, `BehavioralEvent`, `RequestContext`, `FeedbackEvent`), WGS84 `GeoPoint` floats, and local-timezone invariants ([domain-and-event-contract-draft.md](./domain-and-event-contract-draft.md));
4. **Public REST / OpenAPI Firewall Boundary:** Versioned `/v1` HTTP/JSON interface (`contracts/openapi/openapi-v1.yaml`), authentication, idempotency, pagination, and RFC 9457 error envelopes ([recommendation-api-contract-draft.md](./recommendation-api-contract-draft.md));
5. **Intelligence & Clustering SPI Boundary:** Pure-Java `ScoringEngine`, `ClusteringProvider`, cold-start fallback ladder, and offline chronological evaluation contract decoupling Quarkus from SMILE/ONNX algorithms ([scoring-engine-port-contract.md](./scoring-engine-port-contract.md));
6. **Canonical Wire Schemas (`schemas/` & `contracts/openapi/`):** Machine-validated OpenAPI 3.1 and JSON Schema artifacts introduced in Milestone `M0.2`.

---

## 2. Contract Evolution & LLM Compliance Rules

1. **Contract Before Code:** Neither humans nor LLMs may alter a cross-component Java SPI interface, Flyway persisted column contract, or `/v1` HTTP payload without updating the corresponding contract in `.kb/contracts/` first.
2. **Approval Lifecycle:** `Draft` $\to$ `Active Draft` (implementation baseline for `M0`–`M4`) $\to$ `Active (v1.0.0)` (frozen at Milestone `M5`).
3. **Backward Compatibility & Shims:** Any `MAJOR` breaking change mid-roadmap MUST follow [componentization-and-change-protocol.md](./componentization-and-change-protocol.md), providing a default mapping or adapter shim so subsequent milestones are never stalled.
4. **Contract-Test Synchronization:** Every `Active` or `Active Draft` contract is backed by automated contract tests (`lp-engine-api` SPI compliance suite, Quarkus OpenAPI schema tests, and Flutter `MockRecommendationGateway` parity tests).
