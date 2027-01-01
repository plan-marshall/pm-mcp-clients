# PLAN-UI3-31: Back and Forward ask, what was typed stays, and a later run of the setup can be left

epic: ui-improvements-3
workstream: WS-05

> Staged plan spec for the runbook lane, divided from its first plan on 2026-12-30 on the operator's word ("at most 6 deliverables (sof-cap). If necessary create additional plan").
> Sources: the two reviews in `.plan/archived-orchestrators/ui-improvements-2/reviews/`, the agreed design in `doc/design/`, the decisions in `.plan/orchestrator/ui-improvements-3/epic.md`. Where each finding sits in the code: `.plan/orchestrator/ui-improvements-3/located/`.

## Objective

No way out of a form drops typed text without a question, the browser's Back and Forward included, and the start, the draft of an epic and a project's setup keep what was typed. Cut out of PLAN-UI3-13 on 2026-12-30, so that these majors no longer wait for the last web plans. Since 2026-12-31 also what PLAN-UI3-27 left in the machine's setup and settings: three majors were found there, two of them are here, the third is in PLAN-UI3-29.

## Deliverables

1. **Back and Forward ask before typed text is lost**
   - What: The operator, 2026-12-30: the web app asks at the browser's Back and Forward too, as at every other leave of a changed form. Today the shell adopts the address in its `popstate` listener (`routes/+layout.svelte:329`) whatever a guard answers, and `UnsavedChangesGuard.svelte:99` lets a navigation of that type pass. Every entry the app writes carries its position (`writeAddress` in `navigation/history.ts`, the one writer; `writeEndedPage` and the two other `replaceState` calls keep it). A step over a changed form is taken back by the difference of the positions, the app's own dialog asks, _Stay_ leaves page, address, text and the history as they were, _Leave_ takes the same step once.
   - Not asked: a form without changes, an entry the app did not write (no position, so nothing can be taken back), a step out of the app (the browser's own prompt has it).
   - The design says the opposite today and follows: `components-fields.adoc:115`, `project-onboarding.adoc:52`, `starting-work.adoc:232`.
   - Skills: pm-dev-frontend:javascript
   - Persona: plan-marshall:persona-implementer
   - Done when: browser tests press Back and Forward over a changed form of the start, of a project's setup and of the settings: _Stay_ keeps text and address, and a second Back asks again; _Leave_ arrives where the step led, and Forward still leads back; a step over several entries (the list behind the Back button) and two quick presses end on one question and the right entry; an unchanged form is left without a question; the page of Ended work is still found by Back (evidence order: `test-first`).
2. **What was typed in the start, the draft and a project's setup stays or is asked about**
   - What: Left by PLAN-UI3-26 (`landings/PLAN-UI3-26.md`), read at `8ee6abe3c`, not run:
     - (major) A reference that is being added on one entry holds _Continue_ and _Start_ of the next one, without a reason, and its field stays read-only (`StartView.svelte:434`, `:1220`, `:1460`): `issueSubmitting` and `prSubmitting` belong to the page, `forgetEntryInput` leaves them, and the `finally` of the first entry clears the flag of the second. They belong to their entry, as `beginAct` does it for `busy`. While they hold an act, the act says why.
     - (major) _Back_ at ② drops a typed title, id or mark without a word (`:1229`, `:1040-1053`). Decided: they are kept, and stand there again after _Continue_.
     - (major) A check that fails after _Accept_ in the wizard leaves the old findings in place: the read-back is closed before the check answers (`acceptReadBack`), _Agree_ stays off over a repaired overlap, and nothing offers the check again. Decided: the read-back stays open until the check has answered, so _Accept_ can be pressed again; the epic's page the same.
     - (major) _Instruct again_ of the wizard sends the plan's objective or title as an instruction at once (`:2120-2125`). The design (`starting-work.adoc#decomposition`) goes back to the words, which keep what was written. The form opens with the words sent last and sends nothing by itself; the read-back of the epic's page has the same act.
     - (major) The wizard's forms drop typed words unasked: _Close_ of both forms, _Edit_ of another plan, _Add a plan_ and _Draft again_ (`DecompositionReviewView.svelte`). Both forms share one text and can stand open together. One form at a time, each with its own text; closing or changing a form with words asks first (`components-fields.adoc#submit`).
     - (major) A mark changed by _Letters_ or _Glyph_ counts as no change, so the setup tab and the identity step of the onboarding are left without a question and the change is lost: `selectKind` (`IdentityMarkField.svelte:203`) raises no `change`, as `takePair` beside it does, and `IdentityMarkEditor` listens for that event only.
     - (major) _Apply yours again_ on a conflict of a project's value sends the older text and then replaces what was typed while the card stood (`ProjectExplorerView.svelte:984-1005`); the same in the identity step (`ProjectOnboardingView.svelte`, `applyConflictAgain`). Decided: the field is held still while its conflict stands.
     - (minor, start) The free id proposed after a refusal is shown and not sent. Decided: it is sent as the id, in both clients, so the work has the id that was read whatever the runtime does without one. Text typed while _Continue_ runs goes with the step (`:1225`); the reason for accepting a source is lost behind the error block, against `starting-work.adoc:233`; _Try again_ frees `busy` while an act is unanswered (`:735`); after "Continue without it" a refused _Start_ asks again.
     - (minor, draft) Refused words that wait for their dialog are in no guard, nothing says that they wait, and a second refusal replaces the first (`EpicDecompositionView.svelte:111`, `:1064`). _Accept_ of the epic's page is not held while an act runs (`:984`). Dictation heard while an instruction is sent is lost once it is taken. An instruction that changes only a workstream closes the form without read-back and check.
     - (minor, setup) The guard asks over nothing: about a value of a project that is gone, and about a mark another client has replaced. A late read of the values puts an older one back (`readValuesAgain`, `:1029`, without an order). Before the enrolment the run's page offers no act and shows no progress of the terminal. Decided: the card says that it goes on in the terminal, and the page follows the event of the run, or reads again when the window gets the focus where there is none.
     - Message keys without a reader: `project.act.setup.title`, `project.act.release.title`, and `project.act.start_plan` and `project.act.start_epic`, each with its `.title`. `project.release.title` has two readers and stays; the landing message of PLAN-UI3-26 names it by mistake.
   - Skills: pm-dev-frontend:javascript, pm-dev-java:java-core, pm-dev-java:junit-core
   - Persona: plan-marshall:persona-implementer
   - Done when: with a reference under way on one entry, the next entry goes on and starts; a title typed at ② stands there after _Back_ and _Continue_; a check that fails after _Accept_ can be asked for again and _Agree_ follows its answer; _Instruct again_ sends nothing before the person does; every way out of a form with words asks once; a change from glyph to letters asks when the tab is left; no act on a conflict card replaces typed text; a refused id is followed by a start whose request carries the id on screen, in both clients; each minor has a test that fails at `8ee6abe3c`; the documents of the design say what is built (evidence order: `test-first`).

3. **A later run of the setup can be left, and records what was chosen**
   - What: Left by PLAN-UI3-27 (`landings/PLAN-UI3-27.md`), read at `556f0a2a7`, not run:
     - (major, against the contract) The engine leaves an aspect's later run through the implicit link `step_out` on every operator wait (core, `state-catalogue/14-machine-onboarding.adoc`, introduction; `workflow-dsl/02-units-jobs-decisions.adoc`, _Implicit links_). Neither client follows it: the web app knows `back` and `settings` only (`ScreenBack.svelte`, `ConsentScreen.svelte:31`, `wayToSettingsOf` in `stores/runtime.ts:3752`), the terminal the same (`AspectRunSource`), and the mock serves exactly those. Against an engine that follows its catalogue a later run has no _Back to the settings_, _Change_ on a second aspect ends in "cannot be opened", and a choice of harnesses that says it cannot be read (`HarnessChooseScreen.svelte:31-46`) has no act at all. Both clients follow `step_out`, the mock serves it in a later run instead of the `back` it invented there, and `SetupStatesCatalogueTest` or a test beside it holds the links that leave.
     - (minor) The two clients send different bodies for the providers: the web app rows with their variant, the terminal bare ids (`answerProvidersAsOneList`), so `config providers --use sonar` drops the variant of GitHub. One body, rows with the variant. The comment at `AspectRunSourceTest.java:130` says they are the same.
     - (minor, mock) `recordProviders` keeps ids only (`MockRuntimeEngine.java:12152`), so `native` comes back as `gh`; a save without a check marks every provider as not verified, unchanged ones too (`:12131`). Only the language and the providers propose what was recorded (`:11581`): a harness enrolled in one run is "new" in the next, a removed one is ticked, the store stays `os`.
     - (minor) A provider in use that no row names is dropped without a word (`AspectChoice.svelte:104`). `no` on the consent of a later harness run goes on to the choice; the catalogue stays at the consent, and the browser test pins the wrong way. _Reassign them_ during a change from `auto.result` ends in "cannot be opened" (inferred: confirm first).
     - The comments at `machineSteps.ts:234` and `stores/runtime.ts:3776` say what is not so.
   - Skills: pm-dev-frontend:javascript, pm-dev-java:java-core, pm-dev-java:junit-core
   - Persona: plan-marshall:persona-implementer
   - Done when: against a mock that serves `step_out` and no `back` in a later run, both clients leave each of the seven aspects to the settings with nothing recorded, _Change_ on a second aspect opens it, and the unreadable choice can be left; a variant set to `native` is `native` in the settings after a save from either client, and an unchanged provider stays verified; a second later run of the harnesses ticks what the first one enrolled; each other minor has a test that fails at `556f0a2a7` (evidence order: `test-first`).
4. **The settings never name fewer than an act touches**
   - What: Left by PLAN-UI3-27, read at `556f0a2a7`, not run:
     - (major) After a failed read of the devices the list is emptied, `device.paired` adds the new one, and _Revoke all others_ appears beside the error (`SettingsView.svelte:349`, `:2315`). Its question names one device, the request revokes all of them. The act is offered only over a list that was read.
     - (minor) An event that arrives while _Try again_ is reading drops the answer, so the page says no device is paired or shows the new one alone (`:400`). The same condition decides both.
     - (minor) A retention changed elsewhere makes a save of the documents mode here a conflict over a value that did not change, and the other way round (`adoptRevisionOf`, `:1343`). Decided: each form compares its own values; `machine-settings.adoc` (_Changed Meanwhile_) follows, and names `web.settings.conflict.*`, which the page reads.
     - (minor) The dialogue of the listener reads its state once and keeps the old addresses and act when the listener changes elsewhere (`LanListenerModal.svelte`). A withdrawal answered `404` says only "The change was not saved." and does not read again (`stores/runtime.ts:3361`).
     - (minor) `harness.blocked` has no name after a reload or on another device, though the state serves the harness's id (`HarnessBlockedScreen.svelte:22`). Decided: without a name it shows the id; `onboarding.adoc:276` and its test follow.
     - (minor) `onboard.harness.choose.none` is "Wähle mindestens einen" (`onboarding.de.properties:334`), "eines" everywhere else. Between two missing tokens the focus falls to the page (`ProviderTokenScreen.svelte:172`, `ScreenHost.svelte:32`; `navigation.adoc:267` forbids it). _Not now_ sends the first link that is on no list, or nothing (`ConsentScreen.svelte:109-124`): it sends the link its words name or is not offered. An aspect the automatic run left open can be ticked as recorded (`StepBar.svelte:66`; inferred).
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css
   - Persona: plan-marshall:persona-implementer
   - Done when: after a refused read of the devices and an event of a new one, no act revokes others until the list was read, and the list then holds both; a retention changed elsewhere leaves a save of the documents mode without a conflict; the blocked screen names `opencode` after a reload; the focus stands in the field of the second token; each other minor has a test that fails at `556f0a2a7` (evidence order: `test-first`).

### Settle first

- Deliverable 3: `step_out` takes `reason: text[1..2000]`. Read the grammar again: whether an operator link carries it as an optional or a required member. If it is required, the client sends a fixed text of its own and does not ask the person, and the landing says so.
- Deliverable 1: SvelteKit keeps its own index in the state of an entry and steps back itself when a `popstate` navigation is cancelled; the comment in `UnsavedChangesGuard.svelte:24-30` (read at `0210c599f`, after #1059) says why that was not used. Read it first, and use one mechanism, not both: the guard #1059 left, with its one question for several forms and its `canLeave`.
- Deliverable 2: whether a runtime that creates work without an id takes the one it proposed or makes a new one is not specified (core, `01-planning-phases-1-2.adoc`, _Plan ID Derivation_: "from the plan's sources"). The mock takes the title. Read core again; a changed title is listed in the landing as an ask if it still says nothing.

## Standing Constraints

- **Runner (the operator, 2026-12-30):** the runbook lane, `/plan-marshall-runbook-lane`; its contract governs setup, builds, gates, reviews, merge and landing. It does not say two things, so they stand here:
  - **More than one pull request.** Where this spec names several, or the count passes the limit below, each part is a pull request of its own that builds alone and passes every gate before it merges. The next one is a new branch from the `origin/main` that holds the one before, in the same worktree. The landing message is filed once, after the last part, and names every pull request. How to cut: `.claude/skills/land-spec/SKILL.md`, _Setup_, the passage on the limit of files.
  - **The browser suite.** Where `pm-web-app` or `pm-web-e2e` changed, `verify -Pe2e -pl pm-web-e2e -am` is a gate too, with the ports of this spec as goals (`-Dpm.mock.webPort=… -Dpm.web.port=…`): the build server drops environment variables.
- **At most 90 changed files** in a pull request; the estimate is 85, **two pull requests**: deliverables 1 and 2 (about 50), then 3 and 4 (about 35). Count at the setup and again before the pull request; above 90, split by deliverable so that each part builds alone.
- **The located lines are leads.** They were read at `a279b859f`, before other plans of this epic landed: read each place again, and look at the screen in both languages before repairing what was only read. A finding that is already repaired is named in the landing with the line that proves it.
- **A decision wins over a finding's proposal:** _The collected questions, answered_ and _From the landing of PLAN-43_ in `epic.md`. What the design does not say is a question to the operator, not a choice of the run.
- **The client writes the words,** the runtime serves a key with its values. Where only the mock was changed because a real runtime does not serve it yet, the landing lists the member as an ask to core or the daemon; nothing is filed there without the operator's word.
- **Texts belong to both clients:** a changed key is searched in `pm-web-app` and `pm-operator`, and the tests of both follow. German acts in the du form; words for leaving stay.
- **Ports:** mock web `21310`, app `21311`. Never stop or reuse a process this worktree did not start.
- **No new dependency or plugin.** Java 25, no generic exception caught or thrown, JUnit 5 only, input from `Generators`; no timer wait in a test; `svelte/store` stays the state model; no shim and no second spelling.
- **The theme audit runs on `main` only,** so no check of a pull request sees it break (#1017 did, #1019 repaired it). Run `npm run test:theme` in `pm-web-e2e` before each pull request that changes a view's layout, its first screen or its colours, and correct its steps in the same pull request.
- **Zero open Sonar findings** on the new code; `sonar_open_new_issues=N` in the landing message (`unknown` for a failed read, never `0`). A dismissal only on the operator's selection.
- **Web skills (the operator, 2026-11-29):** load `svelte-core-bestpractices` before the first change to a Svelte file and `modern-web-guidance` before the first change to HTML, CSS or client code (only `search` and `retrieve`, with `DISABLE_TELEMETRY=1`). Where they disagree with this repository, the repository wins.
- **Parts copied by `cui-workflow`** (rule 7 of the epic) that change here are named in the landing, each with its finding or decision.
- The main checkouts are never edited; work only in the session's own worktree and branch. Other plans run at the same time.

## Claim Labels

- OBSERVED: the majors of deliverable 2, each read again in the code by the orchestrator at `8ee6abe3c`, none of them run; its minors were read by three sub-agents only
- OBSERVED: the majors of deliverables 3 and 4, read again by the orchestrator at `556f0a2a7`, none of them run; their minors were read by sub-agents only
- HYPOTHESIS: the two pull requests come to about 50 and 35 files — confirm by counting at the setup (verify-at-outline)

## Expected Surface

The unit test beside each named part belongs to it. New files are named in the deliverables.

- OBSERVED: `pm-web-app/src/lib/navigation/history.ts`
- OBSERVED: `pm-web-app/src/lib/forms/UnsavedChangesGuard.svelte`
- OBSERVED: `pm-web-app/src/lib/forms/index.ts`
- OBSERVED: `pm-web-app/src/lib/stores/runtime.ts`
- OBSERVED: `pm-web-app/src/routes/+layout.svelte`
- HYPOTHESIS: `pm-web-e2e/tests/navigation.spec.js`
- OBSERVED: `doc/design/web-app/components-fields.adoc`
- OBSERVED: `doc/design/shared/project-onboarding.adoc`
- OBSERVED: `doc/design/shared/starting-work.adoc`
- OBSERVED: `pm-web-app/src/lib/views/StartView.test.ts`
- OBSERVED: `pm-web-app/src/lib/views/RecipeReadyView.svelte`
- OBSERVED: `pm-web-app/src/lib/views/DecompositionReviewView.svelte`
- OBSERVED: `pm-web-app/src/lib/views/DecompositionReviewView.test.ts`
- OBSERVED: `pm-web-app/src/lib/views/EpicDecompositionView.test.ts`
- OBSERVED: `pm-web-app/src/lib/views/ProjectExplorerView.test.ts`
- OBSERVED: `pm-web-app/src/lib/views/ProjectOnboardingView.test.ts`
- OBSERVED: `pm-web-app/src/lib/components/IdentityMarkField.svelte`
- OBSERVED: `pm-web-app/src/lib/components/IdentityMarkField.test.ts`
- OBSERVED: `pm-web-app/src/lib/components/IdentityMarkEditor.svelte`
- OBSERVED: `pm-web-app/src/lib/components/IdentityMarkEditor.test.ts`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/StartDialogue.java`
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/StartDialogueContractTest.java`
- HYPOTHESIS: `pm-web-e2e/tests/start.spec.js`
- HYPOTHESIS: `pm-web-e2e/tests/decomposition.spec.js`
- HYPOTHESIS: `pm-web-e2e/tests/projects.spec.js`
- HYPOTHESIS: `doc/design/shared/project-explorer.adoc`
- HYPOTHESIS: `pm-web-app/src/lib/views/StartView.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/EpicDecompositionView.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/ProjectExplorerView.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/ProjectOnboardingView.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/navigation/history.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/forms/UnsavedChangesGuard.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/stores/runtime.test.ts`
- HYPOTHESIS: `pm-api/src/main/resources/messages/common.en.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/common.de.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/projects.en.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/projects.de.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/control.en.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/control.de.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/decomposition.en.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/decomposition.de.properties`
- OBSERVED: `pm-web-app/src/lib/views/SettingsView.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/SettingsView.acts.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/views/SettingsView.review.test.ts`
- OBSERVED: `pm-web-app/src/lib/components/LanListenerModal.svelte`
- OBSERVED: `pm-web-app/src/lib/components/AspectChoice.svelte`
- OBSERVED: `pm-web-app/src/lib/components/StepBar.svelte`
- OBSERVED: `pm-web-app/src/lib/views/onboarding/ScreenBack.svelte`
- OBSERVED: `pm-web-app/src/lib/views/onboarding/ConsentScreen.svelte`
- OBSERVED: `pm-web-app/src/lib/views/onboarding/HarnessChooseScreen.svelte`
- OBSERVED: `pm-web-app/src/lib/views/onboarding/HarnessBlockedScreen.svelte`
- OBSERVED: `pm-web-app/src/lib/views/onboarding/ProviderTokenScreen.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/OnboardingView.scenarios.test.ts`
- HYPOTHESIS: `pm-web-e2e/tests/onboarding.spec.js`
- OBSERVED: `pm-mock-runtime/src/main/java/de/planmarshall/mock/runtime/MockRuntimeEngine.java`
- HYPOTHESIS: `pm-mock-runtime/src/main/resources/scenarios/onboarding.json`
- HYPOTHESIS: `pm-mock-runtime/src/test/java/de/planmarshall/mock/LaterRunRecordsScenarioTest.java`
- HYPOTHESIS: `pm-mock-runtime/src/test/java/de/planmarshall/mock/SetupStatesCatalogueTest.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/dialogue/AspectRunSource.java`
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/AspectRunSourceTest.java`
- HYPOTHESIS: `pm-api/src/main/resources/messages/onboarding.de.properties`
- HYPOTHESIS: `doc/design/web-app/machine-settings.adoc`
- HYPOTHESIS: `doc/design/web-app/onboarding.adoc`

## Dependencies and Sequencing

- Depends on: PLAN-UI3-26, PLAN-UI3-27
- PLAN-UI3-27 has landed (#1077, #1081). PLAN-UI3-13 follows this plan.

## Hand-Off Command

```text
/plan-marshall-runbook-lane plan=.plan/orchestrator/ui-improvements-3/plans/PLAN-UI3-31-typed-text-stays-or-is-asked-about.md
```

## Write-Boundary

The plan implementing this spec edits repository source and ITS OWN plan directory only. It never creates, edits, or deletes any file under `.plan/orchestrator/`, with the one exception of its own `inbox/{sender}-{seq}` message through the inbox verb; the exception's qualifiers and the sole sanctioned write mechanism are stated in `persona-plan-orchestrator/standards/orchestration-model.md` § Ledger Write-Boundary.
