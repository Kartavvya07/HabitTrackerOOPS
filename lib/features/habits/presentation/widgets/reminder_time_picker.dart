import 'package:flutter/material.dart';
import 'package:flutter/services.dart';

import '../../../../core/bridge/backend_channel.dart';

/// Interactive UI component for configuring habit reminders and selecting reminder times.
class ReminderTimePicker extends StatelessWidget {
  final bool isEnabled;
  final String? reminderTime;
  final ValueChanged<bool> onEnabledChanged;
  final ValueChanged<String> onTimeChanged;
  final bool alarmEnabled;
  final String? alarmSoundUri;
  final ValueChanged<bool>? onAlarmEnabledChanged;
  final ValueChanged<String?>? onAlarmSoundChanged;

  const ReminderTimePicker({
    super.key,
    required this.isEnabled,
    required this.reminderTime,
    required this.onEnabledChanged,
    required this.onTimeChanged,
    this.alarmEnabled = false,
    this.alarmSoundUri,
    this.onAlarmEnabledChanged,
    this.onAlarmSoundChanged,
  });

  TimeOfDay _parseTimeOfDay(String? timeStr) {
    if (timeStr == null || timeStr.isEmpty) {
      return const TimeOfDay(hour: 8, minute: 0);
    }
    final parts = timeStr.split(':');
    if (parts.length != 2) return const TimeOfDay(hour: 8, minute: 0);
    final hour = int.tryParse(parts[0]) ?? 8;
    final minute = int.tryParse(parts[1]) ?? 0;
    return TimeOfDay(hour: hour, minute: minute);
  }

  String _formatTimeOfDay(TimeOfDay time) {
    final hour = time.hour.toString().padLeft(2, '0');
    final minute = time.minute.toString().padLeft(2, '0');
    return '$hour:$minute';
  }

  @override
  Widget build(BuildContext context) {
    final theme = Theme.of(context);
    final parsedTime = _parseTimeOfDay(reminderTime);

    return Container(
      padding: const EdgeInsets.all(16),
      decoration: BoxDecoration(
        color: theme.colorScheme.surfaceContainerHighest.withValues(alpha: 0.3),
        borderRadius: BorderRadius.circular(16),
        border: Border.all(
          color: theme.colorScheme.outlineVariant.withValues(alpha: 0.5),
        ),
      ),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Row(
            mainAxisAlignment: MainAxisAlignment.spaceBetween,
            children: [
              Row(
                children: [
                  Icon(
                    Icons.notifications_outlined,
                    color: theme.colorScheme.primary,
                  ),
                  const SizedBox(width: 12),
                  Text(
                    'Habit Reminder',
                    style: theme.textTheme.titleMedium?.copyWith(
                      fontWeight: FontWeight.bold,
                    ),
                  ),
                ],
              ),
              Switch(
                value: isEnabled,
                onChanged: (val) {
                  onEnabledChanged(val);
                  if (val && (reminderTime == null || reminderTime!.isEmpty)) {
                    onTimeChanged('08:00');
                  }
                },
              ),
            ],
          ),
          if (isEnabled) ...[
            const SizedBox(height: 12),
            Row(
              mainAxisAlignment: MainAxisAlignment.spaceBetween,
              children: [
                Text(
                  'Reminder Time',
                  style: theme.textTheme.bodyMedium?.copyWith(
                    color: theme.colorScheme.onSurfaceVariant,
                  ),
                ),
                OutlinedButton.icon(
                  onPressed: () async {
                    final picked = await showTimePicker(
                      context: context,
                      initialTime: parsedTime,
                    );
                    if (picked != null && context.mounted) {
                      onTimeChanged(_formatTimeOfDay(picked));
                    }
                  },
                  icon: const Icon(Icons.access_time),
                  label: Text(
                    parsedTime.format(context),
                    style: const TextStyle(fontWeight: FontWeight.bold),
                  ),
                ),
              ],
            ),
            if (onAlarmEnabledChanged != null &&
                onAlarmSoundChanged != null) ...[
              const Divider(height: 24),
              SwitchListTile(
                contentPadding: EdgeInsets.zero,
                title: const Text('Ring like an alarm'),
                subtitle: const Text('Ring for up to 5 minutes.'),
                value: alarmEnabled,
                onChanged: onAlarmEnabledChanged,
              ),
              if (alarmEnabled)
                _AlarmSoundOptions(
                    uri: alarmSoundUri, onChanged: onAlarmSoundChanged!),
            ],
          ],
        ],
      ),
    );
  }
}

class _AlarmSoundOptions extends StatefulWidget {
  const _AlarmSoundOptions({required this.uri, required this.onChanged});

  final String? uri;
  final ValueChanged<String?> onChanged;

  @override
  State<_AlarmSoundOptions> createState() => _AlarmSoundOptionsState();
}

class _AlarmSoundOptionsState extends State<_AlarmSoundOptions>
    with WidgetsBindingObserver {
  bool? _exactAllowed;
  String _sound = 'Device default';

  @override
  void initState() {
    super.initState();
    WidgetsBinding.instance.addObserver(this);
    _refresh();
  }

  @override
  void didChangeAppLifecycleState(AppLifecycleState state) {
    if (state == AppLifecycleState.resumed) _refresh();
  }

  @override
  void didUpdateWidget(_AlarmSoundOptions oldWidget) {
    super.didUpdateWidget(oldWidget);
    if (widget.uri != oldWidget.uri) _refresh();
  }

  @override
  void dispose() {
    WidgetsBinding.instance.removeObserver(this);
    super.dispose();
  }

  Future<void> _refresh() async {
    final uri = widget.uri;
    final channel = BackendChannel.instance;
    try {
      final allowed = await channel.invoke<bool>('canScheduleHabitAlarm');
      final sound =
          await channel.invoke<String>('habitAlarmSoundName', {'uri': uri});
      if (mounted && widget.uri == uri) {
        setState(() {
          _exactAllowed = allowed;
          _sound = sound ?? 'Device default';
        });
      }
    } on PlatformException {
      if (mounted) setState(() => _exactAllowed = false);
    } on MissingPluginException {
      if (mounted) setState(() => _exactAllowed = false);
    }
  }

  Future<void> _chooseSound() async {
    try {
      final picked =
          await BackendChannel.instance.invoke<Map<Object?, Object?>>(
        'pickHabitAlarmSound',
        {'uri': widget.uri},
      );
      if (mounted && picked != null) widget.onChanged(picked['uri'] as String?);
    } on PlatformException {
      _showMessage('The alarm sound picker is unavailable.');
    } on MissingPluginException {
      _showMessage('Alarm sounds are available on Android.');
    }
  }

  Future<void> _openSettings() async {
    try {
      await BackendChannel.instance.invoke<void>('openHabitAlarmSettings');
    } on PlatformException {
      _showMessage('Open Alarms & reminders in Android settings.');
    } on MissingPluginException {
      _showMessage('Alarm settings are available on Android.');
    }
  }

  void _showMessage(String message) {
    if (!mounted) return;
    ScaffoldMessenger.of(context).showSnackBar(
      SnackBar(content: Text(message)),
    );
  }

  @override
  Widget build(BuildContext context) => Column(
        crossAxisAlignment: CrossAxisAlignment.stretch,
        children: [
          ListTile(
            contentPadding: EdgeInsets.zero,
            leading: const Icon(Icons.music_note_outlined),
            title: const Text('Alarm sound'),
            subtitle: Text(_sound),
            trailing: const Icon(Icons.chevron_right),
            onTap: _chooseSound,
          ),
          if (_exactAllowed == false) ...[
            const Text(
                'Allow exact alarms in Android settings to hear the ring. Until then, this habit uses a regular notification.'),
            TextButton(
              onPressed: _openSettings,
              child: const Text('Open alarm settings'),
            ),
          ],
        ],
      );
}
