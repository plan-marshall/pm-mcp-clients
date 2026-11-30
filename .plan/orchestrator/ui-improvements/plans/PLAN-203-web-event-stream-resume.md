# PLAN-203: Web Event Stream Resumes After a Drop, Opens Once and Keeps What It Read (UI audit UA-043, UA-044, UA-045, UA-046, UA-047 attention, UA-048, UA-050)

epic: ui-improvements
workstream: WS-02

> Staged plan spec, one shippable unit of work, for the `runbook` lane. Staged 2026-11-29 on the operator's word ("do all 4"), from the UI audit `ui-audit-2026-11-29-001`: UA-043 (MAJOR), UA-044, UA-045, UA-046, the attention part of UA-047, UA-048 and UA-050 (MINOR). Routed as N5 `web-event-stream-resume` in the epic's decision "UI AUDIT FILED". Grounded by the orchestrator at `origin/main` `2951b25a`. `pm-web-app` and `pm-mock-runtime` are unchanged since `1bda9a3a`, the tree the audit read, and every line below was read again at `2951b25a`.
> This spec is SELF-SUFFICIENT. **It adds no dependency.** Line numbers are at `2951b25a`.

## Objective

The specification says the web app "reconnects with `Last-Event-ID`" (`doc/specification/cli-and-security/03-web-app.adoc:18`), and the event catalogue says a `reset` means "the client reads the scope's resources again" (`doc/specification/runtime-model/06-event-catalogue.adoc:25`). The app does neither:
- **UA-043 (MAJOR):**
  - The SSE reader drops `id:` (`pm-web-app/src/lib/api/client.ts:5200-5214`) and the connect sends no `Last-Event-ID` (`:5117-5123`).
  - On a reconnect the runtime store only re-primes the decision announcer (`pm-web-app/src/lib/stores/runtime.ts:809-817`), and it has no `reset` case (`:1557-1582`).
  - So after a drop in which a decision opens or a report arrives, the counts and the attention list stay stale until the next event or a reload.
- **UA-044:** the counts move by ±1 per event (`runtime.ts:1023-1038, 1248-1271`). `decision.answered` and `decision.closed` both decrement (`:1350`), and a repeated `report.read` decrements again. Nothing corrects the count.
- **UA-045:** _Try again_ (`runtime.ts:943-949`) calls `initRuntime()` past the `retryInFlight` guard (`:329-337`).
  - `initRuntime` calls `subscribeToEvents()` (`:899`). That tears down the live subscription (`:417-428`).
  - The last listener leaving aborts the shared stream and reports `offline` (`client.ts:4969-4977`).
  - Then a second connection opens, and the events in between are lost.
- **UA-046:**
  - The framing split `/(?:\r\n|\r|\n){2}/` (`client.ts:4902, 5158`) cuts a CRLF-framed message between `event:` and `data:`.
  - The view's handler runs inside the parse `try` (`:5216-5236`), so a handler that throws is called a second time with the raw text.
  - `subscribeTaskActivity` (`:4845-4917`) has no retry, no deadline, no state and no 401 handling, and stops without a word.
- **UA-047 (attention part):** a `needs_operator.changed` that arrives while _Show more_ is in flight supersedes its read (`pm-web-app/src/lib/stores/attention.ts:350, 354, 402-408, 477-492`). The re-read covers only the pages already shown, so the requested page is lost.
- **UA-048:**
  - With site data blocked, reading `localStorage` throws `SecurityError`. `getSecret`/`isPaired` (`client.ts:3097-3119`) then throw, and the shell never initialises.
  - `globalThis.localStorage` as a default parameter (`pm-web-app/src/lib/navigation/rememberedPlace.ts:66, 101`) throws outside the function's `try`.
- **UA-050:** `setTimeout(() => navigateTo('system'), 1500)` (`pm-web-app/src/lib/views/CleanupView.svelte:212, 224`) is never cleared. Leaving Cleanup within 1.5 s pulls the operator back to /system.

This plan fixes these and nothing else. The chat reply poll of UA-047 stays with N10 (after PLAN-202). The find list of UA-047 and the `SystemView` copy timer (UA-050 NIT) are not touched.

## Deliverables

1. **The stream resumes where it stopped, and what it missed is read again (UA-043, UA-044)**
 - What:
   - **Last-Event-ID:**
     - `parseSseChunk` (`client.ts:5200-5214`) also reads `id:`.
     - `subscribeStream` (`:5021-5185`) keeps the last id per stream, including from a message without `data:`, as the SSE rule says.
     - Every connect after the first sends `Last-Event-ID: <id>` beside `Authorization` (`:5117-5123`). A stream that has seen no id sends none.
     - The id is held in memory per stream only, never stored.
   - **Read again on reconnect and on `reset`:**
     - When the shared stream reports `connected` after `reconnecting` or `offline` (`runtime.ts:809-817`), the store reads again:
       - the unread reports count (`refreshReportsCount`, `:951-962`);
       - the open decisions count (`refreshDecisionsCount`, `:964-975`);
       - the attention list, through `handleNeedsOperatorChanged` (`attention.ts:477`), which keeps every page already opened;
       - and it primes the announcer, as today.
     - `handleRuntimeEvent` (`runtime.ts:1557`) gains a `reset` case that does the same reads.
   - **Counts from a read, never from ±1 (UA-044):**
     - A report or decision event (`runtime.ts:1349-1350`) no longer adds or subtracts. It schedules one coalesced re-read of its count, so a burst of events makes one read.
     - The quiet arrival notices (`quietReportNotice`, `quietDecisionNotice`) and the announcer's `decisionOpened`/`decisionClosed` stay event-driven and unchanged.
     - The default is a re-read, not a set of open ids. The unread count's read (`getReports`, `unread_count`) carries no id list to seed a set, and the announcer's set (`runtime.ts:1108`) tracks announced decisions, not the count. The outline may choose otherwise only with that reason refuted.
   - The path streams (plan, epic, entry, workspace) also send `Last-Event-ID`, because they share `subscribeStream`. A consumer that does not handle `reset` today behaves as today. List them in the pull request description.
 - Persona: plan-marshall:persona-implementer
 - Skills: pm-dev-frontend:javascript, pm-dev-frontend:jest-testing
 - Done when:
   - `client.test.ts`: a stream that received a message with `id: 7` and whose reader then ends reconnects with the header `Last-Event-ID: 7`. A stream that saw no id sends no such header. An `id:` in a message without `data:` still moves the id. It fails on a revert (evidence order: `test-first`).
   - `runtime.test.ts`: after the stream state goes `reconnecting` → `connected`, `getReports`, `getDecisions` and `getNeedsOperator` are each read again, and the counts and the attention list take the read's values. A `reset` event on the runtime stream does the same. It fails on a revert (evidence order: `test-first`).
   - `runtime.test.ts`:
     - `decision.answered` followed by `decision.closed` for one decision leaves `openDecisionsCount` at the value `getDecisions` answers next.
     - Two `report.read` events for one report leave `unreadReportsCount` at the value `getReports` answers next.
     - A burst of three events makes one read.
     - It fails on a revert (evidence order: `test-first`).
   - Browser check (Playwright MCP), against the mock with the `running-work` scenario:
     - Note the count of open decisions and the attention list.
     - Cut the shared stream, then open a decision meanwhile on the mock, and restore the stream.
     - After the reconnect, the decisions count and the attention list show the new decision without a reload. The request log shows the reconnect of `/api/v1/events` carrying `Last-Event-ID`.
     - Check in `de` and `en`, dark and light, at 1440 × 900 and 390 × 844 (evidence order: `mutation-after`).
2. **One stream, framed and dispatched robustly (UA-045, UA-046)**
 - What:
   - **Try again opens no second stream (UA-045):**
     - `retryEventStream` (`runtime.ts:943-949`) re-reads through `retryRuntime()` (`:329-337`), never `initRuntime()` directly.
     - `subscribeToEvents` (`:417-428`) leaves a live subscription in place: it subscribes only when none is held, and primes the announcer either way.
     - Every path that must replace the subscription (for example a new pairing after a revocation) still does. Name each one in the pull request description.
   - **CRLF framing:** both splits (`client.ts:4902, 5158`) cut only at a blank line (`\r\n\r\n`, `\n\n`, `\r\r`), never between two lines of one message.
   - **Handler outside the parse:** `handleSseMessage` (`:5216-5236`) parses inside the `try` and calls `onEvent` once, outside it. A handler that throws is never called again with the raw text. The revocation check keeps its order.
   - **Task activity on the shared helper:**
     - `subscribeTaskActivity` (`:4845-4917`) runs on `subscribeStream`, so it gets its retry, connect deadline, 401 handling and `Last-Event-ID`.
     - Its signature stays, so its one caller (`pm-web-app/src/lib/views/PlanView.svelte:1180`) is unchanged.
 - Persona: plan-marshall:persona-implementer
 - Skills: pm-dev-frontend:javascript, pm-dev-frontend:jest-testing
 - Done when:
   - `runtime.test.ts`: _Try again_ while the shared stream is live reports no `offline` and fetches `/api/v1/events` no second time. _Try again_ while a retry of the initialization is in flight starts no second initialization. It fails on a revert (evidence order: `test-first`).
   - `client.test.ts`: a message framed `event: x\r\ndata: {"a":1}\r\n\r\n`, delivered in one chunk and again split across two chunks, reaches the listener once as event `x` with the parsed object. It fails on a revert (evidence order: `test-first`).
   - `client.test.ts`: a path-stream listener that throws is called exactly once per message. It fails on a revert (evidence order: `test-first`).
   - `client.test.ts`: `subscribeTaskActivity` reconnects after its reader ends, and a `401` clears the pairing as the shared stream does. It fails on a revert (evidence order: `test-first`).
3. **Storage that cannot be read, a kept _Show more_ and a cleared timer (UA-048, UA-047 attention, UA-050)**
 - What:
   - **One guarded storage accessor (UA-048):**
     - One small module (`pm-web-app/src/lib/utils/storage.ts`, name fixed at outline) returns the browser's `localStorage`, or `undefined` when reading it throws.
     - `ApiClient`'s `getSecret`, `getLabel`, `getDeviceId`, `isPaired` and `clearAuth` (`client.ts:3099-3119`) read through it and answer "not paired" instead of throwing. The comment at `:3097-3098`, which says storage is always there, is corrected.
     - `pair()` (`:3146-3148`) fails rather than report a pairing it cannot keep.
     - `readRememberedPlace` and `writeRememberedPlace` (`rememberedPlace.ts:66, 101`) resolve the default storage inside their `try`, through the same accessor.
     - **No new state or text.** `entry.adoc` has no "storage unavailable" state; its only mention is "a cleared storage" at `doc/design/web-app/entry.adoc:21`. This plan therefore keeps only the guard: the shell initialises and lands on the pairing page.
     - A "storage unavailable" state on the pairing page is a **design question**, named as a follow-up in the landing message. This plan adds no catalogue key and no view state.
   - **_Show more_ survives a change (UA-047):** the attention store remembers the page a _Show more_ asked for. `handleNeedsOperatorChanged` (`attention.ts:477-492`) re-reads up to the larger of the shown page and the asked-for page, so the person's request is kept.
   - **Cleanup timer (UA-050):** the two timers (`CleanupView.svelte:212, 224`) keep their handle and are cleared when the view is destroyed. Today the view imports `onMount` only (`:2`).
 - Persona: plan-marshall:persona-implementer
 - Skills: pm-dev-frontend:javascript, pm-dev-frontend:jest-testing
 - Done when:
   - `storage.test.ts` and `client.test.ts`: with a `localStorage` getter that throws `SecurityError`:
     - the accessor answers `undefined`;
     - `isPaired()` answers `false` and `getSecret()` `null`, without throwing;
     - `readRememberedPlace()` called with no argument answers `{}`.
     - It fails on a revert (evidence order: `test-first`).
   - `runtime.test.ts`: `initRuntime` with that storage lands on `pair` instead of rejecting. It fails on a revert (evidence order: `test-first`).
   - `attention.test.ts`: a _Show more_ for page 2 whose answer is still pending when `needs_operator.changed` arrives ends with page 2's items in the list and `page` 2. It fails on a revert (evidence order: `test-first`).
   - `CleanupView.test.ts`, with fake timers: _Remind me later_ (and _Ignore_), then unmounting before 1.5 s, never calls `navigateTo('system')`. It fails on a revert (evidence order: `test-first`).

## Standing Constraints

- **Svelte standards (the operator, 2026-11-29).** Before the first change to a `.svelte` file or a Svelte module (`*.svelte.ts`, a store, a rune-based module), load the skill `svelte-core-bestpractices` and apply it as a standard beside `pm-dev-frontend`. It is a global skill without a bundle (`~/.agents/skills/svelte-core-bestpractices`, linked from `~/.claude/skills/`), so it is deliberately NOT on the `Skills:` lines: the lane probes those as `bundle:skill` in its own install and would stop with `named_skill_not_found`. A harness that cannot load it is a blocker reported to the operator, never a silent skip. Where it and this repository disagree, the repository wins (`CLAUDE.md` Web Standards, the design of `doc/design/`, no new dependency). The landing report states `skills added: svelte-core-bestpractices, modern-web-guidance, reason: operator standing rule 2026-11-29`.
- **Modern Web Guidance (the operator, 2026-11-29).** Before the first change to HTML, CSS or client-side code of `pm-web-app`, also load the global skill `modern-web-guidance` (`~/.agents/skills/modern-web-guidance`, installed with `npx skills add GoogleChrome/modern-web-guidance -g` at the vetted commit `2b4aa13`; `pm-web-app/doc/developer/modern-web-guidance.adoc`). For the same reason, it is not on the `Skills:` lines.
  - Use only its `search` and `retrieve`, and run every call with the telemetry off: `DISABLE_TELEMETRY=1 npx -y modern-web-guidance@latest search "<query>" …`.
  - Never run `legacy-scan`, `set-allow-volatile-features` or `set-allow-origin-trials`, and never commit a `.mwgrc`.
  - A guide is a pattern for plain HTML: adapt it to Svelte, never paste it. It never adds a dependency or overrules `CLAUDE.md`, the design of `doc/design/` or the web app's objective checks.
  - Name the guides applied in the landing report, with the id and one line each. The audit cited `js` (robust parsing, cancellation) and `dark-mode-toggle` ("localStorage access can throw … try..catch").
  - A harness that cannot load the skill or run its search is a blocker reported to the operator, never a silent skip.
- **Build and test through Maven only** (`CLAUDE.md`). At the head:
  - `./mvnw -pl pm-web-app verify`;
  - `PM_MOCK_WEB_PORT=22030 PM_WEB_PORT=22031 ./mvnw -pl pm-web-e2e verify -Pe2e -am`;
  - the full `./mvnw verify`;
  - `./mvnw verify -Ppre-commit`, with every rewrite reviewed and committed.
  - Run that command yourself, as written. The build server's `quality-gate` canonical runs plain `./mvnw verify` without `-Ppre-commit` (Open Defect PLAN-198 L3-1), so a green `quality-gate` job is not this gate; name the job or log of the `-Ppre-commit` run in the landing report.
- **Ports of this plan:** mock web port `22030`, app port `22031` (`AGENTS.md` § Ports). An assigned port in use is a blocker. Never stop or reuse a process this worktree did not start.
- **Browser check** of the rendered output with the Playwright MCP server of `opencode.json`, following `AGENTS.md` § Browser checks:
  1. Start the mock (`./pm-mock-runtime/start.sh --scenario running-work --web-port 22030`; not a bare `exec:java`, which deletes the base and the device secret on shutdown, `AGENTS.md` § Ports and startup), then the app (`PM_MOCK_WEB_PORT=22030 ./pm-web-app/start.sh -p 22031`).
  2. Pair afresh each session (`POST http://127.0.0.1:22030/mock/pairing`, then `<app>/pair#code=<CODE>`).
  3. Take snapshots before and after, plus one screenshot per target, named `{plan}-{target}-{before|after}`, under `.plan/temp/playwright-mcp/`.
  4. Stop the app and the mock afterwards.

  Without the MCP server, or without a way to cut the stream in it (see Claim Labels), the browser Done-when is NOT met: a blocker, never replaced by a unit test.
- **No new dependency or plugin.** Web standards of `CLAUDE.md`: no timer wait in a test (fake timers or an awaited condition); text only through text-treating sinks; no `{@html}`. Pre-1.0: no compatibility shim.
- **Tests never read documentation** (ADR 002): no test reads a `.adoc` file.
- **Keep the change minimal:** `client.ts`, `client.test.ts`, `runtime.ts`, `runtime.test.ts`, `attention.ts`, `attention.test.ts`, `rememberedPlace.ts`, `rememberedPlace.test.ts`, `CleanupView.svelte`, `CleanupView.test.ts`, the new `utils/storage.ts` and `utils/storage.test.ts`. `PlanView.svelte`, `SystemView.svelte`, `searchIndex.ts`, the chat store and every view that consumes a path stream stay untouched. `pm-mock-runtime` is not changed.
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
- **The landing message** states every claim with line numbers re-read at the merged tree, and names the design question on the "storage unavailable" state (D3).

## Claim Labels

- OBSERVED: the SSE parser reads only `event:` and `data:` and drops `id:` — read at `pm-web-app/src/lib/api/client.ts:5200-5214`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: client.ts:5200-5214 parseSseChunk handles only event: and data: lines; id: is dropped
- OBSERVED: the stream's connect sends only `Authorization`, with no `Last-Event-ID` — read at `pm-web-app/src/lib/api/client.ts:5117-5123`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: client.ts:5117-5123 connect fetch sends only Authorization Bearer; no Last-Event-ID anywhere in client.ts
- OBSERVED: a reconnect only re-primes the decision announcer — read at `pm-web-app/src/lib/stores/runtime.ts:809-817`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: runtime.ts:809-818 setOnStreamState: on connected after reconnecting/offline only primeDecisionAnnouncer() runs
- OBSERVED: the runtime store has no `reset` case — read at `pm-web-app/src/lib/stores/runtime.ts:1557-1582`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: runtime.ts:1557-1581 handleRuntimeEvent has no reset branch; no reset string anywhere in runtime.ts
- OBSERVED: the specification requires the reconnect with `Last-Event-ID`, and `reset` means read again — read at `doc/specification/cli-and-security/03-web-app.adoc:18`, `doc/specification/runtime-model/06-event-catalogue.adoc:25`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: 03-web-app.adoc:18 'It reconnects with Last-Event-ID'; 06-event-catalogue.adoc:25 reset row: client reads the scope's resources again
- OBSERVED: the mock frames `id:` and replays the events after a held `Last-Event-ID`; for a stale or unknown id it sends one `reset` — read at `pm-mock-runtime/src/main/java/de/planmarshall/mock/http/MockEventStream.java:85`, `pm-mock-runtime/src/main/java/de/planmarshall/mock/runtime/MockRuntimeEngine.java:8452-8494, 8523-8538`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: MockEventStream.java:85 writes id: line; MockRuntimeEngine.java:8497-8539 handleEventStream replays after a held Last-Event-ID, else one reset (lines drifted from 8452-8494)
- OBSERVED: the counts move by ±1, and `decision.answered` and `decision.closed` both decrement — read at `pm-web-app/src/lib/stores/runtime.ts:1023-1038, 1248-1271, 1349-1350`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: runtime.ts:1023-1038 reports +/-1; 1248-1271 decisions: opened +1, else (answered and closed) -1 via DECISION_EVENTS 1349-1350
- OBSERVED: _Try again_ calls `initRuntime()` past the retry guard; `initRuntime` re-subscribes, and the last unsubscribe aborts the shared stream and reports `offline` — read at `pm-web-app/src/lib/stores/runtime.ts:329-337, 417-428, 899, 943-949`, `pm-web-app/src/lib/api/client.ts:4969-4977`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: runtime.ts:943-949 retryEventStream calls initRuntime() not retryRuntime (329-337 guard); 899 subscribeToEvents; 417-424 unsubscribe then resubscribe; client.ts:4969-4977 last unsubscribe aborts and reports offline
- OBSERVED: the framing split cuts between two lines of a CRLF message — read at `pm-web-app/src/lib/api/client.ts:4902, 5158`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: client.ts:4902,5158 split(/(?:\r\n|\r|\n){2}/): backtracking makes one CRLF a break; node check: event/data lines of one CRLF message split into separate parts
- OBSERVED: the handler runs inside the parse `try` and is called again in the `catch` — read at `pm-web-app/src/lib/api/client.ts:5216-5236`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: client.ts:5216-5236 handleSseMessage: onEvent inside the JSON.parse try (5222) and again in catch (5231)
- OBSERVED: `subscribeTaskActivity` has its own loop, with no retry, state or 401, and one caller — read at `pm-web-app/src/lib/api/client.ts:4845-4917`, `pm-web-app/src/lib/views/PlanView.svelte:1180`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: client.ts:4845-4917 own fetch loop, swallowing catch, no retry/state/401 handling; sole production caller PlanView.svelte:1218 (drifted from 1180)
- OBSERVED: the storage reads are unguarded, and the default parameter is evaluated outside the `try` — read at `pm-web-app/src/lib/api/client.ts:3097-3119, 3146-3148`, `pm-web-app/src/lib/navigation/rememberedPlace.ts:66, 101`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: client.ts:3097-3119,3146-3148 bare localStorage get/set/remove; rememberedPlace.ts:66,101 default storage = globalThis.localStorage evaluated in the signature, outside the try
- OBSERVED: the design names no "storage unavailable" state — read at `doc/design/web-app/entry.adoc:21` (the only storage mention)
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: entry.adoc:21 is the only storage mention in that file (cleared storage); no storage-unavailable state in doc/design/web-app
- OBSERVED: a `needs_operator.changed` supersedes a pending _Show more_ and re-reads only the shown pages — read at `pm-web-app/src/lib/stores/attention.ts:346-356, 402-408, 477-492`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: attention.ts:477-492 handleNeedsOperatorChanged bumps readGeneration (supersedes a pending loadMoreAttention 402-408) and re-reads pages=state.page; loadAttention 346-356
- OBSERVED: the Cleanup timers are never cleared — read at `pm-web-app/src/lib/views/CleanupView.svelte:2, 212, 224`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: CleanupView.svelte:212,224 setTimeout(navigateTo('system'),1500) with no clearTimeout or onDestroy; only onMount (line 2,50)
- HYPOTHESIS: the Playwright MCP version pinned in `opencode.json` can cut and restore the `/api/v1/events` request (offline emulation or a route that aborts it) — confirm/refute at outline (verify-at-outline). If it cannot, the browser Done-when is a blocker reported to the operator, and the mock is not changed in this plan.
  - verdict: contradicted | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: yes | evidence: opencode.json:7-13 runs @playwright/mcp@0.0.83 with no --caps; README:1188-1213 puts browser_network_state_set and browser_route behind --caps=network, and route only mocks status/body (no abort). So as pinned it cannot cut /api/v1/events (spec re-scoped: Re-Grounding 2026-11-30 cleanup)
- HYPOTHESIS: `POST /mock/broadcast` of `decision.opened` (through `applyStateEffectOf`, `MockRuntimeEngine.java:8856`) or a `/mock/goto/<state>` makes the new decision appear in `GET /api/v1/decisions` and the attention list — confirm/refute at the mock before the browser check (verify-at-outline).
  - verdict: contradicted | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: yes | evidence: Broadcast adds only to openDecisions (MockRuntimeEngine.java:8940-8975) so GET /api/v1/decisions shows it, but serveNeedsOperatorPage (7936-7962) serves the fixture list, not store-derived; only a goto to a state whose route lists it would show in attention (spec re-scoped: Re-Grounding 2026-11-30 cleanup)
- HYPOTHESIS: some path needs `subscribeToEvents` to replace a live subscription (a re-pairing after a revocation) — confirm/refute at outline, and keep the replacement for exactly those paths.
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: runtime.ts:899 and :1629 (pairBrowser) call subscribeToEvents; client.ts:4944 eventStreamAbort ??= is not reset after a revoke abort, so re-pairing needs the unsubscribe-then-subscribe replacement of runtime.ts:417-424

## Re-Grounding 2026-11-30 (cleanup, at `46c6977d`)

- Claim 15 is refuted for the browser tool as pinned: `opencode.json:7-13` runs `@playwright/mcp@0.0.83` with no `--caps`; `browser_network_state_set` and `browser_route` sit behind `--caps=network` (README `:1188-1213`), and `browser_route` mocks status and body only (no abort). As pinned it cannot cut `/api/v1/events`. A reconnect proof therefore uses a Playwright test (`page.route` precedent: `decomposition.spec.js:79`, `epic-view.spec.js:282`) or a mock-side hook, never the pinned MCP browser; any change to the pin or its caps is the operator's decision (a tooling change), not this plan's.
- Claim 16 is refuted: the broadcast adds only to `openDecisions` (`MockRuntimeEngine.java:8940-8975`), so `GET /api/v1/decisions` shows it, but `serveNeedsOperatorPage` (`:7936-7962`) serves the fixture list, not a store-derived one. The attention count and list show it only after a `goto` to a state whose route lists it; a test of the attention list must set that state, not rely on the broadcast.

## Expected Surface

- OBSERVED: `pm-web-app/src/lib/api/client.ts` — present at `2951b25a`
- OBSERVED: `pm-web-app/src/lib/api/client.test.ts` — present at `2951b25a`
- OBSERVED: `pm-web-app/src/lib/stores/runtime.ts` — present at `2951b25a`
- OBSERVED: `pm-web-app/src/lib/stores/runtime.test.ts` — present at `2951b25a`
- OBSERVED: `pm-web-app/src/lib/stores/attention.ts` — present at `2951b25a`
- OBSERVED: `pm-web-app/src/lib/stores/attention.test.ts` — present at `2951b25a`
- OBSERVED: `pm-web-app/src/lib/navigation/rememberedPlace.ts` — present at `2951b25a`
- OBSERVED: `pm-web-app/src/lib/navigation/rememberedPlace.test.ts` — present at `2951b25a`
- OBSERVED: `pm-web-app/src/lib/views/CleanupView.svelte` — present at `2951b25a`
- OBSERVED: `pm-web-app/src/lib/views/CleanupView.test.ts` — present at `2951b25a`
- HYPOTHESIS: `pm-web-app/src/lib/utils/storage.ts` — new, name fixed at outline
- HYPOTHESIS: `pm-web-app/src/lib/utils/storage.test.ts` — new, name fixed at outline

## Dependencies and Sequencing

- Depends on: nothing unlanded. It can start now.
- Overlaps with running plans (code files):
  - `PLAN-179` (running): 2 shared, `client.ts` and `client.test.ts`. PLAN-179 changes the intent readers (`client.ts:2715-2830`); this plan changes the stream code (`:3097-3148, 4845-5236`). The hunks are apart.
  - `PLAN-190` (running): 2 shared, `runtime.ts` and `runtime.test.ts`. PLAN-190 works at `runtime.ts:1400-1401, 2156-2310`; this plan at `:329-428, 809-817, 943-975, 1023-1038, 1248-1271, 1557-1582`.
  - Both are below the five-file block of the overlap rule. Whichever merges second merges `main`.
- Overlaps with staged plans: `PLAN-204` shares `runtime.ts` and `runtime.test.ts` (2). No overlap with `PLAN-202` (chat store) or `PLAN-192`.
- The chat part of UA-047 is N10 (after PLAN-202), not this plan.

## Amendment 2026-11-29 (handle-open, on the operator's decisions)

Written before the emit, against `origin/main` `5b56c508`. Re-read each line it cites at the plan's start (verify-first): an item already fixed on `main` is dropped and named in the landing report, never re-done.

- **D0 (new, before deliverable 1).**
  - (a) **The event names of `handleRuntimeEvent` are one checked set** (watch W-12): the names `stores/runtime.ts` matches (`handleRuntimeEvent`, `:1557`, and its helpers) move into one exported set, and `runtime.test.ts` checks every member against `pm-api`'s `EventName.java` the way `stores/refreshEvents.test.ts` and `components/intentEvents.test.ts:22-40` do. Done when: a name outside `EventName` fails that test (evidence order: `test-first`).
  - (b) **The PLAN-49 residue in the attention store** (`landings/PLAN-49.md`, by the fold rule of 2026-11-18): an item this client answered leaves with "resolved in another client" because `identityOf` keys on `since` too (`attention.ts:416-453`); `resetAttention` is never called on a revoke; later pages are appended without de-duplication (`attention.ts:374`). Its L3-3 (no catch-up read after a reconnect) is already deliverable 1. Done when: one test per fixed item fails on a revert (evidence order: `test-first`).
  - (c) **A reload keeps a project's onboarding run** (PLAN-182 L3-7): `openProjectOnboarding(null, projectId)` writes `/projects/onboarding/{projectId}`, but `routeParamsOf` reads only `selectedOnboardingId` (`runtime.ts:1708-1710`), so the layout rewrites the address and a reload loses the run. Done when: `runtime.test.ts` shows the address survives the layout's `syncPath` for that call (evidence order: `test-first`).
  - Persona: plan-marshall:persona-implementer
  - Skills: pm-dev-frontend:javascript, pm-dev-frontend:jest-testing
  - Surface: `pm-web-app/src/lib/stores/attention.ts`, `attention.test.ts`, `runtime.ts` and `runtime.test.ts` are already in the Expected Surface or added now.

## Amendment 2026-11-30 (the operator's answers to the open questions)

On the operator's answers of 2026-11-30 (epic.md, Decisions 2026-11-30 "OPEN QUESTIONS 1 TO 10 ANSWERED"). **This section binds over the body where they differ.**
- **Re-read against `788039b6`:** #644 changed `client.ts` and `client.test.ts`.

## Hand-Off Command

Lane: `runbook` (run with opencode).

```text
/plan-marshall-runbook-lane plan=.plan/orchestrator/ui-improvements/plans/PLAN-203-web-event-stream-resume.md
```

## Write-Boundary

The session touches only its own repository source and tests. It creates NO file under `.plan/orchestrator/` other than its own `inbox/{sender}-{seq}` message; the orchestrator owns every other ledger write.
