package com.habittracker.app.data.db;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

@Dao
public interface HabitDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertHabit(HabitEntity habit);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertHabits(List<HabitEntity> habits);

    @Update
    int updateHabit(HabitEntity habit);

    @Query("DELETE FROM habits WHERE id = :id")
    int deleteHabit(String id);

    @Query("UPDATE habits SET is_archived = 1, updated_at = :updatedAtMillis WHERE id = :id")
    int archiveHabit(String id, long updatedAtMillis);

    @Query("UPDATE habits SET is_archived = 0, updated_at = :updatedAtMillis WHERE id = :id")
    int restoreHabit(String id, long updatedAtMillis);

    @Query("SELECT * FROM habits WHERE id = :id LIMIT 1")
    HabitEntity getHabitById(String id);

    @Query("SELECT * FROM habits ORDER BY created_at DESC")
    List<HabitEntity> getAllHabits();

    @Query("SELECT * FROM habits WHERE is_archived = 0 ORDER BY created_at DESC")
    List<HabitEntity> getActiveHabits();

    @Query("SELECT * FROM habits WHERE is_archived = 1 ORDER BY created_at DESC")
    List<HabitEntity> getArchivedHabits();
}
