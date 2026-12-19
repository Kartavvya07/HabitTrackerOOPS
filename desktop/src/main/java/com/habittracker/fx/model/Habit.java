package com.habittracker.fx.model;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Objects;

/** Habit entity mirroring the Room and MySQL 'habits' table. */
public final class Habit {
    public String id;
    public String title;
    public String description;
    public String icon;
    public String color;
    public String frequency;
    public String habitType;
    public int targetCount;
    public long createdAtMillis;
    public long updatedAtMillis;
    public boolean archived;
    public String reminderTime;
    public boolean reminderEnabled;
    public boolean alarmEnabled;
    public String alarmSoundUri;
    public long startDateEpochDay;
    public String trackingMode;
    public String customUnit;
    public int amountPerTap;
    public boolean hasDailyGoal;

    public Habit(String id, String title, String description, String icon, String color,
                 String frequency, String habitType, int targetCount, long createdAtMillis,
                 long updatedAtMillis, boolean archived, String reminderTime,
                 boolean reminderEnabled) {
        this(id, title, description, icon, color, frequency, habitType, targetCount,
                createdAtMillis, updatedAtMillis, archived, reminderTime, reminderEnabled,
                false, null,
                Instant.ofEpochMilli(createdAtMillis).atZone(ZoneId.systemDefault()).toLocalDate().toEpochDay(),
                "normal", "", 1, true);
    }

    public Habit(String id, String title, String description, String icon, String color,
                 String frequency, String habitType, int targetCount, long createdAtMillis,
                 long updatedAtMillis, boolean archived, String reminderTime,
                 boolean reminderEnabled, boolean alarmEnabled, String alarmSoundUri,
                 long startDateEpochDay, String trackingMode, String customUnit,
                 int amountPerTap, boolean hasDailyGoal) {
        this.id = Objects.requireNonNull(id);
        this.title = title == null ? "" : title;
        this.description = description == null ? "" : description;
        this.icon = icon == null ? "check" : icon;
        this.color = color == null ? "green" : color;
        this.frequency = frequency == null ? "daily" : frequency;
        this.habitType = habitType == null ? "boolean" : habitType;
        this.targetCount = Math.max(1, targetCount);
        this.createdAtMillis = createdAtMillis;
        this.updatedAtMillis = updatedAtMillis;
        this.archived = archived;
        this.reminderTime = reminderTime;
        this.reminderEnabled = reminderEnabled;
        this.alarmEnabled = alarmEnabled;
        this.alarmSoundUri = alarmSoundUri;
        this.startDateEpochDay = startDateEpochDay;
        this.trackingMode = trackingMode == null ? "normal" : trackingMode;
        this.customUnit = customUnit == null ? "" : customUnit;
        this.amountPerTap = Math.max(1, amountPerTap);
        this.hasDailyGoal = hasDailyGoal;
    }

    public boolean isAvoid() {
        return "avoid".equals(trackingMode);
    }

    public boolean isCustom() {
        return "custom".equals(trackingMode);
    }

    public LocalDate startDate() {
        return LocalDate.ofEpochDay(startDateEpochDay);
    }
}
