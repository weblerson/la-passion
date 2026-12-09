import 'package:material_ui/material_ui.dart';

import '../core_contracts/dtos.dart';
import '../core_design/app_localizations.dart';
import '../core_design/app_theme.dart';
import '../feature_verticals/verticals_module.dart';
import 'mobility_map_card.dart';

/// Uber-inspired contextual showcase supporting search filtering, map preview,
/// confidence indicators, reason pills, and 1-tap closed-loop feedback capture.
class MobilityShowcasePane extends StatelessWidget {
  const MobilityShowcasePane({
    super.key,
    required this.strings,
    required this.vertical,
    required this.originPreset,
    this.activeOriginPoint,
    this.originBadgeLabel,
    required this.searchText,
    required this.onSearchChanged,
    required this.onVerticalChanged,
    required this.recommendationsResult,
    required this.clustersResult,
    required this.isLoading,
    required this.selectedItemId,
    required this.onSelectRecommendation,
    this.onDismissRecommendation,
    required this.useNetworkMapTiles,
  });

  final AppStrings strings;
  final DemoVertical vertical;
  final ManausOriginPreset originPreset;
  final GeoPointDto? activeOriginPoint;
  final String? originBadgeLabel;
  final String searchText;
  final ValueChanged<String> onSearchChanged;
  final ValueChanged<DemoVertical> onVerticalChanged;
  final RecommendationResultDto? recommendationsResult;
  final UserClustersResponseDto? clustersResult;
  final bool isLoading;
  final String? selectedItemId;
  final ValueChanged<ScoredRecommendationDto> onSelectRecommendation;
  final ValueChanged<ScoredRecommendationDto>? onDismissRecommendation;
  final bool useNetworkMapTiles;

  @override
  Widget build(BuildContext context) {
    final ThemeData theme = Theme.of(context);
    final ColorScheme scheme = theme.colorScheme;
    final List<ScoredRecommendationDto> allRecs =
        recommendationsResult?.recommendations ??
            const <ScoredRecommendationDto>[];
    final String normalizedSearch = searchText.trim().toLowerCase();
    final List<ScoredRecommendationDto> filtered = normalizedSearch.isEmpty
        ? allRecs
        : allRecs.where((ScoredRecommendationDto item) {
            return item.name.toLowerCase().contains(normalizedSearch) ||
                (item.subtitle?.toLowerCase().contains(normalizedSearch) ??
                    false) ||
                (item.category?.toLowerCase().contains(normalizedSearch) ??
                    false);
          }).toList();

    return ListView(
      padding: const EdgeInsets.all(16),
      children: <Widget>[
        Row(
          children: <Widget>[
            Expanded(
              child: Text(
                vertical.headline(strings),
                style: theme.textTheme.headlineSmall?.copyWith(
                  fontWeight: FontWeight.bold,
                ),
              ),
            ),
            Chip(
              avatar: Icon(Icons.near_me, size: 16, color: scheme.primary),
              label: Text(
                originBadgeLabel ?? originPreset.label,
                style: const TextStyle(fontSize: 12),
              ),
              visualDensity: VisualDensity.compact,
            ),
          ],
        ),
        const SizedBox(height: 10),
        VerticalSwitcherBar(
          selected: vertical,
          strings: strings,
          onChanged: onVerticalChanged,
        ),
        const SizedBox(height: 12),
        TextField(
          onChanged: onSearchChanged,
          decoration: InputDecoration(
            prefixIcon: const Icon(Icons.search),
            hintText: vertical.searchHint(strings),
            filled: true,
            fillColor: scheme.surface,
            border: OutlineInputBorder(
              borderRadius: BorderRadius.circular(14),
              borderSide: BorderSide(color: scheme.outline),
            ),
            contentPadding:
                const EdgeInsets.symmetric(horizontal: 14, vertical: 12),
          ),
        ),
        const SizedBox(height: 12),
        MobilityMapCard(
          origin: activeOriginPoint ?? originPreset.point,
          recommendations: filtered,
          clusters:
              clustersResult?.clusters ?? const <ClusterSummaryDto>[],
          selectedItemId: selectedItemId,
          useNetworkTiles: useNetworkMapTiles,
        ),
        const SizedBox(height: 14),
        Row(
          children: <Widget>[
            Expanded(
              child: Text(
                strings.topSuggestions,
                style: theme.textTheme.titleMedium?.copyWith(
                  fontWeight: FontWeight.w700,
                ),
              ),
            ),
            if (isLoading)
              const SizedBox(
                width: 16,
                height: 16,
                child: CircularProgressIndicator(strokeWidth: 2),
              ),
          ],
        ),
        const SizedBox(height: 4),
        Text(
          strings.tapToSelectHint,
          style: theme.textTheme.bodySmall?.copyWith(
            color: scheme.onSurface.withValues(alpha: 0.70),
          ),
        ),
        const SizedBox(height: 10),
        if (filtered.isEmpty && !isLoading)
          Card(
            child: Padding(
              padding: const EdgeInsets.all(20),
              child: Text(strings.noMatches),
            ),
          )
        else
          ...filtered.map(
            (ScoredRecommendationDto item) => _RecommendationCard(
              item: item,
              strings: strings,
              isSelected: item.itemId == selectedItemId,
              onTap: () => onSelectRecommendation(item),
              onDismiss: onDismissRecommendation == null
                  ? null
                  : () => onDismissRecommendation!(item),
            ),
          ),
      ],
    );
  }
}

class _RecommendationCard extends StatelessWidget {
  const _RecommendationCard({
    required this.item,
    required this.strings,
    required this.isSelected,
    required this.onTap,
    this.onDismiss,
  });

  final ScoredRecommendationDto item;
  final AppStrings strings;
  final bool isSelected;
  final VoidCallback onTap;
  final VoidCallback? onDismiss;

  @override
  Widget build(BuildContext context) {
    final ThemeData theme = Theme.of(context);
    final ColorScheme scheme = theme.colorScheme;
    final Color confColor = LaPassionTheme.confidenceColor(item.confidence);

    return Card(
      margin: const EdgeInsets.only(bottom: 10),
      shape: RoundedRectangleBorder(
        borderRadius: BorderRadius.circular(16),
        side: BorderSide(
          color: isSelected ? LaPassionTheme.emerald : scheme.outline,
          width: isSelected ? 2 : 1,
        ),
      ),
      child: InkWell(
        borderRadius: BorderRadius.circular(16),
        onTap: onTap,
        child: Padding(
          padding: const EdgeInsets.all(14),
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: <Widget>[
              Row(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: <Widget>[
                  CircleAvatar(
                    radius: 16,
                    backgroundColor:
                        item.rank == 1 ? scheme.primary : scheme.surfaceContainerHighest,
                    child: Text(
                      '#${item.rank}',
                      style: TextStyle(
                        fontSize: 12,
                        fontWeight: FontWeight.bold,
                        color: item.rank == 1 ? Colors.white : scheme.onSurface,
                      ),
                    ),
                  ),
                  const SizedBox(width: 12),
                  Expanded(
                    child: Column(
                      crossAxisAlignment: CrossAxisAlignment.start,
                      children: <Widget>[
                        Text(
                          item.name,
                          style: theme.textTheme.titleSmall?.copyWith(
                            fontWeight: FontWeight.bold,
                          ),
                        ),
                        if (item.subtitle != null && item.subtitle!.isNotEmpty)
                          Padding(
                            padding: const EdgeInsets.only(top: 2),
                            child: Text(
                              item.subtitle!,
                              style: theme.textTheme.bodySmall?.copyWith(
                                color: scheme.onSurface.withValues(alpha: 0.72),
                              ),
                            ),
                          ),
                      ],
                    ),
                  ),
                  const SizedBox(width: 8),
                  Row(
                    mainAxisSize: MainAxisSize.min,
                    children: <Widget>[
                      Container(
                        padding: const EdgeInsets.symmetric(
                          horizontal: 8,
                          vertical: 3,
                        ),
                        decoration: BoxDecoration(
                          color: confColor.withValues(alpha: 0.16),
                          borderRadius: BorderRadius.circular(999),
                          border: Border.all(
                            color: confColor.withValues(alpha: 0.55),
                          ),
                        ),
                        child: Text(
                          '${strings.confidenceLabel(item.confidence)} • ${(item.score * 100).round()}%',
                          style: TextStyle(
                            fontSize: 11,
                            fontWeight: FontWeight.bold,
                            color: confColor,
                          ),
                        ),
                      ),
                      if (onDismiss != null) ...<Widget>[
                        const SizedBox(width: 4),
                        IconButton(
                          tooltip: strings.dismissTooltip,
                          visualDensity: VisualDensity.compact,
                          padding: EdgeInsets.zero,
                          constraints: const BoxConstraints(
                            minWidth: 28,
                            minHeight: 28,
                          ),
                          icon: Icon(
                            Icons.close_rounded,
                            size: 16,
                            color: scheme.onSurface.withValues(alpha: 0.65),
                          ),
                          onPressed: onDismiss,
                        ),
                      ],
                    ],
                  ),
                ],
              ),
              const SizedBox(height: 10),
              ClipRRect(
                borderRadius: BorderRadius.circular(4),
                child: LinearProgressIndicator(
                  value: item.score.clamp(0.0, 1.0),
                  minHeight: 5,
                  backgroundColor: scheme.surfaceContainerHighest,
                  valueColor: AlwaysStoppedAnimation<Color>(confColor),
                ),
              ),
              if (item.reasonCodes.isNotEmpty) ...<Widget>[
                const SizedBox(height: 10),
                Wrap(
                  spacing: 6,
                  runSpacing: 6,
                  children: item.reasonCodes.map((String code) {
                    return Container(
                      padding: const EdgeInsets.symmetric(
                        horizontal: 8,
                        vertical: 4,
                      ),
                      decoration: BoxDecoration(
                        color: scheme.surfaceContainerHighest,
                        borderRadius: BorderRadius.circular(8),
                      ),
                      child: Text(
                        strings.reasonLabel(code),
                        style: const TextStyle(fontSize: 11),
                      ),
                    );
                  }).toList(),
                ),
              ],
            ],
          ),
        ),
      ),
    );
  }
}
