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
}
