envelope_version=1
sender_type=plan
sender_id=rb-24-terminal-decisions-holds-start-chat
epic=ui-improvements-2
kind=landing
created=2026-12-25T03:18:14Z

```landing-facts
schema=landing-facts/1
plan_id=rb-24-terminal-decisions-holds-start-chat
epic=ui-improvements-2
pr=#959
merge_state=merged
cleanup_owed=false
deliverables_total=8
deliverables_done=8
total_tokens=unknown
harness=claude
model=claude-fable-5-2,claude-opus-5-6
effort=not-named
plugin_version=0.1.2304
steps=setup:done,implement:done,build-gate:done,self-review:clear,pr:done,reviews:done,merge:done
unresolved_review_threads=0
review_body_findings_total=28
review_body_findings_handled=28
sonar_open_new_issues=0
```

# Landing: PLAN-24, terminal decisions, holds, start, chat

## Deliverables

All eight are met, in three pull requests.

| Pull request | Carries | Final head | Merge commit |
|---|---|---|---|
| #952 | Deliverables 1 to 5, 7, 8 | `fa56a16e` | `7ec0b4e57eaf61b67635ea4522438ccb085d3126` |
| #958 | Deliverable 6 | `9e65d198` | `f3ac21cbdfbc9bc2dd905663464af6b2a282c990` |
| #959 | TE-197's head wording, put back after #958 | `4b0dd596` | `fce67e32c9966aedcbaf26f4621dc17764ddddc6` |

**Why there is a third part.** #958 first corrected the chat's head to `an empty line leaves it`, as TE-197 asks and the agreed design reads. A CodeRabbit comment asked for the older wording, and this run restored it, in the design texts too, without checking TE-197 in the assessment. It was found while this landing was written. #959 restores the agreed text; the wrong reply in #958's thread is corrected there.

At each final head: all checks green, Sonar 0 open and none dismissed, quality gate OK (new coverage 90.6 % for #952, 91.9 % for #958), `review-gate` `merge_allowed: true`, inbox `no_mailbox`.

### TE table

Tests are in `pm-operator` unless named. "Red" is the count of failing cases before the change; every row is green now.

| Finding | Test | Red |
|---|---|---|
| TE-154 | `HoldFrameTest.namesTheFileInItsFrame`, `namesTheFileInGerman` | D3: 15 of 16 |
| TE-155 | `AnswerDecisionPromptTest.recommendationKeyNamed` | D1: 18 of 20 |
| TE-156 | `AnswerDecisionPromptTest.setupDecisionOffersNoNoneFits`, `escalatedWithoutQuorumOffersNoNoneFits` | D1 |
| TE-157 | `AnswerDecisionPromptTest.earlierAnswerNamedAndMarked`, `irreversibleKeepsRecommendationHidden` | D1 |
| TE-158 | `AnswerTranscriptTest.closedDecisionEndsTheDialogue` | P2a: 45 of 51 |
| TE-159 | `AnswerDecisionPromptTest.leaveKeyIsNoReason`, `backKeyIsNoReason`, `realReasonIsSent` | D1 |
| TE-160 | `HoldFrameTest.namesWhatItAwaits`, `observeNowIsSent`, `cancelRunConfirms`, `titleFollowsTheAwaitedKind`; `ControlScenarioTest.listsTheOverdueNeed` | D3 |
| TE-161 | `StartSourcesPromptTest.listsAndAdds` | D5: 7 of 7 |
| TE-162 | `ReviewPromoteEditTest.promoteStages`, `editApplies`, `acceptRemainingIsSent` | D4: 15 of 15 |
| TE-163 | `AnswerTranscriptTest.discardsWhatWasTypedAhead` | P2a |
| TE-164 | `AnswerTranscriptTest.fullAddress*`, `ambiguousIdNamesItsCandidates`; `QuestionsCommandTest.questionsPrintTheFullAddressOfASharedId` | P2a, P2b |
| TE-165 | `QuestionsCommandTest.questionsListTheRecommendation` | P2b: 22 of 212 |
| TE-166 | `AnswerTranscriptTest.alreadyAnsweredSaysWhoWhereAndHow` | P2a |
| TE-167 | `ReviewPromoteEditTest.dropNeedsAReason` | P2b |
| TE-168 | `AnswerTranscriptTest.conflictPrintsWhatChangedAndAsksAgain` | P2a |
| TE-169 | `AnswerTranscriptTest.workingLineAndMarkedWords`, `workingLineCarriesTheTime` | P2a |
| TE-170 | `AnswerTranscriptTest.workingLineAndMarkedWords`, `noPassageNoMarkers` | P2a |
| TE-171 | `AnswerTranscriptTest.leftChatPrintsTheDecisionAgain` | P2a |
| TE-172 | `AnswerTranscriptTest.clarifyAsksUpToItsBound` | P2a |
| TE-173 | `AnswerTranscriptTest.changedPartOpensTheLaterOne` | P2a |
| TE-174 | `AnswerTranscriptTest.dependencyFromTheCatalogue` | P2a |
| TE-175 | `AnswerTranscriptTest.keepsTheNote`, `directFormSendsTheNote` | P2a |
| TE-176 | `AnswerTranscriptTest.ownOptionResult` | P2a |
| TE-177 | `AnswerTranscriptTest.waivedCarriesTheMark`, `declineSaysWhatFollows` | P2a |
| D9 | `AnswerTranscriptTest.declineSaysWhatFollows` | P2a |
| TE-178 | `AnswerTranscriptTest.bandOnTheMajorityAlone`, `arrowBeforeThePadding`, `supportBelowALongLabel`, `noVoteIsNotNotVotedOn` | P2a |
| TE-179 | `AnswerTranscriptTest.setupPromptNamesTheLabel`; `ConsoleNoticeTest.setupQuestionNamesStepAndReversibility` | P2a, P2b |
| TE-180 | `AnswerTranscriptTest.onlyLeftIsNoAnswerAfterAChat` | P2a |
| TE-181 | `AnswerTranscriptTest.closedMeanwhile`, `conflictIsSaid`, `refusedWaiveAsksAgain`, `refusedLaterIsPrinted` | P2a |
| TE-182 | **no longer holds** for the id: the outcome already came from the runtime's `plan_id` (`StartDialogueContractTest.createAnswerWithoutAnIdIsRefused`). See Residue for the missing cause | none |
| TE-183 | `StartDialogueTest.localChangesArePreviewedAndConfirmed`, `localChangesNotNow`, `localChangesVerbPrintsThePreview` | P2b |
| TE-184 | `StartDialogueTest.startedOffersFollowAndBack`, `epicAdoptionIsFollowed` | P2b |
| TE-185 | `StartSourcesPromptTest.germanLetters`, `englishLetterIsNotGerman`, `germanPendingLetters` | D5 |
| TE-186 | `ActionMenusTest`, `ActionsFullScreenTest` | P2b |
| TE-187 | `AnswerDecisionPromptTest.wrappedBetweenKeysAtEighty` (`en`, `de`); `PromptWrapTest` | D1 |
| TE-188 | `AnswerTranscriptTest.headerQuestionAndPrimaryActAreBold`, `cannotBeUndoneCarriesAGlyph`; `ConfigSettingsTest.settingsScreenCarriesWeight` | P2a, P2c: 17 of 241 |
| TE-189 | `AnswerDecisionPromptTest.namesInputAndKeys` | D1 |
| TE-190 | `AnswerTranscriptTest.interruptSaysNothingWasSent`; `HandlerInterruptExitCodeTest`; `InterruptOnceIT` | P2a, P2c |
| TE-191 | `ReviewPromoteEditTest.promptNamesItsKeys`, `enterDoesNotLeave` | D4 |
| TE-192 | `ReviewPromoteEditTest.promptNamesItsKeys`, `germanPromptNamesItsKeys` | D4 |
| TE-193 | `StartSourcesPromptTest.namesItsKeysBeforeASource`, `namesItsKeysAfterASource` | D5 |
| TE-194 | `SettingNamesTest`; captures `PLAN-24-plan-settings-*` | P2c |
| TE-195 | `LessonSourceCommandTest.lessonRelease*`; `LessonSourceScenarioTest.shouldReleaseLesson` (mock); `LessonSourceRecordsTest.releaseResultRoundTrips` (`pm-api`) | 6 of 35, 1 |
| TE-196 | the open verbs in `doc/design/terminal-client/01-commands.adoc` (a design list, no test) | n/a |
| TE-197 | `WorkChatDialogueTest.openProposalNamesItsKeys` (`en`, `de`) | P2b; text put back by #959 |
| TE-198 | `AnswerTranscriptTest.goesOnOnlyForTheMajority` | P2a |
| TE-199 | `AnswerTranscriptTest.sendsTheTypedWords` | P2a |
| TE-200 | `AnswerTranscriptTest.questionPrintedOnce`, `differentQuestionIsKept` | P2a |
| TE-201 | `ReviewPromoteEditTest.itemLineNamesTheDisposition` | D4 |
| TE-202 | `HoldFrameTest.namesTheFileInItsFrame`, `helpExplains`, `shortDigestAndNoSince` | D3 |
| TE-203 | `WorkChatDialogueTest.openProposalNamesItsKeys` | P2b |
| D2, origin line | `OverviewKeysTest.enterOnADecideRowNamesWhereItWasOpenedFrom` (`en`, `de`) | 2 of 2 |
| G13 / D7 | `OnboardingKeySetTest.everyDesignStateOffersUniqueKeysInEveryLanguage` | red on the shared English key `o` |
| G6 / D8 | `WorkChatDialogueTest.appliedFollowUpNamesItsEntry`; `StartDialogueContractTest.chatReasonIsSaidInWords`, `unknownChatReasonIsNeverPrintedRaw`, `backIsOfferedAndFollowedWhereTheEntryCarriesIt`, `backIsAbsentWhereTheEntryDoesNotCarryIt` | 1 and 8 |

- D7: states read from the design table because the mock does not offer them: `store.unavailable`, `entry.other-device`, and `harness.blocked` with `choose_another`.
- D8 (b): `AnswerCommand` does not read `chat_disabled_reason`; nothing was built there. D8 (c): `back` was **not** built before.
- Colour rule: the allowlist entry `decision-80x24-en` went in its own commit (#952) and `AttributeColourCheckIT` is green.
- Verb registered: `lesson release` (`sweep` was there already). Verbs left open: `waive`, `decline`, `unwaive`, `waivers`, `grant-access`, `decision-log export`, `discharge-owed`, `drop-capture`, `quality-report`, `audit verify`, `upstream`, `profile`, `epic-worktree`.

### Captured lines

Capture set `PLAN-24`, 80x24, 120x40 and 200x50, `en` and `de`. Taken before the review fixes of #958, not repeated after them. From the 80-column English captures:

```
    1) Merge main into the branch      1 of 3 votes · 1 model
    2) Rebase onto main ←              2 of 3 votes · 2 models   clear majority
    3) Stop the plan and ask me later
Rebase onto main? [Enter]   other: 1-3   w) in my own words   m) add a note
h) chat   x) none fits   l) later   ?   ›
```

```
  file    references.json
  recorded  4,812 bytes   sha256 3f9a…c21e
  current   5,034 bytes   sha256 b70d…9a44
  r) Retry now   i) Accept the change…   x) Abort the plan…   ?   ›
```

```
  awaits  the checks of #214 · no change for 69 d 9 h · expected 15 min
  c) Check again now   i) Cancel the CI run…   x) End the plan…   ?   ›
```

```
k) keep   d) drop   p) promote   e) edit   h) chat   r) accept the remaining 1
f) finish   q) leave   ?   ›
```

```
  Local changes of pm-mcp-clients against main
    pm-operator/src/main/java/de/planmars…/GitSourceCommand.java     +88      −0
  Add the local changes? [Enter]   n) not now   ?  ›
```

```
Chat · fix-relay · with replan · the whole plan   an empty line leaves it
Accept? [Enter]   r) reject   ?  ›
```

## Hypotheses

The spec carries no claim labelled HYPOTHESIS. Its verify-first clause was followed: each finding was re-read at the head. TE-182 no longer held for the id; every other finding held.

- D9's premise is confirmed and both texts are corrected.
- **Difference of the mock after a decline (D9)**: it removes the request and broadcasts `decision.closed` with the outcome `declined`. It ends no remediation unit and writes no comment. Not changed, as the spec asks.
- TE-199: `words` carries the typed words; the reading is only shown. No mismatch with the specification.

## Findings

- **Reviews.** #952: 10 threads, 15 findings in review bodies (13 fixed, 2 declined with the reason). #958: 10 threads, 13 body findings (11 fixed, 2 left in part to the runtime's contract, see Residue). #959: 1 thread, answered without a change. `review-gate` counted 0 body findings each time; the 28 are this run's own count.
- **Sourcery** refused #958 for its size and #959 because its monthly allowance is used.
- **Sonar** listed 7 findings on #952 and 24 on #958 (20, 1 and 3 in successive analyses). All are fixed.
- **Failures outside the change**, each rerun once and then green: the Adoptium outage (HTTP 403, resolved by #956), a refused download of the Maven wrapper (native image, #958), `InterruptKeyTest.takesOneKey` (a 20 ms wait, from #940) and `WorkChatDialogueTest.heldLinesAreKeptInOrder`. Seen once locally: a temporary directory not empty in the teardown of `WorkChatDialogueTest`, and one web test over its 20 s limit under load.
- **Versions**: executor 0.1.2304, lane 0.1.2312.

## Decisions taken without asking

- **Commits no reviewer saw**: on #952 those after `8d579403`; on #958 those after `28c8e9a6` (`4ce325b2`, `f6f636b3`, the merge `6a11487d`, `9e65d198`). CodeRabbit confirmed its threads of #958 as addressed after `4ce325b2` was pushed.
- **No commit trailer** in #958 and #959: a session instruction replaced the rule of `CLAUDE.md`. The commits of #952 before it carry the trailer.
- #952 was brought up to date by merging `main`, not by a rebase, so that no push was forced.
- Deliverable 8 went into part 1, because it shares the start and chat dialogues with it.
- `x) none fits` is offered where a role asked or a quorum voted.
- The vote band stands beside the majority option only, and an option without votes prints nothing. `shared/decisions.adoc` said `not voted on` and is corrected; the key `decision.support.not_voted` is now unused.
- Where the runtime calls a part `split`, nothing is preselected, also when an option has more than half of the votes.
- Clarifying asks at most twice.
- `later` at an interactive waiver sends nothing; the direct form prints the refusal.
- The setup prompt keeps `<label>? [Enter]`; the design transcript is corrected. Its notice carries the step and the reversibility, not the recommendation.
- `questions` lists the recommendation of reversible decisions only, because the dialogue hides the others.
- German keys: `l` for `cancel_run`, `j` for `observe_now` (the design's letters collided). English `choose_again` is `g`.
- `lesson release` and `lesson check` without `--project` take the project of the working directory. Before, they sent a project named `default`, which the mock does not know.
- A full address is refused, not guessed, when the open decisions cannot be read or two scopes share the name.
- `plan settings` names one change command per group. Values without a group before a dot, and the base branch, are shown as typed.
- `Ctrl+C` in the decomposition says that the draft is kept.

## Questions asked

None.

## Residue

**Contract or daemon**

- **`lesson release` has no daemon side.** The route `POST /api/v1/projects/{project}/sources/lessons/{lesson}/release` and `LessonReleaseResult` are new here and served by the mock only. Until `pm-mcpd` serves it, the verb ends with a refusal. Its contract should say that a repeated release carries the text again; the terminal prints it where it is sent.
- **Creation cannot name files changed since the preview**: `PlanStartResult` has no field for it. The text `start.local_changes.changed` waits unused.
- The routes below `/epics/<id>/decisions/` and `/projects/<id>/workspace/decisions/` are served by the mock; confirm them against the daemon's specification.
- The findings review has no specified routes. The terminal's keep and drop use other routes than the web app; promote, edit and accept follow the web app's. The mock serves none of them.
- A drafted plan names no review item. A start's return to ready carries no cause (`start.create.failed` unused, TE-182). `ChangedFile` has no M/A/D status. `DecisionAnswerRequest` has no revision. An epic's `cancel_run` route has no hold id.

**Terminal**

- The dissent line of a decision still breaks inside a word at 80 columns (`others pu|lled`).
- Of the 84 `operator.start.*` texts in the design table, only the keys moved to the catalogue. The keys for retiring a lesson or choosing another after a broken premise are not built (TE-161's list is).
- The prompt suffix has two spaces before `›`, the design three. `PromptWrap` splits at any three spaces, also inside a label. `operator.actions.review.remaining` is not read by the terminal. No test covers the reset of `recipeSelected`.
- `InterruptKeyTest.takesOneKey` depends on a 20 ms wait and fails on a busy machine.

**Web app and mock**

- The web app titles every overdue hold "a wait is overdue" (`HoldResolutionModal.svelte:115` passes no `awaited`), and keeps `Cancel` for `control.plan.cancel`.
- The mock's overdue hold shows `69 d` beside a cause of `47 min`: fixture dates against the real clock.

**Runbook**

- `review-gate` wants `coderabbit`, not the login `coderabbitai`; the inbox read wants the sender id `rb-…`, not the plan id.
- The local gates run no integration tests, so two failures of #952 showed only in CI.
- The learned build bound was too low under load (597 s).
- Rules no local build showed, to add to the skill's list: S1117, S4449, S127, S1643, S2637, S2677, S2692.
- The skill does not say to check a reviewer's request against the finding the plan implements; #959 is the cost.
