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

    return Padding(
      padding: const EdgeInsets.fromLTRB(16, 8, 16, 4),
      child: Row(
        children: [
          IconButton(
            tooltip: 'Previous day',
            onPressed: () => select(date.subtract(const Duration(days: 1))),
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
                if (picked != null) select(picked);
              },
              icon: const Icon(Icons.calendar_today_outlined, size: 18),
              label: Text(label, style: Theme.of(context).textTheme.titleMedium),
            ),
          ),
          IconButton(
            tooltip: 'Next day',
            onPressed: isToday ? null : () => select(date.add(const Duration(days: 1))),
            icon: const Icon(Icons.chevron_right),
          ),
          if (!isToday)
            TextButton(onPressed: () => select(normalizedToday), child: const Text('Today')),
        ],
      ),
    );
  }
}
