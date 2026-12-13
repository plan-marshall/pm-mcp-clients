# Landing Analysis: PLAN-256 — web residue three

epic: ui-improvements
workstream: WS-03
pr: #816 (merge commit `fd711a4268046b3d387293cc0c06021800463ffb`, on `main`; the first attempt #811 was closed unmerged)

> Landing record for one shipped plan. Written by the `analyze` verb from the lane's inbox messages
> `rb-256-web-residue-three-003.md` (the landing) and `-002.md` (its post-merge finding), both leads, not facts,
> corroborated against git, the pull requests read through the CI abstraction and a read-only three-layer leaf. Read
> 2026-12-11. No build, no test run, no validator run: what only a run could show is `not shown by reading`.

## Deliverable Fidelity vs Spec

Web code, tests and one design page, 5 deliverables. `git show --stat fd711a42` lists **15 files, 220 insertions, 108
deletions** (PR #816: 15 files, +220 −108; the same). The facts block says `deliverables_done=2` of 5 and the sections
below agree: D1 and D4 are met, D2, D3 and D5 each carry an unmet Done-when.

| Deliverable (spec) | Verdict | Evidence |
|--------------------|---------|----------|
| D1 the work list scrolls to the open row only when the open row or the rows change; the height has one home | shipped-as-specified | no `MutationObserver` in `WorkListColumn.svelte` at `fd711a42`; one `calc(100vh - 4rem)` in `pm-web-app/src` (`tokens.css:59`, `--view-band-block-size`), read by the column (`WorkListColumn.svelte:337`) and the three hosts; the `$effect` at `:241` keys on the row signature, the open id and `$narrowLayout`. The mutated line the lane names (`:335`) is the last line of a comment at the merged head; the rule is at `:337` (the line moved when the comment grew). |
| D2 three thin tests can fail | shipped-modified, two Done-whens unmet and reported | 2.1 one of three mutations proven (the cross-project one); the `announceCarried` test was deleted as non-failing, as the spec allows (the reset at `PlanView.svelte:696` is now untested); 2.2 the German title test cannot be written: `layout.test.ts:1311` already runs `it.each(['en','de'])` and the file is unchanged in the merge. |
| D3 two vocabulary conversions, the aspect select name | shipped-modified, Done-when 3 unmet and reported | `SettingsView.svelte:1662` is a `TextField` without `label` beside the existing `<label for="replace-kind">` (`:1657`), neither of the spec's two branches but sound; `ExternalLink` gained `testid` (`:65`) and forwards it; `ProjectExplorerView.svelte` lost `ariaLabel`, so the select's name is the label with the origin (`ProjectExplorerView.test.ts:697`, `landing from team`); the baseline fell by two findings. The screenshots of the two converted elements cannot be taken against the mock (no settings route, no rotating credential). |
| D4 the merged head is measured | shipped-as-specified | the runs and the red `showroom.spec.js:92` on `main` are stated with their logs; the cause was read (a test of the in-flow `ChatPanel` hooks while the start's chat is the side column) and the spec repaired in `showroom.spec.js:92-102`, a file outside the declared surface, under the orchestrator's delivered decision. The logs are under `.plan/` and are not on the provider: the measurements are `not shown by reading`. |
| D5 the design page names what is built | shipped-modified, Done-when 2 unmet and reported | `README.adoc:510` no longer lists the column scrolling, counts 28 `AGREED` and 23 `FINAL` (7 + 18 + 3 = 28; 28 + 23 + 1 = 52); `navigation.adoc` is `FINAL`. `asciidoc validate` and `verify-links` could not be shown clean (validator false positives on rows the diff did not touch; sibling repositories absent beside the worktree). |

## Three-Layer Analysis

Read by one read-only leaf (`execution-context-level-3`, resolved on the `orchestrator.analyze` surface, 34 findings, 14
conformance rows). The orchestrator re-read the `checked` points at their `file:line` at `fd711a42`: `layout.test.ts:1311`,
`WorkListColumn.svelte:236-252,337`, `tokens.css:59` and the `git grep` of `100vh - 4rem`, `WorkListColumn.test.ts:108-215`,
`PlanView.test.ts:3652-3661`, `showroom.spec.js:90-106`, `SettingsView.svelte:1655-1664`,
`ProjectExplorerView.svelte:1544-1556` and its test `:690-712`, `README.adoc:1-8,508-512` and its diff,
`PlanView.svelte:112-113,619-719`, `EpicView.test.ts:328-329`, the merge commit message and the file count. Every one held,
with two corrections to the leaf: the leaf said the narrative leaves the README header unnamed, but the narrative names it
("the README header (required by D5.2)"); and the leaf said no test covers the epic PR link, but `EpicView.test.ts:328-329`
asserts the `epic-pr-*` hook, unchanged by the merge. The leaf's doubt on `.rotate-input` is settled: `git grep` finds no
other user of that class at the merged head. Kept as the leaf's reading, not re-read: the unrestored `window.matchMedia` stub
(`WorkListColumn.test.ts:120`; the file's `beforeEach` runs `vi.restoreAllMocks()` only, `:56-57`, which does not undo a
direct assignment), the `EpicView` link's look change and the top bar's own height rule.

- **Dispatch:** one read-only leaf per landing — reason: every full ship is read on three layers by its own leaf, so one
  landing's read shares no context with another's.
- **Verdict:** layer 1 findings — 4 minor, none persisted; layer 2 findings — 8 minor (none major, none blocker); layer 3 —
  no defect found, 2 minor/info not shown by reading.

### Layer 1 — Specified

| Finding | Claim | Verdict | Polarity | Evidence (file:line) |
|---------|-------|---------|----------|----------------------|
| L1-1 | D2.2 premise "the tab-title test has `en` only" | checked | refutes | `layout.test.ts:1311` runs `it.each(['en','de'])`; the file is unchanged by the merge; the decomposition-route test (`:1353`) is en only on purpose (its comment at `:1391`: the title is runtime data) |
| L1-2 | D4 cause of `showroom.spec.js:92` "a web defect (SourceList, StartView, ChatPanel)" and the Test-change exception | checked | refutes | the cause is a stale test of the in-flow `ChatPanel` hooks (`showroom.spec.js:84-92` comment); the spec's exception allowed only `work-list.spec.js`, and the Expected Surface omits `showroom.spec.js`; the orchestrator's delivered decision extended it after the fact |
| L1-3 | D3 Done-when 3 "one screenshot of each converted element at 1440 px" | not_shown_by_reading | none | the narrative says the mock has no `/api/v1/projects/{id}/settings` route and no rotating credential; the spec did not check that the mock can render what it asks to be photographed |
| L1-4 | D5 Done-when 2 "the changed files pass `asciidoc validate` and `verify-links`" | not_shown_by_reading | none | the narrative reports validator false positives on `navigation.adoc:396,402` (untouched) and sibling repositories absent beside the worktree: a gate that depends on files and a layout the spec did not state |

Also not shown by reading: whether D2.1's `announceCarried` premise (a pending read superseded by a switch leaves the flag
set) is reproducible. `PlanView.svelte:112-113` clears both records on a switch, which is what the lane's stated reason
needs, but the context of that clear was not read. The confirming findings (the observer's reach, the hosts' `min-height`,
`ExternalLink` without `testid`, `ariaLabel` replacing the origin text, the README listing) all hold at the base.

No finding names a labelled claim of the spec's `## Claim Labels` section as contradicted: the `layout.test.ts` claim
("the German half of the tab-title test is absent", labelled `corroborated` at `e325288e`) is refuted by L1-1, but the spec
leaves the live queue with this landing and its archived copy is not edited, so **no verdict is persisted** by
`corpus set-verdict` (a settled `corroborated` is not downgraded by a spec that no longer governs a plan; the refutation
lives here and in Open Defect 33).

**Layer 1 verdict:** findings — 4 (all minor, all authoring faults of the spec, none changes what was built)

### Layer 2 — Implemented

| Deliverable | Code trace | Test that can fail | Unexplained file / unborne claim | Verdict |
|-------------|------------|--------------------|---------------------------------|---------|
| D1 | `WorkListColumn.svelte:234-251` | `WorkListColumn.test.ts:146` (keeps the place), `:196` (rows change), the widen case | the mutated line is `:337`, not `:335` | checked |
| D2 | `PlanView.svelte:696` kept, test deleted | none left for the reset | 43 lines deleted by a heredoc leave two blank lines at `PlanView.test.ts:3658-3659` | checked |
| D3 | `ExternalLink.svelte:65,83`, `SettingsView.svelte:1662`, `ProjectExplorerView.svelte:1546-1553` | `ProjectExplorerView.test.ts:697`; the epic link is covered by `EpicView.test.ts:328-329` (unchanged) | the `rotate-input` rule was removed and nothing else used it | checked |
| D4 | `showroom.spec.js:92-102` | the repaired case | outside the declared surface (see L2-3) | checked |
| D5 | `README.adoc:510`, `navigation.adoc` | the counts recount | the README header attributes changed (named by the narrative) | checked |

- **L2-1 (minor)** `WorkListColumn.test.ts:164` simulates a live refresh by assigning `textContent` on a row: it tells the
  observer from the effect but not the row signature from any keying that ignores the DOM, and the assignment destroys the
  row's link child. The regression protection of `rowSignature` itself is thin.
- **L2-2 (minor)** the "rows change" half (`WorkListColumn.test.ts:196-198`) does not change the rows: the mock answers
  `mockDetail` for every project, the list is destroyed and re-created, every row reports `offsetTop 0`, so `scrollTop 0`
  holds for any row. The comment "another project's list arrives" is false. It still fails if the effect did not re-run on
  the remount, so it is not vacuous. The lane's own finding 002 item 2 says the same, and the reading bears it out.
- **L2-3 (minor)** `showroom.spec.js:98-101` now asserts the whole `chat` region contains `fsynced`; the old case pinned the
  proposal body's own hook. A different card text passes while any chat message contains the word. The file is outside the
  Expected Surface and the exception the spec carries; the lane cites the orchestrator's decision for it. The lane's finding
  002 item 1 says the same.
- **L2-4 (minor)** the reset at `PlanView.svelte:696` has no test after the deleted block, and the pending-read-then-switch
  scenario the spec asked for was not added (the lane reports it green without the reset, so the line is dead-defensive).
- **L2-5 (minor)** the narrative's mutated line `WorkListColumn.svelte:335` is a comment line at the merged head; a reader
  who re-reads it will not find the rule (it is at `:337`).
- **L2-6 (minor)** the merge commit (the PR body) cites `49f314c2`, says "eighteen → seventeen" where the README moved
  nineteen → eighteen, and omits `showroom.spec.js` from its Changes. The README is right (counts above); the body trails
  the head. The lane's finding 002 item 4 says the same; the commit message read at `fd711a42` bears it out.
- **L2-7 (minor)** `pm-web-app/src/styles/tokens.css` (the new `--view-band-block-size`) is a changed file outside the
  Expected Surface that the narrative does not name; the spec's "a custom property the hosts set" implies it. No collision.
- **L2-8 (minor)** `PlanView.test.ts:3658-3659` two consecutive blank lines (a heredoc deletion; Prettier would collapse
  them); `installMatchMedia` (`WorkListColumn.test.ts:120`) assigns `window.matchMedia` and never restores it (the stub is
  left "wide"). Two overstated comments, both named by the lane's finding 002 item 3: `WorkListColumn.svelte:239` says the
  effect runs "after the DOM is painted" (Svelte effects run after the DOM update, before paint) and `ExternalLink.svelte:64`
  says the testid keeps "the selector its end-to-end specs use" (`EpicView.test.ts` uses it).

**Layer 2 verdict:** findings — 8 minor (none major, none blocker)

### Layer 3 — Correct

No layer-3 defect found. The scroll effect (`WorkListColumn.svelte:241-251`) tracks its dependencies dynamically, the derived
signature is a string so a redraw that leaves the ids and the open row alone does not re-run it, no timer or listener is
left, and the `$narrowLayout` read matches the CSS hide below 1024 px. `ExternalLink.svelte:83` renders no attribute for an
undefined `testid`, only an http(s) address becomes an anchor, `rel="noopener noreferrer"` stays, no `{@html}`. The
`SettingsView` `TextField` leaves the existing label as the only one. The aspect select's name is label plus origin.

| Defect | File:line | Triggering input | Effect | Severity |
|--------|-----------|------------------|--------|----------|
| L3-1 | `WorkListColumn.svelte:234` | any change of the id list (a plan added, finished, reordered) | re-scrolls to the open row and pulls back a reader who scrolled away; this is the specified behaviour, and whether the API order is stable across refreshes is `not shown by reading` | minor |
| L3-2 | `tokens.css:59` | the top bar's height changes | the token hard-codes `4rem`, so the bar's own rule is a second home; the token keeps `100vh` where `modern-web-guidance` prefers `dvh` (the lane lists it as residue); the bar's rule was not read | minor |

**Layer 3 not shown by reading:** the `EpicView` link's look (the chip and the icon replace the old `.pr-link.mono` classes;
any text assertion on the anchor's full text would change), and every run the lane cites (`-Pe2e` 317/0 at `7db29c50`, the
gate, Sonar).

**Layer 3 verdict:** findings — 2 minor (none blocker, none major); not shown by reading — 2

### Conformance to the Project's Own Rules

| Rule source | Rule | Verdict | Evidence |
|-------------|------|---------|----------|
| CLAUDE.md Web Standards | ES modules, flat ESLint, no `{@html}`, no timer wait in a test, npm scripts stay | conforms | the diff adds none of those; the new tests use `tick()` and `waitFor` |
| spec Standing Constraints | `modern-web-guidance` loaded before any CSS edit | deviates | self-reported (narrative section 7): loaded after; the token keeps `100vh` |
| CLAUDE.md Tool Usage | edit through Edit/Read/Write, not shell | deviates | self-reported: two heredoc plus inline `python3` edits; the visible residue is `PlanView.test.ts:3658-3659` |
| spec Expected Surface | changed files are the listed paths | deviates | `showroom.spec.js` (decided), `tokens.css` (implied, L2-7) |
| CLAUDE.md Git Workflow | commits end with `Co-Authored-By: plan-marshall <noreply@cuioss.de>` | conforms | the squash message carries it |
| CLAUDE.md Build | quality gate green, zero open Sonar issues | not_shown_by_reading | the logs and jobs the narrative cites are not readable here |

## Minors kept here (no deliverable)

Which severities stay in this record is the epic's profile's decision: the `default` plan profile
(`standards/plan-profiles/default.md`, Handling leftovers) keeps minors and infos in the landing record and chases none
separately. The lane's own finding message (`-002`) is absorbed into Open Defect 33 beside them.

| Finding | Severity | File:line |
|---------|----------|-----------|
| L1-1 .. L1-4 (spec authoring faults) | minor | spec only; the spec is archived with the plan |
| L2-1, L2-2 thin scroll tests | minor | `WorkListColumn.test.ts:164,196-198` |
| L2-3 weaker showroom assertion | minor | `showroom.spec.js:98-101` |
| L2-4 untested reset | minor | `PlanView.svelte:696` |
| L2-5, L2-6 stale line and PR body | minor | narrative; merge commit message |
| L2-7 surface | minor | `tokens.css:59` |
| L2-8 blank lines, unrestored stub, two comments | minor | `PlanView.test.ts:3658`, `WorkListColumn.test.ts:120`, `WorkListColumn.svelte:239`, `ExternalLink.svelte:64` |
| L3-1 id-list change re-scrolls | minor | `WorkListColumn.svelte:234` |
| L3-2 token hard-codes the bar's height, `100vh` | minor | `tokens.css:59` |

## Metrics and Anomalies

- Tokens: `unknown` (the harness measured none; recorded as unobserved, not as 0). `plugin_version` `unknown`; harness
  `opencode`, model `deepseek-v4.1-flash/high`, effort `high`, executor `0.1.2266`.
- Duration: the run spans 2026-12-10 morning to 21:50Z, stopped three times on CodeRabbit quota windows.
- Anomalies: **#811 was closed unmerged and #816 opened from the same branch** on the operator's word ("recreate pr"), so the
  row's `pr` is `#816`; the self-review round ran after the merge (`self-review:budget-exhausted`, a process miss), so its six
  findings could not be fixed on the branch and were filed as `-002`; `-Pe2e` ran with `--execution-mode in_process`
  (the plan's ports travel as environment variables); one routed gate failed in `pm-operator`
  (`OverviewFullScreenTest.shouldFilterAndClearWithEsc`, a module this plan did not touch) and was green on rerun.

## Routing and Merge Behavior

- Review: CodeRabbit required, `quota_limited`; refused on quota six times, reviewed `bd0caf91` on #816 at 2026-12-10T20:36Z
  (two inline findings, both handled; the review stands for `07f70948` and `7db29c50`, test-only changes); Sourcery optional,
  refused on quota.
  **Re-read at 2026-12-11** with `runbook_lane review-gate --pr-number 816`: `unresolved_review_threads` 0 (the landing says
  0: the same), `review_body_findings_total` 0 (the landing says 0: the same), `review_body_findings_handled` 0 (the same;
  `merge_allowed: true`, `all_handled`). The Sonar number (`0`) was not re-read.
- CI/merge: squash merge through the merge queue as `fd711a42` at 2026-12-10T21:50:50Z. `cleanup_owed=false` holds: no
  local or remote branch `fix/256-*`, no worktree of the plan (the plan's `.plan/temp/rb-256-…` records remain).
- Collisions: none observed; PLAN-253 edited the same README and merged first (the lane merged `main` and kept both).

## Reconciliation Actions

- [x] row `status` → `shipped` — `orchestrator queue --transition PLAN-256 --status shipped`
- [x] row `pr` corrected `#811` → `#816` (the earlier stamp named the closed first attempt)
- [x] row `landing` stamped — `landings/PLAN-256.md`
- [x] row `plan_marshall_plan_id` already stamped — `rb-256-web-residue-three`
- [x] epic.md narrative reconciled: the decision entry, the keep notes of the two entries that named PLAN-256 as staged and emitted re-pointed, and the new Open Defect 33
- [x] resume anchor updated
- [x] `queue-view.md` regenerated

## Follow-Ups

Routed by the `default` plan profile (`standards/plan-profiles/default.md`, Handling leftovers and Creating plans):
nothing becomes a plan without the operator's word.

- **No layer-3 defect** in the merged code, so nothing is reported as a defect at once; **two Done-whens of D2 and D3 and one
  of D5 are not met** and are recorded, not chased.
- **The residue** (the thin tests L2-1 to L2-4, the stale narrative lines, two comments, the blank lines) is Open Defect 33,
  with the lane's own post-merge finding message. Small and local to six files; it folds into the next web plan or a
  one-deliverable plan on the operator's word. Not staged.
- **The 22 raw elements**, still waiting for the operator's vocabulary decision (D3.3's two unrenderable elements are part of
  that population's tail).
- **Evidence under `.plan/` does not survive the run** (the lane's own note): a later plan should carry a failing-run line
  into the PR body or attach the log; recorded as a watch of the epic, not a plan.
- **The incomplete landing** — `total_tokens` and `plugin_version` `unknown` (`complete: false` by the completeness check),
  recorded in Open Defect 33.
