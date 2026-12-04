package com.habittracker.app.data.db;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import java.util.List;

@Dao
public interface HabitScheduleDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void upsert(HabitScheduleEntity schedule);

    @Query("SELECT * FROM habit_schedules WHERE habit_id = :habitId "
            + "AND effective_from_epoch_day <= :epochDay "
            + "AND (effective_to_epoch_day IS NULL OR effective_to_epoch_day >= :epochDay) "
            + "ORDER BY effective_from_epoch_day DESC LIMIT 1")
    HabitScheduleEntity getForDate(String habitId, long epochDay);

    @Query("SELECT * FROM habit_schedules WHERE habit_id = :habitId "
            + "ORDER BY effective_from_epoch_day DESC")
    List<HabitScheduleEntity> getForHabit(String habitId);

    @Query("UPDATE habit_schedules SET effective_to_epoch_day = :effectiveTo "
            + "WHERE habit_id = :habitId AND effective_from_epoch_day < :effectiveFrom "
            + "AND (effective_to_epoch_day IS NULL OR effective_to_epoch_day >= :effectiveFrom)")
    int closeSchedulesAt(String habitId, long effectiveFrom, long effectiveTo);

    @Query("DELETE FROM habit_schedules WHERE habit_id = :habitId "
            + "AND effective_from_epoch_day >= :effectiveFrom")
    int deleteSchedulesFrom(String habitId, long effectiveFrom);
}
