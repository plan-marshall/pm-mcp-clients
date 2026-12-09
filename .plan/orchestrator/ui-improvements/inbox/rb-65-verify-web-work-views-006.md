envelope_version=1
sender_type=plan
sender_id=rb-65-verify-web-work-views
epic=ui-improvements
kind=finding
created=2026-12-09T08:28:19Z
revision=1
amended=2026-12-09T09:52:12Z

# Finding: CC-V-08 — numbers disagree across views

- Check: `CC-V-08` (link:doc/claude_review/cross-cutting/verification.adoc[Cross-Cutting, Verification]) — "For every
  pair of CC-F-09: the two numbers agree, or the view states 'showing n of m'."
- Verdict: `fail`, from link:doc/claude_review/verification-results/verify-web-work-views.adoc[Verification Results,
  The Web Work Views] at `b818009e`.
- Evidence:
  - The cleanup page's summary reads "12 plans · 2 epics · 40 logs · 5 read reports · 1 unenrolled project" and
    "frees 1.3 GB"; the system banner reads the same plan counts and "frees 1.9 GB". The cleanup's own detail list
    holds 3 plans and 1 epic, and no "showing n of m" bridges 12 to 3
    (`.plan/temp/screens/cc-v-08-cleanup-en-light-1440.png`).
  - The draining banner reads "Stopping when what runs is done · 1 left: execute task of fix-relay" and lists that one
    item, while the state declares two blockers (`fix-relay` task and `build-42`,
    `pm-mock-runtime/src/main/resources/scenarios/reports-and-system.json:2751-2765`).
  - The overview's epic counts disagree with its rows (see the `UC-V-08` finding).
  - The roles pair, the landings pair and the findings counts now agree.
- Plans concerned: `PLAN-54-web-reports-and-designer` (the cleanup summary and its details) and
  `PLAN-47-web-actions-by-state` (the draining banner and the system view's acts).
- Nothing was fixed here: this plan verifies and reports.
