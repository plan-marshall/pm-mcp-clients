# Landing Analysis: PLAN-UI3-18 — Setting up the machine and a project, and changing the settings

epic: ui-improvements-3
workstream: WS-06
pr: #1089 (`b11a4b030`, 36 files), 2027-01-01

> Landing record, analysed 2027-01-01 from the landing message and two read-only leaves (deliverables 1 to 3; 4 to 6). Nothing was built or run. Points marked CHECKED were read again by the orchestrator at `b11a4b030`.

## Verdict

Merged with **none of its six deliverables whole**; the message says so itself, but too little. **Five majors remain**, one of them new with this pull request. What is left is PLAN-UI3-38.

| Deliverable (spec) | Met | Partly | Not met |
|---|---|---|---|
| D1 — what a state shows | CR2-030, 224, 228, 237 (older), 243 | CR2-029, 220, 229, 232, 249 | CR2-027 (major), 028 (major), 244 |
| D2 — choices, keys, help | CR2-245 | CR2-221, 222, 380 | CR2-219, 235, 251, 381, 384, 385 |
| D3 — the step line | CR2-252 | CR2-037 (major), 308 | CR2-246 |
| D4 — a project's setup | CR2-162 | CR2-025 | CR2-178 |
| D5 — tokens | CR2-031, 236, 226 (older) | CR2-032, 234 | CR2-033 (major), 206, 207, 225 |
| D6 — the settings | CR2-230, 231, 233, 240, 242, 374, 035, 238 and 258 (older), the steps of every consent kind | CR2-024 (major), 036, 227, 239 | CR2-209, 241, `?5` of the consents |

## State of the pull request

- Read 2027-01-01: 81 review threads, 0 unresolved; about 60 of them have no reply. Four were closed by the reviewer with the code unchanged, and three of those are findings here (raw field names, `?<n>`, the arrow).
- The runs on `main` at `b11a4b030` are green: Maven Build, Integration Tests, Native Image, Theme Readability Audit, Scorecard.
- `inbox landing-check`: `complete: false`, `total_tokens` and `plugin_version` are unknown. Sonar: 0 open new findings by the message; not read again.

## Findings

| Finding | File | Goes to |
|---|---|---|
| **Major:** on `TERM=dumb` a typed token is echoed; the repair of #1089 has no effect (CHECKED in the code, not run) | `SecretReader.java:90` | PLAN-UI3-38, 1 |
| **Major, against the contract, older:** the store of a token is read from `token_path`, the contract has `store`; a token in a file is listed under the system's keychain (CHECKED) | `CredentialsCommand.java:435` | PLAN-UI3-38, 1 |
| **Major:** a role without a model is accepted with Enter (CHECKED; the web app refuses it) | `StateDialogue.java:900` | PLAN-UI3-38, 2 |
| **Major, new:** lists print the wire's names (CHECKED) | `StateDialogue.java:2180` | PLAN-UI3-38, 2 |
| **Major:** values outside a known set are still sent for most aspects (CHECKED) | `AspectRunSource.java:483` | PLAN-UI3-38, 5 |
| Minors and the findings not met | see the spec | PLAN-UI3-38 |

## What the message says that is not so

- CR2-033 "is implemented in `SecretReader`": it has no effect. CR2-024, 027, 037, 221, 222 and 251 "covered": partly or not.
- "Ask to core or the daemon" for CR2-028, 178, 206, 207, 225, 244 and 246: the contract has the state, or the words are the client's; the mock is ours. Nothing is to be asked there.
- CR2-035 and CR2-258 "not met": repaired by earlier plans.
- `?5`, which the spec names, is missing from the message.

## What later plans must know

- A step line has the project in it (`onboard.state.step_line_project`); every consent kind has a step, held by the compiler.
- A plan of many small findings on this model ended early and reported them open. The next one names fewer, with the mock's own state as the test's input.
