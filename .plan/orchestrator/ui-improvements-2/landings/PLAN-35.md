# Landing Analysis: PLAN-35 — Live activity after a loss, the visible word, and a started epic in the mock

epic: ui-improvements-2
workstream: WS-06
pr: #951 (merge commit `c2b1d23e`, 26 files, +2204 −105), merged through the merge queue

> Landing record for one shipped plan, analysed 2026-12-24 (the operator: "analyze landed. cleanup, condense, handle-open. land and emit"), from the pull request, git, CI, the inbox message `rb-35-live-activity-and-mark-leftovers-001` (kind `landing`, `complete: false` for the token count only; drained after the record was written, nothing in it changes a verdict) and one read-only three-layer leaf. Points marked CHECKED were re-read by the orchestrator at `c2b1d23e`; everything else is leaf-only or lane-reported.

## Deliverable Fidelity vs Spec

The lane counts 4 of 4 deliverables met. The reading agrees.

| Deliverable (spec) | Verdict | Evidence |
|--------------------|---------|----------|
| D1 — the web reads the activity again after a loss | shipped-as-specified | `PlanView.svelte:1535-1645` (CHECKED): `reset` and a jump of `seq` cause one read beside the open stream, entries meanwhile are held and merged by `seq`; 10 tests in `PlanView.test.ts` (leaf) |
| D2 — the word of an entry's kind is visible | shipped-as-specified | `PlanView.svelte:2571-2576`; 14 kinds in the unit test, `plan-view.spec.js` at 1440 and 390 px (leaf) |
| D3 — the terminal's level is live, the printed form names its notes | shipped-as-specified; one sentence of the design document is not fully true (L3-2) | `WorkerActivityStream.java:95-175` and `OverviewFullScreenApp.java:1984-2030` (CHECKED), `PlanCommand.java:624-634` (leaf) |
| D4 — a started epic in the mock, the hint | shipped-as-specified | `MockRuntimeEngine.java` `startedEpicRows`, `gateAllows`, the refusal `409 enrolment_root_conflict`; `IdentityMarkScenarioTest` (leaf) |

## Three-Layer Analysis

- **Dispatch:** one read-only leaf for this landing — reason: a stream with threads in the terminal, a re-read with races in the web app, and the mock.
- **Verdict:** layer 1 clean; layer 2 clean with one wrong cause in the lane's residue; layer 3: no blocker, no major, 3 minors.

### Layer 1 — Specified

| Finding | Claim | Verdict | Polarity | Evidence |
|---------|-------|---------|----------|----------|
| L1-1 (info) | "the form the mock already uses" for an enrolled project does not exist; the lane chose a code `pm-api` has | checked | corrects the spec | lane and leaf agree |
| L1-2 (info) | the spec does not say what happens to held entries when the re-read fails; the two clients chose opposites | checked | none | `PlanView.svelte:1574-1578` (CHECKED), the terminal leaves the entry out (leaf) |

**Layer 1 verdict:** clean

### Layer 2 — Implemented

Parts the spec does not name, all explained in the pull request: the registration of started projects, the guard of unenrol, `running_since` of a started epic, the removal of `activityFollow`. Wrong cause in the residue: the terminal's selection is kept by an id that carries the entry's index (CHECKED, `WorkerActivityLevel.java:42,333`), so a note above does not move it; dropped older entries do.

Tests that check less than their names say (info): `LiveActivity.asksOnceForAStreamThatIsNotServed` and `WorkerActivityStreamTest.opensAgainAfterTheEnd` assert before a wrong reconnect could come; `countAndRowsAgreeForATitleOfTheScenario` and `createdEpicIsCountedWhereItIsARow` pass without the feature. In each case another test proves the feature, so none is a test that cannot fail alone in charge of a claim.

**Layer 2 verdict:** clean

### Layer 3 — Correct

| Defect | File:line | Triggering input | Effect | Severity |
|--------|-----------|------------------|--------|----------|
| L3-1 The web appends the held entries when the re-read fails (CHECKED) | `PlanView.svelte:1574-1578` | a lost result, then `reset`, a later `tool_result`, and a failed read | the result can stand on the wrong command until the next accepted read of the plan; the old symptom, now only after a second failure | minor |
| L3-2 The selection moves when the journal dropped older entries (CHECKED) | `WorkerActivityLevel.java:333`, `TuiViewStack.java:68-87`; `16-plan-view.adoc:123` says it stays | a re-read whose journal starts later | the highlight stands on a later entry; opened entries are safe | minor |
| L3-3 The terminal connects again every second without a back-off (CHECKED) | `WorkerActivityStream.java` `follow` | a stream that ends at once with 200 | about three reads a second while the level is shown. Whether `pm-mcpd` ends the stream of an ended task that way: HYPOTHESIS, it serves no activity route | minor |

**Layer 3 not shown by reading:** no test was run by the orchestrator; the daemon's behaviour; the rows at 390 px with long German words.

**Layer 3 verdict:** findings — 3

### Conformance to the Project's Own Rules

| Rule source | Rule | Verdict | Evidence |
|-------------|------|---------|----------|
| CLAUDE.md | no new dependency, no generic catch, no `{@html}`, no timer wait, no shim | conforms | leaf, in the parts read |
| CLAUDE.md | `Co-Authored-By` trailer | deviates | the lane says a session instruction replaced it |

## Minors kept here (no deliverable)

L3-1 to L3-3; the web draws an entry without a position twice after a read; the terminal appends the entry that showed a jump although the answer ends below it; the mock's decomposition routes accept two projects only; a released project's started epic is not ended, and scenarios served from fixtures still list it; the refusal "enrolled already" ignores a released project; the comment of `StartRegistry.openFollowUp` is out of date; no test for the guard against another task's failed read. One look back when the daemon serves the route: L3-3.

## Metrics and Anomalies

- Tokens: `unknown` (Open Defects F, OD 1). Models `claude-fable-5-2`, then `claude-opus-5-6` (the Fable limit), effort `high`.
- Anomalies: `ConsoleWebVerbsTest.anExpiredCodeIsNotShownAsValid` failed once in the pull request, `InterruptKeyTest.takesOneKey` failed the first build of the merge commit on `main`; both are PLAN-33's and outside this change. The lane's review gate counted 0 review-body findings where there were 3 (the known fault of the gate).

## Routing and Merge Behavior

- Review: one full CodeRabbit review at `b5c7d28b`; 9 of 9 threads resolved (CHECKED). 3 review-body findings answered; one thread was resolved by the lane although CodeRabbit asked for one more test. Sourcery had no quota.
- CI/merge: `Maven Build` on `main` at `c2b1d23e` is red after two attempts, neither for this change: the first on `InterruptKeyTest.takesOneKey`, the second before anything was compiled, because the download service of the Java 27 build (`api.adoptium.net`) answers 403, "temporarily offline" (CHECKED in the log). The snapshot of this merge is therefore not deployed yet. Theme Readability, Native Image, Integration Tests and Scorecard green (CHECKED).
- Sonar: 0 open new issues, 92.9 % coverage on new code (lane-reported and in the bot's comment).

## Follow-Ups

- The flaky terminal tests: Open Defects G25.
