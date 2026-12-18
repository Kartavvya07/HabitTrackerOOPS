package com.habittracker.app.reminders;

import android.app.NotificationManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import com.habittracker.app.data.db.AppDatabase;
import com.habittracker.app.data.db.HabitRepository;
import com.habittracker.app.domain.HabitProgressEvaluator;
import com.habittracker.app.widget.HabitWidgetProvider;

/**
 * Handles notification action buttons ("Mark Complete", "Snooze 15m") in the background.
 */
public class NotificationActionReceiver extends BroadcastReceiver {

    public static final String ACTION_MARK_COMPLETE = "com.habittracker.app.ACTION_MARK_COMPLETE";
    public static final String ACTION_SNOOZE_15M = "com.habittracker.app.ACTION_SNOOZE_15M";
    public static final String ACTION_STOP_ALARM = "com.habittracker.app.ACTION_STOP_ALARM";

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null || intent.getAction() == null) return;

        String action = intent.getAction();
        String habitId = intent.getStringExtra(ReminderScheduler.EXTRA_HABIT_ID);
        int notificationId = intent.getIntExtra(ReminderScheduler.EXTRA_NOTIFICATION_ID, 0);

        if (habitId == null || habitId.isEmpty()) return;
        AlarmRingService.stopForHabit(context, habitId);
        if (ACTION_STOP_ALARM.equals(action)) return;

        NotificationManager nm =
                (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm != null && notificationId != 0) {
            nm.cancel(notificationId);
        }

        if (ACTION_MARK_COMPLETE.equals(action)) {
            PendingResult pendingResult = goAsync();
            AppDatabase.databaseWriteExecutor.execute(() -> {
                try {
                    AppDatabase db = AppDatabase.getInstance(context);
                    HabitRepository repo = new HabitRepository(db);
                    HabitProgressEvaluator evaluator = new HabitProgressEvaluator();
                    evaluator.logProgress(repo, habitId, null, null, null, "completed", null, null);
                    HabitWidgetProvider.requestRefresh(context);
                } catch (Exception ignored) {
                } finally {
                    pendingResult.finish();
                }
            });
        } else if (ACTION_SNOOZE_15M.equals(action)) {
            ReminderScheduler scheduler = new ReminderScheduler(context);
            int snoozeId = ReminderScheduler.getSnoozeNotificationId(habitId);
            long trigger = System.currentTimeMillis() + 15L * 60_000L;
            String title = intent.getStringExtra(ReminderScheduler.EXTRA_TITLE);
            if (title == null) title = "Habit Reminder (Snoozed)";
            String body = "Your snoozed habit reminder is due.";
            if (intent.getBooleanExtra(ReminderScheduler.EXTRA_RING, false)) {
                scheduler.scheduleAlarm(snoozeId, title, body, trigger, habitId, true, true);
            } else {
                scheduler.scheduleAlarm(snoozeId, title, body, trigger, habitId);
            }
        }
    }
}
