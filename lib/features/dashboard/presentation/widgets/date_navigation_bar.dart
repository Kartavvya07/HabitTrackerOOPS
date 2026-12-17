import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../../habits/presentation/providers/habit_completion_provider.dart';

class DateNavigationBar extends ConsumerWidget {
  const DateNavigationBar({super.key});

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final date = ref.watch(selectedDashboardDateProvider);
    final today = DateTime.now();
    final normalizedToday = DateTime(today.year, today.month, today.day);
    final isToday = date == normalizedToday;
    final label = isToday
        ? 'Today'
        : '${date.year}-${date.month.toString().padLeft(2, '0')}-${date.day.toString().padLeft(2, '0')}';

    void select(DateTime value) {
      ref.read(selectedDashboardDateProvider.notifier).state =
          DateTime(value.year, value.month, value.day);
    }

    final monday = DateTime(date.year, date.month, date.day - date.weekday + 1);
    return Padding(
      padding: const EdgeInsets.fromLTRB(16, 8, 16, 4),
      child: Column(
        children: [
          Row(children: [
            IconButton(
              tooltip: 'Previous day',
              onPressed: () =>
                  select(DateTime(date.year, date.month, date.day - 1)),
              icon: const Icon(Icons.chevron_left),
            ),
            Expanded(
              child: TextButton.icon(
                onPressed: () async {
                  final picked = await showDatePicker(
                    context: context,
                    initialDate: date,
                    firstDate: DateTime(2000),
                    lastDate: normalizedToday,
                  );
                  if (picked != null && context.mounted) select(picked);
                },
                icon: const Icon(Icons.calendar_today_outlined, size: 18),
                label:
                    Text(label, style: Theme.of(context).textTheme.titleMedium),
              ),
            ),
            IconButton(
              tooltip: 'Next day',
              onPressed: isToday
                  ? null
                  : () => select(DateTime(date.year, date.month, date.day + 1)),
              icon: const Icon(Icons.chevron_right),
            ),
            if (!isToday)
              TextButton(
                  onPressed: () => select(normalizedToday),
                  child: const Text('Today')),
          ]),
          const SizedBox(height: 6),
          Row(children: [
            for (var index = 0; index < 7; index++)
              Expanded(
                child: _WeekDay(
                  date: DateTime(monday.year, monday.month, monday.day + index),
                  selectedDate: date,
                  today: normalizedToday,
                  onSelected: select,
                ),
              ),
          ]),
        ],
      ),
    );
  }
}

class _WeekDay extends StatelessWidget {
  const _WeekDay({
    required this.date,
    required this.selectedDate,
    required this.today,
    required this.onSelected,
  });

  final DateTime date;
  final DateTime selectedDate;
  final DateTime today;
  final ValueChanged<DateTime> onSelected;

  @override
  Widget build(BuildContext context) {
    final theme = Theme.of(context);
    final selected = date == selectedDate;
    final enabled = !date.isAfter(today);
    final label = MaterialLocalizations.of(context).formatFullDate(date);
    return Semantics(
      selected: selected,
      child: Tooltip(
        message: label,
        child: TextButton(
          onPressed: enabled ? () => onSelected(date) : null,
          style: TextButton.styleFrom(
            minimumSize: const Size(0, 56),
            padding: const EdgeInsets.symmetric(vertical: 6),
            shape:
                RoundedRectangleBorder(borderRadius: BorderRadius.circular(12)),
            backgroundColor: theme.brightness == Brightness.dark
                ? (selected
                    ? theme.colorScheme.primaryContainer
                    : theme.colorScheme.surfaceContainerHigh)
                : selected
                    ? const Color(0xFFF4C391)
                    : const Color(0xFFF5EEE3),
            foregroundColor: selected
                ? theme.colorScheme.onPrimaryContainer
                : theme.colorScheme.onSurface,
          ),
          child: Column(mainAxisSize: MainAxisSize.min, children: [
            Text(MaterialLocalizations.of(context)
                .narrowWeekdays[date.weekday % 7]),
            Text('${date.day}',
                style: const TextStyle(fontWeight: FontWeight.w700)),
          ]),
        ),
      ),
    );
  }
}
