import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../domain/entities/habit.dart';
import '../../domain/entities/habit_log.dart';
import '../../domain/entities/habit_mode.dart';
import '../providers/habit_completion_provider.dart';
import '../providers/streak_provider.dart';

class HabitHistoryScreen extends ConsumerStatefulWidget {
  const HabitHistoryScreen({super.key, required this.habit});

  final Habit habit;

  @override
  ConsumerState<HabitHistoryScreen> createState() => _HabitHistoryScreenState();
}

class _HabitHistoryScreenState extends ConsumerState<HabitHistoryScreen> {
  late DateTime _month;
  bool _showYear = false;

  @override
  void initState() {
    super.initState();
    final selected = ref.read(selectedDashboardDateProvider);
    _month = DateTime(selected.year, selected.month);
  }

  @override
  Widget build(BuildContext context) {
    final provider = habitLogsStreamProvider(widget.habit.id);
    final logs = ref.watch(provider);
    final strings = MaterialLocalizations.of(context);
    final theme = Theme.of(context);
    final clock = DateTime.now();
    final today = DateUtils.dateOnly(clock);
    final currentPeriod = _showYear
        ? _month.year == today.year
        : DateUtils.isSameMonth(_month, today);
    final periodLabel =
        _showYear ? '${_month.year}' : strings.formatMonthYear(_month);

    void step(int delta) => setState(() {
          _month = _showYear
              ? DateTime(_month.year + delta, _month.month)
              : DateTime(_month.year, _month.month + delta);
        });

    return Scaffold(
      appBar: AppBar(title: Text(widget.habit.title)),
      body: SafeArea(
        child: Center(
          child: ConstrainedBox(
            constraints: const BoxConstraints(maxWidth: 600),
            child: ListView(
              padding: const EdgeInsets.fromLTRB(16, 8, 16, 24),
              children: [
                Text('Habit history', style: theme.textTheme.headlineSmall),
                const SizedBox(height: 12),
                SegmentedButton<bool>(
                  segments: const [
                    ButtonSegment(value: false, label: Text('Month')),
                    ButtonSegment(value: true, label: Text('Year')),
                  ],
                  selected: {_showYear},
                  onSelectionChanged: (value) =>
                      setState(() => _showYear = value.single),
                ),
                const SizedBox(height: 12),
                Row(
                  children: [
                    IconButton(
                      tooltip: _showYear ? 'Previous year' : 'Previous month',
                      onPressed: () => step(-1),
                      icon: const Icon(Icons.chevron_left),
                    ),
                    Expanded(
                        child: Text(periodLabel,
                            textAlign: TextAlign.center,
                            style: theme.textTheme.titleMedium)),
                    IconButton(
                      tooltip: _showYear ? 'Next year' : 'Next month',
                      onPressed: currentPeriod ? null : () => step(1),
                      icon: const Icon(Icons.chevron_right),
                    ),
                  ],
                ),
                logs.when(
                  loading: () => const Text('Loading history…'),
                  error: (_, __) => TextButton(
                    onPressed: () => ref.invalidate(provider),
                    child: const Text('Could not load history. Retry'),
                  ),
                  data: (entries) {
                    final completed = <DateTime>{
                      for (final log in entries)
                        if (log.status == HabitLogStatus.completed)
                          DateUtils.dateOnly(log.targetDate.toLocal()),
                    };
                    if (widget.habit.mode == HabitMode.avoid) {
                      completed.clear();
                      final start =
                          DateUtils.dateOnly(widget.habit.createdAt.toLocal());
                      final lapses = {
                        for (final log in entries)
                          if (log.status == HabitLogStatus.relapsed)
                            DateUtils.dateOnly(log.targetDate.toLocal()),
                      };
                      for (var offset = 0; offset < 366; offset++) {
                        final day = DateTime(_month.year, 1, 1 + offset);
                        if (day.year != _month.year || !day.isBefore(today)) {
                          break;
                        }
                        if (!day.isBefore(start) && !lapses.contains(day)) {
                          completed.add(day);
                        }
                      }
                    }
                    if (_showYear) {
                      final totals = List<int>.filled(12, 0);
                      for (final date in completed) {
                        if (date.year == _month.year) totals[date.month - 1]++;
                      }
                      return Column(children: [
                        for (var month = 1; month <= 12; month++)
                          ListTile(
                            title: Text(strings
                                .formatMonthYear(DateTime(_month.year, month))),
                            subtitle: Text('${totals[month - 1]} completed'),
                            trailing: const Icon(Icons.chevron_right),
                            enabled:
                                !DateTime(_month.year, month).isAfter(today),
                            onTap: () => setState(() {
                              _month = DateTime(_month.year, month);
                              _showYear = false;
                            }),
                          ),
                      ]);
                    }
                    final offset = _month.weekday - 1;
                    final days =
                        DateUtils.getDaysInMonth(_month.year, _month.month);
                    final activity = entries
                        .where((log) => DateUtils.isSameMonth(
                              log.targetDate.toLocal(),
                              _month,
                            ))
                        .toList()
                      ..sort((a, b) => b.targetDate.compareTo(a.targetDate));
                    return Column(
                      children: [
                        Row(children: [
                          for (var i = 1; i <= 7; i++)
                            Expanded(
                                child: Center(
                                    child:
                                        Text(strings.narrowWeekdays[i % 7]))),
                        ]),
                        const SizedBox(height: 8),
                        for (var row = 0; row * 7 < offset + days; row++)
                          Row(children: [
                            for (var column = 0; column < 7; column++)
                              Expanded(
                                child: _dayCell(
                                    context,
                                    row * 7 + column + 1 - offset,
                                    days,
                                    completed,
                                    today),
                              ),
                          ]),
                        const SizedBox(height: 20),
                        Align(
                          alignment: AlignmentDirectional.centerStart,
                          child: Text('Activity',
                              style: theme.textTheme.titleMedium),
                        ),
                        if (activity.isEmpty)
                          const Padding(
                            padding: EdgeInsets.only(top: 12),
                            child: Text('No entries this month'),
                          ),
                        for (final log in activity)
                          ListTile(
                            contentPadding: EdgeInsets.zero,
                            title: Text(strings
                                .formatFullDate(log.targetDate.toLocal())),
                            subtitle: Text(switch (log.status) {
                              HabitLogStatus.completed => 'Completed',
                              HabitLogStatus.failed => 'Incomplete',
                              HabitLogStatus.skipped => 'Skipped',
                              HabitLogStatus.inProgress => 'In progress',
                              HabitLogStatus.relapsed => 'Lapse logged',
                            }),
                          ),
                      ],
                    );
                  },
                ),
              ],
            ),
          ),
        ),
      ),
    );
  }

  Widget _dayCell(BuildContext context, int day, int days,
      Set<DateTime> completed, DateTime today) {
    if (day < 1 || day > days) return const SizedBox(height: 48);
    final date = DateTime(_month.year, _month.month, day);
    final scheme = Theme.of(context).colorScheme;
    final done = completed.contains(date);
    return Padding(
      padding: const EdgeInsets.all(2),
      child: Tooltip(
        message:
            '${MaterialLocalizations.of(context).formatFullDate(date)}${done ? ', completed' : ''}',
        child: TextButton(
          style: TextButton.styleFrom(
            minimumSize: const Size(0, 48),
            padding: EdgeInsets.zero,
            foregroundColor:
                done ? scheme.onPrimaryContainer : scheme.onSurface,
            backgroundColor:
                done ? scheme.primaryContainer : scheme.surfaceContainerLow,
            shape: RoundedRectangleBorder(
              borderRadius: BorderRadius.circular(8),
              side: date == today
                  ? BorderSide(color: scheme.primary)
                  : BorderSide.none,
            ),
          ),
          onPressed: date.isAfter(today)
              ? null
              : () {
                  ref.read(selectedDashboardDateProvider.notifier).state = date;
                  Navigator.of(context).pop();
                },
          child: Text('$day',
              style: TextStyle(fontWeight: done ? FontWeight.bold : null)),
        ),
      ),
    );
  }
}
