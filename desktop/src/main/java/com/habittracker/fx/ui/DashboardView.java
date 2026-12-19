package com.habittracker.fx.ui;

import com.habittracker.fx.HabitTrackerApp;
import com.habittracker.fx.data.StreakService;
import com.habittracker.fx.exception.HabitTrackerException;
import com.habittracker.fx.model.Habit;
import com.habittracker.fx.model.HabitLog;
import com.habittracker.fx.model.HabitSchedule;
import com.habittracker.fx.model.StreakStats;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.time.temporal.TemporalAdjusters;
import java.util.List;
import java.util.Locale;

/** Dashboard screen matching Android HabitScreens.dashboard() with week strip, cards, undo & history. */
public final class DashboardView {
    private static final DateTimeFormatter SHORT_DATE = DateTimeFormatter.ofPattern("EEE, MMM d");

    private final HabitTrackerApp app;
    private final Theme theme;
    private LocalDate selectedDate = LocalDate.now();
    private Habit lastArchived;

    public DashboardView(HabitTrackerApp app) {
        this.app = app;
        this.theme = app.theme();
    }

    public Node build() {
        BorderPane pane = new BorderPane();
        pane.setStyle("-fx-background-color: " + theme.background() + ";");

        // Header
        HBox header = new HBox(6);
        header.setAlignment(Pos.CENTER_LEFT);
        header.setPadding(new Insets(14, 16, 10, 20));
        Label title = theme.heading("Habit Tracker", 22);
        Button themeBtn = theme.iconButton(
                theme.dark() ? IconGlyph.LIGHT_MODE_OUTLINED : IconGlyph.DARK_MODE_OUTLINED,
                "Toggle light/dark theme", () -> {
                    app.settings().setDarkMode(!theme.dark());
                    app.refresh();
                });
        Button archiveBtn = theme.iconButton(IconGlyph.ARCHIVE_OUTLINED, "Archived habits", app::openArchived);
        Button vacBtn = theme.iconButton(
                app.settings().isVacationMode() ? IconGlyph.BEACH_ACCESS_ROUNDED : IconGlyph.BEACH_ACCESS_OUTLINED,
                "Toggle vacation mode", () -> {
                    app.settings().setVacationMode(!app.settings().isVacationMode());
                    app.refresh();
                });
        Button settingsBtn = theme.iconButton(IconGlyph.SETTINGS_OUTLINED, "Settings", app::openSettings);
        header.getChildren().addAll(title, theme.spacer(), themeBtn, archiveBtn, vacBtn, settingsBtn);
        pane.setTop(header);

        VBox content = new VBox(12);
        content.setPadding(new Insets(6, 20, 90, 20));
        content.setMaxWidth(680);

        List<Habit> habits;
        try {
            habits = app.store().getActiveHabits();
        } catch (HabitTrackerException ex) {
            content.getChildren().add(theme.body("Could not load habits: " + ex.getMessage(), 14));
            pane.setCenter(content);
            return pane;
        }

        if (habits.isEmpty()) {
            VBox empty = new VBox(14);
            empty.setAlignment(Pos.CENTER);
            empty.setPadding(new Insets(72, 24, 48, 24));
            StackPane badge = new StackPane(theme.icon(IconGlyph.ASSIGNMENT_OUTLINED, 54, theme.accent()));
            badge.setMinSize(104, 104);
            badge.setMaxSize(104, 104);
            badge.setStyle("-fx-background-color: " + theme.selected() + "; -fx-background-radius: 52;");
            Label emptyTitle = theme.heading("No habits yet", 26);
            Label emptyMsg = theme.muted("Start building your routines today by creating your first habit.", 14);
            emptyMsg.setAlignment(Pos.CENTER);
            Button cta = theme.primary("Create Habit", () -> new HabitEditorDialog(app, null, null).show());
            empty.getChildren().addAll(badge, emptyTitle, emptyMsg, cta);
            content.getChildren().add(empty);
            pane.setCenter(content);
            return pane;
        }

        // Date navigation bar + Mon-Sun strip
        content.getChildren().add(buildCalendar());

        if (app.settings().isVacationMode()) {
            HBox banner = new HBox(10,
                    theme.icon(IconGlyph.BEACH_ACCESS_ROUNDED, 18, theme.onSelected()),
                    theme.body("Vacation mode is on — streaks are protected", 13));
            banner.setAlignment(Pos.CENTER_LEFT);
            banner.setPadding(new Insets(10, 14, 10, 14));
            banner.setStyle("-fx-background-color: " + theme.selected() + "; -fx-background-radius: 12;");
            content.getChildren().add(banner);
        }

        if (lastArchived != null) {
            Habit archivedRef = lastArchived;
            HBox undo = new HBox(10,
                    theme.body("Archived \"" + archivedRef.title + "\"", 13),
                    theme.spacer(),
                    theme.textButton("Undo", () -> {
                        try {
                            app.store().restoreHabit(archivedRef.id);
                            lastArchived = null;
                            app.refresh();
                        } catch (HabitTrackerException ex) {
                            theme.error("Undo failed", ex.getMessage());
                        }
                    }));
            undo.setAlignment(Pos.CENTER_LEFT);
            undo.setPadding(new Insets(8, 12, 8, 14));
            undo.setStyle("-fx-background-color: " + theme.highSurface() + "; -fx-background-radius: 12;");
            content.getChildren().add(undo);
        }

        Label section = theme.heading("Your habits", 20);
        section.setPadding(new Insets(6, 0, 2, 0));
        content.getChildren().add(section);

        int completedToday = 0;
        for (Habit habit : habits) {
            try {
                List<HabitLog> logs = app.store().getLogsForHabit(habit.id);
                List<HabitSchedule> schedules = app.store().getSchedulesForHabit(habit.id);
                HabitLog todayLog = app.store().getLogForHabitAndDate(habit.id, selectedDate);
                HabitSchedule rule = app.store().getScheduleForDate(habit.id, selectedDate);
                if (rule == null && schedules.isEmpty()) rule = StreakService.fallbackSchedule(habit);
                StreakStats streak = StreakService.calculate(habit, logs, schedules, selectedDate, app.settings().isVacationMode());
                if (todayLog != null && todayLog.isCompleted()) completedToday++;
                content.getChildren().add(buildHabitCard(habit, todayLog, rule, streak, logs));
            } catch (HabitTrackerException ex) {
                content.getChildren().add(theme.muted("Error loading " + habit.title + ": " + ex.getMessage(), 12));
            }
        }

        // Daily summary badge
        Label summary = theme.muted(completedToday + " of " + habits.size() + " completed on "
                + (selectedDate.equals(LocalDate.now()) ? "today" : selectedDate.format(SHORT_DATE))
                + "  •  " + app.store().modeLabel(), 12.5);
        summary.setPadding(new Insets(8, 0, 0, 2));
        content.getChildren().add(summary);

        ScrollPane scroll = new ScrollPane(new StackPane(content));
        scroll.setFitToWidth(true);
        scroll.setStyle("-fx-background: " + theme.background() + "; -fx-background-color: " + theme.background() + ";");

        Button fab = theme.peachButton("+  Create Habit", () -> new HabitEditorDialog(app, null, null).show());
        StackPane.setAlignment(fab, Pos.BOTTOM_RIGHT);
        StackPane.setMargin(fab, new Insets(0, 24, 20, 0));

        StackPane layered = new StackPane(scroll, fab);
        pane.setCenter(layered);
        return pane;
    }

    private VBox buildCalendar() {
        VBox box = new VBox(8);
        HBox controls = new HBox(8);
        controls.setAlignment(Pos.CENTER_LEFT);
        Button prev = theme.iconButton(IconGlyph.CHEVRON_LEFT, "Previous day", () -> {
            selectedDate = selectedDate.minusDays(1);
            app.refresh();
        });
        boolean isToday = selectedDate.equals(LocalDate.now());
        Button dateLabel = theme.textButton(isToday ? "Today · " + selectedDate.format(SHORT_DATE)
                : selectedDate.format(SHORT_DATE), this::pickDate);
        dateLabel.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(dateLabel, Priority.ALWAYS);
        Button next = theme.iconButton(IconGlyph.CHEVRON_RIGHT, "Next day", () -> {
            if (!selectedDate.isBefore(LocalDate.now())) return;
            selectedDate = selectedDate.plusDays(1);
            app.refresh();
        });
        next.setDisable(!selectedDate.isBefore(LocalDate.now()));
        controls.getChildren().addAll(prev, dateLabel, next);
        if (!isToday) {
            controls.getChildren().add(theme.textButton("Today", () -> {
                selectedDate = LocalDate.now();
                app.refresh();
            }));
        }

        HBox week = new HBox(6);
        LocalDate monday = selectedDate.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        for (int i = 0; i < 7; i++) {
            LocalDate day = monday.plusDays(i);
            String shortDow = day.getDayOfWeek().getDisplayName(TextStyle.NARROW, Locale.getDefault());
            Button pill = new Button(shortDow + "\n" + day.getDayOfMonth());
            pill.setMaxWidth(Double.MAX_VALUE);
            pill.setMinHeight(54);
            HBox.setHgrow(pill, Priority.ALWAYS);
            boolean sel = day.equals(selectedDate);
            boolean future = day.isAfter(LocalDate.now());
            pill.setDisable(future);
            String fill = sel ? (theme.dark() ? theme.selected() : theme.peach()) : theme.dayUnselected();
            String text = sel ? (theme.dark() ? theme.onSelected() : theme.peachInk()) : theme.ink();
            pill.setStyle("-fx-background-color: " + fill + "; -fx-text-fill: " + text
                    + "; -fx-background-radius: 12; -fx-font-weight: 700; -fx-text-alignment: center;");
            pill.setOnAction(e -> {
                selectedDate = day;
                app.refresh();
            });
            week.getChildren().add(pill);
        }
        box.getChildren().addAll(controls, week);
        return box;
    }

    private VBox buildHabitCard(Habit habit, HabitLog log, HabitSchedule rule,
                                StreakStats streak, List<HabitLog> history) {
        String accent = theme.habitHex(habit.color);
        VBox card = theme.card(18, 14);

        HBox top = new HBox(12);
        top.setAlignment(Pos.CENTER_LEFT);

        StackPane iconWrap = new StackPane(theme.icon(IconGlyph.fromHabitIcon(habit.icon), 22, accent));
        iconWrap.setMinSize(44, 44);
        iconWrap.setMaxSize(44, 44);
        iconWrap.setStyle("-fx-background-color: " + accent + "22; -fx-background-radius: 14;");

        VBox meta = new VBox(2);
        meta.getChildren().add(theme.heading(habit.title, 16));
        String unit = habit.customUnit.isBlank() ? ("timer".equals(habit.habitType) ? "min" : "") : habit.customUnit;
        String detail = StreakService.describeSchedule(rule)
                + "  •  " + streak.currentStreak() + "d streak (best " + streak.bestStreak() + "d)";
        if (habit.isAvoid()) {
            detail = (log != null && "failed".equals(log.status) ? "Lapse logged" : "Clean day") + "  •  " + detail;
        } else if (!"boolean".equals(habit.habitType)) {
            int val = log == null ? 0 : log.currentValue;
            detail = val + "/" + habit.targetCount + (unit.isEmpty() ? "" : " " + unit) + "  •  " + detail;
        }
        meta.getChildren().add(theme.muted(detail, 12.5));
        HBox.setHgrow(meta, Priority.ALWAYS);

        Button actionBtn = buildActionButton(habit, log, accent);
        top.getChildren().addAll(iconWrap, meta, actionBtn);
        card.getChildren().add(top);

        if (!"boolean".equals(habit.habitType) && !habit.isAvoid()) {
            ProgressBar bar = new ProgressBar(Math.min(1.0, (log == null ? 0 : log.currentValue) / (double) Math.max(1, habit.targetCount)));
            bar.setMaxWidth(Double.MAX_VALUE);
            bar.setPrefHeight(7);
            bar.setStyle("-fx-accent: " + accent + ";");
            card.getChildren().add(bar);
        }

        HBox footer = new HBox(4);
        footer.setAlignment(Pos.CENTER_RIGHT);
        if (!"boolean".equals(habit.habitType) && !habit.isAvoid()) {
            Button plus = theme.button("+" + habit.amountPerTap, theme.highSurface(), theme.ink(), 10,
                    () -> adjustValue(habit, log, habit.amountPerTap));
            Button minus = theme.button("-" + habit.amountPerTap, theme.highSurface(), theme.ink(), 10,
                    () -> adjustValue(habit, log, -habit.amountPerTap));
            footer.getChildren().addAll(minus, plus, theme.spacer());
        } else {
            footer.getChildren().add(theme.spacer());
        }
        Button histBtn = theme.iconButton(IconGlyph.HISTORY, "History", () -> showHistory(habit, history));
        Button editBtn = theme.iconButton(IconGlyph.EDIT_OUTLINED, "Edit",
                () -> new HabitEditorDialog(app, habit, rule).show());
        Button archBtn = theme.iconButton(IconGlyph.ARCHIVE_OUTLINED, "Archive", () -> {
            try {
                app.store().archiveHabit(habit.id);
                lastArchived = habit;
                app.refresh();
            } catch (HabitTrackerException ex) {
                theme.error("Archive failed", ex.getMessage());
            }
        });
        Button delBtn = theme.iconButton(IconGlyph.DELETE_OUTLINE, "Delete", () -> {
            if (theme.confirm("Delete habit", "Permanently delete \"" + habit.title + "\" and all its logs?", "Delete")) {
                try {
                    app.store().deleteHabit(habit.id);
                    app.refresh();
                } catch (HabitTrackerException ex) {
                    theme.error("Delete failed", ex.getMessage());
                }
            }
        });
        footer.getChildren().addAll(histBtn, editBtn, archBtn, delBtn);
        card.getChildren().add(footer);
        return card;
    }

    private Button buildActionButton(Habit habit, HabitLog log, String accent) {
        if (habit.isAvoid()) {
            boolean lapsed = log != null && "failed".equals(log.status);
            return theme.button(lapsed ? "Lapsed" : "Mark Lapse",
                    lapsed ? "#EF4444" : theme.highSurface(),
                    lapsed ? "#FFFFFF" : theme.ink(), 16, () -> {
                        try {
                            if (lapsed) app.store().deleteLogForHabitAndDate(habit.id, selectedDate);
                            else saveLog(habit, 1, "failed");
                            app.refresh();
                        } catch (HabitTrackerException ex) {
                            theme.error("Update failed", ex.getMessage());
                        }
                    });
        }
        boolean done = log != null && log.isCompleted();
        Button check = theme.iconButton(
                done ? IconGlyph.CHECK_CIRCLE : IconGlyph.CIRCLE_OUTLINED,
                done ? "Mark incomplete" : "Mark complete",
                () -> {
                    try {
                        if (done) app.store().deleteLogForHabitAndDate(habit.id, selectedDate);
                        else saveLog(habit, Math.max(1, habit.targetCount), "completed");
                        app.refresh();
                    } catch (HabitTrackerException ex) {
                        theme.error("Update failed", ex.getMessage());
                    }
                });
        check.setStyle("-fx-font-family: '" + theme.iconFontFamily()
                + "'; -fx-font-size: 28px; -fx-background-color: transparent; -fx-text-fill: "
                + (done ? accent : theme.muted()) + ";");
        return check;
    }

    private void adjustValue(Habit habit, HabitLog log, int delta) {
        int next = Math.max(0, (log == null ? 0 : log.currentValue) + delta);
        try {
            if (next == 0) {
                app.store().deleteLogForHabitAndDate(habit.id, selectedDate);
            } else {
                String status = (!habit.hasDailyGoal || next >= habit.targetCount) ? "completed" : "inProgress";
                saveLog(habit, next, status);
            }
            app.refresh();
        } catch (HabitTrackerException ex) {
            theme.error("Update failed", ex.getMessage());
        }
    }

    private void saveLog(Habit habit, int value, String status) throws HabitTrackerException {
        long day = selectedDate.toEpochDay();
        long now = System.currentTimeMillis();
        HabitLog log = new HabitLog(
                habit.id + "-" + day, habit.id, StreakService.epochMillis(selectedDate),
                status, value, false, day, "completed".equals(status) ? now : null);
        app.store().upsertLog(log);
    }

    private void pickDate() {
        Stage dialog = new Stage();
        dialog.initModality(Modality.APPLICATION_MODAL);
        dialog.initOwner(app.stage());
        dialog.setTitle("Choose date");
        DatePicker picker = new DatePicker(selectedDate);
        Button ok = theme.primary("Go", () -> {
            LocalDate chosen = picker.getValue();
            if (chosen != null && !chosen.isAfter(LocalDate.now())) {
                selectedDate = chosen;
                app.refresh();
            }
            dialog.close();
        });
        VBox box = new VBox(12, picker, ok);
        box.setPadding(new Insets(18));
        box.setStyle("-fx-background-color: " + theme.background() + ";");
        dialog.setScene(new Scene(box, 260, 130));
        dialog.showAndWait();
    }

    private void showHistory(Habit habit, List<HabitLog> logs) {
        Stage dialog = new Stage();
        dialog.initModality(Modality.APPLICATION_MODAL);
        dialog.initOwner(app.stage());
        dialog.setTitle(habit.title + " — History");

        VBox list = new VBox(8);
        list.setPadding(new Insets(16));
        list.setStyle("-fx-background-color: " + theme.background() + ";");

        if (logs.isEmpty()) {
            list.getChildren().add(theme.muted("No logs recorded yet.", 14));
        } else {
            for (HabitLog log : logs) {
                LocalDate d = LocalDate.ofEpochDay(log.targetEpochDay);
                HBox row = new HBox(10,
                        theme.body(d.format(SHORT_DATE), 14),
                        theme.spacer(),
                        theme.muted(log.status + " (" + log.currentValue + ")", 13));
                row.setPadding(new Insets(8, 12, 8, 12));
                row.setStyle("-fx-background-color: " + theme.surface() + "; -fx-background-radius: 10;");
                list.getChildren().add(row);
            }
        }

        // Quick manual past-date entry
        DatePicker datePicker = new DatePicker(selectedDate);
        TextField valField = new TextField("1");
        valField.setPrefWidth(64);
        Button saveBtn = theme.primary("Log", () -> {
            try {
                LocalDate d = datePicker.getValue();
                if (d == null || d.isAfter(LocalDate.now())) {
                    theme.error("Invalid date", "Future dates cannot be edited.");
                    return;
                }
                int v = Math.max(1, Integer.parseInt(valField.getText().trim()));
                long day = d.toEpochDay();
                app.store().upsertLog(new HabitLog(habit.id + "-" + day, habit.id,
                        StreakService.epochMillis(d), "completed", v, false, day, System.currentTimeMillis()));
                app.refresh();
                dialog.close();
            } catch (NumberFormatException | HabitTrackerException ex) {
                theme.error("Could not save log", ex.getMessage());
            }
        });
        HBox editor = new HBox(8, datePicker, valField, saveBtn);
        editor.setAlignment(Pos.CENTER_LEFT);
        list.getChildren().add(editor);

        ScrollPane scroll = new ScrollPane(list);
        scroll.setFitToWidth(true);
        dialog.setScene(new Scene(scroll, 380, 420));
        dialog.showAndWait();
    }
}
