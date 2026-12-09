import 'package:material_ui/material_ui.dart';

import '../core_contracts/dtos.dart';
import '../core_design/app_localizations.dart';
import '../core_design/app_theme.dart';
import '../feature_verticals/verticals_module.dart';

/// Interactive Time-Travel Context Lab + SMILE Cluster Inspector for extension demos.
class SimulatorLabPane extends StatelessWidget {
  const SimulatorLabPane({
    super.key,
    required this.strings,
    required this.minuteOfDay,
    required this.dayOfWeek,
    required this.persona,
    required this.originPreset,
    required this.recommendationsResult,
    required this.clustersResult,
    required this.onMinuteChanged,
    required this.onDayChanged,
    required this.onPersonaChanged,
    required this.onOriginChanged,
    this.showControls = true,
    this.showClusters = true,
  });

  final AppStrings strings;
  final int minuteOfDay;
  final int dayOfWeek;
  final DemoPersona persona;
  final ManausOriginPreset originPreset;
  final RecommendationResultDto? recommendationsResult;
  final UserClustersResponseDto? clustersResult;
  final ValueChanged<int> onMinuteChanged;
  final ValueChanged<int> onDayChanged;
  final ValueChanged<DemoPersona> onPersonaChanged;
  final ValueChanged<ManausOriginPreset> onOriginChanged;
  final bool showControls;
  final bool showClusters;

  String get _formattedClock {
    final int hour = (minuteOfDay ~/ 60) % 24;
    final int min = minuteOfDay % 60;
    return '${hour.toString().padLeft(2, '0')}:${min.toString().padLeft(2, '0')}';
  }

  @override
  Widget build(BuildContext context) {
    final ThemeData theme = Theme.of(context);
    final ColorScheme scheme = theme.colorScheme;

    return ListView(
      padding: const EdgeInsets.all(16),
      children: <Widget>[
        if (showControls) ...<Widget>[
          Card(
            child: Padding(
              padding: const EdgeInsets.all(16),
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: <Widget>[
                  Row(
                    children: <Widget>[
                      Icon(Icons.schedule_rounded, color: scheme.primary),
                      const SizedBox(width: 8),
                      Expanded(
                        child: Text(
                          strings.timeTravelTitle,
                          style: theme.textTheme.titleMedium?.copyWith(
                            fontWeight: FontWeight.bold,
                          ),
                        ),
                      ),
                    ],
                  ),
                  const SizedBox(height: 14),
                  Row(
                    mainAxisAlignment: MainAxisAlignment.spaceBetween,
                    children: <Widget>[
                      Expanded(
                        child: Text(
                          strings.simulatedClock,
                          overflow: TextOverflow.ellipsis,
                        ),
                      ),
                      const SizedBox(width: 8),
                      Container(
                        padding: const EdgeInsets.symmetric(
                          horizontal: 12,
                          vertical: 4,
                        ),
                        decoration: BoxDecoration(
                          color: scheme.primary.withValues(alpha: 0.16),
                          borderRadius: BorderRadius.circular(10),
                        ),
                        child: Text(
                          _formattedClock,
                          style: theme.textTheme.titleLarge?.copyWith(
                            fontWeight: FontWeight.bold,
                            color: scheme.primary,
                            fontFeatures: const <FontFeature>[
                              FontFeature.tabularFigures(),
                            ],
                          ),
                        ),
                      ),
                    ],
                  ),
                  Slider(
                    value: minuteOfDay.toDouble().clamp(0, 1439),
                    min: 0,
                    max: 1439,
                    divisions: 96,
                    label: _formattedClock,
                    onChanged: (double value) => onMinuteChanged(value.round()),
                  ),
                  Wrap(
                    spacing: 8,
                    runSpacing: 6,
                    children: <(String, int)>[
                      ('07:30', 450),
                      ('12:15', 735),
                      ('19:30', 1170),
                      ('23:55', 1435),
                    ].map(((String, int) preset) {
                      final bool active = (minuteOfDay - preset.$2).abs() <= 10;
                      return ActionChip(
                        label: Text(preset.$1),
                        backgroundColor: active
                            ? scheme.primary.withValues(alpha: 0.20)
                            : null,
                        onPressed: () => onMinuteChanged(preset.$2),
                      );
                    }).toList(),
                  ),
                  const SizedBox(height: 14),
                  Text(
                    strings.dayOfWeekLabel,
                    style: theme.textTheme.labelLarge,
                  ),
                  const SizedBox(height: 6),
                  Wrap(
                    spacing: 6,
                    runSpacing: 6,
                    children: List<Widget>.generate(7, (int index) {
                      final int isoDow = index + 1;
                      return ChoiceChip(
                        label: Text(strings.shortDays[index]),
                        selected: dayOfWeek == isoDow,
                        onSelected: (_) => onDayChanged(isoDow),
                      );
                    }),
                  ),
                  const SizedBox(height: 14),
                  Text(
                    strings.personaLabel,
                    style: theme.textTheme.labelLarge,
                  ),
                  const SizedBox(height: 6),
                  Wrap(
                    spacing: 8,
                    runSpacing: 6,
                    children: DemoPersona.values.map((DemoPersona p) {
                      return ChoiceChip(
                        label: Text(p.label(strings)),
                        selected: persona == p,
                        onSelected: (_) => onPersonaChanged(p),
                      );
                    }).toList(),
                  ),
                  const SizedBox(height: 14),
                  Text(
                    strings.originPresetLabel,
                    style: theme.textTheme.labelLarge,
                  ),
                  const SizedBox(height: 6),
                  Wrap(
                    spacing: 8,
                    runSpacing: 6,
                    children:
                        ManausOriginPreset.values.map((ManausOriginPreset o) {
                      return ChoiceChip(
                        label: Text(o.label),
                        selected: originPreset == o,
                        onSelected: (_) => onOriginChanged(o),
                      );
                    }).toList(),
                  ),
                ],
              ),
            ),
          ),
          const SizedBox(height: 14),
        ],
        if (showClusters) _buildClusterInspector(context),
      ],
    );
  }

  Widget _buildClusterInspector(BuildContext context) {
    final ThemeData theme = Theme.of(context);
    final ColorScheme scheme = theme.colorScheme;
    final List<ClusterSummaryDto> clusters =
        clustersResult?.clusters ?? const <ClusterSummaryDto>[];
    final String strategy = recommendationsResult?.strategy ?? 'fallback_popular';
    final int latencyMs = recommendationsResult?.latencyMs ?? 0;

    return Card(
      child: Padding(
        padding: const EdgeInsets.all(16),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: <Widget>[
            Row(
              children: <Widget>[
                const Icon(Icons.hub_rounded, color: LaPassionTheme.emerald),
                const SizedBox(width: 8),
                Expanded(
                  child: Text(
                    strings.clusterInspectorTitle,
                    style: theme.textTheme.titleMedium?.copyWith(
                      fontWeight: FontWeight.bold,
                    ),
                  ),
                ),
              ],
            ),
            const SizedBox(height: 12),
            Wrap(
              spacing: 8,
              runSpacing: 6,
              children: <Widget>[
                Chip(
                  label: Text(
                    '${strings.strategyLabel}: ${strings.strategyLabelText(strategy)}',
                    style: const TextStyle(fontSize: 12),
                  ),
                ),
                Chip(
                  label: Text(
                    '${strings.latencyLabel}: $latencyMs ms',
                    style: const TextStyle(fontSize: 12),
                  ),
                ),
                if (recommendationsResult != null)
                  Chip(
                    label: Text(
                      recommendationsResult!.modelVersion,
                      style: const TextStyle(fontSize: 11),
                    ),
                  ),
              ],
            ),
            const SizedBox(height: 10),
            if (clusters.isEmpty)
              Padding(
                padding: const EdgeInsets.symmetric(vertical: 8),
                child: Text(
                  strings.coldStartEmptyClusters,
                  style: theme.textTheme.bodyMedium?.copyWith(
                    color: scheme.onSurface.withValues(alpha: 0.72),
                  ),
                ),
              )
            else
              ...clusters.map((ClusterSummaryDto cluster) {
                return Container(
                  margin: const EdgeInsets.only(bottom: 8),
                  padding: const EdgeInsets.all(12),
                  decoration: BoxDecoration(
                    color: scheme.surfaceContainerHighest.withValues(alpha: 0.65),
                    borderRadius: BorderRadius.circular(12),
                    border: Border.all(color: scheme.outline),
                  ),
                  child: Row(
                    children: <Widget>[
                      Expanded(
                        child: Column(
                          crossAxisAlignment: CrossAxisAlignment.start,
                          children: <Widget>[
                            Text(
                              cluster.label,
                              style: theme.textTheme.titleSmall?.copyWith(
                                fontWeight: FontWeight.w700,
                              ),
                            ),
                            const SizedBox(height: 2),
                            Text(
                              '${cluster.clusterId} • ${cluster.dominantHourLocal.toString().padLeft(2, '0')}h local'
                              '${cluster.centroid != null ? ' • (${cluster.centroid!.lat.toStringAsFixed(3)}, ${cluster.centroid!.lon.toStringAsFixed(3)})' : ''}',
                              style: theme.textTheme.bodySmall?.copyWith(
                                color: scheme.onSurface.withValues(alpha: 0.72),
                              ),
                            ),
                          ],
                        ),
                      ),
                      Container(
                        padding: const EdgeInsets.symmetric(
                          horizontal: 10,
                          vertical: 4,
                        ),
                        decoration: BoxDecoration(
                          color: scheme.primary.withValues(alpha: 0.16),
                          borderRadius: BorderRadius.circular(999),
                        ),
                        child: Text(
                          '${cluster.eventCount} ${strings.eventsSuffix}',
                          style: TextStyle(
                            fontSize: 11,
                            fontWeight: FontWeight.bold,
                            color: scheme.primary,
                          ),
                        ),
                      ),
                    ],
                  ),
                );
              }),
          ],
        ),
      ),
    );
  }
}
