import java.util.List;
import java.util.Map;

/** Automates creation and updating of GitHub repository labels (replaces 01-create-labels.ps1). */
public final class CreateLabels {
    record Label(String name, String color, String description) {}

    static final List<Label> LABELS = List.of(
            new Label("feature", "a2eeef", "Work Type: New feature implementation"),
            new Label("bug", "d73a4a", "Work Type: Problem or unexpected failure in existing code"),
            new Label("enhancement", "a2eeef", "Work Type: Improvement to an existing capability"),
            new Label("documentation", "0075ca", "Work Type: Improvements or additions to documentation"),
            new Label("architecture", "0052cc", "Domain: Clean Architecture structural decisions and abstractions"),
            new Label("database", "bfd4f2", "Domain: Drift SQLite schema, migrations, DTOs and query performance"),
            new Label("domain", "0e8a16", "Domain: Immutable domain entities, value objects, and pure use cases"),
            new Label("repository", "1d76db", "Domain: Repository interfaces and Drift data access implementations"),
            new Label("usecase", "5319e7", "Domain: Business logic use cases executing core application rules"),
            new Label("riverpod", "fbca04", "Domain: Riverpod state providers, stream providers, and state notifiers"),
            new Label("ui", "f9d0c4", "Domain: Presentation layer pages, layouts and Material Design 3"),
            new Label("ux", "e99695", "Domain: Micro-animations, transitions and interactive design tokens"),
            new Label("notifications", "d4c5f9", "Domain: Local exact alarms, action buttons, and system triggers"),
            new Label("widgets", "bfdadc", "Domain: Android Glance and iOS WidgetKit native home screen widgets"),
            new Label("analytics", "c2e0c6", "Domain: Data visualizations, heatmaps and HealthKit/Health Connect"),
            new Label("gamification", "fef2c0", "Domain: Quest lines, skill trees, milestones and cosmetic unlocks"),
            new Label("sync", "fbca04", "Domain: Local-first cloud sync engine (PowerSync/ElectricSQL)"),
            new Label("ai", "bfd4f2", "Domain: AI Coach behavioral insights and habit recommendations"),
            new Label("performance", "c5def5", "Governance: Memory efficiency, RepaintBoundary and zero-latency target"),
            new Label("security", "b60205", "Governance: Encryption, secure storage and privacy compliance"),
            new Label("accessibility", "d4c5f9", "Governance: WCAG 2.1 AA compliance, semantics, screen readers, touch targets"),
            new Label("native", "0052cc", "Platform: Native Kotlin Glance and Swift WidgetKit integration"),
            new Label("release", "0075ca", "Governance: Milestone release verification, git tag, and APK bundle build"),
            new Label("testing", "d4c5f9", "Quality: Unit, Riverpod, repository and golden UI automated tests"),
            new Label("refactor", "1d76db", "Quality: Code improvements without behavior changes"),
            new Label("technical-debt", "961501", "Quality: Deferred refactoring or structural enhancements"),
            new Label("high-priority", "b60205", "Priority: Critical blocker for current milestone completion"),
            new Label("good-first-issue", "7057ff", "Onboarding: Well-scoped entry task for new contributors")
    );

    private CreateLabels() {}

    public static void main(String[] args) {
        System.exit(run());
    }

    static int run() {
        Gh.banner("Step 1: Creating & Updating GitHub Labels", "Repository: " + Gh.REPO);
        System.out.println("Fetching existing labels...");
        List<Map<String, Object>> existing = Gh.parseList(
                Gh.run("label", "list", "--repo", Gh.REPO, "--limit", "100", "--json", "name,color,description").stdout());

        int created = 0, updated = 0, skipped = 0;
        for (Label label : LABELS) {
            Map<String, Object> match = existing.stream()
                    .filter(e -> Gh.str(e, "name").equalsIgnoreCase(label.name()))
                    .findFirst().orElse(null);
            if (match != null) {
                String color = Gh.str(match, "color").replaceFirst("^#", "");
                String desc = Gh.str(match, "description");
                if (color.equalsIgnoreCase(label.color()) && desc.equals(label.description())) {
                    System.out.println("  [SKIP] Label '" + label.name() + "' already up-to-date");
                    skipped++;
                } else {
                    System.out.println("  [UPDATE] Updating label '" + label.name() + "'...");
                    Gh.Result res = Gh.run("label", "edit", label.name(),
                            "--color", label.color(), "--description", label.description(), "--repo", Gh.REPO);
                    if (res.exitCode() == 0) {
                        System.out.println("  [SUCCESS] Updated '" + label.name() + "'");
                        updated++;
                    } else {
                        System.out.println("  [WARNING] Failed to update '" + label.name() + "'");
                    }
                }
            } else {
                System.out.println("  [CREATE] Creating label '" + label.name() + "'...");
                Gh.Result res = Gh.run("label", "create", label.name(),
                        "--color", label.color(), "--description", label.description(), "--repo", Gh.REPO);
                if (res.exitCode() == 0) {
                    System.out.println("  [SUCCESS] Created '" + label.name() + "'");
                    created++;
                } else {
                    System.out.println("  [WARNING] Failed to create '" + label.name() + "'");
                }
            }
        }
        System.out.println("----------------------------------------------------");
        System.out.println("Labels Summary: Created: " + created + ", Updated: " + updated + ", Skipped: " + skipped);
        return 0;
    }
}
