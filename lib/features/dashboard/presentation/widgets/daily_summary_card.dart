import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../../habits/presentation/providers/habit_completion_provider.dart';
import '../../../settings/presentation/providers/vacation_mode_provider.dart';
import 'completion_ring.dart';

/// Header summary card displaying today's completion ring, stats, and status.
class DailySummaryCard extends ConsumerWidget {
  const DailySummaryCard({super.key});

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final theme = Theme.of(context);
    final asyncStats = ref.watch(todayCompletionsProvider);
    final asyncLogs = ref.watch(todayLogsStreamProvider);
    final isVacationModeActive = ref.watch(vacationModeProvider);
    final selectedDate = ref.watch(selectedDashboardDateProvider);
    final now = DateTime.now();
    final isToday = selectedDate.year == now.year &&
        selectedDate.month == now.month &&
        selectedDate.day == now.day;

    final stats = asyncStats.valueOrNull;
    final total = stats?.totalHabits ?? 0;
    final completed = stats?.completedHabits ?? 0;
    final percentage = stats?.completionPercentage ?? 0.0;
    final isFullyCompleted = stats?.isFullyCompleted ?? false;
    final isLoading = asyncStats.isLoading || asyncLogs.isLoading;
    final hasError = asyncStats.hasError || asyncLogs.hasError;
    const foreground = Color(0xFFFFF8ED);
    const secondary = Color(0xFFCFE3DC);
    const apricot = Color(0xFFF4C391);

    return Card(
      margin: const EdgeInsets.fromLTRB(16, 12, 16, 8),
      elevation: 0,
      color: const Color(0xFF16454F),
      shape: RoundedRectangleBorder(
        borderRadius: BorderRadius.circular(22),
      ),
      child: Padding(
        padding: const EdgeInsets.all(16.0),
        child: Row(
          children: [
            Expanded(
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                mainAxisSize: MainAxisSize.min,
                children: [
                  Row(
                    children: [
                      Text(
                        isToday
                            ? "Today's progress"
                            : MaterialLocalizations.of(context)
                                .formatShortMonthDay(selectedDate),
                        style: theme.textTheme.titleSmall?.copyWith(
                          fontWeight: FontWeight.w600,
                          color: secondary,
                        ),
                      ),
                      if (isVacationModeActive) ...[
                        const SizedBox(width: 8),
                        const Tooltip(
                          message: 'Vacation Mode active',
                          child: Icon(
                            Icons.beach_access_rounded,
                            size: 16,
                            color: apricot,
                          ),
                        ),
                      ],
                    ],
                  ),
                  const SizedBox(height: 7),
                  Text(
                    isLoading
                        ? 'Loading progress for this date'
                        : hasError
                            ? 'Could not load progress for this date'
                            : total == 0
                                ? 'No habits scheduled for this date'
                                : '$completed of $total habits done',
                    style: theme.textTheme.titleLarge?.copyWith(
                      color: foreground,
                      fontWeight: FontWeight.w800,
                    ),
                  ),
                  if (hasError)
                    TextButton.icon(
                      style: TextButton.styleFrom(foregroundColor: apricot),
                      onPressed: () {
                        ref.invalidate(todayLogsStreamProvider);
                        ref.invalidate(todayCompletionsProvider);
                      },
                      icon: const Icon(Icons.refresh, size: 16),
                      label: const Text('Retry'),
                    ),
                  if (isFullyCompleted) ...[
                    const SizedBox(height: 4),
                    Text(
                      'Everything scheduled is done',
                      style: theme.textTheme.labelSmall?.copyWith(
                        color: secondary,
                        fontWeight: FontWeight.bold,
                      ),
                    ),
                  ],
                ],
              ),
            ),
            const SizedBox(width: 12),
            if (!hasError && !isLoading)
              CompletionRing(
                progress: percentage,
                size: 65,
                strokeWidth: 6,
                color: apricot,
                child: Text('${(percentage.clamp(0.0, 1.0) * 100).round()}%',
                    style: theme.textTheme.labelLarge
                        ?.copyWith(color: foreground)),
              ),
          ],
        ),
      ),
    );
  }
}
