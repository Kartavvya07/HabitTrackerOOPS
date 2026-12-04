import 'package:flutter_local_notifications/flutter_local_notifications.dart';

import '../../features/habits/data/repositories/channel_habit_repository.dart';
import '../../features/habits/domain/entities/habit_log.dart';
import '../../features/habits/domain/repositories/habit_repository.dart';
import '../../features/habits/domain/usecases/log_habit_progress_use_case.dart';
import '../../features/habits/domain/usecases/schedule_habit_reminders_use_case.dart';
import 'local_notification_service_impl.dart';

/// Handler for interactive notification action buttons ('Mark Complete', 'Snooze 15m').
class NotificationActionHandler {
  static const String markCompleteActionId = 'mark_complete';
  static const String snooze15mActionId = 'snooze_15m';

  /// Top-level or static background handler invoked when a user taps a notification action button.
  @pragma('vm:entry-point')
  static Future<void> handleNotificationResponse(
    NotificationResponse response, [
    HabitRepository? testRepository,
  ]) async {
    final actionId = response.actionId;
    final habitId = response.payload;

    if (habitId == null || habitId.isEmpty) return;

    try {
      if (actionId == markCompleteActionId) {
        final repo = testRepository ?? ChannelHabitRepository();
        final logUseCase = LogHabitProgressUseCase(repo);
        await logUseCase.execute(
          habitId: habitId,
          status: HabitLogStatus.completed,
        );
      } else if (actionId == snooze15mActionId) {
        final notificationService = LocalNotificationServiceImpl();
        final snoozeDate = DateTime.now().add(const Duration(minutes: 15));
        final notificationId =
            ScheduleHabitRemindersUseCase.getNotificationId(habitId) + 9999;

        await notificationService.scheduleNotification(
          id: notificationId,
          title: 'Snoozed Habit',
          body: 'Time to complete your habit!',
          scheduledDate: snoozeDate,
          payload: habitId,
        );
      }
    } catch (_) {
      // Handle background execution errors gracefully
    }
  }
}
