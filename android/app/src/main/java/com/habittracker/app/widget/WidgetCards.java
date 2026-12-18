package com.habittracker.app.widget;

import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.os.Build;
import android.view.View;
import android.widget.RemoteViews;

import com.habittracker.app.MainActivity;
import com.habittracker.app.R;
import com.habittracker.app.data.db.HabitEntity;
import com.habittracker.app.data.db.HabitLogEntity;
import com.habittracker.app.data.db.HabitRepository;
import com.habittracker.app.data.db.HabitScheduleEntity;
import com.habittracker.app.domain.HabitScheduleEvaluator;
import com.habittracker.app.widget.HabitWidgetProvider.WidgetKind;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

final class WidgetCards {
    private static final int INK = Color.rgb(23, 62, 67);
    private static final int MINT = Color.rgb(171, 213, 198);
    private static final int EMPTY = Color.rgb(235, 232, 223);
    private static final DateTimeFormatter WEEKDAY = DateTimeFormatter.ofPattern("EEEEE");
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT);

    private WidgetCards() {}

    static RemoteViews render(Context context, HabitRepository repository, WidgetKind kind,
            int widgetId, int height, Class<?> receiver) {
        RemoteViews card = new RemoteViews(context.getPackageName(), R.layout.widget_card);
        card.setViewVisibility(R.id.widget_rows, View.GONE);
        card.setViewVisibility(R.id.widget_collection, View.GONE);
        card.setViewVisibility(R.id.widget_action, View.GONE);
        card.setOnClickPendingIntent(R.id.widget_root, PendingIntent.getActivity(context, 0,
                new Intent(context, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                        | Intent.FLAG_ACTIVITY_CLEAR_TOP), PendingIntent.FLAG_IMMUTABLE));
        LocalDate today = LocalDate.now();
        if (kind == WidgetKind.VISIBILITY || kind == WidgetKind.MEASUREMENT) {
            renderChart(context, repository, card, kind, widgetId, receiver, today);
        } else {
            renderList(context, repository, card, kind, widgetId, height, receiver, today);
        }
        return card;
    }

    private static void renderChart(Context context, HabitRepository repository, RemoteViews card,
            WidgetKind kind, int id, Class<?> receiver, LocalDate today) {
        boolean measurement = kind == WidgetKind.MEASUREMENT;
        card.setTextViewText(R.id.widget_title, context.getString(measurement
                ? R.string.widget_measurement_name : R.string.widget_visibility_name));
        String habitId = HabitWidgetProvider.selectedHabit(context, id);
        HabitEntity habit = habitId == null ? null : repository.getHabit(habitId);
        if (habit == null || habit.isArchived || (measurement && !HabitWidgetProvider.isMeasured(habit))) {
            card.setTextViewText(R.id.widget_progress, "Choose a habit in widget setup");
            Intent setup = new Intent(context, HabitWidgetSetupActivity.class)
                    .putExtra(android.appwidget.AppWidgetManager.EXTRA_APPWIDGET_ID, id);
            card.setOnClickPendingIntent(R.id.widget_root, PendingIntent.getActivity(context, id,
                    setup, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT));
            card.setViewVisibility(R.id.widget_chart, View.GONE);
            return;
        }

        LocalDate monday = today.minusDays(today.getDayOfWeek().getValue() - 1L);
        LocalDate start = measurement ? monday : monday.minusWeeks(9);
        Map<Long, HabitLogEntity> history = new HashMap<>();
        for (HabitLogEntity log : logs(repository, start, today, List.of(habit.id))) {
            HabitLogEntity previous = history.get(log.targetEpochDay);
            if (previous == null || "completed".equals(log.status)) history.put(log.targetEpochDay, log);
        }
        card.setTextViewText(R.id.widget_title, habit.title);
        card.setViewVisibility(R.id.widget_chart, View.VISIBLE);
        card.setViewVisibility(R.id.widget_action, View.VISIBLE);
        card.setImageViewBitmap(R.id.widget_chart, measurement
                ? weekChart(start, today, history) : historyChart(start, today, history));
        HabitLogEntity current = history.get(today.toEpochDay());
        String unit = habit.customUnit.isBlank()
                ? ("timer".equals(habit.habitType) ? "seconds" : "units") : habit.customUnit;
        if (measurement) {
            long total = history.values().stream().mapToLong(log -> log.currentValue).sum();
            card.setTextViewText(R.id.widget_progress, total + " " + unit + " this week");
            card.setContentDescription(R.id.widget_chart, "Daily amounts for this week");
        } else {
            long done = history.values().stream().filter(log -> "completed".equals(log.status)).count();
            card.setTextViewText(R.id.widget_progress, done + " completed days · 10 weeks");
            card.setContentDescription(R.id.widget_chart, done + " completed days in the last ten weeks");
        }
        card.setTextViewText(R.id.widget_action, actionLabel(habit, current));
        if ("avoid".equals(habit.trackingMode)) {
            card.setViewVisibility(R.id.widget_action, View.GONE);
            return;
        }
        card.setOnClickPendingIntent(R.id.widget_action,
                HabitWidgetProvider.logAction(context, receiver, id, habit.id, today));
    }

    private static void renderList(Context context, HabitRepository repository, RemoteViews card,
            WidgetKind kind, int id, int height, Class<?> receiver, LocalDate today) {
        boolean timeline = kind == WidgetKind.TIMELINE;
        card.setTextViewText(R.id.widget_title, context.getString(timeline
                ? R.string.widget_timeline_name : R.string.widget_all_name));
        card.setViewVisibility(R.id.widget_chart, View.GONE);
        List<HabitEntity> habits = new ArrayList<>(repository.getActiveHabits());
        if (timeline) {
            habits.removeIf(habit -> {
                if (reminderTime(habit) == null) return true;
                HabitScheduleEntity schedule = repository.getScheduleForDate(habit.id, today.toEpochDay());
                return schedule != null && !HabitScheduleEvaluator.isScheduled(schedule, today.toEpochDay());
            });
            habits.sort(Comparator.comparing(WidgetCards::reminderTime));
        }
        Map<String, HabitLogEntity> todayLogs = new HashMap<>();
        for (HabitLogEntity log : logs(repository, today, today, null)) {
            HabitLogEntity previous = todayLogs.get(log.habitId);
            if (previous == null || "completed".equals(log.status)) todayLogs.put(log.habitId, log);
        }
        long done = habits.stream().filter(habit -> completed(todayLogs.get(habit.id))).count();
        long percentage = habits.isEmpty() ? 0 : Math.round(100.0 * done / habits.size());
        card.setTextViewText(R.id.widget_progress, done + "/" + habits.size() + " (" + percentage + "%)");
        if (!habits.isEmpty() && id != 0 && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            card.setViewVisibility(R.id.widget_collection, View.VISIBLE);
            var items = new RemoteViews.RemoteCollectionItems.Builder().setViewTypeCount(1);
            for (int i = 0; i < habits.size(); i++) {
                HabitEntity habit = habits.get(i);
                RemoteViews row = rowView(context, rowLabel(habit, todayLogs.get(habit.id), timeline));
                if (!"avoid".equals(habit.trackingMode)) {
                    row.setOnClickFillInIntent(R.id.widget_row_label,
                            new Intent().putExtra("habitId", habit.id));
                }
                items.addItem(i, row);
            }
            card.setRemoteAdapter(R.id.widget_collection, items.build());
            card.setPendingIntentTemplate(R.id.widget_collection,
                    HabitWidgetProvider.listAction(context, receiver, id, today));
            return;
        }
        card.setViewVisibility(R.id.widget_rows, View.VISIBLE);
        card.removeAllViews(R.id.widget_rows);
        if (habits.isEmpty()) {
            addRow(context, card, timeline ? "Set a reminder to see it here" : "No active habits", null);
            return;
        }
        int visible = Math.max(1, (height - 65) / 44);
        int limit = Math.min(habits.size(), visible);
        if (habits.size() > limit && limit > 1) limit--;
        for (int i = 0; i < limit; i++) {
            HabitEntity habit = habits.get(i);
            addRow(context, card, rowLabel(habit, todayLogs.get(habit.id), timeline),
                    "avoid".equals(habit.trackingMode) ? null
                            : HabitWidgetProvider.logAction(context, receiver, id, habit.id, today));
        }
        if (habits.size() > limit) {
            if (visible == 1) {
                card.setTextViewText(R.id.widget_progress, done + "/" + habits.size()
                        + " · " + (habits.size() - limit) + " more in app");
            } else {
                addRow(context, card, (habits.size() - limit) + " more in app", null);
            }
        }
    }

    private static void addRow(Context context, RemoteViews card, String label, PendingIntent action) {
        RemoteViews row = rowView(context, label);
        if (action != null) row.setOnClickPendingIntent(R.id.widget_row_label, action);
        card.addView(R.id.widget_rows, row);
    }

    private static RemoteViews rowView(Context context, String label) {
        RemoteViews row = new RemoteViews(context.getPackageName(), R.layout.widget_habit_row);
        row.setTextViewText(R.id.widget_row_label, label);
        return row;
    }

    private static String rowLabel(HabitEntity habit, HabitLogEntity log, boolean timeline) {
        String time = timeline ? reminderTime(habit).format(TIME) + "   " : "";
        String status = completed(log) ? "✓ " : "○ ";
        if ("avoid".equals(habit.trackingMode)) {
            return time + habit.title + "  ·  " + (log != null && "relapsed".equals(log.status)
                    ? "Lapse logged" : "In progress");
        }
        String measure = HabitWidgetProvider.isMeasured(habit)
                ? "  ·  " + (log == null ? 0 : log.currentValue) : "";
        return time + status + habit.title + measure;
    }

    private static LocalTime reminderTime(HabitEntity habit) {
        if (!habit.isReminderEnabled || habit.reminderTime == null) return null;
        try {
            return LocalTime.parse(habit.reminderTime);
        } catch (java.time.format.DateTimeParseException ignored) {
            return null;
        }
    }

    private static boolean completed(HabitLogEntity log) {
        return log != null && "completed".equals(log.status);
    }

    private static String actionLabel(HabitEntity habit, HabitLogEntity log) {
        if (HabitWidgetProvider.isMeasured(habit)) return "+ " + Math.max(1, habit.amountPerTap);
        return completed(log) ? "Undo today" : "Complete today";
    }

    private static List<HabitLogEntity> logs(HabitRepository repo, LocalDate start, LocalDate end,
            List<String> habitIds) {
        ZoneId zone = ZoneId.systemDefault();
        return repo.getLogsForDateRange(start.atStartOfDay(zone).toInstant().toEpochMilli(),
                end.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli() - 1, habitIds);
    }

    private static Bitmap historyChart(LocalDate start, LocalDate today, Map<Long, HabitLogEntity> logs) {
        Bitmap bitmap = Bitmap.createBitmap(440, 182, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        for (int week = 0; week < 10; week++) {
            for (int day = 0; day < 7; day++) {
                LocalDate date = start.plusDays(week * 7L + day);
                if (date.isAfter(today)) continue;
                paint.setColor(completed(logs.get(date.toEpochDay())) ? MINT : EMPTY);
                float left = week * 44 + 3;
                float top = day * 26 + 2;
                canvas.drawRoundRect(left, top, left + 38, top + 22, 5, 5, paint);
                if (date.equals(today)) {
                    paint.setColor(INK);
                    paint.setStyle(Paint.Style.STROKE);
                    paint.setStrokeWidth(2);
                    canvas.drawRoundRect(left, top, left + 38, top + 22, 5, 5, paint);
                    paint.setStyle(Paint.Style.FILL);
                }
            }
        }
        return bitmap;
    }

    private static Bitmap weekChart(LocalDate start, LocalDate today, Map<Long, HabitLogEntity> logs) {
        Bitmap bitmap = Bitmap.createBitmap(420, 140, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setTextSize(18);
        int max = Math.max(1, logs.values().stream().mapToInt(log -> log.currentValue).max().orElse(0));
        for (int day = 0; day < 7; day++) {
            LocalDate date = start.plusDays(day);
            HabitLogEntity log = logs.get(date.toEpochDay());
            int value = log == null ? 0 : log.currentValue;
            float center = day * 60 + 30;
            if (!date.isAfter(today)) {
                paint.setColor(value > 0 ? MINT : EMPTY);
                float barHeight = Math.max(4, 96f * value / max);
                canvas.drawRoundRect(center - 17, 108 - barHeight, center + 17, 108, 6, 6, paint);
                if (value > 0) {
                    paint.setColor(INK);
                    canvas.drawText(Integer.toString(value), center, Math.max(17, 102 - barHeight), paint);
                }
            }
            paint.setColor(INK);
            canvas.drawText(date.format(WEEKDAY), center, 134, paint);
        }
        return bitmap;
    }
}
