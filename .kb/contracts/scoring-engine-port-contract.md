# Scoring & Clustering Engine SPI Port Contract (`lp-engine-api`)

**Status:** Active (`v1.1.0` — Extended with `TenantConfig`, `OnlinePreferenceLearner` & ONNX Model Registry Ports)  
**Version:** 1.1.0  
**Last Updated:** 2026-12-09  
**Related ADRs:** [ADR-002](../architecture/adr/ADR-002-tech-stack.md), [ADR-003](../architecture/adr/ADR-003-componentized-hexagonal-and-change-isolation.md), [ADR-004](../architecture/adr/ADR-004-two-speed-ml-and-onnx-model-registry.md)  
**Related Contracts:** [domain-and-event-contract-draft.md](./domain-and-event-contract-draft.md), [componentization-and-change-protocol.md](./componentization-and-change-protocol.md)

This contract defines the **pure-Java Service Provider Interface (SPI)** in `backend/lp-engine-api` that decouples Quarkus HTTP/persistence adapters from the underlying behavioral clustering and ranking algorithms (`lp-engine-baseline`, `lp-engine-smile`, and future `lp-engine-onnx` / external ML adapters).

---

## 1. Port Interfaces (Conceptual Java 21+ Signatures)

All types in `lp-engine-api` MUST be immutable (`record`s / unmodifiable collections) and free of framework annotations:

```java
package io.lapassion.engine.api;

import io.lapassion.domain.*;
import java.util.List;
import java.util.UUID;

/**
 * Primary online serving port for contextual recommendations.
 */
public interface ScoringEngine {
    /** Unique stable identifier, e.g., "baseline-v1", "smile-st-cluster-v1". */
    String engineId();

    /**
     * Produces a ranked, bounded RecommendationResult for a tenant-scoped query.
     * Must NEVER throw on cold-start (0 prior events) and must respect query.topK().
     */
    RecommendationResult recommend(
        RecommendationQuery query,
        UserHistorySnapshot userSnapshot,
        TenantCohortSnapshot tenantSnapshot
    );
}

/**
 * Offline / incremental clustering port discovering latent behavioral profiles.
 */
public interface ClusteringProvider {
    String providerId();

    /**
     * Discovers spatio-temporal clusters from a user's historical BehavioralEvents.
     * Pure deterministic function given a fixed random seed and event list.
     */
    UserClusterProfile buildUserProfile(
        UUID tenantId,
        String externalUserId,
        List<BehavioralEvent> events,
        ClusteringConfig config
    );
}
```

---

## 2. Mandatory Engine Behavioral Invariants

Every `ScoringEngine` adapter (`lp-engine-baseline`, `lp-engine-smile`, or future plugins) MUST pass the shared `ScoringEngineContractTest` verifying these 7 invariants:

1. **Zero-Exception Cold-Start Guarantee:**
   - When `userSnapshot.events()` is empty and `tenantSnapshot.popularItems()` is empty, `recommend(...)` returns an empty `recommendations` list (`strategy = FALLBACK_POPULAR`, `confidence = LOW`) in `< 2 ms`—never `NullPointerException` or division-by-zero.
   - When `userSnapshot.events()` is empty but `tenantSnapshot` has items, `recommend(...)` gracefully returns contextual tenant-popular items (`strategy = FALLBACK_POPULAR`).
2. **Strict Tenant Fence:**
   - If any event or candidate in the input snapshots carries a mismatched `tenantId != query.tenantId()`, the engine MUST reject the call with `TenantIsolationViolationException`.
3. **Top-$K$ & Deduplication Bound:**
   - Output length is strictly $\le \text{query.topK()}$ (clamped to `[1, 50]`), with **unique `itemId`s** sorted in monotonically non-increasing `score` order (`rank = 1 .. N`).
4. **Normalized Finite Scores:**
   - Every candidate `score` MUST be a finite IEEE-754 `double` in `[0.0, 1.0]` (`!Double.isNaN(score) && !Double.isInfinite(score)`).
5. **Cyclical Time Wrap-Around Continuity:**
   - An event recorded at `23:50` local time and a query at `00:10` local time on the consecutive day have an angular temporal distance of `20 minutes` (via $(\sin \theta, \cos \theta)$ encoding), never `23 hours 40 minutes`.
6. **Geodesic Spatial Equivalence (Mobility Vertical):**
   - Repeated GPS events within the configured spatial clustering radius (default `150 m` Haversine distance) around the same venue merge into a single canonical destination cluster rather than fragmenting rankings.
7. **Deterministic Reproducibility:**
   - Given identical inputs and seed, `recommend(...)` and `buildUserProfile(...)` produce bit-identical cluster assignments and rankings for reliable regression testing.

---

## 3. Runtime Selection & Safe Fallback Wiring

In `lp-api`, Quarkus selects the active default engine via `application.properties` while allowing per-tenant `TenantConfig.engineTier()` selection (`onnx_learning` $\to$ `smile` $\to$ `baseline`):
```properties
lapassion.engine.provider=onnx_learning
lapassion.engine.fallback-on-error=true
```
If `lapassion.engine.fallback-on-error=true` and an engine adapter throws an unexpected runtime error, lacks a trained `.onnx` artifact for a newly created tenant, or exceeds the serving timeout budget, `ResilientScoringEngine` transparently delegates down the ladder (`lp-engine-onnx` $\to$ `lp-engine-smile` $\to$ `lp-engine-baseline`), guaranteeing uninterrupted service availability.

---

## 4. `v1.1.0` Two-Speed Learning & Model Registry Ports (`M6`–`M7`)

To keep `lp-domain` and `lp-engine-api` 100% framework-free while supporting `ADR-004`:
- **`OnlinePreferenceLearner` (Pure Java):** Computes deterministic incremental updates `LearnedUserProfile updateOnEvent(...)` and `LearnedUserProfile updateOnFeedback(...)` using the tenant's `TenantConfig` (`explorationAlpha`, `halfLifeDays`, feature weights).
- **`ModelRegistryPort` (`lp-engine-api`):** Abstracts loading active `.onnx` binary bytes + `TenantModelRecord` metadata per `tenantId` (backed by local filesystem in Demo Mode and Google Cloud Storage `gs://` in Cloud Production).
- **`TrainingTriggerPort` (`lp-engine-api`):** Abstracts enqueueing an asynchronous `lp-ml-trainer` run for a `tenantId` (backed by local subprocess/container worker in Demo Mode and Google Cloud Run Jobs API in Cloud Production).
