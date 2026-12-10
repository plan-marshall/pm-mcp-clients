envelope_version=1
sender_type=plan
sender_id=rb-63-verify-cli-presentation
epic=ui-improvements
kind=finding
created=2026-12-10T06:01:57Z

# Finding: `CLI-CC-V-02` fails on four raw-data surfaces of the walk

**Check:** `CLI-CC-V-02` of `doc/claude_review/cli/cross-cutting/verification.adoc` — no screen of the walk shows
`remediation.ci-failure`, `ci_check:`, `submit:`, `(step current)`, a lone `-`, a link name, or an ISO time; and a plan
has the same title in the overview, the plan view, the dialogues, `questions` and ended work.

**Verdict:** `fail`.

**Evidence:** the unit-level scans pass — `TuiCapabilityIT.screensAndTranscriptsHaveNoRawWireTokensOrPlaceholders`
(overview, plan view, printed tree, printed epic, `status`, `projects`, `questions`) and
`transcriptsHaveNoRawResidue` report no `remediation.`, `ci_check:`, `(step current)`, lone `-` or ISO instant. The
walk over the capture sets finds four violations (all at commit `d0823513`):

. *A raw link name on the activity screen.* `pm-operator/target/screens/15-cli-footer-and-help-overlay/activity-120-en.after.txt:10`
   (and `-de.after.txt:10`) reads `14:03:40  link  submit:TASK-003` — the event's link relation `submit` with a raw
   target `TASK-003`, which is both the literal `submit:` and a link name.

. *A raw ISO instant in the console.* `pm-operator/target/screens/14-cli-gate-scope/questions-120-en.txt:3`, and the
   same line in `PLAN-84/console-find-120x30-en.txt:3`, `PLAN-224/help-console-120-de.after.txt:3` and every console
   capture, reads `▪ 7 unread reports since 2026-10-13T08:00:00Z · reports shows them` — the ISO instant is printed,
   not the relative age the display layer gives every other screen.

. *A raw URI as a level's scope.* Pressing `E` on a "Needs you" row opens the ended-work level on the row's link
   target: `pm-operator/target/screens/15-cli-footer-and-help-overlay/overview-120-en-E.after.txt:1` reads
   `plan-marshall  Ended work · needs%3Afindings%7C%2Fapi%2Fv1%2Fepics%2Frelay-hardening%40project%3Apm-mcp-cl…` and
   line 3 `▶ Nothing in needs%3Afindings%7C%2Fapi%2Fv1%2Fepics%2F…`; the German arm (`overview-120-de-E.after.txt:1,3`)
   is the same. That is a raw id and a link target on the screen, and an empty state for a scope no operator typed.

. *One plan, two names.* The overview names the plan by title (`Fix Relay Transport`,
   `PLAN-50/overview-120x30-en.txt:3`), the questions list by id (`Q-007  plan fix-relay`,
   `14-cli-gate-scope/questions-120-en.txt:2`) and the plan view by id (`fix-relay · execute · running · 2 h 10 min ·
   #214`, `PLAN-50/plan-view-120x30-en.txt:3`), which is the "one plan is shown by title in one view and by id in the
   next" defect of the analysis, still present.

**Plan concerned:** PLAN-34 (`cli-display-layer`) for the time rule and the one id-to-title rule, with PLAN-13
(`cli-event-contract`) for the activity screen's event links and PLAN-104 (`cli-console-third-residue`) for the
console's unread-reports line. Which of the three owns the ended-work scope of a needs row is triage's call; PLAN-05
(`cli-summary-line-and-start-script`) and PLAN-50 (`cli-column-grid`) both touched the overview level.

**Nothing was fixed:** this plan verifies only.
