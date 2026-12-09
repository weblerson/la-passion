/// Bilingual UI localization catalog (PT-BR & EN-US) avoiding hardcoded interface strings.
enum AppLocale {
  ptBr('PT-BR'),
  enUs('EN-US');

  const AppLocale(this.label);
  final String label;
}

class AppStrings {
  const AppStrings._(this.locale);

  final AppLocale locale;

  static AppStrings of(AppLocale locale) => AppStrings._(locale);

  bool get _pt => locale == AppLocale.ptBr;

  String get appTitle => 'La Passion 2.0';
  String get subtitleBadge => _pt
      ? 'Laboratório Contextual • PWA Wasm'
      : 'Contextual RaaS Lab • Wasm PWA';

  String get navAppPreview => _pt ? 'App Cliente' : 'App Preview';
  String get navTimeTravel => _pt ? 'Time-Travel' : 'Time-Travel';
  String get navClusters => _pt ? 'Clusters' : 'Clusters';

  String get mobilityHeadline =>
      _pt ? 'Para onde vamos agora?' : 'Where to next?';
  String get foodHeadline =>
      _pt ? 'O que pedir neste horário?' : 'What to order right now?';
  String get wellnessHeadline =>
      _pt ? 'Próxima rotina sugerida' : 'Next suggested routine';

  String get searchHintMobility =>
      _pt ? 'Buscar destino em Manaus...' : 'Search Manaus destinations...';
  String get searchHintFood =>
      _pt ? 'Buscar prato ou restaurante...' : 'Search dish or restaurant...';
  String get searchHintWellness =>
      _pt ? 'Buscar hábito ou atividade...' : 'Search habit or activity...';

  String get originLabel => _pt ? 'Origem atual' : 'Current origin';
  String get topSuggestions =>
      _pt ? 'Sugestões Contextuais (Top-K)' : 'Contextual Suggestions (Top-K)';
  String get noMatches => _pt
      ? 'Nenhum item encontrado para o filtro atual.'
      : 'No recommendations match the current filter.';
  String get tapToSelectHint => _pt
      ? 'Toque para selecionar e registrar feedback em malha fechada'
      : 'Tap to accept and emit closed-loop feedback';

  String acceptedFeedbackBanner(String name) => _pt
      ? 'Destino "$name" selecionado — evento + feedback aceito!'
      : 'Selected "$name" — behavioral event + accepted feedback logged!';

  String get timeTravelTitle =>
      _pt ? 'Simulador Time-Travel & Contexto' : 'Time-Travel & Context Lab';
  String get simulatedClock =>
      _pt ? 'Relógio Simulado (Local)' : 'Simulated Local Clock';
  String get dayOfWeekLabel => _pt ? 'Dia da Semana' : 'Day of Week';
  String get personaLabel => _pt ? 'Persona Ativa' : 'Active Persona';
  String get originPresetLabel =>
      _pt ? 'Localização de Origem' : 'Origin Location';
  String get verticalLabel =>
      _pt ? 'Vertical do Tenant (RaaS)' : 'Tenant Vertical (RaaS)';
  String get clusterInspectorTitle =>
      _pt ? 'Inspetor de Clusters (SMILE)' : 'Cluster Inspector (SMILE)';
  String get strategyLabel => _pt ? 'Estratégia' : 'Strategy';
  String get latencyLabel => _pt ? 'Latência' : 'Latency';
  String get eventsSuffix => _pt ? 'eventos' : 'events';
  String get coldStartEmptyClusters => _pt
      ? 'Usuário sem histórico suficiente — fallback popular ativo.'
      : 'Cold-start user without history — fallback popular active.';

  String get verticalMobility => _pt ? 'Mobilidade' : 'Mobility';
  String get verticalFood => _pt ? 'Delivery' : 'Food Delivery';
  String get verticalWellness => _pt ? 'Saúde' : 'Wellness';

  String get personaCommuter =>
      _pt ? 'Comutador Manaus' : 'Manaus Commuter';
  String get personaNightShift =>
      _pt ? 'Plantão Noturno' : 'Night-Shift Worker';
  String get personaColdStart =>
      _pt ? 'Novo Usuário (Cold-Start)' : 'Cold-Start New User';

  List<String> get shortDays => _pt
      ? const <String>['Seg', 'Ter', 'Qua', 'Qui', 'Sex', 'Sáb', 'Dom']
      : const <String>['Mon', 'Tue', 'Wed', 'Thu', 'Fri', 'Sat', 'Sun'];

  String confidenceLabel(String confidence) {
    return switch (confidence.toLowerCase()) {
      'high' => _pt ? 'ALTA' : 'HIGH',
      'medium' => _pt ? 'MÉDIA' : 'MEDIUM',
      _ => _pt ? 'BAIXA' : 'LOW',
    };
  }

  String strategyLabelText(String strategy) {
    return switch (strategy.toLowerCase()) {
      'personalized_cluster' =>
        _pt ? 'Cluster Personalizado' : 'Personalized Cluster',
      'hybrid_cohort' => _pt ? 'Coorte Híbrida' : 'Hybrid Cohort',
      _ => _pt ? 'Fallback Popular' : 'Fallback Popular',
    };
  }

  String reasonLabel(String code) {
    return switch (code) {
      'cluster_routine_match' =>
        _pt ? 'Padrão de cluster' : 'Cluster routine match',
      'weekday_morning_routine' =>
        _pt ? 'Rotina matinal (dia útil)' : 'Weekday morning routine',
      'evening_leisure_routine' =>
        _pt ? 'Rotina noturna / lazer' : 'Evening leisure routine',
      'night_shift_continuity' =>
        _pt ? 'Virada de turno noturno' : 'Night-shift continuity',
      'weekday_routine' => _pt ? 'Rotina de dia útil' : 'Weekday routine',
      'weekend_routine' => _pt ? 'Rotina de fim de semana' : 'Weekend routine',
      'origin_proximity' => _pt ? 'Próximo à origem' : 'Near origin',
      'spatial_cluster_anchor' =>
        _pt ? 'Âncora espacial DBSCAN' : 'DBSCAN spatial anchor',
      'recent_destination' || 'recent_choice' =>
        _pt ? 'Escolha recente' : 'Recent choice',
      'fallback_popular' => _pt ? 'Popular no tenant' : 'Tenant popular',
      _ => code,
    };
  }
}
