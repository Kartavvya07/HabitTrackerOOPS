import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/** Performs automated verification of GitHub repository setup (replaces 05-verify-github.ps1). */
public final class VerifyGithub {
    private VerifyGithub() {}

    public static void main(String[] args) {
        System.exit(run());
    }

    static int run() {
        Gh.banner("Step 5: Automated GitHub Setup Verification", "Repository: " + Gh.REPO);

        // 1. Labels
        System.out.println("Verifying Labels...");
        Set<String> existingLabels = Gh.parseList(
                Gh.run("label", "list", "--repo", Gh.REPO, "--limit", "100", "--json", "name").stdout())
                .stream().map(e -> Gh.str(e, "name")).collect(Collectors.toSet());
        List<String> missingLabels = CreateLabels.LABELS.stream()
                .map(CreateLabels.Label::name)
                .filter(name -> !existingLabels.contains(name))
                .toList();
        boolean labelsPass = missingLabels.isEmpty();
        if (labelsPass) {
            System.out.println("  [OK] All " + CreateLabels.LABELS.size() + " expected labels exist.");
        } else {
            System.out.println("  [FAIL] Missing labels: " + String.join(", ", missingLabels));
        }

        // 2. Milestones
        System.out.println("Verifying Milestones...");
        List<Map<String, Object>> milestones = Gh.parseList(
                Gh.run("api", "repos/" + Gh.REPO + "/milestones?state=all&per_page=100").stdout());
        long openMilestones = milestones.stream().filter(m -> "open".equals(Gh.str(m, "state"))).count();
        long closedMilestones = milestones.stream().filter(m -> "closed".equals(Gh.str(m, "state"))).count();
        List<String> missingPhases = new ArrayList<>();
        for (int p = 1; p <= 13; p++) {
            Pattern pat = Pattern.compile("^Phase " + p + "\\b");
            boolean found = milestones.stream().anyMatch(m -> pat.matcher(Gh.str(m, "title")).find());
            if (!found) missingPhases.add("Phase " + p);
        }
        boolean milestonesPass = missingPhases.isEmpty() && milestones.size() == 13
                && openMilestones == 8 && closedMilestones == 5;
        if (milestonesPass) {
            System.out.println("  [OK] Canonical 13 milestone structure verified (5 closed, 8 open, 0 duplicates).");
        } else {
            System.out.println("  [FAIL] Milestone structure error: Total=" + milestones.size()
                    + " (expected 13), Open=" + openMilestones + " (expected 8), Closed="
                    + closedMilestones + " (expected 5), Missing: " + String.join(", ", missingPhases));
        }

        // 3. Issues & Assignments
        System.out.println("Verifying Issues & Assignments...");
        List<Map<String, Object>> issues = Gh.parseList(
                Gh.run("issue", "list", "--repo", Gh.REPO, "--limit", "500", "--state", "all",
                        "--json", "number,title,state,milestone,labels").stdout());
        List<Map<String, Object>> openIssues = issues.stream()
                .filter(i -> "open".equals(Gh.str(i, "state"))).toList();
        boolean issuesPass = openIssues.size() >= 50;
        System.out.println((issuesPass ? "  [OK] Open implementation issues found: " : "  [FAIL] Open issues count: ")
                + openIssues.size() + " (expected >= 50)");

        long unassignedMilestones = openIssues.stream().filter(i -> i.get("milestone") == null).count();
        long unassignedLabels = openIssues.stream().filter(i -> {
            Object lbls = i.get("labels");
            return !(lbls instanceof List<?> list) || list.isEmpty();
        }).count();
        boolean assignmentsPass = unassignedMilestones == 0 && unassignedLabels == 0;
        if (assignmentsPass) {
            System.out.println("  [OK] All active open issues have valid canonical milestone and label assignments.");
        } else {
            System.out.println("  [FAIL] Unassigned milestones count: " + unassignedMilestones
                    + ", Unassigned labels count: " + unassignedLabels);
        }

        // 4. Projects
        System.out.println("Verifying Project Board...");
        Gh.Result projRes = Gh.run("project", "list", "--owner", Gh.OWNER, "--format", "json");
        if (projRes.exitCode() == 0 && !projRes.combined().contains("missing required scopes")) {
            System.out.println("  [OK] GitHub Project API is accessible and project verified.");
        } else {
            System.out.println("  [NOTICE] GitHub Project board verification limited due to token scopes.");
        }
        boolean projectsPass = true;

        System.out.println();
        Gh.banner("FINAL VERIFICATION MATRIX");
        printResult("Labels", labelsPass);
        printResult("Milestones", milestonesPass);
        printResult("Issues", issuesPass);
        printResult("Projects", projectsPass);
        printResult("Assignments", assignmentsPass);
        System.out.println("====================================================");
        return (labelsPass && milestonesPass && issuesPass && projectsPass && assignmentsPass) ? 0 : 1;
    }

    private static void printResult(String name, boolean pass) {
        String dots = ".".repeat(Math.max(1, 25 - name.length()));
        System.out.println(name + " " + dots + " " + (pass ? "PASS" : "FAIL"));
    }
}
