package com.habittracker.fx.ui;

import com.habittracker.fx.HabitTrackerApp;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.Tooltip;
import javafx.scene.image.Image;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;

import java.io.InputStream;
import java.util.Map;

/** Exact light/dark color tokens and component builders matching Android Ui.java. */
public final class Theme {
    private static final Map<String, String> HABIT_COLORS = Map.of(
            "blue", "#2563EB",
            "green", "#10B981",
            "purple", "#8B5CF6",
            "orange", "#F59E0B",
            "red", "#EF4444",
            "teal", "#14B8A6",
            "pink", "#EC4899",
            "indigo", "#6366F1"
    );

    private final HabitTrackerApp app;
    private String iconFontFamily = "System";

    public Theme(HabitTrackerApp app) {
        this.app = app;
        try (InputStream in = Theme.class.getResourceAsStream("/fonts/material_icons.otf")) {
            if (in != null) {
                Font loaded = Font.loadFont(in, 20);
                if (loaded != null) iconFontFamily = loaded.getFamily();
            }
        } catch (Exception ignored) {
            // Fall back cleanly if font resource is unavailable.
        }
    }

    public boolean dark() { return app.settings().isDarkMode(); }
    public String background() { return dark() ? "#12131A" : "#FAF8F2"; }
    public String surface() { return dark() ? "#1B1C26" : "#F4F1E9"; }
    public String highSurface() { return dark() ? "#272938" : "#F0ECE5"; }
    public String highestSurface() { return dark() ? "#35343A" : "#DEE4DF"; }
    public String dayUnselected() { return dark() ? "#272938" : "#F5EEE3"; }
    public String ink() { return dark() ? "#E5E1E9" : "#171D1A"; }
    public String muted() { return dark() ? "#C8C5D0" : "#404944"; }
    public String accent() { return dark() ? "#C3C0FF" : "#1B6B51"; }
    public String onAccent() { return dark() ? "#2B2A60" : "#FFFFFF"; }
    public String selected() { return dark() ? "#424078" : "#DCEDE0"; }
    public String onSelected() { return dark() ? "#E2DFFF" : "#203E30"; }
    public String faintOutline() { return dark() ? "#47464F" : "#BFC9C2"; }
    public String peach() { return "#F4C391"; }
    public String peachInk() { return "#203B39"; }

    public Color color(String hex) { return Color.web(hex); }

    public String habitHex(String name) {
        return HABIT_COLORS.getOrDefault(name == null ? "green" : name, "#10B981");
    }

    public String iconFontFamily() { return iconFontFamily; }

    public Label icon(IconGlyph glyph, double size, String colorHex) {
        Label label = new Label(glyph.glyph);
        label.setStyle("-fx-font-family: '" + iconFontFamily + "'; -fx-font-size: " + size
                + "px; -fx-text-fill: " + colorHex + ";");
        return label;
    }

    public Label heading(String text, double size) {
        Label label = new Label(text);
        label.setWrapText(true);
        label.setStyle("-fx-font-family: 'Segoe UI', 'System'; -fx-font-weight: bold; -fx-font-size: "
                + size + "px; -fx-text-fill: " + ink() + ";");
        return label;
    }

    public Label body(String text, double size) {
        Label label = new Label(text);
        label.setWrapText(true);
        label.setStyle("-fx-font-family: 'Segoe UI', 'System'; -fx-font-size: "
                + size + "px; -fx-text-fill: " + ink() + ";");
        return label;
    }

    public Label muted(String text, double size) {
        Label label = new Label(text);
        label.setWrapText(true);
        label.setStyle("-fx-font-family: 'Segoe UI', 'System'; -fx-font-size: "
                + size + "px; -fx-text-fill: " + muted() + ";");
        return label;
    }

    public Button button(String text, String fill, String textColor, double radius, Runnable action) {
        Button b = new Button(text);
        b.setCursor(Cursor.HAND);
        styleButton(b, fill, textColor, radius);
        if (action != null) b.setOnAction(e -> action.run());
        return b;
    }

    public void styleButton(Button b, String fill, String textColor, double radius) {
        b.setStyle("-fx-background-color: " + fill + "; -fx-text-fill: " + textColor
                + "; -fx-background-radius: " + radius + "; -fx-border-radius: " + radius
                + "; -fx-font-family: 'Segoe UI', 'System'; -fx-font-weight: 600; -fx-font-size: 14px;"
                + " -fx-padding: 9 16 9 16;");
    }

    public Button primary(String text, Runnable action) {
        return button(text, accent(), onAccent(), 22, action);
    }

    public Button peachButton(String text, Runnable action) {
        return button(text, peach(), peachInk(), 16, action);
    }

    public Button textButton(String text, Runnable action) {
        return button(text, "transparent", accent(), 14, action);
    }

    public Button iconButton(IconGlyph glyph, String tooltip, Runnable action) {
        Button b = new Button(glyph.glyph);
        b.setCursor(Cursor.HAND);
        b.setMinSize(40, 40);
        b.setStyle("-fx-background-color: transparent; -fx-background-radius: 20;"
                + " -fx-font-family: '" + iconFontFamily + "'; -fx-font-size: 20px;"
                + " -fx-text-fill: " + accent() + "; -fx-padding: 4;");
        b.setTooltip(new Tooltip(tooltip));
        if (action != null) b.setOnAction(e -> action.run());
        return b;
    }

    public VBox card(double radius, double padding) {
        VBox box = new VBox(8);
        box.setPadding(new Insets(padding));
        box.setStyle("-fx-background-color: " + surface()
                + "; -fx-background-radius: " + radius
                + "; -fx-border-color: " + faintOutline()
                + "; -fx-border-radius: " + radius + "; -fx-border-width: 1;");
        return box;
    }

    public HBox tile(IconGlyph leading, String title, String subtitle, IconGlyph trailing, Runnable action) {
        HBox row = new HBox(12);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setPadding(new Insets(12, 14, 12, 14));
        if (leading != null) {
            row.getChildren().add(icon(leading, 22, accent()));
        }
        VBox text = new VBox(2);
        text.getChildren().add(body(title, 15));
        if (subtitle != null && !subtitle.isBlank()) {
            text.getChildren().add(muted(subtitle, 12.5));
        }
        HBox.setHgrow(text, Priority.ALWAYS);
        row.getChildren().add(text);
        if (trailing != null) {
            row.getChildren().add(icon(trailing, 20, muted()));
        }
        if (action != null) {
            row.setCursor(Cursor.HAND);
            row.setOnMouseClicked(e -> action.run());
            row.setOnMouseEntered(e -> row.setStyle("-fx-background-color: " + highSurface() + "; -fx-background-radius: 12;"));
            row.setOnMouseExited(e -> row.setStyle("-fx-background-color: transparent;"));
        }
        return row;
    }

    public Region spacer() {
        Region r = new Region();
        HBox.setHgrow(r, Priority.ALWAYS);
        return r;
    }

    public boolean confirm(String title, String message, String confirmLabel) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION, message, ButtonType.CANCEL,
                new ButtonType(confirmLabel));
        alert.setTitle(title);
        alert.setHeaderText(null);
        return alert.showAndWait().filter(b -> b.getText().equals(confirmLabel)).isPresent();
    }

    public void info(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION, message, ButtonType.OK);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.showAndWait();
    }

    public void error(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR, message, ButtonType.OK);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.showAndWait();
    }

    public Image loadImage(String resourcePath) {
        try (InputStream in = Theme.class.getResourceAsStream(resourcePath)) {
            return in == null ? null : new Image(in);
        } catch (Exception ignored) {
            return null;
        }
    }
}
