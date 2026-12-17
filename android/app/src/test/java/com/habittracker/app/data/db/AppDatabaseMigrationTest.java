package com.habittracker.app.data.db;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;

import android.content.Context;

import androidx.room.Room;
import androidx.test.core.app.ApplicationProvider;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.io.IOException;
import java.time.Instant;
import java.time.ZoneId;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class AppDatabaseMigrationTest {

    @Test
    public void migratesVersionOneDataAndCreatesFrequencySchedules() throws IOException {
        Context context = ApplicationProvider.getApplicationContext();
        String name = "migration-v1-fixture.db";
        context.deleteDatabase(name);
        RoomV1Fixture.create(context, name);

        AppDatabase migrated = Room.databaseBuilder(context, AppDatabase.class, name)
                .allowMainThreadQueries()
                .addMigrations(AppDatabase.MIGRATION_1_2, AppDatabase.MIGRATION_2_3,
                        AppDatabase.MIGRATION_3_4, AppDatabase.MIGRATION_4_5)
                .build();
        try {
            FocusDao focus = migrated.focusDao();
            FocusPreset preset = new FocusPreset();
            preset.minutes = 25;
            focus.save(preset);
            focus.save(preset);
            assertEquals(1, focus.presets().size());
            assertEquals(25, focus.presets().get(0).minutes);
            FocusSession session = new FocusSession();
            session.seconds = 1500;
            focus.save(session);
            assertEquals(1500, focus.history().get(0).seconds);
            HabitEntity daily = migrated.habitDao().getHabitById("v1-daily");
            HabitEntity weekly = migrated.habitDao().getHabitById("v1-weekly");
            HabitEntity archived = migrated.habitDao().getHabitById("v1-monthly-archived");
            assertNotNull(daily);
            assertNotNull(weekly);
            assertNotNull(archived);
            org.junit.Assert.assertFalse(daily.alarmEnabled);
            org.junit.Assert.assertNull(daily.alarmSoundUri);
            assertEquals(3, migrated.habitDao().getAllHabits().size());
            HabitScheduleEntity dailySchedule = migrated.habitScheduleDao()
                    .getForDate("v1-daily", daily.startDateEpochDay);
            HabitScheduleEntity weeklySchedule = migrated.habitScheduleDao()
                    .getForDate("v1-weekly", weekly.startDateEpochDay);
            HabitScheduleEntity monthlySchedule = migrated.habitScheduleDao()
                    .getForDate("v1-monthly-archived", archived.startDateEpochDay);
            assertNotNull(dailySchedule);
            assertNotNull(weeklySchedule);
            assertNotNull(monthlySchedule);
            assertEquals("daily", dailySchedule.scheduleType);
            assertEquals("weekly_target", weeklySchedule.scheduleType);
            assertEquals(1, weeklySchedule.targetCount);
            assertEquals("monthly_target", monthlySchedule.scheduleType);
            assertEquals(1, monthlySchedule.targetCount);

            HabitLogEntity log = migrated.habitLogDao().getLogById("v1-log-daily");
            assertNotNull(log);
            long expectedEpochDay = Instant.ofEpochMilli(RoomV1Fixture.TARGET_DATE_MILLIS)
                    .atZone(ZoneId.systemDefault()).toLocalDate().toEpochDay();
            assertEquals(expectedEpochDay, log.targetEpochDay);
            assertEquals(expectedEpochDay, daily.startDateEpochDay);
            org.junit.Assert.assertNull(log.completedAtMillis);
        } catch (RuntimeException e) {
            throw e;
        } finally {
            migrated.close();
            context.deleteDatabase(name);
        }
    }
}
