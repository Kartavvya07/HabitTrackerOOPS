package com.habittracker.app.widget;

import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.view.View;
import android.view.ViewGroup;
import android.widget.RemoteViews;
import android.widget.TextView;

import androidx.room.Room;
import androidx.test.core.app.ApplicationProvider;

import com.habittracker.app.R;
import com.habittracker.app.data.db.AppDatabase;
import com.habittracker.app.data.db.HabitEntity;
import com.habittracker.app.data.db.HabitLogEntity;
import com.habittracker.app.data.db.HabitRepository;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.time.LocalDate;
import java.time.ZoneId;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class HabitWidgetProviderTest {

    private Context context;
    private AppDatabase db;
    private HabitRepository repository;

    @Before
    public void setUp() {
        context = ApplicationProvider.getApplicationContext();
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase.class)
                .allowMainThreadQueries()
                .build();
        repository = new HabitRepository(db);
    }

    @After
    public void tearDown() {
        db.close();
    }

    @Test
    public void rendersEmptyStateAndCompletionProgress() {
        RemoteViews emptyViews = HabitWidgetProvider.buildRemoteViews(context, repository);
        View emptyView = emptyViews.apply(context, null);
        TextView emptyProgress = emptyView.findViewById(R.id.widget_progress);
        TextView emptyList = emptyView.findViewById(R.id.widget_row_label);
        assertTrue(emptyProgress.getText().toString().contains("0/0 (0%)"));
        assertTrue(emptyList.getText().toString().contains("No active habits"));

        long todayMillis = LocalDate.now(ZoneId.systemDefault())
                .atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli();
        repository.createHabit(new HabitEntity(
                "h1", "Meditate", "", "check", "purple", "daily", "boolean",
                1, todayMillis, todayMillis, false, null, false));
        repository.createHabit(new HabitEntity(
                "h2", "Read", "", "check", "blue", "daily", "boolean",
                1, todayMillis, todayMillis, false, null, false));
        repository.saveHabitLog(new HabitLogEntity(
                "l1", "h1", todayMillis, "completed", 1, false));

        RemoteViews populatedViews = HabitWidgetProvider.buildRemoteViews(context, repository);
        View populatedView = populatedViews.apply(context, null);
        TextView progress = populatedView.findViewById(R.id.widget_progress);
        ViewGroup list = populatedView.findViewById(R.id.widget_rows);
        assertTrue(progress.getText().toString().contains("1/2 (50%)"));
        String rows = ((TextView) list.getChildAt(0)).getText().toString()
                + ((TextView) list.getChildAt(1)).getText();
        assertTrue(rows.contains("\u2713 Meditate"));
        assertTrue(rows.contains("\u25CB Read"));
    }

    @Test
    public void measurementShowsTheChosenHabitAndItsCustomIncrement() {
        long millis = System.currentTimeMillis();
        HabitEntity habit = new HabitEntity(
                "pages", "Read", "", "check", "blue", "daily", "numeric",
                30, millis, millis, false, null, false);
        habit.trackingMode = "custom";
        habit.customUnit = "pages";
        habit.amountPerTap = 5;
        repository.createHabit(habit);
        repository.saveHabitLog(new HabitLogEntity(
                "reading-today", habit.id, millis, "inProgress", 12, false));
        HabitWidgetProvider.selectHabit(context, 101, habit.id);

        View view = WidgetCards.render(context, repository, HabitWidgetProvider.WidgetKind.MEASUREMENT,
                101, 150, HabitMeasurementWidget.class).apply(context, null);

        TextView title = view.findViewById(R.id.widget_title);
        TextView progress = view.findViewById(R.id.widget_progress);
        TextView action = view.findViewById(R.id.widget_action);
        assertTrue(title.getText().toString().equals("Read"));
        assertTrue(progress.getText().toString().equals("12 pages this week"));
        assertTrue(action.getText().toString().equals("+ 5"));
    }
}
