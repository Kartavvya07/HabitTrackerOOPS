# Habit Tracker action map

Use **Ctrl+F** for a button label, screen, gesture or method. Start with the routes below, then use the file indexes for individual controls. Each line number opens the Java source on GitHub. In a local editor use Go to Line if the Markdown viewer ignores line anchors.

This is a static map of the working tree. Actions run existing code. They can change screen state, preferences, files or database rows. The Java source itself stays unchanged. The indexes include shared controls and background callbacks, so a row does not necessarily represent a separate button.

## Timers

| Action | Android | JavaFX desktop |
|---|---|---|
| Set focus minutes by tapping the clock or moving the dial | [FocusScreen.editLength](../android/app/src/main/java/com/habittracker/app/ui/FocusScreen.java#L241) and [FocusScreen.onTouchEvent](../android/app/src/main/java/com/habittracker/app/ui/FocusScreen.java#L213) | [FocusView.editLength](../desktop/src/main/java/com/habittracker/fx/ui/FocusView.java#L216) and [FocusView.updateFromPointer](../desktop/src/main/java/com/habittracker/fx/ui/FocusView.java#L181) |
| Set break length, long break, auto-start or full rounds | [FocusScreen.show](../android/app/src/main/java/com/habittracker/app/ui/FocusScreen.java#L51) and [FocusScreen.chip](../android/app/src/main/java/com/habittracker/app/ui/FocusScreen.java#L115) | [FocusView.build](../desktop/src/main/java/com/habittracker/fx/ui/FocusView.java#L64) and [FocusView.chip](../desktop/src/main/java/com/habittracker/fx/ui/FocusView.java#L194) |
| Choose label | [FocusScreen.chooseLabel](../android/app/src/main/java/com/habittracker/app/ui/FocusScreen.java#L264) | [FocusView.chooseLabel](../desktop/src/main/java/com/habittracker/fx/ui/FocusView.java#L232) |
| Save timer configuration | [FocusScreen.save](../android/app/src/main/java/com/habittracker/app/ui/FocusScreen.java#L275) → [FocusDao.save](../android/app/src/main/java/com/habittracker/app/data/db/FocusDao.java#L11) | [FocusView.savePreset](../desktop/src/main/java/com/habittracker/fx/ui/FocusView.java#L257) → [HabitStore.saveFocusPreset](../desktop/src/main/java/com/habittracker/fx/data/HabitStore.java#L37) |
| Use or delete saved timers, view statistics or history | [FocusScreen.library](../android/app/src/main/java/com/habittracker/app/ui/FocusScreen.java#L288) → [FocusDao.java](../android/app/src/main/java/com/habittracker/app/data/db/FocusDao.java) | [FocusView.openLibrary](../desktop/src/main/java/com/habittracker/fx/ui/FocusView.java#L269) → [HabitStore.getFocusPresets](../desktop/src/main/java/com/habittracker/fx/data/HabitStore.java#L36) or [HabitStore.getFocusSessions](../desktop/src/main/java/com/habittracker/fx/data/HabitStore.java#L40) |
| Start, pause, resume, change rounds or finish | [Session controls](../android/app/src/main/java/com/habittracker/app/ui/FocusScreen.java#L363), [FocusScreen.begin](../android/app/src/main/java/com/habittracker/app/ui/FocusScreen.java#L436), [FocusScreen.run](../android/app/src/main/java/com/habittracker/app/ui/FocusScreen.java#L463), [FocusScreen.stop](../android/app/src/main/java/com/habittracker/app/ui/FocusScreen.java#L485) → [FocusScreen.record](../android/app/src/main/java/com/habittracker/app/ui/FocusScreen.java#L474) → [FocusDao.java](../android/app/src/main/java/com/habittracker/app/data/db/FocusDao.java) | [FocusView.startSession](../desktop/src/main/java/com/habittracker/fx/ui/FocusView.java#L357) contains task controls, tick, pause, finish and window close → [HabitStore.saveFocusSession](../desktop/src/main/java/com/habittracker/fx/data/HabitStore.java#L41) for recorded sessions |
| Run the countdown for a specific habit | [HabitScreens.timer](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L425) → [HabitScreens.toggle](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L481), [HabitScreens.reset](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L492), [HabitScreens.complete](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L498) → [HabitActions.progress](../android/app/src/main/java/com/habittracker/app/domain/HabitActions.java#L88) | See [DashboardView.buildActionButton](../desktop/src/main/java/com/habittracker/fx/ui/DashboardView.java#L310) for desktop tracking controls |

Changing the dial changes the current setup. Saving a preset and recording a session are separate writes. Android checks whether the round is a break and whether partial rounds count before recording on stop.

## Android

| Action | Where to follow it |
|---|---|
| Launch, onboarding, tab navigation, back, return to app | [MainActivity.onCreate](../android/app/src/main/java/com/habittracker/app/MainActivity.java#L74) → [MainActivity.initialize](../android/app/src/main/java/com/habittracker/app/MainActivity.java#L96), [SettingsScreens.welcome](../android/app/src/main/java/com/habittracker/app/ui/SettingsScreens.java#L143), [Ui.navigation](../android/app/src/main/java/com/habittracker/app/ui/Ui.java#L335), [MainActivity.home](../android/app/src/main/java/com/habittracker/app/MainActivity.java#L178), [MainActivity.back](../android/app/src/main/java/com/habittracker/app/MainActivity.java#L161), [MainActivity.onResume](../android/app/src/main/java/com/habittracker/app/MainActivity.java#L116) |
| Select date, browse cards, see daily totals and streaks | [HabitScreens.dashboard](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L56) → [HabitScreens.select](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L320) and [HabitScreens.load](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L152) → [DailyCompletionCalculator.java](../android/app/src/main/java/com/habittracker/app/domain/DailyCompletionCalculator.java), [HabitScheduleEvaluator.java](../android/app/src/main/java/com/habittracker/app/domain/HabitScheduleEvaluator.java), [StreakCalculator.java](../android/app/src/main/java/com/habittracker/app/domain/StreakCalculator.java) |
| Tap a card control, open menu, swipe to edit or archive | [HabitScreens.habitCard](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L165) and [HabitScreens.onTouchEvent](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L753) → [MainActivity.editHabit](../android/app/src/main/java/com/habittracker/app/MainActivity.java#L194) or [HabitActions.archive](../android/app/src/main/java/com/habittracker/app/domain/HabitActions.java#L67) |
| Create or edit name, description, appearance, tracking, goal, schedule, reminders or alarm | [HabitEditor.show](../android/app/src/main/java/com/habittracker/app/ui/HabitEditor.java#L70) → [HabitEditor.advance](../android/app/src/main/java/com/habittracker/app/ui/HabitEditor.java#L432) → [HabitEditor.save](../android/app/src/main/java/com/habittracker/app/ui/HabitEditor.java#L485) → [HabitActions.save](../android/app/src/main/java/com/habittracker/app/domain/HabitActions.java#L48) → [HabitRepository.java](../android/app/src/main/java/com/habittracker/app/data/db/HabitRepository.java) |
| Check or uncheck, log lapse, add amount, set value, clear or undo | [HabitScreens.editProgress](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L337), [HabitScreens.progressDialog](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L359), [HabitScreens.showUndo](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L326) → [HabitActions.progress](../android/app/src/main/java/com/habittracker/app/domain/HabitActions.java#L88) or [HabitActions.remove](../android/app/src/main/java/com/habittracker/app/domain/HabitActions.java#L117). See [HabitProgressEvaluator.java](../android/app/src/main/java/com/habittracker/app/domain/HabitProgressEvaluator.java) and [HabitLogDao.java](../android/app/src/main/java/com/habittracker/app/data/db/HabitLogDao.java) |
| Browse history, step through dates, correct past entries | [HabitScreens.showHistory](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L521) → [HabitScreens.step](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L585), [HabitScreens.month](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L613), [HabitScreens.year](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L590) → [HabitActions.correct](../android/app/src/main/java/com/habittracker/app/domain/HabitActions.java#L98) for corrections |
| Restore or permanently delete archived habits | [HabitScreens.archived](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L663) → [HabitActions.restore](../android/app/src/main/java/com/habittracker/app/domain/HabitActions.java#L72) or [HabitActions.delete](../android/app/src/main/java/com/habittracker/app/domain/HabitActions.java#L78) → [HabitRepository.java](../android/app/src/main/java/com/habittracker/app/data/db/HabitRepository.java) |
| Profile, theme, vacation and preferences | [SettingsScreens.profile](../android/app/src/main/java/com/habittracker/app/ui/SettingsScreens.java#L28), [SettingsScreens.settings](../android/app/src/main/java/com/habittracker/app/ui/SettingsScreens.java#L73), [MainActivity.toggleTheme](../android/app/src/main/java/com/habittracker/app/MainActivity.java#L202), [HabitActions.vacation](../android/app/src/main/java/com/habittracker/app/domain/HabitActions.java#L83) → [SettingsRepository.java](../android/app/src/main/java/com/habittracker/app/data/db/SettingsRepository.java) |
| Permissions, system settings, sound picker, backup export or import | [MainActivity.requestNotifications](../android/app/src/main/java/com/habittracker/app/MainActivity.java#L229), [MainActivity.openSystemSettings](../android/app/src/main/java/com/habittracker/app/MainActivity.java#L250), [MainActivity.pickSound](../android/app/src/main/java/com/habittracker/app/MainActivity.java#L269), [MainActivity.backup](../android/app/src/main/java/com/habittracker/app/MainActivity.java#L281) → [MainActivity.onActivityResult](../android/app/src/main/java/com/habittracker/app/MainActivity.java#L295) and [BackupManager.java](../android/app/src/main/java/com/habittracker/app/domain/BackupManager.java) |
| Schedule, receive or silence reminders, mark complete, snooze 15 minutes | [ReminderScheduler.java](../android/app/src/main/java/com/habittracker/app/reminders/ReminderScheduler.java), [ReminderReceiver.java](../android/app/src/main/java/com/habittracker/app/reminders/ReminderReceiver.java), [AlarmRingService.java](../android/app/src/main/java/com/habittracker/app/reminders/AlarmRingService.java), [NotificationActionReceiver.onReceive](../android/app/src/main/java/com/habittracker/app/reminders/NotificationActionReceiver.java#L22). Reboot handling lives in [BootCompletedReceiver.java](../android/app/src/main/java/com/habittracker/app/reminders/BootCompletedReceiver.java) |
| Configure widget, select habit, tap to log, resize or remove | [HabitWidgetSetupActivity.java](../android/app/src/main/java/com/habittracker/app/widget/HabitWidgetSetupActivity.java), [WidgetCards.java](../android/app/src/main/java/com/habittracker/app/widget/WidgetCards.java), [HabitWidgetProvider.onReceive](../android/app/src/main/java/com/habittracker/app/widget/HabitWidgetProvider.java#L50), [HabitWidgetProvider.onAppWidgetOptionsChanged](../android/app/src/main/java/com/habittracker/app/widget/HabitWidgetProvider.java#L44), [HabitWidgetProvider.onDeleted](../android/app/src/main/java/com/habittracker/app/widget/HabitWidgetProvider.java#L142) |
| Sync with MySQL | [SettingsScreens.mysql](../android/app/src/main/java/com/habittracker/app/ui/SettingsScreens.java#L197) and [SettingsScreens.sync](../android/app/src/main/java/com/habittracker/app/ui/SettingsScreens.java#L226) → [MySqlSync.java](../android/app/src/main/java/com/habittracker/app/data/db/MySqlSync.java) → [HabitServer.handle](../database/mysql/HabitServer.java#L35). Room remains the local database |
| Refresh after changes | [MainActivity.onDataChanged](../android/app/src/main/java/com/habittracker/app/MainActivity.java#L138), [MainActivity.refreshData](../android/app/src/main/java/com/habittracker/app/MainActivity.java#L134), [HabitWidgetProvider.requestRefresh](../android/app/src/main/java/com/habittracker/app/widget/HabitWidgetProvider.java#L149). Check [AppDatabase.java](../android/app/src/main/java/com/habittracker/app/data/db/AppDatabase.java) for Room configuration and [HabitRepository.java](../android/app/src/main/java/com/habittracker/app/data/db/HabitRepository.java) for data operations |

[Android component registrations](../android/app/src/main/AndroidManifest.xml) · [Widget card](../android/app/src/main/res/layout/widget_card.xml) · [Widget row](../android/app/src/main/res/layout/widget_habit_row.xml) · [Widget metadata](../android/app/src/main/res/xml)

## JavaFX desktop

| Action | Where to follow it |
|---|---|
| Launch, switch tabs, open settings or archives, go back | [HabitTrackerApp.start](../desktop/src/main/java/com/habittracker/fx/HabitTrackerApp.java#L42), [HabitTrackerApp.navItem](../desktop/src/main/java/com/habittracker/fx/HabitTrackerApp.java#L128), [HabitTrackerApp.openSettings](../desktop/src/main/java/com/habittracker/fx/HabitTrackerApp.java#L76), [HabitTrackerApp.openArchived](../desktop/src/main/java/com/habittracker/fx/HabitTrackerApp.java#L82), [HabitTrackerApp.goBack](../desktop/src/main/java/com/habittracker/fx/HabitTrackerApp.java#L88) → [HabitTrackerApp.refresh](../desktop/src/main/java/com/habittracker/fx/HabitTrackerApp.java#L93) |
| Browse dates, jump to a date, inspect a card or streak | [DashboardView.buildCalendar](../desktop/src/main/java/com/habittracker/fx/ui/DashboardView.java#L180), [DashboardView.pickDate](../desktop/src/main/java/com/habittracker/fx/ui/DashboardView.java#L368), [DashboardView.buildHabitCard](../desktop/src/main/java/com/habittracker/fx/ui/DashboardView.java#L233) → [StreakService.java](../desktop/src/main/java/com/habittracker/fx/data/StreakService.java) |
| Create, edit, change appearance, mode, type or schedule, cancel or save | [HabitEditorDialog.java](../desktop/src/main/java/com/habittracker/fx/ui/HabitEditorDialog.java) → [HabitStore.saveHabit](../desktop/src/main/java/com/habittracker/fx/data/HabitStore.java#L22) on save |
| Complete, undo, mark lapse, adjust amount or edit history | [DashboardView.buildActionButton](../desktop/src/main/java/com/habittracker/fx/ui/DashboardView.java#L310), [DashboardView.adjustValue](../desktop/src/main/java/com/habittracker/fx/ui/DashboardView.java#L344), [DashboardView.saveLog](../desktop/src/main/java/com/habittracker/fx/ui/DashboardView.java#L359), [DashboardView.showHistory](../desktop/src/main/java/com/habittracker/fx/ui/DashboardView.java#L389) → [HabitStore.upsertLog](../desktop/src/main/java/com/habittracker/fx/data/HabitStore.java#L30) or [HabitStore.deleteLogForHabitAndDate](../desktop/src/main/java/com/habittracker/fx/data/HabitStore.java#L31) |
| Archive, restore or delete | [DashboardView.buildHabitCard](../desktop/src/main/java/com/habittracker/fx/ui/DashboardView.java#L233) and [ProfileSettingsView.buildArchived](../desktop/src/main/java/com/habittracker/fx/ui/ProfileSettingsView.java#L139) → [HabitStore.java](../desktop/src/main/java/com/habittracker/fx/data/HabitStore.java) |
| Welcome, profile, theme, vacation and settings | [ProfileSettingsView.showWelcome](../desktop/src/main/java/com/habittracker/fx/ui/ProfileSettingsView.java#L268), [ProfileSettingsView.buildProfile](../desktop/src/main/java/com/habittracker/fx/ui/ProfileSettingsView.java#L43), [ProfileSettingsView.buildSettings](../desktop/src/main/java/com/habittracker/fx/ui/ProfileSettingsView.java#L97) → [SettingsStore.java](../desktop/src/main/java/com/habittracker/fx/data/SettingsStore.java) |
| Export or import backup | [ProfileSettingsView.exportBackup](../desktop/src/main/java/com/habittracker/fx/ui/ProfileSettingsView.java#L236) and [ProfileSettingsView.importBackup](../desktop/src/main/java/com/habittracker/fx/ui/ProfileSettingsView.java#L252) → [BackupService.java](../desktop/src/main/java/com/habittracker/fx/data/BackupService.java) |
| Configure or reconnect MySQL | [ProfileSettingsView.openJdbcDialog](../desktop/src/main/java/com/habittracker/fx/ui/ProfileSettingsView.java#L188) → [HabitTrackerApp.reconnectStore](../desktop/src/main/java/com/habittracker/fx/HabitTrackerApp.java#L71) → [HabitTrackerApp.openStore](../desktop/src/main/java/com/habittracker/fx/HabitTrackerApp.java#L154) |

For each [HabitStore.java](../desktop/src/main/java/com/habittracker/fx/data/HabitStore.java) operation, look up the same method in [LocalJsonHabitStore.java](../desktop/src/main/java/com/habittracker/fx/data/LocalJsonHabitStore.java) for local files or [JdbcHabitStore.java](../desktop/src/main/java/com/habittracker/fx/data/JdbcHabitStore.java) for direct MySQL access. [MySQL schema](../database/mysql/schema.sql) · [v5 upgrade](../database/mysql/upgrade_v5.sql)

## Source index

Each file lists its methods in source order, including nested classes and overloads. The control tables show source excerpts for callback registrations, input fields, event branches and related code. Follow the line link for multiline bodies. Shared button implementations live in [Ui.java](../android/app/src/main/java/com/habittracker/app/ui/Ui.java) and [Theme.java](../desktop/src/main/java/com/habittracker/fx/ui/Theme.java). Labels built from variables appear under their Java names.

### Android · [FocusScreen.java](../android/app/src/main/java/com/habittracker/app/ui/FocusScreen.java)

[FocusScreen 46](../android/app/src/main/java/com/habittracker/app/ui/FocusScreen.java#L46) · [show 51](../android/app/src/main/java/com/habittracker/app/ui/FocusScreen.java#L51) · [chip 115](../android/app/src/main/java/com/habittracker/app/ui/FocusScreen.java#L115) · [ClockFace 134](../android/app/src/main/java/com/habittracker/app/ui/FocusScreen.java#L134) · [onMeasure 145](../android/app/src/main/java/com/habittracker/app/ui/FocusScreen.java#L145) · [DurationDial 171](../android/app/src/main/java/com/habittracker/app/ui/FocusScreen.java#L171) · [onDraw 177](../android/app/src/main/java/com/habittracker/app/ui/FocusScreen.java#L177) · [onTouchEvent 213](../android/app/src/main/java/com/habittracker/app/ui/FocusScreen.java#L213) · [performClick 236](../android/app/src/main/java/com/habittracker/app/ui/FocusScreen.java#L236) · [startLabel 239](../android/app/src/main/java/com/habittracker/app/ui/FocusScreen.java#L239) · [editLength 241](../android/app/src/main/java/com/habittracker/app/ui/FocusScreen.java#L241) · [dialogField 257](../android/app/src/main/java/com/habittracker/app/ui/FocusScreen.java#L257) · [chooseLabel 264](../android/app/src/main/java/com/habittracker/app/ui/FocusScreen.java#L264) · [save 275](../android/app/src/main/java/com/habittracker/app/ui/FocusScreen.java#L275) · [library 288](../android/app/src/main/java/com/habittracker/app/ui/FocusScreen.java#L288) · [clock 344](../android/app/src/main/java/com/habittracker/app/ui/FocusScreen.java#L344) · [dispose 348](../android/app/src/main/java/com/habittracker/app/ui/FocusScreen.java#L348) · [show 363](../android/app/src/main/java/com/habittracker/app/ui/FocusScreen.java#L363) · [initial 427](../android/app/src/main/java/com/habittracker/app/ui/FocusScreen.java#L427) · [elapsedNow 432](../android/app/src/main/java/com/habittracker/app/ui/FocusScreen.java#L432) · [begin 436](../android/app/src/main/java/com/habittracker/app/ui/FocusScreen.java#L436) · [updateTime 442](../android/app/src/main/java/com/habittracker/app/ui/FocusScreen.java#L442) · [run 463](../android/app/src/main/java/com/habittracker/app/ui/FocusScreen.java#L463) · [record 474](../android/app/src/main/java/com/habittracker/app/ui/FocusScreen.java#L474) · [stop 485](../android/app/src/main/java/com/habittracker/app/ui/FocusScreen.java#L485)

| Line | Method | Control or callback |
|---|---|---|
| [55](../android/app/src/main/java/com/habittracker/app/ui/FocusScreen.java#L55) | show | `ui.action(Icon.BOOKMARKS_OUTLINED, "Saved timers", () -> app.open(() -> library("Saved timers")));` |
| [56](../android/app/src/main/java/com/habittracker/app/ui/FocusScreen.java#L56) | show | `ui.action(Icon.BAR_CHART_ROUNDED, "Statistics", () -> app.open(() -> library("Statistics")));` |
| [57](../android/app/src/main/java/com/habittracker/app/ui/FocusScreen.java#L57) | show | `ui.action(Icon.HISTORY, "History", () -> app.open(() -> library("History")));` |
| [59](../android/app/src/main/java/com/habittracker/app/ui/FocusScreen.java#L59) | show | `var start = ui.primary(startLabel(), () -> {` |
| [61](../android/app/src/main/java/com/habittracker/app/ui/FocusScreen.java#L61) | show | `app.open(session::show);` |
| [68](../android/app/src/main/java/com/habittracker/app/ui/FocusScreen.java#L68) | show | `var clock = ui.textButton(clock(minutes * 60L), () -> editLength("Focus length", minutes,` |
| [69](../android/app/src/main/java/com/habittracker/app/ui/FocusScreen.java#L69) | show | `value -> { minutes = value; app.render(); }));` |
| [79](../android/app/src/main/java/com/habittracker/app/ui/FocusScreen.java#L79) | show | `var ring = new DurationDial(value -> {` |
| [88](../android/app/src/main/java/com/habittracker/app/ui/FocusScreen.java#L88) | show | `setupActions.addView(ui.textButton("Break · " + rest + " min",` |
| [89](../android/app/src/main/java/com/habittracker/app/ui/FocusScreen.java#L89) | show | `() -> editLength("Break length", rest, value -> { rest = value; app.render(); })));` |
| [90](../android/app/src/main/java/com/habittracker/app/ui/FocusScreen.java#L90) | show | `setupActions.addView(ui.textButton("Save timer", this::save));` |
| [94](../android/app/src/main/java/com/habittracker/app/ui/FocusScreen.java#L94) | show | `Icon.UNFOLD_MORE, this::chooseLabel);` |
| [104](../android/app/src/main/java/com/habittracker/app/ui/FocusScreen.java#L104) | show | `options.addView(chip("Long break", longRest, checked -> {` |
| [108](../android/app/src/main/java/com/habittracker/app/ui/FocusScreen.java#L108) | show | `options.addView(chip("Auto-start", autoNext, checked -> autoNext = checked));` |
| [111](../android/app/src/main/java/com/habittracker/app/ui/FocusScreen.java#L111) | show | `page.addView(chip("Only count full rounds", fullOnly, checked -> fullOnly = checked));` |
| [116](../android/app/src/main/java/com/habittracker/app/ui/FocusScreen.java#L116) | chip | `var chip = ui.button(label, () -> {});` |
| [119](../android/app/src/main/java/com/habittracker/app/ui/FocusScreen.java#L119) | chip | `chip.setOnClickListener(view -> {` |
| [217](../android/app/src/main/java/com/habittracker/app/ui/FocusScreen.java#L217) | onTouchEvent | `if (action == MotionEvent.ACTION_DOWN) {` |
| [221](../android/app/src/main/java/com/habittracker/app/ui/FocusScreen.java#L221) | onTouchEvent | `if (action == MotionEvent.ACTION_DOWN \|\| action == MotionEvent.ACTION_MOVE) {` |
| [225](../android/app/src/main/java/com/habittracker/app/ui/FocusScreen.java#L225) | onTouchEvent | `if (Math.abs(minutes - next) > 90 && action == MotionEvent.ACTION_MOVE) next = minutes > 90 ? 180 : 1;` |
| [232](../android/app/src/main/java/com/habittracker/app/ui/FocusScreen.java#L232) | onTouchEvent | `if (action == MotionEvent.ACTION_UP) performClick();` |
| [242](../android/app/src/main/java/com/habittracker/app/ui/FocusScreen.java#L242) | editLength | `var input = ui.edit("Minutes", "" + original, InputType.TYPE_CLASS_NUMBER);` |
| [246](../android/app/src/main/java/com/habittracker/app/ui/FocusScreen.java#L246) | editLength | `.setNegativeButton("Cancel", null).setPositiveButton("Set", null).show();` |
| [247](../android/app/src/main/java/com/habittracker/app/ui/FocusScreen.java#L247) | editLength | `dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(view -> {` |
| [265](../android/app/src/main/java/com/habittracker/app/ui/FocusScreen.java#L265) | chooseLabel | `app.run(app.habits::getActiveHabits, habits -> {` |
| [270](../android/app/src/main/java/com/habittracker/app/ui/FocusScreen.java#L270) | chooseLabel | `ui.choose("What are you focusing on?", names, java.util.Arrays.asList(names).indexOf(label),` |
| [271](../android/app/src/main/java/com/habittracker/app/ui/FocusScreen.java#L271) | chooseLabel | `index -> { label = names[index]; app.render(); });` |
| [285](../android/app/src/main/java/com/habittracker/app/ui/FocusScreen.java#L285) | save | `app.run(() -> { app.db.focusDao().save(preset); return null; }, ignored -> ui.toast("Timer saved"));` |
| [292](../android/app/src/main/java/com/habittracker/app/ui/FocusScreen.java#L292) | library | `app.run(() -> app.db.focusDao().presets(), presets -> {` |
| [303](../android/app/src/main/java/com/habittracker/app/ui/FocusScreen.java#L303) | library | `controls.addView(ui.button("Use timer", () -> {` |
| [311](../android/app/src/main/java/com/habittracker/app/ui/FocusScreen.java#L311) | library | `controls.addView(ui.button("Delete timer", () -> app.run(() -> {` |
| [314](../android/app/src/main/java/com/habittracker/app/ui/FocusScreen.java#L314) | library | `}, ignored -> { if (ui.isCurrent(page)) app.render(); })));` |
| [321](../android/app/src/main/java/com/habittracker/app/ui/FocusScreen.java#L321) | library | `app.run(() -> app.db.focusDao().history(), sessions -> {` |
| [328](../android/app/src/main/java/com/habittracker/app/ui/FocusScreen.java#L328) | library | `totals.merge(session.label, session.seconds, Long::sum);` |
| [332](../android/app/src/main/java/com/habittracker/app/ui/FocusScreen.java#L332) | library | `totals.forEach((name, time) -> ui.card(page).addView(ui.text(name + "  ·  " + clock(time), 17)));` |
| [366](../android/app/src/main/java/com/habittracker/app/ui/FocusScreen.java#L366) | show | `app.onBack(this::stop);` |
| [386](../android/app/src/main/java/com/habittracker/app/ui/FocusScreen.java#L386) | show | `toggle = ui.primary("Pause", () -> {` |
| [395](../android/app/src/main/java/com/habittracker/app/ui/FocusScreen.java#L395) | show | `actions.addView(ui.button("Stop", this::stop));` |
| [399](../android/app/src/main/java/com/habittracker/app/ui/FocusScreen.java#L399) | show | `adjustments.addView(ui.button("Restart round", () -> {` |
| [404](../android/app/src/main/java/com/habittracker/app/ui/FocusScreen.java#L404) | show | `adjustments.addView(ui.button("+1 min", () -> { length += 60; run(); }));` |
| [408](../android/app/src/main/java/com/habittracker/app/ui/FocusScreen.java#L408) | show | `var box = new CheckBox(app);` |
| [413](../android/app/src/main/java/com/habittracker/app/ui/FocusScreen.java#L413) | show | `box.setOnCheckedChangeListener((button, checked) -> tasks.put(task.getKey(), checked));` |
| [416](../android/app/src/main/java/com/habittracker/app/ui/FocusScreen.java#L416) | show | `checklist.addView(ui.button("+ List subtask", () -> {` |
| [417](../android/app/src/main/java/com/habittracker/app/ui/FocusScreen.java#L417) | show | `var value = ui.edit("Subtask", "", InputType.TYPE_CLASS_TEXT);` |
| [419](../android/app/src/main/java/com/habittracker/app/ui/FocusScreen.java#L419) | show | `.setNegativeButton("Cancel", null).setPositiveButton("Add", (dialog, which) -> {` |
| [482](../android/app/src/main/java/com/habittracker/app/ui/FocusScreen.java#L482) | record | `app.run(() -> { app.db.focusDao().save(session); return null; }, ignored -> {});` |

### Android · [HabitScreens.java](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java)

[HabitScreens 51](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L51) · [dashboard 56](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L56) · [load 152](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L152) · [habitCard 165](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L165) · [activity 264](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L264) · [selectedDate 318](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L318) · [select 320](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L320) · [showUndo 326](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L326) · [editProgress 337](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L337) · [progressDialog 359](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L359) · [changeAmount 418](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L418) · [timer 425](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L425) · [timerState 450](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L450) · [Countdown 469](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L469) · [remaining 476](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L476) · [toggle 481](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L481) · [reset 492](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L492) · [complete 498](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L498) · [run 503](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L503) · [dispose 516](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L516) · [showHistory 521](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L521) · [History 532](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L532) · [show 534](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L534) · [step 585](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L585) · [year 590](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L590) · [completed 607](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L607) · [month 613](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L613) · [archived 663](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L663) · [toggleVacation 693](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L693) · [mutate 698](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L698) · [scheduleLabel 702](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L702) · [progressLabel 713](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L713) · [label 723](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L723) · [SwipeRow 735](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L735) · [onInterceptTouchEvent 742](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L742) · [onTouchEvent 753](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L753)

| Line | Method | Control or callback |
|---|---|---|
| [59](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L59) | dashboard | `ui.action(Icon.ARCHIVE_OUTLINED, "Archived Habits", app::archives);` |
| [61](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L61) | dashboard | `ui.action(vacation ? Icon.BEACH_ACCESS_ROUNDED : Icon.BEACH_ACCESS_OUTLINED,` |
| [62](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L62) | dashboard | `"Toggle Vacation Mode", this::toggleVacation);` |
| [63](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L63) | dashboard | `ui.action(Icon.SETTINGS_OUTLINED, "Settings", app::settingsScreen);` |
| [67](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L67) | dashboard | `controls.addView(ui.iconButton(Icon.CHEVRON_LEFT, "Previous day", () -> select(selectedDate().minusDays(1))));` |
| [68](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L68) | dashboard | `var dateButton = ui.textButton(date == null ? "Today" : date.toString(),` |
| [69](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L69) | dashboard | `() -> ui.date(selectedDate(), LocalDate.of(2000, 1, 1), LocalDate.now(), this::select));` |
| [72](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L72) | dashboard | `var next = ui.iconButton(Icon.CHEVRON_RIGHT, "Next day", () -> select(selectedDate().plusDays(1)));` |
| [75](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L75) | dashboard | `if (date != null) controls.addView(ui.textButton("Today", () -> select(LocalDate.now())));` |
| [83](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L83) | dashboard | `var button = ui.button(shortDay + "\n" + day.getDayOfMonth(), () -> select(day));` |
| [105](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L105) | dashboard | `var create = ui.peachButton("+  Create Habit", () -> app.editHabit(null));` |
| [110](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L110) | dashboard | `ui.floatingAction(create);` |
| [111](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L111) | dashboard | `Runnable refresh = () -> {` |
| [113](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L113) | dashboard | `app.run(() -> app.db.runInTransaction(() -> load(selected)), rows -> {` |
| [134](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L134) | dashboard | `list.addView(ui.primary("Create Habit", () -> app.editHabit(null)));` |
| [140](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L140) | dashboard | `}, error -> {` |
| [144](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L144) | dashboard | `list.addView(ui.button("Could not load habits. Retry", app::render));` |
| [170](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L170) | habitCard | `var swipe = new SwipeRow(() -> app.editHabit(habit), () -> mutate(() -> app.actions.archive(habit),` |
| [171](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L171) | habitCard | `() -> ui.toast("Habit moved to Archived")));` |
| [198](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L198) | habitCard | `var progress = ui.iconButton(completed ? Icon.CHECK_CIRCLE : Icon.CIRCLE_OUTLINED,` |
| [199](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L199) | habitCard | `action + " · " + habit.title, () -> editProgress(habit, selected, log, false));` |
| [209](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L209) | habitCard | `case "numeric" -> "Numeric";` |
| [210](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L210) | habitCard | `case "timer" -> "Timer";` |
| [211](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L211) | habitCard | `default -> "Boolean";` |
| [219](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L219) | habitCard | `long count = row.history.stream().filter(item -> item.targetEpochDay >= from` |
| [224](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L224) | habitCard | `case "met" -> " (Goal met)";` |
| [225](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L225) | habitCard | `case "missed" -> " (Goal missed)";` |
| [226](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L226) | habitCard | `default -> "";` |
| [243](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L243) | habitCard | `timerState(habit, selected, log).dashboard = countdown -> {` |
| [251](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L251) | habitCard | `() -> showHistory(habit));` |
| [252](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L252) | habitCard | `card.setOnClickListener(view -> { if (progress.isEnabled()) progress.performClick(); });` |
| [253](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L253) | habitCard | `card.setOnLongClickListener(view -> {` |
| [254](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L254) | habitCard | `ui.choose(habit.title, new String[]{"Edit", "Archive", "History"}, -1, index -> {` |
| [256](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L256) | habitCard | `else if (index == 1) mutate(() -> app.actions.archive(habit),` |
| [257](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L257) | habitCard | `() -> ui.toast("Habit moved to Archived"));` |
| [268](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L268) | activity | `statuses.merge(log.targetEpochDay, log.status, (previous, next) ->` |
| [280](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L280) | activity | `grid.setOnClickListener(view -> history.run());` |
| [301](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L301) | activity | `case "completed" -> 0xff31786d;` |
| [302](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L302) | activity | `case "inProgress" -> 0xffecc59e;` |
| [303](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L303) | activity | `case "relapsed" -> 0xffd38c78;` |
| [304](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L304) | activity | `default -> ui.highestSurface();` |
| [331](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L331) | showUndo | `area.addView(ui.button("Undo", () -> mutate(() -> {` |
| [334](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L334) | showUndo | `}, () -> { undo = null; app.render(); })));` |
| [341](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L341) | editProgress | `ui.confirm(relapse ? "Remove this lapse?" : "Log a lapse?", Ui.dateLabel(selected),` |
| [342](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L342) | editProgress | `relapse ? "Remove lapse" : "Log lapse", () -> mutate(() -> {` |
| [345](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L345) | editProgress | `}, () -> {}));` |
| [348](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L348) | editProgress | `mutate(() -> app.actions.progress(habit, selected, checked ? 0 : habit.targetCount, null,` |
| [349](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L349) | editProgress | `checked ? "failed" : "completed"), () -> {` |
| [366](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L366) | progressDialog | `var value = ui.field(fields, "timer".equals(habit.habitType) ? "Seconds" : custom && !habit.customUnit.isBlank()` |
| [383](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L383) | progressDialog | `buttons.addView(ui.button("−1", () -> changeAmount(value, -1, habit.targetCount)));` |
| [384](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L384) | progressDialog | `buttons.addView(ui.button("+1", () -> changeAmount(value, 1, habit.targetCount)));` |
| [385](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L385) | progressDialog | `buttons.addView(ui.button("+5", () -> changeAmount(value, 5, habit.targetCount)));` |
| [386](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L386) | progressDialog | `buttons.addView(ui.button("Complete", () -> value.setText("" + habit.targetCount)));` |
| [390](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L390) | progressDialog | `.setNegativeButton("Cancel", null).setPositiveButton(custom && !historical ? "Save amount" : "Save", null);` |
| [391](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L391) | progressDialog | `if (custom && !historical) builder.setNeutralButton("Add " + habit.amountPerTap, null);` |
| [392](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L392) | progressDialog | `else if (log != null && historical) builder.setNeutralButton("Remove entry", null);` |
| [395](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L395) | progressDialog | `Runnable done = () -> {` |
| [402](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L402) | progressDialog | `dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(view -> {` |
| [407](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L407) | progressDialog | `if (historical) mutate(() -> app.actions.correct(habit, date, amount, status), done);` |
| [408](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L408) | progressDialog | `else mutate(() -> app.actions.progress(habit, date, amount, null, null), done);` |
| [411](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L411) | progressDialog | `if (custom && !historical) dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(view ->` |
| [412](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L412) | progressDialog | `mutate(() -> app.actions.progress(habit, date, null, habit.amountPerTap, null), done));` |
| [413](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L413) | progressDialog | `else if (log != null && historical) dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(view ->` |
| [414](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L414) | progressDialog | `ui.confirm("Remove this entry?", Ui.dateLabel(date), "Remove",` |
| [415](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L415) | progressDialog | `() -> mutate(() -> app.actions.remove(habit, date), done)));` |
| [432](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L432) | timer | `var toggle = ui.button("Start", () -> {});` |
| [434](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L434) | timer | `body.addView(ui.button("Reset", clock::reset));` |
| [436](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L436) | timer | `.setNegativeButton("Close", null).create();` |
| [437](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L437) | timer | `Runnable refresh = () -> {` |
| [443](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L443) | timer | `toggle.setOnClickListener(view -> clock.toggle());` |
| [445](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L445) | timer | `dialog.setOnDismissListener(ignored -> clock.refresh = null);` |
| [499](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L499) | complete | `mutate(() -> app.actions.progress(habit, day, habit.targetCount, null, null),` |
| [500](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L500) | complete | `() -> ui.toast(habit.title + " completed"));` |
| [524](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L524) | showHistory | `app.open(history::show);` |
| [537](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L537) | show | `app.onBack(() -> {` |
| [545](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L545) | show | `var monthButton = ui.button("Month", () -> { year = false; app.render(); });` |
| [546](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L546) | show | `var yearButton = ui.button("Year", () -> { year = true; app.render(); });` |
| [556](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L556) | show | `nav.addView(ui.iconButton(Icon.CHEVRON_LEFT, year ? "Previous year" : "Previous month", () -> step(-1)));` |
| [561](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L561) | show | `var next = ui.iconButton(Icon.CHEVRON_RIGHT, year ? "Next year" : "Next month", () -> step(1));` |
| [570](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L570) | show | `Runnable refresh = () -> app.run(() -> app.habits.getLogsForHabit(habit.id), logs -> {` |
| [575](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L575) | show | `}, error -> {` |
| [578](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L578) | show | `content.addView(ui.button("Could not load history. Retry", app::render));` |
| [602](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L602) | year | `? null : () -> { month = item; year = false; app.render(); });` |
| [635](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L635) | month | `var button = ui.button("" + day, () -> editProgress(habit, selected, log, true));` |
| [651](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L651) | month | `var listed = logs.stream().filter(log -> YearMonth.from(LocalDate.ofEpochDay(log.targetEpochDay)).equals(month))` |
| [652](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L652) | month | `.sorted(Comparator.comparingLong((HabitLogEntity log) -> log.targetEpochDay).reversed())` |
| [658](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L658) | month | `() -> editProgress(habit, day, log, true)));` |
| [665](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L665) | archived | `Runnable refresh = () -> app.run(app.habits::getArchivedHabits, habits -> {` |
| [681](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L681) | archived | `row.addView(ui.iconButton(Icon.UNARCHIVE_OUTLINED, "Restore Habit", () ->` |
| [682](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L682) | archived | `mutate(() -> app.actions.restore(habit), () -> ui.toast(habit.title + " restored to dashboard"))));` |
| [683](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L683) | archived | `row.addView(ui.iconButton(Icon.DELETE_OUTLINE, "Delete Permanently", () -> ui.confirm("Delete Permanently?",` |
| [685](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L685) | archived | `() -> mutate(() -> app.actions.delete(habit), () -> ui.toast("Habit deleted")))));` |
| [695](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L695) | toggleVacation | `mutate(() -> app.actions.vacation(enabled), app::render);` |
| [699](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L699) | mutate | `app.run(() -> { work.run(); return null; }, ignored -> done.run());` |
| [705](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L705) | scheduleLabel | `case "selected_weekdays" -> HabitEditor.weekdayLabels(schedule.weekdaysMask);` |
| [706](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L706) | scheduleLabel | `case "weekly_target" -> schedule.targetCount + " / week";` |
| [707](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L707) | scheduleLabel | `case "monthly_target" -> schedule.targetCount + " / month";` |
| [708](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L708) | scheduleLabel | `case "every_n_days" -> "Every " + schedule.intervalDays + " days";` |
| [709](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L709) | scheduleLabel | `default -> "Daily";` |
| [743](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L743) | onInterceptTouchEvent | `if (event.getActionMasked() == MotionEvent.ACTION_DOWN) {` |
| [749](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L749) | onInterceptTouchEvent | `return event.getActionMasked() == MotionEvent.ACTION_MOVE` |
| [754](../android/app/src/main/java/com/habittracker/app/ui/HabitScreens.java#L754) | onTouchEvent | `if (event.getActionMasked() == MotionEvent.ACTION_UP) {` |

### Android · [HabitEditor.java](../android/app/src/main/java/com/habittracker/app/ui/HabitEditor.java)

[HabitEditor 63](../android/app/src/main/java/com/habittracker/app/ui/HabitEditor.java#L63) · [show 70](../android/app/src/main/java/com/habittracker/app/ui/HabitEditor.java#L70) · [initialize 145](../android/app/src/main/java/com/habittracker/app/ui/HabitEditor.java#L145) · [beforeTextChanged 177](../android/app/src/main/java/com/habittracker/app/ui/HabitEditor.java#L177) · [onTextChanged 178](../android/app/src/main/java/com/habittracker/app/ui/HabitEditor.java#L178) · [afterTextChanged 181](../android/app/src/main/java/com/habittracker/app/ui/HabitEditor.java#L181) · [AppearanceGrid 304](../android/app/src/main/java/com/habittracker/app/ui/HabitEditor.java#L304) · [addOption 309](../android/app/src/main/java/com/habittracker/app/ui/HabitEditor.java#L309) · [onMeasure 317](../android/app/src/main/java/com/habittracker/app/ui/HabitEditor.java#L317) · [addSpacedControl 335](../android/app/src/main/java/com/habittracker/app/ui/HabitEditor.java#L335) · [updateChoice 341](../android/app/src/main/java/com/habittracker/app/ui/HabitEditor.java#L341) · [preset 346](../android/app/src/main/java/com/habittracker/app/ui/HabitEditor.java#L346) · [scheduleControls 359](../android/app/src/main/java/com/habittracker/app/ui/HabitEditor.java#L359) · [reminderControls 397](../android/app/src/main/java/com/habittracker/app/ui/HabitEditor.java#L397) · [advance 432](../android/app/src/main/java/com/habittracker/app/ui/HabitEditor.java#L432) · [target 462](../android/app/src/main/java/com/habittracker/app/ui/HabitEditor.java#L462) · [schedule 471](../android/app/src/main/java/com/habittracker/app/ui/HabitEditor.java#L471) · [save 485](../android/app/src/main/java/com/habittracker/app/ui/HabitEditor.java#L485) · [archive 510](../android/app/src/main/java/com/habittracker/app/ui/HabitEditor.java#L510) · [attach 518](../android/app/src/main/java/com/habittracker/app/ui/HabitEditor.java#L518) · [habitIcon 523](../android/app/src/main/java/com/habittracker/app/ui/HabitEditor.java#L523) · [habitColor 536](../android/app/src/main/java/com/habittracker/app/ui/HabitEditor.java#L536) · [weekdayLabels 541](../android/app/src/main/java/com/habittracker/app/ui/HabitEditor.java#L541)

| Line | Method | Control or callback |
|---|---|---|
| [77](../android/app/src/main/java/com/habittracker/app/ui/HabitEditor.java#L77) | show | `app.run(() -> {` |
| [82](../android/app/src/main/java/com/habittracker/app/ui/HabitEditor.java#L82) | show | `}, schedule -> {` |
| [87](../android/app/src/main/java/com/habittracker/app/ui/HabitEditor.java#L87) | show | `}, error -> {` |
| [91](../android/app/src/main/java/com/habittracker/app/ui/HabitEditor.java#L91) | show | `page.addView(ui.button("Retry loading habit", this::show));` |
| [129](../android/app/src/main/java/com/habittracker/app/ui/HabitEditor.java#L129) | show | `ui.footer(ui.peachButton(step == 2 ? "Save Habit" : "Continue", this::advance));` |
| [130](../android/app/src/main/java/com/habittracker/app/ui/HabitEditor.java#L130) | show | `if (step > 0) app.onBack(() -> { step--; app.render(); });` |
| [135](../android/app/src/main/java/com/habittracker/app/ui/HabitEditor.java#L135) | show | `ui.action(existing.isArchived ? Icon.UNARCHIVE_OUTLINED : Icon.ARCHIVE_OUTLINED,` |
| [136](../android/app/src/main/java/com/habittracker/app/ui/HabitEditor.java#L136) | show | `existing.isArchived ? "Restore habit" : "Archive habit", this::archive);` |
| [138](../android/app/src/main/java/com/habittracker/app/ui/HabitEditor.java#L138) | show | `controls.addView(ui.textButton("Cancel", app::back));` |
| [139](../android/app/src/main/java/com/habittracker/app/ui/HabitEditor.java#L139) | show | `controls.addView(ui.primary("Update Habit", this::advance));` |
| [174](../android/app/src/main/java/com/habittracker/app/ui/HabitEditor.java#L174) | initialize | `title = ui.field(identity, "Habit Title", existing == null ? "" : existing.title, WORDS);` |
| [176](../android/app/src/main/java/com/habittracker/app/ui/HabitEditor.java#L176) | initialize | `title.addTextChangedListener(new TextWatcher() {` |
| [183](../android/app/src/main/java/com/habittracker/app/ui/HabitEditor.java#L183) | initialize | `description = ui.field(identity, "Description (Optional)", existing == null ? "" : existing.description,` |
| [189](../android/app/src/main/java/com/habittracker/app/ui/HabitEditor.java#L189) | initialize | `Runnable appearance = () -> {` |
| [215](../android/app/src/main/java/com/habittracker/app/ui/HabitEditor.java#L215) | initialize | `var action = ui.iconButton(MATERIAL_ICONS[i], ICON_LABELS[i] + " icon", () -> {` |
| [228](../android/app/src/main/java/com/habittracker/app/ui/HabitEditor.java#L228) | initialize | `var action = ui.iconButton(Icon.CHECK, COLORS[i] + " color", () -> {` |
| [249](../android/app/src/main/java/com/habittracker/app/ui/HabitEditor.java#L249) | initialize | `addSpacedControl(custom, ui.button("Choose a measurement preset", this::preset));` |
| [250](../android/app/src/main/java/com/habittracker/app/ui/HabitEditor.java#L250) | initialize | `unit = ui.field(custom, "Unit", existing == null ? "" : existing.customUnit, WORDS);` |
| [251](../android/app/src/main/java/com/habittracker/app/ui/HabitEditor.java#L251) | initialize | `goal = ui.toggle("Set a daily target", existing == null \|\| existing.hasDailyGoal);` |
| [253](../android/app/src/main/java/com/habittracker/app/ui/HabitEditor.java#L253) | initialize | `increment = ui.field(custom, "Amount per tap", existing == null ? "1" : "" + existing.amountPerTap, NUMBER);` |
| [256](../android/app/src/main/java/com/habittracker/app/ui/HabitEditor.java#L256) | initialize | `target = ui.field(count, "Target Count", existing == null \|\| "timer".equals(type) ? "1" : "" + existing.targetCount, NUMBER);` |
| [259](../android/app/src/main/java/com/habittracker/app/ui/HabitEditor.java#L259) | initialize | `duration = ui.field(timer, "Target Duration (seconds)", existing != null && "timer".equals(type)` |
| [264](../android/app/src/main/java/com/habittracker/app/ui/HabitEditor.java#L264) | initialize | `Runnable options = () -> {` |
| [268](../android/app/src/main/java/com/habittracker/app/ui/HabitEditor.java#L268) | initialize | `case "avoid" -> "Clean days count automatically. Log only a lapse.";` |
| [269](../android/app/src/main/java/com/habittracker/app/ui/HabitEditor.java#L269) | initialize | `case "custom" -> "Record an amount with a unit and optional target.";` |
| [270](../android/app/src/main/java/com/habittracker/app/ui/HabitEditor.java#L270) | initialize | `default -> "Check it off when you do it.";` |
| [282](../android/app/src/main/java/com/habittracker/app/ui/HabitEditor.java#L282) | initialize | `goal.setOnCheckedChangeListener((button, checked) -> options.run());` |
| [287](../android/app/src/main/java/com/habittracker/app/ui/HabitEditor.java#L287) | initialize | `modeChoices[i] = ui.button(modeLabels[i], () -> {` |
| [292](../android/app/src/main/java/com/habittracker/app/ui/HabitEditor.java#L292) | initialize | `typeChoices[i] = ui.button(typeLabels[i], () -> { type = TYPES[index]; options.run(); });` |
| [351](../android/app/src/main/java/com/habittracker/app/ui/HabitEditor.java#L351) | preset | `ui.choose("Measurement preset", labels, -1, i -> {` |
| [360](../android/app/src/main/java/com/habittracker/app/ui/HabitEditor.java#L360) | scheduleControls | `var schedule = ui.button("Schedule", () -> {});` |
| [362](../android/app/src/main/java/com/habittracker/app/ui/HabitEditor.java#L362) | scheduleControls | `var days = ui.button("Choose weekdays", () -> {});` |
| [366](../android/app/src/main/java/com/habittracker/app/ui/HabitEditor.java#L366) | scheduleControls | `periodTarget = ui.field(targetGroup, "Completions per period", original == null ? "1" : "" + original.targetCount, NUMBER);` |
| [369](../android/app/src/main/java/com/habittracker/app/ui/HabitEditor.java#L369) | scheduleControls | `interval = ui.field(intervalGroup, "Days between occurrences", original == null ? "1" : "" + original.intervalDays, NUMBER);` |
| [370](../android/app/src/main/java/com/habittracker/app/ui/HabitEditor.java#L370) | scheduleControls | `var starts = ui.button("Schedule starts · " + Ui.dateLabel(effective), () -> {});` |
| [372](../android/app/src/main/java/com/habittracker/app/ui/HabitEditor.java#L372) | scheduleControls | `starts.setOnClickListener(view -> ui.date(effective, LocalDate.of(2000, 1, 1), LocalDate.now().plusDays(3650),` |
| [373](../android/app/src/main/java/com/habittracker/app/ui/HabitEditor.java#L373) | scheduleControls | `date -> { effective = date; starts.setText("Schedule starts · " + Ui.dateLabel(date)); }));` |
| [374](../android/app/src/main/java/com/habittracker/app/ui/HabitEditor.java#L374) | scheduleControls | `Runnable update = () -> {` |
| [381](../android/app/src/main/java/com/habittracker/app/ui/HabitEditor.java#L381) | scheduleControls | `schedule.setOnClickListener(view -> ui.choose("Schedule", SCHEDULE_LABELS,` |
| [382](../android/app/src/main/java/com/habittracker/app/ui/HabitEditor.java#L382) | scheduleControls | `Arrays.asList(SCHEDULES).indexOf(scheduleType), index -> { scheduleType = SCHEDULES[index]; update.run(); }));` |
| [383](../android/app/src/main/java/com/habittracker/app/ui/HabitEditor.java#L383) | scheduleControls | `days.setOnClickListener(view -> {` |
| [387](../android/app/src/main/java/com/habittracker/app/ui/HabitEditor.java#L387) | scheduleControls | `.setMultiChoiceItems(WEEKDAYS, checked, (dialog, index, value) -> checked[index] = value)` |
| [388](../android/app/src/main/java/com/habittracker/app/ui/HabitEditor.java#L388) | scheduleControls | `.setNegativeButton("Cancel", null).setPositiveButton("Set", (dialog, which) -> {` |
| [398](../android/app/src/main/java/com/habittracker/app/ui/HabitEditor.java#L398) | reminderControls | `enabled = ui.toggle("Enable reminder", existing != null && existing.isReminderEnabled);` |
| [403](../android/app/src/main/java/com/habittracker/app/ui/HabitEditor.java#L403) | reminderControls | `var timeButton = ui.button(time.format(DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT)), () -> {});` |
| [404](../android/app/src/main/java/com/habittracker/app/ui/HabitEditor.java#L404) | reminderControls | `timeButton.setOnClickListener(view -> new TimePickerDialog(app, (picker, hour, minute) -> {` |
| [409](../android/app/src/main/java/com/habittracker/app/ui/HabitEditor.java#L409) | reminderControls | `alarm = ui.toggle("Ring like an alarm", existing != null && existing.alarmEnabled);` |
| [414](../android/app/src/main/java/com/habittracker/app/ui/HabitEditor.java#L414) | reminderControls | `var soundButton = ui.button("Alarm sound · " + app.soundName(sound), () -> {});` |
| [416](../android/app/src/main/java/com/habittracker/app/ui/HabitEditor.java#L416) | reminderControls | `soundButton.setOnClickListener(view -> app.pickSound(sound, value -> {` |
| [421](../android/app/src/main/java/com/habittracker/app/ui/HabitEditor.java#L421) | reminderControls | `addSpacedControl(audio, ui.button("Exact alarm settings", () -> {` |
| [423](../android/app/src/main/java/com/habittracker/app/ui/HabitEditor.java#L423) | reminderControls | `else app.openSystemSettings(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM);` |
| [426](../android/app/src/main/java/com/habittracker/app/ui/HabitEditor.java#L426) | reminderControls | `enabled.setOnCheckedChangeListener((button, checked) -> options.setVisibility(checked ? View.VISIBLE : View.GONE));` |
| [427](../android/app/src/main/java/com/habittracker/app/ui/HabitEditor.java#L427) | reminderControls | `alarm.setOnCheckedChangeListener((button, checked) -> audio.setVisibility(checked ? View.VISIBLE : View.GONE));` |
| [447](../android/app/src/main/java/com/habittracker/app/ui/HabitEditor.java#L447) | advance | `app.requestNotifications(granted -> {` |
| [489](../android/app/src/main/java/com/habittracker/app/ui/HabitEditor.java#L489) | save | `case "weekly_target" -> "weekly";` |
| [490](../android/app/src/main/java/com/habittracker/app/ui/HabitEditor.java#L490) | save | `case "monthly_target" -> "monthly";` |
| [491](../android/app/src/main/java/com/habittracker/app/ui/HabitEditor.java#L491) | save | `default -> "daily";` |
| [505](../android/app/src/main/java/com/habittracker/app/ui/HabitEditor.java#L505) | save | `app.run(() -> { app.actions.save(habit, schedule, existing != null); return null; },` |
| [506](../android/app/src/main/java/com/habittracker/app/ui/HabitEditor.java#L506) | save | `ignored -> { if (ui.isCurrent(identity) \|\| ui.isCurrent(reminder)) app.back(); },` |
| [507](../android/app/src/main/java/com/habittracker/app/ui/HabitEditor.java#L507) | save | `error -> { saving = false; app.report(error); });` |
| [511](../android/app/src/main/java/com/habittracker/app/ui/HabitEditor.java#L511) | archive | `app.run(() -> {` |
| [515](../android/app/src/main/java/com/habittracker/app/ui/HabitEditor.java#L515) | archive | `}, ignored -> app.back());` |
| [526](../android/app/src/main/java/com/habittracker/app/ui/HabitEditor.java#L526) | habitIcon | `case "fitness" -> 1;` |
| [527](../android/app/src/main/java/com/habittracker/app/ui/HabitEditor.java#L527) | habitIcon | `case "water" -> 3;` |
| [528](../android/app/src/main/java/com/habittracker/app/ui/HabitEditor.java#L528) | habitIcon | `case "meditation" -> 4;` |
| [529](../android/app/src/main/java/com/habittracker/app/ui/HabitEditor.java#L529) | habitIcon | `case "run" -> 5;` |
| [530](../android/app/src/main/java/com/habittracker/app/ui/HabitEditor.java#L530) | habitIcon | `case "sleep" -> 6;` |
| [531](../android/app/src/main/java/com/habittracker/app/ui/HabitEditor.java#L531) | habitIcon | `default -> 0;` |

### Android · [SettingsScreens.java](../android/app/src/main/java/com/habittracker/app/ui/SettingsScreens.java)

[SettingsScreens 23](../android/app/src/main/java/com/habittracker/app/ui/SettingsScreens.java#L23) · [profile 28](../android/app/src/main/java/com/habittracker/app/ui/SettingsScreens.java#L28) · [settings 73](../android/app/src/main/java/com/habittracker/app/ui/SettingsScreens.java#L73) · [section 117](../android/app/src/main/java/com/habittracker/app/ui/SettingsScreens.java#L117) · [vacation 124](../android/app/src/main/java/com/habittracker/app/ui/SettingsScreens.java#L124) · [welcome 143](../android/app/src/main/java/com/habittracker/app/ui/SettingsScreens.java#L143) · [appFinishWelcome 191](../android/app/src/main/java/com/habittracker/app/ui/SettingsScreens.java#L191) · [mysql 197](../android/app/src/main/java/com/habittracker/app/ui/SettingsScreens.java#L197) · [sync 226](../android/app/src/main/java/com/habittracker/app/ui/SettingsScreens.java#L226)

| Line | Method | Control or callback |
|---|---|---|
| [50](../android/app/src/main/java/com/habittracker/app/ui/SettingsScreens.java#L50) | profile | `Runnable refresh = () -> app.run(() -> app.habits.getActiveHabits().size(), total ->` |
| [54](../android/app/src/main/java/com/habittracker/app/ui/SettingsScreens.java#L54) | profile | `var edit = ui.textButton("Edit profile", () -> {` |
| [55](../android/app/src/main/java/com/habittracker/app/ui/SettingsScreens.java#L55) | profile | `var input = ui.edit("Display name", name, InputType.TYPE_CLASS_TEXT \| InputType.TYPE_TEXT_FLAG_CAP_WORDS);` |
| [58](../android/app/src/main/java/com/habittracker/app/ui/SettingsScreens.java#L58) | profile | `.setNegativeButton("Cancel", null).setPositiveButton("Save", (dialog, which) -> {` |
| [69](../android/app/src/main/java/com/habittracker/app/ui/SettingsScreens.java#L69) | profile | `links.addView(ui.tile(Icon.ARCHIVE_OUTLINED, "Archived habits", null, Icon.CHEVRON_RIGHT, app::archives));` |
| [70](../android/app/src/main/java/com/habittracker/app/ui/SettingsScreens.java#L70) | profile | `links.addView(ui.tile(Icon.SETTINGS_OUTLINED, "Settings", null, Icon.CHEVRON_RIGHT, app::settingsScreen));` |
| [78](../android/app/src/main/java/com/habittracker/app/ui/SettingsScreens.java#L78) | settings | `personal.addView(ui.tile(Icon.SYNC, "MySQL sync", null, Icon.CHEVRON_RIGHT, () -> app.open(this::mysql)));` |
| [80](../android/app/src/main/java/com/habittracker/app/ui/SettingsScreens.java#L80) | settings | `() -> app.open(() -> welcome(false))));` |
| [84](../android/app/src/main/java/com/habittracker/app/ui/SettingsScreens.java#L84) | settings | `"Request system notification permissions", Icon.CHEVRON_RIGHT, () -> app.requestNotifications(granted -> {` |
| [86](../android/app/src/main/java/com/habittracker/app/ui/SettingsScreens.java#L86) | settings | `else ui.confirm("Notifications are off", "Allow Habit Tracker notifications in Android Settings.",` |
| [87](../android/app/src/main/java/com/habittracker/app/ui/SettingsScreens.java#L87) | settings | `"Open Settings", () -> {` |
| [89](../android/app/src/main/java/com/habittracker/app/ui/SettingsScreens.java#L89) | settings | `var intent = new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)` |
| [92](../android/app/src/main/java/com/habittracker/app/ui/SettingsScreens.java#L92) | settings | `} else app.openSystemSettings(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);` |
| [96](../android/app/src/main/java/com/habittracker/app/ui/SettingsScreens.java#L96) | settings | `"Keep reminders working in the background", Icon.CHEVRON_RIGHT, () -> ui.confirm("Battery Optimization Guide",` |
| [100](../android/app/src/main/java/com/habittracker/app/ui/SettingsScreens.java#L100) | settings | `"Open Settings", () -> app.openSystemSettings(Settings.ACTION_APPLICATION_DETAILS_SETTINGS))));` |
| [104](../android/app/src/main/java/com/habittracker/app/ui/SettingsScreens.java#L104) | settings | `Icon.CHEVRON_RIGHT, () -> app.backup(true)));` |
| [106](../android/app/src/main/java/com/habittracker/app/ui/SettingsScreens.java#L106) | settings | `Icon.CHEVRON_RIGHT, () -> ui.confirm("Import Backup",` |
| [107](../android/app/src/main/java/com/habittracker/app/ui/SettingsScreens.java#L107) | settings | `"Merge habits and logs from a Habit Tracker JSON backup.", "Import", () -> app.backup(false))));` |
| [125](../android/app/src/main/java/com/habittracker/app/ui/SettingsScreens.java#L125) | vacation | `var toggle = ui.toggle("", app.settings.isVacationModeEnabled());` |
| [128](../android/app/src/main/java/com/habittracker/app/ui/SettingsScreens.java#L128) | vacation | `"Pause streaks and notifications while away", null, () -> toggle.setChecked(!toggle.isChecked()));` |
| [131](../android/app/src/main/java/com/habittracker/app/ui/SettingsScreens.java#L131) | vacation | `toggle.setOnCheckedChangeListener((button, checked) -> {` |
| [133](../android/app/src/main/java/com/habittracker/app/ui/SettingsScreens.java#L133) | vacation | `app.run(() -> { app.actions.vacation(checked); return null; }, ignored -> toggle.setEnabled(true),` |
| [134](../android/app/src/main/java/com/habittracker/app/ui/SettingsScreens.java#L134) | vacation | `error -> {` |
| [135](../android/app/src/main/java/com/habittracker/app/ui/SettingsScreens.java#L135) | vacation | `toggle.setOnCheckedChangeListener(null);` |
| [147](../android/app/src/main/java/com/habittracker/app/ui/SettingsScreens.java#L147) | welcome | `app.onBack(() -> appFinishWelcome(false));` |
| [148](../android/app/src/main/java/com/habittracker/app/ui/SettingsScreens.java#L148) | welcome | `var skip = ui.textButton("Skip", () -> appFinishWelcome(false));` |
| [188](../android/app/src/main/java/com/habittracker/app/ui/SettingsScreens.java#L188) | welcome | `() -> { if (second) appFinishWelcome(true); else welcome(true); }));` |
| [208](../android/app/src/main/java/com/habittracker/app/ui/SettingsScreens.java#L208) | mysql | `var url = ui.field(page, "Server address", "http://127.0.0.1:8787",` |
| [210](../android/app/src/main/java/com/habittracker/app/ui/SettingsScreens.java#L210) | mysql | `var key = ui.field(page, "Pairing key", "",` |
| [212](../android/app/src/main/java/com/habittracker/app/ui/SettingsScreens.java#L212) | mysql | `page.addView(ui.primary("Connect and sync", () -> {` |
| [221](../android/app/src/main/java/com/habittracker/app/ui/SettingsScreens.java#L221) | mysql | `page.addView(ui.primary("Sync now", () -> sync(page, message, null, null)));` |
| [222](../android/app/src/main/java/com/habittracker/app/ui/SettingsScreens.java#L222) | mysql | `page.addView(ui.button("Disconnect", () -> sync(page, message, "", null)));` |
| [229](../android/app/src/main/java/com/habittracker/app/ui/SettingsScreens.java#L229) | sync | `app.sync.run(url, token, result -> {` |

### Android · [MainActivity.java](../android/app/src/main/java/com/habittracker/app/MainActivity.java)

[onInvalidated 68](../android/app/src/main/java/com/habittracker/app/MainActivity.java#L68) · [onCreate 74](../android/app/src/main/java/com/habittracker/app/MainActivity.java#L74) · [initialize 96](../android/app/src/main/java/com/habittracker/app/MainActivity.java#L96) · [onResume 116](../android/app/src/main/java/com/habittracker/app/MainActivity.java#L116) · [onSaveInstanceState 122](../android/app/src/main/java/com/habittracker/app/MainActivity.java#L122) · [onDestroy 127](../android/app/src/main/java/com/habittracker/app/MainActivity.java#L127) · [refreshData 134](../android/app/src/main/java/com/habittracker/app/MainActivity.java#L134) · [onDataChanged 138](../android/app/src/main/java/com/habittracker/app/MainActivity.java#L138) · [onBack 142](../android/app/src/main/java/com/habittracker/app/MainActivity.java#L142) · [open 146](../android/app/src/main/java/com/habittracker/app/MainActivity.java#L146) · [isHome 151](../android/app/src/main/java/com/habittracker/app/MainActivity.java#L151) · [render 155](../android/app/src/main/java/com/habittracker/app/MainActivity.java#L155) · [back 161](../android/app/src/main/java/com/habittracker/app/MainActivity.java#L161) · [onBackPressed 173](../android/app/src/main/java/com/habittracker/app/MainActivity.java#L173) · [home 178](../android/app/src/main/java/com/habittracker/app/MainActivity.java#L178) · [editHabit 194](../android/app/src/main/java/com/habittracker/app/MainActivity.java#L194) · [archives 199](../android/app/src/main/java/com/habittracker/app/MainActivity.java#L199) · [settingsScreen 200](../android/app/src/main/java/com/habittracker/app/MainActivity.java#L200) · [toggleTheme 202](../android/app/src/main/java/com/habittracker/app/MainActivity.java#L202) · [run 208](../android/app/src/main/java/com/habittracker/app/MainActivity.java#L208) · [run 212](../android/app/src/main/java/com/habittracker/app/MainActivity.java#L212) · [report 223](../android/app/src/main/java/com/habittracker/app/MainActivity.java#L223) · [requestNotifications 229](../android/app/src/main/java/com/habittracker/app/MainActivity.java#L229) · [onRequestPermissionsResult 241](../android/app/src/main/java/com/habittracker/app/MainActivity.java#L241) · [openSystemSettings 250](../android/app/src/main/java/com/habittracker/app/MainActivity.java#L250) · [soundName 258](../android/app/src/main/java/com/habittracker/app/MainActivity.java#L258) · [pickSound 269](../android/app/src/main/java/com/habittracker/app/MainActivity.java#L269) · [backup 281](../android/app/src/main/java/com/habittracker/app/MainActivity.java#L281) · [launchPicker 290](../android/app/src/main/java/com/habittracker/app/MainActivity.java#L290) · [onActivityResult 295](../android/app/src/main/java/com/habittracker/app/MainActivity.java#L295)

| Line | Method | Control or callback |
|---|---|---|
| [70](../android/app/src/main/java/com/habittracker/app/MainActivity.java#L70) | onInvalidated | `runOnUiThread(MainActivity.this::refreshData);` |
| [80](../android/app/src/main/java/com/habittracker/app/MainActivity.java#L80) | onCreate | `android.window.OnBackInvokedDispatcher.PRIORITY_DEFAULT, this::onBackPressed);` |
| [97](../android/app/src/main/java/com/habittracker/app/MainActivity.java#L97) | initialize | `run(() -> {` |
| [103](../android/app/src/main/java/com/habittracker/app/MainActivity.java#L103) | initialize | `}, mysql -> {` |
| [107](../android/app/src/main/java/com/habittracker/app/MainActivity.java#L107) | initialize | `if (!settings.isIntroComplete()) open(() -> settingsScreens.welcome(false));` |
| [108](../android/app/src/main/java/com/habittracker/app/MainActivity.java#L108) | initialize | `}, error -> {` |
| [111](../android/app/src/main/java/com/habittracker/app/MainActivity.java#L111) | initialize | `page.addView(ui.button("Retry", this::initialize));` |
| [128](../android/app/src/main/java/com/habittracker/app/MainActivity.java#L128) | onDestroy | `if (db != null) APP_IO.execute(() -> db.getInvalidationTracker().removeObserver(observer));` |
| [180](../android/app/src/main/java/com/habittracker/app/MainActivity.java#L180) | home | `screens.push(() -> {` |
| [182](../android/app/src/main/java/com/habittracker/app/MainActivity.java#L182) | home | `case 1 -> focus.show();` |
| [183](../android/app/src/main/java/com/habittracker/app/MainActivity.java#L183) | home | `case 2 -> settingsScreens.profile();` |
| [184](../android/app/src/main/java/com/habittracker/app/MainActivity.java#L184) | home | `default -> habitScreens.dashboard();` |
| [186](../android/app/src/main/java/com/habittracker/app/MainActivity.java#L186) | home | `ui.navigation(tab, index -> {` |
| [196](../android/app/src/main/java/com/habittracker/app/MainActivity.java#L196) | editHabit | `open(editor::show);` |
| [199](../android/app/src/main/java/com/habittracker/app/MainActivity.java#L199) | archives | `public void archives() { open(habitScreens::archived); }` |
| [200](../android/app/src/main/java/com/habittracker/app/MainActivity.java#L200) | settingsScreen | `public void settingsScreen() { open(settingsScreens::settings); }` |
| [209](../android/app/src/main/java/com/habittracker/app/MainActivity.java#L209) | run | `run(job, done, this::report);` |
| [213](../android/app/src/main/java/com/habittracker/app/MainActivity.java#L213) | run | `APP_IO.execute(() -> {` |
| [216](../android/app/src/main/java/com/habittracker/app/MainActivity.java#L216) | run | `runOnUiThread(() -> { if (!isDestroyed() && !isFinishing()) done.accept(result); });` |
| [218](../android/app/src/main/java/com/habittracker/app/MainActivity.java#L218) | run | `runOnUiThread(() -> { if (!isDestroyed() && !isFinishing()) failed.accept(error); });` |
| [272](../android/app/src/main/java/com/habittracker/app/MainActivity.java#L272) | pickSound | `Intent picker = new Intent(RingtoneManager.ACTION_RINGTONE_PICKER)` |
| [282](../android/app/src/main/java/com/habittracker/app/MainActivity.java#L282) | backup | `Intent picker = new Intent(export ? Intent.ACTION_CREATE_DOCUMENT : Intent.ACTION_OPEN_DOCUMENT)` |
| [310](../android/app/src/main/java/com/habittracker/app/MainActivity.java#L310) | onActivityResult | `run(() -> {` |
| [311](../android/app/src/main/java/com/habittracker/app/MainActivity.java#L311) | onActivityResult | `String json = db.runInTransaction(() -> backup.exportJson(habits, settings));` |
| [317](../android/app/src/main/java/com/habittracker/app/MainActivity.java#L317) | onActivityResult | `}, ignored -> ui.toast("Backup exported successfully"));` |
| [319](../android/app/src/main/java/com/habittracker/app/MainActivity.java#L319) | onActivityResult | `run(() -> {` |
| [330](../android/app/src/main/java/com/habittracker/app/MainActivity.java#L330) | onActivityResult | `}, imported -> {` |

### Android · [Ui.java](../android/app/src/main/java/com/habittracker/app/ui/Ui.java)

[Ui 45](../android/app/src/main/java/com/habittracker/app/ui/Ui.java#L45) · [dark 47](../android/app/src/main/java/com/habittracker/app/ui/Ui.java#L47) · [background 48](../android/app/src/main/java/com/habittracker/app/ui/Ui.java#L48) · [surface 49](../android/app/src/main/java/com/habittracker/app/ui/Ui.java#L49) · [highSurface 50](../android/app/src/main/java/com/habittracker/app/ui/Ui.java#L50) · [highestSurface 51](../android/app/src/main/java/com/habittracker/app/ui/Ui.java#L51) · [ink 52](../android/app/src/main/java/com/habittracker/app/ui/Ui.java#L52) · [muted 53](../android/app/src/main/java/com/habittracker/app/ui/Ui.java#L53) · [accent 54](../android/app/src/main/java/com/habittracker/app/ui/Ui.java#L54) · [onAccent 55](../android/app/src/main/java/com/habittracker/app/ui/Ui.java#L55) · [selected 56](../android/app/src/main/java/com/habittracker/app/ui/Ui.java#L56) · [onSelected 57](../android/app/src/main/java/com/habittracker/app/ui/Ui.java#L57) · [secondary 58](../android/app/src/main/java/com/habittracker/app/ui/Ui.java#L58) · [outline 59](../android/app/src/main/java/com/habittracker/app/ui/Ui.java#L59) · [faintOutline 60](../android/app/src/main/java/com/habittracker/app/ui/Ui.java#L60) · [peach 61](../android/app/src/main/java/com/habittracker/app/ui/Ui.java#L61) · [peachInk 62](../android/app/src/main/java/com/habittracker/app/ui/Ui.java#L62) · [dp 63](../android/app/src/main/java/com/habittracker/app/ui/Ui.java#L63) · [shape 65](../android/app/src/main/java/com/habittracker/app/ui/Ui.java#L65) · [outlineShape 72](../android/app/src/main/java/com/habittracker/app/ui/Ui.java#L72) · [ripple 78](../android/app/src/main/java/com/habittracker/app/ui/Ui.java#L78) · [gap 83](../android/app/src/main/java/com/habittracker/app/ui/Ui.java#L83) · [icon 87](../android/app/src/main/java/com/habittracker/app/ui/Ui.java#L87) · [icons 96](../android/app/src/main/java/com/habittracker/app/ui/Ui.java#L96) · [icon 102](../android/app/src/main/java/com/habittracker/app/ui/Ui.java#L102) · [iconButton 111](../android/app/src/main/java/com/habittracker/app/ui/Ui.java#L111) · [bodyWidth 122](../android/app/src/main/java/com/habittracker/app/ui/Ui.java#L122) · [PageBody 132](../android/app/src/main/java/com/habittracker/app/ui/Ui.java#L132) · [onMeasure 139](../android/app/src/main/java/com/habittracker/app/ui/Ui.java#L139) · [column 150](../android/app/src/main/java/com/habittracker/app/ui/Ui.java#L150) · [row 156](../android/app/src/main/java/com/habittracker/app/ui/Ui.java#L156) · [weight 162](../android/app/src/main/java/com/habittracker/app/ui/Ui.java#L162) · [fitText 166](../android/app/src/main/java/com/habittracker/app/ui/Ui.java#L166) · [buttonGroup 179](../android/app/src/main/java/com/habittracker/app/ui/Ui.java#L179) · [ButtonGroup 184](../android/app/src/main/java/com/habittracker/app/ui/Ui.java#L184) · [onMeasure 188](../android/app/src/main/java/com/habittracker/app/ui/Ui.java#L188) · [page 213](../android/app/src/main/java/com/habittracker/app/ui/Ui.java#L213) · [page 217](../android/app/src/main/java/com/habittracker/app/ui/Ui.java#L217) · [centeredPage 221](../android/app/src/main/java/com/habittracker/app/ui/Ui.java#L221) · [page 225](../android/app/src/main/java/com/habittracker/app/ui/Ui.java#L225) · [isCurrent 285](../android/app/src/main/java/com/habittracker/app/ui/Ui.java#L285) · [action 289](../android/app/src/main/java/com/habittracker/app/ui/Ui.java#L289) · [action 293](../android/app/src/main/java/com/habittracker/app/ui/Ui.java#L293) · [themeAction 297](../android/app/src/main/java/com/habittracker/app/ui/Ui.java#L297) · [screenColor 302](../android/app/src/main/java/com/habittracker/app/ui/Ui.java#L302) · [footer 310](../android/app/src/main/java/com/habittracker/app/ui/Ui.java#L310) · [floatingAction 317](../android/app/src/main/java/com/habittracker/app/ui/Ui.java#L317) · [photoBackground 324](../android/app/src/main/java/com/habittracker/app/ui/Ui.java#L324) · [navigation 335](../android/app/src/main/java/com/habittracker/app/ui/Ui.java#L335) · [onMeasure 358](../android/app/src/main/java/com/habittracker/app/ui/Ui.java#L358) · [text 377](../android/app/src/main/java/com/habittracker/app/ui/Ui.java#L377) · [detail 386](../android/app/src/main/java/com/habittracker/app/ui/Ui.java#L386) · [heading 392](../android/app/src/main/java/com/habittracker/app/ui/Ui.java#L392) · [button 399](../android/app/src/main/java/com/habittracker/app/ui/Ui.java#L399) · [styleButton 417](../android/app/src/main/java/com/habittracker/app/ui/Ui.java#L417) · [textButton 427](../android/app/src/main/java/com/habittracker/app/ui/Ui.java#L427) · [primary 433](../android/app/src/main/java/com/habittracker/app/ui/Ui.java#L433) · [peachButton 439](../android/app/src/main/java/com/habittracker/app/ui/Ui.java#L439) · [tile 445](../android/app/src/main/java/com/habittracker/app/ui/Ui.java#L445) · [card 469](../android/app/src/main/java/com/habittracker/app/ui/Ui.java#L469) · [edit 479](../android/app/src/main/java/com/habittracker/app/ui/Ui.java#L479) · [field 497](../android/app/src/main/java/com/habittracker/app/ui/Ui.java#L497) · [toggle 508](../android/app/src/main/java/com/habittracker/app/ui/Ui.java#L508) · [choose 521](../android/app/src/main/java/com/habittracker/app/ui/Ui.java#L521) · [confirm 529](../android/app/src/main/java/com/habittracker/app/ui/Ui.java#L529) · [date 534](../android/app/src/main/java/com/habittracker/app/ui/Ui.java#L534) · [dateLabel 542](../android/app/src/main/java/com/habittracker/app/ui/Ui.java#L542) · [number 546](../android/app/src/main/java/com/habittracker/app/ui/Ui.java#L546) · [toast 555](../android/app/src/main/java/com/habittracker/app/ui/Ui.java#L555)

| Line | Method | Control or callback |
|---|---|---|
| [228](../android/app/src/main/java/com/habittracker/app/ui/Ui.java#L228) | page | `root.setOnApplyWindowInsetsListener((view, insets) -> {` |
| [253](../android/app/src/main/java/com/habittracker/app/ui/Ui.java#L253) | page | `if (!app.isHome()) bar.addView(iconButton(Icon.ARROW_BACK, "Back", app::onBackPressed));` |
| [299](../android/app/src/main/java/com/habittracker/app/ui/Ui.java#L299) | themeAction | `dark() ? "Switch to light mode" : "Switch to dark mode", app::toggleTheme);` |
| [352](../android/app/src/main/java/com/habittracker/app/ui/Ui.java#L352) | navigation | `item.setOnClickListener(view -> click.accept(index));` |
| [412](../android/app/src/main/java/com/habittracker/app/ui/Ui.java#L412) | button | `button.setOnClickListener(view -> click.run());` |
| [464](../android/app/src/main/java/com/habittracker/app/ui/Ui.java#L464) | tile | `tile.setOnClickListener(view -> onClick.run());` |
| [480](../android/app/src/main/java/com/habittracker/app/ui/Ui.java#L480) | edit | `var field = new EditText(app);` |
| [523](../android/app/src/main/java/com/habittracker/app/ui/Ui.java#L523) | choose | `.setSingleChoiceItems(options, checked, (dialog, choice) -> {` |
| [526](../android/app/src/main/java/com/habittracker/app/ui/Ui.java#L526) | choose | `}).setNegativeButton("Cancel", null).show();` |
| [531](../android/app/src/main/java/com/habittracker/app/ui/Ui.java#L531) | confirm | `.setNegativeButton("Cancel", null).setPositiveButton(positive, (d, w) -> confirmed.run()).show();` |
| [535](../android/app/src/main/java/com/habittracker/app/ui/Ui.java#L535) | date | `var dialog = new DatePickerDialog(app, (view, y, m, d) -> select.accept(LocalDate.of(y, m + 1, d)),` |

### Desktop · [FocusView.java](../desktop/src/main/java/com/habittracker/fx/ui/FocusView.java)

[FocusView 59](../desktop/src/main/java/com/habittracker/fx/ui/FocusView.java#L59) · [build 64](../desktop/src/main/java/com/habittracker/fx/ui/FocusView.java#L64) · [drawDial 152](../desktop/src/main/java/com/habittracker/fx/ui/FocusView.java#L152) · [updateFromPointer 181](../desktop/src/main/java/com/habittracker/fx/ui/FocusView.java#L181) · [chip 194](../desktop/src/main/java/com/habittracker/fx/ui/FocusView.java#L194) · [startLabel 212](../desktop/src/main/java/com/habittracker/fx/ui/FocusView.java#L212) · [editLength 216](../desktop/src/main/java/com/habittracker/fx/ui/FocusView.java#L216) · [chooseLabel 232](../desktop/src/main/java/com/habittracker/fx/ui/FocusView.java#L232) · [savePreset 257](../desktop/src/main/java/com/habittracker/fx/ui/FocusView.java#L257) · [openLibrary 269](../desktop/src/main/java/com/habittracker/fx/ui/FocusView.java#L269) · [startSession 357](../desktop/src/main/java/com/habittracker/fx/ui/FocusView.java#L357) · [formatClock 470](../desktop/src/main/java/com/habittracker/fx/ui/FocusView.java#L470)

| Line | Method | Control or callback |
|---|---|---|
| [75](../desktop/src/main/java/com/habittracker/fx/ui/FocusView.java#L75) | build | `"Toggle theme", () -> {` |
| [79](../desktop/src/main/java/com/habittracker/fx/ui/FocusView.java#L79) | build | `theme.iconButton(IconGlyph.BOOKMARKS_OUTLINED, "Saved timers", () -> openLibrary("Saved timers")),` |
| [80](../desktop/src/main/java/com/habittracker/fx/ui/FocusView.java#L80) | build | `theme.iconButton(IconGlyph.BAR_CHART_ROUNDED, "Statistics", () -> openLibrary("Statistics")),` |
| [81](../desktop/src/main/java/com/habittracker/fx/ui/FocusView.java#L81) | build | `theme.iconButton(IconGlyph.HISTORY, "History", () -> openLibrary("History")));` |
| [95](../desktop/src/main/java/com/habittracker/fx/ui/FocusView.java#L95) | build | `digits.setOnMouseClicked(e -> editLength("Focus length (minutes)", minutes, MAX_MINUTES, v -> {` |
| [101](../desktop/src/main/java/com/habittracker/fx/ui/FocusView.java#L101) | build | `Button startBtn = theme.primary(startLabel(), this::startSession);` |
| [105](../desktop/src/main/java/com/habittracker/fx/ui/FocusView.java#L105) | build | `Runnable redraw = () -> drawDial(dial, minutes);` |
| [107](../desktop/src/main/java/com/habittracker/fx/ui/FocusView.java#L107) | build | `dial.setOnMousePressed(e -> updateFromPointer(dial, e.getX(), e.getY(), digits, startBtn, redraw));` |
| [108](../desktop/src/main/java/com/habittracker/fx/ui/FocusView.java#L108) | build | `dial.setOnMouseDragged(e -> updateFromPointer(dial, e.getX(), e.getY(), digits, startBtn, redraw));` |
| [116](../desktop/src/main/java/com/habittracker/fx/ui/FocusView.java#L116) | build | `() -> editLength("Break length (minutes)", rest, 60, v -> {` |
| [120](../desktop/src/main/java/com/habittracker/fx/ui/FocusView.java#L120) | build | `theme.textButton("Save timer", this::savePreset));` |
| [124](../desktop/src/main/java/com/habittracker/fx/ui/FocusView.java#L124) | build | `IconGlyph.UNFOLD_MORE, this::chooseLabel);` |
| [133](../desktop/src/main/java/com/habittracker/fx/ui/FocusView.java#L133) | build | `chip("Long break", longRest, on -> {` |
| [138](../desktop/src/main/java/com/habittracker/fx/ui/FocusView.java#L138) | build | `chip("Auto-start", autoNext, on -> autoNext = on));` |
| [141](../desktop/src/main/java/com/habittracker/fx/ui/FocusView.java#L141) | build | `Button fullChip = chip("Only count full rounds", fullOnly, on -> fullOnly = on);` |
| [197](../desktop/src/main/java/com/habittracker/fx/ui/FocusView.java#L197) | chip | `Runnable style = () -> {` |
| [203](../desktop/src/main/java/com/habittracker/fx/ui/FocusView.java#L203) | chip | `b.setOnAction(e -> {` |
| [221](../desktop/src/main/java/com/habittracker/fx/ui/FocusView.java#L221) | editLength | `dialog.showAndWait().ifPresent(raw -> {` |
| [237](../desktop/src/main/java/com/habittracker/fx/ui/FocusView.java#L237) | chooseLabel | `ComboBox<String> box = new ComboBox<>();` |
| [244](../desktop/src/main/java/com/habittracker/fx/ui/FocusView.java#L244) | chooseLabel | `Button ok = theme.primary("Use label", () -> {` |
| [281](../desktop/src/main/java/com/habittracker/fx/ui/FocusView.java#L281) | openLibrary | `case "Saved timers" -> {` |
| [288](../desktop/src/main/java/com/habittracker/fx/ui/FocusView.java#L288) | openLibrary | `theme.textButton("Use", () -> {` |
| [297](../desktop/src/main/java/com/habittracker/fx/ui/FocusView.java#L297) | openLibrary | `theme.iconButton(IconGlyph.DELETE_OUTLINE, "Delete", () -> {` |
| [312](../desktop/src/main/java/com/habittracker/fx/ui/FocusView.java#L312) | openLibrary | `case "Statistics" -> {` |
| [314](../desktop/src/main/java/com/habittracker/fx/ui/FocusView.java#L314) | openLibrary | `long totalSeconds = sessions.stream().mapToLong(FocusSession::seconds).sum();` |
| [319](../desktop/src/main/java/com/habittracker/fx/ui/FocusView.java#L319) | openLibrary | `byLabel.merge(s.label(), (long) s.seconds(), Long::sum);` |
| [331](../desktop/src/main/java/com/habittracker/fx/ui/FocusView.java#L331) | openLibrary | `default -> {` |
| [392](../desktop/src/main/java/com/habittracker/fx/ui/FocusView.java#L392) | startSession | `TextField newTask = new TextField();` |
| [394](../desktop/src/main/java/com/habittracker/fx/ui/FocusView.java#L394) | startSession | `Button addTask = theme.textButton("Add", () -> {` |
| [398](../desktop/src/main/java/com/habittracker/fx/ui/FocusView.java#L398) | startSession | `CheckBox cb = new CheckBox(t);` |
| [400](../desktop/src/main/java/com/habittracker/fx/ui/FocusView.java#L400) | startSession | `cb.setOnAction(ev -> tasks.put(t, cb.isSelected()));` |
| [409](../desktop/src/main/java/com/habittracker/fx/ui/FocusView.java#L409) | startSession | `Runnable finishAndSave = () -> {` |
| [425](../desktop/src/main/java/com/habittracker/fx/ui/FocusView.java#L425) | startSession | `timeline[0] = new Timeline(new KeyFrame(Duration.seconds(1), e -> {` |
| [455](../desktop/src/main/java/com/habittracker/fx/ui/FocusView.java#L455) | startSession | `pauseBtn.setOnAction(e -> {` |
| [461](../desktop/src/main/java/com/habittracker/fx/ui/FocusView.java#L461) | startSession | `stage.setOnCloseRequest(e -> timeline[0].stop());` |

### Desktop · [DashboardView.java](../desktop/src/main/java/com/habittracker/fx/ui/DashboardView.java)

[DashboardView 45](../desktop/src/main/java/com/habittracker/fx/ui/DashboardView.java#L45) · [build 50](../desktop/src/main/java/com/habittracker/fx/ui/DashboardView.java#L50) · [buildCalendar 180](../desktop/src/main/java/com/habittracker/fx/ui/DashboardView.java#L180) · [buildHabitCard 233](../desktop/src/main/java/com/habittracker/fx/ui/DashboardView.java#L233) · [buildActionButton 310](../desktop/src/main/java/com/habittracker/fx/ui/DashboardView.java#L310) · [adjustValue 344](../desktop/src/main/java/com/habittracker/fx/ui/DashboardView.java#L344) · [saveLog 359](../desktop/src/main/java/com/habittracker/fx/ui/DashboardView.java#L359) · [pickDate 368](../desktop/src/main/java/com/habittracker/fx/ui/DashboardView.java#L368) · [showHistory 389](../desktop/src/main/java/com/habittracker/fx/ui/DashboardView.java#L389)

| Line | Method | Control or callback |
|---|---|---|
| [61](../desktop/src/main/java/com/habittracker/fx/ui/DashboardView.java#L61) | build | `"Toggle light/dark theme", () -> {` |
| [65](../desktop/src/main/java/com/habittracker/fx/ui/DashboardView.java#L65) | build | `Button archiveBtn = theme.iconButton(IconGlyph.ARCHIVE_OUTLINED, "Archived habits", app::openArchived);` |
| [68](../desktop/src/main/java/com/habittracker/fx/ui/DashboardView.java#L68) | build | `"Toggle vacation mode", () -> {` |
| [72](../desktop/src/main/java/com/habittracker/fx/ui/DashboardView.java#L72) | build | `Button settingsBtn = theme.iconButton(IconGlyph.SETTINGS_OUTLINED, "Settings", app::openSettings);` |
| [100](../desktop/src/main/java/com/habittracker/fx/ui/DashboardView.java#L100) | build | `Button cta = theme.primary("Create Habit", () -> new HabitEditorDialog(app, null, null).show());` |
| [125](../desktop/src/main/java/com/habittracker/fx/ui/DashboardView.java#L125) | build | `theme.textButton("Undo", () -> {` |
| [171](../desktop/src/main/java/com/habittracker/fx/ui/DashboardView.java#L171) | build | `Button fab = theme.peachButton("+  Create Habit", () -> new HabitEditorDialog(app, null, null).show());` |
| [184](../desktop/src/main/java/com/habittracker/fx/ui/DashboardView.java#L184) | buildCalendar | `Button prev = theme.iconButton(IconGlyph.CHEVRON_LEFT, "Previous day", () -> {` |
| [190](../desktop/src/main/java/com/habittracker/fx/ui/DashboardView.java#L190) | buildCalendar | `: selectedDate.format(SHORT_DATE), this::pickDate);` |
| [193](../desktop/src/main/java/com/habittracker/fx/ui/DashboardView.java#L193) | buildCalendar | `Button next = theme.iconButton(IconGlyph.CHEVRON_RIGHT, "Next day", () -> {` |
| [201](../desktop/src/main/java/com/habittracker/fx/ui/DashboardView.java#L201) | buildCalendar | `controls.getChildren().add(theme.textButton("Today", () -> {` |
| [223](../desktop/src/main/java/com/habittracker/fx/ui/DashboardView.java#L223) | buildCalendar | `pill.setOnAction(e -> {` |
| [276](../desktop/src/main/java/com/habittracker/fx/ui/DashboardView.java#L276) | buildHabitCard | `() -> adjustValue(habit, log, habit.amountPerTap));` |
| [278](../desktop/src/main/java/com/habittracker/fx/ui/DashboardView.java#L278) | buildHabitCard | `() -> adjustValue(habit, log, -habit.amountPerTap));` |
| [283](../desktop/src/main/java/com/habittracker/fx/ui/DashboardView.java#L283) | buildHabitCard | `Button histBtn = theme.iconButton(IconGlyph.HISTORY, "History", () -> showHistory(habit, history));` |
| [285](../desktop/src/main/java/com/habittracker/fx/ui/DashboardView.java#L285) | buildHabitCard | `() -> new HabitEditorDialog(app, habit, rule).show());` |
| [286](../desktop/src/main/java/com/habittracker/fx/ui/DashboardView.java#L286) | buildHabitCard | `Button archBtn = theme.iconButton(IconGlyph.ARCHIVE_OUTLINED, "Archive", () -> {` |
| [295](../desktop/src/main/java/com/habittracker/fx/ui/DashboardView.java#L295) | buildHabitCard | `Button delBtn = theme.iconButton(IconGlyph.DELETE_OUTLINE, "Delete", () -> {` |
| [315](../desktop/src/main/java/com/habittracker/fx/ui/DashboardView.java#L315) | buildActionButton | `lapsed ? "#FFFFFF" : theme.ink(), 16, () -> {` |
| [329](../desktop/src/main/java/com/habittracker/fx/ui/DashboardView.java#L329) | buildActionButton | `() -> {` |
| [373](../desktop/src/main/java/com/habittracker/fx/ui/DashboardView.java#L373) | pickDate | `DatePicker picker = new DatePicker(selectedDate);` |
| [374](../desktop/src/main/java/com/habittracker/fx/ui/DashboardView.java#L374) | pickDate | `Button ok = theme.primary("Go", () -> {` |
| [415](../desktop/src/main/java/com/habittracker/fx/ui/DashboardView.java#L415) | showHistory | `DatePicker datePicker = new DatePicker(selectedDate);` |
| [416](../desktop/src/main/java/com/habittracker/fx/ui/DashboardView.java#L416) | showHistory | `TextField valField = new TextField("1");` |
| [418](../desktop/src/main/java/com/habittracker/fx/ui/DashboardView.java#L418) | showHistory | `Button saveBtn = theme.primary("Log", () -> {` |

### Desktop · [HabitEditorDialog.java](../desktop/src/main/java/com/habittracker/fx/ui/HabitEditorDialog.java)

[HabitEditorDialog 51](../desktop/src/main/java/com/habittracker/fx/ui/HabitEditorDialog.java#L51) · [show 61](../desktop/src/main/java/com/habittracker/fx/ui/HabitEditorDialog.java#L61) · [parsePositive 309](../desktop/src/main/java/com/habittracker/fx/ui/HabitEditorDialog.java#L309)

| Line | Method | Control or callback |
|---|---|---|
| [77](../desktop/src/main/java/com/habittracker/fx/ui/HabitEditorDialog.java#L77) | show | `TextField titleField = new TextField(existing == null ? "" : existing.title);` |
| [79](../desktop/src/main/java/com/habittracker/fx/ui/HabitEditorDialog.java#L79) | show | `TextArea descField = new TextArea(existing == null ? "" : existing.description);` |
| [92](../desktop/src/main/java/com/habittracker/fx/ui/HabitEditorDialog.java#L92) | show | `titleField.textProperty().addListener((obs, oldV, newV) ->` |
| [100](../desktop/src/main/java/com/habittracker/fx/ui/HabitEditorDialog.java#L100) | show | `Runnable style = () -> b.setStyle("-fx-font-family: '" + theme.iconFontFamily()` |
| [105](../desktop/src/main/java/com/habittracker/fx/ui/HabitEditorDialog.java#L105) | show | `b.setOnAction(e -> {` |
| [123](../desktop/src/main/java/com/habittracker/fx/ui/HabitEditorDialog.java#L123) | show | `Runnable style = () -> b.setStyle("-fx-background-color: " + hex + "; -fx-background-radius: 16;"` |
| [127](../desktop/src/main/java/com/habittracker/fx/ui/HabitEditorDialog.java#L127) | show | `b.setOnAction(e -> {` |
| [141](../desktop/src/main/java/com/habittracker/fx/ui/HabitEditorDialog.java#L141) | show | `ComboBox<String> modeBox = new ComboBox<>();` |
| [145](../desktop/src/main/java/com/habittracker/fx/ui/HabitEditorDialog.java#L145) | show | `ComboBox<String> typeBox = new ComboBox<>();` |
| [149](../desktop/src/main/java/com/habittracker/fx/ui/HabitEditorDialog.java#L149) | show | `TextField targetField = new TextField(String.valueOf(existing == null ? 1 : existing.targetCount));` |
| [151](../desktop/src/main/java/com/habittracker/fx/ui/HabitEditorDialog.java#L151) | show | `TextField unitField = new TextField(existing == null ? "" : existing.customUnit);` |
| [153](../desktop/src/main/java/com/habittracker/fx/ui/HabitEditorDialog.java#L153) | show | `TextField perTapField = new TextField(String.valueOf(existing == null ? 1 : existing.amountPerTap));` |
| [155](../desktop/src/main/java/com/habittracker/fx/ui/HabitEditorDialog.java#L155) | show | `CheckBox dailyGoalCheck = new CheckBox("Has daily goal");` |
| [160](../desktop/src/main/java/com/habittracker/fx/ui/HabitEditorDialog.java#L160) | show | `ComboBox<String> scheduleBox = new ComboBox<>();` |
| [163](../desktop/src/main/java/com/habittracker/fx/ui/HabitEditorDialog.java#L163) | show | `TextField periodTargetField = new TextField(String.valueOf(existingSchedule == null ? 3 : existingSchedule.targetCount));` |
| [164](../desktop/src/main/java/com/habittracker/fx/ui/HabitEditorDialog.java#L164) | show | `TextField intervalField = new TextField(String.valueOf(existingSchedule == null ? 2 : existingSchedule.intervalDays));` |
| [165](../desktop/src/main/java/com/habittracker/fx/ui/HabitEditorDialog.java#L165) | show | `DatePicker effectivePicker = new DatePicker(existingSchedule == null` |
| [171](../desktop/src/main/java/com/habittracker/fx/ui/HabitEditorDialog.java#L171) | show | `CheckBox cb = new CheckBox(WEEKDAY_LABELS[i]);` |
| [174](../desktop/src/main/java/com/habittracker/fx/ui/HabitEditorDialog.java#L174) | show | `cb.selectedProperty().addListener((obs, o, on) -> {` |
| [182](../desktop/src/main/java/com/habittracker/fx/ui/HabitEditorDialog.java#L182) | show | `CheckBox reminderCheck = new CheckBox("Enable reminder");` |
| [185](../desktop/src/main/java/com/habittracker/fx/ui/HabitEditorDialog.java#L185) | show | `TextField reminderTime = new TextField(existing == null \|\| existing.reminderTime == null ? "08:00" : existing.reminderTime);` |
| [187](../desktop/src/main/java/com/habittracker/fx/ui/HabitEditorDialog.java#L187) | show | `CheckBox alarmCheck = new CheckBox("Alarm sound enabled");` |
| [191](../desktop/src/main/java/com/habittracker/fx/ui/HabitEditorDialog.java#L191) | show | `Runnable updateVisibility = () -> {` |
| [218](../desktop/src/main/java/com/habittracker/fx/ui/HabitEditorDialog.java#L218) | show | `scheduleBox.setOnAction(e -> updateVisibility.run());` |
| [219](../desktop/src/main/java/com/habittracker/fx/ui/HabitEditorDialog.java#L219) | show | `modeBox.setOnAction(e -> updateVisibility.run());` |
| [220](../desktop/src/main/java/com/habittracker/fx/ui/HabitEditorDialog.java#L220) | show | `typeBox.setOnAction(e -> updateVisibility.run());` |
| [221](../desktop/src/main/java/com/habittracker/fx/ui/HabitEditorDialog.java#L221) | show | `reminderCheck.setOnAction(e -> updateVisibility.run());` |
| [241](../desktop/src/main/java/com/habittracker/fx/ui/HabitEditorDialog.java#L241) | show | `Button cancel = theme.textButton("Cancel", dialog::close);` |
| [242](../desktop/src/main/java/com/habittracker/fx/ui/HabitEditorDialog.java#L242) | show | `Button save = theme.primary(existing == null ? "Create Habit" : "Save Changes", () -> {` |
| [265](../desktop/src/main/java/com/habittracker/fx/ui/HabitEditorDialog.java#L265) | show | `case "weekly_target" -> "weekly";` |
| [266](../desktop/src/main/java/com/habittracker/fx/ui/HabitEditorDialog.java#L266) | show | `case "monthly_target" -> "monthly";` |
| [267](../desktop/src/main/java/com/habittracker/fx/ui/HabitEditorDialog.java#L267) | show | `default -> "daily";` |

### Desktop · [ProfileSettingsView.java](../desktop/src/main/java/com/habittracker/fx/ui/ProfileSettingsView.java)

[ProfileSettingsView 38](../desktop/src/main/java/com/habittracker/fx/ui/ProfileSettingsView.java#L38) · [buildProfile 43](../desktop/src/main/java/com/habittracker/fx/ui/ProfileSettingsView.java#L43) · [buildSettings 97](../desktop/src/main/java/com/habittracker/fx/ui/ProfileSettingsView.java#L97) · [buildArchived 139](../desktop/src/main/java/com/habittracker/fx/ui/ProfileSettingsView.java#L139) · [openJdbcDialog 188](../desktop/src/main/java/com/habittracker/fx/ui/ProfileSettingsView.java#L188) · [exportBackup 236](../desktop/src/main/java/com/habittracker/fx/ui/ProfileSettingsView.java#L236) · [importBackup 252](../desktop/src/main/java/com/habittracker/fx/ui/ProfileSettingsView.java#L252) · [showWelcome 268](../desktop/src/main/java/com/habittracker/fx/ui/ProfileSettingsView.java#L268) · [shell 277](../desktop/src/main/java/com/habittracker/fx/ui/ProfileSettingsView.java#L277) · [sectionLabel 294](../desktop/src/main/java/com/habittracker/fx/ui/ProfileSettingsView.java#L294) · [wrapScroll 301](../desktop/src/main/java/com/habittracker/fx/ui/ProfileSettingsView.java#L301)

| Line | Method | Control or callback |
|---|---|---|
| [68](../desktop/src/main/java/com/habittracker/fx/ui/ProfileSettingsView.java#L68) | buildProfile | `Button editBtn = theme.textButton("Edit profile", () -> {` |
| [73](../desktop/src/main/java/com/habittracker/fx/ui/ProfileSettingsView.java#L73) | buildProfile | `d.showAndWait().ifPresent(val -> {` |
| [83](../desktop/src/main/java/com/habittracker/fx/ui/ProfileSettingsView.java#L83) | buildProfile | `null, () -> {` |
| [88](../desktop/src/main/java/com/habittracker/fx/ui/ProfileSettingsView.java#L88) | buildProfile | `IconGlyph.CHEVRON_RIGHT, app::openArchived),` |
| [90](../desktop/src/main/java/com/habittracker/fx/ui/ProfileSettingsView.java#L90) | buildProfile | `IconGlyph.CHEVRON_RIGHT, app::openSettings));` |
| [107](../desktop/src/main/java/com/habittracker/fx/ui/ProfileSettingsView.java#L107) | buildSettings | `"Theme", theme.dark() ? "Dark mode" : "Light mode", null, () -> {` |
| [112](../desktop/src/main/java/com/habittracker/fx/ui/ProfileSettingsView.java#L112) | buildSettings | `app.settings().isVacationMode() ? "On (grayscale, streaks frozen)" : "Off", null, () -> {` |
| [117](../desktop/src/main/java/com/habittracker/fx/ui/ProfileSettingsView.java#L117) | buildSettings | `IconGlyph.CHEVRON_RIGHT, this::openJdbcDialog),` |
| [119](../desktop/src/main/java/com/habittracker/fx/ui/ProfileSettingsView.java#L119) | buildSettings | `IconGlyph.CHEVRON_RIGHT, this::showWelcome));` |
| [125](../desktop/src/main/java/com/habittracker/fx/ui/ProfileSettingsView.java#L125) | buildSettings | `"Save habits and logs as a JSON file", IconGlyph.CHEVRON_RIGHT, this::exportBackup),` |
| [127](../desktop/src/main/java/com/habittracker/fx/ui/ProfileSettingsView.java#L127) | buildSettings | `"Merge habits and logs from a JSON backup", IconGlyph.CHEVRON_RIGHT, this::importBackup));` |
| [155](../desktop/src/main/java/com/habittracker/fx/ui/ProfileSettingsView.java#L155) | buildArchived | `theme.textButton("Restore", () -> {` |
| [163](../desktop/src/main/java/com/habittracker/fx/ui/ProfileSettingsView.java#L163) | buildArchived | `theme.iconButton(IconGlyph.DELETE_OUTLINE, "Delete permanently", () -> {` |
| [194](../desktop/src/main/java/com/habittracker/fx/ui/ProfileSettingsView.java#L194) | openJdbcDialog | `CheckBox enableJdbc = new CheckBox("Use MySQL 8 directly via JDBC");` |
| [198](../desktop/src/main/java/com/habittracker/fx/ui/ProfileSettingsView.java#L198) | openJdbcDialog | `TextField urlField = new TextField(app.settings().getJdbcUrl());` |
| [199](../desktop/src/main/java/com/habittracker/fx/ui/ProfileSettingsView.java#L199) | openJdbcDialog | `TextField userField = new TextField(app.settings().getJdbcUser());` |
| [205](../desktop/src/main/java/com/habittracker/fx/ui/ProfileSettingsView.java#L205) | openJdbcDialog | `Button testBtn = theme.textButton("Test Connection", () -> {` |
| [216](../desktop/src/main/java/com/habittracker/fx/ui/ProfileSettingsView.java#L216) | openJdbcDialog | `Button saveBtn = theme.primary("Apply & Save", () -> {` |
| [283](../desktop/src/main/java/com/habittracker/fx/ui/ProfileSettingsView.java#L283) | shell | `if (back) header.getChildren().add(theme.iconButton(IconGlyph.ARROW_BACK, "Back", app::goBack));` |
| [286](../desktop/src/main/java/com/habittracker/fx/ui/ProfileSettingsView.java#L286) | shell | `"Toggle theme", () -> {` |

### Desktop · [HabitTrackerApp.java](../desktop/src/main/java/com/habittracker/fx/HabitTrackerApp.java)

[start 42](../desktop/src/main/java/com/habittracker/fx/HabitTrackerApp.java#L42) · [stage 66](../desktop/src/main/java/com/habittracker/fx/HabitTrackerApp.java#L66) · [settings 67](../desktop/src/main/java/com/habittracker/fx/HabitTrackerApp.java#L67) · [store 68](../desktop/src/main/java/com/habittracker/fx/HabitTrackerApp.java#L68) · [theme 69](../desktop/src/main/java/com/habittracker/fx/HabitTrackerApp.java#L69) · [reconnectStore 71](../desktop/src/main/java/com/habittracker/fx/HabitTrackerApp.java#L71) · [openSettings 76](../desktop/src/main/java/com/habittracker/fx/HabitTrackerApp.java#L76) · [openArchived 82](../desktop/src/main/java/com/habittracker/fx/HabitTrackerApp.java#L82) · [goBack 88](../desktop/src/main/java/com/habittracker/fx/HabitTrackerApp.java#L88) · [refresh 93](../desktop/src/main/java/com/habittracker/fx/HabitTrackerApp.java#L93) · [buildBottomNav 114](../desktop/src/main/java/com/habittracker/fx/HabitTrackerApp.java#L114) · [navItem 128](../desktop/src/main/java/com/habittracker/fx/HabitTrackerApp.java#L128) · [openStore 154](../desktop/src/main/java/com/habittracker/fx/HabitTrackerApp.java#L154) · [main 174](../desktop/src/main/java/com/habittracker/fx/HabitTrackerApp.java#L174)

| Line | Method | Control or callback |
|---|---|---|
| [95](../desktop/src/main/java/com/habittracker/fx/HabitTrackerApp.java#L95) | refresh | `case DASHBOARD -> dashboardView.build();` |
| [96](../desktop/src/main/java/com/habittracker/fx/HabitTrackerApp.java#L96) | refresh | `case FOCUS -> focusView.build();` |
| [97](../desktop/src/main/java/com/habittracker/fx/HabitTrackerApp.java#L97) | refresh | `case PROFILE -> profileSettingsView.buildProfile();` |
| [98](../desktop/src/main/java/com/habittracker/fx/HabitTrackerApp.java#L98) | refresh | `case SETTINGS -> profileSettingsView.buildSettings();` |
| [99](../desktop/src/main/java/com/habittracker/fx/HabitTrackerApp.java#L99) | refresh | `case ARCHIVED -> profileSettingsView.buildArchived();` |
| [147](../desktop/src/main/java/com/habittracker/fx/HabitTrackerApp.java#L147) | navItem | `b.setOnAction(e -> {` |

### Desktop · [Theme.java](../desktop/src/main/java/com/habittracker/fx/ui/Theme.java)

[Theme 39](../desktop/src/main/java/com/habittracker/fx/ui/Theme.java#L39) · [dark 51](../desktop/src/main/java/com/habittracker/fx/ui/Theme.java#L51) · [background 52](../desktop/src/main/java/com/habittracker/fx/ui/Theme.java#L52) · [surface 53](../desktop/src/main/java/com/habittracker/fx/ui/Theme.java#L53) · [highSurface 54](../desktop/src/main/java/com/habittracker/fx/ui/Theme.java#L54) · [highestSurface 55](../desktop/src/main/java/com/habittracker/fx/ui/Theme.java#L55) · [dayUnselected 56](../desktop/src/main/java/com/habittracker/fx/ui/Theme.java#L56) · [ink 57](../desktop/src/main/java/com/habittracker/fx/ui/Theme.java#L57) · [muted 58](../desktop/src/main/java/com/habittracker/fx/ui/Theme.java#L58) · [accent 59](../desktop/src/main/java/com/habittracker/fx/ui/Theme.java#L59) · [onAccent 60](../desktop/src/main/java/com/habittracker/fx/ui/Theme.java#L60) · [selected 61](../desktop/src/main/java/com/habittracker/fx/ui/Theme.java#L61) · [onSelected 62](../desktop/src/main/java/com/habittracker/fx/ui/Theme.java#L62) · [faintOutline 63](../desktop/src/main/java/com/habittracker/fx/ui/Theme.java#L63) · [peach 64](../desktop/src/main/java/com/habittracker/fx/ui/Theme.java#L64) · [peachInk 65](../desktop/src/main/java/com/habittracker/fx/ui/Theme.java#L65) · [color 67](../desktop/src/main/java/com/habittracker/fx/ui/Theme.java#L67) · [habitHex 69](../desktop/src/main/java/com/habittracker/fx/ui/Theme.java#L69) · [iconFontFamily 73](../desktop/src/main/java/com/habittracker/fx/ui/Theme.java#L73) · [icon 75](../desktop/src/main/java/com/habittracker/fx/ui/Theme.java#L75) · [heading 82](../desktop/src/main/java/com/habittracker/fx/ui/Theme.java#L82) · [body 90](../desktop/src/main/java/com/habittracker/fx/ui/Theme.java#L90) · [muted 98](../desktop/src/main/java/com/habittracker/fx/ui/Theme.java#L98) · [button 106](../desktop/src/main/java/com/habittracker/fx/ui/Theme.java#L106) · [styleButton 114](../desktop/src/main/java/com/habittracker/fx/ui/Theme.java#L114) · [primary 121](../desktop/src/main/java/com/habittracker/fx/ui/Theme.java#L121) · [peachButton 125](../desktop/src/main/java/com/habittracker/fx/ui/Theme.java#L125) · [textButton 129](../desktop/src/main/java/com/habittracker/fx/ui/Theme.java#L129) · [iconButton 133](../desktop/src/main/java/com/habittracker/fx/ui/Theme.java#L133) · [card 145](../desktop/src/main/java/com/habittracker/fx/ui/Theme.java#L145) · [tile 155](../desktop/src/main/java/com/habittracker/fx/ui/Theme.java#L155) · [spacer 181](../desktop/src/main/java/com/habittracker/fx/ui/Theme.java#L181) · [confirm 187](../desktop/src/main/java/com/habittracker/fx/ui/Theme.java#L187) · [info 195](../desktop/src/main/java/com/habittracker/fx/ui/Theme.java#L195) · [error 202](../desktop/src/main/java/com/habittracker/fx/ui/Theme.java#L202) · [loadImage 209](../desktop/src/main/java/com/habittracker/fx/ui/Theme.java#L209)

| Line | Method | Control or callback |
|---|---|---|
| [110](../desktop/src/main/java/com/habittracker/fx/ui/Theme.java#L110) | button | `if (action != null) b.setOnAction(e -> action.run());` |
| [141](../desktop/src/main/java/com/habittracker/fx/ui/Theme.java#L141) | iconButton | `if (action != null) b.setOnAction(e -> action.run());` |
| [174](../desktop/src/main/java/com/habittracker/fx/ui/Theme.java#L174) | tile | `row.setOnMouseClicked(e -> action.run());` |
| [175](../desktop/src/main/java/com/habittracker/fx/ui/Theme.java#L175) | tile | `row.setOnMouseEntered(e -> row.setStyle("-fx-background-color: " + highSurface() + "; -fx-background-radius: 12;"));` |
| [176](../desktop/src/main/java/com/habittracker/fx/ui/Theme.java#L176) | tile | `row.setOnMouseExited(e -> row.setStyle("-fx-background-color: transparent;"));` |
| [192](../desktop/src/main/java/com/habittracker/fx/ui/Theme.java#L192) | confirm | `return alert.showAndWait().filter(b -> b.getText().equals(confirmLabel)).isPresent();` |

### Android · [AppDatabase.java](../android/app/src/main/java/com/habittracker/app/data/db/AppDatabase.java)

[migrate 28](../android/app/src/main/java/com/habittracker/app/data/db/AppDatabase.java#L28) · [migrate 86](../android/app/src/main/java/com/habittracker/app/data/db/AppDatabase.java#L86) · [migrate 96](../android/app/src/main/java/com/habittracker/app/data/db/AppDatabase.java#L96) · [migrate 109](../android/app/src/main/java/com/habittracker/app/data/db/AppDatabase.java#L109) · [focusDao 126](../android/app/src/main/java/com/habittracker/app/data/db/AppDatabase.java#L126) · [habitDao 127](../android/app/src/main/java/com/habittracker/app/data/db/AppDatabase.java#L127) · [habitLogDao 129](../android/app/src/main/java/com/habittracker/app/data/db/AppDatabase.java#L129) · [habitScheduleDao 131](../android/app/src/main/java/com/habittracker/app/data/db/AppDatabase.java#L131) · [getInstance 133](../android/app/src/main/java/com/habittracker/app/data/db/AppDatabase.java#L133) · [onOpen 143](../android/app/src/main/java/com/habittracker/app/data/db/AppDatabase.java#L143)

### Android · [FocusDao.java](../android/app/src/main/java/com/habittracker/app/data/db/FocusDao.java)

[save 11](../android/app/src/main/java/com/habittracker/app/data/db/FocusDao.java#L11) · [save 14](../android/app/src/main/java/com/habittracker/app/data/db/FocusDao.java#L14) · [presets 17](../android/app/src/main/java/com/habittracker/app/data/db/FocusDao.java#L17) · [remove 20](../android/app/src/main/java/com/habittracker/app/data/db/FocusDao.java#L20) · [history 23](../android/app/src/main/java/com/habittracker/app/data/db/FocusDao.java#L23)

### Android · [FocusPreset.java](../android/app/src/main/java/com/habittracker/app/data/db/FocusPreset.java)

### Android · [FocusSession.java](../android/app/src/main/java/com/habittracker/app/data/db/FocusSession.java)

### Android · [HabitDao.java](../android/app/src/main/java/com/habittracker/app/data/db/HabitDao.java)

[insertHabit 14](../android/app/src/main/java/com/habittracker/app/data/db/HabitDao.java#L14) · [insertHabits 17](../android/app/src/main/java/com/habittracker/app/data/db/HabitDao.java#L17) · [updateHabit 20](../android/app/src/main/java/com/habittracker/app/data/db/HabitDao.java#L20) · [deleteHabit 23](../android/app/src/main/java/com/habittracker/app/data/db/HabitDao.java#L23) · [archiveHabit 26](../android/app/src/main/java/com/habittracker/app/data/db/HabitDao.java#L26) · [restoreHabit 29](../android/app/src/main/java/com/habittracker/app/data/db/HabitDao.java#L29) · [getHabitById 32](../android/app/src/main/java/com/habittracker/app/data/db/HabitDao.java#L32) · [getAllHabits 35](../android/app/src/main/java/com/habittracker/app/data/db/HabitDao.java#L35) · [getActiveHabits 38](../android/app/src/main/java/com/habittracker/app/data/db/HabitDao.java#L38) · [getArchivedHabits 41](../android/app/src/main/java/com/habittracker/app/data/db/HabitDao.java#L41)

### Android · [HabitEntity.java](../android/app/src/main/java/com/habittracker/app/data/db/HabitEntity.java)

[HabitEntity 87](../android/app/src/main/java/com/habittracker/app/data/db/HabitEntity.java#L87)

### Android · [HabitLogDao.java](../android/app/src/main/java/com/habittracker/app/data/db/HabitLogDao.java)

[upsertLog 13](../android/app/src/main/java/com/habittracker/app/data/db/HabitLogDao.java#L13) · [upsertLogs 16](../android/app/src/main/java/com/habittracker/app/data/db/HabitLogDao.java#L16) · [getLogById 19](../android/app/src/main/java/com/habittracker/app/data/db/HabitLogDao.java#L19) · [getLogsForHabit 22](../android/app/src/main/java/com/habittracker/app/data/db/HabitLogDao.java#L22) · [getLogsForDateRange 25](../android/app/src/main/java/com/habittracker/app/data/db/HabitLogDao.java#L25) · [getLogsForDateRangeAndHabits 28](../android/app/src/main/java/com/habittracker/app/data/db/HabitLogDao.java#L28) · [getLogsForHabits 31](../android/app/src/main/java/com/habittracker/app/data/db/HabitLogDao.java#L31) · [getLogsForHabitAndDateRange 34](../android/app/src/main/java/com/habittracker/app/data/db/HabitLogDao.java#L34) · [getLogForHabitAndDate 37](../android/app/src/main/java/com/habittracker/app/data/db/HabitLogDao.java#L37) · [deleteLogForHabitAndDate 40](../android/app/src/main/java/com/habittracker/app/data/db/HabitLogDao.java#L40) · [getAllLogs 43](../android/app/src/main/java/com/habittracker/app/data/db/HabitLogDao.java#L43) · [deleteLog 46](../android/app/src/main/java/com/habittracker/app/data/db/HabitLogDao.java#L46)

### Android · [HabitLogEntity.java](../android/app/src/main/java/com/habittracker/app/data/db/HabitLogEntity.java)

[HabitLogEntity 59](../android/app/src/main/java/com/habittracker/app/data/db/HabitLogEntity.java#L59) · [HabitLogEntity 72](../android/app/src/main/java/com/habittracker/app/data/db/HabitLogEntity.java#L72)

### Android · [HabitRepository.java](../android/app/src/main/java/com/habittracker/app/data/db/HabitRepository.java)

[onTableChanged 18](../android/app/src/main/java/com/habittracker/app/data/db/HabitRepository.java#L18) · [HabitRepository 28](../android/app/src/main/java/com/habittracker/app/data/db/HabitRepository.java#L28) · [setChangeListener 35](../android/app/src/main/java/com/habittracker/app/data/db/HabitRepository.java#L35) · [notifyChange 39](../android/app/src/main/java/com/habittracker/app/data/db/HabitRepository.java#L39) · [createHabit 46](../android/app/src/main/java/com/habittracker/app/data/db/HabitRepository.java#L46) · [updateHabit 51](../android/app/src/main/java/com/habittracker/app/data/db/HabitRepository.java#L51) · [archiveHabit 56](../android/app/src/main/java/com/habittracker/app/data/db/HabitRepository.java#L56) · [restoreHabit 61](../android/app/src/main/java/com/habittracker/app/data/db/HabitRepository.java#L61) · [deleteHabit 66](../android/app/src/main/java/com/habittracker/app/data/db/HabitRepository.java#L66) · [getHabit 72](../android/app/src/main/java/com/habittracker/app/data/db/HabitRepository.java#L72) · [getAllHabits 77](../android/app/src/main/java/com/habittracker/app/data/db/HabitRepository.java#L77) · [getActiveHabits 82](../android/app/src/main/java/com/habittracker/app/data/db/HabitRepository.java#L82) · [getArchivedHabits 87](../android/app/src/main/java/com/habittracker/app/data/db/HabitRepository.java#L87) · [saveHabitLog 92](../android/app/src/main/java/com/habittracker/app/data/db/HabitRepository.java#L92) · [saveHabitLogs 108](../android/app/src/main/java/com/habittracker/app/data/db/HabitRepository.java#L108) · [getHabitLog 127](../android/app/src/main/java/com/habittracker/app/data/db/HabitRepository.java#L127) · [getLogsForHabit 132](../android/app/src/main/java/com/habittracker/app/data/db/HabitRepository.java#L132) · [getLogsForDateRange 137](../android/app/src/main/java/com/habittracker/app/data/db/HabitRepository.java#L137) · [getLogsForHabits 151](../android/app/src/main/java/com/habittracker/app/data/db/HabitRepository.java#L151) · [getLogsForHabitAndDateRange 159](../android/app/src/main/java/com/habittracker/app/data/db/HabitRepository.java#L159) · [getAllLogs 170](../android/app/src/main/java/com/habittracker/app/data/db/HabitRepository.java#L170) · [deleteHabitLog 175](../android/app/src/main/java/com/habittracker/app/data/db/HabitRepository.java#L175) · [runInTransaction 180](../android/app/src/main/java/com/habittracker/app/data/db/HabitRepository.java#L180) · [getScheduleForDate 184](../android/app/src/main/java/com/habittracker/app/data/db/HabitRepository.java#L184) · [getSchedulesForHabit 189](../android/app/src/main/java/com/habittracker/app/data/db/HabitRepository.java#L189) · [saveSchedule 194](../android/app/src/main/java/com/habittracker/app/data/db/HabitRepository.java#L194) · [updateProgressForDate 207](../android/app/src/main/java/com/habittracker/app/data/db/HabitRepository.java#L207) · [getLogForHabitAndDate 211](../android/app/src/main/java/com/habittracker/app/data/db/HabitRepository.java#L211) · [deleteProgressForDate 216](../android/app/src/main/java/com/habittracker/app/data/db/HabitRepository.java#L216)

### Android · [HabitScheduleDao.java](../android/app/src/main/java/com/habittracker/app/data/db/HabitScheduleDao.java)

[upsert 13](../android/app/src/main/java/com/habittracker/app/data/db/HabitScheduleDao.java#L13) · [getForDate 16](../android/app/src/main/java/com/habittracker/app/data/db/HabitScheduleDao.java#L16) · [getForHabit 22](../android/app/src/main/java/com/habittracker/app/data/db/HabitScheduleDao.java#L22) · [closeSchedulesAt 26](../android/app/src/main/java/com/habittracker/app/data/db/HabitScheduleDao.java#L26) · [deleteSchedulesFrom 31](../android/app/src/main/java/com/habittracker/app/data/db/HabitScheduleDao.java#L31)

### Android · [HabitScheduleEntity.java](../android/app/src/main/java/com/habittracker/app/data/db/HabitScheduleEntity.java)

[HabitScheduleEntity 52](../android/app/src/main/java/com/habittracker/app/data/db/HabitScheduleEntity.java#L52)

### Android · [LegacyDriftImporter.java](../android/app/src/main/java/com/habittracker/app/data/db/LegacyDriftImporter.java)

[LegacyDriftImporter 38](../android/app/src/main/java/com/habittracker/app/data/db/LegacyDriftImporter.java#L38) · [importIfNeeded 52](../android/app/src/main/java/com/habittracker/app/data/db/LegacyDriftImporter.java#L52) · [locateLegacyDatabase 75](../android/app/src/main/java/com/habittracker/app/data/db/LegacyDriftImporter.java#L75) · [importDatabase 93](../android/app/src/main/java/com/habittracker/app/data/db/LegacyDriftImporter.java#L93) · [tableExists 116](../android/app/src/main/java/com/habittracker/app/data/db/LegacyDriftImporter.java#L116) · [readHabits 124](../android/app/src/main/java/com/habittracker/app/data/db/LegacyDriftImporter.java#L124) · [readHabitLogs 185](../android/app/src/main/java/com/habittracker/app/data/db/LegacyDriftImporter.java#L185) · [driftTimestampToMillis 225](../android/app/src/main/java/com/habittracker/app/data/db/LegacyDriftImporter.java#L225) · [readLegacyVacationMode 232](../android/app/src/main/java/com/habittracker/app/data/db/LegacyDriftImporter.java#L232) · [readBooleanFromPreferencesPb 265](../android/app/src/main/java/com/habittracker/app/data/db/LegacyDriftImporter.java#L265) · [parseEntry 295](../android/app/src/main/java/com/habittracker/app/data/db/LegacyDriftImporter.java#L295) · [parseValueBoolean 328](../android/app/src/main/java/com/habittracker/app/data/db/LegacyDriftImporter.java#L328) · [readVarint 346](../android/app/src/main/java/com/habittracker/app/data/db/LegacyDriftImporter.java#L346) · [tagPos 358](../android/app/src/main/java/com/habittracker/app/data/db/LegacyDriftImporter.java#L358) · [skipField 366](../android/app/src/main/java/com/habittracker/app/data/db/LegacyDriftImporter.java#L366) · [readAllBytes 382](../android/app/src/main/java/com/habittracker/app/data/db/LegacyDriftImporter.java#L382)

### Android · [MySqlSync.java](../android/app/src/main/java/com/habittracker/app/data/db/MySqlSync.java)

[get 37](../android/app/src/main/java/com/habittracker/app/data/db/MySqlSync.java#L37) · [MySqlSync 42](../android/app/src/main/java/com/habittracker/app/data/db/MySqlSync.java#L42) · [onInvalidated 47](../android/app/src/main/java/com/habittracker/app/data/db/MySqlSync.java#L47) · [setRefresh 51](../android/app/src/main/java/com/habittracker/app/data/db/MySqlSync.java#L51) · [schedule 53](../android/app/src/main/java/com/habittracker/app/data/db/MySqlSync.java#L53) · [status 59](../android/app/src/main/java/com/habittracker/app/data/db/MySqlSync.java#L59) · [run 67](../android/app/src/main/java/com/habittracker/app/data/db/MySqlSync.java#L67) · [valid 89](../android/app/src/main/java/com/habittracker/app/data/db/MySqlSync.java#L89) · [empty 98](../android/app/src/main/java/com/habittracker/app/data/db/MySqlSync.java#L98) · [sync 103](../android/app/src/main/java/com/habittracker/app/data/db/MySqlSync.java#L103) · [message 136](../android/app/src/main/java/com/habittracker/app/data/db/MySqlSync.java#L136) · [snapshot 138](../android/app/src/main/java/com/habittracker/app/data/db/MySqlSync.java#L138) · [hash 160](../android/app/src/main/java/com/habittracker/app/data/db/MySqlSync.java#L160) · [restore 181](../android/app/src/main/java/com/habittracker/app/data/db/MySqlSync.java#L181) · [request 215](../android/app/src/main/java/com/habittracker/app/data/db/MySqlSync.java#L215)

### Android · [SettingsRepository.java](../android/app/src/main/java/com/habittracker/app/data/db/SettingsRepository.java)

[SettingsRepository 23](../android/app/src/main/java/com/habittracker/app/data/db/SettingsRepository.java#L23) · [setChangeListener 28](../android/app/src/main/java/com/habittracker/app/data/db/SettingsRepository.java#L28) · [isVacationModeEnabled 32](../android/app/src/main/java/com/habittracker/app/data/db/SettingsRepository.java#L32) · [setVacationModeEnabled 36](../android/app/src/main/java/com/habittracker/app/data/db/SettingsRepository.java#L36) · [isLegacyImportDone 44](../android/app/src/main/java/com/habittracker/app/data/db/SettingsRepository.java#L44) · [isDarkMode 48](../android/app/src/main/java/com/habittracker/app/data/db/SettingsRepository.java#L48) · [setDarkMode 52](../android/app/src/main/java/com/habittracker/app/data/db/SettingsRepository.java#L52) · [getProfileName 56](../android/app/src/main/java/com/habittracker/app/data/db/SettingsRepository.java#L56) · [setProfileName 60](../android/app/src/main/java/com/habittracker/app/data/db/SettingsRepository.java#L60) · [isIntroComplete 64](../android/app/src/main/java/com/habittracker/app/data/db/SettingsRepository.java#L64) · [completeIntro 68](../android/app/src/main/java/com/habittracker/app/data/db/SettingsRepository.java#L68) · [setLegacyImportDone 72](../android/app/src/main/java/com/habittracker/app/data/db/SettingsRepository.java#L72)

### Android · [SyncConflictException.java](../android/app/src/main/java/com/habittracker/app/data/db/SyncConflictException.java)

[SyncConflictException 6](../android/app/src/main/java/com/habittracker/app/data/db/SyncConflictException.java#L6) · [SyncConflictException 10](../android/app/src/main/java/com/habittracker/app/data/db/SyncConflictException.java#L10)

### Android · [BackupManager.java](../android/app/src/main/java/com/habittracker/app/domain/BackupManager.java)

[ImportResult 32](../android/app/src/main/java/com/habittracker/app/domain/BackupManager.java#L32) · [toMap 37](../android/app/src/main/java/com/habittracker/app/domain/BackupManager.java#L37) · [exportJson 46](../android/app/src/main/java/com/habittracker/app/domain/BackupManager.java#L46) · [importJson 101](../android/app/src/main/java/com/habittracker/app/domain/BackupManager.java#L101) · [requireNonEmptyString 227](../android/app/src/main/java/com/habittracker/app/domain/BackupManager.java#L227)

### Android · [DailyCompletionCalculator.java](../android/app/src/main/java/com/habittracker/app/domain/DailyCompletionCalculator.java)

[DailyCompletionCalculator 28](../android/app/src/main/java/com/habittracker/app/domain/DailyCompletionCalculator.java#L28) · [DailyCompletionCalculator 32](../android/app/src/main/java/com/habittracker/app/domain/DailyCompletionCalculator.java#L32) · [execute 36](../android/app/src/main/java/com/habittracker/app/domain/DailyCompletionCalculator.java#L36) · [calculate 68](../android/app/src/main/java/com/habittracker/app/domain/DailyCompletionCalculator.java#L68)

### Android · [DailyCompletionStats.java](../android/app/src/main/java/com/habittracker/app/domain/DailyCompletionStats.java)

[DailyCompletionStats 10](../android/app/src/main/java/com/habittracker/app/domain/DailyCompletionStats.java#L10)

### Android · [HabitActions.java](../android/app/src/main/java/com/habittracker/app/domain/HabitActions.java)

[HabitActions 22](../android/app/src/main/java/com/habittracker/app/domain/HabitActions.java#L22) · [millis 28](../android/app/src/main/java/com/habittracker/app/domain/HabitActions.java#L28) · [fallbackSchedule 32](../android/app/src/main/java/com/habittracker/app/domain/HabitActions.java#L32) · [schedule 42](../android/app/src/main/java/com/habittracker/app/domain/HabitActions.java#L42) · [save 48](../android/app/src/main/java/com/habittracker/app/domain/HabitActions.java#L48) · [archive 67](../android/app/src/main/java/com/habittracker/app/domain/HabitActions.java#L67) · [restore 72](../android/app/src/main/java/com/habittracker/app/domain/HabitActions.java#L72) · [delete 78](../android/app/src/main/java/com/habittracker/app/domain/HabitActions.java#L78) · [vacation 83](../android/app/src/main/java/com/habittracker/app/domain/HabitActions.java#L83) · [progress 88](../android/app/src/main/java/com/habittracker/app/domain/HabitActions.java#L88) · [correct 98](../android/app/src/main/java/com/habittracker/app/domain/HabitActions.java#L98) · [remove 117](../android/app/src/main/java/com/habittracker/app/domain/HabitActions.java#L117) · [requireEditableDate 122](../android/app/src/main/java/com/habittracker/app/domain/HabitActions.java#L122)

### Android · [HabitProgressEvaluator.java](../android/app/src/main/java/com/habittracker/app/domain/HabitProgressEvaluator.java)

[HabitProgressEvaluator 23](../android/app/src/main/java/com/habittracker/app/domain/HabitProgressEvaluator.java#L23) · [HabitProgressEvaluator 27](../android/app/src/main/java/com/habittracker/app/domain/HabitProgressEvaluator.java#L27) · [logProgress 31](../android/app/src/main/java/com/habittracker/app/domain/HabitProgressEvaluator.java#L31)

### Android · [HabitScheduleEvaluator.java](../android/app/src/main/java/com/habittracker/app/domain/HabitScheduleEvaluator.java)

[HabitScheduleEvaluator 16](../android/app/src/main/java/com/habittracker/app/domain/HabitScheduleEvaluator.java#L16) · [isScheduled 18](../android/app/src/main/java/com/habittracker/app/domain/HabitScheduleEvaluator.java#L18) · [periodStart 37](../android/app/src/main/java/com/habittracker/app/domain/HabitScheduleEvaluator.java#L37) · [periodEnd 48](../android/app/src/main/java/com/habittracker/app/domain/HabitScheduleEvaluator.java#L48) · [periodStatus 59](../android/app/src/main/java/com/habittracker/app/domain/HabitScheduleEvaluator.java#L59)

### Android · [HabitValidationException.java](../android/app/src/main/java/com/habittracker/app/domain/HabitValidationException.java)

[HabitValidationException 6](../android/app/src/main/java/com/habittracker/app/domain/HabitValidationException.java#L6) · [HabitValidationException 10](../android/app/src/main/java/com/habittracker/app/domain/HabitValidationException.java#L10)

### Android · [StreakCalculator.java](../android/app/src/main/java/com/habittracker/app/domain/StreakCalculator.java)

[StreakCalculator 30](../android/app/src/main/java/com/habittracker/app/domain/StreakCalculator.java#L30) · [StreakCalculator 34](../android/app/src/main/java/com/habittracker/app/domain/StreakCalculator.java#L34) · [getZoneId 38](../android/app/src/main/java/com/habittracker/app/domain/StreakCalculator.java#L38) · [execute 43](../android/app/src/main/java/com/habittracker/app/domain/StreakCalculator.java#L43) · [calculateAvoid 67](../android/app/src/main/java/com/habittracker/app/domain/StreakCalculator.java#L67) · [calculateWithSchedules 96](../android/app/src/main/java/com/habittracker/app/domain/StreakCalculator.java#L96) · [scheduleForDay 176](../android/app/src/main/java/com/habittracker/app/domain/StreakCalculator.java#L176) · [countCompletions 188](../android/app/src/main/java/com/habittracker/app/domain/StreakCalculator.java#L188) · [StreakUnit 204](../android/app/src/main/java/com/habittracker/app/domain/StreakCalculator.java#L204) · [calculate 212](../android/app/src/main/java/com/habittracker/app/domain/StreakCalculator.java#L212) · [isScheduledDay 318](../android/app/src/main/java/com/habittracker/app/domain/StreakCalculator.java#L318) · [toLocalDate 329](../android/app/src/main/java/com/habittracker/app/domain/StreakCalculator.java#L329)

### Android · [StreakInfo.java](../android/app/src/main/java/com/habittracker/app/domain/StreakInfo.java)

[StreakInfo 10](../android/app/src/main/java/com/habittracker/app/domain/StreakInfo.java#L10) · [empty 23](../android/app/src/main/java/com/habittracker/app/domain/StreakInfo.java#L23)

### Android · [AlarmRingService.java](../android/app/src/main/java/com/habittracker/app/reminders/AlarmRingService.java)

[stopForHabit 37](../android/app/src/main/java/com/habittracker/app/reminders/AlarmRingService.java#L37) · [onStartCommand 43](../android/app/src/main/java/com/habittracker/app/reminders/AlarmRingService.java#L43) · [soundUri 79](../android/app/src/main/java/com/habittracker/app/reminders/AlarmRingService.java#L79) · [play 86](../android/app/src/main/java/com/habittracker/app/reminders/AlarmRingService.java#L86) · [buildNotification 114](../android/app/src/main/java/com/habittracker/app/reminders/AlarmRingService.java#L114) · [action 138](../android/app/src/main/java/com/habittracker/app/reminders/AlarmRingService.java#L138) · [releasePlayer 148](../android/app/src/main/java/com/habittracker/app/reminders/AlarmRingService.java#L148) · [onDestroy 155](../android/app/src/main/java/com/habittracker/app/reminders/AlarmRingService.java#L155) · [onBind 164](../android/app/src/main/java/com/habittracker/app/reminders/AlarmRingService.java#L164)

| Line | Method | Control or callback |
|---|---|---|
| [34](../android/app/src/main/java/com/habittracker/app/reminders/AlarmRingService.java#L34) | field | `private final Runnable timeout = this::stopSelf;` |
| [97](../android/app/src/main/java/com/habittracker/app/reminders/AlarmRingService.java#L97) | play | `next.setOnPreparedListener(ready -> {` |
| [100](../android/app/src/main/java/com/habittracker/app/reminders/AlarmRingService.java#L100) | play | `next.setOnErrorListener((failed, what, extra) -> {` |
| [127](../android/app/src/main/java/com/habittracker/app/reminders/AlarmRingService.java#L127) | buildNotification | `.setOngoing(true)` |
| [132](../android/app/src/main/java/com/habittracker/app/reminders/AlarmRingService.java#L132) | buildNotification | `.setContentIntent(open)` |
| [133](../android/app/src/main/java/com/habittracker/app/reminders/AlarmRingService.java#L133) | buildNotification | `.addAction(0, "Stop", action(habitId, title, NotificationActionReceiver.ACTION_STOP_ALARM, 1))` |
| [134](../android/app/src/main/java/com/habittracker/app/reminders/AlarmRingService.java#L134) | buildNotification | `.addAction(0, "Snooze 15 min", action(habitId, title, NotificationActionReceiver.ACTION_SNOOZE_15M, 2))` |

### Android · [BootCompletedReceiver.java](../android/app/src/main/java/com/habittracker/app/reminders/BootCompletedReceiver.java)

[onReceive 16](../android/app/src/main/java/com/habittracker/app/reminders/BootCompletedReceiver.java#L16)

| Line | Method | Control or callback |
|---|---|---|
| [20](../android/app/src/main/java/com/habittracker/app/reminders/BootCompletedReceiver.java#L20) | onReceive | `if (!Intent.ACTION_BOOT_COMPLETED.equals(action)` |
| [21](../android/app/src/main/java/com/habittracker/app/reminders/BootCompletedReceiver.java#L21) | onReceive | `&& !Intent.ACTION_TIME_CHANGED.equals(action)` |
| [22](../android/app/src/main/java/com/habittracker/app/reminders/BootCompletedReceiver.java#L22) | onReceive | `&& !Intent.ACTION_TIMEZONE_CHANGED.equals(action)` |
| [23](../android/app/src/main/java/com/habittracker/app/reminders/BootCompletedReceiver.java#L23) | onReceive | `&& !android.app.AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED.equals(action)` |
| [24](../android/app/src/main/java/com/habittracker/app/reminders/BootCompletedReceiver.java#L24) | onReceive | `&& !Intent.ACTION_MY_PACKAGE_REPLACED.equals(action)` |
| [31](../android/app/src/main/java/com/habittracker/app/reminders/BootCompletedReceiver.java#L31) | onReceive | `AppDatabase.databaseWriteExecutor.execute(() -> {` |

### Android · [NotificationActionReceiver.java](../android/app/src/main/java/com/habittracker/app/reminders/NotificationActionReceiver.java)

[onReceive 22](../android/app/src/main/java/com/habittracker/app/reminders/NotificationActionReceiver.java#L22)

| Line | Method | Control or callback |
|---|---|---|
| [18](../android/app/src/main/java/com/habittracker/app/reminders/NotificationActionReceiver.java#L18) | field | `public static final String ACTION_MARK_COMPLETE = "com.habittracker.app.ACTION_MARK_COMPLETE";` |
| [19](../android/app/src/main/java/com/habittracker/app/reminders/NotificationActionReceiver.java#L19) | field | `public static final String ACTION_SNOOZE_15M = "com.habittracker.app.ACTION_SNOOZE_15M";` |
| [20](../android/app/src/main/java/com/habittracker/app/reminders/NotificationActionReceiver.java#L20) | field | `public static final String ACTION_STOP_ALARM = "com.habittracker.app.ACTION_STOP_ALARM";` |
| [32](../android/app/src/main/java/com/habittracker/app/reminders/NotificationActionReceiver.java#L32) | onReceive | `if (ACTION_STOP_ALARM.equals(action)) return;` |
| [40](../android/app/src/main/java/com/habittracker/app/reminders/NotificationActionReceiver.java#L40) | onReceive | `if (ACTION_MARK_COMPLETE.equals(action)) {` |
| [42](../android/app/src/main/java/com/habittracker/app/reminders/NotificationActionReceiver.java#L42) | onReceive | `AppDatabase.databaseWriteExecutor.execute(() -> {` |
| [54](../android/app/src/main/java/com/habittracker/app/reminders/NotificationActionReceiver.java#L54) | onReceive | `} else if (ACTION_SNOOZE_15M.equals(action)) {` |

### Android · [ReminderReceiver.java](../android/app/src/main/java/com/habittracker/app/reminders/ReminderReceiver.java)

[onReceive 21](../android/app/src/main/java/com/habittracker/app/reminders/ReminderReceiver.java#L21)

| Line | Method | Control or callback |
|---|---|---|
| [42](../android/app/src/main/java/com/habittracker/app/reminders/ReminderReceiver.java#L42) | onReceive | `AppDatabase.databaseWriteExecutor.execute(() -> {` |

### Android · [ReminderScheduler.java](../android/app/src/main/java/com/habittracker/app/reminders/ReminderScheduler.java)

[ReminderScheduler 51](../android/app/src/main/java/com/habittracker/app/reminders/ReminderScheduler.java#L51) · [ReminderScheduler 55](../android/app/src/main/java/com/habittracker/app/reminders/ReminderScheduler.java#L55) · [getNotificationId 60](../android/app/src/main/java/com/habittracker/app/reminders/ReminderScheduler.java#L60) · [getSnoozeNotificationId 66](../android/app/src/main/java/com/habittracker/app/reminders/ReminderScheduler.java#L66) · [ensureNotificationChannel 70](../android/app/src/main/java/com/habittracker/app/reminders/ReminderScheduler.java#L70) · [hasNotificationPermission 87](../android/app/src/main/java/com/habittracker/app/reminders/ReminderScheduler.java#L87) · [canScheduleExactAlarms 98](../android/app/src/main/java/com/habittracker/app/reminders/ReminderScheduler.java#L98) · [computeNextReminderTime 104](../android/app/src/main/java/com/habittracker/app/reminders/ReminderScheduler.java#L104) · [computeNextReminderTime 109](../android/app/src/main/java/com/habittracker/app/reminders/ReminderScheduler.java#L109) · [scheduleForHabit 158](../android/app/src/main/java/com/habittracker/app/reminders/ReminderScheduler.java#L158) · [scheduleAlarm 181](../android/app/src/main/java/com/habittracker/app/reminders/ReminderScheduler.java#L181) · [scheduleAlarm 190](../android/app/src/main/java/com/habittracker/app/reminders/ReminderScheduler.java#L190) · [scheduleAlarm 195](../android/app/src/main/java/com/habittracker/app/reminders/ReminderScheduler.java#L195) · [cancelHabitReminder 239](../android/app/src/main/java/com/habittracker/app/reminders/ReminderScheduler.java#L239) · [cancelNotification 245](../android/app/src/main/java/com/habittracker/app/reminders/ReminderScheduler.java#L245) · [cancelAllNotifications 267](../android/app/src/main/java/com/habittracker/app/reminders/ReminderScheduler.java#L267) · [reconcileReminders 279](../android/app/src/main/java/com/habittracker/app/reminders/ReminderScheduler.java#L279) · [showNotificationNow 296](../android/app/src/main/java/com/habittracker/app/reminders/ReminderScheduler.java#L296)

| Line | Method | Control or callback |
|---|---|---|
| [321](../android/app/src/main/java/com/habittracker/app/reminders/ReminderScheduler.java#L321) | showNotificationNow | `.setContentIntent(contentIntent);` |
| [325](../android/app/src/main/java/com/habittracker/app/reminders/ReminderScheduler.java#L325) | showNotificationNow | `completeIntent.setAction(NotificationActionReceiver.ACTION_MARK_COMPLETE);` |
| [336](../android/app/src/main/java/com/habittracker/app/reminders/ReminderScheduler.java#L336) | showNotificationNow | `snoozeIntent.setAction(NotificationActionReceiver.ACTION_SNOOZE_15M);` |
| [346](../android/app/src/main/java/com/habittracker/app/reminders/ReminderScheduler.java#L346) | showNotificationNow | `builder.addAction(0, "Mark Complete", completePending);` |
| [347](../android/app/src/main/java/com/habittracker/app/reminders/ReminderScheduler.java#L347) | showNotificationNow | `builder.addAction(0, "Snooze 15m", snoozePending);` |

### Android · [Icon.java](../android/app/src/main/java/com/habittracker/app/ui/Icon.java)

[Icon 60](../android/app/src/main/java/com/habittracker/app/ui/Icon.java#L60)

### Android · [HabitMeasurementWidget.java](../android/app/src/main/java/com/habittracker/app/widget/HabitMeasurementWidget.java)

[kind 4](../android/app/src/main/java/com/habittracker/app/widget/HabitMeasurementWidget.java#L4)

### Android · [HabitTimelineWidget.java](../android/app/src/main/java/com/habittracker/app/widget/HabitTimelineWidget.java)

[kind 4](../android/app/src/main/java/com/habittracker/app/widget/HabitTimelineWidget.java#L4)

### Android · [HabitVisibilityWidget.java](../android/app/src/main/java/com/habittracker/app/widget/HabitVisibilityWidget.java)

[kind 4](../android/app/src/main/java/com/habittracker/app/widget/HabitVisibilityWidget.java#L4)

### Android · [HabitWidgetProvider.java](../android/app/src/main/java/com/habittracker/app/widget/HabitWidgetProvider.java)

[kind 32](../android/app/src/main/java/com/habittracker/app/widget/HabitWidgetProvider.java#L32) · [onUpdate 36](../android/app/src/main/java/com/habittracker/app/widget/HabitWidgetProvider.java#L36) · [onAppWidgetOptionsChanged 44](../android/app/src/main/java/com/habittracker/app/widget/HabitWidgetProvider.java#L44) · [onReceive 50](../android/app/src/main/java/com/habittracker/app/widget/HabitWidgetProvider.java#L50) · [runAsync 87](../android/app/src/main/java/com/habittracker/app/widget/HabitWidgetProvider.java#L87) · [render 100](../android/app/src/main/java/com/habittracker/app/widget/HabitWidgetProvider.java#L100) · [repository 105](../android/app/src/main/java/com/habittracker/app/widget/HabitWidgetProvider.java#L105) · [isMeasured 109](../android/app/src/main/java/com/habittracker/app/widget/HabitWidgetProvider.java#L109) · [logAction 113](../android/app/src/main/java/com/habittracker/app/widget/HabitWidgetProvider.java#L113) · [listAction 124](../android/app/src/main/java/com/habittracker/app/widget/HabitWidgetProvider.java#L124) · [selectHabit 132](../android/app/src/main/java/com/habittracker/app/widget/HabitWidgetProvider.java#L132) · [selectedHabit 137](../android/app/src/main/java/com/habittracker/app/widget/HabitWidgetProvider.java#L137) · [onDeleted 142](../android/app/src/main/java/com/habittracker/app/widget/HabitWidgetProvider.java#L142) · [requestRefresh 149](../android/app/src/main/java/com/habittracker/app/widget/HabitWidgetProvider.java#L149) · [buildRemoteViews 162](../android/app/src/main/java/com/habittracker/app/widget/HabitWidgetProvider.java#L162)

| Line | Method | Control or callback |
|---|---|---|
| [26](../android/app/src/main/java/com/habittracker/app/widget/HabitWidgetProvider.java#L26) | field | `private static final String ACTION_LOG = "com.habittracker.app.widget.LOG_TODAY";` |
| [38](../android/app/src/main/java/com/habittracker/app/widget/HabitWidgetProvider.java#L38) | onUpdate | `runAsync(() -> {` |
| [52](../android/app/src/main/java/com/habittracker/app/widget/HabitWidgetProvider.java#L52) | onReceive | `if (!ACTION_LOG.equals(intent.getAction())) {` |
| [59](../android/app/src/main/java/com/habittracker/app/widget/HabitWidgetProvider.java#L59) | onReceive | `runAsync(() -> {` |
| [63](../android/app/src/main/java/com/habittracker/app/widget/HabitWidgetProvider.java#L63) | onReceive | `repository.runInTransaction(() -> {` |
| [89](../android/app/src/main/java/com/habittracker/app/widget/HabitWidgetProvider.java#L89) | runAsync | `AppDatabase.databaseWriteExecutor.execute(() -> {` |
| [115](../android/app/src/main/java/com/habittracker/app/widget/HabitWidgetProvider.java#L115) | logAction | `Intent intent = new Intent(context, receiver).setAction(ACTION_LOG)` |
| [125](../android/app/src/main/java/com/habittracker/app/widget/HabitWidgetProvider.java#L125) | listAction | `Intent intent = new Intent(context, receiver).setAction(ACTION_LOG)` |
| [156](../android/app/src/main/java/com/habittracker/app/widget/HabitWidgetProvider.java#L156) | requestRefresh | `.setAction(AppWidgetManager.ACTION_APPWIDGET_UPDATE)` |

### Android · [HabitWidgetSetupActivity.java](../android/app/src/main/java/com/habittracker/app/widget/HabitWidgetSetupActivity.java)

[onCreate 23](../android/app/src/main/java/com/habittracker/app/widget/HabitWidgetSetupActivity.java#L23) · [saveSelection 94](../android/app/src/main/java/com/habittracker/app/widget/HabitWidgetSetupActivity.java#L94)

| Line | Method | Control or callback |
|---|---|---|
| [61](../android/app/src/main/java/com/habittracker/app/widget/HabitWidgetSetupActivity.java#L61) | onCreate | `AppDatabase.databaseWriteExecutor.execute(() -> {` |
| [65](../android/app/src/main/java/com/habittracker/app/widget/HabitWidgetSetupActivity.java#L65) | onCreate | `if (measurement) habits.removeIf(habit -> !HabitWidgetProvider.isMeasured(habit));` |
| [66](../android/app/src/main/java/com/habittracker/app/widget/HabitWidgetSetupActivity.java#L66) | onCreate | `runOnUiThread(() -> {` |
| [80](../android/app/src/main/java/com/habittracker/app/widget/HabitWidgetSetupActivity.java#L80) | onCreate | `button.setOnClickListener(view -> {` |
| [89](../android/app/src/main/java/com/habittracker/app/widget/HabitWidgetSetupActivity.java#L89) | onCreate | `runOnUiThread(() -> status.setText("Could not load habits. Reopen widget setup to retry."));` |
| [97](../android/app/src/main/java/com/habittracker/app/widget/HabitWidgetSetupActivity.java#L97) | saveSelection | `AppDatabase.databaseWriteExecutor.execute(() -> {` |
| [102](../android/app/src/main/java/com/habittracker/app/widget/HabitWidgetSetupActivity.java#L102) | saveSelection | `runOnUiThread(() -> {` |
| [107](../android/app/src/main/java/com/habittracker/app/widget/HabitWidgetSetupActivity.java#L107) | saveSelection | `runOnUiThread(() -> {` |

### Android · [WidgetCards.java](../android/app/src/main/java/com/habittracker/app/widget/WidgetCards.java)

[WidgetCards 41](../android/app/src/main/java/com/habittracker/app/widget/WidgetCards.java#L41) · [render 43](../android/app/src/main/java/com/habittracker/app/widget/WidgetCards.java#L43) · [renderChart 61](../android/app/src/main/java/com/habittracker/app/widget/WidgetCards.java#L61) · [renderList 111](../android/app/src/main/java/com/habittracker/app/widget/WidgetCards.java#L111) · [addRow 176](../android/app/src/main/java/com/habittracker/app/widget/WidgetCards.java#L176) · [rowView 182](../android/app/src/main/java/com/habittracker/app/widget/WidgetCards.java#L182) · [rowLabel 188](../android/app/src/main/java/com/habittracker/app/widget/WidgetCards.java#L188) · [reminderTime 200](../android/app/src/main/java/com/habittracker/app/widget/WidgetCards.java#L200) · [completed 209](../android/app/src/main/java/com/habittracker/app/widget/WidgetCards.java#L209) · [actionLabel 213](../android/app/src/main/java/com/habittracker/app/widget/WidgetCards.java#L213) · [logs 218](../android/app/src/main/java/com/habittracker/app/widget/WidgetCards.java#L218) · [historyChart 225](../android/app/src/main/java/com/habittracker/app/widget/WidgetCards.java#L225) · [weekChart 249](../android/app/src/main/java/com/habittracker/app/widget/WidgetCards.java#L249)

| Line | Method | Control or callback |
|---|---|---|
| [49](../android/app/src/main/java/com/habittracker/app/widget/WidgetCards.java#L49) | render | `card.setOnClickPendingIntent(R.id.widget_root, PendingIntent.getActivity(context, 0,` |
| [72](../android/app/src/main/java/com/habittracker/app/widget/WidgetCards.java#L72) | renderChart | `card.setOnClickPendingIntent(R.id.widget_root, PendingIntent.getActivity(context, id,` |
| [94](../android/app/src/main/java/com/habittracker/app/widget/WidgetCards.java#L94) | renderChart | `long total = history.values().stream().mapToLong(log -> log.currentValue).sum();` |
| [98](../android/app/src/main/java/com/habittracker/app/widget/WidgetCards.java#L98) | renderChart | `long done = history.values().stream().filter(log -> "completed".equals(log.status)).count();` |
| [107](../android/app/src/main/java/com/habittracker/app/widget/WidgetCards.java#L107) | renderChart | `card.setOnClickPendingIntent(R.id.widget_action,` |
| [119](../android/app/src/main/java/com/habittracker/app/widget/WidgetCards.java#L119) | renderList | `habits.removeIf(habit -> {` |
| [124](../android/app/src/main/java/com/habittracker/app/widget/WidgetCards.java#L124) | renderList | `habits.sort(Comparator.comparing(WidgetCards::reminderTime));` |
| [131](../android/app/src/main/java/com/habittracker/app/widget/WidgetCards.java#L131) | renderList | `long done = habits.stream().filter(habit -> completed(todayLogs.get(habit.id))).count();` |
| [141](../android/app/src/main/java/com/habittracker/app/widget/WidgetCards.java#L141) | renderList | `row.setOnClickFillInIntent(R.id.widget_row_label,` |
| [178](../android/app/src/main/java/com/habittracker/app/widget/WidgetCards.java#L178) | addRow | `if (action != null) row.setOnClickPendingIntent(R.id.widget_row_label, action);` |
| [255](../android/app/src/main/java/com/habittracker/app/widget/WidgetCards.java#L255) | weekChart | `int max = Math.max(1, logs.values().stream().mapToInt(log -> log.currentValue).max().orElse(0));` |

### Database · [HabitServer.java](../database/mysql/HabitServer.java)

[connect 18](../database/mysql/HabitServer.java#L18) · [main 23](../database/mysql/HabitServer.java#L23) · [handle 35](../database/mysql/HabitServer.java#L35) · [tag 73](../database/mysql/HabitServer.java#L73) · [exchange 81](../database/mysql/HabitServer.java#L81) · [snapshot 108](../database/mysql/HabitServer.java#L108) · [insert 130](../database/mysql/HabitServer.java#L130)

### Desktop · [BackupService.java](../desktop/src/main/java/com/habittracker/fx/data/BackupService.java)

[BackupService 18](../desktop/src/main/java/com/habittracker/fx/data/BackupService.java#L18) · [exportJson 20](../desktop/src/main/java/com/habittracker/fx/data/BackupService.java#L20) · [importJson 36](../desktop/src/main/java/com/habittracker/fx/data/BackupService.java#L36) · [habitToJson 69](../desktop/src/main/java/com/habittracker/fx/data/BackupService.java#L69) · [habitFromJson 93](../desktop/src/main/java/com/habittracker/fx/data/BackupService.java#L93) · [logToJson 120](../desktop/src/main/java/com/habittracker/fx/data/BackupService.java#L120) · [logFromJson 132](../desktop/src/main/java/com/habittracker/fx/data/BackupService.java#L132) · [requireText 146](../desktop/src/main/java/com/habittracker/fx/data/BackupService.java#L146)

### Desktop · [HabitStore.java](../desktop/src/main/java/com/habittracker/fx/data/HabitStore.java)

[modeLabel 15](../desktop/src/main/java/com/habittracker/fx/data/HabitStore.java#L15) · [getActiveHabits 17](../desktop/src/main/java/com/habittracker/fx/data/HabitStore.java#L17) · [getArchivedHabits 18](../desktop/src/main/java/com/habittracker/fx/data/HabitStore.java#L18) · [getAllHabits 19](../desktop/src/main/java/com/habittracker/fx/data/HabitStore.java#L19) · [getHabit 20](../desktop/src/main/java/com/habittracker/fx/data/HabitStore.java#L20) · [saveHabit 22](../desktop/src/main/java/com/habittracker/fx/data/HabitStore.java#L22) · [archiveHabit 23](../desktop/src/main/java/com/habittracker/fx/data/HabitStore.java#L23) · [restoreHabit 24](../desktop/src/main/java/com/habittracker/fx/data/HabitStore.java#L24) · [deleteHabit 25](../desktop/src/main/java/com/habittracker/fx/data/HabitStore.java#L25) · [getAllLogs 27](../desktop/src/main/java/com/habittracker/fx/data/HabitStore.java#L27) · [getLogsForHabit 28](../desktop/src/main/java/com/habittracker/fx/data/HabitStore.java#L28) · [getLogForHabitAndDate 29](../desktop/src/main/java/com/habittracker/fx/data/HabitStore.java#L29) · [upsertLog 30](../desktop/src/main/java/com/habittracker/fx/data/HabitStore.java#L30) · [deleteLogForHabitAndDate 31](../desktop/src/main/java/com/habittracker/fx/data/HabitStore.java#L31) · [getScheduleForDate 33](../desktop/src/main/java/com/habittracker/fx/data/HabitStore.java#L33) · [getSchedulesForHabit 34](../desktop/src/main/java/com/habittracker/fx/data/HabitStore.java#L34) · [getFocusPresets 36](../desktop/src/main/java/com/habittracker/fx/data/HabitStore.java#L36) · [saveFocusPreset 37](../desktop/src/main/java/com/habittracker/fx/data/HabitStore.java#L37) · [deleteFocusPreset 38](../desktop/src/main/java/com/habittracker/fx/data/HabitStore.java#L38) · [getFocusSessions 40](../desktop/src/main/java/com/habittracker/fx/data/HabitStore.java#L40) · [saveFocusSession 41](../desktop/src/main/java/com/habittracker/fx/data/HabitStore.java#L41) · [importSnapshot 43](../desktop/src/main/java/com/habittracker/fx/data/HabitStore.java#L43)

### Desktop · [JdbcHabitStore.java](../desktop/src/main/java/com/habittracker/fx/data/JdbcHabitStore.java)

[JdbcHabitStore 29](../desktop/src/main/java/com/habittracker/fx/data/JdbcHabitStore.java#L29) · [connect 38](../desktop/src/main/java/com/habittracker/fx/data/JdbcHabitStore.java#L38) · [testConnection 42](../desktop/src/main/java/com/habittracker/fx/data/JdbcHabitStore.java#L42) · [modeLabel 54](../desktop/src/main/java/com/habittracker/fx/data/JdbcHabitStore.java#L54) · [getActiveHabits 59](../desktop/src/main/java/com/habittracker/fx/data/JdbcHabitStore.java#L59) · [getArchivedHabits 64](../desktop/src/main/java/com/habittracker/fx/data/JdbcHabitStore.java#L64) · [getAllHabits 69](../desktop/src/main/java/com/habittracker/fx/data/JdbcHabitStore.java#L69) · [getHabit 74](../desktop/src/main/java/com/habittracker/fx/data/JdbcHabitStore.java#L74) · [saveHabit 87](../desktop/src/main/java/com/habittracker/fx/data/JdbcHabitStore.java#L87) · [archiveHabit 140](../desktop/src/main/java/com/habittracker/fx/data/JdbcHabitStore.java#L140) · [restoreHabit 145](../desktop/src/main/java/com/habittracker/fx/data/JdbcHabitStore.java#L145) · [setArchived 150](../desktop/src/main/java/com/habittracker/fx/data/JdbcHabitStore.java#L150) · [deleteHabit 163](../desktop/src/main/java/com/habittracker/fx/data/JdbcHabitStore.java#L163) · [getAllLogs 174](../desktop/src/main/java/com/habittracker/fx/data/JdbcHabitStore.java#L174) · [getLogsForHabit 179](../desktop/src/main/java/com/habittracker/fx/data/JdbcHabitStore.java#L179) · [getLogForHabitAndDate 184](../desktop/src/main/java/com/habittracker/fx/data/JdbcHabitStore.java#L184) · [upsertLog 199](../desktop/src/main/java/com/habittracker/fx/data/JdbcHabitStore.java#L199) · [deleteLogForHabitAndDate 208](../desktop/src/main/java/com/habittracker/fx/data/JdbcHabitStore.java#L208) · [getScheduleForDate 221](../desktop/src/main/java/com/habittracker/fx/data/JdbcHabitStore.java#L221) · [getSchedulesForHabit 241](../desktop/src/main/java/com/habittracker/fx/data/JdbcHabitStore.java#L241) · [getFocusPresets 257](../desktop/src/main/java/com/habittracker/fx/data/JdbcHabitStore.java#L257) · [saveFocusPreset 277](../desktop/src/main/java/com/habittracker/fx/data/JdbcHabitStore.java#L277) · [deleteFocusPreset 298](../desktop/src/main/java/com/habittracker/fx/data/JdbcHabitStore.java#L298) · [getFocusSessions 309](../desktop/src/main/java/com/habittracker/fx/data/JdbcHabitStore.java#L309) · [saveFocusSession 326](../desktop/src/main/java/com/habittracker/fx/data/JdbcHabitStore.java#L326) · [importSnapshot 344](../desktop/src/main/java/com/habittracker/fx/data/JdbcHabitStore.java#L344) · [queryHabits 361](../desktop/src/main/java/com/habittracker/fx/data/JdbcHabitStore.java#L361) · [queryLogs 373](../desktop/src/main/java/com/habittracker/fx/data/JdbcHabitStore.java#L373) · [upsertHabitRow 387](../desktop/src/main/java/com/habittracker/fx/data/JdbcHabitStore.java#L387) · [upsertLogRow 426](../desktop/src/main/java/com/habittracker/fx/data/JdbcHabitStore.java#L426) · [mapHabit 446](../desktop/src/main/java/com/habittracker/fx/data/JdbcHabitStore.java#L446) · [mapLog 459](../desktop/src/main/java/com/habittracker/fx/data/JdbcHabitStore.java#L459) · [mapSchedule 468](../desktop/src/main/java/com/habittracker/fx/data/JdbcHabitStore.java#L468) · [validateHabit 477](../desktop/src/main/java/com/habittracker/fx/data/JdbcHabitStore.java#L477)

### Desktop · [LocalJsonHabitStore.java](../desktop/src/main/java/com/habittracker/fx/data/LocalJsonHabitStore.java)

[LocalJsonHabitStore 33](../desktop/src/main/java/com/habittracker/fx/data/LocalJsonHabitStore.java#L33) · [modeLabel 38](../desktop/src/main/java/com/habittracker/fx/data/LocalJsonHabitStore.java#L38) · [getActiveHabits 43](../desktop/src/main/java/com/habittracker/fx/data/LocalJsonHabitStore.java#L43) · [getArchivedHabits 51](../desktop/src/main/java/com/habittracker/fx/data/LocalJsonHabitStore.java#L51) · [getAllHabits 59](../desktop/src/main/java/com/habittracker/fx/data/LocalJsonHabitStore.java#L59) · [getHabit 66](../desktop/src/main/java/com/habittracker/fx/data/LocalJsonHabitStore.java#L66) · [saveHabit 71](../desktop/src/main/java/com/habittracker/fx/data/LocalJsonHabitStore.java#L71) · [archiveHabit 92](../desktop/src/main/java/com/habittracker/fx/data/LocalJsonHabitStore.java#L92) · [restoreHabit 101](../desktop/src/main/java/com/habittracker/fx/data/LocalJsonHabitStore.java#L101) · [deleteHabit 110](../desktop/src/main/java/com/habittracker/fx/data/LocalJsonHabitStore.java#L110) · [getAllLogs 118](../desktop/src/main/java/com/habittracker/fx/data/LocalJsonHabitStore.java#L118) · [getLogsForHabit 123](../desktop/src/main/java/com/habittracker/fx/data/LocalJsonHabitStore.java#L123) · [getLogForHabitAndDate 131](../desktop/src/main/java/com/habittracker/fx/data/LocalJsonHabitStore.java#L131) · [upsertLog 139](../desktop/src/main/java/com/habittracker/fx/data/LocalJsonHabitStore.java#L139) · [deleteLogForHabitAndDate 145](../desktop/src/main/java/com/habittracker/fx/data/LocalJsonHabitStore.java#L145) · [getScheduleForDate 152](../desktop/src/main/java/com/habittracker/fx/data/LocalJsonHabitStore.java#L152) · [getSchedulesForHabit 163](../desktop/src/main/java/com/habittracker/fx/data/LocalJsonHabitStore.java#L163) · [getFocusPresets 171](../desktop/src/main/java/com/habittracker/fx/data/LocalJsonHabitStore.java#L171) · [saveFocusPreset 178](../desktop/src/main/java/com/habittracker/fx/data/LocalJsonHabitStore.java#L178) · [deleteFocusPreset 184](../desktop/src/main/java/com/habittracker/fx/data/LocalJsonHabitStore.java#L184) · [getFocusSessions 190](../desktop/src/main/java/com/habittracker/fx/data/LocalJsonHabitStore.java#L190) · [saveFocusSession 197](../desktop/src/main/java/com/habittracker/fx/data/LocalJsonHabitStore.java#L197) · [importSnapshot 203](../desktop/src/main/java/com/habittracker/fx/data/LocalJsonHabitStore.java#L203) · [load 211](../desktop/src/main/java/com/habittracker/fx/data/LocalJsonHabitStore.java#L211) · [persist 266](../desktop/src/main/java/com/habittracker/fx/data/LocalJsonHabitStore.java#L266)

### Desktop · [SettingsStore.java](../desktop/src/main/java/com/habittracker/fx/data/SettingsStore.java)

[SettingsStore 16](../desktop/src/main/java/com/habittracker/fx/data/SettingsStore.java#L16) · [isDarkMode 26](../desktop/src/main/java/com/habittracker/fx/data/SettingsStore.java#L26) · [setDarkMode 27](../desktop/src/main/java/com/habittracker/fx/data/SettingsStore.java#L27) · [isVacationMode 29](../desktop/src/main/java/com/habittracker/fx/data/SettingsStore.java#L29) · [setVacationMode 30](../desktop/src/main/java/com/habittracker/fx/data/SettingsStore.java#L30) · [isIntroComplete 32](../desktop/src/main/java/com/habittracker/fx/data/SettingsStore.java#L32) · [setIntroComplete 33](../desktop/src/main/java/com/habittracker/fx/data/SettingsStore.java#L33) · [getProfileName 35](../desktop/src/main/java/com/habittracker/fx/data/SettingsStore.java#L35) · [setProfileName 36](../desktop/src/main/java/com/habittracker/fx/data/SettingsStore.java#L36) · [isJdbcEnabled 38](../desktop/src/main/java/com/habittracker/fx/data/SettingsStore.java#L38) · [getJdbcUrl 39](../desktop/src/main/java/com/habittracker/fx/data/SettingsStore.java#L39) · [getJdbcUser 43](../desktop/src/main/java/com/habittracker/fx/data/SettingsStore.java#L43) · [getJdbcPassword 44](../desktop/src/main/java/com/habittracker/fx/data/SettingsStore.java#L44) · [setJdbcConfig 46](../desktop/src/main/java/com/habittracker/fx/data/SettingsStore.java#L46) · [put 54](../desktop/src/main/java/com/habittracker/fx/data/SettingsStore.java#L54) · [save 59](../desktop/src/main/java/com/habittracker/fx/data/SettingsStore.java#L59)

### Desktop · [StreakService.java](../desktop/src/main/java/com/habittracker/fx/data/StreakService.java)

[StreakService 17](../desktop/src/main/java/com/habittracker/fx/data/StreakService.java#L17) · [fallbackSchedule 19](../desktop/src/main/java/com/habittracker/fx/data/StreakService.java#L19) · [isScheduled 29](../desktop/src/main/java/com/habittracker/fx/data/StreakService.java#L29) · [describeSchedule 45](../desktop/src/main/java/com/habittracker/fx/data/StreakService.java#L45) · [calculate 56](../desktop/src/main/java/com/habittracker/fx/data/StreakService.java#L56) · [scheduleForDay 94](../desktop/src/main/java/com/habittracker/fx/data/StreakService.java#L94) · [epochMillis 106](../desktop/src/main/java/com/habittracker/fx/data/StreakService.java#L106)

### Desktop · [HabitNotFoundException.java](../desktop/src/main/java/com/habittracker/fx/exception/HabitNotFoundException.java)

[HabitNotFoundException 5](../desktop/src/main/java/com/habittracker/fx/exception/HabitNotFoundException.java#L5)

### Desktop · [HabitTrackerException.java](../desktop/src/main/java/com/habittracker/fx/exception/HabitTrackerException.java)

[HabitTrackerException 5](../desktop/src/main/java/com/habittracker/fx/exception/HabitTrackerException.java#L5) · [HabitTrackerException 9](../desktop/src/main/java/com/habittracker/fx/exception/HabitTrackerException.java#L9)

### Desktop · [HabitValidationException.java](../desktop/src/main/java/com/habittracker/fx/exception/HabitValidationException.java)

[HabitValidationException 5](../desktop/src/main/java/com/habittracker/fx/exception/HabitValidationException.java#L5) · [HabitValidationException 9](../desktop/src/main/java/com/habittracker/fx/exception/HabitValidationException.java#L9)

### Desktop · [SyncConflictException.java](../desktop/src/main/java/com/habittracker/fx/exception/SyncConflictException.java)

[SyncConflictException 5](../desktop/src/main/java/com/habittracker/fx/exception/SyncConflictException.java#L5) · [SyncConflictException 9](../desktop/src/main/java/com/habittracker/fx/exception/SyncConflictException.java#L9)

### Desktop · [FocusPreset.java](../desktop/src/main/java/com/habittracker/fx/model/FocusPreset.java)

### Desktop · [FocusSession.java](../desktop/src/main/java/com/habittracker/fx/model/FocusSession.java)

### Desktop · [Habit.java](../desktop/src/main/java/com/habittracker/fx/model/Habit.java)

[Habit 31](../desktop/src/main/java/com/habittracker/fx/model/Habit.java#L31) · [Habit 42](../desktop/src/main/java/com/habittracker/fx/model/Habit.java#L42) · [isAvoid 70](../desktop/src/main/java/com/habittracker/fx/model/Habit.java#L70) · [isCustom 74](../desktop/src/main/java/com/habittracker/fx/model/Habit.java#L74) · [startDate 78](../desktop/src/main/java/com/habittracker/fx/model/Habit.java#L78)

### Desktop · [HabitLog.java](../desktop/src/main/java/com/habittracker/fx/model/HabitLog.java)

[HabitLog 18](../desktop/src/main/java/com/habittracker/fx/model/HabitLog.java#L18) · [HabitLog 25](../desktop/src/main/java/com/habittracker/fx/model/HabitLog.java#L25) · [isCompleted 37](../desktop/src/main/java/com/habittracker/fx/model/HabitLog.java#L37)

### Desktop · [HabitSchedule.java](../desktop/src/main/java/com/habittracker/fx/model/HabitSchedule.java)

[HabitSchedule 16](../desktop/src/main/java/com/habittracker/fx/model/HabitSchedule.java#L16)

### Desktop · [StreakStats.java](../desktop/src/main/java/com/habittracker/fx/model/StreakStats.java)

### Desktop · [IconGlyph.java](../desktop/src/main/java/com/habittracker/fx/ui/IconGlyph.java)

[IconGlyph 57](../desktop/src/main/java/com/habittracker/fx/ui/IconGlyph.java#L57) · [fromHabitIcon 61](../desktop/src/main/java/com/habittracker/fx/ui/IconGlyph.java#L61)

| Line | Method | Control or callback |
|---|---|---|
| [64](../desktop/src/main/java/com/habittracker/fx/ui/IconGlyph.java#L64) | fromHabitIcon | `case "fitness_center" -> FITNESS_CENTER;` |
| [65](../desktop/src/main/java/com/habittracker/fx/ui/IconGlyph.java#L65) | fromHabitIcon | `case "book" -> BOOK_OUTLINED;` |
| [66](../desktop/src/main/java/com/habittracker/fx/ui/IconGlyph.java#L66) | fromHabitIcon | `case "water_drop" -> WATER_DROP_OUTLINED;` |
| [67](../desktop/src/main/java/com/habittracker/fx/ui/IconGlyph.java#L67) | fromHabitIcon | `case "self_improvement" -> SELF_IMPROVEMENT;` |
| [68](../desktop/src/main/java/com/habittracker/fx/ui/IconGlyph.java#L68) | fromHabitIcon | `case "directions_run" -> DIRECTIONS_RUN;` |
| [69](../desktop/src/main/java/com/habittracker/fx/ui/IconGlyph.java#L69) | fromHabitIcon | `case "bedtime" -> BEDTIME_OUTLINED;` |
| [70](../desktop/src/main/java/com/habittracker/fx/ui/IconGlyph.java#L70) | fromHabitIcon | `case "work" -> WORK_OUTLINE;` |
| [71](../desktop/src/main/java/com/habittracker/fx/ui/IconGlyph.java#L71) | fromHabitIcon | `case "code" -> CODE;` |
| [72](../desktop/src/main/java/com/habittracker/fx/ui/IconGlyph.java#L72) | fromHabitIcon | `case "restaurant" -> RESTAURANT;` |
| [73](../desktop/src/main/java/com/habittracker/fx/ui/IconGlyph.java#L73) | fromHabitIcon | `default -> CHECK_CIRCLE_OUTLINE;` |
