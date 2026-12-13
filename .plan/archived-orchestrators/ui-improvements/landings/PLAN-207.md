# Landing Analysis: PLAN-207 — The Hand-Built Modals on `Dialog`

epic: ui-improvements
workstream: WS-03
pr: #710 (merge commit `518f1586`)

> Landing record for PLAN-207 `web-modals-on-dialog`, a runbook-lane plan (sender `rb-207-web-modals-on-dialog`, message `…-001.md`, created 2026-12-04T06:02:23Z, `deliverables_done=3` of 4, harness `opencode`, model `deepseek-v4.1-flash/high`). Written after the message was checked against git, the PR commit list and the merged tree (the message is a lead, never a fact). A level-3 read-only leaf read the diff in three layers while the message was still being filed, so it did not read the message; the orchestrator read the message afterwards and reconciled the two (the leaf's findings are the diff's, the claims below are the message's).
> **The headline: the behaviour of all deliverables is in the merged tree; the lane's 3 of 4 is the D3 browser check, which it honestly grades "not met as written": six of the seven dialogs were checked in 8 configurations, the raise dialog exists only when an epic's scope is full and no mock scenario holds one, so it is covered by the unit test only. The one real process gap: the standing constraint "commit each red test before its fix" was not followed anywhere (every commit holds test and fix together, the four feature commits sit 22 seconds apart), so test-first is claimed from local logs and unproven. No defect above minor.**

## Deliverable Fidelity vs Spec

| Deliverable | Behaviour | Evidence order | Evidence |
|-------------|-----------|----------------|----------|
| D0a — focus return, footer guard | met | claimed test-first, test and fix in one commit (`9e55ba73`); unproven | the footer-less guard is gone from `Dialog.svelte` (`afterUpdate` runs for footer dialogs), a `MutationObserver` takes the focus back when a stage replaces a footer act; `ProcessDesigner.svelte` returns focus to the remove opener with the units heading only as the fallback; Retry shows `loading={isPlacing \|\| isComparing}` and drops the stale failure; `Dialog.test.ts` footer-swap, `ProcessDesigner.test.ts` three tests |
| D0b — test fixes | met | mutation-after, as the spec allows | the overflow test sets `scroll` first and asserts it comes back; the menu test checks both directions of the menu guard; the Findings Tab-wrap test asserts `defaultPrevented` |
| D1a — intake and git-source panels | met | one commit (`764f0757`) | `GitSourceIntakeModal` on `Dialog` with `Tabs` (tabId/panelId, arrow keys), `testid` kept; `LocalChangesDiffPreview` signed counts, Capture `Button` with `disabledReason`; `PrAdoptPanel` reasons for Observe and Adopt; three `tokens.test.ts` allowlist rows removed |
| D1b — `LessonSourceModal` deleted | met | none (as specified) | four files deleted, the `+layout.svelte` mount removed, no reference left; the operator's 2026-11-29 amendment confirmed the deletion |
| D2 — plan settings | met | one commit (`a0292089`) | `PlanSettingsModal` is a `Dialog` (`size="wide"`), its own z-index, 48rem and 90vh gone; Save has `disabledReason` and `loading`; a `WorkControlPanel.test.ts` test covers Escape and focus returning to the overflow trigger |
| D3 — work dialogs | met | one commit (`11e253a8`) | pause, raise, overlap and archive are `Dialog`s with `control-dialog-<name>` ids; end is a `ConfirmDialog` with `confirmDisabledReason`; the inline box, trap, window Escape and `aria-modal` are removed; `components.adoc:233` and `:312` match; the e2e specs follow the new ids |
| D3 browser check | PARTLY | mutation-after | six of seven opens (intake, settings, pause, end, overlap, archive) passed focus-in, Tab contained, scroll locked, Escape closes, focus returns in en/de × light/dark × 1440×900 and 390×844; the matrix and 13 screenshots sit under `.plan/temp/playwright-mcp/`; the raise dialog could not be opened (no mock scenario holds a full scope) |

## Three-Layer Analysis

### Layer 1 — Specified
Behaviour 4 of 4; the browser Done-when of D3 not met for the raise dialog, as the lane says. The lane's 3/4 stays as its own record.

### Layer 2 — Implemented
- The surface matches the Expected Surface; extras: the two `Dialog` fixtures, `GitSourceIntakeFixture`, `ProcessDesigner.test.ts`, the `control` and `git_sources` message packs in en and de. Scope extension: the `Dialog.svelte` radio-group Tab fix (`8da5e480`, a CodeRabbit finding on the pause radios) goes beyond "focus and footer behaviour D0a names" and is justified (pause now sits inside `Dialog`).
- Nothing weakened: `toBeDisabled` became `aria-disabled` in two tests (equivalent, `Button` with a reason is aria-disabled); two Dialog Escape tests were merged into one with an `if (queryByRole('menu') === null)` branch (nit); `end-consequences` is found by the `.dialog__consequences` class; the `tokens.test.ts` allowlist shrank by 3 rows, none added.
- Web rules: no `innerHTML`, `outerHTML`, `{@html}`, `waitForTimeout` or `setTimeout`; no `.skip`, `NOSONAR` or `eslint-disable`. `hideBar`, `runAct`, `onChat` and the chat block are untouched; `workspace.spec.js` still covers the headless pause, Escape and focus return.
- The merge commit ends `Co-authored-by: plan-marshall <noreply@cuioss.de>` (plus the author); no generator footer. All checks green (20 checks, SonarCloud, `build / gate`); four CodeRabbit threads resolved; E2E 303 passed at `c69afbfe`.

### Layer 3 — Correct
- L3-1 (MAJOR, process): "commit each red test before its fix" was not followed: all feature and review-fix commits (for example `8da5e480`) bundle test and fix, the four feature commits are 22 seconds apart (21:51:45 to 21:52:07), so they were split from one tree afterwards; the PR was squash-merged, so even that order is gone from `main`. Test-first is claimed from local logs the leaf cannot see; judged "claimed, unproven". The same class as PLAN-192 and PLAN-216 (a framework matter) but here the lane itself did not commit red first.
- L3-2 (minor): `9e55ba73` deletes `LessonSourceModal.svelte` and `lessonSource.ts` while `+layout.svelte` still imports them until `764f0757`: that commit cannot build; harmless after the squash (the lane's residue names it: `git rm` staged the deletion into the D0 commit).
- L3-3 (minor): the merged `Dialog` has no backdrop click close (consistent with the design, no regression). L3-4 (minor): a popover or menu outside the box (a portal) holding focus under a dialog would have the `MutationObserver` and `afterUpdate` pull the focus back into the box; nested `Dialog`s are safe (only the top panel acts); no current case.
- L3-5 (minor): in `GitSourceIntakeModal` an adopt or capture completing after an Escape sets `done` after `reset()`, so the next open shows the stale "adopted" panel (an edge case, not new). L3-6 (minor): the archive dialog body shows a bare "…" when the check read failed; the reason is only on the confirm button's description.
- L3-7 (nit): the JSDoc "The installed-units heading…" in `ProcessDesigner.svelte` (about `:159`) is orphaned above `placeTitle`; L3-8 (nit): `Dialog.test.ts` has a missing blank line before "wraps Shift-Tab" and a stray one before `});`.
- Checked and sound: the end `ConfirmDialog` stays destructive (danger, reason required and shown); focus return after a confirm follows `focusAfterBusy`; stacking uses `--layer-dialog` and opening order (Findings over archive); the radio Tab-wrap fix is correct.

### Conformance to the Project's Own Rules
- The message's own claims (the Sonar count 0, the skills-added line, the `modern-web-guidance` `dialog` and `tabs` retrievals with no guide-directed change, the `-Ppre-commit` job ids) were read from the message, not verified. `guard: none` on this harness.

## Declaration Currency

- `epic.md` (`:254`, `:309`, `:357`, `:1391-93`) and the `history.md` PLAN-53 residue entry: `LessonSourceModal` is closed. PLAN-226 (`:219`, `:262`) names the three removed allowlist rows. PLAN-72 (`:13`, `:173`, `:180-184`, `:226`) lists 207 as a gate and overlap; its `PlanSettingsModal:396,407` borders moved (the file was rewritten). PLAN-218 (landed). PLAN-236 (`:110`) and PLAN-140 (`:291`, `:325`) carry 207 overlaps (closed). PLAN-137, 193 and 236 use `WorkControlPanel` anchors that moved by about 200 lines. PLAN-41 (`:15`) lists 207 as a predecessor (met). PLAN-210 (landed) said 207 adds "one prop line" to `ProcessDesigner`: the merge changed about 4 hunks and removed `returnFocusElement`. PLAN-85: the `+layout.svelte` anchors moved by −9 lines.

## Metrics and Anomalies

- `sonar_open_new_issues=0`, quality gate ok (the message); `total_tokens` unknown.

## Routing and Merge Behavior

Merged through the queue as #710 at `518f1586`, before #711.

## Reconciliation Actions

- [x] queue `PLAN-207` → shipped, row stamped (`pr` 710, `landing`, `plan_marshall_plan_id`)
- [x] Open Defects in `epic.md`: L3-1 to L3-8 and the raise-dialog evidence gap
- [x] inbox message archived, then `archive-plan`

## Follow-Ups

Operator's word needed (nothing staged): a mock scenario with a full epic scope so the raise dialog can be checked in the browser (a mock deliverable; fits PLAN-236's mock part or its own); the optional cleanups L3-5 to L3-8; the process point that test-first order was lost in the commit split (a runbook-lane matter).
