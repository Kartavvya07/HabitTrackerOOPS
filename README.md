# Habit Tracker

A local-first, offline Android Habit Tracker application with a **Flutter/Dart UI** and a **native Java 17 Android backend** (Room SQLite, AlarmManager reminders, AppWidgetProvider, and JSON backup/restore) connected via `MethodChannel` and `EventChannel`.

---

## Architecture

- **Flutter / Dart (`lib/`)**: Material 3 screens, widgets, theme, GoRouter routing, Riverpod providers, and thin repository/service wrappers (`BackendChannel`, `ChannelHabitRepository`, `ChannelVacationModeRepository`, `ChannelNotificationService`).
- **Native Java 17 (`android/app/src/main/java/com/habittracker/app/`)**:
  - `data/db/`: Room entities (`HabitEntity`, `HabitLogEntity`), DAOs (`HabitDao`, `HabitLogDao`), `AppDatabase`, `HabitRepository`, `SettingsRepository`, and one-time idempotent `LegacyDriftImporter` (migrates legacy `habit_tracker.sqlite` seconds-based timestamps and `SharedPreferencesAsync` settings).
  - `domain/`: Pure-Java `StreakCalculator`, `DailyCompletionCalculator`, `HabitProgressEvaluator`, and `BackupManager` (versioned JSON export/import).
  - `reminders/`: `ReminderScheduler` (`AlarmManager` with `canScheduleExactAlarms()` + inexact fallback, `NotificationCompat` channel & actions), `ReminderReceiver`, `NotificationActionReceiver` (`Mark Complete`, `Snooze 15m`), and `BootCompletedReceiver` (`BOOT_COMPLETED`, `MY_PACKAGE_REPLACED`).
  - `widget/`: `HabitWidgetProvider` (`AppWidgetProvider` reading today's active habits and completion from Room, refreshing automatically on data changes).
  - `bridge/`: `HabitChannelHandler` (`com.habittracker.app/backend` `MethodChannel` + `com.habittracker.app/events/changes` `EventChannel`) and `ModelMapper`.

```mermaid
graph TD
    UI["Flutter UI (Screens, Widgets, Theme, GoRouter)"]
    Riverpod["Riverpod Providers & Thin Channel Wrappers"]
    Bridge["MethodChannel & EventChannel (HabitChannelHandler)"]
    Domain["Java Domain (StreakCalculator, DailyCompletionCalculator, HabitProgressEvaluator, BackupManager)"]
    Reminders["Java Reminders (ReminderScheduler, Receivers)"]
    Widget["Android Home-Screen Widget (HabitWidgetProvider)"]
    Room["Room SQLite (AppDatabase, HabitDao, HabitLogDao)"]

    UI --> Riverpod
    Riverpod --> Bridge
    Bridge --> Domain
    Bridge --> Reminders
    Domain --> Room
    Reminders --> Room
    Widget --> Room
```

---

## Getting Started

### Prerequisites
- Flutter SDK (`>=3.19.0`)
- Android SDK (API 36) & Java JDK 17+

### Running & Testing

1. **Install Flutter dependencies:**
   ```bash
   flutter pub get
   ```
2. **Run Dart analyzer & widget/provider tests:**
   ```bash
   flutter analyze
   flutter test --no-pub -j 1
   ```
3. **Run native Java JUnit / Robolectric tests:**
   ```bash
   cd android
   ./gradlew :app:testDebugUnitTest
   ```
4. **Build debug APK:**
   ```bash
   flutter build apk --debug
   ```
