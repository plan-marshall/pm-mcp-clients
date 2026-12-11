# Landing Analysis: PLAN-257 — terminal client residue two

epic: ui-improvements
workstream: WS-05
pr: #814 (merge commit `bf313d816b2d677e10577c8fef6470547b77bf92`, on `main`)

> Landing record for one shipped plan. Written by the `analyze` verb from the lane's inbox message
> `rb-257-terminal-client-residue-two-001.md` (a lead, not a fact; revision 1, amended 2026-12-11T00:13:03Z),
> corroborated against git, the pull request read through the CI abstraction, the sibling repository `pm-mcp-core` at the
> commit the lane cites, and a read-only three-layer leaf. Read 2026-12-11. No build, no test run, no validator run: what
> only a run could show is `not shown by reading`.

## Deliverable Fidelity vs Spec

`pm-operator` code and tests, one design page, 5 deliverables. `git show --stat bf313d81` lists **17 files, 961
insertions, 66 deletions** (PR #814: 17 files, +961 −66; the same). The facts block says `deliverables_done=4` of 5 and
the narrative marks D5 "not fully met"; this analysis finds D5 unmet on a second count (below) and D1 partly unevidenced.

| Deliverable (spec) | Verdict | Evidence |
|--------------------|---------|----------|
| D1 every level's 80-column footer is proven, the page says what the footer does | shipped-modified, parts of the Done-when unevidenced | `TuiKeyRegistryTest.fiveLevelFootersAtEightyAndOneTwentyColumns` (method at `:264`, the narrative says `:241`) runs 5 levels x 2 locales x 2 widths = 20 arms with nine assertions each; the five `q leave` mutation lines exist (`TuiKeyRegistry.java:633,711,725`, `SystemLevel.java:301`, `EpicViewLevel.java:219` as the leaf read them); `15-overview.adoc:42-44,357-368` now say what `fit` does. The spec's check of the footer lines in `16-plan-view.adoc`, `24-reports.adoc` and `25-system.adoc` against the rule is not evidenced: their sample footers (`16-plan-view.adoc:42`, `24-reports.adoc:105`, `25-system.adoc:114`) are unchanged and show `? help` and `q leave` beside many keys. `PLAN-257.txt` holds the definition and a transcription of the ten rendered footers (its own header says transcription); no test reads it. |
| D2 an absent arrival time and an option value do not break the output | shipped-as-specified | `EntryFlow.java:453-463` uses `report.arrival.line_now` (both languages in the catalogue) where the time is absent; `PmOperator.parsedHelp` (`:244-247`) reads help from picocli's own parse, so `--by -h` stays a value. The tests exist under other class names than the narrative's: `EntryFlowTest.java:262` (`reportsArrivalNoticeWithoutATimeHasNoDanglingSince`, en and de) and `AsciiOutputPromptsTest.java:728` (`jsonRunWithAnOptionValueOfHelpKeepsTheDocument`), not `ReportsTest` and `PmOperatorTest`. |
| D3 the decision chat's other paths are proven | shipped-as-specified, one Done-when weak | `AnswerChatTest` `answeredElsewherePrintsItsNotice` (`:245`), `holdReleasePrintsItsNotice` (`:306`), `ctrlCLeavesWithNothingSent` (`:369`), each asserting an effect the named mutated line produces (`WorkChatDialogue.java:989,958`, `StartPrompt.java:379`). The three tests wait by polling with `LockSupport.parkNanos(5 ms)` up to a 10 s deadline (`AnswerChatTest.java:407,433`, `StartChatDativeTest.java:291`): the spec's guard (`grep sleep`) passes, the standing constraint "no timer wait in a test" is met in letter and only partly in intent. The mutation and 20x runs are `not shown by reading`. |
| D4 the carriers and the removal are proven | shipped-modified | six dative cases (`StartChatDativeTest`), the plan-view removal test is real (`PlanViewLevelTest.java:208-223`, `level.update` through the reload path); `ProjectWorkLevelTest.queuedRevisionRemoved` (`:134`) proves two renders of different input differ, because `ProjectWorkLevel` is immutable and holds no removal logic (see L1-2). The English arms carry the display form (`DISPLAY_EN`), so the dative mutations fail the German arms only. |
| D5 the paused-plan rule is checked against the runtime and the mock | not met, on two counts | Done-when 1 (a runtime file and line naming a paused plan's `applies`): the lane read the runtime's **source** and found none (true: `pm-mcp-core` and `plan-marshall-mcp` carry no chat or revision Java source); the runtime's **specification** names it: `pm-mcp-core` `doc/specification/state-catalogue.adoc:134` ("`applies` the point it applies at as a message key (`chat.applies.after_task {task_id}`, or `chat.applies.on_start` while the plan is paused)") and `doc/specification/phase-workflows/08-dynamic-re-planning.adoc:136` ("A paused plan applies it when the operator starts it again"), both present at `cf5762d9`, the commit the lane cites (re-read by the orchestrator). The spec's first branch then applied: "If the runtime already names the on-start timing for a paused plan, remove the client override". The override stays, with a new test. Done-when 2 (every state the runtime can send has a test): met against the client's own state list (`ChatRevisionTextTest.java:112`, six states, null, mixed case). |

## Three-Layer Analysis

Read by one read-only leaf (`execution-context-level-3`, resolved on the `orchestrator.analyze` surface, 28 findings, 10
conformance rows). The orchestrator re-read the `checked` points at their `file:line` at `bf313d81`: `ChatRevisionText.java:28-75`
against its base, the diff of `ProjectWorkLevel.java` and `PlanViewLevel.java` (the call sites only), `ChatRegistry.java:1446-1452,
1613-1617,2094-2106`, `TuiKeyRegistry.fit` (`:340-395`, the `strict` assignment at `:379`), `TuiKeyRegistryTest.java:236-300`,
`15-overview.adoc:41-44,357-368`, the sample footers of `16-plan-view.adoc`, `24-reports.adoc` and `25-system.adoc`, the three
`parkNanos` lines, `PmOperator.java:226-262`, `ProjectWorkLevelTest.java:120-150`, `PLAN-257.txt`, the test names by `git grep`, the
17-file count and the absence of a remote branch. Every one held, with one correction to the leaf: the leaf read the runtime's
source only and called the D5 premise refuted and the Done-when unsatisfiable; the runtime's specification answers it (D5 row
above, my own read of `pm-mcp-core` at `cf5762d9`, a fetch of the sibling's remote-tracking refs being the only write). Kept as
the leaf's reading, not re-read: the five mutated `q leave` lines, `EntryFlow.java:453-463`, `StartChatDativeTest` internals, the
`TuiLayout.java:119` width rule, `OverviewFullScreenApp.java:1679,1735-1781` and `SystemLevel` footer scope.

- **Dispatch:** one read-only leaf per landing — reason: every full ship is read on three layers by its own leaf, so one
  landing's read shares no context with another's.
- **Verdict:** layer 1 findings — 3 minor, none persisted; layer 2 findings — 1 major, 6 minor; layer 3 findings — 2 minor,
  1 not shown by reading (none blocker).

### Layer 1 — Specified

| Finding | Claim | Verdict | Polarity | Evidence (file:line) |
|---------|-------|---------|----------|----------------------|
| L1-1 | D5 HYPOTHESIS "the runtime names the on-start timing for a revision queued on a paused plan" | checked | confirms | `state-catalogue.adoc:134` and `08-dynamic-re-planning.adoc:136` of `pm-mcp-core` at `cf5762d9`; the leaf, reading source only, found it refuted |
| L1-2 | D4 Done-when "each removal test fails when the removal is skipped" | checked | refutes | `ProjectWorkLevelTest.java:134`: `ProjectWorkLevel` is immutable, the app builds a new instance on reload; no removal logic exists to skip; the spec's "ProjectWorkLevel.update" does not exist at the base |
| L1-3 | D3 Done-when `grep -n "sleep\|Thread.sleep"` guards "never a timer" | checked | refutes | the merged tests poll with `LockSupport.parkNanos(5 ms)` (`AnswerChatTest.java:407,433`, `StartChatDativeTest.java:291`); the grep passes while the intent is partly met |
| L1-4 | D1 premise "`15-overview.adoc:42-43` and `:359-366` say `? help` and `q leave` are kept before the rest and the line ends with `? more`" | checked | confirms | the diff replaces exactly that text |
| L1-5 | D2 premises (`helpOrVersionRequested` token-based at `:227`, `line_now` read nowhere) | checked | confirms | `PmOperator.java:226-262`; the only reader of `line_now` is now `EntryFlow.java:453` |

The HYPOTHESIS of D5 (`## Claim Labels`) carries no verdict and L1-1 settles it in the spec's favour, but the spec leaves the
live queue with this landing and the claim names a document read, not a code line the corpus tracks: **no verdict is persisted**
by `corpus set-verdict` (the record states it; a `confirms` on a label with no verdict persists `corroborated` only when the
claim sits in a spec that stays live).

**Layer 1 verdict:** findings — 3 minor authoring faults (L1-2, L1-3 and the D5 spec's source-only reading, which the leaf
counted) and 2 confirmations; none changes what was built

### Layer 2 — Implemented

| Deliverable | Code trace | Test that can fail | Unexplained file / unborne claim | Verdict |
|-------------|------------|--------------------|---------------------------------|---------|
| D1 | `TuiKeyRegistry.fit` unchanged since PLAN-254, `15-overview.adoc` | the 20-arm test; omissions pinned for en at 80 only | `16-plan-view`, `24-reports`, `25-system` footer lines unchecked | checked |
| D2 | `EntryFlow.java:453`, `PmOperator.java:244` | `EntryFlowTest.java:262`, `AsciiOutputPromptsTest.java:728` | wrong class names in the narrative | checked |
| D3 | `WorkChatDialogue.java:989,958`, `StartPrompt.java:379` | three `AnswerChatTest` cases | polling, not a latch only | checked |
| D4 | `WorkChatDialogue` carrier lines, `PlanViewLevel.rows` | six dative cases, `PlanViewLevelTest` removal | `ProjectWorkLevel.update` of the narrative's mutation list is not in the merged code | checked |
| D5 | `ChatRevisionText.java:54-56` | `ChatRevisionTextTest.java:112` | the narrative's "no behaviour changed" and "pin the mock's behaviour" | checked |

- **L2-1 (major)** D5 Done-when 1 is answerable and the spec's removal branch was not taken: `pm-mcp-core`'s specification
  (`state-catalogue.adoc:134`, `08-dynamic-re-planning.adoc:136`, both at `cf5762d9`) names `chat.applies.on_start` for a
  paused plan, so the lane's finding "the runtime names no paused-plan `applies`" holds for the runtime's source only; it
  never read the runtime's specification, which is what the spec's "sibling repositories' checkouts" point at. The client
  override at `ChatRevisionText.java:55-56` is redundant with what the runtime sends and harmless (the mock keeps the
  proposal's `applies` verbatim, `ChatRegistry.java:2096-2105`, so the override also covers the mock). The lane's residue
  ("a runtime-side wording gap, not a code change") is wrong: the runtime says it; the client did not read it.
- **L2-2 (minor)** "no behaviour changed" is not borne out: `ChatRevisionText.line` now takes `@Nullable String phaseState`
  (was `boolean planPaused`) and matches `trim().toLowerCase(Locale.ROOT)` (`:54-55`), where both callers had matched
  `"paused".equals(...)` exactly; `ChatRevisionTextTest.java:134` pins the case freedom, with no red-first run.
- **L2-3 (minor)** "the tests pin the mock's behaviour" is not borne out: `appliesForEveryPlanState` pins the client's own
  override and the client's own state list (`16-plan-view.adoc:49`); the mock never rewrites `after_task` to `on_start`
  for a paused plan (`ChatRegistry.java:1615`). The inbox finding the spec asks for ("file a finding naming the runtime
  file and line") was not filed.
- **L2-4 (minor)** D1's proof is thinner than its title: the omitted cells are pinned for en at 80 columns only
  (`pinsTheOmissions`, `TuiKeyRegistryTest.java:281`), so the page's claim that German leaves out at least as much has no
  assertion; the test calls `TuiKeyRegistry.fit` with `columns - 1` itself and not `TuiLayout.render`
  (the frame's rule at `TuiLayout.java:119`), so a change of that reservation stays green; the SYSTEM arm uses the root
  footer only; the committed footers in `PLAN-257.txt` are transcribed.
- **L2-5 (minor)** D1's check of `16-plan-view.adoc`, `24-reports.adoc` and `25-system.adoc` is not evidenced (the diff
  changes none of their footer lines; `24-reports.adoc` only carries the D2 arrival line), and `15-overview.adoc:359` still
  lists "`? help` and `q leave`" as one priority tier, which `fit` no longer does (the help cell is dropped while `? more`
  stands). `asciidoc validate` and `verify-links` are not shown.
- **L2-6 (minor)** D4: the mutation list names `ProjectWorkLevel.update`, which does not exist at the base or the merge
  (the lane's round 1 removed it as dead API); the English dative arms cannot fail the nominative mutation.
- **L2-7 (minor)** the narrative names `ReportsTest` and `PmOperatorTest` for D2 and `TuiKeyRegistryTest:241` for D1; the
  tests are `EntryFlowTest.java:262`, `AsciiOutputPromptsTest.java:728` and `:264`.

Files outside the Expected Surface, all explained: `PlanViewLevel.java` and `ProjectWorkLevel.java` (the call sites of the
changed `ChatRevisionText` signature), `AsciiOutputPromptsTest.java` (the help scan's test host, the spec allows "the test that
holds the help scan"), `ProjectWorkLevelTest.java` and `PlanViewLevelTest.java` (named in the spec's Specification list),
`24-reports.adoc` (the D2 design line) and `PLAN-257.txt` (D1's durable evidence). Listed but untouched: `TuiKeyRegistry.java`,
`TuiLayoutTest.java`, `16-plan-view.adoc`.

**Layer 2 verdict:** findings — 7 (1 major, 6 minor)

### Layer 3 — Correct

| Defect | File:line | Triggering input | Effect | Severity |
|--------|-----------|------------------|--------|----------|
| L3-1 | `TuiKeyRegistry.java:379-381` (`fit`, the `strict` assignment) | a German footer 1 column wider than the body plus `? mehr` and 1 column narrower than the body plus `? Hilfe` (`Hilfe` is 7 wide, `mehr` 6) | one body cell is dropped that would have fitted, so the line names a key as left out that the width could have kept; the page says a cell is left out "as soon as one has to be"; no test reaches the window (the German arms are 80 and 120 only) | minor |
| L3-2 | `PmOperator.java:244-247` | `system --json --by -h --bogus`: picocli refuses the line, `parsedHelp` returns `null`, the token scan reads `-h` as help again | limited to a usage error, which is converted anyway; the extra parse instantiates every subcommand class through the factory on each execute, and their constructors' side effects are not shown by reading; `machineReadable(args)` is still a token scan | minor |

**Layer 3 not shown by reading:** test hygiene — an `assertTrue(turnPosted.await(...))` in a fixture handler throws on the
server thread (`AnswerChatTest.java:317`, `StartChatDativeTest.java:229,371`), so a failure surfaces as a 10 s "never drawn"
timeout; the runners are non-daemon platform threads that are not interrupted or joined when `awaitDrawn` throws; the Ctrl+C loop
raises INT every 5 ms for up to 10 s; the visibility of `terminal.screen().lines()` against the runner thread depends on
`VirtualScreenTerminal`. `awaitDrawn` and `rethrow` are duplicated (`StartChatDativeTest.java:283`, `AnswerChatTest.java:426-452`)
and the worker block is copied six times; no failure is swallowed (the worker's `Throwable` is rethrown after the join).
`EntryFlow.java:453` handles the null and the non-null time; no defect found.

**Layer 3 verdict:** findings — 2 minor (none blocker, none major); not shown by reading — 1

### Conformance to the Project's Own Rules

| Rule source | Rule | Verdict | Evidence |
|-------------|------|---------|----------|
| CLAUDE.md Code Standards | no generic `Exception`/`RuntimeException` in production code, no `System.out`, `CuiLogger` | conforms | the only new production catch is `CommandLine.ParameterException` (`PmOperator.java:247`); no log call or print added |
| CLAUDE.md Code Standards | JUnit 5 only, `@DisplayName`, no Mockito or Hamcrest, `Generators` with `@EnableGeneratorController` | conforms | the new tests carry them; the protocol keys, wire ids and the `pm-mcp-clients` fixture are literals, a borderline case |
| CLAUDE.md Dependency Rules | no new dependency, `pm-operator` on `pm-api` only | conforms | no pom in the diff |
| spec Standing Constraints | no timer wait in a test | deviates (weak) | `LockSupport.parkNanos` polling, L1-3 |
| spec Standing Constraints | no change outside `pm-operator`, the catalogue keys and the three pages | conforms | the 17 paths are under `pm-operator` and `doc/design/terminal-client` only |
| CLAUDE.md Tool Usage | edit through Edit/Read/Write | deviates | self-reported: `grep`/`sed` over test sources and the log, one in-place `python3` rewrite of the catch form |
| CLAUDE.md Build | quality gate green, zero Sonar issues, 20x stability | not_shown_by_reading | the run ids and the Sonar read are not readable here |

## Minors kept here (no deliverable)

Which severities stay in this record is the epic's profile's decision: the `default` plan profile
(`standards/plan-profiles/default.md`, Handling leftovers) keeps minors and infos in the landing record and chases none
separately; a layer-3 defect is reported to the operator at once and never fixed inline.

| Finding | Severity | File:line |
|---------|----------|-----------|
| L1-2, L1-3 spec authoring faults | minor | spec only; the spec is archived with the plan |
| L2-2 behaviour change without a red run | minor | `ChatRevisionText.java:54-55` |
| L2-3 tests pin the client, no inbox finding | minor | `ChatRevisionTextTest.java:112` |
| L2-4 thin footer proof | minor | `TuiKeyRegistryTest.java:267,281` |
| L2-5 three pages unchecked, one tier sentence | minor | `16-plan-view.adoc:42`, `24-reports.adoc:105`, `25-system.adoc:114`, `15-overview.adoc:359` |
| L2-6, L2-7 mutation list and names | minor | narrative |
| L3-1 `fit` drops a fitting cell | minor | `TuiKeyRegistry.java:379-381` |
| L3-2 refused line reverts to the token scan | minor | `PmOperator.java:244-247` |

## Metrics and Anomalies

- Tokens: `unknown` (no `record-metrics` entry exists for the plan; recorded as unobserved, not as 0). `plugin_version`
  `0.1.2266`, read by the lane from the installed bundle after the runtime stamp answered `unknown`; harness `opencode`, model
  `deepseek-v4.1-flash/high`, effort `high`, executor `0.1.2266`.
- Duration: the run spans 2026-12-10 morning to the merge at 2026-12-11T00:10:27Z; the first CodeRabbit trigger at 16:23Z was
  refused on quota.
- Anomalies: CI failed twice on the lane's own event-order races in the ending tests, one a real 60 s timeout
  (`StartChatDativeTest.endedElsewhereNamesTheSubject` at `5fc5b50a`), fixed across five commits; two pre-existing frame races
  (`EpicViewFullScreenTest.shouldOpenEpicView:72`, `SystemFullScreenTest.workerRowUsesTheGridOrder`) were green on rerun; the
  message was amended once after it was written (`revision=1`).

## Routing and Merge Behavior

- Review: CodeRabbit required, `quota_limited`; refused at 16:23Z, then reviewed `48d28208` (9 findings, handled), `de351d8e`
  (1 finding, handled) and a final head (`COMPLETED/NEUTRAL`, no obligation); Sourcery optional, refused on quota.
  **Re-read at 2026-12-11** with `runbook_lane review-gate --pr-number 814`: `unresolved_review_threads` 0 (the landing says
  0: the same), `review_body_findings_total` 0 (the same), `review_body_findings_handled` 0 (the same; `merge_allowed: true`,
  `all_handled`). The provider's review list shows six CodeRabbit reviews and thirteen comment-reviews by the operator's
  account on the PR; the Sonar number (`0`) was not re-read.
- CI/merge: squash merge through the merge queue as `bf313d81` at 2026-12-11T00:10:27Z, the tip of `main` when read.
  `cleanup_owed=false` holds: no local or remote branch `feature/257-*` (`git ls-remote --heads origin` empty), no worktree of
  the plan (the lane's own `.plan/temp/rb-257-…` records remain).
- Collisions: none observed; the neighbouring documents of PLAN-253 and PLAN-255 merged first.

## Reconciliation Actions

- [x] row `status` → `shipped` — `orchestrator queue --transition PLAN-257 --status shipped`
- [x] row `pr` stamped — `#814`
- [x] row `landing` stamped — `landings/PLAN-257.md`
- [x] row `plan_marshall_plan_id` already stamped — `rb-257-terminal-client-residue-two`
- [x] epic.md narrative reconciled: the decision entry, Open Defects 30 and the PLAN-254 residue notes re-pointed, the new Open Defect 34
- [x] resume anchor updated
- [x] `queue-view.md` regenerated

## Follow-Ups

Routed by the `default` plan profile (`standards/plan-profiles/default.md`, Handling leftovers and Creating plans):
nothing becomes a plan without the operator's word.

- **L3-1 (minor layer-3 defect, `TuiKeyRegistry.fit`)** — recorded as Open Defect 34 and reported to the operator in the same
  turn; never fixed inline. Small and local; the options: fold into the next terminal plan, or stage a one-deliverable plan.
  Not staged.
- **L2-1 (major, D5)** — the runtime states it, the client keeps a redundant override: the cheapest correction is a
  one-deliverable plan (or a part of the next terminal one) that cites `state-catalogue.adoc:134`, removes the override or
  keeps it with that citation in the Javadoc and the page, and tests the same states. Recorded in Open Defect 34, not staged.
- **L2-4, L2-5** — the footer proof and the three pages: also fold into that plan.
- **The incomplete landing** — `total_tokens` is `unknown` (`complete: false` by the completeness check), recorded in Open
  Defect 34.
- **Spec authoring faults L1-2, L1-3** — nothing to correct, the spec leaves the live corpus with this plan; the next terminal
  plan's author should not copy "removal test of an immutable level" or "grep sleep as the timer guard".
