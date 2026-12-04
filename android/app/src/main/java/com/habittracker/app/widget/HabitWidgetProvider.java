package com.habittracker.app.widget;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.widget.RemoteViews;

import androidx.annotation.NonNull;

import com.habittracker.app.MainActivity;
import com.habittracker.app.R;
import com.habittracker.app.data.db.AppDatabase;
import com.habittracker.app.data.db.HabitEntity;
import com.habittracker.app.data.db.HabitLogEntity;
import com.habittracker.app.data.db.HabitRepository;
import com.habittracker.app.domain.DailyCompletionCalculator;
import com.habittracker.app.domain.DailyCompletionStats;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Home-screen AppWidgetProvider showing today's active habits and completion progress from Room.
 */
public class HabitWidgetProvider extends AppWidgetProvider {

    private static final int MAX_DISPLAYED_HABITS = 5;

    @Override
    public void onUpdate(Context context, AppWidgetManager appWidgetManager, int[] appWidgetIds) {
        if (appWidgetIds == null || appWidgetIds.length == 0) return;

        PendingResult pendingResult = goAsync();
        AppDatabase.databaseWriteExecutor.execute(() -> {
            try {
                AppDatabase db = AppDatabase.getInstance(context);
                HabitRepository repo = new HabitRepository(db);
                RemoteViews views = buildRemoteViews(context, repo);
                for (int appWidgetId : appWidgetIds) {
                    appWidgetManager.updateAppWidget(appWidgetId, views);
                }
            } finally {
                pendingResult.finish();
            }
        });
    }

    public static void requestRefresh(@NonNull Context context) {
        Context appContext = context.getApplicationContext();
        AppWidgetManager manager = AppWidgetManager.getInstance(appContext);
        if (manager == null) return;
        ComponentName provider = new ComponentName(appContext, HabitWidgetProvider.class);
        int[] ids = manager.getAppWidgetIds(provider);
        if (ids == null || ids.length == 0) return;

        Intent updateIntent = new Intent(appContext, HabitWidgetProvider.class);
        updateIntent.setAction(AppWidgetManager.ACTION_APPWIDGET_UPDATE);
        updateIntent.putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids);
        appContext.sendBroadcast(updateIntent);
    }

    @NonNull
    public static RemoteViews buildRemoteViews(
            @NonNull Context context,
            @NonNull HabitRepository repository) {
        RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.habit_widget);

        Intent launchIntent = new Intent(context, MainActivity.class);
        launchIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent pendingIntent = PendingIntent.getActivity(
                context,
                0,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );
        views.setOnClickPendingIntent(R.id.widget_root, pendingIntent);

        ZoneId zone = ZoneId.systemDefault();
        LocalDate today = LocalDate.now(zone);
        long startMillis = today.atStartOfDay(zone).toInstant().toEpochMilli();
        long endMillis = today.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli() - 1;

        List<HabitEntity> activeHabits = repository.getActiveHabits();
        List<HabitLogEntity> todayLogs = repository.getLogsForDateRange(startMillis, endMillis, null);

        DailyCompletionCalculator calc = new DailyCompletionCalculator();
        DailyCompletionStats stats = calc.calculate(activeHabits, todayLogs, today);

        int pct = (int) Math.round(stats.completionPercentage * 100.0);
        String progressText = stats.completedHabits + "/" + stats.totalHabits + " (" + pct + "%)";
        views.setTextViewText(R.id.widget_progress, progressText);

        if (activeHabits.isEmpty()) {
            views.setTextViewText(R.id.widget_habits_list, "No active habits today");
            return views;
        }

        Set<String> completedIds = new HashSet<>();
        for (HabitLogEntity log : todayLogs) {
            if ("completed".equals(log.status)) {
                completedIds.add(log.habitId);
            }
        }

        StringBuilder sb = new StringBuilder();
        int count = Math.min(activeHabits.size(), MAX_DISPLAYED_HABITS);
        for (int i = 0; i < count; i++) {
            HabitEntity habit = activeHabits.get(i);
            boolean done = completedIds.contains(habit.id);
            sb.append(done ? "\u2713 " : "\u25CB ").append(habit.title);
            if (i < count - 1) {
                sb.append('\n');
            }
        }
        if (activeHabits.size() > MAX_DISPLAYED_HABITS) {
            sb.append("\n+").append(activeHabits.size() - MAX_DISPLAYED_HABITS).append(" more");
        }
        views.setTextViewText(R.id.widget_habits_list, sb.toString());
        return views;
    }
}
