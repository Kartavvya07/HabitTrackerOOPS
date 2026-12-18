# UI Direction and Reference Brief

**Status:** Review draft only. No UI code has been changed.  
**Product:** Habit Tracker, an offline-first Android habit tracker.  
**Implementation boundary:** Keep Flutter for the interface; Java owns the Android domain, data, reminders, widgets, and platform behavior.  
**Purpose:** Agree on a distinct visual and interaction direction before any redesign work.

## What the current app contains

- Dashboard with a daily summary, completion ring, streak indicators, vacation banner, habit cards, and create/archive/settings actions.
- Create/edit habit flows with type, target, schedule, color/icon, duration, and reminder controls.
- Archived-habit management and a settings screen for vacation mode, notifications, battery guidance, and JSON backup/restore.
- Material 3 Flutter components and a small, consistent route set.

Code inspection note: the project uses Flutter `Icons.*` Material icons. There is no Lucide package/dependency in `pubspec.yaml`; the brief should replace generic icon treatment where it hurts the experience, rather than claim a Lucide library is installed.

## UI problems to solve

- Make the most common task—understanding today and logging progress—immediately obvious.
- Reduce the sense of a generic collection of rounded cards. Use grouping, alignment, and information hierarchy to explain why each item belongs together.
- Give habits and progress information a useful visual structure without decorative gradients, oversized abstract illustrations, meaningless charts, or invented metrics.
- Keep habit creation approachable while making advanced schedules and tracking types available progressively.
- Make history useful for reflection and correction, not just a wall of colored cells.
- Make success, missed days, paused habits, reminders, empty states, and errors feel calm and specific. Do not shame users for missed days.
- Preserve clear touch targets, readable contrast, dynamic text/layout behavior, and screen-reader labels.

## Anti-goals

- No copied Streak screen composition, text, artwork, icon pack, or branded motifs.
- No generic “AI app” aesthetic: decorative glow/gradient layers, repeated floating cards, arbitrary glass effects, unrelated icon badges, filler descriptions, fake social proof, and metric tiles without a defined calculation.
- No forced gamification, streak-loss pressure, or confetti on every action. Celebration should be restrained and earned.
- No novelty navigation that hides the daily logging action.
- No visual design that imitates Mobbin examples screen-for-screen; use references to study interaction patterns and hierarchy only.

## Reference material

There is no connected Mobbin account/tool in this workspace. These public Mobbin pages were available and are references for pattern study, not implementation comps:

- [Habitify Android progress report](https://mobbin.com/explore/screens/8981a6d0-b198-4b25-aeef-015cf370d460): inspect the progress-report pattern and how calendar and streak information share a screen.
- [Mobbin progress screens](https://mobbin.com/explore/mobile/screens/progress): compare ways apps show progress over time.
- [Mobbin charts and dashboard screens](https://mobbin.com/explore/mobile/screens/charts): study chart labels, summaries, and density on mobile.
- [Mobbin dashboard patterns](https://mobbin.com/explore/mobile/screens/dashboard): reference common dashboard hierarchy and navigation patterns.
- [Streak feature overview](https://github.com/InlitX/streak#features): use its Today/Focus/Statistics/Insights/Amounts/Notes groupings as product scope context, not as a visual spec.

## Proposed product structure for review

Keep the daily screen focused. Give the growing feature set explicit homes rather than loading more sections into the dashboard:

1. **Today:** today’s scheduled habits, quick logging, progress summary, and a small date strip for nearby days.
2. **History:** month/week navigation, per-habit detail, retroactive corrections, and day notes.
3. **Focus:** current session, session history, and goal.
4. **Tasks:** projects, tags, and task-linked habits.
5. **Insights:** transparent totals, consistency, monthly progress, and streak history.
6. **Settings:** reminders, appearance, data import/export, app lock, and privacy controls.

This is a navigation proposal. The final number and names of destinations should follow what ships first; do not expose empty sections before their features exist.

## Interaction and visual principles

- Lead with the user’s local date and a clear “what can I do now?” action.
- Make completion state visible in each habit row and update it immediately after a tap; allow undo when the operation is reversible.
- Use charts only when they answer a concrete question. Pair every score with its time range and definition.
- Keep calendar/activity colors consistent with habit identity, but use labels or shape as a second signal for accessibility.
- Use one deliberate icon language. Prefer a small number of recognizable, functional icons; use text labels for ambiguous actions.
- Use native Android interaction expectations for navigation, pickers, notifications, widgets, permissions, and back behavior.
- Keep design tokens and shared components consistent while allowing each screen’s content to determine its layout.

## Review questions

- Does the proposed Today / History / Focus / Tasks / Insights / Settings structure fit the app, or should any area be combined?
- Should the experience stay strictly calm and utilitarian, or include a modest celebratory tone for meaningful milestones?
- Which feature group should shape the first visual redesign: Today and history, or Today and focus?
- Is there an existing app name/logo/color identity to preserve beyond the current name and habit color selection?

## Reference and licensing boundary

Streak’s feature list is useful inspiration, but its repository is GPL-3.0-only with additional terms. This brief draws on publicly described product capabilities and does not authorize reuse of Streak code or assets. See [LICENSE](https://github.com/InlitX/streak/blob/main/LICENSE) and [ADDITIONAL_TERMS.md](https://github.com/InlitX/streak/blob/main/ADDITIONAL_TERMS.md).
