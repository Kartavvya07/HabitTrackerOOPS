import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Synchronizes GitHub milestones and issues with the refactored roadmap (replaces update_github_roadmap.ps1). */
public final class UpdateGithubRoadmap {
    private UpdateGithubRoadmap() {}

    public static void main(String[] args) {
        Gh.banner("Synchronizing GitHub Milestones & Issues", "Repository: " + Gh.REPO);
        List<Map<String, Object>> milestones = Gh.parseList(
                Gh.run("api", "repos/" + Gh.REPO + "/milestones?state=all").stdout());

        System.out.println("\nUpdating Milestone descriptions...");
        updateMilestone(milestones, 1, "Project setup, Riverpod state management, GoRouter, M3 theme, and Drift initialization.");
        updateMilestone(milestones, 2, "Implement core domain entities (Habit freezed entity), Drift HabitsTable, DTOs, mappers, and repositories.");
        updateMilestone(milestones, 3, "Create Habit vertical slice, CreateHabitNotifier, M3 form UI, color/icon selectors, and release verification.");
        updateMilestone(milestones, 4, "Reactive read stream, Riverpod StreamProvider, DashboardState management, and Dashboard UI feed.");
        updateMilestone(milestones, 5, "Habit logs table, progress logging, streak calculation algorithm, progress modals, and vacation mode.");
        updateMilestone(milestones, 6, "Local exact alarms, snooze/action buttons, reboot recovery, and battery optimization onboarding.");
        updateMilestone(milestones, 7, "Android Glance Jetpack Compose widgets and iOS WidgetKit interactive SwiftUI widgets.");
        updateMilestone(milestones, 8, "XP reward engine, quest lines, skill tree unlocks, regional milestones, and cosmetic badges.");
        updateMilestone(milestones, 9, "Aggregated analytics, GitHub-style contribution heatmaps, trend charts, and Health Connect / HealthKit sync.");
        updateMilestone(milestones, 10, "Local-first delta synchronization engine, CRDT conflict resolution, auth, and offline retry queue.");
        updateMilestone(milestones, 11, "Behavioral pattern analyzer, optimal reminder timing engine, NLP parser, and monthly AI performance insights.");
        updateMilestone(milestones, 12, "Provider unit tests, golden UI tests, performance profiling, accessibility audit, and production release build.");

        System.out.println("\nSynchronizing Phase 4 Issues (#401-#404)...");
        editAndClose(21, "Repository Reactive Read Layer", body(
                "Implement watchHabits() in HabitRepository emitting Stream<List<Habit>> ordered by createdAt DESC.",
                "Streams live database updates from Drift reactively.", "L", "COMPLETED"));
        editAndClose(22, "Riverpod StreamProvider Integration", body(
                "Expose habitsStreamProvider wrapping watchHabits() in presentation layer.",
                "Automatically streams live updates to downstream state providers on DB mutation.", "L", "COMPLETED"));
        editAndClose(23, "Dashboard State Management", body(
                "Design DashboardState sealed class (Loading, Empty, Loaded, Error) and dashboardProvider.",
                "Transforms repository stream into presentation-ready states with 100% unit tests.", "M", "COMPLETED"));

        Gh.run("issue", "edit", "24", "--repo", Gh.REPO, "--title", "Dashboard UI & Habit Cards", "--body", body(
                "Build DashboardScreen UI consuming dashboardProvider, habit card widgets, loading/empty states, and FAB navigation.",
                "Renders habits feed reactively with Material 3 cards and seamless FAB action to /create-habit.", "L", "PENDING (Next Active Task)"));
        Gh.run("issue", "reopen", "24", "--repo", Gh.REPO);
        System.out.println("  [OPEN #24 -> Issue #404] Dashboard UI & Habit Cards (Next Active Task)");

        Map<Integer, String> titles = new LinkedHashMap<>();
        titles.put(10, "Configure GoRouter & Riverpod Setup");
        titles.put(17, "Domain Use Cases & Riverpod State Notifier");
        titles.put(25, "Drift Habit Logs Table & Model");
        titles.put(26, "Completion Execution Use Case");
        titles.put(27, "Streak Calculation Engine");
        titles.put(28, "Numeric & Timer Progress Logging Modal");
        titles.put(49, "Unit & Provider Test Suite Verification");

        System.out.println("\nUpdating BLoC / legacy references in remaining issue descriptions...");
        for (Map.Entry<Integer, String> entry : titles.entrySet()) {
            Gh.run("issue", "edit", String.valueOf(entry.getKey()), "--repo", Gh.REPO, "--title", entry.getValue());
            System.out.println("  [UPDATED #" + entry.getKey() + "] " + entry.getValue());
        }

        System.out.println();
        Gh.banner("GitHub Repository Synchronization Completed!");
    }

    private static void updateMilestone(List<Map<String, Object>> milestones, int phase, String description) {
        String prefix = "Phase " + phase + " ";
        for (Map<String, Object> m : milestones) {
            String title = Gh.str(m, "title");
            if (title.startsWith(prefix)) {
                int num = Gh.intVal(m, "number");
                System.out.println("  Updating Milestone #" + num + ": " + title + "...");
                Gh.run("api", "repos/" + Gh.REPO + "/milestones/" + num, "-X", "PATCH", "--field", "description=" + description);
                return;
            }
        }
    }

    private static void editAndClose(int number, String title, String body) {
        Gh.run("issue", "edit", String.valueOf(number), "--repo", Gh.REPO, "--title", title, "--body", body);
        Gh.run("issue", "close", String.valueOf(number), "--repo", Gh.REPO, "--reason", "completed");
        System.out.println("  [CLOSED #" + number + "] " + title);
    }

    private static String body(String desc, String acceptance, String effort, String status) {
        return "## Description\n" + desc + "\n\n"
                + "## Acceptance Criteria\n" + acceptance + "\n\n"
                + "## Governance Metadata\n"
                + "- **Priority**: High\n"
                + "- **Effort**: " + effort + "\n"
                + "- **Phase**: Phase 4\n"
                + "- **Status**: " + status;
    }
}
