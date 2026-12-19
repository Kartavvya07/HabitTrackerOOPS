import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/** Automates creation and assignment of GitHub issues (replaces 02-create-issues.ps1). */
public final class CreateIssues {
    private record IssueSpec(int phase, String title, String desc, String acceptance,
                             String priority, List<String> labels, String effort) {}

    private static final Map<Integer, String> LEGACY_LABELS = new LinkedHashMap<>();
    static {
        LEGACY_LABELS.put(1, "architecture");
        LEGACY_LABELS.put(2, "architecture");
        LEGACY_LABELS.put(3, "database");
        LEGACY_LABELS.put(4, "database");
        LEGACY_LABELS.put(5, "database");
        LEGACY_LABELS.put(6, "testing");
        LEGACY_LABELS.put(7, "documentation");
    }

    private static final List<IssueSpec> ISSUES = buildIssues();

    private CreateIssues() {}

    public static void main(String[] args) {
        System.exit(run());
    }

    static int run() {
        Gh.banner("Step 2: Creating & Assigning GitHub Issues", "Repository: " + Gh.REPO);
        System.out.println("Fetching existing milestones...");
        List<Map<String, Object>> milestones = Gh.parseList(
                Gh.run("api", "repos/" + Gh.REPO + "/milestones?state=all").stdout());

        System.out.println("Fetching existing issues...");
        List<Map<String, Object>> existing = Gh.parseList(
                Gh.run("issue", "list", "--repo", Gh.REPO, "--limit", "500", "--state", "all",
                        "--json", "number,title,milestone,labels").stdout());

        String phase2Milestone = findMilestoneTitle(milestones, 2);
        for (Map.Entry<Integer, String> legacy : LEGACY_LABELS.entrySet()) {
            List<String> cmd = new ArrayList<>(List.of("issue", "edit", String.valueOf(legacy.getKey()),
                    "--repo", Gh.REPO, "--add-label", legacy.getValue()));
            if (phase2Milestone != null) {
                cmd.add("--milestone");
                cmd.add(phase2Milestone);
            }
            Gh.run(cmd);
        }

        int created = 0, updated = 0;
        for (IssueSpec item : ISSUES) {
            String milestoneTitle = findMilestoneTitle(milestones, item.phase());
            String body = "## Description\n" + item.desc() + "\n\n"
                    + "## Acceptance Criteria\n" + item.acceptance() + "\n\n"
                    + "## Governance Metadata\n"
                    + "- **Priority**: " + item.priority() + "\n"
                    + "- **Effort**: " + item.effort() + "\n"
                    + "- **Phase**: Phase " + item.phase();

            Map<String, Object> match = existing.stream()
                    .filter(e -> Gh.str(e, "title").equalsIgnoreCase(item.title()))
                    .findFirst().orElse(null);

            if (match != null) {
                int num = Gh.intVal(match, "number");
                System.out.println("  [UPDATE] Issue #" + num + " ('" + item.title() + "')...");
                List<String> cmd = new ArrayList<>(List.of("issue", "edit", String.valueOf(num), "--repo", Gh.REPO));
                if (milestoneTitle != null) {
                    cmd.add("--milestone");
                    cmd.add(milestoneTitle);
                }
                for (String lbl : item.labels()) {
                    cmd.add("--add-label");
                    cmd.add(lbl);
                }
                Gh.run(cmd);
                updated++;
            } else {
                System.out.println("  [CREATE] Creating issue '" + item.title() + "' (Phase " + item.phase() + ")...");
                List<String> cmd = new ArrayList<>(List.of("issue", "create", "--repo", Gh.REPO,
                        "--title", item.title(), "--body", body));
                if (milestoneTitle != null) {
                    cmd.add("--milestone");
                    cmd.add(milestoneTitle);
                }
                for (String lbl : item.labels()) {
                    cmd.add("--label");
                    cmd.add(lbl);
                }
                Gh.Result res = Gh.run(cmd);
                if (res.exitCode() == 0) {
                    System.out.println("  [SUCCESS] Created issue '" + item.title() + "'");
                    created++;
                } else {
                    System.out.println("  [WARNING] Failed to create issue '" + item.title() + "'");
                }
            }
        }
        System.out.println("----------------------------------------------------");
        System.out.println("Issues Summary: Created: " + created + ", Updated: " + updated + ", Skipped: 0");
        return 0;
    }

    private static String findMilestoneTitle(List<Map<String, Object>> milestones, int phase) {
        Pattern pattern = Pattern.compile("^Phase " + phase + "\\b");
        return milestones.stream()
                .map(m -> Gh.str(m, "title"))
                .filter(t -> pattern.matcher(t).find())
                .findFirst().orElse(null);
    }

    private static List<IssueSpec> buildIssues() {
        List<IssueSpec> list = new ArrayList<>();
        // Phase 1
        list.add(new IssueSpec(1, "Initialize Flutter Project & Architecture", "Set up Clean Architecture feature-first folders and pubspec constraints.", "Builds cleanly across platforms.", "High", List.of("architecture"), "S"));
        list.add(new IssueSpec(1, "Implement Design Tokens & M3 Theme", "Create AppColors, AppRadius, AppSpacing, AppTypography, and AppTheme.", "Themes validate M3 specs and token colors.", "High", List.of("ui", "ux"), "M"));
        list.add(new IssueSpec(1, "Configure GoRouter & Riverpod Setup", "Initialize GoRouter navigation setup and ProviderContainer root.", "Router and Riverpod providers resolve error-free.", "High", List.of("architecture", "riverpod"), "M"));
        list.add(new IssueSpec(1, "Initialize Drift SQLite Engine & Logging", "Create AppDatabase, platform connection, and appDatabaseProvider.", "SQLite opens cleanly and database provider resolves.", "High", List.of("database"), "M"));
        // Phase 2
        list.add(new IssueSpec(2, "Define Core Domain Entities", "Create Habit immutable entity using @freezed and enums.", "Enforces value types, default values & equality.", "High", List.of("domain", "architecture"), "M"));
        list.add(new IssueSpec(2, "Implement Drift Database Tables", "Define HabitsTable schema in Drift with auto-incrementing ID / UUID.", "Schema generates cleanly with indexes & types.", "High", List.of("database"), "L"));
        list.add(new IssueSpec(2, "Implement Data Mappers & DTOs", "Write bidirectional HabitMapper between Drift rows and Domain entities.", "100% test coverage on entity-row transformation.", "High", List.of("database", "repository"), "M"));
        list.add(new IssueSpec(2, "Implement Habit Repository", "Implement DriftHabitRepository wrapping Drift queries.", "Reactive streams emit live updates upon database mutations.", "High", List.of("repository", "database"), "L"));
        list.add(new IssueSpec(2, "Repository Unit & Integration Tests", "Write mock and in-memory SQLite unit tests for repository CRUD methods.", "All CRUD operations pass integration tests.", "High", List.of("testing", "repository"), "L"));
        // Phase 3
        list.add(new IssueSpec(3, "Domain Use Cases & Riverpod State Notifier", "Implement CreateHabitUseCase, UpdateHabitUseCase, DeleteHabitUseCase, and CreateHabitNotifier.", "Manages validation, form state, and persistence cleanly.", "High", List.of("usecase", "riverpod"), "L"));
        list.add(new IssueSpec(3, "Create Habit Screen & Form Components", "Build CreateHabitScreen with custom ColorSelector and IconSelector widgets.", "Responsive UI conforming to Material 3 design tokens.", "High", List.of("ui"), "L"));
        // Phase 4
        list.add(new IssueSpec(4, "Repository Reactive Read Layer", "Implement watchHabits() in HabitRepository emitting Stream<List<Habit>> ordered by createdAt DESC.", "Streams live updates from Drift database reactively.", "High", List.of("repository", "database"), "M"));
        list.add(new IssueSpec(4, "Riverpod StreamProvider Integration", "Expose habitsStreamProvider wrapping watchHabits().", "Automatically updates downstream providers on DB mutations.", "High", List.of("riverpod", "architecture"), "M"));
        list.add(new IssueSpec(4, "Dashboard State Management", "Design DashboardState sealed class and dashboardProvider.", "Transforms repository stream into presentation states with 100% tests.", "High", List.of("riverpod", "architecture"), "M"));
        list.add(new IssueSpec(4, "Dashboard UI & Habit Cards", "Implement DashboardScreen UI consuming dashboardProvider, habit card widgets, loading/empty states, and FAB navigation.", "Renders habits feed reactively with Material 3 cards.", "High", List.of("ui", "ux"), "L"));
        // Phase 5
        list.add(new IssueSpec(5, "P5-01 Habit Log Schema & Drift Migration", "Define HabitLogsTable in Drift, HabitLog domain entity, and bidirectional HabitLogMapper.", "Compiles cleanly, auto-generates schema via build_runner, supports index on (habit_id, target_date).", "High", List.of("database", "architecture"), "S"));
        list.add(new IssueSpec(5, "P5-02 Habit Log Repository Integration", "Add logProgress(), getLogsForHabit(), watchTodayLogs(), deleteLog() to HabitRepository & DriftHabitRepository.", "Log operations update database reactively and emit updated log streams.", "High", List.of("repository", "database"), "S"));
        list.add(new IssueSpec(5, "P5-03 Habit Log & Streak Use Cases", "Implement LogHabitProgressUseCase and CalculateStreakUseCase.", "Correctly calculates streaks respecting custom frequencies and missing days.", "High", List.of("usecase", "domain"), "M"));
        list.add(new IssueSpec(5, "P5-04 Daily Completion & Streak Riverpod Providers", "Build todayCompletionsProvider, habitLogsStreamProvider, and streakProvider.", "Providers recompute reactively whenever a habit log entry is added or removed.", "High", List.of("riverpod", "architecture"), "S"));
        list.add(new IssueSpec(5, "P5-05 Numeric & Timer Progress Logging Modals", "Build NumericProgressBottomSheet and TimerProgressBottomSheet with live countdown/stopwatch.", "Accepts numeric/timer input and correctly logs progress values.", "High", List.of("ui", "ux"), "M"));
        list.add(new IssueSpec(5, "P5-06 Boolean Quick Completion Toggle UI", "Add one-tap completion button/checkbox on HabitCard with optimistic state update and haptic feedback.", "Tapping completion toggle instantly updates UI state and persists log to database.", "High", List.of("ui", "ux"), "S"));
        list.add(new IssueSpec(5, "P5-07 Vacation Mode & Streak Protection Engine", "Create VacationModeNotifier, vacationModeProvider, and streak protection logic.", "Active Vacation Mode freezes streak decay without breaking streaks.", "Medium", List.of("domain", "feature"), "S"));
        list.add(new IssueSpec(5, "P5-08 Dashboard Integration & Streak Badges", "Render active streak flame badges and progress bars on HabitCard and Dashboard header.", "Displays current streak and daily progress ring accurately on UI.", "High", List.of("ui", "ux"), "S"));
        list.add(new IssueSpec(5, "P5-09 Habit Loop & Streak Unit & Widget Tests", "Write unit tests for streak calculation, logging use cases, and widget tests for logging UI.", "100% pass rate across all new unit and widget tests.", "High", List.of("testing"), "M"));
        list.add(new IssueSpec(5, "P5-10 Release & Verification", "Perform milestone verification (analyze, test, QA), update CURRENT_PHASE.md, tag v0.3.0-alpha, build APK.", "0 analyze warnings, 100% test pass rate, release APK built, git tag v0.3.0-alpha created.", "High", List.of("release", "documentation"), "S"));
        // Phase 6
        list.add(new IssueSpec(6, "P6-01 Edit & Archive Domain Use Cases", "Implement UpdateHabitDetailsUseCase, ArchiveHabitUseCase, and DeleteHabitWithLogsUseCase.", "Enforces validation rules and handles cascading deletion of habit logs.", "High", List.of("usecase", "domain"), "S"));
        list.add(new IssueSpec(6, "P6-02 Repository Edit, Archive & Deletion Queries", "Extend DriftHabitRepository with updateHabit(), archiveHabit(), and deleteHabitAndLogs().", "Queries execute transactionally to prevent orphaned database records.", "High", List.of("repository", "database"), "S"));
        list.add(new IssueSpec(6, "P6-03 Edit Habit Riverpod Notifier & State", "Create EditHabitNotifier and editHabitProvider pre-populated with existing habit fields.", "Pre-loads habit parameters into form state and dispatches valid updates.", "High", List.of("riverpod", "architecture"), "S"));
        list.add(new IssueSpec(6, "P6-04 Edit Habit Screen UI", "Build EditHabitScreen sharing M3 form controls, color selector, icon selector, and delete dialog.", "Loads existing parameters, allows modifications, navigates back on save.", "High", List.of("ui"), "M"));
        list.add(new IssueSpec(6, "P6-05 Swipe-to-Edit & Swipe-to-Delete Dashboard Actions", "Wrap HabitCard in dismissible swipe actions for quick edit, archive, and delete triggers.", "Swiping reveals action buttons with safety delete confirmation dialog.", "High", List.of("ui", "ux"), "S"));
        list.add(new IssueSpec(6, "P6-06 Archived Habits Management Screen", "Create ArchivedHabitsScreen listing archived habits with restore and permanent delete options.", "Lists archived habits and un-archiving restores habit to active feed.", "Medium", List.of("ui"), "S"));
        list.add(new IssueSpec(6, "P6-07 Habit Management Unit & Widget Tests", "Write unit tests for management use cases and widget tests for Edit & Archive screens.", "100% test pass rate across habit management suite.", "High", List.of("testing"), "M"));
        list.add(new IssueSpec(6, "P6-08 Release & Verification", "Run flutter analyze, flutter test, manual QA, update docs, tag v0.4.0-alpha, build APK.", "0 analyze errors, 100% tests pass, release APK generated, GitHub release published.", "High", List.of("release", "documentation"), "S"));
        // Phase 7
        list.add(new IssueSpec(7, "P7-01 Notification Service Interface & Plugin Wrapper", "Create NotificationService interface and LocalNotificationServiceImpl over flutter_local_notifications.", "Initializes notification permissions and channels cleanly on Android & iOS.", "High", List.of("notifications"), "S"));
        list.add(new IssueSpec(7, "P7-02 Habit Reminder Scheduling Domain Engine", "Create ScheduleHabitRemindersUseCase and CancelHabitRemindersUseCase mapping habit times to exact local alarms.", "Correctly computes next alarm trigger timestamp respecting habit frequency.", "High", List.of("notifications", "usecase"), "M"));
        list.add(new IssueSpec(7, "P7-03 Interactive Notification Action Handlers", "Register action buttons ('Complete', 'Snooze 15m') directly in notification payload.", "Tapping notification action logs progress without launching full app UI.", "High", List.of("notifications", "ux"), "M"));
        list.add(new IssueSpec(7, "P7-04 Android BOOT_COMPLETED & Timezone Recovery", "Register Android BroadcastReceiver for BOOT_COMPLETED and TIMEZONE_CHANGED.", "Scheduled alarms auto-restore upon device reboot and timezone changes.", "High", List.of("notifications", "architecture"), "S"));
        list.add(new IssueSpec(7, "P7-05 Reminder Settings & Time Picker UI Integration", "Build ReminderTimePicker UI and wire to habit creation/editing state notifier.", "Allows user to set reminder times per habit and toggle global notifications.", "High", List.of("ui", "notifications"), "S"));
        list.add(new IssueSpec(7, "P7-06 Battery Optimization Onboarding Dialog", "Build OEM battery guidance dialog detecting background killers (Xiaomi, Samsung) and deep-linking settings.", "Detects restriction status and guides user with whitelist instructions.", "Medium", List.of("notifications", "ux"), "S"));
        list.add(new IssueSpec(7, "P7-07 Notification Unit & Mock Integration Tests", "Write unit tests for alarm calculation math, payload parsing, and time picker UI.", "100% test pass rate across notification test suite.", "High", List.of("testing"), "M"));
        list.add(new IssueSpec(7, "P7-08 Release & Verification", "Run analyze, test, manual notification QA on device, tag v0.5.0-beta, build APK.", "0 analyze errors, 100% tests pass, release APK built, release v0.5.0-beta published.", "High", List.of("release", "documentation"), "S"));
        // Phase 8
        list.add(new IssueSpec(8, "P8-01 Native Data Exporter & Shared App Group Engine", "Build WidgetDataExporter writing SQLite habit snapshots to SharedPreferences / AppGroup UserDefaults.", "Updating habit in Flutter syncs snapshot to shared native storage instantly.", "High", List.of("widgets", "native", "architecture"), "S"));
        list.add(new IssueSpec(8, "P8-02 Android Glance Quick-Complete Widget Scaffold", "Create Jetpack Compose Glance widget in Kotlin displaying today's active habits.", "Widget renders on Android home screen displaying live habit titles and check states.", "High", List.of("widgets", "native"), "M"));
        list.add(new IssueSpec(8, "P8-03 Android Glance Action Receiver & Database Sync", "Implement Glance ActionCallback in Kotlin handling tap events to update SQLite database.", "Tapping widget checkbox updates completion state in background without launching app.", "High", List.of("widgets", "native"), "M"));
        list.add(new IssueSpec(8, "P8-04 iOS WidgetKit SwiftUI Interactive Widget", "Create Swift WidgetKit interactive widget targeting iOS 17+ using SwiftUI.", "Renders native SwiftUI widget on iOS home screen reading AppGroup data.", "High", List.of("widgets", "native"), "M"));
        list.add(new IssueSpec(8, "P8-05 iOS WidgetKit AppIntent Direct Completion Handler", "Implement Swift AppIntent updating AppGroup UserDefaults and reloading widget timeline.", "Tapping habit on iOS widget toggles state cleanly via AppIntent.", "High", List.of("widgets", "native"), "M"));
        list.add(new IssueSpec(8, "P8-06 Native Widget Configuration & Size Variants", "Implement Small (1x1), Medium (2x2), and Large (4x2) widget size layouts.", "Widgets scale gracefully across all system widget dimensions.", "Medium", List.of("widgets", "ui"), "S"));
        list.add(new IssueSpec(8, "P8-07 Widget Data Exporter & Platform Channel Tests", "Write unit tests for data serialization and platform channel payload export.", "100% test pass rate on data exporter.", "High", List.of("testing"), "S"));
        list.add(new IssueSpec(8, "P8-08 Release & Verification", "Run analyze, test, manual widget QA, update docs, tag v0.6.0-beta, build APK.", "0 analyze errors, 100% tests pass, release APK generated, GitHub release published.", "High", List.of("release", "documentation"), "S"));
        // Phase 9
        list.add(new IssueSpec(9, "P9-01 Gamification Domain Models & Drift Tables", "Create UserProgressTable and QuestsTable in Drift, UserProgress and Quest domain entities.", "Drift schema auto-generates cleanly, backing level, XP, and quest records.", "High", List.of("database", "domain", "gamification"), "S"));
        list.add(new IssueSpec(9, "P9-02 XP Calculation & Leveling Engine Use Cases", "Create CalculateXpGainUseCase and AwardXpUseCase with dynamic level scaling formulas.", "Accurately awards XP for habits and triggers level-up threshold events.", "High", List.of("usecase", "gamification"), "S"));
        list.add(new IssueSpec(9, "P9-03 Quest Lines & Challenge Tracker Engine", "Build QuestTrackerUseCase evaluating daily and weekly quest progression.", "Automatically updates quest progress and claims bonus XP rewards.", "High", List.of("gamification", "usecase"), "M"));
        list.add(new IssueSpec(9, "P9-04 Gamification Riverpod State Providers", "Build userProgressProvider and activeQuestsProvider emitting live XP and quest status.", "Providers recompute reactively whenever XP is awarded or quest state changes.", "High", List.of("riverpod", "architecture"), "S"));
        list.add(new IssueSpec(9, "P9-05 User Profile & Quest Hub Screen UI", "Build ProfileScreen featuring Level progress bar, XP badges, active quests list, and level-up modal.", "Renders user stats, level progress, and active quests cleanly conforming to M3.", "High", List.of("ui", "gamification"), "M"));
        list.add(new IssueSpec(9, "P9-06 Interactive Skill Tree & Cosmetic Unlocks", "Build SkillTreeScreen allowing users to spend skill points to unlock custom app themes and icons.", "Unlocked cosmetic nodes immediately unlock new theme options in Settings.", "Medium", List.of("ui", "gamification"), "M"));
        list.add(new IssueSpec(9, "P9-07 Achievement Badges & Regional Milestones", "Implement BadgeRepository awarding vector badges for long-term consistency milestones.", "Unlocked badges render with vector artwork and offer shareable summary card.", "Low", List.of("ui", "gamification"), "S"));
        list.add(new IssueSpec(9, "P9-08 Gamification Engine Unit & Widget Tests", "Write unit tests for XP math, leveling curves, quest evaluations, and widget tests.", "100% pass rate across gamification suite.", "High", List.of("testing"), "M"));
        list.add(new IssueSpec(9, "P9-09 Release & Verification", "Run analyze, test, manual QA, update docs, tag v0.7.0-beta, build APK.", "0 analyze errors, 100% tests pass, release APK built, release v0.7.0-beta published.", "High", List.of("release", "documentation"), "S"));
        // Phase 10
        list.add(new IssueSpec(10, "P10-01 Analytics SQL Aggregation Queries & Repository", "Implement optimized Drift SQLite queries for completion rates, monthly counts, and trends.", "Aggregation queries execute in <50ms over 10,000+ log rows.", "High", List.of("database", "repository", "analytics"), "S"));
        list.add(new IssueSpec(10, "P10-02 Analytics Aggregation Use Cases", "Implement GetHabitStatsUseCase and GetOverallAnalyticsUseCase compiling analytics DTOs.", "Returns clean analytics DTOs (completion rate, best day, trend, monthly grid).", "High", List.of("usecase", "analytics"), "S"));
        list.add(new IssueSpec(10, "P10-03 Interactive GitHub-Style Heatmap Grid Component", "Build HabitHeatmapWidget with color-coded contribution grid and tap-to-inspect modal.", "Renders color-coded grid matching theme primary tokens with interactive tooltips.", "High", List.of("ui", "analytics"), "M"));
        list.add(new IssueSpec(10, "P10-04 Trend & Correlation Charts (CustomPainter)", "Build TrendChartWidget visualizing target vs actual metrics using Flutter CustomPainter.", "Smooth line/bar chart rendering with touch inspection tooltips.", "Medium", List.of("ui", "analytics"), "M"));
        list.add(new IssueSpec(10, "P10-05 Analytics Screen Presentation Layer", "Build AnalyticsScreen assembling stat cards, habit selector, heatmap grid, and trend graphs.", "Displays overall analytics dashboard with filter dropdown to inspect habits.", "High", List.of("ui"), "M"));
        list.add(new IssueSpec(10, "P10-06 Health Connect & HealthKit Data Bridge", "Implement HealthIntegrationService connecting to Android Health Connect and iOS HealthKit.", "Fetches daily step counts and sleep duration cleanly with permission authorization.", "Medium", List.of("analytics", "native"), "M"));
        list.add(new IssueSpec(10, "P10-07 Automated Health Sync Background Worker", "Build SyncHealthMetricsUseCase auto-completing health habits when fitness targets are met.", "Reaching step goals automatically completes linked habit in database.", "Medium", List.of("analytics", "usecase"), "S"));
        list.add(new IssueSpec(10, "P10-08 Analytics & Health Integration Tests", "Write unit tests for SQL aggregations, heatmap mapping, health sync, and widget tests.", "100% pass rate across analytics suite.", "High", List.of("testing"), "M"));
        list.add(new IssueSpec(10, "P10-09 Release & Verification", "Run analyze, test, manual QA, update docs, tag v0.8.0-beta, build APK.", "0 analyze errors, 100% tests pass, release APK built, release v0.8.0-beta published.", "High", List.of("release", "documentation"), "S"));
        // Phase 11
        list.add(new IssueSpec(11, "P11-01 Authentication Domain & Security Layer", "Implement AuthRepository supporting anonymous login, OAuth, and FlutterSecureStorage tokens.", "Authenticates user and securely persists JWT session tokens across app restarts.", "High", List.of("sync", "security", "domain"), "S"));
        list.add(new IssueSpec(11, "P11-02 Local-First Delta Sync Schema & Tracker", "Configure local-first database replication tables and sync engine mutation event tracker.", "Local DB mutations generate delta payloads ready for remote push.", "High", List.of("sync", "database", "architecture"), "M"));
        list.add(new IssueSpec(11, "P11-03 Sync Engine Client & Replication Transport", "Implement SyncEngineClient streaming delta revision packages between local DB and remote server.", "Establishes bi-directional delta streaming transport with connection handling.", "High", List.of("sync", "architecture"), "M"));
        list.add(new IssueSpec(11, "P11-04 Conflict Resolution Engine (LWW / CRDT)", "Implement ConflictResolver using Last-Write-Wins (LWW) and field-level CRDT rules.", "Correctly merges simultaneous offline updates without data loss.", "High", List.of("sync", "domain", "database"), "M"));
        list.add(new IssueSpec(11, "P11-05 Offline Mutation Queue & Retry Engine", "Build OfflineMutationQueue with exponential backoff retry mechanism.", "Offline mutations queue up locally and auto-flush when connection restores.", "High", List.of("sync", "architecture"), "M"));
        list.add(new IssueSpec(11, "P11-06 Sync Status Bar & Connection Indicator UI", "Build SyncStatusWidget displaying 'Synced', 'Syncing...', or 'Offline Mode' status.", "Updates icon and color dynamically based on sync provider state.", "Medium", List.of("ui", "sync"), "S"));
        list.add(new IssueSpec(11, "P11-07 Account & Sync Management Settings Screen", "Build AccountSettingsScreen with login/logout buttons, force sync CTA, and data export.", "Allows user to log in/out, view sync status, and trigger manual sync.", "High", List.of("ui", "sync"), "S"));
        list.add(new IssueSpec(11, "P11-08 Auth & Sync Integration Unit Tests", "Write unit tests for conflict resolution, offline queue retries, and auth persistence.", "100% pass rate across sync test suite.", "High", List.of("testing", "sync"), "M"));
        list.add(new IssueSpec(11, "P11-09 Release & Verification", "Run analyze, test, manual simulated offline/online QA, tag v0.9.0-beta, build APK.", "0 analyze errors, 100% tests pass, release APK built, release v0.9.0-beta published.", "High", List.of("release", "documentation"), "S"));
        // Phase 12
        list.add(new IssueSpec(12, "P12-01 Local Behavioral Friction Analyzer", "Implement FrictionAnalyzerEngine analyzing completion logs to highlight friction points.", "Identifies missed habit patterns locally without external server transmission.", "Medium", List.of("ai", "analytics", "usecase"), "S"));
        list.add(new IssueSpec(12, "P12-02 Optimal Reminder Timing Recommendation Engine", "Implement OptimalTimingEngine computing completion timestamps to suggest ideal reminder times.", "Recommends time adjustments to maximize completion probability.", "Medium", List.of("ai", "notifications", "usecase"), "S"));
        list.add(new IssueSpec(12, "P12-03 Natural Language Processing (NLP) Habit Parser", "Implement NlpHabitParser extracting title, frequency, target value, and target time from text.", "Accurately parses natural language strings into structured habit fields.", "Medium", List.of("ai", "domain"), "M"));
        list.add(new IssueSpec(12, "P12-04 NLP Input Interface in Create Habit Screen", "Add natural language text/voice bar at top of CreateHabitScreen auto-populating controls.", "Typing natural text auto-fills title, frequency, target, and reminder controls.", "Medium", List.of("ui", "ai"), "S"));
        list.add(new IssueSpec(12, "P12-05 Monthly AI Coach Insights UI Components", "Build AiCoachInsightCard displaying actionable behavioral recommendations on Dashboard.", "Displays personalized insight cards with dismiss and apply actions.", "Low", List.of("ui", "ai"), "S"));
        list.add(new IssueSpec(12, "P12-06 AI Coach Rules & Parser Unit Tests", "Write unit tests for NLP parsing edge cases, friction rules, and timing optimization.", "100% pass rate across AI Coach test suite.", "High", List.of("testing", "ai"), "M"));
        list.add(new IssueSpec(12, "P12-07 Release & Verification", "Run analyze, test, manual QA, update docs, tag v0.9.5-beta, build APK.", "0 analyze errors, 100% tests pass, release APK built, release v0.9.5-beta published.", "High", List.of("release", "documentation"), "S"));
        // Phase 13
        list.add(new IssueSpec(13, "P13-01 Comprehensive Provider & Use Case Unit Test Suite", "Expand test suite to ensure 100% code coverage across all domain use cases and state notifiers.", "flutter test --coverage passes with 100% coverage on domain and state layers.", "High", List.of("testing", "riverpod", "usecase"), "M"));
        list.add(new IssueSpec(13, "P13-02 Golden UI Test Suite for Light & Dark Themes", "Write golden visual regression tests for Dashboard, Create Habit, Analytics, and Settings screens.", "Golden image comparison passes with 0 pixel mismatch across light/dark themes.", "High", List.of("testing", "ui"), "M"));
        list.add(new IssueSpec(13, "P13-03 Rendering Performance & RepaintBoundary Optimization", "Audit widget trees with Flutter Profiler, wrap heavy list items in RepaintBoundary.", "Zero dropped frames during fast scrolling on baseline mobile hardware.", "High", List.of("performance", "ui"), "M"));
        list.add(new IssueSpec(13, "P13-04 Accessibility & Screen Reader (TalkBack/VoiceOver) Audit", "Audit UI for WCAG 2.1 AA compliance: TalkBack/VoiceOver compatibility, Semantics labels on custom widgets, minimum 48x48dp touch targets, 4.5:1 color contrast, keyboard focus order.", "Full screen reader support, 48x48dp minimum touch target compliance, 4.5:1 contrast, and passing semantics test checklist.", "Medium", List.of("accessibility", "ui", "ux"), "S"));
        list.add(new IssueSpec(13, "P13-05 Production Release Configuration & App Bundle Build", "Configure release signing keys, obfuscation symbols, ProGuard rules, build Android App Bundle.", "Generates signed, obfuscated production binaries ready for Play Store & App Store.", "High", List.of("architecture", "release"), "M"));
        list.add(new IssueSpec(13, "P13-06 Final Release & Production Launch (v1.0.0)", "Execute final verification matrix, tag v1.0.0, publish GitHub release, update canonical docs.", "VerifyGithub returns 100% PASS matrix; v1.0.0 published on GitHub.", "High", List.of("release", "documentation"), "S"));
        return list;
    }
}
