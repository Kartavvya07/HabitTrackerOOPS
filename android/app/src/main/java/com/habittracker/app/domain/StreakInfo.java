package com.habittracker.app.domain;

public final class StreakInfo {
    public final int currentStreak;
    public final int bestStreak;
    public final double completionRate;
    public final int totalCompleted;
    public final int totalScheduled;

    public StreakInfo(
            int currentStreak,
            int bestStreak,
            double completionRate,
            int totalCompleted,
            int totalScheduled) {
        this.currentStreak = currentStreak;
        this.bestStreak = bestStreak;
        this.completionRate = completionRate;
        this.totalCompleted = totalCompleted;
        this.totalScheduled = totalScheduled;
    }

    public static StreakInfo empty() {
        return new StreakInfo(0, 0, 0.0, 0, 0);
    }
}
