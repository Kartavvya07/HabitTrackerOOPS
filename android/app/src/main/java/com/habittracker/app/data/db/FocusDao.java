package com.habittracker.app.data.db;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import java.util.List;

@Dao
public interface FocusDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void save(FocusPreset preset);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void save(FocusSession session);

    @Query("SELECT * FROM focus_presets ORDER BY minutes, rest")
    List<FocusPreset> presets();

    @Query("DELETE FROM focus_presets WHERE id = :id")
    void remove(String id);

    @Query("SELECT * FROM focus_sessions ORDER BY ended DESC")
    List<FocusSession> history();
}
