# Landing Analysis: PLAN-8 — The web shell: the trail names the object, the top bar and machine chip, the missing and empty places

epic: ui-improvements-2
workstream: WS-03
pr: #874 (merge commit `49b0029d120b68bad3405b501021471b58d213db`, merged 2026-12-17T05:14:20Z, 51 files, +1197 −213, 10 commits)

> Landing record for one shipped plan, analysed 2026-12-17 from the lane's inbox message
> `rb-8-web-shell-and-missing-states-001` (a lead, corroborated below against git, the PR, the review gate and Sonar).
> The message's `landing-check` read `complete: false` (missing `total_tokens`, `plugin_version`, both `unknown`: the
> opencode harness measured neither): a recurrence of the existing harness-gap defect (Open Defects F, OD 1), no second defect.

## Deliverable Fidelity vs Spec

| Deliverable (spec) | Verdict | Evidence |
|--------------------|---------|----------|
| D1 — The trail names the object; the palette lists an object once | shipped-as-specified, with test gaps | `Breadcrumb.test.ts` project, decision, report, epic-with-decomposition and onboarding cases fall to the old fallback chain at `9df683fc` and fail first; `CommandPalette.test.ts` renders a `KindMark` per option and the dedupe (`CommandPalette.svelte:108-120`) gives three options where the base gave four. The production feed (the store read of `TopBar.svelte:51-73`, the four view effects) is untested, and the onboarding case passes `projectDisplayName`, not the real `onboardingProjectName` path (L2-4). |
| D2 — The top bar at 1024 and 390 px, and the machine chip | shipped in part | the chip is a `Chip` button named `Copy {machine}` that copies the bare name, with a hidden `Machine:` label and the connection mode on an adjacent element; `TopBar.test.ts` fails on the old span, and the phone and wrap rules fail on the old `<style>` source. But the chip's focus ring is clipped by its wrapper (L3-1, major), "visually hidden" is asserted by a class name alone, and the clause "the trail and the actions in one row by markup" already held at `9df683fc` (L2-5). |
| D3 — The list column fills its band; the Overview filter says what it is | shipped, bounds dead | `OverviewView.test.ts` asserts the project's own sentence and a disabled Start while setup is open and fails on the old branch; `navigation.adoc:113` states the block-size rule and the bounds. The bounds `220px`/`320px` bound nothing: the column is `inline-size: 280px` with `flex: 0 0 auto` (`WorkListColumn.svelte:348`), so min and max never bind (L2-6). |
| D4 — The missing and empty places | shipped-as-specified | `BlockPalette`, `DecisionView`, `EpicDecompositionView`, `PlanView` and `StartView` tests each fail at `9df683fc` on the removed behaviour (blank body, retry offered on a missing plan, the start error state, the search field on an empty catalogue); `en` and `de` pinned literally; key parity complete. |
| D5 — One primary on an empty Projects and a stopped System | shipped-as-specified | `ProjectExplorerView.test.ts` (one `.btn--primary`, filter and sort hidden on empty) and `SystemView.test.ts` (one primary, no upgrade offer while stopped) fail on the old markup. |
| D6 — Browser check | not shown by reading | order `none`; the screenshots and measurements live under git-ignored `.plan/temp/plan8-browser/` and are run results. |
| D7 — The narrow-layout case and the scroll guard (a leftover from PLAN-7's landing) | **not met, reported met** | the narrow assertion cannot fail and the guard question is not settled (L2-1, L2-2); the narrative's "mutation 2 failed the existing keep-place case" is contradicted by the component's own comment. |

## Three-Layer Analysis

Read on three layers by one read-only leaf (`execution-context-level-3`, resolved on `orchestrator.analyze`), by reading, no build, no test run, no write; the orchestrator re-read the points marked `re-read` at `49b0029d`. What only a run or CI log shows is `not shown by reading`, never clean.

- **Dispatch:** one read-only leaf per landing — reason: 51 files over the shell, six views, two e2e specs and the message packs; the landing's context must not be shared with the epic's other landings.
- **Verdict:** layer 1 (sound enough, five minor defects); layer 2 (D1, D4, D5 and the rules of D2 and D3 trace to tests that fail at the base; **D7 is not delivered**); layer 3 (no blocker, **one major**: the chip's focus ring is clipped; minors).

### Layer 1 — Specified

- **L1-1 (minor):** the preamble says "six deliverables, the cap" and the body lists seven; the leftover D7 was appended without updating it. D7 is also formatted outside the list (a bare heading, `Done when:` at column 0, no `What`), which a deliverable extractor can drop or split.
- **L1-2 (minor):** D3's min and max inline-size never say whether the column stops being a fixed 280 px; with a fixed width and no shrink the two bounds cannot bind, so the clause cannot be met in a way that means anything, and PLAN-9 inherits a bound that bounds nothing.
- **L1-3 (minor):** D2's "the trail and the actions in one row by markup" already held at `9df683fc` (`.app-header__path` and `.app-header__actions` were siblings), yet D2 is ordered test-first; only D3 and D4 carry "verify first".
- **L1-4 (minor):** D7 asked for a case in which geometry scrolls when wide and the same geometry does not scroll while narrow; that is observable only if the case makes the effect run while narrow after the geometry exists, which the spec does not say and the lane's reading missed.
- **L1-5 (info):** the premises hold at `9df683fc` (`TopBar` machine span, `chain.ts` fallback, `OverviewView` branch; line numbers drifted, which the spec marks verify-at-outline); PLAN-4 and PLAN-7 are landed. The palette's "an epic twice" is not reproducible by reading.

### Layer 2 — Implemented

- **L2-1 (major, checked, re-read) — D7(a) is not met.** `WorkListColumn.test.ts:364-387` installs the row geometry after the scroll effect ran and nothing runs the effect again while narrow, so `expect(column.scrollTop).toBe(0)` while narrow cannot fail; the later widening step (`expect 60`) goes red when the narrow read is removed, but that shows the effect reacts to `$narrowLayout`, not that it suppresses scrolling, and a mutant that keeps the read and drops the early return (`|| $narrowLayout`, `WorkListColumn.svelte:263`) stays green. The spec's own D7 text said so (L1-4). This is the defect class D7 was appended for: a test that cannot fail.
- **L2-2 (major, checked, re-read) — D7(b) is not settled, and the narrative's claim is contradicted.** The effect (`WorkListColumn.svelte:250-272`) reads `rowSignature` (a `$derived` string, `:237`), the open row id, `$narrowLayout` and `columnElement`; the component's own comment (`:243-246`) says "a parent re-render with equal values does not reach the effect at all". So the existing case `keeps the place a reader scrolled to…` cannot go red when `lastScrollKey` is removed, and the narrative's "mutation 2 … failed the existing keep-place case" (`maven-…-200228.log:3035`) is not what reading shows; only a run of the mutant settles it. The guard is reachable only when a tracked value changes while the signature and the id stay equal (the open row named by `currentEpicId`, then `currentPlanId`). D7 asked for a new case that fails on removal, or removal with the reason: the lane did neither. → PLAN-9 Deliverable 7.
- **L2-3 (minor):** the narrative lists `Chip.test.ts` among D2's tests; no `Chip` test file is in the 51 files. A false claim in the report; the new `prefix` and `describedBy` props are reached only through the TopBar and layout tests.
- **L2-4 (minor, cannot-fail):** `routeTitles.test.ts:21` uses an onboarding id and a project name that are both `pm-mcp-clients`, so reverting `routes.ts:311` to the old field stays green. Review fixes without a first-failing test: the epic trail label/link project mismatch (`chain.ts:144-147`, the test uses one project), the report title fallback to another report's subject (`ReportsView.svelte:71-80`, no test), the null-catalogue guard of `BlockPalette.svelte:62,69` (no test), and the running-and-ended same-id branch of the palette dedupe. → the first is in PLAN-2 Deliverable 7; the rest are coverage gaps kept here.
- **L2-5 (minor, cannot-fail):** `TopBar.test.ts:227` asserts "visually hidden" by the `.sr-only` class alone (jsdom has no component CSS); deleting the rule leaves the label visible and the test green. `TopBar.test.ts:242` "keeps the trail and the actions in one row by markup" passes at `9df683fc`. → PLAN-2 Deliverable 7.
- **L2-6 (minor):** the `220/320 px` bounds of D3 are dead (L1-2): `WorkListColumn.svelte:348` fixes 280 px with no shrink, so `navigation.adoc:113` ("bounded between 220 and 320") is true only trivially.
- **L2-7 (minor):** the spec asks the landing message to state `sonar_open_new_issues=N`; the squash commit says "0 issues, 0 hotspots" but not the token (the lane's facts block carries it).
- **L2-8 (info):** every touched file is explained by a deliverable (`Chip.svelte`, `stores/runtime.ts`, `routes.ts`, `+layout.svelte`, `ReportsView.svelte`, `ProjectOnboardingView.svelte`, `api/errors.ts`, the message packs, `onboarding-texts.adoc`, the e2e specs); `AppRouter.svelte`, `ObjectPage.svelte`, `TriagePage.svelte` and `ErrorState.svelte` are in the surface and untouched. The narrative's claims about `navigation.adoc:113`, `README.adoc:160` and the onboarding tab title hold.
- **L2-9 (not shown by reading):** the D6 screenshots and measurements, the failing-run commits and log lines, the 6186-test and 328-pass counts, the flaky specs, Sonar 84.4%; whether `work-list.spec.js`'s geometry test fails at `9df683fc`.

### Layer 3 — Correct

- **L3-1 (major, checked, re-read) — the machine chip's focus ring is clipped.** `.app-header__machine` (`TopBar.svelte:233-239`) is `display: inline-flex` with `overflow: hidden`, no padding, directly around the chip button; the app's focus indicator is `box-shadow: var(--focus-ring)` outside the border box (`styles/base.css:80-86`, `button:focus-visible`). On keyboard focus the ring is cut by the wrapper on every side (WCAG 2.4.7) for a control this plan made interactive; the exact visible extent is a browser fact. → PLAN-2 Deliverable 7.
- **L3-2 (minor):** the chip's description order is `[describedBy, prefixId]` (`Chip.svelte:24`): the screen reader hears the connection sentence and then "Machine:", the label trailing. Label-in-name holds (`Copy {name}` contains the visible name). → PLAN-2 Deliverable 7.
- **L3-3 (minor, re-read):** `OverviewView.svelte:1550-1597` — the outer guard prints `none_active` only when plans, epics and alongside landings are all empty and the query is empty; a project with no plans but a staged epic in plan mode falls to the inner branch and prints "No active work in this project." although an epic exists; the epic-mode inner twin is unreachable. With only alongside landings and no query the inner branches print "Nothing matches the filter." with no filter on screen (the FilterInput block is hidden), the VA-11 sentence the plan removed, left in that edge (where alongside landings are drawn was not read).
- **L3-4 (minor):** while setup is open only "Start the plan" and "Start the epic" are disabled (`:1402,1410`); "Continue" entries and "adopt PR" stay enabled, and `selectedProject` is null while the project list loads, which enables the start until it arrives.
- **L3-5 (minor):** four new `$effect` blocks copy view-derived values into `runtimeStore` with no teardown (`ReportsView.svelte:83-88`, `DecisionView.svelte:226-231`, `ProjectExplorerView.svelte:181-190`, `ProjectOnboardingView.svelte:126-132`): open report A, leave, enter report B, and the trail shows A's title until the effect runs; this is also an `$effect` that derives state (the `svelte-core-bestpractices` rule). `EpicDecompositionView.svelte:116` resets its own slot on destroy.
- **L3-6 (minor):** the onboarding trail and tab title follow `identity.name`, which includes the unsaved draft (`identityDraft ?? proposal`): typing the project name rewrites the trail and the tab live, and nothing resets it on leave; the id-less fallback "Set up a project" is flagged `id: true` in `buildOnboardingChain`, so the phone shortening treats a sentence as an id.
- **L3-7 (minor):** `BlockPalette.svelte:62` — the empty state repeats its own heading; a null catalogue (loading, or a failed `getWorkflowCatalogue`, `ProcessDesigner` `fetchAll:393-404`) draws only head and scope text with no loading or error cue.
- **L3-8 (minor):** `decomposition.de.properties:56` `decomposition.empty.action` "Die Epics öffnen" is an infinitive; sibling acts are du-imperative (the rule PLAN-11 owns); `web.frame.machine` (`common.*.properties:149`, `onboarding-texts.adoc:153`) is now used by no code.
- **L3-9 (info):** the connection mode is now visually hidden text only (`#machine-connection`, `.sr-only`); a sighted user loses what the title tooltip carried; the README states it. `decisionNotFound` (`DecisionView.svelte:240`) reads a non-reactive `seenIds` set — correct today, fragile.
- **L3-10 (info, confirms):** the PLAN-7 areas (`epicPlans` order and source, `planBelongsToEpic` double membership, the search-filtered running count) are untouched by the diff; the epic trail now takes the epic's own `project_id` (`chain.ts:144-147`), which fixes the label/link mismatch.
- **L3-11 (not shown by reading):** that the live region of the copy status is announced; whether a catalogue guard flags the unused `web.frame.machine`.

### Conformance to the Project's Own Rules

| Rule | Verdict | Evidence |
|------|---------|----------|
| No `innerHTML`/`{@html}` | conforms | none in production code; test cleanup assigns an empty string. |
| No arbitrary timer wait in a test | conforms | `waitFor`, `findBy*`, `await tick()`. |
| No new dependency, ES modules | conforms | no `package.json`, lockfile or pom in the diff. |
| No new component | conforms | `EmptyState`, `KindMark`, `Chip` reused. |
| A test must be able to fail | deviates | L2-1, L2-4, L2-5. |
| Layout evidence (class plus rule by `stylesheetOf`; a major's geometry first-failing in Playwright) | deviates | the `.sr-only` claim has no `stylesheetOf` check; the geometry test of `work-list.spec.js:175` is a run fact. |
| `svelte-core-bestpractices` (no `$effect` that derives state) | deviates | L3-5. |
| en/de parity, German rule set | conforms, one wording gap | parity complete; L3-8. |
| Commit trailers | conforms | `Co-authored-by: plan-marshall` on the squash. |
| Zero Sonar findings on new code | conforms | gate `OK`, new coverage 84.4, duplication 0.0, 0 new issues on the SonarCloud comment of PR 874, `sonar_open_new_issues=0` in the lane's facts (the branch is deleted, so `read_open_issues` cannot be asked; the gate read and the comment were the measurement). |

## Minors kept here (no deliverable)

L1-1 to L1-5, L2-3, L2-6, L2-7, L3-3 to L3-9 stay in this record: the profile routes minors here. The German infinitive (L3-8) is PLAN-11's rule set; the draft-following trail title (L3-6) and the effect slots without teardown (L3-5) are the next owner's to pick up when the trail is touched again.

## Metrics and Anomalies

- `landing-check`: `complete: false`, missing `total_tokens` and `plugin_version`, both `unknown` (opencode, `deepseek-v4.1-flash/high`, executor `0.1.2266`): the harness gap, OD F1, a recurrence.
- Seven deliverables, seven reported done; 10 commits. CI: one flaky `StartScriptTest.backgroundRunPidFile` rerun (already on the Watch list, third lane to hit it); the local Playwright run had one unrelated flaky spec per run (`designer.spec.js`, `mobile.spec.js`).
- The lane disclosed no rule exception beyond a shell `ls` and some log and loopback reads.

## Routing and Merge Behavior

- `review-gate --required-reviewer coderabbit`: 0 unresolved threads, 0 body findings, `merge_allowed: true` (`all_handled`), re-read by the orchestrator. CodeRabbit reviewed `eb53ad6f` and `407bac7d` and left 7 inline findings, all fixed, replied and resolved; Sourcery refused (quota, optional).
- The merge was a squash of the lane's own pull request, `cleanup_owed=false`.

## Reconciliation Actions

- Row `PLAN-8`: `shipped`, `pr=874`, `landing=landings/PLAN-8.md`, `plan_marshall_plan_id=8-web-shell-and-missing-states`; the pair archived.
- Leftovers (the standing rule: a major, a false claim or a cannot-fail test extends a fitting staged plan): L2-1 and L2-2 → PLAN-9 Deliverable 7 (7 deliverables; PLAN-9 owns `WorkListColumn.svelte`, the next in the chain); L3-1, L3-2, L2-5 and the `routeTitles` case of L2-4 → PLAN-2 Deliverable 7 (7 deliverables; PLAN-2 owns `TopBar.svelte`). No new plan.
- The Watch of 2026-12-16 on `lastScrollKey` is settled by reading in the direction of "the guard is not distinguished by the existing case"; PLAN-9 D7 owns it, the Watch keeps the head's row-source half.

## Follow-Ups

- PLAN-9 is admitted next: its edge on PLAN-8 is satisfied.
- PLAN-14's and PLAN-2's edge on PLAN-8 is satisfied; both wait on their other edges.
