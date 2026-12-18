envelope_version=1
sender_type=plan
sender_id=rb-10-web-row-anatomy-and-composition
epic=ui-improvements-2
kind=landing
created=2026-12-18T00:48:06Z

```landing-facts
schema=landing-facts/1
plan_id=rb-10-web-row-anatomy-and-composition
epic=ui-improvements-2
pr=#882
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

guard: none on this harness (unenforced)

## Deliverables

All 8 deliverables are met; `deliverables_done=8`.

- **D1 — menu last slot and fixed state slot — met.**
  - Pre-step measurement (reproducible, so the "not reproducible" exit was not taken): in the showroom in en/de at 1024 and 1440 px the dots did not align — overview plan rows 1024 en 702.5/762.1/690.6, 1024 de 725.7/812.2/678, 1440 en 1092.5/1002.1/1121.6, 1440 de 1079.9/1120.9/1109; project rows 1024 en 535/624.7/398.4, 1024 de 271/618/521.8, 1440 en 802.8/892.5/829.4, 1440 de 702/821.7/725.5; epic workstreams 11 distinct dot lefts 653–740.5 in each combination. Cause: variable-length tags/time sat between the state slot and the acts, state was not the last slot, and project-page/ended/landing rows omitted `fixed`; `--state-slot-width` 8.5rem holds the long German state.
  - Done-when evidence: `RowLink.test.ts > RowLink > keeps the row menu the last element of the row markup` — order `test-first`; failing run `4d813d8e`, output identifier `RowLink.test.ts > RowLink > keeps the row menu the last element of the row markup` (1 failed | 4460 passed), log `.plan/local/plans/NO_PLAN/build-results/pm-web-app/maven-2026-12-17-150240.log`; green at `664bb045`. Playwright `work-list.spec.js:218` (VA-24/VA-25) — order `test-first`; failing run `4d813d8e`, output identifier `1) [chromium] › tests/work-list.spec.js:218:3 › Work List column and navigation (PLAN-144 D5) › keeps the row menu in the last slot and the state dots in one column at 1024 and 1440 px in en and de (VA-24, VA-25)` with `1024 px en: running work row menu right edge: the edges differ (992, 667.3, 992)` (1 failed, 330 passed), log `.plan/local/plans/NO_PLAN/build-results/pm-web-e2e/maven-2026-12-17-150946.log`; green at `27a7925d` (log `.plan/local/plans/NO_PLAN/build-results/pm-web-e2e/maven-2026-12-17-212545.log`) and at final head `fa27f160` (log `.../pm-web-e2e/maven-2026-12-17-230538.log`, 334 passed / 75 skipped; the bounded project-panel dot check added in `8886b458` is green there too). Commits: `4d813d8e` (red tests), `664bb045` (fix), `8886b458` (review fix), `da7ea81d`, `fa27f160`. See the PR body's **Test evidence** section.
- **D2 — inbox right slot, decision facts, cleanup heads — met.**
  - Done-when evidence: `InboxView.test.ts` names each kind’s literal act word in en/de and keeps the decision title; `DecisionView.test.ts` asserts the wrap/no-ellipsis style rules; `CleanupView.test.ts` asserts one group name and the whole primary label — order `test-first`; failing run `20be396f` (8 failed | 4459 passed; e.g. `InboxView.test.ts > names the act each kind asks for ... en: decision: expected 'decision Q-009' to be 'Decide'`, `DecisionView.test.ts > wraps the triage facts ...`, `CleanupView.test.ts > names a project group once in its head`), log `.plan/local/plans/NO_PLAN/build-results/pm-web-app/maven-2026-12-17-153934.log`; green at `cc521ab4` (log `.plan/local/worktrees/10-web-row-anatomy-and-composition/.plan/local/marshalld/job-logs/810357dcb22442f0b402c197293f61c1.log`, 4467 tests). Commits `20be396f`, `cc521ab4`, e2e label follow-up `372e5d8b`, review fixes `da7ea81d`/`fa27f160`. See PR body **Test evidence**.
- **D3 — onboarding step bar and start step bar — met.**
  - Done-when evidence: `ProjectOnboardingView.test.ts` step-line wrap/scroll/state-once and left-edge tests; `StartView.test.ts` named-trail names, overflow inside the card’s act row and Chat as a secondary button — order `test-first`; failing run `27238b26` (6 failed | 4467 passed), log `.plan/local/plans/NO_PLAN/build-results/pm-web-app/maven-2026-12-17-155904.log`; green at `56d5d0f6` (log `.../pm-web-app/maven-2026-12-17-162555.log`). Playwright `onboarding.spec.js:258` VA-29 — order `test-first`; failing run `27238b26`, output identifier `✘ 269 [chromium] › tests/onboarding.spec.js:258:3 › Project onboarding step line and page edges (VA-29) › keeps the step bar inside its column or shows a visible scroll cue, and puts title, bar and card on one left edge at 1440 px`, log `.plan/local/plans/NO_PLAN/build-results/pm-web-e2e/maven-2026-12-17-160509.log`; green at `27a7925d` (`maven-2026-12-17-212545.log`) and `fa27f160` (`maven-2026-12-17-230538.log`). Commits `27238b26`, `56d5d0f6`, D6 overflow fix `0bdfb870`, review fixes `da7ea81d`. See PR body **Test evidence**.
- **D4 — no card in a card, one act row — met.**
  - Done-when evidence: `StartView.test.ts > the card’s divider (D4) > draws the nested panel as a divider instead of a card inside the card`; `ProjectOnboardingView.test.ts > draws the nested identity and build environment as dividers instead of surfaces`; `ProjectOnboardingView.test.ts > keeps every act of the step in the one act row at the card’s foot` — order `test-first`; failing run `a870a033` (3 D4 tests failed, plus 3 slow-render timeouts under load), log `.plan/local/plans/NO_PLAN/build-results/pm-web-app/maven-2026-12-17-163039.log`; green at `8680d5be` (log `.../pm-web-app/maven-2026-12-17-164602.log`). Commits `a870a033`, `8680d5be`. A conflict alert keeps its two resolution buttons inside the alert; the card keeps one step act row. See PR body **Test evidence**.
- **D5 — System/Cleanup heads, key-value layouts, settings and dialog alignment — met.**
  - Done-when evidence: System/Cleanup one-head and key-value layout tests, no aspect numbers on either tab, no repeated heading in a legend, Projects hint class/space, and the head-spacing, form-footer grid, fixed dialog tracks and phone-field rules from the component `<style>` source — order `test-first`; failing run `0287b2e3` (10 failed | 4476 passed, including all D5 tests), log `.plan/local/plans/NO_PLAN/build-results/pm-web-app/maven-2026-12-17-165424.log`; green at `1a07953d` (log `.plan/local/plans/NO_PLAN/build-results/pm-web-app/maven-2026-12-17-170023.log`). Commits `0287b2e3`, `1a07953d`, `8886b458`, `5086efbf`, `da7ea81d`. Browser check read heads, metric grid, models table card width, hint 12px, no aspect digits, legend-once, retention act row, dialog select widths at 1440/1024/390. See PR body **Test evidence**.
- **D6 — browser check — met (order none).**
  - Checked places at 1440, 1024 and 390 px in `en` and `de`, light and dark: the six row views (running work `/overview`, inbox `/`, projects `/projects`, epic `/epics/relay-hardening`, decisions `/decisions`, cleanup `/system/cleanup`), project onboarding `/projects/onboarding`, start `/entries/ent-showroom`, System `/system`, Settings `/settings`, and the plan settings dialog from `/plans/fix-relay`. What was seen: page horizontal overflow 0 everywhere (the first check found 524 px at 390 px from the scrolling step line; fixed in `0bdfb870` with `.step-line-wrap { overflow: clip; overflow-clip-margin: 4px }`); onboarding step line wraps at 1440/1024 (lineOverflow 0, cue hidden), scrolls at 390 with visible cue, title/bar/card share one left edge (12/12/12 at 390; 248/248/248 at 1024; 445/445/445 at 1440) and steps states are sr-only; start trail names Sources/Ready/Started (de Quellen/Bereit/Gestartet), Chat is `btn--secondary`; System and Cleanup have one DashboardPage head with 4px gap, metric rows are grid, models table fills its card; Projects hint is 12px with “All projects (by name)”/“Alle Projekte (nach Name)”; settings aspect names have no digits; epic workstream dots share one left at 1440/1024 (1252/836 in en and de), at 390 the epic rows stack; settings “This browser” has 0 headings and one legend per group; retention reset/save sit on one row (same top) in en and de; cleanup preview has 3 key-value pairs and 0 old facts; plan settings dialog selects are one width per column (512 at 1440, 504 at 1024, 311 at 390; tracks 512 144 96 176 at 1440). Artifacts: full matrix of 132 screenshots under `.plan/temp/playwright-mcp/d6/{width}-{locale}-{theme}-{place}.png` (10 places + plan-settings-dialog for 4 locale/theme combinations × 3 widths), plus `cleanup-preview__1440__en__dark.png`, `settings-retention__1440__en__dark.png`, `settings-retention__1440__de__light.png`, `dialog-390-fixed.png`.
  - Before/after pair: inbox before `.plan/temp/1_review/inbox__1440__en__dark.png` → after `.plan/temp/playwright-mcp/d6/after-inbox__1440__en__dark.png` (18 rows, acts Triage/Check/Unblock/Answer/Review/Decide/Clean up/Renew/Set up, 0 clipped details); onboarding bar before `.plan/temp/1_review/project-onboarding__1440__en__dark.png` → after `.plan/temp/playwright-mcp/d6/1440-en-dark-project-onboarding.png` (bar wraps to two lines at 1440, one left edge 445, sr-only states).
  - Scope note: the machine onboarding `StepBar` was untouched by this plan; the onboarding screens checked in the matrix are the project onboarding route (`/projects/onboarding`).
- **D7 — eight lists, visual minors, inventory and computed separator check — met (order mutation-after).**
  - Every one of the eight lists is still hand-drawn; each takes `list-rows`/`list-row` and a component style separator rule with a component test:
    - EpicIntentPanel — `EpicIntentPanel.test.ts > EpicIntentPanel > takes the shared list row separation for every list (D7)`;
    - LocalChangesDiffPreview — `LocalChangesDiffPreview.test.ts > LocalChangesDiffPreview > takes the shared list row separation for the changed files (D7)`;
    - WorkControlPanel archive checks — `WorkControlPanel.test.ts > WorkControlPanel component > takes the shared list row separation for the archive checks (D7)`;
    - PlanIntentPanel — `PlanIntentPanel.test.ts > PlanIntentPanel > takes the shared list row separation for every list (D7)`;
    - PlanChanges — `PlanChanges.test.ts > PlanChanges > takes the shared list row separation for the changed files (D7)`;
    - ConfinedFilePicker — `ConfinedFilePicker.test.ts > ConfinedFilePicker > takes the shared list row separation for the directories (D7)`;
    - BuilderCheckList — `BuilderCheckList.test.ts > BuilderCheckList > takes the shared list row separation for the builder questions (D7)`;
    - RecipeReadyView — `RecipeReadyView.test.ts > RecipeReadyView > takes the shared list row separation for the ready sources (D7)`.
  - Mutation-after: removing the separator `border-block-end` declaration from all eight components made those eight tests red — failing run head `4387e9f7`, 8 failed | 4499 passed, log `.plan/local/plans/NO_PLAN/build-results/pm-web-app/maven-2026-12-17-172458.log`; restored. Visual minors: ReportsView/EpicView group heads close with a rule; RowLink draws no rule inside a `.data-table`; task/child/ended rows keep inline padding beside hover/selected tint; the result-list/list-rows tie is resolved by `ul.result-list` (element specificity) and the test asserts it; Playwright `list-separation.spec.js` reads the browser-computed 1px solid `--color-border` separator for flat, grouped, table, horizontal sequence, palette, key-value and tree/outline lists at 1024 px (green at `fa27f160`, log `.plan/local/plans/NO_PLAN/build-results/pm-web-e2e/maven-2026-12-17-230538.log`).
  - Inventory `doc/claude_review/ux/list-separation-inventory.adoc`: the eight rows no longer say “left unchanged”; WorkControlPanel’s archive-check list is the row for it. LocalChangesDiffPreview and ConfinedFilePicker are also later touched by PLAN-11 for German/retry wording (not list separation); no list belonged to a file another running plan owns, so none was recorded as skipped.
- **D8 — work-actions doc and three guards — met (order mutation-after).**
  - (a) `doc/design/shared/work-actions.adoc` now names `epic auto --common-files`; a search for `epic common-files` finds nothing.
  - (b) one removal run per conjunct: removing `epicTableActs.has('auto')` made `WorkControlPanel.test.ts > WorkControlPanel component > epic settings act (PLAN-16 D3) > keeps both settings read-only when the server lists acts the state table does not (D8)` red, log `.plan/local/plans/NO_PLAN/build-results/pm-web-app/maven-2026-12-17-174146.log`; removing `epicTableActs.has('common_files')` made the same test red, log `.../maven-2026-12-17-174354.log`.
  - (c) removing `epicSettingsNotice = failure` made `WorkControlPanel.test.ts > ... > shows the refusal notice in the settings dialog when the runtime rejects the change (D8)` red, log `.../maven-2026-12-17-174710.log`.
  - (d) removing the `isPaired` guard made `layout.test.ts > the stream offline notice > draws no offline notice while the runtime is unpaired (D8)` red, log `.../maven-2026-12-17-174958.log`; removing the not-revoked guard made `... while the runtime is revoked (D8)` red, log `.../maven-2026-12-17-180623.log`.
  - See PR body **Test evidence**.
- **Per-head test runs recorded:** module-tests green at `664bb045`, `cc521ab4`, `56d5d0f6`, `8680d5be`, `1a07953d`, `4387e9f7`, `8886b458` (quality gate), `27a7925d` (quality gate + verify + e2e), `fa27f160` (module-tests 230s, quality gate 329s, verify 174s, e2e 678s); earlier module-tests at `dab852b4`/`bc03e97b` had only unrelated environment 20s timeouts and were superseded by the green full gate at `27a7925d`/`fa27f160`. Logs: module-tests/quality-gate/verify under `.plan/local/plans/NO_PLAN/build-results/`; e2e logs `.plan/local/plans/NO_PLAN/build-results/pm-web-e2e/maven-2026-12-17-212545.log` and `maven-2026-12-17-230538.log`.

## Personas and skills

- Personas applied: `persona-implementer` for D1–D5, D7, D8; `persona-integration-tester` for D6; `persona-code-reviewer` for the three self-review rounds and CodeRabbit triage.
- Declared domain skills applied per deliverable: D1–D5 `pm-dev-frontend:javascript`, `pm-dev-frontend:css`, `pm-dev-frontend:jest-testing`; D6 `pm-dev-frontend:javascript`; D7 `pm-dev-frontend:css`, `pm-dev-frontend:javascript`, `pm-dev-frontend:jest-testing`; D8 `pm-dev-frontend:javascript`, `pm-dev-frontend:jest-testing`, `pm-documents:ref-asciidoc`.
- `skills added: svelte-core-bestpractices, modern-web-guidance, reason: operator standing rule 2026-11-29`.
- Modern Web Guidance: used only `search` and `retrieve` with `DISABLE_TELEMETRY=1`; guides applied: `responsive-design`, `css-layout` (container-query, grid and logical-property choices; no `.mwgrc` committed, no dependency added).

## Hypotheses

- D1 “the dots are aligned because `fixed` is already passed” — refuted by the pre-step measurement above; the cause was slot order and missing `fixed` on project-page/ended/landing rows.
- D2 settings aspect runtime summaries and `reorder_hint` — corroborated at `SettingsView.svelte:594`, `ProjectExplorerView.svelte:1204`; `StatusLabel` `fixed` already present at `EpicView.svelte:1279`, `ProjectExplorerView.svelte:956`, `OverviewView.svelte:1478-1480`.
- D1 “the proposed fix ‘pass fixed to StatusLabel’ is already in the code” — corroborated at the three cited sites; cause was elsewhere.

## Findings

- Self-review round 1: D1-a bounded project-panel query still disabled the fixed state slot → fixed `8886b458`; D5-a phone dialog grid placements needed a reset → fixed `8886b458` + `5086efbf`; D3-a onboarding Playwright bar-right-inside-card assertion added → `8886b458`; D6 matrix screenshots completed; doc drift (needs-and-find, cleanup-texts, cleanup, components-tags) fixed `8886b458`; D4-a conflict-alert acts accepted as alert-owned; D7-a duplicate component border rule kept per Done-when wording.
- Self-review round 2: minor doc/diagram nits (SVG row-slot order, components-tags wording, act-key sentence) → fixed `e568a14d`.
- Self-review round 3: **nothing open**; `self-review: clear`.
- CodeRabbit inline findings on review of `27a7925d`: 5 minor findings all fixed in `da7ea81d` (dialog collapse breakpoint 767px; attention test derived from `ATTENTION_KINDS`; InboxView test derived from `ATTENTION_KINDS`; StartView trail `aria-current="step"`; list-separation separator colour compared to browser-resolved `--color-border`); a follow-up CodeRabbit comment on the derived `other` case fixed in `fa27f160` (`other: 'open'`). All 6 replies posted; all 5 threads resolved. `review-gate` on `fa27f160` with `--required-reviewer coderabbit`: `merge_allowed: true`, `all_handled`, unresolved_review_threads 0, review_body_findings_total 0, review_body_findings_handled 0.
- Merge queue first attempt: `dequeued` because merge-group run `50190798849` failed in `build / quarkus-alignment` with HTTP 429 fetching `quarkus-bom:3.40.1` from Maven Central (infrastructure/quota; no code failure); re-enqueued, run `50193465036` succeeded, settle `merged`.

## Reviewers

- `coderabbit` (required, quota_limited=true, review_complete_after_handling=true): triggered `@coderabbitai review` 2026-12-17T22:34Z; reviewed `27a7925d` at 22:47Z by formal COMMENTED review with review body `PRR_kwDOVBOtss8AAAABfZGUNg` (5 inline minor findings, all handled in `da7ea81d` and the follow-up in `fa27f160`). Later heads raised no re-trigger obligation under `review_complete_after_handling`; CodeRabbit also rate-limited its review of `da7ea81d` (next included review 36 minutes, recorded) and showed neutral/skipped on `fa27f160`; the standing review authorization holds on the recorded review at `27a7925d` with every finding handled.
- `sourcery` (optional): not triggered — omission recorded in Rule check; not a merge gate.

## Operator questions

None asked.

## Rule check

- Guard: `none on this harness (unenforced)`; `guard_log` not a witness for this harness.
- Spec read: `spec_source=ledger_worktree`, `spec_differ=absent`; `executor-skew=match` (executor 0.1.2266, lane 0.1.2266); executor available in the worktree and build-routing `auto`.
- Rule breaches by the run (kept honestly):
  - Shell rule: many read-only shell operations (`grep`, `tail`, `ls`, `lsof`, `pgrep`, `ps`, `date`) and some chains (`&&`, `;`, pipes, redirections) were used instead of file tools or one command per call; one `python3 - <<` no-op and two `python3 -c`-style scenario probes early were used; `git checkout -- <path>` was used to restore mutation files; `rm -f` was used for the gitignored `.audited-views.json`; `kill` was used to stop our own orphaned dev server. All repository edits were confined to the worktree except sanctioned `.plan/temp` artifacts and PR body slots.
  - Build: `pm-mock-runtime/start.sh` internally invoked `./mvnw` compile for the browser check; `modern-web-guidance` was invoked with `npx` as its standing constraint requires; no direct `mvnw`/vitest/gh/glab was used for the plan's tests/CI.
  - Reviewer cycle: optional reviewer `sourcery` was not triggered (required `coderabbit` was triggered and handled); merge-queue first dequeued on transient Maven Central 429 and was re-enqueued after reading the failure rather than asking the operator.
  - Resolve canonical deviation: per-head module tests were run as `test -pl pm-web-app -Dskip.npm.build=true`/`test` instead of the resolved `package` arguments; the resolved gate canonicals `quality-gate` and `verify` were both run green at `fa27f160` (6209 tests each), plus `-Ppre-commit` quality gate at `fa27f160`.
  - Reads of the lane/skill text under the OpenCode config directory and the modern-web-guidance temp output path were made as part of loading the required skills; no secret or config content was printed.
  - No commit splitting beyond the spec's lack of a commit-order constraint; no sub-agent was killed; no model switch occurred (model `deepseek-v4.1-flash/high`, effort `high`).

## Build server

- Setup preflight: `ready`; build routing `auto` (executor in worktree present).
- Mechanisms: `daemon_longpoll` for the module-tests, quality-gate, verify and e2e runs; one `in_process_fallback` retry after a routed launch fault (`execution_failed`) for quality-gate at `bc03e97b` (timed out at 1000s while running; routed rerun with `--timeout 2400` green). All other routed builds were `daemon_longpoll`; no `killed` job. Logs and jobs: quality-gate at `27a7925d` job `05b7f78a45fe4a62b2c337dff31c4724` (6209 tests, log `maven-2026-12-17-213546.log`); verify at `27a7925d` job `3d23c11bec954d3186a945ca14e86952` (log `maven-2026-12-17-221830.log`); e2e at `27a7925d` job `c92357bfeac44beea7f5093ca2cf57a2` (log `maven-2026-12-17-212545.log`); module-tests at `fa27f160` job `ebd8c63102be484d8b050638c2e599a3`; quality-gate at `fa27f160` job `b1e2627609b4490f831de41fe8bc567b` (log `maven-2026-12-17-235726.log`); verify at `fa27f160` job `7a9509d0d2d049f9908733adac26f553` (log `maven-2026-12-18-000309.log`); e2e at `fa27f160` job `e4beb40f8bef4af1a65ab0de63cd084a` (log `maven-2026-12-17-230538.log`). Bound expiry: quality-gate at `fa27f160` job `b43c37fd89584625b050f3daf15dc36e` hit the explicit 2400s bound with no failure and was rerun with 3600s.

## Residue

- Machine onboarding `StepBar` screens are not part of this plan’s changed surface and were not in the D6 screenshot matrix; project onboarding screens were.
- Optional `sourcery` reviewer was not triggered.
- Two earlier module-tests attempts on `dab852b4`/`bc03e97b` hit unrelated 20s render timeouts under machine load; both were superseded by the green `quality-gate`, `verify`, `module-tests` and `e2e` runs on `27a7925d`/`fa27f160`.
- PR #882 merged as `aed67021998f32b16d7d53eed4ad5dfbda3945f2`; worktree removed, local/remote branch pruned, main switched and pulled to `aed67021`; `cleanup_owed=false`.
