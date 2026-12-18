package com.habittracker.app.data.db;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.Ignore;
import androidx.room.PrimaryKey;

import java.time.Instant;
import java.time.ZoneId;

@Entity(
        tableName = "habit_logs",
        foreignKeys = @ForeignKey(
                entity = HabitEntity.class,
                parentColumns = "id",
                childColumns = "habit_id",
                onDelete = ForeignKey.CASCADE
        ),
        indices = {
                @Index(value = {"habit_id", "target_date"}, name = "idx_habit_logs_habit_target_date"),
                @Index(value = {"target_epoch_day"}, name = "index_habit_logs_target_epoch_day")
        }
)
public class HabitLogEntity {

    @PrimaryKey
    @NonNull
    @ColumnInfo(name = "id")
    public String id;

    @NonNull
    @ColumnInfo(name = "habit_id")
    public String habitId;

    @ColumnInfo(name = "target_date")
    public long targetDateMillis;

    @NonNull
    @ColumnInfo(name = "status")
    public String status;

    @ColumnInfo(name = "current_value")
    public int currentValue;

    @ColumnInfo(name = "is_frozen")
    public boolean isFrozen;

    @ColumnInfo(name = "target_epoch_day", defaultValue = "0")
    public long targetEpochDay;

    @Nullable
    @ColumnInfo(name = "completed_at_millis")
    public Long completedAtMillis;

    @Ignore
    public HabitLogEntity(
            @NonNull String id,
            @NonNull String habitId,
            long targetDateMillis,
            @NonNull String status,
            int currentValue,
            boolean isFrozen) {
        this(id, habitId, targetDateMillis, status, currentValue, isFrozen,
                Instant.ofEpochMilli(targetDateMillis).atZone(ZoneId.systemDefault())
                        .toLocalDate().toEpochDay(), null);
    }

    public HabitLogEntity(
            @NonNull String id,
            @NonNull String habitId,
            long targetDateMillis,
            @NonNull String status,
            int currentValue,
            boolean isFrozen,
            long targetEpochDay,
            @Nullable Long completedAtMillis) {
        this.id = id;
        this.habitId = habitId;
        this.targetDateMillis = targetDateMillis;
        this.status = status;
        this.currentValue = currentValue;
        this.isFrozen = isFrozen;
        this.targetEpochDay = targetEpochDay;
        this.completedAtMillis = completedAtMillis;
    }
}
