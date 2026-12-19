import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/** Idempotently creates or updates GitHub milestones (replaces create_milestone.ps1). */
public final class CreateMilestone {
    private record Milestone(int phase, String title, String description) {}

    private static final List<Milestone> MILESTONES = List.of(
            new Milestone(1, "Phase 1 - Core Infrastructure", "Project setup, dependency injection, routing, theming, Drift initialization, logging."),
            new Milestone(2, "Phase 2 - Domain & Data Layer", "Implement entities, repositories, Drift tables, DAOs, mappers, and tests."),
            new Milestone(3, "Phase 3 - Habit CRUD & Management", "Habit creation, editing, deletion, templates, categories, and NLP parser."),
            new Milestone(4, "Phase 4 - Habit Dashboard", "Dashboard, habit cards, filtering, Material 3 UI, and responsive layouts."),
            new Milestone(5, "Phase 5 - Habit Loop & Streak Engine", "Habit logs table, progress logging, streak calculation algorithm, progress modals, and vacation mode."),
            new Milestone(6, "Phase 6 - Habit Management", "Habit edit form, archiving mechanics, deletion, and swipe actions."),
            new Milestone(7, "Phase 7 - Notification & Reminder Engine", "Local exact alarms, snooze, notification action buttons, and reboot recovery."),
            new Milestone(8, "Phase 8 - Interactive Native Home Screen Widgets", "Android Glance widgets and iOS WidgetKit widgets."),
            new Milestone(9, "Phase 9 - Gamification Engine", "XP, levels, quest lines, skill trees, achievements, and rewards."),
            new Milestone(10, "Phase 10 - Analytics & Health Integrations", "Charts, contribution heatmaps, Health Connect, and HealthKit."),
            new Milestone(11, "Phase 11 - Cloud Sync & Authentication", "Local-first delta synchronization, authentication, and CRDT conflict resolution."),
            new Milestone(12, "Phase 12 - AI Coach & Smart Features", "Behavior analysis, reminder optimization, NLP parser, and AI insights."),
            new Milestone(13, "Phase 13 - Performance, Accessibility & Production Release", "Golden tests, 100% provider unit tests, rendering optimization, accessibility audit, and v1.0 release.")
    );

    private CreateMilestone() {}

    public static void main(String[] args) {
        Gh.banner("Creating / Updating GitHub Milestones");
        List<Map<String, Object>> existing = Gh.parseList(
                Gh.run("api", "repos/" + Gh.REPO + "/milestones?state=all&per_page=100").stdout());

        for (Milestone m : MILESTONES) {
            Pattern phasePattern = Pattern.compile("^Phase " + m.phase() + "\\b");
            Map<String, Object> match = existing.stream()
                    .filter(ex -> Gh.str(ex, "title").equals(m.title())
                            || phasePattern.matcher(Gh.str(ex, "title")).find())
                    .findFirst().orElse(null);

            if (match != null) {
                int num = Gh.intVal(match, "number");
                if (Gh.str(match, "title").equals(m.title()) && Gh.str(match, "description").equals(m.description())) {
                    System.out.println("[SKIP] '" + m.title() + "' (ID #" + num + ") already exists and is up to date.");
                } else {
                    System.out.println("[UPDATE] Updating milestone #" + num + " to '" + m.title() + "'...");
                    Gh.run("api", "repos/" + Gh.REPO + "/milestones/" + num,
                            "--method", "PATCH", "--field", "title=" + m.title(), "--field", "description=" + m.description());
                    System.out.println("[ OK ] Milestone #" + num + " updated successfully.");
                }
            } else {
                System.out.println("[CREATE] Creating milestone '" + m.title() + "'...");
                Gh.run("api", "repos/" + Gh.REPO + "/milestones",
                        "--method", "POST", "--field", "title=" + m.title(), "--field", "description=" + m.description());
                System.out.println("[ OK ] Created '" + m.title() + "'");
            }
        }
        Gh.banner("Finished processing milestones");
    }
}
