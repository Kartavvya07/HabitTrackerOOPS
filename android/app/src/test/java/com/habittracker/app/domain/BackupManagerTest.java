package com.habittracker.app.domain;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.content.Context;

import androidx.room.Room;
import androidx.test.core.app.ApplicationProvider;

import com.habittracker.app.data.db.AppDatabase;
import com.habittracker.app.data.db.HabitEntity;
import com.habittracker.app.data.db.HabitLogEntity;
import com.habittracker.app.data.db.HabitRepository;
import com.habittracker.app.data.db.SettingsRepository;

import org.json.JSONObject;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class BackupManagerTest {

    private AppDatabase sourceDb;
    private HabitRepository sourceRepo;
    private SettingsRepository sourceSettings;

    private AppDatabase targetDb;
    private HabitRepository targetRepo;
    private SettingsRepository targetSettings;

    private BackupManager backupManager;

    @Before
    public void setUp() {
        Context context = ApplicationProvider.getApplicationContext();
        sourceDb = Room.inMemoryDatabaseBuilder(context, AppDatabase.class)
                .allowMainThreadQueries()
                .build();
        sourceRepo = new HabitRepository(sourceDb);
        sourceSettings = new SettingsRepository(context);

        targetDb = Room.inMemoryDatabaseBuilder(context, AppDatabase.class)
                .allowMainThreadQueries()
                .build();
        targetRepo = new HabitRepository(targetDb);
        targetSettings = new SettingsRepository(context);

        backupManager = new BackupManager();
    }

    @After
    public void tearDown() {
        sourceDb.close();
        targetDb.close();
    }

    @Test
    public void roundTripExportAndIdempotentImport() throws Exception {
        sourceRepo.createHabit(new HabitEntity(
                "h1", "Read", "20 pages", "book", "blue", "daily", "numeric",
                20, 1700000000000L, 1700000000000L, false, "21:00", true));
        sourceRepo.saveHabitLog(new HabitLogEntity(
                "l1", "h1", 1700000000000L, "completed", 20, false));
        sourceSettings.setVacationModeEnabled(true);

        String json = backupManager.exportJson(sourceRepo, sourceSettings);
        JSONObject parsed = new JSONObject(json);
        assertEquals(BackupManager.CURRENT_VERSION, parsed.getInt("version"));

        // Reset vacation mode before import into target
        targetSettings.setVacationModeEnabled(false);

        BackupManager.ImportResult first =
                backupManager.importJson(targetRepo, targetSettings, json);
        assertEquals(1, first.habitsImported);
        assertEquals(1, first.logsImported);
        assertTrue(targetSettings.isVacationModeEnabled());
        assertEquals(1, targetRepo.getAllHabits().size());
        assertEquals(1, targetRepo.getAllLogs().size());

        // Re-importing same JSON is idempotent (no duplicates)
        BackupManager.ImportResult second =
                backupManager.importJson(targetRepo, targetSettings, json);
        assertEquals(1, second.habitsImported);
        assertEquals(1, second.logsImported);
        assertEquals(1, targetRepo.getAllHabits().size());
        assertEquals(1, targetRepo.getAllLogs().size());
    }

    @Test(expected = IllegalArgumentException.class)
    public void rejectsMalformedJson() {
        backupManager.importJson(targetRepo, targetSettings, "{not valid json");
    }

    @Test(expected = IllegalArgumentException.class)
    public void rejectsUnsupportedVersion() {
        String bad = "{\"version\":99,\"habits\":[],\"habitLogs\":[]}";
        backupManager.importJson(targetRepo, targetSettings, bad);
    }

    @Test(expected = IllegalArgumentException.class)
    public void rejectsLogReferencingUnknownHabit() {
        String bad = "{\"version\":1,\"habits\":[],\"habitLogs\":["
                + "{\"id\":\"l1\",\"habitId\":\"missing\",\"targetDateMillis\":1000,\"status\":\"completed\"}"
                + "]}";
        backupManager.importJson(targetRepo, targetSettings, bad);
    }

    @Test
    public void exportWipeDbAndImportPreservesAllFieldsNonDestructively() {
        sourceRepo.createHabit(new HabitEntity(
                "h1", "Meditate", "10 min", "spa", "purple", "daily", "timer",
                600, 1700000000000L, 1700000500000L, false, "07:30", true));
        sourceRepo.createHabit(new HabitEntity(
                "h2", "Old Habit", "", "check", "red", "weekly", "boolean",
                1, 1690000000000L, 1695000000000L, true, null, false));
        sourceRepo.saveHabitLog(new HabitLogEntity(
                "l1", "h1", 1700000000000L, "completed", 600, false));
        sourceRepo.saveHabitLog(new HabitLogEntity(
                "l2", "h2", 1695000000000L, "skipped", 0, true));

        String json = backupManager.exportJson(sourceRepo, sourceSettings);

        // Wipe source DB completely and add a pre-existing habit that must NOT be wiped on import
        sourceRepo.deleteHabit("h1");
        sourceRepo.deleteHabit("h2");
        assertEquals(0, sourceRepo.getAllHabits().size());
        sourceRepo.createHabit(new HabitEntity(
                "h_existing", "Existing", "", "check", "green", "daily", "boolean",
                1, 1710000000000L, 1710000000000L, false, null, false));

        BackupManager.ImportResult res = backupManager.importJson(sourceRepo, sourceSettings, json);
        assertEquals(2, res.habitsImported);
        assertEquals(2, res.logsImported);
        assertEquals(3, sourceRepo.getAllHabits().size());
        assertEquals(2, sourceRepo.getAllLogs().size());

        HabitEntity restored = sourceRepo.getHabit("h1");
        assertEquals("Meditate", restored.title);
        assertEquals("timer", restored.habitType);
        assertEquals(600, restored.targetCount);
        assertEquals("07:30", restored.reminderTime);
        assertTrue(restored.isReminderEnabled);
        assertTrue(sourceRepo.getHabit("h2").isArchived);
        assertTrue(sourceRepo.getHabitLog("l2").isFrozen);
    }
}
