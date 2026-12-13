envelope_version=1
sender_type=plan
sender_id=rb-138-cli-chat-dialogue
epic=ui-improvements
kind=landing
created=2026-11-28T17:27:05Z

```landing-facts
schema=landing-facts/1
plan_id=rb-138-cli-chat-dialogue
epic=ui-improvements
pr=#612
merge_state=merged
cleanup_owed=false
deliverables_total=5
deliverables_done=5
total_tokens=unknown
harness=antigravity
model=unknown
effort=unknown
plugin_version=0.1.0
executor_version=0.1.2183
steps=setup:done,implement:done,build-gate:done,self-review:clear,pr:done,reviews:done,merge:done
unresolved_review_threads=0
review_body_findings_total=28
review_body_findings_handled=28
sonar_open_new_issues=0
step.sonar-roundtrip.open_issue_rules=none
step.sonar-roundtrip.quality_gate_status=ok
```

guard: none on this harness (unenforced)

## 1. Deliverables

- **D1 — The wire (`met`, `order: test-first`)**: `PlanCommandTest$PlanChatWire`, `EpicCommandTest$EpicChatWire` (`task-282`: 6 run, 6 failed before implementation; `task-372`: 421/421 and `task-381`: 167/167 passed after commit `d6f1e703e6e61123779ea2b60295b059efbba32e`). Removed `--message`, added `--no-input` (`exit 3`, `operator.actions.chat.no_input`), opened via `POST .../chat`, reused `client_turn_id` across retries, and wired `ActionSupport.chat` -> `WorkChatDialogue.run`.
- **D2 — Leaving and `new` (`met`, `order: test-first`)**: `WorkChatDialogueTest$LeavingCompositionAndNew` (`task-431`: 10 run, 10 failed before implementation; `task-495`: 359/359 passed after commit `45906d74d9b585ac63bc9be04c7d11929adbb5aa`). Empty first line / `q` / `v` / `Ctrl+D` leaves without closing the chat; returning reprints open proposals; `new`/`neu` prompts `control.chat.new_confirm.title`/`.body` and calls `POST .../chat/end` + reopen on `y`/`j`.
- **D3 — The reply as it is written, and `s` (`met`, `order: test-first`)**: `WorkChatDialogueTest$StreamingReplyAndStop` (`task-551`: 10 run, 10 failed before implementation; `task-716` passed after commit `984c79c19674c6e7ffb8f1139aaa3bd8602118a6`, strengthened for same-`turn_id` restart in `cb544ab5`, and extended with `streamEndFallsBackToPollingWithoutBlocking` in `84e90120`). Implemented `ChatStreamFollower` (SSE before `POST .../chat`, `printAbove`, `OutputSafety.stripControlSequences`, O9 `s`/`q`/`v`/held-line input, restart/failure notices, and `awaitReply` polling recovery).
- **D4 — The proposal, its refusals and ended work (`met`, `order: test-first`)**: `WorkChatDialogueTest$ProposalRefusalsAndEndedWork`, `ActionSupportTest`, `ControlDialoguesTest` (`task-876`: 11 failed / 80 passed before implementation; `task-943`: 345/345 passed after commit `c3ac5ad715531cc31c855f3cbb72548073c879dd`, strengthened with `overtakenStaysRejectOnlyAfterDeclinedNew` in `84e90120`). Handles `REFUSED` / `changed_since` reject-only mode, `lapsed`, `already_queued`, `applied` notices, and ended-work accept (`control.chat.follow_up.opened` / `follow_up_opened_no_project`) leaving without a second `plan add`.
- **D5 — Texts and evidence (`met`, `order: test-first`)**: `ChatDialogueIT`, `PlanChatIT`, `ScreenCaptureIT` `-Dpm.screens=PLAN-138` (`task-1062` failed before fixes; `task-1172` & `task-1206` passed 7/7 + 32 captures across `en`/`de` after `cb544ab5`).
- **Full-head verification across pushed heads**:
  - `cb544ab5`: `-Ppre-commit` (`d9d3a7614316413599bc81c41374fe0f`, 1090s, 0 issues), `-Pintegration-tests` (`40ea38dde40b45d8964616e76910ffc42`, 527s, 0 failures).
  - `5f55ee24` (CI timing fixes): `-Ppre-commit` (`7d6cf747c75943c9be2a0150bea448e9`, 846s), `-Pintegration-tests` (`31ec6ea0123843df9fba6d8cb8986108`, 335s).
  - `8df4b20c` (Sonar + coverage fixes): `-Ppre-commit` (`cb38d387fecf4ac6866708f9aa9020bf`, 476s), `-Pintegration-tests` (`377786b26b524b55814c8b8ba8a8e5f8`, 298s, 1161 ITs).
  - `84e90120` (CodeRabbit fixes): `-Ppre-commit` (`8ffb48df1af34735b19c2b49bbfa9d6b`, 905s, 5670 tests), `-Pintegration-tests` (`947589db05ba470988abd6dd97099ce8`, 442s, 1161 ITs).
  - `470e77fa` (post-`origin/main` merge head): `-Ppre-commit` (`23cf1681a8b2438ba1e542e7da6fe14f`, 1031s, 5669 tests), `-Pintegration-tests` (`70203e6fb924487fa57ed8ad936bf406`, 538s, 1161 ITs).

## 2. Personas and skills

- D1–D4 (`plan-marshall:persona-implementer`): loaded `pm-dev-java:java-core`, `pm-dev-java:java-security`, `pm-dev-java:junit-core`, `pm-dev-java-cui:cui-testing` (D2/D4 omitted `java-security` per spec).
- D5 (`plan-marshall:persona-module-tester`): loaded `pm-dev-java:junit-core`, `pm-dev-java:junit-integration`, `pm-dev-java-cui:cui-testing`, `pm-documents:ref-asciidoc`.

## 3. Hypotheses

- Confirmed: `WorkActionsClient.planVersion` fell back to synthetic `instanceVersion = 1` via `ProcessTree.fromJson` when `/process` omitted `instance_version`, and `liveSubjectProject` treated `ProcessTree`'s synthetic `"project"` placeholder as a real owner (`WorkActionsClient.java:622-650`). Fixed in `84e90120` by verifying the explicit JSON fields before delegating.
- Confirmed: `LineReader` PTY integration tests raced on earlier `"you  ›"` prompt occurrences in `ChatDialogueIT`; fixed with `awaitAfter` / `awaitLatestAfter` in `5f55ee24`.
- Confirmed: `WorkChatDialogue.sendTurn` invoked `client.awaitReply` even when `outcome.endedEvent() != null`, causing a 20s poll hang when `chat.ended` arrived; fixed in `84e90120`.

## 4. Findings

- **Self-review (`29126279`)**: Round 1 identified worker replacement same-turn-id restart, idle SSE queue drain before `postTurn`, live `/process` version precedence, `on_start` queued notice, full `chatReset` state clearing, and test alignment; all resolved in `cb544ab5`, confirmed clear in Round 2.
- **CI / SonarCloud**: Resolved Linux PTY timing race in `5f55ee24`; closed 34 SonarCloud issues in `5f55ee24`/`8df4b20c`; verified `0` open issues, `0` hotspots, `gate_status: OK`, and `81.5%` new coverage on final merge head `470e77fa`.
- **CodeRabbit (`PRR_kwDOVBOtss8AAAABa31kJw`, 28 findings)**: `24` fixed in `84e90120` (including inline thread `PRRT_kwDOVBOtss69ErtN` replied to & resolved), `4` declined with architectural/contract rationale (`minor-3`, `minor-5`, `minor-19`, `minor-26`); `review-gate` returned `merge_allowed: true` (`28/28`, `0` unresolved threads).

## 5. Reviewers

| Reviewer | Role | Status | Head reviewed | Trigger / Wait history |
| :--- | :--- | :--- | :--- | :--- |
| `coderabbit` | required (`quota_limited`, `review_complete_after_handling`) | reviewed | `8df4b20ceaa39435cb3222dd715509bef3c928d4` | Refusal at `12:06:25Z` (`IC_kwDOVBOtss8AAAABr3pDig`), quota refusal at `13:37:27Z` (`IC_kwDOVBOtss8AAAABr4qisg`), qualifying review `PRR_kwDOVBOtss8AAAABa31kJw` posted at `14:20:40Z`; all 28 findings disposed at `84e90120`, exempt on later heads via `review_complete_after_handling` |
| `sourcery` | optional (`quota_limited`) | skipped | none | Diff > 150,000 characters limit (`IC_kwDOVBOtss8AAAABr3pEGA`, `IC_kwDOVBOtss8AAAABr3pwFA`) |

Standing review authorization (`coderabbit`): covered `8df4b20c`; current merge head `470e77fa`; all 28 findings (`1` outside-diff, `26` minor, `1` inline thread) carry explicit dispositions (`24` fixed in `84e90120`, `4` declined) and `review-gate` reported `merge_allowed: true`.

## 6. Operator questions

none asked

## 7. Rule check

guard: none on this harness (unenforced)
- `resolve` read `spec_source: ledger_worktree` (`.plan/local/worktrees/_orchestrator/.plan/orchestrator/ui-improvements/plans/PLAN-138-cli-chat-dialogue.md`, no `spec_differ`); `executor-skew: match (0.1.2183 == 0.1.2183)`.
- No shell file writes, piping, or chained shell commands used; `git -C` / `execute-script.py` used throughout. Worktree `.plan/local/worktrees/138-cli-chat-dialogue` removed cleanly after merge, `feature/138-cli-chat-dialogue` pruned locally and remotely, and main checkout updated to `367647652a9813e736dc5b57e52e48b12e1edf41`.

## 8. Build server

- Setup preflight: `build_server: ready` (`marshalld` daemon active on `/Users/oliver/.plan-marshall/marshalld/socket`).
- Recorded routed jobs used `daemon_longpoll` serialization (`0` `in_process_fallback`): including `task-282`, `task-372`, `task-381`, `task-431`, `task-495`, `task-551`, `task-716`, `task-876`, `task-943`, `task-1062`, `task-1172`, `task-1206`, `task-1256`, `task-1301`, `d9d3a761`, `40ea38dd`, `7d6cf747`, `31ec6ea0`, `cb38d387`, `377786b2`, `4d50e5656af14ae28d0621ba2b03dbc0`, `03a7ff90d534483e92425d0e3509c32d`, `ccf468aa3ed54139b71b27263a9198e6`, `04903aa69b5b4138ad7c7e34a84cdbe1`, `14a70dcd030c4585aa589393eaa61e53`, `8ffb48df1af34735b19c2b49bbfa9d6b`, `947589db05ba470988abd6dd97099ce8`, `23cf1681a8b2438ba1e542e7da6fe14f`, and `70203e6fb924487fa57ed8ad936bf406`. No killed build jobs.

## 9. Residue

None. PR #612 merged as `367647652a9813e736dc5b57e52e48b12e1edf41`; worktree removed and branches cleaned up.
