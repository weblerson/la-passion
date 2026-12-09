# ADR-003: Componentized Hexagonal Monorepo & Non-Blocking Change Isolation

- **Status:** `Accepted`
- **Date:** 2026-12-09
- **Decision Makers:** Project Founder & Architecture
- **Related Contracts:** [componentization-and-change-protocol.md](../../contracts/componentization-and-change-protocol.md), [scoring-engine-port-contract.md](../../contracts/scoring-engine-port-contract.md), [recommendation-api-contract-draft.md](../../contracts/recommendation-api-contract-draft.md)

---

## Context & Problem Statement
In iterative academic and extension projects, mid-project adjustments are inevitable—for example, tuning or swapping a clustering algorithm, adding new vertical attributes, refining database indexes, or redesigning a client screen before a presentation. In monolithic or tightly coupled projects (like v1.0), changing one layer stalls or breaks subsequent stages.

We must structure **La Passion 2.0** so that:
1. Every subsystem is an isolated, independently testable **component** bound only to explicit interfaces/contracts;
2. Modifying or re-planning one component or milestone **never delays, blocks, or corrupts subsequent milestones**.

## Decision
Adopt a **Componentized Hexagonal (Ports & Adapters) Architecture** across the monorepo, reinforced by three **Hard Decoupling Firewalls**:

1. **Backend Multi-Module Maven Isolation (`backend/`):**
   - `lp-domain`: 100% pure Java domain entities, value objects (`GeoPoint`, `RequestContext`), and cyclical/geodesic feature math (zero Quarkus, Hibernate, or HTTP imports).
   - `lp-engine-api`: Pure Java SPI ports (`ScoringEngine`, `ClusteringProvider`, `EvaluationHarness`) and immutable scoring DTOs.
   - `lp-engine-baseline`: Always-available, zero-dependency Tier 0 baseline adapter (`ScoringEngine` fallback & deterministic test double).
   - `lp-engine-smile`: Pluggable Tier 1 SMILE (`DBSCAN`/`HDBSCAN`/`KMeans`) clustering adapter selectable via configuration (`lapassion.engine.provider=smile|baseline`).
   - `lp-persistence`: PostgreSQL/PostGIS + Hibernate Panache `@TenantId` + Flyway adapter implementing domain repository ports.
   - `lp-api`: Quarkus REST `/v1` controllers, tenant auth filter, OpenAPI export, and CDI wiring.
   - `lp-simulator`: Standalone synthetic routine generator and chronological benchmark CLI/test runner depending only on `lp-domain` and `lp-engine-*`.
2. **OpenAPI `/v1` Contract Firewall (`contracts/openapi/openapi-v1.yaml`):**
   - Backend and Client share **zero source-code dependencies**; they synchronize exclusively through the versioned OpenAPI `/v1` contract.
3. **Feature-Modular Flutter Client with Dual Gateways (`apps/client/`):**
   - UI feature packages (`feature_mobility`, `feature_simulator`, `feature_verticals`) depend strictly on an abstract `RecommendationGateway` interface implemented by both `HttpRecommendationGateway` (live Quarkus API) and `MockRecommendationGateway` (deterministic in-memory contract fixture).
   - Client milestones (`M3`, `M4`) can build, test, and run live demos against `MockRecommendationGateway` even while backend milestones (`M1`, `M2`) are being refactored or re-planned.

All mid-project changes must follow the formal **Blast-Radius Classification & Non-Blocking Pivot Protocol** defined in [componentization-and-change-protocol.md](../../contracts/componentization-and-change-protocol.md).

## Consequences
### Positive
- **Zero cascade stalls:** Swapping or tuning clustering algorithms inside `lp-engine-smile` cannot break `lp-api`, `lp-persistence`, or `apps/client` because `lp-engine-baseline` and `ScoringEngine` keep the pipeline green at all times.
- **Parallel milestone readiness:** Frontend/PWA work, synthetic ML benchmarking, and database persistence can advance or pivot independently.
- **Atomic commits by construction:** Clear module boundaries map 1-to-1 to Conventional Commit scopes (`domain`, `engine`, `persistence`, `api`, `sim`, `client`, `pwa`, `contracts`, `infra`).

### Negative / Trade-offs & Mitigations
- Slightly higher initial module scaffolding (`pom.xml` sub-modules and explicit port DTO mapping) in `M0`. *Mitigation:* Keep port interfaces concise and use Java `record` types for immutable zero-boilerplate DTOs.
