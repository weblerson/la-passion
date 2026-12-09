/// Canonical client DTOs mirroring contracts/openapi/openapi-v1.yaml.
class GeoPointDto {
  const GeoPointDto({required this.lat, required this.lon});

  final double lat;
  final double lon;

  factory GeoPointDto.fromJson(Map<String, dynamic> json) {
    return GeoPointDto(
      lat: (json['lat'] as num).toDouble(),
      lon: (json['lon'] as num).toDouble(),
    );
  }

  Map<String, dynamic> toJson() => <String, dynamic>{'lat': lat, 'lon': lon};
}

class RequestContextDto {
  const RequestContextDto({
    required this.occurredAt,
    this.timezone,
    this.utcOffsetMinutes,
    this.origin,
    this.channel,
  });

  final DateTime occurredAt;
  final String? timezone;
  final int? utcOffsetMinutes;
  final GeoPointDto? origin;
  final String? channel;

  DateTime resolveLocalWallClock() {
    if (utcOffsetMinutes != null) {
      return occurredAt.toUtc().add(Duration(minutes: utcOffsetMinutes!));
    }
    return occurredAt.toLocal();
  }

  factory RequestContextDto.fromJson(Map<String, dynamic> json) {
    final Object? rawOrigin = json['origin'];
    return RequestContextDto(
      occurredAt: DateTime.parse(json['occurred_at'] as String),
      timezone: json['timezone'] as String?,
      utcOffsetMinutes: (json['utc_offset_minutes'] as num?)?.toInt(),
      origin: rawOrigin is Map<String, dynamic>
          ? GeoPointDto.fromJson(rawOrigin)
          : null,
      channel: json['channel'] as String?,
    );
  }

  Map<String, dynamic> toJson() => <String, dynamic>{
        'occurred_at': occurredAt.toUtc().toIso8601String(),
        if (timezone != null) 'timezone': timezone,
        if (utcOffsetMinutes != null) 'utc_offset_minutes': utcOffsetMinutes,
        if (origin != null) 'origin': origin!.toJson(),
        if (channel != null) 'channel': channel,
      };
}

class RecommendationQueryDto {
  const RecommendationQueryDto({
    required this.externalUserId,
    required this.context,
    this.topK = 5,
  });

  final String externalUserId;
  final int topK;
  final RequestContextDto context;

  Map<String, dynamic> toJson() => <String, dynamic>{
        'external_user_id': externalUserId,
        'top_k': topK,
        'context': context.toJson(),
      };
}

class IngestEventRequestDto {
  const IngestEventRequestDto({
    required this.externalUserId,
    required this.eventType,
    required this.itemId,
    required this.context,
    this.idempotencyKey,
    this.weight = 1.0,
  });

  final String? idempotencyKey;
  final String externalUserId;
  final String eventType;
  final String itemId;
  final RequestContextDto context;
  final double weight;

  factory IngestEventRequestDto.fromJson(Map<String, dynamic> json) {
    return IngestEventRequestDto(
      idempotencyKey: json['idempotency_key'] as String?,
      externalUserId: json['external_user_id'] as String,
      eventType: json['event_type'] as String,
      itemId: json['item_id'] as String,
      context: RequestContextDto.fromJson(
        json['context'] as Map<String, dynamic>,
      ),
      weight: (json['weight'] as num?)?.toDouble() ?? 1.0,
    );
  }

  Map<String, dynamic> toJson() => <String, dynamic>{
        if (idempotencyKey != null) 'idempotency_key': idempotencyKey,
        'external_user_id': externalUserId,
        'event_type': eventType,
        'item_id': itemId,
        'context': context.toJson(),
        'weight': weight,
      };
}

class ScoredRecommendationDto {
  const ScoredRecommendationDto({
    required this.rank,
    required this.itemId,
    required this.name,
    required this.score,
    required this.confidence,
    required this.reasonCodes,
    this.externalItemId,
    this.subtitle,
    this.category,
    this.location,
  });

  final int rank;
  final String itemId;
  final String? externalItemId;
  final String name;
  final String? subtitle;
  final String? category;
  final GeoPointDto? location;
  final double score;
  final String confidence;
  final List<String> reasonCodes;

  factory ScoredRecommendationDto.fromJson(Map<String, dynamic> json) {
    final Object? rawLocation = json['location'];
    final List<dynamic> rawReasons =
        (json['reason_codes'] as List<dynamic>?) ?? const <dynamic>[];
    return ScoredRecommendationDto(
      rank: (json['rank'] as num).toInt(),
      itemId: json['item_id'] as String,
      externalItemId: json['external_item_id'] as String?,
      name: json['name'] as String,
      subtitle: json['subtitle'] as String?,
      category: json['category'] as String?,
      location: rawLocation is Map<String, dynamic>
          ? GeoPointDto.fromJson(rawLocation)
          : null,
      score: (json['score'] as num).toDouble(),
      confidence: json['confidence'] as String,
      reasonCodes: rawReasons.map((Object? e) => e.toString()).toList(),
    );
  }
}

class RecommendationResultDto {
  const RecommendationResultDto({
    required this.recommendationId,
    required this.strategy,
    required this.modelVersion,
    required this.latencyMs,
    required this.recommendations,
  });

  final String recommendationId;
  final String strategy;
  final String modelVersion;
  final int latencyMs;
  final List<ScoredRecommendationDto> recommendations;

  factory RecommendationResultDto.fromJson(Map<String, dynamic> json) {
    final List<dynamic> rawItems =
        (json['recommendations'] as List<dynamic>?) ?? const <dynamic>[];
    return RecommendationResultDto(
      recommendationId: json['recommendation_id'] as String,
      strategy: json['strategy'] as String,
      modelVersion: json['model_version'] as String,
      latencyMs: (json['latency_ms'] as num).toInt(),
      recommendations: rawItems
          .whereType<Map<String, dynamic>>()
          .map(ScoredRecommendationDto.fromJson)
          .toList(),
    );
  }
}

class ClusterSummaryDto {
  const ClusterSummaryDto({
    required this.clusterId,
    required this.label,
    required this.eventCount,
    required this.dominantHourLocal,
    this.dominantDayOfWeek,
    this.centroid,
    this.topItemIds = const <String>[],
  });

  final String clusterId;
  final String label;
  final int eventCount;
  final int dominantHourLocal;
  final int? dominantDayOfWeek;
  final GeoPointDto? centroid;
  final List<String> topItemIds;

  factory ClusterSummaryDto.fromJson(Map<String, dynamic> json) {
    final Object? rawCentroid = json['centroid'];
    final List<dynamic> rawTop =
        (json['top_item_ids'] as List<dynamic>?) ?? const <dynamic>[];
    return ClusterSummaryDto(
      clusterId: json['cluster_id'] as String,
      label: json['label'] as String,
      eventCount: (json['event_count'] as num).toInt(),
      dominantHourLocal: (json['dominant_hour_local'] as num).toInt(),
      dominantDayOfWeek: (json['dominant_day_of_week'] as num?)?.toInt(),
      centroid: rawCentroid is Map<String, dynamic>
          ? GeoPointDto.fromJson(rawCentroid)
          : null,
      topItemIds: rawTop.map((Object? e) => e.toString()).toList(),
    );
  }
}

class UserClustersResponseDto {
  const UserClustersResponseDto({
    required this.externalUserId,
    required this.modelVersion,
    required this.clusters,
  });

  final String externalUserId;
  final String modelVersion;
  final List<ClusterSummaryDto> clusters;

  factory UserClustersResponseDto.fromJson(Map<String, dynamic> json) {
    final List<dynamic> rawClusters =
        (json['clusters'] as List<dynamic>?) ?? const <dynamic>[];
    return UserClustersResponseDto(
      externalUserId: json['external_user_id'] as String,
      modelVersion: json['model_version'] as String,
      clusters: rawClusters
          .whereType<Map<String, dynamic>>()
          .map(ClusterSummaryDto.fromJson)
          .toList(),
    );
  }
}

class MetricsSummaryDto {
  const MetricsSummaryDto({
    required this.windowHours,
    required this.totalQueries,
    required this.impressions,
    required this.acceptedCount,
    required this.dismissedCount,
    required this.overriddenCount,
    required this.acceptanceRateAt1,
    required this.acceptanceRateAtK,
    required this.fallbackRatio,
    required this.cacheHitRatio,
    required this.latencyP50Ms,
    required this.latencyP95Ms,
  });

  final int windowHours;
  final int totalQueries;
  final int impressions;
  final int acceptedCount;
  final int dismissedCount;
  final int overriddenCount;
  final double acceptanceRateAt1;
  final double acceptanceRateAtK;
  final double fallbackRatio;
  final double cacheHitRatio;
  final double latencyP50Ms;
  final double latencyP95Ms;

  factory MetricsSummaryDto.fromJson(Map<String, dynamic> json) {
    return MetricsSummaryDto(
      windowHours: (json['window_hours'] as num?)?.toInt() ?? 24,
      totalQueries: (json['total_queries'] as num?)?.toInt() ?? 0,
      impressions: (json['impressions'] as num?)?.toInt() ?? 0,
      acceptedCount: (json['accepted_count'] as num?)?.toInt() ?? 0,
      dismissedCount: (json['dismissed_count'] as num?)?.toInt() ?? 0,
      overriddenCount: (json['overridden_count'] as num?)?.toInt() ?? 0,
      acceptanceRateAt1:
          (json['acceptance_rate_at_1'] as num?)?.toDouble() ?? 0.0,
      acceptanceRateAtK:
          (json['acceptance_rate_at_k'] as num?)?.toDouble() ?? 0.0,
      fallbackRatio: (json['fallback_ratio'] as num?)?.toDouble() ?? 0.0,
      cacheHitRatio: (json['cache_hit_ratio'] as num?)?.toDouble() ?? 0.0,
      latencyP50Ms: (json['latency_p50_ms'] as num?)?.toDouble() ?? 0.0,
      latencyP95Ms: (json['latency_p95_ms'] as num?)?.toDouble() ?? 0.0,
    );
  }
}
