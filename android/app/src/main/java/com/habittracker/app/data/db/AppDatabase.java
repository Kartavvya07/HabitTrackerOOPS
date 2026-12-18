package com.habittracker.app.data.db;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;
import androidx.room.migration.Migration;
import androidx.sqlite.db.SupportSQLiteDatabase;

import android.database.Cursor;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;

@Database(
        entities = {HabitEntity.class, HabitLogEntity.class, HabitScheduleEntity.class, FocusPreset.class, FocusSession.class},
        version = 5,
        exportSchema = true
)
public abstract class AppDatabase extends RoomDatabase {

    public static final Migration MIGRATION_1_2 = new Migration(1, 2) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase db) {
            db.execSQL("ALTER TABLE habits ADD COLUMN start_date_epoch_day INTEGER NOT NULL DEFAULT 0");
            db.execSQL("ALTER TABLE habit_logs ADD COLUMN target_epoch_day INTEGER NOT NULL DEFAULT 0");
            db.execSQL("ALTER TABLE habit_logs ADD COLUMN completed_at_millis INTEGER");
            db.execSQL("CREATE TABLE IF NOT EXISTS habit_schedules ("
                    + "id TEXT NOT NULL, habit_id TEXT NOT NULL, schedule_type TEXT NOT NULL, "
                    + "target_count INTEGER NOT NULL, interval_days INTEGER NOT NULL, "
                    + "weekdays_mask INTEGER NOT NULL, effective_from_epoch_day INTEGER NOT NULL, "
                    + "effective_to_epoch_day INTEGER, PRIMARY KEY(id), "
                    + "FOREIGN KEY(habit_id) REFERENCES habits(id) ON UPDATE NO ACTION ON DELETE CASCADE)");
            ZoneId zone = ZoneId.systemDefault();
            try (Cursor habits = db.query("SELECT id, created_at, frequency FROM habits")) {
                while (habits.moveToNext()) {
                    String habitId = habits.getString(0);
                    long createdAt = habits.getLong(1);
                    LocalDate startDate = Instant.ofEpochMilli(createdAt).atZone(zone).toLocalDate();
                    long startEpochDay = startDate.toEpochDay();
                    db.execSQL("UPDATE habits SET start_date_epoch_day = ? WHERE id = ?",
                            new Object[]{startEpochDay, habitId});

                    String frequency = habits.getString(2);
                    String scheduleType;
                    int target = 1;
                    if ("weekly".equals(frequency)) {
                        scheduleType = "weekly_target";
                    } else if ("monthly".equals(frequency)) {
                        scheduleType = "monthly_target";
                    } else {
                        scheduleType = "daily";
                    }
                    db.execSQL(
                            "INSERT INTO habit_schedules "
                                    + "(id, habit_id, schedule_type, target_count, interval_days, "
                                    + "weekdays_mask, effective_from_epoch_day, effective_to_epoch_day) "
                                    + "VALUES (?, ?, ?, ?, ?, ?, ?, NULL)",
                            new Object[]{"legacy-" + habitId, habitId, scheduleType, target,
                                    1, 0, startEpochDay});
                }
            }
            try (Cursor logs = db.query("SELECT id, target_date FROM habit_logs")) {
                while (logs.moveToNext()) {
                    String id = logs.getString(0);
                    long targetMillis = logs.getLong(1);
                    long targetEpochDay = Instant.ofEpochMilli(targetMillis)
                            .atZone(zone).toLocalDate().toEpochDay();
                    db.execSQL("UPDATE habit_logs SET target_epoch_day = ? WHERE id = ?",
                            new Object[]{targetEpochDay, id});
                }
            }
            db.execSQL("CREATE INDEX IF NOT EXISTS index_habit_logs_target_epoch_day "
                    + "ON habit_logs (target_epoch_day)");
            db.execSQL("CREATE INDEX IF NOT EXISTS index_habit_schedules_habit_id_effective_from_epoch_day "
                    + "ON habit_schedules (habit_id, effective_from_epoch_day)");
        }
    };

    public static final Migration MIGRATION_2_3 = new Migration(2, 3) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase db) {
            db.execSQL("ALTER TABLE habits ADD COLUMN tracking_mode TEXT NOT NULL DEFAULT 'normal'");
            db.execSQL("ALTER TABLE habits ADD COLUMN custom_unit TEXT NOT NULL DEFAULT ''");
            db.execSQL("ALTER TABLE habits ADD COLUMN amount_per_tap INTEGER NOT NULL DEFAULT 1");
            db.execSQL("ALTER TABLE habits ADD COLUMN has_daily_goal INTEGER NOT NULL DEFAULT 1");
        }
    };

    public static final Migration MIGRATION_3_4 = new Migration(3, 4) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase db) {
            db.execSQL("ALTER TABLE habits ADD COLUMN alarm_enabled INTEGER NOT NULL DEFAULT 0");
            db.execSQL("ALTER TABLE habits ADD COLUMN alarm_sound_uri TEXT");
        }
    };

    private static volatile AppDatabase instance;
    private static final int NUMBER_OF_THREADS = 4;
    public static final ExecutorService databaseWriteExecutor =
            Executors.newFixedThreadPool(NUMBER_OF_THREADS);

    public static final Migration MIGRATION_4_5 = new Migration(4, 5) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase db) {
            db.execSQL("CREATE TABLE focus_presets (id TEXT NOT NULL PRIMARY KEY, "
                    + "mode TEXT NOT NULL, "
                    + "minutes INTEGER NOT NULL, "
                    + "rest INTEGER NOT NULL, "
                    + "longRest INTEGER NOT NULL, "
                    + "autoNext INTEGER NOT NULL, "
                    + "fullOnly INTEGER NOT NULL)");
            db.execSQL("CREATE TABLE focus_sessions (id TEXT NOT NULL PRIMARY KEY, "
                    + "mode TEXT NOT NULL, "
                    + "label TEXT NOT NULL, "
                    + "seconds INTEGER NOT NULL, "
                    + "ended INTEGER NOT NULL)");
        }
    };

    public abstract FocusDao focusDao();
    public abstract HabitDao habitDao();

    public abstract HabitLogDao habitLogDao();

    public abstract HabitScheduleDao habitScheduleDao();

    public static AppDatabase getInstance(@NonNull Context context) {
        if (instance == null) {
            synchronized (AppDatabase.class) {
                if (instance == null) {
                    instance = Room.databaseBuilder(
                                    context.getApplicationContext(),
                                    AppDatabase.class,
                                    "habit_tracker_room.db"
                            )
                            .addCallback(new Callback() {
                                @Override
                                public void onOpen(@NonNull SupportSQLiteDatabase db) {
                                    super.onOpen(db);
                                    db.execSQL("PRAGMA foreign_keys = ON;");
                                }
                            })
                            .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)
                            .build();
                }
            }
        }
        return instance;
    }
}
