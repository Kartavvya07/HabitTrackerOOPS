package com.habittracker.app;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.util.Log;

import androidx.room.InvalidationTracker;

import com.habittracker.app.data.db.AppDatabase;
import com.habittracker.app.data.db.HabitRepository;
import com.habittracker.app.data.db.LegacyDriftImporter;
import com.habittracker.app.data.db.MySqlSync;
import com.habittracker.app.data.db.SettingsRepository;
import com.habittracker.app.domain.BackupManager;
import com.habittracker.app.domain.HabitActions;
import com.habittracker.app.reminders.AlarmRingService;
import com.habittracker.app.reminders.ReminderScheduler;
import com.habittracker.app.ui.FocusScreen;
import com.habittracker.app.ui.HabitScreens;
import com.habittracker.app.ui.SettingsScreens;
import com.habittracker.app.ui.Ui;
import com.habittracker.app.widget.HabitWidgetProvider;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

public final class MainActivity extends Activity {
    private static final int NOTIFICATIONS = 1001;
    private static final int EXPORT = 1002;
    private static final int IMPORT = 1003;
    private static final int SOUND = 1004;
    private static final ExecutorService APP_IO = Executors.newSingleThreadExecutor();

    public AppDatabase db;
    public HabitRepository habits;
    public SettingsRepository settings;
    public ReminderScheduler reminders;
    public HabitActions actions;
    public MySqlSync sync;
    public Ui ui;

    private final ArrayDeque<Runnable> screens = new ArrayDeque<>();
    private HabitScreens habitScreens;
    private SettingsScreens settingsScreens;
    private FocusScreen focus;
    private int tab;
    private Runnable refresh;
    private Runnable backAction;
    private Consumer<Boolean> permissionResult;
    private Consumer<String> soundResult;
    private final InvalidationTracker.Observer observer = new InvalidationTracker.Observer(
            "habits", "habit_logs", "habit_schedules") {
        @Override public void onInvalidated(Set<String> tables) {
            HabitWidgetProvider.requestRefresh(getApplicationContext());
            runOnUiThread(MainActivity.this::refreshData);
        }
    };

    @Override protected void onCreate(Bundle state) {
        settings = new SettingsRepository(this);
        setTheme(settings.isDarkMode() ? R.style.AppThemeDark : R.style.AppTheme);
        super.onCreate(state);
        if (Build.VERSION.SDK_INT >= 33) {
            getOnBackInvokedDispatcher().registerOnBackInvokedCallback(
                    android.window.OnBackInvokedDispatcher.PRIORITY_DEFAULT, this::onBackPressed);
        }
        ui = new Ui(this);
        db = AppDatabase.getInstance(this);
        habits = new HabitRepository(db);
        actions = new HabitActions(this, habits, settings);
        reminders = new ReminderScheduler(this);
        reminders.ensureNotificationChannel();
        habitScreens = new HabitScreens(this);
        settingsScreens = new SettingsScreens(this);
        focus = new FocusScreen(this);
        if (state != null) tab = state.getInt("tab");
        ui.page("Habit Tracker").addView(ui.text("Loading…", 16));
        initialize();
    }

    private void initialize() {
        run(() -> {
            db.getInvalidationTracker().addObserver(observer);
            MySqlSync mysql = MySqlSync.get(getApplicationContext());
            new LegacyDriftImporter(getApplicationContext(), db, settings).importIfNeeded();
            reminders.reconcileReminders(habits, settings);
            return mysql;
        }, mysql -> {
            sync = mysql;
            sync.schedule(2);
            home();
            if (!settings.isIntroComplete()) open(() -> settingsScreens.welcome(false));
        }, error -> {
            var page = ui.page("Habit Tracker");
            page.addView(ui.text("Could not open your habits", 18));
            page.addView(ui.button("Retry", this::initialize));
            report(error);
        });
    }

    @Override protected void onResume() {
        super.onResume();
        if (sync != null) sync.schedule(2);
        refreshData();
    }

    @Override protected void onSaveInstanceState(Bundle state) {
        state.putInt("tab", tab);
        super.onSaveInstanceState(state);
    }

    @Override protected void onDestroy() {
        if (db != null) APP_IO.execute(() -> db.getInvalidationTracker().removeObserver(observer));
        if (focus != null) focus.dispose();
        if (habitScreens != null) habitScreens.dispose();
        super.onDestroy();
    }

    private void refreshData() {
        if (!isDestroyed() && refresh != null) refresh.run();
    }

    public void onDataChanged(Runnable action) {
        refresh = action;
    }

    public void onBack(Runnable action) {
        backAction = action;
    }

    public void open(Runnable screen) {
        screens.push(screen);
        render();
    }

    public boolean isHome() {
        return screens.size() <= 1;
    }

    public void render() {
        refresh = null;
        backAction = null;
        if (!screens.isEmpty()) screens.peek().run();
    }

    public void back() {
        if (screens.size() > 1) {
            screens.pop();
            render();
        } else if (tab != 0) {
            tab = 0;
            render();
        } else {
            finish();
        }
    }

    @Override public void onBackPressed() {
        if (backAction != null) backAction.run();
        else back();
    }

    public void home() {
        screens.clear();
        screens.push(() -> {
            switch (tab) {
                case 1 -> focus.show();
                case 2 -> settingsScreens.profile();
                default -> habitScreens.dashboard();
            }
            ui.navigation(tab, index -> {
                tab = index;
                render();
            });
        });
        render();
    }

    public void editHabit(com.habittracker.app.data.db.HabitEntity habit) {
        var editor = new com.habittracker.app.ui.HabitEditor(this, habit);
        open(editor::show);
    }

    public void archives() { open(habitScreens::archived); }
    public void settingsScreen() { open(settingsScreens::settings); }

    public void toggleTheme() {
        settings.setDarkMode(!settings.isDarkMode());
        setTheme(settings.isDarkMode() ? R.style.AppThemeDark : R.style.AppTheme);
        render();
    }

    public <T> void run(Callable<T> job, Consumer<T> done) {
        run(job, done, this::report);
    }

    public <T> void run(Callable<T> job, Consumer<T> done, Consumer<Exception> failed) {
        APP_IO.execute(() -> {
            try {
                T result = job.call();
                runOnUiThread(() -> { if (!isDestroyed() && !isFinishing()) done.accept(result); });
            } catch (Exception error) {
                runOnUiThread(() -> { if (!isDestroyed() && !isFinishing()) failed.accept(error); });
            }
        });
    }

    public void report(Exception error) {
        Log.w("HabitTracker", "Operation failed", error);
        ui.toast(error instanceof IllegalArgumentException && error.getMessage() != null
                ? error.getMessage() : "Could not finish the operation. Try again.");
    }

    public void requestNotifications(Consumer<Boolean> done) {
        if (reminders.hasNotificationPermission()) {
            done.accept(true);
        } else if (Build.VERSION.SDK_INT >= 33 &&
                checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            permissionResult = done;
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, NOTIFICATIONS);
        } else {
            done.accept(false);
        }
    }

    @Override public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grants) {
        super.onRequestPermissionsResult(requestCode, permissions, grants);
        if (requestCode == NOTIFICATIONS && permissionResult != null) {
            var callback = permissionResult;
            permissionResult = null;
            callback.accept(reminders.hasNotificationPermission());
        }
    }

    public void openSystemSettings(String action) {
        try {
            startActivity(new Intent(action, Uri.fromParts("package", getPackageName(), null)));
        } catch (RuntimeException error) {
            report(error);
        }
    }

    public String soundName(String value) {
        Uri sound = AlarmRingService.soundUri(value);
        if (sound == null || Settings.System.DEFAULT_ALARM_ALERT_URI.equals(sound)) return "Device default";
        try {
            var ringtone = RingtoneManager.getRingtone(this, sound);
            return ringtone == null ? "Device default" : ringtone.getTitle(this);
        } catch (RuntimeException error) {
            return "Device default";
        }
    }

    public void pickSound(String selected, Consumer<String> done) {
        Uri sound = AlarmRingService.soundUri(selected);
        Uri fallback = Settings.System.DEFAULT_ALARM_ALERT_URI;
        Intent picker = new Intent(RingtoneManager.ACTION_RINGTONE_PICKER)
                .putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_ALARM)
                .putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true)
                .putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, false)
                .putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, sound == null ? fallback : sound);
        soundResult = done;
        launchPicker(picker, SOUND);
    }

    public void backup(boolean export) {
        Intent picker = new Intent(export ? Intent.ACTION_CREATE_DOCUMENT : Intent.ACTION_OPEN_DOCUMENT)
                .addCategory(Intent.CATEGORY_OPENABLE).setType("application/json");
        if (export) picker.putExtra(Intent.EXTRA_TITLE, "habit-tracker-backup-" + java.time.LocalDate.now() + ".json");
        else picker.putExtra(Intent.EXTRA_MIME_TYPES,
                new String[]{"application/json", "text/plain", "application/octet-stream"});
        launchPicker(picker, export ? EXPORT : IMPORT);
    }

    private void launchPicker(Intent intent, int request) {
        try { startActivityForResult(intent, request); }
        catch (RuntimeException error) { report(error); }
    }

    @Override protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        if (request == SOUND) {
            var callback = soundResult;
            soundResult = null;
            if (callback != null && result == RESULT_OK && data != null) {
                Uri sound = data.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI);
                callback.accept(sound == null ? null : sound.toString());
            }
            return;
        }
        if (result != RESULT_OK || data == null || data.getData() == null) return;
        Uri uri = data.getData();
        var backup = new BackupManager();
        if (request == EXPORT) {
            run(() -> {
                String json = db.runInTransaction(() -> backup.exportJson(habits, settings));
                try (OutputStream stream = getContentResolver().openOutputStream(uri, "wt")) {
                    if (stream == null) throw new IllegalStateException("Could not open backup destination");
                    stream.write(json.getBytes(StandardCharsets.UTF_8));
                }
                return null;
            }, ignored -> ui.toast("Backup exported successfully"));
        } else if (request == IMPORT) {
            run(() -> {
                try (InputStream stream = getContentResolver().openInputStream(uri);
                     ByteArrayOutputStream bytes = new ByteArrayOutputStream()) {
                    if (stream == null) throw new IllegalStateException("Could not open backup file");
                    byte[] buffer = new byte[8192];
                    int count;
                    while ((count = stream.read(buffer)) != -1) bytes.write(buffer, 0, count);
                    var imported = backup.importJson(habits, settings, bytes.toString("UTF-8"));
                    reminders.reconcileReminders(habits, settings);
                    return imported;
                }
            }, imported -> {
                ui.toast("Imported " + imported.habitsImported + " habits and " + imported.logsImported + " logs");
                render();
            });
        }
    }
}
