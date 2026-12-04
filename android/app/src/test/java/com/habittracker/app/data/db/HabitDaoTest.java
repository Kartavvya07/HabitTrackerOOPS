package com.habittracker.app.data.db;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;

import androidx.room.Room;
import androidx.sqlite.db.SupportSQLiteDatabase;
import androidx.test.core.app.ApplicationProvider;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.List;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class HabitDaoTest {

    private AppDatabase db;
    private HabitDao habitDao;
    private HabitLogDao habitLogDao;

    @Before
    public void setUp() {
        Context context = ApplicationProvider.getApplicationContext();
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase.class)
                .allowMainThreadQueries()
                .addCallback(new androidx.room.RoomDatabase.Callback() {
                    @Override
                    public void onOpen(SupportSQLiteDatabase database) {
                        super.onOpen(database);
                        database.execSQL("PRAGMA foreign_keys = ON;");
                    }
                })
                .build();
        habitDao = db.habitDao();
        habitLogDao = db.habitLogDao();
    }

    @After
    public void tearDown() {
        db.close();
    }

    private HabitEntity makeHabit(String id, String title, long createdAtMillis, boolean isArchived) {
        return new HabitEntity(
                id,
                title,
                "Desc for " + title,
                "check",
                "blue",
                "daily",
                "boolean",
                1,
                createdAtMillis,
                createdAtMillis,
                isArchived,
                "08:30",
                true
        );
    }

    @Test
    public void insertAndGetHabitById() {
        HabitEntity habit = makeHabit("h1", "Drink Water", 1700000000000L, false);
        habitDao.insertHabit(habit);

        HabitEntity loaded = habitDao.getHabitById("h1");
        assertNotNull(loaded);
        assertEquals("Drink Water", loaded.title);
        assertEquals("08:30", loaded.reminderTime);
        assertTrue(loaded.isReminderEnabled);
        assertFalse(loaded.isArchived);
    }

    @Test
    public void updateHabitPersistsChanges() {
        HabitEntity habit = makeHabit("h1", "Read", 1700000000000L, false);
        habitDao.insertHabit(habit);

        habit.title = "Read 20 pages";
        habit.targetCount = 20;
        habit.habitType = "numeric";
        habit.updatedAtMillis = 1700005000000L;
        habitDao.updateHabit(habit);

        HabitEntity loaded = habitDao.getHabitById("h1");
        assertNotNull(loaded);
        assertEquals("Read 20 pages", loaded.title);
        assertEquals(20, loaded.targetCount);
        assertEquals("numeric", loaded.habitType);
        assertEquals(1700005000000L, loaded.updatedAtMillis);
    }

    @Test
    public void archiveAndRestoreHabitFiltersCorrectly() {
        habitDao.insertHabit(makeHabit("h1", "Active 1", 1000L, false));
        habitDao.insertHabit(makeHabit("h2", "Active 2", 2000L, false));

        habitDao.archiveHabit("h1", 3000L);

        List<HabitEntity> active = habitDao.getActiveHabits();
        List<HabitEntity> archived = habitDao.getArchivedHabits();
        assertEquals(1, active.size());
        assertEquals("h2", active.get(0).id);
        assertEquals(1, archived.size());
        assertEquals("h1", archived.get(0).id);
        assertEquals(3000L, archived.get(0).updatedAtMillis);

        habitDao.restoreHabit("h1", 4000L);
        List<HabitEntity> activeAfter = habitDao.getActiveHabits();
        assertEquals(2, activeAfter.size());
        assertEquals("h2", activeAfter.get(0).id); // created_at DESC
        assertEquals("h1", activeAfter.get(1).id);
        assertTrue(habitDao.getArchivedHabits().isEmpty());
    }

    @Test
    public void deleteHabitCascadesToHabitLogs() {
        habitDao.insertHabit(makeHabit("h1", "Meditate", 1000L, false));
        habitLogDao.upsertLog(new HabitLogEntity("l1", "h1", 1000L, "completed", 1, false));
        habitLogDao.upsertLog(new HabitLogEntity("l2", "h1", 2000L, "completed", 1, false));

        assertEquals(2, habitLogDao.getLogsForHabit("h1").size());

        habitDao.deleteHabit("h1");

        assertNull(habitDao.getHabitById("h1"));
        assertTrue(habitLogDao.getLogsForHabit("h1").isEmpty());
    }
}
