package com.habittracker.app.reminders;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import androidx.core.content.ContextCompat;

import com.habittracker.app.data.db.AppDatabase;
import com.habittracker.app.data.db.HabitEntity;
import com.habittracker.app.data.db.HabitRepository;
import com.habittracker.app.data.db.SettingsRepository;

import java.time.ZonedDateTime;

/**
 * BroadcastReceiver triggered by AlarmManager when a habit reminder fires.
 * Displays the notification and schedules the next occurrence for repeating habits.
 */
public class ReminderReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null) return;

        int notificationId = intent.getIntExtra(ReminderScheduler.EXTRA_NOTIFICATION_ID, 0);
        String title = intent.getStringExtra(ReminderScheduler.EXTRA_TITLE);
        String body = intent.getStringExtra(ReminderScheduler.EXTRA_BODY);
        String habitId = intent.getStringExtra(ReminderScheduler.EXTRA_HABIT_ID);

        if (title == null) title = "Habit Reminder";
        if (body == null) body = "Time to complete your habit!";

        ReminderScheduler scheduler = new ReminderScheduler(context);
        if (habitId == null || habitId.isEmpty()
                || !intent.getBooleanExtra(ReminderScheduler.EXTRA_MANAGED, false)) {
            scheduler.showNotificationNow(notificationId, title, body, habitId);
        } else {
            final String reminderTitle = title;
            final String reminderBody = body;
            boolean snoozed = intent.getBooleanExtra(ReminderScheduler.EXTRA_SNOOZED, false);
            PendingResult pendingResult = goAsync();
            AppDatabase.databaseWriteExecutor.execute(() -> {
                try {
                    AppDatabase db = AppDatabase.getInstance(context);
                    HabitRepository repo = new HabitRepository(db);
                    SettingsRepository settings = new SettingsRepository(context);
                    HabitEntity habit = repo.getHabit(habitId);
                    if (habit != null && !habit.isArchived && habit.isReminderEnabled
                            && !settings.isVacationModeEnabled()) {
                        boolean ringing = false;
                        if (habit.alarmEnabled && scheduler.canScheduleExactAlarms()
                                && scheduler.hasNotificationPermission()
                                && intent.getBooleanExtra(ReminderScheduler.EXTRA_RING, false)) {
                            try {
                                ContextCompat.startForegroundService(context, new Intent(context, AlarmRingService.class)
                                        .putExtra(ReminderScheduler.EXTRA_HABIT_ID, habit.id)
                                        .putExtra(ReminderScheduler.EXTRA_TITLE, habit.title)
                                        .putExtra(ReminderScheduler.EXTRA_SOUND, habit.alarmSoundUri));
                                ringing = true;
                            } catch (RuntimeException ignored) {
                                // If Android rejects the foreground start, keep the reminder notification.
                            }
                        }
                        if (!ringing) {
                            scheduler.showNotificationNow(notificationId, reminderTitle,
                                    reminderBody, habit.id);
                        }
                        ZonedDateTime next = snoozed ? null : ReminderScheduler.computeNextReminderTime(
                                habit, ZonedDateTime.now().plusMinutes(1));
                        if (next != null) {
                            String nextBody = (habit.description != null && !habit.description.isEmpty())
                                    ? habit.description
                                    : "Time to complete your habit: " + habit.title;
                            scheduler.scheduleAlarm(
                                    ReminderScheduler.getNotificationId(habit.id),
                                    habit.title,
                                    nextBody,
                                    next.toInstant().toEpochMilli(),
                                    habit.id, habit.alarmEnabled, false
                            );
                        }
                    }
                } finally {
                    pendingResult.finish();
                }
            });
        }
    }
}
