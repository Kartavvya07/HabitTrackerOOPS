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
        legacyDb.execSQL(
                "CREATE TABLE habits ("
                        + "id TEXT NOT NULL PRIMARY KEY, "
                        + "title TEXT NOT NULL, "
                        + "description TEXT NOT NULL DEFAULT '', "
                        + "icon TEXT NOT NULL DEFAULT 'check', "
                        + "color TEXT NOT NULL, "
                        + "frequency TEXT NOT NULL, "
                        + "habit_type TEXT NOT NULL, "
                        + "target_count INTEGER NOT NULL DEFAULT 1, "
                        + "created_at INTEGER NOT NULL, "
                        + "updated_at INTEGER NOT NULL, "
                        + "is_archived INTEGER NOT NULL DEFAULT 0, "
                        + "reminder_time TEXT NULL, "
                        + "is_reminder_enabled INTEGER NOT NULL DEFAULT 0"
                        + ");"
        );
        legacyDb.execSQL(
                "CREATE TABLE habit_logs ("
                        + "id TEXT NOT NULL PRIMARY KEY, "
                        + "habit_id TEXT NOT NULL, "
                        + "target_date INTEGER NOT NULL, "
                        + "status TEXT NOT NULL, "
                        + "current_value INTEGER NOT NULL DEFAULT 0, "
                        + "is_frozen INTEGER NOT NULL DEFAULT 0"
                        + ");"
        );

        legacyDb.execSQL(
                "INSERT INTO habits (id, title, description, icon, color, frequency, habit_type, target_count, created_at, updated_at, is_archived, reminder_time, is_reminder_enabled) "
                        + "VALUES ('h1', 'Morning Run', '5km', 'run', 'green', 'daily', 'boolean', 1, ?, ?, 0, '07:00', 1)",
                new Object[]{createdAtSec, createdAtSec + 60}
        );
        legacyDb.execSQL(
                "INSERT INTO habit_logs (id, habit_id, target_date, status, current_value, is_frozen) "
                        + "VALUES ('l1', 'h1', ?, 'completed', 1, 0)",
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
        assertEquals(1, habits.size());
        HabitEntity importedHabit = habits.get(0);
        assertEquals("h1", importedHabit.id);
        assertEquals("Morning Run", importedHabit.title);
        assertEquals(createdSec * 1000L, importedHabit.createdAtMillis);
        assertEquals((createdSec + 60) * 1000L, importedHabit.updatedAtMillis);
        assertEquals("07:00", importedHabit.reminderTime);
        assertTrue(importedHabit.isReminderEnabled);

        List<HabitLogEntity> logs = roomDb.habitLogDao().getLogsForHabit("h1");
        assertEquals(1, logs.size());
        assertEquals(targetSec * 1000L, logs.get(0).targetDateMillis);
        assertEquals("completed", logs.get(0).status);

        // Mutate Room after import and verify second run does not overwrite or duplicate
        importedHabit.title = "Updated Title";
        roomDb.habitDao().updateHabit(importedHabit);

        boolean secondRun = importer.importIfNeeded();
        assertFalse(secondRun);
        HabitEntity afterSecond = roomDb.habitDao().getHabitById("h1");
        assertNotNull(afterSecond);
        assertEquals("Updated Title", afterSecond.title);
        assertEquals(1, roomDb.habitDao().getAllHabits().size());
    }

    @Test
    public void readsDataStorePreferencesPbBoolean() throws Exception {
        File dsDir = new File(context.getFilesDir(), "datastore");
        //noinspection ResultOfMethodCallIgnored
        dsDir.mkdirs();
        File pbFile = new File(dsDir, "FlutterSharedPreferences.preferences_pb");

        // Encode Preferences { PreferenceMapEntry { key: "vacation_mode_enabled", value: Value { boolean: true } } }
        byte[] keyBytes = "vacation_mode_enabled".getBytes(StandardCharsets.UTF_8);
        // Value: field 1 varint 1 -> [0x08, 0x01]
        // Entry: field 1 len keyBytes, field 2 len [0x08, 0x01]
        byte[] entry = new byte[2 + keyBytes.length + 4];
        int idx = 0;
        entry[idx++] = 0x0A; // field 1, wire type 2
        entry[idx++] = (byte) keyBytes.length;
        System.arraycopy(keyBytes, 0, entry, idx, keyBytes.length);
        idx += keyBytes.length;
        entry[idx++] = 0x12; // field 2, wire type 2
        entry[idx++] = 0x02;
        entry[idx++] = 0x08; // Value field 1, varint
        entry[idx] = 0x01;   // true

        try (FileOutputStream fos = new FileOutputStream(pbFile)) {
            fos.write(0x0A); // Preferences field 1, wire type 2
            fos.write(entry.length);
            fos.write(entry);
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
}
