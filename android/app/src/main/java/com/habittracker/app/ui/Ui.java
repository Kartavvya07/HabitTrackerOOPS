package com.habittracker.app.ui;

import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.RippleDrawable;
import android.graphics.drawable.StateListDrawable;
import android.text.TextUtils;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.text.InputType;
import android.text.Layout;
import android.text.TextPaint;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import com.habittracker.app.MainActivity;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;
import java.util.function.Consumer;
import java.util.function.IntConsumer;

public final class Ui {
    private final MainActivity app;
    private LinearLayout root;
    private LinearLayout bar;
    private FrameLayout content;
    private PageBody body;
    private Typeface icons;

    public Ui(MainActivity app) { this.app = app; }

    public boolean dark() { return app.settings.isDarkMode(); }
    public int background() { return dark() ? 0xff12131a : 0xfffaf8f2; }
    public int surface() { return dark() ? 0xff1b1c26 : 0xfff4f1e9; }
    public int highSurface() { return dark() ? 0xff272938 : 0xfff0ece5; }
    public int highestSurface() { return dark() ? 0xff35343a : 0xffdee4df; }
    public int ink() { return dark() ? 0xffe5e1e9 : 0xff171d1a; }
    public int muted() { return dark() ? 0xffc8c5d0 : 0xff404944; }
    public int accent() { return dark() ? 0xffc3c0ff : 0xff1b6b51; }
    public int onAccent() { return dark() ? 0xff2b2a60 : Color.WHITE; }
    public int selected() { return dark() ? 0xff424078 : 0xffdcede0; }
    public int onSelected() { return dark() ? 0xffe2dfff : 0xff203e30; }
    public int secondary() { return dark() ? 0xff464559 : 0xfff3e5da; }
    public int outline() { return dark() ? 0xff928f9a : 0xff707974; }
    public int faintOutline() { return dark() ? 0xff47464f : 0xffbfc9c2; }
    public int peach() { return 0xfff4c391; }
    public int peachInk() { return 0xff203b39; }
    public int dp(float value) { return Math.round(value * app.getResources().getDisplayMetrics().density); }

    public GradientDrawable shape(int color, int radius) {
        var shape = new GradientDrawable();
        shape.setColor(color);
        shape.setCornerRadius(dp(radius));
        return shape;
    }

    public GradientDrawable outlineShape(int color, int radius, int stroke, int width) {
        var shape = shape(color, radius);
        shape.setStroke(dp(width), stroke);
        return shape;
    }

    public RippleDrawable ripple(int color, int radius) {
        return new RippleDrawable(ColorStateList.valueOf(dark() ? 0x25ffffff : 0x17000000),
                shape(color, radius), shape(Color.WHITE, radius));
    }

    public void gap(LinearLayout parent, int height) {
        parent.addView(new android.widget.Space(app), new LinearLayout.LayoutParams(1, dp(height)));
    }

    public TextView icon(Icon icon, int size, int color) {
        var view = text(icon.glyph, size);
        view.setTypeface(icons());
        view.setGravity(Gravity.CENTER);
        view.setTextColor(color);
        view.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        return view;
    }

    private Typeface icons() {
        if (icons == null) icons = androidx.core.content.res.ResourcesCompat.getFont(app,
                com.habittracker.app.R.font.material_icons);
        return icons;
    }

    public void icon(Button button, Icon icon, int size, int color) {
        button.setTypeface(icons());
        button.setText(icon.glyph);
        button.setTextSize(size);
        button.setTextColor(new ColorStateList(new int[][] {{-android.R.attr.state_enabled}, {}},
                new int[] {dark() ? 0xff777482 : 0xff787e76, color}));
        button.setPadding(0, 0, 0, 0);
    }

    public Button iconButton(Icon icon, String label, Runnable action) {
        var button = button("", action);
        styleButton(button, Color.TRANSPARENT, accent(), 24);
        icon(button, icon, 24, accent());
        button.setMinimumWidth(dp(48));
        button.setMinWidth(dp(48));
        button.setContentDescription(label);
        if (Build.VERSION.SDK_INT >= 26) button.setTooltipText(label);
        return button;
    }

    public void bodyWidth(int maxWidth, int gutter) {
        body.maxWidth = maxWidth;
        body.gutter = gutter;
        body.requestLayout();
    }

    private final class PageBody extends LinearLayout {
        private int maxWidth;
        private int gutter;

        PageBody(int maxWidth, int gutter) {
            super(app);
            this.maxWidth = maxWidth;
            this.gutter = gutter;
            setOrientation(VERTICAL);
        }

        @Override protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
            // Apply the gutters before the children are measured so they fit on the first frame.
            int excess = Math.max(0, MeasureSpec.getSize(widthMeasureSpec) - dp(maxWidth));
            int horizontal = dp(gutter) + excess / 2;
            if (getPaddingLeft() != horizontal) {
                setPadding(horizontal, getPaddingTop(), horizontal, getPaddingBottom());
            }
            super.onMeasure(widthMeasureSpec, heightMeasureSpec);
        }
    }

    public LinearLayout column() {
        var layout = new LinearLayout(app);
        layout.setOrientation(LinearLayout.VERTICAL);
        return layout;
    }

    public LinearLayout row() {
        var layout = new LinearLayout(app);
        layout.setGravity(Gravity.CENTER_VERTICAL);
        return layout;
    }

    public void weight(LinearLayout row, View view) {
        row.addView(view, new LinearLayout.LayoutParams(0, -2, 1));
    }

    void fitText(TextView view, int maxSp, CharSequence sample, int width) {
        float preferred = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, maxSp,
                view.getResources().getDisplayMetrics());
        var paint = new TextPaint(view.getPaint());
        paint.setTextSize(preferred);
        float needed = Layout.getDesiredWidth(sample, paint);
        int available = Math.max(1, width - view.getCompoundPaddingLeft() - view.getCompoundPaddingRight());
        float fitted = preferred * Math.min(1, available / Math.max(1f, needed));
        if (Math.abs(fitted - view.getTextSize()) > .1f) {
            view.setTextSize(TypedValue.COMPLEX_UNIT_PX, fitted);
        }
    }

    public LinearLayout buttonGroup() {
        return new ButtonGroup();
    }

    private final class ButtonGroup extends LinearLayout {
        ButtonGroup() {
            super(app);
        }

        @Override protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
            int gap = dp(8);
            int minButtonWidth = 0;
            for (int i = 0; i < getChildCount(); i++) {
                var button = (Button) getChildAt(i);
                int textWidth = (int) Math.ceil(Layout.getDesiredWidth(button.getText(), button.getPaint()));
                minButtonWidth = Math.max(minButtonWidth,
                        textWidth + button.getCompoundPaddingLeft() + button.getCompoundPaddingRight());
            }
            int needed = minButtonWidth * getChildCount() + gap * (getChildCount() - 1);
            boolean stacked = needed > MeasureSpec.getSize(widthMeasureSpec);
            setOrientation(stacked ? VERTICAL : HORIZONTAL);
            for (int i = 0; i < getChildCount(); i++) {
                var params = (LinearLayout.LayoutParams) getChildAt(i).getLayoutParams();
                params.width = stacked ? LayoutParams.MATCH_PARENT : 0;
                params.height = stacked ? LayoutParams.WRAP_CONTENT : LayoutParams.MATCH_PARENT;
                params.weight = stacked ? 0 : 1;
                params.setMarginStart(!stacked && i > 0 ? gap : 0);
                params.resolveLayoutDirection(getLayoutDirection());
                params.topMargin = stacked && i > 0 ? gap : 0;
            }
            super.onMeasure(widthMeasureSpec, heightMeasureSpec);
        }
    }

    public LinearLayout page(String title) {
        return page(title, true);
    }

    LinearLayout page(String title, boolean showBar) {
        return page(title, showBar, false);
    }

    public LinearLayout centeredPage(String title) {
        return page(title, true, true);
    }

    private LinearLayout page(String title, boolean showBar, boolean centerTitle) {
        root = column();
        root.setBackgroundColor(background());
        root.setOnApplyWindowInsetsListener((view, insets) -> {
            if (Build.VERSION.SDK_INT >= 30) {
                var safe = insets.getInsets(android.view.WindowInsets.Type.systemBars()
                        | android.view.WindowInsets.Type.displayCutout() | android.view.WindowInsets.Type.ime());
                view.setPadding(safe.left, safe.top, safe.right, safe.bottom);
            } else {
                view.setPadding(insets.getSystemWindowInsetLeft(), insets.getSystemWindowInsetTop(),
                        insets.getSystemWindowInsetRight(), insets.getSystemWindowInsetBottom());
            }
            return insets;
        });
        if (Build.VERSION.SDK_INT >= 30) app.getWindow().setDecorFitsSystemWindows(false);
        int systemUi = View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION;
        systemUi |= dark() ? 0 : View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
        if (!dark() && Build.VERSION.SDK_INT >= 26) systemUi |= View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
        app.getWindow().getDecorView().setSystemUiVisibility(systemUi);
        app.getWindow().setStatusBarColor(background());
        app.getWindow().setNavigationBarColor(background());
        app.setContentView(root);
        root.requestApplyInsets();

        bar = row();
        bar.setMinimumHeight(dp(56));
        bar.setPaddingRelative(dp(app.isHome() ? 16 : 4), 0, dp(4), 0);
        if (!app.isHome()) bar.addView(iconButton(Icon.ARROW_BACK, "Back", app::onBackPressed));
        var heading = heading(title, 22);
        heading.setEllipsize(TextUtils.TruncateAt.END);
        androidx.core.view.ViewCompat.setAccessibilityHeading(heading, true);
        if (centerTitle) {
            var toolbar = new FrameLayout(app);
            heading.setGravity(Gravity.CENTER);
            heading.setMaxLines(2);
            var titleLayout = new FrameLayout.LayoutParams(-1, -2, Gravity.CENTER);
            titleLayout.setMargins(dp(52), 0, dp(52), 0);
            toolbar.addView(heading, titleLayout);
            weight(bar, new android.widget.Space(app));
            toolbar.addView(bar, new FrameLayout.LayoutParams(-1, -2, Gravity.CENTER_VERTICAL));
            root.addView(toolbar, new LinearLayout.LayoutParams(-1, -2));
        } else {
            heading.setMaxLines(1);
            weight(bar, heading);
            if (showBar) root.addView(bar, new LinearLayout.LayoutParams(-1, -2));
        }

        var scroll = new ScrollView(app);
        scroll.setFillViewport(true);
        scroll.setVerticalScrollBarEnabled(true);
        body = new PageBody(720, 16);
        body.setPadding(0, dp(8), 0, dp(18));
        scroll.addView(body, new FrameLayout.LayoutParams(-1, -2));
        content = new FrameLayout(app);
        content.addView(scroll, new FrameLayout.LayoutParams(-1, -1));
        root.addView(content, new LinearLayout.LayoutParams(-1, 0, 1));
        return body;
    }

    public boolean isCurrent(View view) {
        return root != null && view.getRootView() == root.getRootView();
    }

    public void action(Icon icon, String label, Runnable onClick) {
        bar.addView(iconButton(icon, label, onClick));
    }

    public void action(String label, Runnable onClick) {
        bar.addView(textButton(label, onClick));
    }

    public void themeAction() {
        action(dark() ? Icon.LIGHT_MODE_OUTLINED : Icon.DARK_MODE_OUTLINED,
                dark() ? "Switch to light mode" : "Switch to dark mode", app::toggleTheme);
    }

    public void screenColor(int color) {
        root.setBackgroundColor(color);
        app.getWindow().setStatusBarColor(color);
        app.getWindow().setNavigationBarColor(color);
        app.getWindow().getDecorView().setSystemUiVisibility(
                app.getWindow().getDecorView().getSystemUiVisibility() | View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
    }

    public void footer(View action) {
        var footer = new PageBody(body.maxWidth, body.gutter);
        footer.setPadding(0, dp(8), 0, dp(12));
        footer.addView(action, new LinearLayout.LayoutParams(-1, -2));
        root.addView(footer);
    }

    public void floatingAction(Button button) {
        var params = new FrameLayout.LayoutParams(-2, dp(56), Gravity.BOTTOM | Gravity.END);
        params.setMargins(dp(16), dp(16), dp(16), dp(16));
        button.setElevation(dp(2));
        content.addView(button, params);
    }

    public void photoBackground(int resource, int overlay) {
        var photo = new ImageView(app);
        photo.setImageResource(resource);
        photo.setScaleType(ImageView.ScaleType.CENTER_CROP);
        photo.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        content.addView(photo, 0, new FrameLayout.LayoutParams(-1, -1));
        var scrim = new View(app);
        scrim.setBackgroundColor(overlay);
        content.addView(scrim, 1, new FrameLayout.LayoutParams(-1, -1));
    }

    public void navigation(int active, IntConsumer click) {
        String[] labels = {"Dashboard", "Focus", "Profile"};
        Icon[] filled = {Icon.DASHBOARD, Icon.TIMER, Icon.PERSON};
        Icon[] outlined = {Icon.DASHBOARD_OUTLINED, Icon.TIMER_OUTLINED, Icon.PERSON_OUTLINE};
        var row = row();
        row.setBackgroundColor(dark() ? highSurface() : 0xffeaf2e8);
        for (int i = 0; i < labels.length; i++) {
            int index = i;
            boolean current = i == active;
            var item = column();
            item.setGravity(Gravity.TOP | Gravity.CENTER_HORIZONTAL);
            item.setMinimumHeight(dp(70));
            item.setPadding(0, dp(10), 0, dp(8));
            item.setBackground(ripple(Color.TRANSPARENT, 0));
            item.setContentDescription(labels[i]);
            item.setFocusable(true);
            item.setSelected(current);
            item.setOnClickListener(view -> click.accept(index));
            var glyph = icon(current ? filled[i] : outlined[i], 24, current ? onSelected() : muted());
            glyph.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 24);
            if (current) glyph.setBackground(shape(selected(), 16));
            item.addView(glyph, new LinearLayout.LayoutParams(dp(64), dp(32)));
            var label = new TextView(app) {
                @Override protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
                    fitText(this, 12, getText(), MeasureSpec.getSize(widthMeasureSpec));
                    super.onMeasure(widthMeasureSpec, heightMeasureSpec);
                }
            };
            label.setText(labels[i]);
            label.setTextColor(ink());
            label.setIncludeFontPadding(false);
            label.setSingleLine(true);
            label.setGravity(Gravity.CENTER);
            label.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            if (current) label.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
            label.setPadding(0, dp(4), 0, 0);
            item.addView(label);
            row.addView(item, new LinearLayout.LayoutParams(0, -1, 1));
        }
        root.addView(row);
    }

    public TextView text(CharSequence value, int size) {
        var text = new TextView(app);
        text.setText(value);
        text.setTextColor(ink());
        text.setTextSize(size);
        text.setIncludeFontPadding(false);
        return text;
    }

    public TextView detail(CharSequence value) {
        var text = text(value, 14);
        text.setTextColor(muted());
        return text;
    }

    public TextView heading(CharSequence value, int size) {
        var text = text(value, size);
        text.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        text.setPadding(0, dp(5), 0, dp(5));
        return text;
    }

    public Button button(String label, Runnable click) {
        var button = new Button(app);
        button.setAllCaps(false);
        button.setMinWidth(0);
        button.setMinimumWidth(0);
        button.setMinHeight(dp(48));
        button.setMinimumHeight(dp(48));
        button.setText(label);
        button.setTextSize(14);
        button.setLetterSpacing(0.01f);
        button.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        button.setPadding(dp(12), dp(8), dp(12), dp(8));
        button.setStateListAnimator(null);
        button.setOnClickListener(view -> click.run());
        styleButton(button, highSurface(), ink(), 12);
        return button;
    }

    public void styleButton(Button button, int fill, int foreground, int radius) {
        int[][] states = {{-android.R.attr.state_enabled}, {}};
        button.setTextColor(new ColorStateList(states, new int[]{dark() ? 0xff777482 : 0xff787e76, foreground}));
        var background = new StateListDrawable();
        background.addState(states[0], shape(fill, radius));
        background.addState(states[1], ripple(fill, radius));
        button.setBackgroundTintList(null);
        button.setBackground(background);
    }

    public Button textButton(String label, Runnable click) {
        var button = button(label, click);
        styleButton(button, Color.TRANSPARENT, accent(), 24);
        return button;
    }

    public Button primary(String label, Runnable click) {
        var button = button(label, click);
        styleButton(button, accent(), onAccent(), 12);
        return button;
    }

    public Button peachButton(String label, Runnable click) {
        var button = button(label, click);
        styleButton(button, peach(), peachInk(), 12);
        return button;
    }

    public LinearLayout tile(Icon icon, String title, String subtitle, Icon trailing, Runnable onClick) {
        var tile = row();
        tile.setPadding(dp(4), dp(10), dp(4), dp(10));
        tile.setMinimumHeight(dp(54));
        if (icon != null) tile.addView(icon(icon, 24, muted()),
                new LinearLayout.LayoutParams(dp(36), dp(32)));
        var copy = column();
        copy.setPadding(dp(icon == null ? 4 : 10), 0, dp(8), 0);
        copy.addView(text(title, 16));
        if (subtitle != null && !subtitle.isBlank()) {
            gap(copy, 4);
            copy.addView(detail(subtitle));
        }
        weight(tile, copy);
        if (trailing != null) tile.addView(icon(trailing, 22, muted()),
                new LinearLayout.LayoutParams(dp(26), dp(30)));
        if (onClick != null) {
            tile.setBackground(ripple(Color.TRANSPARENT, 12));
            tile.setFocusable(true);
            tile.setOnClickListener(view -> onClick.run());
        }
        return tile;
    }

    public LinearLayout card(LinearLayout parent) {
        var card = column();
        card.setBackground(outlineShape(surface(), 16, faintOutline(), 1));
        card.setPadding(dp(14), dp(12), dp(14), dp(12));
        var params = new LinearLayout.LayoutParams(-1, -2);
        params.bottomMargin = dp(10);
        parent.addView(card, params);
        return card;
    }

    public EditText edit(String hint, String value, int input) {
        var field = new EditText(app);
        field.setHint(hint);
        field.setText(value);
        field.setInputType(input);
        if ((input & InputType.TYPE_TEXT_FLAG_MULTI_LINE) == 0) field.setSingleLine(true);
        var background = new StateListDrawable();
        background.addState(new int[] {android.R.attr.state_focused}, outlineShape(surface(), 12, accent(), 2));
        background.addState(new int[0], outlineShape(surface(), 12, faintOutline(), 1));
        field.setBackground(background);
        field.setTextColor(ink());
        field.setHintTextColor(muted());
        field.setPadding(dp(16), dp(12), dp(16), dp(12));
        field.setMinHeight(dp(52));
        field.setTextSize(16);
        return field;
    }

    public EditText field(LinearLayout parent, String label, String value, int input) {
        var name = detail(label);
        name.setPadding(dp(2), dp(12), 0, dp(6));
        var field = edit(label, value, input);
        field.setId(View.generateViewId());
        name.setLabelFor(field.getId());
        parent.addView(name);
        parent.addView(field);
        return field;
    }

    public Switch toggle(String label, boolean checked) {
        var toggle = new Switch(app);
        toggle.setMinHeight(dp(52));
        toggle.setText(label);
        toggle.setTextSize(16);
        toggle.setTextColor(ink());
        int[][] states = {{android.R.attr.state_checked}, {}};
        toggle.setThumbTintList(new ColorStateList(states, new int[]{onAccent(), outline()}));
        toggle.setTrackTintList(new ColorStateList(states, new int[]{accent(), highestSurface()}));
        toggle.setChecked(checked);
        return toggle;
    }

    public void choose(String title, String[] options, int checked, IntConsumer select) {
        new AlertDialog.Builder(app).setTitle(title)
                .setSingleChoiceItems(options, checked, (dialog, choice) -> {
                    dialog.dismiss();
                    select.accept(choice);
                }).setNegativeButton("Cancel", null).show();
    }

    public void confirm(String title, String detail, String positive, Runnable confirmed) {
        new AlertDialog.Builder(app).setTitle(title).setMessage(detail)
                .setNegativeButton("Cancel", null).setPositiveButton(positive, (d, w) -> confirmed.run()).show();
    }

    public void date(LocalDate initial, LocalDate min, LocalDate max, Consumer<LocalDate> select) {
        var dialog = new DatePickerDialog(app, (view, y, m, d) -> select.accept(LocalDate.of(y, m + 1, d)),
                initial.getYear(), initial.getMonthValue() - 1, initial.getDayOfMonth());
        if (min != null) dialog.getDatePicker().setMinDate(com.habittracker.app.domain.HabitActions.millis(min));
        if (max != null) dialog.getDatePicker().setMaxDate(com.habittracker.app.domain.HabitActions.millis(max));
        dialog.show();
    }

    public static String dateLabel(LocalDate day) {
        return day.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM));
    }

    public static int number(EditText field, int minimum) {
        try {
            int value = Integer.parseInt(field.getText().toString().trim());
            if (value >= minimum) return value;
        } catch (NumberFormatException ignored) { }
        field.setError("Enter a number of at least " + minimum);
        throw new IllegalArgumentException("Check the highlighted field");
    }

    public void toast(String message) { Toast.makeText(app, message, Toast.LENGTH_SHORT).show(); }
}
