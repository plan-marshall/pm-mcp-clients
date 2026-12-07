envelope_version=1
sender_type=plan
sender_id=rb-73-web-text-guard-failing
epic=ui-improvements
kind=landing
created=2026-12-07T09:59:46Z

# Landing: PLAN-73 — Text Guard Failing Mode & BrowserSettingsView Audit

- **Plan:** `73-web-text-guard-failing` (epic `ui-improvements`)
- **PR:** https://github.com/plan-marshall/pm-mcp-clients/pull/757 (`#757`)
- **Merge commit:** `4450c870cab9a17cb98c887af2527c9f705d2240` (`main`, merge-group run `47793906765`)
- **Branch commits (in order):**
  1. `d694ba5f` — `fix(e2e): declare and audit BrowserSettingsView in theme-readability (D3)`
  2. `b558c593` — `fix(web): eliminate remaining text-guard baseline violations and narrow state-id (D1)`
  3. `a50f7a12` — `test(e2e): switch text guard to failing mode and remove baseline (D2)`
  4. `96240b6a` — `fix(e2e): narrow state-id structurally and harden text-guard inline scan`
  5. `cec0348d` — `fix(web,e2e): address CodeRabbit review findings`
  6. `8806d233` — `fix(web): address CodeRabbit follow-up on ChatMarkdown and ProcessDesigner`

## Summary of Changes

- **D3 (`BrowserSettingsView` audit):** Added `BrowserSettingsView` coverage to `theme-readability.spec.js` (visiting `/settings?tab=browser` in `de` & `en` and across all 6 light/dark viewport contrast matrix checks) and later replaced the manual `DECLARED_VIEWS` inventory with dynamic discovery from `pm-web-app/src/lib/views/*.svelte`.
- **D1 (Remaining violations & PLAN-01 review gaps):**
  - Added `unit.git.stage-and-commit`, `unit.landing.open`, and `unit.axis.landing` keys to `pm-api/src/main/resources/messages/common.{en,de}.properties`.
  - Updated `ProcessDesigner.svelte` and `BlockPalette.svelte` to render catalogue names beside `<code>` unit/block identifiers, gated `hasUnitIn($messagesStore, ...)` reactively on `$messagesStore`, marked DSL tokens with `data-dsl-token="true"` (`frontmatter-icon`, `unit-remove-*`, `block-insert-*`, `block-detail-insert`) and workflow source buffers with `data-code-editor="true"`, and raised `@container designer` two-pane threshold to `min-width: 45rem` (matching `ProcessDesigner.test.ts`).
  - Narrowed `state-id` structurally via `isHostOrCoordinateToken` (`://`, `@`, leading `/path`, `:[a-z0-9_-]`) without an allowlist, leaving 2- and 3+-segment catalogue keys guarded (`common.action.save`, `reports.title.summary/help`, `dev.components`).
  - Extended `textGuard.js` to scan `[aria-label]` and `[title]` attributes, check `[data-dsl-token]` consistently in `isChipOrCode`, flush contiguous inline phrasing runs at CSS block/skipped/chip boundaries via `scanContainerInlineRuns`, keep code-editor `placeholder`/`aria-label`/`title` scanned while skipping buffer contents, and documented `.chip`/`.badge`/`.tag` and `ThemeChoice.svelte` / CC-F-05 resolution.
  - Marked model-written content with `data-model-text` on `PlanView.svelte` tool calls, `CompletionReportView.svelte`, `ChatTurn.svelte`, and `ChatMarkdown.svelte` leaf blocks (preserving `.chat-markdown__code-head` controls).
  - Added inner readiness anchors across all 7 bare-container `GUARD_JOURNEYS` plus `BrowserSettingsView`.
- **D2 (Failing mode):** Deleted `pm-web-e2e/tests/text-guard-baseline.json`, removed baseline comparison/bootstrap code, and switched `theme-readability.spec.js` `Text Guard` to strict zero-violation failing mode; updated `.claude/skills/theme-readability/SKILL.md`.

## Test Evidence & Builds

- **D3 (`test-first`):**
  - Pre-fix `FAIL` (`e061d663`): `verify -Pe2e -pl pm-web-e2e -am -Dplaywright.project=theme-readability -Dpm.mock.webPort=20730 -Dpm.web.port=20731` (`maven-2026-12-07-063129.log`, 191 passed, 1 failed on `Declared View Coverage Guard`).
  - Post-fix `PASS` (`d694ba5f`): `theme-readability` (`maven-2026-12-07-063932.log`, 198 passed; `BrowserSettingsView (de/en): 0 - none`).
- **D1 (`none`):**
  - `PASS` (`b558c593`): `verify -pl pm-api,pm-web-app` (1602 tests); `theme-readability` (`maven-2026-12-07-074913.log`, 198 passed, all 24 views `0 - none` in `de` & `en`).
  - `PASS` (`96240b6a`): `verify -pl pm-api,pm-web-app` (1602 tests); `theme-readability` (`maven-2026-12-07-084832.log`, 197 passed); `text-guard.spec.js` (6 passed).
  - `PASS` (`cec0348d`): `verify -pl pm-api,pm-web-app` (1602 tests); `theme-readability` (`maven-2026-12-07-091150.log`, 197 passed); `text-guard.spec.js` (6 passed).
  - `PASS` (`8806d233`): `verify -pl pm-api,pm-web-app` (`f84179a8a74c415382dfe90b71ed204b`, 1602 tests); `theme-readability` (`maven-2026-12-07-093408.log`, 197 passed).
- **D2 (`mutation-after`):**
  - `PASS` (`a50f7a12`): `theme-readability` failing mode without baseline (`maven-2026-12-07-080112.log`, 197 passed); `PASS` (`8806d233`: `maven-2026-12-07-093408.log`, 197 passed).
  - `FAIL` (expected, `mutation_probe_enum` in `BrowserSettingsView.svelte` over `a50f7a12`, reverted): `theme-readability` (`maven-2026-12-07-080654.log`, 2 failed: `BrowserSettingsView (de/en): raw-enum: mutation_probe_enum`).
- **CI (PR #757, commit `8806d233`):** `Maven Build` (`build (25)`, `build (27)`, `quarkus-alignment`, `sonar-build`), `Integration Tests`, `SonarCloud Code Analysis`, `Dependency Review` all passed. (`CodeRabbit`: 7 threads resolved & verified addressed in `cec0348..8806d23`; `Sourcery review`: skipped due to monthly line quota.)

## Browser Visual Checks

- Captured Playwright MCP before (`e061d663` + D3) and after (`a50f7a12`) snapshots & screenshots under `.plan/temp/playwright-mcp/` on ports `20730`/`20731` across `fully-onboarded`, `designer`, and `running-work` (`en`/`de`, `light`/`dark`, `1440x900`, `720x900`, `390x844`).

## Process & Rule Compliance

- **Skills loaded:** `svelte-core-bestpractices`, `modern-web-guidance` (skills added: `svelte-core-bestpractices`, `modern-web-guidance`, reason: operator standing rule 2026-11-29). Applied `responsive-design` and `size-aware-styling` for `ProcessDesigner` container query threshold and layout checks (`DISABLE_TELEMETRY=1`).
- **Harness guard:** `guard: none` on this harness (unenforced).
- **Mailbox reads:** read #1 (setup, `count=0`), read #2 (pre-PR, `count=0`), read #3 (pre-merge, `count=0`) — all `mailbox_state=no_mailbox`, `delivery_state=never_delivered`.

## Landing Facts

```
sonar_open_new_issues=0
step.sonar-roundtrip.open_issue_rules=none
step.sonar-roundtrip.quality_gate_status=ok
```
