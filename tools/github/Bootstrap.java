import java.util.List;
import java.util.function.IntSupplier;

/** Orchestrates GitHub setup steps 01-05 (replaces 06-bootstrap.ps1). */
public final class Bootstrap {
    private record Step(String name, IntSupplier action) {}

    private Bootstrap() {}

    public static void main(String[] args) {
        Gh.banner("HABIT TRACKER - GITHUB AUTOMATION BOOTSTRAP");
        System.out.println("Starting automation execution sequence...\n");

        List<Step> steps = List.of(
                new Step("CreateLabels", CreateLabels::run),
                new Step("CreateIssues", CreateIssues::run),
                new Step("CreateProject", CreateProject::run),
                new Step("PopulateProject", PopulateProject::run),
                new Step("VerifyGithub", VerifyGithub::run)
        );

        int succeeded = 0;
        for (Step step : steps) {
            System.out.println(">>> Executing: " + step.name() + " ...");
            int code = step.action().getAsInt();
            if (code == 0) {
                System.out.println(">>> [SUCCESS] " + step.name() + " completed successfully.");
                succeeded++;
            } else {
                System.out.println(">>> [WARNING/ERROR] " + step.name() + " returned non-zero code (" + code + ").");
            }
            System.out.println();
        }

        Gh.banner("BOOTSTRAP EXECUTION COMPLETE", "Completed Steps: " + succeeded + " / " + steps.size());
    }
}
