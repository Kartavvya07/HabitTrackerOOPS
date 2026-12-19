package com.habittracker.app.ui;

import android.app.TimePickerDialog;
import android.provider.Settings;
import android.text.InputType;
import android.text.Layout;
import android.view.Gravity;
import android.view.View;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.GridLayout;
import android.widget.LinearLayout;
import android.widget.Switch;

import com.habittracker.app.MainActivity;
import com.habittracker.app.data.db.HabitEntity;
import com.habittracker.app.data.db.HabitScheduleEntity;
import com.habittracker.app.domain.HabitActions;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;
import java.util.Arrays;
import java.util.Locale;
import java.util.UUID;

public final class HabitEditor {
    static final String[] ICONS = {"check", "fitness_center", "book", "water_drop", "self_improvement",
            "directions_run", "bedtime", "work", "code", "restaurant"};
    static final String[] ICON_LABELS = {"Check", "Fitness", "Book", "Water", "Meditation",
            "Run", "Sleep", "Work", "Code", "Food"};
    private static final Icon[] MATERIAL_ICONS = {Icon.CHECK_CIRCLE_OUTLINE, Icon.FITNESS_CENTER,
            Icon.BOOK_OUTLINED, Icon.WATER_DROP_OUTLINED, Icon.SELF_IMPROVEMENT,
            Icon.DIRECTIONS_RUN, Icon.BEDTIME_OUTLINED, Icon.WORK_OUTLINE, Icon.CODE, Icon.RESTAURANT};
    static final String[] COLORS = {"blue", "green", "purple", "orange", "red", "teal", "pink", "indigo"};
    private static final int[] PALETTE = {0xff2563eb, 0xff10b981, 0xff8b5cf6, 0xfff59e0b,
            0xffef4444, 0xff14b8a6, 0xffec4899, 0xff6366f1};
    private static final String[] MODES = {"normal", "avoid", "custom"};
    private static final String[] TYPES = {"boolean", "numeric", "timer"};
    private static final String[] SCHEDULES = {"daily", "selected_weekdays", "weekly_target", "monthly_target", "every_n_days"};
    private static final String[] SCHEDULE_LABELS = {"Daily", "Selected weekdays", "Times per week", "Times per month", "Every N days"};
    private static final String[] WEEKDAYS = {"Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday"};
    private static final int WORDS = InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES;
    private static final int NUMBER = InputType.TYPE_CLASS_NUMBER;

    private final MainActivity app;
    private final Ui ui;
    private final HabitEntity existing;
    private final String id;
    private LinearLayout identity, tracking, reminder;
    private EditText title, description, unit, target, increment, duration, periodTarget, interval;
    private Switch goal, enabled, alarm;
    private String icon, color, mode, type, scheduleType, sound;
    private LocalDate effective;
    private LocalTime time;
    private int weekdays, step;
    private HabitScheduleEntity original;
    private boolean loaded, loading, saving;

    public HabitEditor(MainActivity app, HabitEntity existing) {
        this.app = app;
        this.ui = app.ui;
        this.existing = existing;
        id = existing == null ? UUID.randomUUID().toString() : existing.id;
    }

    public void show() {
        var page = ui.centeredPage(existing == null ? "Create New Habit" : "Edit Habit");
        ui.bodyWidth(560, 20);
        if (!loaded && existing != null) {
            page.addView(ui.detail("Loading habit…"));
            if (!loading) {
                loading = true;
                app.run(() -> {
                    var active = app.actions.schedule(existing, LocalDate.now());
                    if (active != null) return active;
                    var schedules = app.habits.getSchedulesForHabit(id);
                    return schedules.isEmpty() ? HabitActions.fallbackSchedule(existing) : schedules.get(0);
                }, schedule -> {
                    loading = false;
                    if (!ui.isCurrent(page)) return;
                    initialize(schedule);
                    show();
                }, error -> {
                    loading = false;
                    if (!ui.isCurrent(page)) return;
                    page.removeAllViews();
                    page.addView(ui.button("Retry loading habit", this::show));
                    app.report(error);
                });
            }
            return;
        }
        if (!loaded) initialize(null);
        if (existing == null) {
            String[] headings = {"Make it yours", "How will you track it?", "Pick a time"};
            String[] stages = {"Name & look", "Tracking", "Reminder"};
            String[] prompts = {"Choose a name you’ll recognize at a glance.",
                    "Choose what to log and when this habit repeats.", "Set an optional reminder for this habit."};
            var progress = ui.row();
            progress.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            for (int i = 0; i < stages.length; i++) {
                var line = new View(app);
                line.setBackground(ui.shape(i < step ? 0xff37786f
                        : i == step ? 0xffe8ac72 : ui.faintOutline(), 3));
                var placement = new LinearLayout.LayoutParams(0, ui.dp(4), 1);
                if (i < stages.length - 1) placement.setMarginEnd(ui.dp(8));
                progress.addView(line, placement);
            }
            page.addView(progress);
            ui.gap(page, 6);
            var stage = ui.heading(stages[step], 12);
            stage.setPadding(0, 0, 0, 0);
            stage.setContentDescription("Step " + (step + 1) + " of " + stages.length + ": " + stages[step]);
            page.addView(stage);
            ui.gap(page, 20);
            page.addView(ui.heading(headings[step], 28));
            page.addView(ui.detail(prompts[step]));
            ui.gap(page, 16);
            attach(page, new LinearLayout[]{identity, tracking, reminder}[step]);
            if (step == 2) page.addView(ui.tile(Icon.CHECK_CIRCLE_OUTLINE, title.getText().toString(),
                    "Ready to add to your habits", null, null));
            ui.footer(ui.peachButton(step == 2 ? "Save Habit" : "Continue", this::advance));
            if (step > 0) app.onBack(() -> { step--; app.render(); });
        } else {
            attach(page, identity);
            attach(page, tracking);
            attach(page, reminder);
            ui.action(existing.isArchived ? Icon.UNARCHIVE_OUTLINED : Icon.ARCHIVE_OUTLINED,
                    existing.isArchived ? "Restore habit" : "Archive habit", this::archive);
            var controls = ui.row();
            ui.weight(controls, ui.textButton("Cancel", app::back));
            ui.weight(controls, ui.primary("Update Habit", this::advance));
            ui.gap(page, 16);
            page.addView(controls);
        }
    }

    private void initialize(HabitScheduleEntity schedule) {
        loaded = true;
        original = schedule;
        icon = existing == null ? "check" : existing.icon;
        color = existing == null ? "blue" : existing.color;
        mode = existing == null ? "normal" : existing.trackingMode;
        type = existing == null ? "boolean" : existing.habitType;
        scheduleType = schedule == null ? "daily" : schedule.scheduleType;
        weekdays = schedule == null ? 0 : schedule.weekdaysMask;
        effective = schedule == null ? LocalDate.now() : LocalDate.ofEpochDay(schedule.effectiveFromEpochDay);
        sound = existing == null ? null : existing.alarmSoundUri;
        time = LocalTime.of(9, 0);
        if (existing != null && existing.reminderTime != null) {
            try { time = LocalTime.parse(existing.reminderTime, DateTimeFormatter.ofPattern("H:mm")); }
            catch (java.time.format.DateTimeParseException ignored) { }
        }

        identity = ui.column();
        var preview = ui.row();
        preview.setBackground(ui.shape(0xff16454f, 14));
        preview.setPadding(ui.dp(14), ui.dp(14), ui.dp(14), ui.dp(14));
        var sampleIcon = ui.icon(habitIcon(icon), 24, habitColor(color));
        preview.addView(sampleIcon, new LinearLayout.LayoutParams(ui.dp(40), ui.dp(40)));
        var sampleName = ui.heading(existing == null ? "Your habit" : existing.title, 22);
        sampleName.setTextColor(0xffffffff);
        sampleName.setPadding(ui.dp(12), 0, 0, 0);
        sampleName.setMaxLines(2);
        ui.weight(preview, sampleName);
        if (existing == null) identity.addView(preview);
        title = ui.field(identity, "Habit Title", existing == null ? "" : existing.title, WORDS);
        title.setHint("Read before bed");
        title.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence text, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence text, int start, int before, int count) {
                sampleName.setText(text.toString().isBlank() ? "Your habit" : text);
            }
            @Override public void afterTextChanged(Editable text) {}
        });
        description = ui.field(identity, "Description (Optional)", existing == null ? "" : existing.description,
                WORDS | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        ui.gap(identity, 12);
        identity.addView(ui.heading("Icon", 14));
        Button[] iconButtons = new Button[ICONS.length];
        Button[] colorButtons = new Button[COLORS.length];
        Runnable appearance = () -> {
            sampleIcon.setText(habitIcon(icon).glyph);
            sampleIcon.setTextColor(habitColor(color));
            sampleIcon.setBackground(ui.shape(androidx.core.graphics.ColorUtils.blendARGB(
                    0xffffffff, habitColor(color), .18f), 20));
            for (int i = 0; i < iconButtons.length; i++) {
                if (iconButtons[i] == null) continue;
                boolean checked = habitIcon(icon) == MATERIAL_ICONS[i];
                ui.styleButton(iconButtons[i], checked ? ui.selected() : ui.highestSurface(),
                        checked ? ui.onSelected() : ui.muted(), 12);
                iconButtons[i].setSelected(checked);
            }
            for (int i = 0; i < colorButtons.length; i++) {
                if (colorButtons[i] == null) continue;
                boolean checked = COLORS[i].equals(color);
                int checkmark = androidx.core.graphics.ColorUtils.calculateContrast(0xffffffff, PALETTE[i]) >= 3
                        ? 0xffffffff : 0xff172421;
                ui.styleButton(colorButtons[i], PALETTE[i], checkmark, 24);
                colorButtons[i].setText(checked ? Icon.CHECK.glyph : "");
                colorButtons[i].setSelected(checked);
            }
        };
        var iconOptions = new AppearanceGrid();
        identity.addView(iconOptions);
        for (int i = 0; i < ICONS.length; i++) {
            int index = i;
            var action = ui.iconButton(MATERIAL_ICONS[i], ICON_LABELS[i] + " icon", () -> {
                icon = ICONS[index];
                appearance.run();
            });
            iconButtons[i] = action;
            iconOptions.addOption(action);
        }
        ui.gap(identity, 8);
        identity.addView(ui.heading("Color", 14));
        var colorOptions = new AppearanceGrid();
        identity.addView(colorOptions);
        for (int i = 0; i < COLORS.length; i++) {
            int index = i;
            var action = ui.iconButton(Icon.CHECK, COLORS[i] + " color", () -> {
                color = COLORS[index];
                appearance.run();
            });
            colorButtons[i] = action;
            colorOptions.addOption(action);
        }
        appearance.run();

        tracking = ui.column();
        var modes = new TrackingChoices();
        var types = new TrackingChoices();
        tracking.addView(modes);
        var hint = ui.detail("");
        hint.setPadding(0, ui.dp(8), 0, ui.dp(12));
        tracking.addView(hint);
        tracking.addView(types);
        Button[] modeChoices = new Button[MODES.length];
        Button[] typeChoices = new Button[TYPES.length];
        var custom = ui.column();
        tracking.addView(custom);
        addTrackingControl(custom, ui.button("Choose a measurement preset", this::preset));
        unit = ui.field(custom, "Unit", existing == null ? "" : existing.customUnit, WORDS);
        goal = ui.toggle("Set a daily target", existing == null || existing.hasDailyGoal);
        custom.addView(goal);
        increment = ui.field(custom, "Amount per tap", existing == null ? "1" : "" + existing.amountPerTap, NUMBER);
        var count = ui.column();
        tracking.addView(count);
        target = ui.field(count, "Target Count", existing == null || "timer".equals(type) ? "1" : "" + existing.targetCount, NUMBER);
        var timer = ui.column();
        tracking.addView(timer);
        duration = ui.field(timer, "Target Duration (seconds)", existing != null && "timer".equals(type)
                ? "" + existing.targetCount : "900", NUMBER);
        var scheduling = ui.column();
        tracking.addView(scheduling);
        scheduleControls(scheduling, schedule);
        Runnable options = () -> {
            boolean isCustom = "custom".equals(mode);
            boolean normal = "normal".equals(mode);
            hint.setText(switch (mode) {
                case "avoid" -> "Clean days count automatically. Log only a lapse.";
                case "custom" -> "Record an amount with a unit and optional target.";
                default -> "Check it off when you do it.";
            });
            for (int i = 0; i < MODES.length; i++) {
                if (modeChoices[i] != null) updateChoice(modeChoices[i], MODES[i].equals(mode));
                if (typeChoices[i] != null) updateChoice(typeChoices[i], TYPES[i].equals(type));
            }
            custom.setVisibility(isCustom ? View.VISIBLE : View.GONE);
            types.setVisibility(normal ? View.VISIBLE : View.GONE);
            count.setVisibility("numeric".equals(type) && (!isCustom || goal.isChecked()) ? View.VISIBLE : View.GONE);
            timer.setVisibility(normal && "timer".equals(type) ? View.VISIBLE : View.GONE);
            scheduling.setVisibility("avoid".equals(mode) ? View.GONE : View.VISIBLE);
        };
        goal.setOnCheckedChangeListener((button, checked) -> options.run());
        String[] modeLabels = {"Normal", "Avoid", "Custom"};
        String[] typeLabels = {"Boolean", "Numeric", "Timer"};
        for (int i = 0; i < MODES.length; i++) {
            int index = i;
            modeChoices[i] = ui.button(modeLabels[i], () -> {
                mode = MODES[index];
                type = "custom".equals(mode) ? "numeric" : "boolean";
                options.run();
            });
            typeChoices[i] = ui.button(typeLabels[i], () -> { type = TYPES[index]; options.run(); });
            modes.addView(modeChoices[i]);
            types.addView(typeChoices[i]);
        }
        options.run();
        reminder = ui.column();
        reminderControls();
    }

    private final class AppearanceGrid extends GridLayout {
        private int columns;

        AppearanceGrid() {
            super(app);
            setOrientation(HORIZONTAL);
        }

        void addOption(Button button) {
            var params = new GridLayout.LayoutParams();
            params.width = ui.dp(48);
            params.height = ui.dp(48);
            params.setMargins(ui.dp(4), ui.dp(4), ui.dp(4), ui.dp(4));
            addView(button, params);
        }

        @Override protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
            int cellWidth = ui.dp(48) + 2 * ui.dp(4);
            int fittingColumns = Math.max(1, MeasureSpec.getSize(widthMeasureSpec) / cellWidth);
            if (columns != fittingColumns) {
                // Discard positions assigned by GridLayout at the previous width.
                for (int i = 0; i < getChildCount(); i++) {
                    var params = (GridLayout.LayoutParams) getChildAt(i).getLayoutParams();
                    params.rowSpec = spec(UNDEFINED);
                    params.columnSpec = spec(UNDEFINED);
                }
                setColumnCount(UNDEFINED);
                setColumnCount(fittingColumns);
                columns = fittingColumns;
            }
            super.onMeasure(widthMeasureSpec, heightMeasureSpec);
        }
    }

    private final class TrackingChoices extends LinearLayout {
        TrackingChoices() {
            super(app);
        }

        @Override protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
            int gap = ui.dp(8);
            int minButtonWidth = 0;
            for (int i = 0; i < getChildCount(); i++) {
                var button = (Button) getChildAt(i);
                int textWidth = (int) Math.ceil(Layout.getDesiredWidth(button.getText(), button.getPaint()));
                minButtonWidth = Math.max(minButtonWidth,
                        textWidth + button.getCompoundPaddingLeft() + button.getCompoundPaddingRight());
            }
            int needed = minButtonWidth * getChildCount() + gap * (getChildCount() - 1);
            boolean stacked = needed > MeasureSpec.getSize(widthMeasureSpec);
            setOrientation(stacked ? VERTICAL : HORIZONTAL);
            for (int i = 0; i < getChildCount(); i++) {
                var params = (LinearLayout.LayoutParams) getChildAt(i).getLayoutParams();
                params.width = stacked ? LayoutParams.MATCH_PARENT : 0;
                params.height = stacked ? LayoutParams.WRAP_CONTENT : LayoutParams.MATCH_PARENT;
                params.weight = stacked ? 0 : 1;
                params.setMarginStart(!stacked && i > 0 ? gap : 0);
                params.resolveLayoutDirection(getLayoutDirection());
                params.topMargin = stacked && i > 0 ? gap : 0;
            }
            super.onMeasure(widthMeasureSpec, heightMeasureSpec);
        }
    }

    private void addTrackingControl(LinearLayout group, View control) {
        var params = new LinearLayout.LayoutParams(-1, -2);
        params.topMargin = ui.dp(8);
        group.addView(control, params);
    }

    private void updateChoice(Button button, boolean active) {
        ui.styleButton(button, active ? ui.selected() : ui.surface(), active ? ui.onSelected() : ui.ink(), 12);
        button.setSelected(active);
    }

    private void preset() {
        String[] labels = {"Water", "Reading", "Time spent", "Steps", "Rating", "From scratch"};
        String[] units = {"ml", "pages", "minutes", "steps", "points", ""};
        int[] targets = {1500, 20, 30, 8000, 5, 1};
        int[] amounts = {250, 5, 5, 500, 1, 1};
        ui.choose("Measurement preset", labels, -1, i -> {
            unit.setText(units[i]);
            target.setText("" + targets[i]);
            increment.setText("" + amounts[i]);
            goal.setChecked(i != 4);
        });
    }

    private void scheduleControls(LinearLayout group, HabitScheduleEntity original) {
        var schedule = ui.button("Schedule", () -> {});
        addTrackingControl(group, schedule);
        var days = ui.button("Choose weekdays", () -> {});
        addTrackingControl(group, days);
        var targetGroup = ui.column();
        group.addView(targetGroup);
        periodTarget = ui.field(targetGroup, "Completions per period", original == null ? "1" : "" + original.targetCount, NUMBER);
        var intervalGroup = ui.column();
        group.addView(intervalGroup);
        interval = ui.field(intervalGroup, "Days between occurrences", original == null ? "1" : "" + original.intervalDays, NUMBER);
        var starts = ui.button("Schedule starts · " + Ui.dateLabel(effective), () -> {});
        addTrackingControl(group, starts);
        starts.setOnClickListener(view -> ui.date(effective, LocalDate.of(2000, 1, 1), LocalDate.now().plusDays(3650),
                date -> { effective = date; starts.setText("Schedule starts · " + Ui.dateLabel(date)); }));
        Runnable update = () -> {
            schedule.setText("Schedule · " + SCHEDULE_LABELS[Math.max(0, Arrays.asList(SCHEDULES).indexOf(scheduleType))]);
            days.setVisibility("selected_weekdays".equals(scheduleType) ? View.VISIBLE : View.GONE);
            days.setText(weekdays == 0 ? "Choose weekdays" : weekdayLabels(weekdays));
            targetGroup.setVisibility(scheduleType.endsWith("_target") ? View.VISIBLE : View.GONE);
            intervalGroup.setVisibility("every_n_days".equals(scheduleType) ? View.VISIBLE : View.GONE);
        };
        schedule.setOnClickListener(view -> ui.choose("Schedule", SCHEDULE_LABELS,
                Arrays.asList(SCHEDULES).indexOf(scheduleType), index -> { scheduleType = SCHEDULES[index]; update.run(); }));
        days.setOnClickListener(view -> {
            boolean[] checked = new boolean[7];
            for (int i = 0; i < 7; i++) checked[i] = (weekdays & (1 << i)) != 0;
            new android.app.AlertDialog.Builder(app).setTitle("Choose weekdays")
                    .setMultiChoiceItems(WEEKDAYS, checked, (dialog, index, value) -> checked[index] = value)
                    .setNegativeButton("Cancel", null).setPositiveButton("Set", (dialog, which) -> {
                        weekdays = 0;
                        for (int i = 0; i < 7; i++) if (checked[i]) weekdays |= 1 << i;
                        update.run();
                    }).show();
        });
        update.run();
    }

    private void reminderControls() {
        enabled = ui.toggle("Enable reminder", existing != null && existing.isReminderEnabled);
        reminder.addView(enabled);
        var options = ui.column();
        reminder.addView(options);
        var timeButton = ui.button(time.format(DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT)), () -> {});
        timeButton.setOnClickListener(view -> new TimePickerDialog(app, (picker, hour, minute) -> {
            time = LocalTime.of(hour, minute);
            timeButton.setText(time.format(DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT)));
        }, time.getHour(), time.getMinute(), android.text.format.DateFormat.is24HourFormat(app)).show());
        options.addView(timeButton);
        alarm = ui.toggle("Ring like an alarm", existing != null && existing.alarmEnabled);
        options.addView(alarm);
        var audio = ui.column();
        options.addView(audio);
        var soundButton = ui.button("Alarm sound · " + app.soundName(sound), () -> {});
        audio.addView(soundButton);
        soundButton.setOnClickListener(view -> app.pickSound(sound, value -> {
            sound = value;
            soundButton.setText("Alarm sound · " + app.soundName(sound));
        }));
        if (android.os.Build.VERSION.SDK_INT >= 31) {
            audio.addView(ui.button("Exact alarm settings", () -> {
                if (app.reminders.canScheduleExactAlarms()) ui.toast("Exact alarms are enabled");
                else app.openSystemSettings(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM);
            }));
        }
        enabled.setOnCheckedChangeListener((button, checked) -> options.setVisibility(checked ? View.VISIBLE : View.GONE));
        alarm.setOnCheckedChangeListener((button, checked) -> audio.setVisibility(checked ? View.VISIBLE : View.GONE));
        options.setVisibility(enabled.isChecked() ? View.VISIBLE : View.GONE);
        audio.setVisibility(alarm.isChecked() ? View.VISIBLE : View.GONE);
    }

    private void advance() {
        if (saving) return;
        if (title.getText().toString().trim().isEmpty()) {
            title.setError("Enter a habit name");
            return;
        }
        try {
            if (existing != null || step == 1) { target(); schedule(); }
            if (existing == null && step < 2) {
                step++;
                app.render();
                return;
            }
            saving = true;
            if (enabled.isChecked() && !app.reminders.hasNotificationPermission()) {
                app.requestNotifications(granted -> {
                    if (granted) save();
                    else {
                        saving = false;
                        enabled.setChecked(false);
                        ui.toast("Notifications are off. Save again to continue without a reminder.");
                    }
                });
            } else save();
        } catch (IllegalArgumentException error) {
            saving = false;
            app.report(error);
        }
    }

    private int target() {
        if ("timer".equals(type)) return Ui.number(duration, 1);
        if ("custom".equals(mode)) {
            Ui.number(increment, 1);
            if (!goal.isChecked()) return 1;
        }
        return "numeric".equals(type) ? Ui.number(target, 1) : 1;
    }

    private HabitScheduleEntity schedule() {
        boolean avoid = "avoid".equals(mode);
        String kind = avoid ? "daily" : scheduleType;
        int count = kind.endsWith("_target") ? Ui.number(periodTarget, 1) : 1;
        int every = "every_n_days".equals(kind) ? Ui.number(interval, 1) : 1;
        int mask = "selected_weekdays".equals(kind) ? weekdays : 0;
        if ("selected_weekdays".equals(kind) && mask == 0) throw new IllegalArgumentException("Choose at least one weekday");
        long day = effective.toEpochDay();
        if (original != null && original.scheduleType.equals(kind) && original.targetCount == count
                && original.intervalDays == every && original.weekdaysMask == mask
                && original.effectiveFromEpochDay == day) return null;
        return new HabitScheduleEntity(id + "-schedule-" + day, id, kind, count, every, mask, day, null);
    }

    private void save() {
        var schedule = schedule();
        long now = System.currentTimeMillis();
        String frequency = "avoid".equals(mode) ? "daily" : switch (scheduleType) {
            case "weekly_target" -> "weekly";
            case "monthly_target" -> "monthly";
            default -> "daily";
        };
        var habit = new HabitEntity(id, title.getText().toString().trim(), description.getText().toString().trim(),
                icon, color, frequency, type, target(), existing == null ? now : existing.createdAtMillis,
                now, existing != null && existing.isArchived,
                enabled.isChecked() ? String.format(Locale.ROOT, "%02d:%02d", time.getHour(), time.getMinute()) : null,
                enabled.isChecked());
        if (existing != null) habit.startDateEpochDay = existing.startDateEpochDay;
        habit.trackingMode = mode;
        habit.customUnit = unit.getText().toString().trim();
        habit.hasDailyGoal = !"custom".equals(mode) || goal.isChecked();
        habit.amountPerTap = "custom".equals(mode) ? Ui.number(increment, 1) : 1;
        habit.alarmEnabled = enabled.isChecked() && alarm.isChecked();
        habit.alarmSoundUri = sound;
        app.run(() -> { app.actions.save(habit, schedule, existing != null); return null; },
                ignored -> { if (ui.isCurrent(identity) || ui.isCurrent(reminder)) app.back(); },
                error -> { saving = false; app.report(error); });
    }

    private void archive() {
        app.run(() -> {
            if (existing.isArchived) app.actions.restore(existing);
            else app.actions.archive(existing);
            return null;
        }, ignored -> app.back());
    }

    private static void attach(LinearLayout to, View view) {
        if (view.getParent() instanceof ViewGroup parent) parent.removeView(view);
        to.addView(view);
    }

    static Icon habitIcon(String icon) {
        int index = Arrays.asList(ICONS).indexOf(icon);
        if (index < 0) index = switch (icon) {
            case "fitness" -> 1;
            case "water" -> 3;
            case "meditation" -> 4;
            case "run" -> 5;
            case "sleep" -> 6;
            default -> 0;
        };
        return MATERIAL_ICONS[index];
    }

    static int habitColor(String color) {
        int index = Arrays.asList(COLORS).indexOf(color);
        return PALETTE[Math.max(0, index)];
    }

    static String weekdayLabels(int mask) {
        var labels = new java.util.ArrayList<String>();
        for (int i = 0; i < WEEKDAYS.length; i++) if ((mask & (1 << i)) != 0) labels.add(WEEKDAYS[i].substring(0, 3));
        return String.join(", ", labels);
    }
}
