envelope_version=1
sender_type=plan
sender_id=rb-14-web-designer-ways-in-and-panel
epic=ui-improvements-2
kind=landing
created=2026-12-19T02:41:50Z

```landing-facts
schema=landing-facts/1
plan_id=rb-14-web-designer-ways-in-and-panel
epic=ui-improvements-2
pr=#888
merge_state=merged
cleanup_owed=false
deliverables_total=8
deliverables_done=8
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
step.sonar-roundtrip.quality_gate_status=ok
```

PR #888 merged via the merge queue into `main` at `ca5888a323919935fe3d016d18b82659bc24acb4` (settle `merged`, merge_group run 50431611095 success). The branch worktree was clean, removed with `git worktree remove` (never force), the local and remote branch refs were pruned, and `main` was switched and pulled to the merge commit.

## Deliverables

1. **The route and the ways in — met.** `/designer?project=&unit=&level=` (`project|machine|compiled`, compiled read-only for a default copy; call targets open at their level in force); project explorer _Process_ section and machine settings machine-units list; no _Open in the designer_ on the plan node. Order: `test-first`; tests: `routes.test.ts`, `ProcessDesigner.test.ts` (compiled read-only, call target level, rail Open / outline Enter address writes), `ProjectExplorerView.test.ts`, `SettingsView.test.ts`; failing run `9f4fab41` `.plan/local/plans/NO_PLAN/build-results/pm-web-app/maven-2026-12-18-062428.log`; commit `feeba707` (review fixes through `8bbf3043`).
2. **The left panel and the drawer — met.** Three named tabs (_Units_, _Building blocks_, _About_), frontmatter out of the structure, Alt+O only from the panel, drawer below the 64rem container opened from the text head and closing on Escape (focus back to the opener) and focus-out/outside click; `max-width: 767px` remains the phone switch and offers no draft creation. Order: `test-first`; tests: `ProcessDesigner.test.ts` D2 suite (tabs, regions, Alt+O, drawer, breakpoint styles, phone actions); failing run `3080d20c` `.plan/local/plans/NO_PLAN/build-results/pm-web-app/maven-2026-12-18-064617.log` (18 failures across D2–D5); commit `d5c58e98` (review fixes through `8bbf3043`).
3. **The units tab and the head — met.** Groups (derived from the response, unknown groups fall back), one line per unit with mapped icon, RowMenu acts, selected `aria-current` with ground/3 px brand bar, level rows, head level and scope words. Order: `test-first`; tests: `ProcessDesigner.test.ts` D3 suite; same failing run `3080d20c`; commit `d5c58e98`.
4. **The building blocks — met.** Cursor-positioned insertion, search closes non-matching groups, link relation title/key, tabbable closed groups opened from keyboard, list rule, roving tabindex with one Tab stop per list and scoped focus lookup. Order: `test-first`; tests: `ProcessDesigner.test.ts` insertion and `BlockPalette.test.ts`; same failing run `3080d20c`; commit `d5c58e98`.
5. **The about tab — met.** Frontmatter in _About_ with finding marks; one row per entry/exit with multiline description controls keyed uniquely even for duplicate ids; read-only Add frontmatter guarded. Order: `test-first`; tests: `ProcessDesigner.test.ts` D5 suite (including multiline round-trip added in `8bbf3043`); same failing run `3080d20c`; commit `d5c58e98`.
6. **The design and a rendered check — met.** `doc/design/web-app/process-designer.adoc`, `process-designer-texts.adoc`, `components.adoc` and the designer catalogues updated; browser check at 1440/1024/390 px in en/de light/dark, 12 page + 8 drawer screenshots under `.plan/temp/rb-14-web-designer-ways-in-and-panel/browser-check/`; observed only pre-existing 14 px German validation preview-button overflow at 390 px (ValidationResults, outside this plan; phone left to PLAN-15). Order: `none`; evidence commits `635b0f5c` docs, `45318c88` check; no failing run captured.
7. **Nested running node in the plan rail — met.** Chosen behaviour: the rail stays at the level it draws and marks the closest ancestor leading to the nested running node (`execute`), while the narrative names the nested node (`execute.land`); no drill of the rail level on fallback. Order: `mutation-after`; tests: `PlanView.test.ts` "marks the ancestor of the nested running task node in the rail on default load and after a refresh" and "keeps the ancestor of a changed fallback in the rail on a refresh"; mutation removing the ancestor mapping (`selectedId={selectedNodeId}`) turned both tests red in `maven-2026-12-18-133654.log` at `474d3186`; commits `e981c84c`, `949a2229`.
8. **The designer's rail and outline tested through the designer — met.** Cursor-driven `aria-current`, structure order, focus retention through `onSelect`, address-write guards through `history.pushState`/`replaceState` spies (designer-level twins in `ProcessDesigner.test.ts` plus `FlowRail.test.ts` and `OutlineTree.test.ts`), and browser case at 1440 and 390 px in en. Order: `mutation-after`; tests: `ProcessDesigner.test.ts` "marks the cursor’s state on the rail and on the outline when the text cursor moves", "keeps the structure’s node order in the rail and the outline even when it differs from the text order"; `FlowRail.test.ts` "puts aria-current on the selected node and keeps the focus in the rail when a node is chosen", "opens a called unit from Open without selecting the node and writes no address"; `OutlineTree.test.ts` "activates a call link with Enter and writes no address"; `pm-web-e2e/tests/designer.spec.js` "tests the rail and the outline through the designer at 1440 and 390 px". Per-case removals at `474d3186` turned red: `PlanView` both D7 tests (ancestor mark), `ProcessDesigner` structure order test (D8), `FlowRail` and `OutlineTree` writes-no-address spy tests (D8) — `maven-2026-12-18-133654.log`; earlier `8ea9bbbd` removal run `maven-2026-12-18-073049.log`; browser case red in `maven-2026-12-18-080008.log`, fixed `45318c88`; commits `e981c84c`, `949a2229`. No `waitForTimeout` or time-only `setTimeout`.

PR body **Test evidence** carries the same per-deliverable mapping. Per-head test runs against pushed heads: `550dbdff` quality-gate/verify (6316 tests each, logs `maven-2026-12-19-000433.log` and job `efbaddf2...`) and e2e; `8bbf3043` web-app `module-tests` (4651 tests in `b6ec9635...` at that content), `verify -Ppre-commit` (6316 tests, `maven-2026-12-19-015901.log`), `verify` (6316 tests, job `1838c31febbc43e084354e900dfdfe35`), e2e (335 passed, 75 skipped, `maven-2026-12-19-021122.log`), theme-readability (199 passed, `maven-2026-12-19-022011.log`).

## Personas and skills

- Persona: `plan-marshall:persona-implementer` for D1–D5 and D7–D8; `plan-marshall:persona-documenter` for D6.
- Declared domain skills: `pm-dev-frontend:javascript`, `pm-dev-frontend:css`, `pm-dev-frontend:jest-testing` for D1–D5, `pm-dev-frontend:javascript`, `pm-dev-frontend:jest-testing` for D7–D8, `pm-documents:ref-asciidoc`, `pm-documents:ref-documentation` for D6.
- `skills added: svelte-core-bestpractices, modern-web-guidance, reason: operator standing rule 2026-11-29`; modern-web-guidance guides applied: `tabs`, `responsive-design`, `light-dismiss-a-dialog` (plus container-query/size-aware layout principles).

## Hypotheses

- D1: palette tab stops, unnamed complementary landmarks, and 20rem/22.5rem columns — **confirmed** by reading before the change: `BlockPalette.svelte` had every block select/insert in the tab order (now roving at `pm-web-app/src/lib/components/BlockPalette.svelte:213-248`), `ProcessDesigner.svelte` had two unnamed `<aside>` elements (now one named panel at `pm-web-app/src/lib/views/ProcessDesigner.svelte:2298-2300`), and the workspace columns were `minmax(20rem, 1fr) 22.5rem` (now `17rem minmax(20rem, 1fr) 26.25rem` at `ProcessDesigner.svelte:3545-3576`).

## Findings

- **Self-review round 1:** F1 copy draft read-only, F2 units list tab stop/arrow keys, F3 author prompt at compiled level, F4 Place disabled reason, F5 doc promised Remove in machine settings, F6 palette toggles mouse-only, F7 Insert variant/padding, F8 dead pushDesignerRoute, F9 PlanView refresh test — all fixed in `64784f00`.
- **Self-review round 2:** O1 disabled assertion, O2 units roving drawn order, O3 fixture author, O4 closed palette toggles, O5 components.adoc order — fixed in `691e2f10` / `b6c4c2b4`.
- **Self-review round 3:** R3-1 final-head gates pending, R3-2 uncommitted test rename, R3-3 theme guard only audited Building blocks, R3-4 first D7 test refresh wait, R3-5 showroom row act assertion — all fixed in `474d3186`; advisory R3-7 ancestor mark correct, R3-8/9 verified.
- **CodeRabbit:** round 1 on `a628f57e` (12 inline + 2 architecture body findings), round 2 on `cb057d77` (9 inline + 3 architecture), round 3 on `0f657c64` (6 inline + review body), round 4 on `81b21d03` (4 inline), round 5 on `b715c232` (7 inline + 2 architecture body findings + additional test comments) — all fixed and answered in `2351b198`, `cb057d77`, `0f657c64`, `aaf7eee3`, `550dbdff`, `8bbf3043`. Dispositions with reason: placement outcome after leaving the editor (successor editor untouched by design; runtime owns the write; no cross-editor receipt or placement audit in design; stale dialog settles idle), description-finding mapping (trigger unverified, validator outside repo), validation digest baseline for a machine-level copy in a project scope (runtime handler in `plan-marshall-mcp` outside repo, kept unverified low-value), one unverified test note (no concrete reproduction; deferred tests now use per-call resolver arrays and count assertions). All review threads resolved.
- **CI/build flukes:** CI `quarkus-alignment` Maven Central HTTP 429 on one push, rerun green; local pm-operator flakes (`OverviewFullScreenTest.shouldFilterAndClearWithEsc`, `ActionsFullScreenTest.shouldResolveHold`, `WorkChatDialogueTest.tearDown DirectoryNotEmpty`, `ChoicePromptTest.workingWaitInterruptAttributes`), vocabulary/dev-components timeouts under load, e2e `stream-resume` inbox-view timeout at `81b21d03`, theme pairing timeout at `550dbdff` — all rerun green; one quality-gate job `f2c489a3` timed out at 3600 s under load average 90 and was resubmitted (`42efed30...` etc.); `prettier --check` reports baseline formatting across many untouched files and is not part of the Maven gate.
- **Sourcery (optional):** refused twice with "your pull request is larger than the review limit of 150,000 diff characters" — recorded, not blocking.

## Reviewers

| Reviewer | State | Head reviewed | History |
|---|---|---|---|
| `coderabbit` (required, `review_complete_after_handling=true`, `quota_limited=true`) | reviewed, then auto-paused | latest review `b715c232` (7 inline findings, all handled in `8bbf3043`); earlier reviews `a628f57e`, `cb057d77`, `0f657c64`, `81b21d03` all handled | triggered at PR creation; each review cycle answered and resolved; CodeRabbit SUCCESS at `b715c232`; auto-paused at `8bbf3043` (status SKIPPED), qualifying review on record; final `review-gate`: unresolved_review_threads=0, review_body_findings_total=0, review_body_findings_handled=0, merge_allowed=true |
| `sourcery` (optional) | refused | none | triggered twice; refused both times for >150,000 diff characters |

## Operator questions

None asked. No free-text operator messages during the run.

## Rule check

`guard: none on this harness (unenforced)`. The run kept the lane's executor-script, commit-trailer, PR-body, evidence-order, mutation-after and port-block rules, with these self-reported exceptions: shell `grep`/`sed`/`head`/`ls`/`tail`/`python3` were used for file reading/searching in places where the harness rule prefers Read/Grep/Glob tools; one shell call chained `thread-reply` and `resolve-thread` with `&&` instead of one command per call; a scratch `cp` copied the prepared PR body file for the `--for edit` slot. Spec read: `spec_source=ledger_worktree`, no `spec_differ` marker; `executor-skew` verdict: match (executor 0.1.2266, lane 0.1.2266). One restart after the server restart; no killed sub-agents or re-dispatch. Guard log path `.plan/temp/guard.log` is not used by this harness (`guard: none`), so the count is the run's own self-report.

## Build server

Setup preflight `build_server: ready`. All routed builds used `daemon_longpoll` (no `in_process_fallback`); fallbacks none. Retries/timeouts: quality-gate job `f2c489a3...` timed out at 3600 s under load average ~90 (disposition: resubmitted as `42efed30...`, success); e2e at `81b21d03` failed only unrelated `stream-resume.spec.js:27` inbox-view timeout and retried green; earlier local failures were unrelated flakes listed under Findings. No `runtime_stamp_reason` was returned; `plugin_version` is `unknown` because no bundle version was reported.

## Residue

- Optional Sourcery review refused (>150,000 diff characters); recorded.
- CodeRabbit auto-paused after `b715c232`; the `8bbf3043` push shows CodeRabbit SKIPPED, relying on the qualifying review on record with all its findings answered.
- Outside-diff unverified note on validation digest semantics for a machine-level copy opened in a project scope remains open for the runtime repository; the placement-outcome-across-Back note is deliberately accepted with the stated design reason.
- Pre-existing 14 px German validation preview-button overflow at 390 px (ValidationResults) is outside this plan and left to PLAN-15.
- Local `prettier --check` reports formatting drift across many untouched baseline files (not part of the Maven gate); no source formatting changes were made beyond the touched files.
