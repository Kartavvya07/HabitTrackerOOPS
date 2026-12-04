import 'package:flutter_riverpod/flutter_riverpod.dart';
import '../../data/repositories/channel_habit_repository.dart';
import '../../domain/entities/habit.dart';
import '../../domain/repositories/habit_repository.dart';

final habitRepositoryProvider = Provider<HabitRepository>((ref) {
  return ChannelHabitRepository();
});

final habitsStreamProvider = StreamProvider<List<Habit>>((ref) {
  final repository = ref.watch(habitRepositoryProvider);
  return repository.watchActiveHabits();
});

final archivedHabitsProvider = StreamProvider<List<Habit>>((ref) {
  final repository = ref.watch(habitRepositoryProvider);
  return repository.watchArchivedHabits();
});

