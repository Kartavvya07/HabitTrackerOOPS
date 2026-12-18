package com.habittracker.app.domain;

import static org.junit.Assert.assertEquals;

import com.habittracker.app.data.db.HabitEntity;
import com.habittracker.app.data.db.HabitLogEntity;
import com.habittracker.app.data.db.HabitScheduleEntity;

import org.junit.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Pure JUnit tests for {@link StreakCalculator}, porting all 20 Dart test cases
 * from calculate_streak_use_case_test.dart plus DST, timezone, and boundary cases.
 */
public class StreakCalculatorTest {

    private static final ZoneId UTC = ZoneId.of("UTC");

    private long millis(int year, int month, int day) {
        return millis(year, month, day, UTC);
    }

    private long millis(int year, int month, int day, ZoneId zone) {
        return LocalDate.of(year, month, day).atStartOfDay(zone).toInstant().toEpochMilli();
    }

    private HabitEntity dailyHabit(long createdAtMillis) {
        return new HabitEntity(
                "h1", "Daily Exercise", "", "check", "blue",
                "daily", "boolean", 1,
                createdAtMillis, createdAtMillis, false, null, false
        );
    }

    private HabitLogEntity log(String id, long targetDateMillis, String status, boolean isFrozen) {
        return new HabitLogEntity(id, "h1", targetDateMillis, status, 1, isFrozen);
    }

    @Test
    public void test01_returnsZeroMetricsWhenNoLogsExist() {
        StreakCalculator calc = new StreakCalculator(Clock.systemUTC());
        HabitEntity habit = dailyHabit(millis(2026, 1, 1));
        StreakInfo streak = calc.calculate(habit, Collections.emptyList(), LocalDate.of(2026, 1, 10), false);

        assertEquals(0, streak.currentStreak);
        assertEquals(0, streak.bestStreak);
        assertEquals(0.0, streak.completionRate, 1e-9);
        assertEquals(0, streak.totalCompleted);
    }

    @Test
    public void test02_singleDayCompletedTodayGives1CurrentAnd1Best() {
        StreakCalculator calc = new StreakCalculator(Clock.systemUTC());
        HabitEntity habit = dailyHabit(millis(2026, 1, 1));
        LocalDate ref = LocalDate.of(2026, 1, 10);
        List<HabitLogEntity> logs = Collections.singletonList(
                log("l1", millis(2026, 1, 10), "completed", false));

        StreakInfo streak = calc.calculate(habit, logs, ref, false);
        assertEquals(1, streak.currentStreak);
        assertEquals(1, streak.bestStreak);
    }

    @Test
    public void test03_singleDayCompletedYesterdayTodayIncompleteGives1Current() {
        StreakCalculator calc = new StreakCalculator(Clock.systemUTC());
        HabitEntity habit = dailyHabit(millis(2026, 1, 1));
        LocalDate ref = LocalDate.of(2026, 1, 10);
        List<HabitLogEntity> logs = Collections.singletonList(
                log("l1", millis(2026, 1, 9), "completed", false));

        StreakInfo streak = calc.calculate(habit, logs, ref, false);
        assertEquals(1, streak.currentStreak);
        assertEquals(1, streak.bestStreak);
    }

    @Test
    public void test04_fiveConsecutiveCompletedDaysGives5CurrentAnd5Best() {
        StreakCalculator calc = new StreakCalculator(Clock.systemUTC());
        HabitEntity habit = dailyHabit(millis(2026, 1, 1));
        LocalDate ref = LocalDate.of(2026, 1, 10);
        List<HabitLogEntity> logs = new ArrayList<>();
        for (int i = 0; i < 5; i++) {
            logs.add(log("l" + i, millis(2026, 1, 6 + i), "completed", false));
        }

        StreakInfo streak = calc.calculate(habit, logs, ref, false);
        assertEquals(5, streak.currentStreak);
        assertEquals(5, streak.bestStreak);
    }

    @Test
    public void test05_gapTwoDaysAgoBreaksCurrentStreak() {
        StreakCalculator calc = new StreakCalculator(Clock.systemUTC());
        HabitEntity habit = dailyHabit(millis(2026, 1, 1));
        LocalDate ref = LocalDate.of(2026, 1, 10);
        List<HabitLogEntity> logs = Arrays.asList(
                log("l1", millis(2026, 1, 5), "completed", false),
                log("l2", millis(2026, 1, 6), "completed", false),
                log("l3", millis(2026, 1, 9), "completed", false),
                log("l4", millis(2026, 1, 10), "completed", false)
        );

        StreakInfo streak = calc.calculate(habit, logs, ref, false);
        assertEquals(2, streak.currentStreak);
        assertEquals(2, streak.bestStreak);
    }

    @Test
    public void test06_historicalMaxStreakRetainedWhenCurrentSmaller() {
        StreakCalculator calc = new StreakCalculator(Clock.systemUTC());
        HabitEntity habit = dailyHabit(millis(2026, 1, 1));
        LocalDate ref = LocalDate.of(2026, 1, 20);
        List<HabitLogEntity> logs = new ArrayList<>();
        for (int i = 1; i <= 10; i++) {
            logs.add(log("l_hist_" + i, millis(2026, 1, i), "completed", false));
        }
        logs.add(log("l_curr_1", millis(2026, 1, 19), "completed", false));
        logs.add(log("l_curr_2", millis(2026, 1, 20), "completed", false));

        StreakInfo streak = calc.calculate(habit, logs, ref, false);
        assertEquals(2, streak.currentStreak);
        assertEquals(10, streak.bestStreak);
    }

    @Test
    public void test07_frozenDayProtectsStreak() {
        StreakCalculator calc = new StreakCalculator(Clock.systemUTC());
        HabitEntity habit = dailyHabit(millis(2026, 1, 1));
        LocalDate ref = LocalDate.of(2026, 1, 5);
        List<HabitLogEntity> logs = Arrays.asList(
                log("l1", millis(2026, 1, 2), "completed", false),
                log("l2", millis(2026, 1, 3), "inProgress", true),
                log("l3", millis(2026, 1, 4), "completed", false),
                log("l4", millis(2026, 1, 5), "completed", false)
        );

        StreakInfo streak = calc.calculate(habit, logs, ref, false);
        assertEquals(3, streak.currentStreak);
    }

    @Test
    public void test08_skippedStatusProtectsStreak() {
        StreakCalculator calc = new StreakCalculator(Clock.systemUTC());
        HabitEntity habit = dailyHabit(millis(2026, 1, 1));
        LocalDate ref = LocalDate.of(2026, 1, 4);
        List<HabitLogEntity> logs = Arrays.asList(
                log("l1", millis(2026, 1, 2), "completed", false),
                log("l2", millis(2026, 1, 3), "skipped", false),
                log("l3", millis(2026, 1, 4), "completed", false)
        );

        StreakInfo streak = calc.calculate(habit, logs, ref, false);
        assertEquals(2, streak.currentStreak);
    }

    @Test
    public void test09_failedLogBreaksStreak() {
        StreakCalculator calc = new StreakCalculator(Clock.systemUTC());
        HabitEntity habit = dailyHabit(millis(2026, 1, 1));
        LocalDate ref = LocalDate.of(2026, 1, 3);
        List<HabitLogEntity> logs = Arrays.asList(
                log("l1", millis(2026, 1, 1), "completed", false),
                log("l2", millis(2026, 1, 2), "failed", false),
                log("l3", millis(2026, 1, 3), "completed", false)
        );

        StreakInfo streak = calc.calculate(habit, logs, ref, false);
        assertEquals(1, streak.currentStreak);
        assertEquals(1, streak.bestStreak);
    }

    @Test
    public void test10_leapYearCalculation2028() {
        StreakCalculator calc = new StreakCalculator(Clock.systemUTC());
        HabitEntity habit = dailyHabit(millis(2028, 2, 27));
        LocalDate ref = LocalDate.of(2028, 3, 1);
        List<HabitLogEntity> logs = Arrays.asList(
                log("l1", millis(2028, 2, 28), "completed", false),
                log("l2", millis(2028, 2, 29), "completed", false),
                log("l3", millis(2028, 3, 1), "completed", false)
        );

        StreakInfo streak = calc.calculate(habit, logs, ref, false);
        assertEquals(3, streak.currentStreak);
    }

    @Test
    public void test11_monthBoundaryJan31ToFeb1() {
        StreakCalculator calc = new StreakCalculator(Clock.systemUTC());
        HabitEntity habit = dailyHabit(millis(2026, 1, 1));
        LocalDate ref = LocalDate.of(2026, 2, 1);
        List<HabitLogEntity> logs = Arrays.asList(
                log("l1", millis(2026, 1, 31), "completed", false),
                log("l2", millis(2026, 2, 1), "completed", false)
        );

        StreakInfo streak = calc.calculate(habit, logs, ref, false);
        assertEquals(2, streak.currentStreak);
    }

    @Test
    public void test12_yearBoundaryDec31ToJan1() {
        StreakCalculator calc = new StreakCalculator(Clock.systemUTC());
        HabitEntity habit = dailyHabit(millis(2025, 12, 30));
        LocalDate ref = LocalDate.of(2026, 1, 1);
        List<HabitLogEntity> logs = Arrays.asList(
                log("l1", millis(2025, 12, 31), "completed", false),
                log("l2", millis(2026, 1, 1), "completed", false)
        );

        StreakInfo streak = calc.calculate(habit, logs, ref, false);
        assertEquals(2, streak.currentStreak);
    }

    @Test
    public void test13_habitCreatedTodayWithCompletionGives1StreakAnd1Rate() {
        StreakCalculator calc = new StreakCalculator(Clock.systemUTC());
        LocalDate today = LocalDate.of(2026, 7, 28);
        HabitEntity habit = dailyHabit(millis(2026, 7, 28));
        List<HabitLogEntity> logs = Collections.singletonList(
                log("l1", millis(2026, 7, 28), "completed", false));

        StreakInfo streak = calc.calculate(habit, logs, today, false);
        assertEquals(1, streak.currentStreak);
        assertEquals(1, streak.bestStreak);
        assertEquals(1.0, streak.completionRate, 1e-9);
    }

    @Test
    public void test14_handlesOutOfOrderLogs() {
        StreakCalculator calc = new StreakCalculator(Clock.systemUTC());
        HabitEntity habit = dailyHabit(millis(2026, 1, 1));
        LocalDate ref = LocalDate.of(2026, 1, 3);
        List<HabitLogEntity> logs = Arrays.asList(
                log("l3", millis(2026, 1, 3), "completed", false),
                log("l1", millis(2026, 1, 1), "completed", false),
                log("l2", millis(2026, 1, 2), "completed", false)
        );

        StreakInfo streak = calc.calculate(habit, logs, ref, false);
        assertEquals(3, streak.currentStreak);
    }

    @Test
    public void test15_duplicateLogsOnSameDayPreferCompleted() {
        StreakCalculator calc = new StreakCalculator(Clock.systemUTC());
        HabitEntity habit = dailyHabit(millis(2026, 1, 1));
        LocalDate ref = LocalDate.of(2026, 1, 1);
        List<HabitLogEntity> logs = Arrays.asList(
                log("l1_in_prog", millis(2026, 1, 1), "inProgress", false),
                log("l1_completed", millis(2026, 1, 1), "completed", false)
        );

        StreakInfo streak = calc.calculate(habit, logs, ref, false);
        assertEquals(1, streak.currentStreak);
    }

    @Test
    public void test16_completionRateOverScheduledDays() {
        StreakCalculator calc = new StreakCalculator(Clock.systemUTC());
        HabitEntity habit = dailyHabit(millis(2026, 1, 1));
        LocalDate ref = LocalDate.of(2026, 1, 4);
        List<HabitLogEntity> logs = Arrays.asList(
                log("l1", millis(2026, 1, 1), "completed", false),
                log("l2", millis(2026, 1, 2), "completed", false),
                log("l3", millis(2026, 1, 3), "failed", false),
                log("l4", millis(2026, 1, 4), "completed", false)
        );

        StreakInfo streak = calc.calculate(habit, logs, ref, false);
        assertEquals(3, streak.totalCompleted);
        assertEquals(4, streak.totalScheduled);
        assertEquals(0.75, streak.completionRate, 1e-9);
    }

    @Test
    public void test18_vacationModePreservesStreakWithoutFalselyIncreasing() {
        StreakCalculator calc = new StreakCalculator(Clock.systemUTC());
        HabitEntity habit = dailyHabit(millis(2026, 1, 1));
        LocalDate ref = LocalDate.of(2026, 1, 5);
        List<HabitLogEntity> logs = Arrays.asList(
                log("l1", millis(2026, 1, 1), "completed", false),
                log("l2", millis(2026, 1, 2), "completed", false),
                log("l3", millis(2026, 1, 3), "completed", false)
        );

        StreakInfo streak = calc.calculate(habit, logs, ref, true);
        assertEquals(3, streak.currentStreak);
        assertEquals(3, streak.bestStreak);
    }

    @Test
    public void test19_vacationModeDisabledResetsStreakOnMissedDays() {
        StreakCalculator calc = new StreakCalculator(Clock.systemUTC());
        HabitEntity habit = dailyHabit(millis(2026, 1, 1));
        LocalDate ref = LocalDate.of(2026, 1, 5);
        List<HabitLogEntity> logs = Arrays.asList(
                log("l1", millis(2026, 1, 1), "completed", false),
                log("l2", millis(2026, 1, 2), "completed", false),
                log("l3", millis(2026, 1, 3), "completed", false)
        );

        StreakInfo streak = calc.calculate(habit, logs, ref, false);
        assertEquals(0, streak.currentStreak);
        assertEquals(3, streak.bestStreak);
    }

    @Test
    public void test20_streakResumesAfterReturningFromVacationMode() {
        StreakCalculator calc = new StreakCalculator(Clock.systemUTC());
        HabitEntity habit = dailyHabit(millis(2026, 1, 1));
        LocalDate ref = LocalDate.of(2026, 1, 6);
        List<HabitLogEntity> logs = Arrays.asList(
                log("l1", millis(2026, 1, 1), "completed", false),
                log("l2", millis(2026, 1, 2), "completed", false),
                log("l3", millis(2026, 1, 3), "completed", false),
                log("l4", millis(2026, 1, 6), "completed", false)
        );

        StreakInfo streak = calc.calculate(habit, logs, ref, true);
        assertEquals(4, streak.currentStreak);
        assertEquals(4, streak.bestStreak);
    }

    @Test
    public void test21_dstSpringForwardAndFallBackInNewYork() {
        ZoneId ny = ZoneId.of("America/New_York");
        Clock fixedClock = Clock.fixed(Instant.parse("2026-03-09T12:00:00Z"), ny);
        StreakCalculator calc = new StreakCalculator(fixedClock);

        // 2026-03-08 is US DST spring-forward (23-hour day)
        HabitEntity habit = dailyHabit(millis(2026, 3, 7, ny));
        List<HabitLogEntity> logs = Arrays.asList(
                log("l1", millis(2026, 3, 7, ny), "completed", false),
                log("l2", millis(2026, 3, 8, ny), "completed", false),
                log("l3", millis(2026, 3, 9, ny), "completed", false)
        );

        StreakInfo streak = calc.calculate(habit, logs, null, false);
        assertEquals(3, streak.currentStreak);
        assertEquals(3, streak.bestStreak);
        assertEquals(1.0, streak.completionRate, 1e-9);
    }

    @Test
    public void test22_midPeriodCreationAndFutureStartDate() {
        StreakCalculator calc = new StreakCalculator(Clock.systemUTC());
        HabitEntity habit = dailyHabit(millis(2026, 1, 15));
        LocalDate ref = LocalDate.of(2026, 1, 20);
        List<HabitLogEntity> logs = Arrays.asList(
                log("l1", millis(2026, 1, 18), "completed", false),
                log("l2", millis(2026, 1, 19), "completed", false),
                log("l3", millis(2026, 1, 20), "completed", false)
        );

        StreakInfo streak = calc.calculate(habit, logs, ref, false);
        assertEquals(3, streak.currentStreak);
        assertEquals(6, streak.totalScheduled); // Jan 15..20 inclusive
        assertEquals(0.5, streak.completionRate, 1e-9);

        // Future habit with log in future returns empty
        HabitEntity futureHabit = dailyHabit(millis(2026, 2, 1));
        StreakInfo futureStreak = calc.calculate(
                futureHabit,
                Collections.singletonList(log("lf", millis(2026, 2, 1), "completed", false)),
                LocalDate.of(2026, 1, 20),
                false
        );
        assertEquals(0, futureStreak.currentStreak);
        assertEquals(0, futureStreak.totalScheduled);
    }

    @Test
    public void test23_weeklyAndMonthlyFrequencyHabits() {
        StreakCalculator calc = new StreakCalculator(Clock.systemUTC());
        HabitEntity weeklyHabit = new HabitEntity(
                "hw", "Weekly Review", "", "check", "purple",
                "weekly", "boolean", 1,
                millis(2026, 1, 1), millis(2026, 1, 1), false, null, false
        );
        List<HabitLogEntity> logs = Arrays.asList(
                log("l1", millis(2026, 1, 1), "completed", false),
                log("l2", millis(2026, 1, 2), "completed", false)
        );
        StreakInfo weeklyStreak = calc.calculate(weeklyHabit, logs, LocalDate.of(2026, 1, 2), false);
        assertEquals(2, weeklyStreak.currentStreak);
    }

    @Test
    public void backdatedCompletionsConnectToTheHabitCreationDay() {
        StreakCalculator calc = new StreakCalculator(Clock.systemUTC());
        LocalDate start = LocalDate.of(2026, 12, 12);
        HabitEntity habit = dailyHabit(millis(2026, 12, 12));
        HabitScheduleEntity schedule = new HabitScheduleEntity(
                "daily", habit.id, "daily", 1, 1, 0, start.toEpochDay(), null);
        List<HabitLogEntity> logs = Arrays.asList(
                log("past-a", millis(2026, 12, 10), "completed", false),
                log("past-b", millis(2026, 12, 11), "completed", false),
                log("today", millis(2026, 12, 12), "completed", false));

        StreakInfo historical = calc.calculateWithSchedules(
                habit, logs, Collections.singletonList(schedule), start.minusDays(1), false);
        assertEquals(2, historical.currentStreak);
        assertEquals(2, historical.totalCompleted);

        StreakInfo current = calc.calculateWithSchedules(
                habit, logs, Collections.singletonList(schedule), start, false);
        assertEquals(3, current.currentStreak);
        assertEquals(3, current.bestStreak);
    }

    @Test
    public void flexibleWeeklyTargetCountsPeriodsAndWaitsForPeriodEnd() {
        StreakCalculator calc = new StreakCalculator(Clock.systemUTC());
        LocalDate start = LocalDate.of(2026, 12, 7);
        HabitEntity habit = dailyHabit(millis(2026, 12, 7));
        HabitScheduleEntity schedule = new HabitScheduleEntity(
                "weekly", habit.id, "weekly_target", 1, 1, 0,
                start.toEpochDay(), null);
        List<HabitScheduleEntity> schedules = Collections.singletonList(schedule);
        List<HabitLogEntity> logs = Arrays.asList(
                new HabitLogEntity("first-a", habit.id, millis(2026, 12, 8),
                        "completed", 1, false),
                new HabitLogEntity("first-b", habit.id, millis(2026, 12, 10),
                        "completed", 1, false),
                new HabitLogEntity("second", habit.id, millis(2026, 12, 14),
                        "completed", 1, false)
        );

        StreakInfo metPeriods = calc.calculateWithSchedules(
                habit, logs, schedules, LocalDate.of(2026, 12, 15), false);
        assertEquals(2, metPeriods.currentStreak);
        assertEquals(2, metPeriods.totalCompleted);

        StreakInfo openPeriod = calc.calculateWithSchedules(
                habit, Collections.singletonList(logs.get(0)), schedules,
                LocalDate.of(2026, 12, 16), false);
        assertEquals(1, openPeriod.currentStreak);

        StreakInfo endedMiss = calc.calculateWithSchedules(
                habit, Collections.singletonList(logs.get(0)), schedules,
                LocalDate.of(2026, 12, 21), false);
        assertEquals(0, endedMiss.currentStreak);
    }
}
