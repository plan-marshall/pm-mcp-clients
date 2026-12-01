# Landing Analysis: PLAN-203 — The Event Stream Resumes After a Drop, Opens Once and Keeps What It Read

epic: ui-improvements
workstream: WS-02
pr: #661 (merge commit `04a1892b`, first parent `f1a08d42`)

> Landing record for PLAN-203 `web-event-stream-resume`, a runbook-lane plan (sender
> `rb-203-web-event-stream-resume`, message `rb-203-web-event-stream-resume-001.md`, created
> 2026-12-01T06:55:52Z). Written after the message was checked against git, the CI abstraction, the review gate
> and the merged tree (the message is a lead, never a fact). 13 files, +1619/−162.

## Deliverable Fidelity vs Spec

| Deliverable (spec) | Verdict | Evidence |
|--------------------|---------|----------|
| D0a — one checked set of event names | shipped-modified | `RUNTIME_EVENT_NAMES` is exported (`runtime.ts:1459`) with a catalogue test, a carve-out test (`RUNTIME_EVENT_NAMES_OUTSIDE_CATALOGUE`, `:1481`) and a literal pin. It is **not one source of truth**: `handleRuntimeEvent` (`runtime.ts:1683-1713`, re-read) still matches raw literals (`'stream.closed'`, `'listener.changed'`, `'onboarding.step_completed'`, `'machine.settings_changed'`, `'needs_operator.changed'`, `'reset'`), so a name added or renamed only in the dispatch passes every test. Test-first holds (`4662e36c` before `9d307386`). |
| D0b — the PLAN-49 residue | shipped-as-specified | moved `since` (`departureIdentityOf`, `attention.ts:497-500`), a locally answered and a locally withdrawn decision (the `answeredDecisions` mark set in `client.ts`), a repeated later page and two rows differing only in `since` (de-dup, `attention.ts:353-386`, `:429`), `resetAttention` on revoke (`runtime.ts:811-825`; `attention.ts:119-125`, re-read: `readGeneration += 1; askedPage = null`). Tests precede fixes (`25b5673e` before `25fb25e3`). |
| D0c — a run opened by its project keeps the project id in its address | shipped-as-specified at the address level | `routeParamsOf` falls back to `selectedProjectId`; the test is in `runtime.test.ts`. That a reload lands on the run is not shown by reading. |
| D1 — `Last-Event-ID`, a re-read after a reconnect, counts from a read | shipped-as-specified (code and unit tests); the browser Done-when shipped-modified | `lastEventId` per stream (`client.ts:5052`, set `:5114`, sent `:5140-5143`); the reconnect re-read (`runtime.ts:844-853`, `:1708-1712`); counts read in coalesced microtasks, generation-guarded (`runtime.ts:1001-1032`). The Re-Grounding said the pinned Playwright MCP cannot cut `/api/v1/events`: the lane did not substitute a unit test, it wrote a route-level Playwright test (`pm-web-e2e/tests/stream-resume.spec.js`: request 1 fulfilled with `id: 999999`, request 2 `route.abort`, request 3 held until a mock broadcast). One locale, theme and viewport run, not the 2×2×2 matrix; the attention list is not asserted (accepted by the Re-Grounding, claim 16); the "16 screenshots" matrix only broadcasts live events through the MCP browser and cuts nothing; evidence order `mutation-after` is claimed, but the message only describes a test-construction failure, not a revert run. |
| D2 — Try again, framing, handler, task activity | shipped-modified | Try again goes through `retryRuntime(keepLive)` (`runtime.ts:978-993`, `:332-340`, re-read). The spec said keep a live subscription by default; the lane made keeping **opt-in** (`keepLive = false` default, `subscribeToEvents` `:430-443`), true only from `retryEventStream` while `connected` — so the recovery timer replaces a live stream (L3-3). `splitSseFrames` hand-walks every line ending (`client.ts:5224-5262`); `handleSseMessage` parses once and calls `onEvent` once outside the parse (`:5296-5323`); `subscribeTaskActivity` runs on `subscribeStream` (`:4920-4931`); `PlanView` untouched as specified. |
| D3 — storage guard, Show more, Cleanup timer | shipped-as-specified | `browserStorage()` (`utils/storage.ts`), guarded client accessors (`client.ts` ≈ `:3109-3131`), `rememberedPlace.ts`; `askedPage` (`attention.ts:113`, used `:474`, `:583`, `:606`); `CleanupView.svelte:60-79` (`leaveForSystem`, `onDestroy`). |
| Spec extra — name the path-stream consumers in the PR description | not shipped (as far as the squash shows) | the squash body names only the subscription-replacement paths; the PR body was not read. |

## Three-Layer Analysis

- **Dispatch:** one read-only leaf (`execution-context-level-3`), because the landing is 13 files and 1,600 added lines; it wrote nothing. Its runtime denied Grep and Glob. The orchestrator re-read the points marked below and swept the review state.
- **Verdict:** layer 1 clean (D0a modified, D2 modified); layer 2 findings — 3 (2 minor, 1 doc); layer 3 findings — 10 minor, 4 not shown by reading.
- **Re-read by the orchestrator** (each `checked`): `client.ts:5296-5323` (L3-2); `runtime.ts:298-306`, `:420-445`, `:332-340`, `:978-994` (L3-3 and the comment); `runtime.ts:1683-1713` (D0a); `attention.ts:119-125` (D0b); `MockRuntimeEngine.java:8520-8530`, `:8566-8578` and `stream-resume.spec.js:38-78` (L3-1). The rest stands as the leaf's reading.

### Layer 1 — Specified

| Finding | Claim | Verdict | Polarity | Evidence (file:line) |
|---------|-------|---------|----------|----------------------|
| L1-1 | D0a: one checked set of event names, the dispatch derived from or checked against it | checked | refutes (partly) | `runtime.ts:1683-1713` keeps six raw literals; the pin test's comment says "names of handleRuntimeEvent at 2951b25a" yet includes `reset`, which was not there |
| L1-2 | D1: a stale cursor does not replay without bound | checked (leaf) | confirms | the mock answers an unknown id with one `reset` (`MockRuntimeEngine.java:8569-8577`); the client re-reads on it (`runtime.ts:1708-1712`) |
| L1-3 | D2: a live subscription survives a retry (spec: by default) | checked | refutes (partly) | the recovery timer calls `retryRuntime()` (`runtime.ts:304`), `keepLive` defaults `false` (`:332`) |
| L1-4 | D1 claim 16: the attention list follows the cut (re-scoped by the Re-Grounding) | not asserted | — | the e2e asserts the badge against `/api/v1/decisions`, not the list |

**Layer 1 verdict:** findings — 2 minor (L1-1, L1-3; the code's behaviour is in L3-3)

### Layer 2 — Implemented

| Deliverable | Code trace | Test that can fail | Unexplained file / unborne claim | Verdict |
|-------------|-----------|--------------------|---------------------------------|---------|
| D0a | `runtime.ts:1459-1481`, `:1683-1713` | catalogue/carve-out/pin fail on a removed member; none fails on a dispatch-only rename | the pin comment above | checked |
| D0b | `attention.ts`, `client.ts` | one test per item; the cross-page identity test fails when `identityOf` is reverted (lane's log, not read) | none | checked |
| D1 | `client.ts:5034-5212`, `runtime.ts:844-853` | four client `Last-Event-ID` tests, the throwing-listener-once test, the CRLF 'in one chunk' and 'split across two chunks' variants fail on a revert | the e2e (L3-1) | checked |
| D2 | `runtime.ts:978-993` | the "no second fetch" unit test spies on `apiClient.subscribeEvents` with `retryEventStream` mocked: it does not observe a real fetch | `runtime.ts:421-427` comment says the recovery timer keeps a live stream; the code does not | checked |
| D3 | `utils/storage.ts`, `CleanupView.svelte` | storage tests; the Show more test fails without `askedPage` | `CleanupView.test.ts` `it.each` timers test (~`:312-338`) may reach the `isDestroyed` arm only (not shown) | checked |

- **Declared vs realized surface:** the 12 declared files are all touched; `PlanView`, `SystemView` and `pm-mock-runtime` are untouched, as specified. Realized, not declared: `pm-web-e2e/tests/stream-resume.spec.js` (new, 103 lines; licensed by the Re-Grounding's "a Playwright test") and `runtime.test.ts` reading `EventName.java` through `node:fs` (not a `.adoc`, so ADR 002 holds; it mirrors `refreshEvents.test.ts`).
- **The review-body finding:** the lane reports `review_body_findings_total=1`, `handled=1`. The gate now reads `body_findings_undisposed` for one CodeRabbit "outside diff" finding (`outside-diff-1`, review `6124626589`, `attention.ts:119-121`: a pending attention read can restore rows after revocation). The fix CodeRabbit suggested is in the merged tree exactly (`attention.ts:122-123`, re-read), and the lane lists it as fixed in `5e36947e`; but an outside-diff finding has no thread to reply to and the gate records no disposition, so `merge_allowed` reads `false` on a merged PR. The code is right; the record is missing.
- **Unborne claims:** (1) e2e comment and message — "neither a replay nor a reset can stand in for the reconnect's own read": false, the mock sends a `reset` for an id it does not hold (L3-1); (2) the passing e2e run is `maven-2026-12-01-062353` in the message and `…-053439` in the PR body; (3) the two named guides (`js`, `dark-mode-toggle`) are the two the spec's audit already cited, with no search/retrieve evidence.
- No timer wait, no `innerHTML`, no `.adoc` read in the changed test code.

**Layer 2 verdict:** findings — 3 (L2-1 the no-second-fetch test observes a mock; L2-2 the Cleanup `it.each` may not reach `clearTimeout`; L2-3 the review-body disposition is not recorded)

### Layer 3 — Correct

| Defect | File:line | Triggering input | Effect | Severity |
|--------|-----------|------------------|--------|----------|
| L3-1 | `stream-resume.spec.js:41-75`, `runtime.ts:1708-1712` | the held third connect sends `Last-Event-ID: 999999`; the mock holds no such id and sends one `reset` | the e2e proves the header and "some read", not the reconnect's own read: removing only the `connected`-after-`reconnecting` read (`runtime.ts:850-852`) leaves it green | minor (test strength) |
| L3-2 | `client.ts:5316` (re-read) | a `stream.closed` event whose data is `null` (valid JSON) | `parsedOk` is true and `(payload as {reason}).reason` throws outside any `try`; it reaches the connect's `catch`, so the stream drops and retries. The old code absorbed it inside the `try` | minor |
| L3-3 | `runtime.ts:304`, `:332`, `:430-443`, comment `:421-427` | the recovery timer, or any `initRuntime()`, runs while the stream is live | the live subscription is torn down, `offline` is reported, a new one opens with a fresh cursor (no `Last-Event-ID`); the events in the gap (cleanup, lifecycle, project notices) are lost. The UA-045 shape, narrowed to the timer path; the comment states the opposite | minor |
| L3-4 | `client.ts:5180`, `:5081-5093`, `:4920-4931` | a stream whose server ends it after sending data (task activity) | any chunk resets `failures` to 0: an endless reconnect every 2 s, fixed delay, no backoff; the old task-activity loop stopped on end. Whether the real runtime ends that stream is not shown | minor (risk) |
| L3-5 | `client.ts:5164`, `runtime.ts:850-852` | a server returns 200 and closes at once, repeatedly | each cycle costs about 3 GETs plus N attention pages; bounded by 10 cycles to `offline` while no data arrives | minor |
| L3-6 | `runtime.ts:1006-1009`, `:1021-1024` | a newer count read fails while an older one succeeded | the older answer is dropped by the generation check and the failed read writes nothing: the count stays stale until the next event | minor |
| L3-7 | `attention.ts:606` | the list shrinks to fewer pages than `askedPage` or the earlier `page` | `page: Math.max(pages, last.page)` keeps the larger number: every later `needs_operator.changed` issues the same N parallel reads | minor |
| L3-8 | `attention.ts:398-402`, `:438`, `:466-476` | a `loadAttention(1)` (init) supersedes a Show more in flight | `askedPage` stays set: the next change re-reads pages the person no longer sees | minor |
| L3-9 | `client.ts` `pair()` ≈ `:3136-3167` | `setItem` throws (quota) after the code was spent | the guard covers a throwing getter only: the pairing is spent and not kept; "refused before the code is spent" holds for the getter case alone | minor |
| L3-10 | `client.ts` mark set and `clearAuth` | re-pair as another device after a revoke | `answeredDecisions` survives (at most 64 entries); a stale mark can hide one departure notice | minor |

**Layer 3 not shown by reading:** whether other raw `localStorage` users (`i18n/index.ts`, `shell/nav.ts`, `chat/store.ts`, `chat/routes.ts`, one hit in `stores/runtime.ts`) stop the shell initialising with blocked storage (the spec scoped D3 to its listed files); whether a reload on `/projects/onboarding/{projectId}` lands on the run; whether the real runtime ends the task-activity stream; the 16 screenshots, the badge sequence, the cited Maven logs and the Sonar count. Also not shown: whether `waitFor` followed at once by a store assertion in the reconnect test is stable.

**Layer 3 verdict:** findings — 10 minor (L3-1 .. L3-10), not shown by reading — 4. **Reported to the operator in the same turn; not fixed inline; a fix-plan spec only on the operator's word.** L3-3 and L3-2 are the two with a behaviour effect worth a plan.

### Conformance to the Project's Own Rules

| Rule source | Rule | Verdict | Evidence |
|-------------|------|---------|----------|
| CLAUDE.md Web Standards | no timer wait in a test | conforms | fake timers for retry and Cleanup; `vi.waitFor` / `expect.poll` on conditions |
| CLAUDE.md Web Standards | no `innerHTML`, no `{@html}`; text through text sinks | conforms | none in the diff |
| CLAUDE.md | no new dependency | conforms | none added |
| ADR 002 | tests never read documentation | conforms | `runtime.test.ts` reads `EventName.java`, not an `.adoc` |
| spec Standing Constraints | load `svelte-core-bestpractices` and `modern-web-guidance`, name the guides | unverified | the message says both were loaded before the first `.svelte` and client change and names `js` and `dark-mode-toggle`; the code carries no evidence either way; the only `.svelte` change (`onDestroy` with a plain `let` in a runes component) breaks nothing, an `onMount`/`$effect` teardown is the idiom (nit) |
| spec | name the path-stream consumers in the PR description | not shown | the squash body omits them |

## Declaration Currency

`corpus declaration-currency` against the other 42 staged specs (footprint 13 paths): 12 name a file this plan changed:
- PLAN-204, PLAN-208, PLAN-209, PLAN-85: `runtime.ts` and `runtime.test.ts`; PLAN-137 (parked): `client.ts`, `runtime.ts`; PLAN-213: `client.ts`, `attention.ts`; PLAN-214, PLAN-219, PLAN-193 (parked): `client.ts`; PLAN-226, PLAN-72, PLAN-73: `CleanupView.svelte` (72, 73 also its test).
- Reported, never promoted to blocking: PLAN-203 is no longer in flight, so the held pairs 203-204 and 203-208 are released; each of these specs' line numbers into `runtime.ts` and `client.ts` is stale against `04a1892b` and is re-grounded at its emission.

## Metrics and Anomalies

- Tokens: `unknown` (the harness `opencode`, `deepseek-v4.1-flash/high` measured none); recorded as unobserved. `plugin_version` is `unknown`. `inbox landing-check` → `complete: false`, `missing_keys` = `total_tokens`, `plugin_version`; the surface delta is `unmeasured` (the lane did not supply declared paths; the orchestrator's own comparison is above).
- Anomalies: the build server was saturated (the lane waited 56 minutes with 2 in-flight and 4 queued jobs and asked the operator); CodeRabbit refused once on quota at 02:29Z and reviewed when the allowance reset; Sourcery refused on quota (optional); a guard-less harness (`guard: none on this harness (unenforced)`).

## Routing and Merge Behavior

- Review: CodeRabbit (required) reviewed `38301f54`, then `4816e574` and `63d96ead` on its own; the merged head is `63d96ead`'s tree. The gate now reads `unresolved_review_threads: 0`, `review_body_findings_total: 1`, `handled: 0`, `merge_allowed: false`, `body_findings_undisposed` — the outside-diff finding above. The lane's account lists eleven findings handled and one answered with a reason (the literal event-name pin stays; sound: deriving it from the routing sets would compare the code with itself).
- CI/merge: `ci pr view`: merged, merge commit `04a1892b`. `ci checks status`: 20 checks, overall success.
- Sonar: the landing says `sonar_open_new_issues=0`; the PR-scoped count was not read separately, corroborated by the gate, as for PLAN-205.
- Surface collisions: none in flight.
- Completeness: `complete: false` (above), an Open Defect.

## Reconciliation Actions

- [x] row `status` → `shipped` — `orchestrator queue --transition PLAN-203 --status shipped`
- [x] row `pr` stamped — `661`
- [x] row `landing` stamped — `landings/PLAN-203.md`
- [x] row `plan_marshall_plan_id` stamped — `rb-203-web-event-stream-resume`
- [x] epic.md narrative reconciled: the new Open Defects (L3-2, L3-3, the rest grouped)
- [x] resume anchor updated in `resume_anchor.md`
- [x] `queue-view.md` regenerated
- [x] the message archived, then the pair archived with `archive-plan` (last)

## Follow-Ups

- L3-3 (a live stream replaced by the recovery timer) and L3-2 (a `null` payload on `stream.closed` throws) are the two with a behaviour effect; a small plan on the operator's word. The other eight are minor and grouped in one Open Defect.
- D0a: the dispatch still holds six raw literals; one source of truth was the spec's aim. A candidate for the same small plan.
- PLAN-208 and PLAN-204 are released (the 203 pairs). Re-ground their `runtime.ts` / `runtime.test.ts` lines at emission.
- The review-body disposition for #661 (`outside-diff-1`) is a record gap, not a code gap; no action unless a gate re-reads the PR.
