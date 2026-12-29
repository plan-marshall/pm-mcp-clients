# Landing Analysis: PLAN-10 — Row anatomy and page composition (with the list-separation remainder and the small leftovers)

epic: ui-improvements-2
workstream: WS-03
pr: #882 (merge commit `aed67021`, merged 2026-12-18T00:46:12Z through the merge queue, 67 files, +1864 −504, 21 commits, web app, message packs and design documents)

> Landing record for one shipped plan, analysed 2026-12-18 from the lane's inbox message
> `rb-10-web-row-anatomy-and-composition-001` (a lead, corroborated below against git, the PR, the review threads and Sonar).
> The message's `landing-check` reads `complete: false` (`total_tokens`, `plugin_version` unknown: the opencode harness measured neither): the harness-gap defect (Open Defects F, OD 1), a recurrence.

> **Correction 2026-12-18 (PLAN-6 analysis):** L3-1 (the open row menu covered by later rows) is **not reproduced in Chromium**. PLAN-6's lane wrote the first-row `elementFromPoint` case, found it passed with no lift, and recorded D4 as not built; its reasoning (current `container-type: inline-size` applies no layout containment and no stacking context) matches the current CSS Containment text as recalled, but the run is in a git-ignored log and WebKit and Gecko were not observed. Treat L3-1 as "not reproduced, evidence not in the repository", not as an open major. See `landings/PLAN-6.md` L2-1.

## Deliverable Fidelity vs Spec

| Deliverable (spec) | Verdict | Evidence |
|--------------------|---------|----------|
| D1 — Row menu last, fixed state slot | met by reading, one major risk | `RowLink.test.ts` asserts the DOM order, the Playwright VA-24/25 case covers 1024 and 1440 px in en and de; the "not reproducible" exit was not taken and the pre-step numbers are not checkable. The change puts `container-type: inline-size` on `.row-link` (L3-1). |
| D2 — Inbox act words, decision facts, cleanup heads | met in part | the ten act words and their German pins match the spec table and fail on a wrong word; a decision row "carries its title" only as the plan's title (L1-1); the cleanup primary label is "whole" only because the ellipsis left the catalogue string, with no style or geometry assertion (L2-3). |
| D3 — Onboarding step bar and start trail | met, minors | wraps from 768 px and scrolls at 767 px and below with a cue (a superset of the spec's 1024 px); VA-29 asserts the right edge or the cue and one left edge. |
| D4 — No card in a card, one act row | met | the three inner cards become `border-block-start` dividers, one `.state-card__actions` row holds the acts. |
| D5 — System and Cleanup heads, settings, dialog | met | tests cover the one head, one metric layout per card, no aspect digits, one legend each, form-footer grid and fixed dialog tracks. |
| D6 — Browser check | not shown by reading | 132 screenshots and every measure are git-ignored. |
| D7 — The eight unchanged lists and the visual minors | met with caveats | all eight take `list-rows`/`list-row` plus a component `border-block-end`; each test asserts the class and the declaration through `stylesheetOf`; the global `.list-row` already draws the same rule (`lists.css:21-24`), so the tests pin the duplicate (L1-2, L2-2). The inventory rows no longer say "left unchanged". |
| D8 — The doc sentence and three guards | met, all four can fail | `work-actions.adoc:266` names `epic auto` and `epic auto --common-files` and `git grep "epic common-files"` finds only ledger text; the three tests each go red for the stated removal (read by the leaf at `aed67021`). |

## Three-Layer Analysis

Read on three layers by one read-only leaf (`execution-context-level-3`, resolved on `orchestrator.analyze`), by reading, no build, no test run, no write; the orchestrator re-read the points marked `re-read` at `aed67021`. Git-ignored evidence was neither accepted nor rejected.

- **Dispatch:** one read-only leaf per landing, run in parallel with PLAN-13's — reason: 67 files across nine places, message packs and documents.
- **Verdict:** layer 1 (one premise the data does not carry); layer 2 (built as specified, weak spots in three tests); layer 3 (**one major by reading**, the render not observed).

### Layer 1 — Specified

- **L1-1 (major, checked, re-read):** D2's "a decision row carries its title" rests on data the item does not carry. `NeedsOperatorItem` (`client.ts:102-121`) has no decision title or id; `attentionTitleOf` returns the plan, epic or project title, and `InboxView` falls back to the word "decision". The remedy removes the bare id ("decision Q-009"), the only per-row differentiator, so three decisions of one plan show one title and one "Decide" button, which the spec names as the defect. The lane asserted the repeated plan title as the pass criterion. The wire field for a decision title is the engine's to add.
- **L1-2 (minor, checked):** D7's test on a component-style separator duplicates the global `.list-row` rule by design.
- **L1-3 (minor, checked):** `components-tags.adoc` reverses "the reason comes first" to the state last before the menu, and the SVG with it: a design-rule reversal not decided as such; it needs a decision record.
- **L1-4 (info, checked):** D3 says wrap at 1024 px and wider; the lane wraps from 768 px: a superset.

### Layer 2 — Implemented

- **L2-1 (minor, checked):** the `overdue` and `integrity_pause` arms of `attentionActKeyOf` (`attention.ts:314`) are unreachable from the wire: `kindOf` (`:142`) maps a wire `overdue` to `other`; the InboxView test reaches the arm through a cast.
- **L2-2 (minor, checked):** the eight D7 tests pin the component's duplicate declaration; removing only that line would leave the visible separator unchanged.
- **L2-3 (minor, checked):** "keeps the primary delete label whole" asserts the catalogue text and the absence of "…" only; `Button.svelte` is `nowrap` and `.actions-right` has no wrap rule (L3-5); no German pin for the changed key.
- **L2-4, L2-5 (minor, checked):** VA-25's dot test skips a row without `fixed`, equality is exact to 0.1 px; VA-29 accepts a wrapped bar when `lineOverflow <= 1` and `cueStyle.visibility !== ''` is always true. Neither has a timer wait.
- **L2-6 (info):** mutation and red-run outputs are git-ignored; by reading, each named test can fail for its stated removal. Test-first is borne by git for D1-D5 (`4d813d8e`, `20be396f`, `27238b26`, `a870a033`, `0287b2e3` hold tests only and precede their fixes).

### Layer 3 — Correct

- **L3-1 (major, checked in CSS, re-read; render not observed) — an open row menu can be covered by the rows after it.** `RowLink.svelte:80-82`: `.row-link` is `position: relative` with `container-type: inline-size` (the base had `position: relative` only). `container-type: inline-size` applies layout containment, which makes the row a stacking context; the row menu of `ActMenu.svelte:265-268` is `position: absolute`, `z-index: var(--layer-menu)`, below its trigger, inside `.row-link__acts`, so it stacks inside its own row, and a later row (also a stacking context) paints over it. The only lift rule is `.row-link:has(a:focus-visible)` (`:107`). The lane's Playwright cases measure the trigger's right edge and never open a menu of a row that is not the last. `RowLink` is used by every list of the app.
- **L3-2 (minor, checked):** `EpicIntentPanel.svelte:306-312` draws two rules about 8 px apart at the end of a plan.
- **L3-3, L3-4, L3-5, L3-9 (minor, render not shown by reading):** content about 4 px above the centre of a 40 px row; the 220-320 px project column lost its one-line rules and no minimum title width is set; the cleanup primary "Delete 1 plan · 1 log · 1 unenrolled project" is `nowrap` at 390 px; the first step indicator is flush with the bar.
- **L3-6 (minor, checked):** two unkeyed `{#each}` in moved code (`ProjectOnboardingView.svelte:673`, `:938`).
- **L3-7, L3-8 (minor, checked):** the step line shows no done/waiting word to sighted users while a screen reader hears "waiting" per pending step; the inbox act buttons share accessible names ("Decide" ×n) with no row context.
- **L3-10 (info, checked):** the step line's 4 px `overflow-clip-margin` equals `--focus-ring`; no clipped ring found.

### Conformance to the Project's Own Rules

| Rule | Verdict | Evidence |
|------|---------|----------|
| No `innerHTML`/`{@html}`; no timer wait; ES modules; no new dependency | conforms | none in the diff; only `test.setTimeout(120_000)` in e2e. |
| Web skills | conforms in new code | keyed `trailSteps`, listener removed in the `onMount` cleanup; two unkeyed each in moved code. |
| A test must be able to fail | mostly conforms | L2-1 (cast), L2-3 (text only), L2-5 (a tautology). |
| German rule set (du-imperative, Task = Aufgabe) | conforms | pins match the spec and the glossary. |
| Zero Sonar findings on new code | conforms | gate passed, 0 new issues, 0 hotspots, 100.0% new coverage, 0.0% duplication (SonarCloud comment of PR 882). |
| Reviews | conforms | 5 threads of 5 resolved; CodeRabbit reviewed `27a7925` and `da7ea81`, not the last head `fa27f160` (one review is the rule). |

## Minors kept here (no deliverable)

L1-2, L1-3 (needs a decision record), L1-4, L2-2 to L2-6, L3-2 to L3-10 except where a leftover below takes them; L2-3 and L3-5 (the cleanup primary label) stay: no staged plan declares `CleanupView.svelte` with room.

## Metrics and Anomalies

- `landing-check`: `complete: false` (`total_tokens`, `plugin_version` unknown; opencode, `deepseek-v4.1-flash/high`): the harness gap, a recurrence.
- Eight deliverables, eight reported done; 21 commits; the lane's disclosed exceptions are shell reads and local timeouts under load.

## Routing and Merge Behavior

- 15 checks succeeded, 5 skipped, 1 neutral; Sonar green; merged by the merge queue.

## Reconciliation Actions

- Row `PLAN-10`: `shipped`, `pr=882`, `landing=landings/PLAN-10.md`, `plan_marshall_plan_id=10-web-row-anatomy-and-composition`; the pair archived.
- **Leftovers placed (`corpus append-deliverable`, determinate):** **PLAN-6 D4** the open row menu is never covered by the rows after it (L3-1; no staged plan declares `RowLink.svelte`; PLAN-6 builds the marks that sit in those rows, and its edges are met); **PLAN-28 D5** decision rows of one plan can be told apart, and the act words of every wire kind are reached by a test of the wire (L1-1, L2-1; PLAN-28 declares `InboxView.svelte` and `client.ts`; the wire field for a title is the engine's to add and stays a question to the sibling repository). PLAN-28 waits for core's answer, so D5 waits with it.
- Not a plan item: L1-3 needs a decision record from the operator (the reason-first rule of `components-tags.adoc` was reversed).

## Follow-Ups

- PLAN-6 and PLAN-14 are no longer held by PLAN-10; their admission is read in the emit step.
