package com.habittracker.fx.ui;

import com.habittracker.fx.HabitTrackerApp;
import com.habittracker.fx.exception.HabitTrackerException;
import com.habittracker.fx.model.FocusPreset;
import com.habittracker.fx.model.FocusSession;
import com.habittracker.fx.model.Habit;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.control.TextInputDialog;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.ArcType;
import javafx.scene.shape.StrokeLineCap;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Pomodoro Focus screen with interactive JavaFX Canvas dial, presets, stats, history & live runner. */
public final class FocusView {
    private static final String MODE = "Pomodoro";
    private static final int MAX_MINUTES = 180;
    private static final DateTimeFormatter SESSION_TIME = DateTimeFormatter.ofPattern("MMM d, HH:mm");

    private final HabitTrackerApp app;
    private final Theme theme;

    private String label = "Free session";
    private int minutes = 25;
    private int rest = 5;
    private boolean longRest;
    private boolean autoNext;
    private boolean fullOnly;

    public FocusView(HabitTrackerApp app) {
        this.app = app;
        this.theme = app.theme();
    }

    public Node build() {
        BorderPane pane = new BorderPane();
        pane.setStyle("-fx-background-color: " + theme.background() + ";");

        HBox header = new HBox(6);
        header.setAlignment(Pos.CENTER_LEFT);
        header.setPadding(new Insets(14, 16, 10, 20));
        header.getChildren().addAll(
                theme.heading("Focus", 22),
                theme.spacer(),
                theme.iconButton(theme.dark() ? IconGlyph.LIGHT_MODE_OUTLINED : IconGlyph.DARK_MODE_OUTLINED,
                        "Toggle theme", () -> {
                            app.settings().setDarkMode(!theme.dark());
                            app.refresh();
                        }),
                theme.iconButton(IconGlyph.BOOKMARKS_OUTLINED, "Saved timers", () -> openLibrary("Saved timers")),
                theme.iconButton(IconGlyph.BAR_CHART_ROUNDED, "Statistics", () -> openLibrary("Statistics")),
                theme.iconButton(IconGlyph.HISTORY, "History", () -> openLibrary("History")));
        pane.setTop(header);

        VBox center = new VBox(12);
        center.setAlignment(Pos.TOP_CENTER);
        center.setPadding(new Insets(8, 24, 24, 24));
        center.setMaxWidth(480);

        Label modeLabel = theme.heading(MODE, 18);
        modeLabel.setStyle("-fx-font-weight: bold; -fx-font-size: 18px; -fx-text-fill: " + theme.accent() + ";");

        Label digits = new Label(formatClock(minutes * 60L));
        digits.setStyle("-fx-font-family: 'Segoe UI', 'System'; -fx-font-weight: 900; -fx-font-size: 52px;"
                + " -fx-text-fill: " + theme.ink() + ";");
        digits.setOnMouseClicked(e -> editLength("Focus length (minutes)", minutes, MAX_MINUTES, v -> {
            minutes = v;
            app.refresh();
        }));

        Canvas dial = new Canvas(260, 260);
        Button startBtn = theme.primary(startLabel(), this::startSession);
        startBtn.setMinWidth(240);
        startBtn.setMinHeight(48);

        Runnable redraw = () -> drawDial(dial, minutes);
        redraw.run();
        dial.setOnMousePressed(e -> updateFromPointer(dial, e.getX(), e.getY(), digits, startBtn, redraw));
        dial.setOnMouseDragged(e -> updateFromPointer(dial, e.getX(), e.getY(), digits, startBtn, redraw));

        StackPane clockFace = new StackPane(dial, digits);
        clockFace.setMinSize(260, 260);
        clockFace.setMaxSize(260, 260);

        HBox setupActions = new HBox(12,
                theme.textButton("Break · " + rest + " min",
                        () -> editLength("Break length (minutes)", rest, 60, v -> {
                            rest = v;
                            app.refresh();
                        })),
                theme.textButton("Save timer", this::savePreset));
        setupActions.setAlignment(Pos.CENTER);

        HBox targetTile = theme.tile(IconGlyph.TIMER_OUTLINED, "What are you focusing on?", label,
                IconGlyph.UNFOLD_MORE, this::chooseLabel);
        targetTile.setMaxWidth(400);
        targetTile.setStyle("-fx-background-color: " + theme.surface() + "; -fx-background-radius: 16;");

        Label longInfo = theme.muted(Math.max(15, rest * 3) + " min after every fourth round", 12.5);
        longInfo.setVisible(longRest);
        longInfo.setManaged(longRest);

        HBox chips = new HBox(8,
                chip("Long break", longRest, on -> {
                    longRest = on;
                    longInfo.setVisible(on);
                    longInfo.setManaged(on);
                }),
                chip("Auto-start", autoNext, on -> autoNext = on));
        chips.setAlignment(Pos.CENTER);

        Button fullChip = chip("Only count full rounds", fullOnly, on -> fullOnly = on);

        center.getChildren().addAll(modeLabel, clockFace, setupActions, targetTile, chips, longInfo, fullChip, startBtn);

        ScrollPane scroll = new ScrollPane(new StackPane(center));
        scroll.setFitToWidth(true);
        scroll.setStyle("-fx-background: " + theme.background() + "; -fx-background-color: " + theme.background() + ";");
        pane.setCenter(scroll);
        return pane;
    }

    private void drawDial(Canvas canvas, int mins) {
        GraphicsContext g = canvas.getGraphicsContext2D();
        double w = canvas.getWidth();
        double h = canvas.getHeight();
        g.clearRect(0, 0, w, h);

        double pad = 22;
        double size = Math.min(w, h) - pad * 2;
        double sweep = Math.max(8, (mins / (double) MAX_MINUTES) * 360.0);

        g.setLineWidth(14);
        g.setLineCap(StrokeLineCap.ROUND);
        g.setStroke(theme.color(theme.highSurface()));
        g.strokeArc(pad, pad, size, size, 90, -360, ArcType.OPEN);

        g.setStroke(theme.color(theme.accent()));
        g.strokeArc(pad, pad, size, size, 90, -sweep, ArcType.OPEN);

        double angle = Math.toRadians(90 - sweep);
        double r = size / 2.0;
        double hx = w / 2.0 + Math.cos(angle) * r;
        double hy = h / 2.0 - Math.sin(angle) * r;
        g.setFill(theme.color(theme.peach()));
        g.fillOval(hx - 11, hy - 11, 22, 22);
        g.setStroke(theme.color(theme.peachInk()));
        g.setLineWidth(2);
        g.strokeOval(hx - 11, hy - 11, 22, 22);
    }

    private void updateFromPointer(Canvas canvas, double x, double y, Label digits,
                                   Button startBtn, Runnable redraw) {
        double cx = canvas.getWidth() / 2.0;
        double cy = canvas.getHeight() / 2.0;
        double angle = Math.toDegrees(Math.atan2(y - cy, x - cx)) + 90;
        if (angle < 0) angle += 360;
        int snapped = Math.max(5, Math.min(MAX_MINUTES, (int) Math.round((angle / 360.0) * MAX_MINUTES / 5.0) * 5));
        minutes = snapped;
        digits.setText(formatClock(minutes * 60L));
        startBtn.setText(startLabel());
        redraw.run();
    }

    private Button chip(String text, boolean initial, java.util.function.Consumer<Boolean> changed) {
        Button b = new Button(text);
        b.getProperties().put("selected", initial);
        Runnable style = () -> {
            boolean on = Boolean.TRUE.equals(b.getProperties().get("selected"));
            theme.styleButton(b, on ? theme.selected() : theme.surface(),
                    on ? theme.onSelected() : theme.ink(), 20);
        };
        style.run();
        b.setOnAction(e -> {
            boolean next = !Boolean.TRUE.equals(b.getProperties().get("selected"));
            b.getProperties().put("selected", next);
            style.run();
            changed.accept(next);
        });
        return b;
    }

    private String startLabel() {
        return "Start " + MODE + " · " + minutes + " min";
    }

    private void editLength(String title, int current, int max, java.util.function.IntConsumer apply) {
        TextInputDialog dialog = new TextInputDialog(String.valueOf(current));
        dialog.setTitle(title);
        dialog.setHeaderText(null);
        dialog.setContentText("Minutes (1-" + max + "):");
        dialog.showAndWait().ifPresent(raw -> {
            try {
                int v = Integer.parseInt(raw.trim());
                if (v < 1 || v > max) throw new NumberFormatException();
                apply.accept(v);
            } catch (NumberFormatException ex) {
                theme.error("Invalid duration", "Enter a whole number between 1 and " + max + ".");
            }
        });
    }

    private void chooseLabel() {
        Stage dialog = new Stage();
        dialog.initModality(Modality.APPLICATION_MODAL);
        dialog.initOwner(app.stage());
        dialog.setTitle("Focus label");
        ComboBox<String> box = new ComboBox<>();
        box.setEditable(true);
        box.getItems().add("Free session");
        try {
            for (Habit h : app.store().getActiveHabits()) box.getItems().add(h.title);
        } catch (HabitTrackerException ignored) { }
        box.setValue(label);
        Button ok = theme.primary("Use label", () -> {
            String val = box.getEditor().getText().trim();
            label = val.isEmpty() ? "Free session" : val;
            dialog.close();
            app.refresh();
        });
        VBox layout = new VBox(12, theme.muted("Pick a habit or type a custom label", 13), box, ok);
        layout.setPadding(new Insets(18));
        layout.setStyle("-fx-background-color: " + theme.background() + ";");
        dialog.setScene(new Scene(layout, 320, 160));
        dialog.showAndWait();
    }

    private void savePreset() {
        try {
            FocusPreset preset = new FocusPreset(
                    UUID.randomUUID().toString().substring(0, 8),
                    MODE, minutes, rest, longRest, autoNext, fullOnly);
            app.store().saveFocusPreset(preset);
            theme.info("Saved", "Saved timer preset: " + minutes + " min / " + rest + " min break.");
        } catch (HabitTrackerException ex) {
            theme.error("Could not save timer", ex.getMessage());
        }
    }

    private void openLibrary(String tab) {
        Stage dialog = new Stage();
        dialog.initModality(Modality.APPLICATION_MODAL);
        dialog.initOwner(app.stage());
        dialog.setTitle(tab);

        VBox list = new VBox(10);
        list.setPadding(new Insets(16));
        list.setStyle("-fx-background-color: " + theme.background() + ";");

        try {
            switch (tab) {
                case "Saved timers" -> {
                    List<FocusPreset> presets = app.store().getFocusPresets();
                    if (presets.isEmpty()) list.getChildren().add(theme.muted("No saved timers yet.", 14));
                    for (FocusPreset p : presets) {
                        HBox row = new HBox(10,
                                theme.body(p.minutes() + " min focus · " + p.rest() + " min break", 14),
                                theme.spacer(),
                                theme.textButton("Use", () -> {
                                    minutes = p.minutes();
                                    rest = p.rest();
                                    longRest = p.longRest();
                                    autoNext = p.autoNext();
                                    fullOnly = p.fullOnly();
                                    dialog.close();
                                    app.refresh();
                                }),
                                theme.iconButton(IconGlyph.DELETE_OUTLINE, "Delete", () -> {
                                    try {
                                        app.store().deleteFocusPreset(p.id());
                                        dialog.close();
                                        openLibrary("Saved timers");
                                    } catch (HabitTrackerException ex) {
                                        theme.error("Delete failed", ex.getMessage());
                                    }
                                }));
                        row.setAlignment(Pos.CENTER_LEFT);
                        row.setPadding(new Insets(10, 12, 10, 12));
                        row.setStyle("-fx-background-color: " + theme.surface() + "; -fx-background-radius: 12;");
                        list.getChildren().add(row);
                    }
                }
                case "Statistics" -> {
                    List<FocusSession> sessions = app.store().getFocusSessions();
                    long totalSeconds = sessions.stream().mapToLong(FocusSession::seconds).sum();
                    list.getChildren().add(theme.heading(sessions.size() + " sessions", 24));
                    list.getChildren().add(theme.body(String.format("%.1f total focus minutes", totalSeconds / 60.0), 15));
                    Map<String, Long> byLabel = new LinkedHashMap<>();
                    for (FocusSession s : sessions) {
                        byLabel.merge(s.label(), (long) s.seconds(), Long::sum);
                    }
                    for (Map.Entry<String, Long> entry : byLabel.entrySet()) {
                        HBox row = new HBox(10,
                                theme.body(entry.getKey(), 14),
                                theme.spacer(),
                                theme.muted((entry.getValue() / 60) + " min", 13));
                        row.setPadding(new Insets(8, 12, 8, 12));
                        row.setStyle("-fx-background-color: " + theme.surface() + "; -fx-background-radius: 10;");
                        list.getChildren().add(row);
                    }
                }
                default -> {
                    List<FocusSession> sessions = app.store().getFocusSessions();
                    if (sessions.isEmpty()) list.getChildren().add(theme.muted("Finish a focus session to see it here.", 14));
                    for (FocusSession s : sessions) {
                        String when = Instant.ofEpochMilli(s.endedMillis()).atZone(ZoneId.systemDefault()).format(SESSION_TIME);
                        HBox row = new HBox(10,
                                new VBox(2, theme.body(s.label(), 14), theme.muted(when, 12)),
                                theme.spacer(),
                                theme.muted(formatClock(s.seconds()), 13));
                        row.setAlignment(Pos.CENTER_LEFT);
                        row.setPadding(new Insets(8, 12, 8, 12));
                        row.setStyle("-fx-background-color: " + theme.surface() + "; -fx-background-radius: 10;");
                        list.getChildren().add(row);
                    }
                }
            }
        } catch (HabitTrackerException ex) {
            list.getChildren().add(theme.muted("Error: " + ex.getMessage(), 13));
        }

        ScrollPane scroll = new ScrollPane(list);
        scroll.setFitToWidth(true);
        dialog.setScene(new Scene(scroll, 400, 420));
        dialog.showAndWait();
    }

    private void startSession() {
        Stage stage = new Stage();
        stage.initModality(Modality.APPLICATION_MODAL);
        stage.initOwner(app.stage());
        stage.setTitle(MODE + " — " + label);

        int[] remaining = {minutes * 60};
        int[] elapsed = {0};
        int[] round = {1};
        boolean[] onBreak = {false};
        boolean[] paused = {false};
        Map<String, Boolean> tasks = new LinkedHashMap<>();

        VBox overlay = new VBox(14);
        overlay.setAlignment(Pos.CENTER);
        overlay.setPadding(new Insets(28));

        Image bgImage = theme.loadImage(theme.dark() ? "/images/focus.png" : "/images/focus_day.png");
        StackPane root = new StackPane();
        if (bgImage != null) {
            ImageView iv = new ImageView(bgImage);
            iv.setFitWidth(520);
            iv.setFitHeight(620);
            iv.setPreserveRatio(false);
            iv.setOpacity(theme.dark() ? 0.35 : 0.25);
            root.getChildren().add(iv);
        }
        root.setStyle("-fx-background-color: " + theme.background() + ";");

        Label phaseLabel = theme.heading(label + " · Round 1", 18);
        Label clockLabel = new Label(formatClock(remaining[0]));
        clockLabel.setStyle("-fx-font-weight: 900; -fx-font-size: 62px; -fx-text-fill: " + theme.ink() + ";");

        VBox taskBox = new VBox(6);
        taskBox.setMaxWidth(340);
        TextField newTask = new TextField();
        newTask.setPromptText("Add a quick task…");
        Button addTask = theme.textButton("Add", () -> {
            String t = newTask.getText().trim();
            if (!t.isEmpty()) {
                tasks.put(t, false);
                CheckBox cb = new CheckBox(t);
                cb.setStyle("-fx-text-fill: " + theme.ink() + ";");
                cb.setOnAction(ev -> tasks.put(t, cb.isSelected()));
                taskBox.getChildren().add(cb);
                newTask.clear();
            }
        });
        HBox taskInput = new HBox(8, newTask, addTask);
        taskInput.setAlignment(Pos.CENTER);

        Timeline[] timeline = new Timeline[1];
        Runnable finishAndSave = () -> {
            if (timeline[0] != null) timeline[0].stop();
            int recordSecs = onBreak[0] ? minutes * 60 : elapsed[0];
            boolean completedFull = recordSecs >= minutes * 60;
            if (recordSecs >= 10 && (!fullOnly || completedFull)) {
                try {
                    app.store().saveFocusSession(new FocusSession(
                            UUID.randomUUID().toString().substring(0, 8),
                            MODE, label, recordSecs, System.currentTimeMillis()));
                } catch (HabitTrackerException ex) {
                    theme.error("Could not save session", ex.getMessage());
                }
            }
            stage.close();
        };

        timeline[0] = new Timeline(new KeyFrame(Duration.seconds(1), e -> {
            if (paused[0]) return;
            remaining[0]--;
            if (!onBreak[0]) elapsed[0]++;
            if (remaining[0] <= 0) {
                if (!onBreak[0]) {
                    try {
                        app.store().saveFocusSession(new FocusSession(
                                UUID.randomUUID().toString().substring(0, 8),
                                MODE, label, minutes * 60, System.currentTimeMillis()));
                    } catch (HabitTrackerException ignored) { }
                    onBreak[0] = true;
                    elapsed[0] = 0;
                    int breakMin = (longRest && round[0] % 4 == 0) ? Math.max(15, rest * 3) : rest;
                    remaining[0] = breakMin * 60;
                    phaseLabel.setText("Break · Round " + round[0]);
                } else {
                    round[0]++;
                    onBreak[0] = false;
                    remaining[0] = minutes * 60;
                    phaseLabel.setText(label + " · Round " + round[0]);
                    if (!autoNext) paused[0] = true;
                }
            }
            clockLabel.setText(formatClock(remaining[0]));
        }));
        timeline[0].setCycleCount(Timeline.INDEFINITE);
        timeline[0].play();

        Button pauseBtn = theme.primary("Pause", null);
        pauseBtn.setOnAction(e -> {
            paused[0] = !paused[0];
            pauseBtn.setText(paused[0] ? "Resume" : "Pause");
        });
        Button stopBtn = theme.button("Finish & Save", theme.highSurface(), theme.ink(), 20, finishAndSave);

        stage.setOnCloseRequest(e -> timeline[0].stop());
        overlay.getChildren().addAll(phaseLabel, clockLabel, new HBox(12, pauseBtn, stopBtn) {{
            setAlignment(Pos.CENTER);
        }}, taskInput, taskBox);
        root.getChildren().add(overlay);
        stage.setScene(new Scene(root, 460, 540));
        stage.showAndWait();
    }

    private static String formatClock(long seconds) {
        long s = Math.max(0, seconds);
        return String.format("%02d:%02d", s / 60, s % 60);
    }
}
