# PLAN-24: Decisions, holds, reviews, start and chat

epic: ui-improvements-2
workstream: WS-04

> Staged plan spec, one shippable unit. Staged 2026-12-14 by the orchestrator from the finding cluster TC-7 of PLAN-17's terminal assessment (`doc/claude_review/ux/terminal-assessment-2026-12.adoc`, merged as PR #847 at `5d42fb7c`), inbox message `claude-terminal-review-007`. The assessment is the yardstick and the agreed design: its sections _Findings_ (one row per TE-NN with state, size, colour mode, language, capture, design line and evidence), _The Operator's Decisions_ and _The Agreed Design_ are read first. This spec is SELF-SUFFICIENT for the build. **It adds no dependency.** 6 deliverables, every one test-first.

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
   - Done when: transcripts: wrapped between keys at 80 in `en` and `de` (TE-187), `?r` named (TE-155), `x` only where it applies (TE-156), `Enter` after `b` (TE-157), invalid keys answered with the offered keys (TE-189) (evidence order: `test-first`).
2. **Opened from the overview**
   - What: Opened from the overview. The findings the Done-when names are read in `doc/claude_review/ux/terminal-assessment-2026-12.adoc` (section _Findings_): re-read each cited line at the head the plan starts from before the test is written; a finding is a lead, and one that no longer holds is recorded in the landing report, not built.
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-dev-java:javadoc
   - Done when: a test: `Enter` on a Decide row runs the dialogue below the origin line and returns to the overview with the row gone (with TC-4) (evidence order: `test-first`).
3. **Holds**
   - What: Holds. The findings the Done-when names are read in `doc/claude_review/ux/terminal-assessment-2026-12.adoc` (section _Findings_): re-read each cited line at the head the plan starts from before the test is written; a finding is a lead, and one that no longer holds is recorded in the landing report, not built.
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-dev-java:javadoc
   - Done when: the integrity hold names the path (TE-154); the overdue hold's acts with texts, keys and confirmation (TE-160, R4) (evidence order: `test-first`).
4. **The findings review**
   - What: The findings review. The findings the Done-when names are read in `doc/claude_review/ux/terminal-assessment-2026-12.adoc` (section _Findings_): re-read each cited line at the head the plan starts from before the test is written; a finding is a lead, and one that no longer holds is recorded in the landing report, not built.
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-dev-java:javadoc
   - Done when: promote, edit and accept offered and sent (TE-162, R9) (evidence order: `test-first`).
5. **Start**
   - What: Start. The findings the Done-when names are read in `doc/claude_review/ux/terminal-assessment-2026-12.adoc` (section _Findings_): re-read each cited line at the head the plan starts from before the test is written; a finding is a lead, and one that no longer holds is recorded in the landing report, not built.
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-dev-java:javadoc
   - Done when: the lesson source lists the unclaimed lessons (TE-161); the start prompt names its keys (TE-193); the German source letters offered (TE-185); the outcome announced from the runtime's id (TE-182) (evidence order: `test-first`).
6. **Chat and the rest**
   - What: Chat and the rest. The findings the Done-when names are read in `doc/claude_review/ux/terminal-assessment-2026-12.adoc` (section _Findings_): re-read each cited line at the head the plan starts from before the test is written; a finding is a lead, and one that no longer holds is recorded in the landing report, not built.
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-dev-java:javadoc
   - Done when: a withdrawn decision ends the dialogue (TE-158) and the area's minor and polish texts, transcript tests (evidence order: `test-first`).

## Standing Constraints

- **The assessment is the yardstick (the operator, 2026-12-14).** The agreed design and the 16 decisions are the operator's; a design question the document leaves open stops the lane at that deliverable and is reported, never decided by the lane. The texts follow the three-text rule of `doc/claude_review/ux/terminal-assessment-2026-12.adoc` (what happened, why, what to do) and live in the catalogue in `en` and `de` (`pm-api/src/main/resources/messages/`).
- **Test-first, and proved by captures.** Each deliverable's named test fails at the head the plan starts from and passes with the change (state both in the landing report). Screens are proved with `ScreenCaptureIT` (`pm-operator/src/test/java/de/planmarshall/operator/transcript/ScreenCaptureIT.java`, capture sets `pm-operator/src/test/resources/screen-captures/{set}.txt`; `./mvnw -pl pm-operator verify -Pintegration-tests -Dit.test=ScreenCaptureIT -Dpm.screens=SET -Dpm.screens.out=/absolute/path`) at 80×24, 120×40 and 200×50 in `en` and `de`, and at 80×24 with `NO_COLOR`, ASCII and `TERM=dumb` where the deliverable touches degradation; the captured lines are read and quoted in the landing report.
- Build and test through Maven only: `./mvnw -pl pm-operator verify -am` while working, the full `./mvnw verify` and `./mvnw verify -Ppre-commit` at the head. Ports: mock web `20240`, app `20241` (`AGENTS.md`: `20000 + 10 × NN`; the operator, 2026-12-14: no two plans share a pair); a test or a mock this plan starts uses them.
- **No new dependency or plugin.** Java 25, no generic `Exception`/`RuntimeException` caught or thrown in production code, JUnit 5 only (no Mockito, PowerMock or Hamcrest), input test data from `Generators` with `@EnableGeneratorController`, contract values literal, `CuiLogger` with `LogRecord` constants, every package with a `package-info.java`. Pre-1.0: no shim, no deprecation cycle.
- ZERO Sonar findings on the new code of the pull request; state `sonar_open_new_issues=N` in the landing message (`unknown` for a failed read, never `0`). No `NOSONAR`; a dismissal only on the operator's selection.
- The merge rule (`CLAUDE.md`, Git Workflow): the run merges its own pull request once every review thread has a reply and is resolved, every review-body item is answered, some head has had one CodeRabbit review, the build and Sonar are green. The pull request body states thread count, resolved count and review-body items from `ci pr comments`. Commits end with `Co-Authored-By: plan-marshall <noreply@cuioss.de>`; no generator footer.
- Write-set discipline: the main checkout is never edited; work only in the session's own worktree and branch. Other plans run at the same time: never stop or reuse a process this worktree did not start; port `5173` belongs to another project.

## Claim Labels

- OBSERVED: the findings of this cluster, with their evidence lines, are in `doc/claude_review/ux/terminal-assessment-2026-12.adoc`, walked at `65b6a045` (before PLAN-6 and PLAN-7 landed) and written on `5391324c`; the captures are on the operator's machine and not in the repository
- OBSERVED (the orchestrator's three-layer analysis of PR #847): the assessment's counts (245 sections, 293 findings, the severity tally, the contrast figures) are exact; about 25 of its findings were re-read against the code and about 22 held; the defects found are named below where they touch this plan
- Verify-first clause: before each deliverable, re-read the findings it names at HEAD (their cited `file:line`); a finding the code no longer shows is recorded, not built.

## Expected Surface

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
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/actions/ActionMenus.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/actions/HoldActs.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/actions/WorkActionsClient.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/dialogue/ChoicePrompt.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/dialogue/StateDialogue.java`

## Dependencies and Sequencing

- Depends on: PLAN-18, PLAN-21
- PLAN-18 first and alone (the operator's decision 10, 2026-12-14): the native binary cannot run, and every capture and test of the other plans is only as good as the binary the product ships; the dependency is the operator's to lift.
- Deliverable 2 (a Decide row of the overview opens the dialogue and returns to the overview) needs PLAN-21's overview rows; the other deliverables are independent (cluster TC-7: "After TC-4 for deliverable 2").
- Cluster order, as filed: After TC-4 for deliverable 2; the rest independent.
- Overlaps with (measured by the orchestrator from the declared surfaces, 2026-12-14): PLAN-3 (2 message catalogue(s)), PLAN-11 (2 message catalogue(s)), PLAN-16 (2 message catalogue(s)), PLAN-19 (3 code file(s): `EntryFlow.java`, `ChoicePrompt.java`, `StateDialogue.java`; 2 message catalogue(s)), PLAN-20 (3 code file(s): `ConfigCommand.java`, `StartDialogue.java`, `StateDialogue.java`; 2 message catalogue(s)), PLAN-21 (1 code file(s): `PlanCommand.java`; 2 message catalogue(s)), PLAN-22 (2 message catalogue(s)), PLAN-23 (7 code file(s): `AnswerCommand.java`, `ConsoleNotice.java`, `EntryFlow.java`, `PmOperator.java`, `StartPrompt.java`, `WorkChatDialogue.java`, `ChoicePrompt.java`; 2 message catalogue(s)), PLAN-25 (3 code file(s): `PlanCommand.java`, `PmOperator.java`, `RuntimeActDialogue.java`; 2 message catalogue(s)), PLAN-26 (6 code file(s): `AnswerCommand.java`, `EntryFlow.java`, `PlanCommand.java`, `PmOperator.java`, `RuntimeActDialogue.java`, `StateDialogue.java`; 6 message catalogue(s); 1 document(s)). The overlap gate decides what runs at once; the plan that runs second re-reads the other's merge.

## Hand-Off Command

```text
/plan-marshall-runbook-lane plan=.plan/orchestrator/ui-improvements-2/plans/PLAN-24-terminal-decisions-holds-start-chat.md
```

## Write-Boundary

The plan implementing this spec touches only its own repository source and tests. It creates and edits NO file under `.plan/orchestrator/` other than
its own `inbox/{sender}-{seq}` message — the orchestrator owns every other ledger write — and reports its outcome through its PR and its inbox
message. The inbox exception's qualifiers and the sole sanctioned write mechanism are stated in
`persona-plan-orchestrator/standards/orchestration-model.md` § Ledger Write-Boundary.
