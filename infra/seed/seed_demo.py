#!/usr/bin/env python3
"""Idempotent demo seeder populating Mobility, Food Delivery, and Wellness tenants."""

from __future__ import annotations

import json
import os
import sys
import time
import urllib.error
import urllib.request


BASE_URL = os.environ.get("LAPASSION_BASE_URL", "http://localhost:8088").rstrip("/")
MOBILITY_KEY = "lp_demo_mob_key_2026"
DELIVERY_KEY = "lp_demo_del_key_2026"
WELLNESS_KEY = "lp_demo_wel_key_2026"


def request_json(
    method: str,
    path: str,
    api_key: str | None = None,
    payload: dict | None = None,
) -> tuple[int, dict]:
    headers = {"Accept": "application/json"}
    data = None
    if api_key:
        headers["X-API-Key"] = api_key
    if payload is not None:
        headers["Content-Type"] = "application/json"
        data = json.dumps(payload).encode("utf-8")

    req = urllib.request.Request(f"{BASE_URL}{path}", data=data, headers=headers, method=method)
    try:
        with urllib.request.urlopen(req, timeout=10) as resp:
            body = resp.read().decode("utf-8")
            return resp.status, (json.loads(body) if body else {})
    except urllib.error.HTTPError as err:
        body = err.read().decode("utf-8")
        raise RuntimeError(f"{method} {path} failed with {err.code}: {body}") from err


def wait_for_ready(timeout_sec: int = 90) -> None:
    deadline = time.time() + timeout_sec
    while time.time() < deadline:
        try:
            status, body = request_json("GET", "/readyz")
            if status == 200 and body.get("status") == "UP":
                return
        except Exception:
            pass
        time.sleep(2)
    raise RuntimeError(f"Service at {BASE_URL}/readyz did not become UP within {timeout_sec}s.")


def upsert_item(api_key: str, item: dict) -> str:
    _, resp = request_json("POST", "/v1/items", api_key=api_key, payload=item)
    return resp["item_id"]


def seed_mobility() -> None:
    items = {
        "fmm": upsert_item(
            MOBILITY_KEY,
            {
                "external_item_id": "place_fmm_manaus",
                "name": "Fundacao Matias Machline",
                "subtitle": "Av. Ministro Mario Andreazza, 916 - Distrito Industrial",
                "category": "education",
                "location": {"lat": -3.13421, "lon": -59.97942},
            },
        ),
        "studio5": upsert_item(
            MOBILITY_KEY,
            {
                "external_item_id": "place_studio5",
                "name": "Studio 5 Shopping e Convencoes",
                "subtitle": "Av. Rodrigo Otavio, 3555 - Distrito Industrial",
                "category": "shopping",
                "location": {"lat": -3.12801, "lon": -59.98255},
            },
        ),
        "ponta_negra": upsert_item(
            MOBILITY_KEY,
            {
                "external_item_id": "place_ponta_negra",
                "name": "Praia da Ponta Negra",
                "subtitle": "Av. Coronel Teixeira - Ponta Negra",
                "category": "leisure",
                "location": {"lat": -3.06639, "lon": -60.10514},
            },
        ),
        "h28": upsert_item(
            MOBILITY_KEY,
            {
                "external_item_id": "place_h28",
                "name": "Hospital 28 de Agosto",
                "subtitle": "Av. Mario Ypiranga, 1581 - Adrianopolis",
                "category": "healthcare",
                "location": {"lat": -3.10610, "lon": -60.01120},
            },
        ),
    }

    events = [
        {
            "idempotency_key": f"seed-mob-c{i}",
            "external_user_id": "commuter_manaus",
            "event_type": "destination_selected",
            "item_id": items["fmm"],
            "context": {
                "occurred_at": f"2026-12-0{i}T11:30:00Z",
                "timezone": "America/Manaus",
                "origin": {"lat": -3.07640, "lon": -60.01450},
                "channel": "rides",
            },
        }
        for i in range(1, 5)
    ] + [
        {
            "idempotency_key": "seed-mob-e1",
            "external_user_id": "commuter_manaus",
            "event_type": "destination_selected",
            "item_id": items["studio5"],
            "context": {
                "occurred_at": "2026-12-03T23:30:00Z",
                "timezone": "America/Manaus",
                "origin": {"lat": -3.13421, "lon": -59.97942},
                "channel": "rides",
            },
        },
        {
            "idempotency_key": "seed-mob-e2",
            "external_user_id": "commuter_manaus",
            "event_type": "destination_selected",
            "item_id": items["studio5"],
            "context": {
                "occurred_at": "2026-12-04T23:40:00Z",
                "timezone": "America/Manaus",
                "origin": {"lat": -3.13421, "lon": -59.97942},
                "channel": "rides",
            },
        },
        {
            "idempotency_key": "seed-mob-w1",
            "external_user_id": "commuter_manaus",
            "event_type": "destination_selected",
            "item_id": items["ponta_negra"],
            "context": {
                "occurred_at": "2026-12-06T22:00:00Z",
                "timezone": "America/Manaus",
                "origin": {"lat": -3.07640, "lon": -60.01450},
                "channel": "rides",
            },
        },
    ] + [
        {
            "idempotency_key": f"seed-nurse-{idx}",
            "external_user_id": "night_shift_nurse",
            "event_type": "destination_selected",
            "item_id": items["h28"],
            "context": {
                "occurred_at": ts,
                "timezone": "America/Manaus",
                "origin": {"lat": -3.08250, "lon": -60.00850},
                "channel": "rides",
            },
        }
        for idx, ts in enumerate(
            [
                "2026-12-02T03:50:00Z",
                "2026-12-03T03:55:00Z",
                "2026-12-04T04:05:00Z",
                "2026-12-05T03:45:00Z",
            ],
            start=1,
        )
    ]

    request_json("POST", "/v1/events/batch", api_key=MOBILITY_KEY, payload={"events": events})

    # Seed one closed-loop impression + acceptance so /v1/metrics/summary is non-empty on first open
    _, rec = request_json(
        "POST",
        "/v1/recommendations/query",
        api_key=MOBILITY_KEY,
        payload={
            "external_user_id": "commuter_manaus",
            "top_k": 5,
            "context": {"occurred_at": "2026-12-09T11:30:00Z", "timezone": "America/Manaus"},
        },
    )
    request_json(
        "POST",
        "/v1/feedback",
        api_key=MOBILITY_KEY,
        payload={
            "recommendation_id": rec["recommendation_id"],
            "external_user_id": "commuter_manaus",
            "item_id": items["fmm"],
            "rank_position": 1,
            "outcome": "impression",
        },
    )
    request_json(
        "POST",
        "/v1/feedback",
        api_key=MOBILITY_KEY,
        payload={
            "recommendation_id": rec["recommendation_id"],
            "external_user_id": "commuter_manaus",
            "item_id": items["fmm"],
            "rank_position": 1,
            "outcome": "accepted",
        },
    )


def seed_delivery() -> None:
    lunch = upsert_item(
        DELIVERY_KEY,
        {
            "external_item_id": "food_poke_bowl",
            "name": "Manaus Poke & Bowl",
            "subtitle": "Av. Djalma Batista, 1661 - Almoco",
            "category": "food_lunch",
            "location": {"lat": -3.09920, "lon": -60.02350},
        },
    )
    dinner = upsert_item(
        DELIVERY_KEY,
        {
            "external_item_id": "food_pizza_pn",
            "name": "Pizzaria Ponta Negra",
            "subtitle": "Av. Coronel Teixeira, 4200 - Jantar",
            "category": "food_dinner",
            "location": {"lat": -3.07100, "lon": -60.09500},
        },
    )
    events = [
        {
            "idempotency_key": f"seed-del-l{i}",
            "external_user_id": "commuter_manaus",
            "event_type": "item_purchased",
            "item_id": lunch,
            "context": {
                "occurred_at": f"2026-12-0{i}T16:15:00Z",
                "timezone": "America/Manaus",
                "channel": "food_delivery",
            },
        }
        for i in range(1, 5)
    ] + [
        {
            "idempotency_key": "seed-del-d1",
            "external_user_id": "commuter_manaus",
            "event_type": "item_purchased",
            "item_id": dinner,
            "context": {
                "occurred_at": "2026-12-06T00:30:00Z",
                "timezone": "America/Manaus",
                "channel": "food_delivery",
            },
        },
        {
            "idempotency_key": "seed-del-d2",
            "external_user_id": "commuter_manaus",
            "event_type": "item_purchased",
            "item_id": dinner,
            "context": {
                "occurred_at": "2026-12-07T00:35:00Z",
                "timezone": "America/Manaus",
                "channel": "food_delivery",
            },
        },
    ]
    request_json("POST", "/v1/events/batch", api_key=DELIVERY_KEY, payload={"events": events})


def seed_wellness() -> None:
    walk = upsert_item(
        WELLNESS_KEY,
        {
            "external_item_id": "well_walk_mindu",
            "name": "Caminhada Parque do Mindu",
            "subtitle": "Parque Municipal do Mindu - Manha",
            "category": "fitness",
            "location": {"lat": -3.08110, "lon": -60.00520},
        },
    )
    events = [
        {
            "idempotency_key": f"seed-wel-w{i}",
            "external_user_id": "commuter_manaus",
            "event_type": "action_triggered",
            "item_id": walk,
            "context": {
                "occurred_at": f"2026-12-0{i}T10:30:00Z",
                "timezone": "America/Manaus",
                "channel": "wellness",
            },
        }
        for i in range(1, 5)
    ]
    request_json("POST", "/v1/events/batch", api_key=WELLNESS_KEY, payload={"events": events})


def main() -> int:
    print(f"Waiting for La Passion API readiness at {BASE_URL}/readyz ...")
    wait_for_ready()
    seed_mobility()
    seed_delivery()
    seed_wellness()
    print("Seeded 3 demo tenants (demo-mobility, demo-delivery, demo-wellness) idempotently.")
    return 0


if __name__ == "__main__":
    sys.exit(main())
