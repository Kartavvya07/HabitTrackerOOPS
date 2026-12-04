package com.habittracker.app.data.db;

import androidx.annotation.NonNull;
import androidx.sqlite.db.SupportSQLiteOpenHelper;
import androidx.sqlite.db.SupportSQLiteDatabase;
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory;

import android.content.Context;

import java.io.IOException;

/**
 * Deterministic rows for constructing a version 1 database in Room migration tests.
 * It creates the pre-migration v1 layout and seeds stable habits/logs for upgrade tests.
 */
public final class RoomV1Fixture {

    public static final long CREATED_AT_MILLIS = 1_704_067_200_000L;
    public static final long UPDATED_AT_MILLIS = 1_704_153_600_000L;
    public static final long TARGET_DATE_MILLIS = 1_704_067_200_000L;

    private RoomV1Fixture() {}

    public static void create(@NonNull Context context, @NonNull String databaseName) throws IOException {
        SupportSQLiteOpenHelper.Configuration configuration =
                SupportSQLiteOpenHelper.Configuration.builder(context)
                        .name(databaseName)
                        .callback(new SupportSQLiteOpenHelper.Callback(1) {
                            @Override
                            public void onCreate(@NonNull SupportSQLiteDatabase db) {
                                db.execSQL("CREATE TABLE IF NOT EXISTS habits ("
                                        + "id TEXT NOT NULL, title TEXT NOT NULL, description TEXT NOT NULL, "
                                        + "icon TEXT NOT NULL, color TEXT NOT NULL, frequency TEXT NOT NULL, "
                                        + "habit_type TEXT NOT NULL, target_count INTEGER NOT NULL, "
                                        + "created_at INTEGER NOT NULL, updated_at INTEGER NOT NULL, "
                                        + "is_archived INTEGER NOT NULL, reminder_time TEXT, "
                                        + "is_reminder_enabled INTEGER NOT NULL, PRIMARY KEY(id))");
                                db.execSQL("CREATE TABLE IF NOT EXISTS habit_logs ("
                                        + "id TEXT NOT NULL, habit_id TEXT NOT NULL, target_date INTEGER NOT NULL, "
                                        + "status TEXT NOT NULL, current_value INTEGER NOT NULL, "
                                        + "is_frozen INTEGER NOT NULL, PRIMARY KEY(id), "
                                        + "FOREIGN KEY(habit_id) REFERENCES habits(id) "
                                        + "ON UPDATE NO ACTION ON DELETE CASCADE)");
                                db.execSQL("CREATE INDEX IF NOT EXISTS "
                                        + "idx_habit_logs_habit_target_date "
                                        + "ON habit_logs (habit_id, target_date)");
                            }

                            @Override
                            public void onUpgrade(@NonNull SupportSQLiteDatabase db, int oldVersion,
                                                  int newVersion) {}
                        }).build();
        SupportSQLiteOpenHelper helper = new FrameworkSQLiteOpenHelperFactory().create(configuration);
        SupportSQLiteDatabase database = helper.getWritableDatabase();
        seed(database);
        database.close();
        helper.close();
    }

    public static void seed(@NonNull SupportSQLiteDatabase database) {
        database.execSQL(
                "INSERT INTO habits "
                        + "(id, title, description, icon, color, frequency, habit_type, "
                        + "target_count, created_at, updated_at, is_archived, reminder_time, "
                        + "is_reminder_enabled) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                new Object[]{"v1-daily", "Daily water", "Legacy daily habit", "water", "blue",
                        "daily", "boolean", 1, CREATED_AT_MILLIS, UPDATED_AT_MILLIS,
                        0, null, 0}
        );
        database.execSQL(
                "INSERT INTO habits "
                        + "(id, title, description, icon, color, frequency, habit_type, "
                        + "target_count, created_at, updated_at, is_archived, reminder_time, "
                        + "is_reminder_enabled) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                new Object[]{"v1-weekly", "Weekly reading", "Legacy weekly habit", "book", "green",
                        "weekly", "numeric", 3, CREATED_AT_MILLIS, UPDATED_AT_MILLIS,
                        0, "09:30", 1}
        );
        database.execSQL(
                "INSERT INTO habits "
                        + "(id, title, description, icon, color, frequency, habit_type, "
                        + "target_count, created_at, updated_at, is_archived, reminder_time, "
                        + "is_reminder_enabled) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                new Object[]{"v1-monthly-archived", "Monthly archive", "Archived legacy habit",
                        "check", "purple", "monthly", "timer", 1, CREATED_AT_MILLIS,
                        UPDATED_AT_MILLIS, 1, null, 0}
        );
        database.execSQL(
                "INSERT INTO habit_logs "
                        + "(id, habit_id, target_date, status, current_value, is_frozen) "
                        + "VALUES (?, ?, ?, ?, ?, ?)",
                new Object[]{"v1-log-daily", "v1-daily", TARGET_DATE_MILLIS,
                        "completed", 1, 0}
        );
        database.execSQL(
                "INSERT INTO habit_logs "
                        + "(id, habit_id, target_date, status, current_value, is_frozen) "
                        + "VALUES (?, ?, ?, ?, ?, ?)",
                new Object[]{"v1-log-weekly", "v1-weekly", TARGET_DATE_MILLIS,
                        "completed", 2, 0}
        );
    }
}
