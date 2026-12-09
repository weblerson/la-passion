# Milestone M2 — Chronological Spatio-Temporal Benchmark Report

- **Seed:** `20261209` | **Window:** `8` weeks | **Synthetic Users:** `20` | **Total Events:** `1430`

## Regime 1: Frozen Chronological Holdout (70% Train / 30% Test)

| Engine | Queries | HR@1 | HR@3 | HR@5 | MRR | NDCG@5 | Coverage | Mean Latency (ms) | p95 Latency (ms) |
| :--- | ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: |
| `uncontextual-popularity-control` | 441 | 24.94% | 37.41% | 57.37% | 0.3577 | 0.4106 | 100.00% | 0.032 | 0.049 |
| `baseline-v1` | 441 | 78.91% | 96.15% | 99.77% | 0.8781 | 0.9085 | 100.00% | 0.295 | 0.700 |
| `smile-st-cluster-v1` | 441 | 78.91% | 95.92% | 99.77% | 0.8779 | 0.9084 | 100.00% | 1.268 | 2.458 |

### HR@1 Breakdown by Persona Archetype

| Engine | Manaus Commuter | Night Shift (Midnight) | Food Delivery | Habit Drift |
| :--- | ---: | ---: | ---: | ---: |
| `uncontextual-popularity-control` | 0.00% | 50.00% | 0.00% | 50.00% |
| `baseline-v1` | 72.73% | 100.00% | 100.00% | 50.00% |
| `smile-st-cluster-v1` | 72.73% | 100.00% | 100.00% | 50.00% |

## Regime 2: Online Prequential Replay (30% Warm-up / 70% Streaming Replay)

| Engine | Queries | HR@1 | HR@3 | HR@5 | MRR | NDCG@5 | Coverage | Mean Latency (ms) | p95 Latency (ms) |
| :--- | ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: |
| `uncontextual-popularity-control` | 1004 | 25.40% | 45.32% | 65.24% | 0.3885 | 0.4534 | 100.00% | 0.006 | 0.009 |
| `baseline-v1` | 1004 | 86.25% | 93.13% | 99.10% | 0.9102 | 0.9303 | 100.00% | 0.058 | 0.102 |
| `smile-st-cluster-v1` | 1004 | 88.75% | 92.73% | 99.10% | 0.9215 | 0.9386 | 100.00% | 0.626 | 1.024 |

### HR@1 Breakdown by Persona Archetype

| Engine | Manaus Commuter | Night Shift (Midnight) | Food Delivery | Habit Drift |
| :--- | ---: | ---: | ---: | ---: |
| `uncontextual-popularity-control` | 0.00% | 51.11% | 0.00% | 50.00% |
| `baseline-v1` | 75.18% | 100.00% | 100.00% | 75.00% |
| `smile-st-cluster-v1` | 75.18% | 100.00% | 100.00% | 83.93% |
