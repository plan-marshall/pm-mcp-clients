# PLAN-207: The Hand-Built Modals Move onto Dialog (UA-003, UA-004, UA-005, UA-010, UA-012, UA-022, UA-029)

epic: ui-improvements
workstream: WS-03

> Staged plan spec, one shippable unit of work, for the `runbook` lane. Staged 2026-11-29 on the operator's word ("do all 4"), from the UI audit `ui-audit-2026-11-29-001`. Its findings:
> - MAJOR: UA-003 (partly confirmed: `LessonSourceModal` has no opener) and UA-004;
> - MINOR: UA-005, the intake half of UA-010, and the parts of UA-029 in these files;
> - NIT: UA-012;
> - the diff half of UA-022.
>
> Grounded at `origin/main` `2951b25a`; `pm-web-app`, `doc/design`, the message packs and `pm-web-e2e` are unchanged since `1bda9a3a`, the tree the audit read.
> This spec is SELF-SUFFICIENT. **It adds no dependency.** Line numbers are at `2951b25a`.

> **Cleanup 2026-12-03 at `52683fc1`** (full corpus cleanup: a read-only review of this spec against `origin/main`; binds over the body and the earlier sections where they differ; line anchors in the body are stale unless this note gives a new one: re-ground them at emit).
>
> - Verdict RE-SCOPE; untouched on `main` and sound; emit after PLAN-192 has merged (shared `WorkControlPanel.svelte`, its test and `components.adoc`).
> - D0a contradicts the Standing Constraint "`Dialog.svelte` stays untouched": the focus recovery is in `Dialog.svelte:175-185` (only without a footer, `:180`) and `ProcessDesigner.svelte:1489` passes `returnFocusElement={unitsHeading}`. Orchestrator's default (the operator may overrule): allow `Dialog.svelte`, `Dialog.test.ts`, `FindingsReviewModal.test.ts` and the one prop line in `ProcessDesigner.svelte` (add them to the surface; PLAN-210 also edits `ProcessDesigner`, merge main), do not split D0 off. Remove the sentence "this plan's move to the native `<dialog>` may make (a) moot": this plan does not move `Dialog` to `<dialog>`.
> - Refresh: `WorkControlPanel` anchors +~7 (PLAN-205), `tokens.test.ts` allowlist `:47-49`, the scan `:863-898`; add the check "no import of `LessonSourceModal`" once D1b lands (`openLessonSource`, `stores/lessonSource.ts:13`, has no caller outside its test). D0b was not re-read. Other open items: D1a `GitSourceIntakeModal:37,107`, D2 `PlanSettingsModal:166,337`, D3 `WorkControlPanel:893-894`, `ConfirmDialog` has no `confirmDisabledReason`.
> - Shared with running plans: PLAN-192 (`WorkControlPanel` + test, `components.adoc`), PLAN-216 (`control.spec.js`, `workspace.spec.js`).

> **Operator decision 2026-12-03** (handle-open, the operator: "do it all as proposed"; binds over the body and the cleanup note above): `Dialog.svelte` edits are ALLOWED for D0a (the focus recovery at `Dialog.svelte:175-185` already lives there, and the Standing Constraint "stays untouched" contradicted it): the constraint is amended to "`Dialog.svelte` changes only for the focus and footer behaviour D0a names".

> **Landing note 2026-12-03 (PLAN-216 landed, #695):** `OverviewView.svelte`'s `role="tablist"` project list is gone (the project list is a list of `RowLink`s now): drop that half of the surface. Its `openGitSource` anchor `:1021-1023` is `:1255`. `WorkControlPanel` has a `hideBar` mode and an exported `runAct`; the Overview hosts it headless, and the Dialog conversion must keep that mode (`control.spec.js`, `workspace.spec.js` changed).

> **Landing note 2026-12-03 (PLAN-192 landed, #700 `44afd776`; `landings/PLAN-192.md`):** the plan and epic pages host the chat in `ObjectPage`'s side column (`chat=open` reader and per-subject store in `chat/registry.ts` are done), PLAN-192 is no longer running: drop it from any overlap or gate line, and re-read every anchor in `PlanView`, `EpicView`, `ObjectPage`, `WorkControlPanel` (chat block moved from `:1166-1200`), `ChatPanel` and `AppShell` at emit. PLAN-192 left `ChatPanel`'s CSS alone (its `max-width: 768px` site is still there).

## Objective

Three modals and five confirmations are drawn by hand. The design already lists the modals as debt (`components.adoc:233`).
- **UA-003:** `GitSourceIntakeModal` is reached from the overview's _Adopt a PR_ (`OverviewView.svelte:1021-1023`, `openGitSource`).
  - It moves no focus in, keeps none, ignores Escape, returns none, has no name and no scroll lock.
  - Its tabs are `role="tab"` buttons with no panel, no `aria-controls` and no arrow keys (UA-010).
  - Its diff counts are bare green and red numbers (UA-022).
  - Its acts are disabled with no reason (UA-029).
- **UA-004:** `PlanSettingsModal` has none of those either. The panel's Escape handler closes only its own inline box.
- **UA-005:** `WorkControlPanel` draws pause, end, raise, overlap and archive as one inline `role="dialog"` box with its own Tab trap. Only end claims `aria-modal`, while the page stays usable. The epic cancel in the same file already uses `ConfirmDialog`.
- **UA-012:** each hand-built modal has its own layer (`z-index: 50`) and sizes.

The fix is the existing `Dialog`/`ConfirmDialog` API. `Dialog` itself does NOT switch to native `<dialog>`; that is the separate plan `web-dialog-native` (DQ-01), which then carries these modals with it.

## Deliverables

1. **The git-source intake on `Dialog` (UA-003, UA-010 intake, UA-012, UA-022 diff, UA-029 in the intake), and, only if the operator confirms at the run's start, the dead `LessonSourceModal` deleted**
 - What:
   - **(a) The intake:**
     - `GitSourceIntakeModal.svelte:36-97` renders on `Dialog`:
       - the title `git_sources.title` is its accessible name (`Dialog.svelte:198,203`);
       - the cancel or close act stands in the footer;
       - `testid="git-source-modal"` is kept;
       - the focus returns to the opener (`Dialog.svelte:77`).
     - Its own backdrop, `z-index: 50` (`:107`), `36rem`/`90vh` (`:111,113`) and phone rule (`:152-158`) go; `Dialog`'s default size stands.
     - **Tabs:** the tabs (`:60-81`) become `Tabs` with panels (`panelId`/`aria-controls`, `Tabs.svelte:14-15,132`; arrow keys, `:93-96`). Use `SegmentedControl` (a radiogroup, `SegmentedControl.svelte:77-83`) only if the outline shows the two parts are choices, not panels. `Tabs.svelte` is consumed, never edited: it is in the running PLAN-179's surface.
     - **Diff counts:** `LocalChangesDiffPreview.svelte:60-61` shows each count with its sign, from the catalogue's `git_sources.local.line_additions`/`line_deletions` (`git_sources.en.properties:23-24`, used by neither client today). The colour (`:128-134`) may stay, beside the sign (`README.adoc:387`).
     - **Disabled acts with their reason** (`Button` `disabledReason`, `Button.svelte:33,40-45`; `components.adoc:348`):
       - `LocalChangesDiffPreview.svelte:90-97` becomes a `Button` with its reason;
       - `PrAdoptPanel.svelte:75,143` get their reasons;
       - a control disabled only while its own request runs shows `loading` and needs no reason (`components.adoc:349`).
     - `tokens.test.ts:47` drops `GitSourceIntakeModal` from the z-index allowlist.
   - **(b) OPTIONAL, only if the operator confirms at the run's start** (the routing names the deletion as the operator's word). `LessonSourceModal` has no opener: `openLessonSource` (`stores/lessonSource.ts:13`) has no caller outside its test. Delete:
     - `LessonSourceModal.svelte` and its test;
     - `stores/lessonSource.ts` and its test;
     - its mount and imports in `routes/+layout.svelte:37,43,431-436`;
     - `tokens.test.ts:48`.
     - Keep every `lesson_source.*` key that `LessonPicker` or `PremiseEvidenceView` still uses.
     - Without the operator's word, (b) is left out and the landing message says so.
 - Persona: plan-marshall:persona-implementer
 - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css, pm-dev-frontend:jest-testing
 - Done when:
   - `GitSourceIntakeModal.test.ts`:
     - opening puts the focus inside a `role="dialog"` named by its title;
     - Tab stays inside;
     - Escape calls `onClose` once;
     - the focus returns to the opener;
     - the two parts are a tablist whose tabs control their panels and move with the arrow keys.
     - It fails on a revert (evidence order: `test-first`).
   - `LocalChangesDiffPreview.test.ts` (new): each changed file shows its additions and deletions with their signs, and _Capture_ is disabled with its reason in `aria-describedby` until it is confirmed. It fails on a revert (evidence order: `test-first`).
   - `PrAdoptPanel.test.ts`: _Observe_ and _Adopt_ are disabled with their reason in `aria-describedby`. It fails on a revert (evidence order: `test-first`).
   - `tokens.test.ts`: the allowlist no longer names `GitSourceIntakeModal`, and the existing z-index scan (`:879`) fails if `z-index: 50` returns. It fails on a revert (evidence order: `test-first`).
   - Only with (b): no file imports `LessonSourceModal` or `lessonSource`, and `./mvnw -pl pm-web-app verify` is green. A deletion of dead code cannot fail on a revert (evidence order: `none`).
2. **The plan settings on `Dialog` (UA-004, UA-012, UA-029 in the settings)**
 - What:
   - `PlanSettingsModal.svelte:165-327` renders on `Dialog`:
     - `control.settings.title` (`:168`) is its name;
     - focus in, Tab held, Escape through `Dialog`'s capture listener (`Dialog.svelte:169-173`), ahead of the panel's window handler (`WorkControlPanel.svelte:336-341,855`);
     - the page's scroll is locked (`Dialog.svelte:73-79`);
     - the focus returns to the overflow trigger that opened it.
   - Its `z-index: 50` (`:337`), `48rem` (`:341`) and `90vh` (`:348`) go. It takes `size="default"` or `"wide"`, chosen at outline; no third size.
   - The notice (`:173`, `role="status"`) stays.
   - _Save_ (`:307`) is disabled with its reason (nothing changed yet; a conflict is open). `busy` shows `loading`.
   - `tokens.test.ts:46` drops `PlanSettingsModal` from the allowlist.
 - Persona: plan-marshall:persona-implementer
 - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css, pm-dev-frontend:jest-testing
 - Done when:
   - `PlanSettingsModal.test.ts`:
     - the dialog is named by its title and takes the focus on open;
     - Escape calls `onClose` once;
     - _Save_ without a change is disabled with its reason in `aria-describedby`.
     - It fails on a revert (evidence order: `test-first`).
   - `WorkControlPanel.test.ts`: opening the settings from the overflow and pressing Escape closes them, and the focus returns to the overflow trigger. It fails on a revert (evidence order: `test-first`).
   - `tokens.test.ts`: the allowlist no longer names `PlanSettingsModal`. It fails on a revert through the z-index scan (evidence order: `test-first`).
3. **The control confirmations on `Dialog` and `ConfirmDialog` (UA-005, UA-029 in the panel and in `ConfirmDialog`), the design list, and the browser check**
 - What:
   - The inline box (`WorkControlPanel.svelte:886-1099`) goes, together with its own Tab trap (`:301-334`), its window Escape handler (`:336-341,855`), the end-only `aria-modal` (`:891`) and the `.control-dialog*` styles (`:1243-1356`).
   - **Pause, raise, overlap and archive** use `Dialog`, each with a footer whose confirming act is primary, since none is destructive (`components.adoc:301,310`):
     - pause (`:897-932`), raise (`:974-1004`), overlap (`:1005-1028`), archive (`:1029-1097`);
     - the test ids `control-dialog-<name>` are kept (`Dialog` `testid`).
   - **End** (`:933-973`) is destructive (`components.adoc:172`), so it uses `ConfirmDialog`:
     - the reason field and the PR choice go in its body;
     - `confirmDisabled` applies while the reason is empty, and the reason is shown.
   - **`ConfirmDialog`** gains an optional `confirmDisabledReason`, passed to its confirming `Button`'s `disabledReason` (`ConfirmDialog.svelte:84-91`). Today `:87` disables natively with no reason. The epic cancel (`WorkControlPanel.svelte:1102-1110`) and end use it, and archive's confirm (`:1088`) carries its reason.
   - The panel's focus return after a running act (`:261-296`, `focusAfterBusy`) is kept.
   - **The design:**
     - `components.adoc:233` drops `PlanSettingsModal` and `GitSourceIntakeModal`, and `LessonSourceModal` if (b) ran, from the modals still drawn by hand;
     - `components.adoc:312` names the new prop.
     - The design change of the UI-audit decisions (in flight, #640) rewrites `components.adoc:128-131,230,301`; this plan does not edit those lines.
   - **The e2e** follows the test ids: `pm-web-e2e/tests/control.spec.js:148,181-185,255,309,378` and `workspace.spec.js:106-110`.
 - Persona: plan-marshall:persona-implementer
 - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css, pm-dev-frontend:jest-testing
 - Done when:
   - `WorkControlPanel.test.ts`:
     - pause, raise, overlap and archive each open a modal `role="dialog"` named by its title, with the focus inside, closed by Escape, and the focus back on the opener;
     - end opens a `ConfirmDialog` whose confirm is disabled with its reason until a reason is typed;
     - a `keydown` Escape on the window with no dialog open changes nothing.
     - It fails on a revert (evidence order: `test-first`).
   - `ConfirmDialog.test.ts`: with `confirmDisabledReason` the confirm is `aria-disabled` and described by the reason, and without it the confirm behaves as today. It fails on a revert (evidence order: `test-first`).
   - `components.adoc:233` and `:312` match the code (evidence order: `none`).
   - Browser check (Playwright MCP):
     - **What is opened, each by keyboard:**
       - the intake from the overview's _Adopt a PR_ (scenario `projects-and-start`);
       - the plan settings from a plan's overflow (scenario `control`, through `POST /mock/scenario` as `control.spec.js:13-16` does);
       - pause and end on a running plan;
       - raise, overlap and archive on an epic.
     - **For each:** the focus goes in, Tab stays inside, Escape closes, the focus comes back to the opener, and the page does not scroll under it.
     - Check in `de` and `en`, dark and light, at 1440 × 900 and 390 × 844 (evidence order: `mutation-after`).

## Standing Constraints

- **Svelte standards (the operator, 2026-11-29).** Before the first change to a `.svelte` file or a Svelte module (`*.svelte.ts`, a store, a rune-based module), load the skill `svelte-core-bestpractices` and apply it as a standard beside `pm-dev-frontend`. It is a global skill without a bundle (`~/.agents/skills/svelte-core-bestpractices`, linked from `~/.claude/skills/`), so it is deliberately NOT on the `Skills:` lines: the lane probes those as `bundle:skill` in its own install and would stop with `named_skill_not_found`. A harness that cannot load it is a blocker reported to the operator, never a silent skip. Where it and this repository disagree, the repository wins (`CLAUDE.md` Web Standards, the design of `doc/design/`, no new dependency). The landing report states `skills added: svelte-core-bestpractices, modern-web-guidance, reason: operator standing rule 2026-11-29`.
- **Modern Web Guidance (the operator, 2026-11-29).** Before the first change to HTML, CSS or client-side code of `pm-web-app`, also load the global skill `modern-web-guidance` (`~/.agents/skills/modern-web-guidance`, installed with `npx skills add GoogleChrome/modern-web-guidance -g` at the vetted commit `2b4aa13`; `pm-web-app/doc/developer/modern-web-guidance.adoc`). For the same reason, it is not on the `Skills:` lines.
  - Use only its `search` and `retrieve`, and run every call with the telemetry off: `DISABLE_TELEMETRY=1 npx -y modern-web-guidance@latest search "<query>" …`.
  - Never run `legacy-scan`, `set-allow-volatile-features` or `set-allow-origin-trials`, and never commit a `.mwgrc`.
  - A guide is a pattern for plain HTML: adapt it to Svelte, never paste it. It never adds a dependency or overrules `CLAUDE.md`, the design of `doc/design/` or the web app's objective checks.
  - Name the guides applied in the landing report, with the id and one line each.
  - A harness that cannot load the skill or run its search is a blocker reported to the operator, never a silent skip.
- **Build and test through Maven only** (`CLAUDE.md`). At the head:
  - `./mvnw -pl pm-web-app verify`;
  - `PM_MOCK_WEB_PORT=22070 PM_WEB_PORT=22071 ./mvnw -pl pm-web-e2e verify -Pe2e -am`;
  - the full `./mvnw verify`;
  - `./mvnw verify -Ppre-commit`, with every rewrite reviewed and committed.
  - Run that command yourself, as written. The build server's `quality-gate` canonical runs plain `./mvnw verify` without `-Ppre-commit` (Open Defect PLAN-198 L3-1), so a green `quality-gate` job is not this gate; name the job or log of the `-Ppre-commit` run in the landing report.
- **Ports of this plan:** mock web port `22070`, app port `22071` (`AGENTS.md` § Ports). An assigned port in use is a blocker. Never stop or reuse a process this worktree did not start.
- **Browser check** of the rendered output with the Playwright MCP server of `opencode.json`, following `AGENTS.md` § Browser checks:
  1. Start the mock (`./pm-mock-runtime/start.sh --scenario <scenario> --web-port 22070`), then the app (`PM_MOCK_WEB_PORT=22070 ./pm-web-app/start.sh -p 22071`).
  2. Pair afresh each session (`POST http://127.0.0.1:22070/mock/pairing`, then `<app>/pair#code=<CODE>`).
  3. Take snapshots before and after, plus one screenshot per target, named `{plan}-{target}-{before|after}`, under `.plan/temp/playwright-mcp/`.
  4. Stop the app and the mock afterwards.

  Without the MCP server, the browser Done-when is NOT met: a blocker, never replaced by a unit test.
- **No new dependency or plugin.** Web standards of `CLAUDE.md`: no timer wait in a test; text only through text-treating sinks; no `{@html}`. Pre-1.0: no compatibility shim. `Dialog` keeps its scripted implementation (DQ-01's `<dialog>` is `web-dialog-native`'s). New reason texts are catalogue keys in `en` and `de` (`control.*`, `git_sources.*`), never literals.
- **Tests never read documentation** (ADR 002): no test reads a `.adoc` file.
- **Keep the change minimal:**
  - Change `GitSourceIntakeModal`, `PrAdoptPanel`, `LocalChangesDiffPreview`, `PlanSettingsModal`, `WorkControlPanel` and `ConfirmDialog`, with their tests, plus `tokens.test.ts`, the `control` and `git_sources` message packs, `components.adoc:233,312`, `control.spec.js` and `workspace.spec.js`. Part (b)'s files change only with the operator's word.
  - These stay untouched:
    - `Dialog.svelte`, `Tabs.svelte` and `ChatPanel.svelte`;
    - `WorkControlPanel.svelte`'s chat block (`:1166-1200`, PLAN-192's);
    - `OverviewView.svelte`, including its `role="tablist"` project list (the other half of UA-010).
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

- OBSERVED: the intake is hand-built (`role="dialog"`, no name, no focus, no Escape, `z-index: 50`, own sizes, `role="tab"` without panels) — read at `pm-web-app/src/lib/components/GitSourceIntakeModal.svelte:36-97,100-158`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: GitSourceIntakeModal.svelte:36-97: role=dialog aria-modal with no aria-labelledby, no focus or Escape handling, role=tab buttons without tabpanels; style 100-158: z-index 50, max-width 36rem, max-height 90vh
- OBSERVED: the intake is reached from the overview and mounted in the layout — read at `pm-web-app/src/lib/views/OverviewView.svelte:1021-1023`, `stores/gitSource.ts:13-15`, `src/routes/+layout.svelte:438-443`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: OverviewView.svelte:1021-1023 openGitSource(selectedProjectId!); gitSource.ts:13-15; +layout.svelte:438-443 mounts GitSourceIntakeModal
- OBSERVED: `openLessonSource` has no caller outside its test; the modal is mounted but cannot open — read at `stores/lessonSource.ts:13`, `stores/lessonSource.test.ts:3-26`, `src/routes/+layout.svelte:431-436`; `lesson_source.*` keys are also used by `LessonPicker.svelte` and `PremiseEvidenceView.svelte`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: git grep: openLessonSource only in lessonSource.ts:13 and its test (3-26); +layout.svelte:431-436 mounts the modal; lesson_source.* keys also used in LessonPicker.svelte and PremiseEvidenceView.svelte
- OBSERVED: the diff counts are bare numbers in two colours, and _Capture_ is a raw `<button>` disabled with no reason — read at `LocalChangesDiffPreview.svelte:60-61,90-97,128-134`; the signed keys exist and are unused — read at `pm-api/src/main/resources/messages/git_sources.en.properties:23-24`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: LocalChangesDiffPreview.svelte:60-61 bare {file.additions}/{file.deletions}, 90-97 raw <button> disabled={busy || !preview...} no reason; git_sources.en.properties:23-24 line_additions/line_deletions exist and are used nowhere in code
- OBSERVED: `PrAdoptPanel` disables _Observe_ and _Adopt_ with no reason — read at `PrAdoptPanel.svelte:75,143`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: PrAdoptPanel.svelte:75 observe disabled={busy || reference.trim().length === 0}, :143 adopt disabled={busy || !canAdopt}, no disabledReason
- OBSERVED: the settings modal is hand-built with no name binding, `z-index: 50`, `48rem`, `90vh`, and _Save_ disabled with no reason — read at `PlanSettingsModal.svelte:165-168,307,337,341,348`; mounted at `WorkControlPanel.svelte:1141-1152`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: PlanSettingsModal.svelte:165-168 role=dialog aria-modal with no name binding, 307 Save disabled with no reason, 337 z-index 50, 341 48rem, 348 90vh; mounted at WorkControlPanel.svelte:1144-1152
- OBSERVED: the panel's inline box, its own trap, its window Escape handler and the end-only `aria-modal` — read at `WorkControlPanel.svelte:301-341,855,886-1099`; the epic cancel already uses `ConfirmDialog` — read at `:1102-1110`; focus return after a running act — read at `:261-296`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: WorkControlPanel.svelte:301-341 trapFocus+closeOnEscape, 856 svelte:window keydown, 888-901 inline box with aria-modal only for end (894), 1102-1110 epic cancel via ConfirmDialog, 261-296 focus return after a running act
- OBSERVED: `Dialog` holds focus, Escape, scroll lock and focus return, and names itself by its title — read at `Dialog.svelte:70-101,169-173,190-219`; its sizes are `default` and `wide` — read at `:238-261`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: Dialog.svelte:70-101 takeFocus, scroll lock, focus return; 169-173 Escape capture listener; 190-219 aria-labelledby={titleId} h2 title; 238-261 default and wide sizes
- OBSERVED: `ConfirmDialog` is always danger and disables its confirm with no reason — read at `ConfirmDialog.svelte:64,84-91`; `Button` takes `disabledReason` — read at `Button.svelte:33,40-45`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: ConfirmDialog.svelte:64 Dialog ... danger always, 84-91 danger Button disabled={!typedMatches || confirmDisabled} with no reason; Button.svelte:33,40-45 disabledReason prop
- OBSERVED: the design asks for a destructive act through `ConfirmDialog`, danger only there, every disabled control with its reason, `loading` for busy, and lists these modals as debt — read at `doc/design/web-app/components.adoc:132,172,233,301,310,312,319,348-349`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: components.adoc:132,172,233 (modals listed as debt),301,310,312,319,348 (always with reason),349 (loading) hold as claimed
- OBSERVED: the z-index allowlist names the three modals — read at `pm-web-app/src/styles/tokens.test.ts:44-51`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: tokens.test.ts:44-51 ALLOWLISTED_Z_INDEX_FILES names PlanSettingsModal, GitSourceIntakeModal, LessonSourceModal
- OBSERVED: the e2e selects the dialogs by test id — read at `pm-web-e2e/tests/control.spec.js:13-16,148,181-185,255,309,378`, `workspace.spec.js:106-110`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: control.spec.js:146-148,180-185,255,309,375-378 and workspace.spec.js:100-110 select by test id; lines 13-16 cited are scenario setup, the substance holds elsewhere
- OBSERVED: the design change #640 (open, head `165352b9`) rewrites `components.adoc:128-131,230,301` and not `:233` or `:312` — read with `gh pr diff 640`
  - verdict: contradicted | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: yes | evidence: PR #640 is MERGED (head 165352b9, squash c518202a on main), not open; components.adoc:131,230,301 already carry its showModal text at HEAD, 233 and 312 unchanged. Its diff also touches hunks at 196,360,380,408,480 (spec re-scoped: Re-Grounding 2026-11-30 cleanup)
- HYPOTHESIS: the `projects-and-start` scenario serves the intake's observe, adopt and local-preview routes — confirm before the browser check; if it does not, the browser Done-when for the intake is a blocker reported to the operator, and the mock is not changed in this plan
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: MockRuntimeEngine.java:5656-5669 serve sources/pr/observe, pr/adopt, local-changes/preview and capture for any scenario, gated to pm-mcp-clients and pm-mcp-core (gateAllows 409 for plan-marshall); no route entries needed in projects-and-start.json
- HYPOTHESIS: Playwright's `toBeDisabled()` counts `aria-disabled="true"`, so `control.spec.js:181,378` hold once the confirms carry a reason — confirm when running the e2e; otherwise the assertion is rewritten to the attribute
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: Playwright 1.64.1 playwright-core coreBundle.js: toBeDisabled/toBeEnabled use getAriaDisabled = isNativelyDisabled || hasExplicitAriaDisabled, so aria-disabled=true on a button counts
- HYPOTHESIS: a new reason key passes the message-pack checks (parity `en`/`de`, any key-usage scan) — confirm at outline
  - verdict: unverifiable | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: Needs a build: ControlCatalogueTest/GitSourceCatalogueTest assert en/de key parity and the control.* prefix rule; any web key-usage scan was not found by reading

## Re-Grounding 2026-11-30 (cleanup, at `46c6977d`)

- Claim 12 is refuted: PR #640 is merged (head `165352b9`, squash `c518202a` on main), not open. `components.adoc:131,230,301` already carry its `showModal` text at HEAD, and `:233` and `:312` are unchanged; its diff also touches hunks at `:196`, `:360`, `:380`, `:408` and `:480`. The plan builds on the merged text and does not wait for or rebase onto that PR.

## Expected Surface

- OBSERVED: `pm-web-app/src/lib/components/GitSourceIntakeModal.svelte` — present at `2951b25a`
- OBSERVED: `pm-web-app/src/lib/components/GitSourceIntakeModal.test.ts` — present at `2951b25a`
- OBSERVED: `pm-web-app/src/lib/components/PrAdoptPanel.svelte` — present at `2951b25a`
- OBSERVED: `pm-web-app/src/lib/components/PrAdoptPanel.test.ts` — present at `2951b25a`
- OBSERVED: `pm-web-app/src/lib/components/LocalChangesDiffPreview.svelte` — present at `2951b25a`
- OBSERVED: `pm-web-app/src/lib/components/LocalChangesDiffPreview.test.ts` — absent at `2951b25a`; created by this plan
- OBSERVED: `pm-web-app/src/lib/components/PlanSettingsModal.svelte` — present at `2951b25a`
- OBSERVED: `pm-web-app/src/lib/components/PlanSettingsModal.test.ts` — present at `2951b25a`
- OBSERVED: `pm-web-app/src/lib/components/WorkControlPanel.svelte` — present at `2951b25a`
- OBSERVED: `pm-web-app/src/lib/components/WorkControlPanel.test.ts` — present at `2951b25a`
- OBSERVED: `pm-web-app/src/lib/components/ConfirmDialog.svelte` — present at `2951b25a`
- OBSERVED: `pm-web-app/src/lib/components/ConfirmDialog.test.ts` — present at `2951b25a`
- OBSERVED: `pm-web-app/src/styles/tokens.test.ts` — present at `2951b25a`
- OBSERVED: `pm-api/src/main/resources/messages/control.en.properties` — present at `2951b25a`
- OBSERVED: `pm-api/src/main/resources/messages/control.de.properties` — present at `2951b25a`
- OBSERVED: `pm-api/src/main/resources/messages/git_sources.en.properties` — present at `2951b25a`
- OBSERVED: `pm-api/src/main/resources/messages/git_sources.de.properties` — present at `2951b25a`
- OBSERVED: `doc/design/web-app/components.adoc` — present at `2951b25a`
- OBSERVED: `pm-web-e2e/tests/control.spec.js` — present at `2951b25a`
- OBSERVED: `pm-web-e2e/tests/workspace.spec.js` — present at `2951b25a`
- OBSERVED (part (b) only, on the operator's word): `pm-web-app/src/lib/components/LessonSourceModal.svelte`, `pm-web-app/src/lib/components/LessonSourceModal.test.ts`, `pm-web-app/src/lib/stores/lessonSource.ts`, `pm-web-app/src/lib/stores/lessonSource.test.ts`, `pm-web-app/src/routes/+layout.svelte` — present at `2951b25a`; deleted, or edited for the layout

## Dependencies and Sequencing

- **Runs after PLAN-192** (staged), the routing's order:
  - it shares 2 code files, `WorkControlPanel.svelte` and `WorkControlPanel.test.ts`, and `components.adoc`;
  - PLAN-192 replaces the chat block (`:1166-1200`), this plan the dialogs (`:255-341`, `:855-1110`, `:1141-1152`) and their styles;
  - 2 is below the 5-file block, so the order is the routing's, not a block by count.
- **Runs before:** `web-dialog-native` (DQ-01, not staged), which moves `Dialog` onto `<dialog>` and carries these modals with it.
- **The design change #640** (in flight) rewrites `components.adoc:128-131,230,301`; this plan edits only `:233` and `:312`. Whichever merges second merges `main`.
- **Overlaps:**
  - PLAN-193 (parked): 4, `WorkControlPanel.svelte`, its test, `control.spec.js` and `workspace.spec.js`.
  - PLAN-137 (parked): 2, `control.spec.js` and `workspace.spec.js`.
  - PLAN-205 (staged): 1, `tokens.test.ts`.
  - PLAN-85 (staged): 1, `routes/+layout.svelte`, only if part (b) runs.
  - PLAN-179 and PLAN-190 (running), PLAN-206: 0. `Tabs.svelte` is consumed, not edited.

## Amendment 2026-11-29 (handle-open, on the operator's decisions)

Written before the emit, against `origin/main` `5b56c508`. Re-read each line it cites at the plan's start (verify-first): an item already fixed on `main` is dropped and named in the landing report, never re-done.

- **Deliverable 1 (b), the deletion of `LessonSourceModal`, is CONFIRMED** (handle-open Q-2, the orchestrator at confidence 85 under the operator's threshold): the modal is mounted at `routes/+layout.svelte:431`, `openLessonSource` has no caller, and Start offers the lesson source itself (`StartView.svelte:507-508`, `openLessons` `:646`). Also remove the layout mount, the `LessonSourceModal` row of `styles/tokens.test.ts:47`, and `stores/lessonSource.ts` with its test.
- **D0 (new, before deliverable 1).**
  - (a) **PLAN-178's focus minors:** `Dialog`'s focus recovery runs only without a footer (`Dialog.svelte:179`), so Compare/Retry in the designer's place dialog drop the focus to the body; the remove `ConfirmDialog` returns focus to the units heading instead of its opener (`ProcessDesigner.svelte:1489`); Retry shows no loading and keeps the stale failure. Done when: one test per item fails on a revert (evidence order: `test-first`). This plan's move to the native `<dialog>` may make (a) moot; say which.
  - (b) **PLAN-176 L3-8:** two tests that cannot fail (`Dialog.test.ts` overflow restore for a single owner and focus outside the menu; `FindingsReviewModal.test.ts` Tab-wrap) are made to fail on a revert, or replaced.
  - Persona: plan-marshall:persona-implementer
  - Skills: pm-dev-frontend:javascript, pm-dev-frontend:jest-testing
  - Surface added: `pm-web-app/src/lib/components/ProcessDesigner.svelte` (where not already listed), `routes/+layout.svelte`, `styles/tokens.test.ts`.

## Hand-Off Command

Lane: `runbook` (run with opencode).

```text
/plan-marshall-runbook-lane plan=.plan/orchestrator/ui-improvements/plans/PLAN-207-web-modals-on-dialog.md
```

## Write-Boundary

The session touches only its own repository source and tests. It creates NO file under `.plan/orchestrator/` other than its own `inbox/{sender}-{seq}` message; the orchestrator owns every other ledger write.
