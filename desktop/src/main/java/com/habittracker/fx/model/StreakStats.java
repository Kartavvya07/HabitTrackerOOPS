package com.habittracker.fx.model;

/** Immutable streak statistics returned by StreakService. */
public record StreakStats(int currentStreak, int bestStreak, int completedDays) {}
