envelope_version=1
sender_type=plan
sender_id=rb-ui3-15-printed-output-and-refusals
epic=ui-improvements-3
kind=landing
created=2026-12-31T21:42:54Z

```landing-facts
schema=landing-facts/1
plan_id=rb-ui3-15-printed-output-and-refusals
epic=ui-improvements-3
pr=#1087
merge_state=merged
cleanup_owed=false
deliverables_total=8
deliverables_done=8
total_tokens=unknown
harness=claude
model=claude-fable-5-2,claude-opus-5-6
effort=not-named
plugin_version=0.1.2369
steps=setup:done,implement:done,build-gate:done,self-review:clear,pr:done,reviews:done,merge:done
unresolved_review_threads=0
review_body_findings_total=3
review_body_findings_handled=3
sonar_open_new_issues=0
```

## Deliverables

Nine pull requests, each at most 90 files, cut along the history: #1053, #1056, #1058, #1069, #1076, #1078, #1082, #1084, #1087.

1. One writer for printed lines: #1053, rest #1084. CR2-126 could not be reproduced through the verb; the test red before the repair is at the writer (`PrintedOutputWrapTest`), `AnswerChatTest` passes on the old code too.
2. Pairing, addresses, web verbs: #1076. CR2-295 is not true as written. CR2-043: printed verbs only; the full screen goes to PLAN-UI3-16. CR2-263: against the mock only.
3. Printed status, system, reports, trees: #1058, rest #1082, #1084. CR2-046: the sentence row of the full screen goes to PLAN-UI3-16. CR2-111, 266, 267: limited by what the runtime serves (Residue).
4. Refusals and the exit-code table: #1069, rest #1082, #1087.
5. Runtime verbs: #1076.
6. Help, results, weight: #1056, rest #1082, #1084, #1087.
7. Code audit: #1076, #1078, #1082, #1087. Not repaired: CC-062 (decided: listed in the design), CC-168 (→ PLAN-UI3-22), CC-172 (`@ArgGroup` would change the synopsis of about 14 verbs), CC-173, parts of CC-088 and CC-169.
8. Leftovers of PLAN-UI3-14: #1056.

## Hypotheses

- Cause and files of each finding: read again by sub-agents before the work. All open as described except CR2-295 (not true: #979 removed the sentence of the design) and five that were partly repaired. CR2-126 could not be reproduced through the verb.
- "The pull request stays at about 80 files": refuted. The plan changed 280 files, so it landed in nine parts.
- Surface: every file named was touched except `InstructAction`, `ReadReportsResponse`, `SystemWindow`, `error.*.properties`, `OperatorStateDirectory`, `StartAnswers`, `RowLayout`, `RuntimeActDialogueTest` and `states-reports-system.txt`, which the findings cite as evidence; the repairs are in the code that calls them.

## Findings

- Final head of #1087, `e0b870bfc`: `verify -Ppre-commit` green with nothing rewritten, 11142 tests; 236 integration tests of `pm-operator`, 0 failures, 10 skipped (native only); Sonar 0 open. All five workflows of the merge commit `a32afaee2` on `main` are green and the snapshot is deployed; Native Image needed one rerun, since Maven Central refused the download of Maven five times (run 53038025984).
- JLine 4.7.1 reads `\E[M` as a key and turned `main` red after #1056; repaired with #1058, not reported upstream.
- `plan <id> --watch` prints once, before this plan too, while `16-plan-view.adoc` promises that it follows. The help says so now.
- The job `integration-tests / test` has a limit of 20 minutes and takes 12 to 18. The merge queue dropped #1084 for it on a slow runner, with every test green (run 53019247156).
- Unstable tests, not from this plan: `ChatProposalsTest`, `AnswerLosesNothingTest.eventsNotAnswered`, `PmOperatorProcessIT.enrolHarnessRefusesWithoutTerminal`; under load `PmConsoleTest.keepsRetryIntervalAfterAStreamFailure`, `ActionsFullScreenTest.pmTuiInterruptEndsTheVerb`, `OperatorDialogueAndCommandRolesTest.needsCommandCarriesRoles`.

## Decisions taken without asking

- Nine parts instead of one pull request; a merge with `-X ours` after each squash, checked against main's own diff.
- No `Co-Authored-By` trailer: the session's instructions forbid attribution lines.
- Where no width is known (no terminal, no `COLUMNS`) a printed line stays whole. `03-dialogues.adoc` says so. The height of a shell is not measured without `LINES`.
- A line that is wrong is refused (exit 2) before the project selector and the operator checks; `OperatorGateScopeTest` changed its expectation. In the console, verbs that check only in `call()` still meet the checks first.
- Exit 4 for a bare `pm-operator` without a terminal; `plans` and `--tui` without one print the same line. A group verb alone, and `cleanup --all` alone, are refused with exit 2.
- `status --ended --watch` prints once. A watch runs until Ctrl+C.
- `web open` asks before it opens the listener. The QR code for the local network is left out where it does not fit.
- Consent kinds are no closed set any more (the runtime names them): an unknown word exits 1, not 2. #1077's withdrawal by id replaces the retry after a conflict. A stopped consent of a verb without `--consent` names that verb's command.
- `questions`: the scope gives way to the width; `reports` and `needs`: the subject. `web devices`: pairing and last use on a line each on a narrow terminal.
- Cleanup says "let go" in hints and help too, as #1080 does. `web --help` lists the ways in in another order, since the list is derived.
- `DecisionVotes` taken out of `AnswerCommand` for Sonar. Two unstable older tests corrected.
- Three findings of #1069's third review were answered there and repaired in part 5.
- Commits after the last CodeRabbit review of each part, which no reviewer read (the repairs of that review, merges of `main`, formatting): #1053 after `80ef6668a`, #1056 after `e2ec883c9`, #1058 after `050ff9960`, #1069 after `4fdd828d2`, #1076 after `a080dfa8d`, #1078 after `c57077255`, #1084 after `d42eaa56b`, #1087 after `6b74ce5cf`. #1082 was read to its final head. CodeRabbit allows one review per hour.

## Questions asked

1. CR2-394 → closed branch only. 2. Hold of an epic, `end_plan` → the epic stays held. 3. CC-064 → listed in the design. 4. CR2-210/CC-023 → left out, and said so. 5. Merge order of #1081 and #1082 → #1081 first.

## Open questions for the operator

- `plan --watch`: build it as the design says, or drop the option?
- Cleanup durations: one retry with `--yes`, then a refusal. Is one enough?
- `plan settings --set` together with `--remove`: refuse it?
- Consent kind: exit 1 for unknown or ambiguous, 2 for blank. Right?
- `credentials migrate` has no `--consent`; `runtime start` says "since 14:13" without the day; an absent `web.open` counts as closed; `web disable` without an answer counts as success; a count of 0 reads as no count. Leave each as it is?

## Residue

- An address refused at the first start stays in the pairing: `web copy` and `web qr` still hand it out. `WebAddress` refuses a host with an underscore.
- `reports --json --project ? read` prints the human line, `reports --json read` the document; both exit 2. A blank `--plan` exits 1.
- 22 command classes outside `plan`, `web`, `runtime`, `epic` have options in English in the German help. `-h` is missing on some sub-verbs.
- `PlanCompletionLevel` labels in the full screen; hidden items widen the cleanup columns; the name column of `reports` has no limit; `PrintedWatch` prints the exception's text when the runtime dies during a reprint.
- `PrintedLines.wrap` and `ProjectSelector.rewrite` stand at complexity 15, the limit.
- Asked of the runtime's owner: `upgrade_step` and `upgrade_withdrawable` in the status; `plan_id` on an epic's hold, and an epic that stays held; the overridden value beside `overrides`; 404 for the actions of an unknown plan; the routes of the roles; `already_answered`; the members of the answer to `PUT /api/v1/web`; `subject_id` on an epic's hold; the shape of `drain_remaining_items`; a pairing `url` that is always http or https.
- The executor is at 0.1.2369, the lane at 0.1.2371 (within the ten versions the owner allows).
- Sourcery refused every part (quota, 2500 lines).

### What the runbook missed

- Stacked parts: after a squash merge, `-X ours` can drop a key or duplicate methods without a conflict (`GermanHelpTest` in #1087). Compare the merge with the tested head every time.
- Sonar rules not in the runbook's list that cost rounds: S110, S3398, S1172, S1612, S5785, S6539, S3516. The fixes of a review bring new findings themselves (S8786, S6885).
- A clean merge of two parts can still hold a joint defect; reviewing the upper parts early saved gate rounds.
- A test can be red for the wrong reason: read the text of the failure. Three were.
- A session that holds the queue and waits for its user in silence cost 2.5 hours; an agreed order by message cost nothing.
- Local builds of a plain worktree run only `in_process`; `+` and commas in `-Dtest` select nothing.
