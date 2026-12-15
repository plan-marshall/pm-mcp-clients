# PLAN-4: The live/connection badge goes from the top bar

epic: ui-improvements-2
workstream: WS-03

> Staged plan spec, one shippable unit. Staged 2026-12-13 on the operator's word ("the live / connection badge has no real benefit: remove").
> This spec is SELF-SUFFICIENT. **It adds no dependency.** It is small (one component, its test and its mentions): one lane run.

## Objective

The top bar of the web app carries a `● Live` badge (`LiveIndicator`, UX-P-12) that shows the state of the event stream in one line and, once the
stream gives up, `Offline` with `Try again`. The operator reads it as noise: a person who is connected learns nothing from it. Remove the badge
from the top bar, with its component, its test, its design text and its strings, and make sure the one thing it also did — the way back after the
stream gave up — has a stated, tested replacement that is not a permanent badge: the app's existing `ErrorState` as an offline notice at the top of the content area, shown only while the stream has given up (a compact variant of it, through an existing prop, only if the browser check finds it too heavy).

## Deliverables

1. **The badge is removed**
   - What: delete `pm-web-app/src/lib/shell/LiveIndicator.svelte` and `LiveIndicator.test.ts`; remove the import and the `<LiveIndicator />` of
     `TopBar.svelte` (`:11`, `:162`) and every `live-indicator` assertion of `TopBar.test.ts`, `routes/layout.test.ts` and `api/streamState.test.ts`
     that only existed for the badge; remove the three e2e blocks of `pm-web-e2e/tests/chrome.spec.js` (`:589`, `:603`, `:628`) and the
     `live-indicator` entry of the onboarding frame list (`onboarding.spec.js:61`), and the mock helper's part that only served them
     (`helpers/mockRuntime.js`; `stopMockRuntime`, `startMockRuntime` and `ensureMockRuntime` stay, `error-pattern.spec.js:102` uses them for the unreachable-page test). Delete the strings `web.frame.live.connected`, `.connecting` and `.reconnecting` from
     `pm-api/src/main/resources/messages/common.en.properties` and `common.de.properties` (`:299-303` in `en`); `web.frame.live.offline` and
     `.retry` are renamed to `web.stream.offline` and `web.stream.retry` (the operator, 2026-12-14: "frame.live" would name a thing that no longer
     exists; no catalogue rule asks it, `catalogue.test.ts` has no prefix rule): the chat's offline row (`Chat.svelte:657-664`) and the offline notice
     of Deliverable 2 share them.
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:jest-testing
   - Done when: `git grep -n "LiveIndicator\|live-indicator\|live-retry" -- pm-web-app pm-web-e2e` is empty; `git grep -n "web.frame.live" -- pm-api pm-web-app` is empty (the two kept keys renamed to `web.stream.*`); the catalogue test and the vocabulary lint pass (evidence order: `none`).
2. **The way back after the stream gave up is stated, and it is not a permanent badge**
   - What: the badge's `Offline` + `Try again` was the only visible route back when the event stream stopped retrying (`runtime.ts:1010`
     `retryEventStream`, state `offline` at `:996`). Decide it in the spec of the design and build it: **decided by the operator 2026-12-14 (the default, confirmed): nothing is drawn while the stream is connected, connecting or reconnecting; only when the stream has given up, the
     page shows the existing offline notice of the app (the component the error pages use, no new component) with `Try again`, standing at the top of the content area (never in the top bar), gone again by
     itself on a connected stream.** **Placed by the operator 2026-12-14 (no offline notice component exists):** the notice is `ErrorState`
     (`actionLabel` = `$t('web.stream.retry')`, `onAct` = `retryEventStream`) in the shell's notices slot (`AppShell.svelte:75-77` renders the `notices` snippet above
     `<main class="app-body">`; the only filler is `routes/+layout.svelte:315`, which today holds the draining banner, so the change is made THERE, beside it), shown while
     `$runtimeStore.streamState === 'offline'`. **Corrected by the orchestrator's check of the grilling (`4c126e10`): `ErrorState` takes no sentence prop; it draws a title, a fix and a folded cause from an error CODE through `displayError` (`ErrorState.svelte:19-55`, `display/index.ts:148-170`), and `actionLabel` is the rendered text. So the notice passes a code whose texts say what happened: the existing client code `network_offline` (`common.error.network_offline.*`) if its three texts fit a stream that gave up, otherwise a new `common.error.stream_offline.{title,cause,fix}` in `en` and `de`; the kept keys `web.stream.offline` (one word, "Offline") and `web.stream.retry` ("Try again") are then the badge-free word and the act label, never a sentence. A new catalogue entry is no new component. Whether the block, an `alert` with a mark and a folded cause, is too heavy as a line at the top of every page is read in the browser check (Deliverable 3). **The notice stays an `ErrorState`, no new component. If the browser check shows it too heavy, use a compact variant through an existing `ErrorState` prop if one exists; if none exists, stop and report to the operator.** The stream gives up after
     `STREAM_RETRY_LIMIT` (10) tries (`client.ts:5233-5234`), so the state exists. A runtime that is unreachable is a different state: `UnreachableView`
     covers the page then (`routes/+layout.svelte:372-376`) and this notice is not drawn beside it. **Decided by the operator 2026-12-15 (how the offline state is driven in the e2e and the browser check):** stopping the whole mock shows `UnreachableView`, not `streamState === 'offline'`, and the notice must not be drawn beside that, so the e2e step and the browser check drive the stream offline through a NEW mock hook that drops only the event stream while the HTTP API keeps answering. The hook is added to the mock runtime (a control route beside `/mock/state`, `/mock/goto/` and `/mock/broadcast` in `MockRuntimeEngine.handleControlRequest`, `pm-mock-runtime/src/main/java/de/planmarshall/mock/runtime/MockRuntimeEngine.java`, with a test in `MockRuntimeEngineTest.java`) and to the e2e helper `pm-web-e2e/tests/helpers/mockRuntime.js` (a function that calls it); the hook ends the open event streams and refuses new ones until it is released, and the HTTP routes are untouched. Stopping the whole mock stays covered by the existing unreachable-page test (`error-pattern.spec.js:102`). The permanent `● Live` dot and its text are not kept anywhere. Record the decision in
     `doc/design/web-app/README.adoc` where the top bar is described (`:160`, anchor `<<live-state>>`: the sentence "the live indicator" goes, the
     anchor is re-pointed or removed with every link to it) and in `onboarding.adoc:41` ("no live indicator" stays true by absence: reword it so it
     does not name a thing that no longer exists).
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:jest-testing, pm-dev-java:java-core, pm-dev-java:junit-core
   - Done when: a unit test asserts no element with role `status` named live in the top bar for each of the four stream states, and that the offline state shows the `ErrorState` notice in the shell's notices slot (a `layout.test.ts` case on `+layout.svelte`) with `Try again` that calls `retryEventStream`, and no notice in the other three states, and that when the runtime is unreachable (`isOffline`, `UnreachableView`) the notice is not drawn beside it (`runtime.ts:994-996` also writes `offline` on a failed initialisation); one e2e step drives the stream offline through the new stream-only mock hook (not by stopping the whole mock), sees the notice, releases the hook, clicks `Try again` and sees the notice vanish, and a mock test covers the hook (the HTTP API answers while the stream is dropped); the existing unreachable-page test still shows `UnreachableView` and no notice when the whole mock is stopped (evidence order: `test-first`); `doc/design/web-app/README.adoc` names no live indicator (evidence order: `none`).
3. **Browser check**
   - What: the top bar at 1440, 1024 and 390 px, `en` and `de`, light and dark (twelve views), with the stream connected, and with the stream dropped through the new stream-only mock hook, the HTTP API still answering (offline notice; twelve more; stopping the whole mock shows `UnreachableView` and is not this state): the
     bar keeps its search button and the machine chip in place with no gap where the badge was. The check also judges the weight of the offline notice at the top of the content area: if it is too heavy, a compact variant through an existing `ErrorState` prop is used; if no such prop exists, stop and report to the operator.
   - Persona: plan-marshall:persona-integration-tester
   - Skills: pm-dev-frontend:javascript
   - Done when: the landing report lists the views checked (the matrix above: three widths, two languages, two themes, each with the stream connected and with the offline notice) and what was seen, and states whether the notice was kept as is or a compact variant was used (evidence order: `none`).

## Standing Constraints

- **Svelte standards (the operator, 2026-11-29).** Before the first change to a `.svelte` file or a Svelte module, load the skill `svelte-core-bestpractices` and apply it beside `pm-dev-frontend`. It is a global skill without a bundle, deliberately NOT on the `Skills:` lines (the lane would stop with `named_skill_not_found`). A harness that cannot load it is a blocker reported to the operator. Where it and this repository disagree, the repository wins. The landing report states `skills added: svelte-core-bestpractices, modern-web-guidance, reason: operator standing rule 2026-11-29`.
- **Modern Web Guidance (the operator, 2026-11-29).** Before the first change to HTML, CSS or client-side code of `pm-web-app`, also load the global skill `modern-web-guidance` (`pm-web-app/doc/developer/modern-web-guidance.adoc`); use only its `search` and `retrieve`, with `DISABLE_TELEMETRY=1`; never `legacy-scan`, `set-allow-volatile-features` or `set-allow-origin-trials`, never commit a `.mwgrc`. Adapt a guide to Svelte, never paste it, never let it add a dependency. Name the guides applied in the landing report.
- Build and test through Maven only: the module builds, `PM_MOCK_WEB_PORT=20040 PM_WEB_PORT=20041 ./mvnw -pl pm-web-e2e verify -Pe2e -am`, the full `./mvnw verify` and `./mvnw verify -Ppre-commit` at the head. Ports: mock web `20040`, app `20041` (`AGENTS.md`: `20000 + 10 × NN`; the operator, 2026-12-14: no two plans share a pair).
- **No new dependency or plugin.** Java 25, no generic `Exception`/`RuntimeException` caught or thrown in production code, JUnit 5 only, input test data from `Generators` with `@EnableGeneratorController`, contract values literal. No `{@html}` with model or engine text, no timer wait in a test. Pre-1.0: no shim, no deprecation cycle.
- ZERO Sonar findings on the new code of the pull request; state `sonar_open_new_issues=N` in the landing message (`unknown` for a failed read, never `0`). No `NOSONAR`; a dismissal only on the operator's selection.
- The merge rule (`CLAUDE.md`, Git Workflow): the run merges its own pull request once every review thread has a reply and is resolved, every review-body item is answered, some head has had one CodeRabbit review, the build and Sonar are green. The pull request body states thread count, resolved count and review-body items from `ci pr comments`. Commits end with `Co-Authored-By: plan-marshall <noreply@cuioss.de>`; no generator footer.
- Write-set discipline: the main checkout is never edited; work only in the session's own worktree and branch. Other plans run at the same time: never stop or reuse a process this worktree did not start.

## Claim Labels

- OBSERVED: `LiveIndicator.svelte` renders from `$runtimeStore.streamState` and shows `Live`, `Connecting…`, `Reconnecting…` or `Offline` + `Try again` (`retryEventStream`); it is imported once, by `TopBar.svelte:11` and rendered at `:162` — read at `1d1e0295`
- OBSERVED: `web.frame.live.offline` and `web.frame.live.retry` are also used by `Chat.svelte:659-661` — read at `1d1e0295`
- OBSERVED: the design names the indicator at `doc/design/web-app/README.adoc:160` (anchor `<<live-state>>`) and by absence at `onboarding.adoc:41` — read at `1d1e0295`
- HYPOTHESIS: no other view reads `runtimeStore.streamState` for display — confirm or refute with `git grep -n "streamState" -- pm-web-app/src` (only `stores/runtime.ts`, tests and `chat/store.ts` were seen) (verify-at-outline)
- OBSERVED (read at `4c126e10`, 2026-12-14): no offline notice component exists; `ErrorState.svelte` has a generic act (`actionLabel` `:21`, `onAct` `:23`, `busy` `:25`), `FormStatus.svelte` is a result line only; `AppShell.svelte:75-78` renders the notices above `<main class="app-body">`; the stream reports `offline` after `STREAM_RETRY_LIMIT = 10` (`client.ts:5093-5097`, `:5233-5234`); `Chat.svelte:657-664` reads the chat store's own `streamState` (`chat/store.ts:1231-1232`), not the runtime store's
- Verify-first clause: before Deliverable 2, re-read `runtime.ts:1010-1025` (`retryEventStream`) and `AppShell.svelte`'s notices slot at HEAD.

## Expected Surface

- OBSERVED: `pm-web-app/src/lib/shell/LiveIndicator.svelte`
- OBSERVED: `pm-web-app/src/lib/shell/LiveIndicator.test.ts`
- OBSERVED: `pm-web-app/src/lib/shell/TopBar.svelte`
- OBSERVED: `pm-web-app/src/lib/shell/TopBar.test.ts`
- OBSERVED: `pm-web-app/src/lib/stores/runtime.ts`
- OBSERVED: `pm-web-app/src/lib/api/streamState.test.ts`
- OBSERVED: `pm-web-app/src/routes/layout.test.ts`
- OBSERVED: `pm-web-app/src/lib/components/Chat.svelte`
- OBSERVED: `pm-web-app/src/lib/shell/AppShell.svelte`
- OBSERVED: `pm-web-app/src/routes/+layout.svelte`
- OBSERVED: `pm-web-e2e/tests/chrome.spec.js`
- OBSERVED: `pm-web-e2e/tests/onboarding.spec.js`
- OBSERVED: `pm-web-e2e/tests/helpers/mockRuntime.js` (also gains the helper that calls the stream-only hook)
- OBSERVED: `pm-mock-runtime/src/main/java/de/planmarshall/mock/runtime/MockRuntimeEngine.java` (the new stream-only hook beside the `/mock/` control routes, `handleControlRequest`)
- OBSERVED: `pm-mock-runtime/src/test/java/de/planmarshall/mock/runtime/MockRuntimeEngineTest.java` (the hook's test)
- OBSERVED: `pm-web-e2e/tests/error-pattern.spec.js` (the unreachable-page test that stays; read only, listed so the plan keeps it green)
- OBSERVED: `pm-api/src/main/resources/messages/common.en.properties`
- OBSERVED: `pm-api/src/main/resources/messages/common.de.properties`
- OBSERVED: `doc/design/web-app/README.adoc`
- OBSERVED: `doc/design/web-app/onboarding.adoc`

## Dependencies and Sequencing

- Depends on: none
- Overlaps with: PLAN-2 (`doc/design/web-app/README.adoc`, both edit it in different sections: this plan the top-bar sentence, PLAN-2 a link row; `TopBar.svelte` and `AppShell.svelte`: this plan the badge and the notices slot, PLAN-2 the skip link; PLAN-2 runs after this plan), PLAN-5 (`doc/design/web-app/README.adoc`, the same)
- Order (the operator, 2026-12-15): first wave of the web plans, beside PLAN-5 and PLAN-16; PLAN-2 runs after this plan. PLAN-3 is parked and outside the order.
- Adjacent to: the offline line inside `Chat` (`Chat.svelte:657`) stays as it is.

## Hand-Off Command

```text
/plan-marshall-runbook-lane plan=.plan/orchestrator/ui-improvements-2/plans/PLAN-4-remove-live-indicator.md
```

## Write-Boundary

The plan implementing this spec touches only its own repository source and tests. It creates and edits NO file under `.plan/orchestrator/` other than
its own `inbox/{sender}-{seq}` message — the orchestrator owns every other ledger write — and reports its outcome through its PR and its inbox
message. The inbox exception's qualifiers and the sole sanctioned write mechanism are stated in
`persona-plan-orchestrator/standards/orchestration-model.md` § Ledger Write-Boundary.
