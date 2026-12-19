package com.habittracker.fx.model;

/** Completed Pomodoro focus session mirroring the 'focus_sessions' table. */
public record FocusSession(
        String id,
        String mode,
        String label,
        int seconds,
        long endedMillis
) {}
