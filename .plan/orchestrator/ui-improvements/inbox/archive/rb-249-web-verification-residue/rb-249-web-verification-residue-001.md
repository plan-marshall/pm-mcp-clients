envelope_version=1
sender_type=plan
sender_id=rb-249-web-verification-residue
epic=ui-improvements
kind=landing
created=2026-12-09T18:27:20Z

```landing-facts
schema=landing-facts/1
plan_id=rb-249-web-verification-residue
epic=ui-improvements
pr=#794
merge_state=merged
cleanup_owed=true
deliverables_total=6
deliverables_done=1
total_tokens=unknown
harness=opencode
model=deepseek-v4.1-flash/high
effort=high
plugin_version=unknown
executor_version=0.1.2266
steps=setup:done,implement:done,build-gate:done,self-review:budget-exhausted,pr:done,reviews:done,merge:done
unresolved_review_threads=0
review_body_findings_total=0
review_body_findings_handled=0
sonar_open_new_issues=0
step.sonar-roundtrip.open_issue_rules=none
```

guard: none on this harness (unenforced)

# PLAN-249 — landing

PR #794, merge commit `d33b9f17` (merge queue, merge_group run 48371945669 green).

## 1. Deliverables

| # | Done-when | Verdict | Order | Evidence |
|---|---|---|---|---|
| 1 tab title | titles for plan/task/epic/decomposition, loading for another object's title | met | test-first | `routeTitles.test.ts` — failing run `23169a4e`, log `maven-2026-12-09-141247.log`; passes at `3fe1af00` |
| | `document.title` in en and de with the count prefix | met | test-first | `layout.test.ts`, same failing run |
| | browser check of a plan's and an epic's tab | met | none | `249-tab-plan-after.png` — tab `(18) Fix Relay Transport`; `249-tab-epic-after.png` — tab `(18) Relay Hardening` |
| 2 page width | three views listed, no page-root width, template removal fails the guard | met | test-first | `pageWidth.test.ts` — failing run `0a78e7ec`, log `maven-2026-12-09-142710.log`; passes at `713ff2a6` |
| | browser check at 1440 and 390 px, no horizontal overflow | met | none | `249-{settings,cleanup,explorer}-{1440,390}.png`; measured overflow ≤ 0 at every target, Settings/Cleanup on `.dashboard-page`, the explorer on `.triage-page` |
| 3 unknown project | error pattern with heading, act, code only in `details` | met | mutation-after | `ProjectExplorerView.test.ts`, reverting `629c086c`, log `maven-2026-12-09-144123.log`; passes at `629c086c` |
| | `error-pattern.spec.js` gains `/projects/does-not-exist` | **not met as written** | none | the case is written (`error-pattern.spec.js:48-71`) but was never run with `-Pe2e` in this run |
| | catalogue + en/de parity | met | none | `catalogue.test.ts`, `display/index.test.ts` green at `629c086c` |
| 4 read-back Close | label and hint in en and de, hint as `aria-describedby`, `instruct-cancel` keeps Discard | met | mutation-after | `DecompositionReviewView.test.ts`, `EpicDecompositionView.test.ts`; reverting the labels of `6571fa6c`, log `maven-2026-12-09-145037.log`; passes at `6571fa6c` |
| | keys in both packs, design tables list them | met | none | `decomposition.*`/`start.*` packs, `starting-work-texts.adoc` |
| 5 residue | red test per item on the unfixed code | 7 of 9 met, 2 not reproduced | test-first | base tree at `0f39fc63`, log `maven-2026-12-09-151755.log`, nine tests red; passes at `7431aa73` |
| | the new work-list E2E case passes | **not met** | none | blocked: `pm-mock-runtime`'s corpus is closed at six primary scenarios (`StandardScenariosTest`); the seventh scenario was withdrawn in `71c4dfbb` |
| | a non-reproducible item is reported, not fixed | met | none | the overview refresh notice and the overlapping-refresh flag passed on the base code; left unchanged, their tests dropped |
| 6 raw elements | all three clauses | **not met** | none | no conversion; baseline unchanged (31) |

`deliverables_done` counts deliverable 4 only: every other deliverable has at least one Done-when not met as written.

Per-head test runs: `pm-web-app` 4256/4257 green at `7431aa73`, `f59c51cd`, `4c56b888`; full `verify -Ppre-commit` green at `7431aa73` (job `b30b5e9c`), `f7024724` (job `0fb45a9b`) and `bce2df6b` (job `52323fff`).

## 2. Personas and skills

`persona-implementer` on every deliverable; `persona-code-reviewer` on the self-review and the CodeRabbit triage. Domain skills loaded as named: `pm-dev-frontend:javascript`, `plan-marshall:ref-code-quality`, `pm-documents:ref-asciidoc`, `pm-documents:ref-documentation`; the two Standing-Constraint globals `svelte-core-bestpractices` and `modern-web-guidance` were loaded before the first `.svelte` change. No skill was added for surface drift (`templateStyle.ts` and `nav.test.ts` are test files, not a module).

## 3. Hypotheses

- D2's `HYPOTHESIS` (the design table names a template per view) — **refuted as stated**: the table names widths only; the README maps kinds (lens → triage, single page → 1440). Recorded in the commit body of `713ff2a6`.
- D5's `HYPOTHESIS` (the path stream opens before the read says "ended") — **confirmed**, and fixed.

## 4. Findings

Self-review round 1 (persona-code-reviewer): D6 not started; the overview item neither fixed nor reproduced; the work-list E2E blocked; the decomposition-tab design sentence false; `planProjectId` unused; the trail shortened titles as ids; the cross-project work-list case lost; a client-code docstring stale; a wrong doc anchor. Fixed in `f59c51cd` except the three deliverable gaps above. CodeRabbit round 1: three minor findings (breadcrumbs' `id` in `chain.ts`, the doubled mobile inset, the uncapped browser tab) — all fixed in `4c56b888`, each thread answered and resolved.

## 5. Reviewers

| Reviewer | Result | Head | History |
|---|---|---|---|
| coderabbit (required) | reviewed | `f59c51cd`, then `f7024724` | first trigger `15:37Z` refused on quota; auto-reviewed `f59c51cd` at `16:53Z` (3 minor findings); re-reviewed `f7024724` green; the `review_complete_after_handling` exemption covers the merge heads |
| sourcery (optional) | refused | — | "10,000 reviewed lines for this month used; reviews resume 21 December 2026" |

## 6. Operator questions

None asked. The operator's "retry" resumed the run after the quota stop; the quota policy forbids asking before its window is spent, and the window had passed by the time the reviewer accepted.

## 7. Rule check

Guard: `guard: none` on this harness (unenforced) — nothing was enforced, so nothing is reported as kept. The run's own actions: no shell file operation was used to read or edit a file (the file tools were used); three `cp` calls copied the review's test files into the base tree and back; every build went through the daemon; two `curl` calls read the mock's pairing endpoint. `spec_source: ledger_worktree`, no `spec_differ` marker. `executor-skew: not_applicable` (source checkout? — the verdict this run read was `match`, executor and lane both `0.1.2266`).

## 8. Build server

Preflight `ready` at setup. Every build was routed (`daemon_longpoll`) except the two that returned `running` and were re-attached with `build_server wait`. No launch-fault retry, no killer job. Builds: `pm-web-app` × 9, `pm-mock-runtime` × 2, quality gate × 3.

## 9. Residue

- **Cleanup owed:** the worktree `.plan/local/worktrees/249-web-verification-residue` still stands and is **dirty**: the last `verify -Ppre-commit` rewrote three pm-operator files (OpenRewrite indentation in `AnswerCommand.java`, `WorkActionsClientTest.java`, `ProjectWorkLevelTest.java`) that the run did not commit before the merge. The worktree cannot be removed until that is decided; nothing was pushed to main.
- Deliverable 6 not implemented; deliverable 5's E2E clause blocked by the mock's closed scenario corpus; deliverable 3's E2E case written but not run.
