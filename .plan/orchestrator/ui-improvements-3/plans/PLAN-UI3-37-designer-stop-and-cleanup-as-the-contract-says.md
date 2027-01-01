# PLAN-UI3-37: The designer, the stop and the cleanup do what the contract says

epic: ui-improvements-3
workstream: WS-05

> Staged plan spec for `/land-spec`, staged on 2026-12-31 from the landing of PLAN-UI3-12 (`landings/PLAN-UI3-12.md`), and since 2027-01-01 with what PLAN-UI3-7 left at the holds, on the operator's rule for leftovers. No staged plan changes these files early enough.
> Sources: core's `pm-workflow/doc/developer/workflow-dsl.adoc` with its ADR 005, `workflow-dsl/04-ast-node-model.adoc#process-designer`, `runtime-lifecycle/01-startup-recovery-drain.adoc`; `doc/design/web-app/process-designer.adoc`, `doc/design/shared/cleanup.adoc`, `doc/design/shared/system.adoc`. Read at `a32afaee2`, core at `1716a14e9`; nothing was run.

## Objective

Five parts of the web app work against the mock and would not work against the runtime the contract describes, because the mock takes the web app's own forms. After this plan the web app and the mock carry the contract's forms, and no page says that something happened which did not.

## Deliverables

1. **A unit's frontmatter in core's grammar**
   - What: (major) Core reads the frontmatter from the first line of the file, as a closed set of keys at column 1 (`UnitFrontmatterReader`): `entry` and `entry_description`, `exit` and `exit_description`, `modification_date`, `version`, `author`, `signature` and the rest. The designer takes line 0 for the header (`frontmatter.ts:178`), looks for the block below it, and writes `entry <id>` with indented descriptions, `modified:` and `release:`. So an upload or a paste of a valid unit is refused, an installed one "has no frontmatter", _Add_ puts a second block into it, and every new recipe is refused by core at line 1. The mock demands the wrong form (`DesignerRegistry.validate`), which hides it.
     - Reader, writer, template, copy, the stamp of a first change, the mock, its scenario and `process-designer.adoc#frontmatter` take core's grammar. Keys the designer does not edit are kept as they are, in their order; an unknown key is a finding of the check, never dropped.
   - Skills: pm-dev-frontend:javascript, pm-dev-java:java-core, pm-dev-java:junit-core
   - Persona: plan-marshall:persona-implementer
   - Done when: the example of core's document is uploaded, pasted, opened and placed without a changed byte outside what was edited; a new recipe, a copy and a first change each give a text that a test holds against core's rules (keys, order, one field per line, quoting), the rules written down in the test with their source; the mock refuses the old form with line and reason (evidence order: `test-first`).
2. **A removal touches what it names, and says what became of it**
   - What:
     - (major) `confirmRemoval` drops the answer (`ProcessDesigner.svelte:2688`): a landing that failed reads "Removed", and the editor may be emptied. It is read as `place()` reads it. A refusal gives the runtime's reason and findings, a lost answer says that the outcome is not known; today both read "was refused".
     - (major) _Remove…_ is offered where the scope has no copy of its own (`unitMenuItems`, `:2045`), also for a compiled default. It stands only where the level of the scope is in the unit's `levels`.
     - (major) A removal carries no digest (`client.ts:4277`), though core refuses one that does not name the unit it replaces. It carries it as a placing does, and `conflict` shows the copy that stands. The mock checks it, removes one level only, and keeps the compiled default below a placed one, so that "then in force" is true.
     - (minor) A text pasted during the first read replaces a stored draft without a question; Back during a running placing can end at its target; after a failed first read the choice of the project is empty; the confirmation names a project by its id.
   - Skills: pm-dev-frontend:javascript, pm-dev-java:java-core, pm-dev-java:junit-core
   - Persona: plan-marshall:persona-implementer
   - Done when: a failed, a refused, a lost and a conflicting removal each say so and leave list, editor and draft as they were; a unit without a copy in the scope offers no removal; after a removal the next level stands in list and editor against the mock; each minor has a test that fails at `a32afaee2` (evidence order: `test-first`).
3. **What was written or chosen stays the same while it is worked on**
   - What:
     - (major) Typing on the id of an entry or an exit in _About_ drops its description from the text with the first letter (`setInterface`, `:1491`). The description follows its row.
     - (major) _Try again_ after a failed _Mark all shown read_ marks what is shown then, not what was meant (`ReportsView.svelte:1305`). The retry keeps the ids, as the undo's does.
     - (minor) An answer without `report_ids` becomes an empty list, and the undo may say "None of these reports is there any more" (`client.ts:4381`): without ids the count decides, as elsewhere.
   - Skills: pm-dev-frontend:javascript, pm-dev-java:java-core, pm-dev-java:junit-core
   - Persona: plan-marshall:persona-implementer
   - Done when: an entry with a description is renamed letter by letter and back and keeps it; after a failed marking under a filter, the filter cleared and a report arrived, the retry marks the first set only (evidence order: `test-first`).
4. **Stop, restart and withdraw in the contract's form**
   - What:
     - (major) The web app sends `{now, drain, then}` to `/api/v1/runtime/stop` (`client.ts:4546-4570`). The contract and the terminal have `POST` and `DELETE /api/v1/operator/runtime/stop` with `when` and `then`. The mock takes both routes, reads `when` only and drains, so _Stop now_ and _Restart now_ drain. The web app follows, the mock loses the second route. Decided although today's daemon serves the old route only: the terminal uses the contract's already, and the daemon follows (documentation, `user/operator.adoc:11`); the landing names it.
     - (major) _Stop now_ on the drain of a restart sends no `then` (`+layout.svelte:219`), which core refuses. The event's `then` is kept (`stores/runtime.ts:2106`) and sent along; the banner says _Restarting_ for a restart.
     - (minor) A failed stop, restart or delete is told in the page behind the open dialog (`SystemView.svelte:1337`, `CleanupView.svelte:1193`): it stands in the dialog. A status read that fails after `reset` leaves an upgrade at its old progress (`SystemView.svelte:538`).
   - Skills: pm-dev-frontend:javascript, pm-dev-java:java-core, pm-dev-java:junit-core
   - Persona: plan-marshall:persona-implementer
   - Done when: a contract test holds route and body; against the mock _Stop now_ ends without a drain, seen by its events and not by waiting; _Stop now_ on a restart ends in a runtime that runs again; the old route is answered 404 (evidence order: `test-first`).
5. **The cleanup says what the runtime decided**
   - What:
     - (major) _Let go of selected_ reads the kept list once and sends the rest back as the whole list (`CleanupView.svelte:960`). The list is paged (`cleanup.adoc`, _The Requests_), so items on later pages would be let go unseen. All pages are read before the list is sent; if one fails, nothing is sent. The mock pages the list and refuses `all`, which the contract does not have (_Let all go_ sends an empty list).
     - (major) The job's `state` is dropped (`normaliseCleanupJob`, `client.ts:2723`): a postponed or deleting job offers its three acts again. The mock answers "none" for every state but `open`; it serves the four.
     - (major) "Deleted …; … freed" is built from what was checked (`CleanupView.svelte:786`). The answer's `decision` is read: where another client decided first, the page says which decision stands (`system.cleanup.already_decided`, as the terminal does). `failed` items are not counted as deleted.
     - (minor) Items are keyed by their bare id: kind, project and id make the key. The cleanup line starts with a separator where no plan is due (`SystemView.svelte:1457`).
   - Skills: pm-dev-frontend:javascript, pm-dev-java:java-core, pm-dev-java:junit-core
   - Persona: plan-marshall:persona-implementer
   - Done when: with a kept list of three pages one item is let go and the rest stands, and a failed second page sends nothing; each of the four states shows its page; a delete that loses against an _Ignore_ says "ignored" and names no freed space; a job with failed items gives the true count (evidence order: `test-first`).
6. **An act on a hold ends where it says**
   - What, from the landing of PLAN-UI3-7 (`landings/PLAN-UI3-7.md`), read at `21236bb06`:
     - (major) Ending a plan from its hold is announced as "{plan} goes on": every released result sets `control.hold.released` (`WorkControlPanel.svelte:1063-1072`), also for `end_plan` and `abort`, and since #1091 the line stays on the ended page. An act that ends says that the plan was ended (`control.plan.ended_notice`).
     - (major, new with #1091) After a confirmed act whose button is gone, the focus goes to the first `[data-testid="control-actions"]` button of the whole document (`:457-459`). Beside a plan of an epic that is _Next plan_ in the list column, so a second Enter starts a plan. The panel looks inside its own element only, and where nothing is left the focus goes to the page's heading.
     - (major) A refused act of a hold loses the typed reason, which is mandatory now: `confirmAct` closes the confirmation and clears the field before the request is answered (`HoldResolutionModal.svelte:136-143`), and the failure stands in the page behind the dialog. The confirmation stays, with its text and a busy sign, until the answer is there; a failure stands in it.
     - (major, against the contract) The hold's title is the raw `cause` (`HoldResolutionModal.svelte:164`, `WorkControlPanel.svelte:1150`). In core's record it is a reason of a closed list for each kind, and an `integrity_hold` has several (`01-conventions-generic-conditions.adoc#holds`); the mock serves English prose, so a German page has an English title. Kind and cause give a sentence from the catalogue in both languages, an unknown one the sentence of its kind; the mock serves the codes. The names of the acts are held against the same section (`accept-edit`, `rebaseline`): the web app sends `accept`.
     - (minor) `long_running` never shows, because it is chosen only when `last_change` is absent (`holdAwaits.ts:42`): the cause decides. The time waited stands still at `hold.since`: it counts to now, and the design sentence #1091 changed for it follows. The number of a pull request comes from its address only, never from the first digits of an id. A missing duration leaves no empty "expected".
     - (minor) With an integrity hold the menu sends `abort`, which the runtime does not offer: the offered act is sent, `abort` is its wording only.
     - (minor) Acts and holds are read on a change of the subject or after an own act only: an event of the plan or its holds, and a released hold, read them again. WC-007 and WC-008 of PLAN-UI3-28 are the same defect and are repaired here.
     - (minor) _Drop it…_, _Grant…_, _Add a credential…_, _Raise the budget…_ and _Commit or restore…_ carry dots and ask nothing (`IRREVERSIBLE`, `HoldResolutionModal.svelte:52`): each asks what the design has it ask. Several holds give several buttons that are all called "Unblock": each names its hold for a screen reader.
   - Skills: pm-dev-frontend:javascript, pm-dev-java:java-core, pm-dev-java:junit-core
   - Persona: plan-marshall:persona-implementer
   - Done when: each major has a test that fails at `21236bb06`, the one on the focus with two panels on the page; every cause of the contract's closed lists has its sentence in both languages, held by a test over the list; a refused act keeps the typed reason; a hold opened by another client appears without a reload (evidence order: `test-first`).

### Settle first

- Deliverable 2: whether the digest of a removal goes into a body or a header is not said in `04-ast-node-model.adoc`. Read core and the documentation again; if neither says it, take the form of the placing and name it in the landing as an ask.
- Deliverable 1: a unit of the old form has never left the mock, so nothing is migrated.
- Not here: a unit of more than twelve steps opens as _Outline_ with PLAN-UI3-24, deliverable 2.

## Standing Constraints

- **Runner (the operator, 2027-01-01):** `/land-spec`; `.claude/skills/land-spec/SKILL.md` governs setup, builds, gates, reviews, merge and landing.
  - **The browser suite.** Where `pm-web-app` or `pm-web-e2e` changed, `verify -Pe2e -pl pm-web-e2e -am` is a gate too, with the ports of this spec as goals (`-Dpm.mock.webPort=… -Dpm.web.port=…`): the build server drops environment variables.
- **At most 90 changed files** in a pull request; the estimate is 70, one pull request. Count at the setup and again before the pull request; above 90, split by deliverable so that each part builds alone.
- **The lines named here are leads,** read at `a32afaee2`: read each place again. A finding that is already repaired is named in the landing with the line that proves it.
- **A decision wins over a finding's proposal:** _The collected questions, answered_ and _From the landing of PLAN-43_ in `epic.md`. What the design does not say is a question to the operator, not a choice of the run.
- **The client writes the words,** the runtime serves a key with its values. Where only the mock was changed because a real runtime does not serve it yet, the landing lists the member as an ask to core or the daemon; nothing is filed there without the operator's word.
- **Texts belong to both clients:** a changed key is searched in `pm-web-app` and `pm-operator`, and the tests of both follow. German acts in the du form; words for leaving stay.
- **Ports:** mock web `21370`, app `21371`. Never stop or reuse a process this worktree did not start.
- **No new dependency or plugin.** Java 25, no generic exception caught or thrown, JUnit 5 only, input from `Generators`; no timer wait in a test; `svelte/store` stays the state model; no shim and no second spelling.
- **The theme audit runs on `main` only,** so no check of a pull request sees it break (#1017 did, #1019 repaired it). Run `npm run test:theme` in `pm-web-e2e` before each pull request that changes a view's layout, its first screen or its colours, and correct its steps in the same pull request.
- **Zero open Sonar findings** on the new code; `sonar_open_new_issues=N` in the landing message (`unknown` for a failed read, never `0`). A dismissal only on the operator's selection.
- **Web skills (the operator, 2026-11-29):** load `svelte-core-bestpractices` before the first change to a Svelte file and `modern-web-guidance` before the first change to HTML, CSS or client code (only `search` and `retrieve`, with `DISABLE_TELEMETRY=1`). Where they disagree with this repository, the repository wins.
- **Parts copied by `cui-workflow`** (rule 7 of the epic) that change here are named in the landing, each with its finding or decision.
- The main checkouts are never edited; work only in the session's own worktree and branch. Other plans run at the same time.

## Claim Labels

- OBSERVED: the four majors of deliverable 6, read again by the orchestrator at `21236bb06`, not run
- OBSERVED: the majors of deliverables 1 to 4 and the first three of 5, read again by the orchestrator at `a32afaee2`, none of them run; the minors were read by sub-agents only
- HYPOTHESIS: the effect of the paged list, of the job's states and of a removal without a digest on a real runtime — no daemon serves these routes yet (verify-at-outline)
- HYPOTHESIS: the pull request stays at about 70 files — confirm by counting at the setup (verify-at-outline)

## Expected Surface

The unit test beside each named part belongs to it.

- OBSERVED: `pm-web-app/src/lib/utils/frontmatter.ts`
- OBSERVED: `pm-web-app/src/lib/utils/frontmatter.test.ts`
- OBSERVED: `pm-web-app/src/lib/views/ProcessDesigner.svelte`
- OBSERVED: `pm-web-app/src/lib/views/ProcessDesigner.test.ts`
- OBSERVED: `pm-web-app/src/lib/views/ProcessDesigner.acts.test.ts`
- OBSERVED: `pm-web-app/src/lib/views/CleanupView.svelte`
- OBSERVED: `pm-web-app/src/lib/views/CleanupView.test.ts`
- OBSERVED: `pm-web-app/src/lib/views/SystemView.svelte`
- OBSERVED: `pm-web-app/src/lib/views/SystemView.lifecycle.test.ts`
- OBSERVED: `pm-web-app/src/lib/views/ReportsView.svelte`
- OBSERVED: `pm-web-app/src/lib/views/ReportsView.test.ts`
- OBSERVED: `pm-web-app/src/lib/api/client.ts`
- OBSERVED: `pm-web-app/src/lib/api/client.test.ts`
- OBSERVED: `pm-web-app/src/lib/stores/runtime.ts`
- OBSERVED: `pm-web-app/src/lib/stores/runtime.test.ts`
- OBSERVED: `pm-web-app/src/routes/+layout.svelte`
- OBSERVED: `pm-web-app/src/routes/layout.test.ts`
- OBSERVED: `pm-mock-runtime/src/main/java/de/planmarshall/mock/runtime/MockRuntimeEngine.java`
- OBSERVED: `pm-mock-runtime/src/main/java/de/planmarshall/mock/runtime/DesignerRegistry.java`
- OBSERVED: `pm-mock-runtime/src/main/resources/scenarios/designer.json`
- OBSERVED: `pm-web-app/src/lib/components/WorkControlPanel.svelte`
- OBSERVED: `pm-web-app/src/lib/components/WorkControlPanel.test.ts`
- OBSERVED: `pm-web-app/src/lib/components/HoldResolutionModal.svelte`
- OBSERVED: `pm-web-app/src/lib/components/HoldResolutionModal.test.ts`
- OBSERVED: `pm-web-app/src/lib/utils/holdAwaits.ts`
- HYPOTHESIS: `pm-api/src/main/resources/messages/control.en.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/control.de.properties`
- HYPOTHESIS: `pm-web-e2e/tests/control.spec.js`
- HYPOTHESIS: `doc/design/shared/work-actions.adoc`
- HYPOTHESIS: `pm-mock-runtime/src/test/java/de/planmarshall/mock/DesignerScenarioTest.java`
- HYPOTHESIS: `pm-mock-runtime/src/test/java/de/planmarshall/mock/SystemScenarioTest.java`
- HYPOTHESIS: `pm-mock-runtime/src/test/java/de/planmarshall/mock/runtime/DesignerRegistryTest.java`
- HYPOTHESIS: `pm-web-e2e/tests/designer.spec.js`
- HYPOTHESIS: `pm-web-e2e/tests/system.spec.js`
- HYPOTHESIS: `pm-api/src/main/resources/messages/designer.en.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/designer.de.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/system.en.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/system.de.properties`
- HYPOTHESIS: `doc/design/web-app/process-designer.adoc`
- HYPOTHESIS: `doc/design/web-app/process-designer-texts.adoc`
- HYPOTHESIS: `doc/design/shared/cleanup.adoc`
- HYPOTHESIS: `doc/design/shared/system.adoc`

## Dependencies and Sequencing

- Depends on: PLAN-UI3-12, PLAN-UI3-7
- PLAN-UI3-24 changes the designer after this plan. PLAN-UI3-39 changes the panel of acts after it. Beside PLAN-UI3-31 it shares the layout, the store and the mock.

## Hand-Off Command

```text
/land-spec .plan/orchestrator/ui-improvements-3/plans/PLAN-UI3-37-designer-stop-and-cleanup-as-the-contract-says.md
```

## Write-Boundary

The plan implementing this spec edits repository source and ITS OWN plan directory only. It never creates, edits, or deletes any file under `.plan/orchestrator/`, with the one exception of its own `inbox/{sender}-{seq}` message through the inbox verb; the exception's qualifiers and the sole sanctioned write mechanism are stated in `persona-plan-orchestrator/standards/orchestration-model.md` § Ledger Write-Boundary.
