package com.habittracker.fx.data;

import com.habittracker.fx.exception.HabitNotFoundException;
import com.habittracker.fx.exception.HabitTrackerException;
import com.habittracker.fx.exception.HabitValidationException;
import com.habittracker.fx.exception.SyncConflictException;
import com.habittracker.fx.model.FocusPreset;
import com.habittracker.fx.model.FocusSession;
import com.habittracker.fx.model.Habit;
import com.habittracker.fx.model.HabitLog;
import com.habittracker.fx.model.HabitSchedule;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Direct MySQL 8 JDBC implementation of HabitStore using PreparedStatements and transactions. */
public final class JdbcHabitStore implements HabitStore {
    private final String jdbcUrl;
    private final String user;
    private final String password;

    public JdbcHabitStore(String jdbcUrl, String user, String password) throws HabitValidationException {
        if (jdbcUrl == null || !jdbcUrl.startsWith("jdbc:mysql://")) {
            throw new HabitValidationException("JDBC URL must start with jdbc:mysql://");
        }
        this.jdbcUrl = jdbcUrl;
        this.user = user == null ? "" : user;
        this.password = password == null ? "" : password;
    }

    private Connection connect() throws SQLException {
        return DriverManager.getConnection(jdbcUrl, user, password);
    }

    public void testConnection() throws SyncConflictException {
        try (Connection db = connect();
             PreparedStatement stmt = db.prepareStatement("SELECT COUNT(*) FROM habits");
             ResultSet rs = stmt.executeQuery()) {
            if (!rs.next()) {
                throw new SyncConflictException("Unexpected empty response from MySQL");
            }
        } catch (SQLException ex) {
            throw new SyncConflictException("MySQL connection failed: " + ex.getMessage(), ex);
        }
    }

    @Override
    public String modeLabel() {
        return "MySQL JDBC (" + jdbcUrl.replaceFirst("\\?.*$", "") + ")";
    }

    @Override
    public List<Habit> getActiveHabits() throws HabitTrackerException {
        return queryHabits("SELECT * FROM habits WHERE is_archived = 0 ORDER BY created_at DESC");
    }

    @Override
    public List<Habit> getArchivedHabits() throws HabitTrackerException {
        return queryHabits("SELECT * FROM habits WHERE is_archived = 1 ORDER BY created_at DESC");
    }

    @Override
    public List<Habit> getAllHabits() throws HabitTrackerException {
        return queryHabits("SELECT * FROM habits ORDER BY created_at DESC");
    }

    @Override
    public Habit getHabit(String id) throws HabitTrackerException {
        try (Connection db = connect();
             PreparedStatement stmt = db.prepareStatement("SELECT * FROM habits WHERE id = ? LIMIT 1")) {
            stmt.setString(1, id);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next() ? mapHabit(rs) : null;
            }
        } catch (SQLException ex) {
            throw new SyncConflictException("Failed to load habit " + id, ex);
        }
    }

    @Override
    public void saveHabit(Habit habit, HabitSchedule schedule, boolean editing) throws HabitTrackerException {
        validateHabit(habit, schedule);
        try (Connection db = connect()) {
            db.setAutoCommit(false);
            try {
                upsertHabitRow(db, habit);
                if (schedule != null) {
                    try (PreparedStatement close = db.prepareStatement(
                            "UPDATE habit_schedules SET effective_to_epoch_day = ? "
                                    + "WHERE habit_id = ? AND effective_from_epoch_day < ? "
                                    + "AND (effective_to_epoch_day IS NULL OR effective_to_epoch_day >= ?)")) {
                        close.setLong(1, schedule.effectiveFromEpochDay - 1);
                        close.setString(2, habit.id);
                        close.setLong(3, schedule.effectiveFromEpochDay);
                        close.setLong(4, schedule.effectiveFromEpochDay);
                        close.executeUpdate();
                    }
                    try (PreparedStatement rm = db.prepareStatement(
                            "DELETE FROM habit_schedules WHERE habit_id = ? AND effective_from_epoch_day >= ?")) {
                        rm.setString(1, habit.id);
                        rm.setLong(2, schedule.effectiveFromEpochDay);
                        rm.executeUpdate();
                    }
                    try (PreparedStatement ins = db.prepareStatement(
                            "INSERT INTO habit_schedules (id, habit_id, schedule_type, target_count, "
                                    + "interval_days, weekdays_mask, effective_from_epoch_day, effective_to_epoch_day) "
                                    + "VALUES (?,?,?,?,?,?,?,?) ON DUPLICATE KEY UPDATE "
                                    + "schedule_type=VALUES(schedule_type), target_count=VALUES(target_count), "
                                    + "interval_days=VALUES(interval_days), weekdays_mask=VALUES(weekdays_mask), "
                                    + "effective_to_epoch_day=VALUES(effective_to_epoch_day)")) {
                        ins.setString(1, schedule.id);
                        ins.setString(2, schedule.habitId);
                        ins.setString(3, schedule.scheduleType);
                        ins.setInt(4, schedule.targetCount);
                        ins.setInt(5, schedule.intervalDays);
                        ins.setInt(6, schedule.weekdaysMask);
                        ins.setLong(7, schedule.effectiveFromEpochDay);
                        if (schedule.effectiveToEpochDay == null) ins.setNull(8, Types.BIGINT);
                        else ins.setLong(8, schedule.effectiveToEpochDay);
                        ins.executeUpdate();
                    }
                }
                db.commit();
            } catch (SQLException ex) {
                db.rollback();
                throw ex;
            }
        } catch (SQLException ex) {
            throw new SyncConflictException("Failed to save habit via JDBC", ex);
        }
    }

    @Override
    public void archiveHabit(String id) throws HabitTrackerException {
        setArchived(id, true);
    }

    @Override
    public void restoreHabit(String id) throws HabitTrackerException {
        setArchived(id, false);
    }

    private void setArchived(String id, boolean archived) throws HabitTrackerException {
        try (Connection db = connect();
             PreparedStatement stmt = db.prepareStatement(
                     "UPDATE habits SET is_archived = ?, updated_at = ? WHERE id = ?")) {
            stmt.setBoolean(1, archived);
            stmt.setLong(2, System.currentTimeMillis());
            stmt.setString(3, id);
            if (stmt.executeUpdate() == 0) throw new HabitNotFoundException(id);
        } catch (SQLException ex) {
            throw new SyncConflictException("Failed to update archive flag for " + id, ex);
        }
    }

    @Override
    public void deleteHabit(String id) throws HabitTrackerException {
        try (Connection db = connect();
             PreparedStatement stmt = db.prepareStatement("DELETE FROM habits WHERE id = ?")) {
            stmt.setString(1, id);
            stmt.executeUpdate();
        } catch (SQLException ex) {
            throw new SyncConflictException("Failed to delete habit " + id, ex);
        }
    }

    @Override
    public List<HabitLog> getAllLogs() throws HabitTrackerException {
        return queryLogs("SELECT * FROM habit_logs", null);
    }

    @Override
    public List<HabitLog> getLogsForHabit(String habitId) throws HabitTrackerException {
        return queryLogs("SELECT * FROM habit_logs WHERE habit_id = ?", habitId);
    }

    @Override
    public HabitLog getLogForHabitAndDate(String habitId, LocalDate date) throws HabitTrackerException {
        try (Connection db = connect();
             PreparedStatement stmt = db.prepareStatement(
                     "SELECT * FROM habit_logs WHERE habit_id = ? AND target_epoch_day = ? LIMIT 1")) {
            stmt.setString(1, habitId);
            stmt.setLong(2, date.toEpochDay());
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next() ? mapLog(rs) : null;
            }
        } catch (SQLException ex) {
            throw new SyncConflictException("Failed to load log for " + habitId, ex);
        }
    }

    @Override
    public void upsertLog(HabitLog log) throws HabitTrackerException {
        try (Connection db = connect()) {
            upsertLogRow(db, log);
        } catch (SQLException ex) {
            throw new SyncConflictException("Failed to save habit log", ex);
        }
    }

    @Override
    public void deleteLogForHabitAndDate(String habitId, LocalDate date) throws HabitTrackerException {
        try (Connection db = connect();
             PreparedStatement stmt = db.prepareStatement(
                     "DELETE FROM habit_logs WHERE habit_id = ? AND target_epoch_day = ?")) {
            stmt.setString(1, habitId);
            stmt.setLong(2, date.toEpochDay());
            stmt.executeUpdate();
        } catch (SQLException ex) {
            throw new SyncConflictException("Failed to delete habit log", ex);
        }
    }

    @Override
    public HabitSchedule getScheduleForDate(String habitId, LocalDate date) throws HabitTrackerException {
        long day = date.toEpochDay();
        try (Connection db = connect();
             PreparedStatement stmt = db.prepareStatement(
                     "SELECT * FROM habit_schedules WHERE habit_id = ? "
                             + "AND effective_from_epoch_day <= ? "
                             + "AND (effective_to_epoch_day IS NULL OR effective_to_epoch_day >= ?) "
                             + "ORDER BY effective_from_epoch_day DESC LIMIT 1")) {
            stmt.setString(1, habitId);
            stmt.setLong(2, day);
            stmt.setLong(3, day);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next() ? mapSchedule(rs) : null;
            }
        } catch (SQLException ex) {
            throw new SyncConflictException("Failed to load schedule", ex);
        }
    }

    @Override
    public List<HabitSchedule> getSchedulesForHabit(String habitId) throws HabitTrackerException {
        List<HabitSchedule> out = new ArrayList<>();
        try (Connection db = connect();
             PreparedStatement stmt = db.prepareStatement(
                     "SELECT * FROM habit_schedules WHERE habit_id = ? ORDER BY effective_from_epoch_day DESC")) {
            stmt.setString(1, habitId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) out.add(mapSchedule(rs));
            }
        } catch (SQLException ex) {
            throw new SyncConflictException("Failed to load schedules", ex);
        }
        return out;
    }

    @Override
    public List<FocusPreset> getFocusPresets() throws HabitTrackerException {
        List<FocusPreset> out = new ArrayList<>();
        try (Connection db = connect();
             PreparedStatement stmt = db.prepareStatement("SELECT * FROM focus_presets ORDER BY minutes, rest");
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                out.add(new FocusPreset(
                        rs.getString("id"), rs.getString("mode"),
                        rs.getInt("minutes"), rs.getInt("rest"),
                        rs.getLong("longRest") != 0,
                        rs.getLong("autoNext") != 0,
                        rs.getLong("fullOnly") != 0));
            }
        } catch (SQLException ex) {
            throw new SyncConflictException("Failed to load focus presets", ex);
        }
        return out;
    }

    @Override
    public void saveFocusPreset(FocusPreset p) throws HabitTrackerException {
        try (Connection db = connect();
             PreparedStatement stmt = db.prepareStatement(
                     "INSERT INTO focus_presets (id, mode, minutes, rest, longRest, autoNext, fullOnly) "
                             + "VALUES (?,?,?,?,?,?,?) ON DUPLICATE KEY UPDATE "
                             + "mode=VALUES(mode), minutes=VALUES(minutes), rest=VALUES(rest), "
                             + "longRest=VALUES(longRest), autoNext=VALUES(autoNext), fullOnly=VALUES(fullOnly)")) {
            stmt.setString(1, p.id());
            stmt.setString(2, p.mode());
            stmt.setInt(3, p.minutes());
            stmt.setInt(4, p.rest());
            stmt.setInt(5, p.longRest() ? 1 : 0);
            stmt.setInt(6, p.autoNext() ? 1 : 0);
            stmt.setInt(7, p.fullOnly() ? 1 : 0);
            stmt.executeUpdate();
        } catch (SQLException ex) {
            throw new SyncConflictException("Failed to save focus preset", ex);
        }
    }

    @Override
    public void deleteFocusPreset(String id) throws HabitTrackerException {
        try (Connection db = connect();
             PreparedStatement stmt = db.prepareStatement("DELETE FROM focus_presets WHERE id = ?")) {
            stmt.setString(1, id);
            stmt.executeUpdate();
        } catch (SQLException ex) {
            throw new SyncConflictException("Failed to delete focus preset", ex);
        }
    }

    @Override
    public List<FocusSession> getFocusSessions() throws HabitTrackerException {
        List<FocusSession> out = new ArrayList<>();
        try (Connection db = connect();
             PreparedStatement stmt = db.prepareStatement("SELECT * FROM focus_sessions ORDER BY ended DESC");
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                out.add(new FocusSession(
                        rs.getString("id"), rs.getString("mode"), rs.getString("label"),
                        rs.getInt("seconds"), rs.getLong("ended")));
            }
        } catch (SQLException ex) {
            throw new SyncConflictException("Failed to load focus history", ex);
        }
        return out;
    }

    @Override
    public void saveFocusSession(FocusSession s) throws HabitTrackerException {
        try (Connection db = connect();
             PreparedStatement stmt = db.prepareStatement(
                     "INSERT INTO focus_sessions (id, mode, label, seconds, ended) VALUES (?,?,?,?,?) "
                             + "ON DUPLICATE KEY UPDATE mode=VALUES(mode), label=VALUES(label), "
                             + "seconds=VALUES(seconds), ended=VALUES(ended)")) {
            stmt.setString(1, s.id());
            stmt.setString(2, s.mode());
            stmt.setString(3, s.label());
            stmt.setInt(4, s.seconds());
            stmt.setLong(5, s.endedMillis());
            stmt.executeUpdate();
        } catch (SQLException ex) {
            throw new SyncConflictException("Failed to save focus session", ex);
        }
    }

    @Override
    public void importSnapshot(List<Habit> habits, List<HabitLog> logs) throws HabitTrackerException {
        try (Connection db = connect()) {
            db.setAutoCommit(false);
            try {
                for (Habit h : habits) upsertHabitRow(db, h);
                for (HabitLog l : logs) upsertLogRow(db, l);
                db.commit();
            } catch (SQLException ex) {
                db.rollback();
                throw ex;
            }
        } catch (SQLException ex) {
            throw new SyncConflictException("Failed to import backup into MySQL", ex);
        }
    }

    private List<Habit> queryHabits(String sql) throws SyncConflictException {
        List<Habit> out = new ArrayList<>();
        try (Connection db = connect();
             PreparedStatement stmt = db.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) out.add(mapHabit(rs));
        } catch (SQLException ex) {
            throw new SyncConflictException("Failed to query habits", ex);
        }
        return out;
    }

    private List<HabitLog> queryLogs(String sql, String habitId) throws SyncConflictException {
        List<HabitLog> out = new ArrayList<>();
        try (Connection db = connect();
             PreparedStatement stmt = db.prepareStatement(sql)) {
            if (habitId != null) stmt.setString(1, habitId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) out.add(mapLog(rs));
            }
        } catch (SQLException ex) {
            throw new SyncConflictException("Failed to query habit logs", ex);
        }
        return out;
    }

    private static void upsertHabitRow(Connection db, Habit h) throws SQLException {
        String sql = "INSERT INTO habits (id, title, description, icon, color, frequency, habit_type, "
                + "target_count, created_at, updated_at, is_archived, reminder_time, is_reminder_enabled, "
                + "alarm_enabled, alarm_sound_uri, start_date_epoch_day, tracking_mode, custom_unit, "
                + "amount_per_tap, has_daily_goal) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?) "
                + "ON DUPLICATE KEY UPDATE title=VALUES(title), description=VALUES(description), "
                + "icon=VALUES(icon), color=VALUES(color), frequency=VALUES(frequency), "
                + "habit_type=VALUES(habit_type), target_count=VALUES(target_count), "
                + "updated_at=VALUES(updated_at), is_archived=VALUES(is_archived), "
                + "reminder_time=VALUES(reminder_time), is_reminder_enabled=VALUES(is_reminder_enabled), "
                + "alarm_enabled=VALUES(alarm_enabled), alarm_sound_uri=VALUES(alarm_sound_uri), "
                + "start_date_epoch_day=VALUES(start_date_epoch_day), tracking_mode=VALUES(tracking_mode), "
                + "custom_unit=VALUES(custom_unit), amount_per_tap=VALUES(amount_per_tap), "
                + "has_daily_goal=VALUES(has_daily_goal)";
        try (PreparedStatement stmt = db.prepareStatement(sql)) {
            stmt.setString(1, h.id);
            stmt.setString(2, h.title);
            stmt.setString(3, h.description);
            stmt.setString(4, h.icon);
            stmt.setString(5, h.color);
            stmt.setString(6, h.frequency);
            stmt.setString(7, h.habitType);
            stmt.setInt(8, h.targetCount);
            stmt.setLong(9, h.createdAtMillis);
            stmt.setLong(10, h.updatedAtMillis);
            stmt.setBoolean(11, h.archived);
            stmt.setString(12, h.reminderTime);
            stmt.setBoolean(13, h.reminderEnabled);
            stmt.setBoolean(14, h.alarmEnabled);
            stmt.setString(15, h.alarmSoundUri);
            stmt.setLong(16, h.startDateEpochDay);
            stmt.setString(17, h.trackingMode);
            stmt.setString(18, h.customUnit);
            stmt.setInt(19, h.amountPerTap);
            stmt.setBoolean(20, h.hasDailyGoal);
            stmt.executeUpdate();
        }
    }

    private static void upsertLogRow(Connection db, HabitLog l) throws SQLException {
        String sql = "INSERT INTO habit_logs (id, habit_id, target_date, status, current_value, "
                + "is_frozen, target_epoch_day, completed_at_millis) VALUES (?,?,?,?,?,?,?,?) "
                + "ON DUPLICATE KEY UPDATE target_date=VALUES(target_date), status=VALUES(status), "
                + "current_value=VALUES(current_value), is_frozen=VALUES(is_frozen), "
                + "target_epoch_day=VALUES(target_epoch_day), completed_at_millis=VALUES(completed_at_millis)";
        try (PreparedStatement stmt = db.prepareStatement(sql)) {
            stmt.setString(1, l.id);
            stmt.setString(2, l.habitId);
            stmt.setLong(3, l.targetDateMillis);
            stmt.setString(4, l.status);
            stmt.setInt(5, l.currentValue);
            stmt.setBoolean(6, l.frozen);
            stmt.setLong(7, l.targetEpochDay);
            if (l.completedAtMillis == null) stmt.setNull(8, Types.BIGINT);
            else stmt.setLong(8, l.completedAtMillis);
            stmt.executeUpdate();
        }
    }

    private static Habit mapHabit(ResultSet rs) throws SQLException {
        return new Habit(
                rs.getString("id"), rs.getString("title"), rs.getString("description"),
                rs.getString("icon"), rs.getString("color"), rs.getString("frequency"),
                rs.getString("habit_type"), rs.getInt("target_count"),
                rs.getLong("created_at"), rs.getLong("updated_at"),
                rs.getBoolean("is_archived"), rs.getString("reminder_time"),
                rs.getBoolean("is_reminder_enabled"), rs.getBoolean("alarm_enabled"),
                rs.getString("alarm_sound_uri"), rs.getLong("start_date_epoch_day"),
                rs.getString("tracking_mode"), rs.getString("custom_unit"),
                rs.getInt("amount_per_tap"), rs.getBoolean("has_daily_goal"));
    }

    private static HabitLog mapLog(ResultSet rs) throws SQLException {
        long completed = rs.getLong("completed_at_millis");
        Long completedObj = rs.wasNull() ? null : completed;
        return new HabitLog(
                rs.getString("id"), rs.getString("habit_id"), rs.getLong("target_date"),
                rs.getString("status"), rs.getInt("current_value"), rs.getBoolean("is_frozen"),
                rs.getLong("target_epoch_day"), completedObj);
    }

    private static HabitSchedule mapSchedule(ResultSet rs) throws SQLException {
        long to = rs.getLong("effective_to_epoch_day");
        Long toObj = rs.wasNull() ? null : to;
        return new HabitSchedule(
                rs.getString("id"), rs.getString("habit_id"), rs.getString("schedule_type"),
                rs.getInt("target_count"), rs.getInt("interval_days"), rs.getInt("weekdays_mask"),
                rs.getLong("effective_from_epoch_day"), toObj);
    }

    static void validateHabit(Habit habit, HabitSchedule schedule) throws HabitValidationException {
        if (habit.title == null || habit.title.isBlank()) {
            throw new HabitValidationException("Enter a habit name");
        }
        if (schedule != null && ("selected_weekdays".equals(schedule.scheduleType) && schedule.weekdaysMask == 0)) {
            throw new HabitValidationException("Choose at least one weekday");
        }
    }
}
