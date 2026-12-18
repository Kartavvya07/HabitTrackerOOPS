# Java-First Feature Plan

> **Clean-room rule:** This plan uses only the feature scope and product decisions recorded here. Do not open, read, copy, or paraphrase source code, strings, icons, or screen layouts from the Streak repository. Build original Java behavior and UI around these requirements.

**Status:** Approved implementation plan. Batch 1 (features 1-2) is in progress.
**Workspace:** Java-backend copy, branch `java-backend`. Do not push this plan or any related work to a remote.
**UI boundary:** Keep the current Flutter UI. Implement domain logic, persistence, calculations, and Android integrations in Java 17, exposed through the existing channels.

## Baseline

- Current Room schema version: **1** (`AppDatabase`). Existing entities are `HabitEntity` and `HabitLogEntity`.
- Existing Java functionality includes habit CRUD/archive, boolean/numeric/timer logs, basic streak and daily-completion calculations, reminders, one home-screen widget, JSON backup/restore, and a one-time Drift data importer.
- Basic streak/completion metrics exist. The richer Insights feature below is new.
- `SyncEngine` in Flutter is a no-op scaffold. There is no sync queue implementation.
- Features should be added as additive Room migrations. Never use destructive migration for existing installs.

## Decisions recorded

1. **Avoid habits:** Clean days are implicit from the habit start date. Only an explicit relapse breaks the streak.
2. **Weekly/monthly targets:** Extra completions are allowed. A miss counts only when the period ends below its target.
3. **Photos:** Deferred.
4. **Tasks/projects/tags:** Deferred.
5. **Focus audio:** Excluded.
6. **Imports:** Support CSV and this app’s JSON backup only. Match duplicates by habit name and date; display a preview before writing.

## Proposed Room migration sequence

| Room version | Change |
|---|---|
| 1 | Current schema: habits and habit logs. |
| 2 | Add `HabitScheduleEntity`; add `habits.start_date_epoch_day`; add `habit_logs.target_epoch_day` and nullable `habit_logs.completed_at_millis`. Backfill local epoch days from existing timestamps using the device zone. Create one schedule row per existing habit from its legacy frequency: daily, weekly target 1, monthly target 1. Leave legacy completion timestamps null. |
| 3 | Add `HabitChecklistItemEntity` and `HabitChecklistProgressEntity`, with habit/date indexes and a unique item/date key. |
| 4 | Add `HabitDayNoteEntity` and indexes for date and optional habit/date queries. Text only; no attachment columns. |
| 5 | Add `FocusSessionEntity` and singleton `FocusSettingsEntity` for persisted sessions, Pomodoro preferences, daily goal, and keep-screen-on preference. |

The versions above are a proposal for this plan. Every migration must be a real `Migration(oldVersion, newVersion)` registered with Room and tested against the exported v1 schema and representative user data. Version numbers must not be renumbered after release. Confirm `exportSchema = true` and commit `schemas/1.json` before changing the schema. Create and retain a v1 fixture database for migration tests.

## In-scope feature specifications

### 1. Flexible schedules — Size L

**User-visible behavior**

- A user can choose daily, selected weekdays, a target number of completions per week/month, or every N days.
- The habit detail and history views show the active schedule and completions against its target for the selected period.
- Extra completions are retained and visible; they do not create extra streak days within a period.
- An unfinished weekly/monthly period is not marked missed before its end. At period end, it is missed only if completions are below target.
- A schedule edit takes effect from an explicitly selected effective date; earlier dates continue to use the schedule that was active then.
- Dates follow the user's current local date. Convert timestamps with the device zone at the boundary; do not store a schedule `zone_id` because dates are defined by the user's local calendar.
- New date queries use `target_epoch_day` as their canonical key; do not add new SQL date-range comparisons against milliseconds.

**Room schema / migration**

- **v2:** `HabitScheduleEntity` with `id`, `habit_id`, `schedule_type`, `target_count`, `interval_days`, `weekdays_mask`, `period_type`, `effective_from_epoch_day`, nullable `effective_to_epoch_day`. Index `(habit_id, effective_from_epoch_day)`. Do not store `zone_id`; local-date interpretation follows the user's current device zone.
- **v2:** `HabitEntity.start_date_epoch_day`, backfilled from `created_at` in the device zone at migration time.
- **v2:** `HabitLogEntity.target_epoch_day`, backfilled from `targetDateMillis` using the device zone; all date queries use this column from then on.
- **v2:** nullable `HabitLogEntity.completed_at_millis`, left null for legacy rows. Set it only when a log is created on its own target day; past-date edits leave it null.
- During migration, create one schedule row for each existing habit: `daily` -> daily, `weekly` -> one completion per week, `monthly` -> one completion per month. Keep the legacy `frequency` field only as a fallback while migrating/reading older data; schedule rows are authoritative for new data.

**Java classes and bridge methods**

- `domain.schedule.HabitSchedule`, `ScheduleEvaluator`, `SchedulePeriod`, `ScheduleStatus`.
- `data.db.HabitScheduleEntity`, `HabitScheduleDao`; extend `HabitRepository` and add `ScheduleRepository` only if it avoids an oversized repository.
- `bridge.HabitChannelHandler` methods: `getHabitSchedule(habitId, date)`, `saveHabitSchedule(schedule)`, `getScheduleStatus(habitId, date)`, `getScheduledHabits(date)`. Validate method names against the existing bridge before implementation.

**Required tests**

- **JUnit:** daily/weekday/every-N rules; weekly and monthly targets; extra completions; incomplete current period; miss only after period end; schedule-version boundary; DST and leap-day behavior.
- **Migration:** v1->v2 preserves all habits/logs/IDs; `target_epoch_day` backfill matches `targetDateMillis` in the device zone; a schedule row is created for every habit with the expected daily/weekly-1/monthly-1 rule; start date backfill; legacy `completed_at_millis` remains null; foreign keys/indexes are valid.
- **Bridge:** round-trip schedule mapping; effective-date handling; invalid interval/weekday/target returns a typed error; schedule change emits the expected change event.

**Flutter UI**

- Screens: create/edit schedule picker; schedule status on Today and habit detail/history.
- Loading: show schedule loading while editing an existing habit, preserving the form.
- Empty: select daily as the default; no empty-schedule placeholder.
- Error: show inline retry/error state on schedule read/save failure without losing form values.
- Validation: require positive target/interval, at least one weekday, and valid effective date; place errors beside fields.

### 2. Past-date progress editing — Size M

**User-visible behavior**

- A user can navigate by local date and add, change, or remove a habit’s progress for a past date.
- Saving a past log changes only the selected habit/date and refreshes affected history and summaries.
- Schedule eligibility for the edited date is evaluated using the schedule version active on that date.
- A user can undo a recent correction before leaving the screen.
- Future dates cannot be edited through the past-date flow.

**Room schema / migration**

- No additional table. Reuse `HabitLogEntity.target_epoch_day` and existing log identity; all new date queries filter on `target_epoch_day`. Retain `targetDateMillis` for compatibility/interchange, not as the key for new date queries.
- Room schema remains at **v2** for this feature.
- Set `completed_at_millis` only when creating a log for the current local target day. Past-date edits leave it null, including edits to a pre-existing row without a completion timestamp.

**Java classes and bridge methods**

- Extend `HabitRepository`/`HabitLogDao` with transactional upsert/delete-by-habit-and-local-date operations.
- `domain.progress.HistoricalProgressService` validates date, schedule, and status before mutation.
- Bridge: `getLogsForDateRange` and `getLogsForHabitAndDateRange` already exist; add `updateProgressForDate(habitId, dateMillis, value, status)` and `deleteProgressForDate(habitId, dateMillis)` with event notifications.

**Required tests**

- **JUnit:** insert/update/delete selected date; adjacent dates unchanged; schedule as-of date; reject future date; undo restores prior value.
- **Migration:** v1→v2 legacy logs remain readable/editable and retain IDs/target dates.
- **Bridge:** round-trip old-date values; no mutation before validation; exactly one change event for a successful transaction.

**Flutter UI**

- Screens: date navigation on Today/history; selected-day habit list; past-date progress editor for boolean, numeric, and timer logs.
- Loading: show a date-scoped loading state while logs and applicable schedules load.
- Empty: show a no-habits-scheduled/logged state with navigation to adjacent dates.
- Error: offer retry and preserve the selected date and unsubmitted edit.
- Validation: reject future dates and invalid values; label dates as local; confirm historical deletion; offer undo after correction.

### 3. Avoid habits — Size M

**User-visible behavior**

- Creating an avoid habit records a start date; every date from then on is implicitly clean unless a relapse is explicitly recorded.
- The displayed clean-day count advances without requiring daily check-ins.
- The start day is shown as “In progress”; completed clean days count only through yesterday.
- Recording a relapse marks that date as a break and resets the current clean streak; the next date begins a new implicit clean streak.
- Removing an accidental relapse recalculates the streak from the remaining relapse history.
- Missing a check-in, disabling a reminder, or having no log does not break an avoid streak.

**Room schema / migration**

- Reuse `HabitEntity.habitType` with the new value `avoid`; reuse `HabitEntity.start_date_epoch_day` from **v2**.
- Store explicit relapse events as `HabitLogEntity` rows with `status="relapsed"`, `target_epoch_day`, and the relapse date. No additional table/column; schema remains **v2** (or the current later schema version after subsequent migrations).
- Enforce one effective relapse break per habit/local date in repository logic; retain one stable log ID for that date.

**Java classes and bridge methods**

- `domain.avoid.AvoidStreakCalculator`, `AvoidHabitService`; extend `HabitProgressEvaluator` only if shared validation stays clear.
- Bridge: `recordRelapse(habitId, dateMillis)`, `removeRelapse(habitId, dateMillis)`, `getAvoidSummary(habitId, referenceDateMillis)`.

**Required tests**

- **JUnit:** implicit clean run from start date; no logs needed; relapse breaks on its date; next day starts the new clean count; removing relapse restores the prior calculation; missed notification/check-in has no effect.
- **JUnit:** start day shown in progress and excluded from completed clean-day count; completed days count through yesterday; no logs needed; relapse breaks on its date; next day starts the new clean count; removing relapse restores the prior calculation; missed notification/check-in has no effect.
- **Migration:** v1→v2 habits retain creation dates as start dates; existing habit types/log statuses are unchanged; avoid value is accepted without rewriting older rows.
- **Bridge:** duplicate relapse request is idempotent; remove only targets the requested date; summary date/time-zone mapping is stable.

**Flutter UI**

- Screens: avoid-habit create/edit form and avoid-habit detail/Today row with clean-day summary and relapse history.
- Loading: show the saved start date and relapse-derived summary loading state.
- Empty: before the first completed clean day, display “In progress today” rather than zero completed days.
- Error: offer retry; do not claim a relapse was saved if the bridge call fails.
- Validation: require a start date no later than today in the local date; confirm relapse, allow undo, and prevent duplicate relapse records for one local date.

### 4. Checklist habits — Size L

**User-visible behavior**

- A checklist habit contains named steps with a stable order and can be edited without losing completed history.
- Checking/unchecking a step is stored for the selected local date and survives app restart.
- A checklist habit is complete only when all active steps for that date are checked.
- A newly selected date starts with its own unchecked steps; yesterday’s checks remain visible in history.
- Archiving a step hides it from new checklists but does not erase past check records.

**Room schema / migration**

- **v3:** `HabitChecklistItemEntity`: `id`, `habit_id`, `title`, `sort_order`, `is_active`, `created_at_millis`, nullable `archived_at_millis`; index `(habit_id, sort_order)`.
- **v3:** `HabitChecklistProgressEntity`: `id`, `item_id`, `target_date_epoch_day`, `is_checked`, nullable `checked_at_millis`; unique index `(item_id, target_date_epoch_day)`.
- Existing habit logs remain the daily completion summary; the Java service updates that summary transactionally when all steps active on that date become checked. Determine activity from `created_at_millis` and nullable `archived_at_millis` converted to the user's local date. Later-added steps do not make earlier dates incomplete; later-archived steps remain required on dates when they were active.

**Java classes and bridge methods**

- `data.db.HabitChecklistItemEntity`, `HabitChecklistProgressEntity`, `HabitChecklistDao`.
- `domain.checklist.ChecklistService`, `ChecklistDayProgress`.
- Bridge: `getChecklist(habitId)`, `saveChecklistItem(item)`, `reorderChecklistItems(habitId, orderedIds)`, `setChecklistItemChecked(itemId, dateMillis, checked)`, `getChecklistProgress(habitId, dateMillis)`.

**Required tests**

- **JUnit:** all-items-active-on-that-date completion rule; zero-active-item validation; check/uncheck idempotence; per-date isolation; reorder; created/archived boundary dates; later-added steps do not rewrite earlier completion; transaction rollback on invalid item.
- **Migration:** v2→v3 preserves existing habits/logs; new tables, FK cascade, unique index and sort index are present; empty checklist defaults.
- **Bridge:** list/order/date mapping; toggles return recomputed daily completion; invalid item/date produces a typed error.

**Flutter UI**

- Screens: checklist editor in create/edit; checklist progress controls on Today and selected-date history.
- Loading: show item-list and selected-date progress loading states independently.
- Empty: prompt to add the first checklist step; an empty checklist is not complete.
- Error: retain unsaved item edits and offer retry for progress load/save failures.
- Validation: require a non-empty title and at least one active item; reject invalid reorder IDs; explain that completion uses the steps active on that date.

### 5. Dated text notes — Size M

**User-visible behavior**

- A user can add, edit, and delete a text note attached to a date, optionally associated with one habit.
- History can list notes for a date range and open the related habit/date when a habit association exists.
- Notes remain available offline and after process restart.
- Empty note text is rejected or deletes the note; the UI gives a clear result.
- Notes are text-only in this scope; there is no camera, gallery, or file attachment flow.

**Room schema / migration**

- **v4:** `HabitDayNoteEntity`: `id`, nullable `habit_id`, `target_date_epoch_day`, `body`, `created_at_millis`, `updated_at_millis`; indexes `(target_date_epoch_day)` and `(habit_id, target_date_epoch_day)`; habit FK uses `SET NULL` on habit deletion so a day note can remain.
- No photo/blob/path columns.

**Java classes and bridge methods**

- `data.db.HabitDayNoteEntity`, `HabitDayNoteDao`, repository methods in `HabitRepository` or a small `DayNoteRepository`.
- Bridge: `getDayNotes(dateFrom, dateTo, habitId?)`, `saveDayNote(note)`, `deleteDayNote(noteId)`.

**Required tests**

- **JUnit:** create/update/delete; date-range boundaries; optional habit association; blank-body validation; habit deletion leaves note and clears association.
- **Migration:** v3→v4 preserves all habit/checklist/log data; notes table indexes/FK are correct; existing installs start with no notes.
- **Bridge:** nullable habit mapping; local-date conversion; successful save/delete emits note change event.

**Flutter UI**

- Screens: day detail/history notes section and optional per-habit note editor.
- Loading: load notes separately from habit logs.
- Empty: show an add-note action for a date with no notes.
- Error: preserve draft text after read/save failures and offer retry.
- Validation: trim text, enforce a documented maximum length, and confirm deletion; no photo picker.

### 6. Insights — Size L

**User-visible behavior**

- A user can view completion totals/rate, current and best streak, and a monthly completion summary for a selected date range.
- A perfect day is counted only when at least one active habit was scheduled and all due habits were completed.
- Current weekly/monthly targets remain in progress until their period ends; they are not shown as misses prematurely.
- Streak history and consistency by time of day use actual completion timestamps; legacy rows without timestamps are excluded from time-of-day results and still count in date-based totals.
- Each displayed score identifies its time window and has a defined calculation; no opaque “strength” score is shown until its formula is documented in the UI.

**Room schema / migration**

- No additional schema beyond **v2**: use `HabitLogEntity.completed_at_millis`, `target_epoch_day`, schedule history, and existing log values. Schema remains at the latest migration required by other in-scope features (v5 after focus).
- Use indexed date-range DAO queries. Add an index only if query profiling shows the current `(habit_id, target_date)` index is insufficient.

**Java classes and bridge methods**

- `domain.analytics.HabitInsightsCalculator`, `InsightsSummary`, `ConsistencyByTimeBucket`, `MonthlyCompletionSummary`.
- Reuse/refactor `StreakCalculator` and `DailyCompletionCalculator` so they share schedule evaluation and the injected `Clock`/`ZoneId`.
- Bridge: `getInsights(dateFrom, dateTo)`, `getHabitHistory(habitId, dateFrom, dateTo)`, `getMonthlySummary(year, month)`.

**Required tests**

- **JUnit:** perfect-day definition including no-due-habit dates; period-end missed status; extra completions; old rows with null timestamps; time bucket boundaries; range and time-zone boundaries; empty-data and divide-by-zero cases; stable documented score formulas.
- **Migration:** full v1→v4 and v1→v5 paths preserve old totals and leave legacy timestamps null; query indexes and relations survive.
- **Bridge:** selected-range and month boundaries map correctly; null metrics serialize consistently; changing date range does not mutate stored data.

**Flutter UI**

- Screens: Insights summary and per-habit history/progress detail.
- Loading: show labeled summary/chart placeholders without fabricated values.
- Empty: explain when history is insufficient for a chart or time-of-day analysis.
- Error: show retry for the affected panel without clearing other successfully loaded insights.
- Validation: constrain date ranges, label each metric and period, and provide accessible text summaries for charts.

### 7. Focus timer — Size M

**User-visible behavior**

- A user can start, pause, resume, and finish a focus timer; state survives activity recreation and process restart.
- Remaining time derives from persisted timestamps and accumulated active duration, not from a UI-only countdown.
- A Pomodoro cycle uses configurable work, short-break, and long-break intervals and records completed work intervals.
- The daily focus goal shows progress from completed work time for the current local date.
- An optional keep-screen-on setting is applied only while a focus session is actively running and is cleared on pause, finish, or leaving the active session.
- There is no audio, custom sound, or audio permission in this feature.
- Schedule a notification at each work/break phase end by reusing the existing reminder alarm code. Cancel the pending phase notification on pause or finish. Do not add a foreground service.

**Room schema / migration**

- **v5:** `FocusSessionEntity`: `id`, `state`, `phase`, `started_at_millis`, `phase_started_at_millis`, `accumulated_phase_millis`, `paused_at_millis`, `work_duration_millis`, `short_break_millis`, `long_break_millis`, `rounds_completed`, `phase_notification_id`, `created_at_millis`, nullable `completed_at_millis`; index `(created_at_millis, state)`.
- **v5:** singleton `FocusSettingsEntity`: `id`, `daily_goal_minutes`, `work_minutes`, `short_break_minutes`, `long_break_minutes`, `rounds_before_long_break`, `keep_screen_on`.
- Store only finalized work time toward the daily goal; paused time and break time do not count.

**Java classes and bridge methods**

- `domain.focus.FocusSession`, `FocusTimerService`, `PomodoroPolicy`, `FocusDailyGoalCalculator`.
- `data.db.FocusSessionEntity`, `FocusSettingsEntity`, `FocusDao`.
- Reuse `ReminderScheduler` for phase-end notifications; persist the notification identity so pause/finish cancels the correct alarm. Keep using the existing receiver path.
- Bridge: `startFocusSession(settings)`, `pauseFocusSession(sessionId)`, `resumeFocusSession(sessionId)`, `finishFocusSession(sessionId)`, `getActiveFocusSession()`, `getFocusSummary(date)`, `saveFocusSettings(settings)`.
- Flutter requests `setKeepScreenOn(enabled)` from Android while a session is running; ensure cleanup on pause, finish, route exit, and activity lifecycle changes. No foreground service.

**Required tests**

- **JUnit:** timestamp-derived remaining time; pause/resume does not accrue paused duration; process-restored state; Pomodoro phase transitions; long break cadence; phase notification scheduled at each phase end; pause/finish cancels the correct alarm; daily goal excludes breaks/paused time and resets by local date; repeated finish is idempotent.
- **Migration:** v4→v5 and v1→v5 preserve all previous data; default settings row is created; active sessions are readable after upgrade.
- **Bridge:** state transition errors; resume/start result mapping; keep-screen-on always clears on terminal/lifecycle action; session change events reach the UI.

**Flutter UI**

- Screens: focus timer, Pomodoro settings, and daily focus-goal summary.
- Loading: restore the active session from Java before showing it as running.
- Empty: show the ready-to-start state and daily-goal progress when there is no active session.
- Error: show retry for session/settings failures; never silently continue a UI-only timer if persistence fails.
- Validation: bound interval/goal values; confirm finishing an active work interval; expose keep-screen-on and clear it on pause/finish/navigation.

### 8. CSV and app JSON import preview — Size M

**User-visible behavior**

- A user can select a CSV file or this app’s JSON backup and see a validated preview before any database write.
- The preview reports new habits/logs, duplicate matches, invalid rows, and the effect of confirming the import.
- Habit duplicates match on normalized habit name; log duplicates match on normalized habit name plus local date.
- Confirmed imports skip matched existing records without overwriting them and report skipped duplicates; canceling the preview writes nothing.
- Existing JSON export/restore remains available and uses a documented schema version.

**Room schema / migration**

- No schema change for imports; use the existing backup JSON model and current entity fields through **v5**.
- Import preview is a validated in-memory plan. Commit applies it in a Room transaction after explicit confirmation.
- CSV parser supports a documented header/column format for habit name and date, with optional supported type/value fields.
- Enforce a 10 MiB input-file limit before parsing. Strip a UTF-8 BOM at the start of CSV input before parsing its header.

**Java classes and bridge methods**

- Refactor `domain.BackupManager` into parse/validate/preview/apply steps without changing current export compatibility.
- Add `domain.importer.CsvHabitImporter`, `ImportPreview`, `ImportPlan`, `ImportRowError`, and a normalizer for names/local dates.
- Bridge: `previewCsvImport(fileUri)`, `previewJsonImport(fileUri)`, `confirmImport(previewId)`, `cancelImport(previewId)`. Retire direct write-on-parse behavior only after preserving the existing JSON format and compatibility tests.

**Required tests**

- **JUnit:** CSV quoting/headers/BOM/invalid dates/file-size limit; JSON supported versions; name/date duplicate matching; no writes during preview/cancel; transaction rollback; skip-do-not-overwrite behavior; deterministic preview counts.
- **Migration:** v1→v5 existing JSON export/import stays readable; imported legacy IDs and logs remain valid; no app-data changes after migration.
- **Bridge:** selected-file preview summary mapping; confirmation applies exactly the previewed plan; cancellation has no side effects; malformed input returns row-level errors.

**Flutter UI**

- Screens: system file picker, import preview/confirmation, and import result summary.
- Loading: show validation/progress while the selected file is parsed.
- Empty: show a no-importable-records result and make clear that no data was written.
- Error: show row-specific errors and the file-size limit; allow selecting another file.
- Validation: require explicit confirmation after preview; show new, duplicate, invalid, and skipped counts; cancellation leaves the database unchanged.

## Later (explicitly out of this plan)

- **Tasks, projects, and tags:** defer because they introduce a separate task domain and are not needed for the approved habit/history/focus scope.
- **Photos:** defer to avoid attachment storage, permissions, backup, and deletion-lifecycle complexity; dated notes are text-only first.
- **Third-party tracker import formats:** defer because each external format adds a maintenance and validation burden; CSV and this app’s JSON cover the approved import need.
- **Scheduled backups:** defer because selecting and maintaining a destination and background schedule needs a separate lifecycle/privacy design; manual JSON backup stays.
- **App lock:** defer because biometric/device-credential recovery and lockout behavior need a dedicated security UX.
- **Localization:** defer until the UI and feature terminology stabilize; localize the Flutter interface in a separate approved phase.
- **Focus audio:** excluded because the approved focus timer has no audio requirement and should avoid audio playback complexity.

## Private Habit-Tracker-Private features not present here

This classification uses only the feature names supplied in the request. Do not open or port from the private repository.

| Feature | Current codebase status | Recommendation |
|---|---|---|
| Analytics | Advanced analytics package is absent; basic streak and daily-completion calculations already exist. | **Redesign** as the defined Java Insights feature above, reusing current stored logs and calculators where sound. |
| Gamification | No dedicated gamification system is present. | **Drop** from the current product plan; do not add points/rewards without a separate product decision. |
| NLP parser | No natural-language parser is present. | **Drop** from this plan; tasks/due-date parsing are deferred. |
| AI coach | No AI coach is present. | **Drop** from this plan; it is outside the offline-first feature scope and has no approved product/privacy design. |
| Sync queue | No sync queue is present; only a Flutter no-op `SyncEngine` scaffold exists. | **Drop** from this plan; there is no approved remote sync requirement or conflict/privacy protocol. |

No code from the private repository is to be ported. This table records disposition only.

## Compatibility

- Keep the existing Room database name, entity IDs, habit/log rows, indexes, and foreign-key behavior. Register sequential additive migrations from **v1** through **v5**; never enable destructive fallback for released databases.
- Backfill only fields with deterministic meaning. `start_date_epoch_day` derives from the stored creation timestamp in the device’s local zone; old completion-time data stays null because its true time is unknown.
- Preserve legacy frequency values during the v2 transition and keep the one-time Drift importer idempotent. Existing backup JSON versions remain readable; new import preview behavior must not silently change the serialized format.
- Preserve SharedPreferences settings such as vacation mode and legacy-import completion. New focus settings use explicit defaults and do not rewrite unrelated preferences.
- Verify notification alarms and widget refresh behavior after schema migration. Existing app installations must not lose reminder settings, archives, progress, or backup/restore compatibility.

### Manual upgrade checklist

1. Install the previous release build on a test phone; do not clear app storage.
2. Create several habits, including boolean, numeric, and timer; include an archived habit and a reminder.
3. Record logs on today and earlier dates; enable vacation mode and export a JSON backup.
4. Install the new build **over the previous build** using the same application ID and a compatible signing key.
5. Confirm all habits, archive state, logs/dates/values, vacation setting, reminders, widget data, and settings remain intact.
6. Confirm old streak/completion summaries remain consistent, and export/import the prior JSON backup successfully.
7. Repeat from a clean v1 fixture and run the automated v1→v2→v3→v4→v5 migration tests.

## Approval gate

This document is the complete deliverable for this request. Do not implement any feature, modify another file, commit, or push until the user reviews and approves the plan.
