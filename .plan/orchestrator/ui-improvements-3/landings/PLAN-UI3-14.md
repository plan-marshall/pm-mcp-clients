# Landing Analysis: PLAN-UI3-14 — What is done is what the person chose: acts, answers, reviews and the chat

epic: ui-improvements-3
workstream: WS-06
pr: #1030 (merge commit `b40aa9b9b`, 89 files), #1033 (`f96d5aa07`, 73 files) and #1038 (`6380b3b32`, 86 files), 2026-12-28 and 2026-12-29

> Landing record, analysed 2026-12-29 from the landing message, the descriptions of the pull requests and two read-only leaves (parts 1 and 2 together, part 3). Nothing was built or run. Points marked CHECKED were re-read by the orchestrator at `6380b3b32`.

## Verdict

All seven deliverables are shipped, two of them with declared gaps. No blocker, and no major that the plan brought. The leaves found no way in which an answer or an ending act is sent against the choice, twice, or to another plan. **One older major was found on the way:** every line reader drops backslashes. One claim is too strong: CR2-014 is met in part.

| Deliverable (spec) | Verdict |
|---|---|
| D1 — answers | shipped; CR2-014 in part (not declared) |
| D2 — acts that end something ask first | shipped; CR2-069 open (declared) |
| D3 — the answer after an act | shipped |
| D4 — reviews and the decomposition | shipped |
| D5 — the chat | shipped; CR2-133 only while the event stream lives |
| D6 — one end for every prompt | shipped; a refusal does not name every key that works (CR2-326) |
| D7 — the findings of the code audit | shipped; CC-123 open, CC-039, CC-114 and CC-121 in part (declared) |

## State of the pull requests

- Provider, read 2026-12-29: 0 unresolved threads on all three (22, 15 and 35 threads); findings in review bodies 4 of 4 handled, by the message.
- All runs on `main` at `6380b3b32` are green: Maven Build, Integration Tests, Native Image, Theme Readability Audit, Scorecard.
- `inbox landing-check`: `complete: false`, only `total_tokens` is `unknown`.
- Sonar: 0 open new findings by the message; not read again.

## Findings

| Finding | File:line | Goes to |
|---|---|---|
| **Major, older:** no reader sets `DISABLE_EVENT_EXPANSION`; JLine 4.7.1 drops `\` and expands `!!`, so `fix C:\temp\new` is sent as `fix C:tempnew` (CHECKED: no use of the option in the module, the bytecode of `LineReaderImpl.finish`; not run) | `StartPrompt.java:628,649`, `PmConsole.java:234` | PLAN-UI3-15, deliverable 8 |
| Minor, a claim too strong (CR2-014): an option with trade-off and consequence shows the trade-off only (CHECKED) | `AnswerCommand.optionDetail` | PLAN-UI3-15 |
| Minor, new: `plan resolve --act show_pr --no-input` prints and then stops with exit code 3 (CHECKED) | `HoldDialogue.java:220-245` | PLAN-UI3-15 |
| Minor, new: acts of a hold that cannot be undone ask without what follows; `end_plan` of an epic's hold names no plan (CHECKED) | `HoldDialogue.openQuestion` | PLAN-UI3-15 |
| Minor, new (a commit no reviewer saw): an event during a running check starts no second one, so a decision answered elsewhere can stay open (CHECKED) | `HeldPrompt.startCheck` | PLAN-UI3-15 |
| Minor: the web app asks before the next plan whenever the running count is unknown, against `work-actions.adoc` (CHECKED) | `WorkControlPanel.chooseEpic` | PLAN-UI3-7 |
| Minor, new: "cancelled" and "#n closed" are what the client assumed; the answer of the runtime is not read (CHECKED) | `WorkActionDialogue.java:410-419` | this record |
| Minor: Ctrl+C or Ctrl+D on the second line of a chat message drops the typed lines without a word (CHECKED in part) | `WorkChatDialogue.java:702-713` | this record |
| Minor: a stream that breaks while an open reply is followed leaves a partial text that looks finished | `WorkChatDialogue.java:482-489` | this record |
| Info: a toggle list takes `1 99 abc` as `1`; `--reason` with an act that does not end the plan is dropped; a failed terminal read in a free text has no clean refusal; the refusal example and one German line in `03-dialogues.adoc` differ from the code | `ChoicePrompt.java:688`, `HoldDialogue.java:277`, `StartPrompt.java:588` | this record |

By the profile `default` a minor stays in this record. The ones that go to a plan are in a file it changes, or correct a claim.

## What the message leaves to others

- **`over_scope`:** specified (`02-local-api-resources.adoc:210`) and built in the engine (`EpicNextWork`); what is missing is the daemon's route. No request to core.
- **CC-123** is not the runtime's: the contract gives the dependency of a part as a structure (`model-work/06-envelopes-questions-deadlines.adoc:140`), `DecisionPart.dependency` in `pm-api` is a text. Client work.
- **CR2-069** comes from our own mock: its second machine item in `running-work.json` links the bare plan; the contract has a link for each item.
- Still to be asked: Watches in `epic.md`.
- `find` and an id that equals a subcommand; the epic's _Plans at once_ in the web app: decided on 2026-12-29, `epic.md`, _Decisions_.

## Residue

Cleanup owed on the operator's word: the worktrees `ui3-14-what-is-done-is-what-was-chosen` and `ui3-14-red`, the local branch `fix/ui3-14-part-3-answers-acts-and-reviews` and the local tags `ui3-14-*`. Nothing in them is unmerged, by the message.

No test: the two "already" lines of `epic auto`; `--plan` kept in the printed answer command; `later` in the waiver line; "still held" after a declined consent; the chat's `sent` on the polling path; the mock's paths for an epic's hold. No request timeout in `RuntimeClient`; misaligned columns of `config documents`; the `accept-edit` table wraps at 80 (CR2-166, PLAN-UI3-15). `InterruptDialogueIT#reviewInterrupt` failed once locally and passed in CI.

## What later plans must know

- One prompt form: `ChoicePrompt` and `StartPrompt`. `q` and the end of the input end with 3, Ctrl+C with 130, `n` at a consent with 0. `--no-input` with every choice given sends without the consent; `19-actions.adoc` says so.
- `raise_scope` is gone; `over_scope` has one name in `pm-api`, the mock and both clients, and is false when absent.

## Claims of the descriptions

- Too strong: "fully met" for deliverable 1 (CR2-014) and 6 (CR2-326); "a refused input names exactly the keys that work"; "without a piece shown twice or lost" without a live stream.
- Not provable by reading: the red runs before the split into parts, the numbers of the test runs.
- About a dozen findings were not looked up in the code by the leaves (CR2-010, 019, 020, 105, 107, 116, 143, 145, 153, 156, 163, 361; CC-006, 074, 078, 189).
