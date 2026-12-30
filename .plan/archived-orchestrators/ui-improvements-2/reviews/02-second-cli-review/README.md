# Second review of the terminal client

A visual review of the whole terminal client `pm-operator`: what a person sees, understands and can do. No code was reviewed and nothing was changed.

- **When:** 2026-12-26, the native binary and the last look at `main` in the night to 2026-12-27
- **Commit:** `3487d41c4` of `main`
- **Where:** the packaged client on a JVM, and a sample on the native binary, in the pseudo-terminal of the project's capture harness, against the mock runtime with its six scenarios, on the operator's machine
- **Citations:** a line of `doc/design/` or `doc/specification/` is the line at the reviewed commit; the files have moved on `main` since
- **How:** 640 rows of a list written before the first look, in 950 states, each captured at 80×24, 120×40 and 200×50 in English and German, at 60×20, and at 80×24 with `NO_COLOR=1`, `LANG=C` and `TERM=dumb`; beside that 1,404 sequences of keys; 29,474 pictures in all. Each row was judged in six dimensions. Every finding rated blocker or major was looked at again by a reviewer who got the claim, the keys and the picture, but not the reasons
- **Result:** 403 findings, 0 blocker, 42 major, 290 minor, 71 polish, grouped into 11 proposed plans

| File | What it holds |
|---|---|
| [findings.md](findings.md) | Every finding with the way to it, its picture, its reason and the proposed change |
| [coverage.md](coverage.md) | Every row looked at, its scores with their evidence, and every screen the design and the use cases describe |
| [consistency.md](consistency.md) | The same thing compared across screens, the words in English and German, the keys at every level, contrast, and the two clients side by side |
| [tasks.md](tasks.md) | The tasks counted in keys and lines, completion, dialogues, change under the eye, hard content, use in a script, the native binary |
| [reconciliation.md](reconciliation.md) | What became of the 293 findings of the first review, of the agreed design and of the open defects |
| [clusters.md](clusters.md) | The proposed plans, what is not worth a plan, and the questions for the operator |

## The verdict

1. The client can be used for daily work: what waits, what runs, answering, pausing, starting, reading reports and cleaning up all work from the keyboard, and most of the first review's findings are repaired.
2. The most harmful group is small: a mistyped option is recorded as the answer or as a setting with a check mark (CR2-011, CR2-024), and some acts that cannot be undone run without a question or without naming what ends (CR2-005, CR2-017, CR2-021). Repair this first.
3. A held, pausing or ended plan still looks like a running one (CR2-007, CR2-108, CR2-009), and an epic does not say plainly what waits in it (CR2-018, CR2-149).
4. At 80 columns, the size most terminals open with, printed lines break inside words, figures and commands (CR2-298), and the code for pairing a phone is torn by its own address (CR2-039).
5. The overview answers "what waits for me", but its filter leaves out needs that are folded away at 120 columns (CR2-003), and how long something waits is cut off (CR2-070).
6. The setup of the machine asks a person to choose without saying how (CR2-219), and it leaves finished work with the sign of work that still runs (CR2-249).
7. When the runtime is gone, a view says that it refused the request and advises an update (CR2-042); on `main` this now holds only for a view that is opened after the loss.
8. German screens keep English words, and one thing often has two names in both languages (CR2-118, CR2-256). The native binary also writes German dates and numbers in the English way (CR2-309).
9. In a script the client behaves well: no escape codes in a pipe, valid JSON, errors on the right stream, nothing waits for an input. What is missing are the ids of what is meant (CR2-317), one form for refusals (CR2-303) and one exit code for leaving (CR2-331).
10. Start with plan 1, then the plan on wrapping, on which the printed output of all others rests, then the state of a plan and the overview. Of the eight questions in clusters.md, 5 to 7 decide what is built, 8 who writes the words, and 1 to 4 only which word stands there.

## The scorecard

Average of all judged rows, 0 (unusable) to 4 (exemplary), with the lowest score of the part. The evidence of every score is in coverage.md.

| Part of the client | Consistency | Completeness | Correctness | UX | Lack of bugs | Ambiguity | Rows |
|---|---|---|---|---|---|---|---|
| Score: Overview, needs, running work | 2.2 (lowest 1) | 2.2 (lowest 1) | 2.9 (lowest 0) | 2.3 (lowest 0) | 2.4 (lowest 1) | 2.0 (lowest 0) | 88 |
| Score: Plan, activity, holds | 2.1 (lowest 1) | 2.0 (lowest 0) | 2.3 (lowest 0) | 2.2 (lowest 0) | 2.8 (lowest 1) | 1.9 (lowest 0) | 54 |
| Score: Decisions and chat | 3.1 (lowest 2) | 2.8 (lowest 1) | 3.5 (lowest 1) | 2.9 (lowest 1) | 2.7 (lowest 1) | 2.9 (lowest 1) | 40 |
| Score: Epic, decomposition, reviews | 2.4 (lowest 2) | 2.3 (lowest 1) | 2.4 (lowest 1) | 2.2 (lowest 1) | 2.2 (lowest 2) | 2.2 (lowest 1) | 34 |
| Score: Projects and starting work | 2.2 (lowest 1) | 2.2 (lowest 1) | 2.4 (lowest 1) | 2.1 (lowest 1) | 2.2 (lowest 1) | 2.0 (lowest 1) | 84 |
| Score: Machine setup and settings | 2.4 (lowest 1) | 2.3 (lowest 0) | 2.8 (lowest 1) | 2.2 (lowest 0) | 2.8 (lowest 1) | 2.1 (lowest 0) | 185 |
| Score: Reports, system, cleanup | 2.3 (lowest 1) | 2.4 (lowest 1) | 2.8 (lowest 1) | 2.4 (lowest 1) | 2.3 (lowest 1) | 2.0 (lowest 1) | 72 |
| Score: Console, help, web access, refusals | 2.8 (lowest 1) | 2.9 (lowest 1) | 3.1 (lowest 1) | 2.6 (lowest 1) | 2.7 (lowest 1) | 2.7 (lowest 1) | 83 |
| **All** | 2.4 | 2.4 | 2.8 | 2.3 | 2.6 | 2.2 | 640 |

## The counts

| Severity | All | Meaning |
|---|---|---|
| blocker | 0 | unusable or unreadable |
| major | 42 | a person is misled, or cannot do the task |
| minor | 290 | rough |
| polish | 71 | a detail |

| Dimension | All | Blocker | Major | Minor | Polish |
|---|---|---|---|---|---|
| consistency | 75 | 0 | 0 | 40 | 35 |
| completeness | 83 | 0 | 12 | 68 | 3 |
| correctness | 60 | 0 | 14 | 42 | 4 |
| UX | 60 | 0 | 3 | 50 | 7 |
| lack of bugs | 43 | 0 | 7 | 25 | 11 |
| ambiguity | 82 | 0 | 6 | 65 | 11 |

| Area | All | Blocker | Major | Minor | Polish |
|---|---|---|---|---|---|
| Overview, needs, running work | 80 | 0 | 4 | 60 | 16 |
| Plan, activity, holds | 39 | 0 | 6 | 22 | 11 |
| Decisions and chat | 25 | 0 | 6 | 15 | 4 |
| Epic, decomposition, reviews | 30 | 0 | 4 | 22 | 4 |
| Projects and starting work | 52 | 0 | 3 | 43 | 6 |
| Machine setup and settings | 82 | 0 | 14 | 56 | 12 |
| Reports, system, cleanup | 42 | 0 | 1 | 32 | 9 |
| Console, help, web access, refusals | 53 | 0 | 4 | 40 | 9 |

74 findings went to the second look: 42 kept their severity, 29 were lowered, 1 was dropped because the mock caused it, and 2 were joined with others. A lowered finding keeps the reason in its text.

The counts are those of the reviewed commit. While the review ran, #968, #979 and #980 reached `main`; looked at again there, they settle CR2-013, CR2-182, CR2-034, CR2-040, CR2-208 and CR2-094, and in part CR2-239 and CR2-042. These findings keep their number and their severity and are marked in findings.md and clusters.md; what moved is at the end of reconciliation.md.

## What was not looked at, and why

- **A real terminal application.** The client refuses to run under a coding agent, and this review did not go around that. The pictures are drawn from the characters and attributes the client sends, on an exact grid. How iTerm2, Terminal.app or another program draws the signs, the fonts and the QR code was not seen; ten screens for the operator to look at are listed below.
- **The real runtime.** Everything was seen against the mock. It accepts any answer, answers an unknown project as an empty one, and has no route for the roles, the sweep, installing, updating or removing a client, removing a credential, archiving an epic, a plan's findings and watches, and the dispositions in the review of findings. A finding that may be the mock's doing says so.
- **States the mock cannot bring about.** Named one by one in coverage.md (`limit`), among them a pausing plan in the overview, and a cleanup under way.
- **The runtime coming back** after it was lost: only the loss and the return of the stream were tried. **Suspending** with `Ctrl+Z` and `fg`: the harness has no shell with job control.
- **The nine states of the scenario `designer`.** The process designer belongs to the web app alone.
- **A resize after the first key in the epic, the reports and the system view.** Under Java the harness's way of changing the size, opening the terminal from outside, already ended the view in the control runs without any change of size. On the native binary the overview, a plan and the project list were resized after a key: each stayed and drew itself anew, the overview and the plan larger and smaller, the project list larger (CR2-327 and CR2-345 are what was found). The other full-screen views were not tried there. Before the first key, in the help box, at the prompt and in a dialogue of the console, everything draws itself anew.
- **Speed.** The machine was under heavy load, so no time was judged.
- **Screen readers.** The order of what is printed, and that no state is told by colour alone, were checked; not how a screen reader speaks it.

Every picture of a row was opened in full size or looked at on a contact sheet; coverage.md says which. Of the sequences of keys, the exact text of every step was read, and a picture was opened where a finding or a verdict cites it. A random sample of 30 pictures of rows, from all sizes, languages and modes, was compared cell by cell with the harness's record of the screen, and all 30 agree; the pictures of key sequences, which the same program draws, were not in the draw.

## Ten screens to look at in a real terminal

What a picture cannot show: the font, the width of the signs, the blink of the cursor, what stays when a view closes.

1. `pm-operator plans` at 80 columns: the signs `▶ ‖ ⚠ ◇ ▸` and whether each takes one cell.
2. The epic, the reports and the system view while the window is dragged smaller and larger after a key was pressed: do they stay and draw themselves anew, as the overview and the plan do on the native binary? The harness changed the size in single steps, never by dragging.
3. `pm-operator plan <id>` on a running plan: the tree, and the reversed row.
4. `pm-operator web pair`: scan the code with a phone, at 80 and at 120 columns (CR2-039).
5. `pm-operator answer <id>` on a decision with three options: the length of the lines, `←` and the prompt.
6. The console: `Tab` twice on the empty line, then `Ctrl+R` and a few letters.
7. `pm-operator system` on the light profile you use: yellow and cyan are the weakest colours there.
8. `pm-operator plan chat <id>`: writing, a pasted text of several lines, a proposal.
9. The setup of a machine up to step 3: the spinner, and what it leaves behind (CR2-249).
10. Any view, then `q`: what stands in the window and in the scrollback afterwards.

## What each skill added

| Skill | What it added | What it did not cover |
|---|---|---|
| `frontend-design` | The measure for order, density and restraint, carried over to characters: one clear start of the reading, no line without a job, an act that keeps its name from the prompt to the confirmation. Most findings on heads, doubled titles and prompts come from it. | Typography, colour and motion, which a terminal decides itself; its advice to take risks with a look, since this look is decided. |
| `dataviz` | The measure for trees, bars, tables and figures: units, columns, a floor that is told apart from a value, "not measured" that is never 0. | Its check of colours for series: the client draws none. |
| `a11y-enforcer:contrast` | The figures for each colour on both backgrounds in consistency.md: on a light one, green, yellow and cyan stay below 4.5:1, and yellow and cyan are close to 3:1. | Themes of a person's own terminal. |
| `a11y-enforcer:a11y-check` | Reading order, and a sign and a word beside every colour, also with `NO_COLOR`, `LANG=C` and `TERM=dumb`. | Its scan of markup: there is none. What a screen reader says at a redraw was not heard. |
| `ui-audit` | Only its list of settled questions, so that no decision is raised again. | Its passes, which are for the web app. |
| `ref-documentation` | The measure for this report. | - |

No skill for terminals is installed. What a person knows from `less`, `git`, `htop`, `k9s` and `lazygit` was used from knowledge, and a finding rests on it only where it says "plain reading".

## How to open the pictures

They stay on the operator's machine, in `.plan/temp/02_second_cli_review/` of the main checkout, and are not part of this repository. Open `index.html` there from the disk: it filters by row, size, language, background and mode, and shows two pictures side by side. The name of a picture is `{row}__{columns}x{rows}__{language}__{background}[__{mode}][__{state}].png`; steps of a sequence end in `step-NN`. `manifest.csv` lists every picture with its command, keys, scenario and state; `raw/` holds the text and the attributes each was drawn from, `scripts/` everything that made and checked them.
