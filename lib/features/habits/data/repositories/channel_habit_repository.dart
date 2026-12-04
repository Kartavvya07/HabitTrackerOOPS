import '../../../../core/bridge/backend_channel.dart';
import '../../domain/entities/habit.dart';
import '../../domain/entities/habit_log.dart';
import '../../domain/repositories/habit_repository.dart';

/// Thin [HabitRepository] backed by the native Java Room database via [BackendChannel].
class ChannelHabitRepository implements HabitRepository {
  final BackendChannel _channel;

  ChannelHabitRepository([BackendChannel? channel])
      : _channel = channel ?? BackendChannel.instance;

  DateTime _startOfDay(DateTime date) =>
      DateTime(date.year, date.month, date.day);

  DateTime _endOfDay(DateTime date) =>
      DateTime(date.year, date.month, date.day, 23, 59, 59, 999);

  @override
  Future<void> createHabit(Habit habit) async {
    await _channel.invoke<void>('createHabit', {
      'habit': BackendChannel.habitToMap(habit),
    });
  }

  @override
  Future<void> updateHabit(Habit habit) async {
    await _channel.invoke<void>('updateHabit', {
      'habit': BackendChannel.habitToMap(habit),
    });
  }

  @override
  Future<void> archiveHabit(String id) async {
    await _channel.invoke<void>('archiveHabit', {'id': id});
  }

  @override
  Future<void> restoreHabit(String id) async {
    await _channel.invoke<void>('restoreHabit', {'id': id});
  }

  @override
  Future<void> deleteHabit(String id) async {
    await _channel.invoke<void>('deleteHabit', {'id': id});
  }

  @override
  Future<Habit?> getHabit(String id) async {
    final map = await _channel.invoke<Map<Object?, Object?>>(
      'getHabit',
      {'id': id},
    );
    return map != null ? BackendChannel.habitFromMap(map) : null;
  }

  @override
  Future<List<Habit>> getHabits() async {
    final list = await _channel.invoke<List<Object?>>('getHabits');
    return (list ?? const [])
        .cast<Map<Object?, Object?>>()
        .map(BackendChannel.habitFromMap)
        .toList();
  }

  @override
  Stream<List<Habit>> watchHabits() async* {
    yield await getHabits();
    await for (final table in _channel.tableChanges) {
      if (table == 'habits') {
        yield await getHabits();
      }
    }
  }

  @override
  Future<List<Habit>> getActiveHabits() async {
    final list = await _channel.invoke<List<Object?>>('getActiveHabits');
    return (list ?? const [])
        .cast<Map<Object?, Object?>>()
        .map(BackendChannel.habitFromMap)
        .toList();
  }

  @override
  Stream<List<Habit>> watchActiveHabits() async* {
    yield await getActiveHabits();
    await for (final table in _channel.tableChanges) {
      if (table == 'habits') {
        yield await getActiveHabits();
      }
    }
  }

  @override
  Future<List<Habit>> getArchivedHabits() async {
    final list = await _channel.invoke<List<Object?>>('getArchivedHabits');
    return (list ?? const [])
        .cast<Map<Object?, Object?>>()
        .map(BackendChannel.habitFromMap)
        .toList();
  }

  @override
  Stream<List<Habit>> watchArchivedHabits() async* {
    yield await getArchivedHabits();
    await for (final table in _channel.tableChanges) {
      if (table == 'habits') {
        yield await getArchivedHabits();
      }
    }
  }

  @override
  Future<void> saveHabitLog(HabitLog log) async {
    await _channel.invoke<void>('saveHabitLog', {
      'log': BackendChannel.logToMap(log),
    });
  }

  @override
  Future<void> saveHabitLogs(List<HabitLog> logs) async {
    if (logs.isEmpty) return;
    await _channel.invoke<void>('saveHabitLogs', {
      'logs': logs.map(BackendChannel.logToMap).toList(),
    });
  }

  @override
  Future<void> logProgress(HabitLog log) => saveHabitLog(log);

  @override
  Future<HabitLog?> getHabitLog(String id) async {
    final map = await _channel.invoke<Map<Object?, Object?>>(
      'getHabitLog',
      {'id': id},
    );
    return map != null ? BackendChannel.logFromMap(map) : null;
  }

  @override
  Future<List<HabitLog>> getHabitLogs(String habitId) async {
    final list = await _channel.invoke<List<Object?>>(
      'getLogsForHabit',
      {'habitId': habitId},
    );
    return (list ?? const [])
        .cast<Map<Object?, Object?>>()
        .map(BackendChannel.logFromMap)
        .toList();
  }

  @override
  Future<List<HabitLog>> getLogsForHabit(String habitId) =>
      getHabitLogs(habitId);

  @override
  Stream<List<HabitLog>> watchHabitLogs(String habitId) async* {
    yield await getHabitLogs(habitId);
    await for (final table in _channel.tableChanges) {
      if (table == 'logs' || table == 'habits') {
        yield await getHabitLogs(habitId);
      }
    }
  }

  @override
  Future<void> deleteHabitLog(String id) async {
    await _channel.invoke<void>('deleteHabitLog', {'id': id});
  }

  @override
  Future<void> deleteLog(String id) => deleteHabitLog(id);

  @override
  Stream<List<HabitLog>> watchTodayLogs(DateTime date) async* {
    yield await getLogsForDate(date);
    await for (final table in _channel.tableChanges) {
      if (table == 'logs' || table == 'habits') {
        yield await getLogsForDate(date);
      }
    }
  }

  @override
  Future<List<HabitLog>> getLogsForDate(DateTime date) async {
    final list = await _channel.invoke<List<Object?>>(
      'getLogsForDate',
      {'dateMillis': date.millisecondsSinceEpoch},
    );
    return (list ?? const [])
        .cast<Map<Object?, Object?>>()
        .map(BackendChannel.logFromMap)
        .toList();
  }

  @override
  Future<List<HabitLog>> getLogsForDateRange(
    DateTime startDate,
    DateTime endDate, {
    List<String>? habitIds,
  }) async {
    final list = await _channel.invoke<List<Object?>>(
      'getLogsForDateRange',
      {
        'startMillis': _startOfDay(startDate).millisecondsSinceEpoch,
        'endMillis': _endOfDay(endDate).millisecondsSinceEpoch,
        if (habitIds != null) 'habitIds': habitIds,
      },
    );
    return (list ?? const [])
        .cast<Map<Object?, Object?>>()
        .map(BackendChannel.logFromMap)
        .toList();
  }

  @override
  Stream<List<HabitLog>> watchLogsForDateRange(
    DateTime startDate,
    DateTime endDate, {
    List<String>? habitIds,
  }) async* {
    yield await getLogsForDateRange(startDate, endDate, habitIds: habitIds);
    await for (final table in _channel.tableChanges) {
      if (table == 'logs' || table == 'habits') {
        yield await getLogsForDateRange(startDate, endDate, habitIds: habitIds);
      }
    }
  }

  @override
  Future<List<HabitLog>> getLogsForHabits(List<String> habitIds) async {
    if (habitIds.isEmpty) return [];
    final list = await _channel.invoke<List<Object?>>(
      'getLogsForHabits',
      {'habitIds': habitIds},
    );
    return (list ?? const [])
        .cast<Map<Object?, Object?>>()
        .map(BackendChannel.logFromMap)
        .toList();
  }

  @override
  Future<List<HabitLog>> getLogsForHabitAndDateRange(
    String habitId,
    DateTime startDate,
    DateTime endDate,
  ) async {
    final list = await _channel.invoke<List<Object?>>(
      'getLogsForHabitAndDateRange',
      {
        'habitId': habitId,
        'startMillis': _startOfDay(startDate).millisecondsSinceEpoch,
        'endMillis': _endOfDay(endDate).millisecondsSinceEpoch,
      },
    );
    return (list ?? const [])
        .cast<Map<Object?, Object?>>()
        .map(BackendChannel.logFromMap)
        .toList();
  }
}
