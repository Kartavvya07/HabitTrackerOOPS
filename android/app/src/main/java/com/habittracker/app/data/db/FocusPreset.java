package com.habittracker.app.data.db;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "focus_presets")
public class FocusPreset {
    @PrimaryKey
    @NonNull public String id = "";
    @NonNull public String mode = "";
    public long minutes;
    public long rest;
    public long longRest;
    public long autoNext;
    public long fullOnly;
}
