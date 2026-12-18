package com.habittracker.app.domain;

import androidx.annotation.NonNull;

import com.habittracker.app.data.db.HabitLogEntity;
import com.habittracker.app.data.db.HabitScheduleEntity;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

/** Pure Java schedule rules using the user's current local calendar date. */
public final class HabitScheduleEvaluator {

    private HabitScheduleEvaluator() {}

    public static boolean isScheduled(@NonNull HabitScheduleEntity schedule, long epochDay) {
        LocalDate date = LocalDate.ofEpochDay(epochDay);
        switch (schedule.scheduleType) {
            case "daily":
            case "weekly_target":
            case "monthly_target":
                return true;
            case "selected_weekdays":
                int bit = 1 << (date.getDayOfWeek().getValue() - 1);
                return (schedule.weekdaysMask & bit) != 0;
            case "every_n_days":
                return schedule.intervalDays > 0
                        && Math.floorMod(epochDay - schedule.effectiveFromEpochDay,
                        schedule.intervalDays) == 0;
            default:
                return false;
        }
    }

    public static long periodStart(@NonNull HabitScheduleEntity schedule, long epochDay) {
        LocalDate date = LocalDate.ofEpochDay(epochDay);
        if ("weekly_target".equals(schedule.scheduleType)) {
            return date.with(DayOfWeek.MONDAY).toEpochDay();
        }
        if ("monthly_target".equals(schedule.scheduleType)) {
            return date.withDayOfMonth(1).toEpochDay();
        }
        return epochDay;
    }

    public static long periodEnd(@NonNull HabitScheduleEntity schedule, long epochDay) {
        LocalDate date = LocalDate.ofEpochDay(epochDay);
        if ("weekly_target".equals(schedule.scheduleType)) {
            return date.with(DayOfWeek.SUNDAY).toEpochDay();
        }
        if ("monthly_target".equals(schedule.scheduleType)) {
            return date.withDayOfMonth(date.lengthOfMonth()).toEpochDay();
        }
        return epochDay;
    }

    @NonNull
    public static String periodStatus(
            @NonNull HabitScheduleEntity schedule,
            @NonNull List<HabitLogEntity> logs,
            long epochDay,
            long todayEpochDay) {
        long start = periodStart(schedule, epochDay);
        long end = periodEnd(schedule, epochDay);
        int completed = 0;
        for (HabitLogEntity log : logs) {
            if (log.targetEpochDay >= start && log.targetEpochDay <= end
                    && "completed".equals(log.status)) {
                completed++;
            }
        }
        if (completed >= schedule.targetCount) return "met";
        if (todayEpochDay > end) return "missed";
        return "inProgress";
    }
}
