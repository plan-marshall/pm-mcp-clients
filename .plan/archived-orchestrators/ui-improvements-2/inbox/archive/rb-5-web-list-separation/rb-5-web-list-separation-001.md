envelope_version=1
sender_type=plan
sender_id=rb-5-web-list-separation
epic=ui-improvements-2
kind=landing
created=2026-12-15T23:24:53Z

```landing-facts
schema=landing-facts/1
plan_id=rb-5-web-list-separation
epic=ui-improvements-2
pr=#866
merge_state=merged
cleanup_owed=false
deliverables_total=5
deliverables_done=5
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

# PLAN-5 Landing Report — Every list type of the web app separates its elements

PR: #866. Merge commit: `ba6e3cd47906506fbfa6c255607e4c89b7d4d082`. Spec source read: `ledger_worktree` (no `spec_differ` marker reported). Executor-skew verdict: `match` (executor `0.1.2266`, lane `0.1.2266`).

## 1. Deliverables

- **D1 — inventory of every list type, and the Audit Notary reference: MET.**
  - Done-when evidence: order `none` (no failing output captured). Test/artifact: `doc/claude_review/ux/list-separation-inventory.adoc`; the grep was re-counted at the start at `7bd903d8` (52 `.svelte` files), every file has a row (1–52), plus 17 walk surfaces (rows 53–69; 69 surfaces, 7 list families), a stated measurement method, 14 family screenshots + reports before/after pair named only and stored under `.plan/temp/5-web-list-separation/shots/` (screenshots are local, never embedded or committed). Reference: the Audit Notary page at `127.0.0.1:5173` was unreachable and the PLAN-1 seed files `.plan/temp/1_review/lists-{dark,light}.json` were gone; the inventory and this report say so and carry on with the operator's description and the VA-53 observation in `doc/claude_review/ux/visual-assessment-2026-12.adoc:659-702`. Commit: `8194d5c9` (inventory), corrected in `d821e22d`/`9a457a8b`. PR body Test evidence section carries this line.
  - Skills/persona: `plan-marshall:persona-documenter`; `pm-documents:ref-asciidoc`.
- **D2 — one separation rule in the design: MET.**
  - Done-when evidence: order `none` (no failing output captured). `doc/design/web-app/components.adoc` § Lists and rows covers all 7 families, names the existing tokens, states explicitly that no separator contrast is required and the separation is structural only, no new colour/token, no `--color-divider`, `--color-border` unchanged; section states one rule per family; linked from `doc/design/web-app/README.adoc` and names the operator's Audit Notary reference as motivation. `theme-readability` passed at `9a457a8b` (log `.plan/local/plans/NO_PLAN/build-results/pm-web-e2e/maven-2026-12-15-195616.log`). Commit: `57728ce4`, wording refined in `d821e22d`. PR body Test evidence carries this line.
  - Skills/persona: `plan-marshall:persona-documenter`; `pm-documents:ref-asciidoc`.
- **D3 — the shared pieces carry the rule: MET.**
  - Done-when evidence: order `test-first`. Tests: separator tests in `Card.test.ts`, `DataTable.test.ts`, `KeyValueList.test.ts`, `RowLink.test.ts`, `RowMenu.test.ts`, `SourceList.test.ts`, `WorkListColumn.test.ts`, `styles/lists.test.ts`; each asserts the separator class/element in markup and reads the component `<style>` through `stylesheetOf`. Failing run at `7bd903d8`, log `.plan/local/plans/NO_PLAN/build-results/pm-web-app/maven-2026-12-15-180351.log` (6 tests failed: KeyValueList, RowLink, RowMenu, SourceList, WorkListColumn, lists.test). Passed at `c2cfe677` and on the merge head `68922002` (local quality-gate `verify` green; CI Maven Build green on `68922002`). `npm run lint` and vitest suite pass through the Maven `verify` gate (6177 tests, lint and typecheck green). No new dependency or component. Commit: `c05c31d5`, review fixes `d821e22d`/`9a457a8b`/`c2cfe677`. PR body Test evidence carries the order line.
  - Skills/persona: `plan-marshall:persona-implementer`; `pm-dev-frontend:javascript`, `pm-dev-frontend:css`, `pm-dev-frontend:jest-testing`; added `svelte-core-bestpractices` and `modern-web-guidance` (reason: operator standing rule 2026-11-29).
- **D4 — the views that draw their own list use the pieces: MET.**
  - Done-when evidence: order `test-first`. Test `pm-web-app/src/lib/views/listSeparation.test.ts` (62 cases); failing run at `57728ce4`, log `.plan/local/plans/NO_PLAN/build-results/pm-web-app/maven-2026-12-15-181735.log` (61 failed); passed at `c2cfe677` and merge head `68922002` (local quality-gate `verify` green; CI Maven Build green on `68922002`). `reports.spec.js` and `work-list.spec.js` pass at `9a457a8b` in the full chromium Playwright run (log `.plan/local/plans/NO_PLAN/build-results/pm-web-e2e/maven-2026-12-15-200235.log`, 326 passed); CI green on `68922002` (Maven Build + Integration Tests). Vocabulary lint/component tests pass via the Maven gate.
  - Views changed: `ReportsView`, `InboxView`, `SystemView`, `SettingsView`, `CleanupView`, `CompletionReportView`, `EpicView`, `EpicDecompositionView`, `DecompositionReviewView`, `ProjectExplorerView`, `StartView`, `DecisionView`, `OverviewView`, `PlanView` (child tasks; process tree out of scope), `NodeNarrative`, `PlanSettingsModal`, `FindingsReviewModal`, `StepBar`, `CommandPalette`, `ChatTranscript`/`ChatTurn`, `ProjectOnboardingView` (onboarding step line), onboarding screens `screens.css`/`CompletedScreen`/`SummaryScreen`/`TokensScreen`/`ModeScreen`/`RolesReview`/`HarnessNoneScreen`/`AutoResultScreen` and the five `detail-list` status screens (`StatusScreen`, `HarnessBlockedScreen`, `ProbeFailedScreen`, `ProvidersFailedScreen`, `HarnessAddScreen`); `epic-view` merge brought no list change.
  - Views left unchanged, with reason: `AspectChoice`/`ModelsChoice`/`HarnessChoice` (choice-screen lists already satisfy the card-list rule and now apply `.card-list`), `EpicAdoptView` and `LessonPicker` (already card lists, `.card-list` applied); `ProcessDesigner`/`BlockPalette` and the plan view's process tree are out of scope: PLAN-13/PLAN-14; legacy `ChatPanel` is not the transcript (`ChatTranscript`/`ChatTurn` is); `Dialog` consequence lists and `HoldResolutionModal` facts (uses `KeyValueList` shared piece) were not named in D4; `OutlinePanel` delivers its existing rule. Stop-rule: 59 files changed across D3 and D4 (under 90); no `PLAN-5b` remainder. Commits: `f4b8859f`, fixes `d821e22d`, `9a457a8b`, `c2cfe677`.
  - Skills/persona: `plan-marshall:persona-implementer`; `pm-dev-frontend:javascript`, `pm-dev-frontend:css`, `pm-dev-frontend:jest-testing`; added `svelte-core-bestpractices`, `modern-web-guidance` (reason: operator standing rule 2026-11-29). PR body Test evidence carries the order line.
- **D5 — browser check: MET.**
  - Done-when evidence: order `none` (no failing output captured). Browser check (Playwright MCP, scenario `fully-onboarded`, `/onboarding` in `onboarding`) over routes `/`, `/overview`, `/projects`, `/decisions`, `/reports`, `/system`, `/settings`, `/start`, `/designer`, `/plans/fix-relay`, `/plans/fix-relay?chat=open`, `/epics/relay-hardening`, `/epics/relay-hardening/decomposition`, `/system/cleanup` at 1440/1024/390 px, `en`/`de`, dark/light: all pages loaded, 0 horizontal overflow reported, separator rules observed (e.g. `/reports` 26 rules / 5 report rows, `/overview` 27–28 / 6 rows, `/projects` 36 / 14 rows, `/settings` 19 / 5 rows, `/system` 90 / 13 rows); `/onboarding` StepBar 8 steps at all widths with 0 overflow; `PlanSettingsModal` opened from `/plans/fix-relay`, 9 rows and 9 separators; palette opened on `/overview` (screenshot `chat-palette__1440__*`). `theme-readability` passed at `9a457a8b` (log `.plan/local/plans/NO_PLAN/build-results/pm-web-e2e/maven-2026-12-15-195616.log`). Mock showroom offered 5 report cards and 3 project sidebar rows / 6 running-work rows; lists with fewer than five elements reflect the mock data the showroom offers, stated here as required. Before/after pair of the reports view (1440 px, dark): `.plan/temp/5-web-list-separation/shots/reports-before__1440__dark.png` and `.plan/temp/5-web-list-separation/shots/reports-after__1440__dark.png`; 14 family screenshots also under that directory. No place was observed where structure alone reads too weak (`## Recorded, not built`: none). Skills/persona: `plan-marshall:persona-integration-tester`; `pm-dev-frontend:javascript`; added `svelte-core-bestpractices`, `modern-web-guidance`.

## 2. Personas and skills

- D1/D2: `plan-marshall:persona-documenter`; skills `pm-documents:ref-asciidoc`.
- D3/D4: `plan-marshall:persona-implementer`; skills `pm-dev-frontend:javascript`, `pm-dev-frontend:css`, `pm-dev-frontend:jest-testing`.
- D5: `plan-marshall:persona-integration-tester`; skills `pm-dev-frontend:javascript`.
- skills added: `svelte-core-bestpractices`, `modern-web-guidance`, reason: operator standing rule 2026-11-29. Both were loaded late (after the CSS/Svelte edits, before this landing); no new Svelte reactivity or JavaScript logic was introduced and no guide contradicted the repo's token/CSS rules. `modern-web-guidance` search/retrieve was not needed for the token-only border rules and adds no dependency.
- A `Skills:` entry `none` was not present; all named skills resolved.

## 3. Hypotheses

- D1 Audit Notary reference hypothesis: **unverifiable/unreachable at this run** — page `http://127.0.0.1:5173/` fetch returned transport error; seed files `.plan/temp/1_review/` absent; carried on with operator's description and VA-53 as the spec requires.
- VA-53: **confirmed** — `doc/design/web-app/theme-readability.adoc:42` names `--color-border` as dividers/frames with no contrast; `:72` names 3:1 for `--control-border` only.
- VA-52: **confirmed by reading** — the named lists were gap-only/untinted: `DecisionView.svelte:2414-2418`, `NodeNarrative.svelte:327-335`, `CommandPalette.svelte:584-591`, `SettingsView.svelte:1820-1827`, `OverviewView.svelte:1820-1825` at the start.
- D3 verify-first clause: **confirmed** — re-read `theme-readability.adoc:42,:72` before D3; no separator contrast is set, structural only.

## 4. Findings

- Self-review round 1 (sub-agent `persona-code-reviewer`): 5 findings (FindingsReviewModal rules-list regression; dead shared style; inventory HoldResolutionModal/detail-list rows; D3 markup assertions; doc wording). All fixed in `d821e22d`; round 2 re-review reported 3 low findings (`.card-list` unused, remaining hand-drawn rows/class-usage test, theme rerun predates commit) — all fixed in `9a457a8b` and theme-readability re-ran green at `9a457a8b`; round 3 verification found nothing open.
- CodeRabbit PR review (2026-12-15T22:09:25Z, `9a457a8b`): 14 inline findings + 1 outside-diff finding, all valid and fixed in `c2cfe677`; each of the 14 threads replied with the commit and resolved (14/14); outside-diff (metric highlight inline padding) fixed in `c2cfe677`.
- CI: first merge-head CI run (`68922002`) failed in untouched `pm-operator` `StartScriptTest.backgroundRunWritesPidFile` (JUnit extension context close), rerun green; integration tests green.
- Local module-tests at `c2cfe677`: one run failed in untouched `pm-operator` `ConsoleDialogueTranscriptTest` (extra blank line in transcript, environment-dependent), rerun green.

## 5. Reviewers

- **coderabbit** (required, quota_limited=true, review_complete_after_handling=true): triggered 2026-12-15T20:29:22Z on `9a457a8b`; refused on quota (notice said next review 22 minutes). Under the quota policy waited 90 minutes (waited to 21:59:18Z via `ci pr wait-for-comments`, 4800s) and re-triggered 2026-12-15T22:00:12Z. Reviewed 2026-12-15T22:09:25Z (`COMMENTED`, review summary marker `final_review_risk_coverage` names `coveredCommitId` `9a457a8b`, `kind=reviewed`) with 14 inline + 1 outside-diff findings, all handled. Later heads (`c2cfe677`, `68922002`) raised no re-trigger obligation under `review_complete_after_handling` with the qualifying review on record. `review-gate --required-reviewer coderabbit` at merge head: `merge_allowed: true`, `all_handled`.
- **sourcery** (optional, quota_limited=true): triggered 2026-12-15T20:29:33Z on `9a457a8b`; refused (free open-source allowance used for the month); optional, does not gate.

## 6. Operator questions

None asked. No free-text operator messages in this run.

## 7. Rule check

- `guard: none on this harness (unenforced)`; `guard_log` `.plan/temp/guard.log` does not exist because this harness has no guard. No guard refusals.
- Rule breaks by this run: (1) one shell `grep -rlE` command was issued at the start of D1 to re-count the grep lead, which section 1 reserves to file tools; the count was confirmed with the Grep tool afterwards and is reported in the inventory; (2) the standing-constraint Svelte/Modern Web Guidance skills were loaded after the edits rather than before the first `.svelte` change (reported in §2).
- Process records: two self-review sub-agent dispatches (round 1 and round 2), no re-dispatch after round 3 was unnecessary because the three low findings were verified fixed; no killed sub-agents, no server restarts.
- `spec_source`: `ledger_worktree`; no `spec_differ` marker. `executor-skew`: `match` (executor `0.1.2266`, lane `0.1.2266`).

## 8. Build server

- Setup preflight: `ready` (`registered: true`, project root the worktree). All builds ran with default routing; each resolved `mechanism: daemon_longpoll` (builds: module-tests 10, quality-gate/verify 7, test-compile 3, Playwright verify 4; fallbacks: none / no launch-fault retry). No `killed` job.
- Routed verify timeouts: full `verify` at `d821e22d` hit `timeout_used_seconds=635` (`timeout_source=explicit`); `verify -Ppre-commit` at `9a457a8b` hit the same explicit bound. Recorded and continued with the split form at the final heads: `quality-gate`, `test-compile`, `module-tests` all green at `9a457a8b` and `quality-gate` verify green at `68922002`; `module-tests` retried once after the untouched `pm-operator` flake and green.
- Runtime stamp: `harness=opencode`, `model=deepseek-v4.1-flash/high`, `effort=high`, `plugin_version=unknown`, `executor_version=0.1.2266`; no `runtime_stamp_reason` reported.
- CI failed once on the merge head in untouched `pm-operator` test and was rerun green; `killed` jobs: none.

## 9. Residue

- `doc/claude_review/ux/list-separation-inventory.adoc` rows 65–69 were added after the first doc commit; final doc committed in `d821e22d` and merged at `ba6e3cd4`.
- No leftover plan or base worktree; cleanup done (worktree removed, local/remote branch pruned, main pulled to `ba6e3cd4`). `cleanup_owed=false`.
- `## Left for a second plan`: none (stop-rule not reached; 59 files changed across D3 and D4).
- `## Recorded, not built`: none observed in the browser check.
