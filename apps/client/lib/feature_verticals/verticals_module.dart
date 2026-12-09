import 'package:material_ui/material_ui.dart';

import '../core_contracts/dtos.dart';
import '../core_design/app_localizations.dart';

/// Multi-vertical tenant showcase presets proving RaaS domain agnosticism.
enum DemoVertical {
  mobility('rides', Icons.directions_car_filled_rounded),
  foodDelivery('food_delivery', Icons.restaurant_rounded),
  wellnessRoutine('wellness_routine', Icons.favorite_rounded);

  const DemoVertical(this.channel, this.icon);
  final String channel;
  final IconData icon;

  String label(AppStrings s) {
    return switch (this) {
      DemoVertical.mobility => s.verticalMobility,
      DemoVertical.foodDelivery => s.verticalFood,
      DemoVertical.wellnessRoutine => s.verticalWellness,
    };
  }

  String headline(AppStrings s) {
    return switch (this) {
      DemoVertical.mobility => s.mobilityHeadline,
      DemoVertical.foodDelivery => s.foodHeadline,
      DemoVertical.wellnessRoutine => s.wellnessHeadline,
    };
  }

  String searchHint(AppStrings s) {
    return switch (this) {
      DemoVertical.mobility => s.searchHintMobility,
      DemoVertical.foodDelivery => s.searchHintFood,
      DemoVertical.wellnessRoutine => s.searchHintWellness,
    };
  }
}

/// Simulated end-user behavioral personas for live extension presentations.
enum DemoPersona {
  commuter('commuter_manaus'),
  nightShift('night_shift_nurse'),
  coldStart('new_user');

  const DemoPersona(this.externalUserId);
  final String externalUserId;

  String label(AppStrings s) {
    return switch (this) {
      DemoPersona.commuter => s.personaCommuter,
      DemoPersona.nightShift => s.personaNightShift,
      DemoPersona.coldStart => s.personaColdStart,
    };
  }
}

/// Real Manaus WGS84 coordinate origins used to test geodesic route context.
enum ManausOriginPreset {
  parque10('Parque 10', GeoPointDto(lat: -3.08250, lon: -60.00850)),
  distrito('Distrito Industrial', GeoPointDto(lat: -3.13250, lon: -59.98080)),
  centro('Centro Histórico', GeoPointDto(lat: -3.13029, lon: -60.02342)),
  pontaNegra('Ponta Negra', GeoPointDto(lat: -3.06639, lon: -60.10514));

  const ManausOriginPreset(this.label, this.point);
  final String label;
  final GeoPointDto point;
}

class VerticalSwitcherBar extends StatelessWidget {
  const VerticalSwitcherBar({
    super.key,
    required this.selected,
    required this.strings,
    required this.onChanged,
  });

  final DemoVertical selected;
  final AppStrings strings;
  final ValueChanged<DemoVertical> onChanged;

  @override
  Widget build(BuildContext context) {
    return SegmentedButton<DemoVertical>(
      showSelectedIcon: false,
      segments: DemoVertical.values
          .map(
            (DemoVertical v) => ButtonSegment<DemoVertical>(
              value: v,
              icon: Icon(v.icon, size: 18),
              label: Text(
                v.label(strings),
                overflow: TextOverflow.ellipsis,
              ),
            ),
          )
          .toList(),
      selected: <DemoVertical>{selected},
      onSelectionChanged: (Set<DemoVertical> next) {
        if (next.isNotEmpty) {
          onChanged(next.first);
        }
      },
    );
  }
}
