# Landing Analysis: PLAN-UI3-38 — What the terminal's setup and settings left

epic: ui-improvements-3
workstream: WS-06
pr: #1096 (`2e06a516f`, 55 files) and #1099 (`ee7c99d5c`, 89 files), 2027-01-02

> Landing record, analysed 2027-01-02 from the landing message and two read-only leaves, one for each pull request. Nothing was built or run. Points marked CHECKED were read again by the orchestrator at `65bc43d16`.

## Verdict

The point that mattered most holds: no way was found by which a typed token reaches the screen, the log or the history. Every deliverable is built. **One major**, new, in the consents; it and the minors are PLAN-UI3-34, deliverable 3.

| Deliverable (spec) | Met | Left |
|---|---|---|
| D1 — a token stays off the screen | every prompt, every way out, where a token lies and who uses it | `q` and `?` at the prompt that asks for the token first |
| D2 — the roles | one acceptance, departures by number, `--set`, `--reset` | `--set` lost on the way over `speech`; a departure after `--reset` |
| D3 — refused and offered values | `OfferedValues`, one form of refusal | values marked unavailable are sent, `effort: ""` |
| D4 — a project's setup | the list of changes, `--entry`, exits | the printed command lacks `--entry --`; numbers of steps |
| D5 — the consents | several at once, by number | the explanation runs together (major) |

## State of the pull requests

- Read 2027-01-02: no unresolved thread; 6 findings in review bodies, handled by the message. The runs on `main` are green. Sonar: 0 open new findings by the message; not read again.
- `inbox landing-check`: `complete: false`, `total_tokens` is unknown.

## Findings

| Finding | File | Goes to |
|---|---|---|
| **Major, new:** the explanation of a consent is one paragraph, the scripts run into each other (CHECKED) | `StartPrompt.java:323` | PLAN-UI3-34, 3 |
| "No setting changed." after `step_out` although a token was stored (CHECKED) | `AspectRunSource.java:278` | PLAN-UI3-34, 3 |
| `--set`, `--reset`, `--entry --`, "name or number" (CHECKED) | `AspectRunSource`, `RolesReview`, `ProjectSetupChange`, `ProjectCommand` | PLAN-UI3-34, 3 |
| Reads without a time limit (CHECKED) | `ConsoleCompleter.java:525`, `FindCommand.java:562`; `TuiScreenDriver.java:807` | PLAN-UI3-20; PLAN-UI3-32, 5 |
| Minors | see the spec | PLAN-UI3-34, 3 |

## What the message says that is not so

- `EntryFlow:492` reads without a limit: it has one (`:500`). `TuiScreenDriver.java:807` was missed.
- A role given with `--set` "is sent now": not on the way over `speech`.
- The states of the speech role without `step_out` in the mock: repaired by #1101 meanwhile.

## What later plans must know

- New: `dialogue/{MarkedChoices,RolesReview,SeveralConsents,OfferedValues,RecordedChoices}`, `ProviderChecks`, `ProjectSetupChange`, `ConsentScript` in `pm-api`. `validateAnswer` and `allowedValues` of `AspectRunSource` are gone.
- Keys taken: at `roles.review` the digits and `e` (German `i`); `step_out` beside `back` is `s` (German `e`).
- Exits changed: a refused value with `--no-input` 3; `project setup` of a project that is set up 3; an unknown step 2; `credentials verify` and `rotate` 1 while a provider is not ready.
- A test that asks only `contains` for a text of several lines does not see that its lines are gone.
