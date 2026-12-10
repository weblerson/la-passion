# Project Conventions, LLM Contracts & Guardrails

All human contributors and AI / LLM coding agents MUST follow these rules without exception.

1. **Default Git Branch (`master`):**
   - Always use `master` as the primary/default Git branch (never `main`).
   - All CI/CD workflows, scripts, Git hooks, and documentation references must target `master`.

2. **Language Policy (English Engineering + `PT-BR` Living Academic Paper):**
   - **Engineering Artifacts (English Only):** Write all source code, identifiers, comments, docstrings, SQL migrations, canonical `.drawio.svg` diagrams (`docs/diagrams/*.drawio.svg`), commit messages, `.kb/` documents, ADRs, contracts, roadmaps, and root `README.md` strictly in **English**. Keep diagrams **presentation-friendly and low-jargon ("less is more")** while retaining every component and flow.
   - **Living Academic Paper (`PT-BR` + Bilingual Abstract, Canonical Authors & `PT-BR` Diagram Mirrors):** Write and maintain [`docs/article/la-passion-2-artigo.md`](docs/article/la-passion-2-artigo.md) and its online Google Docs mirror strictly in formal academic **Brazilian Portuguese (`PT-BR`)** (with bilingual `Resumo` and `Abstract`), preserving the structure and academic tone of the read-only archival baseline [`docs/La Passion.docx`](docs/La%20Passion.docx), listing the three official co-authors verbatim (**William Yuri Ribeiro Silva**, **Matheus Gomes Dourado**, and **Sérgio Rodrigues da Silva Junior**), and maintaining synchronized **`PT-BR` diagram mirrors** (`docs/diagrams/pt-br/*.pt-br.drawio.svg`) for embedding inside Google Docs.
   - Preserve other non-English strings inside code **only** within explicit UI localization catalogs (`PT-BR`/`EN-US`) or localized demo fixtures (e.g., Manaus place names).

3. **Atomic Conventional Commits (Mandatory & Hook-Enforced):**
   - Ensure local Git hooks are active (`git config core.hooksPath .githooks` or `make setup-hooks`) before creating commits.
   - **Strict Atomicity:** Every commit MUST represent **one single, self-contained logical change** that compiles and passes checks on its own. Never bundle unrelated features, backend + client code, and roadmap edits into a single monolithic commit—split them into sequential atomic commits along component boundaries.
   - **Header Format:** `<type>(<scope>): <imperative lowercase summary in English>` (max `72` chars, ASCII-only header, mandatory `<scope>`, no trailing period).
   - **Allowed `<type>`:** `feat`, `fix`, `docs`, `refactor`, `perf`, `test`, `build`, `ci`, `chore`.
   - **Allowed `<scope>`:** `kb`, `repo`, `ci`, `infra`, `contracts`, `article`, `diagrams`, `domain`, `engine`, `ml`, `persistence`, `api`, `sim`, `client`, `pwa`.

4. **Approved Monorepo Tech Stack (`ADR-002`, `ADR-004`, `ADR-005` — Zero Drift):**
   - **Backend (`backend/`):** Java 21+ LTS + Quarkus 3.x LTS (JVM mode + Virtual Threads, Maven Wrapper `./mvnw`), PostgreSQL + PostGIS + Hibernate Panache (`@TenantId` multi-tenancy) + Flyway, SmallRye OpenAPI 3.1, SMILE (`smile-core`) Tier 1 clustering, and ONNX Runtime JVM (`lp-engine-onnx` Tier 2 + `OnlinePreferenceLearner`) behind the pure-Java `ScoringEngine` SPI.
   - **ML Training Pipeline (`ml/lp-ml-trainer/`):** Python 3.12+ (`LightGBM`/`scikit-learn` + `onnxmltools`) batch/on-demand trainer producing versioned `.onnx` + `model_card.json` artifacts stored locally (Demo) or in Google Cloud Storage (Cloud Production via Cloud Run Jobs).
   - **Cloud & Demo Infrastructure (`infra/`):** Local 1-command Docker/Podman Compose (`make up-demo`) coexisting with Google Cloud serverless production (`infra/gcp/terraform/` & `gcloud`: Cloud Run Services/Jobs, Cloud SQL PostGIS with `academic-lean` pause/resume FinOps controls, Cloud Storage, Secret Manager, Artifact Registry).
   - **Client (`apps/client/`):** Unified **Flutter (Dart)** codebase targeting both **Web/Wasm PWA** (`flutter build web --wasm`) and **Native Mobile (Android & iOS)**. **Strictly NO React, NO JavaScript authoring, and NO legacy `dart:html` packages** (use Wasm-safe `package:web` ecosystem only).
   - **IDE Alignment:** Keep all configs optimized for **Visual Studio Code** (`redhat.vscode-quarkus`, `Dart-Code.flutter`, `hediet.vscode-drawio`).

5. **Strict Componentization & Non-Blocking Plan Modification Protocol (`ADR-003`):**
   - **Respect Component Firewalls:** `lp-domain` and `lp-engine-api` must remain 100% pure Java (zero Quarkus, Hibernate, or HTTP imports). Backend and Client interact **solely** through `contracts/openapi/openapi-v1.yaml`. Client UI features (`feature_mobility`, `feature_simulator`, `feature_verticals`) must depend only on the abstract `RecommendationGateway` port (backed by `HttpRecommendationGateway` and `MockRecommendationGateway`).
   - **Mid-Plan Changes Must Never Stall Subsequent Stages:** Whenever a requirement, algorithm, schema, or milestone needs modification, LLMs MUST follow [`.kb/contracts/componentization-and-change-protocol.md`](.kb/contracts/componentization-and-change-protocol.md):
     1. Classify Blast Radius (`Class A` component-internal, `Class B` additive contract, `Class C` breaking/structural pivot);
     2. Update the governing Contract / ADR in `.kb/` **before** modifying cross-component code;
     3. Maintain port compatibility or provide an **Adapter / Fallback Shim** (`lp-engine-baseline` on backend, `MockRecommendationGateway` on client) so sibling and downstream milestones continue running unblocked;
     4. Commit the contract/roadmap update atomically (`docs(kb): ...`) separately from implementation commits.

6. **Mandatory 4-Artifact Synchronization on Every Iteration (`README`, `.kb`, `draw.io` & Google Docs Article):**
   Every milestone implementation, architectural adjustment, or user/service flow modification MUST synchronize all four living project surfaces (following [`.kb/contracts/living-docs-article-and-diagrams-contract.md`](.kb/contracts/living-docs-article-and-diagrams-contract.md)):
   1. **Root [`README.md`](README.md) & [`.kb/history/CHANGELOG.md`](.kb/history/CHANGELOG.md)**;
   2. **`draw.io` Diagrams (`docs/diagrams/*.drawio.svg` + `docs/diagrams/pt-br/*.pt-br.drawio.svg`):** Update [`01-componentized-architecture.drawio.svg`](docs/diagrams/01-componentized-architecture.drawio.svg), [`02-end-user-and-demo-flow.drawio.svg`](docs/diagrams/02-end-user-and-demo-flow.drawio.svg), [`03-backend-service-and-clustering-flow.drawio.svg`](docs/diagrams/03-backend-service-and-clustering-flow.drawio.svg) and their `PT-BR` mirrors under `docs/diagrams/pt-br/`, keeping all components intact with concise, low-jargon, presentation-ready descriptions (`make check-diagrams`);
   3. **Local Living Paper ([`docs/article/la-passion-2-artigo.md`](docs/article/la-passion-2-artigo.md)):** Reflect methodological, architectural, or empirical results in academic `PT-BR` (`make check-article`);
   4. **Online Google Docs Mirror (`13uSjBf5HrL5qaY6BzxeqGbD9JQCA3vQIQu3p654nM7M`):** First read remote co-author edits/comments (`gdocs readonly read 13uSjBf5HrL5qaY6BzxeqGbD9JQCA3vQIQu3p654nM7M --comments=true`), preserve collaborator contributions (asking the user if conflicts/open comments exist), 3-way sync via `gdocs mutate sync 13uSjBf5HrL5qaY6BzxeqGbD9JQCA3vQIQu3p654nM7M docs/article/la-passion-2-artigo.md --auto-fit-tables`, embed/refresh high-DPI PNG renders from the **`PT-BR` diagram mirrors** (`docs/diagrams/pt-br/*.pt-br.drawio.svg`), and ensure ABNT `3, 2, 3, 2` cm page margins (`Top 3 cm, Right 2 cm, Left 3 cm, Bottom 2 cm`) + `Times New Roman` typography across the entire Google Doc (via the `gdocs-abnt-academic-style` skill).

7. **Local-Only Git Management (User-Only Remote Writes):**
   - The agent may manage local Git state only (initializing/switching local branches, staging files, running local hooks, and creating atomic local commits/tags).
   - **NEVER** execute `git push` or any write/mutating command against a remote Git repository (pushing branches/tags, deleting remote refs, force-pushing, or creating remote PRs/releases via CLI).
   - Whenever remote Git synchronization is needed, summarize the local atomic commits ready and print the exact `git push` command for the user to run manually.
