package com.habittracker.app.ui;

import android.app.AlertDialog;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.text.InputType;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;

import com.habittracker.app.MainActivity;
import com.habittracker.app.data.db.HabitEntity;
import com.habittracker.app.data.db.HabitLogEntity;
import com.habittracker.app.data.db.HabitScheduleEntity;
import com.habittracker.app.domain.HabitActions;
import com.habittracker.app.domain.HabitScheduleEvaluator;
import com.habittracker.app.domain.StreakCalculator;
import com.habittracker.app.domain.StreakInfo;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class HabitScreens {
    private static final String[] STATES = {"completed", "inProgress", "failed", "skipped"};
    private static final String[] STATE_LABELS = {"Completed", "In progress", "Not completed", "Skipped"};

    private record HabitRow(HabitEntity habit, HabitLogEntity log, HabitScheduleEntity schedule,
                            StreakInfo streak, List<HabitLogEntity> history) {}
    private record Undo(HabitEntity habit, LocalDate date, HabitLogEntity before) {}

    private final MainActivity app;
    private final Ui ui;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Map<String, Countdown> timers = new HashMap<>();
    private LocalDate date;
    private Undo undo;

    public HabitScreens(MainActivity app) {
        this.app = app;
        ui = app.ui;
    }

    public void dashboard() {
        var page = ui.page("Habit Tracker");
        ui.themeAction();
        ui.action(Icon.ARCHIVE_OUTLINED, "Archived Habits", app::archives);
        boolean vacation = app.settings.isVacationModeEnabled();
        ui.action(vacation ? Icon.BEACH_ACCESS_ROUNDED : Icon.BEACH_ACCESS_OUTLINED,
                "Toggle Vacation Mode", this::toggleVacation);
        ui.action(Icon.SETTINGS_OUTLINED, "Settings", app::settingsScreen);

        var calendar = ui.column();
        var controls = ui.row();
        controls.addView(ui.iconButton(Icon.CHEVRON_LEFT, "Previous day", () -> select(selectedDate().minusDays(1))));
        var dateButton = ui.textButton(date == null ? "Today" : date.toString(),
                () -> ui.date(selectedDate(), LocalDate.of(2000, 1, 1), LocalDate.now(), this::select));
        dateButton.setTextSize(16);
        ui.weight(controls, dateButton);
        var next = ui.iconButton(Icon.CHEVRON_RIGHT, "Next day", () -> select(selectedDate().plusDays(1)));
        next.setEnabled(date != null);
        controls.addView(next);
        if (date != null) controls.addView(ui.textButton("Today", () -> select(LocalDate.now())));
        calendar.addView(controls);
        ui.gap(calendar, 6);
        var week = ui.row();
        LocalDate monday = selectedDate().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        for (int i = 0; i < 7; i++) {
            LocalDate day = monday.plusDays(i);
            String shortDay = day.getDayOfWeek().getDisplayName(TextStyle.NARROW, Locale.getDefault());
            var button = ui.button(shortDay + "\n" + day.getDayOfMonth(), () -> select(day));
            button.setContentDescription(Ui.dateLabel(day));
            button.setSelected(day.equals(selectedDate()));
            button.setEnabled(!day.isAfter(LocalDate.now()));
            button.setMinimumHeight(ui.dp(56));
            button.setPadding(0, 0, 0, 0);
            int fill = button.isSelected() ? ui.dark() ? ui.selected() : ui.peach()
                    : ui.dark() ? ui.highSurface() : 0xfff5eee3;
            ui.styleButton(button, fill, button.isSelected() ? ui.onSelected() : ui.ink(), 12);
            var params = new LinearLayout.LayoutParams(0, -2, 1);
            if (i > 0) params.leftMargin = ui.dp(3);
            week.addView(button, params);
        }
        calendar.addView(week);
        if (vacation) calendar.addView(ui.detail("Vacation mode is on"));
        ui.gap(calendar, 12);
        page.addView(calendar);

        var undoArea = ui.row();
        page.addView(undoArea);
        var list = ui.column();
        page.addView(list, new LinearLayout.LayoutParams(-1, -2, 1));
        var create = ui.peachButton("+  Create Habit", () -> app.editHabit(null));
        create.setContentDescription("Create Habit");
        create.setPadding(ui.dp(18), 0, ui.dp(22), 0);
        ui.styleButton(create, ui.peach(), ui.peachInk(), 16);
        create.setVisibility(View.GONE);
        ui.floatingAction(create);
        Runnable refresh = () -> {
            LocalDate selected = selectedDate();
            app.run(() -> app.db.runInTransaction(() -> load(selected)), rows -> {
                if (!ui.isCurrent(list) || !selected.equals(selectedDate())) return;
                list.removeAllViews();
                showUndo(undoArea);
                calendar.setVisibility(rows.isEmpty() ? View.GONE : View.VISIBLE);
                create.setVisibility(rows.isEmpty() ? View.GONE : View.VISIBLE);
                page.setPadding(page.getPaddingLeft(), page.getPaddingTop(), page.getPaddingRight(),
                        ui.dp(rows.isEmpty() ? 18 : 88));
                if (rows.isEmpty()) {
                    list.setGravity(Gravity.CENTER);
                    var symbol = ui.icon(Icon.ASSIGNMENT_OUTLINED, 64, ui.accent());
                    symbol.setBackground(ui.shape(ui.selected(), 56));
                    list.addView(symbol, new LinearLayout.LayoutParams(ui.dp(112), ui.dp(112)));
                    ui.gap(list, 22);
                    var title = ui.heading("No habits yet", 28);
                    title.setGravity(Gravity.CENTER);
                    list.addView(title);
                    var message = ui.detail("Start building your routines today by creating your first habit.");
                    message.setGravity(Gravity.CENTER);
                    message.setPadding(ui.dp(24), ui.dp(8), ui.dp(24), ui.dp(28));
                    list.addView(message);
                    list.addView(ui.primary("Create Habit", () -> app.editHabit(null)));
                } else {
                    list.setGravity(Gravity.TOP);
                    list.addView(ui.heading("Your habits", 22));
                    for (HabitRow row : rows) habitCard(list, row, selected);
                }
            }, error -> {
                if (!ui.isCurrent(list)) return;
                list.removeAllViews();
                create.setVisibility(View.VISIBLE);
                list.addView(ui.button("Could not load habits. Retry", app::render));
                app.report(error);
            });
        };
        app.onDataChanged(refresh);
        refresh.run();
    }

    private List<HabitRow> load(LocalDate selected) {
        var rows = new ArrayList<HabitRow>();
        var calculator = new StreakCalculator();
        for (var habit : app.habits.getActiveHabits()) {
            var history = app.habits.getLogsForHabit(habit.id);
            var log = app.habits.getLogForHabitAndDate(habit.id, selected.toEpochDay());
            var streak = calculator.execute(app.habits, habit.id, HabitActions.millis(selected),
                    app.settings.isVacationModeEnabled());
            rows.add(new HabitRow(habit, log, app.actions.schedule(habit, selected), streak, history));
        }
        return rows;
    }

    private void habitCard(LinearLayout parent, HabitRow row, LocalDate selected) {
        var habit = row.habit;
        var log = row.log;
        boolean avoid = "avoid".equals(habit.trackingMode);
        boolean custom = "custom".equals(habit.trackingMode);
        var swipe = new SwipeRow(() -> app.editHabit(habit), () -> mutate(() -> app.actions.archive(habit),
                () -> ui.toast("Habit moved to Archived")));
        parent.addView(swipe);
        var card = ui.card(swipe);
        card.setBackground(ui.outlineShape(ui.dark() ? ui.surface() : 0xffffffff, 16, ui.faintOutline(), 1));
        var header = ui.row();
        int color = HabitEditor.habitColor(habit.color);
        var illustration = ui.icon(HabitEditor.habitIcon(habit.icon), 24, color);
        illustration.setBackground(ui.shape(androidx.core.graphics.ColorUtils.blendARGB(0xffffffff, color, .13f), 12));
        header.addView(illustration, new LinearLayout.LayoutParams(ui.dp(44), ui.dp(44)));
        var heading = ui.column();
        heading.setPadding(ui.dp(10), 0, ui.dp(8), 0);
        var title = ui.heading(habit.title, 16);
        title.setMaxLines(1);
        title.setEllipsize(android.text.TextUtils.TruncateAt.END);
        heading.addView(title);
        boolean completed = log != null && "completed".equals(log.status);
        boolean relapse = log != null && "relapsed".equals(log.status);
        String streak = avoid
                ? relapse ? "Lapse logged" : row.streak.currentStreak == 0 ? "In progress"
                : row.streak.currentStreak + " clean days"
                : row.streak.currentStreak + " day streak" + (log != null && log.isFrozen ? " (protected)" : "");
        var streakView = ui.detail(streak);
        streakView.setTextSize(12);
        heading.addView(streakView);
        ui.weight(header, heading);
        String action = avoid ? relapse ? "Remove lapse" : "Log a lapse"
                : custom ? "Log amount" : completed ? "Completed (Tap to undo)" : "Mark Completed";
        var progress = ui.iconButton(completed ? Icon.CHECK_CIRCLE : Icon.CIRCLE_OUTLINED,
                action + " · " + habit.title, () -> editProgress(habit, selected, log, false));
        ui.styleButton(progress, completed ? ui.selected() : ui.secondary(), completed ? ui.accent() : ui.outline(), 12);
        progress.setTextSize(32);
        boolean eligible = selected.toEpochDay() >= habit.startDateEpochDay
                && row.schedule != null && HabitScheduleEvaluator.isScheduled(row.schedule, selected.toEpochDay());
        progress.setEnabled(log != null || eligible || !selected.isBefore(LocalDate.now()) && !avoid);
        header.addView(progress, new LinearLayout.LayoutParams(ui.dp(48), ui.dp(48)));
        card.addView(header);

        String kind = avoid ? "Avoid" : custom ? "Custom" : switch (habit.habitType) {
            case "numeric" -> "Numeric";
            case "timer" -> "Timer";
            default -> "Boolean";
        };
        String schedule = scheduleLabel(row.schedule) + "   " + kind;
        if (!avoid && !"boolean".equals(habit.habitType)) schedule += "   " + progressLabel(habit, log);
        if (!avoid && row.schedule != null && row.schedule.scheduleType.endsWith("_target")) {
            long day = selected.toEpochDay();
            long from = HabitScheduleEvaluator.periodStart(row.schedule, day);
            long through = HabitScheduleEvaluator.periodEnd(row.schedule, day);
            long count = row.history.stream().filter(item -> item.targetEpochDay >= from
                    && item.targetEpochDay <= through && "completed".equals(item.status)).count();
            String status = HabitScheduleEvaluator.periodStatus(row.schedule, row.history, day,
                    LocalDate.now().toEpochDay());
            schedule += "   " + count + " of " + row.schedule.targetCount + switch (status) {
                case "met" -> " (Goal met)";
                case "missed" -> " (Goal missed)";
                default -> "";
            };
        }
        String metadata = schedule;
        ui.gap(card, 9);
        var detail = ui.detail(metadata);
        detail.setTextSize(12);
        card.addView(detail);
        if (!habit.description.isBlank()) {
            ui.gap(card, 6);
            var description = ui.detail(habit.description);
            description.setTextSize(12);
            description.setMaxLines(2);
            description.setEllipsize(android.text.TextUtils.TruncateAt.END);
            card.addView(description);
        }
        if ("timer".equals(habit.habitType) && selected.equals(LocalDate.now())) {
            timerState(habit, selected, log).dashboard = countdown -> {
                if (ui.isCurrent(detail)) detail.setText(countdown.started != 0
                        ? scheduleLabel(row.schedule) + "   Timer   " + FocusScreen.clock(countdown.remaining())
                        : metadata);
            };
        }
        ui.gap(card, 12);
        activity(card, row.history, selected, avoid ? habit.startDateEpochDay : Long.MAX_VALUE,
                () -> showHistory(habit));
        card.setOnClickListener(view -> { if (progress.isEnabled()) progress.performClick(); });
        card.setOnLongClickListener(view -> {
            ui.choose(habit.title, new String[]{"Edit", "Archive", "History"}, -1, index -> {
                if (index == 0) app.editHabit(habit);
                else if (index == 1) mutate(() -> app.actions.archive(habit),
                        () -> ui.toast("Habit moved to Archived"));
                else showHistory(habit);
            });
            return true;
        });
    }

    private void activity(LinearLayout card, List<HabitLogEntity> logs, LocalDate selected,
                          long avoidStart, Runnable history) {
        Map<Long, String> statuses = new HashMap<>();
        for (var log : logs) {
            statuses.merge(log.targetEpochDay, log.status, (previous, next) ->
                    "relapsed".equals(previous) || "completed".equals(previous) && !"relapsed".equals(next)
                            ? previous : next);
        }
        LocalDate first = selected.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).minusWeeks(9);
        LocalDate today = LocalDate.now();
        DateTimeFormatter monthDay = DateTimeFormatter.ofPattern("MMM d");
        var grid = ui.column();
        grid.setBackground(ui.ripple(ui.surface(), 12));
        grid.setPadding(ui.dp(10), ui.dp(8), ui.dp(10), ui.dp(10));
        grid.setFocusable(true);
        grid.setContentDescription("Open history. Ten-week habit activity");
        grid.setOnClickListener(view -> history.run());
        var header = ui.row();
        ui.weight(header, ui.detail(first.format(monthDay) + " – " + first.plusDays(69).format(monthDay)));
        header.addView(ui.icon(Icon.CALENDAR_MONTH_OUTLINED, 16, ui.accent()));
        header.addView(ui.icon(Icon.CHEVRON_RIGHT, 16, ui.accent()));
        grid.addView(header);
        ui.gap(grid, 6);
        for (int weekday = 0; weekday < 7; weekday++) {
            var row = ui.row();
            String label = weekday % 2 == 0 ? DayOfWeek.of(weekday + 1)
                    .getDisplayName(TextStyle.NARROW, Locale.getDefault()) : "";
            var dayLabel = ui.detail(label);
            dayLabel.setTextSize(11);
            row.addView(dayLabel, new LinearLayout.LayoutParams(ui.dp(15), -2));
            for (int week = 0; week < 10; week++) {
                LocalDate day = first.plusDays(week * 7L + weekday);
                String status = statuses.getOrDefault(day.toEpochDay(), "");
                if (day.toEpochDay() >= avoidStart && day.isBefore(today) && !"relapsed".equals(status)) {
                    status = "completed";
                }
                int color = day.isAfter(today) ? 0x00000000 : switch (status) {
                    case "completed" -> 0xff31786d;
                    case "inProgress" -> 0xffecc59e;
                    case "relapsed" -> 0xffd38c78;
                    default -> ui.highestSurface();
                };
                var dot = new View(app);
                dot.setBackground(day.equals(selected) ? ui.outlineShape(color, 3, ui.ink(), 1)
                        : ui.shape(color, 3));
                var params = new LinearLayout.LayoutParams(0, ui.dp(12), 1);
                params.setMargins(ui.dp(2), ui.dp(2), ui.dp(2), ui.dp(2));
                row.addView(dot, params);
            }
            grid.addView(row);
        }
        card.addView(grid);
    }

    private LocalDate selectedDate() { return date == null ? LocalDate.now() : date; }

    private void select(LocalDate day) {
        date = day.equals(LocalDate.now()) ? null : day;
        undo = null;
        app.render();
    }

    private void showUndo(LinearLayout area) {
        area.removeAllViews();
        if (undo == null) return;
        Undo entry = undo;
        ui.weight(area, ui.detail("Past progress updated"));
        area.addView(ui.button("Undo", () -> mutate(() -> {
            if (entry.before == null) app.actions.remove(entry.habit, entry.date);
            else app.habits.saveHabitLog(entry.before);
        }, () -> { undo = null; app.render(); })));
    }

    private void editProgress(HabitEntity habit, LocalDate selected, HabitLogEntity log, boolean history) {
        if (selected.isAfter(LocalDate.now())) return;
        if ("avoid".equals(habit.trackingMode)) {
            boolean relapse = log != null && "relapsed".equals(log.status);
            ui.confirm(relapse ? "Remove this lapse?" : "Log a lapse?", Ui.dateLabel(selected),
                    relapse ? "Remove lapse" : "Log lapse", () -> mutate(() -> {
                        if (relapse) app.actions.remove(habit, selected);
                        else app.actions.progress(habit, selected, 0, null, "relapsed");
                    }, () -> {}));
        } else if (!history && "boolean".equals(habit.habitType) && "normal".equals(habit.trackingMode)) {
            boolean checked = log != null && "completed".equals(log.status);
            mutate(() -> app.actions.progress(habit, selected, checked ? 0 : habit.targetCount, null,
                    checked ? "failed" : "completed"), () -> {
                if (selected.isBefore(LocalDate.now())) { undo = new Undo(habit, selected, log); app.render(); }
            });
        } else if (!history && "timer".equals(habit.habitType) && selected.equals(LocalDate.now())) {
            timer(habit, selected, log);
        } else {
            progressDialog(habit, selected, log, history);
        }
    }

    private void progressDialog(HabitEntity habit, LocalDate date, HabitLogEntity log, boolean history) {
        int initial = log == null ? 0 : log.currentValue;
        boolean custom = "custom".equals(habit.trackingMode);
        boolean historical = history || (!custom && date.isBefore(LocalDate.now()));
        var fields = ui.column();
        fields.setPadding(ui.dp(20), 0, ui.dp(20), 0);
        fields.addView(ui.detail(Ui.dateLabel(date)));
        var value = ui.field(fields, "timer".equals(habit.habitType) ? "Seconds" : custom && !habit.customUnit.isBlank()
                ? habit.customUnit : "Amount", "" + initial, InputType.TYPE_CLASS_NUMBER);
        var radio = new android.widget.RadioGroup(app);
        if (historical) {
            String current = log == null ? "completed" : log.status;
            for (int i = 0; i < STATES.length; i++) {
                var button = new android.widget.RadioButton(app);
                button.setId(View.generateViewId());
                button.setTag(STATES[i]);
                button.setText(STATE_LABELS[i]);
                radio.addView(button);
                if (i == 0 || STATES[i].equals(current)) radio.check(button.getId());
            }
            fields.addView(radio);
        }
        if (!custom && !historical) {
            var buttons = ui.row();
            buttons.addView(ui.button("−1", () -> changeAmount(value, -1, habit.targetCount)));
            buttons.addView(ui.button("+1", () -> changeAmount(value, 1, habit.targetCount)));
            buttons.addView(ui.button("+5", () -> changeAmount(value, 5, habit.targetCount)));
            buttons.addView(ui.button("Complete", () -> value.setText("" + habit.targetCount)));
            fields.addView(buttons);
        }
        var builder = new AlertDialog.Builder(app).setTitle(habit.title).setView(fields)
                .setNegativeButton("Cancel", null).setPositiveButton(custom && !historical ? "Save amount" : "Save", null);
        if (custom && !historical) builder.setNeutralButton("Add " + habit.amountPerTap, null);
        else if (log != null && historical) builder.setNeutralButton("Remove entry", null);
        var dialog = builder.create();
        dialog.show();
        Runnable done = () -> {
            dialog.dismiss();
            if (historical) {
                undo = new Undo(habit, date, log);
                app.render();
            }
        };
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(view -> {
            try {
                int amount = Ui.number(value, 0);
                String status = historical
                        ? (String) radio.findViewById(radio.getCheckedRadioButtonId()).getTag() : null;
                if (historical) mutate(() -> app.actions.correct(habit, date, amount, status), done);
                else mutate(() -> app.actions.progress(habit, date, amount, null, null), done);
            } catch (IllegalArgumentException error) { app.report(error); }
        });
        if (custom && !historical) dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(view ->
                mutate(() -> app.actions.progress(habit, date, null, habit.amountPerTap, null), done));
        else if (log != null && historical) dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(view ->
                ui.confirm("Remove this entry?", Ui.dateLabel(date), "Remove",
                        () -> mutate(() -> app.actions.remove(habit, date), done)));
    }

    private static void changeAmount(EditText field, int delta, int maximum) {
        try {
            int current = Ui.number(field, 0);
            field.setText(Long.toString(Math.min(maximum, Math.max(0L, (long) current + delta))));
        } catch (IllegalArgumentException ignored) { }
    }

    private void timer(HabitEntity habit, LocalDate date, HabitLogEntity log) {
        var clock = timerState(habit, date, log);
        var body = ui.column();
        body.setPadding(ui.dp(20), 0, ui.dp(20), 0);
        var time = ui.heading("", 34);
        time.setGravity(Gravity.CENTER);
        body.addView(time);
        var toggle = ui.button("Start", () -> {});
        body.addView(toggle);
        body.addView(ui.button("Reset", clock::reset));
        var dialog = new AlertDialog.Builder(app).setTitle(habit.title).setView(body)
                .setNegativeButton("Close", null).create();
        Runnable refresh = () -> {
            time.setText(FocusScreen.clock(clock.remaining()));
            toggle.setText(clock.started != 0 ? "Pause" : clock.remaining() == 0 ? "Completed"
                    : clock.remainder == habit.targetCount ? "Start" : "Resume");
            toggle.setEnabled(clock.remaining() != 0);
        };
        toggle.setOnClickListener(view -> clock.toggle());
        clock.refresh = refresh;
        dialog.setOnDismissListener(ignored -> clock.refresh = null);
        refresh.run();
        dialog.show();
    }

    private Countdown timerState(HabitEntity habit, LocalDate day, HabitLogEntity log) {
        String key = habit.id + "-" + day;
        var timer = timers.get(key);
        if (timer == null || timer.habit.targetCount != habit.targetCount) {
            if (timer != null) handler.removeCallbacks(timer);
            timer = new Countdown(habit, day, log);
            timers.put(key, timer);
        }
        return timer;
    }

    private final class Countdown implements Runnable {
        final HabitEntity habit;
        final LocalDate day;
        long started;
        long remainder;
        Runnable refresh;
        java.util.function.Consumer<Countdown> dashboard;

        Countdown(HabitEntity habit, LocalDate day, HabitLogEntity log) {
            this.habit = habit;
            this.day = day;
            remainder = log != null && "completed".equals(log.status) ? 0
                    : Math.max(0, habit.targetCount - (log == null ? 0 : log.currentValue));
        }

        long remaining() {
            return started == 0 ? remainder : Math.max(0,
                    (started + remainder * 1000 - SystemClock.elapsedRealtime() + 999) / 1000);
        }

        void toggle() {
            if (started != 0) {
                remainder = remaining();
                started = 0;
                if (remainder == 0) complete();
            } else if (remainder > 0) {
                started = SystemClock.elapsedRealtime();
            }
            run();
        }

        void reset() {
            started = 0;
            remainder = habit.targetCount;
            run();
        }

        void complete() {
            mutate(() -> app.actions.progress(habit, day, habit.targetCount, null, null),
                    () -> ui.toast(habit.title + " completed"));
        }

        @Override public void run() {
            handler.removeCallbacks(this);
            if (started != 0 && remaining() == 0) {
                started = 0;
                remainder = 0;
                complete();
            }
            if (refresh != null) refresh.run();
            if (dashboard != null) dashboard.accept(this);
            if (started != 0) handler.postDelayed(this, 250);
        }
    }

    public void dispose() {
        handler.removeCallbacksAndMessages(null);
        timers.clear();
    }

    private void showHistory(HabitEntity habit) {
        undo = null;
        var history = new History(habit);
        app.open(history::show);
    }

    private final class History {
        private final HabitEntity habit;
        private YearMonth month = YearMonth.now();
        private boolean year;

        History(HabitEntity habit) { this.habit = habit; }

        void show() {
            var page = ui.page(habit.title);
            ui.bodyWidth(600, 16);
            app.onBack(() -> {
                undo = null;
                app.back();
            });
            page.addView(ui.heading("Habit history", 24));
            ui.gap(page, 8);
            var views = ui.row();
            views.setBackground(ui.outlineShape(ui.background(), 24, ui.outline(), 1));
            var monthButton = ui.button("Month", () -> { year = false; app.render(); });
            var yearButton = ui.button("Year", () -> { year = true; app.render(); });
            ui.styleButton(monthButton, year ? ui.background() : ui.selected(), year ? ui.ink() : ui.onSelected(), 24);
            ui.styleButton(yearButton, year ? ui.selected() : ui.background(), year ? ui.onSelected() : ui.ink(), 24);
            monthButton.setSelected(!year);
            yearButton.setSelected(year);
            ui.weight(views, monthButton);
            ui.weight(views, yearButton);
            page.addView(views);
            ui.gap(page, 8);
            var nav = ui.row();
            nav.addView(ui.iconButton(Icon.CHEVRON_LEFT, year ? "Previous year" : "Previous month", () -> step(-1)));
            var period = ui.heading(year ? "" + month.getYear()
                    : month.format(DateTimeFormatter.ofPattern("MMMM yyyy")), 16);
            period.setGravity(Gravity.CENTER);
            ui.weight(nav, period);
            var next = ui.iconButton(Icon.CHEVRON_RIGHT, year ? "Next year" : "Next month", () -> step(1));
            next.setEnabled(year ? month.getYear() < LocalDate.now().getYear() : month.isBefore(YearMonth.now()));
            nav.addView(next);
            page.addView(nav);
            var content = ui.column();
            page.addView(content);
            var undoArea = ui.row();
            page.addView(undoArea);
            showUndo(undoArea);
            Runnable refresh = () -> app.run(() -> app.habits.getLogsForHabit(habit.id), logs -> {
                if (!ui.isCurrent(content)) return;
                content.removeAllViews();
                if (year) year(content, logs);
                else month(content, logs);
            }, error -> {
                if (!ui.isCurrent(content)) return;
                content.removeAllViews();
                content.addView(ui.button("Could not load history. Retry", app::render));
                app.report(error);
            });
            app.onDataChanged(refresh);
            refresh.run();
        }

        private void step(int direction) {
            month = year ? month.plusYears(direction) : month.plusMonths(direction);
            app.render();
        }

        private void year(LinearLayout content, List<HabitLogEntity> logs) {
            long[] totals = new long[12];
            var logsByDay = new HashMap<Long, HabitLogEntity>();
            for (var log : logs) logsByDay.put(log.targetEpochDay, log);
            LocalDate first = LocalDate.of(month.getYear(), 1, 1);
            for (LocalDate day = first; day.getYear() == month.getYear(); day = day.plusDays(1)) {
                if (completed(day, logsByDay.get(day.toEpochDay()))) totals[day.getMonthValue() - 1]++;
            }
            for (int i = 1; i <= 12; i++) {
                YearMonth item = YearMonth.of(month.getYear(), i);
                var row = ui.tile(null, item.format(DateTimeFormatter.ofPattern("MMMM yyyy")),
                        totals[i - 1] + " completed", Icon.CHEVRON_RIGHT, item.isAfter(YearMonth.now())
                                ? null : () -> { month = item; year = false; app.render(); });
                content.addView(row);
            }
        }

        private boolean completed(LocalDate day, HabitLogEntity log) {
            if (!"avoid".equals(habit.trackingMode)) return log != null && "completed".equals(log.status);
            return day.toEpochDay() >= habit.startDateEpochDay && day.isBefore(LocalDate.now())
                    && (log == null || !"relapsed".equals(log.status));
        }

        private void month(LinearLayout content, List<HabitLogEntity> logs) {
            Map<Long, HabitLogEntity> days = new HashMap<>();
            for (var log : logs) days.put(log.targetEpochDay, log);
            var dayNames = ui.row();
            for (String label : new String[]{"M", "T", "W", "T", "F", "S", "S"}) {
                var text = ui.detail(label);
                text.setGravity(Gravity.CENTER);
                ui.weight(dayNames, text);
            }
            content.addView(dayNames);
            ui.gap(content, 8);
            int offset = month.atDay(1).getDayOfWeek().getValue() - 1;
            for (int cell = 0; cell < offset + month.lengthOfMonth();) {
                var week = ui.row();
                for (int i = 0; i < 7; i++, cell++) {
                    int day = cell - offset + 1;
                    if (day < 1 || day > month.lengthOfMonth()) {
                        ui.weight(week, new android.widget.Space(app));
                        continue;
                    }
                    LocalDate selected = month.atDay(day);
                    var log = days.get(selected.toEpochDay());
                    var button = ui.button("" + day, () -> editProgress(habit, selected, log, true));
                    button.setPadding(0, 0, 0, 0);
                    boolean done = completed(selected, log);
                    button.setContentDescription(Ui.dateLabel(selected) + (done ? ", Completed"
                            : log == null ? "" : ", " + label(log.status)));
                    button.setEnabled(!selected.isAfter(LocalDate.now()) &&
                            (log != null || selected.toEpochDay() >= habit.startDateEpochDay));
                    ui.styleButton(button, done ? ui.selected() : ui.surface(), done ? ui.onSelected() : ui.ink(), 8);
                    var cellLayout = new LinearLayout.LayoutParams(0, ui.dp(48), 1);
                    cellLayout.setMargins(ui.dp(2), ui.dp(2), ui.dp(2), ui.dp(2));
                    week.addView(button, cellLayout);
                }
                content.addView(week);
            }
            ui.gap(content, 16);
            content.addView(ui.heading("Activity", 16));
            var listed = logs.stream().filter(log -> YearMonth.from(LocalDate.ofEpochDay(log.targetEpochDay)).equals(month))
                    .sorted(Comparator.comparingLong((HabitLogEntity log) -> log.targetEpochDay).reversed())
                    .collect(java.util.stream.Collectors.toList());
            if (listed.isEmpty()) content.addView(ui.detail("No entries this month"));
            for (var log : listed) {
                LocalDate day = LocalDate.ofEpochDay(log.targetEpochDay);
                content.addView(ui.tile(null, Ui.dateLabel(day), label(log.status), null,
                        () -> editProgress(habit, day, log, true)));
            }
        }
    }

    public void archived() {
        var page = ui.centeredPage("Archived Habits");
        Runnable refresh = () -> app.run(app.habits::getArchivedHabits, habits -> {
            if (!ui.isCurrent(page)) return;
            page.removeAllViews();
            if (habits.isEmpty()) page.addView(ui.heading("No archived habits", 22));
            for (var habit : habits) {
                var card = ui.card(page);
                var row = ui.row();
                int color = HabitEditor.habitColor(habit.color);
                var icon = ui.icon(HabitEditor.habitIcon(habit.icon), 24, color);
                icon.setBackground(ui.shape(androidx.core.graphics.ColorUtils.blendARGB(0xffffffff, color, .13f), 12));
                row.addView(icon, new LinearLayout.LayoutParams(ui.dp(44), ui.dp(44)));
                var copy = ui.column();
                copy.setPadding(ui.dp(10), 0, 0, 0);
                copy.addView(ui.heading(habit.title, 16));
                if (!habit.description.isBlank()) copy.addView(ui.detail(habit.description));
                ui.weight(row, copy);
                row.addView(ui.iconButton(Icon.UNARCHIVE_OUTLINED, "Restore Habit", () ->
                        mutate(() -> app.actions.restore(habit), () -> ui.toast(habit.title + " restored to dashboard"))));
                row.addView(ui.iconButton(Icon.DELETE_OUTLINE, "Delete Permanently", () -> ui.confirm("Delete Permanently?",
                        "This removes " + habit.title + " and all of its progress.", "Delete Permanently",
                        () -> mutate(() -> app.actions.delete(habit), () -> ui.toast("Habit deleted")))));
                card.addView(row);
            }
        });
        app.onDataChanged(refresh);
        refresh.run();
    }

    private void toggleVacation() {
        boolean enabled = !app.settings.isVacationModeEnabled();
        mutate(() -> app.actions.vacation(enabled), app::render);
    }

    private void mutate(Runnable work, Runnable done) {
        app.run(() -> { work.run(); return null; }, ignored -> done.run());
    }

    private static String scheduleLabel(HabitScheduleEntity schedule) {
        if (schedule == null) return "No schedule";
        return switch (schedule.scheduleType) {
            case "selected_weekdays" -> HabitEditor.weekdayLabels(schedule.weekdaysMask);
            case "weekly_target" -> schedule.targetCount + " / week";
            case "monthly_target" -> schedule.targetCount + " / month";
            case "every_n_days" -> "Every " + schedule.intervalDays + " days";
            default -> "Daily";
        };
    }

    private static String progressLabel(HabitEntity habit, HabitLogEntity log) {
        int value = log == null ? 0 : log.currentValue;
        if ("timer".equals(habit.habitType)) return FocusScreen.clock(value) + " / " + FocusScreen.clock(habit.targetCount);
        if ("numeric".equals(habit.habitType)) {
            return value + (habit.hasDailyGoal ? " / " + habit.targetCount : "") +
                    (habit.customUnit.isBlank() ? "" : " " + habit.customUnit);
        }
        return log == null ? "Check-in" : label(log.status);
    }

    private static String label(String status) {
        if ("relapsed".equals(status)) return "Lapse";
        for (int i = 0; i < STATES.length; i++) if (STATES[i].equals(status)) return STATE_LABELS[i];
        return status;
    }

    private final class SwipeRow extends LinearLayout {
        private final Runnable right;
        private final Runnable left;
        private float downX;
        private float downY;

        SwipeRow(Runnable right, Runnable left) {
            super(app);
            setOrientation(VERTICAL);
            this.right = right;
            this.left = left;
        }

        @Override public boolean onInterceptTouchEvent(MotionEvent event) {
            if (event.getActionMasked() == MotionEvent.ACTION_DOWN) {
                downX = event.getX();
                downY = event.getY();
                return false;
            }
            float dx = Math.abs(event.getX() - downX);
            return event.getActionMasked() == MotionEvent.ACTION_MOVE
                    && dx > ui.dp(24) && dx > Math.abs(event.getY() - downY) * 1.5f;
        }

        @Override public boolean onTouchEvent(MotionEvent event) {
            if (event.getActionMasked() == MotionEvent.ACTION_UP) {
                float movement = event.getX() - downX;
                if (movement > ui.dp(80)) right.run();
                else if (movement < -ui.dp(80)) left.run();
            }
            return true;
        }
    }
}
