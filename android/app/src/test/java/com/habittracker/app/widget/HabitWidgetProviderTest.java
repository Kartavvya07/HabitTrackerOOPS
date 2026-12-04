package com.habittracker.app.widget;

import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.view.View;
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
        TextView emptyList = emptyView.findViewById(R.id.widget_habits_list);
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
        TextView list = populatedView.findViewById(R.id.widget_habits_list);
        assertTrue(progress.getText().toString().contains("1/2 (50%)"));
        assertTrue(list.getText().toString().contains("\u2713 Meditate"));
        assertTrue(list.getText().toString().contains("\u25CB Read"));
    }
}
