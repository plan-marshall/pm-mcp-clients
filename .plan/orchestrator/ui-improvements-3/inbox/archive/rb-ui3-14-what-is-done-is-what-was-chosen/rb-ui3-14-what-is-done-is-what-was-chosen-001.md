envelope_version=1
sender_type=plan
sender_id=rb-ui3-14-what-is-done-is-what-was-chosen
epic=ui-improvements-3
kind=landing
created=2026-12-29T15:48:54Z

```landing-facts
schema=landing-facts/1
plan_id=rb-ui3-14-what-is-done-is-what-was-chosen
epic=ui-improvements-3
pr=#1038
merge_state=merged
cleanup_owed=true
deliverables_total=7
deliverables_done=5
total_tokens=unknown
harness=claude
model=claude-opus-5-6,claude-fable-5-2
effort=not-named
plugin_version=0.1.2351
steps=setup:done,implement:done,build-gate:done,self-review:clear,pr:done,reviews:done,merge:done
unresolved_review_threads=0
review_body_findings_total=4
review_body_findings_handled=4
sonar_open_new_issues=0
```

# Landing of PLAN-UI3-14 (what is done is what was chosen)

## Deliverables

The plan changed 213 files and went to `main` in three pull requests:

* Part 1, #1030 (merged as `b40aa9b9b`): the one prompt form, the start, the decomposition, the chat.
* Part 2, #1033 (merged as `f96d5aa07`): the settings and the single commands on that form.
* Part 3, #1038 (merged as `6380b3b32`, 86 files): the answers, the acts, the holds, the reviews, `over_scope` in `pm-api`, the mock and both clients.

Fully met: 1 (Answers), 3 (The answer after an act says what changed), 4 (Reviews and the decomposition), 5 (The chat), 6 (One end for every prompt and every dialogue).

Not fully met:

* 2 (Acts that end something ask first): CR2-069, a decision row without an id, is not repaired in the client; the runtime has to serve the id.
* 7 (What the code audit found): CC-123 is not repaired (the dependency of a decision part is still read out of the runtime's English sentence); CC-039 in part (a held epic's acts come from its record, a landing's menu is still built in the client); CC-114 in part (an unknown act asks; the client's own lists of acts remain).

Sonar: 0 open new-code findings on each of the three pull requests at its merged head (#1038: 10 at the first head, 1 and 1 after the review rounds, all fixed; none dismissed).

## Hypotheses

* The red runs of the plan were made before the split into three parts, against the base of the whole plan. In part 3 only `OverviewActionsMenuTest$Landing#givingUpAsksFirst` and `AnswerLosesNothingTest#closureCheckNotAnswered` were seen failing against the state before their repair.
* `epic next` over a full scope works against the mock only until the runtime follows `over_scope`.

## Findings

Asks to core, `over_scope` first; nothing was filed there:

1. `over_scope` at `next`: the product documentation specifies it (`02-local-api-resources.adoc:207`), the runtime must follow.
2. An epic's holds served with their acts; a landing's acts and its "cannot be undone" marks in its record (CC-039).
3. Whether epic-state chat subjects and the item of a drafted plan are served. A review draft left by an earlier run does not say which item it belongs to; the terminal can only give it up (`b) give up the waiting draft`).
4. A decision part's dependency as fields (CC-123).
5. The body for several-options answers; the evidence content of a decision (CR2-127).
6. Whether the role may propose a revision now (CC-114).
7. The needs item of a decision without its id (CR2-069).
8. The tracker address in the lesson release result.
9. Discarding a decomposition change is not served.
10. A position (offset) in `chat.turn.delta`, so a client that opens the stream in the middle of a reply can place a piece.
11. What a chat called by a state of an epic is told of its epic: narrative notices, and its end when the epic ends.

Mock: no scenario seeds a hold of an epic, so its paths for one (the route's kind is matched, `cancel_epic` ends the epic and publishes `scope.ended`, `actions/cancel` clears the epic's own holds) are asserted by no test.

## Decisions taken without asking

* Three pull requests, because the plan changes 213 files.
* `q` and the end of the input end every dialogue with 3, Ctrl+C with 130; `n` at a consent is an answer and ends with 0.
* `--no-input` with every choice given sends without the consent, also `plan resolve --no-input --act <act>`. CodeRabbit rated the missing consent major; kept, because `--no-input` is the script form, and `19-actions.adoc` says so now.
* `epic auto` with the value the epic has (on/off, `--at-once`, `--common-files`) is said and not sent.
* Leaving a chat ends with 0 and `x) discard` stays, against CodeRabbit on #1030, with the design places.
* The check whether a decision is still open runs beside the prompt, one at a time, and ends with the prompt; the chat's hold prompt keeps its check on the waiting thread.
* Commits no reviewer saw: on #1038 everything after `8c8936fb5` (`932904cb7`, `cc0b2d44c`, `f2ddd0524` and the merge of `main`); on #1030 the commits after CodeRabbit's last review (`c928ece68` and later, as its body says). CodeRabbit answered in the threads of the first two. Sourcery skipped the pull requests for their size.

## Questions asked

None in the dialogue. Two are left for the operator:

* `find` prints `project <id>` for a project, and an id equal to a subcommand's name (`add`, `setup`, `favourite`, `release`, `unenrol`) runs that subcommand instead; `plan <id>` and `epic <id>` have the same grammar. Reserved ids at the runtime, or an unambiguous open form?
* The shared note `control.epic.settings.scope_ways` in the web dialogue of an epic's settings says the scope is changed in the project's settings; those apply to later epics, this epic's scope is `epic auto <id> --at-once <n>` in the terminal. Should the web note name the epic's own way?

## Residue

* Cleanup owed, by the operator's word: the worktrees `ui3-14-what-is-done-is-what-was-chosen` (branch `fix/ui3-14-part-3-answers-acts-and-reviews`, local only; the remote branch is gone) and `ui3-14-red`, and the local tags `ui3-14-*`, were asked to stay. Nothing in them is unmerged any more.
* No test: the two "already" lines of `epic auto`; `--plan` kept in the printed answer command; `later` in the waiver line; the hold's "still held" after a declined consent; the chat's `sent` on the polling path; the mock's paths for an epic's hold.
* Carried from the parts: CC-121 texts of `IOException` in `EntryFlow`/`RuntimeActDialogue` never reach the operator; misaligned columns of `config documents`; the `accept-edit` table wraps at 80; 21 audit rows stay `open` as on main; no request timeout in `RuntimeClient`; keys without a row in the design tables.
* What the runbook missed: the whole-plan state before the split had no web run, so two web unit tests that quote changed texts and one IT failed only at the first gate of part 3; the build wrapper's `status: success` hid a `job_status: failure` once; `InterruptDialogueIT#reviewInterrupt` failed once locally and passed in CI (unstable, terminal settings of the local shell).
