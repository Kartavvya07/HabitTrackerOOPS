package com.habittracker.fx.data;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/** Persistent desktop settings stored under ~/.habittracker-fx/settings.properties. */
public final class SettingsStore {
    public static final Path APP_DIR = Path.of(System.getProperty("user.home"), ".habittracker-fx");
    private final Path file = APP_DIR.resolve("settings.properties");
    private final Properties props = new Properties();

    public SettingsStore() {
        if (Files.isRegularFile(file)) {
            try (InputStream in = Files.newInputStream(file)) {
                props.load(in);
            } catch (IOException ignored) {
                // Start with defaults if unreadable.
            }
        }
    }

    public boolean isDarkMode() { return Boolean.parseBoolean(props.getProperty("darkMode", "false")); }
    public void setDarkMode(boolean dark) { put("darkMode", Boolean.toString(dark)); }

    public boolean isVacationMode() { return Boolean.parseBoolean(props.getProperty("vacationMode", "false")); }
    public void setVacationMode(boolean enabled) { put("vacationMode", Boolean.toString(enabled)); }

    public boolean isIntroComplete() { return Boolean.parseBoolean(props.getProperty("introComplete", "false")); }
    public void setIntroComplete(boolean done) { put("introComplete", Boolean.toString(done)); }

    public String getProfileName() { return props.getProperty("profileName", ""); }
    public void setProfileName(String name) { put("profileName", name == null ? "" : name.trim()); }

    public boolean isJdbcEnabled() { return Boolean.parseBoolean(props.getProperty("jdbcEnabled", "false")); }
    public String getJdbcUrl() {
        return props.getProperty("jdbcUrl",
                "jdbc:mysql://127.0.0.1:3308/habit_tracker?sslMode=REQUIRED&tinyInt1isBit=false");
    }
    public String getJdbcUser() { return props.getProperty("jdbcUser", "habit_api"); }
    public String getJdbcPassword() { return props.getProperty("jdbcPassword", ""); }

    public void setJdbcConfig(boolean enabled, String url, String user, String password) {
        props.setProperty("jdbcEnabled", Boolean.toString(enabled));
        props.setProperty("jdbcUrl", url == null ? "" : url.trim());
        props.setProperty("jdbcUser", user == null ? "" : user.trim());
        props.setProperty("jdbcPassword", password == null ? "" : password);
        save();
    }

    private void put(String key, String value) {
        props.setProperty(key, value);
        save();
    }

    private void save() {
        try {
            Files.createDirectories(APP_DIR);
            try (OutputStream out = Files.newOutputStream(file)) {
                props.store(out, "Habit Tracker JavaFX Settings");
            }
        } catch (IOException ignored) {
            // Keep running in memory if filesystem is read-only.
        }
    }
}
