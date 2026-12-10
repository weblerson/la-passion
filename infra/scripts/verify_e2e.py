#!/usr/bin/env python3
"""End-to-end smoke, p95 latency (< 100 ms), and container RAM (< 350 MB) verifier for M5.2."""

from __future__ import annotations

import json
import math
import os
import re
import shutil
import subprocess
import sys
import time
import urllib.error
import urllib.request


BASE_URL = os.environ.get("LAPASSION_BASE_URL", "http://localhost:8088").rstrip("/")
API_KEY = os.environ.get("LAPASSION_DEMO_KEY", "lp_demo_mob_key_2026")
CONTAINERS = ("lapassion-prod-postgis", "lapassion-prod-api", "lapassion-prod-pwa")


def http_call(
    method: str,
    path: str,
    api_key: str | None = None,
    payload: dict | None = None,
) -> tuple[int, dict[str, str], str]:
    headers = {"Accept": "*/*"}
    data = None
    if api_key:
        headers["X-API-Key"] = api_key
    if payload is not None:
        headers["Content-Type"] = "application/json"
        data = json.dumps(payload).encode("utf-8")

    req = urllib.request.Request(f"{BASE_URL}{path}", data=data, headers=headers, method=method)
    try:
        with urllib.request.urlopen(req, timeout=15) as resp:
            return resp.status, {k.lower(): v for k, v in resp.headers.items()}, resp.read().decode("utf-8")
    except urllib.error.HTTPError as err:
        return err.code, {k.lower(): v for k, v in err.headers.items()}, err.read().decode("utf-8")


def parse_size_to_mb(text: str) -> float:
    m = re.match(r"^\s*([0-9]+(?:\.[0-9]+)?)\s*([kKmMgG]?i?[bB]?)\s*$", text.strip())
    if not m:
        raise ValueError(f"Unrecognized memory unit: {text!r}")
    val = float(m.group(1))
    unit = m.group(2).lower()
    if unit in ("b", ""):
        return val / (1024.0 * 1024.0)
    if unit in ("kb", "k"):
        return (val * 1000.0) / (1024.0 * 1024.0)
    if unit in ("kib",):
        return val / 1024.0
    if unit in ("mb", "m"):
        return (val * 1000.0 * 1000.0) / (1024.0 * 1024.0)
    if unit in ("mib",):
        return val
    if unit in ("gb", "g"):
        return (val * 1000.0 * 1000.0 * 1000.0) / (1024.0 * 1024.0)
    if unit in ("gib",):
        return val * 1024.0
    raise ValueError(f"Unsupported unit: {unit}")


def inspect_container_memory_mb() -> dict[str, float]:
    if shutil.which("podman"):
        out = subprocess.check_output(
            ["podman", "stats", "--no-stream", "--format", "json", *CONTAINERS],
            text=True,
        )
        rows = json.loads(out)
        usage = {}
        for row in rows:
            name = row.get("name") or row.get("Name")
            mem_raw = row.get("mem_usage") or row.get("MemUsage") or ""
            used_part = str(mem_raw).split("/")[0].strip()
            usage[name] = parse_size_to_mb(used_part)
        return usage

    if shutil.which("docker"):
        out = subprocess.check_output(
            ["docker", "stats", "--no-stream", "--format", "{{.Name}}\t{{.MemUsage}}", *CONTAINERS],
            text=True,
        )
        usage = {}
        for line in out.strip().splitlines():
            name, mem_raw = line.split("\t", 1)
            used_part = mem_raw.split("/")[0].strip()
            usage[name] = parse_size_to_mb(used_part)
        return usage

    raise RuntimeError("Neither podman nor docker CLI available to inspect container memory.")


def percentile(values: list[float], p: float) -> float:
    ordered = sorted(values)
    idx = max(0, min(len(ordered) - 1, math.ceil(p * len(ordered)) - 1))
    return ordered[idx]


def main() -> int:
    # 1. Nginx PWA shell + COOP/COEP headers + API readiness & Prometheus metrics
    st, hdrs, html = http_call("GET", "/")
    assert st == 200 and "La Passion" in html, f"Unexpected PWA response: {st}"
    assert hdrs.get("cross-origin-opener-policy") == "same-origin", f"Missing COOP header: {hdrs}"
    assert hdrs.get("cross-origin-embedder-policy") == "credentialless", f"Missing COEP header: {hdrs}"

    st, _, ready_body = http_call("GET", "/readyz")
    assert st == 200 and json.loads(ready_body).get("status") == "UP", f"/readyz failed: {st} {ready_body}"

    st, _, metrics_prom = http_call("GET", "/q/metrics")
    assert st == 200 and "jvm_" in metrics_prom, f"/q/metrics failed: {st}"

    st, _, swagger_html = http_call("GET", "/q/swagger-ui/")
    assert st == 200 and "swagger-ui" in swagger_html, f"/q/swagger-ui/ failed: {st}"
    st, _, swagger_js = http_call("GET", "/q/swagger-ui/swagger-ui-bundle.js")
    assert st == 200 and "SwaggerUIBundle" in swagger_js, f"Swagger JS asset failed via Nginx: {st}"

    # 2. Functional E2E lifecycle: cold start -> batch ingest -> clusters -> morning/evening shift -> feedback -> LGPD erasure
    e2e_user = f"e2e-user-{int(time.time())}"
    st, _, cold_raw = http_call(
        "POST",
        "/v1/recommendations/query",
        api_key=API_KEY,
        payload={
            "external_user_id": e2e_user,
            "top_k": 3,
            "context": {"occurred_at": "2026-12-09T11:30:00Z", "timezone": "America/Manaus"},
        },
    )
    assert st == 200, cold_raw
    assert json.loads(cold_raw)["strategy"] in ("hybrid_cohort", "fallback_popular"), cold_raw

    # Lookup seeded catalog items (UFAM/FMM & Studio 5)
    st, _, items_raw = http_call("GET", "/v1/items?limit=20", api_key=API_KEY)
    assert st == 200, items_raw
    by_ext = {it["external_item_id"]: it["item_id"] for it in json.loads(items_raw)["items"]}
    fmm_id = by_ext["place_fmm_manaus"]
    studio5_id = by_ext["place_studio5"]

    batch = {
        "events": [
            {
                "idempotency_key": f"{e2e_user}-m{i}",
                "external_user_id": e2e_user,
                "event_type": "destination_selected",
                "item_id": fmm_id,
                "context": {"occurred_at": f"2026-12-0{i}T11:30:00Z", "timezone": "America/Manaus"},
            }
            for i in range(1, 5)
        ]
        + [
            {
                "idempotency_key": f"{e2e_user}-e1",
                "external_user_id": e2e_user,
                "event_type": "destination_selected",
                "item_id": studio5_id,
                "context": {"occurred_at": "2026-12-03T23:30:00Z", "timezone": "America/Manaus"},
            },
            {
                "idempotency_key": f"{e2e_user}-e2",
                "external_user_id": e2e_user,
                "event_type": "destination_selected",
                "item_id": studio5_id,
                "context": {"occurred_at": "2026-12-04T23:40:00Z", "timezone": "America/Manaus"},
            },
        ]
    }
    st, _, ingest_raw = http_call("POST", "/v1/events/batch", api_key=API_KEY, payload=batch)
    assert st == 200 and json.loads(ingest_raw)["accepted_count"] == 6, ingest_raw

    st, _, clusters_raw = http_call("GET", f"/v1/users/{e2e_user}/clusters", api_key=API_KEY)
    assert st == 200 and len(json.loads(clusters_raw)["clusters"]) >= 2, clusters_raw

    # Morning query -> FMM #1; Evening query -> Studio 5 #1
    st, _, morning_raw = http_call(
        "POST",
        "/v1/recommendations/query",
        api_key=API_KEY,
        payload={
            "external_user_id": e2e_user,
            "top_k": 5,
            "context": {"occurred_at": "2026-12-09T11:30:00Z", "timezone": "America/Manaus"},
        },
    )
    morning = json.loads(morning_raw)
    assert st == 200 and morning["recommendations"][0]["item_id"] == fmm_id, morning_raw

    st, _, evening_raw = http_call(
        "POST",
        "/v1/recommendations/query",
        api_key=API_KEY,
        payload={
            "external_user_id": e2e_user,
            "top_k": 5,
            "context": {"occurred_at": "2026-12-09T23:35:00Z", "timezone": "America/Manaus"},
        },
    )
    evening = json.loads(evening_raw)
    assert st == 200 and evening["recommendations"][0]["item_id"] == studio5_id, evening_raw

    # Closed-loop dismissed cooldown flips #1
    st, _, fb_raw = http_call(
        "POST",
        "/v1/feedback",
        api_key=API_KEY,
        payload={
            "recommendation_id": morning["recommendation_id"],
            "external_user_id": e2e_user,
            "item_id": fmm_id,
            "rank_position": 1,
            "outcome": "dismissed",
            "occurred_at": "2026-12-09T11:31:00Z",
        },
    )
    assert st == 201, fb_raw

    st, _, after_dismiss_raw = http_call(
        "POST",
        "/v1/recommendations/query",
        api_key=API_KEY,
        payload={
            "external_user_id": e2e_user,
            "top_k": 5,
            "context": {"occurred_at": "2026-12-09T11:32:00Z", "timezone": "America/Manaus"},
        },
    )
    after_dismiss = json.loads(after_dismiss_raw)
    assert st == 200 and after_dismiss["recommendations"][0]["item_id"] != fmm_id, after_dismiss_raw

    # Online metrics + LGPD deletion
    st, _, summary_raw = http_call("GET", "/v1/metrics/summary?window_hours=24", api_key=API_KEY)
    assert st == 200 and json.loads(summary_raw)["dismissed_count"] >= 1, summary_raw

    st, _, _ = http_call("DELETE", f"/v1/users/{e2e_user}", api_key=API_KEY)
    assert st == 204, f"LGPD deletion failed: {st}"
    st, _, _ = http_call("GET", f"/v1/users/{e2e_user}", api_key=API_KEY)
    assert st == 404, f"Expected 404 after LGPD deletion, got {st}"

    # 3. Warm Latency Gate (40 sequential HTTP round-trips via Nginx -> Quarkus)
    # Prime cache once
    http_call(
        "POST",
        "/v1/recommendations/query",
        api_key=API_KEY,
        payload={
            "external_user_id": "commuter_manaus",
            "top_k": 5,
            "context": {"occurred_at": "2026-12-09T11:30:00Z", "timezone": "America/Manaus"},
        },
    )
    latencies_ms: list[float] = []
    for _ in range(40):
        t0 = time.perf_counter()
        st, _, _ = http_call(
            "POST",
            "/v1/recommendations/query",
            api_key=API_KEY,
            payload={
                "external_user_id": "commuter_manaus",
                "top_k": 5,
                "context": {"occurred_at": "2026-12-09T11:30:00Z", "timezone": "America/Manaus"},
            },
        )
        elapsed_ms = (time.perf_counter() - t0) * 1000.0
        assert st == 200
        latencies_ms.append(elapsed_ms)

    p50 = percentile(latencies_ms, 0.50)
    p95 = percentile(latencies_ms, 0.95)
    print(f"Warm E2E /v1/recommendations/query latency (40 reqs): p50={p50:.2f} ms, p95={p95:.2f} ms")
    assert p95 < 100.0, f"p95 latency budget exceeded: {p95:.2f} ms >= 100.0 ms"

    # 4. Container RAM Budget (< 350 MB combined)
    mem_mb = inspect_container_memory_mb()
    total_mb = sum(mem_mb.values())
    for cname, mb in mem_mb.items():
        print(f"Container {cname}: {mb:.2f} MiB")
    print(f"Total production stack RAM: {total_mb:.2f} MiB (budget < 350 MiB)")
    assert total_mb < 350.0, f"Container memory budget exceeded: {total_mb:.2f} MiB >= 350 MiB"

    print("M5.2 E2E smoke, p95 latency, and memory budget gates ALL PASSED.")
    return 0


if __name__ == "__main__":
    sys.exit(main())
