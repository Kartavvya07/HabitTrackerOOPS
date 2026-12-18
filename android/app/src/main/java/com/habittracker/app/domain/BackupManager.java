package com.habittracker.app.domain;

import androidx.annotation.NonNull;

import com.habittracker.app.data.db.HabitEntity;
import com.habittracker.app.data.db.HabitLogEntity;
import com.habittracker.app.data.db.HabitRepository;
import com.habittracker.app.data.db.SettingsRepository;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Offline JSON backup export/import using org.json.
 */
public class BackupManager {

    public static final int CURRENT_VERSION = 1;

    public static final class ImportResult {
        public final int habitsImported;
        public final int logsImported;

        public ImportResult(int habitsImported, int logsImported) {
            this.habitsImported = habitsImported;
            this.logsImported = logsImported;
        }

        @NonNull
        public Map<String, Object> toMap() {
            Map<String, Object> map = new HashMap<>();
            map.put("habitsImported", habitsImported);
            map.put("logsImported", logsImported);
            return map;
        }
    }

    @NonNull
    public String exportJson(
            @NonNull HabitRepository habitRepository,
            @NonNull SettingsRepository settingsRepository) {
        try {
            JSONObject root = new JSONObject();
            root.put("version", CURRENT_VERSION);
            root.put("exportedAtMillis", System.currentTimeMillis());
            root.put("vacationModeEnabled", settingsRepository.isVacationModeEnabled());

            JSONArray habitsArr = new JSONArray();
            for (HabitEntity h : habitRepository.getAllHabits()) {
                JSONObject obj = new JSONObject();
                obj.put("id", h.id);
                obj.put("title", h.title);
                obj.put("description", h.description);
                obj.put("icon", h.icon);
                obj.put("color", h.color);
                obj.put("frequency", h.frequency);
                obj.put("habitType", h.habitType);
                obj.put("targetCount", h.targetCount);
                obj.put("createdAtMillis", h.createdAtMillis);
                obj.put("updatedAtMillis", h.updatedAtMillis);
                obj.put("isArchived", h.isArchived);
                obj.put("reminderTime", h.reminderTime != null ? h.reminderTime : JSONObject.NULL);
                obj.put("isReminderEnabled", h.isReminderEnabled);
                obj.put("alarmEnabled", h.alarmEnabled);
                obj.put("alarmSoundUri", h.alarmSoundUri);
                obj.put("mode", h.trackingMode);
                obj.put("customUnit", h.customUnit);
                obj.put("amountPerTap", h.amountPerTap);
                obj.put("hasDailyGoal", h.hasDailyGoal);
                habitsArr.put(obj);
            }
            root.put("habits", habitsArr);

            JSONArray logsArr = new JSONArray();
            for (HabitLogEntity l : habitRepository.getAllLogs()) {
                JSONObject obj = new JSONObject();
                obj.put("id", l.id);
                obj.put("habitId", l.habitId);
                obj.put("targetDateMillis", l.targetDateMillis);
                obj.put("status", l.status);
                obj.put("currentValue", l.currentValue);
                obj.put("isFrozen", l.isFrozen);
                logsArr.put(obj);
            }
            root.put("habitLogs", logsArr);

            return root.toString(2);
        } catch (JSONException e) {
            throw new IllegalStateException("Failed to serialize backup JSON", e);
        }
    }

    @NonNull
    public ImportResult importJson(
            @NonNull HabitRepository habitRepository,
            @NonNull SettingsRepository settingsRepository,
            @NonNull String jsonString) {
        if (jsonString == null || jsonString.trim().isEmpty()) {
            throw new IllegalArgumentException("Backup JSON cannot be empty");
        }

        final JSONObject root;
        try {
            root = new JSONObject(jsonString);
        } catch (JSONException e) {
            throw new IllegalArgumentException("Malformed backup JSON: " + e.getMessage(), e);
        }

        if (!root.has("version") || root.isNull("version")) {
            throw new IllegalArgumentException("Missing backup version field");
        }
        int version;
        try {
            version = root.getInt("version");
        } catch (JSONException e) {
            throw new IllegalArgumentException("Invalid backup version field", e);
        }
        if (version != CURRENT_VERSION) {
            throw new IllegalArgumentException("Unsupported backup version: " + version);
        }

        if (!root.has("habits") || !(root.opt("habits") instanceof JSONArray)) {
            throw new IllegalArgumentException("Missing or invalid 'habits' array");
        }
        if (!root.has("habitLogs") || !(root.opt("habitLogs") instanceof JSONArray)) {
            throw new IllegalArgumentException("Missing or invalid 'habitLogs' array");
        }

        JSONArray habitsArr = root.optJSONArray("habits");
        JSONArray logsArr = root.optJSONArray("habitLogs");
        List<HabitEntity> parsedHabits = new ArrayList<>();
        List<HabitLogEntity> parsedLogs = new ArrayList<>();
        Set<String> knownHabitIds = new HashSet<>();

        for (HabitEntity existing : habitRepository.getAllHabits()) {
            knownHabitIds.add(existing.id);
        }

        try {
            for (int i = 0; i < habitsArr.length(); i++) {
                Object item = habitsArr.get(i);
                if (!(item instanceof JSONObject)) {
                    throw new IllegalArgumentException("Invalid habit entry at index " + i);
                }
                JSONObject obj = (JSONObject) item;
                String id = requireNonEmptyString(obj, "id");
                String title = requireNonEmptyString(obj, "title");
                String description = obj.optString("description", "");
                String icon = obj.optString("icon", "check");
                String color = obj.optString("color", "blue");
                String frequency = obj.optString("frequency", "daily");
                String habitType = obj.optString("habitType", "boolean");
                int targetCount = obj.optInt("targetCount", 1);
                long createdAtMillis = obj.getLong("createdAtMillis");
                long updatedAtMillis = obj.getLong("updatedAtMillis");
                boolean isArchived = obj.optBoolean("isArchived", false);
                String reminderTime = obj.isNull("reminderTime")
                        ? null
                        : obj.optString("reminderTime", null);
                boolean isReminderEnabled = obj.optBoolean("isReminderEnabled", false);

                HabitEntity habit = new HabitEntity(
                        id, title, description, icon, color, frequency, habitType,
                        targetCount, createdAtMillis, updatedAtMillis, isArchived,
                        reminderTime, isReminderEnabled
                );
                habit.trackingMode = obj.optString("mode", "normal");
                habit.alarmEnabled = obj.optBoolean("alarmEnabled", false);
                habit.alarmSoundUri = obj.isNull("alarmSoundUri") ? null
                        : obj.optString("alarmSoundUri", null);
                habit.customUnit = obj.optString("customUnit", "");
                habit.amountPerTap = obj.optInt("amountPerTap", 1);
                habit.hasDailyGoal = obj.optBoolean("hasDailyGoal", true);
                parsedHabits.add(habit);
                knownHabitIds.add(id);
            }

            for (int i = 0; i < logsArr.length(); i++) {
                Object item = logsArr.get(i);
                if (!(item instanceof JSONObject)) {
                    throw new IllegalArgumentException("Invalid log entry at index " + i);
                }
                JSONObject obj = (JSONObject) item;
                String id = requireNonEmptyString(obj, "id");
                String habitId = requireNonEmptyString(obj, "habitId");
                if (!knownHabitIds.contains(habitId)) {
                    throw new IllegalArgumentException(
                            "Log '" + id + "' references unknown habitId '" + habitId + "'");
                }
                long targetDateMillis = obj.getLong("targetDateMillis");
                String status = requireNonEmptyString(obj, "status");
                int currentValue = obj.optInt("currentValue", 0);
                boolean isFrozen = obj.optBoolean("isFrozen", false);

                parsedLogs.add(new HabitLogEntity(
                        id, habitId, targetDateMillis, status, currentValue, isFrozen
                ));
            }
        } catch (JSONException e) {
            throw new IllegalArgumentException("Invalid backup record: " + e.getMessage(), e);
        }

        habitRepository.runInTransaction(() -> {
            for (HabitEntity h : parsedHabits) {
                habitRepository.createHabit(h);
            }
            if (!parsedLogs.isEmpty()) {
                habitRepository.saveHabitLogs(parsedLogs);
            }
        });

        if (root.has("vacationModeEnabled") && !root.isNull("vacationModeEnabled")) {
            settingsRepository.setVacationModeEnabled(root.optBoolean("vacationModeEnabled", false));
        }

        return new ImportResult(parsedHabits.size(), parsedLogs.size());
    }

    @NonNull
    private static String requireNonEmptyString(@NonNull JSONObject obj, @NonNull String key)
            throws JSONException {
        if (!obj.has(key) || obj.isNull(key)) {
            throw new IllegalArgumentException("Missing required field: " + key);
        }
        String val = obj.getString(key);
        if (val.trim().isEmpty()) {
            throw new IllegalArgumentException("Field cannot be empty: " + key);
        }
        return val;
    }
}
