package com.habittracker.app.domain;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.habittracker.app.data.db.HabitEntity;
import com.habittracker.app.data.db.HabitLogEntity;
import com.habittracker.app.data.db.HabitRepository;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

/**
 * Pure Java evaluator and persistence coordinator for logging habit progress.
 * Matches Dart's LogHabitProgressUseCase.
 */
public class HabitProgressEvaluator {

    private final Clock clock;

    public HabitProgressEvaluator() {
        this(Clock.systemDefaultZone());
    }

    public HabitProgressEvaluator(@NonNull Clock clock) {
        this.clock = clock;
    }

    @NonNull
    public HabitLogEntity logProgress(
            @NonNull HabitRepository repository,
            @NonNull String habitId,
            @Nullable Long targetDateMillis,
            @Nullable Integer value,
            @Nullable Integer valueDelta,
            @Nullable String status,
            @Nullable Boolean isFrozen,
            @Nullable String logId) {
        HabitEntity habit = repository.getHabit(habitId);
        if (habit == null) {
            throw new IllegalArgumentException("Habit with id \"" + habitId + "\" not found");
        }

        ZoneId zone = clock.getZone();
        LocalDate date = targetDateMillis != null
                ? Instant.ofEpochMilli(targetDateMillis).atZone(zone).toLocalDate()
                : LocalDate.now(clock);
        if ("avoid".equals(habit.trackingMode)) {
            if (!"relapsed".equals(status)) {
                throw new IllegalArgumentException("Only lapses are logged for an avoid habit");
            }
            if (date.toEpochDay() < habit.startDateEpochDay || date.isAfter(LocalDate.now(clock))) {
                throw new IllegalArgumentException("Choose a date since this habit started");
            }
        }

        long startMillis = date.atStartOfDay(zone).toInstant().toEpochMilli();
        long endMillis = date.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli() - 1;

        List<HabitLogEntity> existingLogs = repository.getLogsForHabitAndDateRange(
                habitId, startMillis, endMillis);
        HabitLogEntity existingLog = existingLogs.isEmpty() ? null : existingLogs.get(0);

        int newCurrentValue;
        if (value != null) {
            if (value < 0) {
                throw new IllegalArgumentException("Progress value cannot be negative");
            }
            newCurrentValue = value;
        } else if (valueDelta != null) {
            int current = existingLog != null ? existingLog.currentValue : 0;
            long next = (long) current + valueDelta;
            if (next < 0 || next > Integer.MAX_VALUE) {
                throw new IllegalArgumentException("Progress value is out of range");
            }
            newCurrentValue = (int) next;
        } else if ("completed".equals(status) && "boolean".equals(habit.habitType)) {
            newCurrentValue = habit.targetCount;
        } else {
            newCurrentValue = existingLog != null ? existingLog.currentValue : 0;
        }

        String evaluatedStatus;
        if (status != null) {
            evaluatedStatus = status;
        } else {
            if (("custom".equals(habit.trackingMode) && !habit.hasDailyGoal)
                    || newCurrentValue >= habit.targetCount) {
                evaluatedStatus = "completed";
            } else if (newCurrentValue > 0) {
                evaluatedStatus = "inProgress";
            } else {
                evaluatedStatus = "failed";
            }
        }

        String resolvedId = logId != null
                ? logId
                : (existingLog != null
                ? existingLog.id
                : String.valueOf(clock.millis() * 1000L));
        boolean resolvedFrozen = isFrozen != null
                ? isFrozen
                : (existingLog != null && existingLog.isFrozen);

        HabitLogEntity toSave = new HabitLogEntity(
                resolvedId,
                habitId,
                startMillis,
                evaluatedStatus,
                newCurrentValue,
                resolvedFrozen
        );
        repository.saveHabitLog(toSave);
        return toSave;
    }
}
