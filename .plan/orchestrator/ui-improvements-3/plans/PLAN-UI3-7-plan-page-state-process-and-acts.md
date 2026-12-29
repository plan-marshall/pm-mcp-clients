# PLAN-UI3-7: The page of a plan: its state, its process, its holds and its acts

epic: ui-improvements-3
workstream: WS-05

> Staged plan spec for `/land-spec`, cut on 2026-12-27 on the operator's word ("yes" to cutting and staging the web and terminal plans).
> Sources: the two reviews in `.plan/archived-orchestrators/ui-improvements-2/reviews/`, the agreed design in `doc/design/`, the decisions in `.plan/orchestrator/ui-improvements-3/epic.md`. Where each finding sits in the code: `.plan/orchestrator/ui-improvements-3/located/`.

## Objective

Plan C of the design review: a person sees at once what a plan does, how long, and where it stands in its process, also with forty steps. Joined with the findings on holds and acts, which live in the same files.

## Deliverables

1. **Every step has an address**
   - What: `nodeIdOfPath` splits `node=` at each slash, and the engine's ids contain one. Every step can be selected and is reached by _Jump to now_ (DR-01, DR-30).
   - Findings:
     - WR2-305 (polish): /plans/…/tasks/…, the plan's column: No part is marked as the one the open task belongs to.
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css
   - Persona: plan-marshall:persona-implementer
   - Done when: each finding above has a test that fails before its repair and passes after it, or one line in the landing that says why none can or that the finding is not true; the documents of the design say what the client shows (evidence order: `test-first`).
2. **The route**
   - What: The process opens where the plan is, an ended one at its end; what is done is folded and says its state, runs, time and tasks; all steps are one button away (DR-19, DR-21, DR-31). A unit of more than twelve steps is a list. The fold rules stand in one table that the terminal follows.
   - Findings:
     - WR2-081 (minor): Process tab, box of the rail: The box of the rail ends above the running or waiting phase, or cuts a phase or "Öffne ›" in half, though the page has room below.
     - WR2-303 (polish): Process tab, inside execute: A part carries a bare "3" under "running 6 min".
     - WR2-304 (polish): Plan and task: "Open ›", "Back to Fix Relay Transport" and the tool names "read", "bash" are in brand violet.
     - WR2-367 (polish): /designer, a node of the flow: The frame of the node has no left side; the box is open towards the line.
     - WR2-306 (polish): Intent tab, criteria: The verdicts end at two right edges, 1403 and 1416 px.
     - WR2-307 (polish): Intent of plans and epics: Paths break after "pm-" and inside "ja/va"; lists have no space after the comma: "relay,2 · Keep", "AC-001,AC-004".
     - WR2-088 (minor): Intent tab of a plan with little in it: "Choices", "Open questions" and "Deferred" stand as headings with nothing below, while "Non-goals" says "none stated".
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css
   - Persona: plan-marshall:persona-implementer
   - Done when: each finding above has a test that fails before its repair and passes after it, or one line in the landing that says why none can or that the finding is not true; the documents of the design say what the client shows (evidence order: `test-first`).
3. **The head and the words**
   - What: The head stays, process and details scroll each on their own; the state speaks first with its own time (DR-03, DR-08, DR-20). Words of `plan-route-texts.adoc`, shared keys, so terminal tests that pin them follow (DR-25, DR-26, DR-28, DR-29).
   - Findings:
     - WR2-008 (major): plan that is pausing: After Pause the head of the plan still says "running"; the only change is that "Pause" became "Start".
     - WR2-076 (minor): Head of a plan off track: The banner says "off track: repeating" and nothing else: not which task, and it leads nowhere.
     - WR2-101 (minor): Process tab, a branch not taken: "not taken" / "nicht genommen" has the empty circle of "planned"; only the grey text differs.
     - WR2-129 (minor): line after "Retry now": "relay-docs goes on" stands in a violet box among Chat and "Design process", where "Resolve the hold" was, and looks like a button.
     - WR2-315 (polish): Ended task and ended plan: Finished work speaks as if it went on: "No activity entries yet." and "18 k tokens so far" on a task that is done, "tokens so far" on a plan that has ended.
     - WR2-074 (minor): Tokens line of plans and epics: The line is in mono type; its switch "By phase and role" / "Per plan" looks like more of the text and stands 4 px lower.
     - WR2-085 (minor): /plans/session-log-merged, head: The link to the completion report is called "Show the details" / "Zeige die Details".
     - WR2-084 (minor): Process tab, narrative of a phase: The narrative names phase, state and time, not the unit the phase comes from, and does not open it.
     - WR2-320 (polish): phase and role in rows and heads: "outline · outline": phase and role have the same word and no label.
     - WR2-377 (polish): head of a plan, the acts: A running plan offers "Pause", "Chat"; a plan that waits for a person offers "Chat", "Pause".
     - WR2-089 (minor): Intent tab, builder check: The question that "needs you" carries "✓ recommended" without saying what is recommended.
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css
   - Persona: plan-marshall:persona-implementer
   - Done when: each finding above has a test that fails before its repair and passes after it, or one line in the landing that says why none can or that the finding is not true; the documents of the design say what the client shows (evidence order: `test-first`).
4. **What a step waits for, and the holds**
   - What: Each open wait on a line of its own (DR-05). Every hold is listed, with its cause as the title, since when, and what is awaited; the dialog never opens on its own. The act that lifts a hold is "Unblock".
   - Findings:
     - WR2-121 (minor): plan that holds: Opening the plan throws a dialog over it at once.
     - WR2-122 (minor): plan with several holds: The dialog says "fix-relay is stalled" and nothing else.
     - WR2-123 (minor): title and facts of a hold: "relay-docs holds: a held item", in German "wird durch einen aufgehaltenen Eintrag aufgehalten"; the button says "Hemmnis", the title "Sperre".
     - WR2-142 (minor): dialog of an overdue wait: Only the cause is there.
     - WR2-378 (polish): foot of the dialogs: "Close" stands first in the settings and in the reviews of findings and watches, and last in the dialogs of a hold.
     - WR2-321 (polish): long German act in the hold dialogs: "Brich den Plan wegen der Integritätssperre ab…" is wider than the dialog's content and reaches 6 px out to the left.
     - WR2-141 (minor): dialog of an overdue wait: The acts read "Observe now" and "Cancel run", in the German dialog too.
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css
   - Persona: plan-marshall:persona-implementer
   - Done when: each finding above has a test that fails before its repair and passes after it, or one line in the landing that says why none can or that the finding is not true; the documents of the design say what the client shows (evidence order: `test-first`).
5. **Pause, end and settings**
   - What: "Hold" is only the condition, the person's own act is "pause". Ending says "End the plan…" and names what ends; the same rule for the reason at each place; an act shows that it runs, and what came of it.
   - Findings:
     - WR2-082 (minor): Menus of plan, epic and row: The act that ends the work is called "Cancel" / "Brich den Plan ab".
     - WR2-124 (minor): confirmation of an act on a hold: The title is the button's text with its dots: "Accept the change…", "Abort the plan…", and so is the final red button.
     - WR2-125 (minor): ending a plan from its hold: "End the plan…" and "Abort the plan…" are red and ready with an empty "Reason for this act".
     - WR2-126 (minor): pause dialog: Three bare choices "Now", "After the current task", "After the current phase" with gaps where a line would stand.
     - WR2-127 (minor): dialog that ends or abandons a plan: Missing: what ends (jobs, tasks) and that the epic is told.
     - WR2-128 (minor): plan settings: Name and value run together: "Posture standard", "Provider issues GitHub", "Role implement Claude Code – sonnet-5.5".
     - WR2-130 (minor): last line of the archive check: Raw pattern on the screen: "carried into the archive: {findings, plural, one {# kept finding} other {# kept findings}} · {watches, plural, …".
     - WR2-133 (minor): ending an epic: its plans: "1 plan runs", while the epic behind it has one running, one paused and one plan waiting for you.
     - WR2-134 (minor): "Next plan" with nothing to start: After the last startable plan was started, "Next plan" stays the filled first act but names no plan.
     - WR2-266 (minor): Nothing says that a plan was ended: After the act the dialog closes, "Pause" and most of the menu are gone, and no line says that the plan was ended or where to find it now.
     - WR2-277 (minor): The acts of a plan jump when one is refused: The acts stand at the right of the title.
     - WR2-323 (polish): common files allowed at 0: "a plan starts beside a running one only while they share at most no file", "solange sie höchstens keine Datei teilen".
     - WR2-381 (polish): A slow act gives no sign that it is on its way: The dialog closes at once.
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css
   - Persona: plan-marshall:persona-implementer
   - Done when: each finding above has a test that fails before its repair and passes after it, or one line in the landing that says why none can or that the finding is not true; the documents of the design say what the client shows (evidence order: `test-first`).
6. **The list beside the plan**
   - What: It holds and marks the opened plan, also an ended one, and shows the epic it belongs to.
   - Findings:
     - WR2-080 (minor): List column beside a plan or an epic: The epic or project as a column is one link, the words "Running work" and the running plans.
     - WR2-086 (minor): List column beside a plan or epic that is not in it: An ended, waiting, paused or staged plan is open, but the list beside it neither holds nor marks it.
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css
   - Persona: plan-marshall:persona-implementer
   - Done when: each finding above has a test that fails before its repair and passes after it, or one line in the landing that says why none can or that the finding is not true; the documents of the design say what the client shows (evidence order: `test-first`).

7. **What the code audit found in these files**
   - What: findings of `/ui-audit web code full` (2026-12-27, read at `fbf90c2ef`), given to this plan because it changes these files anyway. Each one in full, with lines, reason and expected behaviour: `.plan/orchestrator/ui-improvements-3/reviews/2026-12-27-web-code/findings.md`. Blockers and majors passed a second look; minor and polish were read once.
   - Findings:
     - WC-007 (major): The act bar of a plan or an epic is read once and never again while the page stays open
     - WC-008 (major): A failed read of the acts leaves "…" standing, with no way to try again
     - WC-011 (major): The common-files dialog sends an empty or negative number with Save enabled, and the control dialogs draw raw inputs whose hints are not tied to them
     - WC-012 (major): A failed read of a task's activity is shown as "No activity entries yet."
     - WC-013 (major): Token breakdown: a failed read says "not reported yet", and the answer is not bound to the plan it was asked for
     - WC-055 (minor): `WizardPage` moves the focus where its two sibling templates deliberately do not, and has no fallback when the chat hides. Of the same kind: `StartView.hideStartChat` (`:558-562`) does not return the focus on a wide window; PLAN-UI3-11 repairs it if it runs first.
     - WC-062 (minor): `ObjectPage` draws a pill around the id slot
     - WC-082 (minor): Empty terms in the hold's list of facts
     - WC-083 (minor): OutlineTree's ARIA departs from its specification
     - WC-084 (minor): Intent sections draw a heading over an empty list
     - WC-085 (minor): The default address of a decided question is the old one
     - WC-086 (minor): A criterion link of the outline is a hand-built plan address that drops the lens's keys
     - WC-087 (minor): Rows that are controls have no 44 px target on the phone
     - WC-088 (minor): State and brand colours used outside their one meaning
     - WC-089 (minor): The settings dialogue shows "…" where it has no record
     - WC-090 (minor): A failed read hands the exception's message to `ErrorState` as its code
     - WC-091 (minor): State reset and state sync done in effects
     - WC-092 (minor): Focus return looks up controls by test id across the whole document
     - WC-093 (minor): Row links are built by hand
     - WC-094 (minor): Untrusted titles and task labels reach text sinks without `stripControlSequences`
     - WC-095 (minor): The route pane's widths differ from the design's
     - WC-096 (minor): Lists without a key, and the activity feed keyed by position
     - WC-097 (minor): Behaviour hangs on `data-testid` and on other components' private class names
     - WC-098 (minor): A queued revision "after task" without a task id prints an open sentence
     - WC-099 (minor): Tab panels and regions: names not tied to their tab, a name used twice, a control pointing at an absent element
     - WC-101 (minor): The label of an act the table does not know fits only plans and epics
     - WC-103 (minor): Values that bypass the tokens
     - WC-104 (minor): Lists keyed by index or not keyed
     - WC-265 (polish): An unknown hold act shows its raw id; `show_pr` without a URL reads "#0"
     - WC-266 (polish): Dead and doubled style and markup
     - WC-267 (polish): Addresses and small texts written by hand
     - WC-268 (polish): Physical properties beside logical ones
     - WC-270 (polish): Small markup details
   - Left by PLAN-UI3-6, `.plan/orchestrator/ui-improvements-3/landings/PLAN-UI3-6.md`:
     - **Major:** a decision or report opened in place beside the plan takes `min(560px, 45vw)` and does not shrink (`PlanView.svelte:3736-3745`): with the rail open the plan keeps about 330 px at 1024 and 190 px at 768. Below the width for two columns the object stands alone, as `plan-view-interaction.adoc` says; the test runs at 768, 1024 and 1280, not only at 1440. It is what is left of WR2-001.
     - When the archive check cannot be read, the dialog says so twice: in its body and beside the grey act (`WorkControlPanel.svelte:1188,1211` at `f1ad6ba00`); `showReason={false}` is missing.
     - The runtime's English reason for an act now stands visibly on a German page (`byState.ts` `withAvailability`): the client words the reasons it knows by their key and shows none it does not know.
     - While an epic is still being read, the reason beside _Next plan_ appears and goes again (`WorkControlPanel.svelte:241-251` at `f1ad6ba00`).
     - While a decision is open in place, its one-column window takes the bracket keys and does nothing.
     - `components.adoc:154` names two callers of `showReason={false}`, the compact `ActionBar` is a third; the table of tones in `components-tags.adoc` lacks `landing` and `shipped`.
   - From the landing of PLAN-UI3-14 and the open points decided on 2026-12-29:
     - (major) The epic's settings show _Plans at once_ read-only and send the person to the project's settings, which count for later epics only. The design has it as a number field of at least 1, saved with `PUT /api/v1/epics/{epic_id}/settings` (`work-actions.adoc#epic-settings`; the mock serves it). Build the field; `control.epic.settings.scope_ways` goes.
     - With a plan that can start and an unknown count of running plans the design starts it and asks nothing; the web app always asks (`WorkControlPanel.chooseEpic`), the terminal does it right.
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css
   - Persona: plan-marshall:persona-implementer
   - Done when: each blocker, major and minor finding with a visible or reachable effect has a test that fails before its repair and passes after it; one of pure form is repaired where the plan changes the file; each one not repaired stands in the landing with its reason (evidence order: `test-first`).
8. **The changes of a plan by commit, and a task that waits for a usage limit**
   - What: Follow-ups 5 and 7 of the T3 Code comparison (#1028), the web app's part: `plan-view.adoc#by-commit` and _A Leaf_ there. Records, words and mock come from the last deliverable of PLAN-UI3-4.
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css
   - Persona: plan-marshall:persona-implementer
   - Done when: choosing a commit shows its files and names it in the head; one commit offers no choice; a chosen commit stays chosen on `plan.change_captured`, and one a rebase replaced returns to all changes and says so; a task at the usage limit names the harness and the time, carries no `!` and leads to the role's settings (evidence order: `test-first`).

### Settle first

- Changes by commit: a commit that is none of the plan's is refused with `target_not_found`, no longer `not_found` (documentation #304); so a client notices that a rebase replaced the chosen commit.
- Texts the design has and the catalogue lacks (from the document review, open at `2319826aa`): `control.hold.awaits*`, `control.hold.before`, `control.hold.overdue.changed`, `control.hold.rebaseline.*`, `control.hold.give_up_landing.explain`. Each is added with the part of the hold that shows it; one that no screen of this plan shows is named in the landing. Compare `control.hold.act.*` one by one; most exist.
- The designer's link is the last of the acts (`plan-view.adoc:59`, `components.adoc:361`); `process-designer.adoc:51` follows.
- Left-out steps can be selected and show their reason; `plan-view-interaction.adoc:100` follows line 107.
- Several waits come from the mock only (core answers `ui-improvements-orchestrator-010`): build for one and for many.
- PLAN-UI3-6 has moved the page onto the shared columns: keep that.
- Since PLAN-UI3-6 plan, task and list are levels of the column engine (`columnLevels`), `.plan-view__levels` is gone, tones come from `stateTone` only, and `Button` prints its `disabledReason` by default (`showReason={false}` where the sentence already stands).
- `plan-view.adoc` says a binary file shows only its row; since PLAN-UI3-6 an opened one is named as a text file is. The sentence follows the app.
- The columns slide in at a lower opacity: an accessibility check right after a change of the width runs under reduced motion. The console's "ResizeObserver loop" line may come from a missing `scrollbar-gutter: stable` on `.triage-page__column` and `.app-body` (a lead, unproven); the re-measuring of the plan's column has no test yet.

## Standing Constraints

- **Runner:** `/land-spec`; `.claude/skills/land-spec/SKILL.md` governs setup, builds, gates, reviews, merge and landing.
- **At most 90 changed files** in a pull request; the estimate is 75, and about 105 with deliverable 7: then deliverable 7 is a pull request of its own; deliverable 8 goes with the smaller of the two. Count at the setup and again before the pull request; above 90, split by deliverable so that each part builds alone.
- **The located lines are leads.** They were read at `a279b859f`, before other plans of this epic landed: read each place again, and look at the screen in both languages before repairing what was only read. A finding that is already repaired is named in the landing with the line that proves it.
- **A decision wins over a finding's proposal:** _The collected questions, answered_ and _From the landing of PLAN-43_ in `epic.md`. What the design does not say is a question to the operator, not a choice of the run.
- **The client writes the words,** the runtime serves a key with its values. Where only the mock was changed because a real runtime does not serve it yet, the landing lists the member as an ask to core or the daemon; nothing is filed there without the operator's word.
- **Texts belong to both clients:** a changed key is searched in `pm-web-app` and `pm-operator`, and the tests of both follow. German acts in the du form; words for leaving stay.
- **Ports:** mock web `21070`, app `21071`. Never stop or reuse a process this worktree did not start.
- **No new dependency or plugin.** Java 25, no generic exception caught or thrown, JUnit 5 only, input from `Generators`; no timer wait in a test; `svelte/store` stays the state model; no shim and no second spelling.
- **The theme audit runs on `main` only,** so no check of a pull request sees it break (#1017 did, #1019 repaired it). Run `npm run test:theme` in `pm-web-e2e` before each pull request that changes a view's layout, its first screen or its colours, and correct its steps in the same pull request.
- **Zero open Sonar findings** on the new code; `sonar_open_new_issues=N` in the landing message (`unknown` for a failed read, never `0`). A dismissal only on the operator's selection.
- **Web skills (the operator, 2026-11-29):** load `svelte-core-bestpractices` before the first change to a Svelte file and `modern-web-guidance` before the first change to HTML, CSS or client code (only `search` and `retrieve`, with `DISABLE_TELEMETRY=1`). Where they disagree with this repository, the repository wins.
- **Parts copied by `cui-workflow`** (rule 7 of the epic) that change here are named in the landing, each with its finding or decision.
- The main checkouts are never edited; work only in the session's own worktree and branch. Other plans run at the same time.

## Claim Labels

- OBSERVED: each finding was seen on a screen by the review of 2026-12-26 — read in `findings.md` of the review
- HYPOTHESIS: the cause and the files of each finding — read by sub-agents at `a279b859f`, not run; confirm at the lines in `located/` (verify-at-outline)
- HYPOTHESIS: the pull request stays at about 75 files — confirm by counting at the setup (verify-at-outline)
- HYPOTHESIS: a real runtime will serve the members of the time as `02-local-api-resources.adoc#plan-time` states them; the engine's side is not built yet — confirm at `origin/main` of `plan-marshall-documentation` (verify-at-outline)

## Expected Surface

The unit test beside each named part belongs to it. New files are named in the deliverables.

- HYPOTHESIS: `pm-web-app/src/lib/views/PlanView.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/PlanView.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/components/OutlineTree.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/OutlineTree.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/components/FlowRail.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/FlowRail.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/components/NodeNarrative.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/NodeNarrative.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/components/BuilderCheckList.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/BuilderCheckList.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/components/PhaseLabel.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/PhaseLabel.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/components/PlanIntentPanel.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/PlanIntentPanel.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/components/EpicIntentPanel.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/EpicIntentPanel.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/components/WorkControlPanel.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/WorkControlPanel.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/components/HoldResolutionModal.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/HoldResolutionModal.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/components/PlanSettingsModal.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/PlanSettingsModal.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/components/WorkListColumn.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/WorkListColumn.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/templates/ObjectPage.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/templates/ObjectPage.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/utils/processNode.ts`
- HYPOTHESIS: `pm-web-app/src/lib/utils/processNode.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/actions/byState.ts`
- HYPOTHESIS: `pm-web-app/src/lib/actions/byState.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/stores/runtime.ts`
- HYPOTHESIS: `pm-web-app/src/lib/stores/runtime.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/routes.ts`
- HYPOTHESIS: `pm-web-app/src/lib/routes.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/api/client.ts`
- HYPOTHESIS: `pm-web-app/src/lib/api/client.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/icons/workflowIcons.ts`
- HYPOTHESIS: `pm-web-app/src/lib/icons/workflowIcons.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/display/index.ts`
- HYPOTHESIS: `pm-web-app/src/lib/display/index.test.ts`
- HYPOTHESIS: `pm-mock-runtime/src/main/java/de/planmarshall/mock/runtime/MockRuntimeEngine.java`
- HYPOTHESIS: `pm-api/src/test/java/de/planmarshall/api/message/PlanViewCatalogueTest.java`
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/planview/PlanViewLevelTest.java`
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/planview/PlanViewFormattingTest.java`
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/PlanCommandTest.java`
- HYPOTHESIS: `pm-operator/src/test/resources/transcript/plan-view.transcript`
- HYPOTHESIS: `pm-web-e2e/tests/plan-view.spec.js`
- HYPOTHESIS: `pm-web-e2e/tests/control.spec.js`
- HYPOTHESIS: `pm-web-e2e/tests/work-list.spec.js`
- HYPOTHESIS: `pm-web-e2e/tests/theme-readability.spec.js`
- HYPOTHESIS: `pm-api/src/main/resources/messages/plan_view.en.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/plan_view.de.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/control.en.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/control.de.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/intent.en.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/intent.de.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/designer.en.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/designer.de.properties`
- HYPOTHESIS: `doc/design/web-app/plan-view-interaction.adoc`
- HYPOTHESIS: `doc/design/web-app/components.adoc`
- HYPOTHESIS: `doc/design/web-app/process-designer.adoc`
- HYPOTHESIS: `doc/design/shared/plan-view.adoc`
- HYPOTHESIS: `doc/design/shared/plan-route.adoc`
- HYPOTHESIS: `doc/design/shared/plan-route-texts.adoc`
- HYPOTHESIS: `doc/design/shared/work-actions.adoc`
- HYPOTHESIS: `pm-web-app/src/lib/components/EpicSettingsDialog.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/FilterInput.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/FindingsReviewModal.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/IconButton.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/IdentityMarkField.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/KeyValueList.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/LanListenerModal.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/LanguageChoice.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/LessonPicker.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/Link.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/ModelsChoice.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/OutlinePanel.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/PlanChanges.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/SourceList.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/Tabs.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/WorkflowValidationResults.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/display/activity.ts`
- HYPOTHESIS: `pm-web-app/src/lib/templates/TriagePage.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/templates/WizardPage.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/ProjectOnboardingView.svelte`
- OBSERVED: `pm-web-app/src/lib/components/PlanChanges.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/components/EpicSettingsDialog.test.ts`

## Dependencies and Sequencing

- Depends on: PLAN-UI3-4, PLAN-UI3-6
- Core page of the web app; nothing else changes `PlanView.svelte` while it runs.

## Hand-Off Command

```text
/land-spec .plan/orchestrator/ui-improvements-3/plans/PLAN-UI3-7-plan-page-state-process-and-acts.md
```

## Write-Boundary

The plan implementing this spec edits repository source and ITS OWN plan directory only. It never creates, edits, or deletes any file under `.plan/orchestrator/`, with the one exception of its own `inbox/{sender}-{seq}` message through the inbox verb; the exception's qualifiers and the sole sanctioned write mechanism are stated in `persona-plan-orchestrator/standards/orchestration-model.md` § Ledger Write-Boundary.
