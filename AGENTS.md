# Habit Tracker agent instructions

- Keep JavaFX desktop UI (`desktop/`), native Android Java UI (`android/`), and MySQL JDBC backend (`database/mysql/`) work scoped to the requested feature or bug. Identify the expected behavior and how to verify it before editing.
- For a distinct task, start a fresh thread when practical. Carry forward a short handoff with the branch or commit, relevant decisions, verification results, and open issues.
- Use targeted searches and read the relevant sections of files. Keep command output to summaries and actionable errors. For visual work, use the smallest set of screenshots that shows the issue and group feedback before the next preview.
- Run the focused tests for the changed behavior first. Run broader checks when the change warrants them, and build an APK when requested or needed for verification. Diagnose recurring failures before retrying.
- Use medium reasoning for routine edits when the setting is available. Reserve higher effort for complex migrations, data correctness issues, and difficult debugging.
- Finish with a brief summary of what changed, what passed, and what remains unverified.
