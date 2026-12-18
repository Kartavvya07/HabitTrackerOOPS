package com.habittracker.app.domain;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import android.content.Context;

import androidx.room.Room;
import androidx.test.core.app.ApplicationProvider;

import com.habittracker.app.data.db.AppDatabase;
import com.habittracker.app.data.db.HabitEntity;
import com.habittracker.app.data.db.HabitLogEntity;
import com.habittracker.app.data.db.HabitRepository;
import com.habittracker.app.data.db.HabitScheduleEntity;
import com.habittracker.app.data.db.SettingsRepository;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.time.LocalDate;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class HabitActionsTest {
    private final LocalDate today = LocalDate.now();
    private AppDatabase db;
    private HabitRepository repo;
    private HabitActions actions;
    private HabitEntity habit;

    @Before public void setup() {
        Context context = ApplicationProvider.getApplicationContext();
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase.class).allowMainThreadQueries().build();
        repo = new HabitRepository(db);
        actions = new HabitActions(context, repo, new SettingsRepository(context));
        long started = HabitActions.millis(today.minusDays(9));
        habit = new HabitEntity("id", "Read", "", "book", "green", "daily", "numeric", 10,
                started, started, false, null, false);
    }

    @After public void tearDown() { db.close(); }

    @Test public void createsHabitAndPreservesEarlierScheduleOnEdit() {
        actions.save(habit, schedule("daily", today.minusDays(9), 0), false);
        actions.save(habit, schedule("every_n_days", today.minusDays(3), 0), true);

        assertEquals("Read", repo.getHabit(habit.id).title);
        assertEquals("daily", actions.schedule(habit, today.minusDays(4)).scheduleType);
        assertEquals("every_n_days", actions.schedule(habit, today.minusDays(3)).scheduleType);
    }

    @Test public void rejectsInvalidScheduleBeforeCreatingHabit() {
        assertThrows(IllegalArgumentException.class,
                () -> actions.save(habit, schedule("selected_weekdays", today, 0), false));
        assertNull(repo.getHabit(habit.id));
    }

    @Test public void historicalCorrectionKeepsIdAndClearsOldCompletionTimestamp() {
        LocalDate day = today.minusDays(1);
        actions.save(habit, schedule("daily", today.minusDays(9), 0), false);
        db.habitLogDao().upsertLog(new HabitLogEntity("historic", habit.id, HabitActions.millis(day),
                "completed", 10, false, day.toEpochDay(), 123L));
        actions.correct(habit, day, 3, "inProgress");
        var log = repo.getLogForHabitAndDate(habit.id, day.toEpochDay());

        assertEquals("historic", log.id);
        assertEquals("inProgress", log.status);
        assertEquals(3, log.currentValue);
        assertNull(log.completedAtMillis);
        actions.remove(habit, day);
        assertTrue(repo.getLogsForHabit(habit.id).isEmpty());
    }

    @Test public void rejectsNewHistoricalEntryOutsideItsSchedule() {
        LocalDate yesterday = today.minusDays(1);
        int mask = 1 << (today.getDayOfWeek().getValue() - 1);
        actions.save(habit, schedule("selected_weekdays", today.minusDays(9), mask), false);

        assertThrows(IllegalArgumentException.class, () -> actions.correct(habit, yesterday, 5, "inProgress"));
        assertTrue(repo.getLogsForHabit(habit.id).isEmpty());
    }

    @Test public void progressUsesExistingLogIdentityWhenIncrementing() {
        actions.save(habit, schedule("daily", today.minusDays(9), 0), false);
        repo.saveHabitLog(new HabitLogEntity("existing", habit.id, HabitActions.millis(today),
                "inProgress", 8, false));
        actions.progress(habit, today, null, 2, null);

        var logs = repo.getLogsForHabit(habit.id);
        assertEquals(1, logs.size());
        assertEquals("existing", logs.get(0).id);
        assertEquals("completed", logs.get(0).status);
    }

    private HabitScheduleEntity schedule(String type, LocalDate day, int mask) {
        return new HabitScheduleEntity("schedule-" + day, habit.id, type, 1, 3, mask, day.toEpochDay(), null);
    }
}
