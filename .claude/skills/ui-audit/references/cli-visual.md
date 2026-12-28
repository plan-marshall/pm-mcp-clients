# Cli visual: what a person sees in `pm-operator`

Look at what the terminal shows, as a user. No source file of `pm-operator` is opened and none is named in a
finding; what a screen makes you suspect about the code goes into **For the other kind**.

## The gate, and the one way in

`pm-operator` refuses a coding agent by design, and the audit does not get round that. Every screen comes from the
project's capture harness: `ScreenCaptureIT` starts the client on a real pseudo-terminal against the mock, with a
cleared environment, types the keys of a line and writes what the terminal shows. `scripts/cli/capture.sh` runs it.
The binary is never started by the audit itself, through a wrapper, or with an environment that hides the caller.
What only a real terminal application shows is listed for the operator at the end (below), not guessed.

## Rows and matrix per mode

A row is one call of a verb or one state of a view (`rows/cli.json`): the scenario and state of the mock, the
command, the keys typed before the capture (in steps, each step a screen of its own) and the keys that leave.
`check-rows.mjs` fails when a verb of the command tree lacks its help or its good call, when a full-screen view
(`TuiLevel.Kind`) has no row, or when a scenario is shown by no row.

| | `normal` | `full` |
|---|---|---|
| Rows | Every verb's help and good call (`--verbs help,good`), every view's resting state (`--views`), and all rows of what changed since the baseline (`git diff --stat <baseline pin>..$COMMIT -- pm-operator/src/main`: only the names of the changed files are read, a `<Verb>Command` or a view's package names the verb or view; a change that names none counts for all) | Every row: also the wrong calls, `--json`, the overlays and dialogues, the described screens of design and use cases (each a row, a completeness finding or a `mock limit`) |
| Sizes | `80x24`, `120x40` | Those and `60x20`, `200x50` |
| Languages and environments | `en_US.UTF-8` | Also `de_DE.UTF-8`; at `80x24` also `LANG=C` (ASCII, `--locales C`), `--env NO_COLOR=1`, `--env TERM=dumb`; and `--pipe` for every verb: what a script gets. An environment and the pipe hold for a whole set, so each is a set and a build of its own |
| Tasks | Five | All |
| Key table | Not separately | Every key the footer and the help name, on every view, from a fresh start of the view: what the key does against what is promised |
| Change under the eye, hard content, completion | Only for what changed | All (below) |
| Native binary | Not run | The resting rows once more with `--native`, in both languages, against the JVM's captures |
| Both clients | Not compared | Against the newest web visual report (`common.md`) |

## Taking the screens

Run from the main checkout with the session sourced; the scripts read `$WT` and `$OUT` from it.

```bash
S=.claude/skills/ui-audit/scripts
node $S/cli/sets.mjs --set views --views                       # writes $OUT/sets/views.txt
node $S/cli/sets.mjs --set verbs --verbs help,good
node $S/cli/sets.mjs --set changed --ids V-plan-add.help,VIEW-overview  # rows by id: what changed, or a scope
bash $S/cli/capture.sh views                                   # a build; then the next set, never two at once
node $S/cli/render.mjs views && node $S/cli/compare.mjs views  # pictures, then pictures against the raw output
node $S/manifest.mjs --sample 30; node $S/sheets.mjs && node $S/viewer.mjs   # after the last set; the manifest ends 1 on a gap, the rest still runs
```

Every set is a build and waits in the machine's build order, sometimes far longer than it runs: put what belongs
together into one set (`--ids` takes any rows, so the verbs and the walks of the tasks fit into one), and start
`capture.sh` as a background command, since its wait passes what a foreground call may take; it ends by itself and
writes `$OUT/capture-<set>.log`. A row whose call is meant to end with another exit code (`"exit"` in the list: a
refusal, a call without input) counts as written when it ends with that code. A wrong call counts as written when
it is refused with any code but 0. A row marked `"open"` did not
settle or leave in an earlier run (each such capture runs into the harness's time limit, more than a minute: keep
open rows to one size, or in a set of their own): it is counted apart, its screen is judged when one was written, and it is named
at the head of the report's Coverage as a stale row.

While a set runs, its log is empty: the number of files in `$OUT/screens/<set>/` and the machine's build queue show
how far it is, and the log's last lines say how long it waited and ran. A piped call has no screen: its files are
`<name>.out.txt`, `.err.txt` and `.exit.txt`, nothing is drawn for it, and an act of the operator is refused there
with its own exit code, because no terminal is there to ask. No expectation of the row list is held against a
piped call: `capture.sh` prints how the calls of the set ended, and the audit reads that against what each should do. On `TERM=dumb` a view does not open, so a row with keys
ends before they are typed. The harness records such a row as failed, since its keys found no client: read its
`<name>.before.raw.txt` and `.before.txt`, the screen before the keys, for what the client said instead of the view, and name the row under what was not seen as a view.

`capture.sh` runs the set through the machine's build order, counts the written captures against the lines of the
set and names every line that failed: a set can end with captures missing, and only the count shows it. It prints
which binary ran; the JVM is the default, because a native binary left in `target/` would otherwise be used
unnoticed.

A capture is text and attributes, not a picture: `<name>.txt` is the screen, `<name>.attrs.txt` says which cells are
bold, dim, reverse or coloured, `<name>.before.txt` the screen before the first key and `<name>.NN.txt` the one
after step NN of a walk, `<name>.stdout.txt` the whole output including what a verb prints on leaving and what
scrolled off the last screen, `<name>.raw.txt` the bytes the client sent. A failed line can still have written its
screens: they are read, and the failure is said with them. `render.mjs` draws each screen on a fixed character grid, twice: the
client sends the sixteen basic colours only and the terminal's theme decides the shade, so one picture is on a dark
and one on a light palette. The client itself has no theme.

`compare.mjs` replays the raw output in a second terminal, written apart from the project's, and holds every picture
against it cell by cell. It proves that the text and the attributes of a picture are those the client sent. It does
not prove the painter, which both sides use: look at pictures too.

## Judging

- Read the text of every capture, not only the sheet: a single wrong character does not show at thumbnail size. Open
  the pictures for what text cannot say: colour, emphasis, alignment, what is cut at the right edge.
- Judge against `doc/design/terminal-client/` and `doc/specification/cli-and-security/`, quoted, or against plain
  reading, and say which.
- A verb's help is held against its good call: every option the help names exists, the examples run, the words are
  those of the views.
- A refusal says what happened, why, and what to do next; hold every wrong call and every refused act against that.
- Load `a11y-enforcer:contrast` for each colour on both palettes: a dim text on the light palette is the usual
  failure.
- Figures are held against what the mock serves (the scenario file is data, not the client's source) and against the
  same figure on other screens.

## Judging

The main run takes the captures; the judging of `full` is shared among read-only sub-agents by area of the row
list, who get texts and pictures and start no capture, no build and no client. In `full`, write for every view a
relevance table: what the view shows, line by line, against what its task needs, with what is missing and what is
there without use.

## Tasks

Count steps (one call or one key a person chooses; typing a text is one), keys, decisions and the lines a person
must read to know what to do next. `normal` takes five:

1. See what waits, and answer a question.
2. See what runs, and follow a plan to a worker's activity.
3. Start a plan from a description.
4. Pause a plan and resume it.
5. Read a report and mark it read.

`full` takes all: the five, and the same from the overview where a view offers it, take a decision in parts, clear a
hold, start an epic, end a plan, chat with the planning role, find something, enrol a project, onboard the machine
with everything decided and step by step, change a value of the machine, of a plan and of a project, clean up, pair
and revoke a device, check the system, restart the runtime; and each kind of source for a plan.

A task is a walk: rows whose `before` holds the keys in steps, so that every step leaves its screen. The list holds
no row per task: choose for each task the rows of its verbs and views (`area` and `verb` find them), take them by
`--ids` in the order of the task, and name the rows in the tasks table.

## Change under the eye, hard content, completion (`full`; `normal` for what changed)

- **Change:** a row's `broadcast` sends an event or calls a control route of the mock while the client is open: a
  notice, a question that arrives, the stream lost, the runtime gone.
- **Hard content:** very long names, many rows, none, one, wide characters, a pasted text.
- **Completion and the console:** Tab, history, editing keys, a mistyped verb.
- **Pipe:** `--pipe` runs a verb without a terminal; its output must carry no escape sequence and its exit code is
  written beside it.

## Not seen, by rule

Say so in the report, in these words: a real terminal application, its fonts and the width it gives a glyph; resizing
a running view and signals (`Ctrl+Z`, a hang-up), which the harness does not drive; the real runtime, and the runtime
coming back after it was lost; screen readers.

End the report with **For the operator to look at**: the screens whose verdict depends on a real terminal (wide
characters, the alternate screen restored on leaving, colour on their own theme), each with its command, so that the
operator can open them.
