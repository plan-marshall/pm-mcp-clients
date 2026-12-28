# Web code: what the source of `pm-web-app` says

Read the source at the pin. No app is started, no picture is taken, and no finding says how a screen looks: "this
branch renders no message for an empty list" is a code finding, "the page looks empty" is not. What the code makes
you suspect about a screen goes into **For the other kind**, with the route and state to look at.

Read first, beside what `common.md` names: `pm-web-app/doc/developer/modern-web-guidance.adoc` and the index of
`doc/design/web-app/`.

## What is read

Production files: everything below `pm-web-app/src` that is not a test or its support (`*.test.*`, `*.spec.*`,
`src/test/`, `src/lib/test/`, `src/setupTests.ts`, fixtures that only tests import). Tests are opened only to
confirm a behaviour. Binary pictures are listed and counted apart, not read.

- `full`: every production file. Count them at the start (`find`), give each area its list, and state in the report
  the number read against the number that exist. A file a sub-agent did not open is `not read`, never `fine`.
- `normal`: the files changed since the pin of the last web code report
  (`git diff --name-only <its pin>..$COMMIT -- pm-web-app/src`) and what imports them, one level up. With no earlier
  web code report, say so and ask whether to run `full`.
- `scope=`: the named files or directories, and `changed` as in `normal`.

## Areas

One read-only sub-agent per area. Each loads the skills below, reads its files, and returns findings as text in the
form of `common.md`; the main run gives the ids and writes the files.

1. `lib/shell`, `lib/navigation`, `routes/**` without `routes/dev`, `lib/templates`
2. `lib/components` A to L, `lib/icons`
3. `lib/components` M to Z
4. `lib/views` without `onboarding`, `lib/chat`, `lib/voice`
5. `lib/views/onboarding`, `lib/forms`
6. `lib/stores`, `lib/api`, `lib/utils`, `lib/display`, `lib/actions`, `lib/start`, `lib/i18n`, `lib/*.ts`, `app.html`
7. Global CSS and tokens: `src/**/*.css` and the patterns that cross the `<style>` blocks of all components

Anything below `src` that is in no area (`lib/assets`, `lib/dev` and `routes/dev`, `src/styles/*.ts`, type
declarations) goes into the nearest one, and the report's Coverage says where. An area is a subject, not a size:
one reader takes about 8,000 lines at most, so a large area has several readers with disjoint files, and the
cross-cutting area 7 says what it counted by search and what it opened. Each reader gets: its files, the lenses in
their order, the finding form, the settled table, where the ledger is read, and that it loads the skill of a lens
when its files give that lens something to judge (and says which it loaded).

## Lenses, in this order

**Svelte is the centre.** Load `svelte-core-bestpractices` and judge every component and module by it: state that
is derived inside an effect, effects that should be handlers, props read once, `$state` against `$state.raw`, lists
without a key or keyed by index, a listener, timer or observer without its cleanup, `bind:` where a callback is
meant, snippets against the old slot syntax, attachments against `use:`.

**Then the platform.** Load `modern-web-guidance` for what a component rebuilds by hand that the platform has:
dialogs, popovers, menus, tabs, disclosure, form validation, Enter during composition, copy, date and number
formatting, storage, streams, focus handling. Use it as the skill says, with
`DISABLE_TELEMETRY=1` in front of every call and its search and retrieve only. Take from it the guide's id to cite
and the feature's Baseline status, held against the project's browser target. Below the target it needs a fallback or is a question, not a finding.

Run the old-pattern scan once (it fetches the scanner of `modern-web-guidance` with `npx`, a download; a run with
`scope=` judges only the matches inside its scope and says how many lay outside): `.claude/skills/ui-audit/scripts/legacy-scan.sh "$OUT/session.env"`. It copies the
source outside every git checkout, scans it and writes `$OUT/legacy-scan.json`. Hold every match against its
`keepWhen` and `dropWhen` and report matches, kept, dropped and how many files the scanner read.

**Then tokens and styles.** Load `pm-dev-frontend:css`, and `frontend-design:frontend-design` measured against the
design system of `doc/design/`, never for a new look: a value that bypasses a token, a design-system component
rebuilt beside the original, states styled differently for the same kind of control, an own page width, more than
one primary act on a screen.

**Then the text sinks and the script rules.** Load `pm-dev-frontend:javascript` and
`a11y-enforcer:a11y-enforcer`: `innerHTML`, `outerHTML`, `insertAdjacentHTML` or `{@html}` with text that is not a
literal of the source; a promise nobody awaits; `||` where `0` or an empty string is a value; a control without a
name; a role without its keys.

## Before a serious finding

For every candidate blocker or major: find the caller that renders it (a component nobody opens is dead code, which
is a minor finding of its own, not a defect a user meets); look whether the design acknowledges it (the lists of
"still drawn by hand" and "what goes" in `doc/design/web-app/`); and name the exact rule or criterion that fails,
with its number where it is a WCAG criterion.

## Settled for the web code

The ledger and the design are the authority; this list is the reminder of what an audit most often reopens by
mistake. A finding the decision already calls for is a defect against the decision, not a question.

| Subject | Decision |
|---|---|
| State | `svelte/store` stays the model of the app; no migration to rune classes, also where the Svelte skill recommends one. Costly deep reactivity is repaired with `$state.raw` and store slices. |
| Browser target | Baseline widely available; a newer feature needs a fallback |
| Dialogs | The native `<dialog>` behind the `Dialog` component; menus stay scripted until popover is widely available |
| Light dismiss | Panels close on an outside click or when focus leaves; dialogs on Escape and cancel only |
| Focus ring | A box-shadow ring with a transparent outline; `:focus-visible` on button-like controls |
| Layout | The viewport decides the frame; a part inside a column uses `@container` |
| Reduced motion | Every duration zero; the spinner stops and shows its label |
| Svelte 5 | Snippets, attachments and the old component syntax (`export let`, `$:`, `on:`, `<slot>`) are a planned migration, not a defect of each file |
| Rail tooltips | A hidden label is the control's name, not an advisory tooltip |
| Theme | The inline script sets `color-scheme` and accepts light and dark only; no `light-dark()` |
| Toast | Four seconds, paused while focus or pointer is inside |
| Forms | Submit disabled with its reason; `:user-invalid` for styling only |
| Durations and dates | Unit marks from the catalogue; a moment of an earlier year shows its year |
| Tooling | stylelint runs with `npm run lint`; no sanitizer; no hover cards |

## The old series

`UA-` is the series of the earlier web code audits. On the first `WC-` run every open `UA-` finding of the newest
such report is reconciled (`common.md`, _Baseline and old ids_) and named under `Old id`.
