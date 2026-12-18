# Java-First Implementation Plan

**Status:** Review draft only. No application code has been changed for this plan.  
**Date:** 2026-12-05  
**Reference product:** [InlitX/Streak](https://github.com/InlitX/streak)  
**Architecture decision:** Keep the current Flutter UI. Implement new domain rules, persistence, calculations, Android services, notifications, and widgets in Java 17; expose them through the existing Flutter platform channels.

## Goal

Expand Habit Tracker into a capable, private, offline-first Android habit and focus app. Use Streak as a source of feature ideas and user problems, then design original behavior and screens for Habit Tracker. Do not port Streak source code, copy its artwork, or reproduce its UI. Streak is GPL-3.0-only and includes additional terms; any direct code reuse needs a separate licensing decision. See its [license](https://github.com/InlitX/streak/blob/main/LICENSE) and [additional terms](https://github.com/InlitX/streak/blob/main/ADDITIONAL_TERMS.md).

## Current foundation in this repository

These capabilities already have Java implementation and Flutter UI/bridge support:

- Room database, DAOs, repositories, and one-time import of the former Drift database.
- Habit create, update, archive, restore, and delete.
- Boolean, numeric, and timer habits; progress logs; daily, weekly, and monthly frequency values.
- Streak, daily completion, and progress evaluation logic.
- Vacation mode, per-habit reminder time, notification permission handling, mark-complete and snooze actions, and reboot recovery.
- One Android home-screen widget that shows today’s habits and completion state.
- Versioned JSON backup and restore through Android’s document picker.

Current UI coverage is smaller than the backend surface: dashboard, create/edit, archive management, and settings. The database currently has no first-class task, checklist item, per-day note/photo, focus-session, or flexible-schedule records.

## Planned feature scope

### 1. Flexible schedules and reliable date history

- Add schedule rules for selected weekdays, N completions per week/month, and every N days, alongside daily schedules.
- Make schedule evaluation use an explicit local date and time zone. Handle daylight-saving transitions and travel without shifting a user’s logged day.
- Allow a user to add, edit, or remove progress for a past date.
- Preserve each habit’s schedule history or define how schedule edits affect past and future dates before implementing schedule changes.

### 2. More habit types

- **Avoid habit:** record a clean day and an explicit relapse, with a clear policy for streaks and missed days.
- **Checklist habit:** define ordered or unordered steps and complete the habit when its configured completion rule is met.
- **Amount habit:** keep a target and unit, support incremental logging, and allow amount entry from the app, notification, and supported widget actions.
- Retain current boolean and timer behavior. Avoid conflating a timer session with a completed habit until the user chooses the completion rule.

### 3. History, notes, and progress insights

- Add per-habit and all-habits history queries: day, week, month, and year/activity-grid ranges.
- Add a calendar/week navigation model with configurable first day of week.
- Add optional dated notes. Add photo attachments as app-private files with database metadata and backup/restore handling.
- Compute perfect-day counts, monthly completion summaries, streak history, consistency by time of day, and a transparent per-habit consistency/strength score.
- Keep derived statistics reproducible from stored events where practical; document score definitions instead of presenting an unexplained number.
- Support an exportable progress card after the core history and stats are in place.

### 4. Focus sessions

- Add standalone and habit-linked focus sessions, elapsed-time tracking, pause/resume, completion, and a session history.
- Add configurable Pomodoro work and break intervals, optional daily focus goal, and session totals.
- Keep audio playback, custom audio, and visual scenes as optional follow-on work. Request only the Android permissions required by the selected implementation.
- Make countdowns resilient to activity/process recreation by persisting timestamps and session state rather than relying on a UI timer alone.

### 5. To-dos and task-linked habits

- Add tasks, projects, tags, pinned tasks, due/repeat dates, and optional spaced review.
- Parse natural-language dates only if a dependable, offline-capable parser is selected; otherwise provide explicit date/time pickers.
- Allow a habit to count completion of a selected task group. Define whether edits, deletes, and task completion reversal update habit logs.

### 6. Reminders and widgets

- Extend schedules to selected weekdays and every N days; support multiple reminders only if the UI and notification policy remain understandable.
- Add notification actions for amount entry and checklist steps. Keep mark complete and snooze.
- Define whether completed habits can continue to send reminders per habit.
- Expand from one widget to selectable habit, today, stats, and activity views first. Consider task and focus widgets after those domains exist.
- Keep widget actions transactional and update the widget after all relevant Room changes.
- Reconcile alarms after boot, package replacement, schedule changes, time-zone changes, and permission changes.

### 7. Data control and app preferences

- Import CSV plus documented formats for Loop Habit Tracker, HabitKit, Habitica, and HabitBull. Validate before writing; show a preview and import summary; preserve duplicate handling rules.
- Add optional scheduled local backups with Android Storage Access Framework destination selection. Do not upload user data.
- Add optional app lock with device biometric/PIN APIs and a clear recovery behavior.
- Add localized UI strings, preserving Java as the source of domain values rather than hard-coded user-facing copy.
- Add user-controlled appearance settings (theme, accent, week start, ordering) through an explicit settings schema.

## Java-first structure proposal

Continue the existing `com.habittracker.app` packages and add domain-oriented Java classes, Room entities, DAOs, and repository methods. Candidate new areas:

- `domain/schedule/`: schedule rule model and date evaluator.
- `domain/analytics/`: history aggregation, consistency metrics, and summary models.
- `domain/focus/`: focus session state transitions and Pomodoro rules.
- `domain/tasks/`: task recurrence and task-to-habit completion rules.
- `data/db/`: Room entities/DAOs for schedule rules, checklist items, notes/attachments, focus sessions, tasks/projects/tags, and settings as each phase is approved.
- `bridge/`: narrow typed channel methods for user actions and query results. Keep Flutter presentation state in Dart; do not move business rules into Riverpod notifiers.
- `reminders/` and `widget/`: Android-only integrations that invoke the same Java repositories/use cases as the app bridge.

Use additive Room migrations and include a migration test for every schema version. Preserve existing habit/log IDs and the existing Drift importer. Use transactions for multi-record operations such as checklist completion, task-linked logs, and import. Keep potentially expensive queries and media/file operations off the main thread.

## Delivery sequence

1. **Foundation:** settle schedule, avoid-habit, checklist, note, and task semantics; define Room migration and channel contracts; preserve existing data.
2. **Schedules and history:** flexible recurrence, past-date logging/editing, calendar/week queries, and history UI.
3. **Richer tracking:** avoid and checklist habits, amount improvements, dated notes, and related notification actions.
4. **Insights:** activity grid, monthly summaries, perfect days, streak evolution, and explainable consistency scoring.
5. **Focus:** session persistence, Pomodoro, goals, and history.
6. **Tasks:** projects/tags/pinning/repeat, then task-linked habits.
7. **Android surface area:** expanded widgets, schedule-aware reminders, and optional automatic backups/app lock.
8. **Finish:** importers, localization, appearance preferences, accessibility, and performance refinement.

This order is a proposal, not an approved implementation commitment. Each phase should update the Flutter UI only after the Java data contract and behavior are agreed.

## Completion criteria for each phase

- Java owns the domain rule and persistent source of truth; Flutter renders state and forwards intent through the bridge.
- Room migrations preserve existing installs and legacy imported data.
- Tests cover domain boundaries, persistence/migration behavior, and bridge mapping for the feature.
- Loading, empty, validation, cancellation, permission-denied, and failure states are represented in the UI plan.
- Existing habits, logs, reminders, backup/restore, and widget behavior remain compatible.
- No feature copies Streak’s source, icons, illustrations, screenshots, or screen composition.

## Decisions still open

- Whether an avoid habit’s clean day is implicit or explicitly logged.
- Whether a weekly/monthly target schedule permits extra completions and how misses affect streaks.
- Whether photos are included in JSON backups or exported as a companion archive.
- Whether task management belongs in the app’s first major expansion or follows history/focus.
- Which focus audio/screen-awake features are valuable enough to justify Android lifecycle and battery complexity.
- Which import formats are required for the first release and how duplicate habits/logs are reconciled.
