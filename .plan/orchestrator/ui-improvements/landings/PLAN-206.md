# Landing Analysis: PLAN-206 — The Onboarding Step Heading and Focus

epic: ui-improvements
workstream: WS-07
pr: #665 (merge commit `f93315fb`, parent `c25cd485`)

> Landing record for PLAN-206 `web-onboarding-step-heading-and-focus`, a runbook-lane plan (sender
> `rb-206-web-onboarding-step-heading-and-focus`, message `…-001.md`, created 2026-12-01T12:46:42Z). Written after the
> message was checked against git and the merged tree (the message is a lead, never a fact). 29 files, +835/−92.
> A level-3 read-only leaf read the diff in three layers; the orchestrator re-read the two contested points
> (`screens.ts:130-181`, `ConsentScreen.svelte:15-50`, `StateDialogue.java:572-590`) and they hold.
> **The headline: the lane's own grade is right: `deliverables_done=0`. The code of D1, D2 and D3 is in and reachable
> (every screen reaches the operator through `ScreenHost` ← `OnboardingView` ← `AppRouter`); D0b was never
> implemented, D3's browser walk covers 8 states of about 40, and no `test-first` order is evidenced.**

## Deliverable Fidelity vs Spec

| Deliverable | Verdict | Evidence |
|-------------|---------|----------|
| D0a — the record step's wait is bounded (`i18n/index.test.ts`) | code and test in; test-first order not evidenced; "fails on a revert" unverified | the test `bounds the record step's wait…` races a 2000 ms fake-timer advance |
| D0b — harness / store / back reconfigure round trips, plus the `harness` e2e path | **NOT MET, not implemented** | `onboarding.spec.js` is not in the diff; the only `change:harness` in the scenarios test is the old auto.result case |
| D0c — four residues | partly met: three fixed with tests (consent decline, fallback Back re-reads, the error pattern prints no `$ `); three "already on main, dropped" not re-read by the leaf | `ConsentScreen.svelte:28`, `OnboardingView.svelte:171`, `MissingScreen.svelte` |
| D1 — focus to the new heading | shipped as specified; doc rule at `onboarding.adoc:44`; order not evidenced | `ScreenHost.svelte:28-61` keys on the state id; first render and same-state refresh do not move the focus; the first-render and refresh tests pass with the focus effect removed (only the key guard would fail them) |
| D2 — German titles per screen | shipped as specified, with one qualification | 18 `de` cases; `harness.blocked` and `harness.confirm` assert the untitled fallback, not a catalogue title (the Re-Grounding permits it for the mock) |
| D3 — pair modifier, phone labelled result, browser walk | unit Done-whens met in code; **browser Done-when NOT MET** | `screens.css:104`, `:210-235`; the lane walked 8 states (onboard.mode, language.choose, harness.consent, harness.choose, harness.probe-consent, harness.probe, auto.result, onboard.summary); not walked: `harness.tokens-*`, `harness.probe-failed`, `providers.failed`, `harness.confirm`, `harness.blocked`, `harness.add*`, `catalogue.*`, `roles.*`, `store.*`, `providers.*`, `defaults.*`, `onboard.completed`, the auto path past `auto.result` |

## Three-Layer Analysis

### Layer 1 — Specified
As in the table. Every item the lane graded unmet is unmet; the leaf found no unreported unmet item.

### Layer 2 — Implemented
- Outside the declared surface, all named in the PR: `StateHeading.svelte` (new, a spec hypothesis), `ConsentBox.svelte` (an optional `summary` prop and `tabindex="-1"` on the h2; its only importer is `ConsentScreen.svelte:3`, so no caller is affected), `MissingScreen.svelte` and `i18n/index.test.ts` (amendment surface).
- Drift: `AutoResultScreen.svelte:180-186` carries its own `@media (max-width: 768px)` block although the spec puts the result styles in `screens.css`.
- No test deleted, no catalogue key added, no dependency added.
- Three assertions re-scoped because the result is now rendered twice (table and phone list): `getAllByRole(/^change /i)` went from 2 to 1 within `auto-result` (`OnboardingView.scenarios.test.ts` about `:1249-1255`, `:1337`, `:1385`). The phone list's Change button has no click test.

### Layer 3 — Correct
- **L3-1 (MAJOR as a design gap, not a lane bug): an unfilled title makes a generic heading.** `headingTextsOf` (`screens.ts:162-181`) never uses the runtime summary as the heading (the spec's rule), so in the mock `harness.blocked` (facts carry `harness`, not `name`), `harness.confirm`, `harness.probe` and `harness.probe-consent` (no `count`) print "This step" or "Details"; `harness.add-consent` and `store.consent` are at risk the same way. The terminal falls back to the summary before the untitled line (`StateDialogue.java:572-590`, re-read), so the web heading is less informative than the terminal's when the engine omits the fact. Whether the real engine sends `name`, `count` or `store` is not read. The choice is the operator's: derive the values from what the screen already holds, or adopt the terminal's order and change `onboarding.adoc` and the tests.
- L3-2 (minor): `ConsentScreen.svelte:28` `decline` falls back to the first non-primary link, and `isPrimary` is just the last link (`OnboardingView.svelte:82`); a consent offering `[remember, yes]` and no `no` would decline by posting `remember`. Not reachable on the mock (every consent state has a `no`); with a yes-only consent "Not now" is silently inert.
- L3-3 (minor): `readAgain` and the mount read share `readSeq` (`OnboardingView.svelte:148-162`), but `loadOnboardingState` still writes the store for every answer; a late older read can overwrite a newer state. The guard protects only `loadFailed`.
- L3-4 (minor): the result is rendered twice (`AutoResultScreen.svelte:85-117`, `:123-155`); the breakpoint `(max-width: 768px)` is inclusive, so 768 itself gets the phone list while the design says "from 768 up".
- L3-5 (minor): in `de` a screen prints the runtime's English summary under the German heading (the spec requires it); Language and Defaults also print their own intro, so two sentences stack.
- L3-6 (minor): the first-render and refresh focus tests are vacuous against removal of the focus effect.
- Nits: the `{...listRole}` hack (`AutoResultScreen.svelte:36`); `usableTitle` rejects a fact value containing `{`; `translate(fallbackKey)` returns the raw key when the key is absent and that key becomes the heading; `readAgain` focuses via `document.querySelector`; a `tabindex="-1"` heading shows the UA focus ring and no heading focus rule is in `base.css` or `screens.css` (visual effect unverified).
- No bug in the `ScreenHost` keying: first render, same-state refresh and two consent states in a row are handled.

### Conformance to the Project's Own Rules
- The lane read files through the shell (`ls`, `grep`, `cat`, `find`, `tail`; read-class only) against the project rule, and says so.
- The declared domain skills (`pm-dev-frontend:javascript`, `:jest-testing`, `:css`) were not separately loaded; `svelte-core-bestpractices` and `modern-web-guidance` were loaded after the first change, against the standing constraint's "before". This is the third lane whose skills claim fails or is late (PLAN-205 skipped them, PLAN-202 and PLAN-203 claim them unverified).
- The `test-first` base evidence could not be produced: the lane's detached base worktree reported `executor_in_worktree: absent` (generation wrote nothing, copy-from-main disabled). A harness defect, not a plan defect.
- The local full `verify -Ppre-commit` never completed inside the harness bound (three bound expiries at 1107 s and 1500 s with 2657 surefire tests and 0 failures; one run with `--timeout 1600` completed). Three validation builds ran in process because the shared build daemon was saturated (queue waits up to 1068 s). CI's full build is green on the merge head.

## Declaration Currency

Staged specs naming a file changed by `f93315fb` (informational; each is re-grounded at emission):
- PLAN-211 (`ConsentBox.svelte:194`, `screens.css:197`, `WorkingScreen.svelte:21`; its ten-site 768 px inventory does not know the new `AutoResultScreen.svelte:180` site; it still calls PLAN-206 staged).
- PLAN-85 (treats `OnboardingView.svelte` and `onboarding.adoc` as held by PLAN-206; the rule is now at `onboarding.adoc:44`).
- PLAN-72 (`screens.css` and `ConsentBox.svelte` are in its lint scope; token counts for the new uses not read).
- PLAN-223 (running; cites `OnboardingView.svelte:302-306`, the `ProjectOnboardingView` host is now at `:333-336`; the lane reads the file, so no message sent).

## Metrics and Anomalies

`complete: false` on `total_tokens` and `plugin_version` (`opencode`, `deepseek-v4.1-flash/high`, a harness fact). `sonar_open_new_issues=0` (the message's claim, one `typescript:S5906` minor was fixed in `b231f3f0`). CodeRabbit reviewed three heads, all findings handled; Sourcery refused on quota (optional).

## Routing and Merge Behavior

Merged through the queue as #665 at `f93315fb`. Main's Maven Build ran 1762 s (see the build-time note in the anchor).

## Reconciliation Actions

- [x] queue `PLAN-206` → shipped, row stamped (`pr` 665, `landing`, `plan_marshall_plan_id`)
- [x] Open Defects in `epic.md`: the heading fallback (L3-1), D0b and the D3 walk, the minors
- [x] inbox message archived, then `archive-plan`

## Follow-Ups

Operator's word needed (nothing staged):
1. A plan for D0b: reconfigure round trips for `harness`, `store` and `back` in `OnboardingView.scenarios.test.ts` plus the `harness` path in `onboarding.spec.js`, each failing on a revert of its branch. Tests only.
2. A plan for D3's browser walk of the unwalked states (de and en, dark and light, 1440, 390 and 320 px; focus on the new heading, no horizontal scroll). May be folded into PLAN-75 (parked, "visual checks over all views").
3. The heading fallback decision (L3-1).
4. Optional hardening: the consent decline and the store-level read sequence (L3-2, L3-3), folded into 1 or 3.
