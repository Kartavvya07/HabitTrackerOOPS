package com.habittracker.fx.data;

import com.habittracker.fx.exception.HabitNotFoundException;
import com.habittracker.fx.exception.HabitTrackerException;
import com.habittracker.fx.model.FocusPreset;
import com.habittracker.fx.model.FocusSession;
import com.habittracker.fx.model.Habit;
import com.habittracker.fx.model.HabitLog;
import com.habittracker.fx.model.HabitSchedule;
import org.json.JSONArray;
import org.json.JSONObject;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Offline JSON file implementation of HabitStore so the JavaFX app runs standalone without MySQL. */
public final class LocalJsonHabitStore implements HabitStore {
    private final Path file;
    private final Map<String, Habit> habits = new LinkedHashMap<>();
    private final Map<String, HabitLog> logs = new LinkedHashMap<>();
    private final Map<String, HabitSchedule> schedules = new LinkedHashMap<>();
    private final Map<String, FocusPreset> presets = new LinkedHashMap<>();
    private final Map<String, FocusSession> sessions = new LinkedHashMap<>();

    public LocalJsonHabitStore(Path file) throws HabitTrackerException {
        this.file = file;
        load();
    }

    @Override
    public String modeLabel() {
        return "Local offline store (" + file.getFileName() + ")";
    }

    @Override
    public synchronized List<Habit> getActiveHabits() {
        return habits.values().stream()
                .filter(h -> !h.archived)
                .sorted(Comparator.comparingLong((Habit h) -> h.createdAtMillis).reversed())
                .toList();
    }

    @Override
    public synchronized List<Habit> getArchivedHabits() {
        return habits.values().stream()
                .filter(h -> h.archived)
                .sorted(Comparator.comparingLong((Habit h) -> h.createdAtMillis).reversed())
                .toList();
    }

    @Override
    public synchronized List<Habit> getAllHabits() {
        return habits.values().stream()
                .sorted(Comparator.comparingLong((Habit h) -> h.createdAtMillis).reversed())
                .toList();
    }

    @Override
    public synchronized Habit getHabit(String id) {
        return habits.get(id);
    }

    @Override
    public synchronized void saveHabit(Habit habit, HabitSchedule schedule, boolean editing) throws HabitTrackerException {
        JdbcHabitStore.validateHabit(habit, schedule);
        habits.put(habit.id, habit);
        if (schedule != null) {
            schedules.entrySet().removeIf(e ->
                    e.getValue().habitId.equals(habit.id)
                            && e.getValue().effectiveFromEpochDay >= schedule.effectiveFromEpochDay);
            for (HabitSchedule existing : schedules.values()) {
                if (existing.habitId.equals(habit.id)
                        && existing.effectiveFromEpochDay < schedule.effectiveFromEpochDay
                        && (existing.effectiveToEpochDay == null
                        || existing.effectiveToEpochDay >= schedule.effectiveFromEpochDay)) {
                    existing.effectiveToEpochDay = schedule.effectiveFromEpochDay - 1;
                }
            }
            schedules.put(schedule.id, schedule);
        }
        persist();
    }

    @Override
    public synchronized void archiveHabit(String id) throws HabitTrackerException {
        Habit h = habits.get(id);
        if (h == null) throw new HabitNotFoundException(id);
        h.archived = true;
        h.updatedAtMillis = System.currentTimeMillis();
        persist();
    }

    @Override
    public synchronized void restoreHabit(String id) throws HabitTrackerException {
        Habit h = habits.get(id);
        if (h == null) throw new HabitNotFoundException(id);
        h.archived = false;
        h.updatedAtMillis = System.currentTimeMillis();
        persist();
    }

    @Override
    public synchronized void deleteHabit(String id) throws HabitTrackerException {
        habits.remove(id);
        logs.entrySet().removeIf(e -> e.getValue().habitId.equals(id));
        schedules.entrySet().removeIf(e -> e.getValue().habitId.equals(id));
        persist();
    }

    @Override
    public synchronized List<HabitLog> getAllLogs() {
        return new ArrayList<>(logs.values());
    }

    @Override
    public synchronized List<HabitLog> getLogsForHabit(String habitId) {
        return logs.values().stream()
                .filter(l -> l.habitId.equals(habitId))
                .sorted(Comparator.comparingLong((HabitLog l) -> l.targetEpochDay).reversed())
                .toList();
    }

    @Override
    public synchronized HabitLog getLogForHabitAndDate(String habitId, LocalDate date) {
        long day = date.toEpochDay();
        return logs.values().stream()
                .filter(l -> l.habitId.equals(habitId) && l.targetEpochDay == day)
                .findFirst().orElse(null);
    }

    @Override
    public synchronized void upsertLog(HabitLog log) throws HabitTrackerException {
        logs.put(log.id, log);
        persist();
    }

    @Override
    public synchronized void deleteLogForHabitAndDate(String habitId, LocalDate date) throws HabitTrackerException {
        long day = date.toEpochDay();
        logs.entrySet().removeIf(e -> e.getValue().habitId.equals(habitId) && e.getValue().targetEpochDay == day);
        persist();
    }

    @Override
    public synchronized HabitSchedule getScheduleForDate(String habitId, LocalDate date) {
        long day = date.toEpochDay();
        return schedules.values().stream()
                .filter(s -> s.habitId.equals(habitId)
                        && s.effectiveFromEpochDay <= day
                        && (s.effectiveToEpochDay == null || s.effectiveToEpochDay >= day))
                .max(Comparator.comparingLong(s -> s.effectiveFromEpochDay))
                .orElse(null);
    }

    @Override
    public synchronized List<HabitSchedule> getSchedulesForHabit(String habitId) {
        return schedules.values().stream()
                .filter(s -> s.habitId.equals(habitId))
                .sorted(Comparator.comparingLong((HabitSchedule s) -> s.effectiveFromEpochDay).reversed())
                .toList();
    }

    @Override
    public synchronized List<FocusPreset> getFocusPresets() {
        return presets.values().stream()
                .sorted(Comparator.comparingInt(FocusPreset::minutes).thenComparingInt(FocusPreset::rest))
                .toList();
    }

    @Override
    public synchronized void saveFocusPreset(FocusPreset preset) throws HabitTrackerException {
        presets.put(preset.id(), preset);
        persist();
    }

    @Override
    public synchronized void deleteFocusPreset(String id) throws HabitTrackerException {
        presets.remove(id);
        persist();
    }

    @Override
    public synchronized List<FocusSession> getFocusSessions() {
        return sessions.values().stream()
                .sorted(Comparator.comparingLong(FocusSession::endedMillis).reversed())
                .toList();
    }

    @Override
    public synchronized void saveFocusSession(FocusSession session) throws HabitTrackerException {
        sessions.put(session.id(), session);
        persist();
    }

    @Override
    public synchronized void importSnapshot(List<Habit> importedHabits, List<HabitLog> importedLogs)
            throws HabitTrackerException {
        for (Habit h : importedHabits) habits.put(h.id, h);
        for (HabitLog l : importedLogs) logs.put(l.id, l);
        persist();
    }

    private void load() throws HabitTrackerException {
        if (!Files.isRegularFile(file)) return;
        try {
            JSONObject root = new JSONObject(Files.readString(file, StandardCharsets.UTF_8));
            JSONArray hArr = root.optJSONArray("habits");
            if (hArr != null) {
                for (int i = 0; i < hArr.length(); i++) {
                    Habit h = BackupService.habitFromJson(hArr.getJSONObject(i));
                    habits.put(h.id, h);
                }
            }
            JSONArray lArr = root.optJSONArray("habitLogs");
            if (lArr != null) {
                for (int i = 0; i < lArr.length(); i++) {
                    HabitLog l = BackupService.logFromJson(lArr.getJSONObject(i));
                    logs.put(l.id, l);
                }
            }
            JSONArray sArr = root.optJSONArray("habitSchedules");
            if (sArr != null) {
                for (int i = 0; i < sArr.length(); i++) {
                    JSONObject o = sArr.getJSONObject(i);
                    HabitSchedule s = new HabitSchedule(
                            o.getString("id"), o.getString("habitId"), o.getString("scheduleType"),
                            o.getInt("targetCount"), o.getInt("intervalDays"), o.getInt("weekdaysMask"),
                            o.getLong("effectiveFromEpochDay"),
                            o.isNull("effectiveToEpochDay") ? null : o.getLong("effectiveToEpochDay"));
                    schedules.put(s.id, s);
                }
            }
            JSONArray pArr = root.optJSONArray("focusPresets");
            if (pArr != null) {
                for (int i = 0; i < pArr.length(); i++) {
                    JSONObject o = pArr.getJSONObject(i);
                    FocusPreset p = new FocusPreset(
                            o.getString("id"), o.getString("mode"), o.getInt("minutes"), o.getInt("rest"),
                            o.optBoolean("longRest"), o.optBoolean("autoNext"), o.optBoolean("fullOnly"));
                    presets.put(p.id(), p);
                }
            }
            JSONArray fArr = root.optJSONArray("focusSessions");
            if (fArr != null) {
                for (int i = 0; i < fArr.length(); i++) {
                    JSONObject o = fArr.getJSONObject(i);
                    FocusSession s = new FocusSession(
                            o.getString("id"), o.getString("mode"), o.getString("label"),
                            o.getInt("seconds"), o.getLong("endedMillis"));
                    sessions.put(s.id(), s);
                }
            }
        } catch (IOException | RuntimeException ex) {
            throw new HabitTrackerException("Could not load local data file: " + file, ex);
        }
    }

    private void persist() throws HabitTrackerException {
        JSONObject root = new JSONObject().put("version", 5);
        JSONArray hArr = new JSONArray();
        for (Habit h : habits.values()) hArr.put(BackupService.habitToJson(h));
        JSONArray lArr = new JSONArray();
        for (HabitLog l : logs.values()) lArr.put(BackupService.logToJson(l));
        JSONArray sArr = new JSONArray();
        for (HabitSchedule s : schedules.values()) {
            sArr.put(new JSONObject()
                    .put("id", s.id)
                    .put("habitId", s.habitId)
                    .put("scheduleType", s.scheduleType)
                    .put("targetCount", s.targetCount)
                    .put("intervalDays", s.intervalDays)
                    .put("weekdaysMask", s.weekdaysMask)
                    .put("effectiveFromEpochDay", s.effectiveFromEpochDay)
                    .put("effectiveToEpochDay", s.effectiveToEpochDay == null ? JSONObject.NULL : s.effectiveToEpochDay));
        }
        JSONArray pArr = new JSONArray();
        for (FocusPreset p : presets.values()) {
            pArr.put(new JSONObject()
                    .put("id", p.id()).put("mode", p.mode()).put("minutes", p.minutes())
                    .put("rest", p.rest()).put("longRest", p.longRest())
                    .put("autoNext", p.autoNext()).put("fullOnly", p.fullOnly()));
        }
        JSONArray fArr = new JSONArray();
        for (FocusSession s : sessions.values()) {
            fArr.put(new JSONObject()
                    .put("id", s.id()).put("mode", s.mode()).put("label", s.label())
                    .put("seconds", s.seconds()).put("endedMillis", s.endedMillis()));
        }
        root.put("habits", hArr).put("habitLogs", lArr).put("habitSchedules", sArr)
                .put("focusPresets", pArr).put("focusSessions", fArr);
        try {
            Files.createDirectories(file.getParent());
            Files.writeString(file, root.toString(2), StandardCharsets.UTF_8);
        } catch (IOException ex) {
            throw new HabitTrackerException("Could not save local data file: " + file, ex);
        }
    }
}
