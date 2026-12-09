# Product Vision & Domain Foundations — La Passion 2.0

**Category:** Domain  
**Last Updated:** 2026-12-09  

This document defines the product vision, ubiquitous language, and core domain concepts of **La Passion 2.0**, synthesizing the original conception in `docs/La Passion.docx` with the architectural evolution required for a production-grade **Recommendation-as-a-Service (RaaS)** platform.

---

## 1. What Is La Passion?

**La Passion** is an independent, **context-aware behavioral recommendation service** built to help client applications personalize their user experience in real time—without requiring every product team to build and maintain its own data science and behavioral clustering pipeline.

Instead of relying solely on static preferences or collaborative popularity, La Passion focuses on **when** and **how** a user acts:
- **Behavioral Profile:** Historical patterns of choices, destinations, items, or actions performed by an end user (and similar cohorts).
- **Temporal & Situational Context:** Time of day, day of week, weekday vs. weekend, recency, and optional spatial or domain attributes (such as origin coordinates in a mobility app).
- **Real-Time Contextual Suggestions:** Ranked, confidence-scored recommendations returned over an HTTP/JSON API so the client app can surface high-probability shortcuts at the exact moment of intent.

### Reference Showcase Vertical: Mobility / Ride-Hailing
As conceived in v1.0, the flagship proof-of-value client is an **Uber-like ride-hailing application**:
- At `07:30` on a Tuesday, the user's top suggested destination is their workplace or university (e.g., *Fundação Matias Machline*).
- At `18:15` on a weekday, the top suggestion shifts to their home or gym.
- On Saturday evening, leisure hubs (e.g., *Studio 5 Shopping*) rise to the top.

### Multi-Vertical Generalization
While mobility/ride-hailing provides a crisp, intuitive reference showcase, the core domain model is designed to serve multiple verticals through the same platform:

| Vertical | Example End-User Action (Event) | Contextual Signal | Example Real-Time Recommendation |
| :--- | :--- | :--- | :--- |
| **Mobility / Transport** *(Primary Showcase)* | Trip destination selection (`lat`, `lon`, place label) | Time of day, day of week, origin area | Ranked destination shortcuts ("Where to?") |
| **Food Delivery & Retail** | Order placed / category browsed | Meal window, weekday/weekend, location | Suggested restaurants, meals, or reorder items |
| **Healthcare / Wellness** | Routine check-in, habit log, appointment | Schedule window, recurrence cadence | Next likely care action, reminder, or resource |
| **Productivity / Content** | Tool opened, workspace or playlist selected | Work hours vs. off-hours, device context | Quick-launch shortcuts and contextual feeds |

---

## 2. Ubiquitous Language (Core Domain Glossary)

To prevent the conceptual drift seen in v1.0 (where generic recommendations were collapsed into a single `tb_location` table), La Passion 2.0 establishes explicit domain terms:

1. **Tenant (Client Application):** An external product or organization integrating with La Passion (e.g., a ride-hailing app, an e-commerce store). Tenants are strictly isolated for data, models, and credentials.
2. **End User (`EndUser`):** An individual user belonging to a specific Tenant, identified via a tenant-scoped external/pseudonymous identifier rather than raw PII whenever possible.
3. **Catalog Item / Target (`CatalogItem`):** A recommendable entity within a Tenant's domain—such as a named destination/place (with optional `lat`/`lon`), a product, a merchant, or an action.
4. **Behavioral Event (`BehavioralEvent`):** An immutable timestamped record of an End User interacting with a Target under a specific Context (e.g., selecting a destination, completing a trip, purchasing an item).
5. **Context Vector (`RequestContext`):** The situational features active at event time or query time—minimally UTC timestamp + local time offset/timezone (deriving hour-of-day, day-of-week, weekend flag), plus optional spatial coordinates (`origin_lat`, `origin_lon`) and tenant-defined custom attributes.
6. **Behavioral Cluster / Profile:** A latent behavioral grouping discovered via unsupervised clustering (or hybrid sequence/density modeling) representing recurring habits—either per-user routine clusters (e.g., "weekday morning commute") or cross-user cohort clusters for cold-start fallback.
7. **Recommendation Response (`RecommendationSet`):** A ranked list of top-$K$ candidate items returned for a query context, accompanied by normalized confidence scores, strategy metadata (personalized vs. cohort vs. popularity fallback), and lightweight explainability reasons.
8. **Feedback Event (`FeedbackEvent`):** Explicit or implicit outcome linked to a prior recommendation (`impression`, `accepted`/`clicked`, `dismissed`, `overridden`), enabling closed-loop online quality measurement and iterative retraining.

---

## 3. Evolution From La Passion 1.0 to La Passion 2.0

| Dimension | La Passion 1.0 (2025 Prototype) | La Passion 2.0 (Target Vision) |
| :--- | :--- | :--- |
| **Scope** | Academic Big Data prototype; hardwired to raw `(lat, lon, class)` rows. | Production-minded RaaS core + polished mobility reference showcase. |
| **Multi-Tenancy & Auth** | Single global namespace; open unauthenticated endpoints. | Tenant-isolated data, models, and authenticated API access. |
| **Intelligence Layer** | Clustering described in paper (~63% mocked accuracy), never merged into service repo. | First-class, testable, pluggable recommendation & clustering engine with offline/online metrics. |
| **Data Quality** | `lat`/`lon` typed as `int`; no timezone awareness; no feedback loop. | WGS84 `float64` coordinates, UTC + local timezone context, idempotent ingestion, closed feedback loop. |
| **Infrastructure Cost** | Hosted on GCP AlloyDB; became financially unsustainable after free tier + 2 months. | Local-first developer setup and lean, cost-predictable deployment architecture. |
| **Engineering Governance** | Ad-hoc commits on `dev`, missing DDL/Nginx configs, zero automated tests. | Contract-first `.kb/` governance, migrations, automated test pyramid, and CI. |
