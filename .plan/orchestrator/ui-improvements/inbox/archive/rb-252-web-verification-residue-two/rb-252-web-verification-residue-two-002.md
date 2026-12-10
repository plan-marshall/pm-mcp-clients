envelope_version=1
sender_type=plan
sender_id=rb-252-web-verification-residue-two
epic=ui-improvements
kind=landing
created=2026-12-10T09:24:22Z

```landing-facts
schema=landing-facts/1
plan_id=rb-252-web-verification-residue-two
epic=ui-improvements
pr=#802
merge_state=merged
cleanup_owed=false
deliverables_total=6
deliverables_done=3
total_tokens=unknown
harness=opencode
model=deepseek-v4.1-flash/high
effort=high
plugin_version=unknown
executor_version=0.1.2266
steps=setup:done,implement:done,build-gate:done,self-review:clear,pr:done,reviews:done,merge:done
unresolved_review_threads=0
review_body_findings_total=0
review_body_findings_handled=0
sonar_open_new_issues=0
step.sonar-roundtrip.open_issue_rules=none
```

# PLAN-252 run 2 landing — merged

Merge commit `e325288e3314e2dfe15f3814ff5bffc00c297991` (PR #802, head `82b30ee6`). guard: none on this harness (unenforced). `executor-skew`: match (0.1.2266). Spec read from the ledger worktree (`spec_source: ledger_worktree`), no `spec_differ`.

## 1. Deliverables

- **D1 — not fully met.** Seven conversions (sort select, settings aspect select, checkout field, tokens/change-size buttons, notice dismiss, landing external link); baseline 31 → 24, and `--error` still exits 1, so target 0 is not reached. The 24 that stay, with reason + missing prop:
  - `BottomBar.svelte:136` button (More): icon+label+badge column; Button wraps content in `.btn__content` — missing a content-layout-free column variant.
  - `CommandPalette.svelte:392` input: combobox (`role=combobox`, `aria-activedescendant`) — named in the spec; TextField has no combobox/listbox prop.
  - `NavRail.svelte:111,177,191,206` buttons/input: collapsed-rail brand/language/toggle and the visually hidden theme radio — named in the spec; missing icon-only/text rail and visually-hidden radio variants.
  - `GapStrip.svelte:153,187` buttons: KindMark+name in one control — missing a content-layout-free rich button.
  - `EpicView.svelte:1298` a (workstream PR link): `ExternalLink` has no `testid` prop for `epic-pr-{plan}`; the landing link at `:1080` was converted.
  - `PlanView.svelte:1878,1902,1941` button/a: tree twisty, rich selectable node row, rich task row — missing icon-only disclosure and row variants.
  - `ProcessDesigner.svelte:1173,1234,1293,1305,1376,1459,1555,1571`: code editor and inline fields — missing file/editor/inline/row variants.
  - `ProjectExplorerView.svelte:1432,1563`: ended-work rich row and the settings aspect text input — missing a row-button variant and a label-less aria-labelled TextField.
  - `SettingsView.svelte:1277,1661` inputs: inline rename / replace-kind — named in the spec; missing label-less inline variants.
  - D1.2: `npm run test:theme` 197 passed; `-Pe2e` below.
- **D2 — met.** D2.1/D2.2 `test-first` (failing run 11750256, passed 256e8b13); D2.3 `not reproduced` with evidence (the `announceCarried` early-return line reverted still passes the new switch test); D2.4 recorded here.
- **D3 — met.** D3.1/D3.2/D3.3 `test-first` (failing runs aea5e083, ffb27f1b, 4929c984; passed 5e3ba714); D3.4 browser-checked at 1440 px (Settings Setup/Access, decomposition title `(18) Relay Hardening`).
- **D4 — not fully met.** GitSourceIntakeModal `Promise.resolve` flushes replaced with an `onCompleted` condition wait; mutations named for the navigation act, German `decomposition.discard`, catalogue `read_back.hint`, the GitSourceIntakeModal session guard and the DecompositionReviewView cancel key. The replaced PlanView cross-project test has no named mutation of its own.
- **D5 — not fully met.** D5.2 six named screenshots (none blank); D5.3 `view-density-and-filtering.adoc:40`; D5.4 Sonar 0 at `82b30ee6`. D5.1: `-Pe2e` 316 passed with one failure, `showroom.spec.js:92` "opens the start entry's refinement chat" (`chat-panel` absent), a spec untouched by this branch and unrelated to PLAN-252; every PLAN-252 case passes, including `work-list.spec.js` and `/projects/does-not-exist`.
- **D6 — met.** `work.long-list` state (30 plans), `IntentScenarioTest` 43 → 44 and its id list, `ScenarioStateContractTest` `work.` rule; `WorkListColumn` height bound, non-compressing list, and a `MutationObserver` scroll keyed by `work-item-{id}`. The new `work-list.spec.js` case passed at `d9b45204`; with both overflow axes set visible it failed at `scrollTop > 0` (0), restored. The final head adds the review fixes, whose work-list unit tests pass; the full `-Pe2e` was not re-run at `82b30ee6`.

## 2. Personas and skills

`persona-implementer`; `pm-dev-frontend:javascript`, `plan-marshall:ref-code-quality` (D1/D2/D4/D6), plus `pm-documents:ref-asciidoc`, `pm-documents:ref-documentation` (D3/D5) and `pm-dev-java:java-core`, `pm-dev-java:junit-core` (D6). Standing Constraint skills `svelte-core-bestpractices` and `modern-web-guidance` both loaded; `modern-web-guidance` searched and retrieved `scroll-target-on-load` and `typography`, applied to the scroll fallback and the reading measure.

## 3. Hypotheses

- Vocabulary lint 31 findings — confirmed (31 at the head; 24 after this run).
- Overview reset/counter defects — confirmed (`OverviewView.svelte:776-813`, `:481-516`).
- Settings section cap — confirmed; moved to the fields (`SettingsView.svelte:1791-1800`).
- Epic title cleared on destroy / decomposition never set — confirmed; fixed.
- Unknown-project `announce={false}` — confirmed; fixed.
- `announceCarried` spurious notice — refuted (not reproducible).
- A mock state can feed the work list — confirmed by the browser and e2e run.

## 4. Findings

Self-review (run 1) fixed the convertible landing link, a stale Settings comment, the lost cross-project coverage, and layout-test formatting. CodeRabbit raised six minor findings at `d9b45204`; five fixed in `82b30ee6` (running count 25, explicit current object in the scroll helper, generation invalidation on destroy, retryable title read, credential-entry cap) and one answered with a stated reason (synthetic `long-plan-*` rows are visual siblings; the state's subject and the case open `fix-relay`, which resolves). All six threads replied to and resolved; `review-gate` `merge_allowed: true`.

## 5. Reviewers

- `coderabbit` (required): reviewed `d9b45204` (qualifying summary, `final_review_risk_coverage` marker, kind `reviewed`), six findings handled, threads resolved; quota-refused once and re-triggered after the window.
- `sourcery` (optional): out of quota to 2026-12-21; no review.

## 6. Operator questions

- Run 1: "PR #802 partial; continue with D5/D6?" — selected "Continue with D5 and D6". No other question-tool calls.

## 7. Rule check

- `modern-web-guidance` was run in Run 1's continuation after the first CSS edit (the skill was loaded earlier); the actual `search`/`retrieve` were run before the later CSS work.
- `verify -Ppre-commit` run as written at `d9b45204` (log `.plan/local/marshalld/job-logs/e6db249d6553486088f6d2efbcb16110.log`), no rewrites; CI Maven Build green at `82b30ee6`.
- Shell file operations: `git show`, `git log`, `grep` of message packs, and build-log `tail`/`grep` were used for reading; the rest used the file tools. No `sleep`.
- Guard: none on this harness (unenforced).

## 8. Build server

Setup preflight `ready`. Builds (routed `daemon_longpoll` unless noted): Run 1 job 04d2c2a9 failed on the tokens floor, 359aaca0 green; `verify -Ppre-commit` e6db249d green. `-Pe2e` runs used `in_process` (the plan ports were passed as env, which the daemon does not carry): 073122 passed all PLAN-252 cases (showroom failure only), 074110 and 075124 are the two D6 mutation runs (the second fails the new case as intended). No fallbacks beyond the deliberate in-process e2e.

## 9. Residue

- D1: 24 baseline entries, listed above; target 0 unmet.
- D4.1: the PlanView cross-project test lacks its own mutation run.
- D5.1: `showroom.spec.js:92` chat-panel failure, unrelated to this branch and observed independently of the changed files; not proven on `main` in this run.
- D6.2: the full `-Pe2e` was not re-run after the CodeRabbit fixes (the work-list unit tests pass at the final head).
- `tokens.test.ts` focus-ring floor stays at 23: the change-size link became a `Button`, whose already-counted `.btn:focus-visible` ring now draws it; restoring 24 would require a rule that no longer exists.
