# Second review of the web app

A visual review of the whole web app of plan-marshall: what a person sees, understands and can do. No code was reviewed and nothing was changed.

- **When:** 2026-12-25 and 2026-12-26
- **Commit:** `0403999c8` of `main`
- **Where:** the built app on port 20411 against the mock runtime on port 20410, both on the operator's machine
- **How:** every screen was photographed in four widths (1440, 1024, 768, 390), English and German, light and dark, then judged in six dimensions; the main tasks were walked by hand in Chrome; every finding rated blocker or major was checked a second time by a reviewer who did not know its reasons
- **Result:** 389 findings, 1 blocker, 34 major, 253 minor, 101 polish, grouped into 13 proposed plans

| File | What it holds |
|---|---|
| [findings.md](findings.md) | Every finding with its place, picture, reason and proposed change |
| [coverage.md](coverage.md) | Every screen looked at, its scores, and every screen the design describes |
| [consistency.md](consistency.md) | The same thing compared across views, and the word tables for English and German |
| [tasks.md](tasks.md) | The tasks by mouse, by keyboard and on the phone; change under the eye; hard content |
| [reconciliation.md](reconciliation.md) | What became of the findings of the first review |
| [clusters.md](clusters.md) | The proposed plans, what is not worth a plan, and the questions for the operator |

## The verdict

1. The app can be used for daily work on a wide screen: what waits, what runs, answering, pausing, reading reports and cleaning up all work. A double click on "Decide" and on "Start the plan" sent one act each.
2. One screen cannot be read: at 1024 px, as the page opens, a task stands in a column about 230 px wide beside two lists (WR2-001). Repair this first.
3. Narrow windows are the largest group of findings: tables hide columns or break inside words, menus leave the window, and the chat puts its field below the fold.
4. Some places tell a person something that is not so: a project that is ready is asked to start again (WR2-030), a plan that is pausing reads "running" (WR2-008), settings that could not be loaded read as never recorded (WR2-021). And an answer marked "cannot be undone" is sent without a question (WR2-387).
5. Typed text is dropped without a question in several forms, among them the description of new work (WR2-033, WR2-022).
6. Setting up the machine works on the straight way; the side ways do not: adding a harness, a token for SonarCloud and changing the credential store lead to pages without a field (WR2-016, WR2-018, WR2-019).
7. The German app is not yet German: reports, evidence and states arrive in English, and one act has two or three German words (WR2-023 and the word tables).
8. Failures are told as refusals with advice that does not help, "Update the client and try again" (WR2-062).
9. Of the 56 findings of the first review, 25 are fixed, 29 are repaired in part, 1 is still open and 1 was overtaken by a decision; what is left is named in the reconciliation.
10. Start with plans 1 and 2, then 6 and 8: they hold most of the majors. Of the seven questions in clusters.md, 1 and 2 decide plan 4, 3 decides plan 12, 4 decides plan 9, and 5 the cleanup in plans 2 and 11; 6 and 7 hold up no plan.
11. Language and theme in the rail and the second button for the designer are not proposed as work here: they are the subject of PLAN-43, on the operator's word of 2026-12-25.

## The scorecard

Average of all judged screens, 0 (unusable) to 4 (exemplary), with the lowest score of the area. The evidence of every score is in coverage.md.

| Area | Consistency | Completeness | Correctness | UX | Lack of bugs | Ambiguity | Rows |
|---|---|---|---|---|---|---|---|
| Shell, entry, what waits, find | 2.8 (lowest 1) | 3.2 (lowest 1) | 3.5 (lowest 1) | 3.3 (lowest 1) | 2.6 (lowest 2) | 2.9 (lowest 2) | 55 |
| Running work, plans, epics | 2.4 (lowest 1) | 2.6 (lowest 1) | 3.4 (lowest 1) | 2.5 (lowest 0) | 2.5 (lowest 0) | 2.4 (lowest 1) | 86 |
| Control, decisions, chat | 2.7 (lowest 2) | 2.8 (lowest 1) | 3.2 (lowest 1) | 2.7 (lowest 1) | 3.2 (lowest 0) | 2.6 (lowest 1) | 70 |
| Projects and starting work | 2.5 (lowest 2) | 3.4 (lowest 1) | 3.3 (lowest 1) | 2.9 (lowest 1) | 3.6 (lowest 1) | 2.5 (lowest 1) | 75 |
| Machine onboarding and settings | 2.3 (lowest 2) | 2.4 (lowest 0) | 2.6 (lowest 1) | 2.6 (lowest 1) | 3.1 (lowest 2) | 2.2 (lowest 1) | 87 |
| Reports, system, cleanup, designer | 2.6 (lowest 2) | 2.4 (lowest 1) | 2.8 (lowest 1) | 2.5 (lowest 1) | 2.8 (lowest 0) | 2.4 (lowest 1) | 68 |
| **All** | 2.5 | 2.8 | 3.1 | 2.7 | 3.0 | 2.5 | 441 |

## The counts

| Dimension | Blocker | Major | Minor | Polish | All |
|---|---|---|---|---|---|
| consistency | 0 | 0 | 31 | 44 | 75 |
| completeness | 0 | 12 | 80 | 3 | 95 |
| correctness | 0 | 10 | 37 | 3 | 50 |
| UX | 0 | 5 | 32 | 13 | 50 |
| lack of bugs | 1 | 4 | 30 | 20 | 55 |
| ambiguity | 0 | 3 | 43 | 18 | 64 |
| **All** | 1 | 34 | 253 | 101 | 389 |

| View | Blocker | Major | Minor | Polish | All |
|---|---|---|---|---|---|
| Shell, entry, what waits, find | 1 | 1 | 30 | 21 | 53 |
| Running work, plans, epics | 0 | 5 | 42 | 13 | 60 |
| Control, decisions, chat | 0 | 3 | 40 | 15 | 58 |
| Projects and starting work | 0 | 3 | 30 | 15 | 48 |
| Machine onboarding and settings | 0 | 9 | 46 | 9 | 64 |
| Reports, system, cleanup, designer | 0 | 7 | 41 | 22 | 70 |
| Hand walk and comparison across views | 0 | 6 | 24 | 6 | 36 |
| **All** | 1 | 34 | 253 | 101 | 389 |

`blocker`: unusable or unreadable. `major`: a person is misled, or cannot do the task. `minor`: rough. `polish`: a detail.

41 findings went to the second look: 35 were reproduced, 6 were lowered and 0 were dropped. A lowered finding keeps the reason in its text.

## What was not looked at, and why

- **The real runtime.** Everything was seen against the mock. Where the mock serves less than the runtime will, coverage.md says `mock limit`.
- **Steps 3 to 10 of a project's setup.** The mock ends the setup after step 2.
- **Dictation.** A recording needs a microphone, and the mock offers no method in a chat. The setup of the methods was seen.
- **A browser on another device of the network.** All pictures come from the machine itself, so the pages only such a browser gets are listed as not pictured.
- **31 described screens without a picture.** Most need another device of the network, print or forced colours, a state that passes within a moment, or a hint of the browser itself. coverage.md names the reason of each; nothing is concluded about them.
- **Other browsers.** Only Chrome was used; no Safari, no Firefox and no real phone. 390 px is a narrow window with touch, not a device.
- **Screen readers.** Names, order and focus were checked, not how a screen reader speaks them.
- **Printing and forced colours.**
- **Speed.** The machine was under heavy load during the walk, so no time was judged.

Every picture of a row was looked at on a contact sheet at least; those opened in full size are named in coverage.md. A random sample of 30 pictures was opened to check that each shows what its name says: 30 of 30 did.

## What each skill added

| Skill | What it added | What it did not cover |
|---|---|---|
| `frontend-design` | The measure for hierarchy, density and restraint: the findings on heads, lines, margins and doubled facts. | Its advice to take risks with a look; the look of this app is decided. |
| `modern-web-guidance` | What a browser offers for dialogs, focus, forms and leaving a page: the measure for WR2-265, WR2-032 and WR2-033. | How to build it; no code was read. |
| `svelte-core-bestpractices` | Only the expectation that a view follows its data in place, tried with events and two tabs. | Everything else, which is about code. |
| `dataviz` | The measure for bars, step lines, token tables and figures: units, unknown values, and a state never told by colour alone. | Its colour check for series: the app draws no chart with several series. |
| `a11y-check` | Names, targets, order and focus: the counts of tab stops and the comparison of 538 stops with and without focus. | Screen readers, and its look at the code. |
| `contrast` | Measured on 6,904 pictures: four rows with too little contrast, all of them greyed-out lines in the choice of harnesses and in the cleanup. | Text on pictures. |
| `theme-readability` | Its suite ran at the pinned commit: 198 passed, 1 failed. The one that failed (`OnboardingView in light (desktop)`) stayed on the pairing page and did not reach its view; it says nothing about contrast. | Views and states that are not on its list. |
| `ui-audit` | Its browser pass and its list of settled questions, so that no decision is raised again. | Its audit of the code, which was left out on purpose. |
| `claude-in-chrome` | The hand walk. It and the runs beside it gave 27 findings that no picture of a resting screen shows, among them WR2-266, WR2-032 and WR2-033. | Windows wider than 500 px: the app ran in a scaled frame. Some runs were scripted; tasks.md marks them. |

## How to open the pictures

They stay on the operator's machine, in `.plan/temp/02_second_ui_review/` of the main checkout, and are not part of this repository. Open `index.html` there from the disk: it filters by row, width, language and theme, and shows two pictures side by side. `manifest.csv` lists every picture with its route, state and commit. Pictures that prove a walk finding are in `walk/`, the scripts in `scripts/`.
