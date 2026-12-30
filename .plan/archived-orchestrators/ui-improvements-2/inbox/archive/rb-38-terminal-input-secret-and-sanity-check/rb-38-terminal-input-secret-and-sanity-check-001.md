envelope_version=1
sender_type=plan
sender_id=rb-38-terminal-input-secret-and-sanity-check
epic=ui-improvements-2
kind=landing
created=2026-12-25T01:22:44Z

```landing-facts
schema=landing-facts/1
plan_id=rb-38-terminal-input-secret-and-sanity-check
epic=ui-improvements-2
pr=#957
merge_state=merged
cleanup_owed=false
deliverables_total=5
deliverables_done=5
total_tokens=unknown
harness=claude
model=claude-opus-5-6
effort=high
plugin_version=0.1.2304
steps=setup:done,implement:done,build-gate:done,self-review:clear,pr:done,reviews:done,merge:done
unresolved_review_threads=0
review_body_findings_total=11
review_body_findings_handled=11
sonar_open_new_issues=0
```

# Landing of PLAN-38

Merged as `75d6bd3f` (#957), the only pull request of the plan. The spec names Fable as the runner; the session ran on `claude-opus-5-6`. The executor was 0.1.2304 and the lane 0.1.2312, a difference of 8 in the last number, which the runbook allows.

## Deliverables

1. **Half-typed line: done.** The part typed when a reply ends stands in the next first line, behind the entered ones, and nothing of it is sent. `Ctrl+C` gives it up as before, also when the reply ends before the interrupt is handled. Tests: `WorkChatDialogueTest.halfTypedLineStandsInTheNextFirstLine`, and `keepsAHalfTypedLine`, `keepsAHalfTypedLineBehindTheEnteredOnes`, `ctrlCStillInterrupts`, `ctrlCAtTheEndOfTheReplyKeepsNothing` of `ChatStreamFollowerTest`.
2. **Type `secret`: done.** Read without echo and outside the history; the prompt names the field and is written only once the echo is off. A value outside its length is refused without being shown; a link with an unknown type, `list<secret>` or a type that is no string is refused before anything is asked. Tests: `StateDialogueSecretTest`, `SecretReaderTest.echoIsOffBeforeThePrompt`. No operator act declares a `secret` today: proven with links of the tests, not against the daemon.
3. **Highlight of the activity: done.** A row is named by its entry. Tests: `OverviewFullScreenAppTest.keepsTheHighlightOnItsEntry`, `movesTheHighlightToTheNearestEntry`, `WorkerActivityLevelTest.keepsItsNameAcrossATrim`.
4. **Unstable tests: done.** Each cause was provoked by a temporary change that is not in the pull request; all are faults of the tests.

   | Test | Cause | Proof | Cure |
   |---|---|---|---|
   | `InterruptKeyTest.takesOneKey` | the virtual terminal hands the key on from its own thread, later than the 20 ms look | input 60 ms late: fails every time | waits until the key is in the input |
   | `ConsoleWebVerbsTest.anExpiredCodeIsNotShownAsValid` | the test went on at the line with the validity while `web pair` still printed | 150 ms between the two prints: fails every time | waits for the text and the prompt after it |
   | `WorkChatDialogueTest.heldLinesAreKeptInOrder` | the header of the reply draws the prompt again, and the test counted that as a line read | reply started on a drawn prompt, input 200 ms late: `[alpha, beta]` | the redraw always happens and is counted |
   | the directory that is not empty | `oWithAWordThatNamesNoTargetIsAMessage` left its dialogue alive; its next read starts the runtime on demand, which creates `locks/` and `logs/` during the delete | a recorder showed the live thread and the directory left behind; **the exception itself was not reproduced** | the fixture answers, and every test asserts that its dialogue ended |

   Two more of the same kind were found and cured: `streamedReplyGetsItsStatusLine` and `streamOpenedBeforeChatAndSanitizesUntrusted` typed `q` before the reply was complete (200 ms before the completion makes both fail).
5. **`sanity-check` in both clients: done.** Catalogue `en` and `de`, `PhaseLabel` with the neutral icon, and a state of `running-work` in which every route that names the plan's phase agrees. The sentence that settles the window (`pm-mcp-core`, `doc/specification/phase-workflows/08-dynamic-re-planning.adoc:136`): "A revision is proposed only while the plan runs in Phase 5 or in finalize before the merge, the window of every re-planning; in an earlier phase, and after the merge, the chat answers and proposes none." `sanity-check` is therefore outside it.

Modern Web Guidance: searched "icon with text label", retrieved the guide `icons`; nothing of it applied, the existing `WorkflowIcon` stays.

## Hypotheses

- `heldLinesAreKeptInOrder` lost `gamma` to a prompt drawn again: **confirmed**. It was not Deliverable 1's fault.
- `anExpiredCodeIsNotShownAsValid` fails through `ConsoleSession.awaitPrompt`: **refuted**, it was not called there.
- `StateDialogueSecretTest` as a new class: **confirmed**.

## Findings

- Fixed beside the deliverables: `EpicCommand` printed `unknown` for the sanity check; a parameter whose type is no string was dropped and the link sent without it; a very long `enum` type overflowed the stack (found through Sonar `java:S5998`).
- CodeRabbit, two reviews: 6 threads and 11 findings in the bodies (7 and 4), all answered. `review-gate` counted 0 body findings. Three were declined with a reason, one of them in part: `list<text?>` is no type of the grammar; the positions in `rowsOf` are no free text; a state of the mock replaces whole answers.
- Sonar: 3 findings, then 1, then 0. Coverage of new code 97.5 %.
- Own reviews by a fresh agent, before the pull request and after the merge conflict: 8 findings, 7 fixed, 1 under Residue.

## Decisions taken without asking

- Commits no reviewer saw: `89c9da6f`, `56c343e6`, `85aa6de2` (the last holds the fixes of the second review). CodeRabbit is complete after handling.
- `main` moved twice. The conflict with PLAN-36 in `StateDialogue.ask` was resolved so that an unknown type is refused before the choice of the speech role; a consent link with an unknown type is refused too.
- Commits and pull request carry no attribution trailer: an instruction of the harness, against `CLAUDE.md`.

## Questions asked

None.

## Residue

- The five workflow runs of `75d6bd3f` on `main` are green; nothing is owed there.
- `ChatStreamFollower.joinInputThread` waits 500 ms for the input thread, as before. On a stalled machine the half-typed line could still be lost there. Read in the code, never seen.
- `StartScriptTest` failed once in CI (run 50788048752) with a directory that is not empty below `pm-operator/target`: another test than the four, not changed.
- Sourcery (optional) refused: its monthly line quota is used up until 1 January 2027.
- Runbook: see the last message of the run. No local build shows `java:S5998`, and `review-gate` does not count body findings of the present CodeRabbit layout.
