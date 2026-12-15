import 'dart:async';

import 'package:flutter/services.dart';

import '../../features/habits/domain/entities/daily_completion_stats.dart';
import '../../features/habits/domain/entities/habit.dart';
import '../../features/habits/domain/entities/habit_color.dart';
import '../../features/habits/domain/entities/habit_frequency.dart';
import '../../features/habits/domain/entities/habit_log.dart';
import '../../features/habits/domain/entities/habit_type.dart';
import '../../features/habits/domain/entities/habit_mode.dart';
import '../../features/habits/domain/entities/streak_info.dart';

/// Thin MethodChannel/EventChannel client communicating with the Java backend.
class BackendChannel {
  static const MethodChannel _methodChannel =
      MethodChannel('com.habittracker.app/backend');
  static const EventChannel _changesChannel =
      EventChannel('com.habittracker.app/events/changes');

  static final BackendChannel instance = BackendChannel._();

  BackendChannel._();

  Stream<String>? _tableChangesStream;

  /// Emits `"habits"`, `"logs"`, or `"settings"` whenever native Room/Settings data changes.
  Stream<String> get tableChanges {
    _tableChangesStream ??= _changesChannel
        .receiveBroadcastStream()
        .map((event) {
          if (event is Map && event['table'] is String) {
            return event['table'] as String;
          }
          return '';
        })
        .where((table) => table.isNotEmpty)
        .asBroadcastStream();
    return _tableChangesStream!;
  }

  Future<T?> invoke<T>(String method, [Map<String, dynamic>? arguments]) {
    return _methodChannel.invokeMethod<T>(method, arguments);
  }

  static Map<String, dynamic> habitToMap(Habit h) {
    return <String, dynamic>{
      'id': h.id,
      'title': h.title,
      'description': h.description,
      'icon': h.icon,
      'color': h.color.name,
      'frequency': h.frequency.name,
      'habitType': h.habitType.name,
      'mode': h.mode.name,
      'customUnit': h.customUnit,
      'amountPerTap': h.amountPerTap,
      'hasDailyGoal': h.hasDailyGoal,
      'targetCount': h.targetCount,
      'createdAtMillis': h.createdAt.millisecondsSinceEpoch,
      'updatedAtMillis': h.updatedAt.millisecondsSinceEpoch,
      'isArchived': h.isArchived,
      'reminderTime': h.reminderTime,
      'alarmEnabled': h.alarmEnabled,
      'alarmSoundUri': h.alarmSoundUri,
      'isReminderEnabled': h.isReminderEnabled,
      'schedule': <String, dynamic>{
        'scheduleType': h.scheduleType,
        'targetCount': h.scheduleTargetCount,
        'intervalDays': h.scheduleIntervalDays,
        'weekdaysMask': h.scheduleWeekdaysMask,
        'effectiveFromEpochDay':
            h.scheduleEffectiveFromEpochDay ?? _epochDay(h.createdAt),
      },
    };
  }

  static Habit habitFromMap(Map<Object?, Object?> map) {
    final schedule = map['schedule'] is Map
        ? (map['schedule'] as Map).cast<Object?, Object?>()
        : const <Object?, Object?>{};
    return Habit(
      id: map['id'] as String,
      title: map['title'] as String,
      description: (map['description'] as String?) ?? '',
      icon: (map['icon'] as String?) ?? 'check',
      color: HabitColor.values.firstWhere(
        (c) => c.name == map['color'],
        orElse: () => HabitColor.blue,
      ),
      frequency: HabitFrequency.values.firstWhere(
        (f) => f.name == map['frequency'],
        orElse: () => HabitFrequency.daily,
      ),
      habitType: HabitType.values.firstWhere(
        (t) => t.name == map['habitType'],
        orElse: () => HabitType.boolean,
      ),
      mode: HabitMode.values.firstWhere(
        (m) => m.name == map['mode'],
        orElse: () => HabitMode.normal,
      ),
      customUnit: (map['customUnit'] as String?) ?? '',
      amountPerTap: (map['amountPerTap'] as num?)?.toInt() ?? 1,
      hasDailyGoal: (map['hasDailyGoal'] as bool?) ?? true,
      targetCount: (map['targetCount'] as num?)?.toInt() ?? 1,
      createdAt: DateTime.fromMillisecondsSinceEpoch(
        (map['createdAtMillis'] as num).toInt(),
      ),
      updatedAt: DateTime.fromMillisecondsSinceEpoch(
        (map['updatedAtMillis'] as num).toInt(),
      ),
      isArchived: (map['isArchived'] as bool?) ?? false,
      reminderTime: map['reminderTime'] as String?,
      alarmEnabled: (map['alarmEnabled'] as bool?) ?? false,
      alarmSoundUri: map['alarmSoundUri'] as String?,
      isReminderEnabled: (map['isReminderEnabled'] as bool?) ?? false,
      scheduleType: (schedule['scheduleType'] as String?) ?? 'daily',
      scheduleTargetCount: (schedule['targetCount'] as num?)?.toInt() ?? 1,
      scheduleIntervalDays: (schedule['intervalDays'] as num?)?.toInt() ?? 1,
      scheduleWeekdaysMask: (schedule['weekdaysMask'] as num?)?.toInt() ?? 0,
      scheduleEffectiveFromEpochDay:
          (schedule['effectiveFromEpochDay'] as num?)?.toInt(),
    );
  }

  static int _epochDay(DateTime date) =>
      DateTime.utc(date.year, date.month, date.day)
          .difference(DateTime.utc(1970, 1, 1))
          .inDays;

  static Map<String, dynamic> logToMap(HabitLog l) {
    return <String, dynamic>{
      'id': l.id,
      'habitId': l.habitId,
      'targetDateMillis': l.targetDate.millisecondsSinceEpoch,
      'status': l.status.name,
      'currentValue': l.currentValue,
      'isFrozen': l.isFrozen,
    };
  }

  static HabitLog logFromMap(Map<Object?, Object?> map) {
    return HabitLog(
      id: map['id'] as String,
      habitId: map['habitId'] as String,
      targetDate: DateTime.fromMillisecondsSinceEpoch(
        (map['targetDateMillis'] as num).toInt(),
      ),
      status: HabitLogStatus.values.firstWhere(
        (s) => s.name == map['status'],
        orElse: () => HabitLogStatus.completed,
      ),
      currentValue: (map['currentValue'] as num?)?.toInt() ?? 0,
      isFrozen: (map['isFrozen'] as bool?) ?? false,
    );
  }

  static StreakInfo streakInfoFromMap(Map<Object?, Object?> map) {
    return StreakInfo(
      currentStreak: (map['currentStreak'] as num?)?.toInt() ?? 0,
      bestStreak: (map['bestStreak'] as num?)?.toInt() ?? 0,
      completionRate: (map['completionRate'] as num?)?.toDouble() ?? 0.0,
      totalCompleted: (map['totalCompleted'] as num?)?.toInt() ?? 0,
      totalScheduled: (map['totalScheduled'] as num?)?.toInt() ?? 0,
    );
  }

  static DailyCompletionStats dailyCompletionFromMap(
    Map<Object?, Object?> map,
  ) {
    return DailyCompletionStats(
      date: DateTime.fromMillisecondsSinceEpoch(
        (map['dateMillis'] as num).toInt(),
      ),
      totalHabits: (map['totalHabits'] as num?)?.toInt() ?? 0,
      completedHabits: (map['completedHabits'] as num?)?.toInt() ?? 0,
      completionPercentage:
          (map['completionPercentage'] as num?)?.toDouble() ?? 0.0,
      isFullyCompleted: (map['isFullyCompleted'] as bool?) ?? false,
    );
  }
}
