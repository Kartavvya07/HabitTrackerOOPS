# Habit Tracker

An offline-first Android habit tracker built with Java 17 and native Android views. Track check-ins, avoid habits, measurements, and timed habits. Set flexible schedules, edit past progress, review streaks and history, and run Pomodoro sessions.

## Build and test

Set `ANDROID_HOME` to an Android SDK with platform 36 installed. Open the `android/` directory in Android Studio, or build from the command line with JDK 17.

```sh
cd android
./gradlew :app:testDebugUnitTest
./gradlew :app:assembleDebug
```

The APK is at `android/app/build/outputs/apk/debug/app-debug.apk`. The app supports Android 7.0 (API 24) and later. Use a matching signing key when installing over an existing release.

## Data and Android integrations

The app keeps the existing `com.habittracker.app` package, Room database, schema migrations, and settings. The one-time importer still reads older Drift installations. Settings provides JSON backup and merge, vacation mode, and optional MySQL sync. Reminders, alarm sounds, notification actions, and the four home-screen widgets use the existing Android components.

The Java UI lives under `android/app/src/main/java/com/habittracker/app/ui/`. The optional MySQL service and its SQL schema live in `database/mysql/`.

## JavaFX Desktop App (MySQL 8 JDBC)

A matching desktop GUI built with Java 21, JavaFX 21, and direct MySQL 8 JDBC lives under `desktop/` (with an automatic offline JSON store fallback when MySQL is not running).

```powershell
.\android\gradlew.bat -p desktop test
.\android\gradlew.bat -p desktop run
```

The Java CLI helper tools converted from earlier PowerShell/Python scripts live under `tools/github/` and `database/mysql/` (`StartServer.java`, `ExportRoom.java`).
