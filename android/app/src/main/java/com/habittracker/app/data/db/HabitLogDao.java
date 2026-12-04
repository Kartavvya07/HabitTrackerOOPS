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

    @Query("SELECT * FROM habit_logs WHERE target_date BETWEEN :startMillis AND :endMillis")
    List<HabitLogEntity> getLogsForDateRange(long startMillis, long endMillis);

    @Query("SELECT * FROM habit_logs WHERE target_date BETWEEN :startMillis AND :endMillis AND habit_id IN (:habitIds)")
    List<HabitLogEntity> getLogsForDateRangeAndHabits(long startMillis, long endMillis, List<String> habitIds);

    @Query("SELECT * FROM habit_logs WHERE habit_id IN (:habitIds)")
    List<HabitLogEntity> getLogsForHabits(List<String> habitIds);

    @Query("SELECT * FROM habit_logs WHERE habit_id = :habitId AND target_date BETWEEN :startMillis AND :endMillis")
    List<HabitLogEntity> getLogsForHabitAndDateRange(String habitId, long startMillis, long endMillis);

    @Query("SELECT * FROM habit_logs")
    List<HabitLogEntity> getAllLogs();

    @Query("DELETE FROM habit_logs WHERE id = :id")
    int deleteLog(String id);
}
