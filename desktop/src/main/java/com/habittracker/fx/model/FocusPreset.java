package com.habittracker.fx.model;

/** Saved Pomodoro timer preset mirroring the 'focus_presets' table. */
public record FocusPreset(
        String id,
        String mode,
        int minutes,
        int rest,
        boolean longRest,
        boolean autoNext,
        boolean fullOnly
) {}
