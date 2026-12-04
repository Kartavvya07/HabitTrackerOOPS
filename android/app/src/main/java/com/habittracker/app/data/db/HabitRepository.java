package com.habittracker.app.data.db;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.Collections;
import java.util.List;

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
    @Nullable
    private TableChangeListener changeListener;

    public HabitRepository(@NonNull AppDatabase database) {
        this.database = database;
        this.habitDao = database.habitDao();
        this.habitLogDao = database.habitLogDao();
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
        habitLogDao.upsertLog(log);
        notifyChange("logs");
    }

    public void saveHabitLogs(@NonNull List<HabitLogEntity> logs) {
        if (logs.isEmpty()) return;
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
        if (habitIds != null && !habitIds.isEmpty()) {
            return habitLogDao.getLogsForDateRangeAndHabits(startMillis, endMillis, habitIds);
        }
        return habitLogDao.getLogsForDateRange(startMillis, endMillis);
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
        return habitLogDao.getLogsForHabitAndDateRange(habitId, startMillis, endMillis);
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
}
