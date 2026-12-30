# Landing Analysis: PLAN-2 — Web keyboard shortcuts

epic: ui-improvements-2
workstream: WS-03
pr: #914 (merge commit `eaa8b241`, 58 files, +3932 −391), merged 2026-12-21T22:14:48Z through the merge queue

> Landing record for one shipped plan, analysed 2026-12-22 on the operator's word ("analyze, land and emit"), from the inbox message `rb-2-web-keyboard-shortcuts-001` (kind `landing`; a lead, checked below against git and the merged code) and one read-only three-layer leaf (specified / implemented / correct). The orchestrator re-read the load-bearing points at `eaa8b241` (marked CHECKED); everything else is leaf-only or a hypothesis.

## Deliverable Fidelity vs Spec

The lane counts 8 of 8 deliverables met. D1, D2, D6, D7 and D8 hold with small flaws; D3, D4 and D5 are met in code but not in the test the spec asked for.

| Deliverable (spec) | Verdict | Evidence |
|--------------------|---------|----------|
| D1 — the keyboard design (`keyboard.adoc`, README, `navigation.adoc`) | met, one wrong row | the table, the reasons and the terminal column are present (leaf); the `c` row says "Create item (add plan / add epic)" (`keyboard.adoc:203-208`, CHECKED) while the code starts project onboarding (`ProjectExplorerView.svelte:973-981`, CHECKED); the reserved table omits `Alt+←/→`, which `shortcuts.ts:111-112` reserves (leaf) |
| D2 — the scoped registry and its tests | met | `shortcuts.ts` (870 lines): text-field and Alt-only guards (`:491-501`), reserved set (`:83-163`), `isComposing` dropped (`:709`), AltGr refused (`:508`) (leaf); the registry tests use literal expectations and go red without the guards (leaf); two weak spots: "Escape cancels a sequence" passes without its line (any other key already clears the pending state, `:612`) and nothing tests IME composition |
| D3 — move the keys, VA-48 / 49 / 50 | partly | the sweep matches the code (leaf); real tests exist for `g n`, `/` against the palette, the skip link, VA-49 and `[`/`]`/`Ctrl+Arrows`; the "one registry test per moved key that runs its act" is not delivered for ObjectPage, WizardPage, GapStrip, PlanView or the designer's `Alt+O` (leaf); the VA-49 test's first case has an `h1` already in the document (leaf) |
| D4 — help dialog, hints, palette entry, browser-local setting | met, weak test | `preferences.ts` applied at start (`+layout.svelte:23`) (leaf); `ShortcutHelp.test.ts` registers three bindings and checks only containment, no equality and no absence of extras (leaf) |
| D5 — the core acts | code met, test NOT met | bindings exist: `g 1-8`, `c`, `Mod+Enter`, digits, `Alt+PageUp/PageDown` (leaf, the `c` binding CHECKED); `coreShortcuts.test.ts:29-147` is a registry self-test with `vi.fn()` handlers (CHECKED: it registers its own `lens.create`); outside it and `shortcuts.test.ts`, `Alt+PageUp/PageDown` appears in no test (CHECKED by `git grep` over the unit tests and the e2e), and no test presses `c` on the explorer |
| D6 — the e2e workday path | met | `keyboard.spec.js` covers the skip link, `?` then one Escape, and search, `g 3`, `/`, `c`, `g 8`, `Control+Enter`, `g 1`, palette (leaf); the Escape test focuses the close button first and the final `h1` check cannot tell the opened object from another `h1`; no `[`/`]`, `Alt+Page*`, digit or `Alt+O` step |
| D7 — chip ring, `Chip` order, TopBar and routeTitles tests | met, one test loose | `TopBar.svelte:235-240` has `padding: var(--space-1)` and `overflow: visible` (leaf); the "does not clip" test also passes for `overflow: hidden` plus padding, and the chip may no longer truncate at 390 px (leaf-only) |
| D8 — `Tabs` ring room, resize scroll, `ActionBar` host-scoped restore | met | `scroll-padding-inline` added, resize observer and `scrollActiveTabHorizontally`, `host?.querySelector` (leaf); the resize and two-bars tests can fail (leaf) |

## Checks the orchestrator ran

- PR #914 MERGED at `eaa8b241`; 20 review threads, 0 unresolved (GraphQL).
- Main's workflows at `eaa8b241` all green: Maven Build, Integration Tests, Native Image, Theme Readability Audit, Scorecard.
- Sonar: the lane reports 0 open new-code issues, gate OK, 88.0 % coverage and 0.0 % duplication at its last head; the connector is down, so this was not re-read. Counted as lane-reported.
- CodeRabbit reviewed `3805e5a4` (17 inline threads and one architecture finding, all handled in `2e8c3108`) and `2f463ceb` (3 threads, handled in `2d12b5d6`); Sourcery refused (3,518 changed lines over its 2,500 limit).

## Findings (the orchestrator re-read marked; the rest leaf-only or hypothesis)

Blockers: none. One major:

1. **D3 and D5's "one test per binding that runs its act" is not met, and the lane's residue claim is false in part (re-read).** `coreShortcuts.test.ts` tests the registry with its own bindings, so it stays green if `c`, `Mod+Enter`, `Alt+PageUp/PageDown` or the digit keys are deleted from the views. The lane says the missing per-key tests are "covered end-to-end by `keyboard.spec.js`"; that holds for `c`, `g`, `/`, `Mod+Enter` and `?`, and is false for `Alt+PageUp/PageDown` on Overview and Reports, the digits, `[`/`]`/`Ctrl+Arrows` and `Alt+O`. Cost: about six to eight small key-down tests in `ProjectExplorerView`, `OverviewView`, `ReportsView`, `SettingsView`, `ObjectPage` and the designer. Place `c` and `Alt+PageUp/PageDown` first.

Minors (leaf unless marked):

1. `keyboard.adoc` `c` row names the wrong act (CHECKED).
2. The squash commit message itself says `Alt+ArrowLeft/Right` in the summary and the D5 bullet; code, tests and `keyboard.adoc` say `Alt+PageUp/PageDown`. It cannot be amended on `main`; one line in a later commit or doc fixes the record.
3. The `accessibility` guide was not read by the lane; no regression was found on the leaf's read (skip link first, description order, ring room).
4. The VA-49 same-route edge is real: `findViewHeading` falls back to any `h1` (`CommandPalette.svelte:236-247`), and the e2e check cannot tell.
5. The `TopBar` test is non-discriminating and the `overflow: visible` truncation at 390 px is unverified.
6. The shortcut-hint code is copied into `Button`, `Link`, `NavLink` and `RadioGroup`; `shortcutDisplayFor` is unused; `isAltOKey` in `FlowRail.svelte:82` is dead.
7. The `c` binding has no `when` guard and no `element`: it fires anywhere in the explorer view, not only on the list.
8. A `GapStrip` popover or an `ActMenu` makes a `dialog`-scope entry active and so suppresses `Mod+K` and `?` while it is open.
9. `components.adoc:158` lacks the `shortcut` prop of `Button` and the `Link`, `RadioGroup` and `ShortcutHelp` entries; `doc/claude_review/ux/proposals.adoc:279-281` (`UX-P-06`) still says `open` although the digits are built (the `c` and `l` of that proposal are not).
10. The rail's `g n` has no visible hint (a sequence yields no `aria-keyshortcuts`).
11. `ProcessDesigner.test.ts [append]` named by the spec is unchanged.

Hypotheses (leaf, not re-read): two mounted `TriagePage`, `ObjectPage` or `WizardPage` instances register the same binding id and `ShortcutHelp.svelte:89` keys its `each` by id, which throws in Svelte dev mode; on an AZERTY layout the digit needs Shift and `modifiersMatch` (`shortcuts.ts:513-520`) rejects Shift for alphanumerics, so `g n` and `1-9` would not fire; the `printAboveIfOpen` and `stopAndJoin` tests may pass without their fix.

## Scope drift

- `pm-operator`: `PmConsole.java` +63 (`stopAndJoin`, `printAboveIfOpen`, `running` guards) and `ProjectsFullScreenTest` (`awaitScreen` over seven snapshot reads), both at the operator's request to fix two flaky tests of main's queue run (G16 item 2); the regression cover is thin (leaf).
- Web files no deliverable names: `NavLink.svelte`, `RadioGroup.svelte`, the views that carry the bindings, `BrowserSettingsView` and `MessageCatalogue.java` (`SUPPORTED_AREAS`); all needed by D4 and D5.

## What PLAN-32 now has to re-read

PLAN-2 is merged, so the overlap with running work is gone, but it changed five of PLAN-32's files (the count of the earlier cross-check was three, taken against the plan's declared surface):

| File | What changed |
|------|--------------|
| `ObjectPage.svelte` | `objectpage.escape` registered in `onMount` (sheet scope); the root lost its `onkeydown`; a heading mark must not take `Escape` |
| `ProcessDesigner.svelte` | `designer.toggle_flow_outline` (`Alt+O`) replaces the pane `onkeydown`; about 45 lines vanished near `:1650-1730`, so line anchors after it shift |
| `OverviewView.svelte` | `Alt+PageUp/PageDown` (`:904-935`) and `shortcut=` on the pager buttons (longer `title`) |
| `ProjectExplorerView.svelte` | the `c` lens binding (`:973`) fires anywhere in the view; the glyph grid and tabs of the mark picker must not rely on `c`, `/` or `g`; the Add buttons carry `shortcut="lens.create"` |
| `ReportsView.svelte` | `reports.page_next` (`:240`) and `shortcut=` (`:1355`) |

A dialog's `Escape` is a window-capture, dialog-scope binding: a popover inside `EpicSettingsDialog` that handles its own `Escape` loses to the dialog's close unless it is a `role="menu"`.

## Where the leftovers go

The major (finding 1) and the documentation minors (9, 1) have no fitting staged plan with room: PLAN-32 is at the cap of eight and PLAN-28 is a Java plan. They are recorded as Open Defects G19 for the distribution of the next `cleanup`; nothing is staged by this analysis.
