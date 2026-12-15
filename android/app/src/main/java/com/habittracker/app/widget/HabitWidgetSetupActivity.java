package com.habittracker.app.widget;

import android.app.Activity;
import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.habittracker.app.data.db.AppDatabase;
import com.habittracker.app.data.db.HabitEntity;
import com.habittracker.app.data.db.HabitRepository;

import java.util.ArrayList;
import java.util.List;

public final class HabitWidgetSetupActivity extends Activity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        int id = getIntent().getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,
                AppWidgetManager.INVALID_APPWIDGET_ID);
        Intent result = new Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id);
        setResult(RESULT_CANCELED, result);
        AppWidgetManager manager = AppWidgetManager.getInstance(this);
        var info = manager.getAppWidgetInfo(id);
        if (info == null) {
            finish();
            return;
        }
        boolean measurement = info.provider.equals(new ComponentName(this, HabitMeasurementWidget.class));
        if (!measurement && !info.provider.equals(new ComponentName(this, HabitVisibilityWidget.class))) {
            finish();
            return;
        }

        ScrollView scroll = new ScrollView(this);
        scroll.setFitsSystemWindows(true);
        scroll.setBackgroundColor(Color.rgb(250, 248, 242));
        LinearLayout choices = new LinearLayout(this);
        choices.setOrientation(LinearLayout.VERTICAL);
        int padding = Math.round(20 * getResources().getDisplayMetrics().density);
        choices.setPadding(padding, padding, padding, padding);
        scroll.addView(choices);
        setContentView(scroll);
        TextView title = new TextView(this);
        title.setTextColor(Color.rgb(23, 62, 67));
        title.setTextSize(24);
        title.setText(measurement ? "Choose a habit to measure" : "Choose a habit to display");
        choices.addView(title);
        TextView status = new TextView(this);
        status.setTextColor(Color.rgb(54, 86, 83));
        status.setText("Loading habits…");
        choices.addView(status);

        AppDatabase.databaseWriteExecutor.execute(() -> {
            try {
                HabitRepository repository = HabitWidgetProvider.repository(getApplicationContext());
                List<HabitEntity> habits = new ArrayList<>(repository.getActiveHabits());
                if (measurement) habits.removeIf(habit -> !HabitWidgetProvider.isMeasured(habit));
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed()) return;
                    if (habits.isEmpty()) {
                        status.setText(measurement ? "Create a numeric or timer habit first."
                                : "Create an active habit first.");
                        return;
                    }
                    choices.removeView(status);
                    for (HabitEntity habit : habits) {
                        Button button = new Button(this);
                        button.setAllCaps(false);
                        button.setText(habit.title);
                        choices.addView(button, new LinearLayout.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
                        button.setOnClickListener(view -> {
                            for (int i = 0; i < choices.getChildCount(); i++) {
                                choices.getChildAt(i).setEnabled(false);
                            }
                            saveSelection(manager, repository, measurement, id, habit.id, result, choices, status);
                        });
                    }
                });
            } catch (RuntimeException error) {
                runOnUiThread(() -> status.setText("Could not load habits. Reopen widget setup to retry."));
            }
        });
    }

    private void saveSelection(AppWidgetManager manager, HabitRepository repository,
            boolean measurement, int id, String habitId, Intent result,
            LinearLayout choices, TextView status) {
        AppDatabase.databaseWriteExecutor.execute(() -> {
            try {
                HabitWidgetProvider.selectHabit(this, id, habitId);
                HabitWidgetProvider provider = measurement ? new HabitMeasurementWidget() : new HabitVisibilityWidget();
                provider.render(this, manager, repository, id);
                runOnUiThread(() -> {
                    setResult(RESULT_OK, result);
                    finish();
                });
            } catch (RuntimeException error) {
                runOnUiThread(() -> {
                    if (status.getParent() == null) choices.addView(status);
                    status.setText("Could not update widget. Tap a habit to retry.");
                    for (int i = 0; i < choices.getChildCount(); i++) {
                        choices.getChildAt(i).setEnabled(true);
                    }
                });
            }
        });
    }
}
