package com.habittracker.app.data.db;

import androidx.annotation.NonNull;
import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(
        tableName = "habit_logs",
        foreignKeys = @ForeignKey(
                entity = HabitEntity.class,
                parentColumns = "id",
                childColumns = "habit_id",
                onDelete = ForeignKey.CASCADE
        ),
        indices = {
                @Index(value = {"habit_id", "target_date"}, name = "idx_habit_logs_habit_target_date")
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

    public HabitLogEntity(
            @NonNull String id,
            @NonNull String habitId,
            long targetDateMillis,
            @NonNull String status,
            int currentValue,
            boolean isFrozen) {
        this.id = id;
        this.habitId = habitId;
        this.targetDateMillis = targetDateMillis;
        this.status = status;
        this.currentValue = currentValue;
        this.isFrozen = isFrozen;
    }
}
