package com.habittracker.app.data.db;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

import java.time.Instant;
import java.time.ZoneId;

@Entity(tableName = "habits")
public class HabitEntity {

    @PrimaryKey
    @NonNull
    @ColumnInfo(name = "id")
    public String id;

    @NonNull
    @ColumnInfo(name = "title")
    public String title;

    @NonNull
    @ColumnInfo(name = "description")
    public String description;

    @NonNull
    @ColumnInfo(name = "icon")
    public String icon;

    @NonNull
    @ColumnInfo(name = "color")
    public String color;

    @NonNull
    @ColumnInfo(name = "frequency")
    public String frequency;

    @NonNull
    @ColumnInfo(name = "habit_type")
    public String habitType;

    @ColumnInfo(name = "target_count")
    public int targetCount;

    @ColumnInfo(name = "created_at")
    public long createdAtMillis;

    @ColumnInfo(name = "updated_at")
    public long updatedAtMillis;

    @ColumnInfo(name = "is_archived")
    public boolean isArchived;

    @Nullable
    @ColumnInfo(name = "reminder_time")
    public String reminderTime;

    @ColumnInfo(name = "is_reminder_enabled")
    public boolean isReminderEnabled;

    @ColumnInfo(name = "alarm_enabled", defaultValue = "0")
    public boolean alarmEnabled;

    @Nullable
    @ColumnInfo(name = "alarm_sound_uri")
    public String alarmSoundUri;

    @ColumnInfo(name = "start_date_epoch_day", defaultValue = "0")
    public long startDateEpochDay;

    @NonNull
    @ColumnInfo(name = "tracking_mode", defaultValue = "normal")
    public String trackingMode;

    @NonNull
    @ColumnInfo(name = "custom_unit", defaultValue = "")
    public String customUnit;

    @ColumnInfo(name = "amount_per_tap", defaultValue = "1")
    public int amountPerTap;

    @ColumnInfo(name = "has_daily_goal", defaultValue = "1")
    public boolean hasDailyGoal;

    public HabitEntity(
            @NonNull String id,
            @NonNull String title,
            @NonNull String description,
            @NonNull String icon,
            @NonNull String color,
            @NonNull String frequency,
            @NonNull String habitType,
            int targetCount,
            long createdAtMillis,
            long updatedAtMillis,
            boolean isArchived,
            @Nullable String reminderTime,
            boolean isReminderEnabled) {
        this.id = id;
        this.title = title;
        this.description = description;
        this.icon = icon;
        this.color = color;
        this.frequency = frequency;
        this.habitType = habitType;
        this.targetCount = targetCount;
        this.createdAtMillis = createdAtMillis;
        this.updatedAtMillis = updatedAtMillis;
        this.isArchived = isArchived;
        this.reminderTime = reminderTime;
        this.isReminderEnabled = isReminderEnabled;
        this.startDateEpochDay = Instant.ofEpochMilli(createdAtMillis)
                .atZone(ZoneId.systemDefault()).toLocalDate().toEpochDay();
        this.trackingMode = "normal";
        this.customUnit = "";
        this.amountPerTap = 1;
        this.hasDailyGoal = true;
    }
}
