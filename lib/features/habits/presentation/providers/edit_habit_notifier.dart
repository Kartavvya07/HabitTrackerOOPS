import 'package:flutter_riverpod/flutter_riverpod.dart';
import '../../domain/entities/habit.dart';
import '../../domain/entities/habit_color.dart';
import '../../domain/entities/habit_frequency.dart';
import '../../domain/entities/habit_type.dart';
import '../../domain/entities/habit_mode.dart';
import 'create_habit_state.dart';
import 'edit_habit_state.dart';
import 'use_case_providers.dart';

class EditHabitNotifier
    extends AutoDisposeFamilyNotifier<EditHabitState, Habit> {
  @override
  EditHabitState build(Habit arg) {
    return EditHabitState.fromHabit(arg);
  }

  void updateTitle(String title) {
    state = state.copyWith(
      title: title,
      titleError: () => null,
    );
  }

  void updateDescription(String description) {
    state = state.copyWith(description: description);
  }

  void updateIcon(String icon) {
    state = state.copyWith(icon: icon);
  }

  void updateColor(HabitColor color) {
    state = state.copyWith(color: color);
  }

  void updateFrequency(HabitFrequency frequency) {
    state = state.copyWith(frequency: frequency);
  }

  void updateSchedule({
    required String type,
    int? targetCount,
    int? intervalDays,
    int? weekdaysMask,
    int? effectiveFromEpochDay,
  }) {
    state = state.copyWith(
      scheduleType: type,
      frequency: type == 'weekly_target'
          ? HabitFrequency.weekly
          : type == 'monthly_target'
              ? HabitFrequency.monthly
              : HabitFrequency.daily,
      scheduleTargetCount: targetCount,
      scheduleIntervalDays: intervalDays,
      scheduleWeekdaysMask: weekdaysMask,
      scheduleEffectiveFromEpochDay: effectiveFromEpochDay,
      scheduleError: () => null,
    );
  }

  void updateHabitType(HabitType habitType) {
    final newTarget = habitType == HabitType.boolean ? 1 : state.targetCount;
    state = state.copyWith(
      habitType: habitType,
      targetCount: newTarget,
      targetCountError: () => null,
    );
  }

  void updateMode(HabitMode mode) => state = state.copyWith(mode: mode);
  void updateCustomUnit(String value) =>
      state = state.copyWith(customUnit: value);
  void updateAmountPerTap(int value) =>
      state = state.copyWith(amountPerTap: value);
  void updateHasDailyGoal(bool value) =>
      state = state.copyWith(hasDailyGoal: value);

  void updateTargetCount(int targetCount) {
    state = state.copyWith(
      targetCount: targetCount,
      targetCountError: () => null,
    );
  }

  void updateReminderEnabled(bool enabled) {
    state = state.copyWith(isReminderEnabled: enabled);
  }

  void updateAlarmEnabled(bool enabled) =>
      state = state.copyWith(alarmEnabled: enabled);

  void updateAlarmSound(String? uri) =>
      state = state.copyWith(alarmSoundUri: () => uri);

  void updateReminderTime(String reminderTime) {
    state = state.copyWith(reminderTime: () => reminderTime);
  }

  bool validate() {
    String? titleErr;
    String? targetCountErr;
    String? scheduleErr;

    if (state.title.trim().isEmpty) {
      titleErr = 'Title cannot be empty';
    }

    if (state.targetCount <= 0) {
      targetCountErr = 'Target count must be greater than 0';
    }
    if ((state.scheduleType == 'weekly_target' ||
            state.scheduleType == 'monthly_target') &&
        state.scheduleTargetCount <= 0) {
      scheduleErr = 'Schedule target must be greater than 0';
    }
    if (state.scheduleType == 'every_n_days' &&
        state.scheduleIntervalDays <= 0) {
      scheduleErr = 'Interval must be greater than 0';
    }
    if (state.scheduleType == 'selected_weekdays' &&
        state.scheduleWeekdaysMask == 0) {
      scheduleErr = 'Select at least one weekday';
    }

    state = state.copyWith(
      titleError: () => titleErr,
      targetCountError: () => targetCountErr,
      scheduleError: () => scheduleErr,
    );

    if (state.mode == HabitMode.custom && state.customUnit.trim().isEmpty) {
      scheduleErr = 'Enter a unit for this custom habit';
      state = state.copyWith(scheduleError: () => scheduleErr);
    }
    return titleErr == null && targetCountErr == null && scheduleErr == null;
  }

  Future<bool> saveHabit() async {
    if (state.isSubmitting) return false;

    if (!validate()) {
      return false;
    }

    state = state.copyWith(
      status: FormSubmissionStatus.submitting,
      errorMessage: () => null,
    );

    try {
      final now = DateTime.now();
      final updatedHabit = Habit(
        id: state.habitId,
        title: state.title.trim(),
        description: state.description.trim(),
        icon: state.icon,
        color: state.color,
        frequency: state.frequency,
        habitType: state.habitType,
        mode: state.mode,
        customUnit: state.customUnit,
        amountPerTap: state.amountPerTap,
        hasDailyGoal: state.hasDailyGoal,
        targetCount: state.targetCount,
        createdAt: state.createdAt,
        updatedAt: now,
        isArchived: state.isArchived,
        isReminderEnabled: state.isReminderEnabled,
        reminderTime: state.reminderTime,
        alarmEnabled: state.alarmEnabled,
        alarmSoundUri: state.alarmSoundUri,
        scheduleType: state.scheduleType,
        scheduleTargetCount: state.scheduleTargetCount,
        scheduleIntervalDays: state.scheduleIntervalDays,
        scheduleWeekdaysMask: state.scheduleWeekdaysMask,
        scheduleEffectiveFromEpochDay: state.scheduleEffectiveFromEpochDay,
      );

      final updateHabitUseCase = ref.read(updateHabitUseCaseProvider);
      await updateHabitUseCase.execute(updatedHabit);

      state = state.copyWith(status: FormSubmissionStatus.success);
      return true;
    } catch (e) {
      state = state.copyWith(
        status: FormSubmissionStatus.failure,
        errorMessage: () => e.toString(),
      );
      return false;
    }
  }

  Future<bool> archiveHabit() async {
    if (state.isSubmitting) return false;

    state = state.copyWith(
      status: FormSubmissionStatus.submitting,
      errorMessage: () => null,
    );

    try {
      final archiveHabitUseCase = ref.read(archiveHabitUseCaseProvider);
      await archiveHabitUseCase.execute(state.habitId);

      state = state.copyWith(
        isArchived: true,
        status: FormSubmissionStatus.success,
      );
      return true;
    } catch (e) {
      state = state.copyWith(
        status: FormSubmissionStatus.failure,
        errorMessage: () => e.toString(),
      );
      return false;
    }
  }

  Future<bool> restoreHabit() async {
    if (state.isSubmitting) return false;

    state = state.copyWith(
      status: FormSubmissionStatus.submitting,
      errorMessage: () => null,
    );

    try {
      final restoreHabitUseCase = ref.read(restoreHabitUseCaseProvider);
      await restoreHabitUseCase.execute(state.habitId);

      state = state.copyWith(
        isArchived: false,
        status: FormSubmissionStatus.success,
      );
      return true;
    } catch (e) {
      state = state.copyWith(
        status: FormSubmissionStatus.failure,
        errorMessage: () => e.toString(),
      );
      return false;
    }
  }

  Future<bool> deleteHabit() async {
    if (state.isSubmitting) return false;

    state = state.copyWith(
      status: FormSubmissionStatus.submitting,
      errorMessage: () => null,
    );

    try {
      final deleteHabitUseCase = ref.read(deleteHabitUseCaseProvider);
      await deleteHabitUseCase.execute(state.habitId);

      state = state.copyWith(status: FormSubmissionStatus.success);
      return true;
    } catch (e) {
      state = state.copyWith(
        status: FormSubmissionStatus.failure,
        errorMessage: () => e.toString(),
      );
      return false;
    }
  }
}

final editHabitProvider = NotifierProvider.autoDispose
    .family<EditHabitNotifier, EditHabitState, Habit>(
  EditHabitNotifier.new,
);
