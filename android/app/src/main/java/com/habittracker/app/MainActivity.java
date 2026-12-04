package com.habittracker.app;

import androidx.annotation.NonNull;

import com.habittracker.app.bridge.HabitChannelHandler;
import com.habittracker.app.data.db.AppDatabase;
import com.habittracker.app.data.db.HabitRepository;
import com.habittracker.app.data.db.LegacyDriftImporter;
import com.habittracker.app.data.db.SettingsRepository;

import io.flutter.embedding.android.FlutterActivity;
import io.flutter.embedding.engine.FlutterEngine;
import io.flutter.plugin.common.EventChannel;
import io.flutter.plugin.common.MethodChannel;

public class MainActivity extends FlutterActivity {

    private HabitChannelHandler channelHandler;

    @Override
    public void configureFlutterEngine(@NonNull FlutterEngine flutterEngine) {
        super.configureFlutterEngine(flutterEngine);

        AppDatabase db = AppDatabase.getInstance(getApplicationContext());
        HabitRepository habitRepository = new HabitRepository(db);
        SettingsRepository settingsRepository = new SettingsRepository(getApplicationContext());
        channelHandler = new HabitChannelHandler(habitRepository, settingsRepository);

        new MethodChannel(
                flutterEngine.getDartExecutor().getBinaryMessenger(),
                HabitChannelHandler.METHOD_CHANNEL
        ).setMethodCallHandler(channelHandler);

        new EventChannel(
                flutterEngine.getDartExecutor().getBinaryMessenger(),
                HabitChannelHandler.CHANGES_EVENT_CHANNEL
        ).setStreamHandler(channelHandler);

        // Run one-time idempotent Drift/SharedPreferencesAsync import on background executor
        AppDatabase.databaseWriteExecutor.execute(() -> {
            LegacyDriftImporter importer = new LegacyDriftImporter(
                    getApplicationContext(), db, settingsRepository);
            boolean imported = importer.importIfNeeded();
            if (imported) {
                channelHandler.onTableChanged("habits");
                channelHandler.onTableChanged("logs");
                channelHandler.onTableChanged("settings");
            }
        });
    }
}
