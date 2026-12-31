# Landing Analysis: PLAN-UI3-10 — Setting up the machine, and its settings

epic: ui-improvements-3
workstream: WS-05
pr: #1049 (merge commit `873dcbe66`, 85 files), #1054 (`89d3c86d9`, 88 files) and #1059 (`0210c599f`, 68 files), 2026-12-30

> Landing record, analysed 2026-12-30 from the landing message and four read-only leaves (frame, language, harnesses and waiting; roles, consents and providers; settings and guard; a lost backslash and unstable tests). Nothing was built or run. Points marked CHECKED were re-read by the orchestrator at `0210c599f`.

## Verdict

All ten deliverables are shipped, D1 to D9 with gaps the message does not name. No blocker against the mock. **Twelve majors remain**: ten go to the new PLAN-UI3-27, two to PLAN-UI3-9. The gravest: a typed token can be sent to the wrong provider (new), withdrawing one project's consent withdraws it for all (older), and _Change_ works only against state ids that the mock invented (new check).

| Deliverable (spec) | Verdict |
|---|---|
| D1 — the steps and the frame | shipped with gaps: "Answered elsewhere" goes by itself, a ticked step can open to nothing |
| D2 — language and the first look | shipped with gaps: the parameter names of a later run |
| D3 — harnesses | shipped with gaps, the largest ones: three majors |
| D4 — roles and proposals | shipped with a regression: old edits are sent again |
| D5 — consents | shipped with gaps |
| D6 — providers and tokens | shipped with gaps: two majors |
| D7 — waiting and the summary | shipped with gaps: no line per harness in `harness.probe` |
| D8 — each aspect can be seen and changed | shipped with gaps; WR2-212 and the list of WR2-020 open (declared) |
| D9 — devices, retention, consents, unsaved changes | shipped with gaps: three majors in the settings, two in the decision |
| D10 — the findings of the code audit | shipped; WC-158, WC-181 and WC-184 in part, WC-186 and WC-188 as declared |

## State of the pull requests

- Provider, read 2026-12-30: all review threads resolved (7, 11 and 14); no finding in a review body, by the message.
- All runs on `main` at `0210c599f` are green: Maven Build (in its second attempt), Integration Tests, Native Image, Theme Readability Audit, Scorecard.
- `inbox landing-check`: `complete: false`, only `total_tokens` is `unknown`.
- Sonar: 0 open new findings by the message; not read again.

## Findings

| Finding | File:line | Goes to |
|---|---|---|
| **Major, new, security:** a token typed for one provider stays in the field when the state names the next one, and is sent there (CHECKED) | `ProviderTokenScreen.svelte:134`, `ProvidersFailedScreen.svelte:76` | PLAN-UI3-27 |
| **Major, new:** old role edits and decisions come back and are sent (CHECKED) | `RolesReview.svelte:155-175`, `:290` | PLAN-UI3-27 |
| **Major, new check:** _Change_ counts as opened only on `<family>.reconfigure…`, which the engine's catalogue does not have (CHECKED; no engine serves these states yet) | `machineSteps.ts:151`, `stores/runtime.ts` | PLAN-UI3-27 |
| **Major, new:** `harness.blocked` no longer names the harness (CHECKED) | `HarnessBlockedScreen.svelte`, `onboard.harness.blocked.title_plain` | PLAN-UI3-27 |
| **Major, new:** a failed verification brings the form back without a word, by the engine's catalogue (CHECKED) | `HarnessAddScreen.svelte` | PLAN-UI3-27 |
| **Major, older ticks, new untrue sentence:** a later run ticks every harness found (CHECKED) | `HarnessChoice.svelte:62-68` | PLAN-UI3-27 |
| **Major, new body:** _Change_ on the providers records nothing (CHECKED) | `ProvidersScreen.svelte:54`, `MockRuntimeEngine.java:11588` | PLAN-UI3-27 |
| **Major, older call, new question:** withdrawing one project's consent withdraws the kind everywhere; the contract has a route per consent (CHECKED) | `SettingsView.svelte:1782`, `client.ts:3640`, `MockRuntimeEngine.java:12062` | PLAN-UI3-27 |
| **Major, older handler, new naming question:** _Revoke all others_ can sign out a device it does not name (CHECKED) | `SettingsView.svelte:295` | PLAN-UI3-27 |
| **Major, older:** the listener's line stays "off" after it was turned on elsewhere (CHECKED) | the same | PLAN-UI3-27 |
| **Major, new guard:** a typed answer in own words is lost without a question (CHECKED) | `DecisionView.svelte:835` | PLAN-UI3-9 |
| **Major, older:** _Close_ of a decision opened in place asks nobody (CHECKED) | `PlanView.svelte`, `closeInPlace` | PLAN-UI3-9 |
| Some 25 minors in the same files | listed in the spec | PLAN-UI3-27 |
| A plain link to the settings does not arrive (older) | `routes/settings/+page.svelte` | PLAN-UI3-26, repaired in its open #1066 |

## The failing test on `main`

`ActVerbsTest.reasonArrivesAsTyped` found a defect of the product: `\E` loses its backslash at every prompt of the terminal, because the line editor takes it for the start of a mouse key of the common terminals. The binding was concluded from the terminal's description, the symptom and the comment of the repair, not read in the library. The open third part of PLAN-UI3-15 (#1058, `LineReaders.asTyped`) repairs it with tests; until it lands, `main` fails now and then. Three other tests that can fail by chance: PLAN-UI3-32, deliverable 4. The first test of the theme audit: PLAN-UI3-27.

## What the message leaves to others

- Its asks to core and the daemon are not filed (section _Asks_ of the message in `inbox/archive/`).
- Its eleven questions: `epic.md`, _Decisions_, 2026-12-30.

## Residue

No worktree or branch of the plan is left. `.plan/temp/rb-ui3-10-machine-setup-and-settings` holds its notes.

## What later plans must know

- There is one guard of unsaved changes, that of PLAN-UI3-11 (`registerLeaveGuard`, `passesLeaveGuards`); a held change is made once, a question whose form is no longer changed closes by itself and goes on.
- The setup has eight steps; ② has no screen. The badge counts the step the run stands at (`setup 1/8`).
- Many members of the setup's states are served by the mock only. The engine's catalogue is the authority for state ids.

## Claims of the message

- False: "`mountDirtyForm` has no importer" (three tests import it); "No behaviour test can tell the two forms apart" (WC-184: a value set back elsewhere does).
- Too strong: WR2-017, WR2-033, WR2-047, WR2-055, WR2-178, WR2-274, WC-145 and WC-158 as "repaired".
- Tests that stay green over a defect: `OnboardingView.roles.test.ts:348` (a third value, never the first one again), `OnboardingView.harness.test.ts:667-689` (the command only), the mock with one token provider, one project consent, and enrolled harnesses only.
