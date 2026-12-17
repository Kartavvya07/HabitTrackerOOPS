package com.habittracker.app.bridge;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.room.Room;
import androidx.test.core.app.ApplicationProvider;

import com.habittracker.app.data.db.AppDatabase;
import com.habittracker.app.data.db.HabitEntity;
import com.habittracker.app.data.db.HabitLogEntity;
import com.habittracker.app.data.db.HabitRepository;
import com.habittracker.app.data.db.SettingsRepository;
import com.habittracker.app.domain.BackupManager;
import com.habittracker.app.domain.DailyCompletionCalculator;
import com.habittracker.app.domain.HabitProgressEvaluator;
import com.habittracker.app.domain.StreakCalculator;
import com.habittracker.app.reminders.ReminderScheduler;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.AbstractExecutorService;
import java.util.concurrent.TimeUnit;

import io.flutter.plugin.common.EventChannel;
import io.flutter.plugin.common.MethodCall;
import io.flutter.plugin.common.MethodChannel;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class HabitChannelHandlerTest {

    private static final class DirectExecutorService extends AbstractExecutorService {
        @Override public void shutdown() {}
        @Override public List<Runnable> shutdownNow() { return new ArrayList<>(); }
        @Override public boolean isShutdown() { return false; }
        @Override public boolean isTerminated() { return false; }
        @Override public boolean awaitTermination(long timeout, TimeUnit unit) { return true; }
        @Override public void execute(Runnable command) { command.run(); }
    }

    private AppDatabase db;
    private HabitRepository habitRepository;
    private SettingsRepository settingsRepository;
    private HabitChannelHandler handler;

    @Before
    public void setUp() {
        Context context = ApplicationProvider.getApplicationContext();
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase.class)
                .allowMainThreadQueries()
                .build();
        habitRepository = new HabitRepository(db);
        settingsRepository = new SettingsRepository(context);
        handler = new HabitChannelHandler(
                habitRepository,
                settingsRepository,
                new StreakCalculator(),
                new DailyCompletionCalculator(),
                new HabitProgressEvaluator(),
                new ReminderScheduler(context),
                null,
                new DirectExecutorService()
        );
    }

    @After
    public void tearDown() {
        db.close();
    }

    @Test
    public void appearanceAndProfileSurviveReopeningSettings() {
        settingsRepository.setDarkMode(true);
        settingsRepository.setProfileName("  Sam  ");
        settingsRepository.setVacationModeEnabled(true);
        SettingsRepository reopened = new SettingsRepository(ApplicationProvider.getApplicationContext());
        assertTrue(reopened.isDarkMode());
        assertEquals("Sam", reopened.getProfileName());
        assertTrue(reopened.isVacationModeEnabled());
        reopened.setVacationModeEnabled(false);
        assertTrue(reopened.isDarkMode());
    }

    @Test
    public void exportBackupToFileDelegatesSuggestedFileNameAndJson() {
        habitRepository.createHabit(new HabitEntity(
                "h1", "Walk", "", "check", "blue", "daily", "boolean",
                1, 1700000000000L, 1700000000000L, false, null, false));

        final String[] capturedName = new String[1];
        final String[] capturedJson = new String[1];
        final boolean[] successCalled = new boolean[1];

        handler.setBackupFileLauncher(new HabitChannelHandler.BackupFileLauncher() {
            @Override
            public void exportBackupToFile(
                    @NonNull String jsonContent,
                    @NonNull String suggestedFileName,
                    @NonNull MethodChannel.Result result) {
                capturedJson[0] = jsonContent;
                capturedName[0] = suggestedFileName;
                result.success(java.util.Collections.singletonMap("cancelled", false));
            }

            @Override
            public void importBackupFromFile(@NonNull MethodChannel.Result result) {}
        });

        handler.onMethodCall(new MethodCall("exportBackupToFile", null), new MethodChannel.Result() {
            @Override public void success(@Nullable Object result) { successCalled[0] = true; }
            @Override public void error(@NonNull String code, @Nullable String msg, @Nullable Object details) {}
            @Override public void notImplemented() {}
        });

        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();

        assertTrue(successCalled[0]);
        assertNotNull(capturedName[0]);
        assertTrue(capturedName[0].matches("habit-tracker-backup-\\d{4}-\\d{2}-\\d{2}\\.json"));
        assertTrue(capturedJson[0].contains("\"Walk\""));
    }

    @Test
    public void importBackupJsonSyncEmitsTableChangeEventsAndRestoresData() {
        List<String> emittedTables = new ArrayList<>();
        handler.onListen(null, new EventChannel.EventSink() {
            @Override
            @SuppressWarnings("unchecked")
            public void success(Object event) {
                if (event instanceof Map) {
                    emittedTables.add((String) ((Map<String, Object>) event).get("table"));
                }
            }
            @Override public void error(String code, String msg, Object details) {}
            @Override public void endOfStream() {}
        });

        habitRepository.createHabit(new HabitEntity(
                "h1", "Journal", "", "edit", "indigo", "daily", "boolean",
                1, 1700000000000L, 1700000000000L, false, null, false));
        habitRepository.saveHabitLog(new HabitLogEntity(
                "l1", "h1", 1700000000000L, "completed", 1, false));
        String json = new BackupManager().exportJson(habitRepository, settingsRepository);

        habitRepository.deleteHabit("h1");
        emittedTables.clear();

        BackupManager.ImportResult res = handler.importBackupJsonSync(json);
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();

        assertEquals(1, res.habitsImported);
        assertEquals(1, res.logsImported);
        assertTrue(emittedTables.contains("habits"));
        assertTrue(emittedTables.contains("logs"));
        assertTrue(emittedTables.contains("settings"));
    }

    @Test
    public void createsAndReadsScheduleThroughBridge() {
        long today = java.time.LocalDate.now().toEpochDay();
        Map<String, Object> schedule = new HashMap<>();
        schedule.put("scheduleType", "selected_weekdays");
        schedule.put("targetCount", 1);
        schedule.put("intervalDays", 1);
        schedule.put("weekdaysMask", 31);
        schedule.put("effectiveFromEpochDay", today);
        Map<String, Object> habit = new HashMap<>();
        habit.put("id", "schedule-bridge");
        habit.put("title", "Bridge schedule");
        habit.put("createdAtMillis", System.currentTimeMillis());
        habit.put("updatedAtMillis", System.currentTimeMillis());
        habit.put("schedule", schedule);
        Map<String, Object> args = new HashMap<>();
        args.put("habit", habit);
        final Object[] createResult = new Object[1];
        handler.onMethodCall(new MethodCall("createHabit", args), channelResult(createResult));
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
        assertEquals(null, createResult[0]);

        Map<String, Object> query = new HashMap<>();
        query.put("habitId", "schedule-bridge");
        query.put("dateMillis", System.currentTimeMillis());
        final Object[] scheduleResult = new Object[1];
        handler.onMethodCall(new MethodCall("getHabitSchedule", query), channelResult(scheduleResult));
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
        assertNotNull(scheduleResult[0]);
        assertEquals("selected_weekdays", ((Map<?, ?>) scheduleResult[0]).get("scheduleType"));
    }

    @Test
    public void scheduleEffectiveDateKeepsEarlierVersionAndStartsNewVersionOnSelectedDate() {
        long today = java.time.LocalDate.now().toEpochDay();
        HabitEntity habit = new HabitEntity(
                "schedule-history", "Schedule history", "", "check", "blue", "daily", "boolean",
                1, System.currentTimeMillis(), System.currentTimeMillis(), false, null, false);
        habitRepository.createHabit(habit);
        habitRepository.saveSchedule(new com.habittracker.app.data.db.HabitScheduleEntity(
                "schedule-history-old", habit.id, "daily", 1, 1, 0, today - 10, null));

        Map<String, Object> changedSchedule = new HashMap<>();
        changedSchedule.put("id", "schedule-history-new");
        changedSchedule.put("habitId", habit.id);
        changedSchedule.put("scheduleType", "every_n_days");
        changedSchedule.put("targetCount", 1);
        changedSchedule.put("intervalDays", 3);
        changedSchedule.put("weekdaysMask", 0);
        changedSchedule.put("effectiveFromEpochDay", today - 3);
        Map<String, Object> args = new HashMap<>();
        args.put("schedule", changedSchedule);
        final Object[] result = new Object[1];
        handler.onMethodCall(new MethodCall("saveHabitSchedule", args), channelResult(result));
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();

        assertNotNull(result[0]);
        assertEquals("daily", habitRepository.getScheduleForDate(habit.id, today - 4).scheduleType);
        assertEquals("every_n_days", habitRepository.getScheduleForDate(habit.id, today - 3).scheduleType);
    }

    @Test
    public void historicalProgressRejectsDateOutsideActiveScheduleWithoutMutation() {
        java.time.LocalDate yesterday = java.time.LocalDate.now().minusDays(1);
        HabitEntity habit = new HabitEntity(
                "schedule-validation", "Schedule validation", "", "check", "blue", "daily", "boolean",
                1, System.currentTimeMillis(), System.currentTimeMillis(), false, null, false);
        habitRepository.createHabit(habit);
        int allowedMask = 1 << (yesterday.getDayOfWeek().getValue() - 1);
        habitRepository.saveSchedule(new com.habittracker.app.data.db.HabitScheduleEntity(
                "schedule-validation-row", habit.id, "selected_weekdays", 1, 1,
                allowedMask, yesterday.minusDays(7).toEpochDay(), null));
        java.time.LocalDate unscheduled = yesterday.minusDays(1);
        while ((allowedMask & (1 << (unscheduled.getDayOfWeek().getValue() - 1))) != 0) {
            unscheduled = unscheduled.minusDays(1);
        }

        Map<String, Object> args = new HashMap<>();
        args.put("habitId", habit.id);
        args.put("targetDateMillis", unscheduled.atTime(12, 0)
                .atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli());
        args.put("currentValue", 1);
        args.put("status", "completed");
        final Object[] errorCode = new Object[1];
        handler.onMethodCall(new MethodCall("updateProgressForDate", args), new MethodChannel.Result() {
            @Override public void success(@Nullable Object value) { errorCode[0] = "SUCCESS"; }
            @Override public void error(@NonNull String code, @Nullable String message,
                                        @Nullable Object details) { errorCode[0] = code; }
            @Override public void notImplemented() { errorCode[0] = "NOT_IMPLEMENTED"; }
        });
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();

        assertEquals("INVALID_ARGUMENT", errorCode[0]);
        assertEquals(null, habitRepository.getLogForHabitAndDate(habit.id, unscheduled.toEpochDay()));
    }

    @Test
    public void pastDateProgressBridgeUsesEpochDayAndDoesNotCreateCompletionTimestamp() {
        habitRepository.createHabit(new HabitEntity(
                "past-bridge", "Past", "", "check", "blue", "daily", "boolean",
                1, System.currentTimeMillis(), System.currentTimeMillis(), false, null, false));
        java.time.LocalDate yesterday = java.time.LocalDate.now().minusDays(1);
        long millis = yesterday.atStartOfDay(java.time.ZoneId.systemDefault())
                .toInstant().toEpochMilli();
        Map<String, Object> args = new HashMap<>();
        args.put("habitId", "past-bridge");
        args.put("targetDateMillis", millis);
        args.put("status", "completed");
        args.put("currentValue", 1);
        final Object[] result = new Object[1];
        handler.onMethodCall(new MethodCall("updateProgressForDate", args), channelResult(result));
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();

        HabitLogEntity log = habitRepository.getLogForHabitAndDate(
                "past-bridge", yesterday.toEpochDay());
        assertNotNull(log);
        assertEquals(yesterday.toEpochDay(), log.targetEpochDay);
        assertEquals(null, log.completedAtMillis);
        assertNotNull(result[0]);
    }

    @Test
    public void editingExistingPastLogClearsCompletionTimestampAndPreservesLogId() {
        HabitEntity habit = new HabitEntity(
                "past-edit-existing", "Past edit", "", "check", "blue", "daily", "boolean",
                1, System.currentTimeMillis(), System.currentTimeMillis(), false, null, false);
        habitRepository.createHabit(habit);
        java.time.LocalDate yesterday = java.time.LocalDate.now().minusDays(1);
        long dateMillis = yesterday.atStartOfDay(java.time.ZoneId.systemDefault())
                .toInstant().toEpochMilli();
        String stableId = "historic-log-id";
        db.habitLogDao().upsertLog(new HabitLogEntity(stableId, habit.id, dateMillis,
                "completed", 1, false, yesterday.toEpochDay(), 123456L));

        Map<String, Object> args = new HashMap<>();
        args.put("habitId", habit.id);
        args.put("targetDateMillis", dateMillis);
        args.put("currentValue", 0);
        args.put("status", "failed");
        final Object[] result = new Object[1];
        handler.onMethodCall(new MethodCall("updateProgressForDate", args), channelResult(result));
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();

        HabitLogEntity saved = habitRepository.getLogForHabitAndDate(habit.id, yesterday.toEpochDay());
        assertEquals(stableId, saved.id);
        assertEquals(null, saved.completedAtMillis);
    }

    private MethodChannel.Result channelResult(final Object[] capture) {
        return new MethodChannel.Result() {
            @Override public void success(@Nullable Object value) { capture[0] = value; }
            @Override public void error(@NonNull String code, @Nullable String message,
                                        @Nullable Object details) { capture[0] = code; }
            @Override public void notImplemented() { capture[0] = "NOT_IMPLEMENTED"; }
        };
    }
}
