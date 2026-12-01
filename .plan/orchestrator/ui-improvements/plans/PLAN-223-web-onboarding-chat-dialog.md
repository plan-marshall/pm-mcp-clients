# PLAN-223: The Project Setup's Chat Opens in the Dialog (UA-002, UA-021 Input)

epic: ui-improvements
workstream: WS-03

> Staged plan spec, one shippable unit of work, for the `runbook` lane. Staged 2026-11-30 on the operator's word in the guided open-items session: split UA-002 out of the parked PLAN-193 D1, and use the existing `Dialog`, never a drawer of its own. PLAN-193 D1 later moves the chat into the setup step's side column.
> - Source: the UI audit `ui-audit-2026-11-29-001` (`.plan/temp/ui-audit/report.md`): UA-002 (MAJOR, verified) and the onboarding-input part of UA-021 (MAJOR, verified for the input). That input sits in the same drawer (`ProjectOnboardingView.svelte:979-985`), so this plan takes it. The rail part of UA-021 stays with PLAN-209.
> - Grounded at `origin/main` `ae80c281`. Line numbers are at `ae80c281`.
> This spec is SELF-SUFFICIENT. **It adds no dependency.**

## Objective

The project setup's chat (_Ask about this step_) opens a drawer that claims to be modal but behaves like none (`ProjectOnboardingView.svelte:937-1001`):
- It is a hand-built `role="dialog" aria-modal="true"` on a fixed backdrop with `z-index: 100` (`:1341-1348`).
- The focus never moves into it and is not kept there: Tab walks the page behind it.
- Escape does nothing, and the focus is not returned when it closes.
- A click on the backdrop closes it (`:938-943`). The design says a click outside a modal never closes it (`components.adoc:301`).
- Its text field has only a placeholder for a name (`:979-985`, UA-021). `TextField.svelte:31` says a placeholder is never the label.

The design already names `Dialog` for every modal (`components.adoc:128-131,301`) and lists the onboarding among the modals still drawn by hand (`:233`). `Dialog` already takes the focus in, keeps Tab inside, closes on Escape and returns the focus (`Dialog.svelte:70-103,120-166`; `Dialog.test.ts:45-122`). The chat moves onto it unchanged, with a labelled field.

`Dialog` itself is not changed here:
- the `<dialog>.showModal()` migration (DQ-01) is the later `web-dialog-native` plan;
- whether a modal closes on an outside click (DQ-02) stays open, and today's design says it never does.

## Deliverables

1. **The chat opens in `Dialog` (UA-002)**
 - What:
 - **The drawer goes.** The backdrop, the `role="dialog"` box and their CSS go: `.drawer-backdrop`, `.chat-drawer*`, `.chat-turn*` move onto Dialog's body (`:937-1001`, `:1341-1426`).
 - **The chat is a `Dialog`.**
   - `open={chatOpen}`, `title={$t('project.chat.title')}`, `onClose={() => (chatOpen = false)}`, `testid="project-chat-drawer"` (kept for the existing tests).
   - Its title is its accessible name through `aria-labelledby`, so the extra `aria-label` and `<h2>` go.
 - **The body** holds the turns (with the `untrusted` mark), the compose row and the waiting line, as today.
 - **The footer** holds _Close_ (`project.chat.close`) as a ghost act (`components.adoc:315`).
 - **The send act keeps its place and variant.**
 - **Focus and keyboard come from `Dialog`:**
   - the focus moves in on open;
   - Tab and Shift-Tab wrap inside;
   - Escape closes;
   - the focus returns to _Ask about this step_. If `document.activeElement` is not the opener when the chat opens (a mouse click in Safari), the view passes the opener as `returnFocusElement`.
 - **A click outside does not close the chat.**
 - **The layer.**
   - The view draws no numeric `z-index` any more. `tokens.test.ts:48` drops `ProjectOnboardingView` from `ALLOWLISTED_Z_INDEX_FILES`.
   - `components.adoc:233` drops the onboarding from the modals still drawn by hand.
 - Persona: plan-marshall:persona-implementer
 - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css, pm-dev-frontend:jest-testing, pm-documents:ref-asciidoc
 - Done when:
 - `ProjectOnboardingView.test.ts`: with _Ask about this step_ focused and pressed, `document.activeElement` lies inside `project-chat-drawer`. That element has `role="dialog"`, `aria-modal="true"` and the accessible name "Questions about this step". It fails on a revert (evidence order: `test-first`).
 - `ProjectOnboardingView.test.ts`: Tab on the chat's last focusable control moves the focus to its first, and Shift-Tab on the first moves it to the last. The focus never reaches `project-chat-open`. It fails on a revert (evidence order: `test-first`).
 - `ProjectOnboardingView.test.ts`: Escape closes the chat (`project-chat-drawer` absent) and the focus is on `project-chat-open`. _Close_ does the same. It fails on a revert (evidence order: `test-first`).
 - `ProjectOnboardingView.test.ts`: a click on the backdrop leaves the chat open. It fails on a revert (evidence order: `test-first`).
 - `tokens.test.ts`: the allowlist no longer names `ProjectOnboardingView`, and the z-index scan (`:879-…`) fails if `z-index: 100` returns. It fails on a revert (evidence order: `test-first`).
 - The existing turns test (`ProjectOnboardingView.test.ts:296-319`) still finds the turn and the `untrusted` mark in `project-chat-drawer` (evidence order: `none`).
2. **The chat's field has a name (UA-021, the onboarding input)**
 - What:
 - **A labelled field.** The bare `<input placeholder>` (`:979-985`) becomes the shared `TextField` (already imported, `:9`), with a visible label from a new key `project.chat.question`: en `Your question`, de `Deine Frage`.
 - **The old key goes.** `project.chat.placeholder` is removed from en and de: pre-1.0, no shim. It has no other user (`git grep` at `ae80c281`: only `:982`).
 - **The vocabulary baseline** follows if the lint asks: `scripts/vocabulary-baseline.json`, `ProjectOnboardingView` `input` 2 → 1, written with `--write-baseline`.
 - Persona: plan-marshall:persona-implementer
 - Skills: pm-dev-frontend:javascript, pm-dev-frontend:jest-testing
 - Done when:
 - `ProjectOnboardingView.test.ts`: in the open chat, `getByRole('textbox', { name: 'Your question' })` finds the field and the field has no `placeholder`. Typing into it and pressing _Send_ calls `stepProjectOnboarding` with `chat` and the text. It fails on a revert (evidence order: `test-first`).
3. **The chat in the browser, at both widths, both languages and both themes (e2e)**
 - What:
 - **A new case in `pm-web-e2e/tests/projects.spec.js`**, scenario `projects-and-start`:
   - it opens the setup of a project that needs setup through its row act _Continue the setup_ (`ProjectExplorerView.svelte:708-711`), never by `goto`, because the address loses the project id on reload (PLAN-182 L3-7, PLAN-203 D0);
   - it answers `**/api/v1/projects/<id>/onboarding` with `page.route` (a setup run with one turn), because the mock serves no project setup with a project id. Precedent: `decomposition.spec.js:79`.
 - **The keyboard check:** focus _Ask about this step_ and press Enter. The focus is then inside the dialog. Eight presses of Tab never focus an element outside it. Escape closes it and leaves the focus on the opener.
 - **The layout check**, at 1440 × 900 and 390 × 844, in `en` and `de`, light and dark:
   - the dialog's box lies inside the viewport;
   - the page does not scroll sideways (`scrollWidth <= innerWidth`);
   - the title reads the locale's `project.chat.title`;
   - the field's label reads the locale's `project.chat.question`.
 - **Screenshots:** one per combination, named `223-chat-dialog-{1440|390}-{en|de}-{light|dark}-{before|after}`, under `.plan/temp/playwright-mcp/`. The "before" shots come from the branch base (the drawer).
 - Persona: plan-marshall:persona-implementer
 - Skills: pm-dev-frontend:javascript
 - Done when:
 - `projects.spec.js`: the keyboard case fails with the drawer restored (focus not moved in, or Escape not closing). Shown by a reverted run (evidence order: `mutation-after`).
 - The layout case passes in all eight combinations, with the sixteen screenshots named above (evidence order: `mutation-after`).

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
- `PM_MOCK_WEB_PORT=22230 PM_WEB_PORT=22231 ./mvnw -pl pm-web-e2e verify -Pe2e -am`;
- the full `./mvnw verify`;
- `./mvnw verify -Ppre-commit`, with every rewrite reviewed and committed.
- Run that command yourself, as written. The build server's `quality-gate` canonical runs plain `./mvnw verify` without `-Ppre-commit` (Open Defect PLAN-198 L3-1), so a green `quality-gate` job is not this gate; name the job or log of the `-Ppre-commit` run in the landing report.
- **Ports of this plan:** mock web port `22230`, app port `22231` (`AGENTS.md` § Ports). An assigned port in use is a blocker. Never stop or reuse a process this worktree did not start.
- **The browser evidence is the e2e of deliverable 3, not a Playwright MCP session.**
- Two facts rule out an MCP session:
  - the mock serves no project setup with a project id (no `GET /api/v1/projects/{id}/onboarding` in `MockRuntimeEngine.java`, and its being-added entry carries no `project_id`, `:5336-5349`), so the chat stays disabled there (`ProjectOnboardingView.svelte:103,106`);
  - the MCP server runs without `--caps=network` (`opencode.json:7-13`), so it cannot route the read.
- Do not change `opencode.json` or the mock for this.
- The e2e takes the screenshots and measurements, at the ports above. A Playwright run that cannot start is a blocker, never replaced by a unit test.
- **No new dependency or plugin.** Web standards of `CLAUDE.md`: no timer wait in a test; text only through text-treating sinks; no `{@html}`. Pre-1.0: no compatibility shim. The only catalogue change is `project.chat.question` in, `project.chat.placeholder` out (en and de). No new token, no new icon, no new component.
- **Tests never read documentation** (ADR 002): no test reads a `.adoc` file. Reading a component's own style source, as the existing guards do, is allowed.
- **Keep the change minimal:**
- Change the files of the Expected Surface only.
- The one design edit is the list of hand-drawn modals at `components.adoc:233`.
- These stay untouched:
  - `Dialog.svelte` and `Dialog.test.ts` (DQ-01, DQ-02; the later `web-dialog-native` plan);
  - the chat's place (PLAN-193 D1 moves it into the setup step's side column);
  - `OnboardingView.svelte` and the machine onboarding (PLAN-206);
  - `runtime.ts`'s onboarding address (PLAN-203 D0);
  - the send act's variant and the open button's native `disabled`.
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

- OBSERVED: the chat is a hand-built `role="dialog" aria-modal="true"` with no focus handling and no key handler, closed by a backdrop click — read at `pm-web-app/src/lib/views/ProjectOnboardingView.svelte:937-1001` (backdrop `:938-943`), CSS `:1341-1426` (`z-index: 100` at `:1347`)
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: ProjectOnboardingView.svelte:937-1001 hand-built role=dialog aria-modal=true, backdrop :938-943 closes on click; no keydown/focus handling anywhere in file; CSS from :1341, z-index: 100 at :1347.
- OBSERVED: the chat's field is a bare `<input>` named only by its placeholder — read at `ProjectOnboardingView.svelte:979-985`; `pm-web-app/src/lib/components/TextField.svelte:31` ("Never the label or hint"); `TextField` imported at `:9`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: ProjectOnboardingView.svelte:979-985 bare input with placeholder only (no label/aria-label); TextField.svelte:31 'Never the label or hint'; TextField imported at :9.
- OBSERVED: the chat is offered only with a project id — read at `ProjectOnboardingView.svelte:103,106`; sent through `applyStep('chat')` at `:578-587`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: chatOffered at :106 needs activeProjectId (:103); sendChat guards on activeProjectId and calls applyStep('chat', {text}) at :577-587.
- OBSERVED: `Dialog` takes the focus in, wraps Tab, closes on Escape and returns the focus, and sets `aria-modal` but no `inert` — read at `pm-web-app/src/lib/components/Dialog.svelte:70-103,120-173,190-224`; tests `Dialog.test.ts:45-122`
  - verdict: corroborated | checked_at: 76782551 | by: ui-improvements/next | rescoped: n/a | evidence: Dialog.svelte at 76782551: focus in, Tab wrap, Escape unchanged; aria-modal at :197, no inert; PLAN-205 only changed :253 (.dialog:focus-visible now outline: 2px solid transparent).
- OBSERVED: the design puts every modal on `Dialog`, never closes one on an outside click, and lists the onboarding among the hand-drawn modals — read at `doc/design/web-app/components.adoc:128-131,233,301`; ghost for _Close_ at `:315`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: components.adoc:128-131 Modal row uses Dialog/ConfirmDialog; :233 lists project explorer and onboarding views among hand-drawn modals; :301 click outside never closes; ghost for Close/Cancel is now at :318 (cited :315).
- OBSERVED: the z-index allowlist names the view — read at `pm-web-app/src/styles/tokens.test.ts:44-51` (`:48`); the scan at `:879-…`
  - verdict: corroborated | checked_at: 76782551 | by: ui-improvements/next | rescoped: n/a | evidence: tokens.test.ts at 76782551: ALLOWLISTED_Z_INDEX_FILES :45-51, the view at :49 (moved +1 by PLAN-205's import); the no-numeric-z-index scan is now :884 (cited :879).
- OBSERVED: the vocabulary baseline counts two raw inputs in the view — read at `pm-web-app/scripts/vocabulary-baseline.json:43-45`
  - verdict: corroborated | checked_at: 76782551 | by: ui-improvements/next | rescoped: n/a | evidence: vocabulary-baseline.json at 76782551: ProjectOnboardingView.svelte input: 2 at :39-40 (moved by PLAN-205 dropping the outline: none entries); count unchanged.
- OBSERVED: `project.chat.placeholder` has one user — `git grep` at `ae80c281` (`ProjectOnboardingView.svelte:982`); keys at `pm-api/src/main/resources/messages/projects.{en,de}.properties:221-232`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: git grep: project.chat.placeholder used only at ProjectOnboardingView.svelte:982; keys at projects.en/de.properties:226 inside 221-232.
- OBSERVED: the existing chat test opens the drawer by test id and reads its turns — read at `pm-web-app/src/lib/views/ProjectOnboardingView.test.ts:281-319`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: ProjectOnboardingView.test.ts:296-319 opens project-chat-open, asserts project-chat-drawer text and untrusted turn; disabled-reason test at :281-294.
- OBSERVED: the mock serves no project setup with a project id — no `/api/v1/projects/{id}/onboarding` route in `pm-mock-runtime/src/main/java/de/planmarshall/mock/runtime/MockRuntimeEngine.java` (`git grep '/onboarding'`: only `/api/v1/onboarding*`); the being-added entry body carries no `project_id` (`:5336-5349`)
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: MockRuntimeEngine only serves /api/v1/onboarding/state|step|auto (:9312-9320); no projects/{id}/onboarding route (case-insensitive grep); entry body :5336-5349 carries no project_id.
- OBSERVED: Playwright MCP runs without `--caps=network`, and `browser_route` needs it — read at `opencode.json:7-13`; `@playwright/mcp` 0.0.83 README:1188-1213 (local npx cache)
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: opencode.json:6-14 launches @playwright/mcp@0.0.83 with --isolated --output-dir only, no --caps; cached README: browser_route listed under Network opt-in via --caps=network (:1188-1201).
- OBSERVED: the row act _Continue the setup_ opens the setup with the project id — read at `pm-web-app/src/lib/views/ProjectExplorerView.svelte:708-711`, `pm-web-app/src/lib/actions/byState.ts:478-483`; `page.route` precedent at `pm-web-e2e/tests/decomposition.spec.js:79`, `epic-view.spec.js:282`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: ProjectExplorerView.svelte:708-711 continue_setup -> openProjectOnboarding(null, project_id); byState.ts:478-483 setup_needs primary continue_setup; page.route precedent decomposition.spec.js:79, epic-view.spec.js:282.
- OBSERVED: `projects-and-start`'s `plan-marshall` is not ready, for setup — read at `pm-web-e2e/tests/projects.spec.js:128-135`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: projects.spec.js:127-135 asserts add-plan-plan-marshall aria-disabled with title matching 'plan-marshall is not ready: setup'.
- OBSERVED: PLAN-206 keeps this view untouched, and `OnboardingView` only hosts it — read at `plans/PLAN-206-web-onboarding-step-heading-and-focus.md:117`; `pm-web-app/src/lib/views/OnboardingView.svelte:302-306`
  - verdict: corroborated | checked_at: 76782551 | by: ui-improvements/next | rescoped: n/a | evidence: PLAN-206 spec :116 keeps ProjectOnboardingView.svelte untouched (held by PLAN-193/137); OnboardingView.svelte:302-306 only hosts it.
- HYPOTHESIS: `plan-marshall`'s row in `projects-and-start` offers _Continue the setup_ (readiness `setup_needs`) — confirm at the start; else take another project of that readiness from a scenario; if none offers it, stop and report (no mock change)
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: By reading: projects-and-start.json:65-69 and :128-132 give plan-marshall readiness setup_needs; byState.ts:478-483 offers continue_setup for setup_needs. Only a browser run would show the rendered row.
- HYPOTHESIS: `TextField` binds its value (`bind:value`) — confirm in `TextField.svelte`; else pass `value` and `oninput`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: TextField.svelte:70 declares value = $bindable('') (prop doc :13 'bindable'), so bind:value works.
- HYPOTHESIS: the vocabulary lint asks for the baseline to shrink once the raw input goes — confirm with `npm run lint`
  - verdict: contradicted | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: yes | evidence: npm run lint (vocabulary-lint.mjs, no --error) never compares the baseline. The shrink demand is the vitest ratchet vocabularyLint.test.ts:548-559 (Stale baseline, baseline only shrinks): input 2->1 here since the view keeps the raw input at :702. (spec re-scoped: Re-Grounding 2026-11-30 cleanup)

## Re-Grounding 2026-11-30 (cleanup, at `46c6977d`)

- Claim 16 is refuted: `npm run lint` (`vocabulary-lint.mjs`, run without `--error`) never compares the baseline. The shrink the plan owes is demanded by the vitest ratchet `vocabularyLint.test.ts:548-559` ("Stale baseline", the baseline only shrinks): `ProjectOnboardingView.svelte` goes from `input: 2` to `input: 1`, because the view keeps the raw input at `:702`. The baseline is edited with `--write-baseline` and the ratchet test proves it, not the lint.

## Expected Surface

- OBSERVED: `pm-web-app/src/lib/views/ProjectOnboardingView.svelte` — present at `ae80c281`
- OBSERVED: `pm-web-app/src/lib/views/ProjectOnboardingView.test.ts` — present at `ae80c281`
- OBSERVED: `pm-web-app/src/styles/tokens.test.ts` — present at `ae80c281`
- OBSERVED: `pm-api/src/main/resources/messages/projects.en.properties` — present at `ae80c281`
- OBSERVED: `pm-api/src/main/resources/messages/projects.de.properties` — present at `ae80c281`
- OBSERVED: `pm-web-e2e/tests/projects.spec.js` — present at `ae80c281`
- OBSERVED: `doc/design/web-app/components.adoc` — present at `ae80c281`
- HYPOTHESIS: `pm-web-app/scripts/vocabulary-baseline.json` — present at `ae80c281`; changes only if the lint asks for the lower count

## Dependencies and Sequencing

- **Depends on:** nothing new. Held like every plan until PLAN-220 lands (the operator, question 12).
- **Overlaps** (code files shared; none reaches 5, so none blocks):
- PLAN-193 (parked): 2, `ProjectOnboardingView.svelte` and its test. Its D1 ("the project onboarding's drawer … becomes `Chat` in the side column of the setup step") re-grounds at its unpark: the drawer is a `Dialog` then, and D1 retires it.
- PLAN-207 (staged): 1 code file, `tokens.test.ts` (it drops other modals from the same allowlist), plus the same sentence `components.adoc:233`. Whichever merges second keeps both removals.
- PLAN-205 (staged): 1, `tokens.test.ts`. It also changes `Dialog.svelte`'s focus rule, which this plan does not touch.
- PLAN-206 (staged): 0. It is the machine onboarding (`OnboardingView`), not this view, and it leaves `ProjectOnboardingView.svelte` untouched (`PLAN-206:117`).
- PLAN-203 (staged): 0. Its D0 fixes the onboarding address's reload (PLAN-182 L3-7). Until then the e2e reaches the chat by clicks.
- **Not in this plan:**
- DQ-01 (`Dialog` on `<dialog>.showModal()`, which brings `inert` behind it) and DQ-02 (light dismiss): the later `web-dialog-native` plan and the design session.
- The rail part of UA-021: PLAN-209.

## Re-Grounding 2026-12-01 (next, at `76782551`)

Binds over the body where they differ. PLAN-205 (#659) is the only landing since `ae80c281` that touched a file this plan names; PLAN-202, 203, 220 touched none.

- **Line numbers moved.**
  - `tokens.test.ts`: the allowlist entry for the view is at `:49` (not `:48`); the numeric z-index scan is `:884` (not `:879`).
  - `vocabulary-baseline.json`: `ProjectOnboardingView.svelte` `input: 2` is at `:39-40`; the count is unchanged, and the shrink to 1 still follows the vitest ratchet.
  - `Dialog.svelte`: unchanged except `:253`, where `.dialog:focus-visible` now draws `outline: 2px solid transparent` (PLAN-205). Focus in, Tab wrap, Escape and `aria-modal` (`:197`) are as read.
- **PLAN-205's focus-ring guard applies.** `tokens.test.ts` fails any rule that has `var(--focus-ring)` without `outline: 2px solid transparent` and any `outline: none` beside it. The drawer CSS goes, so nothing of this plan draws a ring itself; if a rule is added for the field or the footer, it follows the guard.
- **Overlaps, updated.** PLAN-205 and PLAN-203 are shipped, not staged. PLAN-206 (running) touches `OnboardingView.svelte`, which only hosts this view (`:302-306`), and leaves `ProjectOnboardingView.svelte` untouched (`PLAN-206:116`). PLAN-208 (running) edits `vocabulary-baseline.json` (`PlanView`); a JSON merge on different keys, whichever merges second keeps both.
- **The e2e of Deliverable 3.** PLAN-203's D0c gives a run opened by its project the project id in its address, but a reload landing on the run is not shown by reading: keep reaching the chat by clicks, never by `goto`. PLAN-222 (running) owns a valid `-Pe2e` run on a fresh checkout; until it lands, run `cd pm-web-app && npm ci` and `./mvnw -q compile -pl pm-mock-runtime -am` before the e2e command above.
- Claims 3, 5, 6 and 13 are re-stamped corroborated at `76782551`.

## Hand-Off Command

Lane: `runbook` (run with opencode).

```text
/plan-marshall-runbook-lane plan=.plan/orchestrator/ui-improvements/plans/PLAN-223-web-onboarding-chat-dialog.md
```

## Write-Boundary

The session touches only its own repository source and tests. It creates NO file under `.plan/orchestrator/` other than its own `inbox/{sender}-{seq}` message; the orchestrator owns every other ledger write.
