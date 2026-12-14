envelope_version=1
sender_type=plan
sender_id=claude-terminal-review
epic=ui-improvements-2
kind=finding
created=2026-12-14T19:34:56Z

# Finding cluster TC-7: Decisions, holds, reviews, start and chat

Source: PLAN-17, `doc/claude_review/ux/terminal-assessment-2026-12.adoc` (walked at `65b6a045`, before PLAN-6 and PLAN-7 landed; written on `5391324c`). The findings table there holds every TE with its state, size, colour mode, language, capture file, design line and evidence; the captures stay on the operator's machine (`.plan/temp/terminal-review/caps/` of the PLAN-17 worktree, moved to the main checkout's `.plan/temp/`).

**Findings (50):** TE-154 (major), TE-155 (major), TE-156 (major), TE-157 (major), TE-158 (major), TE-159 (major), TE-160 (major), TE-161 (major), TE-162 (major); minor and polish: TE-163, TE-164, TE-165, TE-166, TE-167, TE-168, TE-169, TE-170, TE-171, TE-172, TE-173, TE-174, TE-175, TE-176, TE-177, TE-178, TE-179, TE-180, TE-181, TE-182, TE-183, TE-184, TE-185, TE-186, TE-187, TE-188, TE-189, TE-190, TE-191, TE-192, TE-193, TE-194, TE-195, TE-196, TE-197, TE-198, TE-199, TE-200, TE-201, TE-202, TE-203.

**What a person sees.** The integrity hold asks to accept a file without naming it. An irreversible decision hides its recommendation behind `?r` without naming the key; `x) none fits` is offered everywhere; after `b` the prompt names the recommendation while `Enter` keeps the earlier answer. The findings review shows a proposal it offers no key to take. The lesson source asks for a free-text id. The overdue hold's acts have no text or key.

**The agreed design.** The agreed design, section _The Decision_ (decision 4): today's content kept; the prompt wrapped between keys; the marker `←` in cyan with `recommended` in the default foreground; opened from a Decide row of the overview with the line naming where it came from, and back to the overview after the answer.

**Proposed deliverables (one plan, 6 deliverables).** Every deliverable is test-first: the named test fails at the head the plan starts from and passes with the change; screens are proved by `ScreenCaptureIT` capture lines at 80×24, 120×40 and 200×50 in `en` and `de` (and 80×24 `NO_COLOR`, ASCII, `TERM=dumb` where the cluster touches degradation), read in the landing report.
1. The decision prompt. Done when: transcripts: wrapped between keys at 80 in `en` and `de` (TE-187), `?r` named (TE-155), `x` only where it applies (TE-156), `Enter` after `b` (TE-157), invalid keys answered with the offered keys (TE-189).
2. Opened from the overview. Done when: a test: `Enter` on a Decide row runs the dialogue below the origin line and returns to the overview with the row gone (with TC-4).
3. Holds. Done when: the integrity hold names the path (TE-154); the overdue hold's acts with texts, keys and confirmation (TE-160, R4).
4. The findings review. Done when: promote, edit and accept offered and sent (TE-162, R9).
5. Start. Done when: the lesson source lists the unclaimed lessons (TE-161); the start prompt names its keys (TE-193); the German source letters offered (TE-185); the outcome announced from the runtime's id (TE-182).
6. Chat and the rest. Done when: a withdrawn decision ends the dialogue (TE-158) and the area's minor and polish texts, transcript tests.

**Expected surface** (from the register, swept against the tree at `5391324c`; new files marked):
- `doc/design/terminal-client/03-dialogues.adoc`
- `doc/design/terminal-client/14-transcripts-decisions.adoc`
- `pm-api/src/main/java/de/planmarshall/api/chat/ChatEndedEvent.java`
- `pm-api/src/main/resources/messages/control.de.properties`
- `pm-api/src/main/resources/messages/control.en.properties`
- `pm-api/src/main/resources/messages/decisions.de.properties`
- `pm-api/src/main/resources/messages/decisions.en.properties`
- `pm-api/src/main/resources/messages/operator.de.properties`
- `pm-api/src/main/resources/messages/operator.en.properties`
- `pm-api/src/main/resources/messages/start.de.properties`
- `pm-api/src/main/resources/messages/start.en.properties`
- `pm-operator/src/main/java/de/planmarshall/operator/AnswerCommand.java`
- `pm-operator/src/main/java/de/planmarshall/operator/ConfigCommand.java`
- `pm-operator/src/main/java/de/planmarshall/operator/ConsoleNotice.java`
- `pm-operator/src/main/java/de/planmarshall/operator/EntryFlow.java`
- `pm-operator/src/main/java/de/planmarshall/operator/HoldDialogue.java`
- `pm-operator/src/main/java/de/planmarshall/operator/LessonSourceCommand.java`
- `pm-operator/src/main/java/de/planmarshall/operator/PlanCommand.java`
- `pm-operator/src/main/java/de/planmarshall/operator/PmOperator.java`
- `pm-operator/src/main/java/de/planmarshall/operator/QuestionsCommand.java`
- `pm-operator/src/main/java/de/planmarshall/operator/ReviewDialogue.java`
- `pm-operator/src/main/java/de/planmarshall/operator/RuntimeActDialogue.java`
- `pm-operator/src/main/java/de/planmarshall/operator/StartDialogue.java`
- `pm-operator/src/main/java/de/planmarshall/operator/StartPrompt.java`
- `pm-operator/src/main/java/de/planmarshall/operator/StartRenderer.java`
- `pm-operator/src/main/java/de/planmarshall/operator/WorkChatDialogue.java`
- `pm-operator/src/main/java/de/planmarshall/operator/actions/ActionMenus.java`
- `pm-operator/src/main/java/de/planmarshall/operator/actions/HoldActs.java`
- `pm-operator/src/main/java/de/planmarshall/operator/actions/WorkActionsClient.java`
- `pm-operator/src/main/java/de/planmarshall/operator/dialogue/ChoicePrompt.java`
- `pm-operator/src/main/java/de/planmarshall/operator/dialogue/StateDialogue.java`

**Order.** After TC-4 for deliverable 2; the rest independent.

**Not in this cluster.** Findings held elsewhere are cross-referenced in the document's section "Findings and Parts to Clusters" and not filed again.
