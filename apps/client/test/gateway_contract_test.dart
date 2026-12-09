import 'package:material_ui/material_ui.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:lapassion_client/core_contracts/dtos.dart';
import 'package:lapassion_client/core_contracts/mock_recommendation_gateway.dart';
import 'package:lapassion_client/core_design/app_localizations.dart';
import 'package:lapassion_client/main.dart';

void main() {
  test('MockRecommendationGateway shifts rankings by time of day and vertical', () async {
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

    final RecommendationResultDto foodNoon = await gateway.queryRecommendations(
      RecommendationQueryDto(
        externalUserId: 'commuter_manaus',
        context: RequestContextDto(
          occurredAt: DateTime(2026, 12, 9, 12, 15),
          timezone: 'America/Manaus',
          channel: 'food_delivery',
        ),
      ),
    );

    final RecommendationResultDto coldStart = await gateway.queryRecommendations(
      RecommendationQueryDto(
        externalUserId: 'new_user',
        context: RequestContextDto(
          occurredAt: DateTime(2026, 12, 9, 12, 0),
          timezone: 'America/Manaus',
          channel: 'rides',
        ),
      ),
    );

    expect(morning.recommendations.first.externalItemId, 'place_fmm_manaus');
    expect(evening.recommendations.first.externalItemId, 'place_studio5');
    expect(foodNoon.recommendations.first.externalItemId, 'food_poke_bowl');
    expect(coldStart.strategy, 'fallback_popular');
  });

  testWidgets('LaPassionApp renders wide Time-Travel lab, shifts time, and records feedback', (
    WidgetTester tester,
  ) async {
    tester.view.physicalSize = const Size(1280, 900);
    tester.view.devicePixelRatio = 1.0;
    addTearDown(tester.view.resetPhysicalSize);
    addTearDown(tester.view.resetDevicePixelRatio);

    await tester.pumpWidget(
      LaPassionApp(
        gateway: MockRecommendationGateway(),
        initialLocale: AppLocale.ptBr,
        enableNetworkMapTiles: false,
      ),
    );
    await tester.pumpAndSettle();

    // Initially 07:30 weekday -> Fundacao Matias Machline ranks #1
    expect(find.text('La Passion 2.0'), findsOneWidget);
    expect(find.text('Fundação Matias Machline'), findsOneWidget);
    expect(find.text('Inspetor de Clusters (SMILE)'), findsOneWidget);

    // Time-travel to 19:30 -> Studio 5 rises to #1
    await tester.tap(find.text('19:30'));
    await tester.pumpAndSettle();
    expect(find.text('Studio 5 Shopping e Convenções'), findsOneWidget);

    // Switch vertical to Food Delivery -> Manaus Poke / Pizzaria rendered
    await tester.tap(find.text('Delivery'));
    await tester.pumpAndSettle();
    expect(find.text('Pizzaria Ponta Negra'), findsOneWidget);

    // Tap first card to emit behavioral event + accepted feedback
    await tester.tap(find.text('Pizzaria Ponta Negra').first);
    await tester.pumpAndSettle();
    expect(find.textContaining('feedback aceito'), findsOneWidget);

    // Toggle locale PT-BR -> EN-US
    await tester.tap(find.text('PT-BR'));
    await tester.pumpAndSettle();
    expect(find.text('Time-Travel & Context Lab'), findsOneWidget);
  });

  testWidgets('LaPassionApp adapts to narrow mobile viewport with NavigationBar tabs', (
    WidgetTester tester,
  ) async {
    tester.view.physicalSize = const Size(420, 840);
    tester.view.devicePixelRatio = 1.0;
    addTearDown(tester.view.resetPhysicalSize);
    addTearDown(tester.view.resetDevicePixelRatio);

    await tester.pumpWidget(
      LaPassionApp(
        gateway: MockRecommendationGateway(),
        initialLocale: AppLocale.ptBr,
        enableNetworkMapTiles: false,
      ),
    );
    await tester.pumpAndSettle();

    expect(find.byType(NavigationBar), findsOneWidget);
    await tester.tap(find.text('Time-Travel'));
    await tester.pumpAndSettle();
    await tester.tap(find.text('Plantão Noturno'));
    await tester.pumpAndSettle();
    await tester.tap(find.text('Clusters'));
    await tester.pumpAndSettle();
    expect(find.textContaining('Night Shift Routine'), findsOneWidget);
  });
}
