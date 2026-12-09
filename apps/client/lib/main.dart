import 'dart:async';

import 'package:material_ui/material_ui.dart';

import 'core_contracts/dtos.dart';
import 'core_contracts/mock_recommendation_gateway.dart';
import 'core_contracts/recommendation_gateway.dart';
import 'core_design/app_localizations.dart';
import 'core_design/app_theme.dart';
import 'feature_mobility/mobility_module.dart';
import 'feature_simulator/simulator_module.dart';
import 'feature_verticals/verticals_module.dart';

void main() {
  runApp(LaPassionApp(gateway: MockRecommendationGateway()));
}

/// Root adaptive Flutter shell (Web/Wasm PWA + Native Android/iOS) decoupled via RecommendationGateway.
class LaPassionApp extends StatefulWidget {
  const LaPassionApp({
    super.key,
    required this.gateway,
    this.initialLocale = AppLocale.ptBr,
    this.enableNetworkMapTiles = true,
  });

  final RecommendationGateway gateway;
  final AppLocale initialLocale;
  final bool enableNetworkMapTiles;

  @override
  State<LaPassionApp> createState() => _LaPassionAppState();
}

class _LaPassionAppState extends State<LaPassionApp> {
  late AppLocale _locale = widget.initialLocale;
  ThemeMode _themeMode = ThemeMode.dark;

  @override
  Widget build(BuildContext context) {
    return MaterialApp(
      title: 'La Passion 2.0',
      debugShowCheckedModeBanner: false,
      theme: LaPassionTheme.light(),
      darkTheme: LaPassionTheme.dark(),
      themeMode: _themeMode,
      home: AdaptiveShowcasePage(
        gateway: widget.gateway,
        locale: _locale,
        isDarkMode: _themeMode == ThemeMode.dark,
        enableNetworkMapTiles: widget.enableNetworkMapTiles,
        onToggleLocale: () {
          setState(() {
            _locale =
                _locale == AppLocale.ptBr ? AppLocale.enUs : AppLocale.ptBr;
          });
        },
        onToggleTheme: () {
          setState(() {
            _themeMode = _themeMode == ThemeMode.dark
                ? ThemeMode.light
                : ThemeMode.dark;
          });
        },
      ),
    );
  }
}

class AdaptiveShowcasePage extends StatefulWidget {
  const AdaptiveShowcasePage({
    super.key,
    required this.gateway,
    required this.locale,
    required this.isDarkMode,
    required this.enableNetworkMapTiles,
    required this.onToggleLocale,
    required this.onToggleTheme,
  });

  final RecommendationGateway gateway;
  final AppLocale locale;
  final bool isDarkMode;
  final bool enableNetworkMapTiles;
  final VoidCallback onToggleLocale;
  final VoidCallback onToggleTheme;

  @override
  State<AdaptiveShowcasePage> createState() => _AdaptiveShowcasePageState();
}

class _AdaptiveShowcasePageState extends State<AdaptiveShowcasePage> {
  DemoVertical _vertical = DemoVertical.mobility;
  DemoPersona _persona = DemoPersona.commuter;
  ManausOriginPreset _origin = ManausOriginPreset.parque10;
  int _minuteOfDay = 450; // 07:30 local
  int _dayOfWeek = DateTime.wednesday;
  String _searchText = '';
  int _mobileTabIndex = 0;

  RecommendationResultDto? _recommendationsResult;
  UserClustersResponseDto? _clustersResult;
  String? _selectedItemId;
  bool _isLoading = false;
  int _requestGeneration = 0;

  @override
  void initState() {
    super.initState();
    unawaited(_refresh());
  }

  DateTime _buildSimulatedUtcInstant() {
    // 2026-12-07 is a Monday; offset (dayOfWeek - 1) maps 1..7 -> Mon..Sun cleanly.
    final int hour = (_minuteOfDay ~/ 60) % 24;
    final int minute = _minuteOfDay % 60;
    final DateTime localManaus = DateTime.utc(
      2026,
      12,
      7 + (_dayOfWeek - 1),
      hour,
      minute,
    );
    // America/Manaus is UTC-4 (240 min behind UTC).
    return localManaus.add(const Duration(hours: 4));
  }

  Future<void> _refresh() async {
    final int gen = ++_requestGeneration;
    setState(() {
      _isLoading = true;
    });

    final RecommendationQueryDto query = RecommendationQueryDto(
      externalUserId: _persona.externalUserId,
      topK: 5,
      context: RequestContextDto(
        occurredAt: _buildSimulatedUtcInstant(),
        timezone: 'America/Manaus',
        utcOffsetMinutes: -240,
        origin: _origin.point,
        channel: _vertical.channel,
      ),
    );

    try {
      final (
        RecommendationResultDto recs,
        UserClustersResponseDto clusters,
      ) = await (
        widget.gateway.queryRecommendations(query),
        widget.gateway.fetchUserClusters(_persona.externalUserId),
      ).wait;

      if (!mounted || gen != _requestGeneration) {
        return;
      }
      setState(() {
        _recommendationsResult = recs;
        _clustersResult = clusters;
        _isLoading = false;
      });
    } catch (_) {
      if (!mounted || gen != _requestGeneration) {
        return;
      }
      setState(() {
        _isLoading = false;
      });
    }
  }

  Future<void> _handleSelectRecommendation(
    ScoredRecommendationDto item,
  ) async {
    final String? recId = _recommendationsResult?.recommendationId;
    if (recId == null) {
      return;
    }

    final RequestContextDto ctx = RequestContextDto(
      occurredAt: _buildSimulatedUtcInstant(),
      timezone: 'America/Manaus',
      utcOffsetMinutes: -240,
      origin: _origin.point,
      channel: _vertical.channel,
    );

    await widget.gateway.recordEvent(
      IngestEventRequestDto(
        externalUserId: _persona.externalUserId,
        eventType: 'destination_selected',
        itemId: item.itemId,
        context: ctx,
        idempotencyKey:
            'pwa-${DateTime.now().microsecondsSinceEpoch}-${item.itemId}',
      ),
    );
    await widget.gateway.recordFeedback(
      recommendationId: recId,
      externalUserId: _persona.externalUserId,
      outcome: 'accepted',
      itemId: item.itemId,
      rankPosition: item.rank,
    );

    if (!mounted) {
      return;
    }
    setState(() {
      _selectedItemId = item.itemId;
    });
    ScaffoldMessenger.of(context).showSnackBar(
      SnackBar(
        content: Text(
          AppStrings.of(widget.locale).acceptedFeedbackBanner(item.name),
        ),
        duration: const Duration(seconds: 2),
      ),
    );
    unawaited(_refresh());
  }

  @override
  Widget build(BuildContext context) {
    final AppStrings strings = AppStrings.of(widget.locale);

    return Scaffold(
      appBar: AppBar(
        title: Row(
          children: <Widget>[
            Icon(
              Icons.explore_rounded,
              color: Theme.of(context).colorScheme.primary,
            ),
            const SizedBox(width: 8),
            Flexible(
              child: Text(
                strings.appTitle,
                overflow: TextOverflow.ellipsis,
              ),
            ),
            if (MediaQuery.sizeOf(context).width >= 680) ...<Widget>[
              const SizedBox(width: 10),
              Flexible(
                child: Text(
                  strings.subtitleBadge,
                  overflow: TextOverflow.ellipsis,
                  style: Theme.of(context).textTheme.bodySmall?.copyWith(
                        color: Theme.of(context)
                            .colorScheme
                            .onSurface
                            .withValues(alpha: 0.65),
                      ),
                ),
              ),
            ],
          ],
        ),
        actions: <Widget>[
          TextButton.icon(
            onPressed: widget.onToggleLocale,
            icon: const Icon(Icons.translate_rounded, size: 18),
            label: Text(widget.locale.label),
          ),
          IconButton(
            tooltip: widget.isDarkMode ? 'Light mode' : 'Dark mode',
            onPressed: widget.onToggleTheme,
            icon: Icon(
              widget.isDarkMode
                  ? Icons.light_mode_rounded
                  : Icons.dark_mode_rounded,
            ),
          ),
        ],
      ),
      body: LayoutBuilder(
        builder: (BuildContext context, BoxConstraints constraints) {
          final bool wide = constraints.maxWidth >= 940;
          final MobilityShowcasePane appPane = MobilityShowcasePane(
            strings: strings,
            vertical: _vertical,
            originPreset: _origin,
            searchText: _searchText,
            onSearchChanged: (String text) {
              setState(() {
                _searchText = text;
              });
            },
            onVerticalChanged: (DemoVertical v) {
              setState(() {
                _vertical = v;
                _selectedItemId = null;
              });
              unawaited(_refresh());
            },
            recommendationsResult: _recommendationsResult,
            clustersResult: _clustersResult,
            isLoading: _isLoading,
            selectedItemId: _selectedItemId,
            onSelectRecommendation: _handleSelectRecommendation,
            useNetworkMapTiles: widget.enableNetworkMapTiles,
          );

          if (wide) {
            return Row(
              children: <Widget>[
                Expanded(flex: 6, child: appPane),
                VerticalDivider(
                  width: 1,
                  color: Theme.of(context).colorScheme.outline,
                ),
                Expanded(
                  flex: 5,
                  child: SimulatorLabPane(
                    strings: strings,
                    minuteOfDay: _minuteOfDay,
                    dayOfWeek: _dayOfWeek,
                    persona: _persona,
                    originPreset: _origin,
                    recommendationsResult: _recommendationsResult,
                    clustersResult: _clustersResult,
                    onMinuteChanged: (int min) {
                      setState(() {
                        _minuteOfDay = min;
                      });
                      unawaited(_refresh());
                    },
                    onDayChanged: (int dow) {
                      setState(() {
                        _dayOfWeek = dow;
                      });
                      unawaited(_refresh());
                    },
                    onPersonaChanged: (DemoPersona p) {
                      setState(() {
                        _persona = p;
                        _selectedItemId = null;
                      });
                      unawaited(_refresh());
                    },
                    onOriginChanged: (ManausOriginPreset o) {
                      setState(() {
                        _origin = o;
                      });
                      unawaited(_refresh());
                    },
                  ),
                ),
              ],
            );
          }

          return switch (_mobileTabIndex) {
            0 => appPane,
            1 => SimulatorLabPane(
                strings: strings,
                minuteOfDay: _minuteOfDay,
                dayOfWeek: _dayOfWeek,
                persona: _persona,
                originPreset: _origin,
                recommendationsResult: _recommendationsResult,
                clustersResult: _clustersResult,
                showClusters: false,
                onMinuteChanged: (int min) {
                  setState(() {
                    _minuteOfDay = min;
                  });
                  unawaited(_refresh());
                },
                onDayChanged: (int dow) {
                  setState(() {
                    _dayOfWeek = dow;
                  });
                  unawaited(_refresh());
                },
                onPersonaChanged: (DemoPersona p) {
                  setState(() {
                    _persona = p;
                    _selectedItemId = null;
                  });
                  unawaited(_refresh());
                },
                onOriginChanged: (ManausOriginPreset o) {
                  setState(() {
                    _origin = o;
                  });
                  unawaited(_refresh());
                },
              ),
            _ => SimulatorLabPane(
                strings: strings,
                minuteOfDay: _minuteOfDay,
                dayOfWeek: _dayOfWeek,
                persona: _persona,
                originPreset: _origin,
                recommendationsResult: _recommendationsResult,
                clustersResult: _clustersResult,
                showControls: false,
                onMinuteChanged: (_) {},
                onDayChanged: (_) {},
                onPersonaChanged: (_) {},
                onOriginChanged: (_) {},
              ),
          };
        },
      ),
      bottomNavigationBar: MediaQuery.sizeOf(context).width < 940
          ? NavigationBar(
              selectedIndex: _mobileTabIndex,
              onDestinationSelected: (int index) {
                setState(() {
                  _mobileTabIndex = index;
                });
              },
              destinations: <NavigationDestination>[
                NavigationDestination(
                  icon: const Icon(Icons.explore_outlined),
                  selectedIcon: const Icon(Icons.explore_rounded),
                  label: strings.navAppPreview,
                ),
                NavigationDestination(
                  icon: const Icon(Icons.schedule_outlined),
                  selectedIcon: const Icon(Icons.schedule_rounded),
                  label: strings.navTimeTravel,
                ),
                NavigationDestination(
                  icon: const Icon(Icons.hub_outlined),
                  selectedIcon: const Icon(Icons.hub_rounded),
                  label: strings.navClusters,
                ),
              ],
            )
          : null,
    );
  }
}
