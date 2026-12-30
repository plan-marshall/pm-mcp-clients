# Landing Analysis: PLAN-38 — Nothing typed is lost, a secret is never echoed, and the seventh phase has a name

epic: ui-improvements-2
workstream: WS-06
pr: #957 (merge commit `75d6bd3f`, 41 files, +1566 −165), merged through the merge queue

> Landing record for one shipped plan, analysed 2026-12-25 (the operator: "analyze, cleanup, condense, land and emit"), from the pull request, git, CI, the inbox message `rb-38-terminal-input-secret-and-sanity-check-001` (kind `landing`) and one read-only three-layer leaf. Points marked CHECKED were re-read by the orchestrator at `fce67e32`; everything else is leaf-only or lane-reported.

## Deliverable Fidelity vs Spec

The lane counts 5 of 5 deliverables met. The reading agrees.

| Deliverable (spec) | Verdict | Evidence |
|--------------------|---------|----------|
| D1 — a half-typed line survives | shipped-as-specified; the design's sentence is inexact (L1-1) | `ChatStreamFollower.java:507-525`; `keepsAHalfTypedLine` and four more (leaf) |
| D2 — the type `secret` | shipped-as-specified | `SecretReader.readAt`; `StateDialogueSecretTest`, `SecretReaderTest.echoIsOffBeforeThePrompt` (leaf). No operator act declares a `secret` yet |
| D3 — the highlight stays | shipped-as-specified | `WorkerActivityLevelTest.keepsItsNameAcrossATrim` (leaf) |
| D4 — the unstable tests | shipped-as-specified: a cause and a cure for each; the directory failure itself was not reproduced, as the lane says | `InterruptKeyTest`, `ConsoleWebVerbsTest`, `WorkChatDialogueTest` (leaf) |
| D5 — `sanity-check` in both clients | shipped-as-specified | catalogue, `PhaseLabel.svelte`, the mock (leaf) |

## Three-Layer Analysis

- **Dispatch:** one read-only leaf — reason: threads that read the terminal, and a secret.
- **Verdict:** layer 1 one inexact sentence; layer 2 clean; layer 3 no new defect, one older major beside D1.

### Layer 1 — Specified

| Finding | Claim | Verdict | Polarity | Evidence |
|---------|-------|---------|----------|----------|
| L1-1 (minor, new) | `19-actions.adoc` says the half-typed line stands in the next first line after the lines that were entered; the code offers one held line per first line, so it comes one message later | checked | refutes | `WorkChatDialogue.java`, the prefill of the first line (leaf); the sentence (CHECKED) |

**Layer 1 verdict:** findings — 1

### Layer 2 — Implemented

Every claim of the lane that was checked holds. Two of the lane's hypotheses are settled in its message: the lost `gamma` was the test's fault, and `awaitPrompt` was not the cause of the other.

**Layer 2 verdict:** clean

### Layer 3 — Correct

| Defect | File:line | Triggering input | Effect | Severity |
|--------|-----------|------------------|--------|----------|
| L3-1 An `Enter` meant for a message accepts a proposal (CHECKED; older) | `WorkChatDialogue.java:1461-1475` | the operator types while the role writes, the reply ends with a proposal, the next key is `Enter`, for example the empty line that sends a message | the change is accepted unread | major |
| L3-2 A secret longer than 64 characters leaves its first buffer unwiped (older) | `SecretReader.java:141` | such a secret | against the class's own Javadoc | minor |
| L3-3 A link whose `params` is no object is sent without parameters (older) | `StateDialogue.paramsOf` | a malformed link | sent instead of refused | minor |

**Layer 3 not shown by reading:** no test was run by the orchestrator; characters of several bytes and cut escape sequences in a half-typed line (the terminal library's code was not at hand).

**Layer 3 verdict:** findings — 3

### Conformance to the Project's Own Rules

| Rule source | Rule | Verdict | Evidence |
|-------------|------|---------|----------|
| CLAUDE.md | dependencies, generic catch, Generators, timer waits in new tests | conforms | leaf |
| CLAUDE.md | `Co-Authored-By` trailer | deviates | the lane says a session instruction replaced it |

## Minors kept here (no deliverable)

L3-2, L3-3; the mock's designer lists six phase units without `sanity-check` (`DesignerRegistry.java:82`) and `showroom.spec.js` walks six; an arrow key at the secret prompt adds its letters (PLAN-27 Deliverable 8 carries that); a line held in an old chat is offered in a new one; two fixed waits remain in `WorkChatDialogueTest`; the 500 ms join of the input thread.

## Metrics and Anomalies

- Tokens: `unknown`. The spec names Fable, the session ran on `claude-opus-5-6`, effort `high`.
- Anomaly: `StartScriptTest` failed once in CI with a directory that is not empty; the leaf found no cause by reading. A watch.
- The review gate counted 0 review-body findings where there were 11 (the known fault).

## Routing and Merge Behavior

- Review: two CodeRabbit reviews, 6 threads and 11 body findings, all answered, three declined with a reason. `89c9da6f`, `56c343e6` and `85aa6de2` were seen by no reviewer.
- CI: the five workflows of `main` green at `75d6bd3f` (lane-reported; Integration Tests and Native Image CHECKED).
- Sonar: 0 open new issues, 97.5 % new coverage (lane-reported and in the bot's comment).

## Follow-Ups

- L3-1 and L1-1: PLAN-39. `StartScriptTest`: a watch in `epic.md`.
