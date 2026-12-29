---
name: ui-design
description: >-
  Design work on the two clients of this repository (the web app `pm-web-app` and the terminal client `pm-operator`)
  that ends in boards for the operator to choose from, never in changed code. Use it whenever the operator wants to
  improve how an existing view works (`optimize`), give a new feature its place and screens (`add`), or question the
  design of a client as a whole (`rethink`), also when they only say "make this view better", "where should this go",
  "how could the overview look instead" or "show me alternatives". It shows real screens with real data side by side,
  stops and asks before anything of `doc/design/` changes, and proposes the plans that would build the choice. Not
  for finding defects (that is `ui-audit`), not for implementing a decided design, not for contrast of the themes
  alone (`theme-readability`).
---

# ui-design

Three ways of design work with one shared course. The call names the way and the subject:

```
/ui-design <optimize|add|rethink> <client: web|cli|both> <subject> [epic=<slug>] [round=<n>]
```

| Way | When | Load |
|---|---|---|
| `optimize` | Structure and look stay; a view should work better. The input is findings of an audit or a question. | `references/optimize.md` |
| `add` | A new feature needs its place, its data and its screens. | `references/add.md` |
| `rethink` | The design of a client, or of a large part, is itself in question. | `references/rethink.md` |

A call without a way, a client or a subject is asked for it through the question dialog (for the way: the three
ways and one line each); nothing starts before. A request in plain words is read as a call where it says all three
("in the web app", "the look stays"), and the reading is said in the first line of the answer. The subject becomes a
short name in lower case with hyphens, with the client in front (`web-reports`, `cli-overview`), for the run's folder.
`references/boards.md` is loaded by every way when the first board is made. `epic=` is the epic the proposed plans
go to; without it, the one epic of `origin/main` (`git ls-tree --name-only origin/main .plan/orchestrator/`; a
finished one has moved to `.plan/archived-orchestrators/`). With several the operator is asked, at the start, with
the way's first questions, and without holding the run: the epic is needed only in step 8.

## What this skill never does

- **It changes no code of a client and nothing of `doc/design/` before the operator says "decided".** Boards are
  proposals. A fix seen on the way, also a one-line one, is a note for the plans.
- **It decides nothing for the operator.** Every open choice gets a question with a recommendation; "all as
  proposed" counts for the choices it names. The questions go through the question dialog, at once, never as text at
  the end of a long message: a question in text has waited for hours.
- **Nothing leaves the machine.** Boards, pictures and captures stay under `.plan/temp/ui-design/`, are never
  committed, uploaded or made a hosted page.
- **It draws nothing the product cannot serve without saying so.** A board that shows data the runtime does not
  serve today says so on the board, and the plan for it names what must be asked of the data's owner first. Boards
  that looked right because the mock served more than the engine have cost four major findings.
- **It does not drive `pm-operator` itself.** Terminal screens come from the capture harness (`ui-audit`'s
  `scripts/cli/`), as in the audit.

## The course, for all three ways

1. **Start.** Check that the skills of the way are there (_Skills_, below), and prepare the run:
   `.claude/skills/ui-audit/scripts/prepare.sh --design <client>-<subject>` makes a worktree of `origin/main`, chooses free
   ports and writes `$OUT/session.env` with `OUT=.plan/temp/ui-design/<date>-<subject>`. A run that continues
   (`round=`) uses the session that is there. The opening questions of `add` and `rethink` need no screen and come
   before step 2; the list of what stays in `rethink` is confirmed after step 2, when the recorded decisions are read.
2. **Understand.** Read, before any idea: the newest `ui-audit` reports of the client (visual and code; with none
   that covers the subject's views and is newer than their last change, run `/ui-audit <client> visual normal
   scope=<those views>` first, as a call of that skill, once per client for `both`), the use cases the subject serves, the agreed design (`doc/design/README.adoc` and the
   documents of the client; a decision of the operator recorded there is a limit in `optimize` and `add`), and the
   real screens: capture them into round 1 (`.claude/skills/ui-design/kit/new-board.mjs "$OUT" --ids …`; load
   `references/boards.md` now, it says how the app is started and what an id is). The reports of `ui-audit` are
   found as its `references/common.md` says under _Baseline_; the last change of a view is `git log -1` on its route and the view it mounts. Write `$OUT/understanding.md`: who does what here and
   how often, in how many steps today, what is known to be wrong (finding ids), what must stay.
3. **Diverge.** Real alternatives, different in idea, in the number each way names. What exists today is always
   shown beside them and does not count among them.
4. **Boards.** Every alternative as real screens with the app's own styles and real data, today beside proposed, one
   state at a time, at both widths (`boards.md`). For the web app the widths are 1440 and 390 and the themes light
   and dark; for the terminal client the sizes are 80x24 and 120x40 and the two drawing palettes, dark and light.
5. **Criticize.** Before the operator sees anything: check the round (`kit/check.mjs --axe`), take its pictures
   (`kit/look.mjs`) and look at every proposed board, since a check that passes does not see a change that changed
   nothing. Count for each
   alternative the steps of the subject's tasks, load `a11y-enforcer:contrast` for every new colour pair, and write
   on each board what it gains, what it costs and what it breaks. An alternative that does not survive this is taken
   out or shown as rejected, with the reason.
6. **Stop and ask.** Tell the operator where the round is (`file://…/round-N/index.html`) and ask, per open choice,
   one question with the alternatives and a recommendation; at most ten in a round, dependent ones one at a time.
   The questions are written to `round-N/questions.md` before they are asked, also what was found that is too
   large for the subject. While the answer is awaited, stop the app and the mock
   (`.claude/skills/ui-audit/scripts/finish.sh --stop-only "$OUT/session.env"`): the round opens from disk, and
   the worktree stays for the next round. A round counts as shown from this step on.
7. **Next round.** The answers go into `$OUT/decisions.md` in the operator's words, with the date. A new round is a
   new folder (`kit/new-board.mjs "$OUT"`); the earlier round stays as it was shown. Repeat from 3 for what is open.
8. **Only after "decided":** write the agreed design into `doc/design/` (status and form as the documents there use,
   the decision in the operator's words; what it replaces is taken out, and no rule refers to a board: a text that
   stands only on a board is lost, so everything agreed is written out; what is agreed and not yet built is stated
   as the target, not as what the client does), and propose plans: as few as possible, each at most
   90 changed files, each naming its finding ids (every finding of the run is in a plan or under "not worth a plan" with its
   reason), its deliverables with a "Done when", its expected files, and whether
   it needs an answer from the owner of data first. The proposals are filed to the epic's inbox
   (`python3 .plan/execute-script.py plan-marshall:plan-orchestrator:orchestrator inbox write --slug <epic>
   --sender-type orchestrator --sender-id ui-design-<date>-<subject> --kind finding --payload-file "$OUT/plans.md"`);
   the design documents go the way of every change (`AGENTS.md`, _Git Workflow_). Then
   `.claude/skills/ui-audit/scripts/finish.sh "$OUT/session.env"` stops what the run started.

Every result names its way, its rounds, the questions asked with their answers, and what was written where.

## Skills, called and never copied

Load each when its step comes (the table names it) and when the round gives it something to judge: a skill whose
subject the round does not touch is named in the result as not loaded, with that reason. Take from it what the line
says. At the start, check that those of the way are in the
session's list of skills: all of the table for every way, except `mattpocock-skills:grilling` (`add` and `rethink`
only) and, for the terminal client, the rows of the Svelte and web skills, of `theme-readability` and of `claude-in-chrome`. A missing one is named to the operator, with what cannot be done without it; its content
is never written from memory.

| Skill | For |
|---|---|
| `ui-audit` (this repository) | The findings to start from, and a visual audit of a round's chosen boards when asked. This skill calls it; the audit never calls this one. |
| `frontend-design:frontend-design` | Direction and critique. In `rethink` its two passes in full; in `optimize` and `add` only within the agreed design, never for a new look. |
| `mattpocock-skills:prototype` | Step 3. Several variants side by side: only how to make them differ in structure and stay comparable (its `UI.md`); its routes, bars and branches are not used, the kit stands in for them. |
| `mattpocock-skills:grilling` | The opening questions of `add` and `rethink`. |
| `dataviz` | Step 4, before the first line of any bar, meter, tree or chart on a board; not for a table of words and counts. |
| `a11y-enforcer:contrast`, `a11y-enforcer:a11y-check`, `a11y-enforcer:a11y-enforcer` | Step 5. Every new colour pair; the checklist of `a11y-enforcer:a11y-enforcer`, read against every proposed screen (its scan is for source files, and a board has none); the patterns of a new control. |
| `svelte-core-bestpractices`, `modern-web-guidance` (with `DISABLE_TELEMETRY=1`, search and retrieve only), `pm-dev-frontend:css` | Step 5. Whether a proposal can be built with what the app and the platform have, before it is recommended. A search goes to the network: ask it in general words, never with the project's names or texts. |
| `theme-readability` (this repository) | A proposal that changes tokens of the themes. |
| `claude-in-chrome` | Looking at a board or the running app with eyes, when a capture does not answer it. |

## Tools

| Tool | For |
|---|---|
| `../ui-audit/scripts/prepare.sh --design <client>-<subject>`, `finish.sh` | Session, worktree, ports; the end |
| `kit/new-board.mjs <run> [--ids …]` (all `kit/` paths: `.claude/skills/ui-design/kit/`) | The page of a round in one command, with today's screens |
| `kit/capture.mjs <round> --ids …` | More real screens for a round |
| `kit/check.mjs <round> [--axe]` | The round opens from disk, complete, in both themes and every language |
| `kit/look.mjs <round> [--board <id>]` | Pictures of the boards as the viewer shows them, into `$OUT/looks/` |
| `../ui-audit/scripts/cli/*` | Terminal screens as text, attributes and pictures |
