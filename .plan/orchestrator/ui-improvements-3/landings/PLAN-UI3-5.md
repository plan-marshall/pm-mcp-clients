# Landing Analysis: PLAN-UI3-5 — The frame, the first call, and the pages without a target

epic: ui-improvements-3
workstream: WS-05
pr: #1020 (merge commit `a23589b94`, 53 files), #1021 (`a022eee9f`, 82 files), the repair #1026 (`a42d00a70`, 1 file), #1032 (`f14b7b9e4`, 82 files) and #1034 (`848b3730a`, 83 files), 2026-12-28 and 2026-12-29; documents: plan-marshall-documentation#300 (`bfbb0cadb`)

> Landing record, analysed 2026-12-29 from the landing message, the descriptions of the pull requests and four read-only leaves, one for each part. Nothing was built or run. Points marked CHECKED were re-read by the orchestrator at `fea1e09e3`.

## Verdict

All five deliverables are shipped. No blocker, and no major that the plan brought. **One older major was found on the way:** the find panel's act _Start a plan in …_ can open the start of an epic. One claim is not true: WR2-031 is repaired in some views only.

| Deliverable (spec) | Verdict |
|---|---|
| D1 — the frame (#1020) | shipped |
| D2 — pairing and an ended pairing (#1021) | shipped; WC-032 in part, see below |
| D3 — the first call asks for theme and language (#1021) | shipped |
| D4 — an address without a target, a runtime that is gone (#1032) | shipped; WR2-031 in part |
| D5 — the findings of the code audit (#1034) | shipped; what was left out is under _Residue_ |

## State of the pull requests

- Provider, read 2026-12-29: 0 unresolved threads on all five; findings in review bodies 2, 6, 0, 0 and 1. The disposition of the one of #1034 stands in the lane's progress file.
- All runs on `main` at `fea1e09e3` are green: Maven Build, Integration Tests, Native Image, Theme Readability Audit, Scorecard. #1034 was merged in one queue group with #1036, so `848b3730a` has no runs of its own.
- `inbox landing-check`: `complete: false`, only `total_tokens` is `unknown`.
- Sonar: 0 open new findings by the message; not read again.

## Findings

| Finding | File:line | Goes to |
|---|---|---|
| **Major, older:** the find panel's start act pushes the start without its kind; after an epic was started in the same tab, _Start a plan_ opens an epic's start (CHECKED) | `CommandPalette.svelte:292`, `stores/start.ts:15` | PLAN-UI3-11 |
| Minor, older: the same act for the project of an entry just opened changes the address, and the page still shows the entry (CHECKED in part: the key) | `AppRouter.svelte:38` | PLAN-UI3-11, with the major |
| Minor, a claim that is not true ("holds the project's id and no placeholder", WR2-031): four views draw `ErrorState` without its values, so the command to copy keeps a placeholder (the missing values CHECKED at the overview) | `OverviewView.svelte:1366,1604`, `WorkListColumn.svelte:310`, `StartView.svelte:1441` | PLAN-UI3-11 |
| Minor, new: after the second refusal of an entry's stream the notice says "The app keeps trying by itself"; it does not (CHECKED) | `StartView.svelte:1361`, `common.en.properties:253` | PLAN-UI3-11 |
| Minor, new: _Try again_ of that notice removes the focused button, and subscribes without reading the entry (CHECKED) | `StartView.svelte:705` | PLAN-UI3-11 |
| Minor, older, rest of WC-032: a 5xx of the pairing request still says "A code works once" | `client.ts:3559` (CHECKED), `PairingView.svelte:191` | this record |
| Minor, new: during the first call the title of the tab is the one of the view behind it | `+layout.svelte:379` | this record |
| Minor, new: "Paired as …" is mounted with its text, so a screen reader may not say it | `FirstCallView.svelte:92` | this record |
| Minor, new: between about 461 and 556 px height the rail's groups scroll above a blank strip (calculated) | `NavRail.svelte:145` | this record |
| Minor, older: an epic deleted while its decomposition is shown offers _Try again_, which cannot succeed (CHECKED) | `EpicDecompositionView.svelte:178` | this record |
| Minor, a test that cannot fail: the card's margin at 768 px was there before too | `pairing.spec.js:219` | this record |
| Info: two timers of 15 s ask a stopped runtime; `HTTP 502` without a code reads as an unknown refusal; `max-width: 480px` still disagrees with `< 480` at exactly 480 (WC-256); `entry.adoc:115` names a legend the page does not use; the mock's `device.revoked` names no device | `StoppedView.svelte:18`, `attention.ts:478`, `TriagePage.svelte:743`, `MockRuntimeEngine.java:3933` | this record |

By the profile `default` a minor stays in this record. The ones that go to PLAN-UI3-11 are in the view it changes, or correct a claim.

## Residue

Named by the message, kept here unless a plan is named: the task segment of the trail stays an id (WC-056); two effects of `TriagePage` (WC-058); selectors by test id and literal font weights (WC-060, WC-061; the leaf counted 36 literal weights of 700, not three); WC-072 goes with PLAN-UI3-4; an empty 200 without a length header reads as a failed connection; a 400 or 405 on an entry's stream is asked again every two seconds; the guard for heading rings does not see every way to set a class; two identical announcements in a row are silent; the offline line can stand twice on the start page; `Button` loses the focus while it loads, in the whole app.

Unstable under load, each passed alone: `row-menu.spec.js:31`, `chrome.spec.js:522`, `mobile.spec.js:226`.

Asks to the real runtime, not filed: `revoked_at` as an instant, the label of the revoking device, no replay of `stream.closed` after a reconnect. Watch in `epic.md`.

## What later plans must know

- A browser is asked once for theme and language before the setup (`firstCall.ts`, `FirstCallView.svelte`); `OnboardingView` has no header with them any more. PLAN-UI3-10 has the note.
- `scenarioMockFetch.ts` moved to `pm-web-app/src/lib/test/`.
- `+layout` covers the views with `StoppedView` and `UnreachableView`; `AppRouter` knows a route that leads nowhere.
- Three findings of other plans are repaired: WC-165, WC-166 (PLAN-UI3-12), and WC-015 by PLAN-40 (PLAN-UI3-11).
- The theme audit runs on `main` only: run it in full before a merge that moves sources a test reads as text (#1026).

## Claims of the descriptions

- Not true: WR2-031 as reported; "each listed test failed before" for the margin at 768 px; "three weights of 700 without a token".
- Not provable by reading: the numbers of the test runs, and that each new test fails without its repair.
- Deviation, disclosed by the lane: no trailer in the commits, by the session's instruction.
- WC-006, 050, 051, 068 and 144 are named "repaired on main" without the lines the spec asks for; the leaf found them true.
