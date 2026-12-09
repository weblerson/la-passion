import 'dart:convert';

import 'package:flutter/foundation.dart';
import 'package:shared_preferences/shared_preferences.dart';

import 'dtos.dart';
import 'recommendation_gateway.dart';

class OutboxFeedbackItem {
  const OutboxFeedbackItem({
    required this.recommendationId,
    required this.externalUserId,
    required this.outcome,
    this.itemId,
    this.rankPosition,
  });

  final String recommendationId;
  final String externalUserId;
  final String outcome;
  final String? itemId;
  final int? rankPosition;

  Map<String, dynamic> toJson() => <String, dynamic>{
        'recommendation_id': recommendationId,
        'external_user_id': externalUserId,
        'outcome': outcome,
        if (itemId != null) 'item_id': itemId,
        if (rankPosition != null) 'rank_position': rankPosition,
      };

  factory OutboxFeedbackItem.fromJson(Map<String, dynamic> json) {
    return OutboxFeedbackItem(
      recommendationId: json['recommendation_id'] as String,
      externalUserId: json['external_user_id'] as String,
      outcome: json['outcome'] as String,
      itemId: json['item_id'] as String?,
      rankPosition: (json['rank_position'] as num?)?.toInt(),
    );
  }
}

class OutboxFlushResult {
  const OutboxFlushResult({
    required this.flushedEvents,
    required this.flushedFeedback,
    required this.remainingPending,
  });

  final int flushedEvents;
  final int flushedFeedback;
  final int remainingPending;
}

/// Persistent storage abstraction for offline telemetry outbox.
abstract interface class OutboxStore {
  Future<List<IngestEventRequestDto>> loadEvents();
  Future<void> saveEvents(List<IngestEventRequestDto> events);
  Future<List<OutboxFeedbackItem>> loadFeedback();
  Future<void> saveFeedback(List<OutboxFeedbackItem> feedback);
}

class InMemoryOutboxStore implements OutboxStore {
  List<IngestEventRequestDto> _events = <IngestEventRequestDto>[];
  List<OutboxFeedbackItem> _feedback = <OutboxFeedbackItem>[];

  @override
  Future<List<IngestEventRequestDto>> loadEvents() async =>
      List<IngestEventRequestDto>.of(_events);

  @override
  Future<void> saveEvents(List<IngestEventRequestDto> events) async {
    _events = List<IngestEventRequestDto>.of(events);
  }

  @override
  Future<List<OutboxFeedbackItem>> loadFeedback() async =>
      List<OutboxFeedbackItem>.of(_feedback);

  @override
  Future<void> saveFeedback(List<OutboxFeedbackItem> feedback) async {
    _feedback = List<OutboxFeedbackItem>.of(feedback);
  }
}

class SharedPreferencesOutboxStore implements OutboxStore {
  static const String _eventsKey = 'lapassion.outbox.events.v1';
  static const String _feedbackKey = 'lapassion.outbox.feedback.v1';

  @override
  Future<List<IngestEventRequestDto>> loadEvents() async {
    final SharedPreferences prefs = await SharedPreferences.getInstance();
    final List<String> raw = prefs.getStringList(_eventsKey) ?? const <String>[];
    return raw
        .map((String s) => IngestEventRequestDto.fromJson(
              jsonDecode(s) as Map<String, dynamic>,
            ))
        .toList();
  }

  @override
  Future<void> saveEvents(List<IngestEventRequestDto> events) async {
    final SharedPreferences prefs = await SharedPreferences.getInstance();
    await prefs.setStringList(
      _eventsKey,
      events.map((IngestEventRequestDto e) => jsonEncode(e.toJson())).toList(),
    );
  }

  @override
  Future<List<OutboxFeedbackItem>> loadFeedback() async {
    final SharedPreferences prefs = await SharedPreferences.getInstance();
    final List<String> raw =
        prefs.getStringList(_feedbackKey) ?? const <String>[];
    return raw
        .map((String s) => OutboxFeedbackItem.fromJson(
              jsonDecode(s) as Map<String, dynamic>,
            ))
        .toList();
  }

  @override
  Future<void> saveFeedback(List<OutboxFeedbackItem> feedback) async {
    final SharedPreferences prefs = await SharedPreferences.getInstance();
    await prefs.setStringList(
      _feedbackKey,
      feedback.map((OutboxFeedbackItem f) => jsonEncode(f.toJson())).toList(),
    );
  }
}

/// Offline-resilient RecommendationGateway decorator buffering events & feedback locally
/// with deterministic idempotency_key guarantees and explicit reconnect flushing.
class OutboxRecommendationGateway implements RecommendationGateway {
  OutboxRecommendationGateway({
    required RecommendationGateway delegate,
    OutboxStore? store,
    bool simulateOffline = false,
  })  : _delegate = delegate,
        _store = store ?? InMemoryOutboxStore(),
        _simulateOffline = simulateOffline;

  final RecommendationGateway _delegate;
  final OutboxStore _store;
  bool _simulateOffline;

  final ValueNotifier<int> pendingCountNotifier = ValueNotifier<int>(0);
  int _keySequence = 0;

  bool get simulateOffline => _simulateOffline;

  Future<void> init() async {
    await _refreshPendingCount();
  }

  void setSimulateOffline(bool offline) {
    _simulateOffline = offline;
  }

  @override
  Future<RecommendationResultDto> queryRecommendations(
    RecommendationQueryDto query,
  ) {
    return _delegate.queryRecommendations(query);
  }

  @override
  Future<UserClustersResponseDto> fetchUserClusters(String externalUserId) {
    return _delegate.fetchUserClusters(externalUserId);
  }

  @override
  Future<MetricsSummaryDto> fetchMetricsSummary({int windowHours = 24}) {
    return _delegate.fetchMetricsSummary(windowHours: windowHours);
  }

  @override
  Future<void> recordEvent(IngestEventRequestDto event) async {
    final IngestEventRequestDto normalized = event.idempotencyKey != null &&
            event.idempotencyKey!.trim().isNotEmpty
        ? event
        : IngestEventRequestDto(
            idempotencyKey:
                'outbox-${DateTime.now().microsecondsSinceEpoch}-${++_keySequence}-${event.itemId}',
            externalUserId: event.externalUserId,
            eventType: event.eventType,
            itemId: event.itemId,
            context: event.context,
            weight: event.weight,
          );

    if (_simulateOffline) {
      await _enqueueEvent(normalized);
      return;
    }

    try {
      await _delegate.recordEvent(normalized);
    } catch (_) {
      await _enqueueEvent(normalized);
    }
  }

  @override
  Future<void> recordFeedback({
    required String recommendationId,
    required String externalUserId,
    required String outcome,
    String? itemId,
    int? rankPosition,
  }) async {
    final OutboxFeedbackItem item = OutboxFeedbackItem(
      recommendationId: recommendationId,
      externalUserId: externalUserId,
      outcome: outcome,
      itemId: itemId,
      rankPosition: rankPosition,
    );

    if (_simulateOffline) {
      await _enqueueFeedback(item);
      return;
    }

    try {
      await _delegate.recordFeedback(
        recommendationId: recommendationId,
        externalUserId: externalUserId,
        outcome: outcome,
        itemId: itemId,
        rankPosition: rankPosition,
      );
    } catch (_) {
      await _enqueueFeedback(item);
    }
  }

  Future<OutboxFlushResult> flushOutbox() async {
    if (_simulateOffline) {
      final int pending = await _refreshPendingCount();
      return OutboxFlushResult(
        flushedEvents: 0,
        flushedFeedback: 0,
        remainingPending: pending,
      );
    }

    final List<IngestEventRequestDto> events = await _store.loadEvents();
    final List<IngestEventRequestDto> remainingEvents = <IngestEventRequestDto>[];
    int flushedEvents = 0;

    for (int i = 0; i < events.length; i++) {
      try {
        await _delegate.recordEvent(events[i]);
        flushedEvents++;
      } catch (_) {
        remainingEvents.addAll(events.sublist(i));
        break;
      }
    }
    await _store.saveEvents(remainingEvents);

    final List<OutboxFeedbackItem> feedback = await _store.loadFeedback();
    final List<OutboxFeedbackItem> remainingFeedback = <OutboxFeedbackItem>[];
    int flushedFeedback = 0;

    for (int i = 0; i < feedback.length; i++) {
      final OutboxFeedbackItem entry = feedback[i];
      try {
        await _delegate.recordFeedback(
          recommendationId: entry.recommendationId,
          externalUserId: entry.externalUserId,
          outcome: entry.outcome,
          itemId: entry.itemId,
          rankPosition: entry.rankPosition,
        );
        flushedFeedback++;
      } catch (_) {
        remainingFeedback.addAll(feedback.sublist(i));
        break;
      }
    }
    await _store.saveFeedback(remainingFeedback);

    final int pending = remainingEvents.length + remainingFeedback.length;
    pendingCountNotifier.value = pending;
    return OutboxFlushResult(
      flushedEvents: flushedEvents,
      flushedFeedback: flushedFeedback,
      remainingPending: pending,
    );
  }

  Future<void> _enqueueEvent(IngestEventRequestDto event) async {
    final List<IngestEventRequestDto> existing = await _store.loadEvents();
    existing.add(event);
    await _store.saveEvents(existing);
    await _refreshPendingCount();
  }

  Future<void> _enqueueFeedback(OutboxFeedbackItem item) async {
    final List<OutboxFeedbackItem> existing = await _store.loadFeedback();
    existing.add(item);
    await _store.saveFeedback(existing);
    await _refreshPendingCount();
  }

  Future<int> _refreshPendingCount() async {
    final List<IngestEventRequestDto> events = await _store.loadEvents();
    final List<OutboxFeedbackItem> feedback = await _store.loadFeedback();
    final int total = events.length + feedback.length;
    pendingCountNotifier.value = total;
    return total;
  }
}
