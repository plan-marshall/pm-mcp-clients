# Landing Analysis: PLAN-4 — remove-live-indicator (the live/connection badge goes from the top bar)

epic: ui-improvements-2
workstream: WS-03
pr: #867

> Landing record of the runbook-lane run `rb-4-remove-live-indicator` (message `rb-4-remove-live-indicator-001.md`,
> created 2026-12-16T00:41:33Z). PR #867 merged as `3d74ce713f4f00ce1d200e3717eb275d43ea6409` (26 files). Corroborated
> against git (`main` carries the squash commit `3d74ce71`) and the `ci` abstraction (`pr queue-state`: `merged`, same
> sha). Harness `opencode`, model `deepseek-v4.1-flash/high`, executor `0.1.2266` (lane `0.1.2266`, verdict `match`).
> `steps` parsed by last-colon split: setup, implement, build-gate, pr, reviews, merge `done`; self-review `clear`.

## Deliverable Fidelity vs Spec

| Deliverable (spec) | Verdict | Evidence |
|--------------------|---------|----------|
| D1 The badge is removed | shipped-as-specified | `git grep LiveIndicator\|live-indicator\|live-retry\|web.frame.live` over `pm-web-app pm-web-e2e pm-api` is empty at `3d74ce71` (re-read); `LiveIndicator.svelte` and its test deleted; `web.frame.live.offline/.retry` renamed to `web.stream.offline/.retry` in both packs, `Chat.svelte` uses the new keys, no alias kept; design anchor `live-state` re-pointed to `stream-offline` (`doc/design/web-app/README.adoc:168`, Notices rule `:201`, re-read) |
| D2 The way back after the stream gave up | shipped-as-specified | one compact `ErrorState` above `main.app-body` when `streamState === 'offline'` (`pm-web-app/src/routes/+layout.svelte:360-368`, re-read), `Try again` calls `retryEventStream` (`runtime.ts:1010-1021`, re-read); `ErrorState` `compact` prop; mock hook `POST /mock/stream/drop` and `/restore` with `MockRuntimeEngineTest`; layout, catalogue and e2e tests named by the lane |
| D3 Browser check | shipped, evidence is the lane's narrative only | 24 views at three widths, en/de, light/dark, connected/offline; screenshots live under `.plan/temp/playwright-mcp/` and were not opened here (not shown by reading) |

Landing facts: `deliverables_done=3` of 3, `cleanup_owed=false`, `unresolved_review_threads=0`, `review_body_findings_total=0`,
`sonar_open_new_issues=0`. The completeness check read `complete: false`: `total_tokens` and `plugin_version` carry `unknown`
(this harness measured neither); recorded as unobserved facts, not as zeros.

## Three-Layer Analysis

One read-only `execution-context-level-3` leaf read the merge (reading only, no build, no test run, no write). The
orchestrator re-read the points marked "re-read" below at their `file:line` at `3d74ce71`; every other point is an
unverified lead of the leaf.

- **Dispatch:** one read-only leaf per landing — reason: reading 26 merged files across Svelte, Java mock and e2e is the depth the dispatch rule exists for, and the three landings of this drain were read in separate contexts.
- **Verdict:** layer 1 findings (two minor); layer 2 findings (two minor, three info); layer 3 findings (two minor, one info), two `not shown by reading`. No blocker, no major.

### Layer 1 — Specified

| Finding | Claim | Verdict | Polarity | Evidence (file:line) |
|---------|-------|---------|----------|----------------------|
| L1-1 | The spec's Claim Labels hold at `main`: the one display read of `runtimeStore.streamState` is the new notice; the two kept keys are renamed; the anchor is re-pointed | checked | confirms | `+layout.svelte:360` (re-read), grep empty (re-read), `README.adoc:168,:201` (re-read) |
| L1-2 | Expected Surface lists `error-pattern.spec.js` as read only, but the D2 Done-when ("no notice beside the unreachable page") needs an assertion there | checked | refutes | `pm-web-e2e/tests/error-pattern.spec.js:112-117` (re-read); the lane edited it, as the Done-when required |
| L1-3 | D2 defines the no-notice case only for the unreachable page; revoked, unpaired, onboarding and listener-off states are not specified | checked | refutes | `+layout.svelte:360` chose its own guards (`isPaired && !isRevoked && !isOffline`, re-read) |

The spec's hypothesis claim (no other view reads the store's `streamState` for display) was already settled
`corroborated` by the cleanup (`ui-improvements-2/cleanup`); the leaf's reading agrees, so `corpus set-verdict` persists
nothing (equal strength, first recorded stands; this record names the second as a duplicate settlement).

**Layer 1 verdict:** findings — 2 (both minor, spec wording).

### Layer 2 — Implemented

| Deliverable | Code trace | Test that can fail | Unexplained file / unborne claim | Verdict |
|-------------|------------|--------------------|---------------------------------|---------|
| D1 | `TopBar.svelte` trimmed, `LiveIndicator.svelte` deleted, keys renamed (`common.en/de.properties:302-303`) | `catalogue.test.ts` literal en/de pins, vocabulary lint, `TopBar.test.ts` | `client.ts` `EVENT_STREAM_STATES` export (added for the CodeRabbit thread, explained by the narrative); comment-only edits in `client.test.ts`, `runtime.test.ts`, `streamState.test.ts`, `global-setup.js` | checked |
| D2 | `+layout.svelte:360-368`, `ErrorState.svelte` `compact`, `MockRuntimeEngine` drop/restore | `ErrorState.test.ts`, `layout.test.ts` (four states via `it.each`, notice before `main.app-body`, retry once, unreachable draws none), `MockRuntimeEngineTest.streamOnlyHookDropsStreamsWhileApiAnswers`, `chrome.spec.js` | the `isPaired && !isRevoked` guards are untested: removing either fails no test (L2-4); the notices-slot assertion checks DOM order, not that the shell's notices snippet drew it (L2-5) | checked |
| D3 | n/a (browser run) | n/a | the 24-view claim, heights (45/61 px), restore-and-click and every run count are narrative only | not_shown_by_reading |

Further layer-2 minors (leaf leads, not re-read): `chrome.spec.js` ends with an added empty line that `pm-web-e2e`'s
`format:check` would flag while the Maven build runs lint only (L2-6); the former describe's `afterAll
switchScenario('web-pairing')` was not carried over (L2-7, `not_shown_by_reading`).

**Layer 2 verdict:** findings — 5 (two minor, three info).

### Layer 3 — Correct

| Defect | File:line | Triggering input | Effect | Severity |
|--------|-----------|------------------|--------|----------|
| L3-1 | `+layout.svelte:364`, `runtime.ts:1010-1021` (re-read) | operator presses `Try again` while the store reports `offline` | `retryEventStream` writes `connecting`, so the notice and the focused button unmount and focus drops to `body`; if the retry fails again the notice returns only after the retry budget (about 18 s by the leaf's count of 10 tries at 2 s), with nothing shown meanwhile | minor |
| L3-2 | `ErrorState.svelte:34,:40-46` (re-read), `+layout.svelte:361` | the stream gives up | the notice passes no `announce`, so the default `role="alert"` announces assertively (title, button, details) for a persistent, non-urgent state | info |
| L3-3 | `MockRuntimeEngine.java:8562-8568` | `handleEventStream` | `response.events(...)` now runs inside `synchronized (eventLock)` (leaf; only the lock opening was re-read); a stalled client head write would block every broadcast, drop and restore. Mock only | minor, not shown by reading |
| L3-4 | `+layout.svelte:360` | `streamState` is `offline` beside the onboarding or listener-off view | the notice would draw there; whether the state is `offline` in those views needs a run | minor, not shown by reading |

**Layer 3 not shown by reading:** L3-3 (whether `events()` blocks on the head write) and L3-4 (whether `streamState` is `offline`
beside onboarding or listener-off); the leaf also names `assertTimeoutPreemptively(2 s)` around `events.next()` as a possible
load flake (`MockRuntimeEngineTest.java:358`).

**Layer 3 verdict:** findings — 2 minor, 1 info, 2 not shown by reading. No blocker or major.

### Conformance to the Project's Own Rules

| Rule source | Rule | Verdict | Evidence |
|-------------|------|---------|----------|
| CLAUDE.md § Web Standards | no `innerHTML` / `{@html}` with untrusted text | conforms | none in the diff; the notice renders through `{expression}` (`ErrorState.svelte:56-68`) |
| CLAUDE.md § Web Standards | no arbitrary timer wait in a test | conforms | `chrome.spec.js` waits on conditions (`STREAM_OFFLINE_NOTICE_TIMEOUT_MS`); no `waitForTimeout` |
| CLAUDE.md § Web Standards | ES modules, flat ESLint | conforms | no CommonJS or `.eslintrc` added |
| CLAUDE.md § Code Standards | no generic `Exception` caught or thrown | conforms | `MockRuntimeEngine.java:8876-8880` catches `IOException` only |
| CLAUDE.md § Dependencies | no new dependency or plugin | conforms | no POM or package manifest in the 26 files |
| Spec Standing Constraints | svelte and modern-web skills applied | not_shown_by_reading | a skill load is not visible in a diff |
| Spec Standing Constraints | Sonar zero, Maven-only builds, ports 20040/20041 | not_shown_by_reading | narrative facts (see Routing) |

## Minors kept here (no deliverable)

Per the epic's `default` plan profile (Handling leftovers) minors and infos stay in the landing record.

| Finding | Severity | File:line |
|---------|----------|-----------|
| L1-2 spec lists a file read only that D2's Done-when edits | minor | `pm-web-e2e/tests/error-pattern.spec.js:112` |
| L1-3 spec silent on revoked, onboarding, listener-off | minor | `pm-web-app/src/routes/+layout.svelte:360` |
| L2-4 guards `isPaired && !isRevoked` untested (a cannot-fail guard, kept here: it guards states the spec never named) | minor | `pm-web-app/src/routes/+layout.svelte:360` |
| L2-5 notices-slot assertion is DOM order | minor | `pm-web-app/src/routes/layout.test.ts:1126` |
| L2-6 trailing empty line fails `format:check` | info | `pm-web-e2e/tests/chrome.spec.js:655` |
| L3-1 `Try again` unmounts and drops focus | minor | `pm-web-app/src/routes/+layout.svelte:364` |
| L3-2 assertive announce | info | `pm-web-app/src/lib/components/ErrorState.svelte:50` |

## Metrics and Anomalies

- Tokens: `unknown` (harness measured none; recorded as unobserved).
- Duration: not recorded in the message.
- Anomalies: the test-first red e2e run used the default ports 7420/5173 because the daemon dropped the env prefix (`maven-2026-12-15-182404.log`); every later e2e run used 20040/20041. Three bound expiries on full `verify` (300/635/1200 s) were continued with the split form. Local reruns of flaky existing tests: `pm-operator` `TuiScreenTest.levelChangeLeavesNoResidue`, `OverviewFullScreenTest.shouldFilterAndClearWithEsc`, `ConsoleSettingsTranscriptTest.machineSettingsClockMovedForward120Days`, and `pm-mock-runtime` `ChatProposalsTest` / `ChatReplyEventsTest` timing under load. One CI failure on an external Maven Central HTTP 429 (rerun green). The pattern of flaky `pm-operator` tests across all three lanes of this drain is recorded as a Watch in `epic.md`.

## Routing and Merge Behavior

- Review: required reviewer CodeRabbit reviewed head `6efc0e78` (two inline threads, both fixed and resolved: `b7f502b4` and `aca1558c`/`c3ffeef6`); Sourcery (optional) refused on its monthly quota and never gated. Re-read at 2026-12-16 with `runbook_lane review-gate --pr-number 867`: `unresolved_review_threads: 0`, `review_body_findings_total: 0`, `review_body_findings_handled: 0`, `merge_allowed: true`, `all_handled` — identical to the landing's numbers, no difference to classify. `review_body_findings_handled` is **not re-verified** (the lane's progress file is gone with its worktree).
- CI/merge: CI green on `489099aa` after one rerun of an external 429; merged through the merge queue; worktree and branch removed, `cleanup_owed=false`.
- Sonar: landing claims `sonar_open_new_issues=0`, gate `ok` (two rules, `java:S3776` and `java:S1117`, were fixed in `d977c3e4`). The orchestrator's own `read_open_issues` read for PR 867 returned `count_status: undecidable` (`head_revision_unavailable`: the PR analysis is no longer addressable after the merge); the claim is therefore **not re-verified** here, and is not recorded as a difference.
- Collisions with the other two lanes: none observed. PLAN-4 and PLAN-5 both listed `Chat.svelte`; PLAN-4 left it unchanged except the key rename and PLAN-5 did not touch it. The `Expected Surface` stays as declared.

## Reconciliation Actions

- [x] row `status` → `shipped` — `orchestrator queue --transition PLAN-4 --status shipped`
- [x] row `pr` stamped — `#867`
- [x] row `landing` stamped — `landings/PLAN-4.md`
- [x] row `plan_marshall_plan_id` stamped — `remove-live-indicator` (the sender's `{plan}`)
- [x] epic.md narrative reconciled against the queue rows (Queue annotations; Decisions entry of this drain)
- [x] watch opened: flaky `pm-operator` tests recurring in the lanes' CI and merge queue
- [x] resume anchor updated in `resume_anchor.md`
- [x] `queue-view.md` regenerated and committed with the row change

## Follow-Ups

Routing applied under the epic's `default` plan profile (Handling leftovers) and the operator's leftover rule of 2026-12-13:
no major, false claim or cannot-fail test of this landing becomes a deliverable without the operator's word, and no staged plan
fits the surface of the cannot-fail guards (`+layout.svelte`, `layout.test.ts`; no staged spec declares them).

- The two untested guards (L2-4) and the notices-slot assertion (L2-5) are registered with the other leftovers of this drain as Open Defect H2 in `epic.md`.
- `Try again` focus loss and the assertive announce (L3-1, L3-2) are minors and stay here; PLAN-8 (shell and missing states) touches the shell and may take them when it is built.
