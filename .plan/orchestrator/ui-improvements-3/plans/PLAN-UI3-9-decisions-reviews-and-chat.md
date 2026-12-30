# PLAN-UI3-9: Decisions, reviews and the chat

epic: ui-improvements-3
workstream: WS-05

> Staged plan spec for `/land-spec`, cut on 2026-12-27 on the operator's word ("yes" to cutting and staging the web and terminal plans).
> Sources: the two reviews in `.plan/archived-orchestrators/ui-improvements-2/reviews/`, the agreed design in `doc/design/`, the decisions in `.plan/orchestrator/ui-improvements-3/epic.md`. Where each finding sits in the code: `.plan/orchestrator/ui-improvements-3/located/`.

## Objective

The screens where a person answers. Today the question can change under the hand, votes come without their reasons, and a review can stage a plan under the wrong item.

## Deliverables

1. **A decision that ends while it is open**
   - What: It stays, says who answered what, and the next one comes on a click. The report of a closed decision opens that decision; the addresses of a project's, a start's and the machine's decision are known.
   - Findings:
     - WR2-010 (major): opened decision that someone answers elsewhere: The opened decision vanishes and another one stands in its place, its title in focus, its recommended options chosen and "Decide" ready.
     - WR2-117 (minor): line after a decision: After deciding, the next decision opens at once and "Decided: Merge main into the branch" stands directly over its title "Delete published v1 endpoints?".
     - WR2-118 (minor): decision answered elsewhere: The line reads "answered in the web app: 2", over the list or over another decision.
     - WR2-120 (minor): after "None fits": The new decision "(asked anew)" opens without a word that the old one was closed.
     - WR2-119 (minor): link to a decision that was answered: Opened after it was answered, Q-007 shows a red cross and "There is no such decision".
     - WR2-226 (minor): /reports, "Show the details" of "Q-009 was answered on the iPad": The report leads to the plain list "Decisions" with three other questions.
   - Handed over by `ui-improvements-2` on 2026-12-29, read again in the code at `fea1e09e3`:
     - A decision that ended `cancelled`, because its scope ended, is told as answered (`DecisionView.svelte:1151-1164` knows `withdrawn` only).
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css
   - Persona: plan-marshall:persona-implementer
   - Done when: each finding above has a test that fails before its repair and passes after it, or one line in the landing that says why none can or that the finding is not true; the documents of the design say what the client shows (evidence order: `test-first`).
2. **What a decision is about**
   - What: Title and mark in the row and the head, the votes with their reasons, evidence with the client's words from a closed list of keys.
   - Findings:
     - WR2-036 (minor): What waits, decision rows: A decision row carries the mark of its plan, epic or project and the plan's title, with no reason and no question.
     - WR2-106 (minor): list row beside or without an opened decision: The project stands in the group head and again in line two; the plan stands in the tag and in "pm-mcp-clients › fix-relay".
     - WR2-107 (minor): subject tag and evidence of a decision; words in dialogs and chat: The German page shows "plan fix-relay", "setup of pm-mcp-clients", "machine mock-machine" and, under "Belege", "Lines", …
     - WR2-108 (minor): options with votes: "clear majority" stands on both options, also on the one with 1 of 3 votes; in Q-009 "split" stands three times.
     - WR2-109 (minor): recommended option, the reason against it: Above the options "Recommended by implement: Rebase onto main", in the option "Against it (implement): the branch was pushed…".
     - WR2-110 (minor): options with votes: Who voted, with which model, reason and own estimate is served but nowhere to be opened.
     - WR2-113 (minor): decision of the machine: "None fits: let the plan think again" though no plan asks; the machine's question also stands in the group and path of pm-mcp-clients (served so).
     - WR2-115 (minor): head of a setup's decision: Only "setup of pm-mcp-clients" and the time; the step that asks is missing.
     - WR2-317 (polish): waiver request: The heading starts in lower case with the kind word: "plan fix-relay asks for a waiver".
     - WR2-318 (polish): own words: "In my own words" stands twice in a row, as button and as label.
     - WR2-137 (minor): acts of a decision on the smallest width: "Nichts passt: lass den Plan neu überlegen" is wider than the content and cut at the right edge of the window.
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css
   - Persona: plan-marshall:persona-implementer
   - Done when: each finding above has a test that fails before its repair and passes after it, or one line in the landing that says why none can or that the finding is not true; the documents of the design say what the client shows (evidence order: `test-first`).
3. **Decisions in parts and in own words**
   - What: One part at a time with the answers so far, the recommendation below the options, own words kept beside the reading, and a decision that cannot be undone is restated first.
   - Findings:
     - WR2-114 (minor): decision in three parts: All three parts stand open at once, 900 to 1300 px long, each preselected; no line of the answers so far.
     - WR2-140 (minor): answer in own words, the read-back: "I understood: Rebase onto main", but the words of the person are gone from the page.
     - WR2-316 (polish): costly or irreversible decision: "Show the recommendation" and its sentence stand above the options.
     - WR2-319 (polish): option cards at 1440: "recommended" takes half of the card's first line; the label breaks into three lines: "At the first / start of the / new release".
     - WR2-387 (major): An answer that cannot be undone is sent on the first press: The page says "cannot be undone".
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css
   - Persona: plan-marshall:persona-implementer
   - Done when: each finding above has a test that fails before its repair and passes after it, or one line in the landing that says why none can or that the finding is not true; the documents of the design say what the client shows (evidence order: `test-first`).
4. **Reviews**
   - What: _Edit_ names the finding, the field is seen, the chat about a finding opens inside the review, and a drafted plan is staged only under its own item.
   - Findings:
     - WR2-009 (major): "Edit" of a finding: "Edit" on a finding opens a field that asks "What should change in the drafted plan?" ("Was soll sich am Entwurf des Plans ändern?").
     - WR2-131 (minor): "Edit" of a finding, its field: The field opens at the end of the scrolling part, under the always open "Why do you drop it?".
     - WR2-327 (polish): review of the watches: With everything decided one item says "watch", the other "kept".
     - WR2-329 (polish): facts of a finding: The text of "Rules" starts 8 px lower than its label and has a line under it, "Origin" and "Proposal" have neither.
     - WR2-382 (major): "Chat" in a review opens behind the dialog: Nothing visible happens on the press. Built by PLAN-3 (#1040); only the proof is left.
   - From the landing of PLAN-3 of `ui-improvements-2` (#1040, read there at `f1ad6ba00`, not run):
     - (minor) Replies that arrive while the chat of a review is hidden are not counted on its act, against `chat.adoc:72`: `FindingsReviewModal.svelte` never calls `setVisible`, and its act has no `CountBadge`.
     - (minor) A read of the review after _Accept_ in the chat has no order against an act (`EpicView.svelte:987-990`, `:826-835`): _Keep_ or _Drop_ pressed meanwhile shows as open again until the next read.
     - (minor) The mark `changed in the chat` is lost when the review is closed (`FindingsReviewModal.svelte:177-178`, `:278`), against `chat.adoc:168`. The contract has the member since documentation #314: deliverable 13.
     - (minor) The mock: the third reply of every chat of an epic proposes a change of the draft, in a review too; the chat of an item proposes `watch` without a trigger, against `work-actions.adoc:375`.
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css
   - Persona: plan-marshall:persona-implementer
   - Done when: each finding above has a test that fails before its repair and passes after it, or one line in the landing that says why none can or that the finding is not true; the documents of the design say what the client shows (evidence order: `test-first`).
5. **The chat**
   - What: What became of a proposal, who wrote, and what can be named.
   - Findings:
     - WR2-143 (minor): chat, a second proposal: The first proposal ("a test per transport", with its diff and its acts) disappears when the second one comes.
     - WR2-144 (minor): chat, a message sent from another device: "Sent from the phone." stands under "You" like a message typed here.
     - WR2-145 (minor): chat, reference list after "#": "See #" gives "Refer to / Nothing matches." although nothing was typed to match and the plan has tasks (TASK-001 to 003 in its view, TASK-4 in the chat).
     - WR2-324 (polish): spaces in the chat: "Hide the chat" stands alone in a row of 90 px above the head, not in it.
     - WR2-325 (polish): chat of a decision: The chat's head says "Q-007" and again "decision Q-007", never "Resolve rebase conflict".
     - WR2-326 (polish): card of a proposed change: "a test per transport" stands as a turn and again in the card right below it.
     - WR2-330 (polish): chat after Accept: Two lines say the same: "applies after the current task" and "Revision from the chat queued · applies after TASK-3".
     - WR2-136 (minor): notice of a lost reply: "The reply was lost: {reason}", in German "Die Antwort ging verloren: {reason}".
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css
   - Persona: plan-marshall:persona-implementer
   - Done when: each finding above has a test that fails before its repair and passes after it, or one line in the landing that says why none can or that the finding is not true; the documents of the design say what the client shows (evidence order: `test-first`).
6. **What waits**
   - What: One row, one reason; the ways to a credential and to a bundle of the machine; an error and a title of the right size.
   - Findings:
     - WR2-282 (polish): What waits, machine rows: The machine rows say one word up to three times: "Aufräumen · !
     - WR2-291 (polish): What waits, the page's title: "What waits" is about 18 px high; "Settings", "Projects", "Reports" and "Decisions" are 28 px.
     - WR2-299 (polish): What waits, the panel of a failed read: Sign, title, sentence and button stand in the left part of the wide panel, centred on a column of about 500 px; the right half stays empty.
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css
   - Persona: plan-marshall:persona-implementer
   - Done when: each finding above has a test that fails before its repair and passes after it, or one line in the landing that says why none can or that the finding is not true; the documents of the design say what the client shows (evidence order: `test-first`).

7. **What the code audit found in these files**
   - What: findings of `/ui-audit web code full` (2026-12-27, read at `fbf90c2ef`), given to this plan because it changes these files anyway. Each one in full, with lines, reason and expected behaviour: `.plan/orchestrator/ui-improvements-3/reviews/2026-12-27-web-code/findings.md`. Blockers and majors passed a second look; minor and polish were read once.
   - Findings:
     - WC-021 (major): Confirming own words and "none fits" can be sent twice, and the own answer is then told as answered elsewhere
     - WC-048 (major): A streaming reply loses the focus and the selection inside it on every delta, because its lists are keyed by token objects
     - WC-049 (major): A task or file chip of a chat that is not a plan's chat links to an address the app does not know
     - WC-132 (minor): A dependent part shows the wire value of the earlier answer
     - WC-133 (minor): Every reload of the decisions replaces the list by the skeleton
     - WC-134 (minor): The chat effect subscribes inside tracked reads and writes the state it reads
     - WC-136 (minor): Values that bypass the tokens
     - WC-137 (minor): More than one primary act can stand on the decisions page
     - WC-138 (minor): `localStorage` is written without a guard, and the DOM is found by test ids
     - WC-139 (minor): The reason a report of the address did not open is never taken away
     - WC-140 (minor): A reload of the list drops the older reports that were shown
     - WC-141 (minor): "Mark all shown read" stays active when the filter shows nothing
     - WC-142 (minor): A failed "mark read" after opening a report's plan, epic or project is never shown
     - WC-143 (minor): A departure this client caused is announced as "resolved in another client", and a page-1 re-read after "Show more" names a wrong item
     - WC-210 (minor): The button that loads earlier turns is labelled "Show it"
     - WC-211 (minor): The `#` reference list claims `listbox`/`option` but has none of their keys
     - WC-212 (minor): `Chat` keeps each store snapshot in deep `$state`
     - WC-213 (minor): Effects that only set state
     - WC-214 (minor): Values that bypass the tokens
     - WC-215 (minor): Words that do not come from the catalogue
     - WC-216 (minor): Scroll areas of a reply's code block and table are no keyboard stop
     - WC-217 (minor): Escape hides the chat without checking for an open composition. Left for `Chat.svelte`; the review dialog checks `isComposing` already.
   - From the landing of PLAN-3 of `ui-improvements-2` (#1040, read there at `f1ad6ba00`, not run):
     - (minor) `Chat.svelte:577-598`: when another item is chosen whose chat has an open proposal, it is announced as new, because `proposalSeeded` is not reset with the store.
     - (polish) `proposalAcceptLabel` and `proposalRejectLabel` have no caller; `acceptProposal` reads `/plans/{item id}` in vain (`chat/store.ts:383-391`, `:1455`); each item chosen with the chat open opens a chat on the server; `components-chat.adoc:32` lists `store` twice, names a `microphone` that does not exist and leaves out `project`; the comment at `EpicView.svelte:242-247` is stale; at 390 px the notice of a failed read lies under the chat.
     - To look at on the screen, with WC-049: the chips of a reply in the chat of a review or a draft; the chip of a plan may open behind the dialog.
   - The code audit, continued:
     - WC-218 (minor): An applied snapshot drops the older pages of a chat already loaded
     - WC-219 (minor): `loadOlder` repeats `fetchOlderPage` with a different end rule
     - WC-273 (polish): Small things in markup and words
     - WC-282 (polish): Leftovers
     - WC-283 (polish): Smaller deviations, one line each
     - WC-284 (polish): Two generators of the client turn id, one without the fallback the other documents
   - Handed over by `ui-improvements-2` on 2026-12-29, read again in the code at `fea1e09e3`:
     - Nine message keys of the decisions are read by no code and go: the list is finding L2-5 in `.plan/archived-orchestrators/ui-improvements-2/landings/PLAN-40.md` and the message it names. `decision.outcome.withdrawn` is read and stays. Search each in both clients first.
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css
   - Persona: plan-marshall:persona-implementer
   - Done when: each blocker, major and minor finding with a visible or reachable effect has a test that fails before its repair and passes after it; one of pure form is repaired where the plan changes the file; each one not repaired stands in the landing with its reason (evidence order: `test-first`).
8. **An event stream that fell silent is replaced**
   - What: Follow-up 1 of the T3 Code comparison (#1028): `03-web-app.adoc`, _Live updates_; the bound is the event stream keep-alive of the timeouts specification of core. Built today: `client.ts` bounds the connect only, the read has no bound, and nothing listens to `visibilitychange` or `online`. The mock sends the keep-alive and gets a scenario that stops sending without closing; the console's half is in PLAN-UI3-20 and uses it.
   - Handed over by `ui-improvements-2` on 2026-12-29, read again in the code at `fea1e09e3`:
     - Most web views ignore `reset` (the views of a plan, an epic, Running work, a decision, the reports and the settings): after it they show what they had until the next event. A replaced stream meets `reset` more often, so they read again on it.
   - Skills: pm-dev-frontend:javascript, pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
   - Persona: plan-marshall:persona-implementer
   - Done when: with a fixed clock a stream without a byte is replaced after the bound with its last event id, and one with comment lines only is not; a page that becomes visible, or a browser that is online again, after the bound reconnects at once, and before it does not (evidence order: `test-first`).
9. **Everything that blocks is announced**
   - What: Follow-up 2 of the T3 Code comparison (#1028): `decisions.adoc#announce-blocking`, `overview.needs.notify`; `createDecisionAnnouncer` announces decisions only. The text of `decision.notify.allow.title` follows `interaction-affordances.adoc`. `disk_short` is announced too: the kind itself comes with PLAN-UI3-12, so the later of the two plans adds its test.
   - Skills: pm-dev-frontend:javascript
   - Persona: plan-marshall:persona-implementer
   - Done when: one notification for each new item that blocks; none for a paused plan, a report, a due cleanup, an outdated bundle or an item found by reading again; the notification carries the subject and the reason, never the content (evidence order: `test-first`).
10. **A selection made while dictating is kept**
   - What: Follow-up 6 of the T3 Code comparison (#1028), task 3 of `doc/plans/voice-local-limit.adoc`: `03-web-app.adoc#web-voice-written-meanwhile`. Built today: both calls of `insertText` in `VoiceInput.svelte` insert over whatever is selected then.
   - Skills: pm-dev-frontend:javascript
   - Persona: plan-marshall:persona-implementer
   - Done when: the selection the field had at the press is replaced; a selection made since, and one the text around it moved, are kept with the text behind them; text typed meanwhile stays; the same for a text that waited for a field that took none (evidence order: `test-first`).
11. **The recording limit of the local speech model**
   - What: Tasks 1 and 2 of `doc/plans/voice-local-limit.adoc`: the contract, the mock (a fast and a slow local model) and the web app's side. `onboarding-steps-4-7.adoc#speech` for the check line, `chat.adoc#microphone` for the recording, `01-roles-and-configuration.adoc#transcribe-speed` of core for the real-time factor. Built today: only the text of the check line, `onboard.roles.speech.limit`; `web.voice.recording_limit` is missing. PLAN-UI3-10 changes `SpeechLine.svelte` too: the later of the two merges `main` first. The terminal's side is in PLAN-UI3-18.
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-dev-frontend:javascript
   - Persona: plan-marshall:persona-implementer
   - Done when: a contract test reads the real-time factor and the longest recording in time, and an answer without them; against the slow model of the mock the check line names the limit, the time shows it from the start, and the recording ends at it with its text; the fast model's recording runs to two minutes and shows no limit (evidence order: `test-first`).
12. **The planning role at work in an epic's review**
   - What: `work-actions.adoc:357`: before the first item, the view shows the planning role at work on its proposals for the open items (`review.propose`; core, `state-catalogue/17-epic-decomposition-and-review.adoc:109-116`, the job `review-proposals`). The web app and the terminal show it, the mock serves a review whose proposals arrive one after the other, and an item whose proposal has arrived shows it without a new opening of the review.
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-dev-frontend:javascript, pm-dev-frontend:css
   - Persona: plan-marshall:persona-implementer
   - Done when: against the mock a review opens while proposals are missing and both clients say that the role is at work; each proposal appears on its item when it arrives, and what the operator is typing stays; with the last one the line goes; a role that is lost or finds nothing is said in words, and the items can be decided without a proposal (evidence order: `test-first`).
13. **What the contract answered: reviews, decisions and the chat**
   - What: Documentation #314 (`b011b1f`, 2026-12-30) answered the clients' questions, and `06-event-catalogue.adoc` and `decisions.adoc` followed in #1062. Read at `f838cb295`, no code knows any of it. `pm-api`, the mock and both clients together:
     - **A review's item** (R-2, R-3; `02-local-api-resources.adoc#register-review`) carries `disposition_origin` when it was decided in a chat, `draft` (with `item_id`) and `read_back` (with `item_id`). `ReviewResource` holds one `draftedPlan` and one `readBack` for the whole review, `ReviewItemResource` neither: they move to the item. Both clients offer the act on a drafted plan of an earlier run, under its own item only, and the mark `changed in the chat` comes from the wire.
     - **A changed row of a decomposition's draft** carries `origin`: its mark comes from the wire too (`EpicDecompositionView`).
     - **Who answered a decision** (D-2): the closing `answer` and the event `decision.answered` carry `device`, the label, for the channel `web`. `DecisionAnsweredEvent` has address, revision and channel. The web app then says `decision.chat.closed_elsewhere`, else `…_no_device`, as `decisions.adoc:130` states; the terminal's sentence names neither and stays.
     - **A message for a chat that is gone** (C-4): `ChatTurnRequest` sends `chat_id`; on `409` `conflict` the text stays with its writer, who is told that another chat is open now. It is not sent again by itself.
     - **Whether the role may propose a revision now** (C-5): the chat's reading carries `can_propose_revision`. The clients follow it and derive nothing from the phase.
     - **The plan of a task or a file** (C-6): a reference of these kinds may carry `subject` `{kind, id}`. **`TurnRef` throws on it today**, so one such reference makes the turn unreadable. With it the chip leads to its plan (WC-049); without it, it stays text.
     - **The question a project's setup waits on** (S-2): the setup's wait state carries `question_id`, absent while it waits on none. The chat of the setup opens on that decision (`…/workspace/decisions/{question_id}/chat`), in the web app beside the step; the clients still never pick it from the list of decisions. PLAN-UI3-11 left this out, PLAN-UI3-26 works in `ProjectOnboardingView.svelte` and lands first.
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-dev-frontend:javascript
   - Persona: plan-marshall:persona-implementer
   - Done when: a contract test reads each member, and an answer without it; against the mock, in both clients unless one is named: a review with two drafted plans, closed and opened again, shows each under its item and stages the right one; the mark of the chat is there in a second browser; a decision answered in another browser names that browser in the web app; a message to a chat that was replaced is refused, keeps its text and says why; a chat in finalize after the merge offers no revision and one before it does; a turn with a task of another plan is read and leads to that plan; the chat of a setup that waits on the second of two open decisions opens on the second (evidence order: `test-first`).
14. **A typed answer is not lost without a question**
   - What: Left by PLAN-UI3-10 (WR2-033, read at `0210c599f`): the guard of the decision view knows the notes only (`DecisionView.svelte:835`, `noteUnsent` over `partNotes`), so an answer typed under "In your own words" (`ownWordsTexts`) goes with the next click in the rail. And _Close_ of a decision opened in place on a plan's page (`PlanView.svelte`, `closeInPlace`) asks nobody, although `components-fields.adoc:115` says that closing asks.
   - Skills: pm-dev-frontend:javascript
   - Persona: plan-marshall:persona-implementer
   - Done when: with a typed answer, with a typed note, and with both, leaving by the rail and by _Close_ in place asks once; _Stay_ keeps the text, _Leave_ goes on once; an answered decision asks nothing (evidence order: `test-first`).

### Settle first

- **How a client learns that the role is still at work** (deliverable 12): `GET …/registers/{register}` names per item `proposal`, `disposition` and `version`, and no member for the work itself. Read `02-local-api-resources.adoc#register-review` again; if it still names none, an open item without a proposal is all a client knows, which does not tell "at work" from "failed": the plan proposes a member, builds it against the mock, and the landing lists it as an ask. `epic.register_changed` announces a change on the epic's stream, which the clients follow with PLAN-UI3-25; until then the mock sends it on both.
- The catalogue lacks `web.voice.recording_limit` (`chat.adoc`; from the document review, open at `2319826aa`): it comes with deliverable 11.
- **A closed decision can be read** (D-1, answered by documentation #303, `01-processes-and-transport.adoc`): `GET` of a decision goes on answering `200`, read only, with `status` (`answered`, `withdrawn`, `cancelled`), its parts, options, closure reason and closing `answer`. The page shows the question, the answer, who answered and when; the id alone only after `target_not_found` (deleted by cleanup) or `scope_not_found` (an entry no longer pending). The mock serves closed decisions.
- **The machine has no decision any more** (#303): `/api/v1/machine/decisions` goes from the mock (`MockRuntimeEngine.java:3288`, `running-work.json:173,9330`) and from `client.test.ts:452` and `attention.test.ts:144`; deliverable 1 loses "the machine's". `reports.adoc:202` and `04-console.adoc:167` follow. A chat below `/machine` stays refused.
- Which item a drafted plan belongs to is served since documentation #314 (deliverable 13): the act is off only where an answer names no item.
- The address of a decision does not name the kind of its scope, so a plan and an epic of one id share it: the web app's own address gets the kind.
- **A chip for a task or file without its plan is plain text;** the contract lets the runtime send the subject with it since documentation #314 (deliverable 13). The link to `/plans?open=task:` goes with its test (WC-049).
- Since PLAN-UI3-6 `SideColumn` no longer scrolls: its content needs `flex: 1 1 auto; min-block-size: 0`.
- **The chat of a review, `ChatPanel` and WC-220 are done** by PLAN-3 of `ui-improvements-2` (#1040). WR2-382 is settled there: check it, build nothing twice.

## Standing Constraints

- **Runner:** `/land-spec`; `.claude/skills/land-spec/SKILL.md` governs setup, builds, gates, reviews, merge and landing.
- **At most 90 changed files** in a pull request; the estimate is 65, and about 98 with deliverable 7: then deliverable 7 is a pull request of its own, and deliverables 8 to 12 (about 35 files more) go with it, or are a third one if that passes 90; deliverable 13 (about 35 files) is a pull request of its own, best the first: deliverables 1, 4 and 5 build on its members. Count at the setup and again before the pull request; above 90, split by deliverable so that each part builds alone.
- **The located lines are leads.** They were read at `a279b859f`, before other plans of this epic landed: read each place again, and look at the screen in both languages before repairing what was only read. A finding that is already repaired is named in the landing with the line that proves it.
- **A decision wins over a finding's proposal:** _The collected questions, answered_ and _From the landing of PLAN-43_ in `epic.md`. What the design does not say is a question to the operator, not a choice of the run.
- **The client writes the words,** the runtime serves a key with its values. Where only the mock was changed because a real runtime does not serve it yet, the landing lists the member as an ask to core or the daemon; nothing is filed there without the operator's word.
- **Texts belong to both clients:** a changed key is searched in `pm-web-app` and `pm-operator`, and the tests of both follow. German acts in the du form; words for leaving stay.
- **Ports:** mock web `21090`, app `21091`. Never stop or reuse a process this worktree did not start.
- **No new dependency or plugin.** Java 25, no generic exception caught or thrown, JUnit 5 only, input from `Generators`; no timer wait in a test; `svelte/store` stays the state model; no shim and no second spelling.
- **The theme audit runs on `main` only,** so no check of a pull request sees it break (#1017 did, #1019 repaired it). Run `npm run test:theme` in `pm-web-e2e` before each pull request that changes a view's layout, its first screen or its colours, and correct its steps in the same pull request.
- **Zero open Sonar findings** on the new code; `sonar_open_new_issues=N` in the landing message (`unknown` for a failed read, never `0`). A dismissal only on the operator's selection.
- **Web skills (the operator, 2026-11-29):** load `svelte-core-bestpractices` before the first change to a Svelte file and `modern-web-guidance` before the first change to HTML, CSS or client code (only `search` and `retrieve`, with `DISABLE_TELEMETRY=1`). Where they disagree with this repository, the repository wins.
- **Parts copied by `cui-workflow`** (rule 7 of the epic) that change here are named in the landing, each with its finding or decision.
- The main checkouts are never edited; work only in the session's own worktree and branch. Other plans run at the same time.

## Claim Labels

- OBSERVED: each finding was seen on a screen by the review of 2026-12-26 — read in `findings.md` of the review
- HYPOTHESIS: the cause and the files of each finding — read by sub-agents at `a279b859f`, not run; confirm at the lines in `located/` (verify-at-outline)
- HYPOTHESIS: the pull request stays at about 65 files — confirm by counting at the setup (verify-at-outline)

## Expected Surface

The unit test beside each named part belongs to it. New files are named in the deliverables.

- HYPOTHESIS: `pm-web-app/src/lib/views/DecisionView.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/DecisionView.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/views/InboxView.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/InboxView.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/views/EpicView.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/EpicView.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/views/PlanView.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/PlanView.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/views/ReportsView.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/ReportsView.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/components/RadioGroup.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/RadioGroup.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/components/CheckGroup.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/CheckGroup.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/components/EvidenceView.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/EvidenceView.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/components/FindingsReviewModal.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/FindingsReviewModal.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/components/Chat.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/Chat.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/components/ChatTranscript.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/ChatTurn.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/ChatTurn.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/components/ProposalCard.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/ProposalCard.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/components/Compose.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/Compose.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/chat/store.ts`
- HYPOTHESIS: `pm-web-app/src/lib/chat/store.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/chat/messages.ts`
- HYPOTHESIS: `pm-web-app/src/lib/stores/attention.ts`
- HYPOTHESIS: `pm-web-app/src/lib/stores/attention.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/utils/reportDetail.ts`
- HYPOTHESIS: `pm-web-app/src/lib/api/decisionAddress.ts`
- HYPOTHESIS: `pm-web-app/src/lib/routes.ts`
- HYPOTHESIS: `pm-web-app/src/lib/routes.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/api/client.ts`
- HYPOTHESIS: `pm-web-app/src/lib/api/client.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/stores/runtime.ts`
- HYPOTHESIS: `pm-web-app/src/lib/stores/runtime.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/utils/reviewProposal.ts`
- HYPOTHESIS: `pm-web-app/src/lib/utils/reviewProposal.test.ts`
- HYPOTHESIS: `pm-mock-runtime/src/main/java/de/planmarshall/mock/runtime/MockRuntimeEngine.java`
- HYPOTHESIS: `pm-mock-runtime/src/test/java/de/planmarshall/mock/DecisionsScenarioTest.java`
- HYPOTHESIS: `pm-mock-runtime/src/main/resources/scenarios/running-work.json`
- HYPOTHESIS: `pm-mock-runtime/src/main/resources/scenarios/reports-and-system.json`
- HYPOTHESIS: `pm-web-e2e/tests/decisions.spec.js`
- HYPOTHESIS: `pm-web-e2e/tests/chat.spec.js`
- HYPOTHESIS: `pm-web-e2e/tests/inbox.spec.js`
- HYPOTHESIS: `pm-web-e2e/tests/control.spec.js`
- HYPOTHESIS: `pm-api/src/main/resources/messages/decisions.en.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/decisions.de.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/control.en.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/control.de.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/overview.en.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/overview.de.properties`
- HYPOTHESIS: `doc/design/shared/decisions.adoc`
- HYPOTHESIS: `doc/design/shared/work-actions.adoc`
- HYPOTHESIS: `doc/design/shared/reports.adoc`
- HYPOTHESIS: `doc/design/shared/needs-and-find.adoc`
- HYPOTHESIS: `doc/design/web-app/chat.adoc`
- HYPOTHESIS: `doc/design/web-app/navigation.adoc`
- HYPOTHESIS: `pm-web-app/src/lib/chat/client.ts`
- HYPOTHESIS: `pm-web-app/src/lib/chat/markdown.ts`
- HYPOTHESIS: `pm-web-app/src/lib/components/ActMenu.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/BlockPalette.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/Button.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/ChatMarkdown.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/ChatStatusCard.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/CodeField.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/CredentialEntry.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/Dialog.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/WorkControlPanel.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/BrowserSettingsView.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/CleanupView.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/CompletionReportView.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/DecompositionReviewView.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/EpicAdoptView.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/EpicDecompositionView.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/OverviewView.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/StartView.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/SystemView.svelte`
- HYPOTHESIS: `pm-web-app/src/routes/+layout.svelte`
- OBSERVED: `pm-mock-runtime/src/main/java/de/planmarshall/mock/http/MockEventStream.java`
- OBSERVED: `pm-web-app/src/lib/components/VoiceInput.svelte`
- OBSERVED: `pm-web-app/src/lib/components/VoiceInput.test.ts`
- OBSERVED: `pm-web-app/src/lib/voice/insertText.ts`
- OBSERVED: `pm-web-app/src/lib/voice/insertText.test.ts`
- OBSERVED: `pm-web-e2e/tests/voice.spec.js`
- OBSERVED: `pm-api/src/main/java/de/planmarshall/api/speech/LocalSpeechModel.java`
- OBSERVED: `pm-api/src/test/java/de/planmarshall/api/speech/SpeechContractTest.java`
- OBSERVED: `pm-mock-runtime/src/main/java/de/planmarshall/mock/runtime/SpeechRegistry.java`
- OBSERVED: `pm-mock-runtime/src/test/java/de/planmarshall/mock/SpeechRoleScenarioTest.java`
- OBSERVED: `pm-mock-runtime/src/main/resources/scenarios/onboarding.json`
- OBSERVED: `pm-mock-runtime/src/main/resources/scenarios/fully-onboarded.json`
- OBSERVED: `pm-api/src/main/resources/messages/common.en.properties`
- OBSERVED: `pm-api/src/main/resources/messages/common.de.properties`
- OBSERVED: `pm-web-app/src/lib/views/onboarding/SpeechLine.svelte`
- OBSERVED: `pm-web-app/src/lib/voice/dictation.ts`
- OBSERVED: `pm-web-app/src/lib/stores/projectSpeech.ts`
- OBSERVED: `pm-web-e2e/tests/speech-role.spec.js`
- OBSERVED: `pm-api/src/main/java/de/planmarshall/api/control/ReviewResource.java`
- OBSERVED: `pm-api/src/main/java/de/planmarshall/api/control/ReviewItemResource.java`
- OBSERVED: `pm-api/src/test/java/de/planmarshall/api/control/ReviewResourceTest.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/ReviewDialogue.java`
- OBSERVED: `pm-api/src/main/java/de/planmarshall/api/control/ReviewResource.java`
- OBSERVED: `pm-api/src/main/java/de/planmarshall/api/control/DraftedPlan.java`
- OBSERVED: `pm-api/src/main/java/de/planmarshall/api/control/ReviewReadBackResource.java`
- OBSERVED: `pm-api/src/main/java/de/planmarshall/api/decision/DecisionAnsweredEvent.java`
- OBSERVED: `pm-api/src/main/java/de/planmarshall/api/event/EventName.java`
- OBSERVED: `pm-api/src/main/java/de/planmarshall/api/chat/ChatTurnRequest.java`
- OBSERVED: `pm-api/src/main/java/de/planmarshall/api/chat/TurnRef.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/WorkChatDialogue.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/ChatRevisionText.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/actions/WorkActionsClient.java`
- OBSERVED: `pm-web-app/src/lib/views/ProjectOnboardingView.svelte`

## Dependencies and Sequencing

- Depends on: PLAN-UI3-4, PLAN-UI3-6
- It may run beside PLAN-UI3-7: they share five common files (`PlanView.svelte`, `client.ts`, `runtime.ts`, `routes.ts`, the mock engine), each in other places. Shares `DecisionView` and `runtime.ts` with PLAN-40, which has landed before PLAN-UI3-4 starts.
- PLAN-3 of `ui-improvements-2`, which changed the same views, has landed (#1040).

## Hand-Off Command

```text
/land-spec .plan/orchestrator/ui-improvements-3/plans/PLAN-UI3-9-decisions-reviews-and-chat.md
```

## Write-Boundary

The plan implementing this spec edits repository source and ITS OWN plan directory only. It never creates, edits, or deletes any file under `.plan/orchestrator/`, with the one exception of its own `inbox/{sender}-{seq}` message through the inbox verb; the exception's qualifiers and the sole sanctioned write mechanism are stated in `persona-plan-orchestrator/standards/orchestration-model.md` § Ledger Write-Boundary.
