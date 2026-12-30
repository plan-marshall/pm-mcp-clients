# Landing Analysis: PLAN-16 — web-epic-settings (Epic settings in the web app)

epic: ui-improvements-2
workstream: WS-03
pr: #865

> Landing record of the runbook-lane run `rb-16-web-epic-settings` (message `rb-16-web-epic-settings-001.md`, created
> 2026-12-15T22:15:18Z). PR #865 merged as `541d33e5fd7c8156bf13994a55386124c2a60718` (16 files). Corroborated against git
> (`main` carries `541d33e5`) and the `ci` abstraction (`pr queue-state`: `merged`, same sha). Harness `antigravity`,
> model and effort `unknown`, plugin `0.1.0`, executor `0.1.2266` (verdict `match`). `steps` parsed by last-colon split: all
> `done`, self-review `clear`.

## Deliverable Fidelity vs Spec

| Deliverable (spec) | Verdict | Evidence |
|--------------------|---------|----------|
| D1 Design: the epic's settings place | shipped-as-specified, one false sentence (L2-2) | `doc/design/shared/work-actions.adoc` § An Epic's Settings (`:245-266`), `epic-view.adoc`, `work-actions-texts.adoc` `[#texts-epic-settings]` (leaf; anchors checked by the leaf) |
| D2 The Epic settings dialog | shipped-as-specified | `EpicSettingsDialog.svelte` with `Dialog`, `CheckField`, `NumberField`, `Button`, `FormStatus`; 13 keys per pack; `EpicSettingsDialog.test.ts` (values, no-origin text, read-only reason, `auto` called with `{enabled}`, `common_files` with 4, scope without a field, Close/Escape) |
| D3 The client-only act and its wiring | shipped-as-specified | `settings` added to the four non-ended epic tables, kept client-only in `actsFor` (`byState.ts:769`), caught by `chooseEpic` before `handleAction` (`WorkControlPanel.svelte:486-493`), `EpicView` passes `overlapMaxFiles`, `OverviewView` filters the act |
| D4 End-to-end proof and browser check | shipped-modified | the e2e step exists (`epic-view.spec.js:356-382`) and the lane's order is `mutation-after`, not the spec's `test-first`; the spec's order cannot be met because the dialog and act already exist from D2 and D3 (L1-4); the lane reported no deviation for it. Browser matrix: 8 captures, not the spec's full width x language x theme product (L2-7) |

Landing facts: `deliverables_done=4` of 4, `cleanup_owed=false`, `unresolved_review_threads=0`,
`review_body_findings_total=0`, `sonar_open_new_issues=0`. The completeness check read `complete: false`: `total_tokens`,
`model` and `effort` carry `unknown` (this harness measured none; unobserved, not zero).

## Three-Layer Analysis

One read-only `execution-context-level-3` leaf read the merge (reading only, no build, no test run, no write). The
orchestrator re-read the points marked "re-read" at `541d33e5`; every other point is an unverified lead of the leaf.

- **Dispatch:** one read-only leaf per landing — reason: sixteen merged files across a dialog, an action table, two views, a stateful override effect, the design and an e2e step; the override-release logic is the part that deserves depth.
- **Verdict:** layer 1 findings (one minor); layer 2 findings (four minor, several info), run-only claims `not shown by reading`; layer 3 findings (three minor), one `not shown by reading`. No blocker or major.

### Layer 1 — Specified

| Finding | Claim | Verdict | Polarity | Evidence (file:line) |
|---------|-------|---------|----------|----------------------|
| L1-1 | The re-grounded origin premise holds: `EpicResource` serves no `origin`; `epic_auto_start_origin` sits on `StartReadyResource` | checked | confirms | `EpicResource.java:50-60` (re-read), `client.ts:249,:781,:856` carry `origin` on other resources, none on the epic resource (re-read), `client.ts:1721` (leaf) |
| L1-2 | The mock offers `auto` and `common_files` in every non-ended state and no `settings` act, so the table gate is necessary | checked | confirms | `MockRuntimeEngine.java:6127` (leaf) |
| L1-3 | The held table has `auto` and no `common_files`, the landing table neither; `EpicState` is a closed enum | checked | confirms | `byState.ts:374-430` (leaf) |
| L1-4 | D4 is ordered `test-first` and its Done-when says the e2e step "fails while the dialog does not send the act", but the dialog and act exist from D2 and D3; the order cannot be met and only a mutation makes the step fail | checked | refutes | spec D4 |

The corpus claim 4 (the origin hypothesis, already `contradicted` and rescoped by the cleanup) is settled with the evidence the
leaf confirms; no `corpus set-verdict` is persisted (a settled claim stands, and the reading agrees).

**Layer 1 verdict:** findings — 1 minor (L1-4); three confirmations.

### Layer 2 — Implemented

| Deliverable | Code trace | Test that can fail | Unexplained file / unborne claim | Verdict |
|-------------|------------|--------------------|---------------------------------|---------|
| D1 | `work-actions.adoc:208,:228,:245-266`, `epic-view.adoc:24`, `work-actions-texts.adoc:32-37` | `asciidoc verify-links` (lane: 0 new broken) | the doc names a terminal command `epic common-files` that does not exist (L2-2, re-read) | checked |
| D2 | `EpicSettingsDialog.svelte` | `EpicSettingsDialog.test.ts` (all can fail); "refusal is shown in the dialog" passes `notice` as a prop only, so deleting the host wiring `epicSettingsNotice = failure` (`WorkControlPanel.svelte:785`, re-read) leaves every test green (L2-3); "reaches no API client" can fail only if a fetch is issued, weak evidence (L2-4) | "switch" in the spec and doc is a `CheckField` checkbox in the build (no settings-grade switch piece exists); defensible but unstated (L2-5) | checked |
| D3 | `byState.ts:299,:361,:393,:419,:769`, `WorkControlPanel.svelte:196-206`, `EpicView.svelte:984`, `OverviewView.svelte:632-643` | `byState.test.ts:249-266`, `WorkControlPanel.test.ts:1697-1999`, `EpicView.test.ts:1958-1989`, `OverviewView.test.ts:1632-1644`; the held and landing tests give the server only `[auto, chat]` and `[chat]`, so the `epicTableActs.has(...)` conjuncts (`WorkControlPanel.svelte:196-206`, re-read) can be removed with every test green: the rule "never an act the table does not list" has no failing test (L2-6) | none: all 16 files are explained | checked |
| D4 | `epic-view.spec.js:356-382` | the mutated run failed in `maven-2026-12-15-190258.log` (narrative) | browser matrix lists en-light at three widths, de-light 1440, de-dark at three widths; en-dark and de-light 1024/390 are never checked against the spec's full product (L2-7) | checked, matrix gap |

Run-only claims (test counts, mutation logs, Sonar zero and 100 % new coverage, `verify-links`, screenshots' content, the
keyboard flow) are **not shown by reading**. The three CodeRabbit fixes are borne out in the diff (states derived from
`EPIC_ACTS`, override release with `WorkControlPanel.test.ts:1930-1999`, `scopeKnown` forwarded at `:1339`).

**Layer 2 verdict:** findings — 4 minor (L2-2, L2-3, L2-6, L2-7), 3 info; run claims not shown by reading.

### Layer 3 — Correct

| Defect | File:line | Triggering input | Effect | Severity |
|--------|-----------|------------------|--------|----------|
| L3-1 | `WorkControlPanel.svelte:160-163` (re-read) | the epic resource is unreadable (`EpicView` passes `autoStart` / `overlapMaxFiles` null) and the actions lack `auto_enabled` / `overlap_max_files` | `automatic` defaults to true and `commonFiles` to 0, so the dialog shows and lets the operator save "Automatic on / Common files 0" as current facts while only the scope gets `?`; the default is the bar labels' existing one, now extended to an editable dialog | minor |
| L3-2 | `WorkControlPanel.svelte:697` (re-read) | a stale `actions` read beside a fresher resource | `previousAuto` reads `actions?.auto_enabled` while the override baseline uses the resource-preferred `authoritativeAuto`, so the "already on/off" notice can misreport | minor |
| L3-3 | `WorkControlPanel.svelte:653` | another client sets the server back to the baseline value before the refresh lands | the override stays at its accepted value while the server holds the baseline, until the next change; narrow race, reachability needs a run | minor, not shown by reading |

The override-release logic was read in full: the override is set only when the accepted value differs from the authoritative
pre-act value, the `$effect` is skipped while `busy` (`:648`, re-read), and after `busy` clears it releases once the
authoritative value has moved away from the baseline. The stale-read hold, a no-op act, A to B to A, a third-value change and a
subject switch all behave correctly (leaf; the effect body re-read). `EpicSettingsDialog.svelte:156-176`: Save is two
sequential acts and a refused second one keeps the first and shows the failure; an invalid `common_files` is caught before
any act is sent. `EpicSettingsDialog.svelte:149` uses `document.getElementById(...)?.focus()` where `bind:this` is idiomatic
(re-read; a style point, not a defect).

**Layer 3 not shown by reading:** L3-3 (the race needs a run).

**Layer 3 verdict:** findings — 2 minor, 1 minor not shown by reading. No blocker or major.

### Conformance to the Project's Own Rules

| Rule source | Rule | Verdict | Evidence |
|-------------|------|---------|----------|
| CLAUDE.md § Web Standards | no `innerHTML` / `{@html}` | conforms | none in the dialog or the hunks; text through `{expression}` |
| CLAUDE.md § Web Standards | no arbitrary timer wait in a test | conforms | `waitFor` / `findBy` only |
| CLAUDE.md § Web Standards | ES modules, flat ESLint | conforms | no config, `package.json` or CommonJS touched |
| CLAUDE.md § Dependencies | no new dependency | conforms | no POM or package file |
| CLAUDE.md § Code Standards | no generic `Exception`, JUnit 5 and Generators | conforms | no Java source changed (two properties files in `pm-api`) |
| Spec Standing | no raw `button` / `input` where a component exists | conforms | `EpicSettingsDialog.svelte:4-8` |
| Spec Standing | layout evidence by `stylesheetOf`, not computed style | conforms | `EpicSettingsDialog.test.ts:279-282` |
| Spec Standing | en/de catalogue added, every key used | conforms | 13 keys per pack, each referenced |
| Spec Standing | German rule set of PLAN-11 | not_shown_by_reading | PLAN-11's rule text was not part of the read |
| Spec Standing | svelte and modern-web skills applied | not_shown_by_reading | a skill load is not visible in a diff |
| CLAUDE.md § Git Workflow | commit ends with `Co-Authored-By: plan-marshall` | conforms | merge message carries the trailer, no generator footer |
| Spec Standing | zero Sonar, build green, ports, browser check | not_shown_by_reading | run and CI facts, narrative only |

## Minors kept here (no deliverable)

| Finding | Severity | File:line |
|---------|----------|-----------|
| L1-4 D4's `test-first` cannot be met | minor | spec D4 |
| L2-2 doc names a nonexistent terminal command (a false claim) | minor | `doc/design/shared/work-actions.adoc:266` |
| L2-3 refusal wiring untested | minor | `pm-web-app/src/lib/components/WorkControlPanel.svelte:785` |
| L2-6 table-gate conjuncts untested (a cannot-fail guard) | minor | `pm-web-app/src/lib/components/WorkControlPanel.svelte:196` |
| L2-7 browser matrix incomplete | minor | landing narrative |
| L3-1 unknown values default to on and 0 in an editable dialog | minor | `pm-web-app/src/lib/components/WorkControlPanel.svelte:160` |
| L3-2 `previousAuto` reads the stale source | minor | `pm-web-app/src/lib/components/WorkControlPanel.svelte:697` |
| L2-4, L2-5 weak spy test; checkbox for switch | info | `EpicSettingsDialog.test.ts:200`, `EpicSettingsDialog.svelte:204` |

L2-2, L2-3 and L2-6 are a false claim and two cannot-fail guards, which the leftover rule admits as deliverables once a plan
can take them; they are registered with the other leftovers as Open Defect H2 (see Follow-Ups).

## Metrics and Anomalies

- Tokens: `unknown` (harness measured none).
- Duration: not recorded in the message.
- Anomalies: two `verify` runs hit the explicit 635 s bound (one while `origin/main` advanced by a commit) and were re-run with `--timeout 900`; **the first merge-queue entry was dequeued** when `merge_group` run `49646104513` failed in the untouched `pm-operator` test `WorkChatDialogueTest.heldLineOfferedAsNextFirstLine` (timed out waiting for `[done2]`); the lane asked the operator through its question tool and re-enqueued on the answer `Re-enqueue PR #865`, after which run `49658458822` merged. Sourcery refused on its monthly quota (optional).

## Routing and Merge Behavior

- Review: CodeRabbit reviewed `c28abd5e` (three inline minor threads, all fixed in `009ee6bc`, replied and resolved); Sourcery refused (optional). Re-read at 2026-12-16 with `runbook_lane review-gate --pr-number 865`: `unresolved_review_threads: 0`, `review_body_findings_total: 0`, `review_body_findings_handled: 0`, `merge_allowed: true` — identical to the landing, no difference to classify; `review_body_findings_handled` **not re-verified** (the progress file is gone with the worktree).
- CI/merge: CI green at `1fddab97`; merge queue entered twice (one dequeue on a flaky untouched test); merged as `541d33e5`; worktree and branches removed, `cleanup_owed=false`.
- Sonar: landing claims `sonar_open_new_issues=0`, gate `ok`, 100 % new coverage. The orchestrator's `read_open_issues` for PR 865 returned `count_status: undecidable` (`head_revision_unavailable`, post-merge); **not re-verified**, not recorded as a difference.
- Collisions: PLAN-16 and PLAN-5 declared two shared code files and PLAN-16 merged first; no conflict or re-verify signal is reported for either, so no declared surface is corrected. PLAN-3 (parked) still declares `WorkControlPanel.svelte` and `WorkControlPanel.test.ts` as `rewrite`: it re-reads the merged `WorkControlPanel.svelte` (the override effect and `epicTableActs` now live there) before its first deliverable.

## Reconciliation Actions

- [x] row `status` → `shipped` — `orchestrator queue --transition PLAN-16 --status shipped`
- [x] row `pr` stamped — `#865`
- [x] row `landing` stamped — `landings/PLAN-16.md`
- [x] row `plan_marshall_plan_id` stamped — `web-epic-settings` (the sender's `{plan}`)
- [x] epic.md narrative reconciled against the queue rows (Queue annotations)
- [x] defect opened: H2, the small leftovers (false doc claim, cannot-fail guards)
- [x] resume anchor updated in `resume_anchor.md`
- [x] `queue-view.md` regenerated and committed with the row change

## Follow-Ups

Routing applied under the epic's `default` plan profile (Handling leftovers) and the operator's leftover rule of 2026-12-13:

- **No major.** The false doc sentence (L2-2) and the two cannot-fail guards (L2-3, L2-6) are leftover-eligible, but no staged plan declares `doc/design/shared/work-actions.adoc` or `WorkControlPanel.svelte` (PLAN-3 is parked) and PLAN-7 is full (6 deliverables, slots 7 and 8 claimed). Recorded as Open Defect **H2** with the PLAN-4 guard gaps; staging a plan for H1 and H2 together needs the operator's word.
- The epic-origin row stays out of the dialog until `EpicResource` serves `origin`: the epic's own decision (`epic.md` Decisions, "an origin is a wire change and the operator's call") stands unchanged; this landing opens nothing for it.
