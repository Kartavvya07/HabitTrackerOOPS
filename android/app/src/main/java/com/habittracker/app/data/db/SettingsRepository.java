package com.habittracker.app.data.db;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/**
 * Native Java repository for app settings (such as vacation mode and migration flags).
 */
public class SettingsRepository {

    public static final String PREFS_NAME = "habit_tracker_settings";
    public static final String KEY_VACATION_MODE = "vacation_mode_enabled";
    public static final String KEY_LEGACY_IMPORT_DONE = "legacy_drift_import_done";
    private static final String KEY_INTRO_COMPLETE = "intro_complete";

    private final SharedPreferences prefs;
    @Nullable
    private HabitRepository.TableChangeListener changeListener;

    public SettingsRepository(@NonNull Context context) {
        this.prefs = context.getApplicationContext()
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public void setChangeListener(@Nullable HabitRepository.TableChangeListener listener) {
        this.changeListener = listener;
    }

    public boolean isVacationModeEnabled() {
        return prefs.getBoolean(KEY_VACATION_MODE, false);
    }

    public void setVacationModeEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_VACATION_MODE, enabled).apply();
        HabitRepository.TableChangeListener listener = this.changeListener;
        if (listener != null) {
            listener.onTableChanged("settings");
        }
    }

    public boolean isLegacyImportDone() {
        return prefs.getBoolean(KEY_LEGACY_IMPORT_DONE, false);
    }

    public boolean isDarkMode() {
        return prefs.getBoolean("dark_mode", false);
    }

    public void setDarkMode(boolean dark) {
        prefs.edit().putBoolean("dark_mode", dark).apply();
    }

    public String getProfileName() {
        return prefs.getString("profile_name", "");
    }

    public void setProfileName(@NonNull String name) {
        prefs.edit().putString("profile_name", name.trim()).apply();
    }

    public boolean isIntroComplete() {
        return prefs.getBoolean(KEY_INTRO_COMPLETE, false);
    }

    public void completeIntro() {
        prefs.edit().putBoolean(KEY_INTRO_COMPLETE, true).apply();
    }

    public void setLegacyImportDone(boolean done) {
        prefs.edit().putBoolean(KEY_LEGACY_IMPORT_DONE, done).apply();
    }
}
