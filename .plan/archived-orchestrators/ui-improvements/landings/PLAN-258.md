# Landing Analysis: PLAN-258 — the residue of the web verification and of the last three landings

epic: ui-improvements
workstream: WS-03
pr: #821 (merge commit `0158f583643b0d07228e22ffd12c0783130529e2`, on `main`; PR head `eaf6217d`)

> Landing record for one shipped plan. Written by the `analyze` verb from the lane's inbox message
> `rb-258-residue-after-the-verification-001.md` (a lead, not a fact), corroborated against git, the pull request
> and its review state read through the CI abstraction, the Sonar server, the sibling repositories `pm-mcp-core` and
> `plan-marshall-mcp` at `origin/main`, and a read-only three-layer leaf. Read 2026-12-12. No build, no test run, no
> validator run: what only a run could show is `not shown by reading`.

## Deliverable Fidelity vs Spec

`git diff --stat 0158f583^ 0158f583` lists the web app (components, views, unit tests), the web e2e specs and the text
guard, `pm-operator` code and tests, one `pm-mock-runtime` class and its test, and documents under `doc/claude_review/`
and `doc/design/`: the 41 files of the PR. Five deliverables, all five reported met by the lane (`deliverables_done=5`).

| Deliverable (spec) | Verdict | Evidence |
|--------------------|---------|----------|
| D1 four visible web defects (Open Defects 36, 37) | shipped-as-specified, one premise overstated | `WorkListColumn.svelte` and `CodeField.svelte` lose `text-transform: uppercase` (`git grep` clean under `pm-web-app/src/lib`); `SystemView.svelte:948` is `secondary`, `SystemView.test.ts` asserts exactly one `.btn--primary`; `SegmentedControl.svelte:98` `flex-wrap: wrap` (the change sits in the vocabulary component, as the spec allowed if stated; the narrative says it in one clause, the PR body in full); the e2e case `designer.spec.js:283-309` measures `scrollWidth - clientWidth` and the options' right edge at 768, 1280 and 1920 px |
| D2 epic head count (Open Defect 32) | shipped-as-specified; the "agrees across the clients" title holds for the overview and the epic page only | `OverviewView.svelte:1071-1080` excludes `paused` rows from the drawn rows; `OverviewView.test.ts` has the one-running-one-paused case and the filter half; `overview.spec.js:86` reads `1 running · 3 staged` |
| D3 thin tests and the guard's words (Open Defects 33, 39) | shipped-as-specified | keep-place test drives `rerender()` (no `textContent` mutation), rows-change half serves a second project, `matchMedia` restored in `afterEach`; `PlanView.test.ts` announcement case; three guard cases `chip`, `tag`, `entry-kind-tag` in `text-guard.spec.js`; the "baseline" wording is gone from `textGuard.js`; the `lastScrollKey` guard in `WorkListColumn.svelte:242-267` is the fix the keep-place test exposed (see L2-3) |
| D4 terminal residue (Open Defect 34) | shipped-as-specified, the mock corrected in a file the spec did not name | `ChatRevisionText.line` has three parameters, the `PAUSED` constant and the override are gone (`ChatRevisionText.java:39-59`), both callers updated; `TuiKeyRegistry.fit` keeps every cell that fits beside `? more` (`:365-387`); `TuiKeyRegistryTest.java:182-219` goes through `TuiLayout.render`; the mock's paused-plan state is corrected in `ChatRegistry.java` with `ChatRevisionQueueTest` |
| D5 documents (Open Defects 32, 33, 39) | shipped-modified | tallies 14/7/1/17 across `README.adoc`, `use-cases/analysis.adoc` and `verify-web-onboarding.adoc`; `UC-ONB-4` re-decided `conforms` on a CodeRabbit thread (the spec asked prose, totals and count to agree with the table, not a re-grade); the anchors of `verify-web-work-views.adoc` are stale again (M-3) |

## Three-Layer Analysis

Read by one read-only leaf (`execution-context-level-3`, resolved on the `orchestrator.analyze` surface, 24 findings, 14
conformance rows). The orchestrator re-read the `checked` points that carry a verdict against the lane or the spec at their
`file:line` at `0158f583`: `ActiveEpicSummary.java:30`, `OverviewView.svelte:1071-1080` and `:1594`, `designer.spec.js:283-309`,
`TuiKeyRegistry.java:338-399`, `ChatRevisionText.java:25-70`, `ChatScripts.java:170-179`, `TuiKeyRegistryTest.java:170-219`,
`WorkListColumn.test.ts:140-200`, `WorkListColumn.svelte:236-272`, `SegmentedControl.svelte:95-112`, `fully-onboarded.json:150-154`,
`ProjectExplorerView.svelte:1366`, `WorkListColumn.svelte:147,165`, `use-cases/proposals.adoc:54`, `use-cases/analysis.adoc:229-246`,
`verify-web-work-views.adoc:181,386`, and in the siblings `pm-mcp-core` `state-catalogue.adoc:134` and
`08-dynamic-re-planning.adoc:136` at `origin/main`. Every one held, with three corrections to the leaf: (1) the leaf called
`use-cases/proposals.adoc:54` a contradiction of the `UC-ONB-4` re-grade; that line is `UC-V-05`, a different row of the
verification, whose three unmeasured clauses are exactly the ones the lane assigned to `UC-ONB-5`, `-9` and `-10`, so it is
consistent with the new grade and the finding is dropped; (2) the leaf said the narrative does not state the change to
`SegmentedControl.svelte`; the narrative states it in one clause (section 2), so it is thin, not absent; (3) the leaf
rated the runtime question `major`, not shown by reading: the sibling's specification does name the point (L3-3, below), so
what stays unshown is the engine's code, not the rule. Kept as the leaf's reading, not re-read: the textGuard header sentence
against the `skipInChip` rules, the mock `ChatRegistry` builders at `:1960` and `:2121`, `OverviewView.svelte:1008-1021`, the
`PlanView.test.ts` scenario, the CSS-reading tests of D1, and the `@testing-library/svelte-core` rerender mechanism behind L2-3.

- **Dispatch:** one read-only leaf per landing — reason: a five-deliverable landing over web, terminal, mock and documents, merged code the dispatch rule says to read at depth and not to share with another landing's context
- **Verdict:** layer 1 findings (L1-1 to L1-4); layer 2 findings (L2-1 to L2-4); layer 3 findings (L3-1, L3-2) and one point not shown by reading (L3-3)

### Layer 1 — Specified

| Finding | Claim | Verdict | Polarity | Evidence (file:line) |
|---------|-------|---------|----------|----------------------|
| L1-1 (minor) | D2's rule ("drawn rows minus `paused`") is "the rule `ActiveEpicSummary.running_plans_count` states" | checked | refutes | `ActiveEpicSummary.java:30` says only "number of actively running plans"; the engine is in a sibling. `pausing`, `waiting_for_you` and `held` rows still count as running in the web. The code comment at `OverviewView.svelte:1075-1078` repeats the claim as fact |
| L1-2 (info) | the D2 title "agrees across the clients" | checked | refutes | holds for the overview head and the epic page; `ProjectExplorerView.svelte:1366` and `WorkListColumn.svelte:147,165` still read the server field, and `fully-onboarded.json:153` says `running_plans_count: 3` against one running and one paused drawn. The narrative admits it (Residue) |
| L1-3 (info) | HYPOTHESIS "the mock sends `after_task` for a paused plan's queued revision (so the override is what makes both clients agree today)" | checked | confirms the first half, refutes the parenthetical | `ChatScripts.java:174-175` hard-codes `after_task`; the web maps the key with no paused override, so the terminal override made the terminal differ from the web. The narrative reports exactly this split |
| L1-4 (minor) | D1: the designer "overflows by 16 px" | checked | refutes | the test's own comment (`designer.spec.js:286-289`) reads the 16 px as `scrollWidth - clientWidth` with the vertical scrollbar included; the offender's right edge was 769.28 px on a 768 px window, about 1.3 px; the lane added a right-edge assertion because the spec's metric alone would barely go red |

The claim `HYPOTHESIS: the mock sends after_task ...` is mixed (first half confirmed, parenthetical refuted), so one corpus verdict
would misstate one half; with the spec archived at the end of this reconciliation no reader parses it, so no verdict is
persisted for it. The six `OBSERVED` claims the leaf confirmed already carry `corroborated`; nothing is downgraded or duplicated.

**Layer 1 verdict:** findings — 4 (two minor, two info)

### Layer 2 — Implemented

| Deliverable | Code trace | Test that can fail | Unexplained file / unborne claim | Verdict |
|-------------|------------|--------------------|---------------------------------|---------|
| D1 | `WorkListColumn.svelte`, `CodeField.svelte`, `SystemView.svelte:948`, `SegmentedControl.svelte:98` | computed-`text-transform` pins in two tests (jsdom, after injecting the component's style text; test-only, removed in `finally`), `SystemView.test.ts` one-primary case, `designer.spec.js:283` | L2-1: the narrative says the overflow case was red "at 80/768/1280/1920"; the loop runs 768, 1280 and 1920 only (`designer.spec.js:290`), and at 1280 and 1920 it is a pin, not a red case | checked |
| D2 | `OverviewView.svelte:1079` | `OverviewView.test.ts` one-running-one-paused and the filter half (would read 2 and 1 under the old rule); `overview.spec.js:86` | none | checked |
| D3 | `WorkListColumn.svelte:242-267`; `ExternalLink.svelte`; `textGuard.js` | keep-place, rows-change, `matchMedia` restore (the restoring case at `:274` is order-dependent: it passes alone and fails only after the stub case when `afterEach` is removed), `PlanView.test.ts` announcement case, three guard cases | L2-3: the narrative says the keep-place test "exposed a real parent-rerender re-scroll"; the test reaches it through `rerender()` with unchanged props, which in the testing library replaces the raw props object and re-runs the effect, so a real parent passing equal values would not; the guard is still reachable when `currentEpicId`/`currentPlanId` change and the resolved id stays. The production claim is not shown. L2-4: the `PlanView` case does not use the spec's "plan B opens" scenario (a plan switch resets `intentSettled`, which the comment records) | checked |
| D4 | `ChatRevisionText.java:39-59`, `ProjectWorkLevel.java:277`, `PlanViewLevel.java:516`, `TuiKeyRegistry.java:365-387` | `ChatRevisionTextTest`, the `*KeepsItsTaskBoundary` tests, `ChatRevisionQueueTest`, `TuiKeyRegistryTest.java:182` (see L3-1) | `pm-mock-runtime/.../ChatRegistry.java` is not in the Expected Surface (it names `MockRuntimeEngine.java`): justified — `ChatRegistry` builds both `QueuedRevision` instances and `MockRuntimeEngine.queueRevision` only stores them; additive; the spec allows one queued-revision correction. `doc/design/shared/plan-view.adoc` is changed beyond the spec's document list, explained by the removal | checked |
| D5 | documents only | the validator and link artifacts the narrative names (not reachable by reading) | M-3 stale anchor; M-4 `UC-PLN-4` | checked for consistency of the tallies; the runs not shown |

**Layer 2 verdict:** findings — 4 (L2-1, L2-3 minor; L2-2 below; L2-4 info) plus the D5 minors M-3 and M-4

L2-2 (info): the Expected Surface of this spec named `MockRuntimeEngine.java` and the overlap note of PLAN-193 named the same
file; the real shared file with PLAN-193 is `ChatRegistry.java`, which PLAN-193's own Expected Surface declares (`PLAN-193` spec
line 133). See Follow-Ups.

### Layer 3 — Correct

| Defect | File:line | Triggering input | Effect | Severity |
|--------|-----------|------------------|--------|----------|
| L3-1 | `TuiKeyRegistryTest.java:182-219` | the German test skips every width whose rendered line does not end in `mehr` (`:201-203`) and every level with no omitted cell (`:207-209`), then asserts an empty failure list | no assertion that at least one width reached the checked branch, so it can pass without checking anything if the render never ends in the more cell or the `columns - 1` oracle is wrong; the narrative says it was red at the head, which only a run shows. English is not covered | minor |
| L3-2 | `TuiKeyRegistry.java:377-382`, Javadoc `:343-357` | a width where `? Hilfe` does not fit but `? mehr` does and every body cell fits | the footer shows `? mehr` with no key left out, so the cell signals hidden keys that do not exist; the Javadoc states it on purpose (`:353-355`). The Javadoc also mixes Markdown backticks (`` `? more` ``, `:346-347`) into `{@code}` style | minor |

**Layer 3 not shown by reading:** L3-3 (major as the leaf rated it). The paused-plan override was removed on the strength of the
runtime's specification. Re-read at `pm-mcp-core` `origin/main`: `state-catalogue.adoc:134` names `chat.applies.on_start` "while the
plan is paused" and `phase-workflows/08-dynamic-re-planning.adoc:136` says "a paused plan applies the revision when it is started".
So the rule is specified; what is not shown is the engine. The engine work that writes `queued_revision` is a staged plan of the
sibling (`pm-mcp-core-closure` `PLAN-CL-77`, which quotes the same line) and no code of it was found at `origin/main`; if the real
`pm-mcpd` sends `after_task` for a paused plan, the terminal's line regresses from "applies when ... starts again" to "applies
after TASK-n", and only `pm-e2e` in `plan-marshall-mcp` shows it. The mock now models the claim, so the tests of this repository
cannot detect a divergence, and the mock proposal card (`ChatScripts.java:175`) still says `after_task` before the accept.

**Layer 3 verdict:** findings — 2 (both minor), not shown by reading — 1 (L3-3)

### Conformance to the Project's Own Rules

| Rule source | Rule | Verdict | Evidence |
|-------------|------|---------|----------|
| CLAUDE.md Code Standards | no generic `Exception`/`RuntimeException` in production code | conforms | none caught or thrown in the production Java diff |
| CLAUDE.md Code Standards | no `System.out`/`System.err` outside a CLI | conforms | none added |
| CLAUDE.md Code Standards | JUnit 5 only, no Mockito, PowerMock, Hamcrest | conforms | new tests use `org.junit.jupiter` assertions |
| CLAUDE.md Code Standards | input from `Generators`, `@EnableGeneratorController` | conforms | on `ChatRevisionTextTest`, `ChatRevisionQueueTest`, `TuiKeyRegistryTest`; the German test generates title, row id and label (`TuiKeyRegistryTest.java:191-193`) |
| CLAUDE.md Code Standards | every public type documented, `package-info`, `@NullMarked` | conforms | no new type or package; the new private method and constant are documented |
| CLAUDE.md Code Standards | logging through `CuiLogger` / `LogRecord` | not_shown_by_reading | the diff adds no logging |
| CLAUDE.md Web Standards | no `innerHTML`, `{@html}` | conforms | the CSS-reading tests build a `<style>` with a text node and remove it in `finally` |
| CLAUDE.md Web Standards | no arbitrary timer wait in a test | conforms | no `waitForTimeout`/`setTimeout` added; two `tick()` flushes are framework flushes |
| CLAUDE.md Web Standards | ES modules, flat ESLint, the npm scripts stay | not_shown_by_reading | no config changed; lint and format not run |
| CLAUDE.md Dependencies | no dependency or plugin without asking | conforms | no POM or `package.json` in the diff stat |
| CLAUDE.md Dependency Rules | no model-facing content | conforms | the mock change is code only |
| spec Standing Constraints | files the plan must not touch (`DecisionView*`, `EpicView*`, `StartView*`, `WorkControlPanel*`, `ChatPanel*`, `chat/store.ts`, `api/client.ts`, PLAN-193's e2e specs) | conforms | none in the 41 files |
| svelte-core-bestpractices | `$effect` keyed on derived state, bookkeeping not in state | conforms | `lastScrollKey` is a plain `let` read and written only in the effect (`WorkListColumn.svelte:242-267`); cleared on empty rows and on the narrow layout, set only when the row was found |
| spec Standing Constraints | red/green run ids, 20 screenshots, validator and link artifacts, `./mvnw verify -pl pm-operator -am`, the e2e runs | not_shown_by_reading | the narrative cites log names and counts (4277 unit, 321 e2e, 6065 operator tests); no log under `.plan/` was opened |

## Minors kept here (no deliverable)

Which severities stay in this record is the `default` plan profile's decision (`standards/plan-profiles/default.md`, Handling
leftovers: minors and infos stay in the landing record and are not separately chased).

| Finding | Severity | File:line |
|---------|----------|-----------|
| M-1 the D2 rule comment says the rule equals the server field's; the pm-api type states no such rule | minor | `OverviewView.svelte:1075-1078`, `ActiveEpicSummary.java:30` |
| M-2 the German test cannot show that it reached its branch (L3-1) | minor | `TuiKeyRegistryTest.java:201-209` |
| M-3 the work-views record cites the head count's call site at `:1590`; the site is now `OverviewView.svelte:1594` and the function spans `:1071-1080` (the second cite at `:386` names `:1071-1079`) | minor | `verify-web-work-views.adoc:181,386` |
| M-4 `UC-PLN-4` stays `partial` "because the epic head's count is contradicted"; this plan fixed that count, and a re-grade needs a run of the record | minor | `use-cases/analysis.adoc:244` |
| M-5 the fit's `? mehr` window shows a tail with nothing hidden; Javadoc mixes Markdown into `{@code}` (L3-2) | minor | `TuiKeyRegistry.java:346-347,377-382` |
| M-6 the narrative's "red at 80/768/1280/1920" names a width the loop does not run (L2-1) | minor | `designer.spec.js:290` |
| M-7 the keep-place test reaches its path through the test helper's props replacement (L2-3) | minor | `WorkListColumn.test.ts:156-190` |
| M-8 the restoring `matchMedia` case is order-dependent | info | `WorkListColumn.test.ts:274` |
| M-9 the header sentence of the guard says every skip silences the whole subtree; only the `raw-enum` and `state-id` rules carry `skipInChip` | info | `textGuard.js:14` |
| M-10 two tests inject a component's style text into `document.head` to read `text-transform`; test-only, removed in `finally` | info | `WorkListColumn.test.ts`, `CodeField.test.ts` |

## Metrics and Anomalies

- Tokens: `unknown` — the opencode harness measures none (Open Defect 1); `plugin_version` is `unknown` for the same reason. The landing is therefore `complete: false` on `total_tokens` and `plugin_version`, recorded as a recurrence of Open Defect 1, not as a new defect.
- Model: `deepseek-v4.1-flash/high`, effort `high`, executor `0.1.2266`.
- Self-review: `self-review:budget-exhausted` — three rounds, the operator approved a fourth on their word (16, 9, 6 and 5 findings); the two new doc nits of round four were fixed, three residues stand and are reported.
- Anomalies: the routed gate at `ed9b9b80` hit the daemon supervisor bound (1762 s, the known `pm-mock-runtime` surefire hang after the last class) and was re-run in-process; one e2e `onboarding.spec.js` pairing failure and one `WorkChatDialogueTest.heldLineOfferedAsNextFirstLine` timeout were green on rerun, both pre-existing flakes in unchanged files. One rule break the lane recorded: a Maven log read through `tail -n 40` instead of the file tools. Three invented log names were caught by the self-review and re-cited from the real paths.
- Guard: `none on this harness (unenforced)`.

## Routing and Merge Behavior

- Review: CodeRabbit (required) reviewed once at `c0b0e496`, 9 inline findings in 9 threads and a nitpick in the body, all fixed in `eaf6217d`; Sourcery (optional) refused on its monthly quota. Re-read 2026-12-12 through `runbook_lane review-gate --pr-number 821`: `unresolved_review_threads: 0`, `review_body_findings_total: 0`, `merge_allowed: true` (`all_handled`) — equal to the landing's `0`, `0`, `0`; `ci pr comments` reports 9 of 9 threads resolved (its `unresolved: 7` counts the six PR-level comments and one comment-level reply under a resolved thread, not review threads). The parser counts no body finding where the narrative counts a nitpick: a difference of counting, not of the facts block. No record created after the merge explains any difference, because there is none. `review_body_findings_handled` is `0`: not re-verified (the progress file was not read).
- CI/merge: squash-merged as `0158f583` through the merge queue; the commit is the head of `main` and carries the PR number.
- Sonar: `sonar_open_new_issues=0` corroborated — a search of the project's pull request 821 returns no issue, the quality gate reads OK (new coverage 100.0, new duplication 0.0, hotspots reviewed 100.0, all three ratings 1). The script verb `sonar read_open_issues` answered `undecidable` (`head_revision_unavailable`) for this head, so the figure rests on the server read, not on that verb. `step.sonar-roundtrip.open_issue_rules=none` holds.
- Surface collisions: none observed at merge. The parallelization note: this plan changed `ChatRegistry.java`, which the parked PLAN-193 declares in its Expected Surface; its overlap note named only `MockRuntimeEngine.java`.

## Reconciliation Actions

- [x] row `status` → `shipped` — `orchestrator queue --transition PLAN-258 --status shipped`
- [x] row `pr` stamped — `orchestrator queue --set-row PLAN-258 --field pr --value "#821"`
- [x] row `landing` stamped — `orchestrator queue --set-row PLAN-258 --field landing --value landings/PLAN-258.md`
- [x] row `plan_marshall_plan_id` stamped — `rb-258-residue-after-the-verification`, the sender's id as for PLAN-257
- [ ] epic.md narrative reconciled: Open Defects 32, 33, 34, 36, 37 and 39 (the code and test halves closed), a new Open Defect 40 for this landing's residue, Watch for L3-3, the PLAN-193 annotation, Open Defect 1 recurrence
- [ ] resume anchor updated in `resume_anchor.md`
- [ ] `queue-view.md` regenerated and committed with the row change
- [ ] inbox message archived, then `archive-plan --plan-id PLAN-258` as the last act

## Follow-Ups

Routing applied: the `default` plan profile, `standards/plan-profiles/default.md` — Handling leftovers. Nothing is staged without the operator's word.

- **L3-1, L3-2, L3-3 (layer 3) — reported to the operator in this turn, not fixed inline.** L3-1 and L3-2 are minors in `pm-operator` and fold into the next terminal plan or a one-deliverable plan on the operator's word. L3-3 is a Watch: it closes when `pm-e2e` shows what the real `pm-mcpd` sends for a paused plan's queued revision, or when `PLAN-CL-77` lands in the sibling.
- **L1-2 and the fixture (D2's residue).** The `fully-onboarded` fixture says `running_plans_count: 3` for `relay-hardening` against one running and one paused drawn; `ProjectExplorerView.svelte:1366` and `WorkListColumn.svelte:147,165` still read the field. A fixture correction and a decision whether those two read the rows belong to the next web plan; recorded as part of Open Defect 40.
- **M-3 and M-4 (documents).** The stale call-site anchor and the `UC-PLN-4` grade are document edits for the next documents plan or the next verification re-run; recorded as part of Open Defect 40.
- **L2-2 (parallelization).** PLAN-193's Expected Surface already declares `ChatRegistry.java`; its overlap note should read `ChatRegistry.java` and `MockRuntimeEngine.java`. Recorded in the `## Queue annotations` zone for PLAN-193; the plan is parked and its spec is the operator's to unpark per deliverable.
- **Open Defect 1 recurrence.** `total_tokens` and `plugin_version` `unknown` for the opencode harness, folded into Open Defect 1.
- **Not touched by this plan and still the operator's** (listed in the spec's header): the 22 raw `<button>` elements and the vocabulary decision, UX-P-06, 03, 08 and the mock-blocked 04, 07, 10, the one page-header convention, `CC-P-09`, `VD-V-07`, `VD-V-10` and `T1-T5`.
