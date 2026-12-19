package com.habittracker.fx.exception;

/** Raised when JDBC storage or database sync encounters a failure or conflict. */
public class SyncConflictException extends HabitTrackerException {
    public SyncConflictException(String message) {
        super(message);
    }

    public SyncConflictException(String message, Throwable cause) {
        super(message, cause);
    }
}
