envelope_version=1
sender_type=plan
sender_id=claude-ui-visual-assessment
epic=ui-improvements-2
kind=finding
created=2026-12-13T11:46:33Z

# Fold into PLAN-2 (web keyboard shortcuts)

Source: PLAN-1 visual assessment, `doc/claude_review/ux/visual-assessment-2026-12.adoc` § Question (c) (keyboard walk at
1024 px, `en`, dark, at `1d1e0295`).

**Findings:** VA-48, VA-49 (major), VA-50, VA-51 (minor). Owned by PLAN-2 and named there; the lens key is already
PLAN-2 D5 (go-to-lens) and is not repeated.

**What a person sees.**
- VA-48: `/` on Decisions opens the palette instead of focusing the filter. `CommandPalette.svelte:352` claims `/` in the
  capture phase, so `FilterInput.svelte:68` (`focusOnSlash`) never fires. Design: `navigation.adoc:250`,
  `view-density-and-filtering.adoc:62` ("On a view with a filter, `/` is the filter's and does not open find").
- VA-49: after a palette result is opened with Enter, the focus is on the body; the next Tab restarts at the rail.
  Design: `navigation.adoc:261` ("The focus never falls to the page").
- VA-50: no skip link; about fifteen Tab stops (rail, trail, search) before the content (WCAG 2.4.1).
- VA-51: the key table of `navigation.adoc:236-258` (`Ctrl+←/→`, `[`/`]`, `j`/`k`) is not built outside
  `TriagePage.svelte:490`; `j` and `]` do nothing on a list.

**Proposed folds into the spec.**
- D3 ("move the existing keys, behaviour unchanged"): `/` is moved *fixed*, not unchanged — the registry gives `/` to the
  filter where the view has one. Done when: a registry test asserts `/` focuses the filter on a view with a filter and
  opens the palette elsewhere (test-first).
- D1 (the keyboard table): start from the existing table of `navigation.adoc:236-258` and record for each of its rows
  `bound` or `amended`; add the skip link and the focus after a palette navigation as rows.
- D5 or D4: the focus after opening a palette result moves to the object's heading; a skip link is the first focusable
  element. Done when: a `CommandPalette` test asserts the focus target and `keyboard.spec.js` checks the skip link
  (test-first).

**Expected surface** (swept against the tree at `1d1e0295`):
- `pm-web-app/src/lib/shell/CommandPalette.svelte`
- `pm-web-app/src/lib/components/FilterInput.svelte`
- `pm-web-app/src/lib/templates/TriagePage.svelte`
- `pm-web-app/src/lib/shell/TopBar.svelte`
- `pm-web-app/src/lib/shell/NavRail.svelte`
- `doc/design/web-app/navigation.adoc`
- `pm-web-app/src/lib/components/shortcuts.ts` (new in PLAN-2 D2)

**Evidence:** `kb-decisions-slash__1024__en__dark.jpg`, `kb-after-palette-open__1024__en__dark.jpg`,
`kb-palette-open__1024__en__dark.jpg` (in `.plan/temp/ui-visual-assessment/` of the PLAN-1 worktree). What worked: focus
rings on every control, the act menu, the plan settings dialog and the chat return the focus on Escape.
