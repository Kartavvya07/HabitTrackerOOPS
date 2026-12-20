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
import java.util.HashSet;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Pure Java calculator for daily habit completion statistics.
 * Pure Java daily completion stats calculator.
 */
public class DailyCompletionCalculator {

    private final Clock clock;

    public DailyCompletionCalculator() {
        this(Clock.systemDefaultZone());
    }

    public DailyCompletionCalculator(@NonNull Clock clock) {
        this.clock = clock;
    }

    @NonNull
    public DailyCompletionStats execute(
            @NonNull HabitRepository repository,
            @Nullable Long targetDateMillis) {
        ZoneId zone = clock.getZone();
        LocalDate date = targetDateMillis != null
                ? Instant.ofEpochMilli(targetDateMillis).atZone(zone).toLocalDate()
                : LocalDate.now(clock);

        long startMillis = date.atStartOfDay(zone).toInstant().toEpochMilli();
        long endMillis = date.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli() - 1;

        List<HabitEntity> activeHabits = repository.getActiveHabits();
        List<HabitEntity> scheduledHabits = new ArrayList<>();
        long epochDay = date.toEpochDay();
        List<HabitLogEntity> logs = repository.getLogsForDateRange(startMillis, endMillis, null);
        Set<String> recordedHabits = new HashSet<>();
        for (HabitLogEntity log : logs) recordedHabits.add(log.habitId);
        for (HabitEntity habit : activeHabits) {
            if (recordedHabits.contains(habit.id)) {
                scheduledHabits.add(habit);
                continue;
            }
            if (habit.startDateEpochDay > epochDay) continue;
            HabitScheduleEntity schedule = repository.getScheduleForDate(habit.id, epochDay);
            if (schedule == null || HabitScheduleEvaluator.isScheduled(schedule, epochDay)) {
                scheduledHabits.add(habit);
            }
        }
        return calculate(scheduledHabits, logs, date);
    }

    @NonNull
    public DailyCompletionStats calculate(
            @NonNull List<HabitEntity> habits,
            @NonNull List<HabitLogEntity> logsForDate,
            @Nullable LocalDate targetDate) {
        ZoneId zone = clock.getZone();
        LocalDate date = targetDate != null ? targetDate : LocalDate.now(clock);
        long normalizedDateMillis = date.atStartOfDay(zone).toInstant().toEpochMilli();

        int totalCount = 0;
        for (HabitEntity habit : habits) {
            if (!habit.isArchived) {
                totalCount++;
            }
        }

        if (totalCount == 0) {
            return new DailyCompletionStats(normalizedDateMillis, 0, 0, 0.0, false);
        }

        Set<String> completedHabitIds = new HashSet<>();
        Set<String> lapseHabitIds = new HashSet<>();
        for (HabitLogEntity log : logsForDate) {
            if ("completed".equals(log.status)) {
                completedHabitIds.add(log.habitId);
            }
            if ("relapsed".equals(log.status)) lapseHabitIds.add(log.habitId);
        }

        int completedCount = 0;
        for (HabitEntity habit : habits) {
            boolean complete = "avoid".equals(habit.trackingMode)
                    ? date.toEpochDay() >= habit.startDateEpochDay && date.isBefore(LocalDate.now(clock))
                        && !lapseHabitIds.contains(habit.id)
                    : completedHabitIds.contains(habit.id);
            if (!habit.isArchived && complete) {
                completedCount++;
            }
        }

        double percentage = (double) completedCount / (double) totalCount;
        boolean isFullyCompleted = completedCount == totalCount;

        return new DailyCompletionStats(
                normalizedDateMillis,
                totalCount,
                completedCount,
                percentage,
                isFullyCompleted
        );
    }
}
