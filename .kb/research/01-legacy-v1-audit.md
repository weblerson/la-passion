# Legacy La Passion v1.0 Technical Audit

**Category:** Research  
**Date:** 2026-12-09  
**Audited Sources:**
- [`weblerson/lapassion-service`](https://github.com/weblerson/lapassion-service) (`main` @ `446bef7`, `dev` @ `9397033`)
- [`weblerson/lapassion-app`](https://github.com/weblerson/lapassion-app) (`master` @ `d698b47`, `dev` @ `4317997`)
- Archival paper [`docs/La Passion.docx`](../../docs/La%20Passion.docx) (including embedded screenshots `image1.jpg` & `image2.png`)

---

## 1. Executive Summary

La Passion 1.0 was created between **April and June 2025** as an academic Big Data project (*La Passion: Big Data*, authors: Matheus Gomes Dourado, Lucas Hyago Fonseca Pimentel, William Yuri Ribeiro Silva, Sergio Rodrigues, Antonio Eduardo).

The project successfully articulated a compelling product idea—an independent, modular, time-and-behavior-aware recommendation service demonstrated via an Uber-like Android mobility app—and proved basic HTTP CRUD persistence on Docker/GCP. However, **development paused roughly halfway through**:
1. The **core clustering and recommendation engine** was never committed to `lapassion-service`.
2. The **Android reference app** only reached a static dark-mode UI mockup with hardcoded Manaus locations (plus an uncommitted local login/IP experiment visible in the paper's screenshot).
3. Hosting on **Google Cloud Platform (AlloyDB)** proved **financially unsustainable** after the free trial plus ~2 paid months.

---

## 2. Repository Audit: `lapassion-service`

### 2.1 Git Timeline & Branch State
- **`main` branch** stopped early at `446bef7` (2025-04-24, `configuração do gunicorn`), containing only the container skeleton (`docker-compose.yaml`, `nginx/Dockerfile`, `pyproject.toml`, `service/wsgi.py`, `service/config.py`).
- **`dev` branch** holds the actual implementation across 8 total commits (2025-04-20 $\to$ 2025-04-29), culminating in `9397033` (`implementado serializador e validador no controller (criado) de locations`).
- No Git tags, releases, or automated tests exist.

### 2.2 Architecture & Stack Implemented (`dev`)
- **Runtime & Libraries:** Python `>=3.12`, Flask `3.1.0`, Gunicorn `23.0.0`, Flask-SQLAlchemy `3.1.1`, SQLAlchemy `2.0.40`, `psycopg2-binary 2.9.10`, Pydantic `2.11.3`, `python-decouple 3.8`, managed with Poetry (`pyproject.toml` + exported `service/requirements.txt`).
- **Container Topology (`docker-compose.yaml`):**
  - `db`: `google/alloydbomni` container on `instances_network` with named volume `alloydb_volume`.
  - `service`: Flask app served via `gunicorn wsgi:app -b 0.0.0.0:8000`, attached to `gateway_network` and `instances_network`.
  - `gateway`: Nginx reverse proxy exposing port `80` on `gateway_network`.
- **Code Layering (`service/`):** Clean intent toward separation of concerns:
  - `controllers/` (`Flask MethodView` + `Blueprint`) $\to$ `services/` $\to$ `repositories/` (raw SQL via `sqlalchemy.text`) $\to$ `dtos/` (`Pydantic BaseModel` with `.from_row()` / `.from_rows()`).

### 2.3 Endpoints & Inferred Schema (`dev`)

| Endpoint | Method | Request Payload | Behavior & Response |
| :--- | :---: | :--- | :--- |
| `/users/` | `GET` | — | `SELECT * FROM tb_users` $\to$ `200 OK` `{"users": [{"id": int, "name": str}]}` |
| `/users/` | `POST` | `{"name": str}` | Inserts into `tb_users(name)` $\to$ `201 Created` `{"id": int, "name": str}` |
| `/locations/` | `GET` | — | `SELECT * FROM tb_location` $\to$ `200 OK` `{"locations": [{"location_id", "lat", "lon", "instant", "klass", "user_id"}]}` |
| `/locations/` | `POST` | `{"lat": int, "lon": int, "class": int, "user_id": int}` | Inserts into `tb_location(lat, lon, class, user_id)` $\to$ `201 Created` |

**Inferred Database Tables** (referenced in raw SQL and visible in `La Passion.docx` screenshot `image2.png`, where `resources/init.sql` and `resources/create_location.sh` existed locally but were never committed):
- `tb_users(user_id, name)`
- `tb_location(location_id, lat, lon, instant, class, user_id)` (with `instant` defaulting to DB current timestamp, returning e.g. `"Tue, 29 Apr 2025 04:23:38 GMT"`).

### 2.4 Critical Gaps & Technical Defects Found
1. **No Recommendation or Clustering Engine:** Zero ML/clustering dependencies (`scikit-learn`, `numpy`, etc.) and zero recommendation endpoints exist in the repository.
2. **Broken Coordinate Data Types:** `lat` and `lon` are typed as `int` across `LocationRepository`, `LocationService`, and `Location` DTO—unable to store real WGS84 decimal degrees (e.g., `-3.119028, -60.021731`).
3. **Unreproducible Local Setup:** `nginx/Dockerfile` runs `COPY ./nginx.conf /etc/nginx/nginx.conf`, but `nginx.conf` is missing from the repo; `resources/init.sql` (table DDL) and `.env.example` are also missing, so `docker compose up` fails out of the box.
4. **Non-Atomic Insert Retrieval:** Both repositories execute `INSERT` followed by a separate `SELECT ... ORDER BY <id> DESC LIMIT 1` instead of PostgreSQL `RETURNING *`, introducing a concurrency race condition under parallel writes.
5. **Missing Input Validation & Error Handling:** Controllers directly index `request.json['lat']` (annotated with `# create validators`), returning unhandled 500s on malformed JSON, missing fields, or foreign-key violations.
6. **Zero Security or Multi-Tenancy:** No authentication, API keys, tenant scoping, rate limiting, or CORS configuration; `GET /users/` and `GET /locations/` dump entire tables without pagination or filtering.
7. **Zero Tests or CI:** No unit tests, integration tests, linting configuration, or CI workflow.

---

## 3. Repository Audit: `lapassion-app`

### 3.1 Git Timeline & Branch State
- **`master` branch** (`d698b47`, 2025-05-05): Bare Android Studio template.
- **`dev` branch** (`4317997`, 2025-05-18, `vc: tela principal`): Single UI commit implementing the main screen mockup.
- **Uncommitted local work (2025-06-06):** Screenshot `image1.jpg` inside `La Passion.docx` shows a subsequent local experiment with `activity_login.xml` (`"Faça login para continuar"`) and `GetPublicIpTask.java` saving `public_ip` into `SharedPreferences("lapassion")`, which was never committed to GitHub.

### 3.2 Implementation & Gaps (`dev`)
- **Stack:** Android (Java 11, `compileSdk = 35`, `minSdk = 24`, Gradle Kotlin DSL `AGP 8.10.0`, Material Components, RecyclerView).
- **UI Implemented:** Dark-themed Uber-inspired screen (`activity_main.xml`) featuring:
  - `TabLayout` with `"Viajes"` and `"Pedidos"` tabs (Spanish UI copy mixed with Portuguese Manaus addresses).
  - Search bar (`"¿A dónde vas?"`) and `"Más tarde"` schedule button.
  - `RecyclerView` populated with 2 hardcoded dummy items:
    - *Fundação Matias Machline* (`Av. Ministro Mário Andreazza, 916 - Distri...`)
    - *Studio 5 Shopping e Convenções* (`Av. Rodrigo Otávio, 3555 – Distrito Industr...`)
- **Missing Functionality:**
  - No HTTP networking library (`Retrofit`/`OkHttp`), no `INTERNET` permission in `AndroidManifest.xml`, and no calls to `lapassion-service`.
  - No click listeners on search bar, tabs, `"Más tarde"`, or location cards.
  - No GPS/location services, no user identity/session flow, and no automated UI/unit tests beyond boilerplate.

---

## 4. Lessons Learned — Keep vs. Rethink for La Passion 2.0

| Aspect | Decision for v2.0 | Rationale |
| :--- | :---: | :--- |
| **Core Vision (Time + Behavior RaaS + Mobility Showcase)** | **Keep & Strengthen** | Strong, differentiated value proposition with clear real-world utility across verticals. |
| **Layered Clean Architecture (Controller $\to$ Service $\to$ Repo + Typed DTOs)** | **Keep & Formalize** | Good structural instinct in `lapassion-service`; formalize with strict contracts, migrations, and dependency injection. |
| **Raw `tb_location(int lat, int lon, int class)` Model** | **Rethink** | Replace with a tenant-scoped, domain-extensible event + catalog + context schema with proper WGS84 floats and UTC+timezone timestamps. |
| **Offline/Unmerged Clustering Logic** | **Rethink** | Make the contextual clustering & ranking engine a first-class, versioned, benchmarked subsystem inside the codebase with closed-loop evaluation. |
| **Heavyweight GCP AlloyDB Omni Footprint** | **Rethink** | v1.0 failed operationally due to cloud cost. Prioritize lean, portable storage (e.g., standard PostgreSQL + PostGIS/pgvector or lightweight local-first DB) that runs cheaply anywhere. |
| **Static Unconnected Android Java Mockup** | **Rethink** | Re-evaluate the best reference client platform(s) during planning (e.g., mobile app, web demo/simulator, or multi-client SDK + interactive time-travel mobility demo). |
| **Missing Configs, Validation, Auth & Tests** | **Fix by Contract** | Enforce reproducible 1-command dev setup, schema migrations, input validation, tenant auth, and automated tests from Milestone `M0`. |
