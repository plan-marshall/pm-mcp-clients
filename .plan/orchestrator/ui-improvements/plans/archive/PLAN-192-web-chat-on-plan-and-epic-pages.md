# PLAN-192: The Chat on the Plan's and the Epic's Page

epic: ui-improvements
workstream: WS-07

> Staged plan spec, PARKED. Split out of PLAN-135 (its deliverable 5) on the operator's word of 2026-11-25 ("split as proposed"): the
> cleanup of 2026-11-25 found that the plan and epic pages carry no side column (PlanView uses no template, EpicView sits on
> `ObjectPage`), so the `Chat` PLAN-135 builds has nothing to dock into there. **Unparked only when a template with a side column
> carries those pages (a design decision against `components.adoc:365-376`, `navigation.adoc:279-285,414-415`); re-ground then.**
> This spec is SELF-SUFFICIENT. **It adds no dependency.**
> **Re-grounded 2026-12-03 at `33a08b16`** (read-only against `origin/main`; binds over the body and the earlier sections where they differ). **The orchestrator's decisions at emission (defaults; the operator may overrule): (1) the plan replaces the chat only on the plan and epic pages: Overview (`OverviewView.svelte:1035`), the ended block and EpicView's review chat stay on `ChatPanel` until PLAN-193; (2) the `task` route keeps no side chat (the spec's own rule: no side column `inColumn`), and the landing names this as open for the operator; (3) the `hasOlder` true leg is dropped from the browser walk (no seeded chat has more than 50 turns; report it as not evidenced) so `running-work.json` stays out of the surface; (4) the second "Hide the chat" act is the template's (pass `onhide`), `CountBadge` on an act follows the host's count field, and the two deliverables labelled D0 are read as D0a (the `ObjectPage` side column) and D0b (the 2026-11-29 L3-6 and L3-7).** Start it only when a slot is free: it shares `EpicView.svelte` with the running PLAN-204 (merge `main`).
> - Dependencies are all merged (PLAN-135 #598, 55, 136 #618, 200, 194, 142, 202, 208). Nothing in D0-D4 or the PLAN-202 items is done on `main`.
> - `PlanView.svelte`: old `:1713,1757,1956` -> `ObjectPage` `:1811` (list column, compact), `:1855` (task column, `inColumn`), `:2054` (the page); `WorkControlPanel` `:1731,1984` -> `:1829`, `:2082`. `EpicView.svelte`: `ObjectPage :741` (closes `:1026`), `WorkControlPanel :784`, `ChatPanel` import `:13`.
> - `WorkControlPanel.svelte`: import `:9`, `ChatPanel` ended `:1169`, live `:1187` hold.
> - REFUTED "`WorkControlPanel` serves plan and epic only": `OverviewView.svelte:1035` also hosts it (PLAN-216's file, running), and `WorkControlPanel.test.ts:1016-1203` and `workspace.spec.js:114-128` drive its `ChatPanel`. Decision (1) above: replace only the live branch (`:1187`), and only where the host passes an open-chat seam (the plan page and the epic page).
> - The ended block (`:1167-1186`, a follow-up card from `getEndedChat`) and EpicView's review `ChatPanel` (`:1154-1170`, `openReviewChat :671`) stay on `ChatPanel`: PLAN-193 D3 and D1 own them; `Chat`'s `archive` mode cannot accept or reject (`store.ts:1389,1407`).
> - `chat=open` has no reader: `runtimeStore.chatOpen` and `chatTurn` (`runtime.ts:696,2048`) and `setChatOpen` (`:2409`) have no consumer outside tests, and `markdown.ts:141,144` links open nothing. `DecisionView :1961` and `StartView :932` keep a local `chatOpen`. This plan is the first reader.
> - REFUTED "hiding keeps it running": `Chat.svelte:515-521` disconnects its owned store on destroy. The host owns the store per subject and passes `store=` (`:32,47`). The `CountBadge` count of replies while hidden needs a new store field.
> - The `{#key}` on a subject change and the `openNew` race guard (PLAN-135 L3-6, L3-7) are open (`Chat.svelte:50-52`, `store.ts:1229-1254`).
> - Two "Hide the chat" acts in one column: `SideColumn.svelte:35` and `Chat.svelte:539-541`; keep the template's.
> - Task level: the `task` route carries `?chat=open` (`markdown.ts:125`) but its column is `ObjectPage inColumn` (`:1855`); decision (2). `WorkListColumn` (`PlanView :1997`, `EpicView :717`) and the in-place column (`plan-view-layout--with-object`) count in the container maths.
> - `SideColumn.svelte:69-79` holds (`:73-75`: `100vw`/`100vh`, `z-index: 60`; `--layer-*` tokens exist). `TriagePage.svelte:421-460` and `:466-473`, `WizardPage.svelte:3,146`, `GapStrip.svelte:94,113,129,149` and `ReportsView.svelte:214,248` hold.
> - Lint (PLAN-227): `vocabulary-baseline.json` only shrinks; lower the `GapStrip` baseline (`button 4`) in the same PR. New focus CSS uses `outline: 2px solid transparent` plus `var(--focus-ring)`, never `outline: none`; no new raw `<button>` or `<a>` in `PlanView` (baseline `a1 b4`) or `EpicView` (`a2`).
> - `ChatPanel.svelte:171` sends on IME Enter; reuse `utils/ime.ts` `isConfirmingEnter`.
> - `store.ts:1242-1246`, `:426-431` and `:664-687` hold: both PLAN-202 defects are open. PLAN-136 L3-4 and L3-8 are open (`ProposalCard`, `ChatStatusCard` unchanged since #618) but carry no Done-when here.
> - Mock: `running-work` seeds the `fix-relay` plan chat and the `relay-hardening` epic chat (3 turns each); `inject` and `broadcast` cover every walk step.
> - The browser walk adds the epic chat on `relay-hardening`, names the 8 cells (de/en x dark/light x 1440x900 / 390x844) one by one in the landing (PLAN-208 reported 2 of 4), ports `21920`/`21921`, a fresh pairing per session; the cut-request and offline drop cannot be done with the pinned browser tool and are reported as not evidenced.
> - Running overlap: PLAN-204 `EpicView.svelte` (switch effect `:46-62`, head `:741-743`; merge `main`); PLAN-216 `OverviewView.svelte` and `workspace.spec.js` (avoided by decision (1)); PLAN-213 and PLAN-212: none.

## Objective

The plan's and the epic's chat open beside the page, in the template's side column, like the decision's and the start's, instead of
the `ChatPanel` inside `WorkControlPanel`.

## Deliverables

1. **The chat in the side column, and the plan's and epic's chat acts**
 - What:
   - The plan's and the epic's `Chat` (PLAN-135) is passed to the side column of the template that carries the plan and epic pages:
     `side` snippet, `sideOpen` from `chat=open`, `onHideSide` from _Hide the chat_ and `Escape`, which replace the address without
     `chat`. The width (`480`, or `400` where `480` would cost a column), the take-the-space rule and the phone (the chat takes the
     screen and the bottom bar) are the template's, measured on its container; this plan asserts them. What stays the chat's own: the
     transcript keeps a third of the height with the on-screen keyboard open, and the pinned proposal folds into the composer's head
     (`chat.adoc#placement`).
   - Hiding keeps the chat running; the act that opened it carries a `CountBadge` of the replies that arrived meanwhile; the scroll
     position and the draft are kept per chat. Reloading, hiding, or opening on another device returns to the same chat.
   - Replace `ChatPanel` in `WorkControlPanel.svelte` (the plan's and the epic's chat acts).
 - Persona: plan-marshall:persona-implementer
 - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css, pm-dev-frontend:jest-testing
 - Done when:
   - View tests assert `sideOpen` from `chat=open`, hiding by `onHideSide` with a replace, the `CountBadge`, the kept draft (evidence order: `test-first`).
2. **The chat e2e and the browser check**
 - What: `pm-web-e2e/tests/chat.spec.js` on the mock: open, stream, stop, hide and return, reload, second device through
   `/mock/broadcast` (or PLAN-194's fixtures), in German and English, light and dark, at `1440`, `1024` and `390` px; the rail expanded
   and collapsed.
 - Persona: plan-marshall:persona-integration-tester
 - Skills: pm-dev-frontend:javascript, pm-dev-frontend:jest-testing
 - Done when:
   - `chat.spec.js` passes with the plan's ports; it waits on events, never on time (evidence order: `test-first`).
   - Browser check (Playwright MCP) on `running-work` → `plan fix-relay` with the chat open: widths, phone, working line, a streaming
     reply, Stop; baseline and after snapshots kept (evidence order: `none`).

## Standing Constraints

- **Svelte standards (the operator, 2026-11-29).** Before the first change to a `.svelte` file or a Svelte module (`*.svelte.ts`, a store, a rune-based module), load the skill `svelte-core-bestpractices` and apply it as a standard beside `pm-dev-frontend`. It is a global skill without a bundle (`~/.agents/skills/svelte-core-bestpractices`, linked from `~/.claude/skills/`), so it is deliberately NOT on the `Skills:` lines: the lane probes those as `bundle:skill` in its own install and would stop with `named_skill_not_found`. A harness that cannot load it is a blocker reported to the operator, never a silent skip. Where it and this repository disagree, the repository wins (`CLAUDE.md` Web Standards, the design of `doc/design/`, no new dependency). The landing report states `skills added: svelte-core-bestpractices, modern-web-guidance, reason: operator standing rule 2026-11-29`.
- **Modern Web Guidance (the operator, 2026-11-29).** Before the first change to HTML, CSS or client-side code of `pm-web-app`, also load the global skill `modern-web-guidance` (`~/.agents/skills/modern-web-guidance`, installed with `npx skills add GoogleChrome/modern-web-guidance -g` at the vetted commit `2b4aa13`; `pm-web-app/doc/developer/modern-web-guidance.adoc`), for the same reason not on the `Skills:` lines. Use only its `search` and `retrieve`, and run every call with the telemetry off: `DISABLE_TELEMETRY=1 npx -y modern-web-guidance@latest search "<query>" …`. Never run `legacy-scan`, `set-allow-volatile-features` or `set-allow-origin-trials`, and never commit a `.mwgrc`. A guide is a pattern for plain HTML: adapt it to Svelte, never paste it, and never let it add a dependency or overrule `CLAUDE.md`, the design of `doc/design/` or the web app's objective checks. Name the guides applied in the landing report (id and one line each). A harness that cannot load the skill or run its search is a blocker reported to the operator, never a silent skip.
- Build and test through Maven only: `./mvnw -pl pm-web-app verify`, `PM_MOCK_WEB_PORT=21920 PM_WEB_PORT=21921 ./mvnw -pl pm-web-e2e verify -Pe2e -am`,
  the full `./mvnw verify` and `./mvnw verify -Ppre-commit` at the head, run yourself as written (the build server's `quality-gate` canonical runs plain verify, Open Defect PLAN-198 L3-1). Ports: mock web `21920`, app `21921` (`AGENTS.md` § Ports).
- **No new dependency or plugin.** Java 25, no generic `Exception`/`RuntimeException` caught or thrown in production code, JUnit 5 only (no Mockito, PowerMock or Hamcrest), input test data from `Generators` with `@EnableGeneratorController`, contract values literal. No `{@html}` with model or engine text, no timer wait in a test. Pre-1.0: no shim.
- ZERO Sonar findings on the new code of the pull request; state `sonar_open_new_issues=N` in the landing message (`unknown` for a failed read, never `0`). No `NOSONAR`; a dismissal only on the operator's selection.
- The merge rule (`CLAUDE.md`, Git Workflow): the run merges its own pull request once every review thread has a reply and is resolved, every review-body item is answered, some head has had one CodeRabbit review, the build and Sonar are green. The pull request body states thread count, resolved count and review-body items from `ci pr comments`, never from memory. Commits end with `Co-Authored-By: plan-marshall <noreply@cuioss.de>`; no generator footer. If CodeRabbit refuses on quota, wait out the window and trigger once more; ask the operator only if it still refuses.
- Write-set discipline: the main checkout is never edited; work only in the session's own worktree and branch. Never touch, rebase or merge another plan's branch (the parked PLAN-42's included). Other plans run at the same time: never stop or reuse a process this worktree did not start.

## Claim Labels

- OBSERVED: `PlanView.svelte` uses no page template (`:839` plan header, `:963` `WorkControlPanel`); `EpicView.svelte:724` sits on `ObjectPage`, which has no side column (`ObjectPage.svelte:11`) — read at `3dea04b2` (cleanup 2026-11-25)
  - verdict: contradicted | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: yes | evidence: PlanView.svelte now uses ObjectPage (import :18; used :1713,:1757,:1956), so it is no longer template-less; EpicView.svelte uses ObjectPage at :741 (not :724). ObjectPage.svelte:11 still says it has no side column of its own: the side column is the engine's (D6). (spec re-scoped: Re-Grounding 2026-11-30 cleanup)
- OBSERVED: `WorkControlPanel.svelte` renders `ChatPanel` for the plan's and epic's chat (`:1136`, `:1154`) — read at `3dea04b2`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: WorkControlPanel.svelte:9 imports ChatPanel and renders it at :1169 (ended) and :1187 (live); WorkControlPanel is used by PlanView.svelte:1731,1984 and EpicView.svelte:784, so it serves plan and epic chat.
- Verify-first clause: at unpark, re-read which template carries the plan and epic pages and its side API; a page without a side column stops this plan.
  - verdict: unverifiable | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: Procedural clause (at unpark, re-read which template carries the plan and epic pages and its side API); not settled by reading.

## Re-Grounding 2026-11-30 (cleanup, at `46c6977d`)

- Claim 0 is refuted: the plan page is no longer template-less. `PlanView.svelte` imports `ObjectPage` (`:18`, used at `:1713`) and `EpicView.svelte` uses it at `:741` (not `:724`). `ObjectPage.svelte:11` still says it has no side column of its own: the side column is the engine's (D6). The chat goes into the template the two pages already share; re-read which slot carries it at unpark.

## Expected Surface

- OBSERVED: `pm-web-app/src/lib/components/WorkControlPanel.svelte` — present at HEAD 3dea04b2
- OBSERVED: `pm-web-app/src/lib/components/WorkControlPanel.test.ts` — present at HEAD 3dea04b2
- OBSERVED: `pm-web-app/src/lib/views/PlanView.svelte` — present at HEAD 3dea04b2
- OBSERVED: `pm-web-app/src/lib/views/EpicView.svelte` — present at HEAD 3dea04b2
- OBSERVED: `pm-web-app/src/lib/templates/ObjectPage.svelte` — present at HEAD 3dea04b2
- OBSERVED: `pm-web-e2e/tests/chat.spec.js` — absent at HEAD 3dea04b2; created by this plan
- OBSERVED: `pm-web-app/src/lib/views/AppRouter.svelte` — present at HEAD 33aed802 (cleanup 2026-11-28; the engine route of the plan and epic pages)
- OBSERVED: `pm-web-app/src/lib/templates/ObjectPage.test.ts` — present at HEAD 33aed802 (amendment 2026-11-28)
- OBSERVED: `pm-web-app/src/lib/templates/SideColumn.svelte` — present at HEAD 33aed802 (amendment 2026-11-28)
- OBSERVED: `pm-web-app/src/lib/templates/TriagePage.svelte` — present at HEAD 33aed802 (amendment 2026-11-28)
- OBSERVED: `pm-web-app/src/lib/templates/TriagePage.test.ts` — present at HEAD 33aed802 (amendment 2026-11-28)
- OBSERVED: `pm-web-app/src/lib/templates/GapStrip.svelte` — present at HEAD 33aed802 (amendment 2026-11-28)
- OBSERVED: `pm-web-app/src/lib/templates/GapStrip.test.ts` — present at HEAD 33aed802 (amendment 2026-11-28)
- OBSERVED: `pm-web-app/src/lib/views/ReportsView.svelte` — present at HEAD 33aed802 (amendment 2026-11-28)
- OBSERVED: `pm-web-app/src/lib/views/ReportsView.test.ts` — present at HEAD 33aed802 (amendment 2026-11-28)
- OBSERVED: `doc/design/web-app/navigation.adoc` — present at HEAD 33aed802 (amendment 2026-11-28)
- OBSERVED: `doc/design/web-app/components.adoc` — present at HEAD 33aed802 (amendment 2026-11-28)

## Dependencies and Sequencing

- Depends on: PLAN-135 (the `Chat` component), PLAN-55 (the plan page), and a design decision that gives the plan and epic pages a side column.
- Overlaps with: PLAN-137 and PLAN-193 (`WorkControlPanel.svelte`, the ended chat block).

## Re-Grounding 2026-11-28 (at `33aed802`)

Re-grounded by the cleanup of 2026-11-28: a read-only leaf, with the verdicts stamped by the orchestrator. It covers #576 through #612, among them PLAN-55, PLAN-135 (web chat core), PLAN-199 (predictions and `over_size` removed), PLAN-198 (ADR 002: tests read no documentation, and design text sections are link-only) and PLAN-138 (terminal chat). **This section binds over the body and the earlier sections where they differ.**

- **Gate, needs the operator's word:** the plan and epic pages still have no side column.
  - PlanView (`:1344`) and EpicView (`:724`) sit on `ObjectPage`, which has none (`ObjectPage.svelte:11`).
  - The design (`navigation.adoc:280`) puts the object column inside the engine, but `AppRouter.svelte:63-66` mounts them bare.
  - **Unparking means a decision:** put the plan and epic pages into the engine (`TriagePage`), not a side prop on `ObjectPage`.
  - It comes after PLAN-136 and PLAN-200.
- `Chat` exists (#598), but no view hosts it. `markdown.ts:116,119` already writes `/plans/{id}?chat=open` and `/epics/{id}?chat=open` links that no page opens.
- `CountBadge.svelte` exists. The PLAN-194 fixtures landed (#589): use them. `chat.spec.js` is still absent.
- `WorkControlPanel.svelte:9` imports `ChatPanel` (`:1166,1184`).
- **Surface:** `AppRouter.svelte` is added for the engine route.

## Amendment 2026-11-28 (unparked: `ObjectPage` gains a side column)

On the operator's word of 2026-11-28: "3: Add the side-column and unpark", "4: find an owner" and "5 and 6: stage a plan or add to existing (preferred)". **This section binds over the body and every earlier section where they differ.** The spec now has 5 deliverables (D0 to D4).

**The decision.** The plan and epic pages stay on `ObjectPage` (PlanView `:1344`, EpicView `:724`; `AppRouter.svelte:63-66` mounts them on their own). They do not move into the column engine. Instead, **`ObjectPage` gains a side column of its own**:
- the same props as `TriagePage` and `WizardPage`: `side` snippet, `sideOpen`, `onHideSide`;
- drawn through `SideColumn.svelte`, which `WizardPage.svelte:3,146` already uses;
- used only when the page stands on its own. Inside the engine (`inColumn`) the side column stays the engine's.
- Width (`480`, or `400` where `480` would cost the content), take-the-space and the phone are computed from the template's container, never from the viewport (`navigation.adoc#side-columns`).
- The unpark condition of the header and of the 2026-11-25 and 2026-11-28 sections is met by this decision. "Engine adoption" is not needed.

**Deliverables (body D1 and D2 keep their text, with "the template" now being `ObjectPage`):**
- **D0. `ObjectPage`'s side column.**
  - Add `side`, `sideOpen` and `onHideSide` to `ObjectPage.svelte`, and `Escape` hides, as in `TriagePage.svelte:466-473`.
  - Replace the header comment's "the template has no side column of its own" (`ObjectPage.svelte`, the comment block).
  - The design, in the same pull request:
    - `navigation.adoc:280` ("Its templates … the object column has no side column of its own") names `ObjectPage` standing on its own as a third template;
    - `components.adoc:383` ("It has no side column of its own") gives the new props.
  - Done when: `ObjectPage.test.ts` asserts the side column with `sideOpen`, the hide by `onHideSide` and `Escape`, the 480/400 width from the container, and no side column `inColumn`. Each fails on a revert (evidence order: `test-first`).
- **D3. The hidden chat gives the focus back (the PLAN-166 residue, Open Defect "PLAN-166 landed").**
  - In `TriagePage.svelte:421-460`, when the side column stops taking the space and nothing was remembered (`:441-443` returns early), the focus falls to the page body.
    - Return it to the act that opened the chat, or else to the object column's head.
    - Do not take the focus from a docked editor the person is typing in (`:430` moves it to the side column's first button).
    - `ObjectPage`'s new column follows the same rule. Share the logic, or let `SideColumn` carry it, if that stays small.
  - Also from PLAN-166's landing (`landings/PLAN-166.md`):
    - the slide flag is untested;
    - the Escape move off the window listener is untested;
    - the transform-loop test and the reduced-motion test cannot fail. Make each fail on a revert.
  - Done when: `TriagePage.test.ts` and `ObjectPage.test.ts` assert the focus after hiding (with and without a remembered control), and no theft from a docked editor. Each fails on a revert (evidence order: `test-first`).
- **D4. Template residue (the PLAN-142 landing leads 1 and 6, Watch "`PLAN-142` landing leads").**
  - `GapStrip.svelte:94,113,129,149` hand-roll four `<button>` elements where `IconButton` exists. Use `IconButton` where the closed vocabulary (`components.adoc` § vocabulary; `vocabulary.test.ts`) asks for it. Where it does not, say why in the pull request.
  - `ReportsView.svelte:214,248` reads `window.innerWidth < 1100`. Measure the container, as the templates do (`pageWidth.ts`, `columnWindow.ts`), never the viewport.
  - Done when: `GapStrip.test.ts` and `ReportsView.test.ts` assert it. Each fails on a revert (evidence order: `test-first`).

**Order:**
- After PLAN-136 and PLAN-200 (both running; they share `WorkControlPanel` and `PlanView` with this plan). Re-check the overlap at emit.
- PLAN-137 (parked) docks the decision's chat in `TriagePage` and rebases onto D3.
- ADR 002 applies: no test reads a `.adoc` file. Any new key goes into the pack, and a design text section only links it.

## Amendment 2026-11-29 (UI audit folds, on the operator's word "do all 4")

From the UI audit `ui-audit-2026-11-29-001` (routing in epic.md, Decisions 2026-11-29 "UI AUDIT FILED"). Grounded by the orchestrator at `2951b25a`. **This section binds over the body where they differ.** It adds no deliverable: each item joins the deliverable named, with its own Done-when.

- **D0 + `SideColumn` on the phone (UA-011, UA-087).** When the side column takes the screen below `768px` (`SideColumn.svelte:69-79`):
  - the rest of the frame is `inert`, so it leaves the tab and screen-reader order;
  - `z-index: 60` becomes a `--layer-*` token (components.adoc#layers);
  - `inline-size: 100vw; block-size: 100vh` goes, because `inset: 0` fills the screen alone. This keeps the compose field above the phone's browser toolbar.
  - Done when: `ObjectPage.test.ts` or a `SideColumn` test asserts `inert` on the frame while the side column takes the space, and no `inert` once it is hidden. It fails on a revert (evidence order: `test-first`).
- **D4 + the Names popover closes on light dismiss (UA-008; the operator's DQ-02 decision).** The Names popover of `GapStrip.svelte:57-64,77-84` closes on a click outside it and when focus leaves it, as the menus do (components.adoc:190). It stays scripted, not `popover` (DQ-01: the target is _Baseline widely available_).
  - Done when: `GapStrip.test.ts` asserts the close on an outside pointer-down and on focus leaving, with the focus on the Names button where a keyboard closed it. It fails on a revert (evidence order: `test-first`).
- **D1 + IME-safe send in `ChatPanel` (UA-018, MAJOR).** `ChatPanel.svelte:170-172` sends on `Enter` during an IME composition. Guard `event.isComposing` (and `keyCode 229`) as `Compose.svelte` does, for as long as `ChatPanel` still hosts a chat (PLAN-193 removes it later).
  - Done when: `ChatPanel.test.ts` asserts that `Enter` with `isComposing` sends nothing, and that a plain `Enter` sends once. It fails on a revert (evidence order: `test-first`).
- **Expected Surface additions:**
  - OBSERVED: `pm-web-app/src/lib/components/ChatPanel.svelte` — present at `2951b25a` (`:170-172`)
  - OBSERVED: `pm-web-app/src/lib/components/ChatPanel.test.ts` — the existing test, or created by this plan
  - `SideColumn.svelte` and `GapStrip.svelte` are already in the surface.
- **Overlap:** the code files shared with the running PLAN-190 stay at 4. ChatPanel is shared with no running plan.

## Amendment 2026-11-29 (handle-open, on the operator's decisions)

Written before the emit, against `origin/main` `5b56c508`. Re-read each line it cites at the plan's start (verify-first): an item already fixed on `main` is dropped and named in the landing report, never re-done.

- **D0 (new, before deliverable 1): PLAN-135 L3-6 and L3-7** (`landings/PLAN-135.md`):
  - L3-6: the `openNew` race (a second open while the first is in flight).
  - L3-7: `Chat` does not follow a subject change: hosting it on the plan and epic pages makes this real (keyed by subject, `{#key}` or an explicit reset).
  - Done when: one test each fails on a revert (evidence order: `test-first`).
  - Persona: plan-marshall:persona-implementer
  - Skills: pm-dev-frontend:javascript, pm-dev-frontend:jest-testing
- PLAN-136's L3-1 is no longer this plan's: it is PLAN-202 deliverable 3 (handle-open 2026-11-29). L3-4 and L3-8 stay with this plan as named in the 2026-11-29 routing.

## Amendment 2026-11-30 (the operator's answers to the open questions)

On the operator's answers of 2026-11-30 (epic.md, Decisions 2026-11-30 "OPEN QUESTIONS 1 TO 10 ANSWERED"). **This section binds over the body where they differ.**
- **Re-read against `788039b6`:** #644 changed `ObjectPage.svelte` (a new `notice` slot), `EpicView.svelte` and `PlanView.svelte`.

## Amendment 2026-12-01 (PLAN-202's landing: this plan is where `Chat` first reaches an operator)

Written by the orchestrator from `landings/PLAN-202.md` (#658 `f1a08d42`, #662 `76782551`). **This section binds over the body where they differ.**
- **The fact.** `Chat.svelte` and its store (`createChatStore`, `chat/store.ts`) are mounted only by the dev fixture (`lib/dev/ChatFixture.svelte:5`, an inert store). The chat an operator sees is `ChatPanel` (`WorkControlPanel`, `EpicView`, `StartView`, `DecisionView`), with no Not-sent turn, no stored draft and no Try again. PLAN-202's three deliverables (send once across a reload and a chat change, Try again on a lost reply, every failed act named) are therefore unreachable until a view hosts `Chat`. This plan hosts it on the plan and epic pages.
- **The owed browser check moves here.** PLAN-202 D2's browser Done-when was not met, because the surface was not hosted. After this plan hosts `Chat`, the e2e of Deliverable 2 and the Playwright MCP check also cover:
  - a failed send (the mock's `POST /mock/inject`, `ChatRegistry.java:751-793`) leaves the turn Not sent; after a reload the same turn shows Not sent with Try again, and Try again delivers it once;
  - Try again on a lost reply asks again and adds one operator turn;
  - a failed accept, reject, stop or end shows its own failure line, with `hasOlder` false and true;
  - de and en, dark and light, 1440 × 900 and 390 × 844.
- **Two defects to meet on the way** (`landings/PLAN-202.md`, L3-1 and L3-3): `openNew` clears the stored draft and id before the snapshot (`store.ts:1242-1246`, `:426-431`), so a Not-sent turn does not survive New chat or a reload after it; a failed act's line stays after a stream event settles the proposal (`store.ts:664-687`). Fix them here only if the browser check shows them; otherwise they stay Open Defects.
- **Other places.** PLAN-137 (parked) hosts `Chat` on the start and decision pages and carries the same owed check when it runs.

## Hand-Off Command

Lane: `runbook`.

```text
/plan-marshall-runbook-lane plan=.plan/orchestrator/ui-improvements/plans/PLAN-192-web-chat-on-plan-and-epic-pages.md
```

## Write-Boundary

The session implementing this spec touches only its own repository source, tests and design documents. It creates and edits NO file under
`.plan/orchestrator/` other than its own `inbox/{sender}-{seq}` message. The orchestrator owns every other ledger write. The session reports
its outcome through its PR and its inbox message (`persona-plan-orchestrator/standards/orchestration-model.md` § Ledger Write-Boundary).
