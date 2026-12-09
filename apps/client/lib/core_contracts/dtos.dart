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
    this.origin,
    this.channel,
  });

  final DateTime occurredAt;
  final String? timezone;
  final GeoPointDto? origin;
  final String? channel;

  Map<String, dynamic> toJson() => <String, dynamic>{
        'occurred_at': occurredAt.toUtc().toIso8601String(),
        if (timezone != null) 'timezone': timezone,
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
