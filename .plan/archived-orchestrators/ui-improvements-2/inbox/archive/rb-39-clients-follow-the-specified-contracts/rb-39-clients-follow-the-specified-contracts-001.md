envelope_version=1
sender_type=plan
sender_id=rb-39-clients-follow-the-specified-contracts
epic=ui-improvements-2
kind=landing
created=2026-12-27T08:51:06Z

```landing-facts
schema=landing-facts/1
plan_id=rb-39-clients-follow-the-specified-contracts
epic=ui-improvements-2
pr=#998
merge_state=merged
cleanup_owed=false
deliverables_total=8
deliverables_done=8
total_tokens=unknown
harness=claude
model=claude-opus-5-6
effort=not-named
plugin_version=0.1.2304
steps=setup:done,implement:done,build-gate:done,self-review:clear,pr:done,reviews:done,merge:done
unresolved_review_threads=0
review_body_findings_total=60
review_body_findings_handled=60
sonar_open_new_issues=0
```

## Deliverables

Four pull requests, because of the limit of 100 files: part 1 (#980, merged as `7f0654b5a`: 1, 3, 6, 8), part 2 (#996, `7453784e0`: 4, 7), part 3 (#997, `b66a200eb`: 2, 5), part 4 (#998, `1545b9b91`: completes 2, so that every link, row, key and printed command keeps the scope a decision was shown in). Each "Done when" with its evidence stands in the body of its pull request. Nothing is proven against a daemon: no daemon serves these acts yet, the mock runtime does, except the acts of a review (4), which are proven against test servers.

Deliverable 4 follows the answer to R-1 (message `ui-improvements-2-001`), in full: the one request `accept_remaining` with `items[]`, `left_open[]` in the closing line, and all three groups of routes. Both clients and the mock left `/epics/{epic_id}/review`; part 2 has 77 files.

The names of the state catalogue for the speech role (deliverable 3) and the names the code uses:

| Catalogue (`19-onboarding-aspects-models-providers.adoc`) | Code |
| --- | --- |
| link `speech` of `roles.review` | `speech` (`SpeechRegistry.LINK_SPEECH`, `SpeechDialogue.LINK_SPEECH`, `RolesReview.svelte`) |
| state `roles.speech` | `roles.speech` (`STATE_CHOOSE` of mock and terminal, `screens.ts`) |
| its link `allow` | `allow` (`LINK_ALLOW`, `SpeechScreen.svelte`) |
| its link `back` | `back` |
| state `roles.speech-consent` | `roles.speech-consent` (`STATE_CONSENT`) |
| its end `answered` | `answered` |
| consent kind `transcribe_browser` | `ConsentKind.TRANSCRIBE_BROWSER` |
| consent kind `transcribe_provider` | `ConsentKind.TRANSCRIBE_PROVIDER` |
| consent kind `scan_speech_model` | `ConsentKind.SCAN_SPEECH_MODEL` |
| state `roles.speech-check` | `roles.speech-check` (`STATE_CHECK`) |
| its ends `found`, `not_found`, `check_failed`, `cancelled` | `SpeechCheckOutcome` with the same four wire names |
| "the reason shown" | fact `check` with `outcome` (`SpeechCheckOutcome.FACT`, `KEY_OUTCOME`); the catalogue names no member, so the name is this lane's choice |
| state `roles.speech-write` | `roles.speech-write` (`STATE_WRITE`) |
| provider: base URL, model id, credential key | `provider_id`, `base_url`, `model_id`, `credential_key` (`SpeechProvider`), after `machine-config.json` |
| reason `local_transcription_unavailable` (core) | `SpeechUnavailableReason.LOCAL_TRANSCRIPTION_UNAVAILABLE` |

The workflow runs of all four merges on `main` are green, the snapshot of `1545b9b91` is deployed.

## Hypotheses

- Deliverable 1, confirmed: `start.committed` arrives in the answer to `create`. Corrected: the parameter of an epic is `epic_slug`, not the `plan_slug` of the spec, and its end is `start-epic.committed`; the specification was followed.
- Deliverable 2: a decision of the machine has no chat in the route table; both clients say so.

## Findings

- Same pattern, fixed in the same pull requests: an adoption was announced without a look at the state, in both clients (1); the desktop notification derived its command on its own (8); an unseen `Enter` at the ready step after a refused creation, at the rewritten cut of an epic and at a decision printed again (6, 5); two further dialogues doubled the prompt mark (4).
- A question id is unique within its scope only. The web app kept its state by the bare id, so an answer chosen for one plan's `Q-001` stood at another plan's; it is kept by the address now.
- A waiver request that changed while it was open was waived by a `y` typed before it was shown; what was typed ahead is discarded there now, and after a refused answer (5). The review of part 3 found it.
- The mock's decision events named no scope and no address, against `06-event-catalogue.adoc`; they do now, and both clients take a decision's scope from the event.
- The review of the fixes made after CodeRabbit's found six more defects, all fixed: after a `conflict` the web app kept the outdated consent on screen (3, fixed in part 2 because of the file limit); an epic's mark saved late was noted for the entry opened meanwhile, and was lost when the answer to the start was not understood (1); an unknown state inside the entry was told in raw English (1); two levels typed at the console's prompt still asked for a project first (8); a ticked "remember" stayed for a consent asked anew (3). A seventh did not hold: no `Revision` line is printed.
- CodeRabbit's second review of #980 (the head before the merge) had 7 threads and 9 findings in its body. Fixed: a start the runtime refused, or one another client made under another id, was offered this client's mark (1); any other answer to an adoption than its two ends went on to act on it, without end for one state (1); a half-typed line still held lost what was typed next, and a tab was dropped (6); three points of the mock and its tests. Withdrawn by the reviewer: a printed `Revision` line. Not changed: client tables generated from the Java contract, which needs a build step; a test compares each table with the Java source instead.
- CodeRabbit's third and fourth review of #980 had 1 thread and 4 findings in their bodies. Fixed: lines entered while the role writes were lost when the chat was left, by `Ctrl+C` too, which was found beside it (6); a line held for one chat reached the chat that replaced it (6); an older save of an epic's mark that succeeded late removed the form of a newer save (1). Answered without a change: the message that names no chat (Residue), and a line already taken into the message being written.
- Two tests of the later parts still held an old shape and failed only once run beside the merge: the project list for a report about a project (7), and an old decision route in a test that came with #979 (2).
- CodeRabbit's reviews of parts 2 to 4: #996 one with 8 threads and 11 findings in its body, #997 three with 19 threads and 14, #998 one with 5 threads and 7. All were fixed or answered. The ones that count most: the clients followed no `settings.changed` before (4, 7); an answer without a scope could reach the decision of another plan with the same id (2); the mock compared the revision outside the lock that closes the decision (2); a printed command was not quoted, so that an id with a space was read as an id and an option (part 4).
- One finding was not reproducible: the loss of a dictation when another waiver is opened, since the detail is mounted anew. The key was made explicit all the same.
- `from` of a report has no detail in the specification and was removed (7).
- Watching a decision's chat could start a stopped runtime, a decision opened in place kept the plan of the one before it, and a refused waiver could be sent again by typed-ahead input; all fixed (5, 2).
- The mock built the answer of a step outside the lock of its state, so an automatic move could take the result of the speech check along before it was answered. Seen as one red test in the quality gate, repeated (once in some 420 walks), fixed; three places had the same pattern (3).
- Since an unseen `Enter` accepts nothing (6), tests that typed ahead of the dialogue waited forever; they type once the proposal is shown now.

## Decisions taken without asking

- Four parts instead of two; executor 0.1.2304 against lane 0.1.2312.
- The spec names Fable as the runner; the run was on Opus 5.6.
- Names the specification leaves open, after a search in both repositories: the message keys, the fact `check`, `speech_local` of the mock's control route, the member `revision` of the conflict, `lesson_id` in the body of `lesson_release`, the route `/decisions/<scope id>/<id>` of the web app.
- A base URL of a speech provider is `https://<host>[/]` only.
- An unknown kind, a missing rationale or a missing `version` counts as no proposal to take: the item is not in the request and is counted as open (4).
- With the new routes come what they carry (4): an instruction is `edit` or `instruct_again`, then `instruct` with `text`; _Back_ at a drafted plan is sent; a finding moved to the watches is asked for its `trigger`, because no watch is written without one. The question is new in both clients: the next landing of the epic, or the next advance of the default branch.
- The web app shows a read-back only at the item it was asked for, since each act names its item (4).
- A decision that names neither a scope nor a plan is refused (2).
- Until the methods of a project are read, only those are offered that the runtime checks (7).
- The held prompt opens the event stream again each second when it breaks off (5).
- While a decision's chat cannot be read, its answers stay held as they were (5). An unreadable credential is an exception of its own in `pm-api` (`CredentialUnreadableException`), no longer "the runtime is not running".
- The web app names the machine's decisions `machine/<id>`. Its command palette takes a match without a project for one of the machine; this rests on the mock and the contract of `FindMatch`, the specification does not state it.
- `StartStateResource.withCommitRefused` instead of a longer factory method: a further wrapped parameter list tipped the style detection of OpenRewrite, which then reformatted 266 files of `pm-api`.
- No guide of modern-web-guidance was applied: one search was made, nothing was retrieved.
- The speech consent (3): an answer names the `revision` of the state beside its `kind`, after a finding of CodeRabbit that a provider's consent could be taken for another address. The contract has the member (`hypermedia-format/01`), so no shape was changed; no daemon proves it.
- CodeRabbit asked the mock to remember a consent for each provider (3); declined, because the engine keeps one per kind and project (`ConsentStore.grant`). The mock keeps one now too, and CodeRabbit withdrew the finding.
- `reports open` shows a project with `project <id>` (7), as the design of #981 has it; the spec's text predates it.
- Sourcery (optional) refused #980 for its size (over 2,500 changed lines).
- Commits no reviewer saw: none of #980, whose final head was reviewed; `ae9945711`, `2f1a4a904` and `063ce1da9` of #996; `fbaabbb00` of #997; `1a03c43c3` and `170e2fd79` of #998. CodeRabbit had reviewed an earlier head of each and answered in threads on the fixes. Sourcery refused #996 and #997 for their size and #998 for its monthly quota.

## Questions asked

None.

## Residue

- The address of a decision, `<scope_id>/<question_id>`, does not say the kind of its scope. Where a plan and an epic of one id both have an open decision of that id, both clients open neither from the address. When the one a row showed has left and only the other is open, the address names that other one. Only a change of the specification can tell them apart.
- A match of the search (`FindMatch`) names no entry, so two entries of one project whose decisions have the same id share one row, which opens the list.
- The epic view opens no decision in place beside its chat; a chip there opens the decision's own address.
- The member names of `settings.changed` are the mock's reading of the event catalogue; no daemon confirms them.
- The resource of a register names no item for a read-back that waits.
- The trigger of a new watch can be narrowed to one plan or to paths in core's shape; the clients offer the two kinds without it.
- The contract of the review names the item's `disposition`; the clients read it as `state` (`open`, `kept`, `watch`, `dropped`, `promoted`), as before. The answer of an act is read as the review after it, which the contract does not state. Neither a draft nor a read-back names its item.
- `POST …/chat/turns` carries `text` and `client_turn_id` and names no chat. When another client replaces the chat while a message is on its way, the message reaches the new one. A question to the contract's owner.
- The mock serves reading a register only, as before; no scenario walks an act of a review.
- Documentation repository: the use case `01-onboarding.adoc:383` still draws the link `dictation`.
- Runbook, from the run:
  - Run the rewrite of the changed modules alone before the first full gate: `verify -Ppre-commit -DskipTests -pl <modules> -am`. One wrapped signature made OpenRewrite reformat 266 files, which only a gate of 30 minutes showed.
  - A test class changed by a rewrite of the gate is run before the commit: `@CsvSource({"''", "y"})` became `@ValueSource(strings = {"''", "y"})`, where `''` is no longer the empty text. It cost a full gate.
  - A gate that hangs: take a thread dump of the forked test process; it named the test at once.
  - Playwright is in no check of a pull request, so its local run is the only one.
  - `review-gate` reported 0 findings for the review body of #980, which held 15, and 0 again after three more reviews, whose bodies held 13.
  - A test that types into a virtual terminal while nothing reads must wait until the keys are in its input: under load they came too late and were read as an answer.
  - The build order between five sessions took hours of waiting for one gate; the review fixes, the merges of `main` and the later parts were done in that time.
  - `ConsoleNoticeIT` was missing from my pattern of local integration tests, and part 3 was pushed before Playwright had run: together one more round of checks.
  - Lines written for review fixes brought Sonar findings of their own (S3776, S1117, S1130) and new review findings: two more rounds on #997.
  - `git worktree add` without the helper leaves `.plan/execute-script.py` out of the new worktree.
  - After the squash merge of a part, merging `main` into the branch of the next one conflicts in every file both changed (12 files). When the tree of `main` equals the head of the merged part (`git rev-parse origin/main^{tree}`), `git merge -s ours origin/main` is right and leaves the tested tree as it was.
