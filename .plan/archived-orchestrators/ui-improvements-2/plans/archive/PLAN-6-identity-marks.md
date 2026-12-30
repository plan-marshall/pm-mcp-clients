# PLAN-6: Projects and epics get a mark of their own: the style guides state the scheme and the two marks are components

epic: ui-improvements-2
workstream: WS-03

> Staged plan spec, one shippable unit. Staged 2026-12-13 on the operator's word ("create a plan … add task for schema changes at core as well
> (pull, inbox of pm-mcp-core-closure, land). Add as well a task for updating the style guides"), after two rounds of design boards the operator
> decided the same day. This spec is SELF-SUFFICIENT: every rule of the agreed scheme is written out below (§ The Agreed Scheme). The boards are a
> visual reference only; they are local files of the operator's machine, git-ignored, never committed and never published:
> `/Users/oliver/git/pm-mcp-clients/.plan/temp/1_plans_epics/boards/final-board.png` (the final board, with `boards.html` beside it as its
> source) and the two rounds before it under `archive/round-1/` and `archive/round-2/`. **The boards and `tones.mjs` are decoration only and may be unreachable on the machine that runs this plan: the tables of § The Agreed Scheme below (the ten identity colours, the six tones with their stated contrast minima, the glyph names) are the SOLE authority.** **It adds no dependency.** Three deliverables: the style
> guides, the two mark components with their tokens and the glyph set, and a browser check of the components page. The mark on the wire, in the mock
> and in the terminal, the places where projects and epics are named, and the operator's choice of the mark are PLAN-28, which follows this plan
> and on core's answer to the request filed by the orchestrator.
> Fifth grill run (2026-12-15): the lane stops after Deliverable 3 and shows the components-page captures, the operator releases the merge once (an explicit exception to "the run merges its own pull request"); Deliverable 1 marks the `#kind-mark` replacement "planned, built by PLAN-28"; this plan delivers the favicon DRAWING only, PLAN-28 wires it into the per-route tab icon; the six epic tones are literal hex tokens with a written derivation rule that the Deliverable 2 test checks; `components-identity.adoc` states the _Letters_ rule (present, never empty) as the components' contract. PLAN-6 stays admitted: it needs no proposal wire.
> Sixth pass (2026-12-15): the Letters contract is named by name, not by item number; the serial-chain prose says PLAN-11 also runs after PLAN-13.

## Objective

Today nothing tells two projects or two epics apart at a glance: every project row carries the same olive `kind-project` icon, every epic the
same magenta layers icon (`components-tags.adoc#kind-mark`), and the operator has to read the id. The operator rated quick identification
"a most critical feature". Give every project a **mark**, a tile with two letters (or a glyph the operator picked) in one of ten identity
colours, and every epic a **stacked tile** whose back tile is its project's colour. This plan states that scheme in the style guides, where each
aspect of it belongs, and builds the two marks as components of `pm-web-app` with their colour tokens and the set of 24 glyphs, shown on the
components page. PLAN-28 puts them in the app and in the terminal.

## The Agreed Scheme

Decided by the operator on 2026-12-13 (round 1: letters always, glyph only by choice, stacked tiles for epics; round 2: the epic colour defaults
to a tone of the project's colour and may be changed at setup; the six open points of round 2 "all as proposed").

1. **Project mark.** A tile in the project's identity colour with two letters, or with a glyph the operator picked instead of them.
2. **Epic mark.** A stacked tile: the front tile in a tone of the project's colour by default, or in any identity colour the operator chose when
   starting the epic (or later in _Epic settings…_, the dialog PLAN-16 builds); the tile behind is always the project's colour. The stack says *epic* and *whose*.
3. **Letters.** Always present; never empty. Proposed, editable, and unique among the **active** projects of the machine; an epic's among the
   active epics of its project. A pair of an archived project or an ended epic is free again. Derivation of the proposal: split the id into
   words; drop the leading words it shares with other active projects; one word left: its first letter and its next consonant; two or more:
   their initials; none left: the initials of the whole id. An epic's from its title the same way. When the proposal is taken: the next
   consonant, then the next letter, then a letter and a digit. Clearing the field restores the proposal; a taken pair is refused with the
   free alternatives (`pm-mcp-core uses CR. Free pairs: CI, CN, C2.`). Examples: `pm-mcp-clients` CL, `pm-mcp-core` CR, `plan-marshall` PM,
   `plan-marshall-documentation` DC, `plan-marshall-mcp` MC, `cui-parent` CP; a second `pm-mcp-cli` while CL is active: CI.
4. **Glyph.** Only by explicit choice, in a *Mark* field of two tabs, *Letters* (the default; nothing ever proposes a glyph) and *Glyph* (a grid
   of the glyphs). A chosen glyph replaces the letters in the tile everywhere; the letters stay the mark's name: the tooltip, the accessible
   name, the terminal and search. Two projects may pick the same glyph; only the letters must be unique. The set: 24 glyphs drawn for the app on
   the icon contract (24 grid, 1.5 stroke, `currentColor`, original line art); shapes that already mean something in the app are left out
   (flag, gear, lock, clock, cube, layers, play, bell, clipboard, star). The board's set (feather, wave, mountain, flame, drop, key, compass,
   anchor, cup, moon, cloud, rocket, bridge, leaf, gem, tree, fish, sprout, bolt, spark, planet, and three more) is the reference. The three further names, **added in the fourth grill-run on the plans, 2026-12-15** so the operator can swap them (they fit the list's style and are none of the excluded shapes): `shell`, `lantern`, `kite`. The 24 names are therefore feather, wave, mountain, flame, drop, key, compass, anchor, cup, moon, cloud, rocket, bridge, leaf, gem, tree, fish, sprout, bolt, spark, planet, shell, lantern, kite.
5. **Colours.** Ten identity colours for projects, one hue in both themes: a dark fill with white letters in the light theme, a light fill with
   ink letters (`#0e1116`) in the dark theme; letters on every fill at least 4.71:1. Proposed: the least-used colour among active projects;
   from the eleventh project the colours repeat and the letters carry it.

   | Hue | Light OKLCH | Light | Dark OKLCH | Dark |
   |---|---|---|---|---|
   | indigo | 0.47 0.13 270 | `#3f53a3` | 0.72 0.12 270 | `#87a0f0` |
   | ocean | 0.50 0.11 235 | `#006c98` | 0.72 0.11 235 | `#57afe0` |
   | lagoon | 0.52 0.09 195 | `#007979` | 0.74 0.10 195 | `#50bfbe` |
   | pine | 0.50 0.10 165 | `#117555` | 0.72 0.11 165 | `#58ba93` |
   | moss | 0.53 0.11 135 | `#4f7a34` | 0.75 0.12 135 | `#8cbf70` |
   | ochre | 0.56 0.11 85 | `#926e10` | 0.78 0.12 85 | `#dbb155` |
   | rust | 0.52 0.14 45 | `#a84811` | 0.72 0.13 45 | `#e7885d` |
   | brick | 0.48 0.15 20 | `#a12e39` | 0.70 0.14 20 | `#e8777a` |
   | plum | 0.46 0.13 325 | `#7b3a7f` | 0.70 0.13 325 | `#c781cb` |
   | slate | 0.48 0.03 250 | `#515f6e` | 0.72 0.03 250 | `#97a7b7` |

6. **Epic tones.** Six tones of the project's hue (its chroma and hue, these OKLCH lightnesses), in the order they are proposed — the first tone no
   active epic of the project uses: light theme 0.38, 0.74, 0.30, 0.68, 0.44, 0.82; dark theme 0.86, 0.48, 0.93, 0.42, 0.80, 0.66. White letters
   below 0.6, ink letters above; no tone sits in the 0.5–0.64 band where neither reads. Letters on every tone of all ten hues at least 5.66:1
   (measured on the board, `tones.mjs`). From the seventh active epic of a project the tones repeat; the letters carry it, or the operator picks a
   colour. Accepted cost: the three dark tones sit close and lean on their letters.
7. **The colour rule.** An identity colour fills a tile and nothing else: never a dot, an edge, a word or a ground. Ten hues cannot keep a safe
   distance from the state colours (ΔE00 4 to 13 from the nearest), so the form keeps the registers apart: state is a dot and a word, reason a
   tinted box starting with `!`, kind a line icon and a word, identity a filled tile with letters or a glyph. Forced colours and print draw the
   tile in outline and the stack with its second edge.
8. **Place.** The project mark replaces the project kind icon in rows of projects; the word *project* stays where kinds are mixed (search,
   reports). The epic mark likewise for epics. The mark stands first in every row where projects mix (What waits, Decisions, find, reports), and in
   the breadcrumb, the head of a project's and an epic's view, the favourites, and the browser tab.
9. **Sizes.** 20 px is the smallest tile; the favicon alone is drawn for 16 px, both letters bold.
10. **Terminal.** The letters in brackets, `[CL]` and `[RH]`; colour optional, never needed to tell two apart.
11. **Kept by the runtime**, with the project and the epic, so the terminal and every browser show the same mark and uniqueness is checked in one
    place. That is a store-schema change of `pm-mcp-core`, asked by the orchestrator and built to its answer in PLAN-28. **Machine-local** (the
    operator, 2026-12-14): the mark belongs to this machine's records — the project's enrolment record and the epic's machine-side record — not to
    the committed project configuration or the epic ledger, because uniqueness is among this machine's active projects and the colour is the
    operator's choice, not the team's.

## Deliverables

1. **The style guides state the scheme**
   - What: read what the guides hold first, then move each aspect of § The Agreed Scheme to where its subject already lives, and link instead of
     restating. What is there (read at `29d2a8dae`): the kind marks and their three tints (`doc/design/web-app/components-tags.adoc` `#kind-mark`
     :153, `#kind-tints` :212, `#tag-colour` :316), the semantic colour tokens and "one colour has one meaning" (`doc/design/web-app/README.adoc`
     :345, :390, :396), the token table of the theme audit (`doc/design/web-app/theme-readability.adoc` :59), the icon contract
     (`workflow-visual-language.adoc`), the project onboarding's ② Identity (`doc/design/shared/project-onboarding.adoc`, the line
     `project.identity`), the epic's ② Ready (`doc/design/shared/starting-work.adoc` :28), and the terminal's projects and overview
     (`doc/design/terminal-client/15-overview.adoc`, `17-projects.adoc`). Expected result: one new design document
     `doc/design/web-app/components-identity.adoc` (the marks, letters, glyph, colours, tones, sizes, forced colours — the components' contract; it states **the _Letters_ rule of § The Agreed Scheme as the components' contract: a mark's letters are always present and never empty**, a component given none draws a refusal in development and never an empty tile; the uniqueness fields are PLAN-28's — and the derivation rule of the tone tokens, see Deliverable 2),
     the identity register added to `#tag-colour` and to the colour section of `README.adoc` as a fourth register beside state, reason and kind, the
     project and epic kind icons' rows of `#kind-mark` changed to "the mark replaces it in rows of projects/epics" **and marked "planned, built by PLAN-28"** (the components exist after this plan, the views still draw the kind icons until PLAN-28 places the marks; the guide says so and never claims the replacement as done), the ten identity and six tone
     tokens in `theme-readability.adoc`'s table, and `[CL]`/`[RH]` in the terminal documents. **Visual scheme only (the operator, 2026-12-15):** the guides state the tile, the letters or the glyph, the ten identity colours, the six epic tones, the glyph set and the placement (§ The Agreed Scheme items 1, 2, 4 to 10); they do NOT write the uniqueness rule (letters unique among the active projects of the machine), the proposal's derivation as a rule of the fields, or the machine-local rule (items 3 and 11) into `doc/design/shared/project-onboarding.adoc`, `starting-work.adoc` or `starting-work-texts.adoc`: those documents, the fields of ② Identity and ② Ready and their texts belong to PLAN-28, which owns them. **The board:** the guides draw their figures as SVG in
     `doc/resources/diagrams/` (e.g. `web-component-kind-mark.svg`), not as raster; so the board itself is not committed (it may be unreachable; the scheme's tables are the authority), and the figures the
     guide needs (the two marks at 20/24/32/48 px in light and dark; the palette with the tones) are redrawn as SVG following
     `pm-documents:ref-svg-diagrams`, with the board as the visual reference. If the read shows a guide already carries raster figures of this
     kind, say so in the landing report and choose by that convention instead.
   - Persona: plan-marshall:persona-documenter
   - Skills: pm-documents:ref-asciidoc, pm-documents:ref-svg-diagrams, pm-documents:ref-documentation
   - Done when: `asciidoc validate` and `asciidoc verify-links` over `doc/design` report no new finding against the base; `git grep -n
     "kind-project" -- doc/design` shows no sentence that still says the project kind icon stands first in a row of projects; the `doc-review`
     project skill passes on the changed documents (evidence order: `none`).
2. **The two marks are components, with their tokens and the glyph set**
   - What: in `pm-web-app`: the tokens `--color-id-<hue>` (ten, both themes) and the six epic tones as **literal hex tokens** `--color-id-<hue>-tone-<1..6>` (ten hues, six tones, both themes; the first tone is the proposed first) with their letter colours in
     `src/styles/tokens.css` (the operator, 2026-12-15: a hex literal, never a computed `oklch()`; so the forced-colours and print rules and the contrast test read one value). **Derivation rule, written into `components-identity.adoc` and checked by the test:** a tone is the OKLCH colour with the tone's lightness of § The Agreed Scheme item 6 and the hue's chroma and hue of the same theme (the `C` and `H` of the theme's column of the identity table); when it falls outside sRGB, reduce the chroma at fixed lightness and fixed hue (bisection) until it is inside, convert to sRGB with the standard OKLab matrices, round each channel to 8 bits and write the hex; `ProjectMark.svelte` and `EpicMark.svelte` in `src/lib/components/` (a mark with no letters is refused, the _Letters_ rule; props: the mark, the size 20/24/32/48, the
     project's mark for an epic; the stack drawn so it survives forced colours, the letters the accessible name, a glyph from the set in place of
     the letters when chosen); the 24 glyphs in `src/lib/icons/identity/` on the icon contract; a 16 px favicon drawing (both letters bold), **delivered as the drawing only, a file beside `brand-mark.svg` — wiring it into the per-route tab icon (`favicon.ts`, `app.html`) is PLAN-28's, not this plan's**. Both
     on the components page (`src/routes/dev/components/+page.svelte`). The theme-readability audit (`pm-web-e2e`, `npm run test:theme`) covers
     every fill and tone in both themes.
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css, pm-dev-frontend:jest-testing
   - Done when: a unit test computes the letter contrast of every identity fill and every tone of all ten hues in both themes from the tokens (not from `tones.mjs` or the boards, which may be unreachable) against the figures of the spec's tables, and
     asserts at least 4.71:1 for the letters on each of the ten identity fills (the figure of § The Agreed Scheme item 5) and at least 5.66:1 for the
     letters on every tone of all ten hues (the figure of item 6), and fails when a token is changed to a value below its figure; the same test recomputes every tone hex from the derivation rule above (lightness of the tone, the hue's chroma and hue, chroma reduced at fixed lightness and hue until in gamut) and fails when a literal hex differs from its derivation by more than one 8-bit step in any channel; a test asserts that a mark given no letters is refused; a unit test asserts each mark's accessible name is its letters
     with a glyph shown and without; a test asserts the set holds exactly the 24 names of § The Agreed Scheme item 4 and no glyph of the set is one of the excluded shapes (flag, gear, lock, clock, cube, layers, play, bell, clipboard, star) by name (evidence order: `test-first`).
3. **Browser check**
   - What: the components page with both marks at 20, 24, 32 and 48 px, the ten identity fills and the six tones of each hue, a glyph mark and a
     letters mark, in light and dark and in forced colours, at 1440 and 390 px; the 16 px favicon drawing next to its letters; the `test:theme` run for
     the fills and tones.
   - Persona: plan-marshall:persona-integration-tester
   - Skills: pm-dev-frontend:javascript
   - Done when: the landing report names each state checked and what was seen, with one light and one dark capture of the components page (evidence
     order: `none`); **the lane then stops, shows the captures of the components page to the operator and does not merge until the operator releases the merge** (once; Standing Constraints).
4. An open row menu is never covered by the rows after it
   - Skills: pm-dev-frontend:css, pm-dev-frontend:javascript, pm-dev-frontend:jest-testing
   - Persona: plan-marshall:persona-implementer

Done when: (Provenance: folded in 2026-12-18 from the landing analysis of PLAN-10, PR #882 merged as aed67021, finding L3-1 (major, by reading, the render not observed) of landings/PLAN-10.md; read by the orchestrator's leaf and re-read by the orchestrator at that merge: RowLink.svelte .row-link has position relative and container-type inline-size (line 82; the base at aed67021^1 had position relative only), which applies layout containment and makes every row its own stacking context; the row menu of ActMenu.svelte is position absolute with z-index var(--layer-menu) below its trigger, so it stacks inside its own row and a later row paints over it; the only lift rule of RowLink is :has(a:focus-visible); the lane's Playwright cases measure the menu trigger's right edge and never open a menu of a row that is not the last; re-read again at this plan's head before anything is built, a point that no longer holds is recorded, not built.) The open menu of any row of a list stands above the rows that follow it: the stacking row is lifted while its menu is open, or containment is not put on the stacking box (one is chosen and stated in the landing report). A Playwright case at 1024 and 1440 px in en opens the menu of the first row of a list of at least three rows, and asserts with elementFromPoint at the centre of each menu entry that the element hit is inside the menu, and that a click on the entry fires its act; it fails when the container-type rule is back without the lift (evidence order: mutation-after, one removal run). A RowLink test reads the lift or the containment rule from the component's style through stylesheetOf. The landing report names the test that went red and the removal that did it.

## Standing Constraints

- **Svelte standards (the operator, 2026-11-29).** Before the first change to a `.svelte` file or a Svelte module, load the skill `svelte-core-bestpractices` and apply it beside `pm-dev-frontend`. It is a global skill without a bundle, deliberately NOT on the `Skills:` lines (the lane would stop with `named_skill_not_found`). A harness that cannot load it is a blocker reported to the operator. Where it and this repository disagree, the repository wins. The landing report states `skills added: svelte-core-bestpractices, modern-web-guidance, reason: operator standing rule 2026-11-29`.
- **Modern Web Guidance (the operator, 2026-11-29).** Before the first change to HTML, CSS or client-side code of `pm-web-app`, also load the global skill `modern-web-guidance` (`pm-web-app/doc/developer/modern-web-guidance.adoc`); use only its `search` and `retrieve`, with `DISABLE_TELEMETRY=1`; never `legacy-scan`, `set-allow-volatile-features` or `set-allow-origin-trials`, never commit a `.mwgrc`. Adapt a guide to Svelte, never paste it, never let it add a dependency. Name the guides applied in the landing report.
- **The scheme is decided.** § The Agreed Scheme is the operator's decision of 2026-12-13; it is not reopened at outline. A conflict with the design documents is reported to the operator, not resolved by changing the scheme.
- **Nothing leaves the machine but the pull requests.** The boards under `.plan/temp/1_plans_epics/` are never committed, uploaded or published (the operator, 2026-12-13); the plan's own pull requests in `pm-mcp-clients` are the only things this plan pushes.
- Order: Deliverable 1 first (the guides before the code, `traced-implementation`), then 2 and 3.
- Build and test through Maven only: the module builds, `PM_MOCK_WEB_PORT=20060 PM_WEB_PORT=20061 ./mvnw -pl pm-web-e2e verify -Pe2e -am`, the theme audit `npm run test:theme` in `pm-web-e2e`, the full `./mvnw verify` and `./mvnw verify -Ppre-commit` at the head. Ports: mock web `20060`, app `20061` (`AGENTS.md`: `20000 + 10 × NN`; the operator, 2026-12-14: no two plans share a pair).
- **No new dependency or plugin.** Java 25, no generic `Exception`/`RuntimeException` caught or thrown in production code, JUnit 5 only, input test data from `Generators` with `@EnableGeneratorController`, contract values literal. No `{@html}` with model or engine text, no timer wait in a test. Pre-1.0: no shim, no deprecation cycle. Glyphs are original line art, never copied from an icon library.
- ZERO Sonar findings on the new code of the pull request; state `sonar_open_new_issues=N` in the landing message (`unknown` for a failed read, never `0`). No `NOSONAR`; a dismissal only on the operator's selection.
- The merge rule (`CLAUDE.md`, Git Workflow): the run merges its own pull request once every review thread has a reply and is resolved, every review-body item is answered, some head has had one CodeRabbit review, the build and Sonar are green. The pull request body states thread count, resolved count and review-body items from `ci pr comments`. Commits end with `Co-Authored-By: plan-marshall <noreply@cuioss.de>`; no generator footer. Above 100 files or 20 000 lines, split the pull request (Deliverable 1 and 2–3) so it gets a bot review. **Exception to the merge rule (the operator, 2026-12-15): the lane stops after Deliverable 3, shows the captures of the components page, and the operator releases the merge once; until then the lane does not merge, whatever the gates say. Split pull requests: the stop applies to the one that carries Deliverables 2 and 3. After the release the rule above holds again.**
- Write-set discipline: the main checkouts are never edited; work only in the session's own worktree and branch; core's ledger worktree is never touched by this plan. Other plans run at the same time: never stop or reuse a process this worktree did not start.

## Claim Labels

- OBSERVED: the project and epic kind icons stand first in every row and object head, tinted `--color-kind-project` and `--color-kind-epic` (`doc/design/web-app/components-tags.adoc:153-258`) — read at `29d2a8dae`
  - verdict: corroborated | checked_at: 3473c98fa931088f1e5ebaba5ec0379ea8184115 | by: ui-improvements-2/cleanup | rescoped: n/a | evidence: components-tags.adoc:153-258 (KindMark, kind tints, first in every row); commit 29d2a8dae exists
- OBSERVED: the project onboarding has ten steps, ② Identity (`project.identity`) proposing the id and the display name (`doc/design/shared/project-onboarding.adoc:17-29`); the epic's ② Ready (`start-epic.ready`) holds the title and id (`doc/design/shared/starting-work.adoc:28`) — read at `29d2a8dae`
  - verdict: corroborated | checked_at: 3473c98fa931088f1e5ebaba5ec0379ea8184115 | by: ui-improvements-2/cleanup | rescoped: n/a | evidence: project-onboarding.adoc:17-29 (ten steps, step 2 Identity) and starting-work.adoc:28 (step 2 Ready, title and id editable)

## Expected Surface

- OBSERVED: `doc/design/web-app/components-identity.adoc` (new)
- OBSERVED: `doc/design/web-app/components-tags.adoc`
- OBSERVED: `doc/design/web-app/README.adoc` [append]
- OBSERVED: `doc/design/web-app/theme-readability.adoc`
- OBSERVED: `doc/design/web-app/workflow-visual-language.adoc`
- OBSERVED: `doc/design/terminal-client/15-overview.adoc`
- OBSERVED: `doc/design/terminal-client/17-projects.adoc`
- OBSERVED: `doc/resources/diagrams/web-component-identity-marks.svg` (new)
- OBSERVED: `pm-web-app/src/styles/tokens.css`
- OBSERVED: `pm-web-app/src/lib/components/ProjectMark.svelte` (new)
- OBSERVED: `pm-web-app/src/lib/components/EpicMark.svelte` (new)
- OBSERVED: `pm-web-app/src/lib/icons/identity/` (new)
- OBSERVED: `pm-web-app/src/routes/dev/components/+page.svelte`
- OBSERVED: `pm-web-app/src/styles/tokens.test.ts` (the identity token and contrast test beside it; a new test file in `src/styles/` is the outline's choice)
- OBSERVED: `pm-web-app/src/lib/components/ProjectMark.test.ts` (new)
- OBSERVED: `pm-web-app/src/lib/components/EpicMark.test.ts` (new)
- OBSERVED: `pm-web-e2e/tests/theme-readability.spec.js` (the theme-readability audit covers every fill and tone, Deliverables 2 and 3)
- OBSERVED: `pm-web-app/static/` (the 16 px favicon drawing, a new file beside `brand-mark.svg`; the drawing only)
- Not on the surface (the operator, 2026-12-15): `pm-web-app/src/lib/favicon.ts`, `favicon.test.ts` and `pm-web-app/src/app.html` (the `<link rel="icon">` at `:6`): PLAN-28 wires the drawing into the per-route tab icon
- Not on the surface (the operator, 2026-12-15): `doc/design/shared/project-onboarding.adoc`, `starting-work.adoc` and `starting-work-texts.adoc`; PLAN-28 owns them.
- OBSERVED: `pm-web-app/src/lib/components/RowLink.svelte`
- OBSERVED: `pm-web-app/src/lib/components/RowLink.test.ts`
- OBSERVED: `pm-web-e2e/tests/work-list.spec.js`

## Dependencies and Sequencing

- Depends on: PLAN-5, PLAN-8, PLAN-9, PLAN-10
- PLAN-6 stays admitted whatever core answers: it needs no proposal wire (the operator, 2026-12-15); only PLAN-28 waits for core.
- Order (the operator, 2026-12-14, aligned 2026-12-15): the web plans run PLAN-4, 5 and 16 as the first wave, then 7, 8, 9, 10, 6, 11 serially (11 also after 13, which PLAN-11 declares): this plan runs after PLAN-5, PLAN-8, PLAN-9 and PLAN-10 and before PLAN-11. PLAN-28 waits for core's answer and for PLAN-6, PLAN-16, PLAN-8, PLAN-10 and PLAN-21. PLAN-3 is parked and outside the order.
- PLAN-28 follows this plan and needs it landed: it places the `ProjectMark` and `EpicMark` components and the tokens landed here, and carries the mark on the wire, in the mock and in the terminal, and the operator's choice of it. PLAN-16 (_Epic settings…_) is PLAN-28's prerequisite, not this plan's.
- Overlaps with (from the declared surfaces, after the split): PLAN-5 (`doc/design/web-app/README.adoc` [append] and `theme-readability.adoc`: documents only; whichever runs second re-reads the other's merge), PLAN-4 (`README.adoc`: the top-bar sentence against the colour section), PLAN-2 (`README.adoc` [append]: a link row against the identity register). No code file is shared; the view files PLAN-5 and PLAN-7 change are placed by PLAN-28.
- Adjacent to: PLAN-28, which carries the wire part and builds to core's answer to the request.

## Hand-Off Command

```text
/plan-marshall-runbook-lane plan=.plan/orchestrator/ui-improvements-2/plans/PLAN-6-identity-marks.md
```

## Write-Boundary

The plan implementing this spec touches only its own repository source and tests; it writes nothing in `pm-mcp-core`. It creates and edits NO file under this repository's `.plan/orchestrator/` other than its own `inbox/{sender}-{seq}`
message — the orchestrator owns every other ledger write — and reports its outcome through its PR and its inbox message. The inbox exception's
qualifiers and the sole sanctioned write mechanism are stated in `persona-plan-orchestrator/standards/orchestration-model.md` § Ledger
Write-Boundary.
