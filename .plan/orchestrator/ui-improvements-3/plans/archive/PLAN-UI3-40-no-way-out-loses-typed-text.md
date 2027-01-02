# PLAN-UI3-40: No way out of a form loses typed text, and Reassign opens the roles

epic: ui-improvements-3
workstream: WS-05

> Staged plan spec for `/land-spec`, staged on 2027-01-01 from the landing of PLAN-UI3-31 (`landings/PLAN-UI3-31.md`), on the operator's rule for leftovers: PLAN-UI3-13, which changes these views last, is full.
> Sources: the landing record; `doc/design/web-app/components-fields.adoc` and `onboarding.adoc`, `doc/design/shared/starting-work.adoc` and `project-onboarding.adoc`; core's `state-catalogue/14-machine-onboarding.adoc` and `workflow-dsl/02-units-jobs-decisions.adoc` (_Implicit links_). Read at `1e12eb2f3`; nothing was run.

## Objective

#1090 made the browser's Back and Forward ask before typed text is lost, and #1095 lets a later run of the setup be left. Four ways out still lose text without a question, a project's setup shows an identity that is not the run's, and _Reassign them_ ends on the wrong page. After this plan none of that is so.

## Deliverables

1. **Every way out asks**
   - What:
     - (major) Back or Forward to or from the entry a page load opened on is not asked: `writeAddress` leaves an entry whose address already matches without a position (`history.ts:480`, `trackShownPosition`), and `passesNewBrowserStep` adopts a step as soon as origin **or** target has none (`forms/index.ts:792`). Opened by a bookmark, one page further, text typed, Back: gone. The same when the text was typed on the first entry. The first entry gets a position when the app takes it over; only an entry the app never showed stays without one. `writeEndedPage` and `dropCodeFragment` set the app's mark without a position: they give one too.
     - (major) A title, an id or a mark typed at ② stays after _Back_ since #1090, but at ① no guard counts it (`StartView.svelte:461`, `readyTouched` counts at `ready` only): any leave drops it. It counts on every step of an entry that is not started.
     - (major) _Agree_ in the wizard commits the cut and drops an instruction that stands typed in an open form (`DecompositionReviewView.svelte:580`): it asks first, as _Close_ and _Draft again_ do. The same for the act of the epic's page.
     - (minor) Words that wait for a plan a later draft no longer has cannot be reached, and the guard asks for them until the page is left (`DecompositionReviewView.svelte:88`, `EpicDecompositionView.svelte:1167`): they are shown with the name of the plan that is gone, to copy or drop. The wizard says that words wait, as the epic's page does (`EpicDecompositionView.svelte:935`).
     - (minor) After _Back_ at ②, a changed id or mark also holds the title still, so that a source changed at ① no longer proposes one (`:1106`): each field knows for itself whether it was typed.
     - (minor) A guard that goes between the step and its restore cancels the restore, and the address stays on the other page (`forms/index.ts:577-584`). A change of the store during a step reaches the address only with the next change (`+layout.svelte:385`). A change of a workstream only is read back as "—" and "none" on the epic's page (`EpicDecompositionView.svelte:1057`); the wizard has `cutChanged`.
   - Skills: pm-dev-frontend:javascript
   - Persona: plan-marshall:persona-implementer
   - Done when: browser tests open a form's page directly by its address, type and press Back, and press **Forward** over a changed form of the start, of a project's setup and of the settings: each asks once, _Stay_ keeps text and address, _Leave_ arrives; the tests of #1090 no longer write two entries first to get a position; each other point has a test that fails at `1e12eb2f3` (evidence order: `test-first`).
2. **The identity of a project's setup is the run's until the person types**
   - What:
     - (major, new with #1090) The step is no longer part of `identityKey` (`ProjectOnboardingView.svelte:328-340`), so a run that goes from ① to ② under the open page, which the page now follows live, keeps the proposal made at ① and never reads the held mark: the block of the mark is missing, and _Record the identity_ can send an id or a name the runtime does not propose. On reaching ② the values of the run are taken where nothing was typed, and the mark is read.
     - (major, new with #1090) `identityDraft` is set to the proposal and never `null`, so after the terminal recorded another name every leave asks about text nobody typed (`:599`). It is `null` until the first edit. Words that were typed when another client went past ② are shown at the later step with what was recorded, to take over or drop; they are never only a question.
   - Skills: pm-dev-frontend:javascript
   - Persona: plan-marshall:persona-implementer
   - Done when: a run that another client advances from ① to ② with another name shows that name and the mark's fields; one that goes to ③ with nothing typed is left without a question, and with something typed the words can be seen, sent or dropped; the test "keeps a changed identity and its guard when another client advances the run" follows (evidence order: `test-first`).
3. **A later run of the setup goes where the act says**
   - What:
     - (major) _Reassign them_ in `harness.choose` ends on the settings page: `step_out` answers a state of the settings while the roles are still being opened, and `OnboardingView.svelte:212-223` replaces the page with the settings; the roles then open under it. No redirect while a _Change_ is under way (`onboardingOpening`). The mock serves `used_by_roles`, so that the act can be reached.
     - (minor) `completedStepNumbers` gives the bar every step up to `completed_steps` (`stores/runtime.ts:3024`), so an aspect the automatic run left open below the last one is ticked, and a run that serves lines and 0 loses its ticks (`StepBar.svelte`, `doneSteps`). What the lines of the run report decides. `onboarding-steps-4-7.adoc:418` contradicts `onboarding.adoc` (_Step bar_) and follows it.
     - (minor, mock) `step_out` without its required `reason`, with an empty one or one above 2000 characters is refused, as the grammar says. The speech states opened from a later run of the roles offer `step_out` too, and the catalogue test covers them. Verification is kept for each provider and variant, so that adding one leaves the others verified. Models and roles of a later run propose what was recorded.
     - (nit) The reason text says what happened: the person went back to the settings (`onboard.step_out.reason`, both languages). After a token was sent the focus is not taken from where the person moved it (`ProviderTokenScreen.svelte`). A notice of the listener's dialogue goes when its state changes elsewhere (`LanListenerModal.svelte`).
   - Skills: pm-dev-frontend:javascript, pm-dev-java:java-core, pm-dev-java:junit-core
   - Persona: plan-marshall:persona-implementer
   - Done when: with the view rendered and against the mock, _Reassign them_ shows the roles; a run with an open aspect ticks only what was recorded; the mock refuses the three wrong reasons, and the web tests name the exact text instead of `expect.any(String)`; leaving each of the seven aspects is held by a test that reads what the mock recorded before and after (evidence order: `test-first`).

### Settle first

- Deliverable 1: an index is stamped on the first entry already (`stampCurrentIndex`), so a step to it can be taken back. Read the comments in `history.ts` first, and keep one mechanism.
- PLAN-UI3-31 left a question of its spec unanswered: whether a runtime that creates work without an id takes the one it proposed (core, `phase-workflows/01-planning-phases-1-2.adoc`, _Plan ID Derivation_). Read it and say in the landing what it says.
- Tests that prove less than they say are repaired with their part: "does not overshoot into forward entries" (has no forward entry), "reads no position from an entry the app did not write" (its second assertion), `StepBar.test.ts:137` (an empty list), `shouldKeepAnUnchangedProviderVerifiedWithoutACheck` (an identical list only), and "as Reassign does" in `runtime.test.ts` (without the view).
- Not here: the terminal's points are in PLAN-UI3-34, deliverable 2, and PLAN-UI3-19, deliverable 4.

## Standing Constraints

- **Runner (the operator, 2027-01-01):** `/land-spec`; `.claude/skills/land-spec/SKILL.md` governs setup, builds, gates, reviews, merge and landing.
  - **The browser suite.** Where `pm-web-app` or `pm-web-e2e` changed, `verify -Pe2e -pl pm-web-e2e -am` is a gate too, with the ports of this spec as goals (`-Dpm.mock.webPort=… -Dpm.web.port=…`): the build server drops environment variables.
- **At most 90 changed files** in a pull request; the estimate is 40, one pull request. Count at the setup and again before the pull request; above 90, split by deliverable so that each part builds alone.
- **The located lines are leads.** They were read at `1e12eb2f3`: read each place again, and look at the screen in both languages before repairing what was only read. A finding that is already repaired is named in the landing with the line that proves it.
- **A decision wins over a finding's proposal:** _The collected questions, answered_ and _From the landing of PLAN-43_ in `epic.md`. What the design does not say is a question to the operator, not a choice of the run.
- **The client writes the words,** the runtime serves a key with its values. Where only the mock was changed because a real runtime does not serve it yet, the landing lists the member as an ask to core or the daemon; nothing is filed there without the operator's word.
- **Texts belong to both clients:** a changed key is searched in `pm-web-app` and `pm-operator`, and the tests of both follow. German acts in the du form; words for leaving stay.
- **Ports:** mock web `21400`, app `21401`. Never stop or reuse a process this worktree did not start.
- **No new dependency or plugin.** Java 25, no generic exception caught or thrown, JUnit 5 only, input from `Generators`; no timer wait in a test; `svelte/store` stays the state model; no shim and no second spelling.
- **The theme audit runs on `main` only,** so no check of a pull request sees it break (#1017 did, #1019 repaired it). Run `npm run test:theme` in `pm-web-e2e` before each pull request that changes a view's layout, its first screen or its colours, and correct its steps in the same pull request.
- **Zero open Sonar findings** on the new code; `sonar_open_new_issues=N` in the landing message (`unknown` for a failed read, never `0`). A dismissal only on the operator's selection.
- **Web skills (the operator, 2026-11-29):** load `svelte-core-bestpractices` before the first change to a Svelte file and `modern-web-guidance` before the first change to HTML, CSS or client code (only `search` and `retrieve`, with `DISABLE_TELEMETRY=1`). Where they disagree with this repository, the repository wins.
- **Parts copied by `cui-workflow`** (rule 7 of the epic) that change here are named in the landing, each with its finding or decision.
- The main checkouts are never edited; work only in the session's own worktree and branch. Other plans run at the same time.

## Claim Labels

- OBSERVED: the six majors, read again by the orchestrator at `1e12eb2f3`, none of them run
- HYPOTHESIS: the minors were read by sub-agents only; confirm each at its place (verify-at-outline)
- HYPOTHESIS: the pull request stays at about 40 files — confirm by counting at the setup (verify-at-outline)

## Expected Surface

The unit test beside each named part belongs to it.

- OBSERVED: `pm-web-app/src/lib/navigation/history.ts`
- OBSERVED: `pm-web-app/src/lib/navigation/history.test.ts`
- OBSERVED: `pm-web-app/src/lib/forms/index.ts`
- OBSERVED: `pm-web-app/src/lib/components/UnsavedChangesGuard.test.ts`
- OBSERVED: `pm-web-app/src/lib/views/StartView.svelte`
- OBSERVED: `pm-web-app/src/lib/views/StartView.test.ts`
- OBSERVED: `pm-web-app/src/lib/views/DecompositionReviewView.svelte`
- OBSERVED: `pm-web-app/src/lib/views/DecompositionReviewView.test.ts`
- OBSERVED: `pm-web-app/src/lib/views/EpicDecompositionView.svelte`
- OBSERVED: `pm-web-app/src/lib/views/EpicDecompositionView.test.ts`
- OBSERVED: `pm-web-app/src/lib/views/ProjectOnboardingView.svelte`
- OBSERVED: `pm-web-app/src/lib/views/ProjectOnboardingView.test.ts`
- OBSERVED: `pm-web-app/src/lib/views/OnboardingView.svelte`
- OBSERVED: `pm-web-app/src/lib/views/OnboardingView.scenarios.test.ts`
- OBSERVED: `pm-web-app/src/lib/components/StepBar.svelte`
- OBSERVED: `pm-web-app/src/lib/components/StepBar.test.ts`
- OBSERVED: `pm-web-app/src/lib/stores/runtime.ts`
- OBSERVED: `pm-web-app/src/lib/stores/runtime.test.ts`
- OBSERVED: `pm-mock-runtime/src/main/java/de/planmarshall/mock/runtime/MockRuntimeEngine.java`
- OBSERVED: `pm-web-e2e/tests/unsaved-changes.spec.js`
- HYPOTHESIS: `pm-web-app/src/lib/views/onboarding/ProviderTokenScreen.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/LanListenerModal.svelte`
- HYPOTHESIS: `pm-web-app/src/routes/+layout.svelte`
- HYPOTHESIS: `pm-mock-runtime/src/main/resources/scenarios/onboarding.json`
- HYPOTHESIS: `pm-mock-runtime/src/test/java/de/planmarshall/mock/SetupStatesCatalogueTest.java`
- HYPOTHESIS: `pm-mock-runtime/src/test/java/de/planmarshall/mock/LaterRunRecordsScenarioTest.java`
- HYPOTHESIS: `pm-web-e2e/tests/onboarding.spec.js`
- HYPOTHESIS: `pm-api/src/main/resources/messages/onboarding.en.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/onboarding.de.properties`
- HYPOTHESIS: `doc/design/web-app/components-fields.adoc`
- HYPOTHESIS: `doc/design/shared/starting-work.adoc`
- HYPOTHESIS: `doc/design/shared/project-onboarding.adoc`
- HYPOTHESIS: `doc/design/web-app/onboarding-steps-4-7.adoc`

## Dependencies and Sequencing

- Depends on: PLAN-UI3-31
- It runs beside PLAN-UI3-37 (the store, the layout, the mock) and PLAN-UI3-38 (the mock, two of its tests, a web test of the setup, the scenario `onboarding.json`): do deliverable 3 last, on a `main` merged shortly before. PLAN-UI3-13 follows it.

## Hand-Off Command

```text
/land-spec .plan/orchestrator/ui-improvements-3/plans/PLAN-UI3-40-no-way-out-loses-typed-text.md
```

## Write-Boundary

The plan implementing this spec edits repository source and ITS OWN plan directory only. It never creates, edits, or deletes any file under `.plan/orchestrator/`, with the one exception of its own `inbox/{sender}-{seq}` message through the inbox verb; the exception's qualifiers and the sole sanctioned write mechanism are stated in `persona-plan-orchestrator/standards/orchestration-model.md` § Ledger Write-Boundary.
