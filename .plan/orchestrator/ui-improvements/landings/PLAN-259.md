# Landing Analysis: PLAN-259 — The 22 raw elements of the web app move onto the closed component vocabulary

epic: ui-improvements
workstream: WS-03
pr: #823 (merge commit `eeff0250aa339de25fdf731ca556feb87fe2f70d`, merged 2026-12-12T18:21:38Z)

> Landing record for PLAN-259, a runbook-lane plan (`rb-259-web-raw-elements-onto-the-vocabulary`). Three landing
> messages were drained: `-001` and `-002` were interim reports written before the merge (they state the owed
> evidence and that the gate did not yet admit the merge), `-003` is the final one after the merge. The lane reports
> `deliverables_done=2` of 5. Written after the claims below were checked against git, the PR and Sonar.

## Deliverable Fidelity vs Spec

| Deliverable (spec) | Verdict | Evidence |
|--------------------|---------|----------|
| 1. The 22-site table and the props | shipped-modified | Six props are added (`look="bare"` on `Button`, `IconButton`, `Link`; `Link` composite `children` and `aria-`/`data-` pass-through; `TextField` `inline`, `element`, `accept`, `role`/`aria-` pass-through; `TextArea` `inline`, `element`, `onclick`, `onkeyup`, `onscroll`; `RadioGroup` `legendHidden`), each with a new component test, and `components.adoc` names them. Two gaps: the `TextArea` `onkeyup` prop has no test and is not named in `components.adoc`; `ThemeChoice` `legendHidden` is pinned by no test. The 22-row table sits in the progress record outside the repository and was not read. |
| 2. The shell (6 sites) | shipped, evidence owed | The six elements are converted (`848f6069`). The named `mutation-after` line per element and the screenshots at 320/768/1280, `en`/`de`, light/dark were never produced (the lane says so). By reading, three conversions have no test that fails on a mutation: the language toggle's `onclick` (`NavRail.svelte:175`), the rail theme choice with its `legendHidden`, the rail toggle's `onclick`. |
| 3. Strip, plan view, explorer, settings (8 sites) | shipped, evidence owed | Converted (`01f1b898`); same two evidence classes owed. No test clicks an ended row (`ProjectExplorerView.svelte:1433`) and none pins the device rename field's `aria-label` (`SettingsView.svelte:1278`). |
| 4. The process designer (8 sites) | shipped, evidence owed | Converted (`5fc20864`); same two owed. No test queries a gutter line, so `tabindex=-1`, the click and the classes at `ProcessDesigner.svelte:1307` are unpinned; `data-dsl-token` on the icon field (`:1394`) is asserted only on a synthetic page. |
| 5. The empty baseline and the guarding lint | shipped-as-specified, one premise wrong | `vocabulary-baseline.json` is `{}`; no raw `<button>`, `<a>`, `<input>` or `<textarea>` stays in a `.svelte` file outside `src/lib/components`. `npm run lint` runs `node scripts/vocabulary-lint.mjs` WITHOUT `--error` (`pm-web-app/package.json:25`), so the spec's "lint is clean with the `--error` form" holds for the direct call only; the ratchet that fails on a raw element is the vitest `vocabularyLint.test.ts`. |

## Three-Layer Analysis

The landing was read on three layers by one read-only leaf (`execution-context-level-3`), by reading only: no build, no
test run, no write. The orchestrator re-read the points named below at their `file:line` and records the rest as
unverified leads.

- **Dispatch:** one read-only leaf per landing. Reason: reading the merged 33-file diff is the depth the dispatch rule exists for.
- **Verdict:** layer 1 findings (5 minor); layer 2 findings (1 major trace gap, several minors); layer 3 findings (minors only, no blocker, no major); the two outcomes that only a run could show are `not shown by reading`.
- **Re-read by the orchestrator:** `NavRail.svelte:172-180` (language toggle is a bare `Button` with `onclick`; no test of it in `NavRail.test.ts` or any other unit test: the only toggle tests found belong to other views' own test ids), `ProcessDesigner.svelte:1304-1312` (gutter line is a bare `Button`; the only gutter test, `ProcessDesigner.test.ts:994`, reads the gutter's `scrollTop`), `RadioGroup.svelte:249-255` (the label focus ring is unconditional), `Button.svelte:53-57` (the boxed class now merges a caller class), `pm-web-app/package.json:25`, `vocabularyLint.test.ts:675-680`, and a `git grep` of `doc/` for the theme decision (nothing found). **Not re-read (unverified leads):** the PlanView null-address finding (`PlanView.svelte:1925`: the orchestrator saw `href={taskHref ?? ''}` with `onactivate={() => selectTask(...)}` but did not read `Link`'s handling of an empty address), the `Link` `{...rest}` ordering, the `TextField` dropped class and ignored handlers in the file branch, the bare `Button` ignoring `icon`, the unscoped `:global` rules, the gutter's per-keystroke component cost, both `pm-operator` test edits, and the per-site "keeps its attributes" confirmations the leaf lists as `checked`.

### Layer 1 — Specified

| Finding | Claim | Verdict | Polarity | Evidence (file:line) |
|---------|-------|---------|----------|----------------------|
| L1-1 | All 22 anchors exist at `8db5a475` as described | checked | confirms | `NavRail.svelte:111` and the 21 other sites (22 of 22 read with `git show`) |
| L1-2 | The e2e specs `shell`, `theme` and `command-palette` that deliverable 2 names as the guard do not exist; the drivers live in `chrome.spec.js` | checked | refutes | `pm-web-e2e/tests/chrome.spec.js:1` |
| L1-3 | The spec did not see that `ThemeChoice` already renders the theme as a `RadioGroup` in four other views, and lists neither `ThemeChoice`, `AppShell` nor `+layout.svelte`, which the theme-carrier decision had to touch | checked | refutes | `pm-web-app/src/lib/shell/ThemeChoice.svelte:1` |
| L1-4 | Deliverable 5's "`npm run lint` is clean with the `--error` form" does not describe the script | checked | refutes | `pm-web-app/package.json:25` |
| L1-5 | The Done-when compares screenshots "against the screenshots before the change", but no step orders the before-screenshots ahead of the first edit | checked | refutes | `NavRail.svelte:175` (the spec's deliverable 2) |

**Layer 1 verdict:** findings — 5 (all minor). No claim of the spec's `## Claim Labels` is contradicted; the corpus verdicts stay as staged (no `corpus set-verdict` call: no finding names a claim of the label list).

### Layer 2 — Implemented

| Deliverable | Code trace | Test that can fail | Unexplained file / unborne claim | Verdict |
|-------------|------------|--------------------|---------------------------------|---------|
| 1 | `Button.svelte:40`, `IconButton.svelte:30`, `Link.svelte:57`, `TextField.svelte:72`, `RadioGroup.svelte:38` | new cases in the component tests (14 failures at `b47cb7bf^`, per the lane) | `TextArea.svelte:71` `onkeyup`/`class` untested and not in `components.adoc`; `ThemeChoice.svelte:22` `legendHidden` pinned by no test; `RadioGroup.svelte:251` focus-ring and `Button.svelte:53` class merge reach every existing caller, so "each addition leaves existing callers unchanged" is false for them | checked |
| 2 | `BottomBar.svelte:137`, `CommandPalette.svelte:393`, `NavRail.svelte:109,175,186,190` | `BottomBar.test.ts`, `CommandPalette.test.ts`, `NavRail.test.ts:247-274`, `chrome.spec.js`; none for `:175`, `:186`, `:190` | rail toggle glyph 16 px to 20 px and rotation moved to the whole button (`NavRail.svelte:190`); `input id=theme-{choice}` and `name=pm-theme` are gone | checked |
| 3 | `GapStrip.svelte:154,187`, `PlanView.svelte:1862,1886,1925`, `ProjectExplorerView.svelte:1433,1563`, `SettingsView.svelte:1278` | the views' own tests; none for the ended row click or the rename `aria-label` | none | checked |
| 4 | `ProcessDesigner.svelte:1186,1248,1307,1321,1394,1479,1572` | `ProcessDesigner.test.ts` (cursor `:538`, gutter scroll `:994`, radios `:1688,1755`); none for the gutter line, `data-dsl-token` | none | checked |
| 5 | `vocabulary-baseline.json` is `{}` | `vocabularyLint.test.ts:677` ratchet fails on a reverted conversion at all 22 sites (checked) | with an empty baseline the ratchet over the real tree no longer proves the scanner saw files (the old stale-baseline check did); a scan that returned nothing would pass | checked |

Files the diff touched that no deliverable explains: `pm-web-app/src/styles/tokens.test.ts` and `AppShell.test.ts` (the bordered-control scan now reads component tags and unwraps `:global`, floor unchanged at 14) and three new test fixtures: outside the spec's test-change exception, and the narrative states it truthfully as a fix for a CodeRabbit finding. `pm-operator/.../AnswerChatTest.java` and `OverviewFullScreenTest.java` are in a module the plan does not touch; the narrative reports both. No e2e spec changed (the exception was not used). The narrative's decision "the theme control's drawn form changes as the design states, recorded in `components.adoc`" is NOT borne out: `components.adoc` and the design README do not record the RadioGroup-row decision (re-read: a `git grep` of `doc/` finds none), so the design still says three choices in one radio group.

By reading, 18 of the 22 conversions are pinned by a test that would fail on a mutation of the aria, the test id or the handler; the other seven (listed under Follow-Ups) are pinned only by the vocabulary ratchet, which catches a revert to a raw tag and nothing less.

**Layer 2 verdict:** findings — 1 major (the seven unpinned conversions as a trace gap, language toggle and gutter line the two named ones) and 7 minors.

### Layer 3 — Correct

| Defect | File:line | Triggering input | Effect | Severity |
|--------|-----------|------------------|--------|----------|
| L3-1 | `NavRail.svelte:229` and `:240` | the scoped `.nav-rail__brand` rule and the new `:global(.nav-rail__brand)` rule repeat each other declaration for declaration | one copy is redundant | minor |
| L3-2 | `PlanView.svelte:1925` (lead, not re-read to the end) | a task whose address is null (empty plan or task id) | now renders as a `Link` with no click handler; the old `<a>` without `href` still selected the task through `activateTask` | minor |
| L3-3 | `Link.svelte:149` | a caller passes `data-testid` through the rest props | the rest props come after `data-testid`, `title` and `onclick` and override them (typing allows `aria-`/`data-` only; the runtime does not) | minor |
| L3-4 | `TextField.svelte:151` | `class` in the boxed look; `oninput`, `onkeydown` or `bind:value` in the file branch | `class` is dropped without a warning; the file branch ignores the three | minor |
| L3-5 | `Button.svelte:71` | `look="bare"` with `icon` | the icon is not drawn and no error is raised | minor |
| L3-6 | `ProjectExplorerView.svelte:1944` and `SettingsView.svelte:1912` | a later view reuses `.field-input` or `.rename-input` | the unscoped `:global(...)` rules apply (no collision today; the ended-row rule was scoped, these were not) | minor |
| L3-7 | `OverviewFullScreenTest.java:334` | any slow redraw | the deadline went from 5 s to 15 s for every await of the class: the test fails more slowly, it is not shown to be deterministic | minor |
| L3-8 | `AnswerChatTest.java:254` | a failed turn response | the events handler waits on a latch for 10 s and then returns without sending the end: a failure shows only after 10 s, with no message | minor |
| L3-9 | `BottomBar.svelte:137` | the lint counts raw tags only | `look="bare"` satisfies it with no cap on where it is used: about 18 bare controls replace the 22 raw ones, so the rule is met nominally | info |

**Layer 3 not shown by reading:** the collapsed 64 px rail may overflow with three labelled radio rows (`NavRail.svelte:186`); the per-keystroke cost of one `Button` instance per text line in the designer's gutter (`ProcessDesigner.svelte:1307`); the rendered layout of the place dialog's card grid (`:1572`); the rendered result of every conversion at 320/768/1280, `en`/`de`, light/dark; the 321-passed e2e run and the verify runs.

**Layer 3 verdict:** findings — 9 (8 minor, 1 info), no blocker, no major; not shown by reading — 4.

### Conformance to the Project's Own Rules

| Rule source | Rule | Verdict | Evidence |
|-------------|------|---------|----------|
| CLAUDE.md Web Standards | no `innerHTML` / `{@html}` with untrusted text | conforms | `git grep` over the changed files, per the leaf |
| CLAUDE.md Web Standards | no arbitrary timer wait in a test | conforms | the new web tests use `fireEvent` and fixtures; the Java await is a condition poll, the latch wait is event-bound |
| CLAUDE.md Web Standards | ES modules, flat ESLint, the npm scripts stay | conforms | no config or `package.json` change in the diff |
| CLAUDE.md Code Standards (Java) | JUnit 5, `@EnableGeneratorController`, no Mockito or Hamcrest; no generic `Exception` | conforms | `AnswerChatTest` keeps its annotations; the new catch is `InterruptedException` with the flag restored |
| `doc/design/web-app/components.adoc:26` | no raw element outside the components | conforms | baseline `{}`; satisfied through `look="bare"` at 12 sites |
| Spec Standing Constraints | the look does not change | not_shown_by_reading | the rail theme form, the rail toggle glyph 16 to 20 px and the place-target card grid change the drawn look by reading; no screenshot was produced |
| Spec Standing Constraints | every new prop has a default that leaves each existing caller unchanged | deviates | `RadioGroup.svelte:251` focus ring and `Button.svelte:53` class merge are not gated by a prop |
| Spec Standing Constraints | test-change exception | deviates | `tokens.test.ts` and `AppShell.test.ts` changed outside the named set |

## Minors kept here (no deliverable)

Layer-3 and layer-2 minors and infos stay in this record under the `default` plan profile (Handling leftovers): L3-1 to L3-9 above and L2's `TextArea` `onkeyup`, `ThemeChoice` `legendHidden`, `RadioGroup` focus ring, `Button` class merge, the missing `components.adoc` decision, the vacuous-on-empty ratchet, and L1-2 to L1-5. They are listed for the register of the next epic, not chased.

| Finding | Severity | File:line |
|---------|----------|-----------|
| L3-1 duplicate brand rule | minor | `NavRail.svelte:229,240` |
| L3-3 `Link` rest ordering | minor | `Link.svelte:149` |
| L3-4 `TextField` dropped class, ignored handlers | minor | `TextField.svelte:151` |
| L3-5 bare `Button` ignores `icon` | minor | `Button.svelte:71` |
| L3-6 unscoped `:global` field rules | minor | `ProjectExplorerView.svelte:1944`, `SettingsView.svelte:1912` |
| L3-7 `OverviewFullScreenTest` deadline raised, not made deterministic | minor | `OverviewFullScreenTest.java:334` |
| L3-8 `AnswerChatTest` silent 10 s timeout | minor | `AnswerChatTest.java:254` |
| L3-9 `look="bare"` satisfies the lint nominally | info | `BottomBar.svelte:137` |
| L1-2 wrong e2e spec names in deliverable 2 | minor | `pm-web-e2e/tests/chrome.spec.js:1` |
| L1-4 `npm run lint` is warn-only | minor | `pm-web-app/package.json:25` |

## Metrics and Anomalies

- Tokens: `unknown` (the lane measured none; recorded as an unobserved fact, not a zero). `plugin_version` is `unknown` too.
- Duration: the first landing message `2026-12-12T16:08:49Z`, the second `16:59:26Z`, the merge `18:21:38Z`.
- Anomalies: the lane's final message is `complete: false` (missing `total_tokens`, `plugin_version`); `deliverables_done=2` of 5 against a merge, because deliverables 2 to 4 were merged without the evidence they name; the first merge attempt was blocked by two unrelated `pm-operator` test failures that the plan repaired in the same merge; a self-review round ran out of budget (`self-review:budget-exhausted`); one commit was first made in the main checkout by mistake and redone in the worktree; the harness was `opencode` with `deepseek-v4.1-flash/high`.

## Routing and Merge Behavior

- Review: CodeRabbit raised three findings, all fixed in `af633de5`; both inline threads replied to and resolved. Sourcery refused on its monthly quota. Re-read: `review-gate --pr-number 823` returns `unresolved_review_threads: 0`, `review_body_findings_total: 0`, `merge_allowed: true`, both matching the landing's numbers. `review_body_findings_handled: 0` is **not re-verified** (the progress file with its `finding:` lines is outside what this analysis read).
- CI/merge: merged through the queue into `main` at `eeff0250`; the lane's two `pm-operator` CI failures were fixed and the build shards were green on the last head.
- Sonar: landing says `sonar_open_new_issues=0`, `quality_gate_status=ok`. Re-read through the Sonar tools: the quality gate of pull request 823 is OK (reliability, security and maintainability ratings 1, duplication 0.0, hotspots reviewed 100 %) and the issue search returns no issue. **Zero open new-code issues.**
- Surface collision: none reported. `ProjectExplorerView.svelte` is shared with the staged PLAN-261 (its deliverable 2 and 3 edit the head-count helper there); the file is now at the merged state, so PLAN-261's lane must read it at its own head.

## Reconciliation Actions

- [x] row `status` → `shipped`
- [x] row `pr` stamped (`823`)
- [x] row `landing` stamped
- [x] row `plan_marshall_plan_id` stamped from the sender `rb-259-web-raw-elements-onto-the-vocabulary`
- [x] epic.md narrative reconciled (a decision bullet in `ui-improvements`; the residue goes to the register of `ui-improvements-2`)
- [x] the incomplete landing message recorded: `complete: false`, missing `total_tokens` and `plugin_version` (the lane has no measurement for either on this harness)
- [x] the three landing messages archived, then the pair archived with `archive-plan`
- [x] resume anchor updated, `queue-view.md` regenerated, ledger committed

## Follow-Ups

Routed under the `default` plan profile (Handling leftovers: a layer-3 defect is reported to the operator at once and never fixed inline; every follow-up is folded, staged or recorded; none becomes a spec without the operator's word). Nothing is staged and nothing is added to PLAN-261, whose five deliverables stay as staged.

1. **Seven conversions with no test that fails on a mutation, and the evidence the spec named** (the lane's own residue): `NavRail.svelte:175` language toggle, `:186` rail theme choice with `ThemeChoice` `legendHidden`, `:190` rail toggle, `ProcessDesigner.svelte:1307` gutter line, `:1394` `data-dsl-token`, `ProjectExplorerView.svelte:1433` ended row, `SettingsView.svelte:1278` rename `aria-label`; plus the `TextArea` `onkeyup` prop test. Recorded in the register of `ui-improvements-2` (group B, a plan of its own when the operator names it).
2. **The rendered check the lane could not produce** (320/768/1280, `en`/`de`, light/dark, the collapsed 64 px rail, the place dialog's card grid, the rail toggle glyph size): group C of the register, a check a mock and a reading cannot show.
3. **Design record**: `components.adoc` and the design README do not record the operator's RadioGroup-row decision for the rail theme choice, nor `TextArea` `onkeyup`, `Link` `class` pass-through and `ThemeChoice` `legendHidden` (group B, with item 1).
4. **The ratchet over the real tree is vacuous on an empty baseline** (`vocabularyLint.test.ts:677`) and `npm run lint` is warn-only: the guard works through the vitest ratchet only. Group E of the register.
5. **The layer-3 minors** (L3-1 to L3-9) stay in this record. They are reported to the operator in the landing report of this turn, none is a blocker or a major.
