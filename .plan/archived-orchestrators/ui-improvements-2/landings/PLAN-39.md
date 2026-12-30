# Landing Analysis: PLAN-39 — The clients follow the specified contracts

epic: ui-improvements-2
workstream: WS-06
pr: #980 (`7f0654b5a`, 100 files: Deliverables 1, 3, 6, 8), #996 (`7453784e0`, 77 files: 4, 7), #997 (`b66a200eb`, 100 files: 2, 5), #998 (`1545b9b91`, 33 files: completes 2), merged 2026-12-26 and 2026-12-27

> Landing record, analysed 2026-12-27 (the operator: "analyze, cleanup, condense, land") from the pull requests, git, CI, SonarCloud, the message `rb-39-clients-follow-the-specified-contracts-001` and three read-only three-layer leaves with disjoint deliverables. Points marked CHECKED were re-read by the orchestrator at `1545b9b91`; everything else is leaf-only or lane-reported. Nothing was run; no daemon serves these acts yet.

## Deliverable Fidelity vs Spec

| Deliverable (spec) | Verdict | Evidence (leaf) |
|--------------------|---------|----------|
| D1 — a refused start | shipped-as-specified; the web's adoption ignores the state (L3-7) | `StartDialogue.java:880-932`, `StartView.svelte:1037-1049` |
| D2 — revision and address of an answer | shipped-as-specified; printed short ids are the weak spot (L3-3, L3-5) | `AnswerCommand`, `DecisionView`, a test per scope |
| D3 — the speech role as in the state catalogue | shipped-as-specified | `SpeechRoleScenarioTest`, `SpeechRoleWalkTest`, `SpeechScreen.test.ts` |
| D4 — accept the remaining (with the answer R-1) | shipped, proven against test servers only; the name of a member differs from the contract (L3-1) | `WorkActionsClient.java:316`, `EpicView.svelte:907`, `/review` is gone |
| D5 — the answer dialogue and the held prompt | shipped-as-specified | `AnswerLosesNothingTest`, `HeldPrompt` |
| D6 — an unseen `Enter` | shipped-as-specified | `ChatReadBackTypeAheadTest` |
| D7 — the report's `detail`, a project's narrowing | shipped; the project view is tested on reports written by hand | `VoiceInput.test.ts`, `methods.ts` |
| D8 — the notice's command, `config show --machine` | shipped; notice and `needs` still differ for a plan's hold that also names its epic (L3-8) | `ConsoleNeedsNoticeTest`, `ConfigCommandTest` |

## Three-Layer Analysis

- **Dispatch:** three read-only leaves (1, 3, 6, 8; 4, 7; 2, 5) — reason: 310 files in four parts.
- **Verdict:** no blocker, four majors, one of them older than the plan. No path was found on which an outdated revision is accepted.

### Layer 3 — Correct

| Defect | File:line | Triggering input | Effect | Severity |
|--------|-----------|------------------|--------|----------|
| L3-1 An item of a review is read with `state`, the contract has `disposition` (CHECKED) | `ReviewItemResource.java:137`, `FindingsReviewModal.svelte:121`; contract `01-processes-and-transport.adoc:487` | a runtime that keeps to the contract | web: no open item, _Accept the remaining_ stays off; terminal: decided items are asked again | major against a daemon, invisible against the mock; the lane says so in its residue |
| L3-2 A drafted plan can be staged under another item (CHECKED in the code) | `ReviewDialogue.java:303`, `FindingsReviewModal.svelte:125,306` | draft a plan for F-3 in the web app, open the review in the terminal at F-1, `p`, `Enter`; or reload the page | the act names F-1. The contract's draft names no item: a question to its owner; the clients can keep the act off until then | major |
| L3-3 The line after a broken connection drops the scope (CHECKED) | `AnswerCommand.java:223`, `decisions.*.properties:196` | `answer A/Q-001 1` is taken, the connection breaks, B has a `Q-001` too | the line says "answer Q-001"; that now opens B's question, and with an option it answers it | major |
| L3-4 `answer <id> <option>` never confirms (CHECKED; older than the plan) | `AnswerCommand.java`, `submitAnswerPayload`; `04-console.adoc:158` | a costly or irreversible decision of one part | it is sent at once, the option is printed afterwards; the design has the confirmation "still shown" | major |
| L3-5 A short id is resolved when it is typed, not when it was shown (leaf) | `ConsoleNotice.java:613,647` | the question shown was answered elsewhere and another plan raises the same id | another decision is named; the design specifies the short form | minor |
| L3-6 A failed check of the local model loses the other methods chosen; the terminal does not keep "local" (leaf) | `SpeechRegistry.java:508`, `SpeechDialogue.java:155` | choose three methods, let the check fail | they have to be chosen again | minor |
| L3-7 The web ignores the state an adoption answers; the terminal swallows a refused one (leaf) | `StartView.svelte:1132`, `StartDialogue.java:1206` | an unexpected state, a refusal | the sources are shown without a word | minor |
| L3-8 Notice and `needs` print different commands (leaf) | `ConsoleNotice.java`, `onEpic`; `OverviewFormatting.java:1078` | a plan's hold whose item names its epic | `plan fix-relay` and `epic relay-hardening` | minor |
| L3-9 A machine's `settings.changed` does not read the machine's speech role again (leaf) | `runtime.ts:1869` | another device withdraws a method | it stays offered until the next reload | minor; PLAN-40 Deliverable 3 |
| L3-10 A waiting read-back is not shown when the terminal's review is opened again (leaf) | `ReviewDialogue.java:150` | `e`, words, `q`, open again | accept and discard are not offered | minor |
| L3-11 The web drops typed words and note on any change of a decision (leaf, older) | `DecisionView.svelte:797,1010` | `decision.changed` while typing | what was typed is gone | minor |

**Still there:** PLAN-27's major, the overview that can start a stopped runtime. `watchedChat` in `WorkActionsClient` shows the repair.

### Layer 2 — False sentences (leaf)

`04-console.adoc:158` (the confirmation) and `:127` (one derivation), `14-transcripts-decisions.adoc:194` ("shows it only while it is still open"), `onboarding-steps-4-7.adoc:116` ("stays chosen", true of the web only), `19-actions.adoc:446` and `shared/work-actions.adoc:380` (`h) chat` asks its scope; it opens the epic's chat), `machine-settings.adoc:221` ("refreshes the store").

## Questions to the contract's owner

1. The draft and the read-back of a review name no item (L3-2).
2. `commit_refused` is a fact in the specification; both clients read it from the member `start`, the mock writes both.
3. `POST …/chat/turns` names no chat: a message on its way reaches a chat that replaced the one it was written for (lane).
4. `<scope_id>/<question_id>` does not say the kind of the scope; two projects can hold a plan and an epic of one id (lane; very unlikely).

## Metrics and Anomalies

- Tokens: `unknown`. Model `claude-opus-5-6`. Four parts instead of two.
- Commits no reviewer saw: three of #996, one of #997, two of #998 (lane-reported).

## Routing and Merge Behavior

- Review: 22, 8, 19 and 5 threads, 0 open (CHECKED). Every workflow of the four merges is green (CHECKED). Sonar: 0 open issues on all four (CHECKED). Two parts have exactly 100 files.

## Follow-Ups

- L3-1 to L3-8, L3-10, L3-11, the false sentences and the four questions: input of `ui-improvements-3`. L3-9: PLAN-40 Deliverable 3.
