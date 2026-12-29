# Landing Analysis: PLAN-40 — The clients name and read the events as the catalogue has them

epic: ui-improvements-2
workstream: WS-06
pr: #1024 (`69befaa40`, 152 files: Deliverables 1, 2, 4), #1027 (`4e895a7f7`, 65 files: 3, 7, web half of 5), #1031 (`3742d47e1`, 39 files: 6, 8, Java half of 5), merged 2026-12-28 and 2026-12-29

> Landing record, analysed 2026-12-29 (the operator: "analyze, cleanup, condense, land and emit") from the pull requests, git, SonarCloud, the message `rb-40-event-names-and-payloads-follow-the-catalogue-001`, the run's progress file and three read-only three-layer leaves, one per pull request. Points marked CHECKED were re-read by the orchestrator at `f96d5aa07`; everything else is leaf-only or lane-reported. Nothing was run; no daemon sends these events yet.

## Deliverable Fidelity vs Spec

| Deliverable (spec) | Verdict | Evidence (leaf) |
|--------------------|---------|----------|
| D1 — one name and one record per event | shipped-modified: the guard holds a literal table (the operator, 2026-12-27; ADR 002). The leaf compared 80 events with the catalogue in both directions: no difference at the merge | `EventName`, `EventCatalogueGuardTest` |
| D2 — the mock sends only what the catalogue has | shipped; a missing required member is not refused (L2-1) | `CatalogueEventsOverHttpTest`, `ScenarioLoaderTest` |
| D3 — the web app reads the catalogue's members | shipped as written, with L3-2 | `runtime.test.ts`, `ProjectExplorerView.test.ts:336`, `SettingsView.speech.test.ts:127` |
| D4 — the terminal reads the catalogue's members | shipped as written, with L3-1; that the transcripts are unchanged is not shown by reading | `ConsoleNeedsNoticeTest`, `SystemFullScreenTest`, `AnnouncedDecisionNoticeTest` |
| D5 — a result stands at its own call | both clients and the mock as specified; the profile half is without effect in a run (L3-6) | `ActivityLinesTest`, `activity.test.ts:324-358`, `ShippedProfileCallIdTest` |
| D6 — the pairing request names its verb | shipped-as-specified; added: a request with the other verb replaces an open code, as the pairing protocol has it | `PairingVerbTest`, `EntryScenarioTest` |
| D7 — what the microphone left | shipped-as-specified, (a) to (f) | `VoiceInput.test.ts:256,296`, `shortcuts.test.ts:164`, `voice.spec.js:219-230` |
| D8 — relations and error codes | shipped: 13 of 13 relations, all fifteen codes; the document has one more since 2026-12-28 (L2-2). (c) uses a random command instead of the printed one | `ApiContractTest`, `ErrorTextsTest` |

## Three-Layer Analysis

- **Dispatch:** three read-only leaves, one per pull request — reason: 256 files in three merges; #1024 had no bot review at all.
- **Verdict:** layer 1 findings; layer 2 findings; layer 3 findings. No blocker, six majors: two came with this plan (L3-1, L3-2), four are older (L1-1, L3-3, L3-4, L3-6).

### Layer 1 — Specified

| Finding | Claim | Verdict | Polarity | Evidence (file:line) |
|---------|-------|---------|----------|----------------------|
| L1-1 major (CHECKED) | The clients follow the stream the catalogue gives an event. False: `decision.*`, `state.*`, `report.*`, `tokens.changed`, `instance.changed` and others are on scoped streams only; console, overview and web app take live events from `/api/v1/events`. The mock sends every event there and hides it. Against a daemon that keeps to the catalogue no question, no report and no desktop notification is announced | checked | refutes | `PmConsole.java:1290`, `MockRuntimeEngine.java:3123`, `06-event-catalogue.adoc:82,89,127` |
| L1-2 | The line of a drain shrinks as each item ends (`system.adoc:239`). Core announces `runtime.draining` once (`runtime-start.adoc:762`), and no event says that an item ended; only the mock sends it again per item | not_shown_by_reading | none | `runtime.ts:1918`, `MockRuntimeEngine.java:13297` |
| L1-3 | The hypothesis of D5 asks whether one pointer reaches the id, not whether the line selects the kind (see L3-6) | checked | refutes | `claude.json`, `opencode.json` |

**Layer 1 verdict:** findings — 2; not shown by reading — 1

### Layer 2 — Implemented

| Finding | Evidence | Severity |
|---------|----------|----------|
| L2-1 A scenario event without a required member loads and is sent, although `05-mock-runtime.adoc:75` refuses it; three bundled events are of this kind (the check CHECKED, the three events by the leaf) | `ScenarioLoader.java:1265`, `running-work.json:7288,5255`, `reports-and-system.json:3227` | minor |
| L2-2 `credentials_file_invalid` (500, documentation #299) is in the document and in no file of the clients (CHECKED) | `ApiErrorCode.java:214`, `01-processes-and-transport.adoc:265` | minor |
| L2-3 The profile test proves the pointer and not that the line yields an entry (CHECKED) | `ShippedProfileCallIdTest.java:67-74` | minor |
| L2-4 "One `report.read` for all reports of a marking" is tested with one report only (CHECKED) | `ReportsScenarioTest.java:128` | minor |
| L2-5 The report calls ten message keys unread; `decision.outcome.withdrawn` is read (CHECKED) and must stay | `DecisionView.svelte:1040` | minor |
| L2-6 OpenCode's pointer was read from 2.6.7, the profile supports `>=1.0.0 <2.0.0` (CHECKED) | `opencode.json:40` | minor |

**Layer 2 verdict:** findings — 6

### Layer 3 — Correct

| Defect | File:line | Triggering input | Effect | Severity |
|--------|-----------|------------------|--------|----------|
| L3-1 The terminal does not follow `favourites.changed` (CHECKED; came with this plan, the mock sent `project.changed` before) | `OverviewFullScreenApp.java:152,1944` | the overview is open, the web app changes the favourites | the list stays as it was | major |
| L3-2 The items of a drain get lost in the tab that asked for it (CHECKED in the code; came with this plan) | `SystemView.svelte:367,374`, `runtime.ts:1896-1903` | `runtime.draining` arrives before the answer of the stop; the answer moves the epoch on and the running status read is dropped | banner and _Stop now_ name neither count nor items until the next event, against a daemon until the end | major |
| L3-3 A stream that comes back never reads the lifecycle (CHECKED; older) | `runtime.ts:545` | the stream is away while a drain ends or is withdrawn | the banner stays; _Stop now_ would stop a runtime that works normally | major |
| L3-4 The system page ignores `reset` (CHECKED; older) | `SystemView.svelte:241-300` | an upgrade, the restart, then `reset` instead of `runtime.upgraded` | the upgrade stands at its progress until the page is left, and the old web app does not load again | major |
| L3-5 The banner offers _Withdraw the stop_ for every drain (CHECKED; older) | `+layout.svelte:459` | a drain by a signal or the service manager | an act that can only be refused, against `system.adoc` | minor |
| L3-6 The shipped harness profiles map no tool call and no result (CHECKED against the recorded lines and core's `ActivityEventMapper`; older) | `claude.json:69-72`, `opencode.json:67-70` | any run with Claude Code or OpenCode | the tool rows are missing in both clients, and `call_id` is never read. A Claude call comes as `assistant`, its result as `user` without a size; OpenCode writes call and result in one line `tool_use` | major |
| L3-7 The cleanup page follows neither `cleanup.decided` nor `cleanup.done` (CHECKED; older) | `CleanupView.svelte:62` | another client decides the job | it stays offered and is refused | minor |
| L3-8 Most web views ignore `reset` (leaf; older) | `DecisionView`, plan, epic, overview, reports, settings | `reset` | stale until the next event | minor |
| L3-9 A decision that ended `cancelled` is told as answered (CHECKED; older) | `DecisionView.svelte:1151,1161` | its scope ends while its chat is open | a false sentence | minor |
| L3-10 The notice of a raised condition does not say which (leaf) | `ConsoleNotice.java:635` | `condition.raised` with `ci_red` | the line names the plan only | minor |

**Layer 3 not shown by reading:** how often a daemon sends `runtime.draining` before the answer (L3-2) and whether it replays `runtime.upgraded` to a client that comes back (L3-4).

**Layer 3 verdict:** findings — 10

### Conformance to the Project's Own Rules

| Rule source | Rule | Verdict | Evidence |
|-------------|------|---------|----------|
| CLAUDE.md § Code Standards | no generic exception, no suppression | conforms | the diffs |
| CLAUDE.md § Code Standards | input data from `Generators` | deviates, minor | literals in `CatalogueEventsOverHttpTest`, `AnnouncedDecisionNoticeTest` |
| CLAUDE.md § Web Standards | no `{@html}`, no timer wait, `svelte/store` stays | conforms | the diff of #1027 |
| CLAUDE.md § Dependencies | none added | conforms | no POM, no package file |
| Spec, Standing Constraints | the applied web guides are named in the report | deviates | none is named |

## Minors kept here (no deliverable)

- `ActivityLinesTest:81` and `ShippedProfileCallIdTest:103` cannot fail for what they claim; no test has a result before its call.
- `needsCommandCarriesRoles` compares real ages and fails when its runs cross a full hour of an item's age.
- The overview does not follow `runtime.drain_withdrawn`; two status reads of up to 5 s run on the thread of the stream.
- `doc/design/web-app/chat.adoc:224` states as present what a work package still plans (lane-reported).

## Metrics and Anomalies

- Tokens: `unknown`, not measured by the lane; it is the one required fact the message lacks (`landing-check`: incomplete).
- Models `claude-fable-5-2` and `claude-opus-5-6`. Three parts instead of two.
- Anomaly: part 1 merged without a bot review, on the operator's word of 2026-12-28.

## Routing and Merge Behavior

- Review: 0 open threads on all three (CHECKED 2026-12-29). Body findings 0, 5 and 13 (CHECKED); that all 18 are answered stands in the run's progress file and is lane-reported.
- CI/merge: the merge queue's runs of all three succeeded (CHECKED).
- Halt-answer provenance: none.
- Sonar: the gate is green on all three (CHECKED); #1027 has no issue on record. The open count can no longer be read after the merge; 0 is the lane's figure.
- Commits no reviewer saw: all of #1024, three of #1027, five and two merges of #1031 (lane-reported).

## Follow-Ups

Routed under the plan profile `default`: recorded, nothing staged without the operator's word.

- L1-1 to L3-10 and the lane's questions: input of `ui-improvements-3`, message `ui-improvements-2-orchestrator-002`, with a proposed plan for each.
- Questions to the owner of the contract, not filed: which stream a client follows for decisions and reports (L1-1); how a client learns that an item of a drain ended (L1-2); the members the designs show and the catalogue lacks; the wire keys `pm-api` chose itself; how a profile maps a harness whose call stands inside a message (L3-6). The lists are in the lane's message, findings 2 and 3.
