import java.util.List;
import java.util.Map;

/** Automates adding repository issues to the GitHub Project board (replaces 04-populate-project.ps1). */
public final class PopulateProject {
    private PopulateProject() {}

    public static void main(String[] args) {
        System.exit(run());
    }

    static int run() {
        Gh.banner("Step 4: Populating Project with Issues", "Repository: " + Gh.REPO);
        System.out.println("Finding GitHub Project...");
        Gh.Result listRes = Gh.run("project", "list", "--owner", Gh.OWNER, "--format", "json");
        if (listRes.exitCode() != 0 || listRes.combined().contains("missing required scopes")) {
            System.out.println("  [NOTICE] GitHub CLI token lacks 'project' scope or project permissions.");
            System.out.println("  [NOTICE] Project population skipped non-fatally.");
            return 0;
        }
        List<Map<String, Object>> projects = Gh.parseList(listRes.stdout());
        Map<String, Object> target = projects.stream()
                .filter(p -> {
                    String title = Gh.str(p, "title");
                    return title.equalsIgnoreCase(Gh.PROJECT_TITLE) || title.contains("Habit Tracker");
                })
                .findFirst().orElse(null);

        if (target == null) {
            System.out.println("  [WARNING] Target project '" + Gh.PROJECT_TITLE + "' not found. Skipping population.");
            return 0;
        }
        int projectNumber = Gh.intVal(target, "number");
        System.out.println("Found Project #" + projectNumber + " ('" + Gh.str(target, "title") + "').");

        System.out.println("Fetching issues from repository...");
        List<Map<String, Object>> issues = Gh.parseList(
                Gh.run("issue", "list", "--repo", Gh.REPO, "--limit", "500", "--state", "all", "--json", "url,number,title").stdout());
        System.out.println("Adding " + issues.size() + " issues to Project #" + projectNumber + "...");

        int added = 0, skipped = 0;
        for (Map<String, Object> issue : issues) {
            int num = Gh.intVal(issue, "number");
            Gh.Result add = Gh.run("project", "item-add", String.valueOf(projectNumber),
                    "--owner", Gh.OWNER, "--url", Gh.str(issue, "url"));
            if (add.exitCode() == 0) {
                System.out.println("  [SUCCESS] Added Issue #" + num + " to Project");
                added++;
            } else {
                System.out.println("  [SKIP/WARNING] Issue #" + num + " - " + add.combined().trim());
                skipped++;
            }
        }
        System.out.println("----------------------------------------------------");
        System.out.println("Population Summary: Added/Verified: " + added + ", Skipped/Existing: " + skipped);
        return 0;
    }
}
