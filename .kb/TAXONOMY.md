# Knowledgebase Structure & Governance Plan (`.kb`)

**Status:** Active  
**Last Updated:** 2026-12-09 *(Rev. 2 — Full End-to-End Roadmap & Componentized Contracts)*  

This document defines the information architecture of `.kb`, ensuring that domain knowledge, legacy audits, technical research, LLM/component contracts, and release history scale cleanly as **La Passion 2.0** grows.

---

## 1. Directory Layout Overview

```text
.kb/
├── README.md                                          # Entry portal and master KB index
├── TAXONOMY.md                                        # This document: rules, taxonomy, and governance
│
├── domain/                                            # Recommendation & contextual behavior domain knowledge
│   ├── 01-product-vision-and-domain.md                # RaaS vision, ubiquitous language, verticals & v2.0 shift
│   └── 02-contextual-clustering-and-rec-theory.md     # Temporal/spatial clustering, metrics, privacy & UX agency
│
├── research/                                          # Legacy audits, engineering research, spikes & benchmarks
│   ├── 01-legacy-v1-audit.md                          # Code & paper audit of v1.0 (service, app, La Passion.docx)
│   ├── 02-planning-decision-drivers.md                # Ratified alignment across all 5 decision axes
│   ├── 03-backend-stack-evaluation-2026.md            # Backend evaluation: Java/Quarkus + SMILE/PostGIS vs. alternatives
│   ├── 04-client-stack-flutter-vs-compose-vscode.md   # Client & VS Code DX: Flutter vs. Compose Multiplatform
│   └── spikes/                                        # PoC reports, clustering benchmarks & cost studies
│
├── architecture/                                      # System design and architectural decisions
│   ├── 00-system-overview.md                          # Componentized Hexagonal Monorepo architecture & DAG
│   └── adr/                                           # Architecture Decision Records
│       ├── ADR-000-template.md
│       ├── ADR-001-kb-governance.md
│       ├── ADR-002-tech-stack.md
│       └── ADR-003-componentized-hexagonal-and-change-isolation.md
│
├── contracts/                                         # Formal subsystem, LLM, API, SPI, and quality contracts
│   ├── README.md                                      # Contract governance and protected boundaries
│   ├── coding-standards.md                            # Quality, testing pyramid & Atomic Conventional Commits
│   ├── componentization-and-change-protocol.md        # Component firewalls & 6-Step Non-Blocking Pivot Protocol
│   ├── living-docs-article-and-diagrams-contract.md   # Co-authored PT-BR Google Docs paper & draw.io sync rules
│   ├── scoring-engine-port-contract.md                # Pure-Java ScoringEngine & ClusteringProvider SPI
│   ├── domain-and-event-contract-draft.md             # Canonical entities, telemetry payloads & invariants
│   ├── recommendation-api-contract-draft.md           # REST/JSON /v1 OpenAPI firewall contract
│   └── schemas/                                       # Supplemental JSON Schema artifacts
│
├── roadmap/                                           # Strategic and tactical end-to-end planning
│   ├── development-plan.md                            # Macro roadmap & non-blocking milestone dependency DAG
│   └── milestones/                                    # Atomic milestone specifications (M0 through M5)
│       ├── M0-monorepo-foundation-and-contracts.md
│       ├── M1-multitenant-core-and-ingestion.md
│       ├── M2-clustering-engine-and-benchmark-harness.md
│       ├── M3-flutter-pwa-and-time-travel-demo.md
│       ├── M4-native-mobile-and-closed-loop-feedback.md
│       └── M5-deployment-docs-and-extension-release.md
│
└── history/                                           # Historical memory and version traceability
    ├── CHANGELOG.md                                   # Continuous Keep a Changelog record
    └── releases/                                      # Frozen release notes per version (v0.0.1 .. v1.0.0)
```

---

## 2. Role of Each Subdirectory

| Directory | Purpose | Mutability | When to Update |
| :--- | :--- | :--- | :--- |
| `domain/` | Translate contextual recommendation concepts, clustering theory, UX agency, and privacy rules into precise domain primitives. | Evolutionary | When expanding supported verticals, context signals, feedback loops, or modeling principles. |
| `research/` | Preserve legacy audits, comparative stack analyses, offline ML benchmarks, and resource studies. | Additive (dated) | Whenever conducting external research, algorithm evaluations, or `lp-simulator` spikes. |
| `architecture/` | Document component boundaries and *why* structural decisions were made (ADRs). | ADR-controlled | When selecting/changing tech stacks, module boundaries, storage engines, or ML pipelines. |
| `contracts/` | Define strict interfaces: component isolation, plan-pivot protocol, domain models, `/v1` API, `ScoringEngine` SPI, and commit/quality gates. | Versioned (SemVer) | **Before** implementing or changing cross-module interfaces, APIs, schemas, or milestone scopes. |
| `roadmap/` | Keep the end-to-end execution plan aligned with decoupled milestones (`M0`–`M5`) and non-blocking fallbacks. | Controlled via Change Protocol | Upon milestone slice completion or executing a Class B/C re-slice. |
| `history/` | Maintain an accurate timeline of software and specification evolution. | Append-only | Upon completing features, updating contracts/ADRs, or cutting releases. |

---

## 3. Document Lifecycle & Metadata

Every normative document (in `architecture/`, `contracts/`, and `roadmap/`) must include an explicit metadata header:

- **Status:**
  - `Draft` — Initial working version under discussion.
  - `Active Draft` — Approved implementation baseline prior to `v1.0.0` freeze.
  - `Accepted` / `Active` — Approved and strictly enforced; code and LLMs **must** conform to it.
  - `Deprecated` / `Superseded` — Replaced by a newer version or ADR (retained for history).
- **Contract Version** (for `contracts/`): Follows **Semantic Versioning (`MAJOR.MINOR.PATCH`)**:
  - `MAJOR`: Breaking change (requires following the 6-Step Non-Blocking Protocol in [componentization-and-change-protocol.md](./contracts/componentization-and-change-protocol.md)).
  - `MINOR`: Backward-compatible addition (e.g., adding an optional context field or new `ScoringEngine` adapter).
  - `PATCH`: Clarifications or typo fixes without structural impact.

---

## 4. Naming & Language Conventions

1. **Language Policy:** All filenames, code, comments, commit messages, and documentation inside `.kb/` and the entire repository must be written strictly in **English** (preserving non-English terms only as explicit localized UX catalogs, historical quotes, or domain test fixtures, while leaving original archival artifacts in `docs/` unmodified).
2. **File Names:** Use `kebab-case.md` (with 2-digit prefixes `01-`, `02-` in `domain/` and `research/` where reading order matters).
3. **ADRs:** Use `ADR-NNN-short-title.md` with sequential 3-digit numbering (`001`, `002`, `003`, ...).
4. **Releases (`history/releases/`):** Use `vX.Y.Z.md` mirroring Git release tags.
