import 'package:material_ui/material_ui.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:lapassion_client/core_contracts/dtos.dart';
import 'package:lapassion_client/core_contracts/location_context_port.dart';
import 'package:lapassion_client/core_contracts/mock_recommendation_gateway.dart';
import 'package:lapassion_client/core_contracts/offline_outbox.dart';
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

  test('OutboxRecommendationGateway buffers offline telemetry and flushes idempotently', () async {
    final MockRecommendationGateway delegate = MockRecommendationGateway();
    final InMemoryOutboxStore store = InMemoryOutboxStore();
    final OutboxRecommendationGateway outbox = OutboxRecommendationGateway(
      delegate: delegate,
      store: store,
      simulateOffline: true,
    );

    await outbox.recordEvent(
      IngestEventRequestDto(
        externalUserId: 'commuter_manaus',
        eventType: 'destination_selected',
        itemId: '00000000-0000-4000-8000-000000000102',
        context: RequestContextDto(
          occurredAt: DateTime.utc(2026, 12, 9, 11, 30),
          timezone: 'America/Manaus',
          channel: 'rides',
        ),
      ),
    );
    await outbox.recordFeedback(
      recommendationId: '00000000-0000-4000-8000-000000000001',
      externalUserId: 'commuter_manaus',
      outcome: 'accepted',
      itemId: '00000000-0000-4000-8000-000000000102',
      rankPosition: 1,
    );

    expect(outbox.pendingCountNotifier.value, 2);
    final List<IngestEventRequestDto> persisted = await store.loadEvents();
    expect(persisted.single.idempotencyKey, isNotEmpty);

    outbox.setSimulateOffline(false);
    final OutboxFlushResult flushed = await outbox.flushOutbox();
    expect(flushed.flushedEvents, 1);
    expect(flushed.flushedFeedback, 1);
    expect(flushed.remainingPending, 0);
    expect(outbox.pendingCountNotifier.value, 0);

    final MetricsSummaryDto metrics = await outbox.fetchMetricsSummary();
    expect(metrics.acceptedCount, 1);
    expect(metrics.acceptanceRateAt1, 1.0);
  });

  test('StubLocationContextPort yields to Time-Travel override and resolves device GPS', () async {
    final StubLocationContextPort port = StubLocationContextPort(
      simulatedDeviceGps: const GeoPointDto(lat: -3.1190, lon: -60.0217),
    );
    const GeoPointDto demoOrigin = GeoPointDto(lat: -3.0764, lon: -60.0145);

    final LocationResolution demo = await port.resolveOrigin(
      demoFallback: demoOrigin,
      demoOverrideActive: true,
    );
    expect(demo.source, LocationSource.demoOverride);
    expect(demo.origin.lat, demoOrigin.lat);

    final LocationResolution gps = await port.resolveOrigin(
      demoFallback: demoOrigin,
      demoOverrideActive: false,
    );
    expect(gps.source, LocationSource.deviceGps);
    expect(gps.origin.lat, -3.1190);
  });

  testWidgets('M4 closed-loop dismiss, offline outbox sync, and GPS toggle work end-to-end', (
    WidgetTester tester,
  ) async {
    tester.view.physicalSize = const Size(1280, 960);
    tester.view.devicePixelRatio = 1.0;
    addTearDown(tester.view.resetPhysicalSize);
    addTearDown(tester.view.resetDevicePixelRatio);

    final OutboxRecommendationGateway outboxGateway = OutboxRecommendationGateway(
      delegate: MockRecommendationGateway(),
      store: InMemoryOutboxStore(),
    );
    final StubLocationContextPort locationPort = StubLocationContextPort(
      simulatedDeviceGps: const GeoPointDto(lat: -3.1190, lon: -60.0217),
    );

    await tester.pumpWidget(
      LaPassionApp(
        gateway: outboxGateway,
        locationPort: locationPort,
        initialLocale: AppLocale.ptBr,
        enableNetworkMapTiles: false,
      ),
    );
    await tester.pumpAndSettle();

    // 1. Toggle Device GPS -> badge & coordinates switch from simulated pin to GPS Real
    await tester.tap(find.text('Pino Demo'));
    await tester.pumpAndSettle();
    expect(find.text('GPS Real'), findsWidgets);
    expect(find.textContaining('GPS nativo ativo'), findsOneWidget);

    // 2. Toggle Offline Mode and select #1 item -> queued in outbox (2 pending)
    await tester.tap(find.text('Modo Offline (Outbox)'));
    await tester.pumpAndSettle();
    await tester.tap(find.text('Fundação Matias Machline').first);
    await tester.pumpAndSettle();
    expect(find.textContaining('Outbox offline'), findsOneWidget);
    expect(find.text('Sincronizar (2)'), findsOneWidget);

    // 3. Reconnect and flush outbox -> drops back to 0 pending
    await tester.tap(find.text('Modo Offline (Outbox)'));
    await tester.pumpAndSettle();
    await tester.tap(find.text('Sincronizar (2)'));
    await tester.pumpAndSettle();
    expect(find.text('Sincronizar (0)'), findsOneWidget);

    // 4. Tap Dismiss icon on #1 card -> demotes it down the list with dismissed cooldown pill
    await tester.tap(find.byTooltip('Dispensar sugestão').first);
    await tester.pumpAndSettle();
    expect(find.textContaining('cooldown aplicado'), findsOneWidget);
    await tester.scrollUntilVisible(
      find.text('Cooldown pós-dispensa'),
      250,
      scrollable: find.byType(Scrollable).first,
    );
    expect(find.text('Cooldown pós-dispensa'), findsOneWidget);
  });
}
