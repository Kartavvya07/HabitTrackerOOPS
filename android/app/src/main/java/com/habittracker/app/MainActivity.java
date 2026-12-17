package com.habittracker.app;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.media.RingtoneManager;
import android.provider.Settings;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.habittracker.app.bridge.HabitChannelHandler;
import com.habittracker.app.data.db.AppDatabase;
import com.habittracker.app.data.db.HabitRepository;
import com.habittracker.app.data.db.LegacyDriftImporter;
import com.habittracker.app.data.db.MySqlSync;
import com.habittracker.app.data.db.SettingsRepository;
import com.habittracker.app.domain.BackupManager;
import com.habittracker.app.reminders.AlarmRingService;
import com.habittracker.app.reminders.ReminderScheduler;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

import io.flutter.embedding.android.FlutterActivity;
import io.flutter.embedding.engine.FlutterEngine;
import io.flutter.plugin.common.EventChannel;
import io.flutter.plugin.common.MethodChannel;

public class MainActivity extends FlutterActivity {

    private static final int REQUEST_POST_NOTIFICATIONS = 1001;
    private static final int REQUEST_CREATE_BACKUP = 1002;
    private static final int REQUEST_OPEN_BACKUP = 1003;
    private static final int REQUEST_ALARM_SOUND = 1004;

    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private HabitChannelHandler channelHandler;
    private ReminderScheduler reminderScheduler;

    @Nullable
    private MethodChannel.Result pendingPermissionResult;
    @Nullable
    private MethodChannel.Result pendingBackupResult;
    @Nullable
    private MethodChannel.Result pendingAlarmSoundResult;
    @Nullable
    private String pendingExportJson;

    @Override
    protected void onResume() {
        super.onResume();
        if (channelHandler != null) {
            channelHandler.onTableChanged("logs");
            MySqlSync.get(this).schedule(2);
        }
    }

    @Override
    protected void onDestroy() {
        MySqlSync.get(this).setRefresh(null);
        super.onDestroy();
    }

    @Override
    public void configureFlutterEngine(@NonNull FlutterEngine flutterEngine) {
        super.configureFlutterEngine(flutterEngine);

        AppDatabase db = AppDatabase.getInstance(getApplicationContext());
        HabitRepository habitRepository = new HabitRepository(db);
        SettingsRepository settingsRepository = new SettingsRepository(getApplicationContext());
        reminderScheduler = new ReminderScheduler(getApplicationContext());
        reminderScheduler.ensureNotificationChannel();

        channelHandler = new HabitChannelHandler(
                habitRepository,
                settingsRepository,
                reminderScheduler,
                this::requestNotificationPermission
        );
        channelHandler.setAppContext(getApplicationContext());
        MySqlSync sync = MySqlSync.get(this);
        sync.setRefresh(() -> {
            channelHandler.onTableChanged("habits");
            channelHandler.onTableChanged("logs");
            channelHandler.onTableChanged("schedules");
        });
        channelHandler.setBackupFileLauncher(new HabitChannelHandler.BackupFileLauncher() {
            @Override
            public void exportBackupToFile(
                    @NonNull String jsonContent,
                    @NonNull String suggestedFileName,
                    @NonNull MethodChannel.Result result) {
                launchCreateBackupPicker(jsonContent, suggestedFileName, result);
            }

            @Override
            public void importBackupFromFile(@NonNull MethodChannel.Result result) {
                launchOpenBackupPicker(result);
            }
        });

        new MethodChannel(
                flutterEngine.getDartExecutor().getBinaryMessenger(),
                HabitChannelHandler.METHOD_CHANNEL
        ).setMethodCallHandler((call, result) -> {
            switch (call.method) {
                case "focus":
                    AppDatabase.databaseWriteExecutor.execute(() -> {
                        try {
                            result.success(com.habittracker.app.bridge.FocusBridge.handle(db.focusDao(), call));
                        } catch (Exception error) {
                            result.error("focus", error.getMessage(), null);
                        }
                    });
                    break;
                case "mysqlStatus":
                    result.success(sync.status());
                    break;
                case "mysqlSync":
                    sync.run(call.argument("url"), call.argument("key"), result::success);
                    break;
                case "pickHabitAlarmSound":
                    pickAlarmSound(call.argument("uri"), result);
                    break;
                case "habitAlarmSoundName": {
                    String uri = call.argument("uri");
                    result.success(alarmSoundName(AlarmRingService.soundUri(uri)));
                    break;
                }
                case "canScheduleHabitAlarm":
                    result.success(reminderScheduler.canScheduleExactAlarms());
                    break;
                case "openHabitAlarmSettings":
                    try {
                        if (Build.VERSION.SDK_INT >= 31 && !reminderScheduler.canScheduleExactAlarms()) {
                            startActivity(new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                                    Uri.fromParts("package", getPackageName(), null)));
                        }
                        result.success(null);
                    } catch (RuntimeException error) {
                        result.error("ALARM_SETTINGS", "Could not open alarm settings", null);
                    }
                    break;
                default:
                    channelHandler.onMethodCall(call, result);
            }
        });

        new EventChannel(
                flutterEngine.getDartExecutor().getBinaryMessenger(),
                HabitChannelHandler.CHANGES_EVENT_CHANNEL
        ).setStreamHandler(channelHandler);

        AppDatabase.databaseWriteExecutor.execute(() -> {
            LegacyDriftImporter importer = new LegacyDriftImporter(
                    getApplicationContext(), db, settingsRepository);
            boolean imported = importer.importIfNeeded();
            if (imported) {
                channelHandler.onTableChanged("habits");
                channelHandler.onTableChanged("logs");
                channelHandler.onTableChanged("settings");
            }
            reminderScheduler.reconcileReminders(habitRepository, settingsRepository);
        });
    }

    private void pickAlarmSound(@Nullable String current, MethodChannel.Result result) {
        if (pendingAlarmSoundResult != null) {
            result.error("BUSY", "The sound picker is already open", null);
            return;
        }
        Uri existing = AlarmRingService.soundUri(current);
        if (existing == null) existing = Settings.System.DEFAULT_ALARM_ALERT_URI;
        Intent picker = new Intent(RingtoneManager.ACTION_RINGTONE_PICKER)
                .putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_ALARM)
                .putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true)
                .putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, false)
                .putExtra(RingtoneManager.EXTRA_RINGTONE_DEFAULT_URI, Settings.System.DEFAULT_ALARM_ALERT_URI)
                .putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, existing);
        try {
            pendingAlarmSoundResult = result;
            startActivityForResult(picker, REQUEST_ALARM_SOUND);
        } catch (RuntimeException error) {
            pendingAlarmSoundResult = null;
            result.error("SOUND_PICKER", "The Android alarm sound picker is unavailable", null);
        }
    }

    private String alarmSoundName(@Nullable Uri sound) {
        if (sound == null || Settings.System.DEFAULT_ALARM_ALERT_URI.equals(sound)) {
            return "Device default";
        }
        try {
            var ringtone = RingtoneManager.getRingtone(this, sound);
            return ringtone == null ? "Device default" : ringtone.getTitle(this);
        } catch (RuntimeException unavailable) {
            return "Device default";
        }
    }

    private void launchCreateBackupPicker(
            @NonNull String jsonContent,
            @NonNull String suggestedFileName,
            @NonNull MethodChannel.Result result) {
        if (pendingBackupResult != null) {
            result.error("BUSY", "Another backup operation is already in progress", null);
            return;
        }
        pendingBackupResult = result;
        pendingExportJson = jsonContent;

        Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("application/json");
        intent.putExtra(Intent.EXTRA_TITLE, suggestedFileName);
        startActivityForResult(intent, REQUEST_CREATE_BACKUP);
    }

    private void launchOpenBackupPicker(@NonNull MethodChannel.Result result) {
        if (pendingBackupResult != null) {
            result.error("BUSY", "Another backup operation is already in progress", null);
            return;
        }
        pendingBackupResult = result;

        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("application/json");
        intent.putExtra(Intent.EXTRA_MIME_TYPES, new String[]{
                "application/json", "text/plain", "application/octet-stream"
        });
        startActivityForResult(intent, REQUEST_OPEN_BACKUP);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == REQUEST_ALARM_SOUND) {
            var result = pendingAlarmSoundResult;
            pendingAlarmSoundResult = null;
            if (result != null) {
                if (resultCode == Activity.RESULT_OK && data != null) {
                    Uri uri = data.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI);
                    Map<String, Object> sound = new HashMap<>();
                    sound.put("uri", uri == null ? null : uri.toString());
                    sound.put("name", alarmSoundName(uri));
                    result.success(sound);
                } else {
                    result.success(null);
                }
            }
            return;
        }

        if (requestCode != REQUEST_CREATE_BACKUP && requestCode != REQUEST_OPEN_BACKUP) {
            return;
        }

        MethodChannel.Result result = pendingBackupResult;
        String exportJson = pendingExportJson;
        pendingBackupResult = null;
        pendingExportJson = null;

        if (result == null) return;

        if (resultCode != Activity.RESULT_OK || data == null || data.getData() == null) {
            Map<String, Object> cancelled = new HashMap<>();
            cancelled.put("cancelled", true);
            result.success(cancelled);
            return;
        }

        Uri uri = data.getData();
        if (requestCode == REQUEST_CREATE_BACKUP) {
            AppDatabase.databaseWriteExecutor.execute(() -> {
                try (OutputStream os = getContentResolver().openOutputStream(uri)) {
                    if (os == null || exportJson == null) {
                        throw new IllegalStateException("Unable to open destination file");
                    }
                    os.write(exportJson.getBytes(StandardCharsets.UTF_8));
                    os.flush();
                    Map<String, Object> res = new HashMap<>();
                    res.put("cancelled", false);
                    mainHandler.post(() -> result.success(res));
                } catch (Exception e) {
                    mainHandler.post(() -> result.error("BACKUP_WRITE_ERROR", e.getMessage(), null));
                }
            });
        } else {
            AppDatabase.databaseWriteExecutor.execute(() -> {
                try (InputStream is = getContentResolver().openInputStream(uri);
                     ByteArrayOutputStream bos = new ByteArrayOutputStream()) {
                    if (is == null) {
                        throw new IllegalStateException("Unable to open selected file");
                    }
                    byte[] buf = new byte[4096];
                    int read;
                    while ((read = is.read(buf)) != -1) {
                        bos.write(buf, 0, read);
                    }
                    String json = bos.toString(StandardCharsets.UTF_8.name());
                    BackupManager.ImportResult importResult =
                            channelHandler.importBackupJsonSync(json);
                    Map<String, Object> res = importResult.toMap();
                    res.put("cancelled", false);
                    mainHandler.post(() -> result.success(res));
                } catch (IllegalArgumentException e) {
                    mainHandler.post(() -> result.error("INVALID_BACKUP", e.getMessage(), null));
                } catch (Exception e) {
                    mainHandler.post(() -> result.error("BACKUP_READ_ERROR", e.getMessage(), null));
                }
            });
        }
    }

    private void requestNotificationPermission(@NonNull MethodChannel.Result result) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                    == PackageManager.PERMISSION_GRANTED) {
                result.success(true);
                return;
            }
            if (pendingPermissionResult != null) {
                pendingPermissionResult.success(false);
            }
            pendingPermissionResult = result;
            ActivityCompat.requestPermissions(
                    this,
                    new String[]{Manifest.permission.POST_NOTIFICATIONS},
                    REQUEST_POST_NOTIFICATIONS
            );
        } else {
            result.success(reminderScheduler.hasNotificationPermission());
        }
    }

    @Override
    public void onRequestPermissionsResult(
            int requestCode,
            @NonNull String[] permissions,
            @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQUEST_POST_NOTIFICATIONS && pendingPermissionResult != null) {
            boolean granted = grantResults.length > 0
                    && grantResults[0] == PackageManager.PERMISSION_GRANTED;
            pendingPermissionResult.success(granted);
            pendingPermissionResult = null;
        }
    }
}
