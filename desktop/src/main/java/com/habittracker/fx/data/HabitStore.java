package com.habittracker.fx.data;

import com.habittracker.fx.exception.HabitTrackerException;
import com.habittracker.fx.model.FocusPreset;
import com.habittracker.fx.model.FocusSession;
import com.habittracker.fx.model.Habit;
import com.habittracker.fx.model.HabitLog;
import com.habittracker.fx.model.HabitSchedule;

import java.time.LocalDate;
import java.util.List;

/** Storage contract implemented polymorphically by JdbcHabitStore (MySQL 8) and LocalJsonHabitStore. */
public interface HabitStore {
    String modeLabel();

    List<Habit> getActiveHabits() throws HabitTrackerException;
    List<Habit> getArchivedHabits() throws HabitTrackerException;
    List<Habit> getAllHabits() throws HabitTrackerException;
    Habit getHabit(String id) throws HabitTrackerException;

    void saveHabit(Habit habit, HabitSchedule schedule, boolean editing) throws HabitTrackerException;
    void archiveHabit(String id) throws HabitTrackerException;
    void restoreHabit(String id) throws HabitTrackerException;
    void deleteHabit(String id) throws HabitTrackerException;

    List<HabitLog> getAllLogs() throws HabitTrackerException;
    List<HabitLog> getLogsForHabit(String habitId) throws HabitTrackerException;
    HabitLog getLogForHabitAndDate(String habitId, LocalDate date) throws HabitTrackerException;
    void upsertLog(HabitLog log) throws HabitTrackerException;
    void deleteLogForHabitAndDate(String habitId, LocalDate date) throws HabitTrackerException;

    HabitSchedule getScheduleForDate(String habitId, LocalDate date) throws HabitTrackerException;
    List<HabitSchedule> getSchedulesForHabit(String habitId) throws HabitTrackerException;

    List<FocusPreset> getFocusPresets() throws HabitTrackerException;
    void saveFocusPreset(FocusPreset preset) throws HabitTrackerException;
    void deleteFocusPreset(String id) throws HabitTrackerException;

    List<FocusSession> getFocusSessions() throws HabitTrackerException;
    void saveFocusSession(FocusSession session) throws HabitTrackerException;

    void importSnapshot(List<Habit> habits, List<HabitLog> logs) throws HabitTrackerException;
}
