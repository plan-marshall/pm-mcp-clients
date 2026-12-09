envelope_version=1
sender_type=plan
sender_id=rb-65-verify-web-work-views
epic=ui-improvements
kind=finding
created=2026-12-09T08:28:19Z
revision=2
amended=2026-12-09T10:00:14Z

# Finding: UC-V-06 — the plan tree draws six phases, not seven

- Check: `UC-V-06` (link:doc/claude_review/use-cases/verification.adoc[Use Cases, Verification]) — "A finished phase
  expands to its workflow with taken and not-taken steps. A node without children has no expander. The Intent tab shows
  goal, criteria, non-goals. `process.pruned-lane` shows 'Not in this plan'."
- Verdict: `fail` as written, from link:doc/claude_review/verification-results/verify-web-work-views.adoc[Verification
  Results, The Web Work Views] at `b818009e`.
- Evidence: the expanders pass — `execute` expands to its workflow with taken and not-taken steps ("CI failure not
  taken", "Run the integration tests not taken"), and a leaf phase has no expander
  (`.plan/temp/screens/uc-v-06-phase-execute-en-light-1440.png`); the Intent tab shows the goal, four criteria with
  their met/not-met state and two non-goals (`.plan/temp/screens/uc-v-06-intent-en-light-1440.png`). The phase list is
  six — `init`, `refine`, `outline`, `plan`, `execute`, `finalize` — where `doc/design/shared/plan-view.adoc:45` names
  seven, including `sanity-check`, and no pack carries `phase.name.sanity-check` although
  `texts-and-languages.adoc:156` names it. `process.pruned-lane` is `not verified`: the state declares only a summary
  and its process is the scenario's default.
- Plan concerned: `PLAN-55-web-plan-page` (the plan page's phase tree), with the owed seven-phases staging
  (doc-review-2026-11-24-001 § 2).
- Nothing was fixed here: this plan verifies and reports.
