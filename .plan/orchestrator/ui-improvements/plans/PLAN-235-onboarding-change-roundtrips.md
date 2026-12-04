# PLAN-235: Onboarding Change round trips and one heading order for both clients

epic: ui-improvements
workstream: WS-03

> Staged plan spec, runbook lane. Grounded at origin/main `1480bb142fd4144654d2f722de70cc5dd1c59111` (short `1480bb14`).

> **Landing note 2026-12-04:** PLAN-211 (#708) landed: the overlap on `OnboardingView.scenarios.test.ts` (`:2733`) and `AutoResultScreen:180` is done; deliverable 4 no longer waits for it; re-read the anchors.

> **Emit note 2026-12-04** (the operator: "analyze, land and emit"; gates at emit: surface declarative, 0 files shared with the running PLAN-204, at most the one `MockRuntimeEngine.java` file shared with the two other plans emitted in this round, spec-skills `emit_allowed`, 0 done-when findings, no blocking verdict row): grounded at `1480bb14`, since then PLAN-211 (#708) landed: it moved the `AutoResultScreen` breakpoint to 767 and touched `OnboardingView.scenarios.test.ts` (`:2733`), so deliverable 4 (L3-4, `AutoResultScreen:180`) no longer waits for it (merge main, re-read); PLAN-212 shifted the `MockRuntimeEngine.java` anchors (`:9537-9550`) by +8 to +40 lines. Shares `MockRuntimeEngine.java` with PLAN-214 and PLAN-233 (one file, no prompt).

## Objective

PLAN-206 D0b was never built: the Change round trips for the harness, the credential store and Back after a Change are not tested in the web unit tests, the Playwright onboarding spec or the mock scenario test. Build them, and in the same plan make the web heading follow the terminal's order (title, then the runtime's summary, then "untitled") so both clients have ONE rule (the operator's decision), which also resolves the generic "This step"/"Details" headings PLAN-206 found (L3-1). Last, fold in PLAN-206's minors.

## Deliverables

1. One heading rule for both clients.
   - Web today: `pm-web-app/src/lib/views/onboarding/screens.ts:162-181` `headingTextsOf(state, summaryField, fallbackKey, translate, carries)` picks the catalogue title (`onboard.<bare>.title`, usable when non-empty and without `{`), then `translate(fallbackKey, facts)`, then `onboard.state.untitled`; the summary stands under the title, not printed when equal to it, and the comment at `:145-154` says the summary is never the heading.
   - Terminal: `pm-operator/src/main/java/de/planmarshall/operator/dialogue/StateDialogue.java:572-592` `titleOf(locale, frame)`: `PROJECT_COMPLETED` special case (`project.ready.title`), then the catalogue title if rendered without `{`, then `frame.summary()` if non-blank and without `{`, then `onboard.state.untitled`.
   - Change `headingTextsOf` to the terminal's order: title, then the summary (when non-blank and without `{`), then untitled; drop the screen's own fallback key from the rule if no consumer needs it (consumers: `StateHeading.svelte:26` and `ConsentScreen.svelte:40`; decide at outline, see Claim Labels). The summary printed as the sentence under the heading stays unprinted when it equals the heading.
   - Update the rule where it is written, once, and link it from the other client's page: `doc/design/web-app/onboarding.adoc:211` (the harness-none bullet states "the heading is the catalogue's") and the terminal's `doc/design/terminal-client/03-dialogues.adoc` § state frame; the general heading-order text is NOT located yet (`onboarding.adoc:44` is the focus rule), find it at outline. Update the heading tests: the `'the heading is the catalogue's (D2)'` block of `pm-web-app/src/lib/views/OnboardingView.scenarios.test.ts` (`:2536-2639`): cases `harness.blocked` and `harness.confirm` (now `title: 'Dieser Schritt'`, `:2556-2557`) and the `harness.probe` case (`'Details'`, `:2632`) become the summary as heading; add the case where title and summary are both unusable (untitled).
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:jest-testing, pm-documents:ref-asciidoc
   - Persona: implementer
2. Web unit round trips in `pm-web-app/src/lib/views/OnboardingView.scenarios.test.ts`. The mock scenario `pm-mock-runtime/src/main/resources/scenarios/onboarding.json` (`:247-285`, `:2779-3050`) has `change:harness -> harness.reconfigure-consent -> (yes|no) -> harness.reconfigure -> (set|back) -> settings.choose` and `change:store -> store.reconfigure -> (set|back)`. Cases: (a) Change harness from the result, the consent answered yes then `set`; (b) the consent answered no; (c) Back from `harness.reconfigure`; (d) Change store then `set`; (e) Change store then Back; (f) Back after a Change returns to the settings state the scenario names. Existing coverage is only `change:language` (`:1236`, `:1321`, `:1359`, `:1393`) and the old `auto.result` `change:harness` case (`:1325-1350`); the re-scoped assertions of the amendment are at `:1249-1255`, `:1337`, `:1385`.
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:jest-testing
   - Persona: module-tester
3. The same trips in `pm-web-e2e/tests/onboarding.spec.js` (existing: "runs a Change from auto.result through the aspect and back to the result" `:227`, language only) and in `pm-mock-runtime/src/test/java/de/planmarshall/mock/OnboardingScenarioTest.java` (existing `shouldRunAChangeThroughTheAspect` `:216`, `shouldKeepTheSettingsReturnAfterAChange` `:253`, `shouldRefuseAStaleSettingsChange` `:831`). The mock decides the return in `MockRuntimeEngine.onboardingTarget` (`:9537-9550`): a Change opened from `auto.result` returns to `auto.result` after the aspect's own `.reconfigure` state, except for `back`. Pin that rule per aspect. Note `store.reconfigure` followed by `set` goes through `settings.store-credential` in the scenario but the engine returns to `auto.result` when the Change came from the result: say which is meant at outline (HYPOTHESIS, below).
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:jest-testing, pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
   - Persona: module-tester
4. LAST, PLAN-206's minors (`landings/PLAN-206.md`): L3-2 the consent decline takes the first non-primary link (`ConsentScreen.svelte:28`; `isPrimary` is the last link, `OnboardingView.svelte:82`); L3-3 `readSeq` guards only `loadFailed` (`OnboardingView.svelte:38-45`, `:149-152`); L3-4 the auto result renders twice, the table and the list (`AutoResultScreen.svelte:85-155`, phone breakpoint at 768, `:180-186`); L3-6 the first-render and refresh focus tests pass with the focus effect removed (`ScreenHost.svelte:28-61`). Fix each the smallest way, or record it as left with the reason. The browser walk (8 of about 40 states) is NOT in this plan: it goes to PLAN-75.
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:jest-testing
   - Persona: implementer


### Done-when

- At `1480bb14` the German `harness.blocked` and `harness.confirm` headings read "Dieser Schritt" and the `harness.probe` heading "Details" with the summary below them; after the plan the summary is the heading (new behaviour: the updated cases fail at `1480bb14`).
- The round-trip cases (a) to (f) exist in the web unit test, the e2e spec and `OnboardingScenarioTest`, each per aspect harness and store; each fails when the engine's `onboardingTarget` rule or the scenario `next` of its step is changed (one mutation per aspect, reverted).
- For every component the plan names (`ConsentScreen.svelte`, `StateHeading.svelte`, `AutoResultScreen.svelte`, `OnboardingView.svelte`, `ScreenHost.svelte`) its importers outside tests and the dev fixture are listed in the PR: `StateHeading` is imported by the 15 screens under `views/onboarding/`, `ConsentScreen` calls `headingTextsOf` directly, `ScreenHost` is imported by `OnboardingView.svelte:8` and `OnboardingView` by `AppRouter.svelte:4`.
- Holds at `1480bb14` (and after): `pm-web-app` `npm run test:ci` and `lint` green; `./mvnw verify -pl pm-web-app -am` and `-pl pm-mock-runtime -am` green; the Playwright onboarding spec green under `-Pe2e` run by the lane locally.
- Open Sonar findings at the PR head: listed (issues plus hotspots to review, `unknown` for a failed read, never `0`).

## Standing Constraints

- Web skills: `svelte-core-bestpractices` and `modern-web-guidance` bind every web deliverable.
- Web rules (CLAUDE.md): ES modules, flat ESLint config, no `innerHTML`/`{@html}` with model-written text (the summary is model-written: render through `{expression}`), no arbitrary timer wait (`waitFor`, awaited events, fake timers).
- Never add a dependency or plugin without the operator's word; pre-1.0, no shims, so a removed fallback key is removed everywhere.
- One heading rule: the terminal's `titleOf` is the reference; do NOT change `StateDialogue` to match the web.
- Ports: block `20000 + 10 x NN` (mock web) and `+ 1` (app) of the plan number, per `AGENTS.md` § Ports; NN is 235. Run the e2e spec only on that block.
- Catalogue texts only through `onboarding.*.properties`; both languages change together.
- Sonar: fix in a pushed commit or dismiss only on the operator's selection (`sonar_rest transition`); the lane never dismisses alone.

## Claim Labels

- OBSERVED: `headingTextsOf` order and `usableTitle` rule — read at `pm-web-app/src/lib/views/onboarding/screens.ts:162-181`
- OBSERVED: the terminal's order — read at `StateDialogue.java:572-592`
- OBSERVED: the heading tests and the three cases that name the generic fallback — `OnboardingView.scenarios.test.ts:2536-2639`
- OBSERVED: the scenario has `change:harness`/`change:store` links and the reconfigure states of deliverable 2 — `onboarding.json:247-285`, `:2779-3050`
- OBSERVED: `onboardingTarget` returns to `auto.result` only after a `.reconfigure` state, except for `back` — `MockRuntimeEngine.java:9537-9550`
- OBSERVED: the PLAN-206 minors' anchors exist at `1480bb14` (`ConsentScreen.svelte:28`, `OnboardingView.svelte:38-45,82,149-152`, `AutoResultScreen.svelte:85-155`, `ScreenHost.svelte:28-61`)
- OBSERVED: `StateHeading.svelte` is imported by the 15 screens in `views/onboarding/`; `ScreenHost` by `OnboardingView.svelte:8`; `OnboardingView` by `AppRouter.svelte:4`
- HYPOTHESIS: `fallbackKey` is used only by `StateHeading.svelte:26` and `ConsentScreen.svelte:40` — confirm by a search for the parameter and its callers (verify-at-outline)
- HYPOTHESIS: the terminal's `PROJECT_COMPLETED` special case has a web counterpart that must keep working — confirm at `screens.ts` and `onboard.completed` in the scenarios test (verify-at-outline)
- HYPOTHESIS: the heading rule is stated for the terminal in `doc/design/terminal-client/03-dialogues.adoc` § state frame and for the web only at `onboarding.adoc:211` — confirm/locate at both files; the line the dispatcher called "the rule" (`onboarding.adoc:44`) is the focus rule (verify-at-outline)
- HYPOTHESIS: `store.reconfigure` then `set` from the result returns to `auto.result` in the engine although the scenario names `settings.store-credential` — confirm by running the case (verify-at-outline); if the engine skips a state the scenario names, that is a finding to report, not to fix here
- HYPOTHESIS: the mock gives `harness.blocked`/`confirm`/`probe`/`probe-consent` summaries worth showing as a heading — confirm in the scenario texts; otherwise a catalogue gap is reported
- Verify-first clause: before changing the rule, list every state whose title is unusable and its summary, so the change is judged by what the headings become.

## Expected Surface

- OBSERVED: `pm-web-app/src/lib/views/onboarding/screens.ts`
- OBSERVED: `pm-web-app/src/lib/views/onboarding/StateHeading.svelte`
- OBSERVED: `pm-web-app/src/lib/views/onboarding/ConsentScreen.svelte`
- OBSERVED: `pm-web-app/src/lib/views/onboarding/AutoResultScreen.svelte`
- OBSERVED: `pm-web-app/src/lib/views/onboarding/ScreenHost.svelte`
- OBSERVED: `pm-web-app/src/lib/views/OnboardingView.svelte`
- OBSERVED: `pm-web-app/src/lib/views/OnboardingView.scenarios.test.ts`
- OBSERVED: `pm-web-e2e/tests/onboarding.spec.js`
- OBSERVED: `pm-mock-runtime/src/test/java/de/planmarshall/mock/OnboardingScenarioTest.java`
- OBSERVED: `doc/design/web-app/onboarding.adoc`
- HYPOTHESIS: `doc/design/terminal-client/03-dialogues.adoc` — the shared rule's other home
- HYPOTHESIS: `pm-mock-runtime/src/main/java/de/planmarshall/mock/runtime/MockRuntimeEngine.java` and `pm-mock-runtime/src/main/resources/scenarios/onboarding.json` — only if a round trip exposes an engine gap

## Dependencies and Sequencing

- Depends on: none.
- Overlaps with: `PLAN-211` (staged) names `OnboardingView.scenarios.test.ts` (`:2733`, the phone breakpoint test) and `AutoResultScreen.svelte:180`; deliverable 4 (L3-4) touches the same component, so land this plan's deliverable 4 after PLAN-211 or merge the one-line rule change by hand. `PLAN-85` names `onboarding.spec.js`, `onboarding.adoc`, `OnboardingView.svelte`; `PLAN-72` names `onboarding/screens.css` and `OnboardingView.svelte`; `PLAN-137` and `PLAN-193` name `OnboardingView.svelte`/`MockRuntimeEngine.java`; `PLAN-212` and `PLAN-214` name `MockRuntimeEngine.java` elsewhere. More than five shared code files with PLAN-85 is not expected; sequence PLAN-85 first if its `onboarding.adoc:41` rewrite lands in the same region. Running plans 192, 204, 212, 213, 216: the only shared surface found is `MockRuntimeEngine.java` with 212 (cancel rows, a different region) and 204; the spec files were not read in depth.
- Adjacent to: `pm-operator`'s `StateDialogue.java` stays untouched; the browser walk of PLAN-206 goes to PLAN-75.

## Hand-Off Command

```text
/plan-marshall-runbook-lane plan=.plan/orchestrator/ui-improvements/plans/PLAN-235-onboarding-change-roundtrips.md
```

## Write-Boundary

The plan implementing this spec touches only its own repository source and tests. It creates and edits NO file under `.plan/orchestrator/` other than its own `inbox/{sender}-{seq}` message, and reports its outcome through its PR and its inbox message.
