package com.habittracker.fx.model;

import java.time.Instant;
import java.time.ZoneId;
import java.util.Objects;

/** Habit progress log mirroring the Room and MySQL 'habit_logs' table. */
public final class HabitLog {
    public String id;
    public String habitId;
    public long targetDateMillis;
    public String status;
    public int currentValue;
    public boolean frozen;
    public long targetEpochDay;
    public Long completedAtMillis;

    public HabitLog(String id, String habitId, long targetDateMillis, String status,
                    int currentValue, boolean frozen) {
        this(id, habitId, targetDateMillis, status, currentValue, frozen,
                Instant.ofEpochMilli(targetDateMillis).atZone(ZoneId.systemDefault()).toLocalDate().toEpochDay(),
                null);
    }

    public HabitLog(String id, String habitId, long targetDateMillis, String status,
                    int currentValue, boolean frozen, long targetEpochDay, Long completedAtMillis) {
        this.id = Objects.requireNonNull(id);
        this.habitId = Objects.requireNonNull(habitId);
        this.targetDateMillis = targetDateMillis;
        this.status = status == null ? "inProgress" : status;
        this.currentValue = currentValue;
        this.frozen = frozen;
        this.targetEpochDay = targetEpochDay;
        this.completedAtMillis = completedAtMillis;
    }

    public boolean isCompleted() {
        return "completed".equals(status);
    }
}
