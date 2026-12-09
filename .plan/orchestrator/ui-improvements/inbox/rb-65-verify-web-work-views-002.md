envelope_version=1
sender_type=plan
sender_id=rb-65-verify-web-work-views
epic=ui-improvements
kind=finding
created=2026-12-09T08:28:12Z

# Finding: UX-V-06 — `project_not_found` has no title, cause, or act

- Check: `UX-V-06` (link:doc/claude_review/ux/verification.adoc[UX, Verification]) — "`plan_not_found` and
  `project_not_found` show a title, a cause, and an act; the code only under 'Details'".
- Verdict: `fail`, from link:doc/claude_review/verification-results/verify-web-work-views.adoc[Verification Results,
  The Web Work Views] at `b818009e`.
- Evidence: `/plans/does-not-exist` draws the whole pattern — "This entry does not exist", "Check the id or pick the
  entry from the list again.", "Try again", and `scope_not_found` under "Details"
  (`.plan/temp/screens/ux-v-06-plan-not-found-details-en-light-1440.png`). `/projects/does-not-exist` draws the
  projects list and only a muted line in the object column: "No project is enrolled as does-not-exist."
  (`.plan/temp/screens/ux-v-06-project-not-found-en-light-1440.png`, `data-testid="project-page-not-found"`); it has
  no title, no cause, no act, and no code.
- Plan concerned: `PLAN-59-web-projects-and-onboarding`.
- Nothing was fixed here: this plan verifies and reports.
