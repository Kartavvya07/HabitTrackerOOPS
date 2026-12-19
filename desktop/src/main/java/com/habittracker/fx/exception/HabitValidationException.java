package com.habittracker.fx.exception;

/** Raised when habit, schedule, progress, or backup data fails validation. */
public class HabitValidationException extends HabitTrackerException {
    public HabitValidationException(String message) {
        super(message);
    }

    public HabitValidationException(String message, Throwable cause) {
        super(message, cause);
    }
}
