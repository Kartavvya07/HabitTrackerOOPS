import 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../../../core/utils/duration_formatter.dart';
import '../../../../core/bridge/backend_channel.dart';
import '../../../habits/domain/entities/habit.dart';
import '../../../habits/domain/entities/habit_duration.dart';
import '../../../habits/domain/entities/habit_frequency.dart';
import '../../../habits/domain/entities/habit_log.dart';
import '../../../habits/domain/entities/habit_mode.dart';
import '../../../habits/domain/entities/habit_type.dart';
import '../../../habits/presentation/extensions/habit_color_extension.dart';
import '../../../habits/presentation/extensions/habit_icon_extension.dart';
import '../../../habits/presentation/providers/habit_completion_provider.dart';
import '../../../habits/presentation/providers/streak_provider.dart';
import '../../../habits/presentation/providers/timer_countdown_notifier.dart';
import '../../../habits/presentation/providers/use_case_providers.dart';
import '../../../habits/presentation/widgets/numeric_progress_bottom_sheet.dart';
import '../../../habits/presentation/widgets/custom_progress_sheet.dart';
import '../../../habits/presentation/widgets/timer_progress_bottom_sheet.dart';
import '../../../habits/presentation/widgets/past_date_progress_editor.dart';
import '../../../settings/presentation/providers/vacation_mode_provider.dart';
import 'habit_activity_grid.dart';

/// Material 3 Habit Card widget with interactive quick completion toggle.
class HabitCard extends ConsumerStatefulWidget {
  final Habit habit;
  final VoidCallback? onTap;
  final VoidCallback? onHistory;

  const HabitCard({
    super.key,
    required this.habit,
    this.onTap,
    this.onHistory,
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

  Future<void> _toggleBooleanCompletion(
      DateTime selectedDate, bool currentlyCompleted) async {
    if (_isLoading) return;
    final now = DateTime.now();
    if (selectedDate.isAfter(DateTime(now.year, now.month, now.day))) return;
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
        targetDate: selectedDate,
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
    if (widget.habit.mode == HabitMode.avoid) {
      await _editLapse(selectedDate, currentLog);
      return;
    }
    if (widget.habit.mode == HabitMode.custom) {
      await showModalBottomSheet<void>(
        context: context,
        isScrollControlled: true,
        useSafeArea: true,
        builder: (_) => CustomProgressSheet(
            habit: widget.habit,
            date: selectedDate,
            value: currentLog?.currentValue ?? 0),
      );
      return;
    }
    if (widget.habit.habitType == HabitType.boolean) {
      await _toggleBooleanCompletion(
          selectedDate, currentLog?.status == HabitLogStatus.completed);
      return;
    }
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

  Future<void> _editLapse(DateTime date, HabitLog? log) async {
    if (_isLoading) return;
    final removing = log?.status == HabitLogStatus.relapsed;
    setState(() => _isLoading = true);
    try {
      final confirmed = await showDialog<bool>(
        context: context,
        builder: (context) => AlertDialog(
          title: Text(removing ? 'Remove this lapse?' : 'Log a lapse?'),
          content: Text(MaterialLocalizations.of(context).formatFullDate(date)),
          actions: [
            TextButton(
                onPressed: () => Navigator.pop(context, false),
                child: const Text('Cancel')),
            FilledButton(
                onPressed: () => Navigator.pop(context, true),
                child: Text(removing ? 'Remove lapse' : 'Log lapse')),
          ],
        ),
      );
      if (!mounted || confirmed != true) return;
      if (removing) {
        await BackendChannel.instance.invoke<void>('deleteProgressForDate', {
          'habitId': widget.habit.id,
          'targetDateMillis': date.millisecondsSinceEpoch,
        });
      } else {
        await ref.read(logHabitProgressUseCaseProvider).execute(
              habitId: widget.habit.id,
              targetDate: date,
              value: 0,
              status: HabitLogStatus.relapsed,
            );
      }
    } catch (_) {
      if (mounted) {
        ScaffoldMessenger.of(context).showSnackBar(
          const SnackBar(
              content: Text(
                  'Could not update this day. Check the habit’s start date.')),
        );
      }
    } finally {
      if (mounted) setState(() => _isLoading = false);
    }
  }

  @override
  Widget build(BuildContext context) {
    final theme = Theme.of(context);
    final accentColor = widget.habit.color.color;
    final frequencyText = _formatFrequency(widget.habit.frequency);
    final typeText = switch (widget.habit.mode) {
      HabitMode.avoid => 'Avoid',
      HabitMode.custom => 'Custom',
      HabitMode.normal => _formatHabitType(widget.habit.habitType),
    };

    final asyncTodayLogs = ref.watch(todayLogsStreamProvider);
    final selectedDate = ref.watch(selectedDashboardDateProvider);
    final now = DateTime.now();
    final isPastDate =
        selectedDate.isBefore(DateTime(now.year, now.month, now.day));
    final awaitingPastLogs =
        isPastDate && (asyncTodayLogs.isLoading || asyncTodayLogs.hasError);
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
    final targetText = widget.habit.mode == HabitMode.custom
        ? '$currentValue${widget.habit.hasDailyGoal ? ' / ${widget.habit.targetCount}' : ''} ${widget.habit.customUnit}'
        : _formatTargetValue(widget.habit, currentValue, timerState);

    final scheme = theme.colorScheme;
    final history = widget.onHistory == null
        ? null
        : ref.watch(habitLogsStreamProvider(widget.habit.id));
    final scheduleTarget = scheduleStatus?['targetCount'];
    final scheduleCount = scheduleStatus?['completedCount'];
    final periodText = switch (scheduleStatus?['periodStatus']) {
      'met' => 'Goal met',
      'missed' => 'Goal missed',
      _ => null,
    };

    return Card(
      color: scheme.brightness == Brightness.dark
          ? scheme.surfaceContainerLow
          : Colors.white,
      elevation: 0,
      semanticContainer: false,
      margin: const EdgeInsets.symmetric(horizontal: 16, vertical: 7),
      child: InkWell(
        onTap:
            awaitingPastLogs ? null : () => _onCardTapped(context, currentLog),
        borderRadius: BorderRadius.circular(16),
        child: Padding(
          padding: const EdgeInsets.fromLTRB(14, 12, 14, 12),
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.stretch,
            children: [
              Row(
                children: [
                  Expanded(
                    child: Row(
                      children: [
                        Container(
                          width: 44,
                          height: 44,
                          decoration: BoxDecoration(
                            color: Color.alphaBlend(
                                accentColor.withValues(alpha: 0.13),
                                Colors.white),
                            borderRadius: BorderRadius.circular(12),
                          ),
                          child: Icon(widget.habit.icon.toIconData,
                              color: accentColor, size: 24),
                        ),
                        const SizedBox(width: 10),
                        Expanded(
                          child: Column(
                            crossAxisAlignment: CrossAxisAlignment.start,
                            children: [
                              Text(
                                widget.habit.title,
                                maxLines: 1,
                                overflow: TextOverflow.ellipsis,
                                style: theme.textTheme.titleMedium
                                    ?.copyWith(fontWeight: FontWeight.w800),
                              ),
                              Text(
                                  widget.habit.mode == HabitMode.avoid
                                      ? (currentLog?.status ==
                                              HabitLogStatus.relapsed
                                          ? 'Lapse logged'
                                          : currentStreak == 0
                                              ? 'In progress'
                                              : '$currentStreak clean days')
                                      : '$currentStreak day streak${isProtected ? ' (protected)' : ''}',
                                  style: theme.textTheme.bodySmall?.copyWith(
                                      color: scheme.onSurfaceVariant)),
                            ],
                          ),
                        ),
                      ],
                    ),
                  ),
                  _CompletionToggle(
                    habit: widget.habit,
                    isCompleted: isCompleted,
                    isLoading: _isLoading,
                    accentColor: scheme.primary,
                    actionLabel: switch (widget.habit.mode) {
                      HabitMode.normal => null,
                      HabitMode.custom => 'Log amount',
                      HabitMode.avoid =>
                        currentLog?.status == HabitLogStatus.relapsed
                            ? 'Remove lapse'
                            : 'Log a lapse',
                    },
                    onToggle: awaitingPastLogs
                        ? null
                        : () {
                            if (widget.habit.mode == HabitMode.normal &&
                                widget.habit.habitType == HabitType.boolean) {
                              _toggleBooleanCompletion(
                                  selectedDate, isCompleted);
                            } else {
                              _onCardTapped(context, currentLog);
                            }
                          },
                  ),
                ],
              ),
              const SizedBox(height: 9),
              DefaultTextStyle(
                style: theme.textTheme.bodySmall!
                    .copyWith(color: scheme.onSurfaceVariant),
                child: Wrap(
                  spacing: 9,
                  runSpacing: 4,
                  children: [
                    Text(scheduleText,
                        semanticsLabel:
                            '$frequencyText frequency, $scheduleText'),
                    Text(typeText),
                    if (targetText != null)
                      Text(targetText,
                          style: TextStyle(
                              color: scheme.primary,
                              fontWeight: FontWeight.w700)),
                    if (scheduleCount != null &&
                        (widget.habit.scheduleType == 'weekly_target' ||
                            widget.habit.scheduleType == 'monthly_target'))
                      Text(
                          '$scheduleCount of $scheduleTarget${periodText == null ? '' : ' ($periodText)'}'),
                  ],
                ),
              ),
              if (widget.habit.description.isNotEmpty)
                Padding(
                  padding: const EdgeInsets.only(top: 6),
                  child: Text(widget.habit.description,
                      maxLines: 2,
                      overflow: TextOverflow.ellipsis,
                      style: theme.textTheme.bodySmall),
                ),
              if (history != null) ...[
                const SizedBox(height: 12),
                history.when(
                  loading: () => const Text('Loading habit history'),
                  error: (_, __) => TextButton(
                    onPressed: () => ref
                        .invalidate(habitLogsStreamProvider(widget.habit.id)),
                    child: const Text('Retry habit history'),
                  ),
                  data: (logs) => HabitActivityGrid(
                    logs: logs,
                    onTap: widget.onHistory!,
                    avoidStart: widget.habit.mode == HabitMode.avoid
                        ? widget.habit.createdAt.toLocal()
                        : null,
                  ),
                ),
              ],
            ],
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
  final VoidCallback? onToggle;
  final String? actionLabel;

  const _CompletionToggle({
    required this.habit,
    required this.isCompleted,
    required this.isLoading,
    required this.accentColor,
    required this.onToggle,
    this.actionLabel,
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
      label: actionLabel ?? 'Toggle ${habit.title} completion',
      child: IconButton.filledTonal(
        style: IconButton.styleFrom(
          backgroundColor: isCompleted
              ? Theme.of(context).colorScheme.primaryContainer
              : Theme.of(context).colorScheme.secondaryContainer,
          foregroundColor: Theme.of(context).colorScheme.primary,
          shape:
              RoundedRectangleBorder(borderRadius: BorderRadius.circular(12)),
        ),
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
        tooltip: actionLabel ??
            (isCompleted ? 'Completed (Tap to undo)' : 'Mark Completed'),
      ),
    );
  }
}
