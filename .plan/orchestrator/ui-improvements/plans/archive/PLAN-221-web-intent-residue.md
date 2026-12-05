# PLAN-221: The Intent Tab Reads Once and Says a Failed Read Once, and the Intent Panels' Residue

epic: ui-improvements
workstream: WS-03

> Staged plan spec, one shippable unit of work, for the `runbook` lane. Staged 2026-11-30 on the operator's word in the guided open-items session: "L3-5 goes to N12; the rest becomes a small plan". The word is recorded at the Open Defect "PLAN-179 residue (recorded 2026-11-30, `landings/PLAN-179.md`)".
> - Sources: `landings/PLAN-179.md` L3-3, L3-4 and the D4 gaps (the tests that cannot fail); the remainders `landings/PLAN-179.md` § "Items of earlier plans checked" names: PLAN-145 L3-4, L3-6 and L3-8 (`landings/PLAN-145.md`), and PLAN-146 L3-9 (`landings/PLAN-146.md`).
> - Not here: PLAN-179 L3-5 (the live regions, → N12) and L3-1/L3-2 (→ PLAN-204 D0, the operator's question 10).
> - Grounded at `origin/main` `ae80c281`. Line numbers are at `ae80c281`.
> This spec is SELF-SUFFICIENT. **It adds no dependency.**

> **Cleanup 2026-12-03 at `52683fc1`** (full corpus cleanup: a read-only review of this spec against `origin/main`; binds over the body and the earlier sections where they differ; line anchors in the body are stale unless this note gives a new one: re-ground them at emit).
>
> - Verdict KEEP; every item open; its gates are met (PLAN-220 landed, PLAN-208 shipped). May emit while PLAN-192 runs: the Intent-tab block and `loadIntent` are a different region of the same hot file `PlanView.svelte`; the running PLAN-204 rewrites `EpicIntentPanel.test.ts :252-277` (this plan adds heading cases and leaves those lines alone): the second to merge keeps both.
> - Refresh the `PlanView.svelte` anchors: `loadIntent :494-541`, the event refresh `:813`, the tab's retry line and `role="status"` `:2350-2361`, the panels `:2367-2373`; the outline failure is still swallowed `:530`; `OutlinePanel.test.ts:315`, `PlanIntentPanel.test.ts:487` (out-of-order tests); `intent-and-outline.adoc:165` still says "pending while questions wait"; D2 `EpicIntentPanel.svelte:166-167`, `intent.en.properties:38`; D3 `PlanIntentPanel.test.ts:285-286`, `BuilderCheckList.test.ts:114,132-133`, the dev fixture `+page.svelte:313-320`; D4 `intent.spec.js:95`.
> - If PLAN-211 has not landed, its spinner-label edits to the panels' wait states move with them into the tab. Overlaps PLAN-209 (2), PLAN-72 (2 files), none blocking.

> **Operator decision 2026-12-03** (handle-open walk, the operator chose to fold): one small fold: `white-space: nowrap` on `child-task__id` (`pm-web-app/src/lib/components/NodeNarrative.svelte:170-171`; no nowrap today) and the `format:check` fix of PLAN-208's landing; add `NodeNarrative.svelte` and its test to the Expected Surface. Source: the PLAN-208 entry in `epic.md`.

> **Landing note 2026-12-03 (PLAN-192 landed, #700 `44afd776`; `landings/PLAN-192.md`):** the plan and epic pages host the chat in `ObjectPage`'s side column (`chat=open` reader and per-subject store in `chat/registry.ts` are done), PLAN-192 is no longer running: drop it from any overlap or gate line, and re-read every anchor in `PlanView`, `EpicView`, `ObjectPage`, `WorkControlPanel` (chat block moved from `:1166-1200`), `ChatPanel` and `AppShell` at emit. PLAN-192 left `ChatPanel`'s CSS alone (its `max-width: 768px` site is still there).

> **Landing note 2026-12-04:** PLAN-211 (#708) landed: the hypothesis "PLAN-211 has not landed" is false; the intent-panel spinners carry labels (`EpicIntentPanel`, `PlanIntentPanel`, `PlanView`), and the wait states moving into the tab must carry them (a noun label shows as visible text under reduced motion).

> **Landing note 2026-12-04:** PLAN-214 (#715 `bbbe0b4f`) landed: line shifts `client.ts` +10 after `:553`, `MockRuntimeEngine.java` +1 after about `:1580` and about +3 after `:9044`, `PlanChanges.svelte` about +19 after `:400`, `running-work.json` +2 after `:3608`; `fix-relay`'s `change` is now 16/340/27/2 (a cut list of 12 plus 4). `client.ts:2773` is `:2783` (lines 112, 211, 212).

> **Emit note 2026-12-04** (the operator: "analyze, land and emit"; gates at emit: surface declarative, 0 files shared with the running PLAN-204 and PLAN-217, spec-skills `emit_allowed`, 0 done-when findings, no blocking verdict row): grounded before the landings of PLAN-211 (#708), 214 (#715), 235 (#716) and 233 (#714); `client.ts:2773` is `:2783`; the intent-panel spinners carry labels (`EpicIntentPanel`, `PlanIntentPanel`, `PlanView`) and the wait states moving into the tab must carry them (a noun label shows as visible text under reduced motion); merge main and re-read every anchor at start (verify-first).

## Objective

The plan's Intent tab and the intent panels still carry PLAN-179's residue and three older remainders:
- **L3-3: up to three banners for one outage.** The Intent tab has three readers of the same records, and each re-reads on the same event:
  - the tab itself: `loadIntent`, `PlanView.svelte:488-535`, on events at `:800-802`;
  - `PlanIntentPanel.svelte:83-121`;
  - `OutlinePanel.svelte:52-93`.
  Each reader draws its own "The record could not be read …" line, with its own retry and its own `role="status"` (`PlanView.svelte:2251-2266`, `PlanIntentPanel.svelte:231-243`, `OutlinePanel.svelte:145-158`). The tab already reads both records, so the panels' reads are duplicates. One event costs two intent reads and two outline reads. An outline failure in the tab's own read is swallowed (`PlanView.svelte:525-530`).
- **L3-4:** `intent.spec.js:95` polls `reads.length` until it is `2`. With the plan filter of `refreshesIntentView` reverted, the foreign event alone reaches 2, so the negative half can pass on a mutant.
- **Tests that cannot fail:**
  - the two out-of-order tests (`OutlinePanel.test.ts:315-335`, `PlanIntentPanel.test.ts:487-507`) assert before the older read's continuation has run;
  - `/vote/i` (`PlanIntentPanel.test.ts:282-287`);
  - the `.status-label*` absence assertions of `BuilderCheckList.test.ts`, which PLAN-145 named at `:116,134-135` and which now stand at `:114` and `:132-133`.
- **PLAN-145 L3-4 remainder:** the reason toggle is named by the verdict word alone (`PlanIntentPanel.svelte:282-296`).
- **PLAN-145 L3-6 remainders:**
  - a plan without a builder check draws the section's title and nothing else (`BuilderCheckList.svelte:56-59`);
  - a `pending` check with no question says "questions wait" (`:66`).
- **PLAN-145 L3-8 remainder:** the dev fixture draws the panels once per theme, and their inner `id`s repeat on the page (`criterion-…` `PlanIntentPanel.svelte:272`, `criterion-reason-…` `:308`, `deliverable-…` `OutlinePanel.svelte:175`).
- **PLAN-146 L3-9:** the epic panel heads its checks "Completion review" even when every check is `pending` (`EpicIntentPanel.svelte:166-167`).

**The decision for L3-3: one outage, one notice.**
- The Intent tab is one view whose content is two records. The design's loading pattern says that a refresh that fails keeps what the view shows, shows the block beside it, and that the block's act repeats *the read* (`components.adoc:474`).
- The intent design says a new revision is shown "with `the record changed` once" (`intent-and-outline.adoc:247`).
- So the tab is the only reader of the intent and outline records in the plan view. It hands the records to the panels, draws one notice with one retry that reads both records again, and draws one `the record changed`.
- Three independent readers cannot meet this: they fail, announce and recover separately, and they can disagree.

## Deliverables

1. **The Intent tab reads each record once and says a failed read once (PLAN-179 L3-3; the two out-of-order tests)**
 - What:
 - **One reader.**
   - `loadIntent` (`PlanView.svelte:488-535`) stays the only reader of the intent and the outline in the plan view, and keeps its sequence guard (`:497,510,521,526,531`).
   - It hands the records down: `record` to `PlanIntentPanel`, `check` to `BuilderCheckList` (already a prop), `record` to `OutlinePanel`.
   - The two panels read nothing and subscribe to nothing. Their own `onMount` reads, subscriptions, wait states and refresh-failed lines go (`PlanIntentPanel.svelte:83-121,216-243`, `OutlinePanel.svelte:52-93,129-158`).
   - `planId` stays a prop for the head and the default links.
 - **One notice.**
   - A refresh in which either read fails keeps both records on screen and draws one line at the top of the tab: `plan-intent-refresh-failed`, `intent.record.read_failed`, `role="status"` as today. Its one retry reads both records again.
   - A failed first read of the intent draws the tab's `ErrorState`, as today (`:2237-2243`).
   - When the intent's first read succeeds and the outline's fails, the outline's place draws the `ErrorState` (`announce={false}`), never `intent.outline.none`.
 - **One `the record changed`.** A refresh that answers a new revision of either record says it once, at the tab (`intent-and-outline.adoc:247`). Use `changedRevision` of `intentEvents.ts:106-114` as the panels do today.
 - **The open reason survives.** An expanded reason stays open across a refresh, because a new `record` prop does not remount the panel.
 - **The dev fixture** (`routes/dev/components/+page.svelte:283-310`) already reads both records. It passes them to the panels in the same way.
 - **The out-of-order tests.** The two tests that cannot fail go with the panels' reads. Their guard is the tab's and is tested there.
 - **The design.** `plan-view-interaction.adoc:121` (#intent) gains one sentence: the tab reads its records once for all its parts, and a failed refresh is said once at the top of the tab, with one retry.
 - **Unchanged:** today's `role="status"` mechanics. L3-5 is N12's.
 - Persona: plan-marshall:persona-implementer
 - Skills: pm-dev-frontend:javascript, pm-dev-frontend:jest-testing, pm-documents:ref-asciidoc
 - Done when:
 - `PlanView.test.ts`: both reads fail on a `phase.changed` of the plan. The tab then shows exactly one element with "The record could not be read" and exactly one retry, and the intent panel and the outline stay rendered. The retry calls `getPlanIntent` once and `getPlanOutline` once. It fails on a revert (evidence order: `test-first`).
 - `PlanView.test.ts`: one `phase.changed` of the plan calls `getPlanIntent` exactly once and `getPlanOutline` exactly once. It fails on a revert, where each is called twice (evidence order: `test-first`).
 - `PlanView.test.ts`: the intent answers and the outline's first read fails. The outline's place shows the `ErrorState` and not "The outline has not been written yet." It fails on a revert (evidence order: `test-first`).
 - `PlanView.test.ts`: a refresh that answers a new revision shows "the record changed" exactly once in the tab. It fails on a revert (evidence order: `test-first`).
 - `PlanView.test.ts`: two refreshes answer out of order, for the intent and for the outline. The assertion runs after the older read's promise has settled and its continuation has run (awaited, no timer wait), and the newer revision stands. It fails with the `request !== intentRequest` checks removed (evidence order: `mutation-after`).
 - `PlanIntentPanel.test.ts` and `OutlinePanel.test.ts`:
   - each panel renders a given record, and `getPlanIntent`, `getPlanOutline` and `subscribeEvents` are never called;
   - an expanded reason stays open when the `record` prop changes to a new revision.
   - It fails on a revert (evidence order: `test-first`).
2. **The intent panels name and state what they show (PLAN-145 L3-4 and L3-6 remainders, PLAN-146 L3-9)**
 - What:
 - **The reason toggle** (`PlanIntentPanel.svelte:282-296`) gets an accessible name.
   - The name starts with its visible verdict word and names the criterion, through a new key `intent.criteria.reason_toggle`: en `{state}: the reason for {criterion}`, de `{state}: der Grund zu {criterion}`.
   - `aria-expanded` and `aria-controls` stay.
 - **No builder check, no section.**
   - A record without `builder_check` draws no builder-check section. Two design rules say so: "A field the record does not carry is left out" (`intent-and-outline.adoc:19`), and the tab "shows no empty sections" (`plan-view-interaction.adoc:121`).
   - `BuilderCheckList`'s `check` prop becomes non-null. The tab and the fixture draw the component only when there is a check.
 - **A pending check without a question.**
   - It says that no question has been asked yet, not "questions wait". New key `intent.builder.state.no_questions`: en `no question yet`, de `noch keine Frage`.
   - `intent-and-outline.adoc:165` gains half a sentence stating it.
   - A `pending` check with at least one question keeps "questions wait".
 - **The epic's heading** (`EpicIntentPanel.svelte:166-167`) follows `intent-and-outline.adoc:218-219`:
   - while every check is `pending`, the checks stand under the heading "Done when" (`intent.epic.done_when`), with no "Completion review" heading and no repeated label;
   - once a check carries `met` or `not_met`, the heading is "Completion review" with the "Done when" label, as today.
 - Persona: plan-marshall:persona-implementer
 - Skills: pm-dev-frontend:javascript, pm-dev-frontend:jest-testing, pm-documents:ref-asciidoc
 - Done when:
 - `PlanIntentPanel.test.ts`: `getByRole('button', { name: 'not met: the reason for AC-002' })` finds the toggle, with `aria-expanded`. It fails on a revert (evidence order: `test-first`).
 - `PlanView.test.ts`: a record without `builder_check` shows the intent and the outline, and no `builder-check`. It fails on a revert (evidence order: `test-first`).
 - `BuilderCheckList.test.ts`:
   - `{ resolution: 'pending', questions: [] }` reads `no question yet`, not `questions wait`;
   - `pending` with one question still reads `questions wait`.
   - It fails on a revert (evidence order: `test-first`).
 - `EpicIntentPanel.test.ts`:
   - a record whose checks are all `pending` draws the heading "Done when" and no "Completion review";
   - a record with one `met` check draws "Completion review".
   - It fails on a revert (evidence order: `test-first`).
3. **The tests that cannot fail, and the fixture's ids (PLAN-179 D4 gaps; PLAN-145 L3-8)**
 - What:
 - **`/vote/i`** (`PlanIntentPanel.test.ts:282-287`) goes, with the reason in the commit message:
   - `readPlanIntent` builds the record from named members only (`client.ts:2773-…`), so a vote member cannot reach the panel;
   - the design rule is `intent-and-outline.adoc:252`.
 - **The absence assertions of `BuilderCheckList.test.ts`** (`:114`, `:132-133`) go. They assert the absence of a `StatusLabel` from a component that never imports one. The full-text assertions of those cases stay.
 - **The out-of-order tests** go with deliverable 1, and their guard is tested in `PlanView.test.ts`.
 - **Unique ids in the fixture.**
   - `PlanIntentPanel` and `OutlinePanel` take an optional `idPrefix` (default `''`). It prefixes the ids `criterion-…`, `criterion-reason-…` (and the `aria-controls` that names it) and `deliverable-…`.
   - The plan view passes none, so its ids and the outline's default `?tab=intent#criterion-…` links stay as they are.
   - The fixture passes the theme. Its `deliverableHref` and `criterionHref` (`+page.svelte:313-320`) name the ids of their own theme.
 - Persona: plan-marshall:persona-implementer
 - Skills: pm-dev-frontend:javascript, pm-dev-frontend:jest-testing
 - Done when:
 - `PlanIntentPanel.test.ts` carries no `/vote/i` assertion, and `BuilderCheckList.test.ts` none of the `.status-label*` absence assertions (evidence order: `none`).
 - `routes/dev/components/+page.test.ts`: once the fixtures answer, with one reason opened in each theme, no `criterion-*`, `criterion-reason-*` or `deliverable-*` id occurs twice in the document. Each fixture's deliverable and criterion links point at an id inside the same theme's section. It fails on a revert (evidence order: `test-first`).
 - `PlanIntentPanel.test.ts`: with `idPrefix` given, the toggle's `aria-controls` names the prefixed reason id and `document.getElementById` finds the reason. It fails on a revert (evidence order: `test-first`).
4. **The e2e and the browser check (PLAN-179 L3-4)**
 - What:
 - **The live-refresh case** (`intent.spec.js:72-96`) can fail on the mutant.
   - The foreign event's absence of a read is checked against a barrier that the stream delivers after it. For example, wait with `page.waitForRequest` for a non-intent read that the own event triggers, then read `reads.length` once with `expect(reads).toHaveLength(…)`. Do not poll toward a value the mutant passes through.
   - After deliverable 1 the tab is the intent's only reader, so the own event costs one intent read. The comment at `:86-88` says so.
 - **One notice in the browser.**
   - A new case routes the intent and outline reads to `503` after their first answer, with `page.route` (precedent `epic-view.spec.js:282`; the mock is not changed). It then broadcasts the plan's own `phase.changed`.
   - The tab shows exactly one "could not be read" text and one retry.
 - **No empty builder section:** `/plans/relay-auth-v2?tab=intent` (a light-lane record without `builder_check`, `running-work.json:1327-1344`) shows no `builder-check`.
 - **Browser check** (Playwright MCP), scenario `running-work`. At 1440 × 900 and 390 × 844, `de` and `en`, dark and light:
   - `/plans/fix-relay?tab=intent`: `browser_snapshot` names the reason toggle with its verdict and criterion;
   - `/plans/relay-auth-v2?tab=intent`: no builder section;
   - `/dev/components`: `browser_evaluate` finds no duplicate `id` among `criterion-*`, `criterion-reason-*` and `deliverable-*`;
   - `/epics/relay-hardening?tab=intent`: the checks under "Completion review" (`running-work.json:1449-1480` carries decided checks).
 - Persona: plan-marshall:persona-implementer
 - Skills: pm-dev-frontend:javascript
 - Done when:
 - `intent.spec.js`, each shown by a reverted run (evidence order: `mutation-after`):
   - the live-refresh case fails with the plan filter of `refreshesIntentView` (`intentEvents.ts:84-90`) reverted to the name filter alone;
   - the one-notice case fails with the panels' own refresh-failed lines restored;
   - the `relay-auth-v2` case fails with the unconditional `<BuilderCheckList>` restored.
 - Browser check with the targets above, in `de` and `en`, dark and light, at 1440 × 900 and 390 × 844, with the snapshots and screenshots named below (evidence order: `mutation-after`).

## Standing Constraints

- **Svelte standards (the operator, 2026-11-29).** Before the first change to a `.svelte` file or a Svelte module (`*.svelte.ts`, a store, a rune-based module), load the skill `svelte-core-bestpractices` and apply it as a standard beside `pm-dev-frontend`. It is a global skill without a bundle (`~/.agents/skills/svelte-core-bestpractices`, linked from `~/.claude/skills/`), so it is deliberately NOT on the `Skills:` lines: the lane probes those as `bundle:skill` in its own install and would stop with `named_skill_not_found`. A harness that cannot load it is a blocker reported to the operator, never a silent skip. Where it and this repository disagree, the repository wins (`CLAUDE.md` Web Standards, the design of `doc/design/`, no new dependency). The landing report states `skills added: svelte-core-bestpractices, modern-web-guidance, reason: operator standing rule 2026-11-29`.
- **Modern Web Guidance (the operator, 2026-11-29).** Before the first change to HTML, CSS or client-side code of `pm-web-app`, also load the global skill `modern-web-guidance` (`~/.agents/skills/modern-web-guidance`, installed with `npx skills add GoogleChrome/modern-web-guidance -g` at the vetted commit `2b4aa13`; `pm-web-app/doc/developer/modern-web-guidance.adoc`). For the same reason, it is not on the `Skills:` lines.
- Use only its `search` and `retrieve`, and run every call with the telemetry off: `DISABLE_TELEMETRY=1 npx -y modern-web-guidance@latest search "<query>" …`.
- Never run `legacy-scan`, `set-allow-volatile-features` or `set-allow-origin-trials`, and never commit a `.mwgrc`.
- A guide is a pattern for plain HTML: adapt it to Svelte, never paste it. It never adds a dependency or overrules `CLAUDE.md`, the design of `doc/design/` or the web app's objective checks.
- Name the guides applied in the landing report, with the id and one line each.
- A harness that cannot load the skill or run its search is a blocker reported to the operator, never a silent skip.
- **Build and test through Maven only** (`CLAUDE.md`). At the head:
- `./mvnw -pl pm-api,pm-web-app verify -am`;
- `PM_MOCK_WEB_PORT=22210 PM_WEB_PORT=22211 ./mvnw -pl pm-web-e2e verify -Pe2e -am`;
- the full `./mvnw verify`;
- `./mvnw verify -Ppre-commit`, with every rewrite reviewed and committed.
- Run that command yourself, as written. The build server's `quality-gate` canonical runs plain `./mvnw verify` without `-Ppre-commit` (Open Defect PLAN-198 L3-1), so a green `quality-gate` job is not this gate; name the job or log of the `-Ppre-commit` run in the landing report.
- **Ports of this plan:** mock web port `22210`, app port `22211` (`AGENTS.md` § Ports). An assigned port in use is a blocker. Never stop or reuse a process this worktree did not start.
- **Browser check** of the rendered output with the Playwright MCP server of `opencode.json`, following `AGENTS.md` § Browser checks:
1. Start the mock (`./pm-mock-runtime/start.sh --scenario <scenario> --web-port 22210`), then the app (`PM_MOCK_WEB_PORT=22210 ./pm-web-app/start.sh -p 22211`).
2. Pair afresh each session (`POST http://127.0.0.1:22210/mock/pairing`, then `<app>/pair#code=<CODE>`).
3. Take snapshots before and after, plus one screenshot per target, named `{plan}-{target}-{before|after}`, under `.plan/temp/playwright-mcp/`. The "before" shots come from the branch base, never from the changed build.
4. Stop the app and the mock afterwards.

Without the MCP server, the browser Done-when is NOT met: a blocker, never replaced by a unit test.
- **No new dependency or plugin.** Web standards of `CLAUDE.md`: no timer wait in a test; text only through text-treating sinks; no `{@html}`. Pre-1.0: no compatibility shim; the panels lose their own reading with no fallback mode. The only new catalogue keys are `intent.criteria.reason_toggle` and `intent.builder.state.no_questions` (en and de). No new token and no new icon. The mock is not changed: the failing reads of the e2e are routed in the browser.
- **Tests never read documentation** (ADR 002): no test reads a `.adoc` file. Reading a component's own style source, as the existing guards do, is allowed.
- **Keep the change minimal:**
- Change the files of the Expected Surface, each in the function or block named.
- The design edits are one sentence of `plan-view-interaction.adoc:121` and half a sentence of `intent-and-outline.adoc:165`.
- These stay untouched:
  - `EpicIntentPanel`'s reading and its `refreshing` branch, and `EpicIntentPanel.test.ts:252-277` (PLAN-204 D0);
  - `EpicView.svelte` (PLAN-204, PLAN-209);
  - the live regions' insertion (PLAN-179 L3-5, N12);
  - `PlanView.svelte`'s focus rule (PLAN-205's) and its tree (PLAN-208's).
- **ZERO Sonar findings** on the new code of the pull request (SonarCloud `plan-marshall_pm-mcp-clients`), read at the head after the push:
- State `sonar_open_new_issues=N` in the landing message (`unknown` for a failed read, never `0`).
- No `NOSONAR`.
- **The merge rule** (`CLAUDE.md`, Git Workflow): the plan merges its own pull request once the gates hold:
- every review thread replied to and resolved;
- one CodeRabbit review on some head;
- build and Sonar green.
- Commits end with `Co-Authored-By: plan-marshall <noreply@cuioss.de>`; no generator footer.
- If CodeRabbit refuses on quota, wait out the window and trigger it once more. Ask the operator only if it still refuses.
- **Commit each red test before its fix**, review fixes included, so the test-first order shows in the history and not only in a local log.
- **Other plans:** whichever merges second merges `main` and keeps both changes. Never touch another plan's branch.
- **The landing message** states every claim with line numbers re-read at the merged tree.

## Claim Labels

- OBSERVED: the tab reads the intent and then the outline, guarded by `intentRequest`, and swallows an outline failure — read at `pm-web-app/src/lib/views/PlanView.svelte:464-478,488-535` (outline `:519-530`), the effect `:537-541`, the event `:800-802`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: PlanView.svelte:464-478 state, :488-535 loadIntent guarded by intentRequest; the outline catch at :525-530 swallows the failure (intentDeliverables = []); effect :537-541; event refresh at :800-802.
- OBSERVED: the tab draws its own refresh-failed line and retry, then mounts the three panels — read at `PlanView.svelte:2229-2277` (`:2251-2266`, `:2269-2275`)
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: PlanView.svelte:2229-2277: error/loading/none branches; refresh-failed paragraph with retry at :2251-2267; PlanIntentPanel, BuilderCheckList and OutlinePanel mounted at :2269-2275.
- OBSERVED: each panel reads its record on mount and on the plan's events, and draws its own refresh-failed line, retry and `role="status"` — read at `pm-web-app/src/lib/components/PlanIntentPanel.svelte:83-121,216-252`, `pm-web-app/src/lib/components/OutlinePanel.svelte:52-93,129-164`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: PlanIntentPanel.svelte:83-125 reads on mount and on events (:86-87); :216-252 refresh-failed role=status with retry (:230-243). OutlinePanel.svelte:52-94 and :129-164 do the same.
- OBSERVED: the existing tab test drives every reader into failure at once — read at `pm-web-app/src/lib/views/PlanView.test.ts:3324-3354` ("the tab's own re-read and the panels' alike")
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: PlanView.test.ts:3324-3354: read.mockRejectedValue at :3339 fails every reader at once (comment at :3338: the tab's own re-read and the panels' alike).
- OBSERVED: the design's loading pattern and the "changed once" rule — read at `doc/design/web-app/components.adoc:474`, `doc/design/shared/intent-and-outline.adoc:247`; the tab's own section at `doc/design/web-app/plan-view-interaction.adoc:118-121`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: components.adoc:474 states the first-read versus refresh loading pattern; intent-and-outline.adoc:247 says the record changed once; plan-view-interaction.adoc:118-121 is The Intent Tab section.
- OBSERVED: the out-of-order tests assert before the older continuation runs, and the outline one asserts only an absence — read at `OutlinePanel.test.ts:315-335`, `PlanIntentPanel.test.ts:487-507`; `changedRevision` at `pm-web-app/src/lib/components/intentEvents.ts:106-114`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: OutlinePanel.test.ts:315-335 asserts only that outline-changed is absent (:333-334); PlanIntentPanel.test.ts:487-507 asserts revision 5 right after resolveFirst. changedRevision at intentEvents.ts:106-114.
- OBSERVED: `/vote/i` and the `.status-label*` absence assertions — read at `PlanIntentPanel.test.ts:282-287`, `pm-web-app/src/lib/components/BuilderCheckList.test.ts:114,132-133`; `BuilderCheckList.svelte` imports no `StatusLabel` (`:1-9`)
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: PlanIntentPanel.test.ts:285-286 not.toMatch(/vote/i); BuilderCheckList.test.ts:114 and :132-133 assert the absence of .status-label classes. BuilderCheckList.svelte:1-9 imports no StatusLabel.
- OBSERVED: the reader builds the intent from named members — read at `pm-web-app/src/lib/api/client.ts:2773-2800`; the design rule at `intent-and-outline.adoc:252`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: client.ts:2773-2800 readPlanIntent builds the record from named members (plan_id, revision, goal, criteria, ...). intent-and-outline.adoc:252 states the contract rule.
- OBSERVED: the toggle's content is only the `StatusLabel` of the verdict — read at `PlanIntentPanel.svelte:282-296`; `Button` forwards `aria-label` through `$$restProps` (`Button.svelte:68`)
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: PlanIntentPanel.svelte:282-296: the toggle Button's only content is a StatusLabel of the verdict. Button.svelte:68 spreads {...$$restProps}, so aria-label is forwarded.
- OBSERVED: a `null` check draws the title only, and `pending` says "questions wait" with any number of questions — read at `BuilderCheckList.svelte:56-67`; `intent.builder.state.pending=questions wait` (`pm-api/src/main/resources/messages/intent.en.properties:38`); design `intent-and-outline.adoc:19,165`, `plan-view-interaction.adoc:121`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: BuilderCheckList.svelte:56-67: check === null draws the title only; pending uses intent.builder.state.pending. intent.en.properties:38 is questions wait. Design intent-and-outline.adoc:19,165 and plan-view-interaction.adoc:121 agree.
- OBSERVED: the epic's checks stand under "Completion review" whatever their verdicts — read at `pm-web-app/src/lib/components/EpicIntentPanel.svelte:166-167`; design `intent-and-outline.adoc:218-219`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: EpicIntentPanel.svelte:166-167 renders intent.epic.review (intent.en.properties:59 = Completion review) above all done_when checks whatever their verdict; design intent-and-outline.adoc:218-219 say the review shows after the epic is through and before it checks are pending.
- OBSERVED: the fixture renders the panels once per theme and links to unprefixed ids — read at `pm-web-app/src/routes/dev/components/+page.svelte:269-320,328,836-853`; the ids at `PlanIntentPanel.svelte:272,308`, `OutlinePanel.svelte:175`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: dev/components/+page.svelte:328 loops THEMES and renders the panels at :840-846; the hrefs at :313-320 are unprefixed (/dev/components#deliverable-N, #criterion-id); the panel ids are criterion-{id} (PlanIntentPanel.svelte:272,308) and deliverable-{n} (OutlinePanel.svelte:175).
- OBSERVED: the e2e live-refresh case polls toward 2 — read at `pm-web-e2e/tests/intent.spec.js:72-96`; the filter at `intentEvents.ts:84-90`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: intent.spec.js:72-96 polls reads.length toward 2 (:95). The filter is in intentEvents.ts:81-88 (drifted from 84-90): the event must be in INTENT_PLAN_EVENTS and name the plan.
- OBSERVED: `relay-auth-v2`'s record carries no `builder_check`, and the epic fixture carries decided checks — read at `pm-mock-runtime/src/main/resources/scenarios/running-work.json:1327-1344,1449-1480`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: running-work.json:1327-1344 relay-auth-v2 intent has no builder_check. The epic intent fixture at :1452-1480 has destination and done_when with verdicts met, met, not_met, pending.
- OBSERVED: the terminal uses no `intent.builder.*` key — `git grep` over `pm-operator/src/main` at `ae80c281` (0 hits)
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: git grep over pm-operator/src/main for intent.builder returns 0 hits at HEAD 46c6977d.
- HYPOTHESIS: the panels keep their `expanded` state when only the `record` prop changes (no `{#key}` around them in `PlanView.svelte:2269-2275`) — confirm with the rewritten panel test; if the tab remounts them, key nothing on the revision
  - verdict: unverifiable | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: Hypothesis needing the rewritten panel test. PlanView.svelte:2269-2275 has no {#key} around the panels, and PlanIntentPanel keeps expanded as local state (:67), but the new record prop design does not exist yet.
- HYPOTHESIS: `page.route` on `**/api/v1/plans/fix-relay/intent` and `/outline`, switched to `503` after the first answer, makes the tab's refresh fail without a mock change — confirm in the e2e; precedent `epic-view.spec.js:282`, `decomposition.spec.js:79`
  - verdict: unverifiable | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: Hypothesis needing an e2e run. The precedents exist: epic-view.spec.js:282 and decomposition.spec.js:79 use page.route.
- HYPOTHESIS: PLAN-211 has not landed; if it has, its spinner-label edits at the panels' wait states move with those states into the tab
  - verdict: unverifiable | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: Conditional on whether PLAN-211 has landed: no commit message in pm-mcp-clients names PLAN-211, but its status lives in the orchestrator ledger, which this read-only pass may not open.

## Expected Surface

- OBSERVED: `pm-web-app/src/lib/views/PlanView.svelte` — present at `ae80c281`
- OBSERVED: `pm-web-app/src/lib/views/PlanView.test.ts` — present at `ae80c281`
- OBSERVED: `pm-web-app/src/lib/components/PlanIntentPanel.svelte` — present at `ae80c281`
- OBSERVED: `pm-web-app/src/lib/components/PlanIntentPanel.test.ts` — present at `ae80c281`
- OBSERVED: `pm-web-app/src/lib/components/OutlinePanel.svelte` — present at `ae80c281`
- OBSERVED: `pm-web-app/src/lib/components/OutlinePanel.test.ts` — present at `ae80c281`
- OBSERVED: `pm-web-app/src/lib/components/BuilderCheckList.svelte` — present at `ae80c281`
- OBSERVED: `pm-web-app/src/lib/components/BuilderCheckList.test.ts` — present at `ae80c281`
- OBSERVED: `pm-web-app/src/lib/components/EpicIntentPanel.svelte` — present at `ae80c281`
- OBSERVED: `pm-web-app/src/lib/components/EpicIntentPanel.test.ts` — present at `ae80c281`
- OBSERVED: `pm-web-app/src/routes/dev/components/+page.svelte` — present at `ae80c281`
- OBSERVED: `pm-web-app/src/routes/dev/components/+page.test.ts` — present at `ae80c281`
- OBSERVED: `pm-web-e2e/tests/intent.spec.js` — present at `ae80c281`
- OBSERVED: `pm-api/src/main/resources/messages/intent.en.properties` — present at `ae80c281`
- OBSERVED: `pm-api/src/main/resources/messages/intent.de.properties` — present at `ae80c281`
- OBSERVED: `doc/design/web-app/plan-view-interaction.adoc` — present at `ae80c281`
- OBSERVED: `doc/design/shared/intent-and-outline.adoc` — present at `ae80c281`
- HYPOTHESIS: `pm-web-app/src/lib/components/intentEvents.ts` — present at `ae80c281`; changes only if the tab needs a helper the panels kept private

## Dependencies and Sequencing

- **Depends on:** PLAN-179 (merged, #644 `788039b6`). Held like every plan until PLAN-220 lands (the operator, question 12).
- **Overlaps** (code files shared; none reaches 5, so none blocks):
- PLAN-208 (staged, next emit): 2, `PlanView.svelte` and `PlanView.test.ts` (the tree and the task feed, not the Intent tab). Run PLAN-208 first.
- PLAN-209 (staged): 2, `PlanView.svelte` and `PlanView.test.ts`.
- PLAN-204 (staged): 1, `EpicIntentPanel.test.ts`. Its D0 rewrites `:252-277`; this plan adds the heading cases and leaves `:252-277` alone. Whichever merges second keeps both.
- PLAN-205 (staged): 1, `PlanView.svelte` (one focus rule).
- PLAN-192 (staged): 1, `PlanView.svelte`.
- PLAN-211 (staged): it checks the spinner sites `PlanIntentPanel.svelte`, `OutlinePanel.svelte`, `EpicIntentPanel.svelte` and `PlanView.svelte`. This plan removes the two plan panels' own wait. Up to 4 files if PLAN-211 changes each site; whichever merges second follows the other.
- **Not in this plan:**
- PLAN-179 L3-5 (live regions inserted with their text): N12.
- PLAN-179 L3-1 and L3-2: PLAN-204 D0.
- PLAN-179 L3-6..L3-10 (NITs).
- The mutation evidence still owed for PLAN-179's other D2/D4 characterisation tests.

## Dropped at Grounding

- **The sibling of PLAN-179 L3-2 outside PLAN-204 D0:** none found.
  - The pattern of asserting before the older read's continuation has run stands only in the two out-of-order tests, which deliverable 1 takes.
  - The `planIds === null` branch of `refreshesEpicIntentView` (`intentEvents.ts:70`, the bot's L3-2 anchor) is covered at `intentEvents.test.ts:130-137`.
  - The panel's `refreshing` operand is PLAN-204 D0's.

## Amendment 2026-11-30 (the operator's confirmation)

- **The two design edits are confirmed** (the operator, 2026-11-30, re-grounding point 4, option 1): `plan-view-interaction.adoc:121` gains the sentence that the tab reads its records once for all its parts and says a failed refresh once at the top of the tab with one retry; `intent-and-outline.adoc:165` gains the half sentence for "no question yet" / "noch keine Frage". The one-reader shape of deliverable 1 stands. The lane makes both edits in the same pull request.

## Hand-Off Command

Lane: `runbook` (run with opencode).

```text
/plan-marshall-runbook-lane plan=.plan/orchestrator/ui-improvements/plans/PLAN-221-web-intent-residue.md
```

## Write-Boundary

The session touches only its own repository source and tests. It creates NO file under `.plan/orchestrator/` other than its own `inbox/{sender}-{seq}` message; the orchestrator owns every other ledger write.
