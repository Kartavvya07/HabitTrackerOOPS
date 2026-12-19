package com.habittracker.fx.data;

import com.habittracker.fx.exception.HabitTrackerException;
import com.habittracker.fx.exception.HabitValidationException;
import com.habittracker.fx.model.Habit;
import com.habittracker.fx.model.HabitLog;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.time.Instant;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

/** JSON backup/restore compatible with Android BackupManager version 1 format. */
public final class BackupService {
    private BackupService() {}

    public static String exportJson(HabitStore store, SettingsStore settings) throws HabitTrackerException {
        JSONObject root = new JSONObject();
        root.put("version", 1);
        root.put("exportedAtMillis", System.currentTimeMillis());
        root.put("vacationModeEnabled", settings.isVacationMode());

        JSONArray habits = new JSONArray();
        for (Habit h : store.getAllHabits()) habits.put(habitToJson(h));
        root.put("habits", habits);

        JSONArray logs = new JSONArray();
        for (HabitLog l : store.getAllLogs()) logs.put(logToJson(l));
        root.put("habitLogs", logs);
        return root.toString(2);
    }

    public static int importJson(String jsonString, HabitStore store, SettingsStore settings)
            throws HabitTrackerException {
        if (jsonString == null || jsonString.isBlank()) {
            throw new HabitValidationException("Backup JSON cannot be empty");
        }
        try {
            JSONObject root = new JSONObject(jsonString);
            if (!root.has("version") || root.getInt("version") != 1) {
                throw new HabitValidationException("Unsupported backup version");
            }
            JSONArray hArr = root.optJSONArray("habits");
            JSONArray lArr = root.optJSONArray("habitLogs");
            if (hArr == null || lArr == null) {
                throw new HabitValidationException("Backup must contain 'habits' and 'habitLogs' arrays");
            }
            List<Habit> habits = new ArrayList<>();
            for (int i = 0; i < hArr.length(); i++) {
                habits.add(habitFromJson(hArr.getJSONObject(i)));
            }
            List<HabitLog> logs = new ArrayList<>();
            for (int i = 0; i < lArr.length(); i++) {
                logs.add(logFromJson(lArr.getJSONObject(i)));
            }
            store.importSnapshot(habits, logs);
            if (root.has("vacationModeEnabled")) {
                settings.setVacationMode(root.optBoolean("vacationModeEnabled"));
            }
            return habits.size();
        } catch (JSONException ex) {
            throw new HabitValidationException("Malformed backup JSON: " + ex.getMessage(), ex);
        }
    }

    static JSONObject habitToJson(Habit h) {
        return new JSONObject()
                .put("id", h.id)
                .put("title", h.title)
                .put("description", h.description)
                .put("icon", h.icon)
                .put("color", h.color)
                .put("frequency", h.frequency)
                .put("habitType", h.habitType)
                .put("targetCount", h.targetCount)
                .put("createdAtMillis", h.createdAtMillis)
                .put("updatedAtMillis", h.updatedAtMillis)
                .put("isArchived", h.archived)
                .put("reminderTime", h.reminderTime == null ? JSONObject.NULL : h.reminderTime)
                .put("isReminderEnabled", h.reminderEnabled)
                .put("alarmEnabled", h.alarmEnabled)
                .put("alarmSoundUri", h.alarmSoundUri == null ? JSONObject.NULL : h.alarmSoundUri)
                .put("startDateEpochDay", h.startDateEpochDay)
                .put("trackingMode", h.trackingMode)
                .put("customUnit", h.customUnit)
                .put("amountPerTap", h.amountPerTap)
                .put("hasDailyGoal", h.hasDailyGoal);
    }

    static Habit habitFromJson(JSONObject o) throws HabitValidationException {
        String id = requireText(o, "id");
        String title = requireText(o, "title");
        long created = o.getLong("createdAtMillis");
        long updated = o.optLong("updatedAtMillis", created);
        long defaultStart = Instant.ofEpochMilli(created).atZone(ZoneId.systemDefault()).toLocalDate().toEpochDay();
        return new Habit(
                id, title,
                o.optString("description", ""),
                o.optString("icon", "check"),
                o.optString("color", "green"),
                o.optString("frequency", "daily"),
                o.optString("habitType", "boolean"),
                o.optInt("targetCount", 1),
                created, updated,
                o.optBoolean("isArchived", false),
                o.isNull("reminderTime") ? null : o.optString("reminderTime", null),
                o.optBoolean("isReminderEnabled", false),
                o.optBoolean("alarmEnabled", false),
                o.isNull("alarmSoundUri") ? null : o.optString("alarmSoundUri", null),
                o.optLong("startDateEpochDay", defaultStart),
                o.optString("trackingMode", "normal"),
                o.optString("customUnit", ""),
                o.optInt("amountPerTap", 1),
                o.optBoolean("hasDailyGoal", true));
    }

    static JSONObject logToJson(HabitLog l) {
        return new JSONObject()
                .put("id", l.id)
                .put("habitId", l.habitId)
                .put("targetDateMillis", l.targetDateMillis)
                .put("status", l.status)
                .put("currentValue", l.currentValue)
                .put("isFrozen", l.frozen)
                .put("targetEpochDay", l.targetEpochDay)
                .put("completedAtMillis", l.completedAtMillis == null ? JSONObject.NULL : l.completedAtMillis);
    }

    static HabitLog logFromJson(JSONObject o) throws HabitValidationException {
        String id = requireText(o, "id");
        String habitId = requireText(o, "habitId");
        long targetMillis = o.getLong("targetDateMillis");
        long defaultDay = Instant.ofEpochMilli(targetMillis).atZone(ZoneId.systemDefault()).toLocalDate().toEpochDay();
        return new HabitLog(
                id, habitId, targetMillis,
                o.optString("status", "inProgress"),
                o.optInt("currentValue", 0),
                o.optBoolean("isFrozen", false),
                o.optLong("targetEpochDay", defaultDay),
                o.isNull("completedAtMillis") ? null : o.optLong("completedAtMillis"));
    }

    private static String requireText(JSONObject o, String key) throws HabitValidationException {
        if (!o.has(key) || o.isNull(key) || o.optString(key, "").isBlank()) {
            throw new HabitValidationException("Missing required field: " + key);
        }
        return o.getString(key);
    }
}
