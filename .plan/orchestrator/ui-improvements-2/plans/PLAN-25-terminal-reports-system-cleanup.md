# PLAN-25: Reports, system, cleanup and the runtime's acts

epic: ui-improvements-2
workstream: WS-04

> Staged plan spec, one shippable unit. Staged 2026-12-14 by the orchestrator from the finding cluster TC-8 of PLAN-17's terminal assessment (`doc/claude_review/ux/terminal-assessment-2026-12.adoc`, merged as PR #847 at `5d42fb7c`), inbox message `claude-terminal-review-008`. The assessment is the yardstick and the agreed design: its sections _Findings_ (one row per TE-NN with state, size, colour mode, language, capture, design line and evidence), _The Operator's Decisions_ and _The Agreed Design_ are read first. This spec is SELF-SUFFICIENT for the build. **It adds no dependency.** 4 deliverables, every one test-first.
>
> Fifth grill run (2026-12-15): TE-224 is dropped as covered by PLAN-23's TE-293 and its `needed(view)` width API; `reports open` runs a named allow-list of read verbs only (TE-212); PLAN-25 updates its own Traceability rows; PLAN-7 lands first on `StatusCommand`.
>
> Sixth pass (2026-12-15): `SystemLevel` and `SystemFormatting` added to the Expected Surface (TE-217).

## Objective

**Findings (20):** TE-204 (major), TE-205 (major), TE-206 (major); minor and polish: TE-207, TE-208, TE-209, TE-210, TE-211, TE-212, TE-213, TE-214, TE-215, TE-216, TE-217, TE-218, TE-219, TE-220, TE-222, TE-223, TE-225. TE-224 (the `system` too-narrow text) is dropped here: PLAN-23's TE-293 builds the width API `needed(view)` and the too-narrow text for every full-screen view, `system` included, and its test covers it.

**What a person sees.** `runtime upgrade --check` asks no consent and never prints the versions. Printed `reports` splits the id across lines at 80; the reports level says 7 unread and lists 5. The system view's sub-rows do not align; a narrow `system` prints the generic fallback (which PLAN-23's TE-293 text replaces).

**The agreed design.** No part of the agreed design beyond the frame (TC-4) and the colour rule (TC-9). TE-221 (the cleanup summary's wrapping) is held by the epic's open defects §B, PLAN-233 L3-1, and is not part of this cluster. TE-226 (the stop question painted attention yellow) belongs to PLAN-26, which builds the colour rule; TE-293 (the generic too-narrow fallback text, `system` included) belongs to PLAN-23.

## Deliverables

1. **The version check**
   - What: The version check. The findings the Done-when names are read in `doc/claude_review/ux/terminal-assessment-2026-12.adoc` (section _Findings_): re-read each cited line at the head the plan starts from before the test is written; a finding is a lead, and one that no longer holds is recorded in the landing report, not built.
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-dev-java:javadoc
   - Done when: asks `check_updates`, prints both versions (TE-204), transcript test (evidence order: `test-first`).
2. **Reports**
   - What: Reports. The findings the Done-when names are read in `doc/claude_review/ux/terminal-assessment-2026-12.adoc` (section _Findings_): re-read each cited line at the head the plan starts from before the test is written; a finding is a lead, and one that no longer holds is recorded in the landing report, not built.
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-dev-java:javadoc
   - Done when: printed rows fit 80 (TE-205); the unread count never disagrees with the visible list: it shows what the list shows plus a suffix naming the rest, for example `5 · 2 in other projects` (TE-206) (evidence order: `test-first`).
3. **System**
   - What: System. The findings the Done-when names are read in `doc/claude_review/ux/terminal-assessment-2026-12.adoc` (section _Findings_): re-read each cited line at the head the plan starts from before the test is written; a finding is a lead, and one that no longer holds is recorded in the landing report, not built.
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-dev-java:javadoc
   - Done when: aligned sub-rows (a layout test of the system view's sub-rows at 80 and 120 columns in `en` and `de`); the too-narrow text of `system`, with the needed and the actual widths, is PLAN-23's (TE-293 and `needed(view)`; TE-224 is dropped here as covered), and this plan only checks that `system` uses what lands (evidence order: `test-first`).
4. **Cleanup, runtime and the rest**
   - What: Cleanup, runtime and the rest. The findings the Done-when names are read in `doc/claude_review/ux/terminal-assessment-2026-12.adoc` (section _Findings_): re-read each cited line at the head the plan starts from before the test is written; a finding is a lead, and one that no longer holds is recorded in the landing report, not built.
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-dev-java:javadoc
   - Done when: the area's remaining minor and polish findings, each with a transcript or capture test (evidence order: `test-first`); one line item per finding, with its expected result:
     - TE-207: `project release --yes` without `--reason` at an interactive console asks for the reason.
     - TE-208: `runtime stop`, `restart` and `upgrade` print the line naming what is left and the way out, not a bare status word.
     - TE-209: `system --watch` refreshes the view as the design says, and is no longer accepted and ignored.
     - TE-210: the `sweep` verb (`SweepCommand`, registered in `PmOperator`) and its `operator.cleanup.sweep_*` texts exist as `26-cleanup.adoc:32` designs them.
     - TE-211: `reports open` on a report without a detail, or with a body it cannot parse, prints a catalogue text, not the raw HTTP body.
     - TE-212: `reports open` runs a command of the `detail` only when its verb is on this allow-list: `plan`, `epic`, `needs`, `status`, `reports` (the read verbs); every other verb, any operator act and any `--yes` in a `detail` are refused with a catalogue text that names the refused verb, and nothing is sent.
     - TE-213: `runtime upgrade --notes` strips control sequences from the release notes and encodes the version in the query.
     - TE-214: `reports read` prints `<id> was already read.` for a read report.
     - TE-215: the `status` runtime line carries the lifecycle state.
     - TE-216: the printed system view's last line offers only the window and grouping it does not already show.
     - TE-217: `Enter` on Work in the system view opens the overview as `25-system.adoc:132` says, not unfiltered.
     - TE-218: the plan report's not-ended line prints the state as a catalogue word, not the wire state.
     - TE-219: `cleanup` starts a stopped runtime like the other verbs that need it and prints no `runtime   not running` line of its own.
     - TE-220: the cleanup job lists `… 9 more: cleanup --project …`, names the summary's unenrolled project and gives the kept line's durations.
     - TE-222: `client status` reads the install records and does not call the runtime.
     - TE-223: `runtime install` and `runtime uninstall` exist as the specification (`01-cli-and-installer.adoc:73`) names them.
     - TE-225: the report time has its own column and `· sent 59 d ago` no longer repeats the created time.
   - Done when (the plan as a whole, over the screens of all four deliverables): each deliverable removes the allowlist entries of the screens it fixes from `colour-rule-allowlist.txt` (created by PLAN-26) in its own commit; the colour check is green with those entries gone.

## Standing Constraints

- **German.** A new `de` string follows the one German rule set of PLAN-11 Standing Constraints (du-imperative, the glossary Task = Aufgabe, Finding = Befund, Role = Rolle, runtime text stays the runtime's and is labelled); cited by name, not repeated here.
- **The assessment is the yardstick (the operator, 2026-12-14).** The agreed design and the 16 decisions are the operator's; a design question that changes behaviour and that the document leaves open stops the lane at that deliverable and is reported, never decided by the lane. An item left either/or to the lane or marked as reported and not decided (for example TE-209 and TE-212) is not such a question: the lane does not stop, takes the default this spec states, records the choice in the landing report, and the orchestrator files a leftover only if the item is a major, a false claim or a cannot-fail test (standing leftover rule). The texts follow the three-text rule of `doc/claude_review/ux/terminal-assessment-2026-12.adoc` (what happened, why, what to do) and live in the catalogue in `en` and `de` (`pm-api/src/main/resources/messages/`).
- **Test-first, and proved by captures.** Each deliverable's named test fails at the head the plan starts from and passes with the change (state both in the landing report). Screens are proved with `ScreenCaptureIT` (`pm-operator/src/test/java/de/planmarshall/operator/transcript/ScreenCaptureIT.java`, capture sets `pm-operator/src/test/resources/screen-captures/{set}.txt`; `./mvnw -pl pm-operator verify -Pintegration-tests -Dit.test=ScreenCaptureIT -Dpm.screens=SET -Dpm.screens.out=/absolute/path`) at 80×24, 120×40 and 200×50 in `en` and `de`, and at 80×24 with `NO_COLOR`, ASCII and `TERM=dumb` where the deliverable touches degradation; the captured lines are read and quoted in the landing report.
- **A finding is dropped only by name.** A lane may drop a finding only by naming it and the reason in the landing report; a finding the code no longer shows is recorded the same way.
- **The landing report carries a TE table.** One row for every finding of this plan with its test name or its "no longer holds" record; a finding without a row blocks the merge.
- Build and test through Maven only: `./mvnw -pl pm-operator verify -am` while working, the full `./mvnw verify` and `./mvnw verify -Ppre-commit` at the head. Ports: mock web `20250`, app `20251` (`AGENTS.md`: `20000 + 10 × NN`; the operator, 2026-12-14: no two plans share a pair); a test or a mock this plan starts uses them.
- **Traceability.** The plan updates the rows of `doc/Traceability.adoc` that its built behaviour changes, in the same pull request (the `traced-implementation` skill requires it).
- **No new dependency or plugin.** Java 25, no generic `Exception`/`RuntimeException` caught or thrown in production code, JUnit 5 only (no Mockito, PowerMock or Hamcrest), input test data from `Generators` with `@EnableGeneratorController`, contract values literal, `CuiLogger` with `LogRecord` constants, every package with a `package-info.java`. Pre-1.0: no shim, no deprecation cycle.
- ZERO Sonar findings on the new code of the pull request; state `sonar_open_new_issues=N` in the landing message (`unknown` for a failed read, never `0`). No `NOSONAR`; a dismissal only on the operator's selection.
- The merge rule (`CLAUDE.md`, Git Workflow): the run merges its own pull request once every review thread has a reply and is resolved, every review-body item is answered, some head has had one CodeRabbit review, the build and Sonar are green. The pull request body states thread count, resolved count and review-body items from `ci pr comments`. Commits end with `Co-Authored-By: plan-marshall <noreply@cuioss.de>`; no generator footer.
- Write-set discipline: the main checkout is never edited; work only in the session's own worktree and branch. Other plans run at the same time: never stop or reuse a process this worktree did not start; port `5173` belongs to another project.

## Claim Labels

- OBSERVED: the findings of this cluster, with their evidence lines, are in `doc/claude_review/ux/terminal-assessment-2026-12.adoc`, walked at `65b6a045` (before PLAN-6 and PLAN-7 landed) and written on `5391324c`; the captures are on the operator's machine and not in the repository
  - verdict: corroborated | checked_at: 3473c98fa931088f1e5ebaba5ec0379ea8184115 | by: ui-improvements-2/cleanup | rescoped: n/a | evidence: terminal-assessment-2026-12.adoc exists at HEAD (merged in PR #847 as 5d42fb7c); commits 65b6a045 and 5391324c exist; adoc:22 walked at 65b6a045, written on 5391324c; adoc:46-48 captures stay on the operator's machine
- OBSERVED (the orchestrator's three-layer analysis of PR #847): the assessment's counts (245 sections, 293 findings, the severity tally, the contrast figures) are exact; about 25 of its findings were re-read against the code and about 22 held
  - verdict: corroborated | checked_at: 3473c98fa931088f1e5ebaba5ec0379ea8184115 | by: ui-improvements-2/cleanup | rescoped: n/a | evidence: assessment adoc:263,301 give 245 design sections; adoc:652,678 give 293 findings (1/62/184/46); the 'about 22 of 25 re-read held' figure is not checkable by reading
- Verify-first clause: before each deliverable, re-read the findings it names at HEAD (their cited `file:line`); a finding the code no longer shows is recorded, not built.
  - verdict: unverifiable | checked_at: 3473c98fa931088f1e5ebaba5ec0379ea8184115 | by: ui-improvements-2/cleanup | rescoped: n/a | evidence: procedural verify-first clause

## Expected Surface

- OBSERVED: `pm-api/src/main/resources/messages/operator.de.properties`
- OBSERVED: `pm-api/src/main/resources/messages/operator.en.properties`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/CleanupCommand.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/ClientCommand.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/PlanCommand.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/PmOperator.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/ProjectCommand.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/ReportsCommand.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/RuntimeActDialogue.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/RuntimeCommand.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/StatusCommand.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/SweepCommand.java` (new)
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/SystemCommand.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/system/SystemLevel.java` and `pm-operator/src/main/java/de/planmarshall/operator/system/SystemFormatting.java` (Deliverable 3 (sub-rows, no TE) and Deliverable 4 (TE-217): the `Enter` on Work, the view's rows and their printed form)
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/overview/OverviewFullScreenApp.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/reports/ReportsLevel.java`

## Dependencies and Sequencing

- Depends on: PLAN-18, PLAN-21, PLAN-23, PLAN-26
- Run order of the terminal plans (the operator's run order): PLAN-18 alone first, then 19 and 20, then PLAN-11 (web, before PLAN-26), 26, 21, then 22 and 23, then 24 and 25, and 27 last; the declared edges above are what binds.
- PLAN-7 lands first on `StatusCommand` (advisory, when staged together; no edge) (TE-215 here): this plan re-reads PLAN-7's merge before it touches the `status` runtime line.
- PLAN-18 first and alone (the operator's decision 10, 2026-12-14): the native binary cannot run, and every capture and test of the other plans is only as good as the binary the product ships; the dependency is the operator's to lift.
- PLAN-21 first: Deliverables 3 and 4 touch the overview and status code (`OverviewFullScreenApp`, `StatusCommand`, `PlanCommand`) that PLAN-21 rebuilds.
- PLAN-26 first: the colour rule these screens are drawn in is built there once.
- PLAN-23 first: it owns the too-narrow fallback text (TE-293) and `needed(view)`, which Deliverable 3 consumes.
- The too-narrow fallback text (TE-293), the `system` one included, is PLAN-23's; this plan only uses what lands (TE-224 is dropped). TE-226 is PLAN-26's.
- Overlaps with (measured by the orchestrator from the declared surfaces, 2026-12-14): PLAN-6 (1 code file(s): `ProjectCommand.java`), PLAN-7 (1 code file(s): `StatusCommand.java`), PLAN-19 (2 message catalogue(s)), PLAN-20 (3 code file(s): `CleanupCommand.java`, `StatusCommand.java`, `SystemCommand.java`; 2 message catalogue(s)), PLAN-21 (3 code file(s): `PlanCommand.java`, `StatusCommand.java`, `OverviewFullScreenApp.java`; 2 message catalogue(s)), PLAN-22 (1 code file(s): `OverviewFullScreenApp.java`; 2 message catalogue(s)), PLAN-23 (1 code file(s): `PmOperator.java`; 2 message catalogue(s)), PLAN-24 (3 code file(s): `PlanCommand.java`, `PmOperator.java`, `RuntimeActDialogue.java`; 2 message catalogue(s)), PLAN-26 (7 code file(s): `PlanCommand.java`, `PmOperator.java`, `ReportsCommand.java`, `RuntimeActDialogue.java`, `RuntimeCommand.java`, `StatusCommand.java`, `ReportsLevel.java`; 2 message catalogue(s)), PLAN-28 (1 code file(s): `ProjectCommand.java`: TE-207 here, `project release --yes` asking for the reason; there the project mark printed in the projects listing; different hunks, and whichever runs second re-reads the other's merge). The overlap gate decides what runs at once; the plan that runs second re-reads the other's merge.

## Hand-Off Command

```text
/plan-marshall-runbook-lane plan=.plan/orchestrator/ui-improvements-2/plans/PLAN-25-terminal-reports-system-cleanup.md
```

## Write-Boundary

The plan implementing this spec touches only its own repository source and tests. It creates and edits NO file under `.plan/orchestrator/` other than
its own `inbox/{sender}-{seq}` message — the orchestrator owns every other ledger write — and reports its outcome through its PR and its inbox
message. The inbox exception's qualifiers and the sole sanctioned write mechanism are stated in
`persona-plan-orchestrator/standards/orchestration-model.md` § Ledger Write-Boundary.
