import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../domain/entities/habit.dart';
import '../providers/use_case_providers.dart';

class CustomProgressSheet extends ConsumerStatefulWidget {
  const CustomProgressSheet({
    super.key,
    required this.habit,
    required this.date,
    required this.value,
  });

  final Habit habit;
  final DateTime date;
  final int value;

  @override
  ConsumerState<CustomProgressSheet> createState() =>
      _CustomProgressSheetState();
}

class _CustomProgressSheetState extends ConsumerState<CustomProgressSheet> {
  late final _value = TextEditingController(text: widget.value.toString());
  bool _saving = false;
  String? _error;

  @override
  void dispose() {
    _value.dispose();
    super.dispose();
  }

  Future<void> _save({required bool increment}) async {
    final amount = int.tryParse(_value.text.trim());
    if (!increment && (amount == null || amount < 0 || amount > 2147483647)) {
      setState(() => _error = 'Enter a whole number from 0 to 2,147,483,647.');
      return;
    }
    setState(() {
      _saving = true;
      _error = null;
    });
    try {
      await ref.read(logHabitProgressUseCaseProvider).execute(
            habitId: widget.habit.id,
            targetDate: widget.date,
            value: increment ? null : amount,
            valueDelta: increment ? widget.habit.amountPerTap : null,
          );
      if (mounted) Navigator.of(context).pop();
    } catch (_) {
      if (mounted) {
        setState(() {
          _saving = false;
          _error = 'Could not log this amount. Try again.';
        });
      }
    }
  }

  @override
  Widget build(BuildContext context) {
    final habit = widget.habit;
    return Padding(
      padding: EdgeInsets.only(bottom: MediaQuery.viewInsetsOf(context).bottom),
      child: SafeArea(
        top: false,
        child: SingleChildScrollView(
          padding: const EdgeInsets.fromLTRB(20, 8, 20, 16),
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.stretch,
            mainAxisSize: MainAxisSize.min,
            children: [
              Text(habit.title, style: Theme.of(context).textTheme.titleLarge),
              Text(MaterialLocalizations.of(context)
                  .formatFullDate(widget.date)),
              const SizedBox(height: 12),
              TextField(
                controller: _value,
                enabled: !_saving,
                keyboardType: TextInputType.number,
                decoration: InputDecoration(
                    labelText: 'Amount in ${habit.customUnit}',
                    errorText: _error),
              ),
              const SizedBox(height: 12),
              OverflowBar(
                spacing: 8,
                alignment: MainAxisAlignment.end,
                children: [
                  OutlinedButton(
                    onPressed: _saving ? null : () => _save(increment: true),
                    child: Text('Add ${habit.amountPerTap}'),
                  ),
                  FilledButton(
                    onPressed: _saving ? null : () => _save(increment: false),
                    child: const Text('Save amount'),
                  ),
                ],
              ),
            ],
          ),
        ),
      ),
    );
  }
}
