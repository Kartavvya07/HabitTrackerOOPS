package com.habittracker.app.data.db;

import android.content.Context;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * One-time, idempotent importer that migrates existing Drift SQLite data
 * (habit_tracker.sqlite) and SharedPreferencesAsync vacation mode into Room.
 *
 * <p>Drift stores DateTime columns as integer seconds since Unix epoch by default
 * (storeDateTimeAsText is not enabled in AppDatabase). This importer converts
 * those timestamps to milliseconds (* 1000L) for Room.</p>
 */
public class LegacyDriftImporter {

    private static final String LEGACY_DB_NAME = "habit_tracker.sqlite";
    private static final String LEGACY_PREFS_NAME = "FlutterSharedPreferences";
    private static final String KEY_VACATION_MODE = "vacation_mode_enabled";
    private static final String KEY_FLUTTER_VACATION_MODE = "flutter.vacation_mode_enabled";

    private final Context context;
    private final AppDatabase roomDb;
    private final SettingsRepository settingsRepository;

    public LegacyDriftImporter(
            @NonNull Context context,
            @NonNull AppDatabase roomDb,
            @NonNull SettingsRepository settingsRepository) {
        this.context = context.getApplicationContext();
        this.roomDb = roomDb;
        this.settingsRepository = settingsRepository;
    }

    /**
     * Runs the import if it has not already completed.
     *
     * @return true if legacy data was imported on this call, false if skipped or none found.
     */
    public boolean importIfNeeded() {
        if (settingsRepository.isLegacyImportDone()) {
            return false;
        }

        boolean importedAnything = false;

        File legacyDbFile = locateLegacyDatabase();
        if (legacyDbFile != null && legacyDbFile.exists() && legacyDbFile.length() > 0) {
            importDatabase(legacyDbFile);
            importedAnything = true;
        }

        Boolean legacyVacation = readLegacyVacationMode();
        if (legacyVacation != null) {
            settingsRepository.setVacationModeEnabled(legacyVacation);
            importedAnything = true;
        }

        settingsRepository.setLegacyImportDone(true);
        return importedAnything;
    }

    @Nullable
    File locateLegacyDatabase() {
        // path_provider's getApplicationDocumentsDirectory() on Android maps to
        // context.getDir("flutter", Context.MODE_PRIVATE) -> app_flutter/
        File flutterDir = context.getDir("flutter", Context.MODE_PRIVATE);
        File inFlutterDir = new File(flutterDir, LEGACY_DB_NAME);
        if (inFlutterDir.exists()) {
            return inFlutterDir;
        }

        File inFilesDir = new File(context.getFilesDir(), LEGACY_DB_NAME);
        if (inFilesDir.exists()) {
            return inFilesDir;
        }

        return null;
    }

    private void importDatabase(@NonNull File dbFile) {
        SQLiteDatabase legacyDb = SQLiteDatabase.openDatabase(
                dbFile.getAbsolutePath(),
                null,
                SQLiteDatabase.OPEN_READONLY
        );
        try {
            List<HabitEntity> habits = readHabits(legacyDb);
            List<HabitLogEntity> logs = readHabitLogs(legacyDb);

            roomDb.runInTransaction(() -> {
                if (!habits.isEmpty()) {
                    roomDb.habitDao().insertHabits(habits);
                }
                if (!logs.isEmpty()) {
                    roomDb.habitLogDao().upsertLogs(logs);
                }
            });
        } finally {
            legacyDb.close();
        }
    }

    private boolean tableExists(@NonNull SQLiteDatabase db, @NonNull String tableName) {
        try (Cursor c = db.rawQuery(
                "SELECT name FROM sqlite_master WHERE type='table' AND name=?",
                new String[]{tableName})) {
            return c.moveToFirst();
        }
    }

    @NonNull
    private List<HabitEntity> readHabits(@NonNull SQLiteDatabase db) {
        List<HabitEntity> result = new ArrayList<>();
        if (!tableExists(db, "habits")) {
            return result;
        }

        try (Cursor c = db.rawQuery("SELECT * FROM habits", null)) {
            int idxId = c.getColumnIndexOrThrow("id");
            int idxTitle = c.getColumnIndexOrThrow("title");
            int idxDescription = c.getColumnIndexOrThrow("description");
            int idxIcon = c.getColumnIndexOrThrow("icon");
            int idxColor = c.getColumnIndexOrThrow("color");
            int idxFrequency = c.getColumnIndexOrThrow("frequency");
            int idxHabitType = c.getColumnIndexOrThrow("habit_type");
            int idxTargetCount = c.getColumnIndexOrThrow("target_count");
            int idxCreatedAt = c.getColumnIndexOrThrow("created_at");
            int idxUpdatedAt = c.getColumnIndexOrThrow("updated_at");
            int idxIsArchived = c.getColumnIndexOrThrow("is_archived");
            int idxReminderTime = c.getColumnIndex("reminder_time");
            int idxIsReminderEnabled = c.getColumnIndex("is_reminder_enabled");

            while (c.moveToNext()) {
                String id = c.getString(idxId);
                String title = c.getString(idxTitle);
                String description = c.isNull(idxDescription) ? "" : c.getString(idxDescription);
                String icon = c.isNull(idxIcon) ? "check" : c.getString(idxIcon);
                String color = c.getString(idxColor);
                String frequency = c.getString(idxFrequency);
                String habitType = c.getString(idxHabitType);
                int targetCount = c.getInt(idxTargetCount);
                long createdAtMillis = driftTimestampToMillis(c.getLong(idxCreatedAt));
                long updatedAtMillis = driftTimestampToMillis(c.getLong(idxUpdatedAt));
                boolean isArchived = c.getInt(idxIsArchived) != 0;
                String reminderTime = (idxReminderTime >= 0 && !c.isNull(idxReminderTime))
                        ? c.getString(idxReminderTime)
                        : null;
                boolean isReminderEnabled = idxIsReminderEnabled >= 0
                        && !c.isNull(idxIsReminderEnabled)
                        && c.getInt(idxIsReminderEnabled) != 0;

                result.add(new HabitEntity(
                        id,
                        title,
                        description,
                        icon,
                        color,
                        frequency,
                        habitType,
                        targetCount,
                        createdAtMillis,
                        updatedAtMillis,
                        isArchived,
                        reminderTime,
                        isReminderEnabled
                ));
            }
        }
        return result;
    }

    @NonNull
    private List<HabitLogEntity> readHabitLogs(@NonNull SQLiteDatabase db) {
        List<HabitLogEntity> result = new ArrayList<>();
        if (!tableExists(db, "habit_logs")) {
            return result;
        }

        try (Cursor c = db.rawQuery("SELECT * FROM habit_logs", null)) {
            int idxId = c.getColumnIndexOrThrow("id");
            int idxHabitId = c.getColumnIndexOrThrow("habit_id");
            int idxTargetDate = c.getColumnIndexOrThrow("target_date");
            int idxStatus = c.getColumnIndexOrThrow("status");
            int idxCurrentValue = c.getColumnIndexOrThrow("current_value");
            int idxIsFrozen = c.getColumnIndexOrThrow("is_frozen");

            while (c.moveToNext()) {
                String id = c.getString(idxId);
                String habitId = c.getString(idxHabitId);
                long targetDateMillis = driftTimestampToMillis(c.getLong(idxTargetDate));
                String status = c.getString(idxStatus);
                int currentValue = c.getInt(idxCurrentValue);
                boolean isFrozen = c.getInt(idxIsFrozen) != 0;

                result.add(new HabitLogEntity(
                        id,
                        habitId,
                        targetDateMillis,
                        status,
                        currentValue,
                        isFrozen
                ));
            }
        }
        return result;
    }

    /**
     * Converts Drift integer seconds to epoch milliseconds.
     * Values already in millisecond magnitude (>= 1e11) are preserved as-is.
     */
    static long driftTimestampToMillis(long rawValue) {
        if (Math.abs(rawValue) >= 100_000_000_000L) {
            return rawValue;
        }
        return rawValue * 1000L;
    }

    @Nullable
    Boolean readLegacyVacationMode() {
        // 1. Check SharedPreferencesAsync DataStore file:
        //    <filesDir>/datastore/FlutterSharedPreferences.preferences_pb
        File dataStoreFile = new File(
                new File(context.getFilesDir(), "datastore"),
                LEGACY_PREFS_NAME + ".preferences_pb"
        );
        if (dataStoreFile.exists() && dataStoreFile.length() > 0) {
            Boolean fromDataStore = readBooleanFromPreferencesPb(dataStoreFile, KEY_VACATION_MODE);
            if (fromDataStore != null) {
                return fromDataStore;
            }
        }

        // 2. Fallback: classic FlutterSharedPreferences XML
        SharedPreferences legacyPrefs = context.getSharedPreferences(
                LEGACY_PREFS_NAME, Context.MODE_PRIVATE);
        if (legacyPrefs.contains(KEY_VACATION_MODE)) {
            return legacyPrefs.getBoolean(KEY_VACATION_MODE, false);
        }
        if (legacyPrefs.contains(KEY_FLUTTER_VACATION_MODE)) {
            return legacyPrefs.getBoolean(KEY_FLUTTER_VACATION_MODE, false);
        }
        return null;
    }

    /**
     * Minimal protobuf wire-format reader for Jetpack DataStore PreferencesProto.Preferences.
     * Preferences has repeated PreferenceMapEntry (field 1, wire type 2).
     * PreferenceMapEntry has key (field 1, string) and value (field 2, Value message).
     * Value has boolean (field 1, varint).
     */
    @Nullable
    static Boolean readBooleanFromPreferencesPb(@NonNull File file, @NonNull String targetKey) {
        try {
            byte[] data = readAllBytes(file);
            int pos = 0;
            while (pos < data.length) {
                long tag = readVarint(data, pos);
                pos = tagPos(data, pos);
                int fieldNumber = (int) (tag >>> 3);
                int wireType = (int) (tag & 0x7);

                if (fieldNumber == 1 && wireType == 2) {
                    int len = (int) readVarint(data, pos);
                    pos = tagPos(data, pos);
                    int end = Math.min(pos + len, data.length);
                    Boolean parsed = parseEntry(data, pos, end, targetKey);
                    if (parsed != null) {
                        return parsed;
                    }
                    pos = end;
                } else {
                    pos = skipField(data, pos, wireType);
                }
            }
        } catch (Exception ignored) {
            return null;
        }
        return null;
    }

    @Nullable
    private static Boolean parseEntry(byte[] data, int start, int end, String targetKey) {
        int pos = start;
        String key = null;
        Boolean boolVal = null;

        while (pos < end) {
            long tag = readVarint(data, pos);
            pos = tagPos(data, pos);
            int fieldNumber = (int) (tag >>> 3);
            int wireType = (int) (tag & 0x7);

            if (fieldNumber == 1 && wireType == 2) {
                int len = (int) readVarint(data, pos);
                pos = tagPos(data, pos);
                key = new String(data, pos, Math.min(len, end - pos), StandardCharsets.UTF_8);
                pos += len;
            } else if (fieldNumber == 2 && wireType == 2) {
                int len = (int) readVarint(data, pos);
                pos = tagPos(data, pos);
                int valEnd = Math.min(pos + len, end);
                boolVal = parseValueBoolean(data, pos, valEnd);
                pos = valEnd;
            } else {
                pos = skipField(data, pos, wireType);
            }
        }
        if (targetKey.equals(key)) {
            return boolVal;
        }
        return null;
    }

    @Nullable
    private static Boolean parseValueBoolean(byte[] data, int start, int end) {
        int pos = start;
        while (pos < end) {
            long tag = readVarint(data, pos);
            pos = tagPos(data, pos);
            int fieldNumber = (int) (tag >>> 3);
            int wireType = (int) (tag & 0x7);

            if (fieldNumber == 1 && wireType == 0) {
                long val = readVarint(data, pos);
                return val != 0;
            }
            pos = skipField(data, pos, wireType);
        }
        return null;
    }

    private static long readVarint(byte[] data, int pos) {
        long result = 0;
        int shift = 0;
        while (pos < data.length) {
            byte b = data[pos++];
            result |= (long) (b & 0x7F) << shift;
            if ((b & 0x80) == 0) break;
            shift += 7;
        }
        return result;
    }

    private static int tagPos(byte[] data, int pos) {
        while (pos < data.length) {
            byte b = data[pos++];
            if ((b & 0x80) == 0) break;
        }
        return pos;
    }

    private static int skipField(byte[] data, int pos, int wireType) {
        switch (wireType) {
            case 0:
                return tagPos(data, pos);
            case 1:
                return pos + 8;
            case 2:
                int len = (int) readVarint(data, pos);
                return tagPos(data, pos) + len;
            case 5:
                return pos + 4;
            default:
                return data.length;
        }
    }

    private static byte[] readAllBytes(@NonNull File file) throws IOException {
        try (FileInputStream fis = new FileInputStream(file);
             ByteArrayOutputStream bos = new ByteArrayOutputStream()) {
            byte[] buf = new byte[4096];
            int read;
            while ((read = fis.read(buf)) != -1) {
                bos.write(buf, 0, read);
            }
            return bos.toByteArray();
        }
    }
}
