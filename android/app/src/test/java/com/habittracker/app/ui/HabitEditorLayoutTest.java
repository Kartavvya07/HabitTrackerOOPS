package com.habittracker.app.ui;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.graphics.Rect;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.TextView;

import com.habittracker.app.MainActivity;
import com.habittracker.app.data.db.SettingsRepository;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "w320dp-h640dp-mdpi")
public class HabitEditorLayoutTest {
    @Test
    public void trackingAlignsTitleChoicesAndFooterOnFirstLayout() {
        var content = openEditor();
        findText(content, "Continue").performClick();

        // Lay out once, with no field focus or later pass to correct the bounds.
        var page = layout(content);

        Rect heading = bounds(page, "Create New Habit");
        assertEquals(160, heading.centerX());
        Rect footer = bounds(page, "Continue");
        assertEquals(20, footer.left);
        assertEquals(300, footer.right);
        assertChoiceRow(page, "Normal", "Avoid", "Custom");
        assertChoiceRow(page, "Boolean", "Numeric", "Timer");
        assertEquals(8, bounds(page, "Schedule · Daily").top - bounds(page, "Numeric").bottom);
    }

    @Test
    public void reminderButtonsLeaveSpaceForEachOtherAndTheSummary() {
        var content = openEditor();
        findText(content, "Continue").performClick();
        findText(content, "Continue").performClick();
        findText(content, "Enable reminder").performClick();
        findText(content, "Ring like an alarm").performClick();
        var page = layout(content);

        Rect sound = bounds(page, "Alarm sound · Device default");
        Rect settings = bounds(page, "Exact alarm settings");
        Rect footer = bounds(page, "Save Habit");
        assertEquals(8, settings.top - sound.bottom);
        assertEquals(footer.left, sound.left);
        assertEquals(footer.right, settings.right);
        assertTrue(bounds(page, "Read").top - settings.bottom >= 16);
    }

    private static ViewGroup openEditor() {
        var activity = Robolectric.buildActivity(MainActivity.class).get();
        activity.settings = new SettingsRepository(activity);
        activity.ui = new Ui(activity);
        activity.open(() -> activity.ui.page("Habit Tracker"));
        activity.editHabit(null);

        var content = (ViewGroup) activity.findViewById(android.R.id.content);
        var title = (EditText) findText(content, "Read before bed");
        title.setText("Read");
        return content;
    }

    private static ViewGroup layout(ViewGroup content) {
        var page = (ViewGroup) content.getChildAt(0);
        page.measure(View.MeasureSpec.makeMeasureSpec(320, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(640, View.MeasureSpec.EXACTLY));
        page.layout(0, 0, 320, 640);
        return page;
    }

    private static void assertChoiceRow(ViewGroup page, String first, String second, String third) {
        Rect left = bounds(page, first);
        Rect middle = bounds(page, second);
        Rect right = bounds(page, third);
        assertEquals(20, left.left);
        assertEquals(300, right.right);
        assertEquals(8, middle.left - left.right);
        assertEquals(8, right.left - middle.right);
        assertEquals(left.height(), middle.height());
        assertEquals(middle.height(), right.height());
    }

    private static Rect bounds(ViewGroup page, String label) {
        var view = findText(page, label);
        assertNotNull(label, view);
        var rect = new Rect(0, 0, view.getWidth(), view.getHeight());
        page.offsetDescendantRectToMyCoords(view, rect);
        return rect;
    }

    private static TextView findText(View view, String label) {
        if (view instanceof TextView text && (label.contentEquals(text.getText())
                || (text.getHint() != null && label.contentEquals(text.getHint())))) {
            return text;
        }
        if (view instanceof ViewGroup group) {
            for (int i = 0; i < group.getChildCount(); i++) {
                var match = findText(group.getChildAt(i), label);
                if (match != null) return match;
            }
        }
        return null;
    }
}
