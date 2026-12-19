package com.habittracker.app.domain;

/** User-defined exception for invalid habit, schedule, progress, or backup inputs. */
public class HabitValidationException extends IllegalArgumentException {

    public HabitValidationException(String message) {
        super(message);
    }

    public HabitValidationException(String message, Throwable cause) {
        super(message, cause);
    }
}
