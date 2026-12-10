# Milestone M1: Multi-Tenant PostGIS Core, Security & Event Ingestion

**Status:** Completed (`2026-12-09`)  
**Target Version:** `v0.1.0` ([Release Notes](../../history/releases/v0.1.0.md))  
**Parent Plan:** [development-plan.md](../development-plan.md)  
**Governing Contracts:** [domain-and-event-contract-draft.md](../../contracts/domain-and-event-contract-draft.md) (`v0.2.0`), [recommendation-api-contract-draft.md](../../contracts/recommendation-api-contract-draft.md) (`v0.2.0`), [componentization-and-change-protocol.md](../../contracts/componentization-and-change-protocol.md)

---

## 1. Milestone Objective

Replace v1.0's fragile raw-SQL prototype with a production-grade, strictly isolated **multi-tenant persistence and ingestion layer** (`lp-persistence` + `lp-api`) using Quarkus Virtual Threads, Hibernate Panache `@TenantId`, PostGIS `GEOGRAPHY(Point, 4326)`, Flyway migrations, hashed API keys, and atomic/idempotent event ingestion.

---

## 2. Atomic Sub-Milestones

### M1.1 — Flyway PostGIS Schema Migrations (`lp-persistence`)
- [x] Configure `quarkus-flyway`, `quarkus-jdbc-postgresql`, `quarkus-hibernate-orm-panache`, and Hibernate Spatial (`org.locationtech.jts`).
- [x] Write `V1__init_multitenant_schema.sql`:
  - `tenants` & `tenant_api_keys` (SHA-256 key hash + key prefix index, never plaintext);
  - `end_users` (`UNIQUE (tenant_id, external_user_id)`, default IANA timezone);
  - `catalog_items` (`GEOGRAPHY(Point, 4326)` spatial GiST index + JSONB `attributes` for multi-vertical extensibility);
  - `behavioral_events` (`UNIQUE (tenant_id, idempotency_key)`, UTC `occurred_at`, `utc_offset_minutes`, origin `GEOGRAPHY`, composite `(tenant_id, user_id, occurred_at DESC)` index);
  - `user_cluster_profiles` & `feedback_events`.
- [x] Verify automatic container startup via Quarkus Dev Services (`postgis/postgis`).

### M1.2 — Tenant Auth Filter & `@TenantId` Isolation (`lp-api` + `lp-persistence`)
- [x] Implement `X-API-Key` / `Bearer` request filter resolving active `TenantContext` and rejecting invalid/suspended keys with `401`/`403` RFC 9457 error envelopes.
- [x] Wire Hibernate `@TenantId` discriminator + repository port adapters (`CatalogRepositoryPort`, `EventRepositoryPort`, `UserRepositoryPort`).
- [x] Write adversarial multi-tenant `@QuarkusTest` suite proving Tenant A can never read, mutate, or collide with Tenant B's users, items, or events.

### M1.3 — Tenant-Scoped Users, LGPD Erasure & Multi-Vertical Catalog Endpoints (`lp-api`)
- [x] Implement `POST /v1/users`, paginated `GET /v1/users`, `GET /v1/users/{external_user_id}`, and cascading `DELETE /v1/users/{external_user_id}` (erasing events, profiles, and feedback per LGPD/GDPR invariant).
- [x] Implement `POST /v1/items` (upsert by `external_item_id`) and paginated/filtered `GET /v1/items` supporting both spatial mobility destinations and generic vertical items.

### M1.4 — Atomic, Idempotent Behavioral Event Ingestion (`lp-api`)
- [x] Implement `POST /v1/events` and `POST /v1/events/batch` (up to `500` events) using atomic PostgreSQL `INSERT ... ON CONFLICT DO NOTHING RETURNING *` (eliminating v1.0's `ORDER BY id DESC LIMIT 1` race condition) and auto-upserting inline `CatalogItem` payloads when needed.
- [x] Implement global `@ServerExceptionMapper` formatting all validation (`INVALID_COORDINATES`, `VALIDATION_ERROR`), auth, and conflict errors into standard RFC 9457 JSON envelopes with `X-Request-Id`.

---

## 3. Non-Blocking Isolation, `draw.io` & Living Paper Deliverables
- All SQL/Hibernate details remain strictly inside `lp-persistence`; repository ports and `/v1` JSON DTOs shield `M2` and `M3` completely.
- **`draw.io` Sync (`docs(diagrams)`):** Update Architecture (`lp-persistence` / PostGIS badges in [`01-componentized-architecture.drawio.svg`](../../../docs/diagrams/01-componentized-architecture.drawio.svg)) and Service Flow (`Pipeline A — Ingestion` & `Pipeline C — LGPD Erasure` in [`03-backend-service-and-clustering-flow.drawio.svg`](../../../docs/diagrams/03-backend-service-and-clustering-flow.drawio.svg)).
- **Article & Google Docs Sync (`docs(article)`):** Update Sections `2.1`, `2.3`, and `2.4.1` (*Tratamento de Dados, Multi-Tenancy e Privacidade*) of [`la-passion-2-artigo.md`](../../../docs/article/la-passion-2-artigo.md) with real `@TenantId` isolation and idempotent `RETURNING *` ingestion verification, then 3-way sync to Google Doc `13uSjBf5HrL5qaY6BzxeqGbD9JQCA3vQIQu3p654nM7M`.
