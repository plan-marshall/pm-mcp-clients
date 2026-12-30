# Landing Analysis: PLAN-7 — The UI leftovers: the head's counting sentence, the row source, the guards and the designer goto

epic: ui-improvements-2
workstream: WS-02
pr: #871 (merge commit `9ff95f7b6b0841b434795512b9a9a3ce4729d466`, merged 2026-12-16T18:10:52Z, 30 files, +1060 −172, 16 commits)

> Landing record for one shipped plan, analysed 2026-12-16 from the lane's inbox message
> `rb-7-ui-leftovers-001` (a lead, corroborated below against git, the PR, the review gate and Sonar).
> The message's `landing-check` read `complete: false` (missing `total_tokens`, `plugin_version`, both `unknown`: the
> opencode harness measured neither); a recurrence of the existing harness-gap defect (Open Defects F, OD 1), no second defect.

## Deliverable Fidelity vs Spec

| Deliverable (spec) | Verdict | Evidence |
|--------------------|---------|----------|
| D1 — The counting sentence is decided and stated once | shipped-as-specified | `doc/design/shared/plan-overview.adoc:102` states once that only `running` counts in an epic's head, that the head reads `N running · M staged` and that the breakdown lives on the epic page; the comments of `projectCounts.ts:4-22` and `OverviewView.svelte:1080-1084` cite it. |
| D2 — One row source, a rule that is not a denylist | shipped-as-specified | `projectCounts.ts:28` is an allowlist (`phase_state === 'running'`); `epicPlans` (`:71-88`) unites the top-level rows and the nested `epic.plans`; the vocabulary test reads `overview.epic.counts.*` and the `plan-overview.adoc` states, and fails on the old denylist for `pausing`, `held`, `waiting_for_you`. Re-read: the new top-level-rows cases of `WorkListColumn.test.ts`, `ProjectExplorerView.test.ts` and `OverviewView.test.ts` fail on the old code. |
| D3 — The terminal reads the same number | shipped-as-specified, with a disagreement left open | `OverviewFormatting.runningPlanCount` (`:190-195`) counts `epic.plans()` only; `epicHeadDerivesStrictRunningCount` and `statusByEpicDerivesStrictRunningCount` assert `1 running · 2 staged` against a served count of 3 and fail while the terminal reads `runningPlansCount`. The web unites two row sources, the terminal reads one (L3-1 below). |
| D4 — The fixture test and the restore are checked by something | shipped in part | `FixtureConsistencyTest.fullyOnboardedListAgreesWithItsRows` reads the project detail and fails when `fully-onboarded.json:216` holds 3. The restore half installs a baseline `matchMedia` and restores it in `afterEach`, which the preceding case's stub would leak without; but the new case titled "skips scrolling while narrow" asserts `scrollTop` 0 right after setting it to 0 (L2-2). |
| D5 — The scroll key, the row layout's keep path, the text guard | shipped in part | the text-guard half is traced and fails on `eeab5566` (`plan(s) done` silent, `a) b) c)` flagged, the inline-run case). `lastScrollKey` was kept with no new case (L2-1), and `reservedLeadingFactsStayWholeWhileTailIsCut` cannot fail on the `index > 0` branch (L2-3). |
| D6 — The designer mock reaches its states with goto (DE-33) | shipped-as-specified | `DesignerRegistry.init(scenario, stateId)` seeds the base state merged with the goto target; `DesignerScenarioTest` asserts blocks, the 409 `no_project_to_compose`, the Rule 6 finding and a place 200 for the three states, and fails before the change; a reset returns to the scenario start. |

## Three-Layer Analysis

Read on three layers by one read-only leaf (`execution-context-level-3`, resolved on `orchestrator.analyze`), by reading, no build, no test run, no write; the orchestrator re-read the points marked `re-read`. What only a run or CI log shows is `not shown by reading`, never clean.

- **Dispatch:** one read-only leaf per landing — reason: 30 files across web, terminal, mock and the e2e guard, and the landing's context must not be shared with the epic's other landings.
- **Verdict:** layer 1 (two wrong premises, minor); layer 2 (D1, D2, D3, D4 fixture half, D6 and the text-guard half of D5 trace to code and to a test that can fail; three tests do not); layer 3 (no blocker, no major; the locking is sound by reading).

### Layer 1 — Specified

- **L1-1 (minor):** D5's premise that `a) b) c)` is "still found" once the lookbehind is fixed was wrong: at `eeab5566` the hint class was `[d-zD-Z]` only, so `a)`–`c)` were never flagged and `text-guard.spec.js:35` asserted `<p>a) first</p>` silent. D5 needed a new detection, not a lookbehind fix. The lane built it.
- **L1-2 (minor):** D2 unites two row sources on the web and D3 reads `epic.plans()` only in the terminal, so "the three sites and the terminal agree" holds only while the daemon fills the nested list completely; the spec itself says that fill is unverified.
- **L1-3 (info):** the anchors hold at `eeab5566` (`NOT_RUNNING_STATES` three states, `ProjectWorkLevel:159/194`, `StatusCommand:623-627`, `fully-onboarded.json:216` = 1).

### Layer 2 — Implemented

- **L2-1 (major, not shown by reading):** D5 `lastScrollKey` — the guard was kept and **no case was written**; the Done-when ("a test goes red when `lastScrollKey` is removed") rests on a mutation run of the unchanged case `keeps the place a reader scrolled to…` (`WorkListColumn.test.ts:237`), which the narrative reports red (`npm-2026-12-16-081323.log`, "expected 60 to be 20"). By reading, the effect (`WorkListColumn.svelte:250-272`) reads only `rowSignature` (a `$derived` string, so equal values do not notify), the resolved ids, `narrowLayout` and `columnElement`, and the test's own comment says the effect does not re-run on that refresh; which of the two is right a run settles. The spec's first option was "write that case, or remove the guard and say why": the lane did neither. **Not confirmed, so kept as a Watch, not a deliverable.**
- **L2-2 (minor, cannot-fail):** `WorkListColumn.test.ts:364-382` — the title says "skips scrolling while narrow", the assertion compares `scrollTop` with 0 right after the test set it to 0, and no row geometry exists at render time, so a non-narrow window would not scroll either. The case proves only the baseline restore (its first assertion). Re-read at `9ff95f7b`: confirmed. → appended to PLAN-8 as Deliverable 7.
- **L2-3 (minor, cannot-fail):** `RowLayoutTest.java:107-140` — facts `lead(4-6) · tail(40-50)`, reserve 12, width 50: the allotted facts width is far above the kept columns plus the cut suffix, so `cut(...)` on the same segments draws the same text; replacing the `index > 0` branch of `RowLayout.truncate` (`:518-546`) by `cut` leaves the test green. Re-read at `9ff95f7b`: confirmed. This is the very defect class D5 was staged to remove. → appended to PLAN-27 as Deliverable 6.
- **L2-4 (minor, cannot-fail):** `MockRuntimeEngineTest.java:1266` `goToStateRejectsMalformedDesignerOverridesIntact` claims "without clearing state or registry" but stays green without `DesignerRegistry.validateSeed` (`MockRuntimeEngine.java:2234`): `DesignerRegistry.init` builds its seed before `clear()`, and the catch at `:2240-2245` restores the fixture state and rethrows. It never asserts the decision and device stores or the `decision.closed` events, which is what `validateSeed` adds. → appended to PLAN-23 as Deliverable 7, with L3-6.
- **L2-5 (info):** the narrative's "extra files beyond the Expected Surface" list is incomplete: `OverviewFormatting.java` (the home of the terminal rule), `OverviewCommandTest.java`, `DesignerScenarioTest.java`, `OverviewView.test.ts` and `ProjectExplorerView.test.ts` are deliverable files outside the surface list. The four formatter-only files (`BinaryUnderTest`, `PmExecIT`, `NativeResourceBundleGuardTest`, `NativeOperatorHealthIT`) carry no behaviour change (one `throws IOException` → `throws Exception` in a test signature).
- **L2-6 (info, not shown by reading):** the per-head log names, the failing-then-green runs and Sonar counts are run results.

### Layer 3 — Correct

- **L3-1 (minor):** the terminal counts `epic.plans()` only (`OverviewFormatting.java:190-195`, `StatusCommand.java:624`, `ProjectWorkLevel.java:194`); the web counts the union (`projectCounts.ts:71-88`). Input: `epic.plans = []` and two top-level `running` plans of that epic → web `2 running`, terminal `0 running`; before the change the terminal read the served count. If the daemon omits or truncates nested plans (unverified) the terminal head is too low. **Watch.**
- **L3-2 (minor):** `planBelongsToEpic` (`projectCounts.ts:45`) checks nested membership before `epic_id`, so a plan nested in epic A that names epic B is a row of both heads and drawn twice; an `epic_id` mismatch is never a conflict.
- **L3-3 (minor):** `epicPlans` orders top-level rows first, then nested-only rows; the sibling order of `WorkListColumn.svelte:188-191` was nested-first. The design says the order the runtime serves (`plan-overview.adoc:103`); which list the daemon orders that way is unverified.
- **L3-4 (minor):** under an active search the head's running count is filtered (`OverviewView.svelte:1064-1073`) while `staged_plans_count` is not, so a query matching only a paused child reads `0 running · M staged`. Predates the change; contradicts D1's sentence, which says nothing of a search.
- **L3-5 (minor):** the new hint alternative `(?<=\S\s+|[·|])[a-cA-C]\)` (`textGuard.js:70`) flags `(Plan A) is chosen`, `(Option b) next` and `see item c) below`; a single-letter name before `)` is now a false positive. Dropping `(` from the lookbehind lets `(r) remove` through, documented in the header; the real prompts (`messages/operator.en.properties:269`) are still caught.
- **L3-6 (minor):** the malformed-override rollback exists only for `goToState` (`validateSeed` at `:2234`); `setScenario` (`:1712-1727`) does `set(scenario)` at `:1719` before `seedStateFixtures`, and `reset` (`:1740-1747`) has none, so a start state with a malformed designer override throws `IllegalStateException` (`:1774`) after `currentScenario` was replaced and the other stores re-seeded — against the comment at `:1713-1714` ("a failed switch leaves the active scenario untouched"). Not new, but the designer seed is now the last step of `seedStateFixtures`. → PLAN-23 Deliverable 7.
- **L3-7 (minor):** `DesignerRegistry.digest(scope)` (`:340`) is `sha256:{scope}-r{revision}` and every reseed sets revisions to 1, so the catalogue digest of `designer.ready` and `designer.empty-catalogue` is the same string for different content; a client that detects change by digest sees none. Effect on the web designer is not shown.
- **L3-8 (info):** `unit.placed`, `unit.landed` and `unit.removed` are broadcast after the engine monitor is released (`MockRuntimeEngine.java:4207-4212`, `:4257`), so a concurrent goto may make the event arrive after the registry discarded the unit; a stale event on a mock stream, no client action shown.
- **L3-9 (info):** `DesignerRegistry.init(Scenario)` has no production caller any more (`MockRuntimeEngine.java:1774` calls the two-argument form); three tests call it. `UncheckedIOException` → `IllegalStateException` (`:646`, `:655`) is a specific type, as the rule asks.
- **L3-10 (info):** locking is sound by reading: `handleDesignerPlace` (`:4182-4204`) and `handleDesignerRemove` (`:4244-4255`) take `synchronized(this)`, the monitor of `goToState`, `reset` and `setScenario`; the order is engine then registry, and the registry never calls back, so no deadlock or lost update; refusals are built under the lock and written after it.
- **L3-11 (not shown by reading):** the widened `flush` (`inlineParts >= 1`, `textGuard.js:290`) on a real product page needs the e2e run; Svelte 5 reactivity of `getEpicRunningCount(epic)` without the former `filteredPlans` argument in a file that still uses legacy `$:` needs a run.

### Conformance to the Project's Own Rules

| Rule | Verdict | Evidence |
|------|---------|----------|
| No generic `Exception` in production code | conforms | `DesignerRegistry.java:646,655` throw `IllegalStateException`; the `throws Exception` is test code. |
| No new dependency | conforms | no `pom.xml`, `package.json` or lockfile among the 30 files. |
| JUnit 5, `@DisplayName`, no Mockito/Hamcrest | conforms | all new tests carry `@DisplayName` and plain assertions. |
| Input from `Generators` with `@EnableGeneratorController` | deviates (minor) | the annotation is on all seven test classes and epic ids/titles come from `Generators`, but plan ids `pln-1..3`, plan titles, the project name and the scenario JSON are hand-written input (`StatusCommandTest:243-250`, `ProjectWorkLevelTest:386-395`, `MockRuntimeEngineTest:1267-1355`, `DesignerScenarioTest:493`). |
| A test must be able to fail | deviates | L2-2, L2-3, L2-4. |
| No `innerHTML`/`{@html}`, no timer wait | conforms | none in the diff; counts render through `{$t(...)}`. |
| Pre-1.0: no shim | conforms | the one-argument `init(Scenario)` is a test-only convenience, noted (L3-9). |
| Commit trailers | conforms | the squash ends with the `plan-marshall` co-author line. |
| Zero Sonar findings on new code | conforms | gate `OK`, new coverage 94.7, duplication 0.0, 0 new issues on the SonarCloud comment of PR 871; `sonar_open_new_issues=0` in the message. The gate read and the comment were the measurement (the branch is deleted, so `read_open_issues` cannot be asked). |
| Compiler warnings, quality gate, coverage 80% | not shown by reading | run results; the message reports the heads. |

## Minors kept here (no deliverable)

L1-1, L1-2, L2-5, L3-2, L3-3, L3-4, L3-5, L3-7, L3-8, L3-9 and the hand-written test input stay in this record: the profile routes minors here. L3-1 and L2-1 are the Watch below because both turn on something only a run or the real daemon shows.

## Metrics and Anomalies

- `landing-check`: `complete: false`, missing `total_tokens` and `plugin_version`, both `unknown` (opencode, `deepseek-v4.1-flash/high`, executor `0.1.2266`): the harness gap, OD F1, a recurrence.
- Six deliverables, six done; 16 commits, one merge of `origin/main` (`167fe5f0`) that integrated PLAN-18 before the operator hunks. Three CI heads needed a rerun for causes outside the diff (Maven Central HTTP 429; `ProjectsFullScreenTest.releasedProjectActions` timing, "driver did not leave the view", 5.079 s). The latter is a flaky `pm-operator` test already on the Watch list.
- The lane disclosed seven rule exceptions in its message (a piped shell call, a skill read outside the repository, `build-routing` not called, no per-head canonical `module-tests`, two mis-targeted `build-npm` calls, an `npm run format` that rewrote 15 files and was reverted by patch, the pre-commit rewrite of four merged files committed as `ac7aa47b`). None changed shipped content.
- Review count in the message: 5 + 1 + 1 + 1 CodeRabbit threads, all replied and resolved; the PR body's tally was not checked line by line.

## Routing and Merge Behavior

- `review-gate --required-reviewer coderabbit`: 0 unresolved threads, 0 body findings, `merge_allowed: true` (`all_handled`), re-read by the orchestrator. CodeRabbit reviewed several heads (the last on `ac7aa47b`); Sourcery refused (quota to 1 January 2027, optional).
- The merge was a squash of the lane's own pull request, from a clean worktree, with `cleanup_owed=false`.

## Reconciliation Actions

- Row `PLAN-7`: `shipped`, `pr=871`, `landing=landings/PLAN-7.md`, `plan_marshall_plan_id=7-ui-leftovers`; the pair archived.
- Leftovers (the standing rule: cannot-fail tests extend a fitting staged plan): L2-2 → PLAN-8 Deliverable 7 (7 deliverables, list column); L2-4 and L3-6 → PLAN-23 Deliverable 7 (7 deliverables, `MockRuntimeEngine.java`); L2-3 → PLAN-27 Deliverable 6 (6 deliverables, "tests that can fail"). No new plan.
- Watch added to `epic.md`: the nested row source of the epic head and `lastScrollKey` (L3-1, L2-1).
- Open Defect H1/H2 notes citing PLAN-7 as "the full leftover plan" are corrected: PLAN-7 shipped.

## Follow-Ups

- PLAN-8 is admitted next: its edge on PLAN-7 is satisfied.
- The daemon's fill of nested `epic.plans` is the one fact that decides L3-1; the operator's daemon-side item (the epic resource's running count) already covers it.
