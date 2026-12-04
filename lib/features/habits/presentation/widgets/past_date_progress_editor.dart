import 'package:flutter/material.dart';

import '../../../../core/bridge/backend_channel.dart';
import '../../domain/entities/habit.dart';
import '../../domain/entities/habit_log.dart';
import '../../domain/entities/habit_type.dart';

class PastDateProgressEditor extends StatefulWidget {
  final Habit habit;
  final DateTime date;
  final HabitLog? log;

  const PastDateProgressEditor({
    super.key,
    required this.habit,
    required this.date,
    required this.log,
  });

  @override
  State<PastDateProgressEditor> createState() => _PastDateProgressEditorState();
}

class PastDateEditResult {
  final HabitLog? previousLog;

  const PastDateEditResult({required this.previousLog});
}

class _PastDateProgressEditorState extends State<PastDateProgressEditor> {
  late final TextEditingController _valueController;
  late HabitLogStatus _status;
  bool _saving = false;

  @override
  void initState() {
    super.initState();
    _valueController = TextEditingController(
      text: (widget.log?.currentValue ?? 0).toString(),
    );
    _status = widget.log?.status ?? HabitLogStatus.completed;
  }

  @override
  void dispose() {
    _valueController.dispose();
    super.dispose();
  }

  Future<void> _save() async {
    final value = int.tryParse(_valueController.text);
    if (value == null || value < 0) {
      ScaffoldMessenger.of(context).showSnackBar(
        const SnackBar(content: Text('Enter a valid non-negative value')),
      );
      return;
    }
    setState(() => _saving = true);
    try {
      await BackendChannel.instance.invoke<Map<Object?, Object?>>(
        'updateProgressForDate',
        {
          'habitId': widget.habit.id,
          'targetDateMillis': DateTime(
            widget.date.year,
            widget.date.month,
            widget.date.day,
            12,
          ).millisecondsSinceEpoch,
          'currentValue': value,
          'status': _status.name,
          'isFrozen': widget.log?.isFrozen ?? false,
        },
      );
      if (mounted) {
        Navigator.pop(context, PastDateEditResult(previousLog: widget.log));
      }
    } catch (error) {
      if (mounted) {
        setState(() => _saving = false);
        ScaffoldMessenger.of(context).showSnackBar(
          SnackBar(content: Text('Could not update this date: $error')),
        );
      }
    }
  }

  Future<void> _delete() async {
    if (widget.log == null) return;
    final confirmed = await showDialog<bool>(
      context: context,
      builder: (context) => AlertDialog(
        title: const Text('Remove this entry?'),
        content: const Text('This removes progress for the selected date.'),
        actions: [
          TextButton(
              onPressed: () => Navigator.pop(context, false),
              child: const Text('Cancel')),
          FilledButton(
              onPressed: () => Navigator.pop(context, true),
              child: const Text('Remove')),
        ],
      ),
    );
    if (confirmed != true) return;
    setState(() => _saving = true);
    try {
      await BackendChannel.instance.invoke<void>('deleteProgressForDate', {
        'habitId': widget.habit.id,
        'targetDateMillis':
            DateTime(widget.date.year, widget.date.month, widget.date.day, 12)
                .millisecondsSinceEpoch,
      });
      if (mounted) {
        Navigator.pop(context, PastDateEditResult(previousLog: widget.log));
      }
    } catch (error) {
      if (mounted) {
        setState(() => _saving = false);
        ScaffoldMessenger.of(context).showSnackBar(
          SnackBar(content: Text('Could not remove this entry: $error')),
        );
      }
    }
  }

  @override
  Widget build(BuildContext context) {
    final dateLabel =
        '${widget.date.year}-${widget.date.month.toString().padLeft(2, '0')}-${widget.date.day.toString().padLeft(2, '0')}';
    return Padding(
      padding: EdgeInsets.fromLTRB(
          20, 20, 20, 20 + MediaQuery.viewInsetsOf(context).bottom),
      child: Column(
        mainAxisSize: MainAxisSize.min,
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Text('Edit progress for local date: $dateLabel',
              style: Theme.of(context).textTheme.titleLarge),
          const SizedBox(height: 16),
          TextField(
            controller: _valueController,
            keyboardType: TextInputType.number,
            decoration: InputDecoration(
              labelText: widget.habit.habitType == HabitType.timer
                  ? 'Seconds'
                  : 'Progress value',
              border: const OutlineInputBorder(),
            ),
          ),
          const SizedBox(height: 12),
          DropdownButtonFormField<HabitLogStatus>(
            initialValue: _status,
            decoration: const InputDecoration(
                labelText: 'Status', border: OutlineInputBorder()),
            items: const [
              DropdownMenuItem(
                  value: HabitLogStatus.completed, child: Text('Completed')),
              DropdownMenuItem(
                  value: HabitLogStatus.inProgress, child: Text('In progress')),
              DropdownMenuItem(
                  value: HabitLogStatus.failed, child: Text('Not completed')),
            ],
            onChanged: _saving
                ? null
                : (value) {
                    if (value != null) setState(() => _status = value);
                  },
          ),
          const SizedBox(height: 16),
          Row(
            children: [
              if (widget.log != null)
                TextButton(
                    onPressed: _saving ? null : _delete,
                    child: const Text('Remove entry')),
              const Spacer(),
              TextButton(
                  onPressed: _saving ? null : () => Navigator.pop(context),
                  child: const Text('Cancel')),
              const SizedBox(width: 8),
              FilledButton(
                  onPressed: _saving ? null : _save, child: const Text('Save')),
            ],
          ),
        ],
      ),
    );
  }
}
