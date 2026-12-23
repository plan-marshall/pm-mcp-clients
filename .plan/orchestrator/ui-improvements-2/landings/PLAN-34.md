# Landing Analysis: PLAN-34 — The worker's activity as core writes it, and the web's keys pressed for real

epic: ui-improvements-2
workstream: WS-06
pr: #942 (merge commit `36b7db59`, 59 files, +4728 −1658), merged through the merge queue

> Landing record for one shipped plan, analysed 2026-12-23 (the operator: "analyze, land and emit"), from the inbox message `rb-34-worker-activity-wire-form-and-web-key-tests-001` (kind `landing`; a lead, checked against git, CI and the merged code) and one read-only three-layer leaf. Points marked CHECKED were re-read by the orchestrator at `13ac091b`; everything else is leaf-only.

## Deliverable Fidelity vs Spec

The lane counts 4 of 4 deliverables met. The reading agrees with the Done-when clauses; one sentence of Deliverable 3's text is not met on screen (L3-2).

| Deliverable (spec) | Verdict | Evidence |
|--------------------|---------|----------|
| D1 — the entry in `pm-api` and the mock is core's journal entry | shipped-as-specified | `ActivityEntry.java:274`, `ActivityEntryKind.java:67`, `ActivityEvent.java:57`, `MockRuntimeEngine.java:9065,9116`, both scenarios; `ActivityEntryTest.EachKind` and `Kinds`, `PlanViewScenarioTest:288,319,509` (closed members, raw types) can fail (leaf) |
| D2 — the terminal shows core's entry | shipped-as-specified; two sentences of the design document are false | `ActivityLines.java:67-214`, `WorkerActivityLevel.java:235`, `PlanCommand.java:624` (part CHECKED); literal lines in `en` and `de` (leaf) |
| D3 — the web app shows core's entry | shipped, the refusal of a connection is not visible | one reader in `client.ts:634`, rows in `display/activity.ts` (CHECKED), `PlanView.svelte:1461-1487` (CHECKED) |
| D4 — each key pressed on the real component, the documents | shipped-as-specified | `viewShortcuts.test.ts`, `TriagePage.test.ts:334,345`, `NavRail.test.ts:118,137`; `isAltOKey` is gone (leaf) |

## Three-Layer Analysis

- **Dispatch:** one read-only leaf for this landing — reason: a wire form across four modules and a comparison with core's schema.
- **Verdict:** layer 1 clean; layer 2 clean with one wrong cause in the message; layer 3 findings (2 majors in the web app, 3 minors, no blocker).

### Layer 1 — Specified

| Finding | Claim | Verdict | Polarity | Evidence |
|---------|-------|---------|----------|----------|
| L1-1 (info) | "the call it follows" does not say what holds for calls that overlap; the lane chose first in, first out | checked | none | the spec, Deliverable 2; `display/activity.ts` `resultsByCall` |

**Layer 1 verdict:** clean

### Layer 2 — Implemented

Unexplained: `NodeNarrative.svelte:182,227` renames `task.activity_link` without a change of behaviour (it never held the old form). Wrong cause in the message: it says a result can shift because its call left the journal's window; core cuts only `text` entries (`ActivityJournal.compact`, leaf), so the causes are a line core could not map, calls that overlap and a loss in the client. Red-run counts (20, 8 and 5 failed) were not verified.

**Layer 2 verdict:** clean

### Layer 3 — Correct

| Defect | File:line | Triggering input | Effect | Severity |
|--------|-----------|------------------|--------|----------|
| L3-1 The web drops the stream's `reset` and never notices a jump of `seq` (CHECKED) | `PlanView.svelte:1475-1487`, `:1963`; `06-event-catalogue.adoc:25` says the client reads again | the stream reconnects after the buffer overflowed or the runtime restarted, a `tool_result` among the lost entries | rows are missing until the task is opened again, and every later result of the attempt stands on the wrong call, so `failed · 4 KB` can stand on a command that succeeded. Dropping `reset` is older, the wrong pairing is new. How often: HYPOTHESIS | major |
| L3-2 The word of an entry's kind is only the accessible name of an icon (CHECKED) | `PlanView.svelte:2385-2393`; `plan_view.en.properties:103,107,108` | an `egress`, `signal` or `question` entry | the screen reads "connection to registry.example.org:443" for a REFUSED connection, "repeating: nudged" without "off track", "Q-014" alone. The unit tests read the `aria-label`, so they cannot see it | major |
| L3-3 The printed activity omits the gap and the server-only note, the document says both forms draw the same lines (CHECKED) | `PlanCommand.java:604-631`; `16-plan-view.adoc:117` | a journal with `gap_count` above 0 | a false sentence; the code is older | minor, false claim |
| L3-4 The document says the terminal opens the activity stream; no terminal code requests it (CHECKED) | `16-plan-view.adoc:122` | — | a false sentence; the level reads again on structural events only (leaf) | minor, false claim |
| L3-5 A `tool_result` without `result` does not use up its call, in both clients alike | `ActivityLines.java:99`, `activity.ts` `resultsByCall` | a faulty server only | the next result moves up one call | minor |

**Layer 3 not shown by reading:** how often L3-1 happens; the rows in a browser and at narrow widths; anything against `pm-mcpd`.

**Layer 3 verdict:** findings — 5

### Conformance to the Project's Own Rules

| Rule source | Rule | Verdict | Evidence |
|-------------|------|---------|----------|
| CLAUDE.md | no new dependency, no generic catch, no `{@html}`, no timer wait, no shim | conforms | leaf, in the parts read |
| CLAUDE.md | `Co-Authored-By` trailer | deviates | the lane says a session instruction forbade it |

## Minors kept here (no deliverable)

L3-5; the Javadoc of `resultsByCall` states the order of results as a fact; `die Runtime leerte sich` for `drain` reads oddly; `ActivityEntryTest` uses the end `submitted`, which core does not have; `ActivityEvent` has no production caller; the scenarios serve `gap_count: 0`, `server_only: false` and a `seq` without a jump, so no end-to-end test can show a gap; the head of the web's task stays at the first read while entries arrive.

## Metrics and Anomalies

- Tokens: `unknown` (Open Defects F, OD 1). Model `claude-fable-5-2`, effort `high`.
- Anomalies: the Playwright suite's 5 s page-load expectations failed twice under load, outside the change.

## Routing and Merge Behavior

- Review: CodeRabbit reviewed `fa3e81c5`; 4 of 4 threads resolved (re-read). 12 review-body findings handled by the lane's own count.
- CI/merge: main's workflows green at `36b7db59` (re-read).
- Sonar: the open count is `undecidable` for the tool (the head branch is gone); the lane's 0 is lane-reported.

## Follow-Ups

- L3-1 to L3-4: PLAN-35 Deliverables 1 to 3.
- To the owners: a call id in core's journal entry; the start of the activity stream (a cursor or `Last-Event-ID`); the wire form of the wrapper `TaskActivity` (`requests/REQ-7-contract-points-of-the-december-landings.md`, filed 2026-12-24 as A-1 and core message 008).
- PR #934 is superseded: its six files were reformatted here, and every line it adds is on main (re-read at `13ac091b`).
