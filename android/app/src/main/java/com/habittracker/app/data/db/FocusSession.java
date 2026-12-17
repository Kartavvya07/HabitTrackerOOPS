package com.habittracker.app.data.db;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "focus_sessions")
public class FocusSession {
    @PrimaryKey
    @NonNull public String id = "";
    @NonNull public String mode = "";
    @NonNull public String label = "";
    public long seconds;
    public long ended;
}
