# Boards: real screens side by side

A board shows one thing to decide: a view today and as proposed, one state at a time, in the app's own styles with
real data. The kit makes the page; nothing of it is a sketch tool.

## One command

```bash
source "$OUT/session.env"
(cd "$WT" && ./pm-mock-runtime/start.sh --scenario fully-onboarded --web-port "$PM_MOCK_WEB_PORT" \
           && ./pm-web-app/start.sh -p "$PM_WEB_PORT" -m "$PM_MOCK_WEB_PORT")
node .claude/skills/ui-design/kit/new-board.mjs "$OUT" --ids plan,overview --langs en,de
node .claude/skills/ui-design/kit/check.mjs "$OUT/round-1"
```

Run from the main checkout. The first start of the mock and of the app builds (a minute or two each). The mock is
started once in any scenario: a capture switches to the scenario and state of its row by itself. The rows of a view
are those of `../ui-audit/rows/web.json` with its `route`
(`node -e 'for (const r of require("./.claude/skills/ui-audit/rows/web.json").rows) if (r.route === "/reports") console.log(r.id)'`).

`new-board.mjs` writes `$OUT/round-N/` with the viewer (`index.html`), the replay (`screen.html`), `boards.js`,
and for `--ids` the captured screens and `app.css`. The ids are rows of `../ui-audit/rows/web.json`: a view in a
scenario state with the steps that reach it. A state no row reaches gets a row there first (and `check-rows.mjs`
run), not a hand-made page; within a run that cannot change the list, it is named on the board as not captured. The page opens from disk, `file://…/round-N/index.html`, without a server.

The app's styles are read from the running app at each capture and written into the round. No copy of them is
committed, and a round shows the styles of the commit it was made from (`$COMMIT` of the session).

## What a capture is

The page as the app drew it: the body without scripts, form values written into it, and every style rule, with
icons and fonts made part of the text. One capture per row, width and language, always in the light theme; the
replay sets the theme, so both themes come from one capture. `frames/<row>__<width>__<lang>.js`.

A screen is taken once, in the light theme, and the replay switches the theme by the app's own rules. Where the app
writes the theme into its markup (the theme choice of the settings marks the chosen one), a dark board still shows
the light state: say so in the board's lead.

## The register, `boards.js`

Groups of boards; the file `new-board.mjs` writes explains every field at its top. What matters:

- `versions`: `before` is always today's screen, untouched. Every other version (`after`, or `a`, `b`, `c` for
  alternatives) is the same capture changed by a function of `CHANGES`.
- `cases`: the states, one shown at a time. Every state the proposal touches, and the hard ones: empty, one, many,
  long names, error, loading, and what waits for the operator.
- `sizes`: at least 1440 and 390.
- `asks`: the numbers of the operator's choices the board belongs to. A first board, a table, lists the choices with
  the recommendation for each.
- `lead`, `look`: what the board is for and what to look at, in plain text. Gains, costs and what breaks stand
  here, on the board, not only in the conversation. Every proposed variant states: the flow in steps, how it is
  done by keyboard and by touch, the text equivalent of what it shows by colour or picture, its cost and its risk.

## Drawing a proposal: `CHANGES`

A change is a function `(document, { version, lang, theme, width })` that rewrites the replayed page into the
proposal.

- Build new parts from nodes and text (`createElement`, `textContent`); never set markup from a string.
- Give a new part the classes of a part the app already draws that way, by cloning such a part and refilling it. A
  proposal then stands in the app's tokens and components. A look of the board's own is a new component, which is
  the operator's decision and is asked as such.
- Layout of a proposal may be set in the change (a `style` on a node it built or moved, a different order per
  `width`), with the app's spacing and size tokens only (`var(--…)`), never a colour or a size of the board's own.
  The app's rules for a narrow screen (larger targets among them) follow the width of the screen shown.
- An icon comes from a part of the captured page that draws it; one no captured page draws needs a capture of a
  row that does.
- Texts in both languages, from the app's message packs (`pm-api/src/main/resources/messages/`) where the text
  exists, and marked as new where it does not.
- Figures from the scenario the capture came from. A figure the runtime does not serve today is marked on the board
  (`look`: "not served today: …").
- Before any bar, tree or table of figures, load `dataviz`.

## Terminal boards

A terminal screen is a grid of characters, so its board is one too. Capture today's screens with
`../ui-audit/scripts/cli/sets.mjs` and `capture.sh`, draw them with `cli/render.mjs` (dark and light palette), and
write a proposed screen as the same grid: text and attributes at 80x24 and 120x40, in the client's own glyphs and
its sixteen colours, held against the width of every line. Copy the pictures into the round's folder and
show them as a board with `pictures: [{ title, file }]`, today next to proposed; a proposed grid is drawn to a
picture with the same `cli/grid.js` the audit draws with, so both are in one hand. The client is never started by hand.

## Checking a round before it is shown

`check.mjs` fails on: an id taken twice, a screen without its capture, a proposed version without a change, more
than ten choices, a page error, a file loaded from outside the folder, an empty screen, a screen whose drawn background does not fit the
theme asked for, a picture that is not in the folder. `--axe` adds
the contrast rule on every screen. Then look at each board yourself, in both themes and both widths, as the operator
will (`look.mjs "$OUT/round-1"` writes a picture of every board to `$OUT/looks/`; read them): a check that passes says nothing about a proposal that is ugly or wrong.

## Rounds are kept

A round that was shown (the operator was given its address) is never changed. `new-board.mjs "$OUT"` makes the next one as a copy to work on.
`$OUT/decisions.md` says for each round what was asked and what the operator answered.
