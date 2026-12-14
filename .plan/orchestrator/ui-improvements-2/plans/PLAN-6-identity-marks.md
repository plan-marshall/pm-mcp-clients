# PLAN-6: Projects and epics get a mark of their own: a tile for a project, a stacked tile for an epic

epic: ui-improvements-2
workstream: WS-03

> Staged plan spec, one shippable unit. Staged 2026-12-13 on the operator's word ("create a plan … add task for schema changes at core as well
> (pull, inbox of pm-mcp-core-closure, land). Add as well a task for updating the style guides"), after two rounds of design boards the operator
> decided the same day. This spec is SELF-SUFFICIENT: every rule of the agreed scheme is written out below (§ The Agreed Scheme). The boards are a
> visual reference only; they are local files of the operator's machine, git-ignored, never committed and never published:
> `/Users/oliver/git/pm-mcp-clients/.plan/temp/1_plans_epics/boards/final-board.png` (the final board, with `boards.html` beside it as its
> source) and the two rounds before it under `archive/round-1/` and `archive/round-2/`. **It adds no dependency.** Five deliverables. The request to core that was Deliverable 1 is filed by the orchestrator, not by this plan (the operator, 2026-12-14; see § The Request to Core).

## Objective

Today nothing tells two projects or two epics apart at a glance: every project row carries the same olive `kind-project` icon, every epic the
same magenta layers icon (`components-tags.adoc#kind-mark`), and the operator has to read the id. The operator rated quick identification
"a most critical feature". Give every project a **mark**, a tile with two letters (or a glyph the operator picked) in one of ten identity
colours, and every epic a **stacked tile** whose back tile is its project's colour. The runtime keeps the mark, so both clients and every
browser show the same one; the clients draw it wherever a project or an epic is named.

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
   anchor, cup, moon, cloud, rocket, bridge, leaf, gem, tree, fish, sprout, bolt, spark, planet, and three more) is the reference.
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
    place. That is a store-schema change of `pm-mcp-core` (§ The Request to Core). **Machine-local** (the operator, 2026-12-14): the mark belongs to
    this machine's records — the project's enrolment record and the epic's machine-side record — not to the committed project configuration or the
    epic ledger, because uniqueness is among this machine's active projects and the colour is the operator's choice, not the team's.

## The Request to Core

The mark lives in core's store schemas, which this repository does not own. The orchestrator of this epic files the request to core's epic
`pm-mcp-core-closure` through its inbox (sender `ui-improvements-orchestrator`, the next number after `-001`, expected `-002`), the way
`ui-improvements-orchestrator-001` asked the chat questions, and lands it through core's ledger. This plan does NOT write core's ledger and opens no
pull request in `pm-mcp-core`. The request carries: what the mark is (§ The Agreed Scheme, items 1 to 7 and 11, the palette as ten named hues — the hex
values are the clients' business); the fields asked for, on the project's record (`letters`, `colour` as a hue name, `glyph` as a glyph name or
absent) and on the epic's (`letters`, and `colour` as either `tone:<n>` of the project's hue or a hue name); that the runtime **proposes** the letters
and colour (items 3, 5 and 6) and **refuses** a pair in use with the free alternatives; where the values are set (the project onboarding's ② Identity
`project.identity`, the epic's ② Ready `start-epic.ready`, and a change in the project's and the epic's settings, with the event that announces the
change); the operator's decision that the fields are machine-local (item 11); and the questions for core to state in its plan: the act and refusal
names, and which plan of `pm-mcp-core-closure` takes it. What it does not ask: a glyph's drawing (the clients'), any colour value.

## Deliverables

1. **The style guides state the scheme**
   - What: read what the guides hold first, then move each aspect of § The Agreed Scheme to where its subject already lives, and link instead of
     restating. What is there (read at `29d2a8dae`): the kind marks and their three tints (`doc/design/web-app/components-tags.adoc` `#kind-mark`
     :153, `#kind-tints` :212, `#tag-colour` :316), the semantic colour tokens and "one colour has one meaning" (`doc/design/web-app/README.adoc`
     :345, :390, :396), the token table of the theme audit (`doc/design/web-app/theme-readability.adoc` :59), the icon contract
     (`workflow-visual-language.adoc`), the project onboarding's ② Identity (`doc/design/shared/project-onboarding.adoc`, the line
     `project.identity`), the epic's ② Ready (`doc/design/shared/starting-work.adoc` :28), and the terminal's projects and overview
     (`doc/design/terminal-client/15-overview.adoc`, `17-projects.adoc`). Expected result: one new design document
     `doc/design/web-app/components-identity.adoc` (the marks, letters, glyph, colours, tones, sizes, forced colours — the components' contract),
     the identity register added to `#tag-colour` and to the colour section of `README.adoc` as a fourth register beside state, reason and kind, the
     project and epic kind icons' rows of `#kind-mark` changed to "the mark replaces it in rows of projects/epics", the ten identity and six tone
     tokens in `theme-readability.adoc`'s table, the fields of ② Identity and ② Ready in the shared documents with their texts
     (`*-texts.adoc`), and `[CL]`/`[RH]` in the terminal documents. **The board:** the guides draw their figures as SVG in
     `doc/resources/diagrams/` (e.g. `web-component-kind-mark.svg`), not as raster; so the board itself is not committed, and the figures the
     guide needs (the two marks at 20/24/32/48 px in light and dark; the palette with the tones) are redrawn as SVG following
     `pm-documents:ref-svg-diagrams`, with the board as the visual reference. If the read shows a guide already carries raster figures of this
     kind, say so in the landing report and choose by that convention instead.
   - Persona: plan-marshall:persona-documenter
   - Skills: pm-documents:ref-asciidoc, pm-documents:ref-svg-diagrams, pm-documents:ref-documentation
   - Done when: `asciidoc validate` and `asciidoc verify-links` over `doc/design` report no new finding against the base; `git grep -n
     "kind-project" -- doc/design` shows no sentence that still says the project kind icon stands first in a row of projects; the `doc-review`
     project skill passes on the changed documents (evidence order: `none`).
2. **The two marks are components, with their tokens and the glyph set**
   - What: in `pm-web-app`: the tokens `--color-id-<hue>` (ten, both themes) and the tone lightnesses with their letter colours in
     `src/styles/tokens.css`; `ProjectMark.svelte` and `EpicMark.svelte` in `src/lib/components/` (props: the mark, the size 20/24/32/48, the
     project's mark for an epic; the stack drawn so it survives forced colours, the letters the accessible name, a glyph from the set in place of
     the letters when chosen); the 24 glyphs in `src/lib/icons/identity/` on the icon contract; a 16 px favicon drawing (both letters bold). Both
     on the components page (`src/routes/dev/components/+page.svelte`). The theme-readability audit (`pm-web-e2e`, `npm run test:theme`) covers
     every fill and tone in both themes.
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css, pm-dev-frontend:jest-testing
   - Done when: a unit test computes the letter contrast of every identity fill and every tone of all ten hues in both themes from the tokens and
     asserts at least 4.5:1, and fails when a token is changed to a value below it; a unit test asserts each mark's accessible name is its letters
     with a glyph shown and without; a test asserts no glyph of the set is one of the excluded shapes by name (evidence order: `test-first`).
3. **The mark on the wire, in the mock and in the terminal**
   - What: the mark as the client contract carries it — `pm-api` records of a project and an epic (`overview/ProjectSummary`,
     `overview/ProjectDetailResponse`, `overview/ActiveEpicSummary`, `control/EpicResource`, `process/ProcessProjectRef`, `process/ProcessEpicRef`,
     `project/BeingAddedProject`, and wherever else an id of a project or epic is sent for display — confirm with a grep at outline) gain the mark
     in the shape § The Request to Core asked for; `pm-mock-runtime` proposes letters and colours by the rule of § The Agreed Scheme, refuses a pair in use
     with the free alternatives, and accepts the values on `project.identity`, `start-epic.ready` and the settings change; the terminal client
     (`pm-operator`) prints `[CL]` before a project and `[RH]` before an epic in the overview, the projects listing and the epic lines.
     **Verify-first:** if core has answered the request (§ The Request to Core) by the outline (its plan names the fields), build to core's answer and say so; if not,
     build to the shape asked, mark the record fields in their Javadoc as "asked of core in `ui-improvements-orchestrator-002`" (the number the filing received; read it in core's inbox), and the landing
     report names the gap — the mock is then the only producer, and the real runtime sends no mark until core lands it. **Without a mark on the wire
     (the operator, 2026-12-14):** no client derives one — the rule is relative to the other active projects and colours, so a client-side mark
     would change when a project is added, and the rule would live in three places; the web draws the kind icon as today and the terminal prints
     no brackets. The mock alone implements the proposal and the refusal, standing in for core.
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
   - HYPOTHESIS (verify-at-outline, found by the orchestrator's check of the grilling): Deliverable 5 prefills the form "with the proposal" for a project or an epic that does not exist yet, but this deliverable names no wire field that carries a proposal before the record exists (`project/BeingAddedProject` is listed; `start/StartReadyResource` (`start-epic.ready`) is not). At the outline the plan reads where the proposal travels (a field of those two resources, or a read the form calls) and states it in the request answer of core's reply; if none exists the mock's proposal and the form's prefill have no wire to meet on, and that is reported to the operator, not invented.
   - Done when: the derivation rule is tested with the examples of § The Agreed Scheme item 3 (expected values literal) and generated ids
     (`Generators`); a mock test proves a taken pair is refused with alternatives and an archived project's pair is accepted; a terminal test
     pins `[CL]` in the overview line and no brackets for a project the wire sends without a mark (the web's kind-icon fallback is asserted in Deliverable 4, whose skills are the web's); `./mvnw verify -pl pm-api,pm-mock-runtime,pm-operator -am` passes (evidence order: `test-first`).
4. **The marks stand where projects and epics are named**
   - What: place `ProjectMark` and `EpicMark` by § The Agreed Scheme item 8: the project rows (`OverviewView`, `ProjectExplorerView`,
     `WorkListColumn`) and epic rows (`EpicView`, the epic lists) in place of the kind icon; first in the rows where projects mix (`InboxView`, the
     decisions, find, `ReportsView`); the breadcrumb (`Breadcrumb.svelte`, `navigation/chain.ts`), the object heads (`templates/ObjectPage.svelte`),
     the favourites, and the browser tab's icon on a project's or an epic's route. `KindMark` stays for every other kind, and for project and epic
     where kinds are mixed with their word.
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:jest-testing
   - Done when: unit tests per place assert the mark (letters as the accessible name) where § item 8 puts it and the kind word where kinds mix;
     a web test draws the kind icon, and no mark, for a project and an epic whose record carries none (the fallback of Deliverable 3);
     one e2e step drives the overview with three mock projects and asserts three distinct marks; the landing report lists the overview, an epic
     view and What waits checked at 1440, 1024 and 390 px, `en` and `de`, light and dark, with what was seen (evidence order: `test-first`).
5. **The operator chooses the mark**
   - What: the project onboarding's ② Identity (`ProjectOnboardingView.svelte`) and the epic's ② Ready (`StartView.svelte`, the step it maps
     at `:282`; `start-epic.ready` is its name in `StartReadyResource.java:28` and `starting-work.adoc:28`) gain three
     fields, each prefilled with the proposal: *Letters* (two characters, refused when taken with the free alternatives, cleared → the proposal
     again), *Mark* (tabs *Letters* | *Glyph*, opening on *Letters*; *Glyph* shows the grid of the set), *Colour* (a project: the ten colours, the
     proposal marked; an epic: first the six tones of the project's colour, then *Other colours*, and the line "The tile behind always takes the
     project's colour"); a preview at 20/24/32/48 px with the marks beside it. The same fields in the project's settings section (`ProjectExplorerView.svelte:1540`,
     `getProjectSettings`/`saveProjectSettings`) and in _Epic settings…_, the epic's dialog PLAN-16 builds (the operator, 2026-12-14: this plan
     adds the mark to it, no other settings place). All texts
     in the message catalogue (`pm-api/src/main/resources/messages/`, `en` and `de`).
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:jest-testing
   - Done when: unit tests cover the proposal shown, a taken pair refused with alternatives, the cleared field restored, the glyph replacing the
     letters in the preview, an epic's chosen colour keeping the project's back tile, and the mark's fields in the project's settings section and in _Epic settings…_
     applying a change; one e2e step adds a project and starts an epic on the
     mock with a changed colour and sees both marks in the overview; the landing report lists ② Identity and ② Ready checked at 1440 and 390 px,
     `en` and `de`, light and dark (evidence order: `test-first`).

## Standing Constraints

- **Svelte standards (the operator, 2026-11-29).** Before the first change to a `.svelte` file or a Svelte module, load the skill `svelte-core-bestpractices` and apply it beside `pm-dev-frontend`. It is a global skill without a bundle, deliberately NOT on the `Skills:` lines (the lane would stop with `named_skill_not_found`). A harness that cannot load it is a blocker reported to the operator. Where it and this repository disagree, the repository wins. The landing report states `skills added: svelte-core-bestpractices, modern-web-guidance, reason: operator standing rule 2026-11-29`.
- **Modern Web Guidance (the operator, 2026-11-29).** Before the first change to HTML, CSS or client-side code of `pm-web-app`, also load the global skill `modern-web-guidance` (`pm-web-app/doc/developer/modern-web-guidance.adoc`); use only its `search` and `retrieve`, with `DISABLE_TELEMETRY=1`; never `legacy-scan`, `set-allow-volatile-features` or `set-allow-origin-trials`, never commit a `.mwgrc`. Adapt a guide to Svelte, never paste it, never let it add a dependency. Name the guides applied in the landing report.
- **The scheme is decided.** § The Agreed Scheme is the operator's decision of 2026-12-13; it is not reopened at outline. A conflict with core's answer (§ The Request to Core) or with the design documents is reported to the operator, not resolved by changing the scheme.
- **Nothing leaves the machine but the pull requests.** The boards under `.plan/temp/1_plans_epics/` are never committed, uploaded or published (the operator, 2026-12-13); the plan's own pull requests in `pm-mcp-clients` are the only things this plan pushes (core's ledger pull request is the orchestrator's).
- Order: Deliverable 1 first (the guides before the code, `traced-implementation`), then 2 to 5. The request to core is filed by the orchestrator before this plan is emitted.
- Build and test through Maven only: the module builds, `PM_MOCK_WEB_PORT=20060 PM_WEB_PORT=20061 ./mvnw -pl pm-web-e2e verify -Pe2e -am`, the theme audit `npm run test:theme` in `pm-web-e2e`, the full `./mvnw verify` and `./mvnw verify -Ppre-commit` at the head. Ports: mock web `20060`, app `20061` (`AGENTS.md`: `20000 + 10 × NN`; the operator, 2026-12-14: no two plans share a pair).
- **No new dependency or plugin.** Java 25, no generic `Exception`/`RuntimeException` caught or thrown in production code, JUnit 5 only, input test data from `Generators` with `@EnableGeneratorController`, contract values literal. No `{@html}` with model or engine text, no timer wait in a test. Pre-1.0: no shim, no deprecation cycle. Glyphs are original line art, never copied from an icon library.
- ZERO Sonar findings on the new code of the pull request; state `sonar_open_new_issues=N` in the landing message (`unknown` for a failed read, never `0`). No `NOSONAR`; a dismissal only on the operator's selection.
- The merge rule (`CLAUDE.md`, Git Workflow): the run merges its own pull request once every review thread has a reply and is resolved, every review-body item is answered, some head has had one CodeRabbit review, the build and Sonar are green. The pull request body states thread count, resolved count and review-body items from `ci pr comments`. Commits end with `Co-Authored-By: plan-marshall <noreply@cuioss.de>`; no generator footer. Above 100 files or 20 000 lines, split the pull request (Deliverable 1 and 2–5) so it gets a bot review.
- Write-set discipline: the main checkouts are never edited; work only in the session's own worktree and branch; core's ledger worktree is never touched by this plan. Other plans run at the same time: never stop or reuse a process this worktree did not start.

## Claim Labels

- OBSERVED: the project and epic kind icons stand first in every row and object head, tinted `--color-kind-project` and `--color-kind-epic` (`doc/design/web-app/components-tags.adoc:153-258`) — read at `29d2a8dae`
- OBSERVED: the project onboarding has ten steps, ② Identity (`project.identity`) proposing the id and the display name (`doc/design/shared/project-onboarding.adoc:17-29`); the epic's ② Ready (`start-epic.ready`) holds the title and id (`doc/design/shared/starting-work.adoc:28`) — read at `29d2a8dae`
- OBSERVED: core's inbox takes orchestrator messages from this repository: `ui-improvements-orchestrator-001` landed through core's ledger as #874 and is archived at `.plan/orchestrator/pm-mcp-core-closure/inbox/archive/ui-improvements-orchestrator/` — read at core `d4220884`
- OBSERVED: core's store schemas are `doc/specification/store-schemas/` in `pm-mcp-core` (enrolment store `11-enrolment-store.adoc`, project configuration `07-project-configuration.adoc`, epic ledger `04-epic-and-change-ledger.adoc`) — listed at core `d4220884`
- HYPOTHESIS: the project and epic records named in Deliverable 3 are every place the wire names a project or an epic for display — confirm with `git grep -n "project_id\|epic_id" -- pm-api/src/main` (verify-at-outline)
- HYPOTHESIS: the browser tab's icon can be set per route without a dependency (a generated SVG data URL in `<link rel="icon">`) within the content security policy (`doc/specification/cli-and-security/03-web-app.adoc#web-app` in `plan-marshall-documentation`) — confirm at outline; if the policy forbids it, keep the app's icon and report
- Verify-first clause: before Deliverable 3, read core's `pm-mcp-core-closure` plans and inbox (live and archive) for the request of § The Request to Core and an answer to it.

## Expected Surface

- OBSERVED: `doc/design/web-app/components-identity.adoc` (new)
- OBSERVED: `doc/design/web-app/components-tags.adoc`
- OBSERVED: `doc/design/web-app/README.adoc` [append]
- OBSERVED: `doc/design/web-app/theme-readability.adoc`
- OBSERVED: `doc/design/web-app/workflow-visual-language.adoc`
- OBSERVED: `doc/design/shared/project-onboarding.adoc`
- OBSERVED: `doc/design/shared/starting-work.adoc`
- OBSERVED: `doc/design/terminal-client/15-overview.adoc`
- OBSERVED: `doc/design/terminal-client/17-projects.adoc`
- OBSERVED: `doc/resources/diagrams/web-component-identity-marks.svg` (new)
- OBSERVED: `pm-web-app/src/styles/tokens.css`
- OBSERVED: `pm-web-app/src/lib/components/ProjectMark.svelte` (new)
- OBSERVED: `pm-web-app/src/lib/components/EpicMark.svelte` (new)
- OBSERVED: `pm-web-app/src/lib/icons/identity/` (new)
- OBSERVED: `pm-web-app/src/lib/components/KindMark.svelte`
- OBSERVED: `pm-web-app/src/lib/components/Breadcrumb.svelte`
- OBSERVED: `pm-web-app/src/lib/components/WorkListColumn.svelte`
- OBSERVED: `pm-web-app/src/lib/navigation/chain.ts`
- OBSERVED: `pm-web-app/src/lib/templates/ObjectPage.svelte`
- OBSERVED: `pm-web-app/src/lib/views/OverviewView.svelte`
- OBSERVED: `pm-web-app/src/lib/views/ProjectExplorerView.svelte`
- OBSERVED: `pm-web-app/src/lib/views/EpicView.svelte`
- OBSERVED: `pm-web-app/src/lib/views/InboxView.svelte`
- OBSERVED: `pm-web-app/src/lib/views/ReportsView.svelte`
- OBSERVED: `pm-web-app/src/lib/views/ProjectOnboardingView.svelte`
- OBSERVED: `pm-web-app/src/lib/api/client.ts`
- OBSERVED: `pm-web-app/src/routes/dev/components/+page.svelte`
- OBSERVED: `pm-api/src/main/java/de/planmarshall/api/overview/ProjectSummary.java`
- OBSERVED: `pm-api/src/main/java/de/planmarshall/api/overview/ProjectDetailResponse.java`
- OBSERVED: `pm-api/src/main/java/de/planmarshall/api/overview/ActiveEpicSummary.java`
- OBSERVED: `pm-api/src/main/java/de/planmarshall/api/control/EpicResource.java`
- OBSERVED: `pm-api/src/main/java/de/planmarshall/api/process/ProcessProjectRef.java`
- OBSERVED: `pm-api/src/main/java/de/planmarshall/api/process/ProcessEpicRef.java`
- OBSERVED: `pm-api/src/main/java/de/planmarshall/api/project/BeingAddedProject.java`
- OBSERVED: `pm-api/src/main/resources/messages/common.en.properties`
- OBSERVED: `pm-api/src/main/resources/messages/common.de.properties`
- OBSERVED: `pm-mock-runtime/src/main/java/de/planmarshall/mock/runtime/MockRuntimeEngine.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/ProjectCommand.java`
- OBSERVED: `pm-web-app/src/lib/views/StartView.svelte` (the epic's ② Ready, `:282`)
- OBSERVED: `pm-web-app/src/lib/components/EpicSettingsDialog.svelte` (PLAN-16's dialog; this plan adds the mark)
- HYPOTHESIS: the decisions view, find and the favourites (`ProjectExplorerView.svelte:380-485` holds the favourites; the others confirmed at outline) (verify-at-outline)
- OBSERVED: `pm-web-e2e/tests/onboarding.spec.js`

## Dependencies and Sequencing

- Depends on: PLAN-16
- PLAN-16 builds _Epic settings…_ with the epic's existing values; Deliverable 5 adds the mark to it (the operator, 2026-12-14).
- Order (the operator, 2026-12-14): after PLAN-8 (it rewrites the trail and `chain.ts` that Deliverable 4 adds marks to) and PLAN-10 (they share `ProjectOnboardingView.svelte`), before PLAN-11.
- Overlaps with (measured with `corpus cross-check`, 2026-12-13): PLAN-5 (five code files: `WorkListColumn.svelte`, `EpicView.svelte`, `InboxView.svelte`, `ProjectExplorerView.svelte`, `ReportsView.svelte`, and `doc/design/web-app/README.adoc` [append] — five shared code files, so the two do not run at once; PLAN-5 changes how rows are separated, this plan what stands first in them; whichever runs second re-reads the other's merge), PLAN-3 parked (five code files: `MockRuntimeEngine.java`, `api/client.ts`, `EpicView.svelte`, `OverviewView.svelte`, `ProjectOnboardingView.svelte`; it is parked, so no conflict while it stays parked), PLAN-4 (`README.adoc`, `common.en/de.properties`, `onboarding.spec.js`: three code files, different keys and steps), PLAN-2 (`README.adoc`, `ObjectPage.svelte`: one code file).
- Adjacent to: core's answer to the request (a plan of `pm-mcp-core-closure`) — the real runtime sends the mark only once it lands; the daemon (`plan-marshall-mcp`) passes the fields through.

## Hand-Off Command

```text
/plan-marshall-runbook-lane plan=.plan/orchestrator/ui-improvements-2/plans/PLAN-6-identity-marks.md
```

## Write-Boundary

The plan implementing this spec touches only its own repository source and tests; it writes nothing in `pm-mcp-core` (the request to core is the
orchestrator's, the operator 2026-12-14). It creates and edits NO file under this repository's `.plan/orchestrator/` other than its own `inbox/{sender}-{seq}`
message — the orchestrator owns every other ledger write — and reports its outcome through its PR and its inbox message. The inbox exception's
qualifiers and the sole sanctioned write mechanism are stated in `persona-plan-orchestrator/standards/orchestration-model.md` § Ledger
Write-Boundary.
