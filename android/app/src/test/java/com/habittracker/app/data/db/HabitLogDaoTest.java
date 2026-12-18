package com.habittracker.app.data.db;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;

import androidx.room.Room;
import androidx.test.core.app.ApplicationProvider;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.Arrays;
import java.util.List;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class HabitLogDaoTest {

    private AppDatabase db;
    private HabitDao habitDao;
    private HabitLogDao habitLogDao;

    @Before
    public void setUp() {
        Context context = ApplicationProvider.getApplicationContext();
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase.class)
                .allowMainThreadQueries()
                .build();
        habitDao = db.habitDao();
        habitLogDao = db.habitLogDao();

        habitDao.insertHabit(new HabitEntity(
                "h1", "Water", "", "check", "blue", "daily", "numeric",
                8, 1000L, 1000L, false, null, false));
        habitDao.insertHabit(new HabitEntity(
                "h2", "Run", "", "check", "green", "daily", "boolean",
                1, 1000L, 1000L, false, null, false));
    }

    @After
    public void tearDown() {
        db.close();
    }

    @Test
    public void upsertLogReplacesExistingId() {
        HabitLogEntity initial = new HabitLogEntity("l1", "h1", 10000L, "inProgress", 3, false);
        habitLogDao.upsertLog(initial);

        HabitLogEntity updated = new HabitLogEntity("l1", "h1", 10000L, "completed", 8, false);
        habitLogDao.upsertLog(updated);

        HabitLogEntity loaded = habitLogDao.getLogById("l1");
        assertNotNull(loaded);
        assertEquals("completed", loaded.status);
        assertEquals(8, loaded.currentValue);
        assertEquals(1, habitLogDao.getLogsForHabit("h1").size());
    }

    @Test
    public void queryByDateRangeAndHabitIds() {
        habitLogDao.upsertLogs(Arrays.asList(
                new HabitLogEntity("l1", "h1", 1000L, "completed", 8, false, 1L, null),
                new HabitLogEntity("l2", "h1", 2000L, "inProgress", 4, false, 2L, null),
                new HabitLogEntity("l3", "h2", 2000L, "completed", 1, false, 2L, null),
                new HabitLogEntity("l4", "h2", 5000L, "completed", 1, false, 4L, null)
        ));

        List<HabitLogEntity> rangeLogs = habitLogDao.getLogsForDateRange(2L, 2L);
        assertEquals(2, rangeLogs.size());

        List<HabitLogEntity> filtered = habitLogDao.getLogsForDateRangeAndHabits(
                1L, 4L, Arrays.asList("h1"));
        assertEquals(2, filtered.size());

        List<HabitLogEntity> h2Range = habitLogDao.getLogsForHabitAndDateRange("h2", 1L, 3L);
        assertEquals(1, h2Range.size());
        assertEquals("l3", h2Range.get(0).id);
    }

    @Test
    public void deleteLogRemovesEntry() {
        habitLogDao.upsertLog(new HabitLogEntity("l1", "h1", 1000L, "completed", 8, false));
        assertNotNull(habitLogDao.getLogById("l1"));

        habitLogDao.deleteLog("l1");
        assertNull(habitLogDao.getLogById("l1"));
        assertTrue(habitLogDao.getLogsForHabit("h1").isEmpty());
    }
}
