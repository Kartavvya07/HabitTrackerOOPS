package com.habittracker.fx;

import com.habittracker.fx.data.BackupService;
import com.habittracker.fx.data.JdbcHabitStore;
import com.habittracker.fx.data.LocalJsonHabitStore;
import com.habittracker.fx.data.SettingsStore;
import com.habittracker.fx.data.StreakService;
import com.habittracker.fx.exception.HabitNotFoundException;
import com.habittracker.fx.exception.HabitValidationException;
import com.habittracker.fx.model.FocusPreset;
import com.habittracker.fx.model.FocusSession;
import com.habittracker.fx.model.Habit;
import com.habittracker.fx.model.HabitLog;
import com.habittracker.fx.model.HabitSchedule;
import com.habittracker.fx.model.StreakStats;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class DesktopCoreTest {

    @Test
    void localStoreCrudAndReload(@TempDir Path dir) throws Exception {
        Path file = dir.resolve("habits.json");
        LocalJsonHabitStore store = new LocalJsonHabitStore(file);
        LocalDate today = LocalDate.now();
        long now = System.currentTimeMillis();

        Habit h = new Habit("h1", "Read Books", "20 pages", "book", "blue",
                "daily", "numeric", 20, now, now, false, "09:00", true);
        HabitSchedule s = new HabitSchedule("s1", "h1", "daily", 1, 1, 0, today.minusDays(5).toEpochDay(), null);
        store.saveHabit(h, s, false);

        HabitLog log = new HabitLog("l1", "h1", StreakService.epochMillis(today), "completed", 20, false,
                today.toEpochDay(), now);
        store.upsertLog(log);
        store.saveFocusPreset(new FocusPreset("p1", "Pomodoro", 25, 5, true, false, true));
        store.saveFocusSession(new FocusSession("f1", "Pomodoro", "Read Books", 1500, now));

        // Reload from disk to verify persistence.
        LocalJsonHabitStore reloaded = new LocalJsonHabitStore(file);
        assertEquals(1, reloaded.getActiveHabits().size());
        assertEquals("Read Books", reloaded.getHabit("h1").title);
        assertEquals(20, reloaded.getLogForHabitAndDate("h1", today).currentValue);
        assertEquals(1, reloaded.getFocusPresets().size());
        assertEquals(1, reloaded.getFocusSessions().size());

        reloaded.archiveHabit("h1");
        assertTrue(reloaded.getActiveHabits().isEmpty());
        assertEquals(1, reloaded.getArchivedHabits().size());

        reloaded.restoreHabit("h1");
        assertEquals(1, reloaded.getActiveHabits().size());

        reloaded.deleteHabit("h1");
        assertTrue(reloaded.getAllHabits().isEmpty());
        assertTrue(reloaded.getAllLogs().isEmpty());
    }

    @Test
    void validationAndNotFoundCustomExceptions(@TempDir Path dir) throws Exception {
        LocalJsonHabitStore store = new LocalJsonHabitStore(dir.resolve("habits.json"));
        long now = System.currentTimeMillis();
        Habit emptyName = new Habit("bad", "   ", "", "check", "green", "daily", "boolean", 1, now, now, false, null, false);
        assertThrows(HabitValidationException.class, () -> store.saveHabit(emptyName, null, false));
        assertThrows(HabitNotFoundException.class, () -> store.archiveHabit("missing-id"));
        assertThrows(HabitValidationException.class, () -> new JdbcHabitStore("http://bad-url", "u", "p"));
    }

    @Test
    void streakCalculationRespectsVacationMode() {
        LocalDate start = LocalDate.of(2026, 12, 1);
        Habit h = new Habit("h1", "Run", "", "directions_run", "green",
                "daily", "boolean", 1, StreakService.epochMillis(start),
                StreakService.epochMillis(start), false, null, false);
        h.startDateEpochDay = start.toEpochDay();
        HabitSchedule s = StreakService.fallbackSchedule(h);

        List<HabitLog> logs = List.of(
                new HabitLog("l1", "h1", StreakService.epochMillis(start), "completed", 1, false, start.toEpochDay(), 1L),
                new HabitLog("l3", "h1", StreakService.epochMillis(start.plusDays(2)), "completed", 1, false, start.plusDays(2).toEpochDay(), 3L)
        );

        StreakStats normal = StreakService.calculate(h, logs, List.of(s), start.plusDays(2), false);
        assertEquals(1, normal.currentStreak());
        assertEquals(1, normal.bestStreak());
        assertEquals(2, normal.completedDays());

        StreakStats vacation = StreakService.calculate(h, logs, List.of(s), start.plusDays(2), true);
        assertEquals(2, vacation.currentStreak());
        assertEquals(2, vacation.bestStreak());
    }

    @Test
    void backupRoundTripAndValidation(@TempDir Path dir) throws Exception {
        LocalJsonHabitStore source = new LocalJsonHabitStore(dir.resolve("src.json"));
        SettingsStore settings = new SettingsStore();
        LocalDate today = LocalDate.now();
        long now = System.currentTimeMillis();

        source.saveHabit(new Habit("h1", "Code JavaFX", "", "code", "indigo",
                "daily", "boolean", 1, now, now, false, null, false), null, false);
        source.upsertLog(new HabitLog("l1", "h1", StreakService.epochMillis(today), "completed", 1, false,
                today.toEpochDay(), now));

        String json = BackupService.exportJson(source, settings);
        LocalJsonHabitStore dest = new LocalJsonHabitStore(dir.resolve("dest.json"));
        assertEquals(1, BackupService.importJson(json, dest, settings));
        assertEquals("Code JavaFX", dest.getHabit("h1").title);

        assertThrows(HabitValidationException.class, () -> BackupService.importJson("{bad", dest, settings));
        assertThrows(HabitValidationException.class, () -> BackupService.importJson("{\"version\":99}", dest, settings));
    }
}
