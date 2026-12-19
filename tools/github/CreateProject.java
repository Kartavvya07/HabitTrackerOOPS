import java.util.List;
import java.util.Map;

/** Automates creation of the GitHub Project board (replaces 03-create-project.ps1). */
public final class CreateProject {
    private CreateProject() {}

    public static void main(String[] args) {
        System.exit(run());
    }

    static int run() {
        Gh.banner("Step 3: Creating GitHub Project Board",
                "Owner: " + Gh.OWNER + " | Title: " + Gh.PROJECT_TITLE);
        System.out.println("Checking for existing projects...");
        Gh.Result listRes = Gh.run("project", "list", "--owner", Gh.OWNER, "--format", "json");
        if (listRes.exitCode() != 0 || listRes.combined().contains("missing required scopes")) {
            System.out.println("  [NOTICE] GitHub CLI token lacks 'project' scope or project permissions.");
            System.out.println("  [NOTICE] GitHub Project creation step skipped non-fatally.");
            return 0;
        }
        List<Map<String, Object>> projects = Gh.parseList(listRes.stdout());
        Map<String, Object> existing = projects.stream()
                .filter(p -> {
                    String title = Gh.str(p, "title");
                    return title.equalsIgnoreCase(Gh.PROJECT_TITLE) || title.contains("Habit Tracker");
                })
                .findFirst().orElse(null);

        if (existing != null) {
            System.out.println("  [SKIP] Project '" + Gh.str(existing, "title")
                    + "' already exists (Number: " + Gh.intVal(existing, "number") + ").");
        } else {
            System.out.println("  [CREATE] Creating GitHub Project '" + Gh.PROJECT_TITLE + "'...");
            Gh.Result create = Gh.run("project", "create", "--owner", Gh.OWNER, "--title", Gh.PROJECT_TITLE);
            if (create.exitCode() == 0) {
                System.out.println("  [SUCCESS] GitHub Project created successfully!");
            } else {
                System.out.println("  [WARNING] Could not create project automatically: " + create.combined().trim());
            }
        }
        System.out.println("----------------------------------------------------");
        return 0;
    }
}
