package com.habittracker.app.reminders;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationManager;
import android.content.Context;
import android.content.Intent;

import androidx.room.Room;
import androidx.test.core.app.ApplicationProvider;

import com.habittracker.app.data.db.AppDatabase;
import com.habittracker.app.data.db.HabitEntity;
import com.habittracker.app.data.db.HabitRepository;
import com.habittracker.app.data.db.SettingsRepository;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowAlarmManager;
import org.robolectric.shadows.ShadowNotificationManager;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class ReminderSchedulerTest {

    private Context context;
    private AppDatabase db;
    private HabitRepository habitRepository;
    private SettingsRepository settingsRepository;
    private ReminderScheduler scheduler;

    @Before
    public void setUp() {
        context = ApplicationProvider.getApplicationContext();
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase.class)
                .allowMainThreadQueries()
                .build();
        habitRepository = new HabitRepository(db);
        settingsRepository = new SettingsRepository(context);
        Clock fixedClock = Clock.fixed(
                Instant.parse("2026-01-31T10:00:00Z"), ZoneId.of("UTC"));
        scheduler = new ReminderScheduler(context, fixedClock);
    }

    @After
    public void tearDown() {
        db.close();
    }

    private HabitEntity habit(
            String id,
            String frequency,
            String reminderTime,
            boolean enabled,
            boolean archived) {
        return new HabitEntity(
                id, "Habit " + id, "Desc", "check", "blue",
                frequency, "boolean", 1,
                1000L, 1000L, archived, reminderTime, enabled
        );
    }

    @Test
    public void computeNextReminderTimeHandlesDailyWeeklyMonthlyAndDisabled() {
        ZonedDateTime base = ZonedDateTime.of(2026, 1, 31, 10, 0, 0, 0, ZoneId.of("UTC"));

        // Same day future
        ZonedDateTime sameDay = ReminderScheduler.computeNextReminderTime(
                habit("h1", "daily", "14:30", true, false), base);
        assertEquals(ZonedDateTime.of(2026, 1, 31, 14, 30, 0, 0, ZoneId.of("UTC")), sameDay);

        // Past time wraps daily -> Feb 1
        ZonedDateTime nextDay = ReminderScheduler.computeNextReminderTime(
                habit("h1", "daily", "08:00", true, false), base);
        assertEquals(ZonedDateTime.of(2026, 2, 1, 8, 0, 0, 0, ZoneId.of("UTC")), nextDay);

        // Past time wraps weekly -> Feb 7
        ZonedDateTime nextWeek = ReminderScheduler.computeNextReminderTime(
                habit("h2", "weekly", "08:00", true, false), base);
        assertEquals(ZonedDateTime.of(2026, 2, 7, 8, 0, 0, 0, ZoneId.of("UTC")), nextWeek);

        // Past time wraps monthly from Jan 31 -> Feb 28 (clamped)
        ZonedDateTime nextMonth = ReminderScheduler.computeNextReminderTime(
                habit("h3", "monthly", "08:00", true, false), base);
        assertEquals(ZonedDateTime.of(2026, 2, 28, 8, 0, 0, 0, ZoneId.of("UTC")), nextMonth);

        // Disabled / archived / invalid
        assertNull(ReminderScheduler.computeNextReminderTime(
                habit("h4", "daily", "08:00", false, false), base));
        assertNull(ReminderScheduler.computeNextReminderTime(
                habit("h5", "daily", "08:00", true, true), base));
        assertNull(ReminderScheduler.computeNextReminderTime(
                habit("h6", "daily", "99:99", true, false), base));
    }

    @Test
    public void scheduleAndVacationModeCancellation() {
        AlarmManager am = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        ShadowAlarmManager shadowAm = Shadows.shadowOf(am);

        HabitEntity h = habit("h1", "daily", "15:00", true, false);
        habitRepository.createHabit(h);
        scheduler.scheduleForHabit(h, settingsRepository);

        assertEquals(1, shadowAm.getScheduledAlarms().size());

        // Enabling vacation mode cancels scheduled alarms
        settingsRepository.setVacationModeEnabled(true);
        scheduler.reconcileReminders(habitRepository, settingsRepository);
        assertTrue(shadowAm.getScheduledAlarms().isEmpty());
    }

    @Test
    public void optedInHabitUsesAlarmClockWhenExactAlarmsAreAllowed() {
        AlarmManager alarmManager = context.getSystemService(AlarmManager.class);
        ShadowAlarmManager.setCanScheduleExactAlarms(true);
        HabitEntity habit = habit("ringing", "daily", "15:00", true, false);
        habit.alarmEnabled = true;

        scheduler.scheduleForHabit(habit, settingsRepository);

        AlarmManager.AlarmClockInfo alarm = alarmManager.getNextAlarmClock();
        assertNotNull(alarm);
        assertEquals(Instant.parse("2026-01-31T15:00:00Z").toEpochMilli(), alarm.getTriggerTime());
        scheduler.cancelHabitReminder(habit.id);
        assertNull(alarmManager.getNextAlarmClock());
    }

    @Test
    public void reconcileRemindersSchedulesOnlyEnabledActiveHabits() {
        AlarmManager am = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        ShadowAlarmManager shadowAm = Shadows.shadowOf(am);

        habitRepository.createHabit(habit("h-rec-1", "daily", "11:00", true, false));
        habitRepository.createHabit(habit("h-rec-2", "daily", "12:00", false, false));
        habitRepository.createHabit(habit("h-rec-3", "daily", "13:00", true, true));
        habitRepository.createHabit(habit("h-rec-4", "daily", "23:00", true, false));

        scheduler.reconcileReminders(habitRepository, settingsRepository);
        assertEquals(2, shadowAm.getScheduledAlarms().size());
    }

    @Test
    public void showNotificationNowIncludesMarkCompleteAndSnoozeActions() {
        NotificationManager nm =
                (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        ShadowNotificationManager shadowNm = Shadows.shadowOf(nm);

        scheduler.showNotificationNow(101, "Drink Water", "8 glasses", "h1");

        Notification posted = shadowNm.getNotification(101);
        assertNotNull(posted);
        assertEquals(2, posted.actions.length);
        assertEquals("Mark Complete", posted.actions[0].title.toString());
        assertEquals("Snooze 15m", posted.actions[1].title.toString());
    }

    @Test
    public void notificationActionReceiverSnoozesFor15MinutesAndIgnoresMissingId() {
        AlarmManager am = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        ShadowAlarmManager shadowAm = Shadows.shadowOf(am);

        NotificationActionReceiver receiver = new NotificationActionReceiver();

        // Missing habitId -> no-op
        Intent emptyIntent = new Intent(NotificationActionReceiver.ACTION_MARK_COMPLETE);
        receiver.onReceive(context, emptyIntent);
        assertEquals(0, shadowAm.getScheduledAlarms().size());

        // Snooze 15m -> schedules snooze alarm
        Intent snoozeIntent = new Intent(NotificationActionReceiver.ACTION_SNOOZE_15M);
        snoozeIntent.putExtra(ReminderScheduler.EXTRA_HABIT_ID, "h1");
        snoozeIntent.putExtra(ReminderScheduler.EXTRA_NOTIFICATION_ID, 42);
        receiver.onReceive(context, snoozeIntent);
        assertEquals(1, shadowAm.getScheduledAlarms().size());
    }
}
