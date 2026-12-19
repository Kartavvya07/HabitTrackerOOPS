package com.habittracker.fx.data;

import com.habittracker.fx.model.Habit;
import com.habittracker.fx.model.HabitLog;
import com.habittracker.fx.model.HabitSchedule;
import com.habittracker.fx.model.StreakStats;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Pure Java schedule evaluator and streak calculator for JavaFX views. */
public final class StreakService {
    private StreakService() {}

    public static HabitSchedule fallbackSchedule(Habit habit) {
        String type = switch (habit.frequency) {
            case "weekly" -> "weekly_target";
            case "monthly" -> "monthly_target";
            default -> "daily";
        };
        return new HabitSchedule("default-" + habit.id, habit.id, type, 1, 1, 0,
                habit.startDateEpochDay, null);
    }

    public static boolean isScheduled(HabitSchedule schedule, LocalDate date) {
        if (schedule == null) return true;
        long day = date.toEpochDay();
        if (day < schedule.effectiveFromEpochDay) return false;
        if (schedule.effectiveToEpochDay != null && day > schedule.effectiveToEpochDay) return false;
        return switch (schedule.scheduleType) {
            case "every_n_days" -> (day - schedule.effectiveFromEpochDay) % Math.max(1, schedule.intervalDays) == 0;
            case "selected_weekdays" -> {
                DayOfWeek dow = date.getDayOfWeek();
                int bit = 1 << (dow.getValue() - 1);
                yield (schedule.weekdaysMask & bit) != 0;
            }
            default -> true;
        };
    }

    public static String describeSchedule(HabitSchedule schedule) {
        if (schedule == null) return "Daily";
        return switch (schedule.scheduleType) {
            case "weekly_target" -> schedule.targetCount + "x / week";
            case "monthly_target" -> schedule.targetCount + "x / month";
            case "every_n_days" -> "Every " + schedule.intervalDays + " days";
            case "selected_weekdays" -> "Selected days";
            default -> "Daily";
        };
    }

    public static StreakStats calculate(Habit habit, List<HabitLog> logs, List<HabitSchedule> schedules,
                                        LocalDate asOf, boolean vacationMode) {
        Map<Long, HabitLog> byDay = new HashMap<>();
        int completedDays = 0;
        for (HabitLog log : logs) {
            byDay.put(log.targetEpochDay, log);
            if (log.isCompleted()) completedDays++;
        }

        LocalDate start = LocalDate.ofEpochDay(habit.startDateEpochDay);
        if (asOf.isBefore(start)) return new StreakStats(0, 0, completedDays);

        List<HabitSchedule> sortedSchedules = schedules.stream()
                .sorted(Comparator.comparingLong(s -> s.effectiveFromEpochDay))
                .toList();

        int run = 0;
        int best = 0;
        int current = 0;
        for (LocalDate day = start; !day.isAfter(asOf); day = day.plusDays(1)) {
            HabitSchedule rule = scheduleForDay(sortedSchedules, habit, day);
            if (!isScheduled(rule, day)) continue;
            HabitLog log = byDay.get(day.toEpochDay());
            boolean done = log != null && (log.isCompleted() || (habit.isAvoid() && !"failed".equals(log.status)));
            boolean avoidedClean = habit.isAvoid() && (log == null || !"failed".equals(log.status));
            boolean frozen = vacationMode || (log != null && log.frozen);

            if (done || avoidedClean) {
                run++;
                best = Math.max(best, run);
            } else if (!frozen) {
                if (!day.equals(asOf)) run = 0;
            }
            if (day.equals(asOf)) current = run;
        }
        return new StreakStats(current, best, completedDays);
    }

    private static HabitSchedule scheduleForDay(List<HabitSchedule> schedules, Habit habit, LocalDate date) {
        long day = date.toEpochDay();
        for (int i = schedules.size() - 1; i >= 0; i--) {
            HabitSchedule s = schedules.get(i);
            if (s.effectiveFromEpochDay <= day
                    && (s.effectiveToEpochDay == null || s.effectiveToEpochDay >= day)) {
                return s;
            }
        }
        return fallbackSchedule(habit);
    }

    public static long epochMillis(LocalDate date) {
        return date.atStartOfDay(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli();
    }
}
