package com.habittracker.app.data.db;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.Collections;
import java.util.List;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;

/**
 * Native Java repository wrapping Room DAOs for habits and habit logs.
 */
public class HabitRepository {

    public interface TableChangeListener {
        void onTableChanged(@NonNull String tableName);
    }

    private final AppDatabase database;
    private final HabitDao habitDao;
    private final HabitLogDao habitLogDao;
    private final HabitScheduleDao habitScheduleDao;
    @Nullable
    private TableChangeListener changeListener;

    public HabitRepository(@NonNull AppDatabase database) {
        this.database = database;
        this.habitDao = database.habitDao();
        this.habitLogDao = database.habitLogDao();
        this.habitScheduleDao = database.habitScheduleDao();
    }

    public void setChangeListener(@Nullable TableChangeListener listener) {
        this.changeListener = listener;
    }

    private void notifyChange(@NonNull String table) {
        TableChangeListener listener = this.changeListener;
        if (listener != null) {
            listener.onTableChanged(table);
        }
    }

    public void createHabit(@NonNull HabitEntity habit) {
        habitDao.insertHabit(habit);
        notifyChange("habits");
    }

    public void updateHabit(@NonNull HabitEntity habit) {
        habitDao.updateHabit(habit);
        notifyChange("habits");
    }

    public void archiveHabit(@NonNull String id, long updatedAtMillis) {
        habitDao.archiveHabit(id, updatedAtMillis);
        notifyChange("habits");
    }

    public void restoreHabit(@NonNull String id, long updatedAtMillis) {
        habitDao.restoreHabit(id, updatedAtMillis);
        notifyChange("habits");
    }

    public void deleteHabit(@NonNull String id) {
        habitDao.deleteHabit(id);
        notifyChange("habits");
        notifyChange("logs");
    }

    @Nullable
    public HabitEntity getHabit(@NonNull String id) {
        return habitDao.getHabitById(id);
    }

    @NonNull
    public List<HabitEntity> getAllHabits() {
        return habitDao.getAllHabits();
    }

    @NonNull
    public List<HabitEntity> getActiveHabits() {
        return habitDao.getActiveHabits();
    }

    @NonNull
    public List<HabitEntity> getArchivedHabits() {
        return habitDao.getArchivedHabits();
    }

    public void saveHabitLog(@NonNull HabitLogEntity log) {
        HabitLogEntity previous = habitLogDao.getLogById(log.id);
        if (log.targetEpochDay != LocalDate.now().toEpochDay()) {
            log.completedAtMillis = null;
        } else if (previous != null) {
            log.completedAtMillis = previous.completedAtMillis;
        } else if ("completed".equals(log.status)
                && log.targetEpochDay == LocalDate.now().toEpochDay()) {
            log.completedAtMillis = System.currentTimeMillis();
        } else {
            log.completedAtMillis = null;
        }
        habitLogDao.upsertLog(log);
        notifyChange("logs");
    }

    public void saveHabitLogs(@NonNull List<HabitLogEntity> logs) {
        if (logs.isEmpty()) return;
        for (HabitLogEntity log : logs) {
            HabitLogEntity previous = habitLogDao.getLogById(log.id);
            if (log.targetEpochDay != LocalDate.now().toEpochDay()) {
                log.completedAtMillis = null;
            } else if (previous != null) {
                log.completedAtMillis = previous.completedAtMillis;
            } else if ("completed".equals(log.status)
                    && log.targetEpochDay == LocalDate.now().toEpochDay()) {
                log.completedAtMillis = System.currentTimeMillis();
            } else {
                log.completedAtMillis = null;
            }
        }
        habitLogDao.upsertLogs(logs);
        notifyChange("logs");
    }

    @Nullable
    public HabitLogEntity getHabitLog(@NonNull String id) {
        return habitLogDao.getLogById(id);
    }

    @NonNull
    public List<HabitLogEntity> getLogsForHabit(@NonNull String habitId) {
        return habitLogDao.getLogsForHabit(habitId);
    }

    @NonNull
    public List<HabitLogEntity> getLogsForDateRange(
            long startMillis,
            long endMillis,
            @Nullable List<String> habitIds) {
        ZoneId zone = ZoneId.systemDefault();
        long startEpochDay = Instant.ofEpochMilli(startMillis).atZone(zone).toLocalDate().toEpochDay();
        long endEpochDay = Instant.ofEpochMilli(endMillis).atZone(zone).toLocalDate().toEpochDay();
        if (habitIds != null && !habitIds.isEmpty()) {
            return habitLogDao.getLogsForDateRangeAndHabits(startEpochDay, endEpochDay, habitIds);
        }
        return habitLogDao.getLogsForDateRange(startEpochDay, endEpochDay);
    }

    @NonNull
    public List<HabitLogEntity> getLogsForHabits(@NonNull List<String> habitIds) {
        if (habitIds.isEmpty()) {
            return Collections.emptyList();
        }
        return habitLogDao.getLogsForHabits(habitIds);
    }

    @NonNull
    public List<HabitLogEntity> getLogsForHabitAndDateRange(
            @NonNull String habitId,
            long startMillis,
            long endMillis) {
        ZoneId zone = ZoneId.systemDefault();
        long startEpochDay = Instant.ofEpochMilli(startMillis).atZone(zone).toLocalDate().toEpochDay();
        long endEpochDay = Instant.ofEpochMilli(endMillis).atZone(zone).toLocalDate().toEpochDay();
        return habitLogDao.getLogsForHabitAndDateRange(habitId, startEpochDay, endEpochDay);
    }

    @NonNull
    public List<HabitLogEntity> getAllLogs() {
        return habitLogDao.getAllLogs();
    }

    public void deleteHabitLog(@NonNull String id) {
        habitLogDao.deleteLog(id);
        notifyChange("logs");
    }

    public void runInTransaction(@NonNull Runnable action) {
        database.runInTransaction(action);
    }

    @Nullable
    public HabitScheduleEntity getScheduleForDate(@NonNull String habitId, long epochDay) {
        return habitScheduleDao.getForDate(habitId, epochDay);
    }

    @NonNull
    public List<HabitScheduleEntity> getSchedulesForHabit(@NonNull String habitId) {
        return habitScheduleDao.getForHabit(habitId);
    }

    public void saveSchedule(@NonNull HabitScheduleEntity schedule) {
        database.runInTransaction(() -> {
            habitScheduleDao.closeSchedulesAt(
                    schedule.habitId,
                    schedule.effectiveFromEpochDay,
                    schedule.effectiveFromEpochDay - 1);
            habitScheduleDao.deleteSchedulesFrom(
                    schedule.habitId, schedule.effectiveFromEpochDay);
            habitScheduleDao.upsert(schedule);
        });
        notifyChange("schedules");
    }

    public void updateProgressForDate(@NonNull HabitLogEntity log) {
        saveHabitLog(log);
    }

    @Nullable
    public HabitLogEntity getLogForHabitAndDate(@NonNull String habitId, long epochDay) {
        return habitLogDao.getLogForHabitAndDate(habitId, epochDay);
    }

    public void deleteProgressForDate(@NonNull String habitId, long epochDay) {
        habitLogDao.deleteLogForHabitAndDate(habitId, epochDay);
        notifyChange("logs");
    }
}
