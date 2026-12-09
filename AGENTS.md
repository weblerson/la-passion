# Project Conventions, LLM Contracts & Guardrails

All human contributors and AI / LLM coding agents MUST follow these rules without exception.

1. **Default Git Branch (`master`):**
   - Always use `master` as the primary/default Git branch (never `main`).
   - All CI/CD workflows, scripts, Git hooks, and documentation references must target `master`.

2. **English-Only Code, Commits & Documentation:**
   - Write all source code, identifiers, comments, docstrings, SQL migrations, commit messages, and documentation (including `.kb/`, ADRs, contracts, roadmaps, and `README.md`) strictly in **English**.
   - Preserve non-English strings **only** inside explicit UI localization catalogs (`PT-BR`/`EN-US`), localized test/demo fixtures (e.g., Manaus place names), or unmodified archival files under `docs/`.

3. **Atomic Conventional Commits (Mandatory & Hook-Enforced):**
   - Ensure local Git hooks are active (`git config core.hooksPath .githooks` or `make setup-hooks`) before creating commits.
   - **Strict Atomicity:** Every commit MUST represent **one single, self-contained logical change** that compiles and passes tests on its own. Never bundle unrelated features, multi-component refactors, and tooling edits into a single monolithic commit—split them into sequential atomic commits along component boundaries.
   - **Header Format:** `<type>(<scope>): <imperative lowercase summary in English>` (max `72` chars, ASCII-only header, mandatory `<scope>`, no trailing period).
   - **Allowed `<type>`:** `feat`, `fix`, `docs`, `refactor`, `perf`, `test`, `build`, `ci`, `chore`.
   - **Allowed `<scope>`:** `kb`, `repo`, `ci`, `infra`, `contracts`, `domain`, `engine`, `persistence`, `api`, `sim`, `client`, `pwa`.

4. **Approved Monorepo Tech Stack (`ADR-002` — Zero Drift):**
   - **Backend (`backend/`):** Java 21+ LTS + Quarkus 3.x LTS (JVM mode + Virtual Threads, Maven Wrapper `./mvnw`), PostgreSQL + PostGIS + Hibernate Panache (`@TenantId` multi-tenancy) + Flyway, SmallRye OpenAPI 3.1, and SMILE (`smile-core`) clustering behind the pure-Java `ScoringEngine` SPI.
   - **Client (`apps/client/`):** Unified **Flutter (Dart)** codebase targeting both **Web/Wasm PWA** (`flutter build web --wasm`) and **Native Mobile (Android & iOS)**. **Strictly NO React, NO JavaScript authoring, and NO legacy `dart:html` packages** (use Wasm-safe `package:web` ecosystem only).
   - **IDE Alignment:** Keep all configs optimized for **Visual Studio Code** (`redhat.vscode-quarkus`, `Dart-Code.flutter`).

5. **Strict Componentization & Non-Blocking Plan Modification Protocol (`ADR-003`):**
   - **Respect Component Firewalls:** `lp-domain` and `lp-engine-api` must remain 100% pure Java (zero Quarkus, Hibernate, or HTTP imports). Backend and Client interact **solely** through `contracts/openapi/openapi-v1.yaml`. Client UI features (`feature_mobility`, `feature_simulator`, `feature_verticals`) must depend only on the abstract `RecommendationGateway` port (backed by `HttpRecommendationGateway` and `MockRecommendationGateway`).
   - **Mid-Plan Changes Must Never Stall Subsequent Stages:** Whenever a requirement, algorithm, schema, or milestone needs modification, LLMs MUST follow [`.kb/contracts/componentization-and-change-protocol.md`](.kb/contracts/componentization-and-change-protocol.md):
     1. Classify Blast Radius (`Class A` component-internal, `Class B` additive contract, `Class C` breaking/structural pivot);
     2. Update the governing Contract / ADR in `.kb/` **before** modifying cross-component code;
     3. Maintain port compatibility or provide an **Adapter / Fallback Shim** (`lp-engine-baseline` on backend, `MockRecommendationGateway` on client) so sibling and downstream milestones continue running unblocked;
     4. Commit the contract/roadmap update atomically (`docs(kb): ...`) separately from implementation commits.

6. **Continuous Root `README.md` & `.kb/` Synchronization:**
   - Every new implementation, milestone slice completion, architectural change, or contract/tooling modification must update the repository root `README.md` and `.kb/history/CHANGELOG.md` as a required side effect.

7. **Local-Only Git Management (User-Only Remote Writes):**
   - The agent may manage local Git state only (initializing/switching local branches, staging files, running local hooks, and creating atomic local commits/tags).
   - **NEVER** execute `git push` or any write/mutating command against a remote repository (pushing branches/tags, deleting remote refs, force-pushing, or creating remote PRs/releases via CLI).
   - Whenever remote synchronization is needed, summarize the local atomic commits ready and print the exact `git push` command for the user to run manually.
