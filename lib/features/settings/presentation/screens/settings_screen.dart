import 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:go_router/go_router.dart';

import '../../../../core/bridge/backend_channel.dart';
import '../../../../core/notifications/notification_provider.dart';
import '../providers/vacation_mode_provider.dart';
import '../widgets/battery_optimization_dialog.dart';
import 'mysql_screen.dart';

/// App Settings screen incorporating Vacation Mode, Notifications & Updates management.
class SettingsScreen extends ConsumerWidget {
  const SettingsScreen({super.key});

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final isVacationModeActive = ref.watch(vacationModeProvider);
    final theme = Theme.of(context);

    return Scaffold(
      appBar: AppBar(
        title: const Text('Settings'),
        centerTitle: false,
      ),
      body: SafeArea(
        child: SingleChildScrollView(
          child: Center(
            child: ConstrainedBox(
              constraints: const BoxConstraints(maxWidth: 720),
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Padding(
                    padding: const EdgeInsets.symmetric(horizontal: 16, vertical: 8),
                    child: Text(
                      'Preferences',
                      style: theme.textTheme.titleMedium?.copyWith(
                        fontWeight: FontWeight.bold,
                        color: theme.colorScheme.primary,
                      ),
                    ),
                  ),
                  Card(
                    margin: const EdgeInsets.symmetric(horizontal: 16, vertical: 4),
                    child: SwitchListTile(
                      secondary: Icon(
                        isVacationModeActive
                            ? Icons.beach_access_rounded
                            : Icons.beach_access_outlined,
                        color: isVacationModeActive ? theme.colorScheme.tertiary : null,
                      ),
                      title: const Text('Vacation Mode'),
                      subtitle: const Text('Pause streaks and notifications while away'),
                      value: isVacationModeActive,
                      onChanged: (value) {
                        ref.read(vacationModeProvider.notifier).setVacationMode(value);
                      },
                    ),
                  ),
                  const SizedBox(height: 16),
                  ListTile(
                    leading: const Icon(Icons.sync),
                    title: const Text('MySQL sync'),
                    trailing: const Icon(Icons.chevron_right),
                    onTap: () => Navigator.push(context,
                        MaterialPageRoute(builder: (_) => const MySqlScreen())),
                  ),
                  ListTile(
                    leading: const Icon(Icons.landscape_outlined),
                    title: const Text('Welcome guide'),
                    trailing: const Icon(Icons.chevron_right),
                    onTap: () => context.push('/welcome'),
                  ),
                  Padding(
                    padding: const EdgeInsets.symmetric(horizontal: 16, vertical: 8),
                    child: Text(
                      'Notifications & Reminders',
                      style: theme.textTheme.titleMedium?.copyWith(
                        fontWeight: FontWeight.bold,
                        color: theme.colorScheme.primary,
                      ),
                    ),
                  ),
                  Card(
                    margin: const EdgeInsets.symmetric(horizontal: 16, vertical: 4),
                    child: Column(
                      children: [
                        ListTile(
                          leading: Icon(
                            Icons.notifications_active_outlined,
                            color: theme.colorScheme.primary,
                          ),
                          title: const Text('Notification Permissions'),
                          subtitle: const Text('Request system notification permissions'),
                          trailing: const Icon(Icons.chevron_right),
                          onTap: () async {
                            final notificationService =
                                ref.read(notificationServiceProvider);
                            final granted =
                                await notificationService.requestPermissions();
                            if (context.mounted) {
                              ScaffoldMessenger.of(context).showSnackBar(
                                SnackBar(
                                  content: Text(
                                    granted
                                        ? 'Notification permissions granted'
                                        : 'Notification permissions denied',
                                  ),
                                ),
                              );
                            }
                          },
                        ),
                        const Divider(height: 1),
                        ListTile(
                          leading: Icon(
                            Icons.battery_saver_outlined,
                            color: theme.colorScheme.primary,
                          ),
                          title: const Text('Battery Optimization Guide'),
                          subtitle: const Text(
                            'Exempt app from OEM task killers for reliable alarms',
                          ),
                          trailing: const Icon(Icons.chevron_right),
                          onTap: () {
                            showDialog<void>(
                              context: context,
                              builder: (_) => const BatteryOptimizationDialog(),
                            );
                          },
                        ),
                      ],
                    ),
                  ),
                  const SizedBox(height: 16),
                  Padding(
                    padding: const EdgeInsets.symmetric(horizontal: 16, vertical: 8),
                    child: Text(
                      'Backup & Restore',
                      style: theme.textTheme.titleMedium?.copyWith(
                        fontWeight: FontWeight.bold,
                        color: theme.colorScheme.primary,
                      ),
                    ),
                  ),
                  Card(
                    margin: const EdgeInsets.symmetric(horizontal: 16, vertical: 4),
                    child: Column(
                      children: [
                        ListTile(
                          leading: Icon(
                            Icons.upload_file_outlined,
                            color: theme.colorScheme.primary,
                          ),
                          title: const Text('Export backup'),
                          subtitle: const Text('Save habits and logs as a JSON file'),
                          trailing: const Icon(Icons.chevron_right),
                          onTap: () => _handleExportBackup(context),
                        ),
                        const Divider(height: 1),
                        ListTile(
                          leading: Icon(
                            Icons.download_outlined,
                            color: theme.colorScheme.primary,
                          ),
                          title: const Text('Import backup'),
                          subtitle: const Text('Merge habits and logs from a JSON backup'),
                          trailing: const Icon(Icons.chevron_right),
                          onTap: () => _handleImportBackup(context),
                        ),
                      ],
                    ),
                  ),
                  const SizedBox(height: 16),
                  Padding(
                    padding: const EdgeInsets.symmetric(horizontal: 16, vertical: 8),
                    child: Text(
                      'About',
                      style: theme.textTheme.titleMedium?.copyWith(
                        fontWeight: FontWeight.bold,
                        color: theme.colorScheme.primary,
                      ),
                    ),
                  ),
                  Card(
                    margin: const EdgeInsets.symmetric(horizontal: 16, vertical: 4),
                    child: ListTile(
                      leading: Icon(
                        Icons.info_outline,
                        color: theme.colorScheme.onSurfaceVariant,
                      ),
                      title: const Text('Habit Tracker'),
                      subtitle: const Text('Version 0.5.0-beta'),
                      trailing: Text(
                        'Clean Architecture',
                        style: theme.textTheme.labelSmall?.copyWith(
                          color: theme.colorScheme.onSurfaceVariant,
                        ),
                      ),
                    ),
                  ),
                  const SizedBox(height: 24),
                ],
              ),
            ),
          ),
        ),
      ),
    );
  }

  Future<void> _handleExportBackup(BuildContext context) async {
    try {
      final result = await BackendChannel.instance
          .invoke<Map<Object?, Object?>>('exportBackupToFile');
      if (!context.mounted) return;
      final cancelled = (result?['cancelled'] as bool?) ?? false;
      if (!cancelled) {
        ScaffoldMessenger.of(context).showSnackBar(
          const SnackBar(content: Text('Backup exported successfully')),
        );
      }
    } on PlatformException catch (e) {
      if (!context.mounted) return;
      ScaffoldMessenger.of(context).showSnackBar(
        SnackBar(content: Text(e.message ?? 'Failed to export backup')),
      );
    } catch (e) {
      if (!context.mounted) return;
      ScaffoldMessenger.of(context).showSnackBar(
        SnackBar(content: Text('Failed to export backup: $e')),
      );
    }
  }

  Future<void> _handleImportBackup(BuildContext context) async {
    final confirmed = await showDialog<bool>(
      context: context,
      builder: (dialogContext) => AlertDialog(
        title: const Text('Import Backup'),
        content: const Text(
          'This will merge habits and logs from the selected JSON backup into your existing data without deleting anything.',
        ),
        actions: [
          TextButton(
            onPressed: () => Navigator.of(dialogContext).pop(false),
            child: const Text('Cancel'),
          ),
          FilledButton(
            onPressed: () => Navigator.of(dialogContext).pop(true),
            child: const Text('Import'),
          ),
        ],
      ),
    );
    if (confirmed != true || !context.mounted) return;

    try {
      final result = await BackendChannel.instance
          .invoke<Map<Object?, Object?>>('importBackupFromFile');
      if (!context.mounted) return;
      final cancelled = (result?['cancelled'] as bool?) ?? false;
      if (!cancelled) {
        final habitsCount = (result?['habitsImported'] as num?)?.toInt() ?? 0;
        final logsCount = (result?['logsImported'] as num?)?.toInt() ?? 0;
        ScaffoldMessenger.of(context).showSnackBar(
          SnackBar(
            content: Text(
              'Imported $habitsCount habit(s) and $logsCount log(s)',
            ),
          ),
        );
      }
    } on PlatformException catch (e) {
      if (!context.mounted) return;
      ScaffoldMessenger.of(context).showSnackBar(
        SnackBar(content: Text(e.message ?? 'Invalid backup file')),
      );
    } catch (e) {
      if (!context.mounted) return;
      ScaffoldMessenger.of(context).showSnackBar(
        SnackBar(content: Text('Failed to import backup: $e')),
      );
    }
  }
}
