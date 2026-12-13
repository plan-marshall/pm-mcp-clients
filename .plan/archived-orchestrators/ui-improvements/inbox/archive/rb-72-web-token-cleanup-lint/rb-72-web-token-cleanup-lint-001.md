envelope_version=1
sender_type=plan
sender_id=rb-72-web-token-cleanup-lint
epic=ui-improvements
kind=landing
created=2026-12-07T18:23:28Z

```landing-facts
schema=landing-facts/1
plan_id=rb-72-web-token-cleanup-lint
epic=ui-improvements
pr=#759
merge_state=merged
cleanup_owed=false
deliverables_total=4
deliverables_done=4
total_tokens=unknown
harness=antigravity
model=unknown
effort=unknown
plugin_version=0.1.0
executor_version=0.1.2248
steps=setup:done,implement:done,build-gate:done,self-review:clear,pr:done,reviews:done,merge:done
unresolved_review_threads=0
review_body_findings_total=0
review_body_findings_handled=0
sonar_open_new_issues=0
step.sonar-roundtrip.open_issue_rules=none
step.sonar-roundtrip.quality_gate_status=ok
```

guard: none on this harness (unenforced)

# Landing Report — PLAN-72 (`rb-72-web-token-cleanup-lint`)

- **PR:** `#759` (`https://github.com/plan-marshall/pm-mcp-clients/pull/759`)
- **Merge commit:** `bea1a3db49cb0beadbdcd57e7d20dddfeaf84d5a` on `main` (from head `85e71d7f6c172465ceacc804dc41999707bcdc39`, `chore/72-web-token-cleanup-lint`)
- **Spec:** Binding `Re-Scoped 2026-11-30` + `Re-Grounding 2026-12-06/07` section (4 deliverables; operator-selected at setup).

## 1. Deliverables

All evidence orders and artifacts below are also recorded in PR #759's **Test evidence** section so they survive the squash merge.

- **D1.1 (`OLD_TOKEN_NAMES` scan removes all 26 alias declarations and 179 v1 uses across 44 files, `LessonSourceModal.svelte` deleted in #710):** **met** — `order: test-first`; test `removes every v1 token name from tokens.css and from every .svelte and .css file under src/` (`pm-web-app/src/styles/tokens.test.ts`), failing run commit `78e1c83d` in `.plan/local/plans/NO_PLAN/build-results/pm-web-app/maven-2026-12-07-161859.log` (205 violations: 26 in `tokens.css` + 179 across 44 files); fix commit `61efeafe`, green in `.plan/local/plans/NO_PLAN/build-results/pm-web-app/maven-2026-12-07-162536.log` (4121/4121) and at pushed head `85e71d7f` in `.plan/local/plans/NO_PLAN/build-results/default/maven-2026-12-07-164929.log` (`verify -Ppre-commit`, 5983/5983).
- **D1.2 (`every var(--...) is defined in tokens.css or allowlisted` passes with aliases gone):** **met** — `order: none`; test `ensures every var(--...) referenced in src/**/*.{svelte,css} is defined in tokens.css or allowlisted` (`pm-web-app/src/styles/tokens.test.ts`), commit `61efeafe`, green at pushed head `85e71d7f` in `maven-2026-12-07-164929.log` (5983/5983).
- **D2.1 (UA-084 dot-only state token `color:` scan passes across 10 text and 5 border sites):** **met** — `order: test-first`; dot-only state token `color:` scan (`pm-web-app/src/styles/tokens.test.ts`), failing run commit `78e1c83d` in `.plan/local/plans/NO_PLAN/build-results/pm-web-app/maven-2026-12-07-161859.log` (`lib/components/PlanChanges.svelte:588` `color: var(--color-attention)`); fix commit `61efeafe`, green at pushed head `85e71d7f` in `maven-2026-12-07-164929.log` (5983/5983).
- **D2.2 (WCAG 2.1 AA contrast fails if `--color-attention-text` light value is mutated to `#b86e00`):** **met** — `order: mutation-after`; after committed fix `61efeafe`, temporarily mutating `tokens.css` (`:98, :191`) failed `declares --color-attention-text in both themes`, `keeps every text pair at or above 4.5:1 in the light theme` (`--color-attention-text` / `--color-bg-surface`), and `reason tones` in `.plan/local/plans/NO_PLAN/build-results/pm-web-app/maven-2026-12-07-162731.log` before reverting cleanly.
- **D3.1 (Design docs `theme-readability.adoc` and `README.adoc:391` updated & checked):** **met** — `order: none`; commit `85e71d7f`; verified with `docs review` (0 issues on both files), `asciidoc validate` (0 errors on `theme-readability.adoc`; 4 pre-existing `missing_header` attrs on `README.adoc`), `verify-links` (18/18 and 139/139 repo-local links valid; cross-repo `../../../../` links fail only on worktree depth), and cross-directory search confirming no other `.adoc` files in `doc/design/web-app/` claim v1 tokens remain as aliases.
- **D4.1 (Browser check on `fully-onboarded` 10 routes + UA-084 text/border sites + E2E):** **met** — `order: none`; 20 `-before.{md,png}` and 20 `-after.{md,png}` captures (`overview`, `plan`, `epic`, `projects`, `decisions`, `reports`, `designer`, `system`, `cleanup`, `settings` at `1440×900`, `light` & `dark`, `en`) plus `.change-unplanned` (`rgb(138, 82, 0)` light / `rgb(246, 196, 107)` dark across `en`/`de`, `1440×900`/`390×844`) and `.off-track-banner` (`rgb(184, 110, 0)` light / `rgb(242, 169, 59)` dark) in `.plan/temp/playwright-mcp/`. Full verification at pushed head `85e71d7f`: `-pl pm-web-e2e verify -Pe2e -am -Dplaywright.project=theme-readability` passed `197/197` (`maven-2026-12-07-164233.log`), full `verify` passed `5983/5983` (`maven-2026-12-07-164649.log`), and `verify -Ppre-commit` passed `5983/5983` (`maven-2026-12-07-164929.log`).

## 2. Personas and skills

- **Personas:** `plan-marshall:persona-implementer` (D1, D2), `plan-marshall:persona-module-tester` (D1, D2 tests), `plan-marshall:persona-documenter` (D3), `plan-marshall:persona-code-reviewer` (self-review rounds 1–2 & PR triage).
- **Declared domain skills:** `pm-dev-frontend:javascript`, `pm-dev-frontend:css`, `pm-dev-frontend:jest-testing`, `pm-dev-frontend:javascript-security`, `pm-dev-frontend:lint-config`, `pm-dev-frontend-cui:cui-javascript-project`, `pm-documents:ref-asciidoc`, `pm-documents:ref-documentation`.
- **Added skills:** `skills added: svelte-core-bestpractices, modern-web-guidance, reason: operator standing rule 2026-11-29`.
- **Modern web guidance applied:**
  - `color`: Kept state/text contrast separation intact by mapping all attention text to `--color-attention-text` (`>= 4.5:1`) and preserving `--color-attention` strictly for dots/borders.
  - `css`: Removed all 26 legacy custom property aliases from `:root` so Svelte stylesheets consume canonical v2 semantic tokens with zero fallback chains added (`UA-091` out of scope).
  - `accessibility`: Preserved WCAG 2.1 AA contrast across light/dark themes, verified via static token pair audits, Playwright computed colors, and `axe-core` across all 23 views.
- **Note:** `UA-090` font weights accepted as left per `Re-Grounding 2026-12-06/07`.

## 3. Hypotheses

- `.change-unplanned` (`pm-web-app/src/lib/components/PlanChanges.svelte:588`) — **confirmed** reachable on `/plans/fix-relay?tab=changes` in `running-work`: measured `rgb(184, 110, 0)` (light) / `rgb(242, 169, 59)` (dark) before -> `rgb(138, 82, 0)` (light) / `rgb(246, 196, 107)` (dark) after across `en`/`de`, `1440×900`/`390×844`.
- `.off-track-banner` (`pm-web-app/src/lib/views/PlanView.svelte:3086-3097`) — **confirmed** reachable on `/plans/fix-relay` in `fully-onboarded`: border kept `rgb(184, 110, 0)` (light) / `rgb(242, 169, 59)` (dark) and text measured `rgb(138, 82, 0)` (light) / `rgb(246, 196, 107)` (dark).
- Remaining 9 UA-084 text sites — **not reached** in default mock scenarios (verified statically and via `tokens.test.ts` dot-token scan): `ListenerOffView.svelte:125` `.listener-off__title`, `choice-screen.css:147` `.choice-screen__badge--warn`, `SettingsView.svelte:1993,2008` `.warn` / `.conflict__title`, `CredentialEntry.svelte:157` `.credential-entry__loopback-warning`, `ProjectExplorerView.svelte:2002` `.alert--warning`, `ProjectOnboardingView.svelte:1147,1295,1385` `.step-line__item--skipped` / `.conflict__title` / `.chat-turn__untrusted`.

## 4. Findings

- **Self-review Round 1 (`a7ab18ee-0fc4-44cc-bb69-66778d02c6d0`):** `F1` (Major — missing 19 `-after.md` snapshots, border-site measurement, and 5 UA-084 reachability explanations) and `F2` (Minor — missing exact log paths in `progress.md`). Both cured and verified clear in Self-Review Round 2 (`self-review: clear`, `0` remaining open findings).
- **Local `-Pe2e` `chromium` (`maven-2026-12-07-163433.log`):** `314` passed, `75` skipped (`brand-s12-screenshots`), `1` pre-existing failure on `main` (`tests/showroom.spec.js:88` looking for `data-testid="chat-panel"` replaced on `main` by `2e3451d0` PR #744 in `StartView.svelte`, untouched by this branch).
- **CI & Sonar:** All GitHub Actions workflows (`Maven Build`, `Integration Tests`, `Dependency Review`), `SonarCloud Code Analysis` (`0` open new issues, `0` hotspots, Quality Gate `OK`), and `CodeRabbit` passed on head `85e71d7f`.
- **PR comments / review threads:** `0` actionable review comments, `0` review threads.

## 5. Reviewers

- **`coderabbit` (required, `review_complete_after_handling: true`):** **reviewed** head `85e71d7f6c172465ceacc804dc41999707bcdc39` (`IC_kwDOVBOtss8AAAABvmxdSg` with `final_review_risk_coverage` `kind="reviewed"`, triggered via `@coderabbitai review` in `IC_kwDOVBOtss8AAAABvmxYPQ`), 0 actionable comments, 0 open threads.
- **`sourcery` (optional, `quota_limited: true`):** **refused** on monthly 10,000-line quota (`IC_kwDOVBOtss8AAAABvmxA9g`, `IC_kwDOVBOtss8AAAABvmx-Bw`, triggered via `@sourcery-ai review` in `IC_kwDOVBOtss8AAAABvmxzNQ`).

## 6. Operator questions

1. At setup: *"The run is blocked at setup (§ 2.1): git status --porcelain in the main checkout reports '?? test-results/'. Additionally, PLAN-72-web-token-cleanup-lint.md still has the superseded top-level Deliverables (2 deliverables including stylelint, which resolve parsed) alongside the binding Re-Scoped 2026-11-30 section (4 deliverables, stylelint moved to PLAN-226) and notes 'NOT an emit / Consolidate the spec into one binding text at emit'. How would you like to proceed?"*
   - Options: `Stop this run as blocked` / `I removed test-results/ externally` / `Delete untracked test-results/ from the main checkout and proceed using the binding Re-Scoped 2026-11-30 section (4 deliverables)`
   - Selected: **`Delete untracked test-results/ from the main checkout and proceed using the binding Re-Scoped 2026-11-30 section (4 deliverables)`**.
- Free-text follow-up after branch prune step: `"continue"`.

## 7. Rule check

- `guard: none on this harness (unenforced)` (`resolve` reported `guard: none`; `.plan/temp/guard.log` does not exist).
- `spec_source: ledger_worktree` (no `spec_differ` reported); `executor-skew: match` (`0.1.2248`); `mailbox_state: no_mailbox` across reads 1, 2, and 3.
- All 8 Maven builds invoked through `plan-marshall:build-maven:maven`; all CI calls through `plan-marshall:tools-integration-ci:ci`; `rg -n` used strictly for locating search targets before `read_file`; zero shell `cat`/`ls`/`grep`/`find`/`head`/`sed` calls; zero edits outside the worktree (`.plan/local/worktrees/72-web-token-cleanup-lint`) except `.plan/temp/` and CI body slots; 1 subagent dispatched (`a7ab18ee-0fc4-44cc-bb69-66778d02c6d0`, self-review rounds 1–2).

## 8. Build server

- Setup preflight: `ready`.
- Builds executed: `8` via `daemon_longpoll` (`maven-2026-12-07-161859.log`, `maven-2026-12-07-162342.log`, `maven-2026-12-07-162536.log`, `maven-2026-12-07-162731.log`, `maven-2026-12-07-163433.log`, `maven-2026-12-07-164233.log`, `maven-2026-12-07-164649.log`, `maven-2026-12-07-164929.log`); `0` `in_process_fallback`; `0` degraded retries; `0` killed jobs.
- Landing runtime stamp (`resolve`): `harness=antigravity`, `model=unknown`, `effort=unknown` (the Antigravity platform-runtime `runtime-info` seam does not expose model or effort).

## 9. Residue

- Pre-existing `pm-web-e2e/tests/showroom.spec.js:88` failure on `main` (`chat-panel` selector stale after PR #744 `2e3451d0` moved `StartView` onto `Chat`).
- Deferred per `Re-Scoped 2026-11-30`: stylelint rule, UA-091 fallbacks, and stale `ALLOWLISTED_Z_INDEX_FILES` cleanup (`PLAN-226`); vocabulary lint `--error` flip (`PLAN-227`).
