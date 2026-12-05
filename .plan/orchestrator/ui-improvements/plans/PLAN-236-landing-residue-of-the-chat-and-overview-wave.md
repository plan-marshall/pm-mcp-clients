# PLAN-236: The Landing Residue of the Chat and Overview Wave

epic: ui-improvements
workstream: WS-03

> **Appended 2026-12-04 (R22.3, the operator's "1 and 2" of the same day):** deliverables 7 and 8 carry the three majors and the weak test of the PLAN-235 landing (`landings/PLAN-235.md`: the harness Change writes nothing, Back lands on the error card, Back missing on two reconfigure states, a guard test that passes about half the time); no staged plan owns the onboarding, so they join this open plan (8 deliverables). The slug names the first wave; the Objective below lists everything.

> Staged plan spec, runbook lane. Grounded at origin/main `444559115eb2e84c72fc35022a73ac1f26ea844f` (short `44455911`), after the landings of PLAN-192 (#700), PLAN-213 (#699), PLAN-216 (#695) and PLAN-212 (#696). One plan for the small follow-ups those four landings left (the operator: "can you combine the small plans into one?"); their records are `landings/PLAN-192.md`, `PLAN-213.md`, `PLAN-216.md` and `PLAN-212.md`, each finding named by its number.

> **Landing note 2026-12-04:** PLAN-214 (#715 `bbbe0b4f`) landed: line shifts `client.ts` +10 after `:553`, `MockRuntimeEngine.java` +1 after about `:1580` and about +3 after `:9044`, `PlanChanges.svelte` about +19 after `:400`, `running-work.json` +2 after `:3608`; `fix-relay`'s `change` is now 16/340/27/2 (a cut list of 12 plus 4). `MockRuntimeEngine.java:6100-6104` is `:6101-6105` (line 39).

> **Landing note 2026-12-05:** PLAN-217 (#720 `a2547b10`) and PLAN-221 (#722 `ba3b8b66`) landed and their overlaps with this plan are closed; `PlanView.svelte` moved +24 to +27 lines across `:560-2470` and +40 after the Intent block (the Prettier fold re-indented the hot file: review its diffs with `-w`), `DecisionView.svelte` +18 (`isBlocking` `:275-277`; the fixture `answer_type` is now `one_option`), `DecisionView.test.ts` +727; `isBlocking` was never fixed by PLAN-217 (D4 below is still open). Re-read every anchor at start.

> **Emit note 2026-12-05** (the operator: "analyze, land and emit"; gates at emit: surface declarative, spec-skills `emit_allowed`, 0 done-when findings, no blocking verdict row; 2 files shared with the running PLAN-204 (`EpicView.svelte`, `EpicView.test.ts`, deliverable 2), below the five code files of the overlap rule; 0 with 217 and 221, which have landed; 1 file with the emitted PLAN-85 (`onboarding.spec.js`)): eight deliverables after R22.3 (7 and 8 are the onboarding majors of PLAN-235); merge main first, re-read every anchor at start (verify-first); PLAN-204 edits `EpicView` and `EpicIntentPanel`: take its change as the base for deliverable 2 and connect no store with a list column.

## Objective

Close the defects and gaps the four landings of the chat and overview wave named and nobody owns: the phone shell goes inert on routes that host no chat; an ended plan docks the live chat; the overview's row menu has lost the epic's `next`, `auto` and `common_files` acts and shows every act as available; two readers still break the rule "an absent `blocks` is unknown, never a default"; and the mock's epic cancel and `next` leave three small gaps. Every deliverable is small and independent; none changes a contract. Deliverables 7 and 8 close what the PLAN-235 landing (#716) left: the onboarding's harness Change writes nothing, Back from a Change lands on the "not available" error card, two reconfigure states draw no Back, and the engine-order guard test passes about half the time.

## Deliverables

1. The phone shell goes inert only when a chat is hosted (`landings/PLAN-192.md` L3-1).
   - Today: `pm-web-app/src/lib/shell/AppShell.svelte:54` `const inert = phone && ($runtimeStore.chatOpen ?? false)` reads the address's global `?chat=open`. Routes that write `chat=open` without hosting a side chat (`/decisions/…` and `/entries/…` at `PlanView.svelte` `revisionChatHref`, the task route under `ObjectPage inColumn`) leave the rail, top bar and bottom bar inert on a phone with nothing to dismiss; only the browser's back works.
   - Key the inert on the host: the `ObjectPage` whose `SideColumn` is actually taken on the phone says so (a store flag, a context or a prop, decided at outline); `AppShell` reads that, not the address. Test on a route with `chat=open` and no hosted chat.
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:jest-testing
   - Persona: implementer
2. An ended plan and an epic in a list column host no live chat (`landings/PLAN-192.md` L3-2, L3-3, L3-4).
   - `PlanView.svelte:2188` passes `sideOpen={chatOpen}` regardless of `ended`; `CompletionReportView.svelte:359` opens `plan … chat: true` ("chat_ended") and now docks the live `Chat` store beside the ended follow-up, which used to be a no-op. Decide at outline (default: an ended plan never docks the live chat; the ended act keeps `openChat()` and the `ChatPanel` ended branch).
   - `EpicView.svelte:78-135` connects a store whenever `chatOpen`, also with `listColumn` (`:188`), where `ObjectPage` draws no side column and `onChat` is null (`:898`): a hidden store connects. Connect only when the side column is drawn.
   - Add the missing view test that the live `ChatPanel` is absent beside the side `Chat` on the plan page.
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:jest-testing
   - Persona: implementer
3. The overview's row menu offers the epic's acts and the availability the server states (`landings/PLAN-216.md` L3-1, L3-2, L3-3, L3-4).
   - `OverviewView.svelte:525-527` filters `next`, `auto` and `common_files` out of an epic's row menu as "parameterised"; the old overview panel offered them (`next` was its primary act). Offer them with the neutral labels the catalogue has (`control.epic.next_any`, `auto_on`/`auto_off`, `overlap_change`; check the keys in `pm-api/src/main/resources/messages/control.en.properties` and `.de`) instead of dropping them; if an act cannot run from a row, say so by a disabled entry with its reason, never by omission.
   - Pass the server's offered list to `actsFor` so an unavailable act shows disabled with its `disabledReason`; today a refused act shows as `control-failure` text in the headless `WorkControlPanel`, detached from the row.
   - Restore the dropped focus-return assertions for the pause and chat dialogs launched from a row menu (`pm-web-e2e/tests/control.spec.js`), and fix the focus target if the opener is gone.
   - Under `hideBar` the headless `WorkControlPanel` renders `<section aria-label="control.actions.title …{subjectId}">` once an act ran (an empty landmark named "Actions" with a raw id): do not render it; retire the dead `control.actions.open` and `control.actions.open.title` keys in both packs.
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:jest-testing, pm-dev-frontend:css
   - Persona: implementer
4. The two readers that still break "an absent `blocks` is unknown" (`landings/PLAN-213.md` L3-1; orchestrator default, the operator may overrule: make the readers follow the rule, do not carve the rule).
   - `pm-operator/src/main/java/de/planmarshall/operator/ConsoleNotice.java:581-587` `summaryOf` shows the summary or title for an absent `blocks` (only a present value goes through `DecisionBlockWords.text`): an absent value shows the unknown word, like `AnswerCommand` and `NeedsCommand`.
   - `pm-web-app/src/lib/views/DecisionView.svelte:257-259` `isBlocking` counts an absent (`undefined`) `blocks` as blocking and sorts it first: an absent value is unknown and sorts with the unknown, not as a blocker.
   - Update the design line `doc/design/shared/needs-and-find.adoc:62` only if its wording needs the sort rule.
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-dev-frontend:javascript, pm-dev-frontend:jest-testing
   - Persona: implementer
5. The mock's three minor gaps (`landings/PLAN-212.md`).
   - `next` on an epic whose resource exists but lists no row answers 200 `not_started`; the spec Objective of PLAN-212 says refuse or name why: refuse it with the reason the null-resource case gives (`MockRuntimeEngine.java:6100-6104`, `:6522-6525`), in `MockRuntimeEngineTest`.
   - An epic cancel relabels a plan that ended by a non-cancel `scope.ended` event as `cancelled` (`cancelEpicPlans` `:6457-6481`); give that row the plan's recorded outcome (shipped, failed) instead; `recordEndedWork` keeps the outcome in `startRegistry`; in `ControlScenarioTest`.
   - `scopeOf` (`:2804-2820`) has no test for the `epic`, `entry` and unknown `subject_kind` branches: add them in `MockRuntimeEngineTest`.
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
   - Persona: module-tester

6. The Start page's gate-check spinner (`landings/PLAN-211.md` L3-1; severity per R22: the visible text appears twice under reduced motion, a DQ-08 miss, treated as major; the three read-timing minors of `landings/PLAN-218.md` L3-1 to L3-4 stay in the landing record by R22).
   - `pm-web-app/src/lib/views/StartView.svelte` renders `<Spinner label={$t('start.gate.checking')} />` beside `<p class="start-view__status">{$t('start.gate.checking')}</p>` (`:1039-1041` at `origin/main` `518f1586`): under `prefers-reduced-motion: reduce` the Spinner shows its label, so the same text shows twice. Apply the rule `PairingView` got (hide the sibling under reduce, or drop the `<p>`), with a test.
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:jest-testing
   - Persona: implementer

7. The onboarding's Change from the result completes (`landings/PLAN-235.md` M1, M2, M3; R22: three majors of #716, appended here because no staged plan owns the onboarding).
   - M1: `pm-web-app/src/lib/views/onboarding/HarnessChooseScreen.svelte:28-33` `onCheck={() => {… view.onLink(target.id)}}` drops the `chosen` and `defaultId` that `HarnessChoice.svelte:38` passes up, so the harness `set` is posted as `{}` and nothing is written (the language screen does send its answer); `OnboardingView.scenarios.test.ts:1461-1488` pins `toHaveBeenNthCalledWith(3, 'set', {})`. Send the choice with the `set` and change that expectation; read the written value back in a test (a Change must survive a reload at some level: the Java scenario test or the e2e spec asserts the stored value, not only the state id).
   - M2: `settings.choose` is in `OTHER_FRAME_STATES` (`screens.ts:240-242`), and nothing navigates away once the runtime answers it, so Back from a harness, store or language Change (and a `set` opened from the settings) lands on `MissingScreen`, the "This screen is not available" `role="alert"` card, where `machine-settings.adoc:65` says the app returns to the settings. Decide at outline (default: the onboarding view navigates to the settings route when the state is a `settings.*` state of the settings frame); the tests at `OnboardingView.scenarios.test.ts:1516-1543`, `:1567-1586`, `:1588-1608` and the Back cases of `onboarding.spec.js` now pin `missing-screen`: change them to pin the landing on the settings.
   - M3: Back is drawn only for the language, the harness (new) and the store's button branch. `catalogue.reconfigure` (`ModelsScreen.svelte:45`) and `providers.reconfigure` (`ProvidersScreen.svelte:19`, through `AspectChoice`) draw none, though the scenario offers `back,set` for every `*.reconfigure`; `StoreScreen`'s `AspectChoice` branch (when `stores[]` is present) draws none and maps `record` to the `os`/`file` link ids, so `store.reconfigure` records nothing there (the tested state has no `stores[]`). Draw Back wherever the state offers it; cover the `stores[]` branch with a test.
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:jest-testing
   - Persona: implementer
8. `StateDefinitionTest` can fail on the regression it guards (`landings/PLAN-235.md` T5; the engine-order fix of #716).
   - `pm-mock-runtime/src/test/java/de/planmarshall/mock/scenario/StateDefinitionTest.java` feeds two hand-written keys (`"back"`, `"settings.choose"`): under the old `Map.copyOf` a two-key order is salt-dependent, so the old code passes about half the runs. Feed many keys generated through `Generators` (the class needs `@EnableGeneratorController`) and assert the declared order; the guard then fails on the old code in every run.
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
   - Persona: module-tester

### Done-when

- Deliverable 1: on a phone viewport at `/decisions/<id>?chat=open` (no hosted chat) the shell regions are not inert; on a plan page whose side chat takes the screen they are (test-first: the case fails at `44455911`).
- Deliverable 2: `?chat=open` on an ended plan docks no live `Chat`; an epic in a list column connects no store; the plan page shows the side `Chat` and no `ChatPanel` together (test-first for the first two, mutation-after for the third).
- Deliverable 3: an epic row's menu lists `next`, `auto` and `common_files` with resolved labels (no `{` and no message template in any label, both languages); a disabled act shows its reason; the focus-return assertions exist and pass; the headless panel renders no "Actions" landmark (test-first; one mutation per item, reverted).
- Deliverable 4: an absent `blocks` on a console notice shows `unknown` / `unbekannt`; `DecisionView` sorts an absent `blocks` with the unknown, after a blocker (test-first, one case per reader).
- Deliverable 5: `next` on an epic with a resource and zero rows is refused with the reason; an epic cancel keeps a `scope.ended` plan's outcome as its row status; `scopeOf` has a test per `subject_kind` branch (test-first for the first two, mutation-after for `scopeOf`).
- Deliverable 6: under reduced motion the gate check shows its text once (test-first, one case).
- Deliverable 7: a harness Change posts the chosen harnesses and the default with its `set`, and a test reads the written value back (it fails when `onCheck` drops the choice); Back from a harness, store, language, catalogue and providers Change leaves the onboarding for the settings with no `missing-screen` and no `role="alert"` card, and every `*.reconfigure` state that offers `back` draws it, including the `stores[]` branch (test-first, one case per item).
- Deliverable 8: `StateDefinitionTest` fails against the old `Map.copyOf` order in every run (mutation-after: revert the fix, run the class, expect red, restore).
- Holds at `44455911` (and after): `./mvnw verify -pl pm-web-app -am`, `-pl pm-operator -am` and `-pl pm-mock-runtime -am` green; the Playwright `control.spec.js` and `chat.spec.js` green under `-Pe2e` run by the lane locally on the plan's port block.
- Open Sonar findings at the PR head: listed (issues plus hotspots to review, `unknown` for a failed read, never `0`).

## Standing Constraints

- Web skills: `svelte-core-bestpractices` and `modern-web-guidance` bind every web deliverable (1 to 4, 6 and 7).
- Web rules (CLAUDE.md): ES modules, flat ESLint config, no `innerHTML`/`{@html}` with model-written text, no arbitrary timer wait in a test (`waitFor`, awaited events, fake timers). Java rules: no Mockito or Hamcrest, no generic `Exception`, Generators for input data (the test classes this plan touches may still carry hand-written ids; new cases use Generators).
- Never add a dependency or plugin without the operator's word; pre-1.0, no shims.
- No `max-width: 768px` is added (PLAN-211's guard bans it); `ChatPanel`'s own site is PLAN-211's.
- Catalogue texts only through the `*.properties` packs, both languages together; a removed key is removed everywhere.
- Ports: block `20000 + 10 x NN` (mock web) and `+ 1` (app) of the plan number, per `AGENTS.md` § Ports; NN is 236. Run the e2e specs only on that block.
- Sonar: fix in a pushed commit or dismiss only on the operator's selection (`sonar_rest transition`); the lane never dismisses alone.
- Deliverables 1 to 8 are independent: commit and verify each on its own, in any order; D3 last if the running plans' files are still moving (see Dependencies).

## Claim Labels

- OBSERVED: `AppShell.svelte:54` reads `$runtimeStore.chatOpen` for the phone inert — read at `44455911`
- OBSERVED: `PlanView.svelte:2188` `<ObjectPage side={planChatSide} sideOpen={chatOpen} onHideSide={hidePlanChat}>`, `:453-479` `revisionChatHref` writes `/decisions/…?chat=open` and `/entries/…?chat=open`
- OBSERVED: `EpicView.svelte:78` `chatOpen`, `:188` `listColumn`, `:898-899` `onChat={listColumn ? null : openEpicChat}`
- OBSERVED: `CompletionReportView.svelte:358-359` opens `plan … chat: true` for `control.plan.chat_ended.title`
- OBSERVED: `OverviewView.svelte:525-527` the `parameterised` set `next`, `auto`, `common_files`
- OBSERVED: `ConsoleNotice.java:581-587` `summaryOf` and `DecisionView.svelte:275-277` `isBlocking`
- OBSERVED: `MockRuntimeEngine.java` `cancelEpicPlans` `:6457-6481`, `scopeOf` `:2804`, the `next` refusal `:6100-6104`, `:6522-6525`
- HYPOTHESIS: a store flag set by the `ObjectPage` that draws the `SideColumn` on a phone is enough for `AppShell` (a context or a prop are the alternatives) — decide at outline; verify with a route that writes `chat=open` and hosts none
- HYPOTHESIS: the epic acts' neutral labels exist in both packs at `control.en.properties` and `control.de.properties` under the names given — confirm by search; a missing key is added in both languages
- HYPOTHESIS: the mock keeps a plan's ended outcome (shipped or failed) in `startRegistry` and can read it at cancel time — confirm at `recordEndedWork`
- HYPOTHESIS: `DecisionBlockWords.text(locale, null)` or the `AnswerCommand` path already yields the unknown word and `summaryOf` can reuse it — confirm at `DecisionBlockWords`
- Verify-first clause: before each deliverable, re-read its anchors at the branch base (`44455911` moved by the running PLAN-204, 207, 211, 218 and by every merge since) and list the sites each change touches.

## Expected Surface

- OBSERVED: `pm-web-app/src/lib/shell/AppShell.svelte`
- OBSERVED: `pm-web-app/src/lib/shell/AppShell.test.ts`
- OBSERVED: `pm-web-app/src/lib/templates/ObjectPage.svelte`
- OBSERVED: `pm-web-app/src/lib/templates/ObjectPage.test.ts`
- OBSERVED: `pm-web-app/src/lib/views/PlanView.svelte`
- OBSERVED: `pm-web-app/src/lib/views/PlanView.test.ts`
- OBSERVED: `pm-web-app/src/lib/views/EpicView.svelte`
- OBSERVED: `pm-web-app/src/lib/views/EpicView.test.ts`
- OBSERVED: `pm-web-app/src/lib/views/CompletionReportView.svelte`
- OBSERVED: `pm-web-app/src/lib/views/OverviewView.svelte`
- OBSERVED: `pm-web-app/src/lib/views/OverviewView.test.ts`
- OBSERVED: `pm-web-app/src/lib/components/WorkControlPanel.svelte`
- OBSERVED: `pm-web-app/src/lib/components/WorkControlPanel.test.ts`
- OBSERVED: `pm-web-e2e/tests/control.spec.js`
- OBSERVED: `pm-web-app/src/lib/views/StartView.svelte`
- OBSERVED: `pm-web-app/src/lib/views/StartView.test.ts`
- OBSERVED: `pm-web-app/src/lib/views/DecisionView.svelte`
- OBSERVED: `pm-web-app/src/lib/views/DecisionView.test.ts`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/ConsoleNotice.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/ConsoleNoticeTest.java`
- OBSERVED: `pm-mock-runtime/src/main/java/de/planmarshall/mock/runtime/MockRuntimeEngine.java`
- OBSERVED: `pm-mock-runtime/src/test/java/de/planmarshall/mock/ControlScenarioTest.java`
- OBSERVED: `pm-mock-runtime/src/test/java/de/planmarshall/mock/runtime/MockRuntimeEngineTest.java`
- OBSERVED: `pm-web-app/src/lib/views/onboarding/HarnessChooseScreen.svelte`
- OBSERVED: `pm-web-app/src/lib/views/onboarding/ModelsScreen.svelte`
- OBSERVED: `pm-web-app/src/lib/views/onboarding/ProvidersScreen.svelte`
- OBSERVED: `pm-web-app/src/lib/views/onboarding/StoreScreen.svelte`
- OBSERVED: `pm-web-app/src/lib/views/onboarding/screens.ts`
- OBSERVED: `pm-web-app/src/lib/views/OnboardingView.svelte`
- OBSERVED: `pm-web-app/src/lib/views/OnboardingView.scenarios.test.ts`
- OBSERVED: `pm-web-e2e/tests/onboarding.spec.js`
- OBSERVED: `pm-mock-runtime/src/test/java/de/planmarshall/mock/scenario/StateDefinitionTest.java`
- HYPOTHESIS: `pm-api/src/main/resources/messages/control.en.properties` and `pm-api/src/main/resources/messages/control.de.properties` — the epic acts' labels and the dead `control.actions.open*` keys
- OBSERVED: `pm-web-app/src/lib/views/onboarding/HarnessChooseScreen.svelte:28-33` `onCheck` ignores `chosen`/`defaultId` (`HarnessChoice.svelte:38`), `OnboardingView.scenarios.test.ts:1461-1488` pins `set` with `{}`; `screens.ts:240-242` `OTHER_FRAME_STATES` holds `settings.choose`; `ModelsScreen.svelte:45`, `ProvidersScreen.svelte:19` draw no Back — read at `79effc72`
- HYPOTHESIS: the settings route is reachable from the onboarding view by `goto` and `machine-settings.adoc:65` is the rule to follow (decide at outline; the settings route name is in `AppRouter`)
- HYPOTHESIS: `doc/design/shared/needs-and-find.adoc` — only if the sort rule needs a word

## Dependencies and Sequencing

- Depends on: none; PLAN-192, 213, 216 and 212 have merged.
- Overlaps with the running plan PLAN-204 (the other overlaps of this list, PLAN-207, 211 and 218, have landed and are closed; the plan emits when 204 has merged, or the operator accepts the overlap): PLAN-204 (`EpicView.svelte`, `EpicView.test.ts`: deliverable 2), PLAN-207 (`WorkControlPanel.svelte`, its test, `control.spec.js`: deliverable 3 and the dialog conversion), PLAN-211 (`OverviewView.svelte`, `PlanChanges`, components: deliverable 3), PLAN-218 (none expected). Re-read the cross-check at emit.
- Overlaps with the staged plans: PLAN-209 (`EpicView.svelte`, `PlanView.svelte`), PLAN-137 and PLAN-193 (parked; `WorkControlPanel`, `control.spec.js`, `workspace.spec.js`). Never beside PLAN-137 or 193.
- Adjacent to: PLAN-234 (the pm-api test residue; no shared file expected).

## Hand-Off Command

```text
/plan-marshall-runbook-lane plan=.plan/orchestrator/ui-improvements/plans/PLAN-236-landing-residue-of-the-chat-and-overview-wave.md
```

## Write-Boundary

The plan implementing this spec touches only its own repository source and tests. It creates and edits NO file under `.plan/orchestrator/` other than its own `inbox/{sender}-{seq}` message, and reports its outcome through its PR and its inbox message.
