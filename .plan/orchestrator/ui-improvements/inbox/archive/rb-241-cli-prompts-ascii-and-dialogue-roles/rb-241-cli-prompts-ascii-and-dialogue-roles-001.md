envelope_version=1
sender_type=plan
sender_id=rb-241-cli-prompts-ascii-and-dialogue-roles
epic=ui-improvements
kind=landing
created=2026-12-07T14:44:47Z

```landing-facts
schema=landing-facts/1
plan_id=rb-241-cli-prompts-ascii-and-dialogue-roles
epic=ui-improvements
pr=#753
merge_state=merged
cleanup_owed=false
deliverables_total=3
deliverables_done=3
total_tokens=unknown
harness=antigravity
model=unknown
effort=unknown
plugin_version=0.1.0
executor_version=0.1.2248
steps=setup:done,implement:done,build-gate:done,self-review:clear,pr:done,reviews:done,merge:done
unresolved_review_threads=0
review_body_findings_total=0
review_body_findings_handled=0
sonar_open_new_issues=0
step.sonar-roundtrip.open_issue_rules=none
step.sonar-roundtrip.quality_gate_status=ok
```

guard: none on this harness (unenforced)

## 1. Deliverables

- **Deliverable 1 (prompts, `printAbove`, `FindCommand` field/echo, OSC titles/notifications, and `TuiScreenDriver` too-narrow line convert under `LANG=C`)**:
  - Done-when 1 (test per named path asserting every emitted byte < `0x80`): `met` — `order: test-first`, red run `1296860f` (`53` passed, `18` failed in `AsciiOutputPromptsTest`, `OverviewExplorerKeysTest`, `TuiScreenDriverTest`, log `pm-operator/maven-2026-12-06-225458.log`, job `1835f6d183a848d6923e425b3d536baf.log`), fixed at `94f2a3aa` (`96/96`, log `pm-operator/maven-2026-12-06-230150.log`) + `1ec6837d` (`18/18` in `AsciiOutputPromptsTest`) + `13ca27f5` (backspace width under `LANG=C` and streaming delta check); recorded in PR #753 **Test evidence**.
  - Done-when 2 (no unconverted `Glyphs.CHEVRON` / `▶` reaching `readLine` or `printAbove`, plus JLine finding): `met` — `order: none`; confirmed JLine does not substitute `›` or `▶` (`AsciiOutputPromptsTest.jlineDoesNotConvertGlyphsOnDumbOrAsciiTerminal`), routed every named path through `AsciiOutput.text` / `StartPrompt.ascii` / `TuiLayout.text` (`94f2a3aa`, `1ec6837d`, `08cfb10d` adding `✎ -> *` in `Glyphs.FALLBACK`).
- **Deliverable 2 (one `LANG=C` case per named source and printed path)**:
  - Done-when 1 (`langCRendersAscii*`, `OverviewCommandTest.langCPrintsAsciiOnEveryPrintedPath`, `AsciiOutputTest`): `met` — `order: test-first`, red run `505db263` (logs `pm-operator/maven-2026-12-06-232321.log`, `pm-operator/maven-2026-12-06-232742.log`), fixed at `afcbeabb` (`18/18` + `13/13`, IT `1/1`), expanded in `13ca27f5` (`WorkActionDialogue.run` directly and `TuiCapabilityIT` split across 3 IT methods); recorded in PR #753 **Test evidence**.
  - Done-when 2 (count parity): `met` — `order: none`; named sources count (`9`: `StartRenderer`, `StartPrompt`, `StartDialogue`, `ConsolePrompt`, `ReviewDialogue`, `WorkActionDialogue`, `WorkChatDialogue`, `StateDialogue`, `ConsoleNotice`) equals verified `LANG=C` cases count (`9`).
- **Deliverable 3 (dialogue and printed-command `Style.Role` styling + `03-dialogues.adoc` update)**:
  - Done-when 1 (role assertions and `NO_COLOR` plain-text equivalence): `met` — `order: test-first`, red runs `5af43bd0` (`1` passed, `16` failed, log `pm-operator/maven-2026-12-06-234659.log`), `ab7bfae9` (`33` passed, `4` failed, log `pm-operator/maven-2026-12-07-004708.log`), `01cd1d11` (`36` passed, `6` failed, log `pm-operator/maven-2026-12-07-065452.log`), `c38d226a` (`22` passed, `2` failed, log `pm-operator/maven-2026-12-07-081358.log`), and `1a557257` (`43` passed, `2` failed, log `pm-operator/maven-2026-12-07-134036.log`), fixed across `a94408f4`..`26a79abf` + recorded PLAN-219 `start.state.by_others` as `Style.Role.MUTED`; recorded in PR #753 **Test evidence**.
  - Done-when 2 (`doc/design/terminal-client/03-dialogues.adoc:322` + doc checks): `met` — `order: none`; updated `:322` (`13ca27f5`, `3eb9ee9d`) to match code & exclusions, verified `docs review` (`0` issues), `asciidoc validate` (`0` errors, `1` pre-existing warning line 47), `asciidoc verify-links` (`32` valid links).
- **Per-head full gate & IT runs on pushed commits**:
  - `1ec6837d`: `verify -Ppre-commit` (`5954` passed, `default/maven-2026-12-07-061909.log`), `verify -pl pm-operator -Pintegration-tests` (`144` passed, `7` skipped native/Windows, `pm-operator/maven-2026-12-07-062627.log`).
  - `cf652434`: `verify -Ppre-commit` (`5960` passed, `default/maven-2026-12-07-073031.log`), `verify -pl pm-operator -Pintegration-tests` (`146` passed, `pm-operator/maven-2026-12-07-074956.log`).
  - `3eb9ee9d`: `verify -Ppre-commit` (`5981` passed, `default/maven-2026-12-07-081701.log`), `verify -pl pm-operator -Pintegration-tests` (`146` passed, `pm-operator/maven-2026-12-07-082648.log`).
  - `fd64de08`: `verify -Ppre-commit` (`5981` passed, `default/maven-2026-12-07-085056.log`), `verify -pl pm-operator -Pintegration-tests` (`146` passed, `pm-operator/maven-2026-12-07-085644.log`).
  - `45852509`: `verify -Ppre-commit` (`5981` passed, `default/maven-2026-12-07-131124.log`), `verify -pl pm-operator -Pintegration-tests` (`146` passed, `pm-operator/maven-2026-12-07-131706.log`).
  - `08cfb10d`: `verify -Ppre-commit` (`5983` passed, `default/maven-2026-12-07-134208.log`), `verify -pl pm-operator -Pintegration-tests` (`146` passed, `pm-operator/maven-2026-12-07-134628.log`).
  - `26a79abf` (final head -> merge commit `4ef04193452efd5796abf0f2fec63ed1bb151e94`): `verify -Ppre-commit` (`5983` passed, `0` failures, zero OpenRewrite diffs, `default/maven-2026-12-07-140049.log`), `verify -pl pm-operator -Pintegration-tests` (`146` passed, `0` failures, `pm-operator/maven-2026-12-07-140716.log`).

## 2. Personas and skills

- Setup / PR / Review / Merge: runbook-lane orchestrator workflow.
- D1: `persona-implementer`, declared `[pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-dev-java:java-null-safety]`, skills added: none.
- D2: `persona-integration-tester`, declared `[pm-dev-java:junit-integration, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing]`, skills added: none.
- D3: `persona-implementer`, declared `[pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-documents:ref-asciidoc, pm-documents:ref-documentation]`, skills added: none.
- Self-review: `self` subagents (`1236d5e3-d7fb-46a2-96fc-02beb243f69e` Round 1, `1b9c8c1b-227d-40a0-9eed-be47fb7b55d6` Round 2).

## 3. Hypotheses

- Refuted JLine auto-conversion on dumb/US_ASCII terminals (`StartPrompt.java:80-81`, `FindCommand.java:449,514`): US_ASCII replaces `\u203a` with `?` instead of `>` (`AsciiOutputPromptsTest.jlineDoesNotConvertGlyphsOnDumbOrAsciiTerminal`).
- Confirmed `ChatStreamFollower` CI timing race (`AsciiOutputPromptsTest.java` + `ChatStreamFollower.java`): `stripEnvelope` keeps flat SSE payloads and closing EOF before draining caused `printAbove` deltas to miss assertion.
- Confirmed `WorkChatDialogueTest` merge-queue failure (`WorkChatDialogueTest.java:1163-1166`): calling `virtual.endOfInput()` immediately after `virtual.type(...)` closed the PTY stream before `LineReader` read turn 1; awaiting `virtual.awaitOutput("you", ...)` before each turn input eliminated the race.
- Confirmed substring state leaks in printed renderers (`StateDialogue.java:308-310`, `FindCommand.java:229-236`, `ProjectsCommand.java:233-236`, `ReportsCommand.java:180-250`, `SystemCommand.java:211-310`, `SystemView.java:361-378`): fixed by scoping searches after location/path/extras prefixes, switching on `ReportKind`, matching `WorkerState` longest-first single-pass, and passing a dedicated `styleState` decorator to `SystemView.workerLine`.

## 4. Findings

- Self-review Rounds 1-2: fixed `FindCommand` blank line, `SystemCommand` German state tokens & `Runtime` prose, `RuntimeActDialogue` empty header, 3 `RefusalRenderer` call sites, `ChoicePrompt.ascii` javadoc, `FindCommand.readField` non-ASCII echo coverage (`ab7bfae9`, `ff4406a9`, `11bea71d`, `1ec6837d`), and `-Ppre-commit` formatting (`be29ceb0`). Round 3 clear.
- CodeRabbit (`PRR_kwDOVBOtss8AAAABco2NdA`, `PRR_kwDOVBOtss8AAAABcpo6-g`, `PRR_kwDOVBOtss8AAAABct7qOg`): all 16 inline threads (`PRRT_kwDOVBOtss7AfyzZ`, `PRRT_kwDOVBOtss7Afyze`, `PRRT_kwDOVBOtss7Afyzy`, `PRRT_kwDOVBOtss7Afyz7`, `PRRT_kwDOVBOtss7Afyz_`, `PRRT_kwDOVBOtss7Afy0D`, `PRRT_kwDOVBOtss7Afy0G`, `PRRT_kwDOVBOtss7Afy0K`, `PRRT_kwDOVBOtss7Afy0R`, `PRRT_kwDOVBOtss7Afy0U`, `PRRT_kwDOVBOtss7Afy0X`, `PRRT_kwDOVBOtss7AhVUI`, `PRRT_kwDOVBOtss7AhVUT`, `PRRT_kwDOVBOtss7AhVUj`, `PRRT_kwDOVBOtss7Aprv-`, `PRRT_kwDOVBOtss7AprwK`), 1 nitpick (`e51e97b362c8b7974652733d`), and 1 outside-diff item (`5feb5584a3eced7398a1667e`) fixed across `13ca27f5`, `3eb9ee9d`, `1a557257`, `08cfb10d` and all 16 threads replied & resolved.
- SonarCloud: cleared 13 smells on `1ec6837d` -> 2 on `cf652434` (`EpicCommand` `S107`/`S3457` fixed in `3eb9ee9d`) -> 1 on `08cfb10d` (`SystemCommand` `S3776` fixed in `26a79abf`) -> `0` open issues, `0` hotspots, `95.7%` new coverage, gate `OK` on `26a79abf`.
- CI / Merge queue: `1ec6837d` CI race fixed in `13ca27f5`; `merge_group` `47788767899` dequeued on pre-existing `WorkChatDialogueTest.streamEndFallsBackToPollingWithoutBlocking` stabilized in `dc7334e1`; `08cfb10d` `build (25)` hit single TOCTOU screen-read flake in `OverviewFullScreenTest.shouldFilterAndClearWithEsc:458`; final `26a79abf` passed all PR checks and merged via `merge_group` `47842774727` (`4ef04193452efd5796abf0f2fec63ed1bb151e94`).

## 5. Reviewers

- **coderabbit** (required, `review_complete_after_handling: true`): reviewed `1ec6837d` (`PRR_kwDOVBOtss8AAAABco2NdA`), `cf652434` (`PRR_kwDOVBOtss8AAAABcpo6-g`), `45852509` (`PRR_kwDOVBOtss8AAAABct7qOg`); `NEUTRAL` on subsequent push `26a79abf`. Standing review authorization holds: quota-limited, qualifying reviews on record, all 18 findings fixed across `13ca27f5`/`3eb9ee9d`/`1a557257`/`08cfb10d` and all 16 threads resolved, local gates + CI + Sonar green on `26a79abf`, `review-gate` `merge_allowed: true`.
- **sourcery** (optional): triggered after each push including `26a79abf` (`#issuecomment-7484705899`); `Sourcery review` skipped (`hard_quota`: diff > 150,000 characters).

## 6. Operator questions

- Question 1 (`ask_question`): *"PR #753 (head fd64de08) was dequeued from the main merge queue because merge_group run 47788767899 (build / build (25)) failed once in the unmodified pre-existing test WorkChatDialogueTest$StreamingReplyAndStop.streamEndFallsBackToPollingWithoutBlocking (WorkChatDialogueTest.java:1168: virtual.type + immediate endOfInput caused LineReader to exit on the first header before reading "one"). All PR #753 checks (build 25/27, integration-tests, SonarCloud 0 new-code issues, and review-gate with 0 unresolved threads) passed on fd64de08. How would you like to proceed?"*
  - Options: `(Recommended) Re-enqueue PR #753 on fd64de08 without modifying unrelated WorkChatDialogueTest`, `Stabilize WorkChatDialogueTest.streamEndFallsBackToPollingWithoutBlocking (test-first), re-verify gates, push, and re-enqueue`, `Stop now and file the landing message with merge_state=open`.
  - Selected: `Stabilize WorkChatDialogueTest.streamEndFallsBackToPollingWithoutBlocking (test-first), re-verify gates, push, and re-enqueue`.
- Free-text messages: `/plan-marshall-runbook-lane plan=.plan/orchestrator/ui-improvements/plans/PLAN-241-cli-prompts-ascii-and-dialogue-roles.md`, `continue` (context resumes).

## 7. Rule check

- `guard: none on this harness (unenforced)` (`guard_log: .plan/temp/guard.log`).
- `spec_source=ledger_worktree`, `spec_differ=false`, `executor-skew=match (executor_version=0.1.2248, lane_version=0.1.2248)`.
- All edits stayed in `.plan/local/worktrees/241-cli-prompts-ascii-and-dialogue-roles` until cleanup; explicit `git add` paths + `Co-Authored-By` trailers used throughout; no direct `gh`/`./mvnw`/shell file ops issued; mailbox read 4 times (all `count: 0`, `no_mailbox`); test-first commits kept (`1296860f`, `505db263`, `5af43bd0`, `ab7bfae9`, `01cd1d11`, `c38d226a`, `1a557257`; `dc7334e1` stabilized an existing intermittent test); 2 `self` subagents (`1236d5e3-d7fb-46a2-96fc-02beb243f69e`, `1b9c8c1b-227d-40a0-9eed-be47fb7b55d6`) ran cleanly.

## 8. Build server

- Preflight state: `ready`.
- Routing mechanism: all routed Maven builds used `daemon_longpoll` (`in_process_fallback`: 0; `degraded`: none). One `verify -Ppre-commit` job (`da5cef67df424bc7b67bd39368b30c67`) timed out at its explicit `1800s` bound across a session pause and was superseded by `a7a91dda32e34610ba9632e390df9876`, `37a769fa7edc4afab02bc1d897162fb3`, and `d3d95ecf47574afbb95629310648811d` (all green).
- Runtime stamp note: `resolve` returned `model=unknown`, `effort=unknown` for harness `antigravity`.

## 9. Residue

- None (`cleanup_owed=false`; worktree removed, local/remote branches pruned, `main` updated to `4ef04193452efd5796abf0f2fec63ed1bb151e94`). Pre-existing `doc/design/terminal-client/03-dialogues.adoc` line-47 list warning left untouched.
