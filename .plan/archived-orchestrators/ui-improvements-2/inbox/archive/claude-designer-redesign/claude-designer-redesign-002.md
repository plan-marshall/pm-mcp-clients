envelope_version=1
sender_type=plan
sender_id=claude-designer-redesign
epic=ui-improvements-2
kind=finding
created=2026-12-13T20:53:53Z

# Finding cluster DR-2: Ways in, the left panel and the head of the process designer

Source: PLAN-12, `doc/claude_review/ux/designer-redesign-2026-12.adoc` (walked at `9635b8dd`), sections "The Agreed Design"
(`#agreed-layout`, `#agreed-panel`, `#agreed-new`). Decided by the operator on 2026-12-13 (OP-5, OP-7a; the route's `unit` and
`level` named in `process-designer.adoc:45` already).

**Findings:** DE-04 (major, leads), DE-12 (major), DE-15, DE-16, DE-19, DE-20, DE-25, DE-26, DE-27, DE-28 (minor).

**What a person sees.** Two of the three ways in are missing (a project's _Process_ section, the machine settings' list of
units) and the third is one head link on the plan; the address cannot name a unit or a level. The units are one flat list
without groups or level rows; the head names a level as a scope and not the open unit's level. _Insert_ appends a block at the
end of the text. The palette's search never closes a group; link relations are titled "parameters"; the palette costs 25 Tab
stops. Nine frontmatter fields push the structure out of the first screen; they carry no finding marks. Two unnamed
`complementary` landmarks.

**The agreed design.** The workspace measured on itself: at least `64rem` three columns (panel `17rem`, text
`minmax(20rem, 1fr)`, flow pane `26.25rem`); `45rem`–`64rem` the panel becomes a drawer opened from the text pane's head (light
dismiss); below `45rem` text and flow as two tabs. One left panel with three tabs _Units_ / _Building blocks_ / _About_. Units
grouped (phases and project-owned, axis variants, recipes, compiled only), one line each with `unitIconId`, the level in force
below, the acts in the `RowMenu` (_Open_, _Start from a copy_, _Read_, _Remove…_), the open unit with `aria-current`, ground and
a 3 px brand bar; _A new recipe_ at the top of the recipes. Blocks: _Insert_ at the cursor, the search closes the groups without
a match, `link_relation` keyed correctly, one Tab stop per list with arrow keys. About: the frontmatter with finding marks, one
row per entry and exit with its description. The head: the open unit and the level it came from; the scope select names
_this machine's projects_. Each pane a named region. The route `/designer?project=&unit=&level=` and the three ways in.

**Proposed deliverables (one plan, six deliverables).**
1. The route and the three ways in — Done when: a `routes` test asserts `unit` and `level`; a `ProjectExplorerView` test finds
   the _Process_ section with _Open in the designer_, a `SettingsView` test the list _Workflow units of this machine_, a
   `NodeNarrative`/`PlanView` test a node's _Open in the designer_ opening its unit at its level (DE-04) (test-first).
2. The left panel and the drawer — Done when: a `ProcessDesigner` test asserts the three tabs, the drawer below `64rem` closing on
   Escape and on focus leaving, the frontmatter no longer above the structure (DE-20), and one name per region (DE-28)
   (test-first).
3. The units tab and the head — Done when: a `ProcessDesigner` test asserts the groups, one line per unit with the mapped icon
   (DE-26), the acts in a `RowMenu`, the selected row's `aria-current`, the level rows (DE-15) and the head's level and scope words
   (DE-27) (test-first).
4. The building blocks — Done when: a `ProcessDesigner` test asserts _Insert_ at the cursor's position, not `toContain` (DE-12);
   a `BlockPalette` test asserts the closed groups and the `link_relation` label (DE-16) and one Tab stop with arrow keys
   (DE-19) (test-first).
5. The about tab — Done when: a `ProcessDesigner` test asserts a field's finding mark and one row per entry and exit with its
   description (DE-25) (test-first).
6. The design and a rendered check — Done when: `process-designer.adoc` `#what`, `#entry`, `#layout`, `#frontmatter`, `#blocks`
   carry the agreed rules and a browser check at 1440/1024/390, `en`/`de`, light/dark is in the landing report (none).

**Expected surface** (swept against the tree at `9635b8dd`):
- `pm-web-app/src/lib/routes.ts`
- `pm-web-app/src/lib/views/ProcessDesigner.svelte`, `pm-web-app/src/lib/views/ProcessDesigner.test.ts`
- `pm-web-app/src/lib/components/BlockPalette.svelte`, `pm-web-app/src/lib/components/BlockPalette.test.ts`
- `pm-web-app/src/lib/views/SettingsView.svelte`, `pm-web-app/src/lib/views/SettingsView.test.ts`
- `pm-web-app/src/lib/views/ProjectExplorerView.svelte`, `pm-web-app/src/lib/views/ProjectExplorerView.test.ts`
- `pm-web-app/src/lib/views/PlanView.svelte`, `pm-web-app/src/lib/components/NodeNarrative.svelte`
- `pm-api/src/main/resources/messages/designer.en.properties`, `pm-api/src/main/resources/messages/designer.de.properties`
- `doc/design/web-app/process-designer.adoc`, `doc/design/web-app/process-designer-texts.adoc`
- `pm-web-e2e/tests/designer.spec.js`

**Order with staged plans.** After PLAN-9 (its D4 carries VA-20: one line per unit, the acts as buttons; DR-2's units tab builds
on it and moves the acts into the `RowMenu`) and after PLAN-5 (D4 lists the designer's units and palette), or those plans leave
the designer alone. Shares `ProcessDesigner.svelte` with DR-1 and DR-3: run one at a time. A new route parameter is named in the
design already; no new component beyond `Tabs` and `RowMenu`.

**Evidence** (`.plan/temp/designer-review/shots/`): `W-W01-1440-en-light.png`, `W-W02-1440-en-light.png`,
`W-W03-1440-en-light.png`, `W-W05-1440-en-light.png`, `W-W05-1024-en-light.png`, `W-W11-1440-en-light.png`,
`walk-results.json` (axe `landmark-unique`).
