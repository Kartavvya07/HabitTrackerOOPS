package com.habittracker.app.data.db;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(
        tableName = "habit_schedules",
        foreignKeys = @ForeignKey(
                entity = HabitEntity.class,
                parentColumns = "id",
                childColumns = "habit_id",
                onDelete = ForeignKey.CASCADE
        ),
        indices = {@Index(value = {"habit_id", "effective_from_epoch_day"})}
)
public class HabitScheduleEntity {

    @PrimaryKey
    @NonNull
    @ColumnInfo(name = "id")
    public String id;

    @NonNull
    @ColumnInfo(name = "habit_id")
    public String habitId;

    @NonNull
    @ColumnInfo(name = "schedule_type")
    public String scheduleType;

    @ColumnInfo(name = "target_count")
    public int targetCount;

    @ColumnInfo(name = "interval_days")
    public int intervalDays;

    @ColumnInfo(name = "weekdays_mask")
    public int weekdaysMask;

    @ColumnInfo(name = "effective_from_epoch_day")
    public long effectiveFromEpochDay;

    @Nullable
    @ColumnInfo(name = "effective_to_epoch_day")
    public Long effectiveToEpochDay;

    public HabitScheduleEntity(
            @NonNull String id,
            @NonNull String habitId,
            @NonNull String scheduleType,
            int targetCount,
            int intervalDays,
            int weekdaysMask,
            long effectiveFromEpochDay,
            @Nullable Long effectiveToEpochDay) {
        this.id = id;
        this.habitId = habitId;
        this.scheduleType = scheduleType;
        this.targetCount = targetCount;
        this.intervalDays = intervalDays;
        this.weekdaysMask = weekdaysMask;
        this.effectiveFromEpochDay = effectiveFromEpochDay;
        this.effectiveToEpochDay = effectiveToEpochDay;
    }
}
