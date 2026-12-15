import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../../../core/bridge/backend_channel.dart';
import '../../domain/entities/daily_completion_stats.dart';
import '../../domain/entities/habit_log.dart';
import 'habit_providers.dart';
import 'use_case_providers.dart';

final selectedDashboardDateProvider = StateProvider<DateTime>((ref) {
  final today = DateTime.now();
  return DateTime(today.year, today.month, today.day);
});

final scheduleStatusProvider =
    FutureProvider.family<Map<Object?, Object?>?, String>(
  (ref, habitId) async {
    final date = ref.watch(selectedDashboardDateProvider);
    ref.watch(todayLogsStreamProvider);
    return BackendChannel.instance.invoke<Map<Object?, Object?>>(
      'getScheduleStatus',
      {
        'habitId': habitId,
        'dateMillis': DateTime(date.year, date.month, date.day, 12)
            .millisecondsSinceEpoch,
      },
    );
  },
);

/// Stream provider exposing today's habit log entries.
final todayLogsStreamProvider = StreamProvider<List<HabitLog>>((ref) {
  final repository = ref.watch(habitRepositoryProvider);
  final date = ref.watch(selectedDashboardDateProvider);
  return repository.watchTodayLogs(date);
});

/// Reactive stream provider for aggregated daily habit completion statistics.
///
/// Automatically recomputes whenever the list of habits or today's log entries change.
final todayCompletionsProvider =
    StreamProvider<DailyCompletionStats>((ref) async* {
  ref.watch(habitsStreamProvider);
  ref.watch(todayLogsStreamProvider);
  final date = ref.watch(selectedDashboardDateProvider);
  final useCase = ref.watch(getDailyCompletionUseCaseProvider);
  yield await useCase.execute(targetDate: date);
});
