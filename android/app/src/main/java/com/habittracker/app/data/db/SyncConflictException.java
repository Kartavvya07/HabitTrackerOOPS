package com.habittracker.app.data.db;

/** User-defined checked exception raised when local and remote database histories diverge. */
public class SyncConflictException extends Exception {

    public SyncConflictException(String message) {
        super(message);
    }

    public SyncConflictException(String message, Throwable cause) {
        super(message, cause);
    }
}
