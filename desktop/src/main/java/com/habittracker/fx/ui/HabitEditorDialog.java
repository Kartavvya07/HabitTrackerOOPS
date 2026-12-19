package com.habittracker.fx.ui;

import com.habittracker.fx.HabitTrackerApp;
import com.habittracker.fx.data.StreakService;
import com.habittracker.fx.exception.HabitTrackerException;
import com.habittracker.fx.exception.HabitValidationException;
import com.habittracker.fx.model.Habit;
import com.habittracker.fx.model.HabitSchedule;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** Create/Edit Habit dialog matching Android HabitEditor fields, icons, colors, and schedules. */
public final class HabitEditorDialog {
    private static final String[] ICONS = {
            "check", "fitness_center", "book", "water_drop", "self_improvement",
            "directions_run", "bedtime", "work", "code", "restaurant"
    };
    private static final String[] COLORS = {
            "blue", "green", "purple", "orange", "red", "teal", "pink", "indigo"
    };
    private static final String[] WEEKDAY_LABELS = {"Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun"};

    private final HabitTrackerApp app;
    private final Theme theme;
    private final Habit existing;
    private final HabitSchedule existingSchedule;

    private String selectedIcon;
    private String selectedColor;
    private int weekdaysMask;

    public HabitEditorDialog(HabitTrackerApp app, Habit existing, HabitSchedule existingSchedule) {
        this.app = app;
        this.theme = app.theme();
        this.existing = existing;
        this.existingSchedule = existingSchedule;
        this.selectedIcon = existing == null ? "check" : existing.icon;
        this.selectedColor = existing == null ? "green" : existing.color;
        this.weekdaysMask = existingSchedule == null ? 0b11111 : existingSchedule.weekdaysMask;
    }

    public void show() {
        Stage dialog = new Stage();
        dialog.initModality(Modality.APPLICATION_MODAL);
        dialog.initOwner(app.stage());
        dialog.setTitle(existing == null ? "Create Habit" : "Edit Habit");

        VBox content = new VBox(12);
        content.setPadding(new Insets(18));
        content.setStyle("-fx-background-color: " + theme.background() + ";");

        Label errorLabel = new Label();
        errorLabel.setWrapText(true);
        errorLabel.setStyle("-fx-text-fill: #DC2626; -fx-font-weight: 600;");
        errorLabel.setVisible(false);
        errorLabel.setManaged(false);

        TextField titleField = new TextField(existing == null ? "" : existing.title);
        titleField.setPromptText("Habit name (e.g., Read 20 pages)");
        TextArea descField = new TextArea(existing == null ? "" : existing.description);
        descField.setPromptText("Notes or motivation (optional)");
        descField.setPrefRowCount(2);

        // Live preview card
        HBox preview = new HBox(10);
        preview.setAlignment(Pos.CENTER_LEFT);
        preview.setPadding(new Insets(10, 14, 10, 14));
        Label previewIcon = theme.icon(IconGlyph.fromHabitIcon(selectedIcon), 22, theme.habitHex(selectedColor));
        Label previewTitle = theme.heading(titleField.getText().isBlank() ? "Your habit" : titleField.getText(), 15);
        preview.getChildren().addAll(previewIcon, previewTitle);
        preview.setStyle("-fx-background-color: " + theme.surface() + "; -fx-background-radius: 14;"
                + " -fx-border-color: " + theme.habitHex(selectedColor) + "; -fx-border-radius: 14; -fx-border-width: 1.5;");
        titleField.textProperty().addListener((obs, oldV, newV) ->
                previewTitle.setText(newV.isBlank() ? "Your habit" : newV));

        // Icon picker grid
        FlowPane iconPane = new FlowPane(6, 6);
        List<Button> iconButtons = new java.util.ArrayList<>();
        for (String name : ICONS) {
            Button b = theme.iconButton(IconGlyph.fromHabitIcon(name), name, null);
            Runnable style = () -> b.setStyle("-fx-font-family: '" + theme.iconFontFamily()
                    + "'; -fx-font-size: 20px; -fx-background-radius: 12; -fx-padding: 6;"
                    + " -fx-background-color: " + (name.equals(selectedIcon) ? theme.selected() : theme.surface())
                    + "; -fx-text-fill: " + (name.equals(selectedIcon) ? theme.onSelected() : theme.ink()) + ";");
            style.run();
            b.setOnAction(e -> {
                selectedIcon = name;
                previewIcon.setText(IconGlyph.fromHabitIcon(name).glyph);
                for (Button other : iconButtons) ((Runnable) other.getProperties().get("refresh")).run();
            });
            b.getProperties().put("refresh", style);
            iconButtons.add(b);
            iconPane.getChildren().add(b);
        }

        // Color picker grid
        FlowPane colorPane = new FlowPane(8, 8);
        List<Button> colorButtons = new java.util.ArrayList<>();
        for (String cname : COLORS) {
            Button b = new Button();
            b.setMinSize(32, 32);
            b.setMaxSize(32, 32);
            String hex = theme.habitHex(cname);
            Runnable style = () -> b.setStyle("-fx-background-color: " + hex + "; -fx-background-radius: 16;"
                    + " -fx-border-radius: 16; -fx-border-width: " + (cname.equals(selectedColor) ? "3" : "0")
                    + "; -fx-border-color: " + theme.ink() + ";");
            style.run();
            b.setOnAction(e -> {
                selectedColor = cname;
                previewIcon.setStyle("-fx-font-family: '" + theme.iconFontFamily()
                        + "'; -fx-font-size: 22px; -fx-text-fill: " + hex + ";");
                preview.setStyle("-fx-background-color: " + theme.surface() + "; -fx-background-radius: 14;"
                        + " -fx-border-color: " + hex + "; -fx-border-radius: 14; -fx-border-width: 1.5;");
                for (Button other : colorButtons) ((Runnable) other.getProperties().get("refresh")).run();
            });
            b.getProperties().put("refresh", style);
            colorButtons.add(b);
            colorPane.getChildren().add(b);
        }

        // Tracking mode & type
        ComboBox<String> modeBox = new ComboBox<>();
        modeBox.getItems().addAll("normal", "avoid", "custom");
        modeBox.setValue(existing == null ? "normal" : existing.trackingMode);

        ComboBox<String> typeBox = new ComboBox<>();
        typeBox.getItems().addAll("boolean", "numeric", "timer");
        typeBox.setValue(existing == null ? "boolean" : existing.habitType);

        TextField targetField = new TextField(String.valueOf(existing == null ? 1 : existing.targetCount));
        targetField.setPromptText("Target (count or minutes)");
        TextField unitField = new TextField(existing == null ? "" : existing.customUnit);
        unitField.setPromptText("Unit (e.g., pages, glasses)");
        TextField perTapField = new TextField(String.valueOf(existing == null ? 1 : existing.amountPerTap));
        perTapField.setPromptText("Amount per tap");
        CheckBox dailyGoalCheck = new CheckBox("Has daily goal");
        dailyGoalCheck.setSelected(existing == null || existing.hasDailyGoal);
        dailyGoalCheck.setStyle("-fx-text-fill: " + theme.ink() + ";");

        // Schedule
        ComboBox<String> scheduleBox = new ComboBox<>();
        scheduleBox.getItems().addAll("daily", "selected_weekdays", "weekly_target", "monthly_target", "every_n_days");
        scheduleBox.setValue(existingSchedule == null ? "daily" : existingSchedule.scheduleType);
        TextField periodTargetField = new TextField(String.valueOf(existingSchedule == null ? 3 : existingSchedule.targetCount));
        TextField intervalField = new TextField(String.valueOf(existingSchedule == null ? 2 : existingSchedule.intervalDays));
        DatePicker effectivePicker = new DatePicker(existingSchedule == null
                ? LocalDate.now() : LocalDate.ofEpochDay(existingSchedule.effectiveFromEpochDay));

        HBox weekdaysRow = new HBox(4);
        for (int i = 0; i < 7; i++) {
            final int bit = 1 << i;
            CheckBox cb = new CheckBox(WEEKDAY_LABELS[i]);
            cb.setSelected((weekdaysMask & bit) != 0);
            cb.setStyle("-fx-text-fill: " + theme.ink() + ";");
            cb.selectedProperty().addListener((obs, o, on) -> {
                if (on) weekdaysMask |= bit;
                else weekdaysMask &= ~bit;
            });
            weekdaysRow.getChildren().add(cb);
        }

        // Reminder & alarm
        CheckBox reminderCheck = new CheckBox("Enable reminder");
        reminderCheck.setSelected(existing != null && existing.reminderEnabled);
        reminderCheck.setStyle("-fx-text-fill: " + theme.ink() + ";");
        TextField reminderTime = new TextField(existing == null || existing.reminderTime == null ? "08:00" : existing.reminderTime);
        reminderTime.setPromptText("HH:mm");
        CheckBox alarmCheck = new CheckBox("Alarm sound enabled");
        alarmCheck.setSelected(existing != null && existing.alarmEnabled);
        alarmCheck.setStyle("-fx-text-fill: " + theme.ink() + ";");

        Runnable updateVisibility = () -> {
            String sched = scheduleBox.getValue();
            boolean showDays = "selected_weekdays".equals(sched);
            boolean showPeriod = sched.endsWith("_target");
            boolean showInterval = "every_n_days".equals(sched);
            weekdaysRow.setVisible(showDays);
            weekdaysRow.setManaged(showDays);
            periodTargetField.setVisible(showPeriod);
            periodTargetField.setManaged(showPeriod);
            intervalField.setVisible(showInterval);
            intervalField.setManaged(showInterval);

            boolean custom = "custom".equals(modeBox.getValue());
            unitField.setVisible(custom);
            unitField.setManaged(custom);
            perTapField.setVisible(custom);
            perTapField.setManaged(custom);
            dailyGoalCheck.setVisible(custom);
            dailyGoalCheck.setManaged(custom);

            boolean showTarget = !"boolean".equals(typeBox.getValue()) && !"avoid".equals(modeBox.getValue());
            targetField.setVisible(showTarget);
            targetField.setManaged(showTarget);

            reminderTime.setDisable(!reminderCheck.isSelected());
            alarmCheck.setDisable(!reminderCheck.isSelected());
        };
        scheduleBox.setOnAction(e -> updateVisibility.run());
        modeBox.setOnAction(e -> updateVisibility.run());
        typeBox.setOnAction(e -> updateVisibility.run());
        reminderCheck.setOnAction(e -> updateVisibility.run());
        updateVisibility.run();

        content.getChildren().addAll(
                errorLabel,
                preview,
                theme.muted("Name", 12), titleField,
                theme.muted("Description", 12), descField,
                theme.muted("Icon", 12), iconPane,
                theme.muted("Color", 12), colorPane,
                new HBox(10, new VBox(4, theme.muted("Tracking mode", 12), modeBox),
                        new VBox(4, theme.muted("Habit type", 12), typeBox)),
                targetField, unitField, perTapField, dailyGoalCheck,
                theme.muted("Schedule", 12), scheduleBox, weekdaysRow,
                periodTargetField, intervalField,
                theme.muted("Effective from", 12), effectivePicker,
                new HBox(12, reminderCheck, reminderTime),
                alarmCheck
        );

        Button cancel = theme.textButton("Cancel", dialog::close);
        Button save = theme.primary(existing == null ? "Create Habit" : "Save Changes", () -> {
            try {
                String name = titleField.getText().trim();
                if (name.isEmpty()) throw new HabitValidationException("Enter a habit name");

                String mode = modeBox.getValue();
                String type = "avoid".equals(mode) ? "boolean" : typeBox.getValue();
                int target = "boolean".equals(type) ? 1 : parsePositive(targetField.getText(), "target");
                int perTap = "custom".equals(mode) ? parsePositive(perTapField.getText(), "amount per tap") : 1;
                String schedType = "avoid".equals(mode) ? "daily" : scheduleBox.getValue();
                int pTarget = schedType.endsWith("_target") ? parsePositive(periodTargetField.getText(), "period target") : 1;
                int everyN = "every_n_days".equals(schedType) ? parsePositive(intervalField.getText(), "interval days") : 1;
                int mask = "selected_weekdays".equals(schedType) ? weekdaysMask : 0;
                if ("selected_weekdays".equals(schedType) && mask == 0) {
                    throw new HabitValidationException("Choose at least one weekday");
                }

                long now = System.currentTimeMillis();
                String id = existing == null ? UUID.randomUUID().toString() : existing.id;
                long created = existing == null ? now : existing.createdAtMillis;
                LocalDate effective = effectivePicker.getValue() == null ? LocalDate.now() : effectivePicker.getValue();
                long startDay = existing == null ? effective.toEpochDay() : existing.startDateEpochDay;
                String freq = switch (schedType) {
                    case "weekly_target" -> "weekly";
                    case "monthly_target" -> "monthly";
                    default -> "daily";
                };
                String rTime = reminderCheck.isSelected() ? reminderTime.getText().trim() : null;
                Habit habit = new Habit(
                        id, name, descField.getText().trim(), selectedIcon, selectedColor,
                        freq, type, target, created, now,
                        existing != null && existing.archived, rTime, reminderCheck.isSelected(),
                        reminderCheck.isSelected() && alarmCheck.isSelected(),
                        existing == null ? null : existing.alarmSoundUri,
                        startDay, mode, unitField.getText().trim(), perTap,
                        !"custom".equals(mode) || dailyGoalCheck.isSelected());
                HabitSchedule schedule = new HabitSchedule(
                        id + "-schedule-" + effective.toEpochDay(), id, schedType,
                        pTarget, everyN, mask, effective.toEpochDay(), null);
                app.store().saveHabit(habit, schedule, existing != null);
                app.refresh();
                dialog.close();
            } catch (HabitValidationException ex) {
                errorLabel.setText(ex.getMessage());
                errorLabel.setVisible(true);
                errorLabel.setManaged(true);
            } catch (HabitTrackerException ex) {
                theme.error("Could not save habit", ex.getMessage());
            }
        });

        HBox footer = new HBox(10, theme.spacer(), cancel, save);
        footer.setPadding(new Insets(12, 18, 14, 18));
        footer.setStyle("-fx-background-color: " + theme.surface() + "; -fx-border-color: " + theme.faintOutline()
                + "; -fx-border-width: 1 0 0 0;");

        ScrollPane scroll = new ScrollPane(content);
        scroll.setFitToWidth(true);
        scroll.setStyle("-fx-background: " + theme.background() + "; -fx-background-color: " + theme.background() + ";");

        VBox shell = new VBox(scroll, footer);
        VBox.setVgrow(scroll, Priority.ALWAYS);

        dialog.setScene(new Scene(shell, 460, 620));
        dialog.showAndWait();
    }

    private static int parsePositive(String text, String field) throws HabitValidationException {
        try {
            int value = Integer.parseInt(text.trim());
            if (value < 1) throw new NumberFormatException();
            return value;
        } catch (NumberFormatException ex) {
            throw new HabitValidationException("Enter a positive whole number for " + field);
        }
    }
}
