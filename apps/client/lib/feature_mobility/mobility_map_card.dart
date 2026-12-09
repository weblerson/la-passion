import 'package:material_ui/material_ui.dart';
import 'package:flutter_map/flutter_map.dart';
import 'package:latlong2/latlong.dart';

import '../core_contracts/dtos.dart';
import '../core_design/app_theme.dart';

/// Wasm-safe interactive OpenStreetMap card rendering current user origin,
/// top-K ranked destinations, and discovered SMILE spatial cluster halos.
class MobilityMapCard extends StatelessWidget {
  const MobilityMapCard({
    super.key,
    required this.origin,
    required this.recommendations,
    required this.clusters,
    this.selectedItemId,
    this.useNetworkTiles = true,
  });

  final GeoPointDto origin;
  final List<ScoredRecommendationDto> recommendations;
  final List<ClusterSummaryDto> clusters;
  final String? selectedItemId;
  final bool useNetworkTiles;

  @override
  Widget build(BuildContext context) {
    final LatLng center = LatLng(origin.lat, origin.lon);
    final ColorScheme scheme = Theme.of(context).colorScheme;

    final List<CircleMarker> clusterHalos = clusters
        .where((ClusterSummaryDto c) => c.centroid != null)
        .map(
          (ClusterSummaryDto c) => CircleMarker(
            point: LatLng(c.centroid!.lat, c.centroid!.lon),
            radius: 260,
            useRadiusInMeter: true,
            color: LaPassionTheme.primaryBlue.withValues(alpha: 0.16),
            borderColor: LaPassionTheme.primaryBlue.withValues(alpha: 0.70),
            borderStrokeWidth: 1.5,
          ),
        )
        .toList();

    final List<Marker> markers = <Marker>[
      Marker(
        point: center,
        width: 34,
        height: 34,
        child: Tooltip(
          message: 'Origin',
          child: Container(
            decoration: BoxDecoration(
              color: Colors.white,
              shape: BoxShape.circle,
              border: Border.all(color: scheme.primary, width: 3),
              boxShadow: const <BoxShadow>[
                BoxShadow(blurRadius: 6, color: Colors.black38),
              ],
            ),
            child: Icon(Icons.my_location, size: 16, color: scheme.primary),
          ),
        ),
      ),
      ...recommendations
          .where((ScoredRecommendationDto rec) => rec.location != null)
          .map((ScoredRecommendationDto rec) {
        final bool isSelected = rec.itemId == selectedItemId;
        final Color badgeColor = isSelected
            ? LaPassionTheme.emerald
            : LaPassionTheme.confidenceColor(rec.confidence);
        return Marker(
          point: LatLng(rec.location!.lat, rec.location!.lon),
          width: 34,
          height: 34,
          child: Tooltip(
            message: '#${rec.rank} ${rec.name}',
            child: Container(
              decoration: BoxDecoration(
                color: badgeColor,
                shape: BoxShape.circle,
                border: Border.all(color: Colors.white, width: 2),
                boxShadow: const <BoxShadow>[
                  BoxShadow(blurRadius: 6, color: Colors.black45),
                ],
              ),
              alignment: Alignment.center,
              child: Text(
                '${rec.rank}',
                style: const TextStyle(
                  color: Colors.white,
                  fontWeight: FontWeight.bold,
                  fontSize: 12,
                ),
              ),
            ),
          ),
        );
      }),
    ];

    return ClipRRect(
      borderRadius: BorderRadius.circular(16),
      child: Container(
        height: 205,
        decoration: BoxDecoration(
          color: scheme.surfaceContainerHighest,
          borderRadius: BorderRadius.circular(16),
          border: Border.all(color: scheme.outline),
        ),
        child: Stack(
          children: <Widget>[
            FlutterMap(
              key: ValueKey<String>(
                '${origin.lat.toStringAsFixed(4)},${origin.lon.toStringAsFixed(4)}',
              ),
              options: MapOptions(
                initialCenter: center,
                initialZoom: 11.7,
                interactionOptions: const InteractionOptions(
                  flags: InteractiveFlag.pinchZoom | InteractiveFlag.drag,
                ),
              ),
              children: <Widget>[
                if (useNetworkTiles)
                  TileLayer(
                    urlTemplate:
                        'https://tile.openstreetmap.org/{z}/{x}/{y}.png',
                    userAgentPackageName: 'io.lapassion.client',
                  ),
                if (clusterHalos.isNotEmpty) CircleLayer(circles: clusterHalos),
                MarkerLayer(markers: markers),
              ],
            ),
            Positioned(
              right: 10,
              bottom: 8,
              child: Container(
                padding:
                    const EdgeInsets.symmetric(horizontal: 8, vertical: 4),
                decoration: BoxDecoration(
                  color: Colors.black.withValues(alpha: 0.65),
                  borderRadius: BorderRadius.circular(8),
                ),
                child: const Text(
                  'OpenStreetMap • WGS84',
                  style: TextStyle(color: Colors.white, fontSize: 10),
                ),
              ),
            ),
          ],
        ),
      ),
    );
  }
}
