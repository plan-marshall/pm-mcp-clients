# Landing Analysis: PLAN-236 — The landing residue of the chat and overview wave

epic: ui-improvements
workstream: WS-03
pr: #731 (merged to `main` as `66357bd14b03219451898cee5e2b15fa309b5f2b`, merge-group run 47558562324 success)

> Landing record for one shipped plan. Runbook lane (sender `rb-236-landing-residue-of-the-chat-and-overview-wave`,
> message `rb-236-landing-residue-of-the-chat-and-overview-wave-001.md`, drained 2026-12-05). Written by the
> `analyze` verb after verifying claims against ground truth (the PR through `ci pr queue-state`, the merged code
> through `git`, the provider's review numbers through `runbook_lane review-gate`).

## Deliverable Fidelity vs Spec

| Deliverable (spec) | Verdict | Evidence |
|--------------------|---------|----------|
| D1 the phone shell goes inert only when a chat is hosted | shipped-as-specified | `AppShell.svelte:60` `phone && $sideColumnStore.taken > 0`; `stores/sideColumn.ts:59-65` registry with a cleanup; `SideColumn.svelte:30-32` registers in `$effect`, cleanup on unmount; `AppShell.test.ts:100` (chat open, nothing hosts: reachable), `sideColumn.test.ts`, `ObjectPage.test.ts` |
| D2 an ended plan and an epic in a list column host no live chat | shipped-as-specified for the plan and the list-column epic; the ended epic's Chat act is not covered (spec clause does not name it) | `PlanView.svelte:320` `chatDocked = chatOpen && ended === null`, `:2231-2234`; `EpicView.svelte:195` `chatShown = chatOpen && !listColumn`; `PlanView.test.ts:4463,4498`, `EpicView.test.ts:1280` |
| D3 the overview row menu offers the epic's acts and the server's availability | shipped-as-specified | `OverviewView.svelte:564-615` neutral labels, offered list into `actsFor`; `WorkControlPanel.svelte:930-934` no landmark under `hideBar`; both packs carry the labels, no `control.actions.open*` left anywhere (`git grep` at `66357bd1`); `OverviewView.test.ts:311,341,371,397`, `control.spec.js:408` |
| D4 an absent `blocks` is unknown in the two readers | shipped-as-specified | `ConsoleNotice.java:587` through `DecisionBlockWords.text`; `DecisionView.svelte:287-296` `blockingRank`; `ConsoleNoticeTest.java:601`, `DecisionView.test.ts:571` |
| D5 the mock's three minor gaps | shipped-as-specified | `MockRuntimeEngine.java:6126` (`next` unavailable when the epic lists no row), `:6521` `endedRowStatus` from `StartRegistry.endedOutcome`; `scopeOf` package-private `:2823`; `MockRuntimeEngineTest.java:1340,1381`, `ControlScenarioTest.java:494` |
| D6 the Start gate check shows its text once | shipped-as-specified | `StartView.svelte:1646-1650` hides the status line under `prefers-reduced-motion: reduce`; `StartView.test.ts:125` pins the stylesheet text |
| D7 the onboarding's Change completes (M1, M2, M3) | shipped-as-specified | `HarnessChooseScreen.svelte:28-33` sends `chosen` and `default`; `OnboardingView.svelte:137-145` replaces the history entry on a `settings.*` state; Back on Models, Providers and the `stores[]` branch; `OnboardingView.scenarios.test.ts` (several cases), `OnboardingScenarioTest.java:288,319` read the choice back |
| D8 the link-order guard discriminates | shipped-as-specified | `StateDefinition.java:51` `new LinkedHashMap<>(links)`; `StateDefinitionTest.java:44` builds 32 generated keys, so `Map.copyOf` would fail it |

`deliverables_done=8 of 8` is borne out. 40 files, +1267 / -101; every file belongs to a deliverable or to a direct consequence (the mock's `auto_enabled` and `overlap_max_files` on the epic actions read for D3, the mock's harness recording for the D7 read-back, the broadened terminal-status set for D5). No clause dropped: `CompletionReportView.svelte` is in the Expected Surface and untouched, which the spec allows.

## Three-Layer Analysis

The landing was read on three layers — the spec, the deliverable trace, and the merged code — by one read-only leaf (`execution-context-level-3`, `standards/three-layer-analysis.md`), and the orchestrator re-read the points recorded below as re-read. The reading is **by reading, no build, no test run, no write**: the green runs, the mutation runs, the Sonar read and the e2e result the landing cites are `not shown by reading`.

- **Dispatch:** one read-only leaf for this landing, reason: every full ship gets its own leaf.
- **Re-read by the orchestrator at `66357bd1`:** `AppShell.svelte:50-66`, `stores/sideColumn.ts:55-66`, `SideColumn.svelte:26-34` (D1 keying and cleanup); `EpicView.svelte:195,234,896,905` (the ended-epic gap); `runtime.ts:2105-2120` (the `isOnboarded` broadening); `StateDefinition.java:49-53` (D8); `MockRuntimeEngine.java:6126,6521-6524` (D5); `git grep control.actions.open` (no hit); `git diff --stat 44455911 5d47c9ef` over the D1 files (empty, the evidence-sha equivalence holds, checked by the leaf). The leaf's L3-8 (a stale `inert` line in `doc/design/web-app/components.adoc:383`) did NOT survive the re-read: the line says `sideOpen` is "whether it is shown, from `chat=open`", which is still true of a page, and carries no `inert` clause. Dropped.
- **Verdict:** layer 1 findings (minor); layer 2 findings (minor only); layer 3 findings (minor only). No major.

### Layer 1 — Specified

| Finding | Claim | Verdict | Polarity | Evidence (file:line) |
|---------|-------|---------|----------|----------------------|
| L1-1 | D1's Done-when names the address `/decisions/<id>?chat=open`; a test proves it | checked | refutes (partly) | no test mounts that route under `AppShell`; `AppShell.test.ts:100` drives `chatOpen` through the store with no column, and a second test renders a real `SideColumn`; the behaviour is covered by equivalence (the landing admits it) |
| none | the D1 evidence sha `44455911` | checked | confirms | the four D1 files are byte-identical between `44455911` and the branch base `5d47c9ef`; the equivalence is sound |

**Layer 1 verdict:** findings — 1 (minor)

### Layer 2 — Implemented

| Deliverable | Code trace | Test that can fail | Unexplained file / unborne claim | Verdict |
|-------------|------------|--------------------|---------------------------------|---------|
| D1 | `AppShell.svelte:60` | `AppShell.test.ts:100`, `sideColumn.test.ts`, `ObjectPage.test.ts` | none | checked |
| D2 | `PlanView.svelte:320`, `EpicView.svelte:195` | `PlanView.test.ts:4463,4498`, `EpicView.test.ts:1280` | none | checked |
| D3 | `OverviewView.svelte:535-615`, `WorkControlPanel.svelte:930-934` | `OverviewView.test.ts:311,341,371,397`, `WorkControlPanel.test.ts:1375`, `control.spec.js:408` | none | checked |
| D4 | `ConsoleNotice.java:587`, `DecisionView.svelte:287-296` | `ConsoleNoticeTest.java:601`, `DecisionView.test.ts:571` | none | checked |
| D5 | `MockRuntimeEngine.java:6126,6434-6444,6494,6521` | `MockRuntimeEngineTest.java:1340,1381`, `ControlScenarioTest.java:494` | none | checked |
| D6 | `StartView.svelte:1646-1650` | `StartView.test.ts:125` (source-text pin; jsdom cannot evaluate the media query) | none | checked |
| D7 | `HarnessChooseScreen.svelte:28-33`, `OnboardingView.svelte:137-145`, `screens.ts` | `OnboardingView.scenarios.test.ts`, `OnboardingScenarioTest.java:288,319` | none | checked |
| D8 | `StateDefinition.java:51` | `StateDefinitionTest.java:44` | none | checked |

Findings:

- L2-1 (minor): the `auto` fallback label `control.epic.auto.title` (`OverviewView.svelte:~569`) is a sentence, not an act name; no test asserts it, and the German no-`{` check does not run over every label.
- L2-2 (minor): the e2e focus test `control.spec.js:408` says the trigger keeps the focus while the panel stands, but asserts only after Escape; the comment overclaims.
- L2-3 (minor): `planStateOfMapsTerminalStatuses` (`MockRuntimeEngineTest.java:1403`) is parameterised from `TERMINAL_ROW_STATUSES` itself, so it cannot fail when an entry is removed; the cancel test pins `failed` only.
- L2-4 (minor): `runtime.ts:2114-2117` (a runtime-served `settings.*` state marks the machine onboarded) has no `runtime.test.ts` case and no negative control that another state leaves the flag alone; only the view test asserts the positive. The runtime-side rule it claims to mirror lives in `pm-mcp-core` and is `not shown by reading`.

**Layer 2 verdict:** findings — 4 (minor)

### Layer 3 — Correct

| Defect | File:line | Triggering input | Effect | Severity |
|--------|-----------|------------------|--------|----------|
| L3-1 | `EpicView.svelte:195`, `:905` | an epic with `state: ended`, then its Chat act (or `?chat=open`) | `chatShown` and `onChat` ignore `ended` (defined at `:234`, `:896`), so the live chat docks instead of the read-only ended card: the epic twin of the plan defect D2 fixed; pre-existing, outside the spec's epic clause, admitted by the landing | minor (user-visible) |
| L3-2 | `OverviewView.svelte:~526-556` | open a row menu twice; the epic's availability changed between | offers are cached by id and never invalidated; the menu first draws the cached offer, then re-reads, so a stale disabled entry or label can show briefly and the focus index can shift when entries change | minor |
| L3-3 | `WorkControlPanel.svelte:930-934` | `hideBar` | the panel `div` has no accessible name | info (intended) |
| L3-4 | `StoreScreen.svelte:~40-44` | Record when a later run's OS store is unavailable | returns silently, no message; the test pins the silence; the Back block is copied across four screens | minor |
| L3-5 | `DecisionView.svelte:272-282` | none today | duplicates the block vocabulary of `display/decisionBlocks.ts` | info (drift risk) |
| L3-6 | `MockRuntimeEngine.java:588` | none | `TERMINAL_ROW_STATUSES` also gained `no change`, `released`, `aborted`, which D5 does not need | info |
| L3-7 | `OnboardingView.svelte:418` | a `settings.*` state on the route `project-onboarding` | blank frame, no redirect (`:140` is route-guarded, `:418` is not); the runtime serves that pair only if it is wrong | info |

**Layer 3 not shown by reading:** the green `verify`, the `-Pe2e` run of 313 tests, every mutation-after run and the Sonar zero the landing cites; and L2-4's question whether a `settings.*` state can reach a machine that has not finished onboarding (for example Change then Back from `auto.result` before `onboard.completed`), which would flip `isOnboarded` and unlock the rail, palette and routes until the next status read; the answer is the runtime's rule in `pm-mcp-core`.

**Layer 3 verdict:** findings — 7 (3 minor, 4 info)

### Conformance to the Project's Own Rules

| Rule source | Rule | Verdict | Evidence |
|-------------|------|---------|----------|
| CLAUDE.md § Web Standards | no `innerHTML` / `{@html}`, no arbitrary timer wait in a test | conforms | no `setTimeout`, `waitForTimeout`, `innerHTML`, `{@html}` in the added lines |
| CLAUDE.md § Code Standards | JUnit 5 only, input from `Generators`, no generic `Exception` catch | conforms | no Mockito, Hamcrest, `Thread.sleep` or generic catch in the added lines; `StateDefinitionTest` keys and ids from `Generators`; the literals in `ConsoleNoticeTest` / `ControlScenarioTest` are expected values or older fixtures |
| CLAUDE.md § Web Standards | the web skills are applied | conforms | the landing names `svelte-core-bestpractices` and `modern-web-guidance` as applied |
| Agent shell rules (landing § Rule check) | file tools, not shell, for file operations | deviates (self-reported) | the lane read logs with shell `grep`/`sed` and edited `EpicView.svelte` once with `perl -0pi`, then re-applied it with the edit tool; reported by the lane itself, no effect on the merged code |

## Minors kept here (no deliverable)

| Finding | Severity | File:line |
|---------|----------|-----------|
| L1-1 no test mounts `/decisions/<id>?chat=open` under the shell | minor | `AppShell.test.ts:100` |
| L2-1 `auto` fallback label unasserted | minor | `OverviewView.svelte:~569` |
| L2-2 e2e comment overclaims | minor | `control.spec.js:408` |
| L2-3 terminal-status test cannot fail on removal | minor | `MockRuntimeEngineTest.java:1403` |
| L2-4 `settings.*` marks the machine onboarded, untested | minor | `runtime.ts:2114-2117` |
| L3-1 ended epic docks the live chat | minor (user-visible) | `EpicView.svelte:195,905` |
| L3-2 row-menu offer cache never invalidated | minor | `OverviewView.svelte:~526-556` |
| L3-4 silent Record on an unavailable OS store | minor | `StoreScreen.svelte:~40-44` |
| L3-3, L3-5, L3-6, L3-7 | info | `WorkControlPanel.svelte:930-934`, `DecisionView.svelte:272-282`, `MockRuntimeEngine.java:588`, `OnboardingView.svelte:418` |

## Metrics and Anomalies

- Tokens: `unknown`; harness `opencode`, model `deepseek-v4.1-flash/high`, effort `high`, executor `0.1.2241`, plugin version `unknown`. Duration not recorded.
- Anomalies: the landing is INCOMPLETE under `inbox landing-check`: `missing_keys` `total_tokens`, `plugin_version` (both `unknown`); recorded under the existing Open Defect in `epic.md` for the same two keys (PLAN-234, PLAN-85). Self-review ended in `budget-exhausted` at the round limit (three rounds), with the D1 evidence sha, the AppShell address test and the ended epic's Chat act open (all three rated above). Sourcery (optional) refused on its monthly quota; CodeRabbit (required) reviewed twice. One e2e job waited 717 s in the daemon queue behind another session's build; no job killed. The D1 failing run is at the branch base `5d47c9ef`, not at the named `44455911` (equivalent, see Layer 1).

## Routing and Merge Behavior

- Review: CodeRabbit (required) reviewed `287b38c5` (8 findings, all handled) and `83b49fa6` (3, all handled); Sourcery refused (quota). Re-read at analysis time: `runbook_lane review-gate --pr-number 731` gives `unresolved_review_threads: 0`, `review_body_findings_total: 0`, `review_body_findings_handled: 0`, `merge_allowed: true`, equal to the landing's numbers. No difference to classify.
- CI/merge: `ci pr queue-state` reports `pr_state: merged`, `merge_commit_sha 66357bd1…`, `in_queue: false`, merge-group run 47558562324 `completed` / `success`.
- Sonar: the landing reports `sonar_open_new_issues: 0`, quality gate `ok`, `step.sonar-roundtrip.open_issue_rules: none`; not re-measured here, so the figure is the lane's claim.
- Collisions: the plan shared `EpicView.svelte` and `EpicView.test.ts` with the running PLAN-204 (the emit note named the two files); the merge went through the queue without a conflict the landing records. `MockRuntimeEngine.java` is now changed on `main` (+134 lines), which clears PLAN-237's own emit block.

## Reconciliation Actions

- [x] row `status` → `shipped` — `orchestrator queue --transition PLAN-236 --status shipped`
- [x] row `pr` (731), `landing` (`landings/PLAN-236.md`) and `plan_marshall_plan_id` (`rb-236-landing-residue-of-the-chat-and-overview-wave`) stamped
- [x] epic.md narrative reconciled: Open Defect entry for the ended-epic Chat act and the minors, the incomplete-landing note, the Queue annotation STATE line
- [x] inbox message archived, then `archive-plan --plan-id PLAN-236`
- [x] `queue-view.md` regenerated

## Follow-Ups

Routing per the `default` plan profile (`standards/plan-profiles/default.md` § Handling leftovers): a layer-3 defect is reported to the operator at once and never fixed inline; no follow-up becomes a spec without the operator's word; minors and infos stay here. This landing has no major.

- **L3-1 (minor, user-visible): an ended epic's Chat act docks the live chat.** Recorded as an Open Defect in `epic.md`. It is the epic twin of what D2 fixed for the plan; proposed form: fold into a staged WS-03 spec that touches `EpicView.svelte` (R22), for example PLAN-215, or one small plan; needs the operator's word.
- **L2-4 / L3-7: the `settings.*` onboarded rule.** A runtime-store rule the spec does not name. The question for the runtime owner is whether the daemon can serve a `settings.*` state to a machine that has not finished onboarding; if it can, the rule needs a negative control. Kept in this record.
- L1-1, L2-1 to L2-3, L3-2, L3-4 and the infos stay in this record until the operator names a form.
- Doc: none owed (the leaf's L3-8 was refuted on re-read).
