# Landing Analysis: PLAN-27 — Tests, captures and traceability

epic: ui-improvements-2
workstream: WS-04
pr: #968 (part 1, merge commit `561138de3`, 76 files, +2663 −1317) and #979 (part 2, merge commit `1cdf12a30`, 97 files, +2872 −1098, merged 2026-12-26)

> Landing record, analysed 2026-12-26 (the operator: "analyze") from the pull requests, git, CI, SonarCloud and two read-only three-layer leaves, one per part. The landing message `rb-27-terminal-tests-captures-traceability-001` came afterwards (drained 2026-12-27); it confirms the reading and adds the points under _From the message_. Points marked CHECKED were re-read by the orchestrator at `cb0ce7ce8`; everything else is leaf-only or lane-reported. Nothing was run.

## Deliverable Fidelity vs Spec

| Deliverable (spec) | Verdict | Evidence |
|--------------------|---------|----------|
| D1 — tests that can fail | shipped-as-specified, for the places the pull request names | `TuiKeyRegistryTest`, `FakeRuntimeServerTest`, `OperatorGateScopeTest`, `PmOperatorProcessIT`, `TuiCapabilityIT` (leaf) |
| D2 — traceability and the watch | shipped-as-specified; the evidence of PM-DIST-1 is weak (L2-5) | seven rows, three watch entries deleted (leaf) |
| D3 — the capture sets | shipped; the new sets are nearly all 80x24 (L1-1) | seven `states-*.txt`, `ScreenCaptureKeysIT` (leaf, sizes CHECKED) |
| D4 — the test layers named | shipped; TE-287 was reversed later on purpose (L1-2), the list of exit codes is incomplete (L2-1) | `27-tui-testing.adoc`, `01-commands.adoc` (leaf) |
| D5 — keys no code uses | shipped-as-specified, 88 keys | `CatalogueReferenceTest`; the leaf searched all 88 in every module |
| D6 — the row layout | shipped-as-specified | `RowLayoutTest.reservedLeadingFactsStayWholeWhileTailIsCut` (leaf) |
| D7 — closed input and echo | shipped-as-specified | `DialogueSafetyTest`, `ProjectCommandTest`, `SecretReaderTest`, `DevicesD8Test` (leaf) |
| D8 — the entry of a secret | shipped-as-specified | `SecretReader`, `credentials remove` with its eight cases (leaf) |

## Three-Layer Analysis

- **Dispatch:** two read-only leaves, one per pull request.
- **Verdict:** no blocker, one major in code outside the spec. The deliverables are met.

### Layer 1 — Specified

| Finding | Claim | Verdict | Evidence |
|---------|-------|---------|----------|
| L1-1 (minor, CHECKED) | captures at 80x24, 120x40 and 200x50 | not met by the new sets | in `states-*.txt` 439 mentions of 80x24, 6 of 120x40, none of 200x50. They run only with `-Dpm.screens`, by hand |
| L1-2 (info) | TE-287: the documents say `client`, as the code does | reversed | #981 set them back to `harness`; the renaming is input of `ui-improvements-3` |

### Layer 2 — Implemented

| Finding | File:line | Effect |
|---------|-----------|--------|
| L2-1 exit codes incomplete | `doc/design/terminal-client/01-commands.adoc:297` | `q` in the hold dialogue (`HoldDialogue.java:112`) and in the findings review (`ReviewDialogue.java:101`) gives `0` (code CHECKED); the leaf misses both and other epic acts in the row |
| L2-2 false Javadoc (CHECKED) | `PmOperatorProcessIT.java:329` | says "beside the traces of an earlier one"; the leaf found none planted |
| L2-3 `web` alone is missing in the list of verbs that are no acts (leaf) | `01-cli-and-installer.adoc:61` | #968 made it one |
| L2-4 `web qr` still counts as an act (CHECKED) | `OperatorActs.java:86` | the spec's note of 2026-12-23 says it is none; older than #968 |
| L2-5 PM-DIST-1 | `Traceability.adoc:399` | `PmVersionTest` does not compare the three programs (leaf; the version case of `PmOperatorProcessIT` was not read in full) |
| L2-6 false sentences about credentials (CHECKED) | `02-operator-channel.adoc:16` | names `remove … --project`, which does not exist, and `System.console().readPassword()`, which nothing calls; says "never into a `String`" and later describes that conversion |

### Layer 3 — Correct

| Defect | File:line | Triggering input | Effect | Severity |
|--------|-----------|------------------|--------|----------|
| L3-1 The overview can start a runtime the operator stopped (CHECKED in the code, not run) | `OverviewFullScreenApp.java:2193`, `WorkActionsClient.java:878` | open an epic, go one level deeper, stop the runtime, press `r`, press `Esc` | the recovery repeats its reading every second; on an epic that reading uses `runtime(true)`, start on demand. `system.adoc:256`: the client never starts it by connecting again | major by the design, narrow in practice |
| L3-2 A malformed time ends the recovery (CHECKED in part) | `ProjectSummary.java:140`, `SnapshotRecovery.java:98` | `last_activity_at` that is no time | `✗ reconnecting` until the view is closed | minor |
| L3-3 A read that never answers is not repeated (leaf) | `UnixSocketHttpClient.open` | the runtime accepts and stays silent | `15-overview.adoc` promises a new read every second | minor |
| L3-4 One route that always answers 5xx keeps the whole view reconnecting (leaf) | `OverviewFullScreenApp.java:1202,1938` | such a route | as designed; everything is read again each second | minor |
| L3-5 The buffer of a secret is cleared on two kinds of failure only (CHECKED) | `SecretReader.java:112` | any other unchecked failure | typed characters stay in memory | minor |

**Layer 3 not shown by reading:** the captured screens, the timing of the recovery, everything that needs a run.

## Outside the spec

Disclosed: the overview's behaviour after a lost connection (`SnapshotRecovery`), the order of consent and prompt, localized time in `config consents`, the operator checks before a project is chosen. Not in the list of behaviour changes of #968: `web` alone is no longer refused under a marker, and `OperatorActs` judges the parsed line.

## Metrics and Anomalies

- Tokens: `unknown` (draft). Model `claude-opus-5-6`.
- A test limit was raised from 30 to 120 s after a red local build on a loaded machine (lane-reported).

## Routing and Merge Behavior

- Review: 23 and 18 threads, 0 open (CHECKED). CI at `1cdf12a30`: every workflow green (CHECKED). Sonar: 0 open issues on both (CHECKED).

## Follow-Ups

- L3-1 to L3-3, L3-5, L1-1 and L2-1 to L2-6: input of `ui-improvements-3`, for its plans of the terminal client. L3-4 is the design; nothing owed.

## From the message (drained 2026-12-27, lane-reported)

- States without a capture, because the mock has none: `store.move`, `cleanup.running`, `cleanup.completed`, `cleanup.residues`, `reports.all-read`. The web app has no screen for `store.unavailable`.
- The malformed time (L3-2) also concerns `ActivePlanSummary`, `ActiveEpicSummary` and `EndedWorkItem`.
- For the operator: a bundle entry the operator changed has no way out without `--force`, which the code does not have. It belongs to the verb `harness` of `ui-improvements-3`.
- The console says "Lost the connection to the runtime (unknown)" when the runtime names no reason. `OperatorGateScopeTest` needs ten minutes and more on a loaded machine.
