package com.habittracker.fx.model;

import java.util.Objects;

/** Effective-dated schedule rule mirroring the 'habit_schedules' table. */
public final class HabitSchedule {
    public String id;
    public String habitId;
    public String scheduleType;
    public int targetCount;
    public int intervalDays;
    public int weekdaysMask;
    public long effectiveFromEpochDay;
    public Long effectiveToEpochDay;

    public HabitSchedule(String id, String habitId, String scheduleType, int targetCount,
                         int intervalDays, int weekdaysMask, long effectiveFromEpochDay,
                         Long effectiveToEpochDay) {
        this.id = Objects.requireNonNull(id);
        this.habitId = Objects.requireNonNull(habitId);
        this.scheduleType = scheduleType == null ? "daily" : scheduleType;
        this.targetCount = Math.max(1, targetCount);
        this.intervalDays = Math.max(1, intervalDays);
        this.weekdaysMask = weekdaysMask;
        this.effectiveFromEpochDay = effectiveFromEpochDay;
        this.effectiveToEpochDay = effectiveToEpochDay;
    }
}
