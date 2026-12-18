package com.habittracker.app.ui;

import android.app.AlertDialog;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.text.InputType;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.SoundEffectConstants;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import android.widget.FrameLayout;
import android.widget.TextView;

import com.habittracker.app.MainActivity;
import com.habittracker.app.R;
import com.habittracker.app.data.db.FocusPreset;
import com.habittracker.app.data.db.FocusSession;

import java.text.DateFormat;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.UUID;
import java.util.function.IntConsumer;

public final class FocusScreen {
    private static final String MODE = "Pomodoro";
    private final MainActivity app;
    private final Ui ui;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private String label = "Free session";
    private int minutes = 25;
    private int rest = 5;
    private boolean longRest, autoNext, fullOnly;

    public FocusScreen(MainActivity app) {
        this.app = app;
        ui = app.ui;
    }

    public void show() {
        var page = ui.page("Focus");
        ui.bodyWidth(page, 480, 16);
        ui.themeAction();
        ui.action(Icon.BOOKMARKS_OUTLINED, "Saved timers", () -> app.open(() -> library("Saved timers")));
        ui.action(Icon.BAR_CHART_ROUNDED, "Statistics", () -> app.open(() -> library("Statistics")));
        ui.action(Icon.HISTORY, "History", () -> app.open(() -> library("History")));

        var start = ui.primary(startLabel(), () -> {
            var session = new Session();
            app.open(session::show);
        });
        start.setMinimumHeight(ui.dp(54));
        var dial = new FrameLayout(app);
        int screenWidth = app.getResources().getConfiguration().screenWidthDp;
        int diameter = ui.dp(Math.min(310, Math.max(200, screenWidth - 36)));
        var dialLayout = new LinearLayout.LayoutParams(diameter, diameter);
        dialLayout.gravity = Gravity.CENTER_HORIZONTAL;
        page.addView(dial, dialLayout);
        var dialCenter = ui.column();
        dialCenter.setGravity(Gravity.CENTER);
        var name = ui.heading(MODE, 14);
        name.setTextColor(ui.accent());
        dialCenter.addView(name);
        var clock = ui.textButton(clock(minutes * 60L), () -> editLength("Focus length", minutes,
                value -> { minutes = value; app.render(); }));
        clock.setContentDescription("Focus length, " + minutes + " minutes");
        clock.setTextSize(52);
        clock.setLetterSpacing(-.035f);
        clock.setTypeface(Typeface.create("sans-serif-black", Typeface.NORMAL));
        clock.setTextColor(ui.ink());
        clock.setFontFeatureSettings("tnum");
        dialCenter.addView(clock);
        dialCenter.addView(ui.textButton("Break · " + rest + " min",
                () -> editLength("Break length", rest, value -> { rest = value; app.render(); })));
        var ring = new DurationDial(value -> {
            minutes = value;
            clock.setText(clock(minutes * 60L));
            clock.setContentDescription("Focus length, " + minutes + " minutes");
            start.setText(startLabel());
        });
        dial.addView(ring, new FrameLayout.LayoutParams(-1, -1));
        dial.addView(dialCenter, new FrameLayout.LayoutParams((int) (diameter * .59f), -2, Gravity.CENTER));

        var save = ui.textButton("Save timer", this::save);
        var saveParams = new LinearLayout.LayoutParams(-2, -2);
        saveParams.gravity = Gravity.CENTER_HORIZONTAL;
        page.addView(save, saveParams);
        ui.gap(page, 8);
        var target = ui.tile(Icon.TIMER_OUTLINED, "What are you focusing on?", label,
                Icon.UNFOLD_MORE, this::chooseLabel);
        target.setBackground(ui.ripple(ui.surface(), 18));
        page.addView(target);
        ui.gap(page, 8);
        var options = ui.row();
        options.setGravity(Gravity.CENTER);
        page.addView(options);
        var longDescription = ui.detail(Math.max(15, rest * 3) + " min after every fourth round");
        longDescription.setGravity(Gravity.CENTER);
        longDescription.setVisibility(longRest ? View.VISIBLE : View.GONE);
        chip(options, "Long break", longRest, checked -> {
            longRest = checked;
            longDescription.setVisibility(checked ? View.VISIBLE : View.GONE);
        });
        chip(options, "Auto-start", autoNext, checked -> autoNext = checked);
        page.addView(longDescription);
        var full = ui.row();
        full.setGravity(Gravity.CENTER);
        chip(full, "Only count full rounds", fullOnly, checked -> fullOnly = checked);
        page.addView(full);
        ui.footer(start, 480);
    }

    private void chip(LinearLayout row, String label, boolean selected, java.util.function.Consumer<Boolean> change) {
        var chip = ui.button(label, () -> {});
        chip.setSelected(selected);
        ui.styleButton(chip, selected ? ui.selected() : ui.surface(), selected ? ui.onSelected() : ui.ink(), 20);
        chip.setOnClickListener(view -> {
            boolean checked = !chip.isSelected();
            chip.setSelected(checked);
            ui.styleButton(chip, checked ? ui.selected() : ui.surface(), checked ? ui.onSelected() : ui.ink(), 20);
            change.accept(checked);
        });
        var params = new LinearLayout.LayoutParams(-2, -2);
        params.setMargins(ui.dp(4), ui.dp(4), ui.dp(4), 0);
        row.addView(chip, params);
    }

    private final class DurationDial extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF oval = new RectF();
        private final IntConsumer changed;

        DurationDial(IntConsumer changed) {
            super(app);
            this.changed = changed;
            setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        }

        @Override protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            float x = getWidth() / 2f;
            float y = getHeight() / 2f;
            float radius = Math.min(x, y) - ui.dp(18);
            if (radius <= 0) return;
            oval.set(x - radius, y - radius, x + radius, y + radius);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setStrokeWidth(ui.dp(13));
            paint.setColor(ui.highestSurface());
            canvas.drawCircle(x, y, radius, paint);
            float sweep = 2f * minutes;
            paint.setColor(ui.accent());
            canvas.drawArc(oval, -90, sweep, false, paint);
            paint.setColor(ui.outline());
            paint.setAlpha(165);
            paint.setStrokeWidth(ui.dp(1.6f));
            for (int i = 0; i < 60; i++) {
                double angle = Math.PI * i / 30d;
                float inner = radius - ui.dp(i % 5 == 0 ? 23 : 18);
                float outer = radius - ui.dp(15);
                float cos = (float) Math.cos(angle);
                float sin = (float) Math.sin(angle);
                canvas.drawLine(x + cos * inner, y + sin * inner, x + cos * outer, y + sin * outer, paint);
            }
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(ui.accent());
            double angle = Math.toRadians(sweep - 90);
            float handleX = x + radius * (float) Math.cos(angle);
            float handleY = y + radius * (float) Math.sin(angle);
            canvas.drawCircle(handleX, handleY, ui.dp(14), paint);
            paint.setColor(ui.onAccent());
            canvas.drawCircle(handleX, handleY, ui.dp(6), paint);
        }

        @Override public boolean onTouchEvent(MotionEvent event) {
            float x = event.getX() - getWidth() / 2f;
            float y = event.getY() - getHeight() / 2f;
            int action = event.getActionMasked();
            if (action == MotionEvent.ACTION_DOWN) {
                if (Math.hypot(x, y) < getWidth() * .30f) return false;
                getParent().requestDisallowInterceptTouchEvent(true);
            }
            if (action == MotionEvent.ACTION_DOWN || action == MotionEvent.ACTION_MOVE) {
                if (Math.hypot(x, y) >= getWidth() * .30f) {
                    double turns = (Math.atan2(y, x) / (2 * Math.PI) + 1.25) % 1;
                    int next = (int) Math.round(turns * 180);
                    if (Math.abs(minutes - next) > 90 && action == MotionEvent.ACTION_MOVE) next = minutes > 90 ? 180 : 1;
                    if (next == 0 && minutes > 90) next = 180;
                    changed.accept(Math.max(1, Math.min(180, next)));
                    invalidate();
                }
                return true;
            }
            if (action == MotionEvent.ACTION_UP) performClick();
            return true;
        }

        @Override public boolean performClick() { return super.performClick(); }
    }

    private String startLabel() { return "Start session · " + minutes + " + " + rest + " min"; }

    private void editLength(String title, int original, IntConsumer callback) {
        var input = ui.edit("Minutes", "" + original, InputType.TYPE_CLASS_NUMBER);
        input.selectAll();
        var dialog = new AlertDialog.Builder(app).setTitle(title).setView(input)
                .setNegativeButton("Cancel", null).setPositiveButton("Set", null).show();
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(view -> {
            try {
                int value = Ui.number(input, 1);
                if (value > 180) { input.setError("Enter up to 180 minutes"); return; }
                dialog.dismiss();
                callback.accept(value);
            } catch (IllegalArgumentException ignored) { }
        });
    }

    private void chooseLabel() {
        app.run(app.habits::getActiveHabits, habits -> {
            var choices = new LinkedHashSet<String>();
            choices.add("Free session");
            for (var habit : habits) choices.add(habit.title);
            String[] names = choices.toArray(new String[0]);
            ui.choose("What are you focusing on?", names, java.util.Arrays.asList(names).indexOf(label),
                    index -> { label = names[index]; app.render(); });
        });
    }

    private void save() {
        var preset = new FocusPreset();
        preset.id = MODE + "-" + minutes + "-" + rest + "-" + (longRest ? 1 : 0) +
                (autoNext ? 1 : 0) + (fullOnly ? 1 : 0);
        preset.mode = MODE;
        preset.minutes = minutes;
        preset.rest = rest;
        preset.longRest = longRest ? 1 : 0;
        preset.autoNext = autoNext ? 1 : 0;
        preset.fullOnly = fullOnly ? 1 : 0;
        app.run(() -> { app.db.focusDao().save(preset); return null; }, ignored -> ui.toast("Timer saved"));
    }

    private void library(String title) {
        var page = ui.page(title);
        if ("Saved timers".equals(title)) {
            app.run(() -> app.db.focusDao().presets(), presets -> {
                if (!ui.isCurrent(page)) return;
                boolean hasPreset = false;
                for (var preset : presets) {
                    if (!MODE.equals(preset.mode)) continue;
                    hasPreset = true;
                    var card = ui.card(page);
                    card.addView(ui.heading(MODE + " · " + preset.minutes + " min", 19));
                    card.addView(ui.detail(preset.rest + " min break" + (preset.longRest != 0 ? " · Long break" : "") +
                            (preset.autoNext != 0 ? " · Auto" : "") + (preset.fullOnly != 0 ? " · Full rounds" : "")));
                    var controls = ui.row();
                    ui.weight(controls, ui.button("Use timer", () -> {
                        minutes = (int) preset.minutes;
                        rest = (int) preset.rest;
                        longRest = preset.longRest != 0;
                        autoNext = preset.autoNext != 0;
                        fullOnly = preset.fullOnly != 0;
                        app.back();
                    }));
                    ui.weight(controls, ui.button("Delete timer", () -> app.run(() -> {
                        app.db.focusDao().remove(preset.id);
                        return null;
                    }, ignored -> { if (ui.isCurrent(page)) app.render(); })));
                    card.addView(controls);
                }
                if (!hasPreset) page.addView(ui.detail("Save a timer to reuse it here."));
            });
        } else {
            app.run(() -> app.db.focusDao().history(), sessions -> {
                if (!ui.isCurrent(page)) return;
                if (sessions.isEmpty()) page.addView(ui.detail("Finish a focus session to see it here."));
                else if ("Statistics".equals(title)) {
                    var totals = new LinkedHashMap<String, Long>();
                    long seconds = 0;
                    for (var session : sessions) {
                        totals.merge(session.label, session.seconds, Long::sum);
                        seconds += session.seconds;
                    }
                    page.addView(ui.heading(sessions.size() + " sessions · " + clock(seconds), 22));
                    totals.forEach((name, time) -> ui.card(page).addView(ui.text(name + "  ·  " + clock(time), 17)));
                } else {
                    for (var session : sessions) {
                        var card = ui.card(page);
                        card.addView(ui.heading(session.label + " · " + clock(session.seconds), 19));
                        card.addView(ui.detail(session.mode + " · " + DateFormat.getDateTimeInstance().format(session.ended)));
                    }
                }
            });
        }
    }

    static String clock(long seconds) {
        return String.format(Locale.getDefault(), "%02d:%02d", seconds / 60, seconds % 60);
    }

    public void dispose() { handler.removeCallbacksAndMessages(null); }

    private final class Session implements Runnable {
        private final LinkedHashMap<String, Boolean> tasks = new LinkedHashMap<>();
        private final String sessionLabel = label;
        private final int focusMinutes = minutes;
        private final int restMinutes = rest;
        private final boolean useLongRest = longRest, auto = autoNext, onlyFull = fullOnly;
        private boolean onBreak, waiting, stopped;
        private int round = 1;
        private long length = focusMinutes * 60L;
        private long elapsed, start = SystemClock.elapsedRealtime();
        private TextView clockView, phase;
        private android.widget.Button toggle;

        void show() {
            var page = ui.page("Focus session");
            app.onBack(this::stop);
            ui.photoBackground(ui.dark() ? R.drawable.focus : R.drawable.focus_day,
                    ui.dark() ? 0x6412131a : 0x42faf8f2);
            ui.gap(page, 48);
            var timer = ui.column();
            timer.setPadding(ui.dp(16), ui.dp(14), ui.dp(16), ui.dp(14));
            timer.setBackground(ui.shape(ui.dark() ? 0xc21b1c26 : 0xe0faf8f2, 24));
            page.addView(timer);
            ui.gap(page, 14);
            phase = ui.heading("", 20);
            timer.addView(phase);
            clockView = ui.heading("", 62);
            clockView.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
            clockView.setFontFeatureSettings("tnum");
            clockView.setGravity(Gravity.CENTER);
            timer.addView(clockView);
            timer.addView(ui.button("+1 min", () -> { length += 60; run(); }));
            var actions = ui.row();
            ui.weight(actions, ui.button("Restart round", () -> {
                elapsed = 0;
                length = initial();
                begin();
            }));
            toggle = ui.primary("Pause", () -> {
                updateTime();
                if (start != 0) {
                    elapsed = elapsedNow();
                    start = 0;
                    run();
                } else begin();
            });
            ui.weight(actions, toggle);
            ui.weight(actions, ui.button("Stop", this::stop));
            timer.addView(actions);
            var checklist = ui.card(page);
            for (var task : tasks.entrySet()) {
                var box = new CheckBox(app);
                box.setText(task.getKey());
                box.setChecked(task.getValue());
                box.setButtonTintList(ColorStateList.valueOf(ui.accent()));
                box.setOnCheckedChangeListener((button, checked) -> tasks.put(task.getKey(), checked));
                checklist.addView(box);
            }
            checklist.addView(ui.button("+ List subtask", () -> {
                var value = ui.edit("Subtask", "", InputType.TYPE_CLASS_TEXT);
                new AlertDialog.Builder(app).setTitle("Add subtask").setView(value)
                        .setNegativeButton("Cancel", null).setPositiveButton("Add", (dialog, which) -> {
                            var task = value.getText().toString().trim();
                            if (!task.isEmpty()) { tasks.put(task, false); app.render(); }
                        }).show();
            }));
            run();
        }

        private long initial() {
            if (!onBreak) return focusMinutes * 60L;
            return 60L * (useLongRest && round % 4 == 0 ? Math.max(15, restMinutes * 3) : restMinutes);
        }

        private long elapsedNow() {
            return elapsed + (start == 0 ? 0 : (SystemClock.elapsedRealtime() - start) / 1000);
        }

        private void begin() {
            waiting = false;
            start = SystemClock.elapsedRealtime();
            run();
        }

        private void updateTime() {
            long total = elapsedNow();
            if (start == 0 || total < length) return;
            clockView.playSoundEffect(SoundEffectConstants.CLICK);
            while (total >= length) {
                total -= length;
                if (!onBreak) record(length, total);
                else round++;
                onBreak = !onBreak;
                length = initial();
                if (!auto) {
                    elapsed = 0;
                    start = 0;
                    waiting = true;
                    return;
                }
            }
            elapsed = total;
            start = SystemClock.elapsedRealtime();
        }

        @Override public void run() {
            handler.removeCallbacks(this);
            if (stopped) return;
            updateTime();
            String name = onBreak ? "Break" : "Focus";
            phase.setText(name + "  ·  Round " + round + "  ·  " + sessionLabel);
            clockView.setText(clock(Math.max(0, length - elapsedNow())));
            toggle.setText(start != 0 ? "Pause" : waiting ? "Start " + name.toLowerCase(Locale.ROOT) : "Resume");
            if (start != 0) handler.postDelayed(this, 250);
        }

        private void record(long seconds, long overrun) {
            if (seconds <= 0) return;
            var session = new FocusSession();
            session.id = UUID.randomUUID().toString();
            session.mode = MODE;
            session.label = sessionLabel;
            session.seconds = seconds;
            session.ended = System.currentTimeMillis() - overrun * 1000;
            app.run(() -> { app.db.focusDao().save(session); return null; }, ignored -> {});
        }

        private void stop() {
            if (stopped) return;
            updateTime();
            stopped = true;
            handler.removeCallbacks(this);
            if (!onBreak && !onlyFull) record(elapsedNow(), 0);
            app.back();
        }
    }
}
