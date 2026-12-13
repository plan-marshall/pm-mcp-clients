envelope_version=1
sender_type=plan
sender_id=rb-65-verify-web-work-views
epic=ui-improvements
kind=finding
created=2026-12-09T08:28:12Z

# Finding: UX-V-04 — three views set their own page width

- Check: `UX-V-04` (link:doc/claude_review/ux/verification.adoc[UX, Verification]) — "No view sets its own page width
  (a lint rule or test greps view styles for `max-width` on the page root)".
- Verdict: `fail`, from link:doc/claude_review/verification-results/verify-web-work-views.adoc[Verification Results,
  The Web Work Views] at `b818009e`.
- Evidence: `pageWidth.test.ts` is green and its controls prove the guard reports a width when it sees one, but the
  test only lists the seven views on a page template. Three views that are not on a template cap their own root:
  - `pm-web-app/src/lib/views/SettingsView.svelte:1739` — `.settings-view { max-width: 64rem }`
  - `pm-web-app/src/lib/views/CleanupView.svelte:704` — `.cleanup-container { max-width: 1000px }`
  - `pm-web-app/src/lib/views/ProjectExplorerView.svelte:1698` — `.projects-lens { max-inline-size: 1400px }`
- Plan concerned: `PLAN-60-web-settings-one-place` (the settings view), with `PLAN-54-web-reports-and-designer`
  (cleanup) and `PLAN-59-web-projects-and-onboarding` (projects lens).
- Nothing was fixed here: this plan verifies and reports.
