package com.habittracker.app.bridge;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.habittracker.app.data.db.AppDatabase;
import com.habittracker.app.data.db.HabitEntity;
import com.habittracker.app.data.db.HabitLogEntity;
import com.habittracker.app.data.db.HabitRepository;
import com.habittracker.app.data.db.HabitScheduleEntity;
import com.habittracker.app.data.db.SettingsRepository;
import com.habittracker.app.domain.BackupManager;
import com.habittracker.app.domain.DailyCompletionCalculator;
import com.habittracker.app.domain.DailyCompletionStats;
import com.habittracker.app.domain.HabitProgressEvaluator;
import com.habittracker.app.domain.HabitScheduleEvaluator;
import com.habittracker.app.domain.StreakCalculator;
import com.habittracker.app.domain.StreakInfo;
import com.habittracker.app.reminders.ReminderScheduler;
import com.habittracker.app.widget.HabitWidgetProvider;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;

import io.flutter.plugin.common.EventChannel;
import io.flutter.plugin.common.MethodCall;
import io.flutter.plugin.common.MethodChannel;

/**
 * Handles all MethodChannel calls on "com.habittracker.app/backend"
 * and emits table-change events on "com.habittracker.app/events/changes".
 */
public class HabitChannelHandler implements
        MethodChannel.MethodCallHandler,
        EventChannel.StreamHandler,
        HabitRepository.TableChangeListener {

    public static final String METHOD_CHANNEL = "com.habittracker.app/backend";
    public static final String CHANGES_EVENT_CHANNEL = "com.habittracker.app/events/changes";

    public interface PermissionRequester {
        void requestNotificationPermission(@NonNull MethodChannel.Result result);
    }

    public interface BackupFileLauncher {
        void exportBackupToFile(@NonNull String jsonContent, @NonNull String suggestedFileName,
                                @NonNull MethodChannel.Result result);

        void importBackupFromFile(@NonNull MethodChannel.Result result);
    }

    private final HabitRepository habitRepository;
    private final SettingsRepository settingsRepository;
    private final StreakCalculator streakCalculator;
    private final DailyCompletionCalculator dailyCompletionCalculator;
    private final HabitProgressEvaluator progressEvaluator;
    @Nullable
    private final ReminderScheduler reminderScheduler;
    @Nullable
    private final PermissionRequester permissionRequester;
    @Nullable
    private BackupFileLauncher backupFileLauncher;
    private final ExecutorService executor;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    @Nullable
    private volatile EventChannel.EventSink eventSink;

    public HabitChannelHandler(
            @NonNull HabitRepository habitRepository,
            @NonNull SettingsRepository settingsRepository,
            @Nullable ReminderScheduler reminderScheduler,
            @Nullable PermissionRequester permissionRequester) {
        this(
                habitRepository,
                settingsRepository,
                new StreakCalculator(),
                new DailyCompletionCalculator(),
                new HabitProgressEvaluator(),
                reminderScheduler,
                permissionRequester,
                AppDatabase.databaseWriteExecutor
        );
    }

    public HabitChannelHandler(
            @NonNull HabitRepository habitRepository,
            @NonNull SettingsRepository settingsRepository,
            @NonNull StreakCalculator streakCalculator,
            @NonNull DailyCompletionCalculator dailyCompletionCalculator,
            @NonNull HabitProgressEvaluator progressEvaluator,
            @Nullable ReminderScheduler reminderScheduler,
            @Nullable PermissionRequester permissionRequester,
            @NonNull ExecutorService executor) {
        this.habitRepository = habitRepository;
        this.settingsRepository = settingsRepository;
        this.streakCalculator = streakCalculator;
        this.dailyCompletionCalculator = dailyCompletionCalculator;
        this.progressEvaluator = progressEvaluator;
        this.reminderScheduler = reminderScheduler;
        this.permissionRequester = permissionRequester;
        this.executor = executor;
        this.habitRepository.setChangeListener(this);
        this.settingsRepository.setChangeListener(this);
    }

    @Override
    public void onListen(Object arguments, EventChannel.EventSink events) {
        this.eventSink = events;
    }

    @Override
    public void onCancel(Object arguments) {
        this.eventSink = null;
    }

    @Nullable
    private Context appContext;

    public void setAppContext(@NonNull Context context) {
        this.appContext = context.getApplicationContext();
    }

    public void setBackupFileLauncher(@Nullable BackupFileLauncher launcher) {
        this.backupFileLauncher = launcher;
    }

    @Override
    public void onTableChanged(@NonNull String tableName) {
        if (appContext != null && ("habits".equals(tableName) || "logs".equals(tableName)
                || "schedules".equals(tableName))) {
            HabitWidgetProvider.requestRefresh(appContext);
        }
        EventChannel.EventSink sink = this.eventSink;
        if (sink == null) return;
        Map<String, Object> payload = new HashMap<>();
        payload.put("table", tableName);
        mainHandler.post(() -> {
            EventChannel.EventSink current = this.eventSink;
            if (current != null) {
                current.success(payload);
            }
        });
    }

    @Override
    public void onMethodCall(@NonNull MethodCall call, @NonNull MethodChannel.Result result) {
        if ("requestNotificationPermissions".equals(call.method)) {
            if (permissionRequester != null) {
                permissionRequester.requestNotificationPermission(result);
            } else {
                result.success(reminderScheduler != null && reminderScheduler.hasNotificationPermission());
            }
            return;
        }
        if ("exportBackupToFile".equals(call.method)) {
            if (backupFileLauncher == null) {
                result.error("UNAVAILABLE", "Backup file picker unavailable", null);
                return;
            }
            executor.execute(() -> {
                try {
                    String json = new BackupManager().exportJson(habitRepository, settingsRepository);
                    String fileName = "habit-tracker-backup-" + java.time.LocalDate.now() + ".json";
                    mainHandler.post(() -> backupFileLauncher.exportBackupToFile(json, fileName, result));
                } catch (Exception e) {
                    mainHandler.post(() -> result.error("BACKUP_ERROR", e.getMessage(), null));
                }
            });
            return;
        }
        if ("importBackupFromFile".equals(call.method)) {
            if (backupFileLauncher == null) {
                result.error("UNAVAILABLE", "Backup file picker unavailable", null);
                return;
            }
            backupFileLauncher.importBackupFromFile(result);
            return;
        }
        executor.execute(() -> {
            try {
                Object response = dispatch(call);
                mainHandler.post(() -> result.success(response));
            } catch (IllegalArgumentException e) {
                mainHandler.post(() -> result.error("INVALID_ARGUMENT", e.getMessage(), null));
            } catch (Exception e) {
                mainHandler.post(() -> result.error("BACKEND_ERROR", e.getMessage(), null));
            }
        });
    }

    @SuppressWarnings("unchecked")
    @Nullable
    private Object dispatch(@NonNull MethodCall call) {
        switch (call.method) {
            case "isDarkMode":
                return settingsRepository.isDarkMode();
            case "setDarkMode":
                settingsRepository.setDarkMode(Boolean.TRUE.equals(call.argument("enabled")));
                return null;
            case "getProfileName":
                return settingsRepository.getProfileName();
            case "setProfileName":
                settingsRepository.setProfileName(call.argument("name"));
                return null;
            case "isIntroComplete":
                return settingsRepository.isIntroComplete();
            case "completeIntro":
                settingsRepository.completeIntro();
                return null;
            case "createHabit": {
                Map<String, Object> map = call.argument("habit");
                if (map == null) throw new IllegalArgumentException("Missing habit");
                HabitEntity habit = ModelMapper.mapToHabit(map);
                habitRepository.createHabit(habit);
                saveScheduleForHabit(map, habit, false);
                if (reminderScheduler != null && habit.isReminderEnabled) {
                    reminderScheduler.scheduleForHabit(habit, settingsRepository);
                }
                return null;
            }
            case "updateHabit": {
                Map<String, Object> map = call.argument("habit");
                if (map == null) throw new IllegalArgumentException("Missing habit");
                HabitEntity habit = ModelMapper.mapToHabit(map);
                habitRepository.updateHabit(habit);
                saveScheduleForHabit(map, habit, true);
                if (reminderScheduler != null) {
                    reminderScheduler.cancelHabitReminder(habit.id);
                    if (habit.isReminderEnabled && !habit.isArchived) {
                        reminderScheduler.scheduleForHabit(habit, settingsRepository);
                    }
                }
                return null;
            }
            case "archiveHabit": {
                String id = call.argument("id");
                if (id == null) throw new IllegalArgumentException("Missing id");
                habitRepository.archiveHabit(id, System.currentTimeMillis());
                if (reminderScheduler != null) {
                    reminderScheduler.cancelHabitReminder(id);
                }
                return null;
            }
            case "restoreHabit": {
                String id = call.argument("id");
                if (id == null) throw new IllegalArgumentException("Missing id");
                habitRepository.restoreHabit(id, System.currentTimeMillis());
                if (reminderScheduler != null) {
                    HabitEntity habit = habitRepository.getHabit(id);
                    if (habit != null && habit.isReminderEnabled) {
                        reminderScheduler.scheduleForHabit(habit, settingsRepository);
                    }
                }
                return null;
            }
            case "deleteHabit": {
                String id = call.argument("id");
                if (id == null) throw new IllegalArgumentException("Missing id");
                habitRepository.deleteHabit(id);
                if (reminderScheduler != null) {
                    reminderScheduler.cancelHabitReminder(id);
                }
                return null;
            }
            case "getHabit": {
                String id = call.argument("id");
                if (id == null) throw new IllegalArgumentException("Missing id");
                HabitEntity entity = habitRepository.getHabit(id);
                if (entity == null) return null;
                Map<String, Object> habitMap = ModelMapper.habitToMap(entity);
                attachSchedule(habitMap, entity, LocalDate.now().toEpochDay());
                return habitMap;
            }
            case "getHabits":
                return habitsWithSchedules(habitRepository.getAllHabits());
            case "getActiveHabits":
                return habitsWithSchedules(habitRepository.getActiveHabits());
            case "getArchivedHabits":
                return habitsWithSchedules(habitRepository.getArchivedHabits());
            case "getHabitSchedule": {
                String habitId = call.argument("habitId");
                if (habitId == null) throw new IllegalArgumentException("Missing habitId");
                Long dateMillis = getLongArg(call, "dateMillis");
                long epochDay = dateMillis == null ? LocalDate.now().toEpochDay()
                        : Instant.ofEpochMilli(dateMillis).atZone(ZoneId.systemDefault())
                                .toLocalDate().toEpochDay();
                HabitScheduleEntity schedule = habitRepository.getScheduleForDate(habitId, epochDay);
                return schedule == null ? null : ModelMapper.scheduleToMap(schedule);
            }
            case "getScheduleStatus": {
                String habitId = call.argument("habitId");
                if (habitId == null) throw new IllegalArgumentException("Missing habitId");
                Long dateMillis = getLongArg(call, "dateMillis");
                long epochDay = dateMillis == null ? LocalDate.now().toEpochDay()
                        : Instant.ofEpochMilli(dateMillis).atZone(ZoneId.systemDefault())
                                .toLocalDate().toEpochDay();
                HabitScheduleEntity schedule = habitRepository.getScheduleForDate(habitId, epochDay);
                if (schedule == null) return Collections.emptyMap();
                Map<String, Object> status = ModelMapper.scheduleToMap(schedule);
                List<HabitLogEntity> logs = habitRepository.getLogsForHabit(habitId);
                status.put("isScheduled", HabitScheduleEvaluator.isScheduled(schedule, epochDay));
                status.put("periodStatus", HabitScheduleEvaluator.periodStatus(
                        schedule, logs, epochDay, LocalDate.now().toEpochDay()));
                long periodStart = HabitScheduleEvaluator.periodStart(schedule, epochDay);
                long periodEnd = HabitScheduleEvaluator.periodEnd(schedule, epochDay);
                int completedCount = 0;
                for (HabitLogEntity log : logs) {
                    if (log.targetEpochDay >= periodStart && log.targetEpochDay <= periodEnd
                            && "completed".equals(log.status)) completedCount++;
                }
                status.put("completedCount", completedCount);
                status.put("periodStartEpochDay", periodStart);
                status.put("periodEndEpochDay", periodEnd);
                return status;
            }
            case "saveHabitSchedule": {
                Map<String, Object> map = call.argument("schedule");
                if (map == null) throw new IllegalArgumentException("Missing schedule");
                HabitScheduleEntity schedule = ModelMapper.mapToSchedule(map);
                if (habitRepository.getHabit(schedule.habitId) == null) {
                    throw new IllegalArgumentException("Unknown habit");
                }
                habitRepository.saveSchedule(schedule);
                return ModelMapper.scheduleToMap(schedule);
            }
            case "getScheduledHabits": {
                Long dateMillis = getLongArg(call, "dateMillis");
                long epochDay = dateMillis == null ? LocalDate.now().toEpochDay()
                        : Instant.ofEpochMilli(dateMillis).atZone(ZoneId.systemDefault())
                                .toLocalDate().toEpochDay();
                List<Map<String, Object>> scheduled = new ArrayList<>();
                for (HabitEntity habit : habitRepository.getActiveHabits()) {
                    HabitScheduleEntity schedule = habitRepository.getScheduleForDate(habit.id, epochDay);
                    if (schedule != null && HabitScheduleEvaluator.isScheduled(schedule, epochDay)) {
                        Map<String, Object> row = ModelMapper.habitToMap(habit);
                        row.put("schedule", ModelMapper.scheduleToMap(schedule));
                        scheduled.add(row);
                    }
                }
                return scheduled;
            }
            case "saveHabitLog": {
                Map<String, Object> map = call.argument("log");
                if (map == null) throw new IllegalArgumentException("Missing log");
                habitRepository.saveHabitLog(ModelMapper.mapToLog(map));
                return null;
            }
            case "saveHabitLogs": {
                List<Map<String, Object>> maps = call.argument("logs");
                if (maps == null) return null;
                List<HabitLogEntity> entities = new ArrayList<>(maps.size());
                for (Map<String, Object> m : maps) {
                    entities.add(ModelMapper.mapToLog(m));
                }
                habitRepository.saveHabitLogs(entities);
                return null;
            }
            case "logProgress": {
                String habitId = call.argument("habitId");
                if (habitId == null) throw new IllegalArgumentException("Missing habitId");
                Long targetDateMillis = getLongArg(call, "targetDateMillis");
                Integer value = call.argument("value");
                Integer valueDelta = call.argument("valueDelta");
                String status = call.argument("status");
                Boolean isFrozen = call.argument("isFrozen");
                String logId = call.argument("logId");
                HabitLogEntity saved = progressEvaluator.logProgress(
                        habitRepository, habitId, targetDateMillis,
                        value, valueDelta, status, isFrozen, logId
                );
                return ModelMapper.logToMap(saved);
            }
            case "getHabitLog": {
                String id = call.argument("id");
                if (id == null) throw new IllegalArgumentException("Missing id");
                HabitLogEntity log = habitRepository.getHabitLog(id);
                return log != null ? ModelMapper.logToMap(log) : null;
            }
            case "getLogsForHabit": {
                String habitId = call.argument("habitId");
                if (habitId == null) throw new IllegalArgumentException("Missing habitId");
                return ModelMapper.logsToMaps(habitRepository.getLogsForHabit(habitId));
            }
            case "getLogsForDate": {
                Long dateMillis = getLongArg(call, "dateMillis");
                if (dateMillis == null) throw new IllegalArgumentException("Missing dateMillis");
                ZoneId zone = ZoneId.systemDefault();
                LocalDate date = Instant.ofEpochMilli(dateMillis).atZone(zone).toLocalDate();
                long start = date.atStartOfDay(zone).toInstant().toEpochMilli();
                long end = date.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli() - 1;
                return ModelMapper.logsToMaps(habitRepository.getLogsForDateRange(start, end, null));
            }
            case "getLogsForDateRange": {
                Long startMillis = getLongArg(call, "startMillis");
                Long endMillis = getLongArg(call, "endMillis");
                if (startMillis == null || endMillis == null) {
                    throw new IllegalArgumentException("Missing startMillis or endMillis");
                }
                List<String> habitIds = call.argument("habitIds");
                return ModelMapper.logsToMaps(
                        habitRepository.getLogsForDateRange(startMillis, endMillis, habitIds));
            }
            case "getLogsForHabits": {
                List<String> habitIds = call.argument("habitIds");
                if (habitIds == null || habitIds.isEmpty()) return Collections.emptyList();
                return ModelMapper.logsToMaps(habitRepository.getLogsForHabits(habitIds));
            }
            case "getLogsForHabitAndDateRange": {
                String habitId = call.argument("habitId");
                Long startMillis = getLongArg(call, "startMillis");
                Long endMillis = getLongArg(call, "endMillis");
                if (habitId == null || startMillis == null || endMillis == null) {
                    throw new IllegalArgumentException("Missing habitId/startMillis/endMillis");
                }
                return ModelMapper.logsToMaps(
                        habitRepository.getLogsForHabitAndDateRange(habitId, startMillis, endMillis));
            }
            case "deleteHabitLog": {
                String id = call.argument("id");
                if (id == null) throw new IllegalArgumentException("Missing id");
                habitRepository.deleteHabitLog(id);
                return null;
            }
            case "updateProgressForDate": {
                String habitId = call.argument("habitId");
                Long dateMillis = getLongArg(call, "targetDateMillis");
                if (habitId == null || dateMillis == null) {
                    throw new IllegalArgumentException("Missing habitId/targetDateMillis");
                }
                LocalDate date = Instant.ofEpochMilli(dateMillis).atZone(ZoneId.systemDefault()).toLocalDate();
                LocalDate today = LocalDate.now();
                if (date.isAfter(today)) throw new IllegalArgumentException("Future dates cannot be edited");
                long epochDay = date.toEpochDay();
                HabitLogEntity existing = habitRepository.getLogForHabitAndDate(habitId, epochDay);
                HabitEntity habit = habitRepository.getHabit(habitId);
                if (habit == null) throw new IllegalArgumentException("Unknown habit");
                String id = existing == null ? habitId + "-" + epochDay : existing.id;
                Integer currentValue = call.argument("currentValue");
                String status = call.argument("status");
                String normalizedStatus = status == null ? "completed" : status;
                if (currentValue != null && currentValue < 0) {
                    throw new IllegalArgumentException("Progress value cannot be negative");
                }
                if (!"completed".equals(normalizedStatus)
                        && !"inProgress".equals(normalizedStatus)
                        && !"failed".equals(normalizedStatus)
                        && !"skipped".equals(normalizedStatus)) {
                    throw new IllegalArgumentException("Invalid progress status");
                }
                HabitScheduleEntity schedule = habitRepository.getScheduleForDate(habitId, epochDay);
                if (schedule == null) {
                    String legacyType = "weekly".equals(habit.frequency) ? "weekly_target"
                            : "monthly".equals(habit.frequency) ? "monthly_target" : "daily";
                    schedule = new HabitScheduleEntity("fallback-" + habitId, habitId,
                            legacyType, 1, 1, 0, habit.startDateEpochDay, null);
                }
                if (existing == null && !HabitScheduleEvaluator.isScheduled(schedule, epochDay)) {
                    throw new IllegalArgumentException("Habit is not scheduled on this date");
                }
                Boolean frozen = call.argument("isFrozen");
                HabitLogEntity log = new HabitLogEntity(id, habitId,
                        date.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli(),
                        normalizedStatus,
                        currentValue == null ? (existing == null ? 1 : existing.currentValue) : currentValue,
                        frozen != null ? frozen : (existing != null && existing.isFrozen),
                        epochDay, existing == null ? null : existing.completedAtMillis);
                habitRepository.updateProgressForDate(log);
                return ModelMapper.logToMap(log);
            }
            case "deleteProgressForDate": {
                String habitId = call.argument("habitId");
                Long dateMillis = getLongArg(call, "targetDateMillis");
                if (habitId == null || dateMillis == null) {
                    throw new IllegalArgumentException("Missing habitId/targetDateMillis");
                }
                LocalDate date = Instant.ofEpochMilli(dateMillis).atZone(ZoneId.systemDefault()).toLocalDate();
                if (date.isAfter(LocalDate.now())) throw new IllegalArgumentException("Future dates cannot be edited");
                habitRepository.deleteProgressForDate(habitId, date.toEpochDay());
                return null;
            }
            case "calculateStreak": {
                String habitId = call.argument("habitId");
                if (habitId == null) throw new IllegalArgumentException("Missing habitId");
                Long refMillis = getLongArg(call, "referenceDateMillis");
                Boolean isVacation = call.argument("isVacationModeActive");
                boolean vacation = isVacation != null && isVacation;
                StreakInfo info = streakCalculator.execute(habitRepository, habitId, refMillis, vacation);
                return ModelMapper.streakInfoToMap(info);
            }
            case "getDailyCompletion": {
                Long targetDateMillis = getLongArg(call, "targetDateMillis");
                DailyCompletionStats stats = dailyCompletionCalculator.execute(
                        habitRepository, targetDateMillis);
                return ModelMapper.dailyCompletionToMap(stats);
            }
            case "isVacationModeEnabled":
                return settingsRepository.isVacationModeEnabled();
            case "setVacationMode": {
                Boolean enabled = call.argument("enabled");
                settingsRepository.setVacationModeEnabled(enabled != null && enabled);
                if (reminderScheduler != null) {
                    reminderScheduler.reconcileReminders(habitRepository, settingsRepository);
                }
                return null;
            }
            case "hasNotificationPermissions":
                return reminderScheduler != null && reminderScheduler.hasNotificationPermission();
            case "reconcileReminders":
                if (reminderScheduler != null) {
                    reminderScheduler.reconcileReminders(habitRepository, settingsRepository);
                }
                return null;
            case "showNotificationNow": {
                if (reminderScheduler == null) return null;
                Integer id = call.argument("id");
                String title = call.argument("title");
                String body = call.argument("body");
                String payload = call.argument("payload");
                reminderScheduler.showNotificationNow(
                        id != null ? id : 0,
                        title != null ? title : "Habit Tracker",
                        body != null ? body : "",
                        payload
                );
                return null;
            }
            case "scheduleNotification": {
                if (reminderScheduler == null) return null;
                Integer id = call.argument("id");
                String title = call.argument("title");
                String body = call.argument("body");
                Long scheduledMillis = getLongArg(call, "scheduledDateMillis");
                String payload = call.argument("payload");
                if (scheduledMillis != null) {
                    reminderScheduler.scheduleAlarm(
                            id != null ? id : 0,
                            title != null ? title : "Habit Tracker",
                            body != null ? body : "",
                            scheduledMillis,
                            payload
                    );
                }
                return null;
            }
            case "cancelNotification": {
                Integer id = call.argument("id");
                if (reminderScheduler != null && id != null) {
                    reminderScheduler.cancelNotification(id);
                }
                return null;
            }
            case "cancelAllNotifications":
                if (reminderScheduler != null) {
                    reminderScheduler.cancelAllNotifications(habitRepository);
                }
                return null;
            case "exportBackupJson":
                return new BackupManager().exportJson(habitRepository, settingsRepository);
            case "importBackupJson": {
                String json = call.argument("json");
                if (json == null) throw new IllegalArgumentException("Missing json");
                return importBackupJsonSync(json).toMap();
            }
            default:
                throw new IllegalArgumentException("Unsupported method: " + call.method);
        }
    }

    @NonNull
    public BackupManager.ImportResult importBackupJsonSync(@NonNull String json) {
        BackupManager.ImportResult res = new BackupManager()
                .importJson(habitRepository, settingsRepository, json);
        if (reminderScheduler != null) {
            reminderScheduler.reconcileReminders(habitRepository, settingsRepository);
        }
        onTableChanged("habits");
        onTableChanged("logs");
        onTableChanged("settings");
        return res;
    }

    @SuppressWarnings("unchecked")
    private void saveScheduleForHabit(
            @NonNull Map<String, Object> habitMap,
            @NonNull HabitEntity habit,
            boolean onlyWhenProvided) {
        Object rawSchedule = habitMap.get("schedule");
        if (rawSchedule instanceof Map) {
            Map<String, Object> scheduleMap = new HashMap<>((Map<String, Object>) rawSchedule);
            scheduleMap.put("habitId", habit.id);
            HabitScheduleEntity schedule = ModelMapper.mapToSchedule(scheduleMap);
            HabitScheduleEntity current = habitRepository.getScheduleForDate(
                    habit.id, LocalDate.now().toEpochDay());
            if (onlyWhenProvided && current != null
                    && current.scheduleType.equals(schedule.scheduleType)
                    && current.targetCount == schedule.targetCount
                    && current.intervalDays == schedule.intervalDays
                    && current.weekdaysMask == schedule.weekdaysMask
                    && current.effectiveFromEpochDay == schedule.effectiveFromEpochDay) return;
            habitRepository.saveSchedule(schedule);
            return;
        }
        if (onlyWhenProvided && !habitRepository.getSchedulesForHabit(habit.id).isEmpty()) return;
        String type = "daily";
        if ("weekly".equals(habit.frequency)) type = "weekly_target";
        if ("monthly".equals(habit.frequency)) type = "monthly_target";
        habitRepository.saveSchedule(new HabitScheduleEntity(
                "legacy-" + habit.id, habit.id, type, 1, 1, 0,
                habit.startDateEpochDay, null));
    }

    @NonNull
    private List<Map<String, Object>> habitsWithSchedules(@NonNull List<HabitEntity> habits) {
        List<Map<String, Object>> maps = ModelMapper.habitsToMaps(habits);
        long today = LocalDate.now().toEpochDay();
        for (int i = 0; i < maps.size(); i++) attachSchedule(maps.get(i), habits.get(i), today);
        return maps;
    }

    private void attachSchedule(@NonNull Map<String, Object> map,
                                @NonNull HabitEntity habit,
                                long epochDay) {
        HabitScheduleEntity schedule = habitRepository.getScheduleForDate(habit.id, epochDay);
        if (schedule == null) {
            List<HabitScheduleEntity> schedules = habitRepository.getSchedulesForHabit(habit.id);
            if (!schedules.isEmpty()) schedule = schedules.get(0);
        }
        if (schedule != null) map.put("schedule", ModelMapper.scheduleToMap(schedule));
    }

    @Nullable
    private static Long getLongArg(@NonNull MethodCall call, @NonNull String key) {
        Object val = call.argument(key);
        return val instanceof Number ? ((Number) val).longValue() : null;
    }
}
