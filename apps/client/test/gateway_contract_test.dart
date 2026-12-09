import 'package:flutter_test/flutter_test.dart';
import 'package:lapassion_client/core_contracts/dtos.dart';
import 'package:lapassion_client/core_contracts/mock_recommendation_gateway.dart';
import 'package:lapassion_client/main.dart';

void main() {
  test('MockRecommendationGateway shifts rankings by time of day', () async {
    final MockRecommendationGateway gateway = MockRecommendationGateway();

    final RecommendationResultDto morning = await gateway.queryRecommendations(
      RecommendationQueryDto(
        externalUserId: 'commuter_manaus',
        context: RequestContextDto(
          occurredAt: DateTime(2026, 12, 9, 7, 30),
          timezone: 'America/Manaus',
          channel: 'rides',
        ),
      ),
    );

    final RecommendationResultDto evening = await gateway.queryRecommendations(
      RecommendationQueryDto(
        externalUserId: 'commuter_manaus',
        context: RequestContextDto(
          occurredAt: DateTime(2026, 12, 9, 19, 30),
          timezone: 'America/Manaus',
          channel: 'rides',
        ),
      ),
    );

    expect(morning.recommendations.first.externalItemId, 'place_fmm_manaus');
    expect(evening.recommendations.first.externalItemId, 'place_studio5');
  });

  testWidgets('LaPassionApp M0 shell renders mock suggestions', (
    WidgetTester tester,
  ) async {
    await tester.pumpWidget(LaPassionApp(gateway: MockRecommendationGateway()));
    await tester.pumpAndSettle();

    expect(find.text('La Passion 2.0 • M0 Shell'), findsOneWidget);
  });
}
