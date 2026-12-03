# Landing Analysis: PLAN-192 — The Chat on the Plan and Epic Pages

epic: ui-improvements
workstream: WS-07
pr: #700 (merge commit `44afd776`)

> Landing record for PLAN-192 `web-chat-on-plan-and-epic-pages`, a runbook-lane plan (sender `rb-192-web-chat-on-plan-and-epic-pages`, message `…-001.md`, created 2026-12-03T18:56:42Z, harness `opencode`, model `deepseek-v4.1-flash/high`, executor `0.1.2235`). Written after the message was checked against git and the merged tree (the message is a lead, never a fact). A level-3 read-only leaf read the diff in three layers; the orchestrator re-read the contested point (the phone inert trigger) in the merged tree and it holds.
> **The headline: the lane reports `deliverables_done=0` of 6 and `self-review:budget-exhausted`, and both are bookkeeping, not missing behaviour: every deliverable asks for `test-first`, the base-sha recipe tree failed (`executor_in_worktree: absent`), so no failing-run artefact exists and the lane grades each Done-when "not evidenced"; the report itself records two self-review rounds (14 and 12 findings), 7 CodeRabbit threads fixed in `ebe033b9` and 0 unresolved threads. The behaviour of all six deliverables is in the merged tree and tested. One real defect: the phone shell goes inert on routes that host no chat (L3-1).**

## Deliverable Fidelity vs Spec

| Deliverable | Behaviour | Evidence order | Evidence |
|-------------|-----------|----------------|----------|
| D0a — `ObjectPage` side column, plan and epic chat acts | met | test-first not evidenced (no failing run) | `ObjectPage.svelte` `side`/`sideOpen`/`onHideSide`; `SideColumn` only when not `inColumn`/`compact`; 480/400 width and take-space from `windowFor` on the measured container; Escape hides; PlanView and EpicView own the store (`chat/registry.ts`), `chat=open` opens it, hide replaces the address, `CountBadge` on the act; 15 new `ObjectPage.test.ts` cases (widths, phone inert, 1440 cap, `inColumn`/`compact`, focus) |
| D0b — `openNew` race, `Chat` subject change | met | not evidenced | `store.ts` `openingNew` reuses the open in flight; `Chat.svelte` swaps and reconnects on a subject-key change; one test each |
| D1 — view tests, IME-safe send | met | not evidenced | `PlanView.test.ts`, `EpicView.test.ts` (`sideOpen`, hide by replace with history length unchanged, kept draft, badge); `ChatPanel.svelte` `isConfirmingEnter` with a test (plain Enter versus `isComposing`) |
| D2 — e2e and browser check | e2e met; the browser check cannot be checked from the tree | e2e test-first not evidenced; browser order `none` | `chat.spec.js`, 8 tests, no timer waits, viewports 1440/1024/390, German, dark, collapsed rail; the PNGs sit under `.plan/temp`; the cut-request, the offline drop and the `hasOlder` true leg are honestly reported as not evidenced |
| D3 — focus return | met for the new behaviour, partly for the PLAN-166 bullets | not evidenced | `TriagePage` focuses the object head when nothing was remembered and keeps a docked editor's focus; `ObjectPage` follows; the slide flag, the Escape move, the transform loop and reduced motion were not rewritten ("pre-existing tests already assert"), "fails on a revert" unproven |
| D4 — template residue | met | not evidenced | `GapStrip` two icon-only controls on `IconButton` (baseline 4 to 2); the Names popover closes on an outside pointer-down and on focus leaving; `ReportsView` measures its container; tests for each |

The UA-011/UA-087 phone items are done too (`z-index: var(--layer-menu)`, `inline-size: auto`/`inset: 0` replacing `100vw`/`100vh`, `AppShell` makes the rail and bars inert).

## Three-Layer Analysis

### Layer 1 — Specified
Behaviour 6 of 6, evidence order missing everywhere; the lane's 0/6 stays as its own record and is overridden here to "evidence gap, behaviour met".

### Layer 2 — Implemented
- Files match the Expected Surface; extras: `AppShell.svelte` and its test, `chat/registry.ts`, `ChatTranscript.svelte` (scrollKey), `ActionBar`/`ActMenu`/`IconButton`, the two `control.*.properties` packs, the design docs. `AppRouter.svelte` was not needed; `WorkControlPanel.test.ts` is in the surface and unchanged (`onChat`/`chatCount` covered through the view tests only).
- Nothing weakened: one test removed (the source-reading "carries no … side column of its own" in `ObjectPage.test.ts`, its contradicting design text replaced); the vocabulary baseline shrank; no skip, `NOSONAR` or `eslint-disable` added.
- Web rules: no `innerHTML`, `outerHTML`, `{@html}`, `waitForTimeout` or `setTimeout` in the diff; the `AppShell` query is `(max-width: 767px)`. Nit: `ObjectPage` is still legacy mode and the new code adds `afterUpdate` and `$:`; `modern-web-guidance` is claimed with searches named but no guide ids as the spec required.
- **PLAN-211's `max-width: 768px` guard stays green**: #700 adds no `768px`; `ChatPanel.svelte:320` still carries one (with 9 other sites), so that site is PLAN-211's own.
- The merge commit ends `Co-authored-by: plan-marshall <noreply@cuioss.de>` (plus the author, from GitHub); no generator footer.

### Layer 3 — Correct
- L3-1 (MAJOR; re-read): `AppShell.svelte:54` makes the nav rail, top bar and bottom bar inert when `phone && $runtimeStore.chatOpen`, and that flag is the address's global `?chat=open`, not "a hosted chat takes the screen". Routes that write `chat=open` without hosting a side chat: `/decisions/…?chat=open` and `/entries/…?chat=open` (`PlanView.svelte:466,474`, kept with a local `chatOpen`) and the task route (`ObjectPage inColumn`). On a phone-width screen all shell navigation stays inert with no chat to dismiss; only the browser's back works. `AppShell.test.ts` tests the flag, not a hosted chat. Fix: key the inert on the host (the `SideColumn` actually taken), not the address. Runtime not verified.
- L3-2 (minor): ended plans: `PlanView` passes `sideOpen={chatOpen}` regardless of `ended`; `CompletionReportView.svelte:359` opens `plan … chat:true` ("chat_ended"), which used to be a no-op and now docks the live `Chat` store, not the ended follow-up card; the ended act still calls `openChat()`, so with `?chat=open` on an ended plan both are possible. Unverified at runtime.
- L3-3 (minor): `EpicView` runs the store and connect effects whenever `chatOpen` is true, even with `listColumn`, where no side column is drawn and `onChat` is null: a hidden store connects.
- L3-4 (minor): no test that the live `ChatPanel` is absent beside the side `Chat` on the plan page (the epic compact-head case is tested). L3-5 (minor): `isConfirmingEnter` also excludes `Shift+Enter`, a small unstated change. L3-6 (nit): the unnamed `<aside>` in `SideColumn` is inherited (`Chat` names inside).
- Checked and fine: switching plan or epic (effect 4 and `releaseChatStoreByKey` release the old store, `onDestroy` on unmount); the Overview's headless `WorkControlPanel` passes no `onChat` and keeps `ChatPanel`; focus (into the chat, back to the remembered control, then the head; a docked editor is not stolen from; the first load is not moved); phone `inset: 0` fills the screen with the page behind `inert` plus `display: none`; no duplicate chats on the plan page (`chatOpen && (ended || onChat === null)`).

### Conformance to the Project's Own Rules
- `guard: none` on this harness; skills by artefact only. The base-sha recipe tree failed (`executor_in_worktree: absent`), the same cause as PLAN-216's missing red runs: a framework defect, now two lanes.

## Declaration Currency

- Staged or parked specs naming PLAN-192 as running or staged, or saying it will do what it did (each re-grounds at its emit): PLAN-137, 193, 207, 209, 217, 221, 226, 65, 72, 73, 74 (landing note added; the running 204 is left to its lane).
- PLAN-137 and PLAN-193 may unpark (their gate "after 192 merges" holds); the `chat=open` reader and per-subject store pattern is done. PLAN-207: `WorkControlPanel` chat block `:1166-1200` moved. PLAN-73: the model-written text guard is live now (`Chat` is mounted on the plan and epic pages).
- PLAN-211 (running; lines 19, 23, 79, 151) says 192 "moves `ChatPanel` to 767px and owns its container rule": false, 192 left `ChatPanel`'s CSS alone; the site is PLAN-211's own and its overlap warning can go. Not edited (running).

## Metrics and Anomalies

- `sonar_open_new_issues=0`, quality gate ok; `total_tokens` `unknown`; the CodeRabbit release-notes block sits in the merge commit (noise).

## Routing and Merge Behavior

Merged through the queue as #700 at `44afd776`, after #699.

## Reconciliation Actions

- [x] queue `PLAN-192` → shipped, row stamped (`pr` 700, `landing`, `plan_marshall_plan_id`)
- [x] Open Defects in `epic.md`: L3-1 to L3-6, the grade override, the open items below
- [x] inbox message archived, then `archive-plan`

## Follow-Ups

Operator's word needed (nothing staged): a small web plan for the phone inert trigger (L3-1, with a test on a route that has no hosted chat), the ended-plan `?chat=open` behaviour (L3-2) and a view test that `ChatPanel` is absent beside the side `Chat`; unpark PLAN-137 and PLAN-193; open items: the task route has no side chat, `Chat` has no End act, the `hasOlder` leg is unevidenced.
