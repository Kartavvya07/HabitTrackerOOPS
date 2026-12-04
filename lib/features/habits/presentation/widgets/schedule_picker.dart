import 'package:flutter/material.dart';

class SchedulePicker extends StatelessWidget {
  final String type;
  final int targetCount;
  final int intervalDays;
  final int weekdaysMask;
  final int effectiveFromEpochDay;
  final String? validationError;
  final ValueChanged<ScheduleDraft> onChanged;

  const SchedulePicker({
    super.key,
    required this.type,
    required this.targetCount,
    required this.intervalDays,
    required this.weekdaysMask,
    required this.effectiveFromEpochDay,
    this.validationError,
    required this.onChanged,
  });

  static const _days = ['M', 'T', 'W', 'T', 'F', 'S', 'S'];
  static const _labels = {
    'daily': 'Every day',
    'selected_weekdays': 'Selected weekdays',
    'weekly_target': 'Times per week',
    'monthly_target': 'Times per month',
    'every_n_days': 'Every N days',
  };

  @override
  Widget build(BuildContext context) {
    final needsTarget = type == 'weekly_target' || type == 'monthly_target';
    return Column(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        Text('Schedule', style: Theme.of(context).textTheme.titleSmall),
        const SizedBox(height: 8),
        DropdownButtonFormField<String>(
          key: ValueKey(type),
          initialValue: type,
          decoration: const InputDecoration(
            labelText: 'Repeat',
            border: OutlineInputBorder(),
          ),
          items: _labels.entries
              .map((entry) => DropdownMenuItem(
                    value: entry.key,
                    child: Text(entry.value),
                  ))
              .toList(),
          onChanged: (value) {
            if (value != null) {
              onChanged(ScheduleDraft(
                type: value,
                targetCount: targetCount,
                intervalDays: intervalDays,
                weekdaysMask: value == 'selected_weekdays' && weekdaysMask == 0
                    ? 31
                    : weekdaysMask,
                effectiveFromEpochDay: effectiveFromEpochDay,
              ));
            }
          },
        ),
        if (needsTarget) ...[
          const SizedBox(height: 12),
          TextFormField(
            key: ValueKey('$type-target'),
            initialValue: targetCount.toString(),
            keyboardType: TextInputType.number,
            decoration: InputDecoration(
              labelText: type == 'weekly_target'
                  ? 'Completions per week'
                  : 'Completions per month',
              border: const OutlineInputBorder(),
            ),
            onChanged: (text) => onChanged(ScheduleDraft(
              type: type,
              targetCount: int.tryParse(text) ?? 0,
              intervalDays: intervalDays,
              weekdaysMask: weekdaysMask,
              effectiveFromEpochDay: effectiveFromEpochDay,
            )),
          ),
        ],
        if (type == 'every_n_days') ...[
          const SizedBox(height: 12),
          TextFormField(
            key: ValueKey('$type-interval'),
            initialValue: intervalDays.toString(),
            keyboardType: TextInputType.number,
            decoration: const InputDecoration(
              labelText: 'Interval in days',
              border: OutlineInputBorder(),
            ),
            onChanged: (text) => onChanged(ScheduleDraft(
              type: type,
              targetCount: targetCount,
              intervalDays: int.tryParse(text) ?? 0,
              weekdaysMask: weekdaysMask,
              effectiveFromEpochDay: effectiveFromEpochDay,
            )),
          ),
        ],
        if (type == 'selected_weekdays') ...[
          const SizedBox(height: 8),
          Wrap(
            spacing: 4,
            children: List.generate(7, (index) {
              final selected = (weekdaysMask & (1 << index)) != 0;
              return FilterChip(
                label: Text(_days[index]),
                selected: selected,
                onSelected: (value) {
                  final mask = value
                      ? weekdaysMask | (1 << index)
                      : weekdaysMask & ~(1 << index);
                  onChanged(ScheduleDraft(
                    type: type,
                    targetCount: targetCount,
                    intervalDays: intervalDays,
                    weekdaysMask: mask,
                    effectiveFromEpochDay: effectiveFromEpochDay,
                  ));
                },
              );
            }),
          ),
          if (weekdaysMask == 0)
            Text('Choose at least one day',
                style: TextStyle(color: Theme.of(context).colorScheme.error)),
        ],
        ListTile(
          contentPadding: EdgeInsets.zero,
          title: const Text('Schedule starts'),
          subtitle: Text(_dateLabel(effectiveFromEpochDay)),
          trailing: const Icon(Icons.calendar_today_outlined),
          onTap: () async {
            final selected = await showDatePicker(
              context: context,
              initialDate: _dateFromEpochDay(effectiveFromEpochDay),
              firstDate: DateTime(2000),
              lastDate: DateTime.now().add(const Duration(days: 3650)),
            );
            if (selected != null) {
              onChanged(ScheduleDraft(
                type: type,
                targetCount: targetCount,
                intervalDays: intervalDays,
                weekdaysMask: weekdaysMask,
                effectiveFromEpochDay: _epochDay(selected),
              ));
            }
          },
        ),
        const SizedBox(height: 8),
        Text(
          'Extra completions count. A weekly or monthly goal is missed only after its period ends below target.',
          style: Theme.of(context).textTheme.bodySmall,
        ),
        if (validationError != null) ...[
          const SizedBox(height: 6),
          Text(
            validationError!,
            style: TextStyle(color: Theme.of(context).colorScheme.error),
          ),
        ],
      ],
    );
  }
}

class ScheduleDraft {
  final String type;
  final int targetCount;
  final int intervalDays;
  final int weekdaysMask;
  final int effectiveFromEpochDay;

  const ScheduleDraft({
    required this.type,
    required this.targetCount,
    required this.intervalDays,
    required this.weekdaysMask,
    required this.effectiveFromEpochDay,
  });
}

int _epochDay(DateTime date) => DateTime.utc(date.year, date.month, date.day)
    .difference(DateTime.utc(1970, 1, 1))
    .inDays;

DateTime _dateFromEpochDay(int day) {
  final utc = DateTime.utc(1970, 1, 1).add(Duration(days: day));
  return DateTime(utc.year, utc.month, utc.day);
}

String _dateLabel(int day) {
  final date = _dateFromEpochDay(day);
  return '${date.year}-${date.month.toString().padLeft(2, '0')}-${date.day.toString().padLeft(2, '0')}';
}
