package com.habittracker.app.domain;

public final class DailyCompletionStats {
    public final long dateMillis;
    public final int totalHabits;
    public final int completedHabits;
    public final double completionPercentage;
    public final boolean isFullyCompleted;

    public DailyCompletionStats(
            long dateMillis,
            int totalHabits,
            int completedHabits,
            double completionPercentage,
            boolean isFullyCompleted) {
        this.dateMillis = dateMillis;
        this.totalHabits = totalHabits;
        this.completedHabits = completedHabits;
        this.completionPercentage = completionPercentage;
        this.isFullyCompleted = isFullyCompleted;
    }
}
