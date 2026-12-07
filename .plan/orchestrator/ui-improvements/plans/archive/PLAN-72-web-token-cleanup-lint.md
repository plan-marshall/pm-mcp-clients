# PLAN-72: Web: Remove Old Tokens, Lint Raw Values

epic: ui-improvements
workstream: WS-03

> Staged plan spec — one shippable unit of work, ready for hand-off on the `runbook` lane.
> This spec is SELF-SUFFICIENT: the emitted command is a one-line pointer and carries no brief.

> **Cleanup 2026-12-03 at `52683fc1`** (full corpus cleanup: a read-only review of this spec against `origin/main`; binds over the body and the earlier sections where they differ; line anchors in the body are stale unless this note gives a new one: re-ground them at emit).
>
> - Verdict KEEP; all four binding deliverables (the `## Re-Scoped 2026-11-30` section) are open on `main`. PLAN-227 (#682) closed none of them: it only touched `vocabulary-lint.mjs` and its test, which are not in this surface. The superseded sections are dead text now: the Amendment 2026-11-29 (the three gaps are closed; "the baseline count changes once" is refuted: it is unchanged), the `--error` flip (a watch, now 54 findings in 13 files, not "61 in 14"), the D-57 bullets and "part 3 / To PLAN-227" (done). Do NOT fold PLAN-227's residue L3-1 (a mixed static and dynamic `style` attribute is not scanned) into this sweep: it is lint-tool work. Consolidate the spec into one binding text at emit.
> - Anchors: the alias block is `tokens.css:131-157` (26 aliases), old-name uses are 196 (not 195) in the same 45 files; `tokens.test.ts` `ALIASES` `:165-193`, `!(name in ALIASES)` `:378`, the alias test `:417`, the star pair `:244`; the attention text uses moved (`ProjectOnboardingView:1147,1295,1385`, `SettingsView:1979,1994`, `PlanView:2697`); `vocabulary-lint.mjs` `RULES` is `:35-43`.
> - Gates: PLAN-205 is shipped (drop it). Still: after PLAN-211 (12 shared files), 207 (7) and 85 (5), in a quiet web window; the chain is 209, 85, 72, 226. Running plans share six files (`WorkControlPanel`, `EpicView`, `PlanView`, `ReportsView`, `EpicDecompositionView`, `OverviewView`): emit only when 192, 204 and 216 have merged. Add the PLAN-229 note (the audit's selectors are no longer in the blocking build).
> - Not one plan with PLAN-226 (9 deliverables together); the order 72 then 226 is a real dependency. UA-090 font weights (44 places in 24 files) and UA-091 fallbacks (59 in 21 files) are "named as left" with no owner: the operator names a carrier or accepts them as left. Open: should the alias sweep land before 211, 207 and 85 (a mechanical sweep first is the cheaper rebase for the others) or after them as this spec says?

> **Operator decision 2026-12-03** (handle-open walk, design choice 5 of 5, the operator: "1"; binds over the body and the cleanup note): the order stays 209, 85, 72, 226: the alias sweep lands AFTER PLAN-211, 207 and 85, in a quiet web window and only when 192, 204 and 216 have merged (a sweep first would conflict with all three staged plans); UA-091 (fallbacks, 59 places in 21 files) goes to PLAN-226 as part of its scan gaps; UA-090 (font weights, 44 places in 24 files) is ACCEPTED AS LEFT and named in the landing report, no plan carries it.

> **Landing note 2026-12-03 (PLAN-192 landed, #700 `44afd776`; `landings/PLAN-192.md`):** the plan and epic pages host the chat in `ObjectPage`'s side column (`chat=open` reader and per-subject store in `chat/registry.ts` are done), PLAN-192 is no longer running: drop it from any overlap or gate line, and re-read every anchor in `PlanView`, `EpicView`, `ObjectPage`, `WorkControlPanel` (chat block moved from `:1166-1200`), `ChatPanel` and `AppShell` at emit. PLAN-192 left `ChatPanel`'s CSS alone (its `max-width: 768px` site is still there).

> **Landing note 2026-12-04:** PLAN-211 (#708 `e94c4e11`), PLAN-207 (#710 `518f1586`), PLAN-210 (#711 `760ad480`) and PLAN-218 (#709 `0e07b7b3`) landed: the gate "after PLAN-211, 12 shared files" and the PLAN-207 overlap are met; `ProcessDesigner.svelte` CSS anchors moved by about 60 lines or more; `PlanSettingsModal` was rewritten (the `:396,407` borders moved); the vocabulary baseline is 38 findings in 11 files (was 54 in 13); the guard `motion-and-breakpoints.test.ts` exists (bans `max-width: 768px`, 767 is the frame).

> **Landing note 2026-12-04:** PLAN-214 (#715 `bbbe0b4f`) landed: line shifts `client.ts` +10 after `:553`, `MockRuntimeEngine.java` +1 after about `:1580` and about +3 after `:9044`, `PlanChanges.svelte` about +19 after `:400`, `running-work.json` +2 after `:3608`; `fix-relay`'s `change` is now 16/340/27/2 (a cut list of 12 plus 4). `PlanChanges.svelte:569` (`.change-unplanned`) is `:588` (lines 153, 177, 222, 236). PLAN-235 (#716 `79effc72`) landed: the vocabulary baseline stays 38 findings in 11 files and the gate "after PLAN-211, 12 shared files" holds; `OnboardingView.svelte` +3 lines at `:87-96`, `onboarding.spec.js` +89 lines at `:248-335`, `onboarding.adoc` +1 line from `:44`.

> **Landing note 2026-12-05:** PLAN-221 (#722 `ba3b8b66`) landed: `PlanView.svelte` line shifts about −2 to 0 before `:560`, +24 to +27 across `:560-2470`, +40 after the Intent block (UpLink sites `1947/2114/2126`→`1971/2140/2152`); the Prettier fold re-indented the file (review diffs with `-w`). The attention border `PlanView.svelte:2600` (line 230) is the `.node-item--waiting` border now at `:2847`. PLAN-217 (#720) and PLAN-232 (#721) landed: the theme-readability workflow is green on `main`.

> **Re-grounding 2026-12-06 (cleanup, read-only, at `main` `89d3df45`; NOT an emit).** Verdicts stamped. All four deliverables stay open (KEEP). Emit only after this refresh AND when PLAN-137 and PLAN-204 have merged: the spec's own "quiet window" rule (no running plan edits any of its code files) is not met today (shared with PR #744: `DecisionView`, `StartView`, `SourceList`; with PR #692: `EpicView`, `EpicDecompositionView`; each below the five-file block). Facts that bind over the body:
>
> - Old-name uses are 179 occurrences in 44 files (not 195/196 in 45): `LessonSourceModal.svelte` was deleted (#710); drop it from the surface; `ConfinedFilePicker.svelte` has 1 alias use. Baseline is 34 findings in 11 files (not 38). `ALIASES` is `tokens.test.ts:162-190`, alias test `:413-417`, `!(name in ALIASES)` `:375`, `STATE_DOTS` `:249-255`, `TEXT_PAIRS` from `:205`.
> - UA-084 text uses now: `CredentialEntry.svelte:157`, `PlanChanges.svelte:588`, `ListenerOffView.svelte:125`, `ProjectExplorerView.svelte:2002`, `ProjectOnboardingView.svelte:1147,1295,1385`, `SettingsView.svelte:1993,2008`, `choice-screen.css:147`; borders: `FindingsReviewModal.svelte:574`, `PlanSettingsModal.svelte:376,387`, `PlanView.svelte:2856`, `ProjectOnboardingView.svelte:1365`.
> - "PLAN-192 and PLAN-216 running" is stale (both shipped). "Workflow green on main since #721" is stale (red since #729). Gates 205, 207, 211, 85 all shipped; PLAN-226 follows this plan.

> **Re-grounding 2026-12-07** (cleanup, read-only, at `main` `616e64c6`; NOT an emit; binds over the body and the earlier notes where they differ; the claim verdicts are stamped `by ui-improvements/cleanup`). PLAN-137 and PLAN-204 have merged, so the web window is quieter, but the `DecisionView`, `StartView` and `EpicView` anchors moved. The old-name count is 179 `var(--old)` uses in 44 files outside `tokens.css` and `tokens.test.ts` (re-counted). `LessonSourceModal.svelte` is DELETED (#710) and leaves the surface (`ConfinedFilePicker.svelte` carries its one use). The stylelint deliverables and their files (`.stylelintrc.json`, `src/test/stylelint-fixture.svelte`) belong to PLAN-226: of the three Expected Surface lists the file carries, only the first is binding.

## Objective

Remove the old token aliases and add a stylelint rule that fails on a raw hex value or an old token name in a view (VD-S-08; stylelint approved by the operator).

Source of this plan (read before scoping):

- `doc/claude_review/visual-design/plan.adoc#VD-S-08`
- `doc/claude_review/visual-design/proposals.adoc#VD-P-02`

## Deliverables

1. **Aliases removed**
   - What: No old token name remains in `tokens.css` or any view.
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css, pm-dev-frontend:jest-testing, pm-dev-frontend:javascript-security, pm-dev-frontend:lint-config, pm-dev-frontend-cui:cui-javascript-project
   - Done when:
     - A search finds no old token name; `./mvnw -pl pm-web-app verify` passes (evidence order: `none`)
     - Browser check (Playwright MCP) shows this deliverable's change as specified on: `fully-onboarded`: every route of the rail/header (overview, plan, epic, projects, decisions, reports, designer, system, cleanup, settings) in dark and light look as before the alias removal; baseline and after snapshots plus screenshots kept in the plan's working area, re-taken after any later visual fix (the pull request lists them after the push; not a gate before it) (evidence order: `none`)
2. **stylelint rule**
   - What: Add stylelint to `pm-web-app` with a rule that fails on a raw hex value or an old token in a `.svelte` style block, run in the Maven build.
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css, pm-dev-frontend:jest-testing, pm-dev-frontend:javascript-security, pm-dev-frontend:lint-config, pm-dev-frontend-cui:cui-javascript-project
   - Done when:
     - A fixture file with a raw hex value fails the rule (evidence order: `test-first`)
     - Browser check (Playwright MCP) shows this deliverable's change as specified on: `fully-onboarded`: every route of the rail/header (overview, plan, epic, projects, decisions, reports, designer, system, cleanup, settings) in dark and light look as before the alias removal; baseline and after snapshots plus screenshots kept in the plan's working area, re-taken after any later visual fix (the pull request lists them after the push; not a gate before it) (evidence order: `none`)

## Standing Constraints

- **Svelte standards (the operator, 2026-11-29).** Before the first change to a `.svelte` file or a Svelte module (`*.svelte.ts`, a store, a rune-based module), load the skill `svelte-core-bestpractices` and apply it as a standard beside `pm-dev-frontend`. It is a global skill without a bundle (`~/.agents/skills/svelte-core-bestpractices`, linked from `~/.claude/skills/`), so it is deliberately NOT on the `Skills:` lines: the lane probes those as `bundle:skill` in its own install and would stop with `named_skill_not_found`. A harness that cannot load it is a blocker reported to the operator, never a silent skip. Where it and this repository disagree, the repository wins (`CLAUDE.md` Web Standards, the design of `doc/design/`, no new dependency). The landing report states `skills added: svelte-core-bestpractices, modern-web-guidance, reason: operator standing rule 2026-11-29`.
- **Modern Web Guidance (the operator, 2026-11-29).** Before the first change to HTML, CSS or client-side code of `pm-web-app`, also load the global skill `modern-web-guidance` (`~/.agents/skills/modern-web-guidance`, installed with `npx skills add GoogleChrome/modern-web-guidance -g` at the vetted commit `2b4aa13`; `pm-web-app/doc/developer/modern-web-guidance.adoc`), for the same reason not on the `Skills:` lines. Use only its `search` and `retrieve`, and run every call with the telemetry off: `DISABLE_TELEMETRY=1 npx -y modern-web-guidance@latest search "<query>" …`. Never run `legacy-scan`, `set-allow-volatile-features` or `set-allow-origin-trials`, and never commit a `.mwgrc`. A guide is a pattern for plain HTML: adapt it to Svelte, never paste it, and never let it add a dependency or overrule `CLAUDE.md`, the design of `doc/design/` or the web app's objective checks. Name the guides applied in the landing report (id and one line each). A harness that cannot load the skill or run its search is a blocker reported to the operator, never a silent skip.
- ZERO Sonar findings (the operator, 2026-11-05): the pull request merges with 0 open new-code issues (SonarCloud project `plan-marshall_pm-mcp-clients`), read at the pull request head after the push (`unknown` for a failed read, never `0`); every open issue is fixed in a commit of THIS pull request, and a dismissal is made only on the operator's selection. State `sonar_open_new_issues=N` in the landing message. This is a merge gate, not a deliverable's Done-when.
- Build and test through Maven only (CLAUDE.md). Beside the lane's build gate, these module builds pass at the head: `./mvnw -pl pm-web-app verify`.
- No new dependency or plugin unless this spec names it as approved by the operator.
- Frontend standards (`CLAUDE.md`, `PLAN-80`): `pm-dev-frontend` (`javascript`, `css`, `jest-testing`, `lint-config`, `javascript-security`) and `pm-dev-frontend-cui` (`cui-javascript-project`) apply to `pm-web-app` and `pm-web-e2e`; text from the runtime or from a model reaches the DOM through text-treating sinks only (no `innerHTML`, `outerHTML`, `insertAdjacentHTML`, `{@html}`); a test waits on a condition, never on an arbitrary timer; the tests run on Vitest with Testing Library and the `jest-testing` standards apply as method.
- Ports of this plan: mock web port `20720`, app port `20721` (`AGENTS.md` § Ports, made passable by `shared-port-assignment`, PLAN-76). Pass them to every mock, app and e2e start; other plans may run at the same time, so never stop or reuse a process this worktree did not start, and an assigned port that is in use is a blocker, never a reason to take another port.
- stylelint is the one new dependency the operator approved for this plan.
- Browser check of the rendered output, with the Playwright MCP server of `opencode.json`, following `AGENTS.md` § Browser checks: start the mock (`./mvnw -pl pm-mock-runtime exec:java -Dexec.args="--scenario <scenario> --web-port 20720"`), then `PM_MOCK_WEB_PORT=20720 ./pm-web-app/start.sh -p 20721` (read the port from `pm-web-app/target/pm-web-app.port`); the MCP browser starts with an empty profile, so pair again every session with a fresh single-use code (`POST http://127.0.0.1:20720/mock/pairing`, then open `<app>/pair#code=<CODE>`), never through the `Network:` URL; reach a state with `POST /mock/goto/<state>` and a reload. Check each target in `de` and `en`, dark and light, at 1440 × 900 and 390 × 844 (`browser_resize`). Read the page through `browser_snapshot` (the accessibility tree is the evidence of text and structure) and keep one `browser_take_screenshot` per target; the server writes to its `--output-dir` `.plan/temp/playwright-mcp/` (`opencode.json`), so name every file `{plan}-{target}-{before|after}` and never write to the repository root. Take a baseline snapshot BEFORE the change and one AFTER, and record both paths in the progress record. The visible text of a checked view shows no raw enum, state id, `{placeholder}`, ISO time or emoji outside model-written blocks. Stop the app (`./pm-web-app/stop.sh`) and the mock afterwards. If the Playwright MCP server is not available in the run, the browser Done-when clauses are NOT met — a blocker reported as such, never replaced by a unit test or skipped.
- This project analyses its pull requests with SonarCloud (project `plan-marshall_pm-mcp-clients`, `.github/project.yml`; provider `plan-marshall:workflow-integration-sonar` and step `default:sonar-roundtrip` in `.plan/marshal.json`) — treat it as `sonar: configured` even where `runbook_lane resolve` reports `not_configured` (its `credentials_config` block is missing; see the epic's Watches). An open Sonar issue is fixed in a pushed commit, or dismissed with a stated reason recorded as `{issue-key}: {reason}` in the run's progress record and transmitted through the plan-less transition verb, `plan-marshall:workflow-integration-sonar:sonar_rest transition --issue-key {key} --transition {falsepositive|wontfix}`. A dismissal the run cannot transmit is a blocker, never a silent pass. The merge gate reads the open-issue count at the head — `0` confirmed, or every remaining issue dismissed — and an `undecidable` read blocks.

## Claim Labels

- OBSERVED: the review of 2026-10-25 states this work in `doc/claude_review/visual-design/plan.adoc#VD-S-08`, `doc/claude_review/visual-design/proposals.adoc#VD-P-02` — read at `doc/claude_review/visual-design/plan.adoc`
  - verdict: corroborated | checked_at: 616e64c6 | by: ui-improvements/cleanup | rescoped: n/a | evidence: visual-design/plan.adoc:63,65; proposals.adoc:28-29; README.adoc:52
- Re-grounded note at HEAD 94bbefe1 (cleanup 2026-11-02): Many listed components/views now exist or were changed by PLAN-25/35/43 and PLAN-90 (ErrorState, Skeleton, DataTable, Dialog, Tabs, Toast, Chip, etc.); tokens.css still carries the old aliases (line 100), no stylelint dependency yet (package.json), a styles/tokens.test.ts exists. Scope unchanged but the alias sweep now covers more files.
  - verdict: corroborated | checked_at: 616e64c6 | by: ui-improvements/cleanup | rescoped: n/a | evidence: tokens.css:131-157 26 aliases; tokens.test.ts:163; no stylelint string in the web modules
- Verify-first clause: the review was written against HEAD `c4dc9bb4` and read code only to confirm causes. Before each deliverable, re-read the named files at the current HEAD and confirm or refute every HYPOTHESIS above; a refuted cause re-scopes the deliverable and is reported, never silently worked around.
  - verdict: unverifiable | checked_at: 616e64c6 | by: ui-improvements/cleanup | rescoped: n/a | evidence: procedural verify-first clause

## Expected Surface


- OBSERVED: `pm-web-app/src/styles/tokens.css` — present at HEAD 1cc0e10e
- OBSERVED: `pm-web-app/src/styles/tokens.test.ts` — present at HEAD 1cc0e10e
- OBSERVED: `pm-web-app/src/lib/views/` — present at HEAD 1cc0e10e
- OBSERVED: `pm-web-app/src/lib/components/` — present at HEAD 1cc0e10e
- OBSERVED: `pm-web-app/eslint.config.js` — present at HEAD 1cc0e10e
- OBSERVED: `pm-web-app/package.json` — present at HEAD 1cc0e10e
- OBSERVED: `pm-web-app/package-lock.json` — present at HEAD 1cc0e10e
- OBSERVED: `pm-web-app/pom.xml` — present at HEAD 1cc0e10e
- OBSERVED: `pm-web-app/.stylelintrc.json` — absent at HEAD 1cc0e10e; created by this plan
- OBSERVED: `pm-web-app/src/test/stylelint-fixture.svelte` — absent at HEAD 1cc0e10e; created by this plan
- OBSERVED: `doc/design/web-app/theme-readability.adoc` — present at `dc811fb3` (added by the cleanup of 2026-11-14)
- OBSERVED: `pm-web-app/scripts/vocabulary-lint.mjs` — present at HEAD 3dea04b2 (cleanup 2026-11-25, declared surface understated)
- OBSERVED: `pm-web-app/scripts/vocabulary-baseline.json` — present at HEAD 3dea04b2 (cleanup 2026-11-25, declared surface understated)
- OBSERVED: `pm-web-app/src/lib/shell/` — present at HEAD 3dea04b2 (cleanup 2026-11-25, declared surface understated)
- OBSERVED: `pm-web-app/src/lib/templates/` — present at HEAD 3dea04b2 (cleanup 2026-11-25, declared surface understated)
- OBSERVED: `pm-web-app/src/routes/` — present at HEAD 3dea04b2 (cleanup 2026-11-25, declared surface understated)
- OBSERVED: `pm-web-app/src/styles/base.css` — present at HEAD 3dea04b2 (cleanup 2026-11-25, declared surface understated)
- OBSERVED: `pm-web-app/src/styles/choice-screen.css` — present at HEAD 3dea04b2 (cleanup 2026-11-25, declared surface understated)

## Dependencies and Sequencing

- Depends on: PLAN-70, PLAN-76
- Dependency notes (moved out of the declaration by the cleanup of 2026-12-05, which holds plan ids only so that `corpus dependencies` can read it; the text is unchanged): `PLAN-70` (`web-light-theme-pass`), `PLAN-76` (`shared-port-assignment`)
- Overlaps with: none known at staging
- Adjacent to: none

## Design Review 2026-11-06 (Amendment)

Source: `inbox/archive/design-review/design-review-010.md` § Per-plan instructions (messages 003, 004, 005, 006, 007, 008, 009).
**Gate: D1, D3 and D4 merged and the per-view packages landed, including "views no staged plan owns".** Queue status:
`parked`; the orchestrator re-grounds this spec when it is restarted. The Expected Surface above is NOT widened now (a parked
row is not in the disjointness gate population). When restarted:

- Tokens: the kind tints (Project, Epic, Plan only), `--color-success-subtle` with a value of its own, the diff tokens
  (`--color-diff-removed` / `--color-diff-added`, valid only inside a proposal diff), the `--color-mascot-*` tokens (003, 006,
  009, 005). The layout-mode spacing rules go away with `PLAN-111`'s CSS; nothing else to do for 004.
- **Lints that fail on:** `.badge` and ad-hoc tag classes; raw `<button>` / `<a>` / `<input>` / `<textarea>` / `<select>`;
  ad-hoc button classes; `href="#"`; `outline: none` outside `lib/components` (006, 007, 008). The D1 foundation adds them as
  **warnings**; this plan, after the per-view packages, switches them to **errors** and keeps its token and stylelint work.
- No `{@html}` in the markdown renderer (009).

## PLAN-148 Landing Residue (Amendment 2026-11-14)

- `--color-success-subtle` has its own value since `25137445` (`#E9F6EE` light, `#15271D` dark): drop it from this plan's list. The
  verdict evidence `tokens.css:102-126` shifted (alias line removed, token added at `:88`/`:205`); `ALIASES` in `tokens.test.ts:147-150` is
  one shorter. `theme-readability.adoc` says success ≥3:1 while the test enforces 4.5:1: align the document.

## Re-Grounding 2026-11-14 (cleanup)

Verdicts persisted per claim at `dc811fb3` (`corpus set-verdict`, by `ui-improvements/cleanup`). Read before the outline:

- Already done: `--color-success-subtle` has its own value (25137445, #427). Aliases now at `tokens.css:113+`, `ALIASES` at `tokens.test.ts:137`.


## Re-Grounding 2026-11-25

Re-grounded by the cleanup of 2026-11-25 (read-only sub-agent, contradictions spot-checked by the orchestrator) at `3dea04b2`, against the code and the design and specification changes since 2026-11-15: #570 (`20f971fe`: `over_size`, `epic.overlap_found`, `stale`→`unreadable`, the phase `sanity-check`), pm-mcp-core #607/#614 and plan-marshall-documentation #201/#202 ("observe facts instead of predicting them", two rounds), clients #578 (protected project configuration waits for the operator's decision) and the inbox messages `doc-review-2026-11-17-001` and `doc-review-2026-11-24-001`. **This section binds over the body where they differ.**

- No claim contradicted; after PLAN-70.
- **D2**: the operator's decision is recorded (stylelint in the Maven build, `README.adoc:52`); raw-hex and unknown-token scans exist as vitest scans (`tokens.test.ts`, `theme-readability.adoc:185,199`) and the vocabulary lint runs in warning mode with a baseline. D2 = stylelint with the raw-colour and old-token rules wired into `pm-web-app/pom.xml`; decide whether the `tokens.test.ts` scan is deleted or kept. Switching the vocabulary lint to `--error` and its missing rules is a separate follow-up.
- **D1**: removing the aliases also removes `tokens.test.ts:163-191,474-478` and `theme-readability.adoc:117-119,196`: name them in the Done-when. `--color-success-subtle` already has its own value (#427): drop that line.
- The "any view" scope covers `src/lib/shell/`, `src/lib/templates/`, `src/routes/`, `src/styles/base.css`, `src/styles/choice-screen.css` and `src/lib/views/onboarding/screens.css` too.

## Re-Grounding 2026-11-28 (at `33aed802`)

Re-grounded by the cleanup of 2026-11-28: a read-only leaf, with the verdicts stamped by the orchestrator. It covers #576 through #612, among them PLAN-55, PLAN-135 (web chat core), PLAN-199 (predictions and `over_size` removed), PLAN-198 (ADR 002: tests read no documentation, and design text sections are link-only) and PLAN-138 (terminal chat). **This section binds over the body and the earlier sections where they differ.**

- **Gate:** it waits on PLAN-136 (running). They share `tokens.css` and `tokens.test.ts`, and PLAN-136's directory claims cover more. Its own 2026-11-06 gate also waits on the D4 web chat package.
- Cites moved after #601:
  - the alias text of `theme-readability.adoc` is at `:123` and `:200`;
  - the raw-hex scan is at `tokens.test.ts:798-820`;
  - D1 removes `tokens.test.ts:164-191,411-415`, not `:474-478`.
- `tokens.css:131-157` still holds 26 aliases. `package.json` has no stylelint.
- ADR 002 does not apply: no document is read and no key is added.

## Amendment 2026-11-29 (UI audit folds, on the operator's word "do all 4")

From the UI audit `ui-audit-2026-11-29-001` (epic.md, Decisions 2026-11-29 "UI AUDIT FILED" and DQ-12). Grounded by the orchestrator at `2951b25a`. **This section binds over the body where they differ.** The plan stays parked; this records what it carries when it is unparked.

- **D1 + the attention colour as text (UA-084, MAJOR, verified).**
  - `--color-warning` resolves to `--color-attention` `#b86e00`, which is 3.99:1 on white. That fails AA in the light theme where it colours text.
  - The 10 text uses (among them `styles/choice-screen.css:147`, `SettingsView.svelte:1942,1957`, `CredentialEntry.svelte:157`, `PlanChanges.svelte:569`, `ProjectExplorerView.svelte:2002` and `ProjectOnboardingView.svelte:1143,1291,1414`) take `--color-attention-text` when the alias goes.
  - The pair `--color-attention-text` on `--color-bg-surface` and on the attention subtle ground joins the contrast pairs of `tokens.test.ts`.
  - Done when: `tokens.test.ts` fails on a dot token (`--color-attention`, `--color-warning`) used as `color:` and on the pair below 4.5:1. It fails on a revert (evidence order: `test-first`).
- **D2 + the scan gaps (UA-093, UA-091; DQ-12).**
  - The stylelint rule also fails on a named colour, `color-mix()`/`oklch()` with a literal, an old token name, and a dot token used as text.
  - The stale z-index allowlist entry of `tokens.test.ts` goes.
  - UA-090 (font weight 700 off the scale, 44 places) joins the rule set only if the run finds it cheap. Otherwise it is named in the landing report as left.
- **Order:** unchanged (parked behind its own gates). The UI audit plans PLAN-205 (focus ring) and PLAN-206 (onboarding) also touch style blocks. Whichever merges second merges `main`.

## Amendment 2026-11-29 (handle-open, on the operator's decisions D-57 and question 25)

Written while the plan is parked; re-read at its unpark (verify-first).

- **D2 + the vocabulary lint's leftovers (PLAN-151 L3-4; D-57).** The lint of PLAN-170 (`pm-web-app/scripts/vocabulary-lint.mjs`) does not detect `<svelte:element>`, `outline: 0px` or an inline `style`. Add the three, accepting that the baseline count changes once (the ratchet records the new count in the same pull request). Done when: one fixture per gap is a finding, and fails on a revert (evidence order: `test-first`).
- **Last: the lint fails the build (`--error`).** Only once `scripts/vocabulary-baseline.json` holds zero findings. If it does not reach zero in this plan, name the count left in the landing report and do not flip.
- **The PLAN-70 scanner minors (question 25; `landings/PLAN-70.md` L3-1..L3-3):** the Svelte class scanner's false negatives (`class={expr}`, a quote inside a class, `data-class=` matching, `src/routes` and `base.css` not scanned, logical border sides); a fourth CSS rule reader in `tokens.test.ts:993-1017` that duplicates `templateStyle.ts`; `theme.test.ts:227-231` re-reading `tokens.css` per theme and duplicating the `TEXT_PAIRS` brand pair. Reuse one reader. Done when: each false negative has a fixture that fails on a revert (evidence order: `test-first`).
- `--color-border-strong`'s look (PLAN-70 L3-7) is NOT here: it goes to the separate design session.

## Re-Grounding 2026-11-30 (at `ae80c281`)

Re-grounded by a read-only leaf against `origin/main` `ae80c281`. The plan was unparked on 2026-11-30 (open item 5): PLAN-136, the web chat package and PLAN-70 (#601) shipped. **This section binds over the body, the earlier Re-Groundings and both Amendments of 2026-11-29 where they differ.**

- **The gates are met.** The order stays "after PLAN-205 (focus ring) and PLAN-211 (motion)"; the overlaps below also block it with PLAN-207 and PLAN-85.
- **D1, aliases (holds):** `tokens.css:131` (comment) and `:132-157` hold 26 aliases; header comment `:6`. In `tokens.test.ts`: `ALIASES` `:164-192`; `!(name in ALIASES)` `:373` also goes; the alias test `:411-415`; the raw-colour scan `:792-833` (regex `:798`, loop `:820`). `theme-readability.adoc` alias section `:121-123`, its test text `:200`; `:206` (the theme test reads `--color-primary` → `--color-brand`) is stale — `views/theme.test.ts:240-243` reads `--color-text-primary` on `--color-bg-surface`; fix it with the section. **Old names in use:** 195 uses in 45 files (`views/` 21 files/134 uses, `components/` 21/50, `styles/choice-screen.css` 8, `routes/+layout.svelte` 2, `routes/dev/components/+page.svelte` 1; largest `OverviewView` 22, `PlanView` 20, `ProjectOnboardingView` 14, `ProcessDesigner` 12, `SettingsView` 11). `--color-success-subtle` stays dropped (`tokens.css:88`). **Dropped:** the "success ≥3:1" sentence of the 2026-11-14 amendment (text pairs are 4.5:1, `theme-readability.adoc:201`).
- **UA-084 (holds, exactly 10 text uses):** `CredentialEntry.svelte:157`, `PlanChanges.svelte:569` (`--color-attention`), `ListenerOffView.svelte:101`, `ProjectExplorerView.svelte:2002`, `ProjectOnboardingView.svelte:1143,1291,1414`, `SettingsView.svelte:1942,1957`, `choice-screen.css:147`. Borders using `--color-warning` (`FindingsReviewModal.svelte:567`, `PlanSettingsModal.svelte:396,407`, `PlanView.svelte:2600`, `ProjectOnboardingView.svelte:1394`) become `--color-attention`, not the text token. `TEXT_PAIRS` (`tokens.test.ts:207-232`) lacks `--color-attention-text` on `--color-bg-surface` (it has it on `--color-attention-subtle`, `:228`): add that pair.
- **D2, stylelint (holds):** no stylelint in `package.json` or the lock; lint script `eslint . && node scripts/vocabulary-lint.mjs` (`:25`), wired by `pom.xml:91-98`; decision at `README.adoc:52`. **New point for the operator:** stylelint cannot read a `.svelte` style block without a custom syntax (`postcss-html`, absent) — a second dependency the approval does not name. The stale z-index allowlist entry is `ProjectExplorerView.svelte` (`tokens.test.ts:49`, 0 numeric `z-index` today); PLAN-207 removes `:46-47`. UA-091: PLAN-211 reserves `SegmentedControl.svelte:122-124` (150 ms) for this plan; the 2026-11-29 rule list names no duration and no `var(--token, literal)` fallback (55 in 17 files) — add both or name them as left.
- **Vocabulary lint, D-57 (holds):** `scripts/vocabulary-lint.mjs` walks `RegularElement` only, so `<svelte:element>` is missed (`:165-178`); `isOutlineNone` accepts only `none`/`0` (`:77-82`); no inline `style` check (`RULES` `:28-36`).
- **The `--error` flip cannot happen in this plan:** `vocabulary-baseline.json` holds 61 findings in 14 files (`button` 29, `input` 18, `outline: none` 6, `a` 4, `textarea` 2, `select` 2), several of them PLAN-209's and PLAN-205's. It becomes a watch until the baseline reaches 0.
- **PLAN-70 scanner minors (hold, moved):** `readSvelteControlMetadata` `tokens.test.ts:941-991` (only quoted `class=`; `\bclass` matches `data-class`); the bordered-input scan walks `src/lib` only (`:1076-1090`); the fourth rule reader `collectStyleRules` `:993-1017` beside `src/test/templateStyle.ts` (`rulesOf`/`ruleOf` `:41,75`); the duplicate tokens read is `src/lib/views/theme.test.ts:232-245`.
- **Size: too large for one plan** (five work items over about 55 code files; blocks against PLAN-205 (8), PLAN-211 (12), PLAN-207 (7), PLAN-85 (5)). **Proposed split (needs the operator's word):**
  1. **PLAN-72 "old tokens out" (D1 + UA-084):** `tokens.css`, `tokens.test.ts` (`ALIASES`, `:373`, `:411-415`, the new pair, a dot-token-as-`color:` test), `theme-readability.adoc:121-123,200,206`, the 45 alias files, `PlanChanges.svelte`/`CredentialEntry.svelte`. A mechanical sweep in a quiet web window, after PLAN-205, 211, 207 and 85. Optional further split: A1 `components/` + `styles/` + `routes/` (24 files), A2 `views/` (21 files) + the alias block.
  2. **New "stylelint":** D2 with the scan gaps (UA-093, UA-091 as settled), the stale z-index entry, the PLAN-70 scanner minors. 8–9 files. After part 1; needs the operator's word on `postcss-html`.
  3. **New "vocabulary lint gaps":** the three D-57 gaps with fixtures and the one-time baseline ratchet (`vocabulary-lint.mjs`, `src/lib/vocabularyLint.test.ts`, `vocabulary-baseline.json`). The `--error` flip leaves it (a watch). Can emit after PLAN-205.
- **Overlaps of the unsplit plan:** PLAN-211: 12 (blocks); PLAN-205: 8 (blocks; PLAN-205's own count of 3 is stale); PLAN-207: 7 (blocks); PLAN-85: 5 (blocks); PLAN-192: 4; PLAN-209: 2; PLAN-206: 1–2; PLAN-208: 1; PLAN-203: 1–2; PLAN-202: 1; PLAN-220: 0. After the split, part 1 carries all the blocking overlaps; part 2 shares only `tokens.test.ts` (with 205, 207) and `templateStyle.ts`; part 3 shares only `vocabulary-baseline.json` (with 205).
- **Emit verdict: do not emit as one plan.** Ports stay `20720`/`20721` (part 1).

## Re-Scoped 2026-11-30 (the operator: split in three)

On the operator's decision of 2026-11-30 on this plan's re-grounding: the operator chose option 1, "Split into three, and approve `postcss-html` as the stylelint companion". This plan now holds only part 1 of the proposed split, **"old tokens out"**. It covers the alias removal (D1 of the body) and the attention colour used as text (UA-084). Part 2 becomes **PLAN-226 `web-stylelint`** and part 3 becomes **PLAN-227 `web-vocabulary-lint-gaps`**. Grounded at `origin/main` `90f915ef`. No `pm-web-app` or `doc/design` file changed between `ae80c281` and `90f915ef`, so the lines of `## Re-Grounding 2026-11-30` still hold. Each line below was re-read at `90f915ef`.

**This section binds over the body, the Design Review Amendment of 2026-11-06, both Amendments of 2026-11-29 and every earlier Re-Grounding where they differ.** It replaces the body's Objective, Deliverables, Standing Constraints, Expected Surface and Dependencies. It also replaces the file list under `## Write-Boundary`; the boundary text itself stands.

### Objective

The 26 v1 token names leave `tokens.css` and every view, and the attention colour stops being used as text:
- The aliases sit at `tokens.css:131-157`: the comment at `:131`, then 26 aliases at `:132-157`. The header sentence at `:6` announces their removal in VD-S-08.
- They are used 195 times in 45 files: 21 files with 134 uses in `views/` (`onboarding/screens.css` included), 21 files with 50 uses in `components/`, 8 uses in `styles/choice-screen.css`, and 3 in `routes/` (`+layout.svelte` 2, `dev/components/+page.svelte` 1).
- **UA-084:** `--color-warning` resolves to `--color-attention`, which is `#b86e00` in light: 3.99:1 on white, so it fails AA wherever it colours text. That happens at ten text uses. Five borders use the same alias and stay on the dot colour.
- The tests and the design text that describe the aliases go with them.

### Deliverables

1. **The aliases out, the 45 files on v2 names**
 - What:
 - Remove `tokens.css:131-157` and the sentence at `:6`.
 - In every one of the 45 files (listed in the Expected Surface), each old name takes the v2 name the alias maps to. The map is the `ALIASES` table (`tokens.test.ts:165-192`). The only exceptions are the UA-084 sites of deliverable 2.
 - `tokens.test.ts`:
   - remove `ALIASES` (`:164-192`), the clause `!(name in ALIASES)` (`:373`) and the alias test (`:411-415`);
   - the text pair `['--color-star', '--color-bg-surface']` (`:242`) becomes `['--color-attention-text', '--color-bg-surface']`, which is the new pair of deliverable 2.
 - A new test in `tokens.test.ts` holds the 26 v1 names as a literal list (`OLD_TOKEN_NAMES`, the expectation of VD-S-08). None of them may be declared in `tokens.css`, and none may be named in any `.svelte` or `.css` file under `src/`.
 - Persona: plan-marshall:persona-implementer
 - Skills: pm-dev-frontend:css, pm-dev-frontend:jest-testing
 - Done when:
 - The `OLD_TOKEN_NAMES` test in `tokens.test.ts` fails at the branch base (26 declarations, 195 uses) and passes at the head. It fails on a revert of the alias block or of any one of the 45 files (evidence order: `test-first`).
 - The existing scan "every `var(--...)` is defined" (`tokens.test.ts:762-790`) passes at the head with no alias declared (evidence order: `none`).
2. **The attention colour as text takes the text token (UA-084)**
 - What:
 - **The ten text uses** take `--color-attention-text`:
   - `CredentialEntry.svelte:157` (`.credential-entry__loopback-warning`);
   - `PlanChanges.svelte:569` (`.change-unplanned`), which names `--color-attention` directly;
   - `ListenerOffView.svelte:101` (`.listener-off__title`);
   - `ProjectExplorerView.svelte:2002` (`.alert--warning`);
   - `ProjectOnboardingView.svelte:1143` (`.step-line__item--skipped`), `:1291` (`.conflict__title`) and `:1414` (`.chat-turn__untrusted`);
   - `SettingsView.svelte:1942` (`.warn`) and `:1957` (`.conflict__title`);
   - `styles/choice-screen.css:147` (`.choice-screen__badge--warn`).
 - **The five borders** take `--color-attention`, never the text token: `FindingsReviewModal.svelte:567`, `PlanSettingsModal.svelte:396,407`, `PlanView.svelte:2600`, `ProjectOnboardingView.svelte:1394`.
 - **A new scan in `tokens.test.ts`:** no `color:` declaration in a `.svelte` style block or a `.css` file under `src/` names a dot token.
   - The dot tokens are derived from the source, never from a hand list: every token of `STATE_DOTS` (`:250-256`) that is not a foreground of `TEXT_PAIRS` on `--color-bg-surface`. Today that is `--color-attention` and `--color-neutral`.
   - The scan matches the property `color` only, never `background-color` or `border-color`.
 - **The pair** `--color-attention-text` on `--color-bg-surface` stands in `TEXT_PAIRS` by its own name (deliverable 1). The pair on `--color-attention-subtle` (`:228`) stays.
 - Persona: plan-marshall:persona-implementer
 - Skills: pm-dev-frontend:css, pm-dev-frontend:jest-testing
 - Done when:
 - The dot-token scan fails at the branch base on `PlanChanges.svelte:569`. It also fails when any one of the ten sites is set back to `--color-attention` (evidence order: `test-first`).
 - The WCAG test (`tokens.test.ts:557-…`) fails on the pair `--color-attention-text` on `--color-bg-surface` when the light value of `--color-attention-text` is set to `#b86e00` (`tokens.css:99`). The run that shows it is named in the PR (evidence order: `mutation-after`).
3. **The design text follows**
 - What:
 - `doc/design/web-app/theme-readability.adoc`:
   - the section "Old Token Names as Aliases" goes (`:121-123`);
   - `:200` drops "and every old token name as an alias of its v2 token";
   - `:206` says what the theme test reads today: `--color-text-primary` on `--color-bg-surface` (`views/theme.test.ts:232-248`), not `--color-primary` → `--color-brand`.
 - `doc/design/web-app/README.adoc:391` (the v1 names "stay declared as aliases … until VD-S-08") becomes one sentence: the v1 names are gone (VD-S-08); text in the attention colour takes `--color-attention-text`, and the dot and edge take `--color-attention`.
 - Persona: plan-marshall:persona-documenter
 - Skills: pm-documents:ref-asciidoc, pm-documents:ref-documentation
 - Done when:
 - A search of `doc/design/web-app/` finds no sentence that says the v1 names are declared or kept as aliases. The edited files pass `pm-documents:ref-asciidoc` `validate` and `verify-links`. Under the runbook lane, `pm-documents:ref-documentation` `docs review` runs clean in place of `trace.py` (evidence order: `none`).
4. **The browser check**
 - What:
 - Scenario `fully-onboarded`. The routes of the rail and header (overview, plan, epic, projects, decisions, reports, designer, system, cleanup, settings) at 1440 × 900, light and dark, `en`.
 - Every visible difference between before and after is one of the UA-084 sites, and the PR names each one.
 - At every UA-084 site the mock can show, in de and en, light and dark, at 1440 × 900 and 390 × 844, `browser_evaluate` reads the computed `color`:
   - light: `rgb(138, 82, 0)` (`#8a5200`, `tokens.css:99`);
   - dark: `rgb(246, 196, 107)` (`#f6c46b`, `:179`).
 - A border site keeps `rgb(184, 110, 0)` in light.
 - Persona: plan-marshall:persona-implementer
 - Skills: pm-dev-frontend:css
 - Done when:
 - The browser check passes with the snapshots and screenshots named below. The "before" read at the branch base shows `rgb(184, 110, 0)` at the text sites, so the check fails at the base. A site no scenario can show is named in the PR with the reason (evidence order: `none`).

### Standing Constraints (replace the body's)

- **Svelte standards (the operator, 2026-11-29).** Before the first change to a `.svelte` file or a Svelte module (`*.svelte.ts`, a store, a rune-based module), load the skill `svelte-core-bestpractices` and apply it as a standard beside `pm-dev-frontend`. It is a global skill without a bundle (`~/.agents/skills/svelte-core-bestpractices`, linked from `~/.claude/skills/`), so it is deliberately NOT on the `Skills:` lines: the lane probes those as `bundle:skill` in its own install and would stop with `named_skill_not_found`. A harness that cannot load it is a blocker reported to the operator, never a silent skip. Where it and this repository disagree, the repository wins (`CLAUDE.md` Web Standards, the design of `doc/design/`, no new dependency). The landing report states `skills added: svelte-core-bestpractices, modern-web-guidance, reason: operator standing rule 2026-11-29`.
- **Modern Web Guidance (the operator, 2026-11-29).** Before the first change to HTML, CSS or client-side code of `pm-web-app`, also load the global skill `modern-web-guidance` (`~/.agents/skills/modern-web-guidance`, installed with `npx skills add GoogleChrome/modern-web-guidance -g` at the vetted commit `2b4aa13`; `pm-web-app/doc/developer/modern-web-guidance.adoc`). For the same reason, it is not on the `Skills:` lines.
- Use only its `search` and `retrieve`, and run every call with the telemetry off: `DISABLE_TELEMETRY=1 npx -y modern-web-guidance@latest search "<query>" …`.
- Never run `legacy-scan`, `set-allow-volatile-features` or `set-allow-origin-trials`, and never commit a `.mwgrc`.
- A guide is a pattern for plain HTML: adapt it to Svelte, never paste it. It never adds a dependency or overrules `CLAUDE.md`, the design of `doc/design/` or the web app's objective checks.
- Name the guides applied in the landing report, with the id and one line each.
- A harness that cannot load the skill or run its search is a blocker reported to the operator, never a silent skip.
- **Build and test through Maven only** (`CLAUDE.md`). At the head:
- `./mvnw -pl pm-web-app verify`;
- `PM_MOCK_WEB_PORT=20720 PM_WEB_PORT=20721 ./mvnw -pl pm-web-e2e verify -Pe2e -am`;
- the full `./mvnw verify`;
- `./mvnw verify -Ppre-commit`, with every rewrite reviewed and committed.
- Run that command yourself, as written. The build server's `quality-gate` canonical runs plain `./mvnw verify` without `-Ppre-commit` (Open Defect PLAN-198 L3-1), so a green `quality-gate` job is not this gate; name the job or log of the `-Ppre-commit` run in the landing report.
- **Ports of this plan:** mock web port `20720`, app port `20721` (`AGENTS.md` § Ports). An assigned port in use is a blocker. Never stop or reuse a process this worktree did not start.
- **Browser check** of the rendered output with the Playwright MCP server of `opencode.json`, following `AGENTS.md` § Browser checks:
1. Start the mock (`./pm-mock-runtime/start.sh --scenario <scenario> --web-port 20720`), then the app (`PM_MOCK_WEB_PORT=20720 ./pm-web-app/start.sh -p 20721`).
2. Pair afresh each session (`POST http://127.0.0.1:20720/mock/pairing`, then `<app>/pair#code=<CODE>`).
3. Take snapshots before and after, plus one screenshot per target, named `{plan}-{target}-{before|after}`, under `.plan/temp/playwright-mcp/`. The "before" shots come from the branch base, never from the changed build.
4. Stop the app and the mock afterwards.

Without the MCP server, the browser Done-when is NOT met: a blocker, never replaced by a unit test.
- **No new dependency or plugin.** Web standards of `CLAUDE.md`: no timer wait in a test; text only through text-treating sinks; no `{@html}`. Pre-1.0: no compatibility shim, so no alias is kept "for one release". No new token: `--color-attention-text` exists (`tokens.css:99,179,220,264`).
- **Tests never read documentation** (ADR 002): no test reads a `.adoc` file. Reading `tokens.css` and the style source of a component, as the existing scans do, is allowed.
- **Keep the change minimal:**
- Change only token names, plus the UA-084 choice of token at fifteen sites. No token value in `tokens.css` changes; only the alias block and the sentence at `:6` go.
- These stay untouched:
  - the focus rules (PLAN-205's);
  - the transitions and their times (PLAN-211's and PLAN-226's);
  - the `var(--token, literal)` fallbacks (UA-091, named in PLAN-226);
  - the font weights (UA-090);
  - the look of `--color-border-strong` (PLAN-70 L3-7, the design session).
- Not in this plan: stylelint, the vocabulary lint and its `--error` flip, the z-index allowlist and the PLAN-70 scanner minors.
- **ZERO Sonar findings** on the new code of the pull request (SonarCloud `plan-marshall_pm-mcp-clients`), read at the head after the push:
- State `sonar_open_new_issues=N` in the landing message (`unknown` for a failed read, never `0`).
- No `NOSONAR`.
- **The merge rule** (`CLAUDE.md`, Git Workflow): the plan merges its own pull request once the gates hold:
- every review thread replied to and resolved;
- one CodeRabbit review on some head;
- build and Sonar green.
- Commits end with `Co-Authored-By: plan-marshall <noreply@cuioss.de>`; no generator footer.
- If CodeRabbit refuses on quota, wait out the window and trigger it once more. Ask the operator only if it still refuses.
- **No commit after the pull request enters the merge queue** (lesson `2026-11-29-22-003`). A change needed after that takes the pull request out of the queue first.
- **Commit each red test before its fix**, review fixes included, so the test-first order shows in the history and not only in a local log.
- **Other plans:** whichever merges second merges `main` and keeps both changes. Never touch another plan's branch. Before the push, re-run the old-name search at the merged head. A plan that landed meanwhile may have added a use; the `OLD_TOKEN_NAMES` test finds it.
- **The landing message** states every claim with line numbers re-read at the merged tree.

### Claim Labels (at `90f915ef`)

- OBSERVED: 26 aliases and the removal sentence — read at `pm-web-app/src/styles/tokens.css:6`, `:131-157`
- OBSERVED: 195 uses of the old names in 45 `.svelte`/`.css` files under `src/`. They appear only as `var(--old)`: no fallback form, and no use in a `.ts` file or in `pm-web-e2e`. The only other reader is `tokens.test.ts` — read by `git grep` over `pm-web-app/src` and `pm-web-e2e/tests`
- OBSERVED: `ALIASES` `:164-192`, `!(name in ALIASES)` `:373`, the alias test `:411-415`, the alias-named pair `['--color-star', '--color-bg-surface']` `:242` — read at `pm-web-app/src/styles/tokens.test.ts`
- OBSERVED: `STATE_DOTS` holds `--color-attention` and `--color-neutral`, and neither is a `TEXT_PAIRS` foreground — read at `tokens.test.ts:207-256`
- OBSERVED: the ten text uses and five border uses named in deliverable 2 — read at the files and lines named there
- OBSERVED: `--color-attention` `#b86e00` / `#f2a93b`, `--color-attention-text` `#8a5200` / `#f6c46b` — read at `tokens.css:97,99,177,179`
- OBSERVED: the alias section and the stale theme-test sentence — read at `doc/design/web-app/theme-readability.adoc:121-123,200,206`; `doc/design/web-app/README.adoc:391`
- OBSERVED: the theme test reads `--color-text-primary` on `--color-bg-surface` — read at `pm-web-app/src/lib/views/theme.test.ts:232-248`
- HYPOTHESIS: the mock can show `.listener-off__title`, `.choice-screen__badge--warn`, `.change-unplanned` and the settings `.warn` through a scenario or `/mock/goto/<state>` — confirm at the browser check; a site it cannot show is named in the PR

### Expected Surface (replaces the body's)

All present at `90f915ef`:
- OBSERVED: `pm-web-app/src/styles/tokens.css`
- OBSERVED: `pm-web-app/src/styles/tokens.test.ts`
- OBSERVED: `pm-web-app/src/styles/choice-screen.css`
- OBSERVED: `pm-web-app/src/routes/+layout.svelte`
- OBSERVED: `pm-web-app/src/routes/dev/components/+page.svelte`
- OBSERVED: `pm-web-app/src/lib/components/` — `BlockPalette.svelte`, `Chat.svelte`, `ChatMarkdown.svelte`, `ChatPanel.svelte`, `ChatTurn.svelte`, `ConfinedFilePicker.svelte`, `ConsentBox.svelte`, `CredentialEntry.svelte`, `FilterInput.svelte`, `FindingsReviewModal.svelte`, `LessonSourceModal.svelte`, `LocalChangesDiffPreview.svelte`, `PlanChanges.svelte` (UA-084 only), `PlanSettingsModal.svelte`, `PrAdoptPanel.svelte`, `PremiseEvidenceView.svelte`, `ProposalCard.svelte`, `SegmentedControl.svelte`, `SourceList.svelte`, `Spinner.svelte`, `StepBar.svelte`, `WorkControlPanel.svelte`
- OBSERVED: `pm-web-app/src/lib/views/` — `CleanupView.svelte`, `CompletionReportView.svelte`, `DecisionView.svelte`, `DecompositionReviewView.svelte`, `EpicAdoptView.svelte`, `EpicDecompositionView.svelte`, `EpicView.svelte`, `ListenerOffView.svelte`, `OverviewView.svelte`, `PairingView.svelte`, `PlanView.svelte`, `ProcessDesigner.svelte`, `ProjectExplorerView.svelte`, `ProjectOnboardingView.svelte`, `RecipeReadyView.svelte`, `ReportsView.svelte`, `RevokedView.svelte`, `SettingsView.svelte`, `StartView.svelte`, `SystemView.svelte`, `onboarding/screens.css`
- OBSERVED: `doc/design/web-app/theme-readability.adoc`
- OBSERVED: `doc/design/web-app/README.adoc`
- Gone from the surface (moved to PLAN-226 and PLAN-227): `package.json`, `package-lock.json`, `pom.xml`, `eslint.config.js`, `.stylelintrc.json`, `src/test/stylelint-fixture.svelte`, `scripts/vocabulary-lint.mjs`, `scripts/vocabulary-baseline.json`, `src/styles/base.css`, `src/lib/shell/`, `src/lib/templates/` (no alias use in them).

### Dropped at Grounding

- "No `{@html}` in the markdown renderer" (Design Review 2026-11-06, message 009): already done. No `{@html}` stands under `pm-web-app/src`, and `ChatMarkdown.test.ts:21-22` guards it.
- `--color-success-subtle` (has its own value, `tokens.css:88`) and the "success ≥3:1" sentence: dropped earlier and stay dropped.

### Moved Out

- **To PLAN-226 `web-stylelint`:**
  - D2 (stylelint, with `postcss-html` approved);
  - the scan gaps UA-093 and UA-091: the durations go in, and the fallbacks are named as left there;
  - the stale z-index allowlist entry (`tokens.test.ts:49`);
  - the PLAN-70 scanner minors (question 25).
- **To PLAN-227 `web-vocabulary-lint-gaps`:** the three D-57 gaps and the one-time baseline ratchet.
- **Not carried by any plan:**
  - The `--error` flip of the vocabulary lint is a watch until `scripts/vocabulary-baseline.json` holds zero findings (61 findings in 14 files at `90f915ef`).
  - So are the 2026-11-06 lint rules that `vocabulary-lint.mjs` does not have: `.badge` and ad-hoc tag or button classes, and `href="#"`. Both are the operator's to place.

### Dependencies and Sequencing (replace the body's)

- **Dependency order:** PLAN-70 and PLAN-76 (both shipped; the declaration is the one under the first Dependencies and Sequencing heading).
- **Runs after PLAN-205, PLAN-211, PLAN-207 and PLAN-85 have merged, in a quiet web window.** It starts only when no running plan edits any of its 48 code files, which in practice means no other `pm-web-app` plan runs beside it. A web plan started after it waits for its merge.
- **Overlaps** (code files of the Expected Surfaces shared):
- Blocking (5 or more):
  - PLAN-211: 12 (`ChatPanel`, `ConsentBox`, `FindingsReviewModal`, `PlanChanges`, `Spinner`, `StepBar`, `screens.css`, `OverviewView`, `PairingView`, `SettingsView`, `SystemView`, `choice-screen.css`);
  - PLAN-205: 7 (`FilterInput`, `PlanChanges`, `SegmentedControl`, `PlanView`, `ProcessDesigner`, `SettingsView`, `tokens.test.ts`);
  - PLAN-207: 7 (`LessonSourceModal`, `LocalChangesDiffPreview`, `PlanSettingsModal`, `PrAdoptPanel`, `WorkControlPanel`, `+layout.svelte`, `tokens.test.ts`);
  - PLAN-85: 5 (`ListenerOffView`, `RevokedView`, `SettingsView` and `+layout.svelte` from its Expected Surface, plus `PairingView` from its deliverable text).
- Not blocking (below 5):
  - PLAN-192: 4 (`WorkControlPanel`, `EpicView`, `PlanView`, `ReportsView`);
  - PLAN-215: 3; PLAN-219: 3;
  - PLAN-204, 209, 210, 221 and 223: 2 each;
  - PLAN-202, 203, 206, 208, 214, 216, 217 and 218: 1 each;
  - PLAN-212, 213, 222 and 224: 0.
- PLAN-85 also shares `doc/design/web-app/README.adoc`. That is documentation only and does not block.
- **Followed by:** PLAN-226, which needs the old names gone for its old-name and dot-token rules. PLAN-227 is independent of this plan.
- Ports stay `20720` / `20721`.

## Hand-Off Command

Lane: `runbook` (run with opencode).

```text
/plan-marshall-runbook-lane plan=.plan/orchestrator/ui-improvements/plans/PLAN-72-web-token-cleanup-lint.md
```

## Write-Boundary

The plan implementing this spec touches only its own repository source and tests (and, where a deliverable says so,
the sibling repository `plan-marshall-documentation`). It creates and edits NO file under `.plan/orchestrator/` other than its own
`inbox/{sender}-{seq}` message — the orchestrator owns every other ledger write — and reports
its outcome through its PR and its inbox message. The inbox exception's qualifiers and the
sole sanctioned write mechanism are stated in
`persona-plan-orchestrator/standards/orchestration-model.md` § Ledger Write-Boundary.

- OBSERVED: `pm-web-app/src/styles/tokens.css` — present at HEAD 1cc0e10e
- OBSERVED: `pm-web-app/src/styles/tokens.test.ts` — present at HEAD 1cc0e10e
- OBSERVED: `pm-web-app/src/lib/views/` — present at HEAD 1cc0e10e
- OBSERVED: `pm-web-app/src/lib/components/` — present at HEAD 1cc0e10e
- OBSERVED: `pm-web-app/eslint.config.js` — present at HEAD 1cc0e10e
- OBSERVED: `pm-web-app/package.json` — present at HEAD 1cc0e10e
- OBSERVED: `pm-web-app/package-lock.json` — present at HEAD 1cc0e10e
- OBSERVED: `pm-web-app/pom.xml` — present at HEAD 1cc0e10e
- OBSERVED: `pm-web-app/.stylelintrc.json` — absent at HEAD 1cc0e10e; created by this plan
- OBSERVED: `pm-web-app/src/test/stylelint-fixture.svelte` — absent at HEAD 1cc0e10e; created by this plan
