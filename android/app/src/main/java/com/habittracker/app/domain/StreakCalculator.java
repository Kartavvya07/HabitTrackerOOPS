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
import java.util.HashMap;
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
        return calculate(habit, logs, refDate, isVacationModeActive);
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
            LocalDate date = toLocalDate(log.targetDateMillis);
            if (!logMap.containsKey(date) || "completed".equals(log.status)) {
                logMap.put(date, log);
            }
        }

        LocalDate createdAtDate = toLocalDate(habit.createdAtMillis);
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
