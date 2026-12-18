package com.habittracker.app.domain;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.habittracker.app.data.db.HabitLogEntity;
import com.habittracker.app.data.db.HabitScheduleEntity;

import org.junit.Test;

import java.time.LocalDate;
import java.util.Collections;
import java.util.List;

public class HabitScheduleEvaluatorTest {

    @Test
    public void selectedWeekdaysUseMondayBasedMask() {
        long monday = LocalDate.of(2026, 12, 7).toEpochDay();
        HabitScheduleEntity schedule = new HabitScheduleEntity(
                "s", "h", "selected_weekdays", 1, 1, (1 << 0) | (1 << 2), monday, null);
        assertTrue(HabitScheduleEvaluator.isScheduled(schedule, monday));
        assertTrue(HabitScheduleEvaluator.isScheduled(schedule, monday + 2));
        assertFalse(HabitScheduleEvaluator.isScheduled(schedule, monday + 1));
    }

    @Test
    public void everyNDaysAnchorsAtEffectiveDate() {
        long start = LocalDate.of(2026, 1, 1).toEpochDay();
        HabitScheduleEntity schedule = new HabitScheduleEntity(
                "s", "h", "every_n_days", 1, 3, 0, start, null);
        assertTrue(HabitScheduleEvaluator.isScheduled(schedule, start));
        assertTrue(HabitScheduleEvaluator.isScheduled(schedule, start + 6));
        assertFalse(HabitScheduleEvaluator.isScheduled(schedule, start + 2));
    }

    @Test
    public void weeklyAndMonthlyTargetsAllowExtraCompletionsAndWaitForPeriodEnd() {
        LocalDate monday = LocalDate.of(2026, 12, 7);
        long start = monday.toEpochDay();
        HabitScheduleEntity schedule = new HabitScheduleEntity(
                "s", "h", "weekly_target", 1, 1, 0, start, null);
        HabitLogEntity extra = new HabitLogEntity("l", "h", 0L, "completed", 1,
                false, start + 1, null);
        List<HabitLogEntity> logs = Collections.singletonList(extra);
        assertEquals("met", HabitScheduleEvaluator.periodStatus(schedule, logs, start + 2, start + 2));
        assertEquals("inProgress", HabitScheduleEvaluator.periodStatus(
                schedule, Collections.emptyList(), start + 2, start + 2));
        assertEquals("missed", HabitScheduleEvaluator.periodStatus(
                schedule, Collections.emptyList(), start + 2, start + 7));

        HabitScheduleEntity monthly = new HabitScheduleEntity(
                "m", "h", "monthly_target", 1, 1, 0, start, null);
        assertEquals(LocalDate.of(2026, 12, 1).toEpochDay(),
                HabitScheduleEvaluator.periodStart(monthly, start));
        assertEquals(LocalDate.of(2026, 12, 31).toEpochDay(),
                HabitScheduleEvaluator.periodEnd(monthly, start));
    }
}
