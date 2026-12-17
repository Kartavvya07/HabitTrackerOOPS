import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../../habits/domain/entities/habit_log.dart';
import '../../../habits/presentation/providers/habit_completion_provider.dart';

class HabitActivityGrid extends ConsumerWidget {
  const HabitActivityGrid(
      {super.key, required this.logs, required this.onTap, this.avoidStart});

  final List<HabitLog> logs;
  final VoidCallback onTap;
  final DateTime? avoidStart;

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final date = ref.watch(selectedDashboardDateProvider);
    final firstDay =
        DateTime(date.year, date.month, date.day - date.weekday - 62);
    final today = DateUtils.dateOnly(DateTime.now());
    final strings = MaterialLocalizations.of(context);
    final theme = Theme.of(context);
    final scheme = theme.colorScheme;
    final statuses = <DateTime, HabitLogStatus>{};
    for (final log in logs) {
      final target = DateUtils.dateOnly(log.targetDate.toLocal());
      if (statuses[target] != HabitLogStatus.relapsed &&
          (statuses[target] != HabitLogStatus.completed ||
              log.status == HabitLogStatus.relapsed)) {
        statuses[target] = log.status;
      }
    }
    if (avoidStart case final start?) {
      for (var offset = 0; offset < 70; offset++) {
        final day =
            DateTime(firstDay.year, firstDay.month, firstDay.day + offset);
        if (!day.isBefore(DateUtils.dateOnly(start)) &&
            day.isBefore(today) &&
            statuses[day] != HabitLogStatus.relapsed) {
          statuses[day] = HabitLogStatus.completed;
        }
      }
    }
    final lastDay = DateTime(firstDay.year, firstDay.month, firstDay.day + 69);
    final completedDays = statuses.entries
        .where((entry) =>
            !entry.key.isBefore(firstDay) &&
            !entry.key.isAfter(lastDay) &&
            entry.value == HabitLogStatus.completed)
        .length;

    return Semantics(
      button: true,
      label:
          'Open history. $completedDays completed days in this ten-week view.',
      excludeSemantics: true,
      onTap: onTap,
      child: Material(
        color: scheme.surfaceContainerLow,
        borderRadius: BorderRadius.circular(12),
        clipBehavior: Clip.antiAlias,
        child: InkWell(
          onTap: onTap,
          child: Padding(
            padding: const EdgeInsets.fromLTRB(10, 8, 10, 10),
            child: Column(
              children: [
                Row(children: [
                  Expanded(
                      child: Text(
                    '${strings.formatShortMonthDay(firstDay)} – ${strings.formatShortMonthDay(lastDay)}',
                    style: theme.textTheme.labelMedium
                        ?.copyWith(color: scheme.onSurfaceVariant),
                  )),
                  Icon(Icons.calendar_month_outlined,
                      size: 16, color: scheme.primary),
                  const SizedBox(width: 3),
                  Icon(Icons.chevron_right, size: 16, color: scheme.primary),
                ]),
                const SizedBox(height: 6),
                for (var weekday = 0; weekday < 7; weekday++)
                  Row(children: [
                    SizedBox(
                      width: 15,
                      child: Text(
                          weekday.isEven
                              ? strings.narrowWeekdays[(weekday + 1) % 7]
                              : '',
                          style: theme.textTheme.labelSmall
                              ?.copyWith(color: scheme.onSurfaceVariant)),
                    ),
                    for (var week = 0; week < 10; week++)
                      Expanded(
                        child: _Cell(
                          day: DateTime(firstDay.year, firstDay.month,
                              firstDay.day + 7 * week + weekday),
                          selected: date,
                          today: today,
                          statuses: statuses,
                        ),
                      ),
                  ]),
              ],
            ),
          ),
        ),
      ),
    );
  }
}

class _Cell extends StatelessWidget {
  const _Cell(
      {required this.day,
      required this.selected,
      required this.today,
      required this.statuses});

  final DateTime day;
  final DateTime selected;
  final DateTime today;
  final Map<DateTime, HabitLogStatus> statuses;

  @override
  Widget build(BuildContext context) {
    final status = statuses[day];
    final color = day.isAfter(today)
        ? Colors.transparent
        : switch (status) {
            HabitLogStatus.completed => const Color(0xFF31786D),
            HabitLogStatus.inProgress => const Color(0xFFECC59E),
            HabitLogStatus.relapsed => const Color(0xFFD38C78),
            _ => Theme.of(context).colorScheme.surfaceContainerHighest,
          };
    return Container(
      height: 12,
      margin: const EdgeInsets.all(2),
      decoration: BoxDecoration(
        color: color,
        borderRadius: BorderRadius.circular(3),
        border: day == selected
            ? Border.all(
                color: Theme.of(context).colorScheme.onSurface, width: 1.5)
            : null,
      ),
    );
  }
}
