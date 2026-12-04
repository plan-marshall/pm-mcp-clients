# Landing Analysis: PLAN-235 — Onboarding Heading Rule and the Change Round Trips

epic: ui-improvements
workstream: WS-03
pr: #716 (merge commit `79effc72`)

> Landing record for PLAN-235 `onboarding-change-roundtrips`, a runbook-lane plan (sender `rb-235-onboarding-change-roundtrips`, message `…-001.md`, `deliverables_done=4` of 4, harness `opencode`, model `deepseek-v4.1-flash/high`). Written after the message was checked against git, the PR commit list and the merged tree (the message is a lead, never a fact). A level-3 read-only leaf read the diff in three layers; the orchestrator re-read the first major (M1) in the merged tree and it holds. No build was run.
> **The headline: 4 of 4 deliverables are met on their literal Done-whens, and the new tests pin the defects they should have found. Three majors (M1, M2, M3): the harness Change posts `set` with `{}` and writes nothing; Back from a Change lands on the "not available" error card; two reconfigure states draw no Back. One weak test (T5). By rule R22 these become deliverables 7 and 8 of the open staged PLAN-236; the minors stay here. No deliverable has a red-first commit, so test-first is unproven for all four.**

## Deliverable Fidelity vs Spec

| Deliverable | Behaviour | Evidence order | Evidence |
|-------------|-----------|----------------|----------|
| D1 — one heading rule | met | unproven: fix and tests in one commit `55eb972b`; the lane says mutation-after | `screens.ts:163-181` runs title, then the summary (`:172`, usable only when non-blank and without `{`), then `onboard.state.untitled`; `fallbackKey` is gone from `StateHeading`, `ConsentScreen` and all 15 screens, `onboard.state.details` is removed in en and de; the summary is not printed when it equals the heading (`:174-179`); the CASES expect `title: 'English summary'` for blocked and confirm, the untitled case is at `OnboardingView.scenarios.test.ts:2875`; the rule is stated once at `onboarding.adoc:44` and linked from `03-dialogues.adoc:29` and the harness-none bullet (`:212`) |
| D2 — web unit round trips | met | unproven: screens, scenario and tests in one commit `d7853034` | six cases (a) to (f) at `OnboardingView.scenarios.test.ts:1461`, `:1490`, `:1516`, `:1545`, `:1567`, `:1588`, each reading its `next` from the scenario; the Back cases assert `get(runtimeStore).onboarding?.state` is `settings.choose` (non-vacuous) |
| D3 — e2e and Java | met | the test-only commit `629734d0` comes after the fix, so green by construction; the mutation was one combined edit (`change:harness` and `change:store` together), not one per aspect, and ran on the Java tests only | `onboarding.spec.js:248-335` five cases asserting `/mock/state` through `expect.poll`; `OnboardingScenarioTest.java:253,267,288,303,319` five cases; the store `set` case documents that the engine returns `auto.result` while the scenario `next` says `settings.store-credential` |
| D4 — PLAN-206 minors | met as written | decline and the focus fix in one commit `5b7b3631`; `StateDefinition` fix and test in one commit `210989f4` | L3-2 fixed at `ConsentScreen.svelte:28-39`; L3-6: both focus tests step once and assert the focus moves (`:2701`, `:2729`); L3-3 and L3-4 left with reasons, which the spec allows (L3-4's 768 inclusive edge was fixed by PLAN-211; L3-3's reason holds, `runtime.ts:2072-2101`) |
| Done-when: importers listed in the PR | met | n/a | the PR body lists 18 `StateHeading` importers (recounted: 18), `ScreenHost` and `OnboardingView`; the spec's "15" is corrected |

## Three-Layer Analysis

### Layer 1 — Specified
4 of 4 on behaviour. Green and Sonar: the PR checks are all SUCCESS (build/gate, build 25 and 27, integration-tests, SonarCloud, CodeRabbit), the merge came after a CodeRabbit review at `210989f4`; not re-run by reading.

### Layer 2 — Implemented
- Surface: 32 files, all expected ones touched; extras justified in the PR (`HarnessChooseScreen`, `LanguageScreen`, `HarnessNoneScreen`, `ConsentBox` comment, the 15 other screens for the prop removal, `onboarding.json` with harness rows added to `harness.reconfigure`, `StateDefinition.java` with a new `StateDefinitionTest`, the catalogues, `OnboardingView.test.ts`). `ScreenHost.svelte` and `MockRuntimeEngine.java` are unchanged.
- Nothing weakened: no skip, `.todo`, `@Disabled`, Mockito, `innerHTML`, `{@html}`, `setTimeout`, `waitForTimeout` or `eslint-disable`; `vocabulary-baseline.json` (38 findings in 11 files) and `text-guard-baseline.json` untouched; en and de parity holds.
- PLAN-211's merge: no damage (`AutoResultScreen.svelte:~180` keeps `max-width: 767px`, `OnboardingView.scenarios.test.ts:2983` pins `767px`, every `Spinner` carries a `label`).
- Rules: `StateDefinitionTest.java` feeds hand-written literals as input (`"back"`, `"settings.choose"`), against the `Generators` rule (see T5). The squash commit ends `Co-authored-by: plan-marshall <noreply@cuioss.de>` (after the author's line); no generator footer.
- Evidence order: the PR commit list (`55eb972b`, `d7853034`, `629734d0`, `5b7b3631`, `953d67ce`, `1f2a792a`, `210989f4`, `b5ac1161`, `2142acea`) holds no test-only red commit before any fix; "the updated cases fail at `1480bb14`" is evidenced only by a mutation of the fix, as the lane admits.

### Layer 3 — Correct
- M1 (major, re-read): `HarnessChooseScreen.svelte:28-33` `onCheck={() => {… view.onLink(target.id)}}` drops the `chosen` and `defaultId` that `HarnessChoice.svelte:38` hands up, so the harness `set` is posted as `{}` and nothing is written (the language screen does send its answer). Test (a) pins exactly `toHaveBeenNthCalledWith(3, 'set', {})` (`OnboardingView.scenarios.test.ts:1461-1488`), so the defect is a pinned expectation. No test at any level reads a written value back or reloads after a Change: web mocks `stepOnboarding`, Java and e2e assert state ids. The lane reports it as residue.
- M2 (major): `settings.choose` is in `OTHER_FRAME_STATES` (`screens.ts:240-242`) and nothing navigates away once the runtime answers it, so Back from a harness, store or language Change (and a `set` opened from the settings) lands on `MissingScreen`, the "This screen is not available" `role="alert"` card, where `machine-settings.adoc:65` says the app returns to the settings. The tests assert `missing-screen` (`:1516-1543`, `:1567-1586`, `:1588-1608`; the Back cases of `onboarding.spec.js`); Done-when (f) is met only at state-id level.
- M3 (major): Back is drawn only for the language, the harness (new) and the store's button branch. `catalogue.reconfigure` (`ModelsScreen.svelte:45`) and `providers.reconfigure` (`ProvidersScreen.svelte:19`, through `AspectChoice`) draw none, though the scenario offers `back,set` for every `*.reconfigure`; `StoreScreen`'s `AspectChoice` branch (when `stores[]` is present) draws no Back and maps `record` to the `os`/`file` link ids, so `store.reconfigure` records nothing there. The tested state has no `stores[]`; what the real runtime sends was not checked.
- T5 (weak test, R22 class): `StateDefinitionTest.java` uses two keys; under the old `Map.copyOf` a two-key order is salt-dependent, so the old code passes about half the runs per JVM; it needs many keys, ideally generated.
- F4 (the lane's misstatement, stated once; not a repository file): the landing's L3-3 reason cites a test at `OnboardingView.scenarios.test.ts:1258` (the `harness.none` summary test); the real guard test is `runtime.test.ts:1323`. The substance (the guard exists) holds.
- Minors: the consent decline is now inert when no decline link exists and uses a hard-coded denylist (`yes`, `remember`, `yes_remember`, `no_advice`), fragile for new accept ids; the scenario routes `harness.reconfigure-consent.no` to `harness.reconfigure`, so a declined consent shows the choice screen; the engine returns `auto.result` for a store `set` while the scenario `next` says `settings.store-credential` (documented in the test).
- Minors, heading levels (pre-existing, outside "title precedence"): consent screens have no `h1` (`ConsentBox.svelte:38` is an `h2`; the design allows it, `onboarding.adoc:45`); `LanguageChoice.svelte:41,64`, `ModelsChoice.svelte:322,342` and `CredentialEntry.svelte:56` put an `h3` directly under the `h1`; `StepBar.svelte:86` puts an `h2` before the `h1` when a done step is opened. `ModeScreen` and `CompletedScreen` hard-code their titles and skip `headingTextsOf` (same text as the terminal). The web falls through to the summary on a blank title (`screens.ts:142`); the terminal's `titleOf` (`StateDialogue.java:572-592`) does not check blank titles. The German UI prints the English runtime summary as the heading for about 8 states (the operator's decision). `OnboardingView.svelte:96` relabels `back` through the `.reconfigure` suffix (the CodeRabbit nit, answered).

### Conformance to the Project's Own Rules
- The `Generators` rule is broken in `StateDefinitionTest.java` (T5); the standing constraint on commit order was not followed (no red-first commit for any deliverable); the rest self-reported (`guard: none`).

## Declaration Currency

- `MockRuntimeEngine.java` was not touched, so no mock anchor shifted from this landing; `03-dialogues.adoc` kept its line count (the anchors of PLAN-44 and PLAN-48 hold: `:276`, `:282-315`, `:320`, `:322`, `:349`); `onboarding.adoc` anchors from `:44` shift +1 (the harness-none bullet `:211`→`:212`).
- PLAN-85 (`:12`, `:238` name PLAN-206 as the holder of `OnboardingView.svelte`) and PLAN-72 got landing notes; PLAN-72's gate "after PLAN-211, 12 shared files" and the 38-findings baseline stay true; PLAN-73 and PLAN-232:78 hold; PLAN-44, 48, 50, 63, 140, 219, 234, 236, 226, 209, 215, 221, 41, 74 cite none of the changed anchors.
- `epic.md` Open Defects: the PLAN-206 entries (D0b unmet, L3-1 heading fallback, minors) and the PLAN-182 L3-2 "the Change round trip is untested" are closed by #716; the residue is M1, M2, M3 and the engine-versus-scenario mismatch for `store.reconfigure`. `landings/PLAN-206.md` L3-1, L3-2 and L3-6 are closed, L3-3 and L3-4 closed-as-left.
- Running, not edited: PLAN-217 says "0 files shared with the running PLAN-204, 214 and 235" (moot, 214 and 235 merged).

## Metrics and Anomalies

- `total_tokens` unknown; one CodeRabbit review at `210989f4`.

## Routing and Merge Behavior

Merged through the queue as #716 at `79effc72`, after #715.

## Reconciliation Actions

- [x] queue `PLAN-235` → shipped, row stamped (`pr` 716, `landing`, `plan_marshall_plan_id`)
- [x] Open Defects in `epic.md`: one entry; the closed PLAN-206 and PLAN-182 items marked
- [x] inbox message archived, then `archive-plan`
- [x] R22: M1, M2, M3 and T5 appended to PLAN-236 as deliverables 7 and 8 (the open staged plan of the same workstream; no staged plan owns the onboarding); F4 and the minors stay here

## Follow-Ups

Staged by R22: PLAN-236 D7 (the Change completes: the harness choice is written, Back leaves for the settings, Back on every reconfigure state) and D8 (`StateDefinitionTest` made discriminating). Operator's word, optional: the consent decline denylist; the heading levels under the `h1`.
