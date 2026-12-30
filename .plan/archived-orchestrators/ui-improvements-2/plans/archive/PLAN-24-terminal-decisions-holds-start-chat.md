# PLAN-24: Decisions, holds, reviews, start and chat

epic: ui-improvements-2
workstream: WS-04

> Staged plan spec, one shippable unit. Staged 2026-12-14 by the orchestrator from the finding cluster TC-7 of PLAN-17's terminal assessment (`doc/claude_review/ux/terminal-assessment-2026-12.adoc`, merged as PR #847 at `5d42fb7c`), inbox message `claude-terminal-review-007`. The assessment is the yardstick and the agreed design: its sections _Findings_ (one row per TE-NN with state, size, colour mode, language, capture, design line and evidence), _The Operator's Decisions_ and _The Agreed Design_ are read first. This spec is SELF-SUFFICIENT for the build. **It adds no dependency.** 6 deliverables, every one test-first.
>
> Fifth grill run (2026-12-15): `Enter` after `b`, `x` and the hidden recommendation are decided (D1); D2 only adds the origin line; D3 (TE-160) is unconditional on the hold kinds of PLAN-33; D6 registers only the verbs the plans need and is its own pull request; the web hold-kind rename is a precondition; PLAN-24 updates its own Traceability rows.
>
> Sixth pass (2026-12-15): `doc/design/terminal-client/01-commands.adoc` added to the Expected Surface (Deliverable 6, TE-196).
>
> Seventh pass (2026-12-15, `analyze` of the inbox): one line item D9 added to Deliverable 6 (the declined waiver's text, a false claim about what a decline does); the Expected Surface is unchanged, all four files it touches were already declared.

## Objective

**Findings (50):** TE-154 (major), TE-155 (major), TE-156 (major), TE-157 (major), TE-158 (major), TE-159 (major), TE-160 (major), TE-161 (major), TE-162 (major); minor and polish: TE-163, TE-164, TE-165, TE-166, TE-167, TE-168, TE-169, TE-170, TE-171, TE-172, TE-173, TE-174, TE-175, TE-176, TE-177, TE-178, TE-179, TE-180, TE-181, TE-182, TE-183, TE-184, TE-185, TE-186, TE-187, TE-188, TE-189, TE-190, TE-191, TE-192, TE-193, TE-194, TE-195, TE-196, TE-197, TE-198, TE-199, TE-200, TE-201, TE-202, TE-203.

**What a person sees.** The integrity hold asks to accept a file without naming it. An irreversible decision hides its recommendation behind `?r` without naming the key; `x) none fits` is offered everywhere; after `b` the prompt names the recommendation while `Enter` keeps the earlier answer. The findings review shows a proposal it offers no key to take. The lesson source asks for a free-text id. The overdue hold's acts have no text or key.

**The agreed design.** The agreed design, section _The Decision_ (decision 4): today's content kept; the prompt wrapped between keys; the marker `←` in cyan with `recommended` in the default foreground; opened from a Decide row of the overview with the line naming where it came from, and back to the overview after the answer.

**Correction of the assessment's own review (inbox `claude-terminal-review-012`).** For a decision that cannot be undone the recommendation stays hidden as today: the prompt offers `?r` (named in the prompt, TE-155), and the marker, the reason and the argument against it appear only after `?r`.

## Deliverables

1. **The decision prompt**
   - What: The decision prompt. The findings the Done-when names are read in `doc/claude_review/ux/terminal-assessment-2026-12.adoc` (section _Findings_): re-read each cited line at the head the plan starts from before the test is written; a finding is a lead, and one that no longer holds is recorded in the landing report, not built.
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-dev-java:javadoc
   - Done when: transcripts: wrapped between keys at 80 in `en` and `de` (TE-187), `?r` named (TE-155), `x` offered for undecidable decisions only, so a setup or escalated-without-quorum decision shows no `x) none fits` (TE-156), `Enter` after `b` keeps the earlier answer, the option list marks that answer, and the recommendation stays hidden for an irreversible decision (TE-157), invalid keys answered with the offered keys (TE-189); at a waiver's `Reason (required):` the dialogue's own `q` and `b` are not taken as the reason, and nothing is sent until a real reason is typed (TE-159) (evidence order: `test-first`).
2. **Opened from the overview**
   - What: Opened from the overview. The findings the Done-when names are read in `doc/claude_review/ux/terminal-assessment-2026-12.adoc` (section _Findings_): re-read each cited line at the head the plan starts from before the test is written; a finding is a lead, and one that no longer holds is recorded in the landing report, not built.
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-dev-java:javadoc
   - Done when: PLAN-21 builds the act-running on `Enter` and the return to the overview; this deliverable only adds the origin line (the line naming where the decision was opened from) and its test: `Enter` on a Decide row runs the dialogue below the origin line and returns to the overview with the row gone (with TC-4) (evidence order: `test-first`).
3. **Holds**
   - What: Holds. The findings the Done-when names are read in `doc/claude_review/ux/terminal-assessment-2026-12.adoc` (section _Findings_): re-read each cited line at the head the plan starts from before the test is written; a finding is a lead, and one that no longer holds is recorded in the landing report, not built.
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-dev-java:javadoc
   - Done when: the integrity hold names the path (TE-154) and its frame has `since`, indented content, digests shortened in the middle and a prompt with `?` (TE-202); the overdue hold's acts with texts, keys and confirmation and an `awaits` line (TE-160), consuming the hold contract that PLAN-33's Deliverable 1 settles (PLAN-23 shipped without it), which is unconditional: the hold kinds are the specification's (`integrity_hold`, `overdue`, ...), built in `HoldKind` and `NeedsOperatorKind` by PLAN-33 together with `since` and `awaited` of `HoldRecord` and the mock's overdue hold with the acts `observe_now` and `cancel_run`, and PLAN-21 ships _Unblock_ with the renamed kind; this deliverable defines nothing of it and does not wait for any other confirmation; what PLAN-33 left for it (read at 13ac091b, `landings/PLAN-33.md`): `HOLD_ACTS` of `WorkActionDialogue.java:57-59` and `HoldActs` learn `observe_now` and `cancel_run` with texts and keys (`operator.actions.key.*`), and the exclusion of the overdue acts in `MnemonicCollisionTest` goes; `control.hold.title` (`control.en.properties:176`, `de` alike) says "its CI wait is overdue" for every overdue hold, so its words follow `awaited.kind`; the mock's scenario `control.overdue` lists no overdue item in needs-operator, so the row of the overview cannot be reached, and it gets one; every new way to answer calls `answeredHere`, and a dialogue that reads on after `Ctrl+C` calls `InterruptKey.takeAfterInterrupt` (evidence order: `test-first`).
4. **The findings review**
   - What: The findings review. The findings the Done-when names are read in `doc/claude_review/ux/terminal-assessment-2026-12.adoc` (section _Findings_): re-read each cited line at the head the plan starts from before the test is written; a finding is a lead, and one that no longer holds is recorded in the landing report, not built.
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-dev-java:javadoc
   - Done when: promote, edit and accept offered and sent (TE-162; shared root R9 of the assessment: the findings review reuses the watches review's keys and wording, which also covers the keep key's wording and the capitalisation of `f) finish`, TE-192); the prompt names a leave key and `?` where `Enter` alone leaves the review (TE-191); the item line shows the disposition as a catalogue word and does not repeat the statement's first line (TE-201) (evidence order: `test-first`).
5. **Start**
   - What: Start. The findings the Done-when names are read in `doc/claude_review/ux/terminal-assessment-2026-12.adoc` (section _Findings_): re-read each cited line at the head the plan starts from before the test is written; a finding is a lead, and one that no longer holds is recorded in the landing report, not built.
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-dev-java:javadoc
   - Done when: the lesson source lists the unclaimed lessons (TE-161); the start prompt names its keys (TE-193); the German source letters offered (TE-185); the outcome announced from the runtime's id (TE-182) (evidence order: `test-first`).
6. **Chat and the rest**
   - What: Chat and the rest. The findings the Done-when names are read in `doc/claude_review/ux/terminal-assessment-2026-12.adoc` (section _Findings_): re-read each cited line at the head the plan starts from before the test is written; a finding is a lead, and one that no longer holds is recorded in the landing report, not built.
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-dev-java:javadoc
   - Done when (this deliverable is its own pull request, split off from Deliverables 1 to 5, so that its many items do not hold them back): a withdrawn decision ends the dialogue (TE-158); and the area's remaining minor and polish findings, each with a transcript test (evidence order: `test-first`); one line item per finding, with its expected result:
     - TE-163: `answer` discards what was typed before its reader opened; a stray `Enter` answers nothing.
     - TE-164: `<scope_id>/<id>` is parsed and an ambiguous short id names its candidates.
     - TE-165: `questions` lists the recommendation.
     - TE-166: an `already_answered` refusal inside `answer` says who answered, where and how.
     - TE-167: a review item is dropped with a reason that is not blank, as a hold's end act requires.
     - TE-168: a `conflict` refusal prints what changed and asks again, with no exit 1 at that point.
     - TE-169: a working line shows while a model interprets own words.
     - TE-170: the read-back of own words has the `your words:` line with `^^^` markers.
     - TE-171: after leaving a chat the decision is printed again before its prompt.
     - TE-172: after unclear own words the options return, and clarify asks up to its bound.
     - TE-173: changing a part prints `Part 2 was opened again …` when it clears later parts.
     - TE-174: a part's dependency is printed from the catalogue (`decision.part.depends_on`), not as the wire string.
     - TE-175: none fits keeps the note added with `m)`.
     - TE-176: an own answer prints `answered in your own words`.
     - TE-177: the parts, after-chat, waived and declined result lines carry `✓`.
     - D9 (the document review of 2026-12-15, inbox `doc-review-2026-12-15-001`; not a TE finding, so its row in the landing report's table is named `D9`): the confirmation of a declined waiver says what a decline does. Declining records `declined` and ends the remediation unit `exhausted` without trying another remedy, and the plan is handed back with a comment naming the declined request (`doc/specification/cli-and-security/02-operator-channel.adoc#operator-waive`; core `doc/specification/phase-workflows/07-questions-waivers-operator-influence.adoc#waiver-gates`). The line `operator.decision.declined` reads "the plan takes its next step without the waiver" in `decisions.en.properties:118` and "der Plan geht ohne den Waiver seinen nächsten Schritt" in `decisions.de.properties:120`, printed at `AnswerCommand.java:601` and `:833`; both texts and the two transcripts at `14-transcripts-decisions.adoc:304` and `:402-403` are corrected to the specified behaviour, the German by the rule set of PLAN-11, and a transcript test pins the line. What the mock does to the plan after a decline was not read (`MockRuntimeEngine.java:13285` records the outcome `declined`): the lane reads it and records a difference in the landing report, it does not change the mock's behaviour here.
     - TE-178: the vote band stands only where it applies, `←` sits before the padding, a long label keeps the column and an option without votes does not say `not voted on`.
     - TE-179: a setup question's prompt is `<label>? [Enter]` and its notice has the step and the reversibility.
     - TE-180: after a chat that was only left, an option answer keeps `(with your note)` and `goes on`.
     - TE-181: waiver `later` and none fits print the server's refusal, and the waiver path throws no console error.
     - TE-183: local changes are added after a file preview and a confirmation.
     - TE-184: after a start `Follow it` is offered with a key and a prompt.
     - TE-186: the plan's end act reads `End the plan…` / `Beende den Plan` in the menu and in the confirmation.
     - TE-188: the decision, waiver and settings screens carry weight (header, question and primary act bold) and the meaning marks `cannot be undone` and `⚠ expires` are drawn as a coloured glyph, never as coloured text (the colour rule of PLAN-26).
     - TE-190: `Ctrl+C` leaves a line dialogue with `Left …; nothing was sent`, and after the onboarding the entry's `Type plans or tui …` is not printed.
     - TE-194: `plan settings <plan>` lists catalogue labels, translated in German, and names how to change a value.
     - TE-195: `lesson release` exists as the specification names it.
     - TE-196: only the act verbs that a dialogue of these plans needs are registered, plus `lesson release` (TE-195), `sweep` and `runtime install|uninstall` (the last two are PLAN-25's, which has their design lines); every other verb the specification names is listed as an "open verb" in the design (`doc/design/terminal-client/01-commands.adoc`), and the landing report lists the verbs registered and the verbs left open.
     - TE-197: the chat's proposal prompt carries `?` and the head wording is corrected.
     - TE-198: `The plan goes on.` is added only for the clear majority, meaning more than half.
     - TE-199: own words send what the own-words specification names as `words`, pinned by a test; a mismatch with the specification is recorded in the landing report, not decided, and the lane does not stop.
     - TE-200: a one-part decision whose question equals its description prints it once.
     - TE-203: the proposal's summary is not printed in the form of an added `+` line above the real `-`/`+` pair.
   - Done when (the plan as a whole, over the screens of all six deliverables): each deliverable removes the allowlist entries of the screens it fixes from `colour-rule-allowlist.txt` (created by PLAN-26) in its own commit; the colour check is green with those entries gone.
7. The onboarding key set can go red, and the English catalogue gives two prompts one key (the PLAN-22 leftover, Open Defects G13)
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-dev-java:javadoc
   - Persona: plan-marshall:persona-implementer
   - Done when: (Provenance: folded in 2026-12-21 from the landing analysis of PLAN-22, PR #902 merged as 809ff2d8, the second major of Open Defects G13; the loop and the catalogue lines were read by the orchestrator at 809ff2d8 and re-read at c65a6abd by the cleanup's locator: `OnboardingKeySetTest.everyStateOffersUniqueKeysInEveryLanguage` (`:61-95`) iterates only the states of the mock scenario `onboarding.json`, where `harness.blocked` offers `choose_again`, `leave_out` and `recheck` and no state offers `choose_another`, so it cannot go red for the duplicate groups; `operator.en.properties:574-575` give `choose_another` and `choose_again` the same key `o` (German `o` and `n`), and `doc/design/terminal-client/03-dialogues.adoc:99-110` lists both for `harness.blocked` and `store.unavailable`.) The test walks the relations the design table lists for each state, in `en` and `de`, and not the mock's states; it fails at c65a6abd for the English `o` pair and passes when the English catalogue gives `choose_another` and `choose_again` two distinct keys that the design table and the German set can follow; `designLetterSetMatchesCatalogue` and the design table are updated in the same commit; a state the design lists but the mock does not offer is read from the table, and the lane records which states that covers (evidence order: `test-first`).
8. A follow-up names the entry it started, and the chat's three reasons are said in words (Open Defects G6)
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-dev-java:javadoc
   - Persona: plan-marshall:persona-implementer

Done when: (Provenance: folded in 2026-12-23 by the cleanup from Open Defects G6; PLAN-28 and PLAN-30 shipped what it waited for; re-read at 074448ca.) (a) After an applied follow-up the terminal prints the `entry_id` that `ChatProposal` and `ChatProposalEvent` carry since #924, beside `control.chat.follow_up.opened` (`WorkChatDialogue.java:1223`); without an id the line stands as today; a test asserts the id and fails at 074448ca (no terminal class reads `entry_id`). (b) `StartDialogue.openChat` (`:892`) hands `chat_disabled_reason` to the catalogue as a message key; the specification's closed codes `role_undefined`, `role_unqualified` and `no_planning_role` are mapped to a sentence each in `en` and `de`, `start.chat.waits` stays the start's own guard, and an unknown code prints a neutral sentence and never the raw code; a test feeds each code and one unknown one and fails at 074448ca. G6 also named `AnswerCommand`: at 074448ca it does not read the field, so re-read it and record the result. (c) `start.sources` offers `back` in the terminal exactly where the entry's links carry it (the mock and `pm-api` do since PLAN-30), so no source stored and no follow-up; a test shows the key offered and followed in the first case and absent in the others, and the landing report says whether it was built already.

## Standing Constraints

- **Runner (the operator, 2026-12-22): `/land-spec` on Fable.** `.claude/skills/land-spec/SKILL.md` governs setup, builds, gates, merge and landing; this spec adds only what is particular to it. "The lane", "the outline" and "the landing report" in this text mean that run, its reading before it builds, and its landing file.
- **Two parts.** Deliverable 6 is its own pull request: part 2 of a split as the land-spec skill runs it (_Setup_ 1); Deliverables 1 to 5 and 7 are part 1. One landing, after part 2.
- **German.** A new `de` string follows the one German rule set of PLAN-11 Standing Constraints (du-imperative, the glossary Task = Aufgabe, Finding = Befund, Role = Rolle, runtime text stays the runtime's and is labelled); cited by name, not repeated here.
- **The assessment is the yardstick (the operator, 2026-12-14).** The agreed design and the 16 decisions are the operator's; a design question that changes behaviour and that the document leaves open is the operator's: pause and ask, never decide it. An item left either/or to the lane or marked "reported, not decided" (TE-196, TE-198, TE-199) is not such a question: the lane does not stop, takes the default this spec states, records the choice in the landing report, and the orchestrator files a leftover only if the item is a major, a false claim or a cannot-fail test (standing leftover rule). The texts follow the three-text rule of `doc/claude_review/ux/terminal-assessment-2026-12.adoc` (what happened, why, what to do) and live in the catalogue in `en` and `de` (`pm-api/src/main/resources/messages/`).
- **Test-first, and proved by captures.** Each deliverable's named test fails at the head the plan starts from and passes with the change (state both in the landing report). Screens are proved with `ScreenCaptureIT` (`pm-operator/src/test/java/de/planmarshall/operator/transcript/ScreenCaptureIT.java`, capture sets `pm-operator/src/test/resources/screen-captures/{set}.txt`; goals `-pl pm-operator verify -Pintegration-tests -Dit.test=ScreenCaptureIT -Dpm.screens=SET -Dpm.screens.out=/absolute/path`) at 80×24, 120×40 and 200×50 in `en` and `de`, and at 80×24 with `NO_COLOR`, ASCII and `TERM=dumb` where the deliverable touches degradation; the captured lines are read and quoted in the landing report.
- **A finding is dropped only by name.** A lane may drop a finding only by naming it and the reason in the landing report; a finding the code no longer shows is recorded the same way.
- **The landing report carries a TE table.** One row for every finding of this plan with its test name or its "no longer holds" record; a finding without a row blocks the merge.
- Build goals, run as the land-spec skill says (_Builds_, never `./mvnw`): `verify -pl pm-operator -am` while working, `verify -Ppre-commit` and then `verify` at the head. Ports: mock web `20240`, app `20241` (`AGENTS.md`: `20000 + 10 × NN`; the operator, 2026-12-14: no two plans share a pair); a test or a mock this plan starts uses them. An end-to-end build passes them as `-Dpm.mock.webPort=20240 -Dpm.web.port=20241`: the build server drops environment variables, and the suite would then reuse a server on the default ports.
- **Traceability.** The plan updates the rows of `doc/Traceability.adoc` that its built behaviour changes, in the same pull request (the `traced-implementation` skill requires it).
- **No new dependency or plugin.** Java 25, no generic `Exception`/`RuntimeException` caught or thrown in production code, JUnit 5 only (no Mockito, PowerMock or Hamcrest), input test data from `Generators` with `@EnableGeneratorController`, contract values literal, `CuiLogger` with `LogRecord` constants, every package with a `package-info.java`. Pre-1.0: no shim, no deprecation cycle.
- ZERO Sonar findings on the new code of the pull request; state `sonar_open_new_issues=N` in the landing message (`unknown` for a failed read, never `0`). No `NOSONAR`; a dismissal only on the operator's selection.
- Reviews and merge follow the land-spec skill (_Gates_ 3 to 6). The pull request body states thread count, resolved count and review-body items from `ci pr comments`. Commits end with `Co-Authored-By: plan-marshall <noreply@cuioss.de>`; no generator footer.
- Write-set discipline: the main checkout is never edited; work only in the session's own worktree and branch. Other plans run at the same time: never stop or reuse a process this worktree did not start; port `5173` belongs to another project.

## Claim Labels

- OBSERVED: the findings of this cluster, with their evidence lines, are in `doc/claude_review/ux/terminal-assessment-2026-12.adoc`, walked at `65b6a045` (before PLAN-6 and PLAN-7 landed) and written on `5391324c`; the captures are on the operator's machine and not in the repository
  - verdict: corroborated | checked_at: e1dd326d64e8caf8f90bbc95af0b169577a29dcf | by: ui-improvements-2/cleanup | rescoped: n/a | evidence: assessment :22, TE-154 to TE-203 at :838-887
- OBSERVED (the orchestrator's three-layer analysis of PR #847): the assessment's counts (245 sections, 293 findings, the severity tally, the contrast figures) are exact; about 25 of its findings were re-read against the code and about 22 held
  - verdict: corroborated | checked_at: e1dd326d64e8caf8f90bbc95af0b169577a29dcf | by: ui-improvements-2/cleanup | rescoped: n/a | evidence: recounted: 245 sections :301, 293 findings :652 and :678; the 25 and 22 part not re-verified
- OBSERVED (the orchestrator, 2026-12-15, at `7bd903d8`): the declined-waiver line reads "the plan takes its next step without the waiver" at `pm-api/src/main/resources/messages/decisions.en.properties:118` (`operator.decision.declined`), and `pm-operator/.../AnswerCommand.java:588` and `:819` print it (re-read at `c65a6abd`; `:575` and `:806` at `7bd903d8`); the specification says a decline ends the remediation unit `exhausted` (D9 of Deliverable 6)
  - verdict: corroborated | checked_at: e1dd326d64e8caf8f90bbc95af0b169577a29dcf | by: ui-improvements-2/cleanup | rescoped: n/a | evidence: decisions.en.properties:118, decisions.de.properties:120, AnswerCommand.java:601 and :833
- Verify-first clause: before each deliverable, re-read the findings it names at HEAD (their cited `file:line`); a finding the code no longer shows is recorded, not built.
  - verdict: unverifiable | checked_at: e1dd326d64e8caf8f90bbc95af0b169577a29dcf | by: ui-improvements-2/cleanup | rescoped: n/a | evidence: procedural verify-first clause, nothing to check at a head

## Expected Surface

- OBSERVED: `doc/design/terminal-client/01-commands.adoc` (Deliverable 6, TE-196: the "open verbs" list)
- OBSERVED: `doc/design/terminal-client/03-dialogues.adoc`
- OBSERVED: `doc/design/terminal-client/14-transcripts-decisions.adoc`
- OBSERVED: `pm-api/src/main/java/de/planmarshall/api/chat/ChatEndedEvent.java`
- OBSERVED: `pm-api/src/main/resources/messages/control.de.properties`
- OBSERVED: `pm-api/src/main/resources/messages/control.en.properties`
- OBSERVED: `pm-api/src/main/resources/messages/decisions.de.properties`
- OBSERVED: `pm-api/src/main/resources/messages/decisions.en.properties`
- OBSERVED: `pm-api/src/main/resources/messages/operator.de.properties`
- OBSERVED: `pm-api/src/main/resources/messages/operator.en.properties`
- OBSERVED: `pm-api/src/main/resources/messages/start.de.properties`
- OBSERVED: `pm-api/src/main/resources/messages/start.en.properties`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/AnswerCommand.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/ConfigCommand.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/ConsoleNotice.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/EntryFlow.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/HoldDialogue.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/LessonSourceCommand.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/PlanCommand.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/PmOperator.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/QuestionsCommand.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/ReviewDialogue.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/RuntimeActDialogue.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/StartDialogue.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/StartPrompt.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/StartRenderer.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/WorkChatDialogue.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/WorkActionDialogue.java` (Deliverable 3, `HOLD_ACTS`; added by the `analyze` of 2026-12-23)
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/actions/ActionMenus.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/actions/HoldActs.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/actions/WorkActionsClient.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/dialogue/ChoicePrompt.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/dialogue/StateDialogue.java`
- OBSERVED: `doc/Traceability.adoc` (named by the Deliverables; added by the cleanup of 2026-12-21)
- OBSERVED: `pm-operator/src/test/resources/screen-captures/colour-rule-allowlist.txt` (named by the Deliverables; added by the cleanup of 2026-12-21)
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/dialogue/OnboardingKeySetTest.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/dialogue/StateDialogueTest.java` (`:603` pins `o,choose_another`; changes only if Deliverable 7 gives `choose_another` the new English key; added by the cleanup of 2026-12-23)
- OBSERVED: `pm-mock-runtime/src/main/java/de/planmarshall/mock/runtime/MockRuntimeEngine.java` (Deliverable 3, the overdue item; added by the `analyze` of 2026-12-23)
- OBSERVED: `pm-mock-runtime/src/main/resources/scenarios/running-work.json` (Deliverable 3, the overdue item: the mock serves the needs-operator list from the scenario's route only, `MockRuntimeEngine.java:8474-8490`; added by the cleanup of 2026-12-24)
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/actions/MnemonicCollisionTest.java` (Deliverable 3, the excluded overdue acts, `:60-62`; added by the cleanup of 2026-12-24)
- OBSERVED: `doc/design/shared/work-actions-review-texts.adoc` (Deliverable 3, `control.hold.title` at `:121`; added by the cleanup of 2026-12-24)

## Dependencies and Sequencing

- Depends on: PLAN-18, PLAN-21, PLAN-23, PLAN-26, PLAN-33
- Precondition outside the plans: the web hold-kind rename (run directly, skip-bot-review) lands before this plan (and before PLAN-21 and PLAN-23).
  **Status 2026-12-15: landed in part.** The integrity hold is renamed everywhere as `integrity_hold` (PR #860, `144405f9`: `pm-api`'s `HoldKind`, `NeedsOperatorKind` and `EventKind` read `integrity_pause` as the new name and write only the new one, the catalogue keys and texts, the operator, the mock runtime, the web app and the end-to-end tests), which makes the terminal part of that rename in PLAN-23 Deliverable 6 done. Not done, on purpose: `waiver` and `waits_for_you` keep their names (the design `needs-and-find.adoc#reasons` states them and `pm-api` normalises the specification's two spellings), and `overdue` and `bundle_drift` were not added there (update 2026-12-23: PLAN-33 shipped `overdue`, #940; `bundle_drift` has no owner) (new kinds with new German texts: `overdue` is PLAN-33 Deliverable 1, `bundle_drift` has no owner yet). The precondition of this plan is met for the integrity hold; the remaining difference to the specification's names is an open question of the operator, recorded in `epic.md`.
- PLAN-18 first and alone (the operator's decision 10, 2026-12-14): the native binary cannot run, and every capture and test of the other plans is only as good as the binary the product ships; the dependency is the operator's to lift.
- PLAN-21 first: Deliverable 2 (a Decide row of the overview opens the dialogue and returns to the overview) needs PLAN-21's overview rows.
- PLAN-33 first (staged 2026-12-22; it builds the Deliverable 6 that PLAN-23 did not ship): it settles the hold contract (R4); Deliverable 3 consumes it and defines nothing of it.
- Run order of the terminal plans (the operator's run order): PLAN-18 alone first, then 19 and 20, then PLAN-11 (web, before PLAN-26), 26, 21, then 22 and 23, then 24 and 25, and 27 last; the declared edges above are what binds, the order is only the sequence they produce.
- PLAN-26 first: the colour rule (colour on the glyph only, no faint text) is built there once; the screens of this plan are drawn in it.
- Overlaps with (measured by the orchestrator from the declared surfaces, 2026-12-14): PLAN-3 (2 message catalogue(s)), PLAN-11 (2 message catalogue(s)), PLAN-16 (2 message catalogue(s)), PLAN-19 (3 code file(s): `EntryFlow.java`, `ChoicePrompt.java`, `StateDialogue.java`; 2 message catalogue(s)), PLAN-20 (3 code file(s): `ConfigCommand.java`, `StartDialogue.java`, `StateDialogue.java`; 2 message catalogue(s)), PLAN-21 (1 code file(s): `PlanCommand.java`; 2 message catalogue(s)), PLAN-22 (2 message catalogue(s)), PLAN-23 (7 code file(s): `AnswerCommand.java`, `ConsoleNotice.java`, `EntryFlow.java`, `PmOperator.java`, `StartPrompt.java`, `WorkChatDialogue.java`, `ChoicePrompt.java`; 2 message catalogue(s)), PLAN-25 (3 code file(s): `PlanCommand.java`, `PmOperator.java`, `RuntimeActDialogue.java`; 2 message catalogue(s)), PLAN-26 (6 code file(s): `AnswerCommand.java`, `EntryFlow.java`, `PlanCommand.java`, `PmOperator.java`, `RuntimeActDialogue.java`, `StateDialogue.java`; 6 message catalogue(s); 1 document(s)). The overlap gate decides what runs at once; the plan that runs second re-reads the other's merge.

## Hand-Off Command

```text
/land-spec .plan/orchestrator/ui-improvements-2/plans/PLAN-24-terminal-decisions-holds-start-chat.md effort=high
```

## Write-Boundary

The plan implementing this spec touches only its own repository source and tests. It creates and edits NO file under `.plan/orchestrator/` other than
its own `inbox/{sender}-{seq}` message — the orchestrator owns every other ledger write — and reports its outcome through its PR and its inbox
message. The inbox exception's qualifiers and the sole sanctioned write mechanism are stated in
`persona-plan-orchestrator/standards/orchestration-model.md` § Ledger Write-Boundary.
