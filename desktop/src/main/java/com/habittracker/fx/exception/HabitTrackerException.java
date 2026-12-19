package com.habittracker.fx.exception;

/** Base user-defined exception for Habit Tracker domain and persistence errors. */
public class HabitTrackerException extends Exception {
    public HabitTrackerException(String message) {
        super(message);
    }

    public HabitTrackerException(String message, Throwable cause) {
        super(message, cause);
    }
}
