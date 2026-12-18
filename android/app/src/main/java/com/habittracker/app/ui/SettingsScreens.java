package com.habittracker.app.ui;

import android.app.AlertDialog;
import android.content.Intent;
import android.provider.Settings;
import android.text.InputFilter;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;

import com.habittracker.app.MainActivity;
import com.habittracker.app.R;

import java.text.DateFormat;
import java.util.Map;

public final class SettingsScreens {
    private final MainActivity app;
    private final Ui ui;

    public SettingsScreens(MainActivity app) {
        this.app = app;
        ui = app.ui;
    }

    public void profile() {
        var page = ui.page("Your profile");
        ui.themeAction();
        ui.bodyWidth(page, 600, 16);
        String name = app.settings.getProfileName();
        var avatar = name.isEmpty() ? ui.icon(Icon.PERSON_OUTLINE, 42, ui.onSelected())
                : ui.text(name.substring(0, name.offsetByCodePoints(0, 1))
                        .toUpperCase(java.util.Locale.getDefault()), 28);
        avatar.setGravity(Gravity.CENTER);
        avatar.setTextColor(ui.onSelected());
        avatar.setBackground(ui.shape(ui.selected(), 40));
        ui.gap(page, 16);
        var avatarLayout = new LinearLayout.LayoutParams(ui.dp(80), ui.dp(80));
        avatarLayout.gravity = Gravity.CENTER_HORIZONTAL;
        page.addView(avatar, avatarLayout);
        ui.gap(page, 14);
        var heading = ui.heading(name.isBlank() ? "My profile" : name, 24);
        heading.setGravity(Gravity.CENTER);
        page.addView(heading);
        var count = ui.detail("");
        count.setGravity(Gravity.CENTER);
        page.addView(count);
        Runnable refresh = () -> app.run(() -> app.habits.getActiveHabits().size(), total ->
                count.setText(total + (total == 1 ? " active habit" : " active habits")));
        app.onDataChanged(refresh);
        refresh.run();
        var edit = ui.textButton("Edit profile", () -> {
            var input = ui.edit("Display name", name, InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
            input.setFilters(new InputFilter[]{new InputFilter.LengthFilter(40)});
            new AlertDialog.Builder(app).setTitle("Edit profile").setView(input)
                    .setNegativeButton("Cancel", null).setPositiveButton("Save", (dialog, which) -> {
                        app.settings.setProfileName(input.getText().toString().trim());
                        app.render();
                    }).show();
        });
        var editLayout = new LinearLayout.LayoutParams(-2, -2);
        editLayout.gravity = Gravity.CENTER_HORIZONTAL;
        page.addView(edit, editLayout);
        ui.gap(page, 20);
        var links = ui.card(page);
        vacation(links);
        links.addView(ui.tile(Icon.ARCHIVE_OUTLINED, "Archived habits", null, Icon.CHEVRON_RIGHT, app::archives));
        links.addView(ui.tile(Icon.SETTINGS_OUTLINED, "Settings", null, Icon.CHEVRON_RIGHT, app::settingsScreen));
    }

    public void settings() {
        var page = ui.page("Settings");
        section(page, "Preferences");
        var personal = ui.card(page);
        vacation(personal);
        personal.addView(ui.tile(Icon.SYNC, "MySQL sync", null, Icon.CHEVRON_RIGHT, () -> app.open(this::mysql)));
        personal.addView(ui.tile(Icon.LANDSCAPE_OUTLINED, "Welcome guide", null, Icon.CHEVRON_RIGHT,
                () -> app.open(() -> welcome(false))));
        section(page, "Notifications");
        var notifications = ui.card(page);
        notifications.addView(ui.tile(Icon.NOTIFICATIONS_OUTLINED, "Notification Permissions",
                "Request system notification permissions", Icon.CHEVRON_RIGHT, () -> app.requestNotifications(granted -> {
            if (granted) ui.toast("Notifications enabled");
            else ui.confirm("Notifications are off", "Allow Habit Tracker notifications in Android Settings.",
                    "Open Settings", () -> {
                        if (android.os.Build.VERSION.SDK_INT >= 26) {
                            var intent = new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                                    .putExtra(Settings.EXTRA_APP_PACKAGE, app.getPackageName());
                            app.startActivity(intent);
                        } else app.openSystemSettings(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
                    });
        })));
        notifications.addView(ui.tile(Icon.BATTERY_ALERT, "Battery Optimization Guide",
                "Keep reminders working in the background", Icon.CHEVRON_RIGHT, () -> ui.confirm("Battery Optimization Guide",
                "Set app battery usage to Unrestricted or No restrictions.\n\n"
                + "If your phone supports it, enable Auto-start or Background execution.\n\n"
                + "On phones that offer this option, lock Habit Tracker in Recent Apps.",
                "Open Settings", () -> app.openSystemSettings(Settings.ACTION_APPLICATION_DETAILS_SETTINGS))));
        section(page, "Data");
        var backups = ui.card(page);
        backups.addView(ui.tile(Icon.DOWNLOAD_OUTLINED, "Export backup", "Save habits and logs as a JSON file",
                Icon.CHEVRON_RIGHT, () -> app.backup(true)));
        backups.addView(ui.tile(Icon.UPLOAD_OUTLINED, "Import backup", "Merge habits and logs from a JSON backup",
                Icon.CHEVRON_RIGHT, () -> ui.confirm("Import Backup",
                        "Merge habits and logs from a Habit Tracker JSON backup.", "Import", () -> app.backup(false))));
        section(page, "About");
        var about = ui.card(page);
        String version = null;
        try {
            version = "Version " + app.getPackageManager().getPackageInfo(app.getPackageName(), 0).versionName;
        } catch (android.content.pm.PackageManager.NameNotFoundException ignored) { }
        about.addView(ui.tile(Icon.INFO_OUTLINE, "Habit Tracker", version, null, null));
    }

    private void section(LinearLayout page, String name) {
        var heading = ui.heading(name, 14);
        heading.setTextColor(ui.accent());
        heading.setPadding(ui.dp(12), ui.dp(12), 0, ui.dp(8));
        page.addView(heading);
    }

    private void vacation(LinearLayout view) {
        var toggle = ui.toggle("", app.settings.isVacationModeEnabled());
        toggle.setContentDescription("Vacation Mode");
        var row = ui.tile(Icon.BEACH_ACCESS_OUTLINED, "Vacation Mode",
                "Pause streaks and notifications while away", null, () -> toggle.setChecked(!toggle.isChecked()));
        row.addView(toggle);
        view.addView(row);
        toggle.setOnCheckedChangeListener((button, checked) -> {
            toggle.setEnabled(false);
            app.run(() -> { app.actions.vacation(checked); return null; }, ignored -> toggle.setEnabled(true),
                    error -> {
                        toggle.setOnCheckedChangeListener(null);
                        toggle.setChecked(app.settings.isVacationModeEnabled());
                        app.report(error);
                        app.render();
                    });
        });
    }

    public void welcome(boolean second) {
        var page = ui.page("Welcome", false);
        ui.bodyWidth(page, 560, 20);
        ui.screenColor(0xfffff6eb);
        app.onBack(() -> appFinishWelcome(false));
        var skip = ui.textButton("Skip", () -> appFinishWelcome(false));
        skip.setTextColor(0xff16454f);
        var skipLayout = new LinearLayout.LayoutParams(-2, -2);
        skipLayout.gravity = Gravity.END;
        page.addView(skip, skipLayout);
        var photo = new ImageView(app);
        photo.setImageResource(R.drawable.lake_trail);
        photo.setScaleType(ImageView.ScaleType.CENTER_CROP);
        photo.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        photo.setBackground(ui.shape(ui.surface(), 24));
        photo.setClipToOutline(true);
        int available = Math.max(180, Math.min(560, app.getResources().getConfiguration().screenWidthDp) - 40);
        page.addView(photo, new LinearLayout.LayoutParams(-1, ui.dp(available / (second ? 2f : 1.12f))));
        ui.gap(page, 22);
        var title = ui.heading(second ? "Build a habit that fits" : "Small steps, steady days", 32);
        title.setTextColor(0xff16454f);
        page.addView(title);
        ui.gap(page, 6);
        var copy = ui.text(second
                ? "Choose a checkmark, a habit to avoid, or an amount to measure. Set a reminder when it helps."
                : "Give the habits you care about a place to live. Start with one you can do today.", 16);
        copy.setTextColor(0xff395553);
        page.addView(copy);
        if (second) {
            ui.gap(page, 18);
            var review = ui.row();
            review.addView(ui.icon(Icon.CALENDAR_MONTH_OUTLINED, 24, 0xff16454f));
            var details = ui.column();
            details.setPadding(ui.dp(12), 0, 0, 0);
            var label = ui.text("Review your progress", 16);
            label.setTextColor(0xff16454f);
            details.addView(label);
            ui.gap(details, 4);
            var subtitle = ui.detail("Open any habit’s calendar to see how it’s going.");
            subtitle.setTextColor(0xff395553);
            details.addView(subtitle);
            ui.weight(review, details);
            page.addView(review);
        }
        ui.footer(ui.peachButton(second ? "Create a habit" : "Continue",
                () -> { if (second) appFinishWelcome(true); else welcome(true); }), 560);
    }

    private void appFinishWelcome(boolean create) {
        app.settings.completeIntro();
        app.back();
        if (create) app.editHabit(null);
    }

    private void mysql() {
        var page = ui.page("MySQL sync");
        Map<String, Object> status = app.sync.status();
        String server = (String) status.get("url");
        var message = ui.heading((String) status.get("message"), 20);
        page.addView(message);
        long last = ((Number) status.get("last")).longValue();
        if (last != 0) page.addView(ui.detail("Last synced " + DateFormat.getDateTimeInstance().format(last)));
        if (server == null || server.isEmpty()) {
            page.addView(ui.detail("Connect to your private server to sync habits, schedules and history. "
                    + "An empty phone restores the server copy. For USB, keep the address below."));
            var url = ui.field(page, "Server address", "http://127.0.0.1:8787",
                    InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
            var key = ui.field(page, "Pairing key", "",
                    InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
            page.addView(ui.primary("Connect and sync", () -> {
                String address = url.getText().toString().trim().replaceFirst("/+$", "");
                if (address.isEmpty()) url.setError("Enter a server address");
                else sync(page, message, address, key.getText().toString().trim());
            }));
        } else {
            page.addView(ui.text(server, 17));
            page.addView(ui.detail("Changes sync while the app is running and when you reopen it. "
                    + "Disconnecting keeps your data on this phone."));
            page.addView(ui.primary("Sync now", () -> sync(page, message, null, null)));
            page.addView(ui.button("Disconnect", () -> sync(page, message, "", null)));
        }
    }

    private void sync(LinearLayout page, android.widget.TextView message, String url, String token) {
        for (int i = 0; i < page.getChildCount(); i++) page.getChildAt(i).setEnabled(false);
        message.setText("Syncing…");
        app.sync.run(url, token, result -> {
            if (!ui.isCurrent(page)) return;
            if (result.containsKey("error")) {
                message.setText((String) result.get("error"));
                for (int i = 0; i < page.getChildCount(); i++) page.getChildAt(i).setEnabled(true);
            } else app.render();
        });
    }
}
