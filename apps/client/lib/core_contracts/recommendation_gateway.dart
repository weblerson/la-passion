import 'dtos.dart';

/// Abstract port isolating all Flutter UI features from backend transport details.
abstract interface class RecommendationGateway {
  Future<RecommendationResultDto> queryRecommendations(
    RecommendationQueryDto query,
  );

  Future<void> recordEvent(IngestEventRequestDto event);

  Future<void> recordFeedback({
    required String recommendationId,
    required String externalUserId,
    required String outcome,
    String? itemId,
    int? rankPosition,
  });

  Future<UserClustersResponseDto> fetchUserClusters(String externalUserId);

  Future<MetricsSummaryDto> fetchMetricsSummary({int windowHours = 24});
}
