# PLAN-4: The live/connection badge goes from the top bar

epic: ui-improvements-2
workstream: WS-03

> Staged plan spec, one shippable unit. Staged 2026-12-13 on the operator's word ("the live / connection badge has no real benefit: remove").
> This spec is SELF-SUFFICIENT. **It adds no dependency.** It is small (one component, its test and its mentions): one lane run.

## Objective

The top bar of the web app carries a `● Live` badge (`LiveIndicator`, UX-P-12) that shows the state of the event stream in one line and, once the
stream gives up, `Offline` with `Try again`. The operator reads it as noise: a person who is connected learns nothing from it. Remove the badge
from the top bar, with its component, its test, its design text and its strings, and make sure the one thing it also did — the way back after the
stream gave up — has a stated, tested replacement that is not a permanent badge.

## Deliverables

1. **The badge is removed**
   - What: delete `pm-web-app/src/lib/shell/LiveIndicator.svelte` and `LiveIndicator.test.ts`; remove the import and the `<LiveIndicator />` of
     `TopBar.svelte` (`:11`, `:162`) and every `live-indicator` assertion of `TopBar.test.ts`, `routes/layout.test.ts` and `api/streamState.test.ts`
     that only existed for the badge; remove the three e2e blocks of `pm-web-e2e/tests/chrome.spec.js` (`:589`, `:603`, `:628`) and the
     `live-indicator` entry of the onboarding frame list (`onboarding.spec.js:61`), and the mock helper's part that only served them
     (`helpers/mockRuntime.js`). Delete the strings `web.frame.live.connected`, `.connecting` and `.reconnecting` from
     `pm-api/src/main/resources/messages/common.en.properties` and `common.de.properties` (`:299-303` in `en`); `web.frame.live.offline` and
     `.retry` stay while `Chat.svelte:659-661` uses them (rename them to `web.chat.offline` and `web.chat.retry` if the catalogue's naming rule
     asks for it, and say so in the landing report).
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:jest-testing
   - Done when: `git grep -n "LiveIndicator\|live-indicator\|live-retry" -- pm-web-app pm-web-e2e` is empty; `git grep -n "web.frame.live.\(connected\|connecting\|reconnecting\)" -- pm-api pm-web-app` is empty; the catalogue test and the vocabulary lint pass (evidence order: `none`).
2. **The way back after the stream gave up is stated, and it is not a permanent badge**
   - What: the badge's `Offline` + `Try again` was the only visible route back when the event stream stopped retrying (`runtime.ts:1010`
     `retryEventStream`, state `offline` at `:996`). Decide it in the spec of the design and build it: **decided by the operator 2026-12-14 (the default, confirmed): nothing is drawn while the stream is connected, connecting or reconnecting; only when the stream has given up, the
     page shows the existing offline notice of the app (the component the error pages use, no new component) with `Try again`, standing at the top of the content area (never in the top bar), gone again by
     itself on a connected stream.** The permanent `● Live` dot and its text are not kept anywhere. Record the decision in
     `doc/design/web-app/README.adoc` where the top bar is described (`:160`, anchor `<<live-state>>`: the sentence "the live indicator" goes, the
     anchor is re-pointed or removed with every link to it) and in `onboarding.adoc:41` ("no live indicator" stays true by absence: reword it so it
     does not name a thing that no longer exists).
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:jest-testing
   - Done when: a unit test asserts no element with role `status` named live in the top bar for each of the four stream states, and that the offline state shows the notice with `Try again` that calls `retryEventStream`; one e2e step drives the stream to `offline` and back (evidence order: `test-first`); `doc/design/web-app/README.adoc` names no live indicator (evidence order: `none`).
3. **Browser check**
   - What: the top bar at 1440, 1024 and 390 px, `en` and `de`, light and dark, with the stream connected, and with the mock stopped (offline notice): the
     bar keeps its search button and the machine chip in place with no gap where the badge was.
   - Persona: plan-marshall:persona-integration-tester
   - Skills: pm-dev-frontend:javascript
   - Done when: the landing report lists the six views checked and what was seen (evidence order: `none`).

## Standing Constraints

- **Svelte standards (the operator, 2026-11-29).** Before the first change to a `.svelte` file or a Svelte module, load the skill `svelte-core-bestpractices` and apply it beside `pm-dev-frontend`. It is a global skill without a bundle, deliberately NOT on the `Skills:` lines (the lane would stop with `named_skill_not_found`). A harness that cannot load it is a blocker reported to the operator. Where it and this repository disagree, the repository wins. The landing report states `skills added: svelte-core-bestpractices, modern-web-guidance, reason: operator standing rule 2026-11-29`.
- **Modern Web Guidance (the operator, 2026-11-29).** Before the first change to HTML, CSS or client-side code of `pm-web-app`, also load the global skill `modern-web-guidance` (`pm-web-app/doc/developer/modern-web-guidance.adoc`); use only its `search` and `retrieve`, with `DISABLE_TELEMETRY=1`; never `legacy-scan`, `set-allow-volatile-features` or `set-allow-origin-trials`, never commit a `.mwgrc`. Adapt a guide to Svelte, never paste it, never let it add a dependency. Name the guides applied in the landing report.
- Build and test through Maven only: the module builds, `PM_MOCK_WEB_PORT=21930 PM_WEB_PORT=21931 ./mvnw -pl pm-web-e2e verify -Pe2e -am`, the full `./mvnw verify` and `./mvnw verify -Ppre-commit` at the head. Ports: mock web `21930`, app `21931`.
- **No new dependency or plugin.** Java 25, no generic `Exception`/`RuntimeException` caught or thrown in production code, JUnit 5 only, input test data from `Generators` with `@EnableGeneratorController`, contract values literal. No `{@html}` with model or engine text, no timer wait in a test. Pre-1.0: no shim, no deprecation cycle.
- ZERO Sonar findings on the new code of the pull request; state `sonar_open_new_issues=N` in the landing message (`unknown` for a failed read, never `0`). No `NOSONAR`; a dismissal only on the operator's selection.
- The merge rule (`CLAUDE.md`, Git Workflow): the run merges its own pull request once every review thread has a reply and is resolved, every review-body item is answered, some head has had one CodeRabbit review, the build and Sonar are green. The pull request body states thread count, resolved count and review-body items from `ci pr comments`. Commits end with `Co-Authored-By: plan-marshall <noreply@cuioss.de>`; no generator footer.
- Write-set discipline: the main checkout is never edited; work only in the session's own worktree and branch. Other plans run at the same time: never stop or reuse a process this worktree did not start.

## Claim Labels

- OBSERVED: `LiveIndicator.svelte` renders from `$runtimeStore.streamState` and shows `Live`, `Connecting…`, `Reconnecting…` or `Offline` + `Try again` (`retryEventStream`); it is imported once, by `TopBar.svelte:11` and rendered at `:162` — read at `1d1e0295`
- OBSERVED: `web.frame.live.offline` and `web.frame.live.retry` are also used by `Chat.svelte:659-661` — read at `1d1e0295`
- OBSERVED: the design names the indicator at `doc/design/web-app/README.adoc:160` (anchor `<<live-state>>`) and by absence at `onboarding.adoc:41` — read at `1d1e0295`
- HYPOTHESIS: no other view reads `runtimeStore.streamState` for display — confirm or refute with `git grep -n "streamState" -- pm-web-app/src` (only `stores/runtime.ts`, tests and `chat/store.ts` were seen) (verify-at-outline)
- HYPOTHESIS: the "existing offline notice of the app" in Deliverable 2 is a component the error pages already use (`ErrorState.svelte` or `FormStatus.svelte`) — confirm in `pm-web-app/src/lib/components/ErrorState.svelte` (verify-at-outline); if neither fits, stop and report to the operator rather than drawing a new component
- Verify-first clause: before Deliverable 2, re-read `runtime.ts:877-1021`: if the stream retries without limit, the "gave up" state does not exist and Deliverable 2 reduces to a test that says so.

## Expected Surface

- OBSERVED: `pm-web-app/src/lib/shell/LiveIndicator.svelte`
- OBSERVED: `pm-web-app/src/lib/shell/LiveIndicator.test.ts`
- OBSERVED: `pm-web-app/src/lib/shell/TopBar.svelte`
- OBSERVED: `pm-web-app/src/lib/shell/TopBar.test.ts`
- OBSERVED: `pm-web-app/src/lib/stores/runtime.ts`
- OBSERVED: `pm-web-app/src/lib/api/streamState.test.ts`
- OBSERVED: `pm-web-app/src/routes/layout.test.ts`
- OBSERVED: `pm-web-app/src/lib/components/Chat.svelte`
- OBSERVED: `pm-web-e2e/tests/chrome.spec.js`
- OBSERVED: `pm-web-e2e/tests/onboarding.spec.js`
- OBSERVED: `pm-web-e2e/tests/helpers/mockRuntime.js`
- OBSERVED: `pm-api/src/main/resources/messages/common.en.properties`
- OBSERVED: `pm-api/src/main/resources/messages/common.de.properties`
- OBSERVED: `doc/design/web-app/README.adoc`
- OBSERVED: `doc/design/web-app/onboarding.adoc`

## Dependencies and Sequencing

- Depends on: none
- Overlaps with: PLAN-2 (`doc/design/web-app/README.adoc`, both edit it in different sections: this plan the top-bar sentence, PLAN-2 a link row; two hunks, no shared code file), PLAN-5 (`doc/design/web-app/README.adoc`, the same)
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
