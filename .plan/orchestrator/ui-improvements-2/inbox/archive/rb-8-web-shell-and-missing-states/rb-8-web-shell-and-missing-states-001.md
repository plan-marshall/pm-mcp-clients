envelope_version=1
sender_type=plan
sender_id=rb-8-web-shell-and-missing-states
epic=ui-improvements-2
kind=landing
created=2026-12-17T05:16:35Z

```landing-facts
schema=landing-facts/1
plan_id=rb-8-web-shell-and-missing-states
epic=ui-improvements-2
pr=#874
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

# Landing report — PLAN-8: web shell, trail, top bar, machine chip and the missing/empty places

PR #874 merged into `main` as `49b0029d120b68bad3405b501021471b58d213db`. Worktree removed, branch pruned, main fast-forwarded to the merge commit. Mailbox read three times: `mailbox_state: no_mailbox` (`never_delivered`, 0 items), so there was no mail rather than an empty mailbox.

## 1. Deliverables and Done-when evidence

All seven deliverables are implemented and their Done-when clauses are met. Every line below also appears in the PR body's **Test evidence** section, where the order survives a squash merge.

- **D1 — trail names the object; palette lists one entry with KindMark.** Met. Tests: `Breadcrumb.test.ts` (project, decision, report, epic+decomposition same trail, onboarding run, plan, task) and `CommandPalette.test.ts` (one entry per lifecycle object with KindMark). Order `test-first`; failing run commit `9df683fc`, output `.plan/local/plans/NO_PLAN/build-results/default/maven-2026-12-16-192647.log`. Commits `5496c7d4`, follow-ups `eb53ad6f`, `407bac7d`, `2644356f`. CC-V-04 cross-referenced, not refiled; the one-line tab title for onboarding was wired in `routes/+layout.svelte` (`eb53ad6f`).
- **D2 — top bar at 1024/390 and machine chip.** Met. Tests: `TopBar.test.ts` (button `Copy {machine}` copies bare name; hidden `Machine:` label in accessible description; connection mode on adjacent element/description not chip title; one-row markup; phone one-line and actions wrap rules via `stylesheetOf`), `Chip.test.ts`, `layout.test.ts`, e2e `mobile.spec.js`, `chrome.spec.js`, `entry.spec.js`, `work-list.spec.js` geometry test. Order `test-first`; failing run commit `9df683fc`, output `.plan/local/plans/NO_PLAN/build-results/default/maven-2026-12-16-193546.log`. Commits `5496c7d4`, `ac1005c7`, `eb53ad6f`, `407bac7d`, `50d78812`; README line 160 and `mobile.spec.js` updated.
- **D3 — list column ground/bounds and Overview project filter.** Met. Tests: `WorkListColumn.test.ts` (220 px/320 px bounds via `stylesheetOf`, ground reaches page end, inner scroll band), `OverviewView.test.ts` (project's own empty sentence, disabled Start while setup open). Order `test-first`; failing run commit `9df683fc`, output `.plan/local/plans/NO_PLAN/build-results/default/maven-2026-12-16-193546.log:3616,3650`. Commit `ae8ed3d1`; `navigation.adoc:113` states the block-size rule and both bounds.
- **D4 — missing and empty places.** Met. Tests: `BlockPalette.test.ts` (`designer.blocks.none` en/de literals, EmptyState, no search field), `DecisionView.test.ts` (`decision_not_found` block, de literals), `EpicDecompositionView.test.ts` (empty state with epics link, de literals), `PlanView.test.ts` (no Retry, Back to the plans list, de literal), `StartView.test.ts` (neutral EmptyState with act inside). Order `test-first`; failing run commit `9df683fc`, output `.plan/local/plans/NO_PLAN/build-results/default/maven-2026-12-16-194317.log:3634-4630`. Commits `a6afe25b`, `407bac7d`, `eb53ad6f`, `2644356f`.
- **D5 — one primary on empty Projects and stopped System.** Met. Tests: `ProjectExplorerView.test.ts` (one `.btn--primary`, filter/sort hidden on empty), `SystemView.test.ts` (one primary, no Upgrade offer while stopped). Order `test-first`; failing run commit `9df683fc`, output `.plan/local/plans/NO_PLAN/build-results/default/maven-2026-12-16-194317.log:4533,4630`. Commits `5496c7d4`, `a6afe25b`.
- **D6 — browser check.** Met, order `none`. Screenshot files under `.plan/temp/plan8-browser/`: `matrix-plan-{1440,1024,390}-{en-light,de-dark}.png`, `matrix-overview-filter-{1440,1024,390}-{en-light,de-dark}.png`, `trail-{plan,task,epic,decomposition,project,decision,report,overview}-1440-en-light.png`, `trail-report-object-1440-en-light.png`, `state-{decomposition-empty,decision-notfound,plan-notfound,start-noproject,overview-empty,onboarding-run,designer-palette}-{1440,1024,390}-en-light.png`, `state-{...}-{1440,1024,390}-de-dark.png` (designer palette absent at 390 in the phone layout, recorded as seen), `state-system-stopped-1440-en-light.png`, `state-system-stopped-390-de-dark.png`, `state-long-list-ground-1440-en-light.png`. One before/after trail pair: before `Work › Projects` / `Work › Decisions` (no object name); after `Projects › plan-marshall/pm-mcp-clients` and `Decisions › Resolve rebase conflict`; epic and decomposition both `Running work › pm-mcp-clients › Relay Hardening`. Seen: 390 px header 61 px, one 18 px trail line with actions same row, bottom bar 75 px, overflow 0; 1024 px header 61 px, actions right gap 24 px; 1440 px list ground bottom 1119 == plan view/doc bottom 1119, long-list scroll box 836/1325 scrollTop 489 with selected row visible; stopped System one primary and no Upgrade; empty states and de texts as pinned; all three widths no horizontal overflow.
- **D7 — narrow-layout test and scroll guard.** Met, order `mutation-after`. `WorkListColumn.test.ts` rewritten so geometry scrolls when wide (60 px) and stays 0 while narrow; mutation 1 removing `$narrowLayout` failed at commit `ae8ed3d1`, output `.plan/local/plans/NO_PLAN/build-results/default/maven-2026-12-16-195844.log:3047,3066`. `lastScrollKey` guard kept after mutation 2 removing it failed the existing keep-place case at `ae8ed3d1`, output `.plan/local/plans/NO_PLAN/build-results/default/maven-2026-12-16-200228.log:3035`.

Per-head runs: module-tests/verify green on `50d78812` (6186 tests, job `451a85cc5e5449698345144fc87e820c`); quality-gate green on `2644356f` (job `241b042baa7146a0804412b3f79b6668`); CI green on `50d78812`. Local E2E green at `eb53ad6f` (328 passed, 75 skipped); at `50d78812` two runs each passed 327 and failed one unrelated flaky spec (`designer.spec.js` validation response once; `mobile.spec.js` reason-badge once); the new shell geometry test passed in both.

## 2. Personas and skills

- Personas applied: `persona-implementer` for D1-D5 and D7; `persona-integration-tester` for D6 browser check; `persona-code-reviewer` for self-review and PR-comment triage. No deliverable declared a persona conflicting with the table.
- Domain skills per deliverable: D1-D5 `pm-dev-frontend:javascript, pm-dev-frontend:css, pm-dev-frontend:jest-testing`; D6 `pm-dev-frontend:javascript`; D7 `pm-dev-frontend:javascript, pm-dev-frontend:jest-testing`.
- `skills added: svelte-core-bestpractices, modern-web-guidance, reason: operator standing rule 2026-11-29`. Modern-web-guidance searched/retrieved with `DISABLE_TELEMETRY=1`: guides applied — `copy-button` (accessible copy name, live status, selection fallback), `css-layout` (flex one-row header with shrinkable actions), `responsive-design` (phone breakpoint rules and truncation). No `.mwgrc` committed, no dependency added.

## 3. Hypotheses and claim labels

- HYPOTHESIS VA-01 — confirmed: base `navigation/chain.ts:225-236` fallback named no open object; `buildFallbackChain` used for non-lens routes. Fixed.
- HYPOTHESIS VA-07 — confirmed: `EpicDecompositionView.svelte:401-575` had no final `else`; empty body when no epic. Fixed.
- HYPOTHESIS VA-08 — confirmed: `DecisionView.svelte:575-585` closed only known ids and showed the list for unknown ids. Fixed with `decision_not_found` detail block.
- HYPOTHESIS VA-11 — confirmed: `OverviewView.svelte:1550-1567` printed `common.filter.empty` without a query, and `:1394` offered Start while setup needed operator. Fixed.
- HYPOTHESIS top bar/chip/palette — confirmed: base `TopBar.svelte:135-142,162-169` machine was a span with title; `CommandPalette.svelte:449` had no KindMark and raw matches; phone header measured 323 px before phone truncation fix.
- HYPOTHESIS `AppRouter.svelte` routes and `ErrorState` retry — confirmed: `AppRouter.svelte:53-54,67-68`, `PlanView.svelte:2217-2224`, `StartView.svelte:1093-1094`.
- CC-V-04 and UX-P-08 cross-referenced only, not refiled.

## 4. Findings

- **Self-review round 1 (persona-code-reviewer):** (a) onboarding tab title read an unwired TitleState field — fixed in `eb53ad6f` (`routes/+layout.svelte` now supplies `onboardingProjectName`); (b) `BlockPalette` treated null/loading catalogue as empty — fixed in `eb53ad6f`; (c) shrinkable actions let the chip overflow 6 px at 390/320 px — fixed in `50d78812` (`Chip`/scroll container shrink + path basis); (d) evidence progress entries had wrong job/log references — corrected in progress file and landing/PR body; (e) browser-check matrix incomplete — completed screenshot set and recorded states. All handled; no open self-review finding.
- **CodeRabbit review `eb53ad6f`:** 5 inline minor findings — Chip hidden prefix accessibility, trail decision/report ids, decomposition project facts, chip shrink bound, report title fallback — and 1 architecture finding (palette collapsing running/ended same-id matches). All fixed in `407bac7d` / `50d78812`; each thread replied with commit `407bac7d`, resolved; review-body finding resolved by lifecycle-aware dedupe (review-gate reports 0 open body findings).
- **CodeRabbit re-review `407bac7d`:** 2 inline minor findings — epic trail label/link project mismatch, selected report fallback to another report's subject. Both fixed in `2644356f`; threads replied and resolved.
- **Sourcery (optional):** refused on monthly free-line quota (`issue_comment`, 2026-12-16T20:41Z); optional, recorded, not gating.
- **Sonar:** 0 open issues/hotspots confirmed at `50d78812`; quality gate OK (84.4% new-code coverage, 0.0% duplication).
- **CI:** build job first failed on unrelated flaky `StartScriptTest.backgroundRunPidFile` ("JUnit Failed to close extension context") in `pm-operator`; rerun of run 49973587343 passed; integration-tests and native-image passed.

## 5. Reviewers

| Reviewer | Required | Triggered | Reviewed head(s) | Outcome |
|---|---|---|---|---|
| coderabbit | yes (`quota_limited: true`, `review_complete_after_handling: true`) | `@coderabbitai review` on 2026-12-16T20:41Z; no re-trigger needed after review_complete_after_handling qualifying review on record | `eb53ad6f`, `407bac7d` (qualifying review on record with `kind=reviewed` at `407bac7d`); later heads `2644356f`, `50d78812` covered by the done exemption | reviewed; all 7 inline findings fixed/replied/resolved; review-gate `merge_allowed: true`, reason `all_handled` |
| sourcery | optional | `@sourcery-ai review` 2026-12-16T20:41Z | none | refused: monthly free-line quota; optional, not gating |

Standing review authorization not invoked: coderabbit marked `review_complete_after_handling` and a qualifying review is on record at `407bac7d`; review-gate confirmed `required_reviewers: [coderabbit]`, `unresolved_review_threads: 0`, `review_body_findings_total: 0`, `review_body_findings_handled: 0`.

## 6. Operator questions

none asked.

## 7. Rule check

- guard: none on this harness (unenforced). No guard-log lines apply (`guard_log` path `.plan/temp/guard.log`); no guard refusals.
- Spec read: `spec_source: ledger_worktree`; `spec_differ` absent (copies agree). Executor skew: `match` (`executor_version 0.1.2266`, `lane_version 0.1.2266`).
- Rules kept: Maven-only builds through resolved commands; CI through `plan-marshall:tools-integration-ci:ci`; GitHub via `ci`; commits with `Co-Authored-By: plan-marshall <noreply@cuioss.de>`; no `git stash`/`restore`/`rebase`/force-push; repo edits only in the worktree; temp files under `.plan/temp/`; no edits to the spec/orchestrator ledger; no code edits in main checkout.
- Reported violations in the run's own actions: one `ls` of `pm-mock-runtime/src/main/resources/scenarios` via shell (instead of directory read tool); several `tail`/`grep` reads of `.plan` build logs and one `curl` of the mock loopback control endpoint; these are log/control reads, not repository source edits. No edits made outside the worktree except the sanctioned `.plan/temp` progress/landing/screenshots and CI body slots under `.plan/local/plans/NO_PLAN/work/ci-bodies/`.
- Runtime stamp reason: none present; `plugin_version=unknown` from resolve (seam returned unknown).
- Base tree: none created for this run (D7 used mutation-after on the committed branch), so `cleanup_owed=false`.

## 8. Build server

- Setup preflight on worktree: `ready`. `build-routing`: `executor_in_worktree: present`, execution mode `auto`.
- Builds: 22 routed builds, all `mechanism: daemon_longpoll`, zero `in_process_fallback`, zero launch-fault retries, zero killed jobs. One daemon timeout occurred during a module-tests run (job `fa209...`) that was re-attempted; the re-run completed green (job `451a...`). No fallback entries; `--execution-mode in_process` never used as a standing setting.
- Final-head gates: verify green at `50d78812` (6186 tests); quality-gate green at `2644356f`; module-tests green at `eb53ad6f`.

## 9. Residue

- Local Playwright E2E suite at final head (`50d78812`) had one unrelated flaky failure per run (different test each time) while 327 tests passed; `work-list.spec.js` shell geometry and updated mobile/chrome/entry/start/error-pattern specs passed. CI integration/build/native-image and verify are green.
- `plugin_version` is `unknown` (runtime seam returned unknown).
- Mailbox was `no_mailbox` (never delivered), recorded as such rather than empty mail.
- Browser-check screenshots remain under `.plan/temp/plan8-browser/` (temp, git-ignored).
- No open review thread, no open review-body finding, no open Sonar issue, no operator question.
