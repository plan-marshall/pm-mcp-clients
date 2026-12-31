# PLAN-UI3-27: The machine's setup and settings do what they say

epic: ui-improvements-3
workstream: WS-05

> Staged plan spec for `/land-spec`, cut on 2026-12-30 from the landing analysis of PLAN-UI3-10 (`landings/PLAN-UI3-10.md`), on the rule that leftovers go into one shared plan where no staged one fits.
> Sources: the code of `main` at `0210c599f`, read and not run; `doc/design/web-app/onboarding.adoc`, `onboarding-steps-4-7.adoc`, `machine-settings.adoc`, `doc/design/shared/consents.adoc`; core at `25aecabc7`, `doc/specification/state-catalogue/14-machine-onboarding.adoc`, `19-onboarding-aspects-models-providers.adoc`, `21-kit-intake-and-harnesses.adoc`.

## Objective

PLAN-UI3-10 rebuilt the setup of the machine and its settings. Ten majors remain in the same files: an act that changes more than it names, a token that can reach the wrong provider, old edits that are sent again, and screens that work only against states the mock invented. This plan repairs them with the minors beside them.

## Deliverables

1. **A later run follows the contract's states**
   - What:
     - (major) _Change_ counts as opened only where the answered state is called `<family>.reconfigure…` (`machineSteps.ts:151`, `:168`; `stores/runtime.ts`, `nextTowardsAspect`). The state catalogue has no such state: `reconfigure:<aspect>` calls the aspect's normal sub-workflow with `onboard_run: reconfigure`, so the run stands in `language.*`, `harness.consent`, `catalogue.consent` and so on. Against an engine that follows it, every _Change_ ends in "This step cannot be opened right now" although it was opened. The later run is recognised by the family of the state and by what says that it is a later run (Settle first), and every screen that asks for `.reconfigure` follows.
     - (major) A later run of the harnesses ticks every harness that was found (`HarnessChoice.svelte:62-68`), under "Your present values are filled in". `machine-settings.adoc:152-159` says: what is enrolled is ticked, a new one is unticked and marked `new since the last run`, an enrolled one that is gone is shown as missing, a harness in use as the default or by a role is locked with its reason.
     - (major) _Change_ on the providers records nothing: the web app sends `providers: [...]` (`ProvidersScreen.svelte:54`), the state's `set` declares only `verify`, the terminal sends `use`, `without` and `verify` (`ConfigCommand.java:1780`), and the mock ignores the list and marks the providers as not verified (`MockRuntimeEngine.java:11588`). One body for both clients, and the mock records it.
     - (minor) A provider in use that is not available now is dropped without a word (`AspectChoice.svelte:100`).
     - (minor) A later run of the language sends `language_interface` and `language_model` where the link declares `interface` and `model` (`LanguageScreen.svelte:28-31`); the mock takes both. A recorded language that is not served becomes English (`:43`): it says that the value could not be read, as the other aspects do.
     - (minor) "Use the defaults" stands on the act of a later run of the roles that sends an empty body although rows were changed or a departure is open (`RolesReview.svelte:737`); the sentence that counts the roles is missing there (`:511`).
     - (minor) An OS store that is not available can be chosen in a later run, and its button does nothing (`StoreScreen.svelte:41`). `harness.reconfigure-consent` has no way back to the settings. _Change_ on _Credentials_ returns to _Setup_ (`OnboardingView.svelte:177`).
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css, pm-dev-java:java-core, pm-dev-java:junit-core
   - Persona: plan-marshall:persona-implementer
   - Done when: with a mock that answers `reconfigure:<aspect>` with the states of the catalogue, _Change_ opens each of the seven aspects served and a browser test walks one of them; a harness installed later is unticked and named as new; a provider taken out is out after the return to the settings; each minor has a test that fails at `0210c599f` (evidence order: `test-first`).
2. **What is sent is what was typed and shown**
   - What:
     - (major, security) A typed token can go to the wrong provider: the field of `ProviderTokenScreen.svelte` is drawn anew only after a send (`{#key sends}`), not when the state names another provider. GitHub's token is typed, the terminal stores it, the page shows SonarCloud with GitHub's token still in the field, and _Store and check it_ sends it there. The field is bound to its provider and emptied with it, and "Answered elsewhere." is said although the state's id is the same. The same in `ProvidersFailedScreen.svelte:76` with `CredentialEntry`.
     - (major) Old edits of the roles come back (`RolesReview.svelte:155-175`, `:290`): a draft and a decision are only ignored while the state differs, not dropped. A role set to _high_ and saved, then set back in the terminal, shows _high_ again and the next save sends it; the same proposal of the steward asked for twice arrives already decided. What the state has taken in, or what was replaced, is forgotten.
     - (minor) With `remember` and no `yes`, or with no accepting link, the consent's act sends the remembered consent or the decline (`ConsentScreen.svelte:37-41`, `ownActOf`): an act sends the link its words name, or is not offered. Read, and seen in no state of the mock.
     - (minor) The models' consent can name harnesses that are not enrolled (`ConsentScreen.svelte:161-166`).
     - (minor) _Use its shipped settings_ drops the typed path (`HarnessAddScreen.svelte`); a known harness is pointed at by its path.
     - (minor) A token typed in the _Credentials_ tab or its dialogue is no secret to keep: it is dropped on leaving, without a question, and a refused store empties the field; its disabled act says why (`CredentialEntry.svelte:95`). That it was stored is announced where the entry closes at once.
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css, plan-marshall:persona-security-expert
   - Persona: plan-marshall:persona-implementer
   - Done when: a test with two missing tokens changes the provider under a typed one and finds the field empty and nothing sent; a role set back elsewhere shows the state's value and the next save does not name it; a proposal asked for twice is undecided; each minor has a test that fails at `0210c599f` (evidence order: `test-first`).
3. **The settings name what an act touches**
   - What:
     - (major) Withdrawing a consent of one project withdraws the kind for every project: the page asks about one row and sends only the kind (`SettingsView.svelte:1782`, `client.ts:3640`, `MockRuntimeEngine.java:12062`). The contract has `DELETE /api/v1/machine/consents/{consent_id}` (documentation, `01-processes-and-transport.adoc:209`): both clients, `pm-api` and the mock use it, and the withdrawal by kind (`MachineSettingsUpdateRequest.withdrawConsent`) goes. The terminal (`ConfigCommand.java:1929-1960`) takes the first entry of the kind and says that the withdrawal is machine-wide: it withdraws the entry chosen in its list, and `--withdraw <kind>` with entries of several projects asks which.
     - (major) _Revoke all others_ can sign out a device the question does not name: the page follows `device.renamed` and `device.revoked`, not `device.paired` (`SettingsView.svelte:295`). It follows it, and a device paired while the question stands is named in it before it can be confirmed.
     - (major) The line of the network listener stays as it was when the listener is turned on or off elsewhere: `listener.changed` is not followed. A security state shown as "off" while it is on.
     - (minor) A change of another setting elsewhere makes the next Save here a conflict over a value that did not change (`readRevision`, `:1257`). A conflict of the retention stays above every tab and does not name its setting (`clearMessages`, `:173`).
     - (minor) The reminder takes 0 as 1 without a word: `NumberField.commit` clamps because only this field passes `min`. The error stands at the field, as for the five retentions.
     - (minor) A failed revocation is said behind the open dialogue (`:545`, `:573`, `:2225`): it is said in it.
     - (minor) Renaming: _Cancel_ and Escape while the save runs still save; another row opened meanwhile closes (`endRename`). A plan's settings: _Apply again_ of a value of one's own that was dropped leaves the field marked as changed (`PlanSettingsModal.svelte`).
     - (minor) "Behalte es" / "Keep it" on the question of the listener: `entry.lan.keep` has the right words.
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css, pm-dev-java:java-core, pm-dev-java:junit-core
   - Persona: plan-marshall:persona-implementer
   - Done when: with one kind remembered for two projects, withdrawing one leaves the other in the list and in the mock, from both clients; a device paired while the page is open stands in the list, and one paired while the question stands is named before it goes; the listener's line follows an event; each minor has a test that fails at `0210c599f` (evidence order: `test-first`).
4. **The harness screens say which harness and why**
   - What:
     - (major) `harness.blocked` no longer names the harness: the state serves `harness`, the title wants `{name}`, and the new `title_plain` ("A harness is not ready") wins over the summary that named it. The name is resolved from `harness`, as elsewhere (`view.harnessNames`).
     - (major) A verification that fails leads by the catalogue back to `harness.add` with the stage, its finding and the field to fix; `HarnessAddScreen.svelte` reads none of them, so the form returns without a word. Findings are drawn only on `HarnessVerifyScreen`, from members the mock alone serves. The form shows them at the field.
     - (minor) `harness.probe` shows no line per harness and check (`working.ts`, `workingItems` lists providers only), though the design draws them.
     - (minor) "Answered elsewhere." goes by itself when the server moves on through a working state (`stores/runtime.ts:2828`); it stays until this browser's next step.
     - (minor) A ticked step without a summary opens to nothing (`StepBar.svelte`): it says `onboard.completed.no_summary`. A refused automatic run says nothing (`stores/runtime.ts:3052`).
     - (minor) `auto.result` prints the runtime's English in its value column.
     - (minor) German: "ein Harness" and "Einen Harness" on one screen, "eintragen" and "einschreiben" for one act; the token screen mixes "das Token" with "ihn", "den Token" and "er" (`onboarding.de.properties:245`, `:253-256`); "Steward" and "steward".
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css
   - Persona: plan-marshall:persona-implementer
   - Done when: the blocked screen names the harness with the mock's state as it is; a verification that fails brings the form back with its finding at the field; each minor with a visible effect has a test that fails at `0210c599f` (evidence order: `test-first`).
5. **The questions of the landing, decided**
   - What, each decided on 2026-12-30 (`handle-open`, `epic.md`):
     - `github.consent`, `github.check` and `sonar.key` stand in no document of the engine, which has `providers.consent`, `providers.credentials`, `providers.verify-consent` and `providers.verify`. They go from the mock, the screens, the catalogue and the design, as `sonar.consent` did; the scenarios use the engine's states.
     - `providers.verified` loses _Open the machine settings_ where _Continue_ leads to the same place.
     - The automatic run moves the step bar, as `onboarding-steps-4-7.adoc` (_The Run_) says: the bar marks the first line of the run that is neither ✓ nor open, where the state serves the lines. `onboarding.adoc` says the opposite since #1049 and is corrected. A state without lines marks none.
     - The mock's `roles.review` marks both departures that `roles.propose` names (`qgate`, `refine`).
     - A store kind the client does not know by name (`os`) is written in words on a later run without a list; the act that keeps the value stays.
     - `test/leaveGuard.ts` keeps `mountDirtyForm`, which three tests import; `DecomposeAgainDialog.svelte` uses the guard's own question instead of its copy, if PLAN-UI3-26 has not done so; doubled tests of the guard go (`UnsavedChangesGuard.test.ts:293-388` against `:623-685`, `runtime.leave.test.ts` against `runtime.test.ts:5388`); the first browser test of the theme audit (`theme-readability.spec.js:628`) does not wait on a cold dev server within its own limit; the unused `legendId` of `SpeechScreen.svelte` goes; the comment in `machineSteps.ts` names the list that is read.
   - Skills: pm-dev-frontend:javascript, pm-dev-java:java-core, pm-dev-java:junit-core
   - Persona: plan-marshall:persona-implementer
   - Done when: no state id of the mock's setup is missing in the engine's state catalogue, or the landing names it as an ask with its reason; each point has a test or, for a removal, a search that finds no reader (evidence order: `test-first`).

### Settle first

- **How a client knows a later run.** Core stores `onboard_run` (`status.schema.json:87`); whether the representation carries it was not found. Read core and the documentation again first. Until it is served: a state of the aspect's family that answers the aspect's own link, on a machine that is set up, is its later run. The member goes on the list of asks.
- **`consent_id`.** The route names it, the stored record does not (core, `12-machine-stores.adoc`). The mock serves one per record; the ask is listed in the landing. A record without an id cannot be withdrawn from here and says so.
- PLAN-UI3-26 (#1066, `8ee6abe3c`) has landed: `routes/settings/+page.svelte` adopts its address, and `DecomposeAgainDialog.svelte` still asks through its own `ConfirmDialog`, so that point of deliverable 5 stands. What it left in the start, the draft and a project's setup is PLAN-UI3-13, deliverable 7, and not part of this plan.
- PLAN-UI3-12 runs at the same time and changes `SettingsView.svelte`, `client.ts`, `stores/runtime.ts` and the mock engine too: whichever lands later merges `main` and reads those places again.
- `harness.bundle` follows the enrolment in the engine's catalogue and has no screen here: its design is still missing, so it is not part of this plan.

## Standing Constraints

- **Runner:** `/land-spec`; `.claude/skills/land-spec/SKILL.md` governs setup, builds, gates, reviews, merge and landing.
- **At most 90 changed files** in a pull request; the estimate is 65. Count at the setup and again before the pull request; above 90, deliverables 3 and 5 are a pull request of their own.
- **The lines named here are leads,** read at `0210c599f`: read each place again. A finding that is not true is named in the landing with the line that proves it.
- **What the design does not say** is a question to the operator, not a choice of the run.
- **The client writes the words,** the runtime serves a key with its values. Where only the mock was changed because a real runtime does not serve it yet, the landing lists the member as an ask to core or the daemon; nothing is filed there without the operator's word.
- **Texts belong to both clients:** a changed key is searched in `pm-web-app` and `pm-operator`, and the tests of both follow. German acts in the du form.
- **Ports:** mock web `21270`, app `21271`. Never stop or reuse a process this worktree did not start.
- **No new dependency or plugin.** Java 25, no generic exception caught or thrown, JUnit 5 only, input from `Generators`; no timer wait in a test; `svelte/store` stays the state model; no shim and no second spelling.
- **The theme audit runs on `main` only:** run `npm run test:theme` in `pm-web-e2e` before the pull request, because views change.
- **Zero open Sonar findings** on the new code; `sonar_open_new_issues=N` in the landing message (`unknown` for a failed read, never `0`). A dismissal only on the operator's selection.
- **Web skills (the operator, 2026-11-29):** load `svelte-core-bestpractices` before the first change to a Svelte file and `modern-web-guidance` before the first change to HTML, CSS or client code (only `search` and `retrieve`, with `DISABLE_TELEMETRY=1`). Where they disagree with this repository, the repository wins.
- The main checkouts are never edited; work only in the session's own worktree and branch. Other plans run at the same time.

## Claim Labels

- OBSERVED: the majors, each read again in the code by the orchestrator at `0210c599f`, none of them run
- HYPOTHESIS: the minors, read by three sub-agents at `0210c599f` and only in part read again — confirm at the lines (verify-at-outline)
- HYPOTHESIS: the change is about 65 files — confirm by counting at the setup (verify-at-outline)

## Expected Surface

The unit test beside each named part belongs to it.

- OBSERVED: `pm-web-app/src/lib/machineSteps.ts`
- OBSERVED: `pm-web-app/src/lib/stores/runtime.ts`
- OBSERVED: `pm-web-app/src/lib/stores/runtime.test.ts`
- OBSERVED: `pm-web-app/src/lib/api/client.ts`
- OBSERVED: `pm-web-app/src/lib/api/client.test.ts`
- OBSERVED: `pm-web-app/src/lib/views/SettingsView.svelte`
- OBSERVED: `pm-web-app/src/lib/views/SettingsView.test.ts`
- OBSERVED: `pm-web-app/src/lib/views/SettingsView.forms.test.ts`
- OBSERVED: `pm-web-app/src/lib/views/SettingsView.behaviour.test.ts`
- OBSERVED: `pm-web-app/src/lib/views/OnboardingView.svelte`
- OBSERVED: `pm-web-app/src/lib/views/OnboardingView.test.ts`
- OBSERVED: `pm-web-app/src/lib/views/OnboardingView.harness.test.ts`
- OBSERVED: `pm-web-app/src/lib/views/OnboardingView.roles.test.ts`
- OBSERVED: `pm-web-app/src/lib/views/OnboardingView.providers.test.ts`
- OBSERVED: `pm-web-app/src/lib/views/OnboardingView.consents.test.ts`
- OBSERVED: `pm-web-app/src/lib/views/OnboardingView.waits.test.ts`
- OBSERVED: `pm-web-app/src/lib/views/onboarding/screens.ts`
- OBSERVED: `pm-web-app/src/lib/views/onboarding/working.ts`
- OBSERVED: `pm-web-app/src/lib/views/onboarding/LanguageScreen.svelte`
- OBSERVED: `pm-web-app/src/lib/views/onboarding/HarnessAddScreen.svelte`
- OBSERVED: `pm-web-app/src/lib/views/onboarding/HarnessBlockedScreen.svelte`
- OBSERVED: `pm-web-app/src/lib/views/onboarding/ConsentScreen.svelte`
- OBSERVED: `pm-web-app/src/lib/views/onboarding/RolesReview.svelte`
- OBSERVED: `pm-web-app/src/lib/views/onboarding/StoreScreen.svelte`
- OBSERVED: `pm-web-app/src/lib/views/onboarding/ProvidersScreen.svelte`
- OBSERVED: `pm-web-app/src/lib/views/onboarding/ProviderTokenScreen.svelte`
- OBSERVED: `pm-web-app/src/lib/views/onboarding/ProvidersFailedScreen.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/onboarding/AutoResultScreen.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/onboarding/SpeechScreen.svelte`
- OBSERVED: `pm-web-app/src/lib/components/StepBar.svelte`
- OBSERVED: `pm-web-app/src/lib/components/StepBar.test.ts`
- OBSERVED: `pm-web-app/src/lib/components/HarnessChoice.svelte`
- OBSERVED: `pm-web-app/src/lib/components/HarnessChoice.test.ts`
- OBSERVED: `pm-web-app/src/lib/components/AspectChoice.svelte`
- OBSERVED: `pm-web-app/src/lib/components/AspectChoice.test.ts`
- OBSERVED: `pm-web-app/src/lib/components/CredentialEntry.svelte`
- OBSERVED: `pm-web-app/src/lib/components/CredentialEntry.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/components/NumberField.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/PlanSettingsModal.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/DecomposeAgainDialog.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/LanListenerModal.svelte`
- OBSERVED: `pm-web-e2e/tests/onboarding.spec.js`
- OBSERVED: `pm-web-e2e/tests/devices.spec.js`
- OBSERVED: `pm-mock-runtime/src/main/java/de/planmarshall/mock/runtime/MockRuntimeEngine.java`
- OBSERVED: `pm-mock-runtime/src/test/java/de/planmarshall/mock/OnboardingScenarioTest.java`
- OBSERVED: `pm-mock-runtime/src/main/resources/scenarios/onboarding.json`
- OBSERVED: `pm-mock-runtime/src/main/resources/scenarios/fully-onboarded.json`
- OBSERVED: `pm-api/src/main/java/de/planmarshall/api/onboarding/MachineSettingsUpdateRequest.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/ConfigCommand.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/ConfigAspectRun.java`
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/ConfigCommandTest.java`
- HYPOTHESIS: `pm-web-e2e/tests/theme-readability.spec.js`
- OBSERVED: `pm-api/src/main/resources/messages/onboarding.en.properties`
- OBSERVED: `pm-api/src/main/resources/messages/onboarding.de.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/settings.en.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/settings.de.properties`
- OBSERVED: `pm-api/src/test/java/de/planmarshall/api/message/OnboardingCatalogueTest.java`
- OBSERVED: `doc/design/web-app/onboarding.adoc`
- OBSERVED: `doc/design/web-app/onboarding-steps-4-7.adoc`
- OBSERVED: `doc/design/web-app/onboarding-texts.adoc`
- OBSERVED: `doc/design/web-app/machine-settings.adoc`
- HYPOTHESIS: `doc/design/shared/consents.adoc`

## Dependencies and Sequencing

- Depends on: PLAN-UI3-10, PLAN-UI3-26

## Hand-Off Command

```text
/land-spec .plan/orchestrator/ui-improvements-3/plans/PLAN-UI3-27-setup-and-settings-do-what-they-say.md
```

## Write-Boundary

The plan implementing this spec edits repository source and ITS OWN plan directory only. It never creates, edits, or deletes any file under `.plan/orchestrator/`, with the one exception of its own `inbox/{sender}-{seq}` message through the inbox verb; the exception's qualifiers and the sole sanctioned write mechanism are stated in `persona-plan-orchestrator/standards/orchestration-model.md` § Ledger Write-Boundary.
