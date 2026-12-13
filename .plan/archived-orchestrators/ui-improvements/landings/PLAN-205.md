# Landing Analysis: PLAN-205 — The Focus Stays Visible in Forced Colours

epic: ui-improvements
workstream: WS-02
pr: #659 (merge commit `33b6c15e1f48a2c9df416355ed2f5077809e9f48`, first parent `a848f7b1`)

> Landing record for PLAN-205 `web-focus-ring-forced-colours`, a runbook-lane plan (sender
> `rb-205-web-focus-ring-forced-colours`, message `rb-205-web-focus-ring-forced-colours-001.md`, created
> 2026-12-01T03:33:34Z). Written after the message was checked against git, the CI abstraction and the merged
> tree (the message is a lead, never a fact). 31 files, +404/−136.

## Deliverable Fidelity vs Spec

| Deliverable (spec) | Verdict | Evidence |
|--------------------|---------|----------|
| D1 — every ring keeps a transparent outline; button-like controls ring on `:focus-visible`; the test gap closed | shipped-as-specified | All 16 listed rules read `outline: 2px solid transparent` (`base.css:84`, `Button.svelte:134`, `IconButton.svelte:110`, `Toggle.svelte:108`, `SegmentedControl.svelte:140`, `Dialog.svelte:253`, `PlanView.svelte:2446`, `SettingsView.svelte:1756`, and the rest). Orchestrator sweep of the merged tree: no `outline: none`, `outline: 0` or `outline-style: none` is left in any non-test `.svelte` or `.css` under `pm-web-app/src`. The four controls ring on `:focus-visible` (`Button.svelte:133`, `IconButton.svelte:109`, `Toggle.svelte:107`, `SegmentedControl.svelte:139`). The scan derives its population from the source (`tokens.test.ts:917-942`) with a floor of 25 (`:951`). `Field.test.ts:119-121` refuses a removed outline beside the ring. |
| D1 — vocabulary baseline shrinks with `--write-baseline` | shipped-modified | The baseline was shrunk by hand (the lane says so); `vocabulary-baseline.json` holds no `outline: none` key at the merged tree and the ratchet test fails on stale as well as excess entries. The result equals what the tool would write. |
| D2 — theme radios, the designer editor, the act menu | shipped-as-specified | `BottomBar.svelte:387-392` (one rule serves both radio sets, markup `:212-227` and `:255-269`); `NavRail.svelte:514-517`; `ProcessDesigner.svelte:1904-1907` (`outline-offset: -2px`, inside the `overflow: hidden` wrapper `:1849-1855`); `ActMenu.svelte:305-309` is the one ring rule, the duplicated `.row-menu__*` bodies are gone, the hover is `:hover:not([aria-disabled='true'])` (`:299`); `row-menu__list` and `row-menu__list--above` stay on the markup (`:186`, `:188`) for `RowMenu.test.ts`, `row-menu__item` is removed. `ActMenu.test.ts:30-36` asserts the first entry holds the focus. |
| D3 — `Icon` in forced colours, and the browser check | shipped-as-specified (the browser check on the lane's word) | `Icon.svelte:54-60` carries `@media (forced-colors: active) { .ui-icon { forced-color-adjust: none } }`, pinned by `tokens.test.ts` (forced-colours section). The Playwright run (8 combinations, 72 PNGs, a before/after by page-level mutation) is the lane's evidence under `.plan/temp/playwright-mcp/`, not committed and not re-read here. |
| D0 (a) — a stale settings revision after a withdrawal | shipped-modified | The spec asked for a refresh; the code adopts the revision conditionally (`adoptReadRevision`, `SettingsView.svelte:722-729`, with `sameDurations` `:705-715`), called at `:781`, `:850`, `:974`, `:1008`. It compares only `documents_mode` and `cleanup_durations`. It came from a CodeRabbit finding (it would otherwise mask another client's newer record). Two tests pin the withdrawal site and the "another client moved it" site. |
| D0 (b) — a hover that ignores `aria-disabled` | shipped-as-specified | `ActMenu.svelte:299`; `ActMenu.test.ts:535-540`. |
| D0 (c) F4 — the spinner test | shipped-as-specified, no failing evidence | `PlanChanges.test.ts` (new test). The behaviour was already on `main` (PLAN-164), so a fail-first was impossible; by reading, removing the `request === fileRequest` guard (`PlanChanges.svelte:318-321`) makes it fail. |
| D0 (c) F5 — the `outputSafety` header | shipped-as-specified | `outputSafety.ts:1-17`, doc only. |
| D0 (c) F6 — the selected row's ground | shipped-as-specified, guard only | `tokens.test.ts:225` (`TINT_GROUNDS`, `DOT_PAIRS`). Redundant while the exact colour pin in `COLOUR_TOKENS` stands; it adds protection only if that pin is loosened. No failing evidence. |

## Three-Layer Analysis

- **Dispatch:** one read-only leaf (`execution-context-level-3`) for the reading of the merged diff, because the landing is 31 files and the depth is the reason the dispatch rule exists; the leaf wrote nothing. Its runtime denied Grep and Glob, so it could not sweep; the orchestrator closed that gap with one read-only grep (below).
- **Verdict:** layer 1 clean; layer 2 findings — 3 minor; layer 3 findings — 4 minor, 6 not shown by reading.
- **Re-read by the orchestrator** (each recorded as `checked`): the source sweep for removed outlines, forced-colours blocks and `mask-image` users; `WorkflowIcon.svelte:28-44`; `ActMenu.svelte:297-314`; `SettingsView.svelte:700-729`; `CI` and review state (below). The ring scan, the `fieldContract.ts` regexes, the `SettingsView` call sites, the designer and radio rules, and the test bodies stand as the leaf's reading.

### Layer 1 — Specified

| Finding | Claim | Verdict | Polarity | Evidence (file:line) |
|---------|-------|---------|----------|----------------------|
| L1-1 | Every rule that draws `--focus-ring` keeps a transparent outline and none removes it | checked | confirms | the sweep: zero `outline: none` / `0` / `outline-style: none` in non-test source; `tokens.test.ts:944-962` |
| L1-2 | Button-like controls ring on `:focus-visible` only | checked (leaf) | confirms | `Button.svelte:133`, `IconButton.svelte:109`, `Toggle.svelte:107`, `SegmentedControl.svelte:139`; scan `tokens.test.ts:964-984` |
| L1-3 | `Icon` keeps `currentColor` under forced colours | checked (leaf) | confirms | `Icon.svelte:54-60`; the host keeps forced-colour adjustment, so the mask follows its system colour |
| L1-4 | The act menu ring is not clipped (spec HYPOTHESIS: its 4 px padding equals the ring's reach) | checked (leaf) | confirms, with no slack | `tokens.css:129` reach 4 px; `ActMenu.svelte:265` padding `--space-1` = 4 px at a 16 px root |

**Layer 1 verdict:** clean. Two modifications (D0 a: conditional adoption; baseline by hand) and two deliverables without failing evidence (D0 c F4, F6) are recorded above, not defects of the code.

### Layer 2 — Implemented

| Deliverable | Code trace | Test that can fail | Unexplained file / unborne claim | Verdict |
|-------------|------------|--------------------|---------------------------------|---------|
| D1 | the 16 rules, `tokens.test.ts:917-984` | scan, `Field.test.ts:119-121`, `Toggle.test.ts`, `SegmentedControl.test.ts`: each fails on a revert by reading | none | checked |
| D2 | `BottomBar`, `NavRail`, `ProcessDesigner`, `ActMenu` | `tokens.test.ts` forced-colours section, `ActMenu.test.ts:516-541`, `RowMenu.test.ts:273-304` fail on a revert by reading | none | checked |
| D3 | `Icon.svelte:54-60` | `tokens.test.ts` forced-colours section (`blockOf`) | the browser result is the lane's | checked (browser: lane's word) |
| D0 | `SettingsView.svelte:700-729`, `ActMenu.svelte:299`, `outputSafety.ts`, `PlanChanges.test.ts`, `tokens.test.ts:225` | see L2-1, L2-2 | `adoptReadRevision` and `sameDurations` are not in the spec (they came from a review finding) | checked |

- **L2-1 (minor).** `adoptReadRevision` is untested at three of its four call sites: the stored-credential site (`SettingsView.svelte:1008`), the documents site and the cleanup site. The two tests pin the withdrawal site and the "another client moved it" case; reverting any of the other three leaves both green.
- **L2-2 (minor).** The F4 test flushes the superseded read with `await Promise.resolve(); await tick()` (microtasks, not a timer). If the continuation needs more hops the test could pass without exercising the guard. Marginal; not shown to occur.
- **L2-3 (info).** The ring scan's floor is exactly 25 (17 plus the six fields, the rail rule and the More-sheet rule), so deleting a ring rule needs a floor edit. Brittle but safe. The PR body says the floor is 17; the code and the landing say 25 (leaf's reading).
- No timer wait, no `innerHTML`, no `.adoc` read in the changed test code.

**Layer 2 verdict:** findings — 3 (L2-1, L2-2 minor; L2-3 information)

### Layer 3 — Correct

| Defect | File:line | Triggering input | Effect | Severity |
|--------|-----------|------------------|--------|----------|
| L3-1 | `WorkflowIcon.svelte:29-44` (not changed) | forced colours active, a workflow icon alone | Same class as UA-023: `background-color: currentColor` behind a `mask-image`, no `forced-colors` block, so the glyph is lost. `Icon.svelte` and `BrandMark.svelte` are the only components with a block, and `WorkflowIcon` is the only other `mask-image` user (sweep). Not named by the spec, not in the lane's residue. | minor |
| L3-2 | `ActMenu.svelte:305-309` with `:311-314` | a disabled entry takes keyboard focus (arrows reach disabled entries) | `.act-menu__item--disabled { opacity: 0.5 }` dims the whole element, ring included; the leaf puts the brand ring near 2.2:1, below the 3:1 of `components.adoc:192` (a figure by reading, not measured here). The `RowMenu` contrast test ignores opacity. It predates the plan (ring on `:focus` plus the same opacity), so it is not a regression. | minor |
| L3-3 | `tokens.test.ts:917-942`, `fieldContract.ts:7,13` | a future ring rule spelled through a form the scan misses: no literal `var(--focus-ring)`, `outline: none !important`, `outline-style: none`, `outline: 0 none`, a second `<style>` block, or `.x:focus { outline: none }` with no ring inside `lib/components` (the vocabulary lint skips that directory) | A regression of the same defect would pass the guard. None exists today (sweep). The lane records the last case as residue. | minor (guard gap) |
| L3-4 | `ActMenu.svelte:186-188` | — | `row-menu__list` and `row-menu__list--above` stay on the markup with no CSS, kept only for the placement mock of `RowMenu.test.ts`; the spec allowed it and the PR lists them. | minor (smell) |

**Layer 3 not shown by reading:** the act-menu ring on the first or last entry when the list is scrolled (zero slack, `ActMenu.svelte:264`); a bottom outline of the designer textarea clipped by `height: 100%`; a hovered neighbour (`:299-301`) overpainting a focused entry's ring; `RowLink`'s `:has(a:focus-visible)` outline plus the nested link's transparent outline doubling the mark in forced colours (`RowLink.svelte:94-99`, `Link.svelte:152-155`); any consumer other than `RowMenu.test.ts` selecting `row-menu__list*`; whether the runtime normalises `cleanup_durations` after a save made with `readDurations` undefined, which would leave `sameDurations` false and a spurious 409 (`saveCleanup`, `SettingsView.svelte:828-838`).

**Layer 3 verdict:** findings — 4 (L3-1 .. L3-4, all minor), not shown by reading — 6. **Reported to the operator in the same turn; not fixed inline; a fix-plan spec only on the operator's word.**

### Conformance to the Project's Own Rules

| Rule source | Rule | Verdict | Evidence |
|-------------|------|---------|----------|
| CLAUDE.md Web Standards | no timer wait in a test | conforms | microtask flushes and `waitFor` only |
| CLAUDE.md Web Standards | no `innerHTML`, no `{@html}` | conforms | the changed lines are CSS, a class attribute and plain functions |
| CLAUDE.md Web Standards | flat ESLint config, ES modules | n/a | no change |
| CLAUDE.md | no new dependency, no new token | conforms | `--focus-ring` stays the box-shadow of `tokens.css:129` |
| spec Standing Constraints | load `svelte-core-bestpractices` and `modern-web-guidance` before the first `.svelte` / CSS change; name the guides in the landing | **deviates** | the lane states it never loaded either and names no guide id (message §2, §7). By reading, no Svelte-5 practice is visibly broken in the new lines (`ActMenu.svelte` and `SettingsView.svelte` are legacy-syntax files and the new lines follow them; `Icon.svelte` is runes and gains only CSS). A skill review could still flag the surrounding code, which was not read. |
| spec Standing Constraints | `--write-baseline` for the baseline | deviates (minor) | shrunk by hand; same result (see D1) |
| spec Standing Constraints | the build commands as written | deviates (minor) | run through the build seam with `-D` properties in place of the env prefix; the lane says so |

## Declaration Currency

`corpus declaration-currency` (footprint base `a848f7b1`, 31 paths) against the 42 other staged specs: 15 name a file this plan changed and are flagged `collision: true`:

- PLAN-209 (`BottomBar.svelte`, `NavRail.svelte`, `PlanView.svelte`), PLAN-211 (5 files: `Button.svelte`, `PlanChanges.svelte`, `Toggle.svelte`, `Toggle.test.ts`, `SettingsView.svelte`), PLAN-226 (4: `SegmentedControl.svelte`, `PlanView.svelte`, `base.css`, `tokens.test.ts`), PLAN-192, PLAN-207, PLAN-208, PLAN-210, PLAN-214, PLAN-218, PLAN-221, PLAN-223, PLAN-227, PLAN-85.
- PLAN-72 (30 files) and PLAN-73 (23) are parked and cover the same ground (the ring, the vocabulary baseline); an unparking decision should read this first.
- Reported, never promoted to blocking: each of these specs' line numbers and `outline: none` claims are stale against `33b6c15e` and are re-grounded at the next `next` emission, not before.

## Metrics and Anomalies

- Tokens: `unknown` (the harness `opencode`, `deepseek-v4.1-flash/high`, measured none); recorded as unobserved, not zero. `plugin_version` is `unknown` for the same reason. `inbox landing-check` → `complete: false`, `missing_keys` = `total_tokens`, `plugin_version`; the surface delta is `unmeasured` (`declared_not_supplied`).
- Duration: not stated beyond CI (`ci checks status`: `build (25)` 942 s, `build (27)` 881 s, `sonar-build` 1406 s). 22 routed builds (`daemon_longpoll`), 1 `in_process_fallback` (a launch-fault retry).
- Anomalies: the build daemon held both machine slots on other projects for about an hour at the start (the lane asked the operator twice; the operator answered in free text); a CodeRabbit rate limit (triggered 00:02Z, refused; re-triggered 02:00Z, reviewed `51c794c7` at 02:07Z); Sourcery refused on quota (optional); one `chat/store.test.ts` flake under a mutation run (outside this plan, green elsewhere — and PLAN-202 reworked that file in #658); a detached base tree for a "before" arm whose executor was absent (removed clean); a guard-less harness (`guard: none on this harness (unenforced)`).

## Routing and Merge Behavior

- Review: `runbook_lane review-gate --pr-number 659` re-read now: 0 unresolved threads, 0 review-body findings, `merge_allowed: true`, `all_handled`. CodeRabbit (required) reviewed `51c794c7`; the head merged was `5453e29d`, which changed the settings guard and the designer rule after that review (the lane's standing-authorization argument; the later commit applied the review's own two findings). Three CodeRabbit findings: two fixed, one declined with a reason (`Field.test.ts` population skips `RadioGroup`/`CheckGroup`/`Compose`, which declare no `outline`).
- CI/merge: `ci pr view`: merged, merge commit `33b6c15e`. `ci checks status`: 20 checks, overall success.
- Sonar: the landing says `sonar_open_new_issues=0`, `quality_gate_status=ok`. The SonarCloud check on the PR reads success. The PR-scoped open count was not read separately; the `0` is corroborated by the gate, as for PLAN-220. On main the three standing keys remain open (D-64), none new.
- Surface collisions: none in flight (the declared surface is 28 paths, the realized footprint 31; the three additions are `SettingsView.test.ts`, `outputSafety.ts` and `PlanChanges.test.ts`, the D0 amendment's files).
- Completeness: `complete: false` (above), an Open Defect; reconciled as far as its facts go.

## Reconciliation Actions

- [x] row `status` → `shipped` — `orchestrator queue --transition PLAN-205 --status shipped`
- [x] row `pr` stamped — `659`
- [x] row `landing` stamped — `landings/PLAN-205.md`
- [x] row `plan_marshall_plan_id` stamped — `rb-205-web-focus-ring-forced-colours`
- [x] epic.md narrative reconciled: the new Open Defects (L3-1, L3-2, the skills not loaded)
- [x] resume anchor updated in `resume_anchor.md`
- [x] `queue-view.md` regenerated
- [x] the message archived, then the pair archived with `archive-plan` (last)

## Follow-Ups

- L3-1 (`WorkflowIcon` in forced colours) and L3-2 (the disabled act-menu entry's ring at half opacity) are recorded as Open Defects and reported; a small fix plan only on the operator's word. L3-1 is a one-block change of one file and is the natural companion of PLAN-211 (motion and breakpoints) or a trivial lane plan of its own.
- The two operator-named global skills were not applied by this lane. The staged specs carry the constraint; the lane's harness ignored it. How to enforce it (a probe at lane start, or a landing-check key) is the operator's decision; until then each landing of a web plan states whether the skills were applied.
- Re-ground the 15 flagged specs at their emission (declaration currency above); PLAN-223 and PLAN-227 carry the vocabulary baseline and `tokens.test.ts`, which this plan rewrote.
- PLAN-72 and PLAN-73 (parked) overlap this plan's footprint heavily; read this report before unparking either.
