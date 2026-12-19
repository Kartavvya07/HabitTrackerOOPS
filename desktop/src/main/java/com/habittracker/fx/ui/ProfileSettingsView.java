package com.habittracker.fx.ui;

import com.habittracker.fx.HabitTrackerApp;
import com.habittracker.fx.data.BackupService;
import com.habittracker.fx.data.JdbcHabitStore;
import com.habittracker.fx.exception.HabitTrackerException;
import com.habittracker.fx.model.Habit;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.control.TextInputDialog;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.List;

/** Profile, Settings, Archived Habits, MySQL JDBC config, and JSON Backup/Import views. */
public final class ProfileSettingsView {
    private final HabitTrackerApp app;
    private final Theme theme;

    public ProfileSettingsView(HabitTrackerApp app) {
        this.app = app;
        this.theme = app.theme();
    }

    public Node buildProfile() {
        BorderPane pane = shell("Your profile", false);
        VBox body = new VBox(14);
        body.setPadding(new Insets(20));
        body.setMaxWidth(560);
        body.setAlignment(Pos.TOP_CENTER);

        String name = app.settings().getProfileName();
        Label avatarLabel = name.isBlank()
                ? theme.icon(IconGlyph.PERSON_OUTLINE, 40, theme.onSelected())
                : new Label(name.substring(0, name.offsetByCodePoints(0, 1)).toUpperCase());
        if (!name.isBlank()) {
            avatarLabel.setStyle("-fx-font-weight: bold; -fx-font-size: 30px; -fx-text-fill: " + theme.onSelected() + ";");
        }
        StackPane avatar = new StackPane(avatarLabel);
        avatar.setMinSize(84, 84);
        avatar.setMaxSize(84, 84);
        avatar.setStyle("-fx-background-color: " + theme.selected() + "; -fx-background-radius: 42;");

        Label heading = theme.heading(name.isBlank() ? "My profile" : name, 24);
        int activeCount = 0;
        try {
            activeCount = app.store().getActiveHabits().size();
        } catch (HabitTrackerException ignored) { }
        Label count = theme.muted(activeCount + (activeCount == 1 ? " active habit" : " active habits"), 14);
        Button editBtn = theme.textButton("Edit profile", () -> {
            TextInputDialog d = new TextInputDialog(name);
            d.setTitle("Edit profile");
            d.setHeaderText(null);
            d.setContentText("Display name:");
            d.showAndWait().ifPresent(val -> {
                app.settings().setProfileName(val.trim());
                app.refresh();
            });
        });

        VBox links = theme.card(18, 6);
        links.getChildren().addAll(
                theme.tile(IconGlyph.BEACH_ACCESS_OUTLINED, "Vacation mode",
                        app.settings().isVacationMode() ? "On (grayscale, streaks frozen)" : "Off",
                        null, () -> {
                            app.settings().setVacationMode(!app.settings().isVacationMode());
                            app.refresh();
                        }),
                theme.tile(IconGlyph.ARCHIVE_OUTLINED, "Archived habits", null,
                        IconGlyph.CHEVRON_RIGHT, app::openArchived),
                theme.tile(IconGlyph.SETTINGS_OUTLINED, "Settings", null,
                        IconGlyph.CHEVRON_RIGHT, app::openSettings));

        body.getChildren().addAll(avatar, heading, count, editBtn, links);
        pane.setCenter(wrapScroll(body));
        return pane;
    }

    public Node buildSettings() {
        BorderPane pane = shell("Settings", true);
        VBox body = new VBox(12);
        body.setPadding(new Insets(16, 20, 28, 20));
        body.setMaxWidth(600);

        body.getChildren().add(sectionLabel("Preferences"));
        VBox prefs = theme.card(18, 6);
        prefs.getChildren().addAll(
                theme.tile(theme.dark() ? IconGlyph.LIGHT_MODE_OUTLINED : IconGlyph.DARK_MODE_OUTLINED,
                        "Theme", theme.dark() ? "Dark mode" : "Light mode", null, () -> {
                            app.settings().setDarkMode(!theme.dark());
                            app.refresh();
                        }),
                theme.tile(IconGlyph.BEACH_ACCESS_OUTLINED, "Vacation mode",
                        app.settings().isVacationMode() ? "On (grayscale, streaks frozen)" : "Off", null, () -> {
                            app.settings().setVacationMode(!app.settings().isVacationMode());
                            app.refresh();
                        }),
                theme.tile(IconGlyph.SYNC, "MySQL JDBC connection", app.store().modeLabel(),
                        IconGlyph.CHEVRON_RIGHT, this::openJdbcDialog),
                theme.tile(IconGlyph.LANDSCAPE_OUTLINED, "Welcome guide", null,
                        IconGlyph.CHEVRON_RIGHT, this::showWelcome));

        body.getChildren().addAll(prefs, sectionLabel("Data"));
        VBox data = theme.card(18, 6);
        data.getChildren().addAll(
                theme.tile(IconGlyph.DOWNLOAD_OUTLINED, "Export backup",
                        "Save habits and logs as a JSON file", IconGlyph.CHEVRON_RIGHT, this::exportBackup),
                theme.tile(IconGlyph.UPLOAD_OUTLINED, "Import backup",
                        "Merge habits and logs from a JSON backup", IconGlyph.CHEVRON_RIGHT, this::importBackup));

        body.getChildren().addAll(data, sectionLabel("About"));
        VBox about = theme.card(18, 6);
        about.getChildren().add(theme.tile(IconGlyph.INFO_OUTLINE,
                "Habit Tracker (JavaFX + JDBC)", "Version 1.0.1", null, null));
        body.getChildren().add(about);

        pane.setCenter(wrapScroll(body));
        return pane;
    }

    public Node buildArchived() {
        BorderPane pane = shell("Archived habits", true);
        VBox body = new VBox(10);
        body.setPadding(new Insets(16, 20, 28, 20));
        body.setMaxWidth(600);

        try {
            List<Habit> archived = app.store().getArchivedHabits();
            if (archived.isEmpty()) {
                body.getChildren().add(theme.muted("No archived habits.", 14));
            } else {
                for (Habit h : archived) {
                    HBox row = new HBox(10,
                            theme.icon(IconGlyph.fromHabitIcon(h.icon), 22, theme.habitHex(h.color)),
                            theme.body(h.title, 15),
                            theme.spacer(),
                            theme.textButton("Restore", () -> {
                                try {
                                    app.store().restoreHabit(h.id);
                                    app.refresh();
                                } catch (HabitTrackerException ex) {
                                    theme.error("Restore failed", ex.getMessage());
                                }
                            }),
                            theme.iconButton(IconGlyph.DELETE_OUTLINE, "Delete permanently", () -> {
                                if (theme.confirm("Delete habit", "Permanently delete \"" + h.title + "\"?", "Delete")) {
                                    try {
                                        app.store().deleteHabit(h.id);
                                        app.refresh();
                                    } catch (HabitTrackerException ex) {
                                        theme.error("Delete failed", ex.getMessage());
                                    }
                                }
                            }));
                    row.setAlignment(Pos.CENTER_LEFT);
                    row.setPadding(new Insets(12, 14, 12, 14));
                    row.setStyle("-fx-background-color: " + theme.surface() + "; -fx-background-radius: 14;"
                            + " -fx-border-color: " + theme.faintOutline() + "; -fx-border-radius: 14;");
                    body.getChildren().add(row);
                }
            }
        } catch (HabitTrackerException ex) {
            body.getChildren().add(theme.muted("Error: " + ex.getMessage(), 13));
        }

        pane.setCenter(wrapScroll(body));
        return pane;
    }

    private void openJdbcDialog() {
        Stage dialog = new Stage();
        dialog.initModality(Modality.APPLICATION_MODAL);
        dialog.initOwner(app.stage());
        dialog.setTitle("MySQL 8 JDBC Connection");

        CheckBox enableJdbc = new CheckBox("Use MySQL 8 directly via JDBC");
        enableJdbc.setSelected(app.settings().isJdbcEnabled());
        enableJdbc.setStyle("-fx-text-fill: " + theme.ink() + ";");

        TextField urlField = new TextField(app.settings().getJdbcUrl());
        TextField userField = new TextField(app.settings().getJdbcUser());
        PasswordField passField = new PasswordField();
        passField.setText(app.settings().getJdbcPassword());

        Label status = theme.muted("Uncheck to use the standalone offline JSON store.", 12.5);

        Button testBtn = theme.textButton("Test Connection", () -> {
            try {
                JdbcHabitStore candidate = new JdbcHabitStore(
                        urlField.getText().trim(), userField.getText().trim(), passField.getText());
                candidate.testConnection();
                status.setText("Connected successfully to MySQL via JDBC!");
            } catch (HabitTrackerException ex) {
                status.setText("Failed: " + ex.getMessage());
            }
        });

        Button saveBtn = theme.primary("Apply & Save", () -> {
            app.settings().setJdbcConfig(enableJdbc.isSelected(),
                    urlField.getText().trim(), userField.getText().trim(), passField.getText());
            app.reconnectStore();
            dialog.close();
        });

        VBox box = new VBox(10,
                enableJdbc,
                theme.muted("JDBC URL", 12), urlField,
                theme.muted("Username", 12), userField,
                theme.muted("Password", 12), passField,
                status,
                new HBox(10, theme.spacer(), testBtn, saveBtn));
        box.setPadding(new Insets(18));
        box.setStyle("-fx-background-color: " + theme.background() + ";");
        dialog.setScene(new Scene(box, 460, 360));
        dialog.showAndWait();
    }

    private void exportBackup() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Export Habit Tracker Backup");
        chooser.setInitialFileName("habit-tracker-backup.json");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("JSON Files", "*.json"));
        File file = chooser.showSaveDialog(app.stage());
        if (file == null) return;
        try {
            String json = BackupService.exportJson(app.store(), app.settings());
            Files.writeString(file.toPath(), json, StandardCharsets.UTF_8);
            theme.info("Backup exported", "Saved backup to " + file.getName());
        } catch (IOException | HabitTrackerException ex) {
            theme.error("Export failed", ex.getMessage());
        }
    }

    private void importBackup() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Import Habit Tracker Backup");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("JSON Files", "*.json"));
        File file = chooser.showOpenDialog(app.stage());
        if (file == null) return;
        try {
            String json = Files.readString(file.toPath(), StandardCharsets.UTF_8);
            int count = BackupService.importJson(json, app.store(), app.settings());
            app.refresh();
            theme.info("Backup imported", "Merged " + count + " habit(s) successfully.");
        } catch (IOException | HabitTrackerException ex) {
            theme.error("Import failed", ex.getMessage());
        }
    }

    public void showWelcome() {
        app.settings().setIntroComplete(true);
        theme.info("Welcome to Habit Tracker",
                "Track check-in, avoid, numeric, and timed habits offline or directly against MySQL 8 via JDBC.\n\n"
                        + "• Dashboard: manage daily progress, streaks, and history.\n"
                        + "• Focus: run Pomodoro sessions with the interactive dial.\n"
                        + "• Profile: switch themes, toggle grayscale vacation mode, configure JDBC, and export/import JSON backups.");
    }

    private BorderPane shell(String titleText, boolean back) {
        BorderPane pane = new BorderPane();
        pane.setStyle("-fx-background-color: " + theme.background() + ";");
        HBox header = new HBox(8);
        header.setAlignment(Pos.CENTER_LEFT);
        header.setPadding(new Insets(14, 16, 10, back ? 10 : 20));
        if (back) header.getChildren().add(theme.iconButton(IconGlyph.ARROW_BACK, "Back", app::goBack));
        header.getChildren().addAll(theme.heading(titleText, 22), theme.spacer(),
                theme.iconButton(theme.dark() ? IconGlyph.LIGHT_MODE_OUTLINED : IconGlyph.DARK_MODE_OUTLINED,
                        "Toggle theme", () -> {
                            app.settings().setDarkMode(!theme.dark());
                            app.refresh();
                        }));
        pane.setTop(header);
        return pane;
    }

    private Label sectionLabel(String text) {
        Label l = theme.heading(text, 13.5);
        l.setStyle("-fx-font-weight: bold; -fx-font-size: 13.5px; -fx-text-fill: " + theme.accent() + ";");
        l.setPadding(new Insets(8, 0, 2, 6));
        return l;
    }

    private ScrollPane wrapScroll(Node content) {
        ScrollPane scroll = new ScrollPane(new StackPane(content));
        scroll.setFitToWidth(true);
        scroll.setStyle("-fx-background: " + theme.background() + "; -fx-background-color: " + theme.background() + ";");
        return scroll;
    }
}
