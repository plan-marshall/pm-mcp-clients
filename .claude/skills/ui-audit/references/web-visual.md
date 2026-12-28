# Web visual: what a person sees in `pm-web-app`

Look at pictures and at the running app, as a user. No source file of `pm-web-app` is opened and none is named in a
finding. What a picture makes you suspect about the code goes into **For the other kind**.

## Rows and matrix per mode

A row is one state of one view (`rows/web.json`): a route, a scenario and state of the mock, and the steps that open
a menu, a dialogue or an error. The list holds every route; `check-rows.mjs` fails when a route or a scenario of the
tree has no row. Rows marked `rest` are the resting state of a route.

| | `normal` | `full` |
|---|---|---|
| Rows | Every resting row; for the views changed since the baseline (`git diff --stat <baseline pin>..$COMMIT -- pm-web-app/src`: only the names of the changed files are read, `routes/<route>` and `lib/views/<view>` name the view; a change that names none counts for every view), all their rows: overlays, states, errors | Every row of the list, and the screens the design and the use cases describe that the list does not hold (each becomes a row, a completeness finding or a `mock limit`) |
| Variants | `1440:en:light` and `390:en:dark` | Sixteen a row: 1440, 1024, 768, 390 in `en` and `de`, light and dark |
| Controls | Not separately | `--controls`: hover and focus of every control, disabled where it is |
| Preferences | None | One pass each with `--forced-colors`, `--media print`, `--reduced-motion` over the resting rows at `1440:en:light` and `390:en:dark`; each pass names its pictures by itself (`forced`, `print`, `still`) |
| Scrolled parts | `--scrolled` on the resting rows | `--scrolled` on all |
| Tasks | Five by mouse, one by keyboard | All, by mouse, by keyboard and at 390, and each kind of source for a plan and an epic |
| Change under the eye, hard content | Only for the changed views | All (below) |
| Server | The dev server (`pm-web-app/start.sh`): less to wait for, and `/dev/components` exists. Said in the report. | The dev server |
| Pages for another device | Not taken | The rows that pair or open from another device, through the mock's network address when the machine has one, else `not pictured` with that reason |

With `scope=` the rows are those of the named views.

## Start, one user at a time

```bash
(cd "$WT" && ./pm-mock-runtime/start.sh --scenario fully-onboarded --web-port "$PM_MOCK_WEB_PORT" \
           && ./pm-web-app/start.sh -p "$PM_WEB_PORT" -m "$PM_MOCK_WEB_PORT")
```

The first start builds (some minutes), and the dev server's first page is slow: open the app once
(`curl -s "http://localhost:$PM_WEB_PORT/" >/dev/null`) before the first capture. Both write their PID below
`$WT/*/target/`, which is how `finish.sh` knows them as this run's. The capture pairs by
itself and switches scenarios through the mock (`POST /mock/scenario`), so the mock is not restarted between rows.

One mock serves one user: a capture, a keyboard walk, a second look and the hand walk change the same scenario
state. Run them one after the other, never side by side, and never let a sub-agent that judges pictures call the mock
or the app.

## Taking the pictures

Run from the main checkout with the session sourced; the scripts read `$WT`, `$OUT` and the ports from it.

```bash
S=.claude/skills/ui-audit/scripts
node $S/web/capture.mjs --rest --variants 1440:en:light,390:en:dark --axe --scrolled     # normal, resting rows
node $S/web/capture.mjs --routes '/plans/[id]' --variants 1440:en:light,390:en:dark --axe  # a changed view, all rows
V=$(for w in 1440 1024 768 390; do for l in en de; do for t in light dark; do printf '%s:%s:%s,' $w $l $t; done; done; done)
node $S/web/capture.mjs --all --variants "${V%,}" --axe --controls --scrolled           # full: the sixteen
node $S/manifest.mjs --sample 30; node $S/sheets.mjs && node $S/viewer.mjs   # the manifest ends 1 on a gap, the rest runs all the same
```

A picture is the whole document. At 390 the fixed bottom bar is then drawn across it and hides what lies beneath:
for a row where that matters take the window too (`--ids <row> --window --tag window`). The capture refuses a page
the server answered with an error; such a row is `not seen`, with the status, and is a finding when the route
should exist. A sheet is for finding the picture to open, not for judging: judge at full size.

What the tool already guarantees, so that the audit does not redo it: it waits for the page to settle and never for a
time; it refuses a picture whose language, theme or width is not the one asked for; a row that acts on the mock is
entered afresh, and what the mock recorded of the act (`GET /mock/acts`) is kept with the row; a row marked
`window` (a menu) is cut to the window it opened in; equal pixels of two pictures are named. Each line of
`web-results.jsonl` holds the measurements: sideways overflow, text past the edge, clipped text, own sideways
scrollers, the axe rules a picture cannot be trusted for, the console and every failed request.

Read every gap `manifest.mjs` names before anything is judged: a failed or refused line is a row not seen. A gap of
the run itself (a server that was down, a picture not written) is taken again until it is gone. A gap the audit
cannot close, because the app answers the row with an error, stays: the row is `not seen` in the report, with what
the server said, and the other pictures are judged.
Open the sampled pictures to see that the run took what it says.

## Judging

- The pressed, open and invalid states of a control are rows of their own in the list (an overlay, a form state),
  not passes of `--controls`, which takes hover, focus and disabled.
- Per row open at full size at least the widest light and the narrowest dark picture; see the rest on the contact
  sheets and open each that differs from its neighbours or that a measurement flags. The coverage table says per row
  which were full size and which sheet only.
- Judge against the design, quoted with file and line, or against plain reading, and say which.
- Every measurement is a lead, not a finding: open the picture. Clipped text with a `title` may be wanted.
- Every console message and failed request is explained (the mock's limit, the run's own doing) or is a finding.
- Load `frontend-design:frontend-design` for the look of a screen as a whole, `dataviz` before any bar, meter, tree
  or table of figures, `a11y-enforcer:contrast` for a text on its ground. `theme-readability` already measures
  contrast in the declared views on every push: read its last result on `main` (`gh run list --workflow theme-readability.yml --branch main --limit 1`, read
  only) instead of measuring those again. The `a11y-enforcer` skills are given a picture and its text, never a
  source file.

### Figures

A number, a state, a time or a name on a screen is held against what the mock serves (`GET /mock/state`, the scenario
file under `pm-mock-runtime/src/main/resources/scenarios/`, which is data and not the client's source) and against
the same figure on other views. The label of an act is held against what the mock recorded for it.

## Tasks

A step is one click, tap or key a person chooses; typing a text is one. Count steps, decisions and dead ends (a
place without a way on). `normal` takes five by mouse at 1440 and the first of them by keyboard alone:

1. See what waits, and answer a question.
2. See what runs, and follow a plan to a task and its activity.
3. Start a plan from a description.
4. Pause a plan and resume it.
5. Read a report and mark it read.

`full` takes all of them at 1440 by mouse, by keyboard and at 390: the five, and take a decision in parts, clear a
hold, start an epic, end a plan, chat with the planning role, dictate, find something, enrol a project, onboard the
machine step by step, change a value of the machine, of a plan and of a project, clean up, pair a device, revoke a
device, use the designer; and each kind of source for a plan and an epic (description, issue, documents, lesson,
local changes, pull request, recipe).

### The hand walk

The tasks are walked by hand in the operator's Chrome (`claude-in-chrome`), because a script that knows the test ids
does not get lost where a person does. The window cannot be made narrower than about 500 px: paste
`scripts/viewport-frame.js` into the page and open the path in a frame of the exact width, scaled when it is wider
than the window. Take a picture of every place a finding is seen, and for what passes (a shift, a menu that
closes) one before and one after, said as such.

For the walk: pair Chrome through `/pair#code=<pairing_code of GET /mock/state>`; put the mock where a task starts
with `POST /mock/scenario` and `/mock/goto/<state>` (the row of the task's first screen names both); copy the
pictures to `$OUT/walk/`; and say in the report the window's size and theme, which are Chrome's and not a
variant's. At the end clear the pairing of that origin from Chrome's storage, so that nothing of the run stays in
the operator's browser.

When Chrome is not connected: do everything else, then ask the operator to connect it. The hand walk is never
replaced silently by a script; what was scripted instead is marked `(script)` in the tasks table.

### Keyboard

`node $S/web/keys.mjs --ids <rows>` tabs through a row and records every stop: a control never reached, a stop
without a visible mark, focus outside the window, a walk that does not come round. By hand check what it cannot: the
order makes sense, a skip link exists, Escape closes what is open, focus returns to where it was after closing, and
every key the help overlay lists does what it says.

## Change under the eye and hard content (`full`; `normal` for changed views)

- **Change:** an event arrives while the page is open (`POST /mock/broadcast`, `/mock/inject`), the stream is lost
  and restored (`/mock/stream/drop`, `/restore`), an act is refused, an answer is slow or fails, two tabs, Back and
  Forward, reload in the middle of a form, a double click on an act, language and theme switched mid-task.
- **Hard content:** very long names, many rows, none, one, a string that cannot break, 200 % and 400 % zoom.
- A state that passes within a moment is watched over time (the hand walk), never judged from one still.

## Not seen, by rule

Say so in the report, in these words: the real runtime (everything is the mock); other browsers than Chromium; a
real phone and touch (390 is a narrow window and is not called touch); screen readers; dictation.

## Sub-agents (`full`)

A `full` run is too large for one reader: split the rows by area (the `area` of a row) and give each area to a
sub-agent that gets the pictures, the measurements and the design documents, never the mock, the app or the source.
Each returns its judged rows and findings in the form of `common.md`; ids are given by the main run when it merges.
