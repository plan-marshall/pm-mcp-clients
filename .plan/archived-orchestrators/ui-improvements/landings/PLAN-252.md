# Landing Analysis: PLAN-252 — web-verification-residue-two (SHIPPED 3 of 6, PR #802 merged `e325288e`; D2, D3, D6 met, D1, D4, D5 partly)

epic: ui-improvements
workstream: WS-03
pr: #802 (merged 2026-12-10, `e325288e3314e2dfe15f3814ff5bffc00c297991`, head `82b30ee6`)

> Landing record of run 2 of `rb-252-web-verification-residue-two` (message `rb-252-web-verification-residue-two-002.md`, created 2026-12-10T09:24:22Z, harness opencode, `deepseek-v4.1-flash/high`, executor 0.1.2266). Run 1 STOPPED with the PR open (message `-001`); the operator continued the older instance, which finished D5 and D6, handled six CodeRabbit findings (five fixed in `82b30ee6`, one answered) and merged. Facts: `deliverables_done=3` (D2, D3, D6), `self-review:clear`, `unresolved_review_threads=0`, `sonar_open_new_issues=0` (read at `d9b45204`; the gate at `82b30ee6` is green, the issue count there is not shown), Sourcery out of quota to 2026-12-21. One read-only leaf read the merge diff (`e325288e~1..e325288e`) and ran the existing vocabulary lint; every claim below was checked against it, none taken from the message alone.

## Layer 1 — Specified

| Deliverable | Verdict | Evidence |
|---|---|---|
| D1 31 raw elements onto the vocabulary | partly: 31 → 24, `--error` still exits 1, target 0 not reached | `vocabulary-baseline.json` shrank by seven (Decision button 1, Epic `a` 1, PlanView button 2, Explorer select 2, Onboarding input 1); the lint, run by the leaf, reports 24 (ProcessDesigner 8, NavRail 4, PlanView 3, GapStrip 2, Explorer 2, Settings 2, BottomBar 1, CommandPalette 1, EpicView 1) |
| D2 refresh error, counted flag, `announceCarried` | met (D2.3 `not reproduced`, the allowed outcome) | `OverviewView.svelte:793` resets `detailRefreshError`; `refreshesInFlight` counter; three tests in `OverviewView.test.ts`, test commit `11750256` before fix `256e8b13`; `announceCarried = false` in `PlanView.svelte` |
| D3 480 px cap, tab title, unknown project | met except one clause | cap moved onto `:global(.field)`, `.radio-group`, `.credential-entry`, `.field-row`, `.form-footer` (`SettingsView.svelte:1786-1796`), `pageWidth.test.ts` two tests; `EpicDecompositionView` sets the title; the German half of the tab-title test is dropped (`layout.test.ts` has `en` only) |
| D4 thin tests | partly | `GitSourceIntakeModal` flushes replaced by `vi.waitFor(onCompleted)` (a real condition wait); the PlanView cross-project test asserts `work-item-core-plan` but no mutation was run for it; the message names no mutated line per test |
| D5 `-Pe2e`, evidence, finding, Sonar | partly | D5.3 met (`view-density-and-filtering.adoc:40`, checked against `DashboardPage` and `TriagePage`); six screenshots exist; `-Pe2e` 316 passed, 1 failed (`showroom.spec.js:92`), so the clause "passes" is not literally met; Sonar and `-Ppre-commit` were read or run at `d9b45204`, not at the merged head |
| D6 `work.long-list` state and case | met | additive state (221 lines added, none removed), `IntentScenarioTest` 43 → 44 with the id, `ScenarioStateContractTest` `work.` rule, `WorkListColumn` height bound and scroll, `work-list.spec.js` case with a mutation that fails it; `StandardScenariosTest` untouched (the PLAN-250 precedent) |

## Layer 2 — Implemented

The seven conversions are correct (sort and aspect `SelectField`, checkout `TextField`, tokens and change-size `Button`, notice dismiss, landing `ExternalLink`). The 24 left stand on sound reasons except two arguable ones: `SettingsView.svelte:1661` (`replace-kind`) has a plain visible label, so the stated reason "label-less inline variant" does not fit it; `ProjectExplorerView.svelte:1563` is sound only because the label wraps an origin chip and `TextField` has no `ariaLabel`. `tokens.test.ts` floor 24 → 23 is sound (the deleted `.change-size-link:focus-visible` rule was one of the counted rings; `Button`'s ring already counted and now draws it); the comment's arithmetic is muddled (cosmetic). The mock state has 30 plans (29 `long-plan-*` plus `fix-relay` last), `running_plans_count` 25, consistent. No Svelte 5 correctness bug, no `{@html}`, no timer wait.

## Layer 3 — Correct

| id | severity | anchor | consequence |
|---|---|---|---|
| D-1 | minor | `PlanView.test.ts` "does not carry an announcement…" | cannot fail (the message admits the reverted line still passes) and is not the spec's pending-read-then-switch scenario; the `announceCarried` defect stays unproven either way |
| D-2 | minor | `WorkListColumn.svelte:230-233` | a `MutationObserver` re-scrolls on any child, text or `aria-current` change: a user who scrolled away from the open row is pulled back on every live refresh; no unit test; an `$effect` keyed on the current id and rows is the idiomatic form (cleanup `observer.disconnect` is correct) |
| D-3 | minor | `WorkListColumn.svelte:328` | `max-block-size: calc(100vh - 4rem)` duplicates the hosts' `min-height: calc(100vh - 4rem)` (`EpicView.svelte:1377`, `PlanView.svelte:2688`, `OverviewView.svelte:1699`); drifts when the top bar changes |
| D-4 | minor | `ProjectExplorerView.svelte:~1552` | `SelectField ariaLabel={value.aspect}` overrides the surrounding `<label for>` whose text includes the origin chip: the accessible name loses the origin; the aspect id is a raw string |
| D-5 | minor | PlanView tokens and change-size buttons | mono font and brand-link look replaced by a 28 px ghost button; no screenshot comparison in the evidence |
| D-6 | minor | `layout.test.ts` | the German half of D3.2 is dropped; a German tab title has no test |
| D-7 | minor | landing message D5.4 | "Sonar 0 at `82b30ee6`" is shown at `d9b45204`; at the merged head the gate is green but issues and hotspots are not read; `-Ppre-commit` also ran at `d9b45204` |
| D-8 | process | landing message | no mutated line per D4 test (Landing-message-complete miss); the full `-Pe2e` was not re-run after the CodeRabbit fixes that changed `WorkListColumn`, `EpicDecompositionView` and the credential-entry cap |
| D-9 | minor | `doc/design/web-app/README.adoc` review-status section | still lists `navigation.adoc` as AGREED for "the column scrolling", which D6 now builds (the leaf cited `:507`; the line moved, re-read at the head) |

`showroom.spec.js:92` (the start entry's refinement chat, `chat-panel` absent): not plausibly caused by this diff (the chat files are not in it); NOT proven red on `main`; PLAN-75 reads it on `main` first.

## Routing

- D1's 24 elements need new component props (a content-free `Button` variant, icon-only, `TextField` `ariaLabel` and label-less inline, `ExternalLink` `testid`): an operator decision on the vocabulary, not a leaf fix. Open Defect 29.
- D-1 to D-9 (small web fixes, the test quality, the design line, the Sonar and e2e read at the merged head): PLAN-256, staged and emitted 2026-12-10.
- Merge rule honoured by the run: the operator accepted the partial in run 1 ("Continue with D5 and D6"); the merge followed the reviews handled and the green gate.

## Reconciliation actions

- Queue row PLAN-252 `shipped` (3 of 6 met), `pr` #802, landing recorded; message archived; `epic.md` Decisions entry; Open Defect 23 keep-line closed in favour of Open Defect 29.

## Follow-Ups

PLAN-256 (web residue three) staged and emitted; the vocabulary-extension decision for D1 goes to the operator.
