package com.habittracker.app.domain;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.content.Context;

import androidx.room.Room;
import androidx.test.core.app.ApplicationProvider;

import com.habittracker.app.data.db.AppDatabase;
import com.habittracker.app.data.db.HabitEntity;
import com.habittracker.app.data.db.HabitLogEntity;
import com.habittracker.app.data.db.HabitRepository;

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
public class HabitProgressEvaluatorTest {

    private static final ZoneId UTC = ZoneId.of("UTC");
    private AppDatabase db;
    private HabitRepository repository;
    private HabitProgressEvaluator evaluator;
    private long nowMillis;

    @Before
    public void setUp() {
        Context context = ApplicationProvider.getApplicationContext();
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase.class)
                .allowMainThreadQueries()
                .build();
        repository = new HabitRepository(db);
        Clock fixedClock = Clock.fixed(Instant.parse("2026-07-28T10:00:00Z"), UTC);
        evaluator = new HabitProgressEvaluator(fixedClock);
        nowMillis = LocalDate.of(2026, 7, 28).atStartOfDay(UTC).toInstant().toEpochMilli();
    }

    @After
    public void tearDown() {
        db.close();
    }

    private HabitEntity habit(String id, String type, int targetCount) {
        return new HabitEntity(
                id, "Habit " + id, "", "check", "blue",
                "daily", type, targetCount,
                nowMillis, nowMillis, false, null, false
        );
    }

    @Test
    public void logsBooleanHabitAsCompleted() {
        repository.createHabit(habit("h1", "boolean", 1));

        HabitLogEntity result = evaluator.logProgress(
                repository, "h1", nowMillis, null, null, "completed", null, null);

        assertEquals("h1", result.habitId);
        assertEquals("completed", result.status);
        assertEquals(1, result.currentValue);
        assertEquals(1, repository.getLogsForHabit("h1").size());
    }

    @Test
    public void logsNumericProgressWithValueDeltaIncrementally() {
        repository.createHabit(habit("h2", "numeric", 8));

        HabitLogEntity log1 = evaluator.logProgress(
                repository, "h2", nowMillis, null, 3, null, null, null);
        assertEquals(3, log1.currentValue);
        assertEquals("inProgress", log1.status);

        HabitLogEntity log2 = evaluator.logProgress(
                repository, "h2", nowMillis, null, 5, null, null, null);
        assertEquals(8, log2.currentValue);
        assertEquals("completed", log2.status);
        assertEquals(log1.id, log2.id);
    }

    @Test
    public void logsExplicitValueDirectlyAndTimerTarget() {
        repository.createHabit(habit("h2", "numeric", 8));
        HabitLogEntity result = evaluator.logProgress(
                repository, "h2", nowMillis, 10, null, null, null, null);
        assertEquals(10, result.currentValue);
        assertEquals("completed", result.status);

        repository.createHabit(habit("h3", "timer", 1500));
        HabitLogEntity timerZero = evaluator.logProgress(
                repository, "h3", nowMillis, 0, null, null, null, null);
        assertEquals("failed", timerZero.status);
    }

    @Test(expected = IllegalArgumentException.class)
    public void throwsWhenHabitNotFound() {
        evaluator.logProgress(
                repository, "non-existent", nowMillis, null, null, null, null, null);
    }

    @Test(expected = IllegalArgumentException.class)
    public void throwsWhenValueIsNegative() {
        repository.createHabit(habit("h2", "numeric", 8));
        evaluator.logProgress(
                repository, "h2", nowMillis, -5, null, null, null, null);
    }

    @Test
    public void supportsIsFrozenFlagForStreakProtection() {
        repository.createHabit(habit("h1", "boolean", 1));
        HabitLogEntity result = evaluator.logProgress(
                repository, "h1", nowMillis, null, null, "skipped", true, null);
        assertTrue(result.isFrozen);
        assertEquals("skipped", result.status);
    }
}
