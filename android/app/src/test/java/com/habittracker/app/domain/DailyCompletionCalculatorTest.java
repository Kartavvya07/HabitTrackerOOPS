package com.habittracker.app.domain;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.content.Context;

import androidx.room.Room;
import androidx.test.core.app.ApplicationProvider;

import com.habittracker.app.data.db.AppDatabase;
import com.habittracker.app.data.db.HabitEntity;
import com.habittracker.app.data.db.HabitLogEntity;
import com.habittracker.app.data.db.HabitRepository;
import com.habittracker.app.data.db.HabitScheduleEntity;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class DailyCompletionCalculatorTest {

    private static final ZoneId UTC = ZoneId.of("UTC");
    private AppDatabase db;
    private HabitRepository repository;
    private DailyCompletionCalculator calculator;
    private long targetMillis;

    @Before
    public void setUp() {
        Context context = ApplicationProvider.getApplicationContext();
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase.class)
                .allowMainThreadQueries()
                .build();
        repository = new HabitRepository(db);
        Clock fixedClock = Clock.fixed(Instant.parse("2026-07-28T10:00:00Z"), UTC);
        calculator = new DailyCompletionCalculator(fixedClock);
        targetMillis = LocalDate.of(2026, 7, 28).atStartOfDay(UTC).toInstant().toEpochMilli();
    }

    @After
    public void tearDown() {
        db.close();
    }

    private HabitEntity habit(String id, boolean archived) {
        return new HabitEntity(
                id, "Habit " + id, "", "check", "blue",
                "daily", "boolean", 1,
                targetMillis, targetMillis, archived, null, false
        );
    }

    @Test
    public void returnsEmptyStatsWhenNoActiveHabitsExist() {
        repository.createHabit(habit("h3", true));

        DailyCompletionStats stats = calculator.execute(repository, targetMillis);
        assertEquals(0, stats.totalHabits);
        assertEquals(0, stats.completedHabits);
        assertEquals(0.0, stats.completionPercentage, 1e-9);
        assertFalse(stats.isFullyCompleted);
    }

    @Test
    public void calculatesPartialCompletionAccurately() {
        repository.createHabit(habit("h1", false));
        repository.createHabit(habit("h2", false));
        repository.saveHabitLog(new HabitLogEntity("l1", "h1", targetMillis, "completed", 1, false));
        repository.saveHabitLog(new HabitLogEntity("l2", "h2", targetMillis, "inProgress", 0, false));

        DailyCompletionStats stats = calculator.execute(repository, targetMillis);
        assertEquals(2, stats.totalHabits);
        assertEquals(1, stats.completedHabits);
        assertEquals(0.5, stats.completionPercentage, 1e-9);
        assertFalse(stats.isFullyCompleted);
    }

    @Test
    public void calculatesFullCompletionAccurately() {
        repository.createHabit(habit("h1", false));
        repository.createHabit(habit("h2", false));
        repository.saveHabitLog(new HabitLogEntity("l1", "h1", targetMillis, "completed", 1, false));
        repository.saveHabitLog(new HabitLogEntity("l2", "h2", targetMillis, "completed", 1, false));

        DailyCompletionStats stats = calculator.execute(repository, targetMillis);
        assertEquals(2, stats.totalHabits);
        assertEquals(2, stats.completedHabits);
        assertEquals(1.0, stats.completionPercentage, 1e-9);
        assertTrue(stats.isFullyCompleted);
    }

    @Test
    public void pastDateSummaryIncludesOnlyHabitsWithHistoryOnThatDay() {
        repository.createHabit(habit("logged", false));
        repository.createHabit(habit("unlogged", false));
        LocalDate earlier = LocalDate.of(2026, 7, 26);
        long earlierMillis = earlier.atStartOfDay(UTC).toInstant().toEpochMilli();
        assertEquals(0, calculator.execute(repository, earlierMillis).totalHabits);

        repository.saveHabitLog(new HabitLogEntity(
                "backfill", "logged", earlierMillis, "completed", 1, false));

        DailyCompletionStats stats = calculator.execute(repository, earlierMillis);
        assertEquals(1, stats.totalHabits);
        assertEquals(1, stats.completedHabits);
        assertTrue(stats.isFullyCompleted);
    }

    @Test
    public void selectedWeekdaySchedulesAreExcludedFromOtherDateSummaries() {
        repository.createHabit(habit("scheduled-today", false));
        repository.createHabit(habit("scheduled-monday", false));
        long todayEpochDay = LocalDate.of(2026, 7, 28).toEpochDay();
        repository.saveSchedule(new HabitScheduleEntity(
                "monday-only", "scheduled-monday", "selected_weekdays", 1, 1,
                1 << (java.time.DayOfWeek.MONDAY.getValue() - 1),
                todayEpochDay - 7, null));

        DailyCompletionStats stats = calculator.execute(repository, targetMillis);

        assertEquals(1, stats.totalHabits);
        assertEquals(0, stats.completedHabits);
    }
}
