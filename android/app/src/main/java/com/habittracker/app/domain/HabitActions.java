package com.habittracker.app.domain;

import android.content.Context;

import com.habittracker.app.data.db.HabitEntity;
import com.habittracker.app.data.db.HabitLogEntity;
import com.habittracker.app.data.db.HabitRepository;
import com.habittracker.app.data.db.HabitScheduleEntity;
import com.habittracker.app.data.db.SettingsRepository;
import com.habittracker.app.reminders.ReminderScheduler;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Set;

public final class HabitActions {
    private final HabitRepository habits;
    private final SettingsRepository settings;
    private final ReminderScheduler reminders;
    private final HabitProgressEvaluator progress = new HabitProgressEvaluator();

    public HabitActions(Context context, HabitRepository habits, SettingsRepository settings) {
        this.habits = habits;
        this.settings = settings;
        this.reminders = new ReminderScheduler(context);
    }

    public static long millis(LocalDate date) {
        return date.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli();
    }

    public static HabitScheduleEntity fallbackSchedule(HabitEntity habit) {
        String type = switch (habit.frequency) {
            case "weekly" -> "weekly_target";
            case "monthly" -> "monthly_target";
            default -> "daily";
        };
        return new HabitScheduleEntity("legacy-" + habit.id, habit.id, type, 1, 1, 0,
                habit.startDateEpochDay, null);
    }

    public HabitScheduleEntity schedule(HabitEntity habit, LocalDate date) {
        var current = habits.getScheduleForDate(habit.id, date.toEpochDay());
        return current == null && habits.getSchedulesForHabit(habit.id).isEmpty()
                ? fallbackSchedule(habit) : current;
    }

    public void save(HabitEntity habit, HabitScheduleEntity schedule, boolean editing) {
        if (schedule != null) {
            if (!habit.id.equals(schedule.habitId)) {
                throw new HabitValidationException("Choose a valid schedule start date");
            }
            if (schedule.targetCount < 1 || schedule.intervalDays < 1 ||
                    ("selected_weekdays".equals(schedule.scheduleType) && schedule.weekdaysMask == 0)) {
                throw new HabitValidationException("Enter a valid schedule target, interval or weekdays");
            }
        }
        habits.runInTransaction(() -> {
            if (editing) habits.updateHabit(habit);
            else habits.createHabit(habit);
            if (schedule != null) habits.saveSchedule(schedule);
        });
        if (editing) reminders.cancelHabitReminder(habit.id);
        if (habit.isReminderEnabled && !habit.isArchived) reminders.scheduleForHabit(habit, settings);
    }

    public void archive(HabitEntity habit) {
        habits.archiveHabit(habit.id, System.currentTimeMillis());
        reminders.cancelHabitReminder(habit.id);
    }

    public void restore(HabitEntity habit) {
        habits.restoreHabit(habit.id, System.currentTimeMillis());
        var restored = habits.getHabit(habit.id);
        if (restored != null && restored.isReminderEnabled) reminders.scheduleForHabit(restored, settings);
    }

    public void delete(HabitEntity habit) {
        habits.deleteHabit(habit.id);
        reminders.cancelHabitReminder(habit.id);
    }

    public void vacation(boolean enabled) {
        settings.setVacationModeEnabled(enabled);
        reminders.reconcileReminders(habits, settings);
    }

    public void progress(HabitEntity habit, LocalDate date, Integer value, Integer delta, String status) {
        requireEditableDate(date);
        habits.runInTransaction(() -> {
            long day = date.toEpochDay();
            var existing = habits.getLogForHabitAndDate(habit.id, day);
            String id = existing == null ? habit.id + "-" + day : existing.id;
            progress.logProgress(habits, habit.id, millis(date), value, delta, status, null, id);
        });
    }

    public void correct(HabitEntity habit, LocalDate date, int value, String status) {
        requireEditableDate(date);
        if (value < 0 || !Set.of("completed", "inProgress", "failed", "skipped").contains(status)) {
            throw new HabitValidationException("Enter valid progress for this date");
        }
        long day = date.toEpochDay();
        habits.runInTransaction(() -> {
            var existing = habits.getLogForHabitAndDate(habit.id, day);
            var schedule = schedule(habit, date);
            if (existing == null && (schedule == null || !HabitScheduleEvaluator.isScheduled(schedule, day))) {
                throw new HabitValidationException("Habit is not scheduled on this date");
            }
            String id = existing == null ? habit.id + "-" + day : existing.id;
            habits.updateProgressForDate(new HabitLogEntity(id, habit.id, millis(date), status,
                    value, existing != null && existing.isFrozen, day,
                    existing == null ? null : existing.completedAtMillis));
        });
    }

    public void remove(HabitEntity habit, LocalDate date) {
        requireEditableDate(date);
        habits.deleteProgressForDate(habit.id, date.toEpochDay());
    }

    private static void requireEditableDate(LocalDate date) {
        if (date.isAfter(LocalDate.now())) throw new HabitValidationException("Future dates cannot be edited");
    }
}
