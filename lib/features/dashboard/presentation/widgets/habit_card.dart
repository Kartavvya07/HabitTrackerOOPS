import 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../../../core/utils/duration_formatter.dart';
import '../../../../core/bridge/backend_channel.dart';
import '../../../habits/domain/entities/habit.dart';
import '../../../habits/domain/entities/habit_duration.dart';
import '../../../habits/domain/entities/habit_frequency.dart';
import '../../../habits/domain/entities/habit_log.dart';
import '../../../habits/domain/entities/habit_type.dart';
import '../../../habits/presentation/extensions/habit_color_extension.dart';
import '../../../habits/presentation/extensions/habit_icon_extension.dart';
import '../../../habits/presentation/providers/habit_completion_provider.dart';
import '../../../habits/presentation/providers/streak_provider.dart';
import '../../../habits/presentation/providers/timer_countdown_notifier.dart';
import '../../../habits/presentation/providers/use_case_providers.dart';
import '../../../habits/presentation/widgets/numeric_progress_bottom_sheet.dart';
import '../../../habits/presentation/widgets/timer_progress_bottom_sheet.dart';
import '../../../habits/presentation/widgets/past_date_progress_editor.dart';
import '../../../settings/presentation/providers/vacation_mode_provider.dart';
import 'streak_badge.dart';

/// Material 3 Habit Card widget with interactive quick completion toggle.
class HabitCard extends ConsumerStatefulWidget {
  final Habit habit;
  final VoidCallback? onTap;

  const HabitCard({
    super.key,
    required this.habit,
    this.onTap,
  });

  @override
  ConsumerState<HabitCard> createState() => _HabitCardState();
}

class _HabitCardState extends ConsumerState<HabitCard> {
  bool _isLoading = false;

  String _formatFrequency(HabitFrequency frequency) {
    switch (frequency) {
      case HabitFrequency.daily:
        return 'Daily';
      case HabitFrequency.weekly:
        return 'Weekly';
      case HabitFrequency.monthly:
        return 'Monthly';
    }
  }

  String _formatHabitType(HabitType type) {
    switch (type) {
      case HabitType.boolean:
        return 'Yes/No';
      case HabitType.numeric:
        return 'Numeric';
      case HabitType.timer:
        return 'Timer';
    }
  }

  String? _formatTargetValue(
    Habit habit,
    int currentValue,
    TimerCountdownState? timerState,
  ) {
    switch (habit.habitType) {
      case HabitType.numeric:
        return '$currentValue / ${habit.targetCount}';

      case HabitType.timer:
        if (timerState != null) {
          switch (timerState.status) {
            case TimerCountdownStatus.running:
              final remaining = timerState.remainingSeconds;
              final timeStr = remaining < 60
                  ? DurationFormatter.formatHuman(remaining)
                  : DurationFormatter.formatClock(remaining);
              return '⏱ $timeStr remaining';

            case TimerCountdownStatus.paused:
              final remaining = timerState.remainingSeconds;
              final timeStr = remaining < 60
                  ? DurationFormatter.formatHuman(remaining)
                  : DurationFormatter.formatClock(remaining);
              return 'Paused • $timeStr remaining';

            case TimerCountdownStatus.completed:
              final targetDuration = HabitDuration(habit.targetCount);
              return '${targetDuration.formatted()} / ${targetDuration.formatted()}';

            case TimerCountdownStatus.initial:
              final currentDuration = HabitDuration(currentValue);
              final targetDuration = HabitDuration(habit.targetCount);
              return '${currentDuration.formatted()} / ${targetDuration.formatted()}';
          }
        }
        final currentDuration = HabitDuration(currentValue);
        final targetDuration = HabitDuration(habit.targetCount);
        return '${currentDuration.formatted()} / ${targetDuration.formatted()}';

      case HabitType.boolean:
        return null;
    }
  }

  Future<void> _toggleBooleanCompletion(bool currentlyCompleted) async {
    if (_isLoading) return;
    HapticFeedback.mediumImpact();
    setState(() {
      _isLoading = true;
    });

    try {
      final useCase = ref.read(logHabitProgressUseCaseProvider);
      final newStatus =
          currentlyCompleted ? HabitLogStatus.failed : HabitLogStatus.completed;
      final newValue = currentlyCompleted ? 0 : 1;

      await useCase.execute(
        habitId: widget.habit.id,
        targetDate: ref.read(selectedDashboardDateProvider),
        status: newStatus,
        value: newValue,
      );
    } catch (e) {
      if (mounted) {
        ScaffoldMessenger.of(context).showSnackBar(
          SnackBar(
            content: Text('Failed to update habit progress: $e'),
            backgroundColor: Theme.of(context).colorScheme.error,
          ),
        );
      }
    } finally {
      if (mounted) {
        setState(() {
          _isLoading = false;
        });
      }
    }
  }

  Future<void> _undoPastDateChange(
    DateTime date,
    PastDateEditResult change,
  ) async {
    final targetDateMillis =
        DateTime(date.year, date.month, date.day, 12).millisecondsSinceEpoch;
    try {
      if (change.previousLog == null) {
        await BackendChannel.instance.invoke<void>('deleteProgressForDate', {
          'habitId': widget.habit.id,
          'targetDateMillis': targetDateMillis,
        });
      } else {
        final oldLog = change.previousLog!;
        await BackendChannel.instance.invoke<Map<Object?, Object?>>(
          'updateProgressForDate',
          {
            'habitId': widget.habit.id,
            'targetDateMillis': targetDateMillis,
            'currentValue': oldLog.currentValue,
            'status': oldLog.status.name,
            'isFrozen': oldLog.isFrozen,
          },
        );
      }
    } catch (error) {
      if (mounted) {
        ScaffoldMessenger.of(context).showSnackBar(
          SnackBar(content: Text('Could not undo this correction: $error')),
        );
      }
    }
  }

  Future<void> _onCardTapped(BuildContext context, HabitLog? currentLog) async {
    if (widget.onTap != null) {
      widget.onTap!();
      return;
    }

    final selectedDate = ref.read(selectedDashboardDateProvider);
    final now = DateTime.now();
    final today = DateTime(now.year, now.month, now.day);
    if (selectedDate.isBefore(today)) {
      final change = await showModalBottomSheet<PastDateEditResult>(
        context: context,
        isScrollControlled: true,
        useSafeArea: true,
        builder: (_) => PastDateProgressEditor(
          habit: widget.habit,
          date: selectedDate,
          log: currentLog,
        ),
      );
      if (change != null && context.mounted) {
        ScaffoldMessenger.of(context).showSnackBar(
          SnackBar(
            content: const Text('Past progress updated'),
            action: SnackBarAction(
              label: 'Undo',
              onPressed: () => _undoPastDateChange(selectedDate, change),
            ),
          ),
        );
      }
      return;
    }

    switch (widget.habit.habitType) {
      case HabitType.boolean:
        final isCompleted = currentLog?.status == HabitLogStatus.completed;
        _toggleBooleanCompletion(isCompleted);
        break;
      case HabitType.numeric:
        NumericProgressBottomSheet.show(
          context,
          habit: widget.habit,
          initialLog: currentLog,
        );
        break;
      case HabitType.timer:
        TimerProgressBottomSheet.show(
          context,
          habit: widget.habit,
          initialLog: currentLog,
        );
        break;
    }
  }

  @override
  Widget build(BuildContext context) {
    final theme = Theme.of(context);
    final accentColor = widget.habit.color.color;
    final frequencyText = _formatFrequency(widget.habit.frequency);
    final typeText = _formatHabitType(widget.habit.habitType);

    final asyncTodayLogs = ref.watch(todayLogsStreamProvider);
    final asyncScheduleStatus =
        ref.watch(scheduleStatusProvider(widget.habit.id));
    final scheduleStatus = asyncScheduleStatus.valueOrNull;
    final scheduleText = switch (widget.habit.scheduleType) {
      'selected_weekdays' => 'Selected days',
      'weekly_target' => '${widget.habit.scheduleTargetCount} / week',
      'monthly_target' => '${widget.habit.scheduleTargetCount} / month',
      'every_n_days' => 'Every ${widget.habit.scheduleIntervalDays} days',
      _ => 'Daily',
    };
    final scheduleProgress = scheduleStatus == null
        ? null
        : '${scheduleStatus['completedCount'] ?? 0}/${scheduleStatus['targetCount'] ?? 1} - ${scheduleStatus['periodStatus'] ?? 'inProgress'}';
    final logs = asyncTodayLogs.valueOrNull ?? [];
    HabitLog? currentLog;
    for (final l in logs) {
      if (l.habitId == widget.habit.id) {
        currentLog = l;
        break;
      }
    }

    TimerCountdownState? timerState;
    if (widget.habit.habitType == HabitType.timer) {
      final params = TimerCountdownParams(
        habit: widget.habit,
        initialLog: currentLog,
      );
      timerState = ref.watch(timerCountdownProvider(params));
    }

    final asyncStreak = ref.watch(streakProvider(widget.habit.id));
    final streak = asyncStreak.valueOrNull;
    final currentStreak = streak?.currentStreak ?? 0;
    final isVacationModeActive = ref.watch(vacationModeProvider);
    final isProtected = isVacationModeActive || currentLog?.isFrozen == true;

    final currentValue = currentLog?.currentValue ?? 0;
    final isCompleted = currentLog?.status == HabitLogStatus.completed ||
        (timerState?.status == TimerCountdownStatus.completed);
    final targetText =
        _formatTargetValue(widget.habit, currentValue, timerState);

    return Semantics(
      label:
          'Habit ${widget.habit.title}, $frequencyText frequency, $typeText type, streak $currentStreak days${targetText != null ? ', $targetText' : ''}, ${isCompleted ? 'completed' : 'not completed'}',
      button: true,
      child: Card(
        elevation: 1,
        margin: const EdgeInsets.symmetric(horizontal: 16, vertical: 6),
        shape: RoundedRectangleBorder(
          borderRadius: BorderRadius.circular(16),
          side: BorderSide(
            color: isCompleted
                ? accentColor.withValues(alpha: 0.5)
                : theme.colorScheme.outlineVariant.withValues(alpha: 0.5),
            width: isCompleted ? 1.5 : 1.0,
          ),
        ),
        clipBehavior: Clip.antiAlias,
        child: InkWell(
          onTap: () => _onCardTapped(context, currentLog),
          borderRadius: BorderRadius.circular(16),
          child: Padding(
            padding: const EdgeInsets.all(16.0),
            child: Row(
              crossAxisAlignment: CrossAxisAlignment.center,
              children: [
                // Color accent & Icon avatar
                Container(
                  width: 48,
                  height: 48,
                  decoration: BoxDecoration(
                    color: isCompleted
                        ? accentColor
                        : accentColor.withValues(alpha: 0.15),
                    borderRadius: BorderRadius.circular(12),
                  ),
                  child: Icon(
                    widget.habit.icon.toIconData,
                    color: isCompleted ? Colors.white : accentColor,
                    size: 24,
                  ),
                ),
                const SizedBox(width: 16),
                // Content area
                Expanded(
                  child: Column(
                    crossAxisAlignment: CrossAxisAlignment.start,
                    mainAxisAlignment: MainAxisAlignment.center,
                    children: [
                      Text(
                        widget.habit.title,
                        style: theme.textTheme.titleMedium?.copyWith(
                          fontWeight: FontWeight.w600,
                          decoration:
                              isCompleted ? TextDecoration.lineThrough : null,
                          color: isCompleted
                              ? theme.colorScheme.onSurface
                                  .withValues(alpha: 0.6)
                              : theme.colorScheme.onSurface,
                        ),
                        maxLines: 1,
                        overflow: TextOverflow.ellipsis,
                      ),
                      if (widget.habit.description.isNotEmpty) ...[
                        const SizedBox(height: 4),
                        Text(
                          widget.habit.description,
                          style: theme.textTheme.bodySmall?.copyWith(
                            color: theme.colorScheme.onSurfaceVariant,
                          ),
                          maxLines: 2,
                          overflow: TextOverflow.ellipsis,
                        ),
                      ],
                      const SizedBox(height: 10),
                      // Metadata chips row
                      Wrap(
                        spacing: 8,
                        runSpacing: 6,
                        crossAxisAlignment: WrapCrossAlignment.center,
                        children: [
                          StreakBadge(
                            streakCount: currentStreak,
                            isProtected: isProtected,
                          ),
                          _MetaBadge(
                            label: scheduleText,
                            backgroundColor:
                                theme.colorScheme.secondaryContainer,
                            foregroundColor:
                                theme.colorScheme.onSecondaryContainer,
                          ),
                          if (scheduleProgress != null)
                            _MetaBadge(
                              label: scheduleProgress,
                              backgroundColor:
                                  theme.colorScheme.tertiaryContainer,
                              foregroundColor:
                                  theme.colorScheme.onTertiaryContainer,
                            ),
                          if (asyncScheduleStatus.isLoading)
                            Text(
                              'Loading schedule status',
                              style: theme.textTheme.labelSmall,
                            ),
                          if (asyncScheduleStatus.hasError)
                            TextButton(
                              onPressed: () => ref.invalidate(
                                scheduleStatusProvider(widget.habit.id),
                              ),
                              child: const Text('Schedule unavailable - Retry'),
                            ),
                          _MetaBadge(
                            label: typeText,
                            backgroundColor:
                                theme.colorScheme.surfaceContainerHigh,
                            foregroundColor: theme.colorScheme.onSurfaceVariant,
                          ),
                          if (targetText != null)
                            _MetaBadge(
                              label: targetText,
                              backgroundColor:
                                  accentColor.withValues(alpha: 0.1),
                              foregroundColor: accentColor,
                            ),
                        ],
                      ),
                    ],
                  ),
                ),
                const SizedBox(width: 12),
                // Quick Completion Toggle Button
                _CompletionToggle(
                  habit: widget.habit,
                  isCompleted: isCompleted,
                  isLoading: _isLoading,
                  accentColor: accentColor,
                  onToggle: () {
                    final selectedDate =
                        ref.read(selectedDashboardDateProvider);
                    final now = DateTime.now();
                    final today = DateTime(now.year, now.month, now.day);
                    if (selectedDate.isBefore(today)) {
                      _onCardTapped(context, currentLog);
                    } else if (widget.habit.habitType == HabitType.boolean) {
                      _toggleBooleanCompletion(isCompleted);
                    } else {
                      _onCardTapped(context, currentLog);
                    }
                  },
                ),
              ],
            ),
          ),
        ),
      ),
    );
  }
}

class _CompletionToggle extends StatelessWidget {
  final Habit habit;
  final bool isCompleted;
  final bool isLoading;
  final Color accentColor;
  final VoidCallback onToggle;

  const _CompletionToggle({
    required this.habit,
    required this.isCompleted,
    required this.isLoading,
    required this.accentColor,
    required this.onToggle,
  });

  @override
  Widget build(BuildContext context) {
    if (isLoading) {
      return SizedBox(
        width: 36,
        height: 36,
        child: Padding(
          padding: const EdgeInsets.all(8.0),
          child: CircularProgressIndicator(
            strokeWidth: 2.5,
            color: accentColor,
          ),
        ),
      );
    }

    return Semantics(
      button: true,
      checked: isCompleted,
      label: 'Toggle ${habit.title} completion',
      child: IconButton(
        onPressed: onToggle,
        icon: AnimatedSwitcher(
          duration: const Duration(milliseconds: 250),
          transitionBuilder: (child, animation) => ScaleTransition(
            scale: animation,
            child: child,
          ),
          child: isCompleted
              ? Icon(
                  Icons.check_circle,
                  key: const ValueKey('completed'),
                  color: accentColor,
                  size: 32,
                )
              : Icon(
                  Icons.circle_outlined,
                  key: const ValueKey('uncompleted'),
                  color: Theme.of(context).colorScheme.outline,
                  size: 32,
                ),
        ),
        tooltip: isCompleted ? 'Completed (Tap to undo)' : 'Mark Completed',
      ),
    );
  }
}

class _MetaBadge extends StatelessWidget {
  final String label;
  final Color backgroundColor;
  final Color foregroundColor;

  const _MetaBadge({
    required this.label,
    required this.backgroundColor,
    required this.foregroundColor,
  });

  @override
  Widget build(BuildContext context) {
    return Container(
      padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 4),
      decoration: BoxDecoration(
        color: backgroundColor,
        borderRadius: BorderRadius.circular(8),
      ),
      child: Text(
        label,
        style: Theme.of(context).textTheme.labelSmall?.copyWith(
              color: foregroundColor,
              fontWeight: FontWeight.w500,
            ),
      ),
    );
  }
}
