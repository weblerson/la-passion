import 'dart:convert';

import 'package:http/http.dart' as http;

import 'dtos.dart';
import 'recommendation_gateway.dart';

/// Live HTTP/JSON RecommendationGateway bound to contracts/openapi/openapi-v1.yaml.
class HttpRecommendationGateway implements RecommendationGateway {
  HttpRecommendationGateway({
    required this.baseUrl,
    required this.apiKey,
    http.Client? client,
  }) : _client = client ?? http.Client();

  final String baseUrl;
  final String apiKey;
  final http.Client _client;

  Map<String, String> get _headers => <String, String>{
        'Content-Type': 'application/json; charset=utf-8',
        'X-API-Key': apiKey,
      };

  @override
  Future<RecommendationResultDto> queryRecommendations(
    RecommendationQueryDto query,
  ) async {
    final Uri uri = Uri.parse('$baseUrl/v1/recommendations/query');
    final http.Response response = await _client.post(
      uri,
      headers: _headers,
      body: jsonEncode(query.toJson()),
    );
    if (response.statusCode < 200 || response.statusCode >= 300) {
      throw StateError('Recommendation query failed (${response.statusCode})');
    }
    final Map<String, dynamic> decoded =
        jsonDecode(response.body) as Map<String, dynamic>;
    return RecommendationResultDto.fromJson(decoded);
  }

  @override
  Future<void> recordEvent(IngestEventRequestDto event) async {
    final Uri uri = Uri.parse('$baseUrl/v1/events');
    final http.Response response = await _client.post(
      uri,
      headers: _headers,
      body: jsonEncode(event.toJson()),
    );
    if (response.statusCode < 200 || response.statusCode >= 300) {
      throw StateError('Event ingestion failed (${response.statusCode})');
    }
  }

  @override
  Future<void> recordFeedback({
    required String recommendationId,
    required String externalUserId,
    required String outcome,
    String? itemId,
    int? rankPosition,
  }) async {
    final Uri uri = Uri.parse('$baseUrl/v1/feedback');
    final http.Response response = await _client.post(
      uri,
      headers: _headers,
      body: jsonEncode(<String, dynamic>{
        'recommendation_id': recommendationId,
        'external_user_id': externalUserId,
        'outcome': outcome,
        if (itemId != null) 'item_id': itemId,
        if (rankPosition != null) 'rank_position': rankPosition,
      }),
    );
    if (response.statusCode < 200 || response.statusCode >= 300) {
      throw StateError('Feedback recording failed (${response.statusCode})');
    }
  }

  @override
  Future<UserClustersResponseDto> fetchUserClusters(
    String externalUserId,
  ) async {
    final Uri uri = Uri.parse(
      '$baseUrl/v1/users/${Uri.encodeComponent(externalUserId)}/clusters',
    );
    final http.Response response = await _client.get(uri, headers: _headers);
    if (response.statusCode < 200 || response.statusCode >= 300) {
      throw StateError('Cluster inspection failed (${response.statusCode})');
    }
    final Map<String, dynamic> decoded =
        jsonDecode(response.body) as Map<String, dynamic>;
    return UserClustersResponseDto.fromJson(decoded);
  }

  @override
  Future<MetricsSummaryDto> fetchMetricsSummary({int windowHours = 24}) async {
    final Uri uri = Uri.parse(
      '$baseUrl/v1/metrics/summary?window_hours=$windowHours',
    );
    final http.Response response = await _client.get(uri, headers: _headers);
    if (response.statusCode < 200 || response.statusCode >= 300) {
      throw StateError('Metrics summary failed (${response.statusCode})');
    }
    final Map<String, dynamic> decoded =
        jsonDecode(response.body) as Map<String, dynamic>;
    return MetricsSummaryDto.fromJson(decoded);
  }
}
