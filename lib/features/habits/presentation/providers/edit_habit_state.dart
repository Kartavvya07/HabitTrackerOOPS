import '../../domain/entities/habit.dart';
import '../../domain/entities/habit_color.dart';
import '../../domain/entities/habit_frequency.dart';
import '../../domain/entities/habit_type.dart';
import 'create_habit_state.dart';

class EditHabitState {
  final String habitId;
  final String title;
  final String description;
  final String icon;
  final HabitColor color;
  final HabitFrequency frequency;
  final String scheduleType;
  final int scheduleTargetCount;
  final int scheduleIntervalDays;
  final int scheduleWeekdaysMask;
  final int? scheduleEffectiveFromEpochDay;
  final HabitType habitType;
  final int targetCount;
  final DateTime createdAt;
  final bool isArchived;
  final bool isReminderEnabled;
  final String? reminderTime;
  final String? titleError;
  final String? targetCountError;
  final String? scheduleError;
  final FormSubmissionStatus status;
  final String? errorMessage;

  const EditHabitState({
    required this.habitId,
    this.title = '',
    this.description = '',
    this.icon = 'check',
    this.color = HabitColor.blue,
    this.frequency = HabitFrequency.daily,
    this.scheduleType = 'daily',
    this.scheduleTargetCount = 1,
    this.scheduleIntervalDays = 1,
    this.scheduleWeekdaysMask = 0,
    this.scheduleEffectiveFromEpochDay,
    this.habitType = HabitType.boolean,
    this.targetCount = 1,
    required this.createdAt,
    this.isArchived = false,
    this.isReminderEnabled = false,
    this.reminderTime,
    this.titleError,
    this.targetCountError,
    this.scheduleError,
    this.status = FormSubmissionStatus.initial,
    this.errorMessage,
  });

  factory EditHabitState.fromHabit(Habit habit) {
    return EditHabitState(
      habitId: habit.id,
      title: habit.title,
      description: habit.description,
      icon: habit.icon,
      color: habit.color,
      frequency: habit.frequency,
      scheduleType: habit.scheduleType,
      scheduleTargetCount: habit.scheduleTargetCount,
      scheduleIntervalDays: habit.scheduleIntervalDays,
      scheduleWeekdaysMask: habit.scheduleWeekdaysMask,
      scheduleEffectiveFromEpochDay: habit.scheduleEffectiveFromEpochDay ??
          DateTime.utc(habit.createdAt.year, habit.createdAt.month,
                  habit.createdAt.day)
              .difference(DateTime.utc(1970, 1, 1))
              .inDays,
      habitType: habit.habitType,
      targetCount: habit.targetCount,
      createdAt: habit.createdAt,
      isArchived: habit.isArchived,
      isReminderEnabled: habit.isReminderEnabled,
      reminderTime: habit.reminderTime,
    );
  }

  bool get isSubmitting => status == FormSubmissionStatus.submitting;

  EditHabitState copyWith({
    String? title,
    String? description,
    String? icon,
    HabitColor? color,
    HabitFrequency? frequency,
    String? scheduleType,
    int? scheduleTargetCount,
    int? scheduleIntervalDays,
    int? scheduleWeekdaysMask,
    int? scheduleEffectiveFromEpochDay,
    HabitType? habitType,
    int? targetCount,
    bool? isArchived,
    bool? isReminderEnabled,
    String? Function()? reminderTime,
    String? Function()? titleError,
    String? Function()? targetCountError,
    String? Function()? scheduleError,
    FormSubmissionStatus? status,
    String? Function()? errorMessage,
  }) {
    return EditHabitState(
      habitId: habitId,
      title: title ?? this.title,
      description: description ?? this.description,
      icon: icon ?? this.icon,
      color: color ?? this.color,
      frequency: frequency ?? this.frequency,
      scheduleType: scheduleType ?? this.scheduleType,
      scheduleTargetCount: scheduleTargetCount ?? this.scheduleTargetCount,
      scheduleIntervalDays: scheduleIntervalDays ?? this.scheduleIntervalDays,
      scheduleWeekdaysMask: scheduleWeekdaysMask ?? this.scheduleWeekdaysMask,
      scheduleEffectiveFromEpochDay:
          scheduleEffectiveFromEpochDay ?? this.scheduleEffectiveFromEpochDay,
      habitType: habitType ?? this.habitType,
      targetCount: targetCount ?? this.targetCount,
      createdAt: createdAt,
      isArchived: isArchived ?? this.isArchived,
      isReminderEnabled: isReminderEnabled ?? this.isReminderEnabled,
      reminderTime: reminderTime != null ? reminderTime() : this.reminderTime,
      titleError: titleError != null ? titleError() : this.titleError,
      targetCountError:
          targetCountError != null ? targetCountError() : this.targetCountError,
      scheduleError:
          scheduleError != null ? scheduleError() : this.scheduleError,
      status: status ?? this.status,
      errorMessage: errorMessage != null ? errorMessage() : this.errorMessage,
    );
  }
}
