package com.habittracker.app.bridge;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.habittracker.app.data.db.HabitEntity;
import com.habittracker.app.data.db.HabitLogEntity;
import com.habittracker.app.data.db.HabitScheduleEntity;
import com.habittracker.app.domain.DailyCompletionStats;
import com.habittracker.app.domain.StreakInfo;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Maps between Java Room/domain models and MethodChannel Map payloads.
 */
public final class ModelMapper {

    private ModelMapper() {}

    @NonNull
    public static Map<String, Object> habitToMap(@NonNull HabitEntity h) {
        Map<String, Object> map = new HashMap<>();
        map.put("id", h.id);
        map.put("title", h.title);
        map.put("description", h.description);
        map.put("icon", h.icon);
        map.put("color", h.color);
        map.put("frequency", h.frequency);
        map.put("habitType", h.habitType);
        map.put("targetCount", h.targetCount);
        map.put("createdAtMillis", h.createdAtMillis);
        map.put("updatedAtMillis", h.updatedAtMillis);
        map.put("isArchived", h.isArchived);
        map.put("reminderTime", h.reminderTime);
        map.put("alarmEnabled", h.alarmEnabled);
        map.put("alarmSoundUri", h.alarmSoundUri);
        map.put("isReminderEnabled", h.isReminderEnabled);
        map.put("startDateEpochDay", h.startDateEpochDay);
        map.put("mode", h.trackingMode);
        map.put("customUnit", h.customUnit);
        map.put("amountPerTap", h.amountPerTap);
        map.put("hasDailyGoal", h.hasDailyGoal);
        return map;
    }

    @NonNull
    public static List<Map<String, Object>> habitsToMaps(@NonNull List<HabitEntity> habits) {
        List<Map<String, Object>> list = new ArrayList<>(habits.size());
        for (HabitEntity h : habits) {
            list.add(habitToMap(h));
        }
        return list;
    }

    @NonNull
    public static HabitEntity mapToHabit(@NonNull Map<String, Object> map) {
        String id = requireString(map, "id");
        String title = requireString(map, "title");
        String description = optString(map, "description", "");
        String icon = optString(map, "icon", "check");
        String color = optString(map, "color", "blue");
        String frequency = optString(map, "frequency", "daily");
        String habitType = optString(map, "habitType", "boolean");
        int targetCount = optInt(map, "targetCount", 1);
        long createdAtMillis = optLong(map, "createdAtMillis", System.currentTimeMillis());
        long updatedAtMillis = optLong(map, "updatedAtMillis", System.currentTimeMillis());
        boolean isArchived = optBool(map, "isArchived", false);
        String reminderTime = nullableString(map, "reminderTime");
        boolean isReminderEnabled = optBool(map, "isReminderEnabled", false);

        HabitEntity habit = new HabitEntity(
                id, title, description, icon, color, frequency, habitType,
                targetCount, createdAtMillis, updatedAtMillis, isArchived,
                reminderTime, isReminderEnabled
        );
        habit.trackingMode = optString(map, "mode", "normal");
        habit.alarmEnabled = optBool(map, "alarmEnabled", false);
        habit.alarmSoundUri = nullableString(map, "alarmSoundUri");
        habit.customUnit = optString(map, "customUnit", "");
        habit.amountPerTap = optInt(map, "amountPerTap", 1);
        habit.hasDailyGoal = optBool(map, "hasDailyGoal", true);
        return habit;
    }

    @NonNull
    public static Map<String, Object> logToMap(@NonNull HabitLogEntity l) {
        Map<String, Object> map = new HashMap<>();
        map.put("id", l.id);
        map.put("habitId", l.habitId);
        map.put("targetDateMillis", l.targetDateMillis);
        map.put("status", l.status);
        map.put("currentValue", l.currentValue);
        map.put("isFrozen", l.isFrozen);
        map.put("targetEpochDay", l.targetEpochDay);
        map.put("completedAtMillis", l.completedAtMillis);
        return map;
    }

    @NonNull
    public static List<Map<String, Object>> logsToMaps(@NonNull List<HabitLogEntity> logs) {
        List<Map<String, Object>> list = new ArrayList<>(logs.size());
        for (HabitLogEntity l : logs) {
            list.add(logToMap(l));
        }
        return list;
    }

    @NonNull
    public static HabitLogEntity mapToLog(@NonNull Map<String, Object> map) {
        String id = requireString(map, "id");
        String habitId = requireString(map, "habitId");
        long targetDateMillis = optLong(map, "targetDateMillis", System.currentTimeMillis());
        String status = optString(map, "status", "completed");
        int currentValue = optInt(map, "currentValue", 0);
        boolean isFrozen = optBool(map, "isFrozen", false);
        long targetEpochDay = optLong(map, "targetEpochDay",
                java.time.Instant.ofEpochMilli(targetDateMillis)
                        .atZone(java.time.ZoneId.systemDefault()).toLocalDate().toEpochDay());
        Long completedAtMillis = map.get("completedAtMillis") instanceof Number
                ? ((Number) map.get("completedAtMillis")).longValue() : null;
        return new HabitLogEntity(id, habitId, targetDateMillis, status, currentValue,
                isFrozen, targetEpochDay, completedAtMillis);
    }

    @NonNull
    public static Map<String, Object> scheduleToMap(@NonNull HabitScheduleEntity schedule) {
        Map<String, Object> map = new HashMap<>();
        map.put("id", schedule.id);
        map.put("habitId", schedule.habitId);
        map.put("scheduleType", schedule.scheduleType);
        map.put("targetCount", schedule.targetCount);
        map.put("intervalDays", schedule.intervalDays);
        map.put("weekdaysMask", schedule.weekdaysMask);
        map.put("effectiveFromEpochDay", schedule.effectiveFromEpochDay);
        map.put("effectiveToEpochDay", schedule.effectiveToEpochDay);
        return map;
    }

    @NonNull
    public static HabitScheduleEntity mapToSchedule(@NonNull Map<String, Object> map) {
        String habitId = requireString(map, "habitId");
        String scheduleType = optString(map, "scheduleType", "daily");
        int targetCount = optInt(map, "targetCount", 1);
        int intervalDays = optInt(map, "intervalDays", 1);
        int weekdaysMask = optInt(map, "weekdaysMask", 0);
        long effectiveFrom = optLong(map, "effectiveFromEpochDay",
                java.time.LocalDate.now().toEpochDay());
        Long effectiveTo = map.get("effectiveToEpochDay") instanceof Number
                ? ((Number) map.get("effectiveToEpochDay")).longValue() : null;
        String id = optString(map, "id", habitId + "-schedule-" + effectiveFrom);
        if (targetCount < 1 || intervalDays < 1 || weekdaysMask < 0 || weekdaysMask > 127) {
            throw new IllegalArgumentException("Invalid schedule values");
        }
        if ("selected_weekdays".equals(scheduleType) && weekdaysMask == 0) {
            throw new IllegalArgumentException("Select at least one weekday");
        }
        if (!java.util.Arrays.asList("daily", "selected_weekdays", "weekly_target",
                "monthly_target", "every_n_days").contains(scheduleType)) {
            throw new IllegalArgumentException("Unknown schedule type");
        }
        return new HabitScheduleEntity(id, habitId, scheduleType, targetCount,
                intervalDays, weekdaysMask, effectiveFrom, effectiveTo);
    }

    @NonNull
    public static Map<String, Object> streakInfoToMap(@NonNull StreakInfo info) {
        Map<String, Object> map = new HashMap<>();
        map.put("currentStreak", info.currentStreak);
        map.put("bestStreak", info.bestStreak);
        map.put("completionRate", info.completionRate);
        map.put("totalCompleted", info.totalCompleted);
        map.put("totalScheduled", info.totalScheduled);
        return map;
    }

    @NonNull
    public static Map<String, Object> dailyCompletionToMap(@NonNull DailyCompletionStats stats) {
        Map<String, Object> map = new HashMap<>();
        map.put("dateMillis", stats.dateMillis);
        map.put("totalHabits", stats.totalHabits);
        map.put("completedHabits", stats.completedHabits);
        map.put("completionPercentage", stats.completionPercentage);
        map.put("isFullyCompleted", stats.isFullyCompleted);
        return map;
    }

    @NonNull
    private static String requireString(@NonNull Map<String, Object> map, @NonNull String key) {
        Object v = map.get(key);
        if (!(v instanceof String)) {
            throw new IllegalArgumentException("Missing or invalid string field: " + key);
        }
        return (String) v;
    }

    @NonNull
    private static String optString(@NonNull Map<String, Object> map, @NonNull String key, @NonNull String def) {
        Object v = map.get(key);
        return v instanceof String ? (String) v : def;
    }

    @Nullable
    private static String nullableString(@NonNull Map<String, Object> map, @NonNull String key) {
        Object v = map.get(key);
        return v instanceof String ? (String) v : null;
    }

    private static int optInt(@NonNull Map<String, Object> map, @NonNull String key, int def) {
        Object v = map.get(key);
        return v instanceof Number ? ((Number) v).intValue() : def;
    }

    private static long optLong(@NonNull Map<String, Object> map, @NonNull String key, long def) {
        Object v = map.get(key);
        return v instanceof Number ? ((Number) v).longValue() : def;
    }

    private static boolean optBool(@NonNull Map<String, Object> map, @NonNull String key, boolean def) {
        Object v = map.get(key);
        return v instanceof Boolean ? (Boolean) v : def;
    }
}
