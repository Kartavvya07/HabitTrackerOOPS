package com.habittracker.app.ui;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;

import android.graphics.Rect;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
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
public class FocusScreenLayoutTest {
    @Test
    public void runningSessionCentersItsLabelsAndSpreadsItsControls() {
        var activity = Robolectric.buildActivity(MainActivity.class).get();
        activity.settings = new SettingsRepository(activity);
        activity.ui = new Ui(activity);
        var focus = new FocusScreen(activity);
        try {
            activity.open(focus::show);
            var content = (ViewGroup) activity.findViewById(android.R.id.content);
            findText(content, "Start session · 25 + 5 min").performClick();
            var page = (ViewGroup) content.getChildAt(0);
            page.measure(View.MeasureSpec.makeMeasureSpec(320, View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(640, View.MeasureSpec.EXACTLY));
            page.layout(0, 0, 320, 640);

            assertEquals(160, bounds(page, "Focus session").centerX());
            assertEquals(Gravity.CENTER_HORIZONTAL,
                    findText(page, "Focus  ·  Round 1").getGravity() & Gravity.HORIZONTAL_GRAVITY_MASK);
            assertEquals(Gravity.CENTER_HORIZONTAL,
                    findText(page, "Free session").getGravity() & Gravity.HORIZONTAL_GRAVITY_MASK);
            Rect stop = bounds(page, "Stop");
            Rect pause = bounds(page, "Pause");
            Rect restart = bounds(page, "Restart round");
            Rect extend = bounds(page, "+1 min");
            assertEquals(8, stop.left - pause.right);
            assertEquals(8, extend.left - restart.right);
            assertEquals(8, restart.top - pause.bottom);
        } finally {
            focus.dispose();
        }
    }

    private static Rect bounds(ViewGroup page, String label) {
        var view = findText(page, label);
        assertNotNull(label, view);
        var rect = new Rect(0, 0, view.getWidth(), view.getHeight());
        page.offsetDescendantRectToMyCoords(view, rect);
        return rect;
    }

    private static TextView findText(View view, String label) {
        if (view instanceof TextView text && label.contentEquals(text.getText())) return text;
        if (view instanceof ViewGroup group) {
            for (int i = 0; i < group.getChildCount(); i++) {
                var match = findText(group.getChildAt(i), label);
                if (match != null) return match;
            }
        }
        return null;
    }
}
