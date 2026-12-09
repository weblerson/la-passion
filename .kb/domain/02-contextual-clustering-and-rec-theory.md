# Contextual Clustering & Recommendation Theory

**Category:** Domain  
**Last Updated:** 2026-12-09  

This document grounds **La Passion 2.0** in the scientific and UX foundations cited in the original La Passion research (`docs/La Passion.docx`) and extends them into practical modeling, evaluation, privacy, and UX principles.

---

## 1. Theoretical Lineage From v1.0 Research

The original La Passion paper anchored its design on three primary references that remain central to v2.0:

1. **Unsupervised Data Clustering** — *Oyewole & Thopil (2023), "Data clustering: application and trends" (Artificial Intelligence Review, 56, 6439–6475)*:
   - Clustering extracts latent behavioral groupings from unlabeled interaction logs without requiring manual category tagging up front.
   - Key engineering challenges highlighted by the literature: selecting an appropriate number of clusters ($k$), scaling to growing event volumes, selecting informative features, handling noise/outliers, and validating cluster quality objectively.
2. **Secure Cloud Data Sharing & Privacy** — *Putzier et al. (2024), "Implementation of cloud computing in the German healthcare system" (npj Digital Medicine, 7(12))*:
   - Demonstrates that sensitive behavioral/health ecosystems can leverage cloud-native processing when data minimization, strict isolation, and legal compliance are architected from day one.
   - Directly motivates **LGPD/GDPR-aligned privacy-by-design** for La Passion 2.0 (pseudonymous user keys, tenant isolation, retention policies, and opt-out/deletion support).
3. **AI / Recommendation as a Design Material** — *Sangüesa & Guersenzvaig (2019), "AI as a Design Material: Dealing with New Agencies" (Temes de Disseny, 35, 6–25)*:
   - Automated recommendations act as an active agent inside the UI, shaping user decisions even without opaque deep-learning models.
   - UX must optimize for **trust, low friction, predictability, and graceful degradation**—never forcing low-confidence guesses onto users or breaking their manual workflow.

---

## 2. Modeling Spatio-Temporal Behavioral Habits

A core mistake in naive temporal clustering is treating clock time linearly (where `23:55` and `00:05` appear maximally far apart) or treating latitude/longitude as unweighted Euclidean integers.

### 2.1 Feature Engineering Principles
- **Cyclical Time Encoding:** Represent periodic time variables on the unit circle so wrap-around continuity holds:
  $$\theta_{\text{hour}} = \frac{2\pi \cdot t_{\text{minutes}}}{1440}, \quad f_{\text{hour}} = (\sin \theta_{\text{hour}}, \cos \theta_{\text{hour}})$$
  $$\theta_{\text{dow}} = \frac{2\pi \cdot d_{\text{week}}}{7}, \quad f_{\text{dow}} = (\sin \theta_{\text{dow}}, \cos \theta_{\text{dow}})$$
- **Local Timezone Fidelity:** Behavioral routines happen in the **user's local clock time**, not UTC. Ingestion must store UTC timestamps alongside the user's IANA timezone or UTC offset at event time.
- **Spatial Coordinates (Mobility Vertical):**
  - Store coordinates as IEEE-754 `float64` (`lat` $\in [-90, 90]$, `lon` $\in [-180, 180]$).
  - Use **Haversine / geodesic distance** (or spatial hashing such as H3 / geohash cells) for spatial clustering so GPS jitter around the same physical building merges cleanly into one canonical destination cluster.
- **Recency Decay:** User habits change (new job, moved home, semester ended). Exponential time-decay weighting:
  $$w(\Delta t) = e^{-\lambda \cdot \Delta t}$$
  prevents stale historical routines from permanently dominating current recommendations.

### 2.2 Candidate Modeling Tiers (Progressive Complexity)

La Passion 2.0 should keep the recommendation engine **pluggable** behind a clean scoring contract so we can start simple, measure rigorously, and upgrade without breaking clients:

| Tier | Approach | Strengths | Limitations |
| :--- | :--- | :--- | :--- |
| **Tier 0 (Baseline / Fallback)** | Recency-weighted frequency & time-bucket popularity (per-user $\to$ tenant global) | Instantaneous, zero cold-start failures, deterministic, easy to explain | Cannot generalize across smooth temporal boundaries or latent cohorts |
| **Tier 1 (Spatio-Temporal Clustering)** | Spatial density clustering (**DBSCAN / HDBSCAN** with Haversine metric) to discover canonical places + temporal mixture / **K-Means / GMM** / kernel density over cyclical time | Directly fulfills La Passion's core clustering thesis; handles arbitrary cluster shapes and noise without manual $k$ | Requires periodic re-clustering or incremental updates; needs tuned distance/time scales |
| **Tier 2 (Hybrid Contextual Ranking)** | Lightweight gradient-boosted or linear contextual ranker combining cluster affinity, recency decay, origin-to-destination transition probability, and cohort priors | Combines multiple signals cleanly; learns optimal weights from real `FeedbackEvent` labels | Requires sufficient logged feedback impressions to avoid overfitting |

---

## 3. Cold-Start & Graceful Degradation Ladder

A production recommendation service must always return a coherent, bounded response even with zero prior history:

1. **Established User (Rich History):** Personalized spatio-temporal cluster/transition scoring blended with recency decay.
2. **Sparse User (1–$N$ Events):** Blend personal history with **cohort/segment priors** (users sharing similar time-of-day or spatial-origin clusters).
3. **Brand-New User (0 Events):** Tenant-level contextual popularity (popular destinations/items for the current time window and optional origin area), explicitly tagged with `strategy = "fallback_popular"` and calibrated low confidence so the client UI can style them appropriately.

---

## 4. Offline & Online Evaluation Metrics

Unlike v1.0's informal single-number "~63% accuracy on mocked data", v2.0 tracks standard top-$K$ ranking and operational metrics:

- **Hit Rate @ K (`HR@1`, `HR@3`, `HR@5`):** Fraction of test requests where the user's actual chosen destination/item appears in the top $K$ suggestions.
- **Mean Reciprocal Rank (`MRR`):** Rewards placing the true destination at rank 1 over rank 3.
- **NDCG @ K:** Measures graded ranking quality when multiple candidates are relevant.
- **Acceptance Rate (Online):** `accepted / impressions` measured via closed-loop `FeedbackEvent` telemetry.
- **Coverage & Diversity:** Ensures the engine does not collapse to a single repetitive item for all contexts.
- **Serving Latency (`p50` / `p95` / `p99`):** Real-time mobile UX requires low-latency responses (e.g., `< 100 ms` p95 on warm queries).
- **Temporal Split Discipline:** Offline validation **must** use chronological train/test splits (train on past weeks, evaluate on future days) rather than random shuffles, preventing temporal data leakage.
