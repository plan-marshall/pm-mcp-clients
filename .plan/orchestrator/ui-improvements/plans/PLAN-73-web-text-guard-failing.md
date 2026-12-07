# PLAN-73: Web: Text Guard in Failing Mode

epic: ui-improvements
workstream: WS-03

> Staged plan spec — one shippable unit of work, ready for hand-off on the `runbook` lane.
> This spec is SELF-SUFFICIENT: the emitted command is a one-line pointer and carries no brief.

> **Cleanup 2026-12-03 at `52683fc1`** (full corpus cleanup: a read-only review of this spec against `origin/main`; binds over the body and the earlier sections where they differ; line anchors in the body are stale unless this note gives a new one: re-ground them at emit).
>
> - Verdict RE-SCOPE, stays `parked`: the gates on PLAN-70, PLAN-76 and the view plans are gone; what remains is the operator's Q-28 (the `state-id` rule: narrow the rule, a named allowlist, or render the ids as chips, per `texts-and-languages.adoc:194-196`), a trustworthy suite (the theme-readability workflow is red on `main`, so `-Pe2e` does not exercise the guard any more: validate with `npm run test:theme`), and PLAN-192's landing.
> - D1 residue: `ProcessDesigner` de 9 / en 8 and `ProjectExplorerView` 2 + 2 in `text-guard-baseline.json` (23 views, only these two have entries; the spec's "22 x 2" is stale; designer ids sit under `unit.*` in `common.{en,de}`; `stage-and-commit`, `landing.open`, `axis.landing` have no key). Model text is unmarked: `PlanView.svelte:1935-1936`, `CompletionReportView`, and the new `Chat` (`ChatTurn`/`ChatMarkdown`) once PLAN-192 mounts it. The rule extensions (aria-labels, chips, theme glyph, CC-F-05, split tokens) are not done (`textGuard.js:74-77`).
> - D2 failing mode: the guard reads the baseline through `theme-readability.spec.js:65-134,1073`: deleting it edits that spec (shared with the running PLAN-216). Four deliverables when emitted: D1a empty the two views, D1b mark the model text, D1c decide the rule extensions, D2 the failing mode. Never beside PLAN-210 (ProcessDesigner).

> **Operator decision 2026-12-03** (handle-open walk, design choice 3 of 5, the operator: "1"; binds over the body and the cleanup note): Q-28 is settled per group (the `state-id` rule): (a) a host-shaped value (a dotted hostname such as `github.com`, `de.cuioss`) is a value and not an id, so the rule is NARROWED to exclude it; (b) the designer's unit ids get catalogue titles (new keys under `unit.*` in `common.{en,de}` for `stage-and-commit`, `landing.open` and `axis.landing`, which have none), the id appears as a chip only where the operator types it (`texts-and-languages.adoc#titles`), and the `ProcessDesigner` baseline entries (de 9, en 8) are emptied; (c) no allowlist. D1 = empty `ProcessDesigner` and `ProjectExplorerView`; D1b marks the model text; D1c the rule extensions; D2 the failing mode (as in the cleanup note). It stays parked until the theme-readability workflow is green (PLAN-232) and PLAN-192 has landed, and runs never beside PLAN-210 (ProcessDesigner).

> **Landing note 2026-12-03 (PLAN-192 landed, #700 `44afd776`; `landings/PLAN-192.md`):** the plan and epic pages host the chat in `ObjectPage`'s side column (`chat=open` reader and per-subject store in `chat/registry.ts` are done), PLAN-192 is no longer running: drop it from any overlap or gate line, and re-read every anchor in `PlanView`, `EpicView`, `ObjectPage`, `WorkControlPanel` (chat block moved from `:1166-1200`), `ChatPanel` and `AppShell` at emit. PLAN-192 left `ChatPanel`'s CSS alone (its `max-width: 768px` site is still there).

> **Landing note 2026-12-04:** PLAN-210 (#711) landed: the `ProcessDesigner` baseline (de 9 / en 8) is unchanged and holds; the three new `aria-label` and `legend` texts come from the catalogue; PLAN-207 (#710) removed three `tokens.test.ts` allowlist rows.

> **Landing note 2026-12-05:** PLAN-221 (#722) landed: the tool-name and tool-target spans `PlanView.svelte:1869-1871` (lines 136, 149) are `:2057`. PLAN-232 (#721) landed: the theme-readability workflow is green on `main` (line 11: "red on `main`" is stale; `npm run test:theme` stays valid locally); the gate "PLAN-232 and PLAN-192 landed" is met, the plan stays parked on the operator's word.

> **Handle-open note 2026-12-05** (handle-open, orchestrator, threshold 70 set by the operator: "handle-open. auto-decide at 70%+ confidence"; see `epic.md` Decisions 2026-12-05): UNPARKED, now `staged`: its gates are met (Q-28 decided, PLAN-232 and PLAN-192 landed; "never beside PLAN-210" is moot, 210 landed). Lines 11 and 155 ("the theme-readability workflow is red on `main`", "the e2e suite is red on `main` (`designer.spec.js:264/272`, `chrome.spec.js:31`)") are STALE: the workflow is green on `main` since #721 (push runs `47463027413`, `47477398278`, `47507053998`, `47510768847`); a `-Pe2e` redness is a different claim, to be re-measured at the re-ground. Emit only into a free slot; it shares `control.{en,de}.properties` with the running PLAN-236 (2 files, under the five-file rule); the chain stays 73, 74, 75.

> **Operator decision 2026-12-05** (the operator, on the walk of the open items after handle-open: "Raise the threshold"; binds over the body): the process designer's two-pane threshold is raised from `calc(40rem + 1px)` (`ProcessDesigner.svelte:2206`, the `@container designer` rule) to about 45rem, so the text pane is at least about 400 px between 641 and 767 px; the design's "two tabs at phone width" (`process-designer.adoc:268-271`) stays the read-only `isPhone` case only. Taken here because this plan already edits `ProcessDesigner` (D1a): one CSS line and one test of the container rule, no new plan. Re-ground the line at emit; never beside PLAN-210's successors in `ProcessDesigner`.

> **Re-grounding 2026-12-06 (cleanup, read-only, at `main` `89d3df45`; NOT an emit).** Verdicts stamped (claim 1 contradicted, D1 already re-scoped). Emit-ready after this refresh; no file conflict with PLAN-137 or PLAN-204. Facts that bind over the body:
>
> - **Add a D0 (or hand it to a tiny plan): declare `BrowserSettingsView` (new in #729) in `DECLARED_VIEWS` (`theme-readability.spec.js:31`), give it a `text-guard-baseline.json` entry and visit `?tab=browser` in the audit.** The workflow is RED on `main` since #729 on exactly this guard (`:1234-1242`, run 47686395275); no plan owns it. "Trustworthy suite" is therefore not met.
> - D2's "`-Pe2e` passes" cannot hold: the guard sits in `theme-readability.spec.js`, which `-Pe2e` ignores (`playwright.config.js:18`); failing-mode evidence runs `npm run test:theme`. The `designer.spec.js:264/272` and `chrome.spec.js:31` reds are not what fails now: re-measure `-Pe2e` separately.
> - The baseline has entries for `ProcessDesigner` (de 9, en 8) and `ProjectExplorerView` (2+2) only; 23 views, not "22 x 2". Anchors: tool spans `PlanView.svelte:2064-2065`; `unit.*` keys `common.en.properties:394-407`; baseline reader `theme-readability.spec.js:64-155, 1072-1077`; `FIXED_RULES` `textGuard.js:75-81`. Surface additions: `ProcessDesigner.test.ts` (`:1753`), `ProcessDesigner.svelte` `:2206` (the 2026-12-05 two-pane threshold). "Never beside PLAN-210" is moot (#711).

> **Emit note 2026-12-07** (the operator, on the overlap question: "Emit PLAN-73"; binds over the body where they differ). The red-workflow fix the re-grounding note called D0 is appended as the LAST deliverable (the `BrowserSettingsView` declaration, its baseline entry and the `?tab=browser` visit; it is the one to land first, in the plan's own order, because it turns the workflow green again). Gates at emit: surface declarative with 12 resolved paths, `corpus spec-skills` `emit_allowed: true`, the one contradicted claim (claim 1) absorbed by the re-grounding note, dependencies PLAN-70 and PLAN-76 shipped. Overlap accepted by the operator: 4 code files with the running PLAN-204 (`EpicView.svelte`, `EpicView.test.ts`, `EpicDecompositionView.svelte`, `EpicDecompositionView.test.ts`; below the five-file blocking line); whichever merges second merges `main` and keeps both changes, and never touches the other plan's branch. PLAN-137 and PLAN-242 shipped; PLAN-241 runs beside it (CLI, disjoint).

## Objective

Switch the text guard to failing mode with an empty baseline, after the view plans replaced the affected screens (CC-S-07).

Source of this plan (read before scoping):

- `doc/claude_review/cross-cutting/plan.adoc#CC-S-07`
- `doc/claude_review/cross-cutting/proposals.adoc#CC-P-09`

## Deliverables

1. **Remaining violations fixed**
   - What: Fix every entry left in the baseline. Close the gaps the report-mode guard left (PLAN-01 landing,
     `landings/PLAN-01.md`):
     - The guard does not scan chips, aria labels or the theme-toggle glyphs that the browser shows. Extend its rule set
       to them, or record per element why it stays out.
     - CC-F-05 has no rule among CC-P-09's six. Add the rule, or record the decision that the guard cannot see it.
     - Split tokens (a word split across inline elements) stay invisible by PLAN-01's decision. Decide here whether
       the guard joins inline runs.
     - The browser clause reads "every violation the guard lists appears in the browser snapshot", not an equality
       of the two word sets.
     - Second landing message of PLAN-01 (`landings/PLAN-01.md`, addendum 2026-10-29), checked at HEAD a2f4d2c4:
       model-written text is unmarked in `PlanView.svelte` (the `tool-name` and `tool-target` spans) and
       `CompletionReportView.svelte` (no `data-model-text` at all); seven journeys record at "container visible",
       so give them a readiness anchor; the baseline keeps host-shaped `state-id` entries (`github.com`,
       `de.cuioss`), which no interface fix removes: narrow the rule or allow them, and say which.
     - Empty the 22 x 2 baseline lists from the journeys, never from a browser pass, and never with
       `TEXT_GUARD_BOOTSTRAP=1`.
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css, pm-dev-frontend:jest-testing, pm-dev-frontend:javascript-security
   - Done when:
     - The baseline is empty (evidence order: `none`)
     - Browser check (Playwright MCP) shows this deliverable's change as specified on: `fully-onboarded` and `running-work`: every route of the rail/header (overview, plan, epic, projects, decisions, reports, designer, system, cleanup, settings) in `de` and `en`; baseline and after snapshots plus screenshots kept in the plan's working area, re-taken after any later visual fix (the pull request lists them after the push; not a gate before it) (evidence order: `none`)
2. **Failing mode**
   - What: The guard fails on any violation; delete `text-guard-baseline.json`.
   - Persona: plan-marshall:persona-integration-tester
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:javascript-security
   - Done when:
     - Adding a raw enum to a view fails the spec (evidence order: `mutation-after`)
     - `PM_MOCK_WEB_PORT=20730 PM_WEB_PORT=20731 ./mvnw -pl pm-web-e2e verify -Pe2e` passes (evidence order: `none`)
     - Browser check (Playwright MCP) shows this deliverable's change as specified on: `fully-onboarded` and `running-work`: every route of the rail/header (overview, plan, epic, projects, decisions, reports, designer, system, cleanup, settings) in `de` and `en`; baseline and after snapshots plus screenshots kept in the plan's working area, re-taken after any later visual fix (the pull request lists them after the push; not a gate before it) (evidence order: `none`)
3. The theme-readability audit declares BrowserSettingsView (the red workflow on main)
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:jest-testing
   - Persona: implementer

Done when: BrowserSettingsView (new in #729) is listed in DECLARED_VIEWS of theme-readability.spec.js, has an entry in text-guard-baseline.json, and the audit visits ?tab=browser in both locales, so the declared-inventory assertion (theme-readability.spec.js, the view-files check) compares equal and every declared view is recorded as audited; npm run test:theme in pm-web-e2e passes at the head, and the .github/workflows/theme-readability.yml run on the merge commit is green (evidence order: test-first: the failing npm run test:theme output before the fix is named in the progress record); a baseline entry for the view carries only violations the guard actually reports and is never written with TEXT_GUARD_BOOTSTRAP=1.

## Standing Constraints

- **Svelte standards (the operator, 2026-11-29).** Before the first change to a `.svelte` file or a Svelte module (`*.svelte.ts`, a store, a rune-based module), load the skill `svelte-core-bestpractices` and apply it as a standard beside `pm-dev-frontend`. It is a global skill without a bundle (`~/.agents/skills/svelte-core-bestpractices`, linked from `~/.claude/skills/`), so it is deliberately NOT on the `Skills:` lines: the lane probes those as `bundle:skill` in its own install and would stop with `named_skill_not_found`. A harness that cannot load it is a blocker reported to the operator, never a silent skip. Where it and this repository disagree, the repository wins (`CLAUDE.md` Web Standards, the design of `doc/design/`, no new dependency). The landing report states `skills added: svelte-core-bestpractices, modern-web-guidance, reason: operator standing rule 2026-11-29`.
- **Modern Web Guidance (the operator, 2026-11-29).** Before the first change to HTML, CSS or client-side code of `pm-web-app`, also load the global skill `modern-web-guidance` (`~/.agents/skills/modern-web-guidance`, installed with `npx skills add GoogleChrome/modern-web-guidance -g` at the vetted commit `2b4aa13`; `pm-web-app/doc/developer/modern-web-guidance.adoc`), for the same reason not on the `Skills:` lines. Use only its `search` and `retrieve`, and run every call with the telemetry off: `DISABLE_TELEMETRY=1 npx -y modern-web-guidance@latest search "<query>" …`. Never run `legacy-scan`, `set-allow-volatile-features` or `set-allow-origin-trials`, and never commit a `.mwgrc`. A guide is a pattern for plain HTML: adapt it to Svelte, never paste it, and never let it add a dependency or overrule `CLAUDE.md`, the design of `doc/design/` or the web app's objective checks. Name the guides applied in the landing report (id and one line each). A harness that cannot load the skill or run its search is a blocker reported to the operator, never a silent skip.
- ZERO Sonar findings (the operator, 2026-11-05): the pull request merges with 0 open new-code issues (SonarCloud project `plan-marshall_pm-mcp-clients`), read at the pull request head after the push (`unknown` for a failed read, never `0`); every open issue is fixed in a commit of THIS pull request, and a dismissal is made only on the operator's selection. State `sonar_open_new_issues=N` in the landing message. This is a merge gate, not a deliverable's Done-when.
- Build and test through Maven only (CLAUDE.md). Beside the lane's build gate, these module builds pass at the head: `./mvnw -pl pm-web-app verify`, `PM_MOCK_WEB_PORT=20730 PM_WEB_PORT=20731 ./mvnw -pl pm-web-e2e verify -Pe2e`, `./mvnw -pl pm-api verify`.
- No new dependency or plugin unless this spec names it as approved by the operator.
- Frontend standards (`CLAUDE.md`, `PLAN-80`): `pm-dev-frontend` (`javascript`, `css`, `jest-testing`, `lint-config`, `javascript-security`) and `pm-dev-frontend-cui` (`cui-javascript-project`) apply to `pm-web-app` and `pm-web-e2e`; text from the runtime or from a model reaches the DOM through text-treating sinks only (no `innerHTML`, `outerHTML`, `insertAdjacentHTML`, `{@html}`); a test waits on a condition, never on an arbitrary timer; the tests run on Vitest with Testing Library and the `jest-testing` standards apply as method.
- Ports of this plan: mock web port `20730`, app port `20731` (`AGENTS.md` § Ports, made passable by `shared-port-assignment`, PLAN-76). Pass them to every mock, app and e2e start; other plans may run at the same time, so never stop or reuse a process this worktree did not start, and an assigned port that is in use is a blocker, never a reason to take another port.
- Browser check of the rendered output, with the Playwright MCP server of `opencode.json`, following `AGENTS.md` § Browser checks: start the mock (`./mvnw -pl pm-mock-runtime exec:java -Dexec.args="--scenario <scenario> --web-port 20730"`), then `PM_MOCK_WEB_PORT=20730 ./pm-web-app/start.sh -p 20731` (read the port from `pm-web-app/target/pm-web-app.port`); the MCP browser starts with an empty profile, so pair again every session with a fresh single-use code (`POST http://127.0.0.1:20730/mock/pairing`, then open `<app>/pair#code=<CODE>`), never through the `Network:` URL; reach a state with `POST /mock/goto/<state>` and a reload. Check each target in `de` and `en`, dark and light, at 1440 × 900 and 390 × 844 (`browser_resize`). Read the page through `browser_snapshot` (the accessibility tree is the evidence of text and structure) and keep one `browser_take_screenshot` per target; the server writes to its `--output-dir` `.plan/temp/playwright-mcp/` (`opencode.json`), so name every file `{plan}-{target}-{before|after}` and never write to the repository root. Take a baseline snapshot BEFORE the change and one AFTER, and record both paths in the progress record. The visible text of a checked view shows no raw enum, state id, `{placeholder}`, ISO time or emoji outside model-written blocks. Stop the app (`./pm-web-app/stop.sh`) and the mock afterwards. If the Playwright MCP server is not available in the run, the browser Done-when clauses are NOT met — a blocker reported as such, never replaced by a unit test or skipped.
- This project analyses its pull requests with SonarCloud (project `plan-marshall_pm-mcp-clients`, `.github/project.yml`; provider `plan-marshall:workflow-integration-sonar` and step `default:sonar-roundtrip` in `.plan/marshal.json`) — treat it as `sonar: configured` even where `runbook_lane resolve` reports `not_configured` (its `credentials_config` block is missing; see the epic's Watches). An open Sonar issue is fixed in a pushed commit, or dismissed with a stated reason recorded as `{issue-key}: {reason}` in the run's progress record and transmitted through the plan-less transition verb, `plan-marshall:workflow-integration-sonar:sonar_rest transition --issue-key {key} --transition {falsepositive|wontfix}`. A dismissal the run cannot transmit is a blocker, never a silent pass. The merge gate reads the open-issue count at the head — `0` confirmed, or every remaining issue dismissed — and an `undecidable` read blocks.

## Claim Labels

- OBSERVED: the review of 2026-10-25 states this work in `doc/claude_review/cross-cutting/plan.adoc#CC-S-07`, `doc/claude_review/cross-cutting/proposals.adoc#CC-P-09` — read at `doc/claude_review/cross-cutting/plan.adoc`
  - verdict: corroborated | checked_at: 89d3df454712394dd432c7d3cb2cfe1787704a7b | by: ui-improvements/cleanup | rescoped: n/a | evidence: cross-cutting/plan.adoc:52-54 CC-S-07, CC-P-09; proposals.adoc:102-103 (89d3df45)
- Re-grounded note at HEAD 94bbefe1 (cleanup 2026-11-02): Baseline text-guard-baseline.json and textGuard.js still exist (CC-S-07 says delete the baseline); baseline is non-empty (e.g. EpicView de foreign-word paused, DecisionView de raw-enum ci_check) and was last touched by 9890d74b/5f9e60da; many views listed as touched changed since the anchor, so the amount of residue should be re-counted at outline.
  - verdict: contradicted | checked_at: 89d3df454712394dd432c7d3cb2cfe1787704a7b | by: ui-improvements/cleanup | rescoped: yes | evidence: text-guard-baseline.json holds entries only for ProcessDesigner (de 9, en 8) and ProjectExplorerView (2+2); EpicView and DecisionView are empty; 23 views (D1 already re-scoped to the two views) (89d3df45)
- Verify-first clause: the review was written against HEAD `c4dc9bb4` and read code only to confirm causes. Before each deliverable, re-read the named files at the current HEAD and confirm or refute every HYPOTHESIS above; a refuted cause re-scopes the deliverable and is reported, never silently worked around.
  - verdict: unverifiable | checked_at: 89d3df454712394dd432c7d3cb2cfe1787704a7b | by: ui-improvements/cleanup | rescoped: n/a | evidence: Procedural verify-first clause (89d3df45)

## Expected Surface


- OBSERVED: `pm-web-e2e/tests/helpers/textGuard.js` — present at HEAD 1cc0e10e
- OBSERVED: `pm-web-e2e/tests/text-guard-baseline.json` — present at HEAD 1cc0e10e
- OBSERVED: `pm-web-e2e/tests/text-guard.spec.js` — present at HEAD 1cc0e10e
- OBSERVED: `pm-web-app/src/lib/views/` — present at HEAD 1cc0e10e
- OBSERVED: `pm-web-app/src/lib/components/` — present at HEAD 1cc0e10e
- OBSERVED: `pm-api/src/main/resources/messages/common.en.properties` — present at HEAD 1cc0e10e
- OBSERVED: `pm-api/src/main/resources/messages/common.de.properties` — present at HEAD 1cc0e10e
- OBSERVED: `pm-api/src/main/resources/messages/control.en.properties` — present at HEAD 1cc0e10e
- OBSERVED: `pm-api/src/main/resources/messages/control.de.properties` — present at HEAD 1cc0e10e
- OBSERVED: `pm-web-e2e/tests/theme-readability.spec.js` — present at HEAD 7b60cec0 (cleanup 2026-11-22, declared surface understated)
- OBSERVED: `pm-api/src/main/resources/messages/designer.en.properties` — present at HEAD 3dea04b2 (cleanup 2026-11-25, declared surface understated)
- OBSERVED: `pm-api/src/main/resources/messages/designer.de.properties` — present at HEAD 3dea04b2 (cleanup 2026-11-25, declared surface understated)

## Dependencies and Sequencing

- Depends on: PLAN-70, PLAN-76
- Dependency notes (moved out of the declaration by the cleanup of 2026-12-05, which holds plan ids only so that `corpus dependencies` can read it; the text is unchanged): `PLAN-70` (`web-light-theme-pass`), `PLAN-76` (`shared-port-assignment`)
- Overlaps with: none known at staging
- Adjacent to: none

## Design Review 2026-11-06 (Amendment)

Source: `inbox/archive/design-review/design-review-010.md` § Per-plan instructions (messages 006, 007, 008, 009). **Gate: D1,
the D4 web chat, the per-view packages (including the views no staged plan owns) and PLAN-70**, as `PLAN-72`. Queue status:
`parked`; the orchestrator re-grounds this spec when it is restarted. The Expected Surface above is NOT widened now (a parked
row is not in the disjointness gate population). Its expected first failures, to list in the spec when restarted:

- wire values in tags (006);
- literals and glyph labels (007);
- machine ids as labels, raw `e.message`, labels with colons or title case (008);
- `start.*` keys reused in the chat instead of `control.chat.*` (009).

## Re-Grounding 2026-11-14 (cleanup)

Verdicts persisted per claim at `dc811fb3` (`corpus set-verdict`, by `ui-improvements/cleanup`). Read before the outline:

- The text-guard baseline now has 23 views × 2 (`UnreachableView`, 6e8c29af), not 22.

## Re-Grounding 2026-11-22 (cleanup, at `7b60cec0`)

Verdicts persisted per claim by `ui-improvements/cleanup` (`corpus set-verdict`, origin/main `7b60cec0`; sibling repos read at their local refs only). Contradicted claims are stamped `rescoped: yes` with the corrections below; read before the outline:

- Claim 1 contradicted (`rescoped: yes`, same deliverable, smaller residue): the text-guard baseline is non-empty but only `ProcessDesigner` (de 9 + en 8) and `ProjectExplorerView` (2+2: `de.cuioss`, `github.com`) remain; `EpicView` and `DecisionView` are empty, so the cited examples are stale. `CompletionReportView` still has no `data-model-text`; `PlanView` has 4. Parked behind PLAN-70.


## Re-Grounding 2026-11-25

Re-grounded by the cleanup of 2026-11-25 (read-only sub-agent, contradictions spot-checked by the orchestrator) at `3dea04b2`, against the code and the design and specification changes since 2026-11-15: #570 (`20f971fe`: `over_size`, `epic.overlap_found`, `stale`→`unreadable`, the phase `sanity-check`), pm-mcp-core #607/#614 and plan-marshall-documentation #201/#202 ("observe facts instead of predicting them", two rounds), clients #578 (protected project configuration waits for the operator's decision) and the inbox messages `doc-review-2026-11-17-001` and `doc-review-2026-11-24-001`. **This section binds over the body where they differ.**

- Claim 1 contradicted: the baseline holds only `ProcessDesigner` (de 9, en 8) and `ProjectExplorerView` (4: `de.cuioss`, `github.com`); `EpicView` and `DecisionView` are empty.
- **D1** = empty the two remaining views; decide narrow-or-allow per element for the host-shaped ids and the designer's unit ids (their texts come from `designer.*.properties`); mark the plan view's tool-name/tool-target spans as model text (`PlanView.svelte:1317-1321`). The PLAN-70 dependency is a file overlap (`theme-readability.spec.js`), not a content one.

## Re-Grounding 2026-11-28 (at `33aed802`)

Re-grounded by the cleanup of 2026-11-28: a read-only leaf, with the verdicts stamped by the orchestrator. It covers #576 through #612, among them PLAN-55, PLAN-135 (web chat core), PLAN-199 (predictions and `over_size` removed), PLAN-198 (ADR 002: tests read no documentation, and design text sections are link-only) and PLAN-138 (terminal chat). **This section binds over the body and the earlier sections where they differ.**

- **Gate:**
  - **Needs the operator's word:** narrow the `state-id` rule, or allow the host-shaped ids (`github.com`, `de.cuioss` in `ProjectExplorerView`) and the designer's unit ids.
  - It also waits on PLAN-136, with which it shares 5 code files: `common.{en,de}`, `control.{en,de}` and `theme-readability.spec.js`.
- **Claim 1 contradicted:** the baseline is unchanged since `3dea04b2`. Only `ProcessDesigner` (de 9, en 8) and `ProjectExplorerView` (2 + 2) remain; every other view is empty.
- Unit names are the `unit.*` keys in `common.{en,de}` (`common.en.properties:392-401`), not `designer.*`.
  - `stage-and-commit`, `landing.open` and `axis.landing` have no key.
  - A new key goes into the pack (ADR 002). Delete its "Texts to add" row if one exists.
- The tool-name and tool-target spans moved to `PlanView.svelte:1869-1871` and are still unmarked. `CompletionReportView` has no `data-model-text`.
- **Chat:** `ChatTurn` and `ChatMarkdown` carry no `data-model-text`.
  - Today the chat is mounted only in `dev/ChatFixture.svelte`.
  - It becomes a guard failure once PLAN-137 or PLAN-192 mounts it. Mark the model-written text then.
- D2 needs the e2e suite green, and it is red on `main` (`designer.spec.js:264/272`, `chrome.spec.js:31`).

## Hand-Off Command

Lane: `runbook` (run with opencode).

```text
/plan-marshall-runbook-lane plan=.plan/orchestrator/ui-improvements/plans/PLAN-73-web-text-guard-failing.md
```

## Write-Boundary

The plan implementing this spec touches only its own repository source and tests (and, where a deliverable says so,
the sibling repository `plan-marshall-documentation`). It creates and edits NO file under `.plan/orchestrator/` other than its own
`inbox/{sender}-{seq}` message — the orchestrator owns every other ledger write — and reports
its outcome through its PR and its inbox message. The inbox exception's qualifiers and the
sole sanctioned write mechanism are stated in
`persona-plan-orchestrator/standards/orchestration-model.md` § Ledger Write-Boundary.

- OBSERVED: `pm-web-e2e/tests/helpers/textGuard.js` — present at HEAD 1cc0e10e
- OBSERVED: `pm-web-e2e/tests/text-guard-baseline.json` — present at HEAD 1cc0e10e
- OBSERVED: `pm-web-e2e/tests/text-guard.spec.js` — present at HEAD 1cc0e10e
- OBSERVED: `pm-web-app/src/lib/views/` — present at HEAD 1cc0e10e
- OBSERVED: `pm-web-app/src/lib/components/` — present at HEAD 1cc0e10e
- OBSERVED: `pm-api/src/main/resources/messages/common.en.properties` — present at HEAD 1cc0e10e
- OBSERVED: `pm-api/src/main/resources/messages/common.de.properties` — present at HEAD 1cc0e10e
- OBSERVED: `pm-api/src/main/resources/messages/control.en.properties` — present at HEAD 1cc0e10e
- OBSERVED: `pm-api/src/main/resources/messages/control.de.properties` — present at HEAD 1cc0e10e
