import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../../../core/notifications/notification_provider.dart';
import '../../domain/entities/habit_mode.dart';
import '../../domain/entities/habit_type.dart';
import '../extensions/habit_color_extension.dart';
import '../extensions/habit_icon_extension.dart';
import '../providers/create_habit_notifier.dart';
import '../providers/create_habit_state.dart';
import '../widgets/color_selector.dart';
import '../widgets/icon_selector.dart';
import '../widgets/reminder_time_picker.dart';
import '../widgets/schedule_picker.dart';

class CreateHabitScreen extends ConsumerStatefulWidget {
  const CreateHabitScreen({super.key});

  @override
  ConsumerState<CreateHabitScreen> createState() => _CreateHabitScreenState();
}

class _CreateHabitScreenState extends ConsumerState<CreateHabitScreen> {
  static const _steps = ['Name & look', 'Tracking', 'Reminder'];
  static const _headings = [
    'Make it yours',
    'How will you track it?',
    'Pick a time'
  ];
  static const _descriptions = [
    'Choose a name you’ll recognize at a glance.',
    'Choose what to log and when this habit repeats.',
    'Set an optional reminder for this habit.',
  ];
  static const _presets = [
    ('Water', 'ml', 1500, 250, true),
    ('Reading', 'pages', 20, 5, true),
    ('Time spent', 'minutes', 30, 5, true),
    ('Steps', 'steps', 8000, 500, true),
    ('Rating', 'points', 5, 1, false),
    ('From scratch', '', 1, 1, true),
  ];

  final _unit = TextEditingController();
  final _target = TextEditingController(text: '1');
  final _increment = TextEditingController(text: '1');
  int _step = 0;
  bool _saving = false;
  String? _error;

  @override
  void dispose() {
    _unit.dispose();
    _target.dispose();
    _increment.dispose();
    super.dispose();
  }

  void _moveTo(int step) {
    FocusScope.of(context).unfocus();
    setState(() {
      _step = step;
      _error = null;
    });
  }

  Future<void> _advance() async {
    if (_saving) return;
    final notifier = ref.read(createHabitProvider.notifier);
    final state = ref.read(createHabitProvider);
    if (_step == 0 && state.title.trim().isEmpty) {
      setState(() => _error = 'Enter a habit name');
      return;
    }
    if (_step == 1 && !notifier.validate()) {
      final invalid = ref.read(createHabitProvider);
      setState(
          () => _error = invalid.scheduleError ?? invalid.targetCountError);
      return;
    }
    if (_step < 2) {
      _moveTo(_step + 1);
      return;
    }

    setState(() {
      _saving = true;
      _error = null;
    });
    try {
      if (state.isReminderEnabled) {
        final notifications = ref.read(notificationServiceProvider);
        if (!await notifications.hasPermissions()) {
          final granted = await notifications.requestPermissions();
          if (!mounted) return;
          if (!granted) {
            notifier.updateReminderEnabled(false);
            setState(() => _error =
                'Notifications are off. Save again to create the habit without a reminder.');
            return;
          }
        }
      }
      if (!mounted) return;
      final saved = await notifier.saveHabit();
      if (!mounted) return;
      if (saved) {
        Navigator.of(context).pop();
      } else {
        setState(() => _error = 'Could not save your habit. Try again.');
      }
    } catch (_) {
      if (mounted) {
        setState(() => _error = 'Could not save your habit. Try again.');
      }
    } finally {
      if (mounted) setState(() => _saving = false);
    }
  }

  void _setMode(HabitMode mode, CreateHabitNotifier notifier) {
    notifier.updateMode(mode);
    notifier.updateHabitType(
        mode == HabitMode.custom ? HabitType.numeric : HabitType.boolean);
    if (mode == HabitMode.custom) {
      notifier.updateTargetCount(int.tryParse(_target.text) ?? 0);
    } else if (mode == HabitMode.avoid) {
      notifier.updateSchedule(
          type: 'daily',
          targetCount: 1,
          intervalDays: 1,
          effectiveFromEpochDay: _todayEpochDay);
    }
  }

  @override
  Widget build(BuildContext context) {
    final state = ref.watch(createHabitProvider);
    final notifier = ref.read(createHabitProvider.notifier);
    final theme = Theme.of(context);
    return PopScope(
      canPop: !_saving && _step == 0,
      onPopInvokedWithResult: (popped, _) {
        if (!popped && !_saving && _step > 0) _moveTo(_step - 1);
      },
      child: Scaffold(
        appBar: AppBar(
          title: const Text('Create New Habit'),
          leading: BackButton(
              onPressed: _saving
                  ? null
                  : () {
                      if (_step > 0) {
                        _moveTo(_step - 1);
                      } else {
                        Navigator.of(context).maybePop();
                      }
                    }),
        ),
        body: SafeArea(
          bottom: false,
          child: Center(
            child: ConstrainedBox(
              constraints: const BoxConstraints(maxWidth: 560),
              child: ListView(
                key: ValueKey(_step),
                padding: const EdgeInsets.fromLTRB(20, 6, 20, 20),
                children: [
                  Row(children: [
                    for (var i = 0; i < _steps.length; i++)
                      Expanded(
                        child: Padding(
                          padding: EdgeInsets.only(
                              right: i == _steps.length - 1 ? 0 : 8),
                          child: Column(
                              crossAxisAlignment: CrossAxisAlignment.start,
                              children: [
                                AnimatedContainer(
                                  duration: const Duration(milliseconds: 180),
                                  height: 4,
                                  decoration: BoxDecoration(
                                    color: i < _step
                                        ? const Color(0xFF37786F)
                                        : i == _step
                                            ? const Color(0xFFE8AC72)
                                            : theme.colorScheme.outlineVariant,
                                    borderRadius: BorderRadius.circular(3),
                                  ),
                                ),
                                const SizedBox(height: 6),
                                Text(_steps[i],
                                    style:
                                        theme.textTheme.labelMedium?.copyWith(
                                      fontWeight: i == _step
                                          ? FontWeight.w800
                                          : FontWeight.w500,
                                    )),
                              ]),
                        ),
                      ),
                  ]),
                  const SizedBox(height: 22),
                  Text(_headings[_step],
                      style: theme.textTheme.headlineMedium?.copyWith(
                          color: theme.colorScheme.onSurface,
                          fontWeight: FontWeight.w800)),
                  const SizedBox(height: 6),
                  Text(_descriptions[_step], style: theme.textTheme.bodyMedium),
                  const SizedBox(height: 16),
                  if (_step == 0) ..._identity(state, notifier, theme),
                  if (_step == 1) ..._tracking(state, notifier),
                  if (_step == 2) ...[
                    ReminderTimePicker(
                      isEnabled: state.isReminderEnabled,
                      reminderTime: state.reminderTime,
                      onEnabledChanged: notifier.updateReminderEnabled,
                      onTimeChanged: notifier.updateReminderTime,
                      alarmEnabled: state.alarmEnabled,
                      alarmSoundUri: state.alarmSoundUri,
                      onAlarmEnabledChanged: notifier.updateAlarmEnabled,
                      onAlarmSoundChanged: notifier.updateAlarmSound,
                    ),
                    const SizedBox(height: 16),
                    ListTile(
                      contentPadding: EdgeInsets.zero,
                      leading: const Icon(Icons.check_circle_outline),
                      title: Text(state.title),
                      subtitle: const Text('Ready to add to your habits'),
                    ),
                  ],
                  if (_error != null && _step != 0)
                    Padding(
                      padding: const EdgeInsets.only(top: 10),
                      child: Semantics(
                          liveRegion: true,
                          child: Text(_error!,
                              style:
                                  TextStyle(color: theme.colorScheme.error))),
                    ),
                ],
              ),
            ),
          ),
        ),
        bottomNavigationBar: SafeArea(
          minimum: const EdgeInsets.fromLTRB(20, 8, 20, 12),
          child: FilledButton(
            style: FilledButton.styleFrom(
              backgroundColor: const Color(0xFFF4C391),
              foregroundColor: const Color(0xFF203B39),
            ),
            onPressed: _saving ? null : _advance,
            child: Text(_saving
                ? 'Saving…'
                : _step == 2
                    ? 'Save Habit'
                    : 'Continue'),
          ),
        ),
      ),
    );
  }

  List<Widget> _identity(CreateHabitState state, CreateHabitNotifier notifier,
          ThemeData theme) =>
      [
        Container(
          padding: const EdgeInsets.all(14),
          decoration: BoxDecoration(
              color: const Color(0xFF16454F),
              borderRadius: BorderRadius.circular(14)),
          child: Row(children: [
            CircleAvatar(
              backgroundColor: Color.alphaBlend(
                  state.color.color.withValues(alpha: .18), Colors.white),
              child: Icon(state.icon.toIconData, color: state.color.color),
            ),
            const SizedBox(width: 12),
            Expanded(
                child: Text(
                    state.title.trim().isEmpty
                        ? 'Your habit'
                        : state.title.trim(),
                    maxLines: 2,
                    overflow: TextOverflow.ellipsis,
                    style: theme.textTheme.titleLarge?.copyWith(
                        color: Colors.white, fontWeight: FontWeight.w700))),
          ]),
        ),
        const SizedBox(height: 14),
        TextFormField(
          initialValue: state.title,
          onChanged: (value) {
            notifier.updateTitle(value);
            if (_error != null) setState(() => _error = null);
          },
          decoration: InputDecoration(
              labelText: 'Habit Title',
              hintText: 'Read before bed',
              errorText: _error),
          textCapitalization: TextCapitalization.sentences,
          textInputAction: TextInputAction.next,
        ),
        const SizedBox(height: 12),
        TextFormField(
          initialValue: state.description,
          onChanged: notifier.updateDescription,
          decoration:
              const InputDecoration(labelText: 'Description (Optional)'),
          textCapitalization: TextCapitalization.sentences,
        ),
        const SizedBox(height: 16),
        IconSelector(
            selectedIcon: state.icon, onIconSelected: notifier.updateIcon),
        const SizedBox(height: 12),
        ColorSelector(
            selectedColor: state.color, onColorSelected: notifier.updateColor),
      ];

  List<Widget> _tracking(
          CreateHabitState state, CreateHabitNotifier notifier) =>
      [
        Wrap(
          spacing: 8,
          children: [
            for (final mode in HabitMode.values)
              ChoiceChip(
                label: Text(switch (mode) {
                  HabitMode.normal => 'Normal',
                  HabitMode.avoid => 'Avoid',
                  HabitMode.custom => 'Custom',
                }),
                selected: state.mode == mode,
                onSelected: (_) => _setMode(mode, notifier),
              ),
          ],
        ),
        const SizedBox(height: 8),
        Text(switch (state.mode) {
          HabitMode.normal => 'Check it off when you do it.',
          HabitMode.avoid =>
            'Clean days count automatically. Log only a lapse.',
          HabitMode.custom =>
            'Record an amount with a unit and optional target.',
        }),
        if (state.mode == HabitMode.custom) ...[
          const SizedBox(height: 12),
          Wrap(
            spacing: 8,
            children: [
              for (final (name, unit, target, increment, hasGoal) in _presets)
                ActionChip(
                    label: Text(name),
                    onPressed: () {
                      _unit.text = unit;
                      _target.text = target.toString();
                      _increment.text = increment.toString();
                      notifier.updateCustomUnit(unit);
                      notifier.updateTargetCount(target);
                      notifier.updateAmountPerTap(increment);
                      notifier.updateHasDailyGoal(hasGoal);
                    }),
            ],
          ),
          const SizedBox(height: 12),
          TextField(
              controller: _unit,
              onChanged: notifier.updateCustomUnit,
              decoration: const InputDecoration(
                  labelText: 'Unit', hintText: 'pages, minutes, reps')),
          SwitchListTile(
            contentPadding: EdgeInsets.zero,
            title: const Text('Set a daily target'),
            value: state.hasDailyGoal,
            onChanged: notifier.updateHasDailyGoal,
          ),
          if (state.hasDailyGoal) ...[
            TextField(
                controller: _target,
                keyboardType: TextInputType.number,
                decoration: const InputDecoration(labelText: 'Daily target'),
                onChanged: (text) =>
                    notifier.updateTargetCount(int.tryParse(text) ?? 0)),
            const SizedBox(height: 10),
          ],
          TextField(
              controller: _increment,
              keyboardType: TextInputType.number,
              decoration: const InputDecoration(labelText: 'Amount per tap'),
              onChanged: (text) =>
                  notifier.updateAmountPerTap(int.tryParse(text) ?? 0)),
        ],
        const SizedBox(height: 16),
        if (state.mode != HabitMode.avoid)
          SchedulePicker(
            type: state.scheduleType,
            targetCount: state.scheduleTargetCount,
            intervalDays: state.scheduleIntervalDays,
            weekdaysMask: state.scheduleWeekdaysMask,
            effectiveFromEpochDay:
                state.scheduleEffectiveFromEpochDay ?? _todayEpochDay,
            validationError: state.scheduleError,
            onChanged: (draft) => notifier.updateSchedule(
              type: draft.type,
              targetCount: draft.targetCount,
              intervalDays: draft.intervalDays,
              weekdaysMask: draft.weekdaysMask,
              effectiveFromEpochDay: draft.effectiveFromEpochDay,
            ),
          ),
      ];
}

int get _todayEpochDay {
  final now = DateTime.now();
  return DateTime.utc(now.year, now.month, now.day)
      .difference(DateTime.utc(1970))
      .inDays;
}
