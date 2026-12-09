import 'package:material_ui/material_ui.dart';

import 'core_contracts/dtos.dart';
import 'core_contracts/mock_recommendation_gateway.dart';
import 'core_contracts/recommendation_gateway.dart';
import 'core_design/app_theme.dart';

void main() {
  runApp(LaPassionApp(gateway: MockRecommendationGateway()));
}

/// Root M0 shell proving modular gateway decoupling across Web/Wasm and mobile.
class LaPassionApp extends StatelessWidget {
  const LaPassionApp({super.key, required this.gateway});

  final RecommendationGateway gateway;

  @override
  Widget build(BuildContext context) {
    return MaterialApp(
      title: 'La Passion 2.0',
      theme: LaPassionTheme.dark(),
      home: _FoundationHomePage(gateway: gateway),
    );
  }
}

class _FoundationHomePage extends StatefulWidget {
  const _FoundationHomePage({required this.gateway});

  final RecommendationGateway gateway;

  @override
  State<_FoundationHomePage> createState() => _FoundationHomePageState();
}

class _FoundationHomePageState extends State<_FoundationHomePage> {
  late Future<RecommendationResultDto> _previewFuture;

  @override
  void initState() {
    super.initState();
    _previewFuture = widget.gateway.queryRecommendations(
      RecommendationQueryDto(
        externalUserId: 'commuter_manaus',
        context: RequestContextDto(
          occurredAt: DateTime.utc(2026, 12, 9, 11, 30),
          timezone: 'America/Manaus',
          channel: 'rides',
        ),
      ),
    );
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(title: const Text('La Passion 2.0 • M0 Shell')),
      body: FutureBuilder<RecommendationResultDto>(
        future: _previewFuture,
        builder: (
          BuildContext context,
          AsyncSnapshot<RecommendationResultDto> snapshot,
        ) {
          if (!snapshot.hasData) {
            return const Center(child: CircularProgressIndicator());
          }
          final RecommendationResultDto data = snapshot.data!;
          return ListView.builder(
            padding: const EdgeInsets.all(16),
            itemCount: data.recommendations.length,
            itemBuilder: (BuildContext context, int index) {
              final ScoredRecommendationDto item = data.recommendations[index];
              return Card(
                child: ListTile(
                  leading: CircleAvatar(child: Text('${item.rank}')),
                  title: Text(item.name),
                  subtitle: Text(item.subtitle ?? ''),
                  trailing: Text('${(item.score * 100).round()}%'),
                ),
              );
            },
          );
        },
      ),
    );
  }
}
