# PLAN-UI3-6: Narrow windows and the controls every page uses

epic: ui-improvements-3
workstream: WS-05

> Staged plan spec for `/land-spec`, cut on 2026-12-27 on the operator's word ("yes" to cutting and staging the web and terminal plans).
> Sources: the two reviews in `.plan/orchestrator/ui-improvements-2/reviews/`, the agreed design in `doc/design/`, the decisions in `.plan/orchestrator/ui-improvements-3/epic.md`. Where each finding sits in the code: `.plan/orchestrator/ui-improvements-3/located/`.

## Objective

The one blocker of the review is here: below 1440 the object a person opened becomes a strip of letters, because running work, a plan and an epic place their columns themselves. This plan moves them onto the column engine the other pages use, and repairs the parts every page shares, so that one change settles many findings.

## Deliverables

1. **Running work, a plan and an epic on the shared columns**
   - What: One column at 768, one list beside the object at 1024, all three at 1440; the object keeps at least 480 px; the strip for a hidden column is drawn. The frame has the height of the window, only the content scrolls, and the side column has a bounded height.
   - Findings:
     - WR2-001 (blocker): Running work, the columns: worst on a task's page: At 1024 three columns stand beside the expanded rail, which is how the page opens, and the task gets about 230 px.
     - WR2-054 (minor): Running work, levels hidden on the left: On a task the lens and project levels are hidden, on a plan too, but no strip with their marks and names stands at the left.
     - WR2-077 (minor): /overview on the phone: The list of projects and the opened project stand below each other in one page; the first plan starts at about 700 px.
     - WR2-087 (minor): /plans/…/tasks/…, the plan's column: The phases start far below the plan's head: about 100 px at 1440, 1000 to 2000 px at 1024.
     - WR2-135 (minor): chat of a plan and of an epic: The chat takes the whole object column; plan or epic is gone.
     - WR2-268 (minor): The keys for the columns work in the reports only: In Reports the keys move between list and detail.
     - WR2-264 (minor): The rail and the top bar scroll away with the page: The whole page scrolls: after 408 px on a decision the trail, the search and all of the rail but its last lines are gone.
     - WR2-032 (major): The chat does not follow the conversation: The chat opens at its beginning, and nothing moves after a message is sent, also when the person was at the very end.
     - WR2-294 (polish): Projects with an object beside the list: The list touches the card of the object; "+ Add a project" ends exactly at the card's edge.
     - WR2-339 (polish): /projects, filter in use: The focus ring of the filter field is cut at its left edge, on the phone at both edges.
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css
   - Persona: plan-marshall:persona-implementer
   - Done when: each finding above has a test that fails before its repair and passes after it, or one line in the landing that says why none can or that the finding is not true; the documents of the design say what the client shows (evidence order: `test-first`).
2. **Rows and paths that shorten where nothing is lost**
   - What: One narrow form of a row (title first, facts below, state and time last), one shortener for paths that keeps the file name, one scroller for a change.
   - Findings:
     - WR2-035 (minor): What waits, every row with a reason: The reason tag falls to a line of its own under the act: "Relay Hardening … Triage", below it "!
     - WR2-149 (minor): /projects below 1440 and the list beside a project: The row falls apart: the state stands alone on a line in the middle, the acts on the next, the web address below.
     - WR2-079 (minor): Running work, plan rows: The title gives way first: "Fix Relay Tr…", "Drop the leg…"; with twenty plans every row at 768 reads "Twenty run…".
     - WR2-283 (polish): every list of rows: The thin rule under a row bends upwards at both ends, like the lower edge of a rounded box, and the row's text stands nearer to the rule above than to its own (about 1…
     - WR2-094 (minor): Epic, plan rows: The state falls to the middle of a second line, the reason starts left of the name.
     - WR2-006 (major): /plans/fix-relay?tab=changes: Every long path is cut at its end, so the file name is gone at every width: four rows read "pm-api/src/main/java/de/pl…".
     - WR2-160 (minor): /entries/{id}, changed files: Long paths run over the edge of the card and are cut without a sign; the file name is what is lost: "…/api/start/SourceRe", "…/planmarshall/operator/Gi".
     - WR2-104 (minor): /plans/{id}?tab=changes, opened file: Lines of code are cut at the right edge at every width, on the phone after about 22 characters, and nothing shows that they go on.
     - WR2-342 (polish): /projects/{id}, Ended work on the phone: Three narrow columns: ids, outcome and time break into two or three lines, "Integritätssperr / e abgebrochen" inside the word.
     - WR2-335 (polish): /projects/{id}, head on narrow windows: The star (390, 1024) or "⋯" (768 German) falls alone onto a line of its own.
     - WR2-361 (polish): cards of reports and of the completion report: The last row of each card has a rule below it with nothing after it, a few px above the card's edge: two lines close together at the end of …
     - WR2-347 (polish): lines above the acts or a section: Two horizontal lines follow each other with nothing or only a gap between them.
     - WR2-337 (polish): /start, card frame: A rule runs along the top of the card with nothing above it, or along the bottom with nothing below.
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css
   - Persona: plan-marshall:persona-implementer
   - Done when: each finding above has a test that fails before its repair and passes after it, or one line in the landing that says why none can or that the finding is not true; the documents of the design say what the client shows (evidence order: `test-first`).
3. **Buttons, menus and tabs**
   - What: Labels wrap, a menu turns to the side that fits, hidden tabs show an edge, the first act on a phone is not drawn as the main one, one accent colour for choices, no ring on a heading the app focuses itself.
   - Findings:
     - WR2-116 (minor): list column beside an opened decision: At 1440 the German violet button is cut: "Erlaube Benachrichtigunger", over the edge of its card.
     - WR2-348 (polish): button "Einen Harness hinzufügen, der nicht gelistet ist": The button is about 3 px wider than the content of its card.
     - WR2-005 (major): Head of a plan or an epic, menu "⋯": On the phone in English the menu of a plan leaves the window on the left.
     - WR2-166 (minor): /entries/{id}, Add a source open: The menu hangs at the right edge of the card, its button stands at the left: about 380 px apart at 1440.
     - WR2-048 (minor): Settings, the tabs: The tabs run out of the picture.
     - WR2-070 (minor): Head of a plan and of an epic without a next act: On the phone the first act is filled violet ("Pause", "Chat"); at other widths the same act is outlined.
     - WR2-322 (polish): radio buttons and check boxes in dialogs: The chosen radio is bright blue; everywhere else the app is violet.
     - WR2-265 (minor): After opening something the keyboard starts again at the top of the page: The focus is on nothing: the next Tab goes to "Skip to main content".
     - WR2-380 (polish): Enter does nothing in the path of a new project: With a path typed and "Start the setup" ready, Enter does nothing.
     - WR2-288 (polish): rows of Running work, Projects and side jobs: The state word stands about 5 px lower than its dot and the rest of the line: "● waiting for you", "● ready", "● failed".
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css
   - Persona: plan-marshall:persona-implementer
   - Done when: each finding above has a test that fails before its repair and passes after it, or one line in the landing that says why none can or that the finding is not true; the documents of the design say what the client shows (evidence order: `test-first`).
4. **A grey act says why**
   - What: `Button` and the menu hide the reason they are given. It is shown beside the act, not only on focus.
   - Findings:
     - WR2-004 (major): /overview, a project whose setup waits: "setup needs you" stands in the list and in the head, but choosing the project does not lead to its setup and nothing on the page does.
     - WR2-111 (minor): acts of a decision and of the plan settings: "Decide" is grey while no option is chosen or own words are not read back; "Save" in the plan settings is grey too.
     - WR2-112 (minor): "Chat about it first": On the epic's and on the machine's decision the button is grey and nothing says why.
     - WR2-138 (minor): menu of an epic that is landing: "Archive" is grey and nothing in the menu says why.
     - WR2-161 (minor): /entries/{id}, step Sources: "waits for 1 source" stands beside "Chat", also where Chat can be used.
     - WR2-173 (minor): /entries/{id}, menu "Add a source": "+ Local changes" is grey.
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css
   - Persona: plan-marshall:persona-implementer
   - Done when: each finding above has a test that fails before its repair and passes after it, or one line in the landing that says why none can or that the finding is not true; the documents of the design say what the client shows (evidence order: `test-first`).
5. **Search and filters**
   - What: One clear button, ended work and decisions with their marks and places, one meaning for the key `/`, a sentence when the search failed.
   - Findings:
     - WR2-050 (minor): Running work, filter with text: Two clear crosses stand side by side in the filter field, a blue one and a grey one.
     - WR2-051 (minor): find panel with matches: The headings "epic" and "plan" come twice; the second pair holds ended work, which only the grey word "ended" behind each title tells.
     - WR2-052 (minor): dialog of the shortcuts: "/" stands twice with two meanings: "Focus filter" and "Focus filter or open find".
     - WR2-061 (minor): find panel after a failed search: Under the typed "relay" stands only the button "Try again" / "Erneut versuchen".
     - WR2-300 (polish): find panel, marks and icons of the matches: The project's tile stands lower than the title and the kind icon higher, about 7 px apart, so "CL", icon and "Fix Relay Transport" make steps.
     - WR2-301 (polish): find panel, a decision among the matches: Plans and reports lead with the project's tile "CL"; the decision "fix-relay asks for a waiver" of the same project shows only the diamond.
     - WR2-065 (minor): Filter of Running work, of ended work and of an epic's plans: Under an empty filter field stands "3 matches" / "11 Treffer"; in the view by epic it says "1 match" above one epic and three…
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css
   - Persona: plan-marshall:persona-implementer
   - Done when: each finding above has a test that fails before its repair and passes after it, or one line in the landing that says why none can or that the finding is not true; the documents of the design say what the client shows (evidence order: `test-first`).
6. **One table of tones for the states**
   - What: Seven views copy the colours of a state. One shared table: ended without success is neutral, paused and waiting have the tones of the design.
   - Findings:
     - WR2-064 (minor): /overview?mode=ended, column Outcome: "cancelled" and "abandoned" carry the red dot of a failure.
     - WR2-069 (minor): List column beside an open plan or task: In the column "paused" has the amber dot and "waiting for you" the grey one.
     - WR2-151 (minor): /projects/{id}, Running work: "waiting for you", "running" and "paused" all have the same blue dot.
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css
   - Persona: plan-marshall:persona-implementer
   - Done when: each finding above has a test that fails before its repair and passes after it, or one line in the landing that says why none can or that the finding is not true; the documents of the design say what the client shows (evidence order: `test-first`).

### Settle first

- `components.adoc:203` fixes a menu to the inline end of its trigger: one sentence allows the side that fits.
- `components.adoc:530` wants a line under the last row too, WR2-361 does not: keep the design and make the exception for a list inside a card.

## Standing Constraints

- **Runner:** `/land-spec`; `.claude/skills/land-spec/SKILL.md` governs setup, builds, gates, reviews, merge and landing.
- **At most 90 changed files** in a pull request; the estimate is 70. Count at the setup and again before the pull request; above 90, split by deliverable so that each part builds alone.
- **The located lines are leads.** They were read at `a279b859f`, before other plans of this epic landed: read each place again, and look at the screen in both languages before repairing what was only read. A finding that is already repaired is named in the landing with the line that proves it.
- **A decision wins over a finding's proposal:** _The collected questions, answered_ and _From the landing of PLAN-43_ in `epic.md`. What the design does not say is a question to the operator, not a choice of the run.
- **The client writes the words,** the runtime serves a key with its values. Where only the mock was changed because a real runtime does not serve it yet, the landing lists the member as an ask to core or the daemon; nothing is filed there without the operator's word.
- **Texts belong to both clients:** a changed key is searched in `pm-web-app` and `pm-operator`, and the tests of both follow. German acts in the du form; words for leaving stay.
- **Ports:** mock web `21060`, app `21061`. Never stop or reuse a process this worktree did not start.
- **No new dependency or plugin.** Java 25, no generic exception caught or thrown, JUnit 5 only, input from `Generators`; no timer wait in a test; `svelte/store` stays the state model; no shim and no second spelling.
- **Zero open Sonar findings** on the new code; `sonar_open_new_issues=N` in the landing message (`unknown` for a failed read, never `0`). A dismissal only on the operator's selection.
- **Web skills (the operator, 2026-11-29):** load `svelte-core-bestpractices` before the first change to a Svelte file and `modern-web-guidance` before the first change to HTML, CSS or client code (only `search` and `retrieve`, with `DISABLE_TELEMETRY=1`). Where they disagree with this repository, the repository wins.
- **Parts copied by `cui-workflow`** (rule 7 of the epic) that change here are named in the landing, each with its finding or decision.
- The main checkouts are never edited; work only in the session's own worktree and branch. Other plans run at the same time.

## Claim Labels

- OBSERVED: each finding was seen on a screen by the review of 2026-12-26 — read in `findings.md` of the review
- HYPOTHESIS: the cause and the files of each finding — read by sub-agents at `a279b859f`, not run; confirm at the lines in `located/` (verify-at-outline)
- HYPOTHESIS: the pull request stays at about 70 files — confirm by counting at the setup (verify-at-outline)

## Expected Surface

The unit test beside each named part belongs to it. New files are named in the deliverables.

- HYPOTHESIS: `pm-web-app/src/lib/views/OverviewView.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/OverviewView.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/views/PlanView.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/PlanView.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/views/EpicView.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/EpicView.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/views/ProjectExplorerView.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/ProjectExplorerView.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/components/WorkListColumn.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/WorkListColumn.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/templates/TriagePage.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/templates/TriagePage.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/templates/GapStrip.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/templates/GapStrip.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/templates/SideColumn.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/templates/ObjectPage.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/templates/ObjectPage.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/templates/WizardPage.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/templates/WizardPage.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/templates/WizardFooter.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/templates/columnWindow.ts`
- HYPOTHESIS: `pm-web-app/src/lib/templates/columnWindow.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/components/RowLink.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/RowLink.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/components/ActMenu.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/ActMenu.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/components/RowMenu.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/RowMenu.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/components/ActionBar.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/ActionBar.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/components/Button.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/Button.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/components/Tabs.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/Tabs.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/components/StatusLabel.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/StatusLabel.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/components/RadioGroup.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/RadioGroup.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/components/CheckGroup.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/CheckGroup.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/components/PlanChanges.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/PlanChanges.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/components/SourceList.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/SourceList.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/components/LocalChangesDiffPreview.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/LocalChangesDiffPreview.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/utils/shortenMiddle.ts`
- HYPOTHESIS: `pm-web-app/src/lib/utils/shortenMiddle.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/shell/CommandPalette.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/shell/CommandPalette.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/stores/searchIndex.ts`
- HYPOTHESIS: `pm-web-app/src/lib/stores/searchIndex.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/components/FilterInput.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/FilterInput.test.ts`
- HYPOTHESIS: `pm-web-app/src/styles/base.css`
- HYPOTHESIS: `pm-web-app/src/styles/lists.css`
- HYPOTHESIS: `pm-web-app/src/styles/choice-screen.css`
- HYPOTHESIS: `pm-web-app/src/styles/tokens.css`
- HYPOTHESIS: `pm-mock-runtime/src/main/java/de/planmarshall/mock/runtime/MockRuntimeEngine.java`
- HYPOTHESIS: `pm-web-e2e/tests/column-window.spec.js`
- HYPOTHESIS: `pm-web-e2e/tests/mobile.spec.js`
- HYPOTHESIS: `pm-web-e2e/tests/row-menu.spec.js`
- HYPOTHESIS: `pm-web-e2e/tests/list-separation.spec.js`
- HYPOTHESIS: `pm-web-e2e/tests/keyboard.spec.js`
- HYPOTHESIS: `pm-api/src/main/resources/messages/overview.en.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/overview.de.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/shortcuts.en.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/shortcuts.de.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/epic_view.en.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/epic_view.de.properties`
- HYPOTHESIS: `doc/design/web-app/components.adoc`
- HYPOTHESIS: `doc/design/web-app/navigation.adoc`
- HYPOTHESIS: `doc/design/web-app/keyboard.adoc`

## Dependencies and Sequencing

- Depends on: none
- PLAN-UI3-7, -11 and -12 follow, because they rewrite pages this plan moves onto the shared columns.

## Hand-Off Command

```text
/land-spec .plan/orchestrator/ui-improvements-3/plans/PLAN-UI3-6-columns-and-shared-controls.md
```

## Write-Boundary

The plan implementing this spec edits repository source and ITS OWN plan directory only. It never creates, edits, or deletes any file under `.plan/orchestrator/`, with the one exception of its own `inbox/{sender}-{seq}` message through the inbox verb; the exception's qualifiers and the sole sanctioned write mechanism are stated in `persona-plan-orchestrator/standards/orchestration-model.md` § Ledger Write-Boundary.
