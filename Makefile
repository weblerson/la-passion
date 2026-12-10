.PHONY: help setup-hooks setup-vscode db-up db-down run-api run-pwa up-demo down-demo verify-e2e check-kb check-diagrams check-article check-backend check-client check

help: ## Show available workspace tasks
	@grep -E '^[a-zA-Z0-9_-]+:.*?## .*$$' $(MAKEFILE_LIST) | \
		awk 'BEGIN {FS = ":.*?## "}; {printf "  \033[36m%-16s\033[0m %s\n", $$1, $$2}'

setup-hooks: ## Activate repository-local Git hooks (.githooks)
	git config core.hooksPath .githooks
	chmod +x .githooks/commit-msg .githooks/pre-commit .githooks/pre-push
	@echo "Git hooks enabled from .githooks/ (commit-msg, pre-commit, pre-push)"

setup-vscode: ## Install all recommended VS Code extensions from .vscode/extensions.json
	@if command -v code >/dev/null 2>&1; then \
		python3 -c 'import json; [print(e) for e in json.load(open(".vscode/extensions.json"))["recommendations"]]' | \
		xargs -n1 code --install-extension --force; \
	else \
		echo "VS Code CLI 'code' not found in PATH. Open the workspace in VS Code and click 'Install Recommended Extensions', or use Dev Containers."; \
	fi

check-kb: ## Validate .kb/ structure and all relative Markdown links
	@python3 -c 'import os, re, sys; root = os.getcwd(); broken = []; \
	[broken.append((os.path.relpath(os.path.join(dp, fn), root), m.group(1))) \
	for dp, dns, fns in os.walk(root) if not dns.__setitem__(slice(None), [d for d in dns if d not in (".git", "target", "build", ".dart_tool")]) \
	for fn in fns if fn.endswith(".md") \
	for text in [re.sub(r"```.*?```", "", open(os.path.join(dp, fn), encoding="utf-8").read(), flags=re.DOTALL)] \
	for m in re.finditer(r"\[[^\]]+\]\(([^)]+)\)", text) \
	if not m.group(1).strip().startswith(("http://", "https://", "mailto:", "#")) and m.group(1).split("#")[0] \
	and not os.path.exists(os.path.normpath(os.path.join(dp, m.group(1).split("#")[0].replace("%20", " "))))]; \
	print("ERROR: Broken links:", broken) or sys.exit(1) if broken else print("KB & Markdown links OK.")'

check-diagrams: ## Validate *.drawio.svg dual SVG+mxfile syntax, unique cell IDs, edge endpoints, and 1:1 PT-BR mirrors
	@python3 -c 'import glob, os, sys, xml.etree.ElementTree as ET; \
	svg_ns = "{http://www.w3.org/2000/svg}"; \
	legacy = glob.glob("docs/diagrams/**/*.drawio", recursive=True); \
	assert not legacy, f"Legacy .drawio files forbidden; migrate to *.drawio.svg: {legacy}"; \
	en_files = sorted(glob.glob("docs/diagrams/*.drawio.svg")); \
	pt_files = sorted(glob.glob("docs/diagrams/pt-br/*.pt-br.drawio.svg")); \
	assert en_files, "No *.drawio.svg files found in docs/diagrams/"; \
	expected_pt = [f"docs/diagrams/pt-br/{os.path.basename(f)[:-11]}.pt-br.drawio.svg" for f in en_files]; \
	missing_pt = [p for p in expected_pt if not os.path.exists(p)]; \
	assert not missing_pt, f"Missing PT-BR mirror diagrams: {missing_pt}"; \
	extra_pt = [p for p in pt_files if p not in expected_pt]; \
	assert not extra_pt, f"Orphan PT-BR mirror diagrams without EN source: {extra_pt}"; \
	files = en_files + pt_files; \
	[sys.exit(f"Missing SVG geometry/text or content attribute in {fp}") for fp in files \
	for svg in [ET.parse(fp).getroot()] \
	if "content" not in svg.attrib \
	or not (svg.findall(f".//{svg_ns}rect") or svg.findall(f".//{svg_ns}path") or svg.findall(f".//{svg_ns}polygon")) \
	or not svg.findall(f".//{svg_ns}text")]; \
	[sys.exit(f"No <diagram> tabs in embedded mxfile of {fp}") for fp in files \
	if not ET.fromstring(ET.parse(fp).getroot().attrib["content"]).findall("diagram")]; \
	[([sys.exit(f"Duplicate IDs in {fp}") for d in ET.fromstring(ET.parse(fp).getroot().attrib["content"]).findall("diagram") \
	if len([c.attrib["id"] for c in d.findall(".//mxCell")]) != len({c.attrib["id"] for c in d.findall(".//mxCell")})], \
	[sys.exit(f"Dangling edge in {fp}") for d in ET.fromstring(ET.parse(fp).getroot().attrib["content"]).findall("diagram") \
	for ids in [{c.attrib["id"] for c in d.findall(".//mxCell")}] \
	for c in d.findall(".//mxCell") if c.attrib.get("edge") == "1" \
	for ep in ("source", "target") if ep in c.attrib and c.attrib[ep] not in ids]) for fp in files]; \
	print(f"drawio.svg diagrams OK ({len(en_files)} EN + {len(pt_files)} PT-BR mirror(s) verified).")'

check-article: ## Validate living PT-BR academic article for Google Docs sync safety
	@python3 -c 'import glob, re, sys; \
	files = glob.glob("docs/article/*.md"); \
	assert files, "No living article markdown found in docs/article/"; \
	[sys.exit(f"Forbidden file:/// or raw LaTeX $$ in {fp}") for fp in files \
	for s in [re.sub(r"`[^`]*`", "", re.sub(r"```.*?```", "", open(fp, encoding="utf-8").read(), flags=re.DOTALL))] \
	if "file:///" in s or re.search(r"\$$\$$|\$$[^$$\n]+\$$", s)]; \
	print("Living academic article markdown OK (Google-Docs-safe).")'

check-backend: ## Run backend quality gate (pure-Java isolation + Maven tests when scaffolded)
	@if [ -x backend/mvnw ]; then \
		if [ -z "$${DOCKER_HOST:-}" ] && [ ! -w /var/run/docker.sock ] && [ -S "/run/user/$$(id -u)/podman/podman.sock" ]; then \
			echo "Detected rootless Podman socket; enabling Testcontainers/Dev Services via DOCKER_HOST."; \
			(cd backend && DOCKER_HOST="unix:///run/user/$$(id -u)/podman/podman.sock" TESTCONTAINERS_RYUK_DISABLED=true ./mvnw test); \
		else \
			(cd backend && ./mvnw test); \
		fi; \
	else \
		echo "Backend not yet scaffolded (scheduled for Milestone M0.1). Skipping."; \
	fi

check-client: ## Run Flutter client quality gate (analyze + test when scaffolded & SDK present)
	@if [ -f apps/client/pubspec.yaml ]; then \
		FLUTTER_BIN=$$(command -v flutter 2>/dev/null || ([ -x "$$HOME/flutter/bin/flutter" ] && echo "$$HOME/flutter/bin/flutter")); \
		if [ -n "$$FLUTTER_BIN" ]; then \
			(cd apps/client && "$$FLUTTER_BIN" analyze --fatal-infos && "$$FLUTTER_BIN" test); \
		else \
			echo "Flutter SDK not detected locally; client check deferred to CI / local SDK install."; \
		fi; \
	else \
		echo "Client not yet scaffolded (scheduled for Milestone M0.3). Skipping."; \
	fi

check: check-kb check-diagrams check-article check-backend check-client ## Run full decoupled local quality gate

db-up: ## Start local PostgreSQL + PostGIS container (infra/docker-compose.yml)
	@if command -v docker >/dev/null 2>&1 && [ -w /var/run/docker.sock ]; then \
		docker compose -f infra/docker-compose.yml up -d; \
	elif command -v podman >/dev/null 2>&1; then \
		podman compose -f infra/docker-compose.yml up -d; \
	else \
		echo "Neither writable Docker daemon nor Podman found."; exit 1; \
	fi

db-down: ## Stop local PostgreSQL + PostGIS container
	@if command -v docker >/dev/null 2>&1 && [ -w /var/run/docker.sock ]; then \
		docker compose -f infra/docker-compose.yml down; \
	elif command -v podman >/dev/null 2>&1; then \
		podman compose -f infra/docker-compose.yml down; \
	fi

run-api: ## Run Quarkus REST API in live dev mode (with Dev Services PostGIS)
	@if [ -z "$${DOCKER_HOST:-}" ] && [ ! -w /var/run/docker.sock ] && [ -S "/run/user/$$(id -u)/podman/podman.sock" ]; then \
		echo "Detected rootless Podman socket; starting quarkus:dev with Dev Services via DOCKER_HOST."; \
		(cd backend && DOCKER_HOST="unix:///run/user/$$(id -u)/podman/podman.sock" TESTCONTAINERS_RYUK_DISABLED=true ./mvnw -pl lp-api quarkus:dev); \
	else \
		(cd backend && ./mvnw -pl lp-api quarkus:dev); \
	fi

run-pwa: ## Run Flutter Web/Wasm PWA in Chrome
	@FLUTTER_BIN=$$(command -v flutter 2>/dev/null || ([ -x "$$HOME/flutter/bin/flutter" ] && echo "$$HOME/flutter/bin/flutter")); \
	if [ -z "$$FLUTTER_BIN" ]; then \
		echo "Flutter SDK not found in PATH or $$HOME/flutter/bin/flutter."; exit 1; \
	fi; \
	(cd apps/client && "$$FLUTTER_BIN" run -d chrome --wasm)

up-demo: ## Build and start lean production Compose stack (PostGIS + Quarkus + Nginx Wasm PWA) and seed demo tenants
	@set -e; \
	if command -v docker >/dev/null 2>&1 && [ -w /var/run/docker.sock ]; then \
		CLI=docker; \
	elif command -v podman >/dev/null 2>&1; then \
		CLI=podman; \
	else \
		echo "Neither writable Docker daemon nor Podman found."; exit 1; \
	fi; \
	$$CLI compose -f infra/docker-compose.prod.yml up -d --build; \
	i=0; \
	until $$CLI exec lapassion-prod-api wget -qO- http://127.0.0.1:8080/readyz >/dev/null 2>&1; do \
		i=$$((i + 1)); \
		if [ "$$i" -ge 60 ]; then \
			echo "ERROR: lapassion-prod-api failed to become ready within 120s."; \
			$$CLI logs --tail 50 lapassion-prod-api || true; \
			exit 1; \
		fi; \
		sleep 2; \
	done; \
	$$CLI exec -i lapassion-prod-postgis psql -U "$${POSTGRES_USER:-lapassion}" -d "$${POSTGRES_DB:-lapassion}" < infra/seed/00-init-demo-tenants.sql; \
	python3 infra/seed/seed_demo.py
	@echo ""
	@echo "La Passion 2.0 Demo Stack READY:"
	@echo "  • Web/Wasm PWA : http://localhost:$${LAPASSION_WEB_PORT:-8088}/"
	@echo "  • Swagger UI   : http://localhost:$${LAPASSION_WEB_PORT:-8088}/q/swagger-ui"
	@echo "  • Prometheus   : http://localhost:$${LAPASSION_WEB_PORT:-8088}/q/metrics"

down-demo: ## Stop lean production Compose stack
	@if command -v docker >/dev/null 2>&1 && [ -w /var/run/docker.sock ]; then \
		docker compose -f infra/docker-compose.prod.yml down; \
	elif command -v podman >/dev/null 2>&1; then \
		podman compose -f infra/docker-compose.prod.yml down; \
	fi

verify-e2e: ## Run M5.2 E2E smoke, p95 < 100 ms latency, and < 350 MB RAM budget gates
	python3 infra/scripts/verify_e2e.py
