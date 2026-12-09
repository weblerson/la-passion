import 'dart:math' as math;

import 'dtos.dart';
import 'recommendation_gateway.dart';

/// Stateful deterministic offline RecommendationGateway supporting time-travel,
/// day-of-week shifts, multi-vertical switching, and live interaction reinforcement.
class MockRecommendationGateway implements RecommendationGateway {
  final Map<String, int> _acceptedBoosts = <String, int>{};
  final Set<String> _dismissedKeys = <String>{};
  int _totalQueries = 0;
  int _fallbackQueries = 0;
  int _impressions = 0;
  int _acceptedCount = 0;
  int _acceptedAt1Count = 0;
  int _dismissedCount = 0;
  int _overriddenCount = 0;

  @override
  Future<RecommendationResultDto> queryRecommendations(
    RecommendationQueryDto query,
  ) async {
    _totalQueries++;
    final String channel = query.context.channel ?? 'rides';
    final DateTime local = query.context.resolveLocalWallClock();
    final int minute = local.hour * 60 + local.minute;
    final bool isWeekend =
        local.weekday == DateTime.saturday || local.weekday == DateTime.sunday;

    if (query.externalUserId == 'new_user') {
      _fallbackQueries++;
      return _coldStartResult(channel, query.topK);
    }

    final List<_CatalogSeed> seeds = _seedsForChannel(channel);
    final List<_ScoredSeed> scored = <_ScoredSeed>[];

    for (final _CatalogSeed seed in seeds) {
      final double baseScore = _contextualAffinity(
        userId: query.externalUserId,
        seed: seed,
        minute: minute,
        isWeekend: isWeekend,
        origin: query.context.origin,
      );
      final String userItemKey = '${query.externalUserId}:${seed.itemId}';
      final int extraSelections = _acceptedBoosts[userItemKey] ?? 0;
      final bool isDismissed = _dismissedKeys.contains(userItemKey);
      double adjusted = math.min(
        1.0,
        baseScore + extraSelections * 0.06,
      );
      if (isDismissed) {
        adjusted = adjusted * 0.10;
      }
      final List<String> reasons = _deriveReasons(
        userId: query.externalUserId,
        seed: seed,
        minute: minute,
        isWeekend: isWeekend,
        origin: query.context.origin,
        hasBoost: extraSelections > 0,
      );
      if (isDismissed) {
        reasons.add('feedback_dismiss_cooldown');
      }
      scored.add(_ScoredSeed(seed: seed, score: adjusted, reasons: reasons));
    }

    scored.sort((_ScoredSeed a, _ScoredSeed b) => b.score.compareTo(a.score));

    final List<ScoredRecommendationDto> items = <ScoredRecommendationDto>[];
    for (int i = 0; i < math.min(query.topK, scored.length); i++) {
      final _ScoredSeed entry = scored[i];
      final String confidence = entry.score >= 0.72
          ? 'high'
          : (entry.score >= 0.40 ? 'medium' : 'low');
      items.add(
        ScoredRecommendationDto(
          rank: i + 1,
          itemId: entry.seed.itemId,
          externalItemId: entry.seed.externalId,
          name: entry.seed.name,
          subtitle: entry.seed.subtitle,
          category: entry.seed.category,
          location: entry.seed.location,
          score: double.parse(entry.score.toStringAsFixed(3)),
          confidence: confidence,
          reasonCodes: entry.reasons,
        ),
      );
    }

    return RecommendationResultDto(
      recommendationId:
          '00000000-0000-4000-8000-${minute.toString().padLeft(12, '0')}',
      strategy: 'personalized_cluster',
      modelVersion: 'smile-st-cluster-v1-sim',
      latencyMs: 2,
      recommendations: items,
    );
  }

  @override
  Future<void> recordEvent(IngestEventRequestDto event) async {
    final String key = '${event.externalUserId}:${event.itemId}';
    _dismissedKeys.remove(key);
    _acceptedBoosts[key] = (_acceptedBoosts[key] ?? 0) + 1;
  }

  @override
  Future<void> recordFeedback({
    required String recommendationId,
    required String externalUserId,
    required String outcome,
    String? itemId,
    int? rankPosition,
  }) async {
    final String normalized = outcome.trim().toLowerCase();
    switch (normalized) {
      case 'impression':
        _impressions++;
      case 'accepted':
        _acceptedCount++;
        if (rankPosition == 1) {
          _acceptedAt1Count++;
        }
        if (itemId != null) {
          final String key = '$externalUserId:$itemId';
          _dismissedKeys.remove(key);
          _acceptedBoosts[key] = (_acceptedBoosts[key] ?? 0) + 1;
        }
      case 'dismissed':
        _dismissedCount++;
        if (itemId != null) {
          _dismissedKeys.add('$externalUserId:$itemId');
        }
      case 'overridden':
        _overriddenCount++;
        if (itemId != null) {
          _dismissedKeys.remove('$externalUserId:$itemId');
        }
    }
  }

  @override
  Future<MetricsSummaryDto> fetchMetricsSummary({int windowHours = 24}) async {
    final int totalDecisions =
        _acceptedCount + _dismissedCount + _overriddenCount;
    final int denominator = math.max(_impressions, totalDecisions);
    final double acceptAt1 =
        denominator == 0 ? 0.0 : _acceptedAt1Count / denominator;
    final double acceptAtK =
        denominator == 0 ? 0.0 : _acceptedCount / denominator;
    final double fallbackRatio =
        _totalQueries == 0 ? 0.0 : _fallbackQueries / _totalQueries;
    return MetricsSummaryDto(
      windowHours: windowHours,
      totalQueries: _totalQueries,
      impressions: _impressions,
      acceptedCount: _acceptedCount,
      dismissedCount: _dismissedCount,
      overriddenCount: _overriddenCount,
      acceptanceRateAt1: acceptAt1.clamp(0.0, 1.0),
      acceptanceRateAtK: acceptAtK.clamp(0.0, 1.0),
      fallbackRatio: fallbackRatio,
      cacheHitRatio: _totalQueries > 1 ? 0.9 : 0.0,
      latencyP50Ms: 1.5,
      latencyP95Ms: 2.0,
    );
  }

  @override
  Future<UserClustersResponseDto> fetchUserClusters(
    String externalUserId,
  ) async {
    if (externalUserId == 'new_user') {
      return const UserClustersResponseDto(
        externalUserId: 'new_user',
        modelVersion: 'smile-st-cluster-v1-sim',
        clusters: <ClusterSummaryDto>[],
      );
    }

    if (externalUserId == 'night_shift_nurse') {
      final int hBoost =
          _acceptedBoosts['night_shift_nurse:00000000-0000-4000-8000-000000000105'] ??
              0;
      return UserClustersResponseDto(
        externalUserId: externalUserId,
        modelVersion: 'smile-st-cluster-v1-sim',
        clusters: <ClusterSummaryDto>[
          ClusterSummaryDto(
            clusterId: 'cluster-1',
            label: 'Night Shift Routine (23h)',
            eventCount: 16 + hBoost,
            dominantHourLocal: 23,
            dominantDayOfWeek: 5,
            centroid: const GeoPointDto(lat: -3.10610, lon: -60.01120),
            topItemIds: const <String>[
              '00000000-0000-4000-8000-000000000105',
            ],
          ),
          const ClusterSummaryDto(
            clusterId: 'cluster-2',
            label: 'Post-Shift Return (07h)',
            eventCount: 14,
            dominantHourLocal: 7,
            dominantDayOfWeek: 6,
            centroid: GeoPointDto(lat: -3.08250, lon: -60.00850),
            topItemIds: <String>['00000000-0000-4000-8000-000000000104'],
          ),
        ],
      );
    }

    final int fmmBoost =
        _acceptedBoosts['commuter_manaus:00000000-0000-4000-8000-000000000102'] ??
            0;
    final int studioBoost =
        _acceptedBoosts['commuter_manaus:00000000-0000-4000-8000-000000000101'] ??
            0;
    return UserClustersResponseDto(
      externalUserId: externalUserId,
      modelVersion: 'smile-st-cluster-v1-sim',
      clusters: <ClusterSummaryDto>[
        ClusterSummaryDto(
          clusterId: 'cluster-1',
          label: 'Weekday Morning Routine (07h)',
          eventCount: 22 + fmmBoost,
          dominantHourLocal: 7,
          dominantDayOfWeek: 3,
          centroid: const GeoPointDto(lat: -3.13421, lon: -59.97942),
          topItemIds: const <String>['00000000-0000-4000-8000-000000000102'],
        ),
        ClusterSummaryDto(
          clusterId: 'cluster-2',
          label: 'Evening & Leisure Routine (19h)',
          eventCount: 14 + studioBoost,
          dominantHourLocal: 19,
          dominantDayOfWeek: 6,
          centroid: const GeoPointDto(lat: -3.12801, lon: -59.98255),
          topItemIds: const <String>[
            '00000000-0000-4000-8000-000000000101',
            '00000000-0000-4000-8000-000000000103',
          ],
        ),
      ],
    );
  }

  RecommendationResultDto _coldStartResult(String channel, int topK) {
    final List<_CatalogSeed> seeds = _seedsForChannel(channel);
    final List<ScoredRecommendationDto> recs = <ScoredRecommendationDto>[];
    for (int i = 0; i < math.min(topK, seeds.length); i++) {
      final _CatalogSeed s = seeds[i];
      recs.add(
        ScoredRecommendationDto(
          rank: i + 1,
          itemId: s.itemId,
          externalItemId: s.externalId,
          name: s.name,
          subtitle: s.subtitle,
          category: s.category,
          location: s.location,
          score: math.max(0.15, 0.48 - i * 0.09),
          confidence: 'low',
          reasonCodes: const <String>['fallback_popular'],
        ),
      );
    }
    return RecommendationResultDto(
      recommendationId: '00000000-0000-4000-8000-000000000001',
      strategy: 'fallback_popular',
      modelVersion: 'smile-st-cluster-v1-sim',
      latencyMs: 1,
      recommendations: recs,
    );
  }

  double _contextualAffinity({
    required String userId,
    required _CatalogSeed seed,
    required int minute,
    required bool isWeekend,
    required GeoPointDto? origin,
  }) {
    final int peak = userId == 'night_shift_nurse' && seed.nightShiftPeak != null
        ? seed.nightShiftPeak!
        : seed.peakMinute;
    final double timeSim = _cyclicalSimilarity(minute, peak);
    final double weekendWeight = seed.prefersWeekend == isWeekend ? 0.14 : 0.02;
    double personaBonus = 0.0;
    if (userId == 'night_shift_nurse' && seed.externalId == 'place_h28') {
      personaBonus = 0.16;
    }
    if (userId == 'commuter_manaus' &&
        !isWeekend &&
        minute >= 300 &&
        minute < 780 &&
        seed.externalId == 'place_fmm_manaus') {
      personaBonus = 0.14;
    }
    if (userId == 'commuter_manaus' &&
        minute >= 1020 &&
        seed.externalId == 'place_studio5') {
      personaBonus = isWeekend ? 0.04 : 0.16;
    }
    if (origin != null && seed.location != null) {
      final double dLat = origin.lat - seed.location!.lat;
      final double dLon = origin.lon - seed.location!.lon;
      final double approxMeters = math.sqrt(dLat * dLat + dLon * dLon) * 111320;
      if (approxMeters < 150) {
        return math.max(0.12, (0.65 * timeSim + weekendWeight) * 0.35);
      }
    }
    return math.min(0.98, 0.12 + 0.68 * timeSim + weekendWeight + personaBonus);
  }

  List<String> _deriveReasons({
    required String userId,
    required _CatalogSeed seed,
    required int minute,
    required bool isWeekend,
    required GeoPointDto? origin,
    required bool hasBoost,
  }) {
    final List<String> reasons = <String>['cluster_routine_match'];
    final int hour = minute ~/ 60;
    if (userId == 'night_shift_nurse' && (hour >= 22 || hour < 5)) {
      reasons.add('night_shift_continuity');
    } else if (!isWeekend && hour >= 5 && hour < 12) {
      reasons.add('weekday_morning_routine');
    } else if (isWeekend) {
      reasons.add('weekend_routine');
    } else if (hour >= 18) {
      reasons.add('evening_leisure_routine');
    } else {
      reasons.add('weekday_routine');
    }
    if (origin != null && seed.location != null) {
      final double dLat = origin.lat - seed.location!.lat;
      final double dLon = origin.lon - seed.location!.lon;
      if (math.sqrt(dLat * dLat + dLon * dLon) * 111320 <= 3000) {
        reasons.add('origin_proximity');
      }
    }
    if (hasBoost) {
      reasons.add('recent_choice');
    }
    return reasons;
  }

  static double _cyclicalSimilarity(int minA, int minB) {
    final double thetaA = 2.0 * math.pi * (minA / 1440.0);
    final double thetaB = 2.0 * math.pi * (minB / 1440.0);
    return (math.cos(thetaA - thetaB) + 1.0) / 2.0;
  }

  static List<_CatalogSeed> _seedsForChannel(String channel) {
    return switch (channel) {
      'food_delivery' => const <_CatalogSeed>[
          _CatalogSeed(
            itemId: '00000000-0000-4000-8000-000000000201',
            externalId: 'food_poke_bowl',
            name: 'Manaus Poke & Bowl',
            subtitle: 'Av. Djalma Batista, 1661 • Almoço executivo',
            category: 'food_lunch',
            location: GeoPointDto(lat: -3.09920, lon: -60.02350),
            peakMinute: 735,
            prefersWeekend: false,
          ),
          _CatalogSeed(
            itemId: '00000000-0000-4000-8000-000000000202',
            externalId: 'food_pizza_pn',
            name: 'Pizzaria Ponta Negra',
            subtitle: 'Av. Coronel Teixeira, 4200 • Jantar',
            category: 'food_dinner',
            location: GeoPointDto(lat: -3.07100, lon: -60.09500),
            peakMinute: 1230,
            prefersWeekend: true,
          ),
          _CatalogSeed(
            itemId: '00000000-0000-4000-8000-000000000203',
            externalId: 'food_acai_center',
            name: 'Açaí & Regional Amazonas',
            subtitle: 'Parque 10 de Novembro • Café / Lanche',
            category: 'food_snack',
            location: GeoPointDto(lat: -3.08480, lon: -60.00910),
            peakMinute: 960,
            prefersWeekend: false,
          ),
          _CatalogSeed(
            itemId: '00000000-0000-4000-8000-000000000204',
            externalId: 'food_tapiocaria',
            name: 'Café Regional Matinal',
            subtitle: 'Centro Histórico • Café da manhã',
            category: 'breakfast',
            location: GeoPointDto(lat: -3.13029, lon: -60.02342),
            peakMinute: 450,
            prefersWeekend: true,
          ),
        ],
      'wellness_routine' => const <_CatalogSeed>[
          _CatalogSeed(
            itemId: '00000000-0000-4000-8000-000000000301',
            externalId: 'well_hydration',
            name: 'Hidratação & Check-in Matinal',
            subtitle: 'Rotina diária de 500 ml + meta calórica',
            category: 'hydration',
            location: GeoPointDto(lat: -3.08250, lon: -60.00850),
            peakMinute: 450,
            prefersWeekend: false,
          ),
          _CatalogSeed(
            itemId: '00000000-0000-4000-8000-000000000302',
            externalId: 'well_posture',
            name: 'Pausa Ergonômica & Alongamento',
            subtitle: 'Intervalo ativo pós-almoço (10 min)',
            category: 'ergonomics',
            location: GeoPointDto(lat: -3.13421, lon: -59.97942),
            peakMinute: 810,
            prefersWeekend: false,
          ),
          _CatalogSeed(
            itemId: '00000000-0000-4000-8000-000000000303',
            externalId: 'well_walk_pn',
            name: 'Caminhada Orla da Ponta Negra',
            subtitle: 'Cardio ao ar livre • 4 km',
            category: 'cardio',
            location: GeoPointDto(lat: -3.06639, lon: -60.10514),
            peakMinute: 1140,
            prefersWeekend: true,
          ),
          _CatalogSeed(
            itemId: '00000000-0000-4000-8000-000000000304',
            externalId: 'well_sleep',
            name: 'Descompressão & Higiene do Sono',
            subtitle: 'Preparação noturna sem telas',
            category: 'sleep',
            location: GeoPointDto(lat: -3.08250, lon: -60.00850),
            peakMinute: 1380,
            prefersWeekend: true,
            nightShiftPeak: 480,
          ),
        ],
      _ => const <_CatalogSeed>[
          _CatalogSeed(
            itemId: '00000000-0000-4000-8000-000000000101',
            externalId: 'place_studio5',
            name: 'Studio 5 Shopping e Convenções',
            subtitle: 'Av. Rodrigo Otávio, 3555 - Distrito Industrial',
            category: 'shopping',
            location: GeoPointDto(lat: -3.12801, lon: -59.98255),
            peakMinute: 1170,
            prefersWeekend: false,
          ),
          _CatalogSeed(
            itemId: '00000000-0000-4000-8000-000000000102',
            externalId: 'place_fmm_manaus',
            name: 'Fundação Matias Machline',
            subtitle: 'Av. Ministro Mário Andreazza, 916 - Distrito Industrial',
            category: 'education',
            location: GeoPointDto(lat: -3.13421, lon: -59.97942),
            peakMinute: 450,
            prefersWeekend: false,
          ),
          _CatalogSeed(
            itemId: '00000000-0000-4000-8000-000000000103',
            externalId: 'place_ponta_negra',
            name: 'Praia da Ponta Negra',
            subtitle: 'Av. Coronel Teixeira - Ponta Negra',
            category: 'leisure',
            location: GeoPointDto(lat: -3.06639, lon: -60.10514),
            peakMinute: 1185,
            prefersWeekend: true,
          ),
          _CatalogSeed(
            itemId: '00000000-0000-4000-8000-000000000104',
            externalId: 'place_parque10',
            name: 'Residência Parque 10',
            subtitle: 'Rua Alexandre Magno - Parque 10 de Novembro',
            category: 'home',
            location: GeoPointDto(lat: -3.08250, lon: -60.00850),
            peakMinute: 1110,
            prefersWeekend: false,
            nightShiftPeak: 435,
          ),
          _CatalogSeed(
            itemId: '00000000-0000-4000-8000-000000000105',
            externalId: 'place_h28',
            name: 'Hospital e Pronto-Socorro 28 de Agosto',
            subtitle: 'Av. Mário Ypiranga, 1581 - Adrianópolis',
            category: 'healthcare',
            location: GeoPointDto(lat: -3.10610, lon: -60.01120),
            peakMinute: 840,
            prefersWeekend: false,
            nightShiftPeak: 1435,
          ),
        ],
    };
  }
}

class _CatalogSeed {
  const _CatalogSeed({
    required this.itemId,
    required this.externalId,
    required this.name,
    required this.subtitle,
    required this.category,
    required this.location,
    required this.peakMinute,
    required this.prefersWeekend,
    this.nightShiftPeak,
  });

  final String itemId;
  final String externalId;
  final String name;
  final String subtitle;
  final String category;
  final GeoPointDto? location;
  final int peakMinute;
  final bool prefersWeekend;
  final int? nightShiftPeak;
}

class _ScoredSeed {
  const _ScoredSeed({
    required this.seed,
    required this.score,
    required this.reasons,
  });

  final _CatalogSeed seed;
  final double score;
  final List<String> reasons;
}
