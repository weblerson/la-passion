import 'dtos.dart';
import 'recommendation_gateway.dart';

/// Deterministic offline RecommendationGateway used for standalone PWA demos and tests.
class MockRecommendationGateway implements RecommendationGateway {
  @override
  Future<RecommendationResultDto> queryRecommendations(
    RecommendationQueryDto query,
  ) async {
    if (query.externalUserId == 'new_user') {
      return const RecommendationResultDto(
        recommendationId: '00000000-0000-4000-8000-000000000001',
        strategy: 'fallback_popular',
        modelVersion: 'mock-v1',
        latencyMs: 2,
        recommendations: <ScoredRecommendationDto>[
          ScoredRecommendationDto(
            rank: 1,
            itemId: '00000000-0000-4000-8000-000000000101',
            externalItemId: 'place_studio5',
            name: 'Studio 5 Shopping e Convenções',
            subtitle: 'Av. Rodrigo Otávio, 3555 - Distrito Industrial',
            category: 'shopping',
            location: GeoPointDto(lat: -3.12801, lon: -59.98255),
            score: 0.45,
            confidence: 'low',
            reasonCodes: <String>['fallback_popular'],
          ),
        ],
      );
    }

    final int hour = query.context.occurredAt.toLocal().hour;
    final bool isMorning = hour >= 5 && hour < 13;

    final List<ScoredRecommendationDto> ranked = isMorning
        ? const <ScoredRecommendationDto>[
            ScoredRecommendationDto(
              rank: 1,
              itemId: '00000000-0000-4000-8000-000000000102',
              externalItemId: 'place_fmm_manaus',
              name: 'Fundação Matias Machline',
              subtitle: 'Av. Ministro Mário Andreazza, 916 - Distrito Industrial',
              category: 'education',
              location: GeoPointDto(lat: -3.13421, lon: -59.97942),
              score: 0.92,
              confidence: 'high',
              reasonCodes: <String>['weekday_morning_routine'],
            ),
            ScoredRecommendationDto(
              rank: 2,
              itemId: '00000000-0000-4000-8000-000000000101',
              externalItemId: 'place_studio5',
              name: 'Studio 5 Shopping e Convenções',
              subtitle: 'Av. Rodrigo Otávio, 3555 - Distrito Industrial',
              category: 'shopping',
              location: GeoPointDto(lat: -3.12801, lon: -59.98255),
              score: 0.34,
              confidence: 'medium',
              reasonCodes: <String>['recent_destination'],
            ),
          ]
        : const <ScoredRecommendationDto>[
            ScoredRecommendationDto(
              rank: 1,
              itemId: '00000000-0000-4000-8000-000000000101',
              externalItemId: 'place_studio5',
              name: 'Studio 5 Shopping e Convenções',
              subtitle: 'Av. Rodrigo Otávio, 3555 - Distrito Industrial',
              category: 'shopping',
              location: GeoPointDto(lat: -3.12801, lon: -59.98255),
              score: 0.88,
              confidence: 'high',
              reasonCodes: <String>['evening_leisure_routine'],
            ),
            ScoredRecommendationDto(
              rank: 2,
              itemId: '00000000-0000-4000-8000-000000000102',
              externalItemId: 'place_fmm_manaus',
              name: 'Fundação Matias Machline',
              subtitle: 'Av. Ministro Mário Andreazza, 916 - Distrito Industrial',
              category: 'education',
              location: GeoPointDto(lat: -3.13421, lon: -59.97942),
              score: 0.27,
              confidence: 'low',
              reasonCodes: <String>['recent_destination'],
            ),
          ];

    return RecommendationResultDto(
      recommendationId: '00000000-0000-4000-8000-000000000002',
      strategy: 'personalized_cluster',
      modelVersion: 'mock-v1',
      latencyMs: 3,
      recommendations: ranked.take(query.topK).toList(),
    );
  }

  @override
  Future<void> recordFeedback({
    required String recommendationId,
    required String externalUserId,
    required String outcome,
    String? itemId,
    int? rankPosition,
  }) async {}
}
