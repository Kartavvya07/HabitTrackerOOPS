package com.habittracker.app.widget;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.widget.RemoteViews;

import com.habittracker.app.data.db.AppDatabase;
import com.habittracker.app.data.db.HabitEntity;
import com.habittracker.app.data.db.HabitLogEntity;
import com.habittracker.app.data.db.HabitRepository;
import com.habittracker.app.domain.HabitProgressEvaluator;

import java.time.LocalDate;
import java.time.ZoneId;

public class HabitWidgetProvider extends AppWidgetProvider {
    enum WidgetKind { ALL, VISIBILITY, MEASUREMENT, TIMELINE }

    private static final String ACTION_LOG = "com.habittracker.app.widget.LOG_TODAY";
    private static final Class<?>[] PROVIDERS = {
            HabitWidgetProvider.class, HabitVisibilityWidget.class,
            HabitMeasurementWidget.class, HabitTimelineWidget.class
    };

    protected WidgetKind kind() {
        return WidgetKind.ALL;
    }

    @Override
    public void onUpdate(Context context, AppWidgetManager manager, int[] widgetIds) {
        runAsync(() -> {
            HabitRepository repository = repository(context);
            for (int id : widgetIds) render(context, manager, repository, id);
        });
    }

    @Override
    public void onAppWidgetOptionsChanged(Context context, AppWidgetManager manager,
            int widgetId, Bundle options) {
        onUpdate(context, manager, new int[]{widgetId});
    }

    @Override
    public void onReceive(Context context, Intent intent) {
        if (!ACTION_LOG.equals(intent.getAction())) {
            super.onReceive(context, intent);
            return;
        }
        String habitId = intent.getStringExtra("habitId");
        long epochDay = intent.getLongExtra("epochDay", Long.MIN_VALUE);
        if (habitId == null) return;
        runAsync(() -> {
            HabitRepository repository = repository(context);
            LocalDate today = LocalDate.now();
            if (epochDay == today.toEpochDay()) {
                repository.runInTransaction(() -> {
                    HabitEntity habit = repository.getHabit(habitId);
                    if (habit == null || habit.isArchived || "avoid".equals(habit.trackingMode)) return;
                    HabitLogEntity existing = repository.getLogForHabitAndDate(habitId, epochDay);
                    long millis = today.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli();
                    HabitProgressEvaluator evaluator = new HabitProgressEvaluator();
                    if (isMeasured(habit)) {
                        int step = Math.max(1, habit.amountPerTap);
                        int value = existing == null ? 0 : existing.currentValue;
                        int next = (int) Math.min(Integer.MAX_VALUE, (long) value + step);
                        String status = !habit.hasDailyGoal || next >= habit.targetCount
                                ? "completed" : "inProgress";
                        evaluator.logProgress(repository, habitId, millis, next, null, status, null, null);
                    } else {
                        boolean done = existing != null && "completed".equals(existing.status);
                        evaluator.logProgress(repository, habitId, millis, done ? 0 : 1, null,
                                done ? "failed" : "completed", null, null);
                    }
                });
            }
            requestRefresh(context);
        });
    }

    private void runAsync(Runnable work) {
        PendingResult result = goAsync();
        AppDatabase.databaseWriteExecutor.execute(() -> {
            try {
                work.run();
            } catch (RuntimeException error) {
                Log.e("HabitWidgets", "Widget update failed", error);
            } finally {
                if (result != null) result.finish();
            }
        });
    }

    void render(Context context, AppWidgetManager manager, HabitRepository repository, int id) {
        int height = manager.getAppWidgetOptions(id).getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT);
        manager.updateAppWidget(id, WidgetCards.render(context, repository, kind(), id, height, getClass()));
    }

    static HabitRepository repository(Context context) {
        return new HabitRepository(AppDatabase.getInstance(context));
    }

    static boolean isMeasured(HabitEntity habit) {
        return "custom".equals(habit.trackingMode) || !"boolean".equals(habit.habitType);
    }

    static PendingIntent logAction(Context context, Class<?> receiver, int widgetId,
            String habitId, LocalDate day) {
        Intent intent = new Intent(context, receiver).setAction(ACTION_LOG)
                .setData(new Uri.Builder().scheme("habitwidget").authority("log")
                        .appendPath(Integer.toString(widgetId)).appendPath(habitId)
                        .appendPath(day.toString()).build())
                .putExtra("habitId", habitId)
                .putExtra("epochDay", day.toEpochDay());
        return PendingIntent.getBroadcast(context, 0, intent, PendingIntent.FLAG_IMMUTABLE);
    }

    static PendingIntent listAction(Context context, Class<?> receiver, int widgetId, LocalDate day) {
        Intent intent = new Intent(context, receiver).setAction(ACTION_LOG)
                .putExtra("epochDay", day.toEpochDay())
                .setData(new Uri.Builder().scheme("habitwidget").authority("list")
                        .appendPath(Integer.toString(widgetId)).appendPath(day.toString()).build());
        return PendingIntent.getBroadcast(context, 0, intent, PendingIntent.FLAG_MUTABLE);
    }

    static void selectHabit(Context context, int id, String habitId) {
        context.getSharedPreferences("widget_habits", Context.MODE_PRIVATE)
                .edit().putString(Integer.toString(id), habitId).apply();
    }

    static String selectedHabit(Context context, int id) {
        return context.getSharedPreferences("widget_habits", Context.MODE_PRIVATE)
                .getString(Integer.toString(id), null);
    }

    @Override
    public void onDeleted(Context context, int[] ids) {
        var editor = context.getSharedPreferences("widget_habits", Context.MODE_PRIVATE).edit();
        for (int id : ids) editor.remove(Integer.toString(id));
        editor.apply();
    }

    public static void requestRefresh(Context context) {
        AppWidgetManager manager = AppWidgetManager.getInstance(context);
        if (manager == null) return;
        for (Class<?> provider : PROVIDERS) {
            int[] ids = manager.getAppWidgetIds(new ComponentName(context, provider));
            if (ids.length > 0) {
                context.sendBroadcast(new Intent(context, provider)
                        .setAction(AppWidgetManager.ACTION_APPWIDGET_UPDATE)
                        .putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids));
            }
        }
    }

    public static RemoteViews buildRemoteViews(Context context, HabitRepository repository) {
        return WidgetCards.render(context, repository, WidgetKind.ALL, 0, 220, HabitWidgetProvider.class);
    }
}
