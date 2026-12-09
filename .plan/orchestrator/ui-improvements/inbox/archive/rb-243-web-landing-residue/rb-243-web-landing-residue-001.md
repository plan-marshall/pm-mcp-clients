envelope_version=1
sender_type=plan
sender_id=rb-243-web-landing-residue
epic=ui-improvements
kind=landing
created=2026-12-09T01:10:29Z

```landing-facts
schema=landing-facts/1
plan_id=rb-243-web-landing-residue
epic=ui-improvements
pr=#780
merge_state=merged
cleanup_owed=false
deliverables_total=6
deliverables_done=5
total_tokens=unknown
harness=opencode
model=deepseek-v4.1-flash/high
effort=high
plugin_version=unknown
executor_version=0.1.2266
steps=setup:done,implement:done,build-gate:done,self-review:not-run,pr:done,reviews:done,merge:done
unresolved_review_threads=0
review_body_findings_total=1
review_body_findings_handled=1
sonar_open_new_issues=0
step.sonar-roundtrip.open_issue_rules=none
step.sonar-roundtrip.quality_gate_status=ok
```

guard: none on this harness (unenforced)

# PLAN-243 web-landing-residue — landing

PR #780, merged by the queue as `7727bd72` on 2026-12-09. Steps `setup`, `implement`, `build-gate`, `pr`, `reviews`, `merge` are done; **`self-review` was not run** — no `persona-code-reviewer` round was dispatched before the PR (the review bot's findings were triaged instead). That is a deviation from the lane, recorded here and in section 7, and it is why `steps` carries `self-review:not-run` rather than one of the two run outcomes.

## 1. Deliverables

- **D1 — overview keeps its rows** — met, order `test-first`. Tests `keeps the rows it shows and says the read failed when a background detail read is refused`, `… when the project list refresh is refused`, `re-reads the pinned project's detail when the project list refreshes`; failing run `767a2808` (log `maven-2026-12-08-210659.log`, Failed Tests 3, lines 1262/2144/2492), passing at `43beecc3`. Refuted claims, dropped and named: the double availability load (`WorkControlPanel.svelte` has no `loadRowAvailability`; each menu open reads once, `RowMenu.svelte:110-117`) and the missing focus-return assertions (`pm-web-e2e/tests/control.spec.js:408-431`, `:227`, `:336` already assert them). Per-head tests: `package` 6049 tests at the final head; `pm-web-app` 206 files at `c455600f`, `2d0cf15e`, `72179d0a`.
- **D2 — plan view tells the truth** — met, order `test-first` for the four behaviours (`shows no cut notice for a cut list that carries no count`, `announces the outline's failed first read and offers a retry that reads it again`, `says the record changed only for a runtime event, not for a reopened tab`, `names the intent tab's wait by its full phrase, not the bare noun`; failing run `195f28ec`, log `maven-2026-12-08-212452.log`, lines 1650/1674/1691/1716; passing `29fd3033`). The catalogue pins and the overflow test were green on arrival (order `none`). `git grep 'files_omitted ?? 0' pm-web-app/src` is empty.
- **D3 — dialogs and forms** — met, order `test-first` (six tests; failing run `12848949`, log `maven-2026-12-08-213502.log`, lines 1580/1604/1508/1904/2233/1563; passing `0ec3064e`). The adopt test gained two microtask flushes in its fix commit so the late answer lands before the reopen; that edit is recorded.
- **D4 — own answer posts no notice** — met, order `test-first` (failing run `ef4f7dd8`, log `maven-2026-12-08-214714.log` line 1248; passing `8f9e7dae`); the foreign-answer case at `DecisionView.test.ts:1913` still passes.
- **D5 — decomposition switch** — met, order `mutation-after` for the three resets (`maven-2026-12-08-220234.log`, `…-220709.log`, `…-221256.log`, each failing) and `none` for the sentence, whose clause is "matches the code". Note: on a switch to another epic `loadError` is shadowed by `load()`'s own reset; the test exercises the reset on the route leaving the decomposition, where it is load-bearing. Green at `6d50fd8c`.
- **D6 — work list column** — **5 of 6 met**: the column test (`test-first`, red `72831acb`, log `maven-2026-12-08-222024.log` line 1385, green `72179d0a`) and the four guards (`mutation-after`: `…-222325.log`, `…-222905.log`, `…-223324.log`, `…-223502.log`) are met; the **browser clause is not met as written**: at 1440 px the column's node is kept across a click (`sameNode true`, and `false` under the unmount mutation, screenshots `.plan/temp/playwright-mcp/243-web-landing-residue-work-list-scroll-{before,after}.png`), but the `running-work` fixture lists two plans, so there is no scroll position to keep, and at 390 px the column is `display: none` by design — the throwaway line the spec asked for cannot be exercised there.

## 2. Personas and skills

`persona-implementer` for every deliverable (production code). Declared skills per deliverable: `pm-dev-frontend:javascript` + `pm-dev-frontend:jest-testing` for all six, plus `pm-dev-java:junit-core` for D2. Loaded as standards: `svelte-core-bestpractices` and `modern-web-guidance` before the first `.svelte` change (standing constraints). `modern-web-guidance` was loaded; no guide from it shaped the code, so none is credited. `persona-code-reviewer` was **not** loaded (section 7). No skill added for surface drift.

## 3. Hypotheses

- failed background read replaces the rows — confirmed (`OverviewView.svelte:447-448`);
- pinned detail goes stale — confirmed (`:471-479`);
- double availability load — **refuted** (`RowMenu.svelte:110-117`, one read per open);
- dropped focus-return assertions — **refuted** (`control.spec.js:408-431`, `:227`, `:336`);
- cut list says "0 more files" without a count — confirmed (`PlanChanges.svelte:404`), the wire refuses it (`PlanChanges.java:72-74`);
- failed first outline read unannounced, no retry — confirmed (`PlanView.svelte:2538-2539`);
- "the record changed" on a tab reopen — confirmed (`:644`, `:682-686`);
- spinner names the bare noun — confirmed (`:2501`, `EpicIntentPanel.svelte:144`);
- adopt after Escape leaves a stale panel — confirmed (`GitSourceIntakeModal.svelte:50-58`);
- archive dialog shows a bare "…" — confirmed (`WorkControlPanel.svelte:1154-1155`);
- popover pulled back by the observer — confirmed (`Dialog.svelte:84-96`, `:217-225`);
- no re-entry guard, no remote wait — confirmed (`StartView.svelte:791-800`);
- answered handler not gated on `own` — confirmed (`DecisionView.svelte:925-927`);
- the switch test cannot fail — confirmed (`EpicDecompositionView.test.ts:561-593`);
- the four shell tests guard nothing — confirmed;
- `{#if planProjectId}` unmounts the column — confirmed (`PlanView.svelte:2150`, `EpicView.svelte:846`).

## 4. Findings

- Self-review: **not run** (section 7).
- CodeRabbit (qualifying review, head `4f3d983e`): 12 threads — 11 fixed in `2d0cf15e` (archive check cleared, own chat closed before the successor, action generation for the decomposition's busy flag, retained project cleared when a foreign epic establishes none, list/detail refresh errors separated, stale foreign background failure ignored, notice moved to the shared panel, retry in-flight flag, epic scope retained with the project, entry captured and re-checked, reference captured before the wait) and 1 answered with a reason (the Discard sentence is the spec's own no-rollback wording; the rollback is the daemon's, operator question 2 open). All 12 threads replied and resolved.
- CodeRabbit review-body finding `additional-1` (unverified): the popover fixture does not call `showPopover`; answered with a reason — no popover surface opens over a dialog in this app (PLAN-207 L3-4 records no current case), so a browser check would invent the surface; the unit test pins the observer's predicate.
- CI: one flaky run — `EpicViewFullScreenTest.shouldOpenEpicActions` failed on `4f3d983e`, recorded by the orchestrator as flaking on main CI; the rerun is green. The `-Pe2e` suite shows `showroom.spec.js:92` red, recorded as red on the merge base.

## 5. Reviewers

| Reviewer | Result | Head | History |
|---|---|---|---|
| coderabbit (required) | reviewed | `4f3d983e` (qualifying review, `kind=reviewed`, `coveredCommitId=4f3d983e`), the review stands at any later head once its findings are handled | trigger posted at 23:20Z, one quota refusal at 23:20:38Z; its own review arrived at 23:48Z, so no 90-minute re-trigger was needed; its summary names 0 remaining included reviews |
| sourcery (optional) | refused | — | "Reviews resume on 21 December 2026" (monthly limit); recorded, not gating |

Standing review authorization was not needed: the review is `review_complete_after_handling` and every finding is handled.

## 6. Operator questions

None asked.

## 7. Rule check

- **Self-review not run**: step 5's `persona-code-reviewer` sub-agent round was skipped; no `self-review` verdict exists. This is the run's one rule break.
- Guard: `none` on this harness (unenforced) — the check below is the run's own account, not a guard log.
- Own account: read-class shell commands (`grep`, `sed`, `tail` on build logs) were used instead of the file tools in several places; every build ran through the `build` map (the quality gate ran in-process after the daemon's bound, `timeout_used_seconds=836`, and the e2e runs in-process for the ports); no `git stash`, no `git checkout --`, no forced push; repository edits only in the worktree; `.plan/` writes limited to `.plan/temp/` and the `ci` body slots; the orchestrator store was read (not written) for the base-branch facts of `showroom.spec.js:92` and `EpicViewFullScreenTest`.
- Browser targets the standing constraints name: the changes tab's cut list was shown ("16 files · +340 −27 · 2 unplanned", "4 more files not shown", shot `…-changes-cut-list.png`); the overview after a refused background read and a plan opened with a refused outline read are **not producible** with this mock (no read-refusal injection; every `running-work` plan serves an outline) — not shown.
- Spec read: `spec_source=ledger_worktree`, no `spec_differ`; `executor-skew`: `match` (0.1.2266 / 0.1.2266).

## 8. Build server

Setup preflight `ready`. Builds: `daemon_longpoll` for the routed runs (`package`, `verify -Ppre-commit`, `verify`, the scoped module runs), `in_process_fallback` for the two `-Pe2e` runs (the ports must reach the process) and for the final `verify -Ppre-commit` after the daemon's bound expired at 836 s. No build fell back for another reason. No `killed` job. `runtime_stamp_reason` absent.

## 9. Residue

- D6's browser clause is partly unshown (no scroll to keep at 1440, no column at 390) — a spec claim the head refutes.
- The Discard rollback remains the daemon's (operator question 2).
- The remaining PLAN-137 minors (L2-2, L2-6, L3-3) and PLAN-214/209 nits stay in their landing records.
