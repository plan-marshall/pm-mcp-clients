# PLAN-239: The entry pages' controls are tested, and an ended epic's Chat act opens the ended card

epic: ui-improvements
workstream: WS-03

> Staged plan spec, runbook lane. Grounded at `main` `0a8609d4` (PLAN-85 is #729 `27b85c2b`, PLAN-236 is #731 `66357bd1`). Staged 2026-12-05 on the operator's word: "b: yes" and "cyes", the answers to the open decisions after the PLAN-85 and PLAN-236 landings. Both follow-ups are small, both are `pm-web-app`, and no staged WS-03 spec touches the entry pages, so they ride one small plan (`landings/PLAN-85.md` L2-1, `landings/PLAN-236.md` L3-1). The orchestrator EMITS the command below; it never launches the plan inline.
> This spec is SELF-SUFFICIENT: the emitted command is a one-line pointer and carries no brief.

> **Re-grounding 2026-12-06 (cleanup, read-only, at `main` `89d3df45`; NOT an emit).** Verdicts stamped (claim 8 contradicted on its premise, no re-scope). **Emit-ready.** D1 and D2 are free of running plans; D3 shares `EpicView.svelte` and `EpicView.test.ts` with PLAN-204 (2 files, below the five-file block). Facts that bind over the body:
>
> - **D2 needs a decision at outline: where `role="alert"` goes.** The card `.listener-off__card` (`ListenerOffView.svelte:97-104`) is a plain block with the preferences group as its first child (`:43-46`); the alert is the OUTER `.listener-off` flex row (`:39, :77-85`). Taking the group out of the alert means taking it out of the card or moving `role="alert"` to an inner element; the group is `display:none` at 768px and wider (`:116-120`).
> - Anchors: ended-chat path `WorkControlPanel.svelte:758-877` (not `:810-850`); `EpicView.svelte:195,:234,:896,:905`; `PlanView.svelte:320,:2231-2234` (the plan side was PLAN-236 #731). The mock's epic accept path was not read: check it at outline. D3 is a partial precursor to PLAN-193 D3 (it routes `?chat=open` to the existing ended card, which PLAN-193 later replaces).

> **Re-grounding 2026-12-07** (cleanup, read-only, at `main` `616e64c6`; NOT an emit; binds over the body and the earlier notes where they differ; the claim verdicts are stamped `by ui-improvements/cleanup`). Claim 8 stays contradicted and NOT rescoped: the card of `ListenerOffView` is a plain block (`ListenerOffView.svelte:97-104`), the alert is the outer `.listener-off` row (`:39`, `:77-85`), so where `role="alert"` goes is an open choice the outline must make before a failing test can be written. The EpicView anchors moved by PLAN-204: `chatShown` `:200`, `ended` `:239`, the ended prop `:917`, `onChat` `:926`. The overlap line still calls PLAN-137 and PLAN-204 'running or staged': both landed. The surface omits the read-only `OnboardingView.svelte`, `PlanView.svelte`, `PairingView.test.ts`, `RevokedView.test.ts`, `OnboardingView.scenarios.test.ts` and the e2e and theme-audit checks D2 names.

## Objective

PLAN-85 put the theme and language controls on all four entry pages, but only the Pairing and Revoked pages have a test that names them; the listener-off page and both branches of the onboarding page carry the controls untested, and the listener-off page draws them inside its `role="alert"`. PLAN-236 made an ended plan's Chat act open the ended follow-up card, but the epic page still docks the live chat for an ended epic, which `chat.adoc` says it must not. This plan tests the three untested control sites, takes the listener-off controls out of the alert, and gives an ended epic the ended card the ended plan already has.

## Deliverables

1. **Every entry page's theme and language controls have a test that can fail.** `ListenerOffView.test.ts` and `OnboardingView.test.ts` get the test `PairingView.test.ts:60-88` has for its page: the preferences group is present (`listener-off-preferences`, and `onboarding-preferences` in the project-onboarding branch `OnboardingView.svelte:373` and in the machine branch `:393`), choosing _Dark_ sets `themeChoiceStore` and `document.documentElement.dataset.theme`, and the language toggle switches the locale so that a theme option reads German. The three sites are tested separately, and the state the test changes is restored in `finally`. Done-when: each test fails when its `<div … data-testid="…-preferences">` block is removed from the view (the mutation the plan tries once and records) and passes on the tree; the e2e does not change.
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:jest-testing
   - Persona: module-tester
2. **The listener-off page draws its controls outside the alert.** `ListenerOffView.svelte:39-47` puts `<div class="entry-preferences" data-testid="listener-off-preferences">` inside `<div class="listener-off" … role="alert">`, so a screen reader announces two form controls as part of the alert. The preferences group moves out of the `role="alert"` element and keeps its place in the layout (the same order on screen at every width, the 768 px rule unchanged). Done-when: a test asserts that no element of the `role="alert"` subtree is a radio or a button of the preferences group and that the alert still carries the title and the closed-at line; it fails at `0a8609d4` (new behaviour); the theme-readability audit and the e2e entry-page checks stay green.
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:jest-testing
   - Persona: implementer
3. **An ended epic's Chat act opens the ended follow-up card, not the live chat.** `EpicView.svelte:195` (`chatShown = chatOpen && !listColumn`) and `:905` (`onChat={listColumn ? null : openEpicChat}`) ignore `ended` (`:234`, and `ended={resource?.state === 'ended'}` at `:896`), so the act docks the live chat of an ended epic. The epic page does what the plan page does at `PlanView.svelte:316-320` (`chatDocked = chatOpen && ended === null`) and `:2230-2234` (`onChat={ended ? null : openPlanChat}`, `endedChatOpen={chatOpen && ended !== null}`, `onChatClosed={hidePlanChat}`): an ended epic docks no live chat, and the control panel draws its own ended card for `?chat=open`. The ended card's texts are subject-neutral (`control.plan.chat_ended.title` reads "this work", `control.chat.follow_up.start` "Start a plan with it"), so no catalogue text changes. Done-when: an `EpicView.test.ts` case with an ended epic and the address `?chat=open` finds the ended card (`WorkControlPanel` with `endedChatOpen`), finds no live chat store connected and no side column, and a not-ended epic still docks the chat; the ended case fails at `0a8609d4` (new behaviour), the not-ended case is a control that passes before and after.
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:jest-testing
   - Persona: implementer

## Standing Constraints

- **Svelte standards (the operator, 2026-11-29).** Before the first change to a `.svelte` file or a Svelte module (`*.svelte.ts`, a store, a rune-based module), load the skill `svelte-core-bestpractices` and apply it as a standard beside `pm-dev-frontend`. It is a global skill without a bundle (`~/.agents/skills/svelte-core-bestpractices`, linked from `~/.claude/skills/`), so it is deliberately NOT on the `Skills:` lines: the lane probes those as `bundle:skill` in its own install and would stop on it.
- **Modern Web Guidance (the operator, 2026-11-29).** Before the first change to HTML, CSS or client-side code of `pm-web-app`, also load the global skill `modern-web-guidance` (`~/.agents/skills/modern-web-guidance`; `pm-web-app/doc/developer/modern-web-guidance.adoc`); not on the `Skills:` lines for the same reason.
  - Use only its `search` and `retrieve`, with the telemetry off: `DISABLE_TELEMETRY=1 npx -y modern-web-guidance@latest search "<query>" …`.
  - Never run `legacy-scan`, `set-allow-volatile-features` or `set-allow-origin-trials`, and never commit a `.mwgrc`.
  - A guide is a pattern for plain HTML: adapt it to Svelte, never paste it. It never adds a dependency or overrules `CLAUDE.md`, the design of `doc/design/` or the web app's objective checks. Name the guides applied in the landing report, with the id and one line each. A harness that cannot load the skill or run its search is a blocker reported to the operator, never a silent skip.
- **Build and test through Maven only** (`CLAUDE.md`). At the head: `./mvnw -pl pm-web-app verify`; `PM_MOCK_WEB_PORT=22150 PM_WEB_PORT=22151 ./mvnw -pl pm-web-e2e verify -Pe2e -am`; the full `./mvnw verify`; `./mvnw verify -Ppre-commit`, with every rewrite reviewed and committed. Run the `-Ppre-commit` command yourself, as written, and name its log in the landing report: the build server's `quality-gate` canonical runs plain `./mvnw verify` without it (Open Defect PLAN-198 L3-1).
- **Ports of this plan:** mock web port `22150`, app port `22151` (`AGENTS.md` § Ports). An assigned port in use is a blocker. Never stop or reuse a process this worktree did not start.
- **Browser check** of the rendered output with the Playwright MCP server of `opencode.json`, following `AGENTS.md` § Browser checks: start the mock (`./pm-mock-runtime/start.sh --scenario <scenario> --web-port 22150`) and the app (`PM_MOCK_WEB_PORT=22150 ./pm-web-app/start.sh -p 22151`), pair afresh, take a snapshot before and after plus one screenshot per target named `{plan}-{target}-{before|after}` under `.plan/temp/playwright-mcp/`, then stop both. Targets: the listener-off page, an ended epic opened with `?chat=open`. Without the MCP server the browser Done-when is NOT met: a blocker, never replaced by a unit test.
- **Web standards of `CLAUDE.md`:** no timer wait in a test (wait on the condition the code produces); text only through text-treating sinks, no `{@html}`; no new dependency or plugin; pre-1.0, no compatibility shim. Tests never read documentation (ADR 002). A test is fed with what the engine sends: no `page.route` rewrite that invents a wire value.
- **No `pm-api` change and no new catalogue text.** A route or text deliverable 3 finds missing is reported, never added.
- **Keep the change minimal:** only the files of the Expected Surface change. The minors of both landings that are NOT deliverables here stay untouched (see Adjacent).
- **Commit each red test before its fix**, review fixes included, so the test-first order shows in the history. Deliverable 1 has no red phase (the controls exist): its proof is the mutation, recorded once.
- **ZERO Sonar findings** on the new code of the pull request (SonarCloud `plan-marshall_pm-mcp-clients`), read at the head after the push; state `sonar_open_new_issues=N` in the landing message (`unknown` for a failed read, never `0`); no `NOSONAR`; a dismissal only on the operator's selection.
- **The merge rule** (`CLAUDE.md`, Git Workflow): the plan merges its own pull request once the reviews are handled (every thread replied to and resolved, one CodeRabbit review on some head) and the build and Sonar are green. If CodeRabbit refuses on quota, wait out the window and trigger it once more.
- Commits end with `Co-Authored-By: plan-marshall <noreply@cuioss.de>`; no generator footer. Other plans: whichever merges second merges `main` and keeps both changes; never touch another plan's branch.

## Claim Labels

- OBSERVED: `ListenerOffView.svelte` draws `<div class="entry-preferences" data-testid="listener-off-preferences">` with `ThemeChoice` and `LocaleSwitch` at `:41-47`, inside the `role="alert"` element opened at `:39`; `ListenerOffView.test.ts` has `describe` groups `the figure`, `the narrow page`, `the texts` and no case that names the preferences — read at `0a8609d4`.
  - verdict: corroborated | checked_at: 616e64c6 | by: ui-improvements/cleanup | rescoped: n/a | evidence: ListenerOffView.svelte:39,43-47 alert and preferences; ListenerOffView.test.ts has no preferences case
- OBSERVED: `OnboardingView.svelte` draws `onboarding-preferences` in two branches, the project-onboarding one (`:373`, `{#if isProjectOnboarding}`) and the machine one (`:393`); neither `OnboardingView.test.ts` nor `OnboardingView.scenarios.test.ts` names `preferences` — read at `0a8609d4` (`landings/PLAN-85.md` L2-1, re-read by the orchestrator at `27b85c2b`).
  - verdict: corroborated | checked_at: 616e64c6 | by: ui-improvements/cleanup | rescoped: n/a | evidence: OnboardingView.svelte:373,393 onboarding-preferences; no preferences test in Onboarding tests
- OBSERVED: `PairingView.test.ts:60-88` is the model: it sets `currentLocale`, `messagesStore` and `themeChoiceStore`, spies `apiClient.getMessages`, clicks the `Dark` radio, clicks the language toggle and restores the state in `finally`.
  - verdict: corroborated | checked_at: 616e64c6 | by: ui-improvements/cleanup | rescoped: n/a | evidence: PairingView.test.ts:60-88 preferences case; RevokedView.test.ts:70
- OBSERVED: `EpicView.svelte:195` is `const chatShown = $derived(chatOpen && !listColumn)`, `:905` passes `onChat={listColumn ? null : openEpicChat}`, `:234` derives `ended`, `:896` passes `ended={resource?.state === 'ended'}`; `WorkControlPanel.svelte` takes `endedChatOpen` and `onChatClosed` (`:68-70`, `:92-93`) and its `ended` act list is the one `chat` act with the advisory `control.plan.chat_ended.title` (`:163-170`) — read at `0a8609d4`.
  - verdict: corroborated | checked_at: 616e64c6 | by: ui-improvements/cleanup | rescoped: n/a | evidence: EpicView.svelte chatShown :200, ended :239, ended prop :917, onChat :926 (moved +5/+21 by PLAN-204); WorkControlPanel.svelte:68-70,92-93,160-172
- OBSERVED: the plan page does it: `PlanView.svelte:320` `chatDocked = chatOpen && ended === null`, `:2230-2234` `ended`, `endedChatOpen={chatOpen && ended !== null}`, `onChatClosed={hidePlanChat}`, `onChat={ended ? null : openPlanChat}` — read at `0a8609d4`.
  - verdict: corroborated | checked_at: 616e64c6 | by: ui-improvements/cleanup | rescoped: n/a | evidence: PlanView.svelte:320,2195,2230-2234
- OBSERVED: `chat.adoc` says ended work (plan or epic) keeps a working composer and its one proposal is the follow-up plan (`doc/design/web-app/chat.adoc` acts-by-state row "ended work (read only)": "the ended plan or epic") — the requirement is read; the page's behaviour for an epic is the defect.
  - verdict: corroborated | checked_at: 616e64c6 | by: ui-improvements/cleanup | rescoped: n/a | evidence: doc/design/web-app/chat.adoc:30,34,148,183
- OBSERVED: the ended card's texts are subject-neutral: `control.plan.chat_ended.title` = "Talk about how this work ended; the record stays read-only", `control.chat.follow_up.start` = "Start a plan with it", `control.plan.follow_up.title` = "Start a new plan from what this one ended with" — read at `pm-api/src/main/resources/messages/control.en.properties:15,25,260`; the panel's ended path is generic over `subjectKind` (`WorkControlPanel.svelte:810-850`). The German keys are not read here.
  - verdict: corroborated | checked_at: 616e64c6 | by: ui-improvements/cleanup | rescoped: n/a | evidence: control.en.properties:15,25,260; WorkControlPanel.svelte:763,765,864
- HYPOTHESIS: the epic's ended card can start the follow-up plan without an epic-specific route — confirm or refute at the card's follow-up act and `EpicView.svelte`'s decompose/start acts (verify-at-outline). If a route is missing, report it, never add it (`pm-api` stays untouched).
  - verdict: corroborated | checked_at: 616e64c6 | by: ui-improvements/cleanup | rescoped: n/a | evidence: client.ts:3425,3435,3462-3470; ChatRegistry.java:2355,273,906; mock accept handler not read
- HYPOTHESIS: moving the preferences out of the `role="alert"` keeps the page's layout, because `ListenerOffView`'s `.listener-off__card` is a flex or grid container whose first child the group is — confirm or refute at the view's `<style>` block and by the browser check (verify-at-outline).
  - verdict: contradicted | checked_at: 616e64c6 | by: ui-improvements/cleanup | rescoped: no | evidence: ListenerOffView.svelte:97-104 the card is a plain block, not a flex or grid container; the alert is the outer .listener-off row (:39,:77-85); where role=alert goes is still undecided (Re-grounding 2026-12-06 bullet)
- Verify-first clause: re-read the line anchors above at outline; they move with HEAD (PLAN-204 and PLAN-209 both edit `EpicView.svelte`). A refuted claim loops back to re-scope the deliverable it feeds.
  - verdict: unverifiable | checked_at: 616e64c6 | by: ui-improvements/cleanup | rescoped: n/a | evidence: procedural verify-first clause; PLAN-204 moved the EpicView anchors

## Expected Surface

- OBSERVED: `pm-web-app/src/lib/views/ListenerOffView.svelte`
- OBSERVED: `pm-web-app/src/lib/views/ListenerOffView.test.ts`
- OBSERVED: `pm-web-app/src/lib/views/OnboardingView.test.ts`
- OBSERVED: `pm-web-app/src/lib/views/EpicView.svelte`
- OBSERVED: `pm-web-app/src/lib/views/EpicView.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/components/WorkControlPanel.svelte` — only if the ended card cannot serve an epic unchanged (verify-at-outline)

## Dependencies and Sequencing

- Depends on: none
- Overlaps with: PLAN-204 (running) edits `EpicView.svelte` and `EpicView.test.ts`: two shared files, so the overlap prompt can fire at emit. PLAN-209, PLAN-137, PLAN-193 and PLAN-72 (staged) all touch `EpicView.svelte`; whichever merges second merges `main` and keeps both changes. PLAN-72 and PLAN-73 (staged, repo-wide web sweeps) share six files each (`corpus cross-check` at staging: `EpicView.svelte`, `EpicView.test.ts`, `WorkControlPanel.svelte` and others), so they are sequenced against this plan at emit, never run beside it. Deliverables 1 and 2 touch no file of those plans, so a sequencing choice at emit can also split the order of the deliverables, never the spec.
- Adjacent to: the PLAN-85 minors kept in `landings/PLAN-85.md` and NOT taken here, each for its reason: the pairing banner prints the raw wire enum and four `web.revoked.reason.*` keys are dead (the fix is to use or to delete them, a design decision, and `revoked_at` is shown verbatim with the real daemon's format unverified); the pairing e2e never asserts a paired state, the contrast audit never visits `?tab=browser` and no browser-check baselines exist (an e2e and audit scope of their own); legacy Svelte 4 syntax and one `$effect` state sync in the entry views (a migration, not a residue). The PLAN-236 minors stay in `landings/PLAN-236.md`.

## Hand-Off Command

```text
/plan-marshall-runbook-lane plan=.plan/orchestrator/ui-improvements/plans/PLAN-239-web-entry-controls-tests-and-ended-epic-chat.md
```

## Write-Boundary

The plan implementing this spec touches only its own repository source and tests. It creates and edits NO file under `.plan/orchestrator/` other than its own `inbox/{sender}-{seq}` message — the orchestrator owns every other ledger write — and reports its outcome through its PR and its inbox message. The inbox exception's qualifiers and the sole sanctioned write mechanism are stated in `persona-plan-orchestrator/standards/orchestration-model.md` § Ledger Write-Boundary.
