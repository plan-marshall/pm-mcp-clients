envelope_version=1
sender_type=plan
sender_id=claude-terminal-review
epic=ui-improvements-2
kind=finding
created=2026-12-14T19:34:57Z

# Finding cluster TC-8: Reports, system, cleanup and the runtime's acts

Source: PLAN-17, `doc/claude_review/ux/terminal-assessment-2026-12.adoc` (walked at `65b6a045`, before PLAN-6 and PLAN-7 landed; written on `5391324c`). The findings table there holds every TE with its state, size, colour mode, language, capture file, design line and evidence; the captures stay on the operator's machine (`.plan/temp/terminal-review/caps/` of the PLAN-17 worktree, moved to the main checkout's `.plan/temp/`).

**Findings (22):** TE-204 (major), TE-205 (major), TE-206 (major); minor and polish: TE-207, TE-208, TE-209, TE-210, TE-211, TE-212, TE-213, TE-214, TE-215, TE-216, TE-217, TE-218, TE-219, TE-220, TE-222, TE-223, TE-224, TE-225, TE-226.

**What a person sees.** `runtime upgrade --check` asks no consent and never prints the versions. Printed `reports` splits the id across lines at 80; the reports level says 7 unread and lists 5. The system view's sub-rows do not align; a narrow `system` prints the generic fallback.

**The agreed design.** No part of the agreed design beyond the frame (TC-4) and the colour rule (TC-9). TE-221 (the cleanup summary's wrapping) is held by the epic's open defects §B, PLAN-233 L3-1, and is not part of this cluster.

**Proposed deliverables (one plan, 4 deliverables).** Every deliverable is test-first: the named test fails at the head the plan starts from and passes with the change; screens are proved by `ScreenCaptureIT` capture lines at 80×24, 120×40 and 200×50 in `en` and `de` (and 80×24 `NO_COLOR`, ASCII, `TERM=dumb` where the cluster touches degradation), read in the landing report.
1. The version check. Done when: asks `check_updates`, prints both versions (TE-204), transcript test.
2. Reports. Done when: printed rows fit 80 (TE-205); the unread count matches the list or names where the rest are (TE-206).
3. System. Done when: aligned sub-rows, its own too-narrow text with the widths (TE-224 with TE-293 of TC-6).
4. Cleanup, runtime and the rest. Done when: the area's minor and polish findings, each with a transcript or capture test.

**Expected surface** (from the register, swept against the tree at `5391324c`; new files marked):
- `pm-api/src/main/resources/messages/operator.de.properties`
- `pm-api/src/main/resources/messages/operator.en.properties`
- `pm-operator/src/main/java/de/planmarshall/operator/CleanupCommand.java`
- `pm-operator/src/main/java/de/planmarshall/operator/ClientCommand.java`
- `pm-operator/src/main/java/de/planmarshall/operator/PlanCommand.java`
- `pm-operator/src/main/java/de/planmarshall/operator/PmOperator.java`
- `pm-operator/src/main/java/de/planmarshall/operator/ProjectCommand.java`
- `pm-operator/src/main/java/de/planmarshall/operator/ReportsCommand.java`
- `pm-operator/src/main/java/de/planmarshall/operator/RuntimeActDialogue.java`
- `pm-operator/src/main/java/de/planmarshall/operator/RuntimeCommand.java`
- `pm-operator/src/main/java/de/planmarshall/operator/StatusCommand.java`
- `pm-operator/src/main/java/de/planmarshall/operator/SweepCommand.java` (new)
- `pm-operator/src/main/java/de/planmarshall/operator/SystemCommand.java`
- `pm-operator/src/main/java/de/planmarshall/operator/overview/OverviewFullScreenApp.java`
- `pm-operator/src/main/java/de/planmarshall/operator/reports/ReportsLevel.java`

**Order.** Independent; after TC-9 for colour.

**Not in this cluster.** Findings held elsewhere are cross-referenced in the document's section "Findings and Parts to Clusters" and not filed again.
