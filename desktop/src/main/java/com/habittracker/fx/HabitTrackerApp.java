package com.habittracker.fx;

import com.habittracker.fx.data.HabitStore;
import com.habittracker.fx.data.JdbcHabitStore;
import com.habittracker.fx.data.LocalJsonHabitStore;
import com.habittracker.fx.data.SettingsStore;
import com.habittracker.fx.exception.HabitTrackerException;
import com.habittracker.fx.ui.DashboardView;
import com.habittracker.fx.ui.FocusView;
import com.habittracker.fx.ui.IconGlyph;
import com.habittracker.fx.ui.ProfileSettingsView;
import com.habittracker.fx.ui.Theme;
import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.effect.ColorAdjust;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

/** JavaFX desktop entry point matching the Android Habit Tracker UI and MySQL JDBC schema. */
public final class HabitTrackerApp extends Application {
    private enum Screen { DASHBOARD, FOCUS, PROFILE, SETTINGS, ARCHIVED }

    private Stage stage;
    private SettingsStore settings;
    private HabitStore store;
    private Theme theme;
    private DashboardView dashboardView;
    private FocusView focusView;
    private ProfileSettingsView profileSettingsView;
    private BorderPane root;
    private Screen current = Screen.DASHBOARD;
    private Screen previous = Screen.DASHBOARD;

    @Override
    public void start(Stage primaryStage) {
        this.stage = primaryStage;
        this.settings = new SettingsStore();
        this.theme = new Theme(this);
        this.store = openStore(false);
        this.dashboardView = new DashboardView(this);
        this.focusView = new FocusView(this);
        this.profileSettingsView = new ProfileSettingsView(this);

        this.root = new BorderPane();
        Scene scene = new Scene(root, 960, 720);
        primaryStage.setTitle("Habit Tracker");
        primaryStage.setMinWidth(480);
        primaryStage.setMinHeight(560);
        primaryStage.setScene(scene);
        refresh();
        primaryStage.show();

        if (!settings.isIntroComplete()) {
            profileSettingsView.showWelcome();
        }
    }

    public Stage stage() { return stage; }
    public SettingsStore settings() { return settings; }
    public HabitStore store() { return store; }
    public Theme theme() { return theme; }

    public void reconnectStore() {
        this.store = openStore(true);
        refresh();
    }

    public void openSettings() {
        previous = current;
        current = Screen.SETTINGS;
        refresh();
    }

    public void openArchived() {
        previous = current;
        current = Screen.ARCHIVED;
        refresh();
    }

    public void goBack() {
        current = (previous == Screen.SETTINGS || previous == Screen.ARCHIVED) ? Screen.PROFILE : previous;
        refresh();
    }

    public void refresh() {
        Node center = switch (current) {
            case DASHBOARD -> dashboardView.build();
            case FOCUS -> focusView.build();
            case PROFILE -> profileSettingsView.buildProfile();
            case SETTINGS -> profileSettingsView.buildSettings();
            case ARCHIVED -> profileSettingsView.buildArchived();
        };
        root.setCenter(center);
        root.setBottom(current == Screen.SETTINGS || current == Screen.ARCHIVED ? null : buildBottomNav());
        root.setStyle("-fx-background-color: " + theme.background() + ";");

        if (settings.isVacationMode()) {
            ColorAdjust gray = new ColorAdjust();
            gray.setSaturation(-1.0);
            root.setEffect(gray);
        } else {
            root.setEffect(null);
        }
    }

    private HBox buildBottomNav() {
        HBox nav = new HBox(0);
        nav.setAlignment(Pos.CENTER);
        nav.setPadding(new Insets(6, 12, 8, 12));
        nav.setStyle("-fx-background-color: " + theme.surface()
                + "; -fx-border-color: " + theme.faintOutline()
                + "; -fx-border-width: 1 0 0 0;");
        nav.getChildren().addAll(
                navItem("Dashboard", IconGlyph.DASHBOARD, IconGlyph.DASHBOARD_OUTLINED, Screen.DASHBOARD),
                navItem("Focus", IconGlyph.TIMER, IconGlyph.TIMER_OUTLINED, Screen.FOCUS),
                navItem("Profile", IconGlyph.PERSON, IconGlyph.PERSON_OUTLINE, Screen.PROFILE));
        return nav;
    }

    private Button navItem(String text, IconGlyph activeIcon, IconGlyph idleIcon, Screen target) {
        boolean active = current == target;
        Label icon = theme.icon(active ? activeIcon : idleIcon, 22, active ? theme.onSelected() : theme.muted());
        Label label = new Label(text);
        label.setStyle("-fx-font-size: 12px; -fx-font-weight: " + (active ? "bold" : "normal")
                + "; -fx-text-fill: " + (active ? theme.onSelected() : theme.muted()) + ";");

        VBox content = new VBox(2, icon, label);
        content.setAlignment(Pos.CENTER);
        content.setPadding(new Insets(6, 20, 6, 20));
        if (active) {
            content.setStyle("-fx-background-color: " + theme.selected() + "; -fx-background-radius: 16;");
        }

        Button b = new Button();
        b.setGraphic(content);
        b.setMaxWidth(Double.MAX_VALUE);
        b.setStyle("-fx-background-color: transparent; -fx-cursor: hand; -fx-padding: 0;");
        HBox.setHgrow(b, Priority.ALWAYS);
        b.setOnAction(e -> {
            current = target;
            refresh();
        });
        return b;
    }

    private HabitStore openStore(boolean notifyError) {
        if (settings.isJdbcEnabled()) {
            try {
                JdbcHabitStore jdbc = new JdbcHabitStore(
                        settings.getJdbcUrl(), settings.getJdbcUser(), settings.getJdbcPassword());
                jdbc.testConnection();
                return jdbc;
            } catch (HabitTrackerException ex) {
                if (notifyError && stage != null && stage.isShowing()) {
                    theme.error("MySQL JDBC unavailable — using local store", ex.getMessage());
                }
            }
        }
        try {
            return new LocalJsonHabitStore(SettingsStore.APP_DIR.resolve("habits.json"));
        } catch (HabitTrackerException ex) {
            throw new IllegalStateException("Cannot initialize local storage", ex);
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}
