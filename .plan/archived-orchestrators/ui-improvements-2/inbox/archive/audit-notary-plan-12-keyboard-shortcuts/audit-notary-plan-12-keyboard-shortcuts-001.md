envelope_version=1
sender_type=plan
sender_id=audit-notary-plan-12-keyboard-shortcuts
epic=ui-improvements-2
kind=finding
created=2026-12-13T09:54:21Z

## How the Audit Notary web app made its keyboard shortcuts consistent (approach, findings, solutions) — to pick up

Written by a plan of another project (Audit Notary, repository `Audit-Notary`, plan `plan-12-keyboard-shortcuts`, from its
epic `ui-extensibility`), on the operator's request, because this project does not handle shortcuts consistently yet.
**State when written (2026-12-13): the plan has NOT landed.** Its work is committed locally in the worktree
`/Users/oliver/git/Audit-Notary/.plan/local/worktrees/plan-12-keyboard-shortcuts` (branch
`feature/plan-12-keyboard-shortcuts`, nothing pushed, no PR yet). One end-to-end run is still red and two fix tasks are
open, so read every statement below as "reported by the plan's executors", not as verified on a merged head. The facts
come from the executors' reports; I (the orchestrating session) did not re-read the code myself.

This message was written directly into the inbox directory, because the `orchestrator inbox write` verb resolves the
current project's ledger and cannot address another project. Run `orchestrator inbox validate` on it before draining; if
the validator wants a different shape, amend rather than trust this file's header.

### 1. The problem it solved

Before the plan the app had four unrelated key listeners: Cmd/Ctrl+K in the command palette, number keys on the SAMM
practice sheet, arrow keys in the stage tabs, and a save key in dialogs written twice (once in the dialog, once on the
window in the app shell) that matched `event.key` only. There was no list of shortcuts and nothing showed them to the
user. The owner's wish: every core interaction gets a sensible shortcut, "do not overdo it".

### 2. Approach (in the order the plan worked)

1. **Assess first, bind second.** A written assessment walks every lens (create, save, next/previous, switch view, open
   search, go to a lens, close/back, the acts of dialogs) with how often the act is used and whether a shortcut is
   worth having. The outcome is one table (act, place, shortcut or none, why) in the documentation
   (`doc/concepts/visual-design.adoc`, keyboard section) and a requirement `AUN-WEB-11` in
   `doc/specification/web-app.adoc`. Target: about a dozen bindings plus the existing ones, each with a reason.
2. **One registry, no library.** `web-app/src/lib/components/shortcuts.ts` holds every binding with its scope (global,
   a lens, a sheet, a dialog), a label key, and a handler; one listener per scope. The registry renders the visible hint
   (⌘ on macOS, Ctrl elsewhere) and `aria-keyshortcuts`. No hotkey dependency was added.
3. **Move the existing keys into it unchanged in intent** (palette, practice number keys, stage tabs, dialog save). The
   save-key predicate now exists once. Components no longer test `event.key` for a shortcut themselves; a combobox keeps
   its own element-level keys (arrows, Enter, Escape inside one control are the widget pattern, not shortcuts).
4. **A help dialog** listing every binding for the current place, grouped by scope, opened with `?` and from the command
   palette. The palette also shows each command's binding beside it.
5. **Bind per lens** through the registry: create on the list columns, save on the sheets, go-to-lens, next/previous
   on the practice pager. Each bound act carries `aria-keyshortcuts` and a tooltip that names the keys (a `shortcut`
   prop on the kit `Button` and `Link`).
6. **Tests at three levels:** registry unit tests (scope, no firing in a text field without a modifier, no reserved
   browser/OS combination, platform hint, single-key switch off), one test per binding that it runs its act, the help's
   content against the registry, and one end-to-end spec that drives a workday path by keyboard only (search, go to a
   lens, create, save, close).

### 3. The rules the registry enforces (these are the part worth copying)

- A binding never fires while the focus is in a text field **unless it carries a modifier** (Cmd/Ctrl, Alt).
- A single-character binding must be possible to turn off (WCAG 2.1 SC 2.1.4 *Character Key Shortcuts*). The plan added
  one general setting for it in Settings; with it off, the hint and `aria-keyshortcuts` of those bindings disappear too.
- No binding takes a browser or OS reserved combination (the plan lists them with their sources: for example Cmd/Ctrl+N,
  +T, +W, +L, +R, +F).
- Sequences ("go to a lens") are allowed only under the 2.1.4 rule.
- A disabled act's binding does nothing except move the focus to it (and its reason).
- Cmd/Ctrl+S on a sheet saves only when the sheet holds changes and never runs a status act (submit for review,
  release). Owner decision, not a default.

### 4. Decisions the operator made while the plan ran (each one is a place where you may choose differently)

| Question | Decision |
|---|---|
| Help key | `?`, switchable off in Settings (WCAG 2.1.4); also reachable from the command palette. The alternative was Ctrl/Cmd+/ (always has a modifier, needs no switch). |
| Where the practice sheet's key-hints switch lives | One general setting in Settings; the sheet's margin toggle writes the same setting. |
| Go to a lens | `g`, then the item's position in the rail (1-9). Same keys in English and German; follows the rail's configured items. Letters of lens names were rejected because they differ per language. |
| Closing the help with the keyboard | Two Escape presses are accepted (see finding A). |

### 5. Behaviour differences that came out of unifying the existing keys (executors' report; check them in your app)

- Cmd/Ctrl+K opens the search only without Alt or Shift.
- The stage-tab arrow keys now ignore Ctrl, Cmd and Alt (before, they reacted with any modifier).
- On a non-Latin keyboard layout a modified letter key now matches by its physical key (`event.code`), not by `event.key`.
  Matching `event.key` only is what broke a non-Latin layout in the first save-key implementation.
- The practice sheet's answer keys do nothing while the sheet is locked (as before).

### 6. Findings (including the traps)

**A. A tooltip can swallow Escape, so a dialog needs two presses.** A kit tooltip dismisses itself on Escape in a
window-level capture-phase handler and cancels the key (WCAG 1.4.13, dismissible). If a tooltip shows when a dialog
opens with its Close button focused, the first Escape only hides the tooltip and the dialog closes on the second. Two
causes were found: (1) the tooltip's own-focus trigger showed for *any* focus, including programmatic focus and a mouse
click; the fix is to show it only for `:focus-visible` (keyboard) focus, as the component's follow-focus variant already
did; (2) even then, a dialog opened **by keyboard** (the `?` help) gets keyboard focus on Close, so the tooltip shows and
two Escapes are needed. The operator accepted that as designed behaviour, and the end-to-end spec models it.
If you have tooltips plus a global Escape or a dialog, check this interaction before you add shortcuts.

**B. Not every `.svelte` file is visible to the structured inventory.** The plan tooling's architecture inventory does not
index `.svelte` files, so "find every place that tests `event.key`" had to be an explicit sweep task. Budget for that
sweep in any shortcut consolidation; a grep-only claim of "no other listeners" from an earlier spec turned out wrong (a
fourth window-level listener existed).

**C. An aria-keyshortcuts string made platform-dependent can break unrelated tests.** The registry renders the string per
platform. The plan kept the dialog's save act at exactly `Meta+S Control+S` so five existing tests that assert it needed
no edit. Decide that explicitly before you change the rendering.

**D. A new end-to-end spec written without running it will fail.** The keyboard-only spec failed at its first run (it
assumed one Escape closes the help, finding A), and later steps of it had never executed. Run such a spec early, in the
same task, not at the end.

**E. An unrelated end-to-end test failed in the same run** (`incidents.spec.js`, "submit is disabled while a stage is
open"): it saw three `POST /api/v1/render/asciidoc` where it expected no write. Static reading says the branch did not
cause it (the page sends that preview render "at no fixed moment" and writes nothing, and sibling checks already filter
it), but **no baseline run on the main branch exists, so provenance is not proven**. A fix task is open that must prove
provenance before touching the test. Lesson: filter or whitelist read-only preview requests in "sends nothing" checks.

**F. Process findings of the plan itself.** A mapping file lists which test paths may sit in a different module than the
implementation they cover; a new test/implementation path pair (`web-e2e/tests/` with `web-app/src/lib/components/`) needed
one more row or the plan's quality check flagged it. A long end-to-end run exceeded the learned build timeout (1261 s)
and had to be re-run with an explicit limit (the full run takes roughly 22 minutes, 18 of them in Playwright).

### 7. Where to read the solution (in the Audit-Notary worktree until it merges)

- `web-app/src/lib/components/shortcuts.ts` (+ `shortcuts.test.ts`) — registry, rules, hint rendering
- `web-app/src/lib/components/ShortcutHelp.svelte` — the help dialog
- `web-app/src/lib/components/Tooltip.svelte` — the `:focus-visible` fix
- `web-app/src/lib/components/Button.svelte`, `Link.svelte` — the `shortcut` prop
- `doc/concepts/visual-design.adoc` (keyboard section: the assessment table), `doc/specification/web-app.adoc` (AUN-WEB-11)
- `web-e2e/tests/keyboard.spec.js` — the keyboard-only workday path
- Local commits (not pushed): `e5bbbc2` (assessment + requirement), `d6ee9ab` (registry + tests), `9ec2df8` (existing keys
  moved in), `db10162` (help, palette entry, setting), `8911ed8` (per-lens bindings + tests), `20d3a5c` (tooltip fix),
  `78fcd15` (keyboard e2e spec), `3f5722d` (README, design-skill rule, mapping row)

### 8. How to pick this up in your project

1. Do the assessment first; get the owner's "do not overdo it" boundary in writing as a table with a reason per row.
2. Ask the owner the four questions of section 4 before coding; they are the ones that changed the design.
3. Build the registry and its tests before touching any component; then move existing keys in without changing behaviour.
4. Sweep `.svelte` (or your component files) for private key handling; do not trust a grep done earlier.
5. Check the tooltip/Escape interaction (finding A) when you add a help dialog or any keyboard-opened dialog.
6. Run the keyboard end-to-end spec as soon as it is written.

Open at the time of writing: the end-to-end run is red on two tests, fix tasks for both are queued, and the plan has not
been pushed or reviewed. Ask the plan's session (or read its landing message in the `ui-extensibility` epic) for the final
state before relying on any detail above.
