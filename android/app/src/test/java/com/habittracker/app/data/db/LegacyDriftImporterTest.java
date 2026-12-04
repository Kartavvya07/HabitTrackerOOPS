package com.habittracker.app.data.db;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.content.SharedPreferences;
import android.database.sqlite.SQLiteDatabase;

import androidx.room.Room;
import androidx.test.core.app.ApplicationProvider;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.io.File;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class LegacyDriftImporterTest {

    private Context context;
    private AppDatabase roomDb;
    private SettingsRepository settingsRepository;
    private LegacyDriftImporter importer;

    @Before
    public void setUp() {
        context = ApplicationProvider.getApplicationContext();
        roomDb = Room.inMemoryDatabaseBuilder(context, AppDatabase.class)
                .allowMainThreadQueries()
                .build();
        settingsRepository = new SettingsRepository(context);
        importer = new LegacyDriftImporter(context, roomDb, settingsRepository);
    }

    @After
    public void tearDown() {
        roomDb.close();
    }

    private File createLegacyDriftDb(long createdAtSec, long targetDateSec) {
        File flutterDir = context.getDir("flutter", Context.MODE_PRIVATE);
        File dbFile = new File(flutterDir, "habit_tracker.sqlite");
        if (dbFile.exists()) {
            //noinspection ResultOfMethodCallIgnored
            dbFile.delete();
        }

        SQLiteDatabase legacyDb = SQLiteDatabase.openOrCreateDatabase(dbFile, null);
        legacyDb.execSQL("PRAGMA user_version = 3;");
        legacyDb.execSQL("PRAGMA foreign_keys = ON;");
        legacyDb.execSQL(
                "CREATE TABLE \"habits\" ("
                        + "\"id\" TEXT NOT NULL, "
                        + "\"title\" TEXT NOT NULL, "
                        + "\"description\" TEXT NOT NULL DEFAULT '', "
                        + "\"icon\" TEXT NOT NULL DEFAULT 'check', "
                        + "\"color\" TEXT NOT NULL, "
                        + "\"frequency\" TEXT NOT NULL, "
                        + "\"habit_type\" TEXT NOT NULL, "
                        + "\"target_count\" INTEGER NOT NULL DEFAULT 1, "
                        + "\"created_at\" INTEGER NOT NULL, "
                        + "\"updated_at\" INTEGER NOT NULL, "
                        + "\"is_archived\" INTEGER NOT NULL DEFAULT 0 CHECK (\"is_archived\" IN (0, 1)), "
                        + "\"reminder_time\" TEXT NULL, "
                        + "\"is_reminder_enabled\" INTEGER NOT NULL DEFAULT 0 CHECK (\"is_reminder_enabled\" IN (0, 1)), "
                        + "PRIMARY KEY(\"id\")"
                        + ");"
        );
        legacyDb.execSQL(
                "CREATE TABLE \"habit_logs\" ("
                        + "\"id\" TEXT NOT NULL, "
                        + "\"habit_id\" TEXT NOT NULL REFERENCES \"habits\"(\"id\") ON DELETE CASCADE, "
                        + "\"target_date\" INTEGER NOT NULL, "
                        + "\"status\" TEXT NOT NULL, "
                        + "\"current_value\" INTEGER NOT NULL DEFAULT 0, "
                        + "\"is_frozen\" INTEGER NOT NULL DEFAULT 0 CHECK (\"is_frozen\" IN (0, 1)), "
                        + "PRIMARY KEY(\"id\")"
                        + ");"
        );
        legacyDb.execSQL(
                "CREATE INDEX \"idx_habit_logs_habit_target_date\" ON \"habit_logs\" (\"habit_id\", \"target_date\");"
        );

        legacyDb.execSQL(
                "INSERT INTO habits (id, title, description, icon, color, frequency, habit_type, target_count, created_at, updated_at, is_archived, reminder_time, is_reminder_enabled) "
                        + "VALUES ('h1', 'Morning Run', '5km', 'run', 'green', 'daily', 'boolean', 1, ?, ?, 0, '07:00', 1)",
                new Object[]{createdAtSec, createdAtSec + 60}
        );
        legacyDb.execSQL(
                "INSERT INTO habits (id, title, description, icon, color, frequency, habit_type, target_count, created_at, updated_at, is_archived, reminder_time, is_reminder_enabled) "
                        + "VALUES ('h2', 'Drink Water', '', 'water', 'blue', 'daily', 'numeric', 8, ?, ?, 1, NULL, 0)",
                new Object[]{createdAtSec + 10, createdAtSec + 10}
        );
        legacyDb.execSQL(
                "INSERT INTO habit_logs (id, habit_id, target_date, status, current_value, is_frozen) "
                        + "VALUES ('l1', 'h1', ?, 'completed', 1, 0)",
                new Object[]{targetDateSec}
        );
        legacyDb.execSQL(
                "INSERT INTO habit_logs (id, habit_id, target_date, status, current_value, is_frozen) "
                        + "VALUES ('l2', 'h2', ?, 'inProgress', 5, 1)",
                new Object[]{targetDateSec}
        );
        legacyDb.close();
        return dbFile;
    }

    @Test
    public void importsDriftSecondsAsRoomMillisAndIsIdempotent() {
        long createdSec = 1710000000L; // 2024-03-09 in seconds
        long targetSec = 1710028800L;
        createLegacyDriftDb(createdSec, targetSec);

        SharedPreferences legacyPrefs = context.getSharedPreferences(
                "FlutterSharedPreferences", Context.MODE_PRIVATE);
        legacyPrefs.edit().putBoolean("vacation_mode_enabled", true).commit();

        boolean firstRun = importer.importIfNeeded();
        assertTrue(firstRun);
        assertTrue(settingsRepository.isLegacyImportDone());
        assertTrue(settingsRepository.isVacationModeEnabled());

        List<HabitEntity> habits = roomDb.habitDao().getAllHabits();
        assertEquals(2, habits.size());
        HabitEntity importedHabit = roomDb.habitDao().getHabitById("h1");
        assertNotNull(importedHabit);
        assertEquals("Morning Run", importedHabit.title);
        assertEquals(createdSec * 1000L, importedHabit.createdAtMillis);
        assertEquals((createdSec + 60) * 1000L, importedHabit.updatedAtMillis);
        assertEquals("07:00", importedHabit.reminderTime);
        assertTrue(importedHabit.isReminderEnabled);
        assertFalse(importedHabit.isArchived);

        HabitEntity archivedHabit = roomDb.habitDao().getHabitById("h2");
        assertNotNull(archivedHabit);
        assertTrue(archivedHabit.isArchived);
        assertEquals(8, archivedHabit.targetCount);

        List<HabitLogEntity> logs = roomDb.habitLogDao().getLogsForHabit("h1");
        assertEquals(1, logs.size());
        assertEquals(targetSec * 1000L, logs.get(0).targetDateMillis);
        assertEquals("completed", logs.get(0).status);

        List<HabitLogEntity> h2Logs = roomDb.habitLogDao().getLogsForHabit("h2");
        assertEquals(1, h2Logs.size());
        assertEquals(5, h2Logs.get(0).currentValue);
        assertTrue(h2Logs.get(0).isFrozen);

        // Mutate Room after import and verify second run does not overwrite or duplicate
        importedHabit.title = "Updated Title";
        roomDb.habitDao().updateHabit(importedHabit);

        boolean secondRun = importer.importIfNeeded();
        assertFalse(secondRun);
        HabitEntity afterSecond = roomDb.habitDao().getHabitById("h1");
        assertNotNull(afterSecond);
        assertEquals("Updated Title", afterSecond.title);
        assertEquals(2, roomDb.habitDao().getAllHabits().size());
    }

    @Test
    public void readsDataStorePreferencesPbBoolean() throws Exception {
        File dsDir = new File(context.getFilesDir(), "datastore");
        //noinspection ResultOfMethodCallIgnored
        dsDir.mkdirs();
        File pbFile = new File(dsDir, "FlutterSharedPreferences.preferences_pb");

        // Encode realistic Preferences with multiple entries:
        // 1) key: "update_channel", value: Value { string (field 5): "stable" }
        // 2) key: "last_check_ts", value: Value { integer (field 4): 42 }
        // 3) key: "vacation_mode_enabled", value: Value { boolean (field 1): true }
        byte[] k1 = "update_channel".getBytes(StandardCharsets.UTF_8);
        byte[] v1 = "stable".getBytes(StandardCharsets.UTF_8);
        byte[] k2 = "last_check_ts".getBytes(StandardCharsets.UTF_8);
        byte[] k3 = "vacation_mode_enabled".getBytes(StandardCharsets.UTF_8);

        try (FileOutputStream fos = new FileOutputStream(pbFile)) {
            // Entry 1: string value (field 5 -> tag 0x2A)
            int e1Len = 2 + k1.length + 2 + 2 + v1.length;
            fos.write(0x0A); fos.write(e1Len);
            fos.write(0x0A); fos.write(k1.length); fos.write(k1);
            fos.write(0x12); fos.write(2 + v1.length);
            fos.write(0x2A); fos.write(v1.length); fos.write(v1);

            // Entry 2: integer value (field 4 -> tag 0x20, varint 42)
            int e2Len = 2 + k2.length + 4;
            fos.write(0x0A); fos.write(e2Len);
            fos.write(0x0A); fos.write(k2.length); fos.write(k2);
            fos.write(0x12); fos.write(0x02);
            fos.write(0x20); fos.write(42);

            // Entry 3: boolean value (field 1 -> tag 0x08, varint 1)
            int e3Len = 2 + k3.length + 4;
            fos.write(0x0A); fos.write(e3Len);
            fos.write(0x0A); fos.write(k3.length); fos.write(k3);
            fos.write(0x12); fos.write(0x02);
            fos.write(0x08); fos.write(0x01);
        }

        Boolean parsed = LegacyDriftImporter.readBooleanFromPreferencesPb(pbFile, "vacation_mode_enabled");
        assertNotNull(parsed);
        assertTrue(parsed);
    }

    @Test
    public void noLegacyDbMarksImportDoneWithoutError() {
        boolean result = importer.importIfNeeded();
        assertFalse(result);
        assertTrue(settingsRepository.isLegacyImportDone());
        assertFalse(settingsRepository.isVacationModeEnabled());
        assertTrue(roomDb.habitDao().getAllHabits().isEmpty());
    }

    @Test
    public void failedImportLeavesRoomEmptyDoesNotSetFlagAndRetriesCleanly() {
        File flutterDir = context.getDir("flutter", Context.MODE_PRIVATE);
        File dbFile = new File(flutterDir, "habit_tracker.sqlite");
        if (dbFile.exists()) {
            //noinspection ResultOfMethodCallIgnored
            dbFile.delete();
        }

        // Create a DB with valid habits table + 1 row, but broken habit_logs (missing target_date)
        SQLiteDatabase brokenDb = SQLiteDatabase.openOrCreateDatabase(dbFile, null);
        brokenDb.execSQL(
                "CREATE TABLE habits (id TEXT PRIMARY KEY, title TEXT NOT NULL, description TEXT NOT NULL DEFAULT '', "
                        + "icon TEXT NOT NULL DEFAULT 'check', color TEXT NOT NULL, frequency TEXT NOT NULL, "
                        + "habit_type TEXT NOT NULL, target_count INTEGER NOT NULL DEFAULT 1, "
                        + "created_at INTEGER NOT NULL, updated_at INTEGER NOT NULL, is_archived INTEGER NOT NULL DEFAULT 0);"
        );
        brokenDb.execSQL(
                "INSERT INTO habits VALUES ('h1', 'Run', '', 'check', 'blue', 'daily', 'boolean', 1, 1710000000, 1710000000, 0);"
        );
        brokenDb.execSQL("CREATE TABLE habit_logs (id TEXT PRIMARY KEY, habit_id TEXT NOT NULL);");
        brokenDb.close();

        long originalLength = dbFile.length();
        boolean threw = false;
        try {
            importer.importIfNeeded();
        } catch (RuntimeException expected) {
            threw = true;
        }

        assertTrue(threw);
        assertFalse(settingsRepository.isLegacyImportDone());
        assertTrue(roomDb.habitDao().getAllHabits().isEmpty());
        assertTrue(roomDb.habitLogDao().getAllLogs().isEmpty());
        assertTrue(dbFile.exists());
        assertEquals(originalLength, dbFile.length());

        // Replace with a valid DB and verify retry succeeds
        createLegacyDriftDb(1710000000L, 1710028800L);
        boolean retried = importer.importIfNeeded();
        assertTrue(retried);
        assertTrue(settingsRepository.isLegacyImportDone());
        assertEquals(2, roomDb.habitDao().getAllHabits().size());
        assertEquals(2, roomDb.habitLogDao().getAllLogs().size());
    }
}
