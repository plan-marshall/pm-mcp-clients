envelope_version=1
sender_type=plan
sender_id=rb-9-web-plan-report-list-widths
epic=ui-improvements-2
kind=landing
created=2026-12-17T13:08:18Z

```landing-facts
schema=landing-facts/1
plan_id=rb-9-web-plan-report-list-widths
epic=ui-improvements-2
pr=#879
merge_state=merged
cleanup_owed=false
deliverables_total=7
deliverables_done=7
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

guard: none on this harness (unenforced)

# Landing report — PLAN-9: plan, report and list columns at every width, and the phone

PR #879 merged into `main` via the merge queue as merge commit `99f59e90b33a657b384a4af3b27161df55d02261` (merge_group run `50057804769` success; head `36c40a87`, branch `fix/9-web-plan-report-list-widths`). Worktree removed, branch pruned, main fast-forwarded to the merge commit. Mailbox read: `mailbox_state=no_mailbox` (`never_delivered`, 0 items), so there was no mail rather than an empty mailbox.

## 1. Deliverables and Done-when evidence

All seven deliverables are implemented and their Done-when clauses are met as written. Every line below also appears in the PR body's **Test evidence** section.

- **D1 — Child tasks as rows, and the plan head at 390 px.** Met. Tests: `NodeNarrative.test.ts` (row slots, each value with its unit in one unbreakable element, wrap rule by `<style>` source), `PlanView.test.ts` (act bar primary + overflow at phone width, chips no-wrap, folded head markup `aria-expanded` false on load with `plan-tokens` and `plan-change-size-row` inside `aria-controls`, phone `@media` rule, German label literal `Tokens und Änderung`). Order `test-first`; red tests commit `31a9ae63`, failing output `.plan/local/plans/NO_PLAN/build-results/default/maven-2026-12-17-070524.log` (10 files, 14 failed); passing module-tests log `.plan/local/worktrees/9-web-plan-report-list-widths/.plan/local/marshalld/job-logs/e2146eee194e434391887cc0fe0a134a.log`. Commits `b80e0d4d`, `635aa5e0`, `65557140`, `0f2e9a60`, `8aa55983`. Browser check 390 px pair: before `shots/before-plan-head-390-en-dark.png` (head 377 px, state line 76 px, tokens visible, first node top 796 px) → after `shots/after-plan-head-390-en-dark.png` (head 167 px, disclosure closed, details hidden, first node top 550 px < 844 viewport, overflow 0); matrix 1440/1024 hides the disclosure (`display: none`) and shows tokens; 390 shows disclosure `aria-expanded=false` and details hidden in `en`/`de`, light/dark.
- **D2 — Report heads, token tables, path, tree column.** Met. Tests: `ReportsView.test.ts` (separate columns by markup, path wraps as text), `CompletionReportView.test.ts` (path block/overflow-wrap and token-table header wrap rule), `PlanView.test.ts` (tree column width class); Playwright VA-17 in `reports.spec.js` asserts at 1024 px no cut cell of By phase/By role/By model and table inside card, plus 390 px header cells of By role/By model. Order `test-first`; red tests commit `31a9ae63` (log `maven-2026-12-17-070524.log`); VA-17 first-failing on base tree at `31a9ae63` in `.plan/local/plans/NO_PLAN/build-results/pm-web-e2e/maven-2026-12-17-080354.log` (327 passed, 2 failed incl. VA-17 table outside card); head e2e log `.plan/local/plans/NO_PLAN/build-results/pm-web-e2e/maven-2026-12-17-124314.log` passes VA-17 (330 passed). Commits `a1f11e7a`, `635aa5e0`, `9a1f8fb1`, `36c40a87`.
- **D3 — Explorer list column and epic rows.** Met. Tests: `ProjectExplorerView.test.ts` (bound values `220px`/`320px` from markup and style source, `@container projects-list (max-width: 320px)` rows nowrap/detail hidden/being-added step ellipsis, `.projects-list--bounded` on project page), `EpicView.test.ts` (id chip only where title differs from id, two-line workstream row rule, plan-chip shrink rule). Order `test-first`; red tests commit `31a9ae63` (log `maven-2026-12-17-070524.log`). Browser check matrix shots `shots/matrix-project-{1440,1024,390}-{en,de}-{light,dark}.png` and `shots/matrix-epic-...png`: project 1440 list width 320, 7/7 rows height 40 px one line, page height 900; project 1024 list width 249, rows 40 px, page height 876–916; epic 390 row heights max 107 px (two lines), page heights 1798–1889; all overflow 0. Commits `2d8055fc`, `635aa5e0`, `1b24046f`, `6eb162de`, `53e0aaf7`, `90886aa2`.
- **D4 — Running work at 390 px.** Met. Test: `OverviewView.test.ts` (bounded list row-edge snap, phone max-height none, side-job wrap). Order `test-first`; red test commit `31a9ae63` (log `maven-2026-12-17-070524.log`). Browser matrix shots `shots/matrix-running-work-390-{en,de}-{light,dark}.png`: sidebar max-height none, overflow visible, 3 project rows all whole within viewport (bottom 329 px < 844), page heights 1474/1518, overflow 0. Commits `1863f9be`, `635aa5e0`.
- **D5 — Settings tabs and pairing page at 390 px.** Met. Tests: `Tabs.test.ts` (one-line scroll rules and active-tab `scrollIntoView`), `SettingsView.test.ts` (one credential-act place: credential rows only, no `credential-entry`/`change-aspect-*` on Credentials panel), `PairingView.test.ts` (pairing form before `entry-preferences` in DOM order, not CSS order). Order `test-first`; red tests commit `31a9ae63` (log `maven-2026-12-17-070524.log`). Browser matrix shots `shots/matrix-settings-...png`: tablist flex-wrap nowrap, height 37 px at 1440/1024 and 45 px at 390, overflowX auto, active Credentials tab within tablist, 2 credential rows with acts right-aligned to row right, `change-aspect-*` 0, `credential-entry` absent; `shots/matrix-pairing-...png`: `formFirst` true, preferences display none at 1440/1024 and visible below form at 390 (top 676/696), overflow 0. Commits `661aa125`, `77a10cfd`, `24fd247c`.
- **D6 — Browser check.** Met, order `none`. `fully-onboarded` scenario at 1440/1024/390 px, `en`/`de`, light/dark; 108 screenshots `.plan/temp/rb-9-web-plan-report-list-widths/shots/matrix-<place>-<width>-<lang>-<theme>.png` for all 9 places: plan, task, reports, completion-report, project, running-work, epic, settings, pairing (9 × 3 × 2 × 2 = 108). Longest title checked: “relay-token-store started by relay-hardening (2 of 3 at once)” (visible in reports shots); longest German string checked: “Dieser Browser ist auf der Maschine oder erreicht sie über eine SSH-Weiterleitung. · 3 gekoppelte Geräte” (pairing-page copy visible in `matrix-pairing-*-de-*` shots; every `de` shot has its own longest visible page string). All 108 combos overflow 0. Before/after pairs: `shots/before-plan-head-390-en-dark.png` → `shots/after-plan-head-390-en-dark.png`; `shots/before-project-1440-en-light.png` (rows 154 px, page 1498 px) → `shots/after-project-1440-en-light.png` (rows 40 px, list 320 px, page ≤900 px, overflow 0).
- **D7 — WorkListColumn narrow case and `lastScrollKey`.** Met, order `mutation-after`. `WorkListColumn.test.ts` rewritten so the effect runs while narrow after geometry exists (open row changes by new prop while narrow) and scroll position stays 0; new case switches `currentEpicId` → `currentPlanId` with same id and reaches `lastScrollKey`; production guard kept. Test commit `d7e62717`. Mutation A (drop narrow early return while still reading the store) run log `.plan/local/plans/NO_PLAN/build-results/pm-web-app/maven-2026-12-17-073215.log` fails rewritten narrow case (`expected 60 to be 0`) and existing D2-3 case (`expected +0 to be 60`). Mutation B (remove `lastScrollKey` guard) run log `.plan/local/plans/NO_PLAN/build-results/pm-web-app/maven-2026-12-17-073423.log` fails new prop-switch case (`expected 60 to be 20`) and existing keep-place case (`expected 60 to be 20`). Both mutations restored; guard kept.

Per-head runs at final head `36c40a87`: quality gate green (`verify -Ppre-commit`, 6186 tests, 609 s, job `b2dc08664ee94c3893412565b89e0358`, log `.plan/local/plans/NO_PLAN/build-results/default/maven-2026-12-17-122858.log`); full verify green (235 s, 6186 tests, job `bef1fff532404ea6b2bb10a0a81d186e`, log `.plan/local/plans/NO_PLAN/build-results/default/maven-2026-12-17-123914.log`); local E2E green on assigned ports (`verify -Pe2e -pl pm-web-e2e -am -Dpm.mock.webPort=20090 -Dpm.web.port=20091`, 330 passed, 75 skipped, 537 s, mock port 20090, job `c2b801d54c584e298f3763c209e816de`, log `.plan/local/plans/NO_PLAN/build-results/pm-web-e2e/maven-2026-12-17-124314.log`). CI at `36c40a87`: overall_status success (21 checks; Maven build, SonarCloud Code Analysis, integration-tests, native-image and CodeRabbit all SUCCESS; Sourcery SKIPPED). Sonar: `read_open_issues` confirmed 0 open issues at `36c40a875cee3e8b3bac6153121625d81555be59`; quality gate passed, 0 new issues, 0 hotspots, 100% coverage on new code, 0% duplication; `sonar-gate` `merge_allowed: true` (`no_open_issues`).

## 2. Personas and skills

- Personas: `persona-implementer` for D1–D5 and D7; `persona-integration-tester` for D6 browser check; `persona-code-reviewer` for self-review rounds and PR-comment triage.
- Domain skills: D1–D5 `pm-dev-frontend:javascript, pm-dev-frontend:css, pm-dev-frontend:jest-testing`; D6 `pm-dev-frontend:javascript`; D7 `pm-dev-frontend:javascript, pm-dev-frontend:jest-testing`.
- `skills added: svelte-core-bestpractices, modern-web-guidance, reason: operator standing rule 2026-11-29`. Modern Web Guidance searched/retrieved with `DISABLE_TELEMETRY=1`; guides applied: `tabs` (scrollable active tab), `responsive-table` (table fit/wrap), `single-line-overflow` (ellipsis rows/chips), `content-first-noise-reduction` (fold tokens/change behind disclosure). No `.mwgrc` committed, no dependency added.

## 3. Hypotheses and claim labels

- HYPOTHESIS CL-3/CL-4 findings VA-13..23/49/56 belong to plan/report/list widths — confirmed: assessment document `doc/claude_review/ux/visual-assessment-2026-12.adoc:219-338` and epic queue map CL-3/CL-4 to PLAN-9; all issues reproduced at HEAD before fixes.
- HYPOTHESIS task page drawn by `NodeNarrative` and `PlanView`; `PairingView.svelte` and `CredentialEntry.svelte` carry pairing/credential acts — confirmed: `PlanView.svelte` renders `NodeNarrative`; `PairingView.svelte` and `CredentialEntry.svelte` exist; `CredentialEntry` was used by `SettingsView` before D5 and remains used by `ProvidersFailedScreen`.
- Claims for the deliverables fixed as specified; no claim refuted.

## 4. Findings

- **Self-review round 1 (`persona-code-reviewer`):** (a) `PlanView` disclosure style did not reach the Button root (HIGH) — fixed in `65557140` with `:global`; (b) `ProjectExplorerView` lost the `max-inline-size: 320px` bound (MEDIUM) — fixed in `6eb162de` with `.projects-list--bounded`; (c) dead `.credential-entry` selector in `SettingsView` (LOW) — removed in `24fd247c`; (d) evidence package missing in worktree — lane evidence lives in `.plan/temp/` and was completed.
- **Self-review round 2:** D3/D4/D6 screenshot artefacts missing for matrix places and assigned-port e2e pending — fixed by 108-screenshot matrix on ports 20090/20091 and assigned-port e2e green; progress red-run count corrected to 14 tests / 10 files; mutation B log records both failures.
- **Browser-check discoveries fixed:** wide plan-head disclosure was still visible because Button `.btn` specificity beat the bare `:global` rule — fixed in `0f2e9a60` (`.plan-tabstrip :global(.plan-head-disclosure)` + test); explorer being-added row wrapped to three lines at 320 px — fixed in `53e0aaf7` (`.being-added-step` nowrap/ellipsis + test).
- **Self-review round 3:** all D1–D7 met as written; one LOW wording correction (longest German string is pairing copy, not on every page) fixed in progress and PR body; self-review clear.
- **CodeRabbit review at `53e0aaf7`:** 5 inline Minor findings and 1 review-body nitpick — ActionBar focus on breakpoint fixed `8aa55983`; NodeNarrative test class query fixed `7394f6b2`; token-table header wrap fixed `9a1f8fb1` + test `36c40a87`; EpicView chip shrink fixed `90886aa2`; PlanView phone state line answered in thread (D1 one-line state line, fixed items fit at 390 px in en/de, only sentence truncates); EpicView `@media` vs `@container` nitpick answered in PR comment `issuecomment-7806442807`. All threads replied and resolved.
- **CodeRabbit review at `36c40a87`:** new inline thread (EpicView wait details clipped at phone, Line 1773) answered in thread with D3 two-line row rationale and resolved; two minor architecture findings (Settings credential add path and aspect Change links removed) answered in PR comment `issuecomment-7806551693` as the explicit PLAN-9 D5 requirement (“the credential act has ONE named place: the credential's own row … the Credentials tab's aspect list and the `CredentialEntry` section carry no second copy of that act”). Review-gate final: `unresolved_review_threads: 0`, `review_body_findings_total: 0`, `review_body_findings_handled: 0`, `merge_allowed: true`, `all_handled`; qualifying CodeRabbit review at `36c40a87`.
- **Sourcery (optional):** refused on monthly free-line quota (issue comment 2026-12-17T11:21:11Z), optional, not gating.
- **Sonar:** 0 open new-code issues, 0 hotspots, quality gate `ok`, 100% new-code coverage, 0% duplication; `sonar-facts`: `sonar_open_new_issues=0`, `step.sonar-roundtrip.open_issue_rules=none`, `step.sonar-roundtrip.quality_gate_status=ok`.
- **CI/local flakes recorded, reruns green:** pm-operator `ActionsFullScreenTest` / `OverviewFullScreenTest` timing flakes on host load (logs `maven-2026-12-17-093349.log`, `maven-2026-12-17-093729.log`, `maven-2026-12-17-104147.log`, `maven-2026-12-17-114938.log`) and intermediate e2e flakes (`maven-2026-12-17-083025.log`, `maven-2026-12-17-100429.log`); reruns passed. No open review thread, body finding, Sonar issue or operator question.

## 5. Reviewers

| Reviewer | Required | Triggered | Reviewed head(s) | Outcome |
|---|---|---|---|---|
| coderabbit | yes (`quota_limited: true`, `review_complete_after_handling: true`) | `@coderabbitai review` on 2026-12-17T11:21:34Z (`issuecomment-7804283271`) | `53e0aaf7`, `36c40a87` (qualifying reviews on record) | reviewed; 5 inline findings fixed, 1 inline + 2 architecture + 1 nitpick reasoned, replied, resolved; review-gate `merge_allowed: true`, `all_handled` |
| sourcery | optional | `@sourcery-ai review` 2026-12-17T11:21:34Z | none | refused: monthly free-line quota; optional, not gating |

## 6. Operator questions

none asked.

## 7. Rule check

- guard: none on this harness (unenforced). No guard log lines apply (`guard_log` path `.plan/temp/guard.log`); no guard refusals.
- Spec read: `spec_source: ledger_worktree`; `spec_differ: false`. Executor skew: `match` (`executor_version 0.1.2266`).
- Rules kept: Maven-only builds through resolved commands (`maven run`), CI through `plan-marshall:tools-integration-ci:ci`, Sonar through workflow/sonar script, commits with `Co-Authored-By: plan-marshall <noreply@cuioss.de>`, no `git stash`/`restore`/`rebase`/force-push, repo edits only in worktree, temp files under `.plan/temp/`, no edits to spec/orchestrator ledger, no code edits in main checkout.
- Reported process deviations: shell `grep`/`tail`/`ls`/`sed` used to read build logs and lists instead of dedicated file tools; one `lsof` port check; manual dev servers started/stopped in worktree for browser checks; no source edits in main checkout. All temp artifacts under `.plan/temp/` and `ci` body slots under `.plan/local/plans/NO_PLAN/work/ci-bodies/`.
- Plugin version `unknown` from resolve; `total_tokens=unknown` (harness measured neither).
- Base tree used for D2 first-failing evidence was removed cleanly after run; `cleanup_owed=false`; D7 used mutation-after on committed branch.

## 8. Build server

- Setup preflight on worktree: `ready`; `build-routing`: `executor_in_worktree: present`, execution mode `auto`.
- All builds routed via `plan-marshall:build-maven:maven run` with mechanism `daemon_longpoll`, serialization `daemon-scheduled`; zero in-process fallbacks, zero launch-fault retries, zero killed jobs apart from explicit-timeout jobs that were rerun green. No fallback entries; `--execution-mode in_process` never used.
- Final-head gates: quality gate green at `36c40a87` (6186 tests, job `b2dc08664ee94c3893412565b89e0358`); full verify green at `36c40a87` (6186 tests, job `bef1fff532404ea6b2bb10a0a81d186e`); e2e green on assigned ports at `36c40a87` (330 passed, 75 skipped, job `c2b801d54c584e298f3763c209e816de`).

## 9. Residue

- Local Playwright E2E intermediate runs had unrelated flakes on host load (designer discard dialog, plan-view single-use pairing header, reports unread count 6 vs 7); final assigned-port run passed 330 tests with 75 skipped.
- Review follow-ups accepted, not built here: phone disclosure for truncated epic wait details; container-query refactor for EpicView workstream rows; hypothetical labels beyond mock data for the phone state line.
- `plugin_version` and `total_tokens` are `unknown` (opencode harness measured neither; landing-check `complete: false` expected).
- Mailbox was `no_mailbox` (never delivered), recorded as such rather than empty mail.
- Browser-check screenshots remain under `.plan/temp/rb-9-web-plan-report-list-widths/shots/` (temp, git-ignored).
- No open review thread, no open review-body finding, no open Sonar issue, no operator question.
