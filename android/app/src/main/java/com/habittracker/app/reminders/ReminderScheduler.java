package com.habittracker.app.reminders;

import android.app.AlarmManager;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;
import androidx.core.content.ContextCompat;

import com.habittracker.app.MainActivity;
import com.habittracker.app.R;
import com.habittracker.app.data.db.HabitEntity;
import com.habittracker.app.data.db.HabitRepository;
import com.habittracker.app.data.db.SettingsRepository;

import java.time.Clock;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZonedDateTime;
import java.util.List;

/**
 * Native Java reminder scheduler using AlarmManager (with exact-alarm permission check
 * and inexact fallback) and NotificationCompat.
 */
public class ReminderScheduler {

    public static final String CHANNEL_ID = "habit_reminders";
    public static final String CHANNEL_NAME = "Habit Reminders";
    public static final String CHANNEL_DESCRIPTION = "Notifications for scheduled habit reminders";

    public static final String EXTRA_HABIT_ID = "habit_id";
    public static final String EXTRA_NOTIFICATION_ID = "notification_id";
    public static final String EXTRA_TITLE = "title";
    public static final String EXTRA_BODY = "body";
    static final String EXTRA_RING = "ring";
    static final String EXTRA_SNOOZED = "snoozed";
    static final String EXTRA_SOUND = "alarm_sound";
    static final String EXTRA_MANAGED = "managed_habit_reminder";

    private final Context context;
    private final Clock clock;

    public ReminderScheduler(@NonNull Context context) {
        this(context, Clock.systemDefaultZone());
    }

    public ReminderScheduler(@NonNull Context context, @NonNull Clock clock) {
        this.context = context.getApplicationContext();
        this.clock = clock;
    }

    public static int getNotificationId(@NonNull String habitId) {
        int hash = habitId.hashCode();
        long abs = Math.abs((long) hash);
        return (int) (abs % 2147483647L);
    }

    public static int getSnoozeNotificationId(@NonNull String habitId) {
        return getNotificationId(habitId) + 9999;
    }

    public void ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationManager manager =
                    (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
            if (manager != null) {
                NotificationChannel channel = new NotificationChannel(
                        CHANNEL_ID,
                        CHANNEL_NAME,
                        NotificationManager.IMPORTANCE_HIGH
                );
                channel.setDescription(CHANNEL_DESCRIPTION);
                channel.enableVibration(true);
                manager.createNotificationChannel(channel);
            }
        }
    }

    public boolean hasNotificationPermission() {
        NotificationManager manager = context.getSystemService(NotificationManager.class);
        if (manager != null && !manager.areNotificationsEnabled()) return false;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            return ContextCompat.checkSelfPermission(
                    context, android.Manifest.permission.POST_NOTIFICATIONS)
                    == PackageManager.PERMISSION_GRANTED;
        }
        return true;
    }

    public boolean canScheduleExactAlarms() {
        AlarmManager manager = context.getSystemService(AlarmManager.class);
        return manager != null &&
                (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || manager.canScheduleExactAlarms());
    }

    @Nullable
    public ZonedDateTime computeNextReminderTime(@NonNull HabitEntity habit) {
        return computeNextReminderTime(habit, ZonedDateTime.now(clock));
    }

    @Nullable
    public static ZonedDateTime computeNextReminderTime(
            @NonNull HabitEntity habit,
            @NonNull ZonedDateTime fromDateTime) {
        if (!habit.isReminderEnabled || habit.reminderTime == null || habit.isArchived) {
            return null;
        }
        String[] parts = habit.reminderTime.split(":");
        if (parts.length != 2) return null;

        int hour;
        int minute;
        try {
            hour = Integer.parseInt(parts[0].trim());
            minute = Integer.parseInt(parts[1].trim());
        } catch (NumberFormatException e) {
            return null;
        }
        if (hour < 0 || hour > 23 || minute < 0 || minute > 59) {
            return null;
        }

        ZonedDateTime baseMinute = fromDateTime.withSecond(0).withNano(0);
        ZonedDateTime scheduled = baseMinute.withHour(hour).withMinute(minute);

        if (scheduled.isBefore(baseMinute)) {
            switch (habit.frequency) {
                case "weekly":
                    scheduled = scheduled.plusDays(7);
                    break;
                case "monthly":
                    LocalDate nextMonthFirst = scheduled.toLocalDate().plusMonths(1).withDayOfMonth(1);
                    int lastDay = YearMonth.from(nextMonthFirst).lengthOfMonth();
                    int targetDay = Math.min(scheduled.getDayOfMonth(), lastDay);
                    scheduled = ZonedDateTime.of(
                            nextMonthFirst.withDayOfMonth(targetDay),
                            scheduled.toLocalTime(),
                            scheduled.getZone()
                    );
                    break;
                case "daily":
                default:
                    scheduled = scheduled.plusDays(1);
                    break;
            }
        }
        return scheduled;
    }

    public void scheduleForHabit(
            @NonNull HabitEntity habit,
            @NonNull SettingsRepository settingsRepository) {
        int notificationId = getNotificationId(habit.id);
        if (settingsRepository.isVacationModeEnabled()) {
            cancelHabitReminder(habit.id);
            return;
        }

        ZonedDateTime nextTrigger = computeNextReminderTime(habit);
        if (nextTrigger == null) {
            cancelHabitReminder(habit.id);
            return;
        }

        String body = (habit.description != null && !habit.description.isEmpty())
                ? habit.description
                : "Time to complete your habit: " + habit.title;

        scheduleAlarm(notificationId, habit.title, body, nextTrigger.toInstant().toEpochMilli(),
                habit.id, habit.alarmEnabled, false);
    }

    public void scheduleAlarm(
            int notificationId,
            @NonNull String title,
            @NonNull String body,
            long triggerAtMillis,
            @Nullable String habitId) {
        scheduleAlarm(notificationId, title, body, triggerAtMillis, habitId, false, false, false);
    }

    void scheduleAlarm(int notificationId, String title, String body, long triggerAtMillis,
            @Nullable String habitId, boolean ring, boolean snoozed) {
        scheduleAlarm(notificationId, title, body, triggerAtMillis, habitId, ring, snoozed, true);
    }

    private void scheduleAlarm(int notificationId, String title, String body, long triggerAtMillis,
            @Nullable String habitId, boolean ring, boolean snoozed, boolean managed) {
        ensureNotificationChannel();
        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarmManager == null) return;

        Intent intent = new Intent(context, ReminderReceiver.class);
        intent.putExtra(EXTRA_NOTIFICATION_ID, notificationId);
        intent.putExtra(EXTRA_TITLE, title);
        intent.putExtra(EXTRA_BODY, body);
        intent.putExtra(EXTRA_SNOOZED, snoozed);
        intent.putExtra(EXTRA_MANAGED, managed);
        boolean exact = canScheduleExactAlarms();
        intent.putExtra(EXTRA_RING, ring && exact);
        if (habitId != null) {
            intent.putExtra(EXTRA_HABIT_ID, habitId);
        }

        PendingIntent pendingIntent = PendingIntent.getBroadcast(
                context,
                notificationId,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        try {
            if (ring && exact) {
                PendingIntent open = PendingIntent.getActivity(context, notificationId,
                        new Intent(context, MainActivity.class), PendingIntent.FLAG_IMMUTABLE);
                alarmManager.setAlarmClock(new AlarmManager.AlarmClockInfo(triggerAtMillis, open), pendingIntent);
                return;
            } else if (exact) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent);
                return;
            }
        } catch (SecurityException ignored) {
            // Exact alarm access may be revoked while a setting is being saved.
        }
        intent.putExtra(EXTRA_RING, false);
        PendingIntent fallback = PendingIntent.getBroadcast(context, notificationId, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, fallback);
    }

    public void cancelHabitReminder(@NonNull String habitId) {
        AlarmRingService.stopForHabit(context, habitId);
        cancelNotification(getNotificationId(habitId));
        cancelNotification(getSnoozeNotificationId(habitId));
    }

    public void cancelNotification(int notificationId) {
        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarmManager != null) {
            Intent intent = new Intent(context, ReminderReceiver.class);
            PendingIntent pendingIntent = PendingIntent.getBroadcast(
                    context,
                    notificationId,
                    intent,
                    PendingIntent.FLAG_NO_CREATE | PendingIntent.FLAG_IMMUTABLE
            );
            if (pendingIntent != null) {
                alarmManager.cancel(pendingIntent);
                pendingIntent.cancel();
            }
        }
        NotificationManager nm =
                (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm != null) {
            nm.cancel(notificationId);
        }
    }

    public void cancelAllNotifications(@NonNull HabitRepository habitRepository) {
        List<HabitEntity> habits = habitRepository.getAllHabits();
        for (HabitEntity h : habits) {
            cancelHabitReminder(h.id);
        }
        NotificationManager nm =
                (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm != null) {
            nm.cancelAll();
        }
    }

    public void reconcileReminders(
            @NonNull HabitRepository habitRepository,
            @NonNull SettingsRepository settingsRepository) {
        if (settingsRepository.isVacationModeEnabled()) {
            cancelAllNotifications(habitRepository);
            return;
        }
        List<HabitEntity> allHabits = habitRepository.getAllHabits();
        for (HabitEntity habit : allHabits) {
            if (!habit.isArchived && habit.isReminderEnabled && habit.reminderTime != null) {
                scheduleForHabit(habit, settingsRepository);
            } else {
                cancelHabitReminder(habit.id);
            }
        }
    }

    public void showNotificationNow(
            int notificationId,
            @NonNull String title,
            @NonNull String body,
            @Nullable String habitId) {
        ensureNotificationChannel();
        NotificationManager nm =
                (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return;

        Intent openIntent = new Intent(context, MainActivity.class);
        openIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent contentIntent = PendingIntent.getActivity(
                context,
                notificationId,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle(title)
                .setContentText(body)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setContentIntent(contentIntent);

        if (habitId != null && !habitId.isEmpty()) {
            Intent completeIntent = new Intent(context, NotificationActionReceiver.class);
            completeIntent.setAction(NotificationActionReceiver.ACTION_MARK_COMPLETE);
            completeIntent.putExtra(EXTRA_HABIT_ID, habitId);
            completeIntent.putExtra(EXTRA_NOTIFICATION_ID, notificationId);
            PendingIntent completePending = PendingIntent.getBroadcast(
                    context,
                    notificationId * 31 + 1,
                    completeIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
            );

            Intent snoozeIntent = new Intent(context, NotificationActionReceiver.class);
            snoozeIntent.setAction(NotificationActionReceiver.ACTION_SNOOZE_15M);
            snoozeIntent.putExtra(EXTRA_HABIT_ID, habitId);
            snoozeIntent.putExtra(EXTRA_NOTIFICATION_ID, notificationId);
            PendingIntent snoozePending = PendingIntent.getBroadcast(
                    context,
                    notificationId * 31 + 2,
                    snoozeIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
            );

            builder.addAction(0, "Mark Complete", completePending);
            builder.addAction(0, "Snooze 15m", snoozePending);
        }

        nm.notify(notificationId, builder.build());
    }
}
