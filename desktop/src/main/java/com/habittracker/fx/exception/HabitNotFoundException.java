package com.habittracker.fx.exception;

/** Raised when a requested habit or schedule record does not exist. */
public class HabitNotFoundException extends HabitTrackerException {
    public HabitNotFoundException(String habitId) {
        super("Habit not found: " + habitId);
    }
}
