# PLAN-UI3-26: Nothing typed is lost, and the start says what it sends

epic: ui-improvements-3
workstream: WS-05

> Staged plan spec for `/land-spec`, cut on 2026-12-30 from the landing analysis of PLAN-UI3-11 (`landings/PLAN-UI3-11.md`), on the rule that leftovers go into one shared plan where no staged one fits.
> Sources: the code of `main` at `b2952754c`, read and not run; `doc/design/shared/starting-work.adoc`, `project-explorer.adoc`, `project-onboarding.adoc`, `doc/design/web-app/components-fields.adoc#submit`.

## Objective

PLAN-UI3-11 repaired the start, the decomposition and the projects. Seven majors remain in the same few files: a typed description that the start leaves out, an id that does not follow its title, a link that leads nowhere, setup values that go without a question, and three wrong statements about a draft. This plan repairs them with the minors beside them.

## Deliverables

1. **The start sends what the person typed**
   - What:
     - (major) A description that was typed and not added disappears with its form as soon as another source is added (`StartView.svelte:1948`, shown while `noSourceYet && !otherFormOpen`), and _Continue_ (`:1073`) and _Start_ go on without a word. The form stays open while it holds text, and _Continue_ does not go on over unsent text of the step: it says what is not added yet, with _Add_ and _Discard_. The same for a reference in an open issue or pull request form.
     - (major) A changed title leaves the id as it was: `onTitle` (`:1814`) sets the title only, `create` (`:1337`) sends the old id, and the hint "← from the title" (`RecipeReadyView.svelte:130`) then stands beside an id that is not from it. Only an id the person typed is sent, as the terminal does (`StartDialogue.create`); without one the runtime takes it from the title, for a plan and an epic. The field never shows an id that will not be used.
     - (major) _Add a credential_ of a source (`SourceList.svelte:257`) changes the address and not the view: `routes/settings/+page.svelte` is the one page of its kind that does not call `adoptRouteFromLocation()`, so the start is drawn again and its address written back. The same holds for the link of `views/onboarding/CompletedScreen.svelte:79`. The page adopts its address; the leaving guard still asks once.
     - (minor) After _Abandon_ a typed reason for accepting a source still raises the question (`forgetEntryInput`, `:670`, leaves `acceptReasonTyped`).
     - (minor) While the error block stands in place of the step, the guard reports nothing typed although the description is kept (`:380`, `:826`). A form closed by _Not now_ counts as its text: a description does today, a reference does not. One rule for both.
     - (minor) `act()` (`:981-986`), `create` and the `finally` blocks of the decomposition free `busy` and write the failure without looking at the entry: an act of entry B locks, frees or fails on entry A.
     - (minor) `remoteInfo` (`sourceLabels.ts:225`) cuts a GitLab group path to two segments and keeps `ssh:` as the scheme of an address; `readForgePath` beside it reads all groups.
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css
   - Persona: plan-marshall:persona-implementer
   - Done when: a description typed before another source was added is either sent or was discarded by the person; a title typed over an empty or a proposed one starts work whose request carries no old id; a click on _Add a credential_ in a browser test shows the credentials of the settings, and _Stay_ keeps the start with its text; each minor has a test that fails at `b2952754c` (evidence order: `test-first`).
2. **The draft of an epic says what holds**
   - What:
     - (major) In the wizard _Accept_ runs no check (`StartView.svelte:1874`), so an edit that repaired a failing check leaves _Agree_ disabled and one that broke something says `every check passes`. The design says "_Accept_ (on to the checks)"; the epic's page does it (`acceptReadBack`).
     - (major) The line after `committed` names plans that cannot start: `whatFollowsTheCommit` (`decompositionThen.ts`) filters by dependencies only, and names dropped and locked ones (shipped, running, pausing, paused) too.
     - (major where the runtime sends `epic.decomposition_changed` before it answers a check) _Agree_ can refuse with "The draft changed while you agreed" over the same plans: a read that answers in between makes the check `read-again` (`EpicDecompositionView.svelte:605`, `StartView.svelte:1523`), and `sameCutPlans` is never asked. Where the checked plans are those of the click and those on the page, it commits.
     - (minor) The wizard counts a failing check that concerns no plan and shows no reason (`DecompositionReviewView.svelte`); the epic's page has it (`unplacedFindings`).
     - (minor) The badge of the draft's _Chat_ can count the replies of the entry's chat until the draft's chat was opened (`StartView.svelte:564`, `:1885`).
     - (minor) The error of an overtaken read stands beside a newer draft: on the epic's page when an act brought it meanwhile, on both when the act came after the failure.
     - (minor) A late answer to an instruction closes another dialog and drops its text (`EpicDecompositionView`, `submitInstruct`); the wizard clears the instruction before it is answered, so a refusal loses the words (`DecompositionReviewView`).
     - (minor) The overlap of two plans nests its own sentence: "surface overlaps X (surface overlaps Y (…))".
     - Decided on 2026-12-30 (`handle-open`): Escape over typed words of the instruct dialog asks first, as every form does; the question of _Decompose again_ has its own words, because a dialog closes and not a page; `work-actions.adoc` names the guard in its bullet.
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css
   - Persona: plan-marshall:persona-implementer
   - Done when: in the wizard, an edit that resolves an overlap makes _Agree_ possible without another act, and one that causes an overlap says so before _Agree_; a cut with a dropped, a locked and a staged plan names the staged one only; _Agree_ with a read under way commits the same plans and refuses different ones, in both views; each minor has a test that fails at `b2952754c` (evidence order: `test-first`).
3. **A project's setup keeps what was typed**
   - What:
     - (major) The setup tab of a project holds typed values and an unsaved mark and has no guard (`ProjectExplorerView.svelte:383-417` empties `settingsDrafts` when the project changes; `IdentityMarkEditor` goes with its tab). `components-fields.adoc:114-115` names a project's setup among the forms that ask first. A change of the tab keeps the text or asks.
     - (minor) A field stays editable while its act runs, and the answer overwrites what was typed meanwhile: a value being saved (`:938-974`, `owedFields`) and the question of the setup's chat (`ProjectOnboardingView.svelte:1086`). `components-fields.adoc:116`: the fields are read-only while it runs.
     - (minor) _Keep_ on a conflict of the identity step leaves the person's own text in the field and sends it with the next act (`ProjectOnboardingView.svelte:971`, `:262`).
     - (minor) The ready card reads " is ready" where the completing answer names neither project nor checkout (`:951`, `:234`).
     - (minor) _Abandon_ is not marked as running, can be sent twice, and moves a person who has gone elsewhere (`:1027`). A slow read of the run puts an older step back over an act's answer (`:704`, `:951`), and a run that is gone after a failed read stays on screen (`:718-732`).
     - Decided on 2026-12-30: text typed back to an older value stays typed; _Continue_ of a run before its enrolment goes, since it only reads again; the address of a run that is gone says so and leads to the projects; a skipped step without a reason is listed on the ready card with its name and `skipped`.
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css
   - Persona: plan-marshall:persona-implementer
   - Done when: leaving the setup tab with a typed value or a changed mark asks once, _Stay_ keeps both and _Save_ asks nothing; each minor has a test that fails at `b2952754c`; the documents of the design say what the client shows (evidence order: `test-first`).
4. **The mock and the words**
   - What:
     - (minor) The mock's project answers with no plans whatever `active_plans_count` says (`MockRuntimeEngine.java:13006`), so the release of a project with running plans loses _What ends_ after the read, and the dialogue after a refused unenrolment has no rows. The scenarios `projects` and `projects-and-start` serve rows that fit their counts.
     - `start.chat.disabled.tool_set_advisory` is missing in both packs; core has the code (`state-catalogue.adoc`, _Routing_) and the design names the sentence (`18-starting.adoc:122`). Both clients read the key.
     - `project.identity.enrol_in_terminal` (German) uses one verb for "record" and "enrol" in one sentence.
     - Keys without a reader found by name only: `project.adding.path_label`, `project.adding.path_required`, `project.explorer.move_up`, `project.explorer.move_down`, `project.act.release`, `project.act.setup`, `project.page.load_failed`, `project.completed.title`. Look for a dynamic reader in both clients first; one without any goes.
     - `whatFollowsTheCommit`, `StartView.test.ts:2399` (WR2-169), `SourceList.test.ts:127` and `RecipeReadyView.test.ts` have tests that stay green over the defects above: they are corrected with them, not joined by a second one.
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-dev-frontend:javascript
   - Persona: plan-marshall:persona-implementer
   - Done when: the release of a project with running plans names them in a browser test after the read; both clients say why a chat is not offered for the code; no removed key has a reader (evidence order: `test-first`).

### Settle first

- PLAN-UI3-10 has its third part open (#1059), which changes the leaving guard (`forms/`), `StartView.svelte` and `DecomposeAgainDialog.svelte`. If it has landed, start from it; if not, this plan merges `main` once it has. Build no second guard.
- Whether the daemon sends `epic.decomposition_changed` before it answers a check was not read. The repair does not depend on it.
- For the title and the id: read what `create` answers without `plan_slug` in the mock and in core before the field is changed. If the contract asks for the id, the field follows the title in the client, and the landing says so.
- The browser's Back and Forward are not asked by the guard; that is the design as it stands and not part of this plan.

## Standing Constraints

- **Runner:** `/land-spec`; `.claude/skills/land-spec/SKILL.md` governs setup, builds, gates, reviews, merge and landing.
- **At most 90 changed files** in a pull request; the estimate is 50. Count at the setup and again before the pull request.
- **The lines named here are leads,** read at `b2952754c`: read each place again. A finding that is not true is named in the landing with the line that proves it.
- **What the design does not say** is a question to the operator, not a choice of the run.
- **The client writes the words,** the runtime serves a key with its values. Where only the mock was changed because a real runtime does not serve it yet, the landing lists the member as an ask to core or the daemon; nothing is filed there without the operator's word.
- **Texts belong to both clients:** a changed key is searched in `pm-web-app` and `pm-operator`, and the tests of both follow. German acts in the du form; a project is "eingetragen", "abgegeben" and "ausgetragen".
- **Ports:** mock web `21260`, app `21261`. Never stop or reuse a process this worktree did not start.
- **No new dependency or plugin.** Java 25, no generic exception caught or thrown, JUnit 5 only, input from `Generators`; no timer wait in a test; `svelte/store` stays the state model; no shim and no second spelling.
- **The theme audit runs on `main` only:** run `npm run test:theme` in `pm-web-e2e` before the pull request, because views change.
- **Zero open Sonar findings** on the new code; `sonar_open_new_issues=N` in the landing message (`unknown` for a failed read, never `0`). A dismissal only on the operator's selection.
- **Web skills (the operator, 2026-11-29):** load `svelte-core-bestpractices` before the first change to a Svelte file and `modern-web-guidance` before the first change to HTML, CSS or client code (only `search` and `retrieve`, with `DISABLE_TELEMETRY=1`). Where they disagree with this repository, the repository wins.
- The main checkouts are never edited; work only in the session's own worktree and branch. Other plans run at the same time.

## Claim Labels

- OBSERVED: the seven majors, each read again in the code by the orchestrator at `b2952754c`, none of them run
- HYPOTHESIS: the minors, read by three sub-agents at `b2952754c` and only in part read again — confirm at the lines (verify-at-outline)
- HYPOTHESIS: the change is about 50 files — confirm by counting at the setup (verify-at-outline)

## Expected Surface

The unit test beside each named part belongs to it.

- OBSERVED: `pm-web-app/src/lib/views/StartView.svelte`
- OBSERVED: `pm-web-app/src/lib/views/StartView.test.ts`
- OBSERVED: `pm-web-app/src/lib/views/StartView.scenarios.test.ts`
- OBSERVED: `pm-web-app/src/lib/views/RecipeReadyView.svelte`
- OBSERVED: `pm-web-app/src/lib/views/RecipeReadyView.test.ts`
- OBSERVED: `pm-web-app/src/lib/views/EpicDecompositionView.svelte`
- OBSERVED: `pm-web-app/src/lib/views/EpicDecompositionView.test.ts`
- OBSERVED: `pm-web-app/src/lib/views/DecompositionReviewView.svelte`
- OBSERVED: `pm-web-app/src/lib/views/DecompositionReviewView.test.ts`
- OBSERVED: `pm-web-app/src/lib/views/ProjectExplorerView.svelte`
- OBSERVED: `pm-web-app/src/lib/views/ProjectExplorerView.test.ts`
- OBSERVED: `pm-web-app/src/lib/views/ProjectOnboardingView.svelte`
- OBSERVED: `pm-web-app/src/lib/views/ProjectOnboardingView.test.ts`
- OBSERVED: `pm-web-app/src/lib/components/SourceList.svelte`
- OBSERVED: `pm-web-app/src/lib/components/SourceList.test.ts`
- OBSERVED: `pm-web-app/src/lib/components/DecomposeAgainDialog.svelte`
- OBSERVED: `pm-web-app/src/lib/components/DecomposeAgainDialog.test.ts`
- OBSERVED: `pm-web-app/src/lib/components/IdentityMarkEditor.svelte`
- OBSERVED: `pm-web-app/src/lib/components/IdentityMarkEditor.test.ts`
- OBSERVED: `pm-web-app/src/lib/display/decompositionThen.ts`
- OBSERVED: `pm-web-app/src/lib/display/decompositionThen.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/display/cutFreshness.ts`
- HYPOTHESIS: `pm-web-app/src/lib/display/cutFreshness.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/display/chatDisabledReason.test.ts`
- OBSERVED: `pm-web-app/src/lib/start/sourceLabels.ts`
- OBSERVED: `pm-web-app/src/lib/start/sourceLabels.test.ts`
- OBSERVED: `pm-web-app/src/routes/settings/+page.svelte`
- OBSERVED: `pm-web-e2e/tests/start.spec.js`
- OBSERVED: `pm-web-e2e/tests/decomposition.spec.js`
- OBSERVED: `pm-web-e2e/tests/projects.spec.js`
- OBSERVED: `pm-mock-runtime/src/main/java/de/planmarshall/mock/runtime/MockRuntimeEngine.java`
- OBSERVED: `pm-mock-runtime/src/test/java/de/planmarshall/mock/runtime/MockRuntimeEngineTest.java`
- HYPOTHESIS: `pm-mock-runtime/src/main/resources/scenarios/projects-and-start.json`
- OBSERVED: `pm-api/src/main/resources/messages/start.en.properties`
- OBSERVED: `pm-api/src/main/resources/messages/start.de.properties`
- OBSERVED: `pm-api/src/main/resources/messages/decomposition.en.properties`
- OBSERVED: `pm-api/src/main/resources/messages/decomposition.de.properties`
- OBSERVED: `pm-api/src/main/resources/messages/projects.en.properties`
- OBSERVED: `pm-api/src/main/resources/messages/projects.de.properties`
- OBSERVED: `pm-api/src/test/java/de/planmarshall/api/message/StartCatalogueTest.java`
- OBSERVED: `pm-api/src/test/java/de/planmarshall/api/message/DecompositionCatalogueTest.java`
- OBSERVED: `pm-api/src/test/java/de/planmarshall/api/message/ProjectsCatalogueTest.java`
- OBSERVED: `doc/design/shared/starting-work.adoc`
- OBSERVED: `doc/design/shared/project-explorer.adoc`
- OBSERVED: `doc/design/shared/project-onboarding.adoc`
- OBSERVED: `doc/design/web-app/work-actions.adoc`

## Dependencies and Sequencing

- Depends on: PLAN-UI3-11

## Hand-Off Command

```text
/land-spec .plan/orchestrator/ui-improvements-3/plans/PLAN-UI3-26-nothing-typed-is-lost-in-start-and-setup.md
```

## Write-Boundary

The plan implementing this spec edits repository source and ITS OWN plan directory only. It never creates, edits, or deletes any file under `.plan/orchestrator/`, with the one exception of its own `inbox/{sender}-{seq}` message through the inbox verb; the exception's qualifiers and the sole sanctioned write mechanism are stated in `persona-plan-orchestrator/standards/orchestration-model.md` § Ledger Write-Boundary.
