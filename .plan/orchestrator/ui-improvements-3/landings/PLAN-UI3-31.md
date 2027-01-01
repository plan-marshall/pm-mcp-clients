# Landing Analysis: PLAN-UI3-31 — Back and Forward ask, what was typed stays, and a later run of the setup can be left

epic: ui-improvements-3
workstream: WS-05
pr: #1090 (`d012e865c`, 46 files) and #1095 (`1e12eb2f3`, 54 files), 2027-01-01

> Landing record, analysed 2027-01-01 from the landing message and two read-only leaves, one for each pull request. Nothing was built or run. Points marked CHECKED were read again by the orchestrator at `1e12eb2f3`.

## Verdict

Most of what the spec asks is built and sound. The message says "met" for all four deliverables; each has something left. **Six majors**, two of them new with #1090. What is left of the web app is PLAN-UI3-40.

| Deliverable (spec) | Met | Left |
|---|---|---|
| D1 — Back and Forward ask | the position on what the app writes, the step taken back, one question, _Stay_ and _Leave_, several entries and two presses, the design | the entry a load opened on (major); no test presses Forward over a changed form |
| D2 — what was typed stays | references for each entry, text at ② after _Back_, the check after _Accept_, _Instruct again_, one form at a time, Letters and Glyph, fields held in a conflict, message keys | ② left from ① (major), _Agree_ (major), the identity (two majors), waiting words |
| D3 — a later run can be left | `step_out` in both clients with a fixed reason, _Change_ on a second aspect, the unreadable choice, one body for the providers, the variant | _Reassign them_ (major), verification after a changed list, the speech states of the mock |
| D4 — the settings | _Revoke all others_ over a read list only, the event during _Try again_, each form's own value, the listener, `404`, the blocked harness, "eines", the focus, _Not now_ | an open aspect below the last one is still ticked |

## State of the pull requests

- Read 2027-01-01: 14 and 3 review threads, 0 unresolved, each with a reply. The runs on `main` at `1e12eb2f3` are green: Maven Build, Integration Tests, Native Image, Theme Readability Audit, Scorecard.
- `inbox landing-check`: `complete: false`, `total_tokens` and `plugin_version` are unknown. Sonar: 0 open new findings by the message; not read again.

## Findings

| Finding | File | Goes to |
|---|---|---|
| **Major, older:** Back and Forward to or from the first entry of a load are not asked (CHECKED) | `history.ts:480`, `forms/index.ts:792` | PLAN-UI3-40, 1 |
| **Major:** text typed at ② is lost after _Back_, without a question (CHECKED) | `StartView.svelte:461` | PLAN-UI3-40, 1 |
| **Major, older:** _Agree_ drops a typed instruction (CHECKED) | `DecompositionReviewView.svelte:580` | PLAN-UI3-40, 1 |
| **Major, new:** from ① to ② under the open page the identity is stale and the mark is missing (CHECKED) | `ProjectOnboardingView.svelte:328` | PLAN-UI3-40, 2 |
| **Major, new:** the guard asks over an identity nobody typed (CHECKED) | `ProjectOnboardingView.svelte:599` | PLAN-UI3-40, 2 |
| **Major:** _Reassign them_ ends on the settings page (CHECKED: the redirect does not look at a _Change_ under way) | `OnboardingView.svelte:212` | PLAN-UI3-40, 3 |
| `step_out` and `back` share a key; a run that was left prints check marks | `StateDialogue.java`, `ConfigAspectRun.java` | PLAN-UI3-34, 2 |
| The terminal sends a proposed id after every refusal about an id | `StartDialogue.java:866` | PLAN-UI3-19, 4 |
| Minors | see the specs | PLAN-UI3-40 |

## What the message says that is not so

- "No functional gap found in client behavior"; "Every app-written history entry carries its position" (`writeEndedPage`, `dropCodeFragment`).
- In #1095: that declining a later consent goes on to the choice (it stays at the consent, as it should), and that the mock proposes only language and providers.
- The spec's question whether a runtime takes the id it proposed is not answered; PLAN-UI3-40 reads it.

## What later plans must know

- The mock took `step_out` without its reason, so no test against it would have seen a client that forgets it.
- A browser test that first builds the state its feature needs (two written entries) hides the case without it.
