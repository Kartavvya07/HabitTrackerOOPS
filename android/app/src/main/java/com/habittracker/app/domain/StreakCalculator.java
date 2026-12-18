package com.habittracker.app.domain;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.habittracker.app.data.db.HabitEntity;
import com.habittracker.app.data.db.HabitLogEntity;
import com.habittracker.app.data.db.HabitRepository;
import com.habittracker.app.data.db.HabitScheduleEntity;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.HashMap;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * Pure Java streak, best streak, and completion-rate calculator.
 * Matches Dart's CalculateStreakUseCase behavior using injected java.time.Clock.
 */
public class StreakCalculator {

    private final Clock clock;

    public StreakCalculator() {
        this(Clock.systemDefaultZone());
    }

    public StreakCalculator(@NonNull Clock clock) {
        this.clock = clock;
    }

    @NonNull
    public ZoneId getZoneId() {
        return clock.getZone();
    }

    @NonNull
    public StreakInfo execute(
            @NonNull HabitRepository repository,
            @NonNull String habitId,
            @Nullable Long referenceDateMillis,
            boolean isVacationModeActive) {
        HabitEntity habit = repository.getHabit(habitId);
        if (habit == null) {
            return StreakInfo.empty();
        }
        List<HabitLogEntity> logs = repository.getLogsForHabit(habitId);
        LocalDate refDate = referenceDateMillis != null
                ? toLocalDate(referenceDateMillis)
                : LocalDate.now(clock);
        if ("avoid".equals(habit.trackingMode)) {
            return calculateAvoid(habit, logs, refDate);
        }
        List<HabitScheduleEntity> schedules = repository.getSchedulesForHabit(habitId);
        if (!schedules.isEmpty()) {
            return calculateWithSchedules(habit, logs, schedules, refDate, isVacationModeActive);
        }
        return calculate(habit, logs, refDate, isVacationModeActive);
    }

    private StreakInfo calculateAvoid(HabitEntity habit, List<HabitLogEntity> logs, LocalDate date) {
        long start = habit.startDateEpochDay;
        long today = LocalDate.now(clock).toEpochDay();
        long reference = Math.min(date.toEpochDay(), today);
        if (reference < start) return StreakInfo.empty();
        long lastCompleteDay = Math.min(reference, today - 1);
        long totalDays = Math.max(0, lastCompleteDay - start + 1);
        long nextStart = start;
        long best = 0;
        long lapses = 0;
        boolean lapseOnCurrentDay = false;
        var lapseDays = new java.util.TreeSet<Long>();
        for (HabitLogEntity log : logs) {
            if ("relapsed".equals(log.status) && log.targetEpochDay >= start
                    && log.targetEpochDay <= reference) lapseDays.add(log.targetEpochDay);
        }
        for (long lapse : lapseDays) {
            best = Math.max(best, lapse - nextStart);
            nextStart = lapse + 1;
            if (lapse <= lastCompleteDay) lapses++;
            else lapseOnCurrentDay = true;
        }
        long current = lapseOnCurrentDay ? 0 : Math.max(0, lastCompleteDay - nextStart + 1);
        best = Math.max(best, current);
        return new StreakInfo((int) current, (int) best,
                totalDays == 0 ? 0 : (double) (totalDays - lapses) / totalDays,
                (int) (totalDays - lapses), (int) totalDays);
    }

    StreakInfo calculateWithSchedules(
            @NonNull HabitEntity habit,
            @NonNull List<HabitLogEntity> logs,
            @NonNull List<HabitScheduleEntity> schedules,
            @NonNull LocalDate referenceDate,
            boolean vacationMode) {
        long startDay = habit.startDateEpochDay;
        long referenceDay = referenceDate.toEpochDay();

        List<HabitScheduleEntity> ordered = new ArrayList<>(schedules);
        ordered.sort(Comparator.comparingLong(row -> row.effectiveFromEpochDay));
        Map<Long, HabitLogEntity> logsByDay = new HashMap<>();
        for (HabitLogEntity log : logs) {
            if (log.targetEpochDay > referenceDay) continue;
            startDay = Math.min(startDay, log.targetEpochDay);
            HabitLogEntity current = logsByDay.get(log.targetEpochDay);
            if (current == null || "completed".equals(log.status)) {
                logsByDay.put(log.targetEpochDay, log);
            }
        }
        if (startDay > referenceDay) return StreakInfo.empty();
        HabitScheduleEntity firstSchedule = ordered.get(0);

        List<StreakUnit> units = new ArrayList<>();
        for (long day = startDay; day <= referenceDay; day++) {
            HabitScheduleEntity schedule = scheduleForDay(ordered, day);
            if (schedule == null && startDay < habit.startDateEpochDay
                    && day < firstSchedule.effectiveFromEpochDay) {
                schedule = firstSchedule;
            }
            HabitLogEntity log = logsByDay.get(day);
            if (schedule == null && log == null) continue;
            if (schedule != null && ("weekly_target".equals(schedule.scheduleType)
                    || "monthly_target".equals(schedule.scheduleType))) {
                long periodStart = HabitScheduleEvaluator.periodStart(schedule, day);
                long periodEnd = HabitScheduleEvaluator.periodEnd(schedule, day);
                long scheduleStart = schedule == firstSchedule && startDay < habit.startDateEpochDay
                        ? startDay : schedule.effectiveFromEpochDay;
                long segmentStart = Math.max(periodStart, scheduleStart);
                long segmentEnd = schedule.effectiveToEpochDay == null
                        ? periodEnd : Math.min(periodEnd, schedule.effectiveToEpochDay);
                if (day != segmentStart) continue;
                int completions = countCompletions(logs, segmentStart, Math.min(segmentEnd, referenceDay));
                boolean complete = completions >= schedule.targetCount;
                boolean pending = !complete && referenceDay <= segmentEnd;
                units.add(new StreakUnit(segmentEnd, complete,
                        !complete && !pending && !vacationMode, pending || (!complete && vacationMode)));
            } else if (log != null || HabitScheduleEvaluator.isScheduled(schedule, day)) {
                boolean complete = log != null && "completed".equals(log.status);
                boolean pending = !complete && day == referenceDay &&
                        (log == null || "inProgress".equals(log.status) || vacationMode);
                boolean missed = !complete && !pending && !vacationMode;
                units.add(new StreakUnit(day, complete, missed, pending || vacationMode));
            }
        }

        int current = 0;
        for (int i = units.size() - 1; i >= 0; i--) {
            StreakUnit unit = units.get(i);
            if (unit.pending) continue;
            if (!unit.completed) break;
            current++;
        }
        int best = 0;
        int run = 0;
        int completed = 0;
        for (StreakUnit unit : units) {
            if (unit.completed) {
                completed++;
                run++;
                best = Math.max(best, run);
            } else if (!unit.pending) {
                run = 0;
            }
        }
        int scheduled = units.size();
        double rate = scheduled == 0 ? 0 : (double) completed / scheduled;
        return new StreakInfo(current, Math.max(best, current), rate, completed, scheduled);
    }

    @Nullable
    private static HabitScheduleEntity scheduleForDay(
            @NonNull List<HabitScheduleEntity> schedules, long epochDay) {
        for (int i = schedules.size() - 1; i >= 0; i--) {
            HabitScheduleEntity schedule = schedules.get(i);
            if (schedule.effectiveFromEpochDay <= epochDay
                    && (schedule.effectiveToEpochDay == null
                    || schedule.effectiveToEpochDay >= epochDay)) return schedule;
        }
        return null;
    }

    private static int countCompletions(
            @NonNull List<HabitLogEntity> logs, long startDay, long endDay) {
        int count = 0;
        for (HabitLogEntity log : logs) {
            if (log.targetEpochDay >= startDay && log.targetEpochDay <= endDay
                    && "completed".equals(log.status)) count++;
        }
        return count;
    }

    private static final class StreakUnit {
        final long endDay;
        final boolean completed;
        final boolean missed;
        final boolean pending;

        StreakUnit(long endDay, boolean completed, boolean missed, boolean pending) {
            this.endDay = endDay;
            this.completed = completed;
            this.missed = missed;
            this.pending = pending;
        }
    }

    @NonNull
    public StreakInfo calculate(
            @NonNull HabitEntity habit,
            @NonNull List<HabitLogEntity> logs,
            @Nullable LocalDate referenceDate,
            boolean isVacationModeActive) {
        if (logs.isEmpty()) {
            return StreakInfo.empty();
        }

        LocalDate normalizedRefDate = referenceDate != null
                ? referenceDate
                : LocalDate.now(clock);

        // Map logs by LocalDate; if multiple logs exist on the same day, prefer "completed".
        Map<LocalDate, HabitLogEntity> logMap = new HashMap<>();
        for (HabitLogEntity log : logs) {
            LocalDate date = LocalDate.ofEpochDay(log.targetEpochDay);
            if (!logMap.containsKey(date) || "completed".equals(log.status)) {
                logMap.put(date, log);
            }
        }

        LocalDate createdAtDate = LocalDate.ofEpochDay(habit.startDateEpochDay);
        LocalDate earliestLogDate = createdAtDate;
        for (LocalDate date : logMap.keySet()) {
            if (date.isBefore(earliestLogDate)) {
                earliestLogDate = date;
            }
        }
        LocalDate startDate = earliestLogDate;

        if (startDate.isAfter(normalizedRefDate)) {
            return StreakInfo.empty();
        }

        // Determine current streak
        int currentStreak = 0;
        LocalDate checkDate = normalizedRefDate;

        HabitLogEntity todayLog = logMap.get(normalizedRefDate);
        boolean isTodayCompleted = todayLog != null && "completed".equals(todayLog.status);
        boolean isTodayProtected = (todayLog != null && (todayLog.isFrozen || "skipped".equals(todayLog.status)))
                || isVacationModeActive;

        if (!isTodayCompleted && !isTodayProtected) {
            checkDate = normalizedRefDate.minusDays(1);
        }

        while (!checkDate.isBefore(startDate)) {
            if (isScheduledDay(habit, checkDate)) {
                HabitLogEntity log = logMap.get(checkDate);
                if (log != null && "completed".equals(log.status)) {
                    currentStreak++;
                } else if ((log != null && (log.isFrozen || "skipped".equals(log.status)))
                        || isVacationModeActive) {
                    // Protected day preserves streak count without incrementing or breaking
                } else {
                    break;
                }
            }
            checkDate = checkDate.minusDays(1);
        }

        // Calculate best streak and completion stats chronologically
        int bestStreak = 0;
        int tempStreak = 0;
        int totalCompleted = 0;
        int totalScheduled = 0;

        LocalDate curr = startDate;
        while (!curr.isAfter(normalizedRefDate)) {
            if (isScheduledDay(habit, curr)) {
                totalScheduled++;
                HabitLogEntity log = logMap.get(curr);
                if (log != null && "completed".equals(log.status)) {
                    totalCompleted++;
                    tempStreak++;
                    bestStreak = Math.max(bestStreak, tempStreak);
                } else if ((log != null && (log.isFrozen || "skipped".equals(log.status)))
                        || isVacationModeActive) {
                    // Protected day: streak preserved
                } else {
                    tempStreak = 0;
                }
            }
            curr = curr.plusDays(1);
        }

        bestStreak = Math.max(bestStreak, currentStreak);
        double completionRate = totalScheduled > 0
                ? ((double) totalCompleted / (double) totalScheduled)
                : 0.0;
        if (completionRate > 1.0) {
            completionRate = 1.0;
        }

        return new StreakInfo(
                currentStreak,
                bestStreak,
                completionRate,
                totalCompleted,
                totalScheduled
        );
    }

    private boolean isScheduledDay(@NonNull HabitEntity habit, @NonNull LocalDate date) {
        // Matches Dart's CalculateStreakUseCase._isScheduledDay (daily/weekly/monthly all return true)
        switch (habit.frequency) {
            case "daily":
            case "weekly":
            case "monthly":
            default:
                return true;
        }
    }

    @NonNull
    public LocalDate toLocalDate(long epochMillis) {
        return Instant.ofEpochMilli(epochMillis).atZone(clock.getZone()).toLocalDate();
    }
}
