# Landing Analysis: PLAN-UI3-27 — The machine's setup and settings do what they say

epic: ui-improvements-3
workstream: WS-05
pr: #1077 (`457ac60f9`, 90 files), #1081 (`888f12378`, 65 files), 2026-12-31

> Landing record, analysed 2026-12-31 from the landing message and three read-only leaves (deliverables 1 and 5; 2 and 4; 3 with the parallel merges). Nothing was built or run. Points marked CHECKED were re-read by the orchestrator at `556f0a2a7`; core was read at `1716a14e9`.

## Verdict

All five deliverables are shipped, one point left out by the operator's decision. No blocker; no way was found on which a token reaches the wrong provider. **Three majors remain**, one of them older than the plan.

| Deliverable (spec) | Verdict |
|---|---|
| D1 — a later run follows the contract's states | shipped by the states' ids; the way out of a later run is still the mock's own |
| D2 — what is sent is what was typed and shown | shipped |
| D3 — the settings name what an act touches | shipped: a consent is withdrawn by its id everywhere; two gaps at _Revoke all others_ |
| D4 — the harness screens say which harness and why | shipped but for the value column of `auto.result` (the operator, 2026-12-30: left, an ask); the name is lost after a reload |
| D5 — the questions of the landing | shipped; the 113 ids of `SetupStatesCatalogueTest` equal the engine's documents, the 13 asks occur nowhere there |

## State of the pull requests

- Provider, read 2026-12-31: 21 review threads, 0 unresolved. The finding CodeRabbit did not withdraw (the state ids are kept by hand) is open by the operator's decision, as the message says.
- The runs on `main` at `888f12378` are green: Maven Build, Integration Tests, Native Image, Theme Readability Audit, Scorecard. For `457ac60f9` that is the message's word.
- `inbox landing-check`: `complete: false`, only `total_tokens` is `unknown`. Sonar: 0 open new findings by the message; not read again.

## Findings

| Finding | File:line | Goes to |
|---|---|---|
| **Major, against the contract:** the engine leaves a later run through `step_out`; both clients know `back` and `settings` only, and the mock serves those (CHECKED in the web app, the mock and core's documents) | `ScreenBack.svelte`, `stores/runtime.ts:3752` | PLAN-UI3-31, 3 |
| **Major:** after a refused read of the devices a new pairing offers _Revoke all others_ with one name, and the request revokes all (CHECKED) | `SettingsView.svelte:349,2315` | PLAN-UI3-31, 4 |
| **Major, older than the plan:** the settings ignore `reset`, so devices and listener stay as they were (CHECKED) | `SettingsView.svelte:305`, `stores/runtime.ts:611` | PLAN-UI3-29, 3 (stood there; made sharper) |
| Minors of the later run: two bodies for the providers, a lost variant, "verified" lost, the mock proposes recorded values for two aspects only, a provider without a row, `no` on the consent | see the spec | PLAN-UI3-31, 3 |
| Minors of the settings and screens: a dropped answer, a false conflict between two forms, the listener's dialogue, a withdrawal answered 404, the harness's name after a reload, one German gender, the focus between two tokens, _Not now_ | see the spec | PLAN-UI3-31, 4 |
| Minor: `rememberConsent` with revision 0 ends the run | `RuntimeCommand.java:652` | PLAN-UI3-33, 2 |
| Minor: `?5` of the consents is promised and not built | `08-transcripts-later.adoc:204` | PLAN-UI3-18, 6 |

Without a plan: two withdrawals and one new grant remove both "Withdrawn" lines (nothing is lost); id paths of `client.ts` resolve `.` and `..` (needs a runtime that serves such an id); an act "remember" beside a preselected one-run answer (no state serves it).

## What the message says that is not so

- "D1: met" and "the mock serves a later run in the first run's states": true of the ids, not of the links.
- "D3: met": two gaps at _Revoke all others_, and the conflict between the two forms.
- The body the web app sends for the providers is not the one the terminal sends.
- An ignored consent `PUT` does send `settings.changed`; it answers "applied" though nothing changed.
- The list of asks lacks the way out of a later run. It needs no ask: the engine's documents have it.

## What the message leaves to others

- Asks to core and the daemon, not filed: its section, in the watch on asks. `onboard_run`, `consent_id` and the settings record are filed already (core #1384, documentation #318).
- `system.updates` in the rows of `ui-audit` comes with PLAN-UI3-12, by the message.

## What later plans must know

- A later run is known by its aspect on a machine that is set up; titles have keys `onboard.<state>.title_later`.
- `MachineSettingsUpdateRequest.withdrawConsent` is gone; a consent is withdrawn by its id, also of an unknown kind.
