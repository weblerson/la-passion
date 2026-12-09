# ADR-001: Knowledge, Contract, and Version History Governance in `.kb`

- **Status:** `Accepted`
- **Date:** 2026-12-09
- **Decision Makers:** Project Founder & Architecture
- **Related Contracts:** [TAXONOMY.md](../../TAXONOMY.md), [contracts/README.md](../../contracts/README.md)

---

## Context & Problem Statement
**La Passion 1.0** stalled mid-way in 2025 with fragmented context across two repositories (`lapassion-service` and `lapassion-app`), uncommitted local scripts (`init.sql`, `nginx.conf`, mobile login/IP experiments), and an academic paper (`docs/La Passion.docx`). Rebuilding the project as **La Passion 2.0** spans multiple complex domains—multi-tenant API design, behavioral telemetry, spatio-temporal clustering/ML, privacy compliance, cost-effective cloud/local infrastructure, and a reference client experience. Without a structured, version-controlled knowledgebase inside the repository, requirements drift, contracts break silently, and lessons from v1.0 risk being repeated.

## Decision
Adopt the version-controlled `.kb/` directory at the repository root as the **Single Source of Truth** (modeled after the `amigurumi_studio` governance standard) for:
1. Domain foundations (`domain/`) and legacy audits / engineering evaluations (`research/`);
2. System architecture overviews and immutable decision records (`architecture/adr/`);
3. SemVer-versioned formal contracts (`contracts/`) that precede cross-module and API code changes;
4. Living roadmaps (`roadmap/`) and chronological release tracking (`history/`).

## Consequences
### Positive
- Full traceability of *why* every architectural, modeling, and product decision exists—including explicit lineage from v1.0 lessons.
- Contract-first development enabling independent work and testing across API services, recommendation engines, storage layers, and client applications.
- Immediate, structured onboarding context for both human contributors and AI engineering assistants.

### Negative / Trade-offs & Mitigations
- Requires discipline to update `.kb/contracts/`, `.kb/history/CHANGELOG.md`, and the root `README.md` alongside code changes (enforced via [coding-standards.md](../../contracts/coding-standards.md) and [AGENTS.md](../../../AGENTS.md)).
