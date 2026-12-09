# Living Academic Paper (Google Docs) & `draw.io` Diagrams Contract

**Status:** Active  
**Version:** 1.0.0  
**Last Updated:** 2026-12-09  
**Related ADRs:** [ADR-001](../architecture/adr/ADR-001-kb-governance.md), [ADR-002](../architecture/adr/ADR-002-tech-stack.md), [ADR-003](../architecture/adr/ADR-003-componentized-hexagonal-and-change-isolation.md)

This contract governs the two mandatory **living visual and academic deliverables** that evolve alongside every engineering iteration of **La Passion 2.0**:
1. The **Academic Extension Paper** (mirrored bi-directionally with **Google Docs** for real-time co-author collaboration);
2. The **`draw.io` Architecture, User Flow & Service Pipeline Diagrams**.

---

## 1. Canonical Artifact Registry

| Deliverable | Local Repository Path | Online Collaborative Mirror | Language & Format |
| :--- | :--- | :--- | :--- |
| **Legacy v1.0 Baseline Paper** *(Read-Only Reference)* | [`docs/La Passion.docx`](../../docs/La%20Passion.docx) | — *(Historical archive — never modify)* | `PT-BR` + `EN` Abstract (`.docx`) |
| **Living v2.0 Academic Paper** | [`docs/article/la-passion-2-artigo.md`](../../docs/article/la-passion-2-artigo.md) | **Google Doc ID:** `13uSjBf5HrL5qaY6BzxeqGbD9JQCA3vQIQu3p654nM7M`<br>**URL:** [La Passion 2.0 - Artigo (Projeto de Extensão)](https://docs.google.com/document/d/13uSjBf5HrL5qaY6BzxeqGbD9JQCA3vQIQu3p654nM7M/edit) | Formal Academic **`PT-BR`** + Bilingual `Resumo` / `Abstract` (Google-Docs-safe Markdown) |
| **Architecture & Flow Diagrams** | [`docs/diagrams/la-passion-architecture-and-flows.drawio`](../../docs/diagrams/la-passion-architecture-and-flows.drawio) | Rendered/editable in VS Code (`hediet.vscode-drawio`) & `app.diagrams.net` | English technical labels (3-tab `mxfile` XML) |

---

## 2. Living Academic Paper Rules (Learned From Legacy `La Passion.docx`)

Every update to [`docs/article/la-passion-2-artigo.md`](../../docs/article/la-passion-2-artigo.md) MUST preserve the academic identity, structure, and rhetorical register of `docs/La Passion.docx`:

1. **Mandatory Section Structure:**
   - **Title & Authors Block:** Must list the canonical project group authors verbatim: **William Yuri Ribeiro Silva, Matheus Gomes Dourado e Sérgio Rodrigues da Silva Junior**.
   - **`Resumo`** + **`Palavras-chave:`** (Portuguese, single cohesive academic paragraph + dot-separated keywords)
   - **`Abstract`** + **`Keywords:`** (English mirror of `Resumo`)
   - **`1. Introdução`** (Digital personalization context $\to$ spatio-temporal problem statement $\to$ independent RaaS objective $\to$ v1.0 retrospective & v2.0 architectural thesis)
   - **`2. Desenvolvimento`**
     - **`2.1 Metodologia`** (Componentized hexagonal methodology, Linux containerization, Quarkus/PostGIS/Flyway backend, unified Flutter PWA + native mobile client)
     - **`2.1.2 Clustering e Modelagem Espaço-Temporal`** (Anchored on *Oyewole & Thopil, 2023*; cyclical `sen/cos` local time, Haversine `DBSCAN`/`HDBSCAN` via SMILE, recency decay, cold-start ladder)
     - **`2.2 Visão Geral do Sistema e Fluxo de Serviços`** (4-layer overview + Ingestion, Contextual Query, and Feedback flows aligned with the `.drawio` diagrams)
     - **`2.3 Tecnologias Utilizadas`** (`| Tecnologia | Função |` summary table)
     - **`2.4 Cases de Sucesso e Fundamentação Teórica`** (`2.4.1` Data Governance, Multi-Tenancy & LGPD anchored on *Putzier et al., 2024*; `2.4.2` UX Design & Agency anchored on *Sangüesa & Guersenzvaig, 2019*)
     - **`2.5 Indústria 4.0 e Extensibilidade Multi-Vertical`**
   - **`3. Evolução Arquitetural: La Passion 1.0 para 2.0`** (Comparative engineering synthesis table)
   - **`4. Resultados`** *(Iterative)*: Progressively replaces planned experimental protocols with empirical measurements as `M0`–`M5` complete (chronological `HR@1`, `HR@3`, `MRR`, `NDCG@5`, API `p95` latency, container RAM `< 350 MB`, and embedded screenshots/plots).
   - **`5. Considerações Parciais` $\to$ `5. Conclusão`** (Finalized upon `M5` completion)
   - **`Referências`** (ABNT citation style).
2. **Google-Docs-Safe Markdown Formatting Invariants (Enforced by `pre-commit` & `make check-article`):**
   - **Zero raw LaTeX delimiters (`$...$` or `$$...$$`):** Google Docs does not parse raw `$` math delimiters cleanly on text sync. Express inline math using clean Unicode typography (`sen(2π · t / 1440)`, `exp(-λ · Δt)`, `≤`, `±`, `→`, `∈`).
   - **Zero `file:///` links:** Browser Same-Origin Policy blocks `file:///` links inside Google Docs. Only `https://` links are permitted inside `docs/article/*.md`.
   - **Zero GitHub callout blockquotes (`> [!NOTE]`):** Use standard paragraphs, bold lead-ins, lists, and Markdown tables.
3. **Remote Google Docs Page Geometry & Typography (ABNT `3, 2, 3, 2` + `Times New Roman`):**
   - The remote Google Doc MUST remain paginated (`--pageless=false`) with **ABNT standard margins (`3, 2, 3, 2` cm)**:
     - **Top (`Superior`):** `3 cm` (`85.04 pt`)
     - **Right (`Direita`):** `2 cm` (`56.69 pt`)
     - **Left (`Esquerda`):** `3 cm` (`85.04 pt`)
     - **Bottom (`Inferior`):** `2 cm` (`56.69 pt`)
   - All text across headings, body paragraphs, lists, and tables MUST use **`Times New Roman`**.
   - After any `gdocs mutate create` or `gdocs mutate sync`, verify margins via `gdocs readonly style` and re-apply the `gdocs-abnt-academic-style` skill if margins or fonts drift.

---

## 3. Collaborative Google Docs Synchronization Protocol (Mandatory for LLMs)

Because co-authors actively edit and comment on the online Google Doc (`13uSjBf5HrL5qaY6BzxeqGbD9JQCA3vQIQu3p654nM7M`), LLMs MUST NEVER blindly overwrite the remote document:

1. **Step 1 — Pull & Inspect Remote Changes/Comments First:**
   ```bash
   gdocs readonly read 13uSjBf5HrL5qaY6BzxeqGbD9JQCA3vQIQu3p654nM7M --comments=true
   ```
   - Incorporate any non-conflicting prose refinements made online by co-authors into `docs/article/la-passion-2-artigo.md` before adding new milestone content.
   - If **unresolved comments/suggestions** or **conflicting edits** exist, **STOP and ask the user** how to resolve them—never pass `--prefer-local` or `import-md --update` without explicit user confirmation.
2. **Step 2 — Apply Iteration Updates Locally:**
   - Update `docs/article/la-passion-2-artigo.md` reflecting the newly implemented or modified milestone/architecture slice and validate via `make check-article`.
3. **Step 3 — 3-Way Synchronize to Google Docs (Preserving Comments & Anchors):**
   ```bash
   gdocs mutate sync 13uSjBf5HrL5qaY6BzxeqGbD9JQCA3vQIQu3p654nM7M docs/article/la-passion-2-artigo.md --auto-fit-tables
   ```
   - For figures/screenshots/plots added in `M2`–`M5`, reference local `.png`/`.jpg` files (never `.svg`, per Google Docs converter constraint) so `gdocs mutate sync` uploads and embeds them inline automatically.
   - Immediately verify/re-apply ABNT `3, 2, 3, 2` page margins (`Top 3 cm, Right 2 cm, Left 3 cm, Bottom 2 cm`) and `Times New Roman` typography per the `gdocs-abnt-academic-style` skill.
4. **Step 4 — Never Mutate Sharing Permissions Unprompted:**
   - Never run `gdrive mutate share --type anyone` unless explicitly instructed by the user.

---

## 4. Living `draw.io` Architecture & Flow Diagram Rules

[`docs/diagrams/la-passion-architecture-and-flows.drawio`](../../docs/diagrams/la-passion-architecture-and-flows.drawio) MUST remain continuously synchronized with the real implementation across its three required tabs:

1. **Tab 1 — `1. Componentized Architecture`:** Shows every Maven module (`backend/lp-*`), the OpenAPI `/v1` firewall, every Flutter module (`apps/client/lib/*`), and container infrastructure (`PostgreSQL + PostGIS`, `Nginx`), updating component status badges (`Planned` $\to$ `Implemented in Mx`) as slices land.
2. **Tab 2 — `2. End-User & Demo UX Flow`:** Reflects the exact user & presentation journey (PWA Time-Travel Lab vs. Native Mobile GPS, cold-start vs. personalized cards, `accepted`/`overridden`/`dismissed` feedback, and offline outbox).
3. **Tab 3 — `3. Backend Service & Clustering Flow`:** Reflects the exact `X-API-Key` `@TenantId` gate, Pipeline A (Ingestion & SMILE clustering), Pipeline B (Caffeine cache & `ScoringEngine` cold-start ladder), and Pipeline C (Feedback metrics & LGPD erasure).

**Structural XML Gate:** Every edit to `*.drawio` is automatically checked by `make check-diagrams` and `.githooks/pre-commit` to guarantee well-formed `<mxfile>` XML, unique `mxCell` IDs per tab, and valid `source`/`target` edge endpoints.
