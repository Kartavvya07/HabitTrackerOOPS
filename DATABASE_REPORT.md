# Habit Tracker database report

**Scope.** This report describes the Android Java app, the JavaFX desktop client, and the MySQL 8 JDBC persistence implementation in the repository at the time of writing. It is intended as a developer and project overview.

## Summary

### MySQL on a laptop and offline Android use

The app pairs one private MySQL database with a phone through a Java 21 HTTP API. Room stores the working copy for offline use. The API binds to laptop loopback port 8787 and MySQL listens on loopback port 3308. Each database and key belongs to one person. Anyone with the key can read and replace that person's data.

On this laptop, MySQL 8.4.8 is extracted under `%LOCALAPPDATA%\HabitTrackerServer\mysql-8.4.8-winx64`. On a fresh Windows machine, put the official MySQL ZIP distribution there and install JDK 21. From the repository root, start both processes after a restart, then use a USB debugging connection and display the pairing key privately.

```powershell
java database/mysql/StartServer.java
adb reverse tcp:8787 tcp:8787
java database/mysql/StartServer.java --show-key
```

Open **Settings → MySQL sync**, keep the USB address, enter the key and choose **Connect and sync**. The app uploads existing Room data to an empty server or restores server data onto an empty phone. Repeat the reverse command after reconnecting USB. For remote use, configure a trusted HTTPS reverse proxy forwarding to the API and enter its HTTPS origin on the phone. The proxy must preserve Authorization, If-Match and ETag and support PUT. Keep MySQL private.

The API synchronizes all five tables as one snapshot up to 16 MiB. It uses a transaction and checks the prior snapshot's ETag before replacing data. Run a single API process as the only writer. Changes trigger sync while the app is running. Reopening the app or tapping **Sync now** also checks for changes. An interrupted request retries while the app runs. Settings and the alarm sound files stay on the device.

When both copies differ from the last shared state, or initial pairing finds two different populated copies, the app pauses and preserves both. A server emptied while the phone still has data also pauses downloads. There is no automatic conflict merge. Disconnecting forgets the pairing and baseline. Preserve both databases before manually reconciling conflicting histories. Keep the credentials file private. `StartServer.java` stores credentials in `%LOCALAPPDATA%\HabitTrackerServer\credentials.properties` for new setups (existing installs that used PowerShell's `credentials.xml` should migrate those values into `credentials.properties`).

### Optional one-time SQL export

The Android app currently reads and writes Room. The [MySQL schema](database/mysql/schema.sql) and [one-time converter](database/mysql/ExportRoom.java) target a fresh MySQL 8.4 database for one installation. They preserve the five tables, including duplicate habit/day entries with distinct IDs. Android preferences and the audio files referenced by sound URIs stay on the device.

1. Obtain a consistent SQLite snapshot of `habit_tracker_room.db` using SQLite's backup facility. Copying just the main file while the app is running can omit recent changes in the write-ahead log. Keep snapshots and generated SQL outside the repository because both contain personal data.
2. From the repository root, run the following with JDK 21 and a new output filename (`sqlite3` is discovered from `SQLITE3`, `PATH`, or Android SDK platform-tools). The converter checks the Room version, columns and foreign keys, then writes the schema and data together.

   ```powershell
   java database/mysql/ExportRoom.java C:/private/habit_tracker_room.db C:/private/habits.sql
   ```

3. Create a fresh database using a MySQL account with permission to create databases and tables. The second PowerShell command uses Windows input redirection to run MySQL in batch mode.

   ```powershell
   mysql -u habit_admin -p -e "CREATE DATABASE habit_tracker CHARACTER SET utf8mb4"
   cmd.exe /c "mysql -u habit_admin -p habit_tracker < C:/private/habits.sql"
   ```

4. Confirm the client exits successfully and compare the five expected and imported counts. Check a historical date and a changed schedule against the source. MySQL commits table creation separately from the data transaction. After a failed import, use a new empty database for the retry.

The converter reads a snapshot once. Phone pairing handles ongoing synchronization directly and does not require this export.

### Current Android storage

The Android application uses SQLite through AndroidX Room. Room version 5 is the schema version, and the on-device database file is `habit_tracker_room.db`. DAOs contain parameterized SQL queries and Room generates the database access implementations. Schema snapshots are exported under `android/app/schemas/`.

The five Room tables are `habits`, `habit_logs`, `habit_schedules`, `focus_presets`, and `focus_sessions`. App settings live in Android `SharedPreferences` (`habit_tracker_settings`), outside the SQL database. The app also contains a one-time importer for data from an older Flutter/Drift SQLite database named `habit_tracker.sqlite`.

## Database engine and access

- **Engine:** SQLite, accessed with AndroidX Room.
- **Database file:** `habit_tracker_room.db` in the app's private Android storage.
- **Schema version:** 5.
- **SQL usage:** Room `@Query` methods and explicit SQL in versioned migrations. Room compiles DAO queries and validates the schema at build time.
- **Foreign keys:** logs and schedules reference `habits.id` with `ON DELETE CASCADE`. Foreign-key enforcement is enabled when the Room database opens.
- **Indexes:** logs have indexes on `(habit_id, target_date)` and `target_epoch_day`; schedules have an index on `(habit_id, effective_from_epoch_day)`.
- **Concurrency:** database writes use Room DAOs through the repository and the database write executor. Multi-row schedule updates and JSON imports use database transactions.

## Tables

### `habits`

One row per habit. The row holds identity and presentation fields (`id`, `title`, `description`, `icon`, `color`), tracking configuration (`frequency`, `habit_type`, `target_count`, `tracking_mode`, `custom_unit`, `amount_per_tap`, `has_daily_goal`), lifecycle fields (`created_at`, `updated_at`, `is_archived`, `start_date_epoch_day`), and reminder preferences (`reminder_time`, `is_reminder_enabled`, `alarm_enabled`, `alarm_sound_uri`).

The `frequency` field remains for compatibility and as a fallback. The version 2 schedule migration turns existing daily, weekly, and monthly frequencies into explicit schedule rows.

### `habit_logs`

One row records one habit's progress for one target local date. Columns include `id`, `habit_id`, `target_date`, `target_epoch_day`, `status`, `current_value`, `is_frozen`, and nullable `completed_at_millis`.

`target_epoch_day` is the date key used for date-based DAO queries. It represents a local calendar day as an integer count of days from the Unix epoch. `target_date` is retained as a timestamp for compatibility with older records and code paths. The migration backfills `target_epoch_day` by interpreting the old timestamp in the device's local time zone.

The current DAO provides lookup and deletion by `(habit_id, target_epoch_day)`, but the schema does **not** declare that pair unique. The repository/evaluator normally finds and updates the existing row for a habit and day, while imports or lower-level saves can still insert duplicate logical entries with different IDs. This is a data-integrity limitation worth addressing in a future schema migration if imports and all writers can be safely reconciled.

### `habit_schedules`

One row defines a habit's schedule for an effective date range. Columns are `id`, `habit_id`, `schedule_type`, `target_count`, `interval_days`, `weekdays_mask`, `effective_from_epoch_day`, and nullable `effective_to_epoch_day`.

Rows allow schedule changes to take effect from a chosen local date while retaining the prior schedule for earlier dates. Saving a schedule closes an overlapping earlier row and removes later rows from that point, then writes the new row in a transaction. Weekly and monthly targets count completions within their respective periods.

### `focus_presets`

Each saved timer has a deterministic ID based on its mode, focus and break minutes, and long-break, auto-start and full-round flags. Saving the same configuration twice replaces its row.

### `focus_sessions`

Each recorded focus interval has a UUID, mode, label, elapsed seconds and end time in Unix milliseconds. The label captures the habit title at the time of the session or "Free session". Equal labels share a statistics total. Breaks and subtasks are excluded. Recording an interval leaves habit logs unchanged.

## Settings outside SQLite

`SettingsRepository` stores app-wide values in the private `habit_tracker_settings` SharedPreferences file. Current keys include vacation-mode state, dark/light theme, profile name, whether legacy import ran, and whether the onboarding introduction was completed.

## How progress is logged

1. The native Java UI calls `HabitActions` (or `HabitProgressEvaluator` directly for progress updates) on a background executor thread.
2. `HabitActions` validates the selected date, schedule, and progress arguments (throwing `HabitValidationException` on invalid input) and delegates calculations to `HabitProgressEvaluator` or explicit-date editing to `HabitRepository`.
3. `HabitProgressEvaluator` resolves the selected local date, loads that habit's existing log for that day, calculates the new value and status, then saves an upsert. For numeric/custom habits, progress can be set to a value or changed by a delta. Boolean completion defaults to the configured target.
4. The repository keeps the existing log ID when updating a day through the evaluator. Date-based editing uses the same habit/day lookup and creates an ID when there is no existing row. Clearing an entry deletes the row for that habit and local day.
5. Saving a log on today's local date sets `completed_at_millis` when appropriate. Entries for earlier dates leave it null. Changing an existing log preserves its completion timestamp for today. Historical progress has a target date, status, and value, but no recorded-at timestamp in the schema.
6. After persistence, Room's `InvalidationTracker` notifies `MainActivity` so the UI and home-screen widgets refresh logs, summaries, and streaks automatically.

Normal statuses include `completed`, `inProgress`, `failed`, and `skipped`. Avoid habits use `relapsed` to record an explicit lapse; clean days are inferred from the habit's start day and absence of a lapse record rather than stored individually.

## Normalization assessment

The main relational structure is reasonably normalized for the current feature set:

- Habit configuration is stored once in `habits`.
- Per-day progress is separated into `habit_logs` and references its habit by ID.
- Schedule history is separated into `habit_schedules` and references its habit by ID.
- Habit-dependent child records cascade when the parent habit is deleted.

This is broadly consistent with third normal form for the modeled entities: log values depend on the log key, and schedule values depend on the schedule key. It avoids repeating habit titles or schedule configuration in each log.

There are deliberate or legacy compromises:

- `target_date` and `target_epoch_day` represent the same intended date in different forms. The epoch-day column supports reliable local-date queries, while the timestamp remains for compatibility. They are denormalized representations and must be kept consistent by writers.
- `frequency` overlaps with the newer schedule rows. It remains as a compatibility fallback, so the schedule is authoritative when present.
- `target_count` exists on both habits and schedules for different uses. The former is a tracking goal/value threshold, while the schedule target describes required completions per period.
- The habit/day natural key is not enforced as unique in SQL, as noted above.
- Settings are stored in SharedPreferences, not in a relational settings table. This is suitable for a few local scalar preferences but is not queryable with SQL.
- No separate note, tag, task, project, or photo table is present in the current Room database.

## Migrations and existing data

Room has explicit migrations from versions 1 to 2, 2 to 3, 3 to 4, and 4 to 5. Version 1 to 2 adds local start-date and log-date keys, completion timestamps, and the schedule table. It derives the start day from each habit's creation timestamp, creates a schedule for each existing habit based on its old frequency, backfills log epoch days from legacy timestamps, and adds indexes. Version 2 to 3 adds normal/avoid/custom tracking fields with defaults. Version 3 to 4 adds alarm preference fields, defaulting existing habits to alarms disabled. Version 4 to 5 adds two empty focus tables without rewriting habit data. Restart the updated MySQL API with `StartServer.java` to apply `upgrade_v5.sql` before syncing a v5 client.

The Room database is configured with these migrations and schema export enabled. Existing Drift data is imported separately by `LegacyDriftImporter`, which reads the old SQLite file and copies supported records into Room once, guarded by a preference flag. The Android database version migration and the one-time Drift import are distinct processes.

## Backup and import

`BackupManager` exports/imports a versioned JSON document containing habits, logs, and vacation-mode state. Alarm configuration and custom tracking fields are included with habits. Focus presets and sessions are excluded from this JSON format. Schedule rows are not exported as an independent array in the current JSON format, so a backup does not preserve schedule history exactly. Imported log dates are reconstructed from their stored target timestamps. Import writes parsed habits and logs in a Room transaction and uses IDs with replace semantics, which can overwrite an existing row with a matching ID.

## Data lifecycle and integrity notes

- Archiving sets a flag and retains the habit's history.
- Permanent habit deletion cascades to logs and schedules.
- Schedule revisions are date-effective and saved transactionally.
- The repository is the intended write path for log timestamp and change-event behavior. Direct DAO writes can bypass those repository guarantees.
- Foreign keys are enabled, but no explicit `CHECK` constraints or SQL enum constraints restrict status strings, tracking modes, positive targets, or alarm URI format. Validation is handled in application code.
- `completed_at_millis` is nullable, so it is not the source of truth for which target day was completed. `target_epoch_day` plus `status` is used for date-based history and streak calculations.

## Source map

- Room schema and migrations: `android/app/src/main/java/com/habittracker/app/data/db/AppDatabase.java`
- Entity definitions: `HabitEntity.java`, `HabitLogEntity.java`, `HabitScheduleEntity.java`
- SQL query definitions: `HabitDao.java`, `HabitLogDao.java`, `HabitScheduleDao.java`
- Repository and log persistence rules: `HabitRepository.java`
- Progress calculation and log creation: `android/app/src/main/java/com/habittracker/app/domain/HabitProgressEvaluator.java`
- Native Android Java UI: `android/app/src/main/java/com/habittracker/app/ui/`
- JavaFX desktop GUI & direct JDBC store: `desktop/src/main/java/com/habittracker/fx/`
- Optional MySQL 8 JDBC HTTP API: `database/mysql/HabitServer.java`
- App preferences: `android/app/src/main/java/com/habittracker/app/data/db/SettingsRepository.java`
- Legacy Drift import: `android/app/src/main/java/com/habittracker/app/data/db/LegacyDriftImporter.java`
- JSON backup: `android/app/src/main/java/com/habittracker/app/domain/BackupManager.java`
- Exported Room schema snapshots: `android/app/schemas/com.habittracker.app.data.db.AppDatabase/`
