# PLAN-UI3-11: Projects, starting work, and the decomposition of an epic

epic: ui-improvements-3
workstream: WS-05

> Staged plan spec for `/land-spec`, cut on 2026-12-27 on the operator's word ("yes" to cutting and staging the web and terminal plans).
> Sources: the two reviews in `.plan/archived-orchestrators/ui-improvements-2/reviews/`, the agreed design in `doc/design/`, the decisions in `.plan/orchestrator/ui-improvements-3/epic.md`. Where each finding sits in the code: `.plan/orchestrator/ui-improvements-3/located/`.

## Objective

From a project to a plan or an epic: what is recorded, what it is called, whether it may start, and what an epic was cut into.

## Deliverables

1. **Setting up a project**
   - What: It ends with its card, each step says what it records, one main act, abandoning stands apart.
   - Findings:
     - WR2-030 (major): A project that has finished its setup is asked to start it again: The act answers "ent-cui is ready" (step 10 of 10).
     - WR2-154 (minor): /projects/onboarding, step Identity: "Record the identity" (filled), "Continue" and "Abandon" stand side by side; what "Continue" does before the identity is recorded is not said.
     - WR2-155 (minor): /projects/onboarding, step Identity: "No build environment captured yet: run pm-operator project add in a terminal of this machine." stands as plain text at the end of the identity step.
     - WR2-336 (polish): /projects/onboarding, step bar: The ten steps wrap to two or three lines, each step with its own short underline, inside a white band.
   - Handed over by `ui-improvements-2` on 2026-12-29, read again in the code at `fea1e09e3`:
     - The step prints the reason a chat is not offered (`chat_disabled_reason`) as if it were a message key, so a closed reason code is shown raw (`ProjectOnboardingView.svelte:136`). It gets words.
     - The chat of the setup, `chat.adoc`: the chat of the question the setup waits on, beside the step; today the page draws a dialog of its own and sends through `applyStep('chat')`. **Only once the contract's owner has said how the state of a setup names its question** (asked in documentation #311, S-2). Until then the dialog stays, and WC-034 and WC-177 are repaired in it.
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css
   - Persona: plan-marshall:persona-implementer
   - Done when: each finding above has a test that fails before its repair and passes after it, or one line in the landing that says why none can or that the finding is not true; the documents of the design say what the client shows (evidence order: `test-first`).
2. **The projects and leaving one**
   - What: Order and idle projects, one block for one failure, and releasing, unenrolling and abandoning with a true title and a true list of what ends and what stays.
   - Findings:
     - WR2-146 (minor): /projects: "Being added" is the first group; "Favourites" comes second.
     - WR2-147 (minor): /projects, rows without work: Idle projects say "0 plans · 0 epics" / "0 Pläne · 0 Epics" with a time.
     - WR2-153 (minor): /projects/{id}?tab=setup: Parts are glued together: "Identity mark" touches "Letters", "Process" stands right under "Save the mark", "Colour" touches its ring.
     - WR2-011 (major): /projects, Release the project: Under the red title "Release …?" stand two red points: "3 plans, each ended as released …" and "the repository: branches, worktrees, pull requests, and .ma…
     - WR2-012 (major): /projects and onboarding, Abandon: German: the title asks "Hinzufügen von ~/git/cui-parent abbrechen?", and the button "Abbrechen" does the opposite: it closes the question and keeps the …
     - WR2-150 (minor): /projects "Being added", onboarding step: "Abandon" / "Verwirf es" is a visible button beside "Continue" and has no dots, though a question follows.
     - WR2-167 (minor): /projects, the three questions: Release and unenrol are left with "Keep it" / "Behalte es", abandoning with "Cancel".
     - WR2-172 (minor): /projects, Unenrol while work runs: The question is offered although plans run.
     - WR2-148 (minor): /projects and project page, projects that are not ready or released: "Add a plan" is grey with no reason to be seen.
     - WR2-152 (minor): /projects/{id}?tab=setup: "The runtime refused the request" stands twice, each time about 300 px high.
     - WR2-333 (polish): /projects without a project: The sentence says "+ add a project starts one", in German "Mit + add legst du eines an."; the button is called "Add a project" / "Füge ein Projekt hinzu".
     - WR2-334 (polish): /projects/{id}, head: "Setup" stands as a button and as a tab right below it.
     - WR2-344 (polish): /projects/onboarding: English mixes two words: "Set up a project", "Start the setup", but "Enter the checkout path on this machine to begin onboarding."
     - WR2-132 (minor): identity mark in the epic's settings: The preview is an empty grey bar.
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css
   - Persona: plan-marshall:persona-implementer
   - Done when: each finding above has a test that fails before its repair and passes after it, or one line in the landing that says why none can or that the finding is not true; the documents of the design say what the client shows (evidence order: `test-first`).
3. **The state of a source decides**
   - What: A flagged source without a verdict cannot start; a missing credential leads to the settings; each fact is said once.
   - Findings:
     - WR2-013 (major): /entries/{id}, a flagged pull request: The pull request is "flagged" and "Use it anyway" is still open, but "Continue" is filled.
     - WR2-162 (minor): /entries/{id}, an issue without a credential: "no credential for GitHub; add one to read it" does not say where and leads nowhere.
     - WR2-163 (minor): /entries/{id}, a source not screened: The source was already accepted as untrusted, "Continue" is ready, yet the row keeps the clock icon and still offers "Accept it as untrusted".
     - WR2-168 (minor): /entries/{id}, Documents: The note "only on this machine: a move deletes your files, and your home directory is not shown to other devices" is shown at the machine itself, beside an open …
     - WR2-338 (polish): /entries/{id}, list of sources: Small repeats: "untrusted" as a tag and again in "1 changed file · untrusted"; "rate limited until 20 Oct, 16:40" followed by "20 Oct, 16:40".
     - WR2-340 (polish): /entries/{id}, issue of another repository: The answers read "No", "for this project", "this time": two start in lower case, all other buttons do not.
     - WR2-343 (polish): /start, project not ready: The heading "Sources" stands over a refusal.
     - WR2-156 (minor): /start without a project: "There is no project to start work in" although projects exist; only none was chosen.
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css
   - Persona: plan-marshall:persona-implementer
   - Done when: each finding above has a test that fails before its repair and passes after it, or one line in the landing that says why none can or that the finding is not true; the documents of the design say what the client shows (evidence order: `test-first`).
4. **Adding a source**
   - What: One panel at a time, each can be closed, labels that differ, dates, and _Add_ off while there is nothing to add.
   - Findings:
     - WR2-164 (minor): /start, a recipe: Every button says "Choose a recipe" / "Ein Rezept wählen".
     - WR2-165 (minor): /entries/{id}, adding a source: After choosing "Issue" the empty description stays open above it: two forms and two "Add" buttons on one card.
     - WR2-170 (minor): /entries/{id}, Local changes: The heading of the list is only "2 · main".
     - WR2-171 (minor): /entries/{id}, Lesson: The list has no heading and shows only titles: not that these are the open lessons of the project, nor when each was recorded.
     - WR2-269 (minor): An empty issue field is answered with a wrong reason: "not a forge this machine knows" stands under the empty field.
     - WR2-271 (minor): The number of a pull request is sent as the number of an issue: For "214" the app sends ".../pm-mcp-clients/issues/214" to the runtime.
   - Handed over by `ui-improvements-2` on 2026-12-29, read again in the code at `fea1e09e3`:
     - `SourceList.svelte:294` hands `chat_disabled_reason` to the catalogue in the same way; the repair is the one of deliverable 1.
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css
   - Persona: plan-marshall:persona-implementer
   - Done when: each finding above has a test that fails before its repair and passes after it, or one line in the landing that says why none can or that the finding is not true; the documents of the design say what the client shows (evidence order: `test-first`).
5. **What is about to start**
   - What: Title and id before the start, the settings with their origin, and the mark set by `set_identity_mark` or sent with the start.
   - Findings:
     - WR2-157 (minor): /start and /entries/{id}: The page has no title.
     - WR2-158 (minor): /entries/{id}, an epic: While an epic is started the top bar says "Start a plan in pm-mcp-clients" / "Einen Plan in pm-mcp-clients starten"; the card says "What the epic starts from".
     - WR2-159 (minor): /entries/{id}, list of sources: State, tag and acts take another place in each row and at each width: "Remove it" on a line of its own, indented; on the phone it stands behind "stored" an…
     - WR2-169 (minor): /entries/{id}, Ready: The title is empty, the id reads "started-work" with "← from the title", and "Start the plan" is ready.
     - WR2-174 (minor): /entries/{id}, Ready of an epic: The source is "Bring the relay to a second transport"; the proposed title is "Start an epic in pm-mcp-clients", the id "start-an-epic-in-pm-mcp-clients", …
     - WR2-175 (minor): /entries/{id}, Ready of an epic: Only "Starts its plans: by itself (from the project)" is shown.
     - WR2-341 (polish): /entries/{id}, adopting an epic: Each epic is a box inside the card.
   - From the landing of PLAN-UI3-5, 2026-12-29 (`landings/PLAN-UI3-5.md`):
     - (major) The find panel's act _Start a plan in …_ pushes the start without its kind (`CommandPalette.svelte:292`): after an epic was started in the same tab, it opens the start of an epic and sends that kind. `openStartWork` of `stores/start.ts` sets the kind. For the project of an entry that was just opened, the act changes the address and the page still shows the entry (`AppRouter.svelte:38`).
     - After the second refusal of an entry's stream the notice says that the app keeps trying by itself, which it does not (`StartView.svelte:1361`, `common.error.stream_offline.cause`). _Try again_ takes away its own focused button and subscribes without reading the entry (`:705`).
     - The rest of WR2-031: `ErrorState` is drawn without its values, so the command to copy keeps a placeholder (`StartView.svelte:1441`, `OverviewView.svelte:1366,1604`, `WorkListColumn.svelte:310`).
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css
   - Persona: plan-marshall:persona-implementer
   - Done when: each finding above has a test that fails before its repair and passes after it, or one line in the landing that says why none can or that the finding is not true; the documents of the design say what the client shows (evidence order: `test-first`).
6. **The decomposition**
   - What: The cards show objective, order and sources; the plans' states have words; decomposing asks for the instruction first.
   - Findings:
     - WR2-007 (major): /epics/relay-hardening/decomposition: A card shows id, title, surface and dependencies and does not open.
     - WR2-098 (minor): Decomposition, trail and title: The trail ends with the epic drawn as the current page, "decomposition" is not in it, and there is no Up.
     - WR2-139 (minor): "Decompose again" of an epic: The act opens the decomposition at once.
     - WR2-311 (polish): Decomposition, a check that fails: The reason stands twice in each card and once more in the banner; the mark and the red dot say the same.
     - WR2-097 (minor): Decomposition in German: "draft" stands untranslated beside German words.
     - WR2-099 (minor): Decomposition, dialog of "Add a plan…" and "Edit…": "Add a plan…" asks "What should change in the new plan?", in German "Was soll sich an der neue Plan ändern?", which is wrong grammar.
   - From the landing of PLAN-3 of `ui-improvements-2` (#1040, read there at `f1ad6ba00`, not run):
     - (minor) A read and an act that bring the same revision are not ordered (`StartView.svelte:1283-1296`, `EpicDecompositionView.svelte:276-286`, `display/cutFreshness.ts`): after _Accept_ and an instruction at once, the page can show the older cut while _Agree_ commits the newer. The test at `StartView.test.ts:991` uses `revision + 2`, which the mock never sends for an instruction.
     - (minor) The acts of the draft's chat show no count of the replies that arrived while it was hidden: the figure is there (`StartView.svelte:515`, `EpicDecompositionView.svelte:124`), the badge is missing. Rows of the draft have no mark `changed in the chat`.
     - (polish) A failed read after _Accept_ replaces the page and its chat with the error (`EpicDecompositionView.svelte:290-294`); the error of an overtaken read stays beside the newer draft (`StartView.svelte:1297-1300`).
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css
   - Persona: plan-marshall:persona-implementer
   - Done when: each finding above has a test that fails before its repair and passes after it, or one line in the landing that says why none can or that the finding is not true; the documents of the design say what the client shows (evidence order: `test-first`).

7. **What the code audit found in these files**
   - What: findings of `/ui-audit web code full` (2026-12-27, read at `fbf90c2ef`), given to this plan because it changes these files anyway. Each one in full, with lines, reason and expected behaviour: `.plan/orchestrator/ui-improvements-3/reviews/2026-12-27-web-code/findings.md`. Blockers and majors passed a second look; minor and polish were read once.
   - Findings:
     - WC-014 (major): Adopt sends the field's current text, not the pull request that was observed and accepted
     - WC-015 (major): The decomposition page listens for two event names the runtime cannot send
     - WC-016 (major): The decomposition's read-back changes to another plan when another _Edit_ is pressed
     - WC-020 (major): After the decomposition is agreed the line always says the manual case and names the epic as "the plans"
     - WC-034 (major): Onboarding chat: the question is cleared before it is sent, and a failure is only written outside the dialog
     - WC-035 (major): The Ready state offers one act where the design gives three
     - WC-042 (major): One generation counter serves the page's re-read, the ended-work read and the settings write, so a refresh event drops their answers
     - WC-043 (major): Every refresh event replaces the project page's work tab with a skeleton
     - WC-044 (major): Saving one setup value, or keeping the other client's value, discards what was typed into the other values
     - WC-045 (major): The ended work can be paged older but never newer again
     - WC-046 (major): A refused unenrolment shows one sentence in the same confirmation instead of the designed dialogue
     - WC-065 (minor): An act id is put into the path unencoded
     - WC-066 (minor): Every `409` is handed back as the answer, whatever its body, and other refusals lose their status and body
     - WC-076 (minor): Exports nobody calls
     - WC-105 (minor): State is synchronised inside effects
     - WC-109 (minor): The accept form labels its reason field with the flagged warning, also for an unscreened source
     - WC-111 (minor): The decomposition page sits on no page template
     - WC-127 (minor): Every parameter of an unavailable recipe is printed as "cannot run", the available ones too
     - WC-128 (minor): Enter in the issue or pull-request field submits while the submit button is disabled
     - WC-129 (minor): State of the previous entry survives an entry change in place
     - WC-130 (minor): Lessons and local changes are drawn by hand beside `LessonPicker` and `LocalChangesDiffPreview`, and two panels cannot be closed
     - WC-131 (minor): Act failures of the start are not announced
     - WC-176 (minor): `ProjectOnboardingView` reads its props once: a changed `projectId`/`onboardingId` loads nothing
     - WC-177 (minor): Checkout, identity and chat fields stand in no `<form>`: Enter does nothing
     - WC-178 (minor): Step links: every link id becomes a button, with the raw id as a fallback label
     - WC-179 (minor): Measuring by window `resize` and an observer rebuilt on every plan refresh
     - WC-198 (minor): The release confirmation leaves out designed lines, its disabled act gives no reason, and the landing wait is not built
     - WC-199 (minor): A project being added carries two visible buttons and no row menu
     - WC-200 (minor): "most used" changes no order, and the filter and the sort are not remembered
     - WC-201 (minor): A released project's disabled "Add a plan" says it is not ready because of its setup
     - WC-202 (minor): Reordering favourites says nothing and does not keep the focus
     - WC-203 (minor): The project page's tabs have no tab panels, and the tablist is named like its first tab
     - WC-269 (polish): Unkeyed and index-keyed lists
   - From the landing of PLAN-3 of `ui-improvements-2` (#1040, read there at `f1ad6ba00`, not run):
     - (minor) `StartView.instructDecomposition` (`:1303-1339`) has no guard for the entry: an answer for entry A lands in entry B. It is the rest of WC-129, whose other part is done.
   - Left by PLAN-UI3-6, `.plan/orchestrator/ui-improvements-3/landings/PLAN-UI3-6.md`:
     - `.project-page` is still sticky with `calc(100vh - …)` and its own scroll inside a column that scrolls (`ProjectExplorerView.svelte:2355-2361`): two nested scrollbars on a long project page from 1024 px.
     - The step _choose_ of the start still has a foot that holds only "⋯" (rest of WR2-337); `components.adoc` says every way on stands in the foot.
     - "+ Lesson" and "+ Local changes" do not move the focus into their panel (rest of WR2-265).
     - Changes that cannot be taken show three sentences that say nearly the same, the first with the raw id `landing.files` (`LocalChangesDiffPreview.svelte`).
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css
   - Persona: plan-marshall:persona-implementer
   - Done when: each blocker, major and minor finding with a visible or reachable effect has a test that fails before its repair and passes after it; one of pure form is repaired where the plan changes the file; each one not repaired stands in the landing with its reason (evidence order: `test-first`).

### Settle first

- A package manager that is not supported (pnpm, Yarn, Bun; core #1328, `07-catalogues.adoc#other-package-managers`): the setup says which one it found and that it is not supported, instead of proposing commands. Neither the design nor a client has a word for it. Read first which member of the setup's state carries it; if none does, only the text is designed and the landing lists the question. The terminal follows with PLAN-UI3-19.
- The catalogue lacks `start.decomposition.claims` (from the document review, open at `2319826aa`): it comes with the decomposition.
- The mark of an epic travels with its start (I-1, `#identity-marks`); `starting-work.adoc#identity-mark` still says that a second act sets it.
- For WR2-030, look at the running app first.
- The German words of a project are "eintragen" and "austragen".
- **Forms that hold typed text** guard their leaving with `createForm` and `UnsavedChangesGuard` (`components-fields.adoc:115`), as in PLAN-UI3-10.
- WC-015 is repaired by PLAN-40 of `ui-improvements-2`: `EpicDecompositionView.svelte:66` follows `epic.decomposition_changed` (read at `fea1e09e3`).
- PLAN-3 of `ui-improvements-2` has landed (#1040): the page of _Decompose again_ stands on `WizardPage` and has its chat. WC-111 is done as to template and chat; look at its `h1`. WC-016 and WC-020 are still open. Lines moved: `StartView` `:1361` to `:1436`, `:1441` to `:1516`, `:705` to `:744`; `EpicDecompositionView` `:66` to `:159`.
- Both points on `StartView` are repaired here, before PLAN-UI3-23 changes its syntax.
- `StartView.hideStartChat` (`:558-562`) does not return the focus on a wide window (WC-055): the plan that runs first, this one or PLAN-UI3-7, repairs it.
- An ended row without an id is plain text, not a link that leads nowhere (left by PLAN-UI3-6). The grey _Add a plan_ of a project that is not ready keeps no visible sentence, as the design says.

## Standing Constraints

- **Runner:** `/land-spec`; `.claude/skills/land-spec/SKILL.md` governs setup, builds, gates, reviews, merge and landing.
- **At most 90 changed files** in a pull request; the estimate is 76, and about 97 with deliverable 7: then deliverable 7 is a pull request of its own. Count at the setup and again before the pull request; above 90, split by deliverable so that each part builds alone.
- **The located lines are leads.** They were read at `a279b859f`, before other plans of this epic landed: read each place again, and look at the screen in both languages before repairing what was only read. A finding that is already repaired is named in the landing with the line that proves it.
- **A decision wins over a finding's proposal:** _The collected questions, answered_ and _From the landing of PLAN-43_ in `epic.md`. What the design does not say is a question to the operator, not a choice of the run.
- **The client writes the words,** the runtime serves a key with its values. Where only the mock was changed because a real runtime does not serve it yet, the landing lists the member as an ask to core or the daemon; nothing is filed there without the operator's word.
- **Texts belong to both clients:** a changed key is searched in `pm-web-app` and `pm-operator`, and the tests of both follow. German acts in the du form; words for leaving stay.
- **Ports:** mock web `21110`, app `21111`. Never stop or reuse a process this worktree did not start.
- **No new dependency or plugin.** Java 25, no generic exception caught or thrown, JUnit 5 only, input from `Generators`; no timer wait in a test; `svelte/store` stays the state model; no shim and no second spelling.
- **The theme audit runs on `main` only,** so no check of a pull request sees it break (#1017 did, #1019 repaired it). Run `npm run test:theme` in `pm-web-e2e` before each pull request that changes a view's layout, its first screen or its colours, and correct its steps in the same pull request.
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

- HYPOTHESIS: `pm-web-app/src/lib/views/ProjectExplorerView.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/ProjectExplorerView.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/views/ProjectOnboardingView.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/ProjectOnboardingView.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/views/StartView.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/StartView.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/views/RecipeReadyView.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/RecipeReadyView.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/views/EpicAdoptView.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/EpicAdoptView.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/views/EpicDecompositionView.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/EpicDecompositionView.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/views/EpicView.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/EpicView.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/components/SourceList.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/SourceList.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/components/GrantModal.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/GrantModal.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/components/ConfinedFilePicker.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/ConfinedFilePicker.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/components/IdentityMarkEditor.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/IdentityMarkEditor.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/components/IdentityMarkField.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/IdentityMarkField.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/components/IdentityMarkChoice.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/display/identityMark.ts`
- HYPOTHESIS: `pm-web-app/src/lib/display/identityMark.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/start/sourceLabels.ts`
- HYPOTHESIS: `pm-web-app/src/lib/start/sourceLabels.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/navigation/chain.ts`
- HYPOTHESIS: `pm-web-app/src/lib/navigation/chain.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/display/projectCounts.ts`
- HYPOTHESIS: `pm-web-app/src/lib/display/projectCounts.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/routes.ts`
- HYPOTHESIS: `pm-web-app/src/lib/routes.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/api/client.ts`
- HYPOTHESIS: `pm-web-app/src/lib/api/client.test.ts`
- HYPOTHESIS: `pm-mock-runtime/src/main/java/de/planmarshall/mock/runtime/StartRegistry.java`
- HYPOTHESIS: `pm-mock-runtime/src/main/java/de/planmarshall/mock/runtime/MockRuntimeEngine.java`
- HYPOTHESIS: `pm-mock-runtime/src/test/java/de/planmarshall/mock/IdentityMarkScenarioTest.java`
- HYPOTHESIS: `pm-mock-runtime/src/main/resources/scenarios/projects-and-start.json`
- HYPOTHESIS: `pm-mock-runtime/src/main/resources/scenarios/running-work.json`
- HYPOTHESIS: `pm-web-e2e/tests/projects.spec.js`
- HYPOTHESIS: `pm-web-e2e/tests/start.spec.js`
- HYPOTHESIS: `pm-web-e2e/tests/git-sources.spec.js`
- HYPOTHESIS: `pm-web-e2e/tests/grant-modal.spec.js`
- HYPOTHESIS: `pm-web-e2e/tests/decomposition.spec.js`
- HYPOTHESIS: `pm-web-e2e/tests/identity-marks.spec.js`
- HYPOTHESIS: `pm-api/src/main/resources/messages/projects.en.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/projects.de.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/start.en.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/start.de.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/decomposition.en.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/decomposition.de.properties`
- HYPOTHESIS: `doc/design/shared/starting-work.adoc`
- HYPOTHESIS: `doc/design/shared/project-onboarding.adoc`
- HYPOTHESIS: `doc/design/shared/project-explorer.adoc`
- HYPOTHESIS: `pm-api/src/main/java/de/planmarshall/api/event/EventName.java`
- HYPOTHESIS: `pm-web-app/src/lib/components/EpicSettingsDialog.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/FindingsReviewModal.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/LessonPicker.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/PrAdoptPanel.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/Skeleton.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/StepBar.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/Tabs.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/WorkflowValidationResults.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/forms/index.ts`
- HYPOTHESIS: `pm-web-app/src/lib/i18n/index.ts`
- HYPOTHESIS: `pm-web-app/src/lib/views/AppRouter.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/PlanView.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/epicEvents.ts`
- OBSERVED: `pm-web-app/src/lib/shell/CommandPalette.svelte`
- OBSERVED: `pm-web-app/src/lib/shell/CommandPalette.test.ts`
- OBSERVED: `pm-web-app/src/lib/stores/start.ts`
- OBSERVED: `pm-web-app/src/lib/views/OverviewView.svelte`
- OBSERVED: `pm-web-app/src/lib/components/WorkListColumn.svelte`

## Dependencies and Sequencing

- Depends on: PLAN-UI3-6
- PLAN-3 of `ui-improvements-2`, which changed the start and the decomposition, has landed (#1040).

## Hand-Off Command

```text
/land-spec .plan/orchestrator/ui-improvements-3/plans/PLAN-UI3-11-projects-starting-work-and-decomposition.md
```

## Write-Boundary

The plan implementing this spec edits repository source and ITS OWN plan directory only. It never creates, edits, or deletes any file under `.plan/orchestrator/`, with the one exception of its own `inbox/{sender}-{seq}` message through the inbox verb; the exception's qualifiers and the sole sanctioned write mechanism are stated in `persona-plan-orchestrator/standards/orchestration-model.md` § Ledger Write-Boundary.
