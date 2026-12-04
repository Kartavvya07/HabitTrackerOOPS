package com.habittracker.app;

import android.Manifest;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.habittracker.app.bridge.HabitChannelHandler;
import com.habittracker.app.data.db.AppDatabase;
import com.habittracker.app.data.db.HabitRepository;
import com.habittracker.app.data.db.LegacyDriftImporter;
import com.habittracker.app.data.db.SettingsRepository;
import com.habittracker.app.reminders.ReminderScheduler;

import io.flutter.embedding.android.FlutterActivity;
import io.flutter.embedding.engine.FlutterEngine;
import io.flutter.plugin.common.EventChannel;
import io.flutter.plugin.common.MethodChannel;

public class MainActivity extends FlutterActivity {

    private static final int REQUEST_POST_NOTIFICATIONS = 1001;

    private HabitChannelHandler channelHandler;
    private ReminderScheduler reminderScheduler;
    @Nullable
    private MethodChannel.Result pendingPermissionResult;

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

        new MethodChannel(
                flutterEngine.getDartExecutor().getBinaryMessenger(),
                HabitChannelHandler.METHOD_CHANNEL
        ).setMethodCallHandler(channelHandler);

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
