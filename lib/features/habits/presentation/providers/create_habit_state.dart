import '../../domain/entities/habit_color.dart';
import '../../domain/entities/habit_frequency.dart';
import '../../domain/entities/habit_type.dart';
import '../../domain/entities/habit_mode.dart';

enum FormSubmissionStatus { initial, submitting, success, failure }

class CreateHabitState {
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
  final HabitMode mode;
  final String customUnit;
  final int amountPerTap;
  final bool hasDailyGoal;
  final int targetCount;
  final String? titleError;
  final String? targetCountError;
  final String? scheduleError;
  final FormSubmissionStatus status;
  final String? errorMessage;

  final bool isReminderEnabled;
  final String? reminderTime;
  final bool alarmEnabled;
  final String? alarmSoundUri;

  const CreateHabitState({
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
    this.mode = HabitMode.normal,
    this.customUnit = '',
    this.amountPerTap = 1,
    this.hasDailyGoal = true,
    this.targetCount = 1,
    this.isReminderEnabled = false,
    this.reminderTime,
    this.alarmEnabled = false,
    this.alarmSoundUri,
    this.titleError,
    this.targetCountError,
    this.scheduleError,
    this.status = FormSubmissionStatus.initial,
    this.errorMessage,
  });

  bool get isSubmitting => status == FormSubmissionStatus.submitting;

  CreateHabitState copyWith({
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
    HabitMode? mode,
    String? customUnit,
    int? amountPerTap,
    bool? hasDailyGoal,
    int? targetCount,
    bool? isReminderEnabled,
    String? Function()? reminderTime,
    bool? alarmEnabled,
    String? Function()? alarmSoundUri,
    String? Function()? titleError,
    String? Function()? targetCountError,
    String? Function()? scheduleError,
    FormSubmissionStatus? status,
    String? Function()? errorMessage,
  }) {
    return CreateHabitState(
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
      mode: mode ?? this.mode,
      customUnit: customUnit ?? this.customUnit,
      amountPerTap: amountPerTap ?? this.amountPerTap,
      hasDailyGoal: hasDailyGoal ?? this.hasDailyGoal,
      targetCount: targetCount ?? this.targetCount,
      isReminderEnabled: isReminderEnabled ?? this.isReminderEnabled,
      reminderTime: reminderTime != null ? reminderTime() : this.reminderTime,
      alarmEnabled: alarmEnabled ?? this.alarmEnabled,
      alarmSoundUri:
          alarmSoundUri != null ? alarmSoundUri() : this.alarmSoundUri,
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
