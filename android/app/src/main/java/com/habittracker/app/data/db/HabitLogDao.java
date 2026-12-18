package com.habittracker.app.data.db;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import java.util.List;

@Dao
public interface HabitLogDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void upsertLog(HabitLogEntity log);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void upsertLogs(List<HabitLogEntity> logs);

    @Query("SELECT * FROM habit_logs WHERE id = :id LIMIT 1")
    HabitLogEntity getLogById(String id);

    @Query("SELECT * FROM habit_logs WHERE habit_id = :habitId")
    List<HabitLogEntity> getLogsForHabit(String habitId);

    @Query("SELECT * FROM habit_logs WHERE target_epoch_day BETWEEN :startEpochDay AND :endEpochDay")
    List<HabitLogEntity> getLogsForDateRange(long startEpochDay, long endEpochDay);

    @Query("SELECT * FROM habit_logs WHERE target_epoch_day BETWEEN :startEpochDay AND :endEpochDay AND habit_id IN (:habitIds)")
    List<HabitLogEntity> getLogsForDateRangeAndHabits(long startEpochDay, long endEpochDay, List<String> habitIds);

    @Query("SELECT * FROM habit_logs WHERE habit_id IN (:habitIds)")
    List<HabitLogEntity> getLogsForHabits(List<String> habitIds);

    @Query("SELECT * FROM habit_logs WHERE habit_id = :habitId AND target_epoch_day BETWEEN :startEpochDay AND :endEpochDay")
    List<HabitLogEntity> getLogsForHabitAndDateRange(String habitId, long startEpochDay, long endEpochDay);

    @Query("SELECT * FROM habit_logs WHERE habit_id = :habitId AND target_epoch_day = :epochDay LIMIT 1")
    HabitLogEntity getLogForHabitAndDate(String habitId, long epochDay);

    @Query("DELETE FROM habit_logs WHERE habit_id = :habitId AND target_epoch_day = :epochDay")
    int deleteLogForHabitAndDate(String habitId, long epochDay);

    @Query("SELECT * FROM habit_logs")
    List<HabitLogEntity> getAllLogs();

    @Query("DELETE FROM habit_logs WHERE id = :id")
    int deleteLog(String id);
}
