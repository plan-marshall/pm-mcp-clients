# PLAN-28: The mark of a project and an epic on the wire, where they are named, and the operator's choice of it

epic: ui-improvements-2
workstream: WS-03

> Staged plan spec, one shippable unit. Staged 2026-12-14, split from PLAN-6, on the operator's word: PLAN-6's wire part waits on an answer from core
> that does not exist yet, so PLAN-6 keeps the style guides and the two mark components and this plan takes the rest. The scheme is the operator's
> decision of 2026-12-13 (two rounds of design boards, written out in PLAN-6 and, for the parts this plan builds, in § The Agreed Scheme below); the
> boards are a visual reference only, local files of the operator's machine, git-ignored, never committed and never published. This spec is
> SELF-SUFFICIENT for what it builds. **It adds no dependency.** Three deliverables.
>
> **STAGED BUT NOT EMIT-READY. The orchestrator must NOT emit this plan until core's answer to the filed request
> (`ui-improvements-orchestrator-002` in `pm-mcp-core-closure`) is recorded in this spec (§ Core's Answer); build to core's answer. Until then the real
> runtime sends no mark and clients show the kind icon / print no brackets.**
>
> Fifth grill run (2026-12-15): PLAN-28 stays gated on core's answer (still unanswered); when the reply arrives it is staged as two plans, 28a (Deliverable 1: wire, mock, terminal) and 28b (Deliverables 2 and 3: the web, with the three `.adoc` files; documenter skills added); the Expected Surface of the terminal is corrected (`[CL]` goes into `ProjectsCommand.java`, `overview/*`, `epicview/*` and `EpicCommand.java`; `ProjectCommand.java` has only `add`, `setup`, `favourite`, `release`, `unenrol`); the plan runs after PLAN-21; the terminal only prints marks, choosing one is web-only; a restored archived project whose pair is taken is refused until a free pair is chosen, ended marks stay as stored; PLAN-6 delivers the favicon drawing only and this plan wires it into the per-route tab icon; the German rule set of PLAN-11 is cited for new `de` strings.
> Sixth pass (2026-12-15): Expected Surface adds `favicon.ts`, `favicon.test.ts` and `app.html`; PLAN-6's Letters contract is named, not numbered; overlap note for PLAN-29 (run order after PLAN-21 and PLAN-29).

## Objective

Today nothing tells two projects or two epics apart at a glance: every project row carries the same olive `kind-project` icon, every epic the
same magenta layers icon, and the operator has to read the id. The operator rated quick identification "a most critical feature". PLAN-6 states the
scheme in the style guides and builds the two marks as components (`ProjectMark`, `EpicMark`), their tokens and the glyph set. This plan makes the
mark real: the runtime keeps it, so both clients and every browser show the same one (the wire, the mock and the terminal), the web draws it wherever
a project or an epic is named, and the operator chooses it when a project is added, when an epic is started and later in the settings.

## The Agreed Scheme

The parts this plan builds, as decided by the operator on 2026-12-13 (round 1: letters always, glyph only by choice, stacked tiles for epics;
round 2: the epic colour defaults to a tone of the project's colour and may be changed at setup; the open points "all as proposed"). The tile
drawing, the palette values, the tones' lightnesses, the glyph set and its drawing, the sizes and the colour rule are PLAN-6's (components and
tokens) and the guides' (`doc/design/web-app/components-identity.adoc`); this plan uses the `ProjectMark` and `EpicMark` components and the tokens
landed by PLAN-6.

1. **Project mark and epic mark.** A project: a tile in the project's identity colour with two letters, or with a glyph the operator picked instead
   of them. An epic: a stacked tile, the front tile in a tone of the project's colour by default, or in any identity colour the operator chose when
   starting the epic (or later in _Epic settings…_, the dialog PLAN-16 builds); the tile behind is always the project's colour.
2. **Letters.** Always present; never empty. Proposed, editable, and unique among the **active** projects of the machine; an epic's among the
   active epics of its project. A pair of an archived project or an ended epic is free again. **Restoring (2026-12-15):** a restored archived project whose pair has meanwhile been taken by an active project is refused until a free pair is chosen, through the same refusal (the taken pair with the free alternatives); an ended epic's mark stays as stored, it is not re-proposed or changed. Derivation of the proposal: split the id into
   words; drop the leading words it shares with other active projects; one word left: its first letter and its next consonant; two or more:
   their initials; none left: the initials of the whole id. An epic's from its title the same way. When the proposal is taken: the next
   consonant, then the next letter, then a letter and a digit. Clearing the field restores the proposal; a taken pair is refused with the
   free alternatives (`pm-mcp-core uses CR. Free pairs: CI, CN, C2.`). Examples: `pm-mcp-clients` CL, `pm-mcp-core` CR, `plan-marshall` PM,
   `plan-marshall-documentation` DC, `plan-marshall-mcp` MC, `cui-parent` CP; a second `pm-mcp-cli` while CL is active: CI.
3. **Glyph.** Only by explicit choice, in a *Mark* field of two tabs, *Letters* (the default; nothing ever proposes a glyph) and *Glyph* (a grid
   of PLAN-6's 24 glyphs). A chosen glyph replaces the letters in the tile everywhere; the letters stay the mark's name: the tooltip, the accessible
   name, the terminal and search. Two projects may pick the same glyph; only the letters must be unique.
4. **Colours.** Ten identity colours for projects, named by hue: indigo, ocean, lagoon, pine, moss, ochre, rust, brick, plum, slate. Proposed: the
   least-used colour among active projects; from the eleventh project the colours repeat and the letters carry it.
5. **Epic tones.** Six tones of the project's hue, in the order they are proposed: the first tone (`tone:1` to `tone:6`) no active epic of the
   project uses. From the seventh active epic of a project the tones repeat; the letters carry it, or the operator picks a colour.
6. **Place.** The project mark replaces the project kind icon in rows of projects; the word *project* stays where kinds are mixed (search,
   reports). The epic mark likewise for epics. The mark stands first in every row where projects mix (What waits, Decisions, find, reports), and in
   the breadcrumb, the head of a project's and an epic's view, the favourites, and the browser tab.
7. **Terminal.** The letters in brackets, `[CL]` and `[RH]`; colour optional, never needed to tell two apart. The terminal ONLY prints marks (2026-12-15): choosing or changing a mark (letters, glyph, colour) is web-only, and the terminal offers no command for it; a refusal the runtime sends for a mark (a taken pair) reaches the terminal only as the runtime's text, never as a dialogue this plan builds.
8. **Kept by the runtime**, with the project and the epic, so the terminal and every browser show the same mark and uniqueness is checked in one
   place. That is a store-schema change of `pm-mcp-core` (§ The Request to Core). **Machine-local** (the operator, 2026-12-14): the mark belongs to
   this machine's records — the project's enrolment record and the epic's machine-side record — not to the committed project configuration or the
   epic ledger, because uniqueness is among this machine's active projects and the colour is the operator's choice, not the team's.
9. **Without a mark on the wire** (the operator, 2026-12-14): no client derives one — the rule is relative to the other active projects and colours,
   so a client-side mark would change when a project is added, and the rule would live in three places; the web draws the kind icon as today and the
   terminal prints no brackets. The mock alone implements the proposal and the refusal, standing in for core.

## The Request to Core

The mark lives in core's store schemas, which this repository does not own. The orchestrator of this epic filed the request to core's epic
`pm-mcp-core-closure` through its inbox (sender `ui-improvements-orchestrator`, number `-002`, after `-001`), the way
`ui-improvements-orchestrator-001` asked the chat questions, and lands it through core's ledger. This plan does NOT write core's ledger and opens no
pull request in `pm-mcp-core`. The request carries: what the mark is (§ The Agreed Scheme, items 1 to 5 and 8, the palette as ten named hues — the hex
values are the clients' business); the fields asked for, on the project's record (`letters`, `colour` as a hue name, `glyph` as a glyph name or
absent) and on the epic's (`letters`, and `colour` as either `tone:<n>` of the project's hue or a hue name); that the runtime **proposes** the letters
and colour (items 2, 4 and 5) and **refuses** a pair in use with the free alternatives; where the values are set (the project onboarding's ② Identity
`project.identity`, the epic's ② Ready `start-epic.ready`, and a change in the project's and the epic's settings, with the event that announces the
change); the operator's decision that the fields are machine-local (item 8); and the questions for core to state in its plan: the act and refusal
names, and which plan of `pm-mcp-core-closure` takes it. What it does not ask: a glyph's drawing (the clients'), any colour value.

## Core's Answer

**Recorded 2026-12-21, on the operator's word (`handle-open` item 2, "1"), from core's repository read at `c7ae01734` (read-only).** Core's answer to `ui-improvements-orchestrator-002`, corrected by `-004`, is taken by `PLAN-CL-97` (identity marks) of `pm-mcp-core-closure`, which has landed as pull request #1072 (commit `795364307`, 2026-12-19; the landing message `rb-cl-97-identity-marks-001` states the answer; ADRs `pm-core/doc/adr/core-config/015-the-identity-mark-proposal-and-its-closed-sets.adoc` and `pm-core/doc/adr/core-store/126-the-identity-mark-lives-on-the-enrolment-and-the-epic-machine-record.adoc`; specification `doc/specification/store-schemas/11-enrolment-store.adoc:43`, `04-epic-and-change-ledger.adoc:144`, `state-catalogue/15-project-onboarding.adoc:65,81` and `state-catalogue/09-bootstrap-and-lessons.adoc:443`).

- **The project's record** is its enrolment record: the optional members `letters` (two characters, an upper-case letter then an upper-case letter or a digit), `colour` (one of the ten hue names) and `glyph` (one of the 24 glyph names, only when set); `letters` and `colour` are written together; an older record reads with no mark.
- **The epic's record** is the epic's machine-side record `epics/<epic_id>/identity.json`: `letters` and `colour`, both present or both absent; `colour` is one of the ten hue names or `tone:1` to `tone:6`. Neither is in the git-tracked ledger (the operator's decision of 2026-12-14).
- **The act** is `set_identity_mark`; it is reached from the project onboarding's Identity step (`project.identity`), from `start-epic.ready`, and from the project's and the epic's settings.
- **The refusal** is `identity_mark_in_use`: it carries the holder, the requested pair and the first three free pairs, in the sentence `<holder> uses <pair>. Free pairs: <p1>, <p2>, <p3>.`; restoring an archived project uses the same refusal; an ended epic keeps its stored pair.
- **The events** are `project.mark_changed` and `epic.mark_changed`; core names them and its assembly maps them to `pm-api` event types once the clients add those types, so the types are Deliverable 1's.
- **The proposal** is a pure READ the form calls before the act (`ProjectMarkProposal.propose`, `EpicMarkProposal.propose`), not part of the act and not a member of `BeingAddedProject` or `StartReadyResource`: this settles the HYPOTHESIS of Deliverable 1, the proposal travels as a read.
- **The rule** agrees with § The Agreed Scheme items 2, 4 and 5 and adds what the outline reads and pins: a digit-only word carries no initial, a shared prefix that leaves only a digit-only word gives `XX`, the candidates after a taken pair are the next consonant, the next letter, the first letter with a digit `2` to `9`, then every other valid pair in a fixed order; a project's colour is the least-used hue with the declaration order of core's `IdentityColour` as the tie-break; an epic's tone is the first of the six not used by an active epic, the least-used from the seventh on.
- **Conflicts with § The Agreed Scheme:** none found at the level read (field names, closed sets, refusal sentence). Not compared: core's declaration order of the ten hues against the order of Scheme item 4 (the outline reads it before the mock's tie-break is written).
- **What core does not state, and the outline must not invent:** the wire form. At the time of this record `plan-marshall-mcp` (the daemon) carries neither `set_identity_mark` nor the two event names, so the route of the proposal read, the JSON member names of the mark on the `pm-api` records and the act's row in the daemon's state vocabulary are the clients' CANDIDATE contract (`pm-api` and `pm-mock-runtime`), marked candidate like the contracts of Open Defects G11, until the daemon owner confirms them. Deliverable 1 builds to that candidate and says so in its landing report.

**The split (2026-12-15).** When the reply arrives, the orchestrator stages this spec as two plans and the reply is recorded here first: **28a** = Deliverable 1 (the wire, the mock, the terminal; skills as now, no web) and **28b** = Deliverables 2 and 3 (the web: the places and the operator's choice, with `project-onboarding.adoc`, `starting-work.adoc` and `starting-work-texts.adoc`; Deliverable 3 carries the documenter skills below). 28b follows 28a; both keep their own port pair and the Expected Surface of their deliverables. Until then this spec is one plan with three deliverables, not emit-ready.

## Deliverables

1. **The mark on the wire, in the mock and in the terminal**
   - What: the mark as the client contract carries it — `pm-api` records of a project and an epic (`overview/ProjectSummary`,
     `overview/ProjectDetailResponse`, `overview/ActiveEpicSummary`, `control/EpicResource`, `process/ProcessProjectRef`, `process/ProcessEpicRef`,
     `project/BeingAddedProject`, and wherever else an id of a project or epic is sent for display — confirm with a grep at outline) gain the mark
     in the shape core's answer records (§ Core's Answer); `pm-mock-runtime` proposes letters and colours by the rule of § The Agreed Scheme, refuses a pair in use
     with the free alternatives, and accepts the values on `project.identity`, `start-epic.ready` and the settings change; the terminal client
     (`pm-operator`) prints `[CL]` before a project and `[RH]` before an epic in the overview (`overview/*`: `ProjectsOverviewLevel`, `ProjectWorkLevel`, `EndedWorkLevel`, `OverviewFormatting`), the projects listing (`ProjectsCommand.java`) and the epic lines (`epicview/*`, `EpicCommand.java`); it prints only, the choice is web-only (§ The Agreed Scheme item 7). `ProjectCommand.java` (`add`, `setup`, `favourite`, `release`, `unenrol`) prints no mark and is not touched by this plan.
     **Verify-first:** before this deliverable, read core's `pm-mcp-core-closure` plans and inbox (live and archive) for the answer to the request and
     check that § Core's Answer states it. The real runtime sends a mark only once core's plan has landed; for a record the wire sends without one,
     item 9 of § The Agreed Scheme holds (the web draws the kind icon, the terminal prints no brackets).
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
   - HYPOTHESIS (verify-at-outline, found by the orchestrator's check of the grilling): Deliverable 3 prefills the form "with the proposal" for a project or an epic that does not exist yet, but this deliverable names no wire field that carries a proposal before the record exists (`project/BeingAddedProject` is listed; `start/StartReadyResource` (`start-epic.ready`) is not). At the outline the plan reads where the proposal travels (a field of those two resources, or a read the form calls) and states it in § Core's Answer; if none exists the mock's proposal and the form's prefill have no wire to meet on, and that is reported to the operator, not invented.
   - Done when: the derivation rule is tested with the examples of § The Agreed Scheme, _Letters_ (expected values literal) and generated ids
     (`Generators`); a mock test proves a taken pair is refused with alternatives and an archived project's pair is accepted; a terminal test
     pins `[CL]` in the overview line and no brackets for a project the wire sends without a mark (the web's kind-icon fallback is asserted in Deliverable 2, whose skills are the web's); `./mvnw verify -pl pm-api,pm-mock-runtime,pm-operator -am` passes (evidence order: `test-first`).
2. **The marks stand where projects and epics are named**
   - What: place `ProjectMark` and `EpicMark` (landed by PLAN-6) by § The Agreed Scheme item 6: the project rows (`OverviewView`, `ProjectExplorerView`,
     `WorkListColumn`) and epic rows (`EpicView`, the epic lists) in place of the kind icon; first in the rows where projects mix (`InboxView`, the
     decisions, find, `ReportsView`); the breadcrumb (`Breadcrumb.svelte`, `navigation/chain.ts`), the object heads (`templates/ObjectPage.svelte`),
     the favourites, and the browser tab's icon on a project's or an epic's route: PLAN-6 delivers the favicon DRAWING only (the mark as a drawing a tab can show), and this plan wires it into the per-route tab icon (the `<link rel="icon">` of the route; see the content-security-policy hypothesis in Claim Labels). `KindMark` stays for every other kind, and for project and epic
     where kinds are mixed with their word.
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:jest-testing
   - Done when: unit tests per place assert the mark (letters as the accessible name) where § item 6 puts it and the kind word where kinds mix;
     a web test draws the kind icon, and no mark, for a project and an epic whose record carries none (the fallback of Deliverable 1);
     one e2e step drives the overview with three mock projects and asserts three distinct marks; the landing report lists the overview, an epic
     view and What waits checked at 1440, 1024 and 390 px, `en` and `de`, light and dark, with what was seen (evidence order: `test-first`).
3. **The operator chooses the mark**
   - What: the project onboarding's ② Identity (`ProjectOnboardingView.svelte`) and the epic's ② Ready (`StartView.svelte`, the step it maps
     at `:282`; `start-epic.ready` is its name in `StartReadyResource.java:28` and `starting-work.adoc:28`) gain three
     fields, each prefilled with the proposal: *Letters* (two characters, refused when taken with the free alternatives, cleared → the proposal
     again), *Mark* (tabs *Letters* | *Glyph*, opening on *Letters*; *Glyph* shows the grid of the set), *Colour* (a project: the ten colours, the
     proposal marked; an epic: first the six tones of the project's colour, then *Other colours*, and the line "The tile behind always takes the
     project's colour"); a preview at 20/24/32/48 px with the marks beside it. The same fields in the project's settings section (`ProjectExplorerView.svelte:1540`,
     `getProjectSettings`/`saveProjectSettings`) and in _Epic settings…_, the epic's dialog PLAN-16 builds (`EpicSettingsDialog.svelte`; the operator, 2026-12-14:
     PLAN-16 builds it without the mark and adds nothing about the mark, so this plan owns the mark in it; no other settings place). This plan also owns
     the rules of the mark that PLAN-6 no longer writes into the shared documents: letters unique among the active projects of the machine, the mark
     machine-local, and both checked in one place (the runtime). It writes them into `doc/design/shared/project-onboarding.adoc` and
     `doc/design/shared/starting-work.adoc` and into the texts document of the latter (`starting-work-texts.adoc`). All texts
     in the message catalogue (`pm-api/src/main/resources/messages/`, `en` and `de`); every new `de` string follows the German rule set of PLAN-11's Standing Constraints (cited by name, not repeated here).
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:jest-testing, pm-documents:ref-asciidoc, pm-documents:ref-documentation
   - Done when: unit tests cover the proposal shown, a taken pair refused with alternatives, the cleared field restored, the glyph replacing the
     letters in the preview, an epic's chosen colour keeping the project's back tile, and the mark's fields in the project's settings section and in _Epic settings…_
     applying a change; `project-onboarding.adoc`, `starting-work.adoc` and `starting-work-texts.adoc` state the uniqueness rule (letters unique among the
     active projects of the machine), the machine-local rule and the restore rule, each in one place; one e2e step adds a project and starts an epic on the
     mock with a changed colour and sees both marks in the overview; the landing report lists ② Identity and ② Ready checked at 1440 and 390 px,
     `en` and `de`, light and dark (evidence order: `test-first`).
4. The epic row's wait text can be read on a phone, the compact row follows the column and not the window, and the running-work list states one rule at every width
   - Skills: pm-dev-frontend:css, pm-dev-frontend:javascript, pm-dev-frontend:jest-testing
   - Persona: plan-marshall:persona-implementer
5. Decision rows of one plan can be told apart in the inbox, and the act words of every wire kind are reached by a test of the wire
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:jest-testing
   - Persona: plan-marshall:persona-implementer
6. The marks check what they are given, can sit beside a name without being read twice, and the epic's two tiles are told apart
   - Skills: pm-dev-frontend:css, pm-dev-frontend:javascript, pm-dev-frontend:jest-testing
   - Persona: plan-marshall:persona-implementer
7. The project list names stay readable, the store-unavailable title says so, and the secret field shows no ring on load (the PLAN-9, PLAN-11 and PLAN-14 leftovers, Open Defects G8 and G10)
   - Skills: pm-dev-frontend:css, pm-dev-frontend:javascript, pm-dev-frontend:jest-testing, pm-dev-java:junit-core
   - Persona: plan-marshall:persona-implementer
8. The designer's review-fix code has tests, and the unit code ends in an ellipsis (the PLAN-15 and PLAN-14 leftovers, Open Defects G16 item 1 and G8)
   - Skills: pm-dev-frontend:css, pm-dev-frontend:javascript, pm-dev-frontend:jest-testing
   - Persona: plan-marshall:persona-implementer

Done when: (Provenance: folded in 2026-12-17 from the landing analysis of PLAN-9, PR #879 merged as 99f59e90, findings L3-2 (major), L3-6, L2-3 and L1-3 of landings/PLAN-9.md; read by the orchestrator's leaf and re-read by the orchestrator at that merge: EpicView.svelte .workstream__wait in its max-width 480px block is white-space nowrap with overflow hidden and an ellipsis, the span carries no title and no disclosure, and the lane's own report lists the phone disclosure as accepted residue; OverviewView.svelte removes the bound of the running-work list at 767 px and carries a scroll-snap proximity rule that cannot apply where the bound is gone; re-read again at this plan's head before anything is built, a point that no longer holds is recorded, not built.) (a) On a phone the reason an epic's plan waits and the time since are readable: the row keeps its two lines and the wait text is reachable by a person on a touch screen without hover (a third line, a disclosure or a title that a screen reader announces; one of them is chosen and stated in the landing report); an EpicView test asserts that choice for a long English and a long German wait text and fails when the text is clipped with nothing to reach it (evidence order: mutation-after). (b) The compact epic row switches on the width of its column through a container query and not on the width of the window, so an epic column narrower than 480 px inside a wide window gets the compact anatomy; a test reads the rule from the style source and fails when it is the media query again. (c) The running-work list of OverviewView states one rule: the bound ends at a row edge where the bound exists, and where it is removed on a phone the rule says so and the page grows with the rows; the snap rule is either reachable where the bound exists or removed, and a test fails when the rule that applies at 768 px and at 390 px is the other one. The landing report names, per point, the test that went red and the removal that did it; (Provenance: folded in 2026-12-18 from the landing analysis of PLAN-10, PR #882 merged as aed67021, findings L1-1 (major, a premise of the spec the data does not carry) and L2-1 of landings/PLAN-10.md; read by the orchestrator's leaf and re-read by the orchestrator at that merge: NeedsOperatorItem in client.ts carries kind, link, project, epic, plan, since and blocks and no decision title or id, attentionTitleOf in attention.ts returns the plan, epic or project title, and InboxView falls back to the word decision, so three decisions of one plan read alike with one Decide button; the lane asserted the repeated plan title as the pass criterion; kindOf maps a wire kind overdue to other, so the act word Check of the overdue arm is never reached from the wire and the InboxView test reaches it only through a cast; re-read again at this plan's head before anything is built, a point that no longer holds is recorded, not built.) Two decision rows of one plan differ in the row's own text: the decision's id from the item's link shows in the row's detail line, and a runtime that serves a title shows the title instead (the wire field is the engine's to add and is recorded as a question to the sibling repository, not invented here); the act buttons of rows with the same act word carry an accessible name that includes the row's title and the decision's id. An InboxView test with three decisions of one plan asserts three distinct row texts and three distinct accessible names, and fails when the id is dropped from the detail line (evidence order: mutation-after). The act word of every wire kind of the spec table is reached from a wire item without a cast: an attention test feeds items of each kind of the table through the mapping and asserts the word, including overdue and integrity_pause, or the arms that no wire kind reaches are removed with the reason stated in the landing report. The landing report names, per point, the test that went red and the removal that did it; (Provenance: folded in 2026-12-18 from the landing analysis of PLAN-6, PR #886 merged as c3848ec5, findings L3-1, L3-2 and L1-3 of landings/PLAN-6.md; read by the orchestrator's leaf at that merge and the contrast re-computed by the orchestrator: hue, tone and size of ProjectMark.svelte and EpicMark.svelte are typed only and flow into inline style strings (var(--color-id-hue), var(--color-id-hue-tone-n), the size in px), so a value no list names gives an unresolved variable and a transparent tile; the marks carry role img with aria-label of the letters and no way to mark them decorative where the name follows them; the epic's front and back tile are drawn side by side with no gap or ring, and the indigo front tone-1 #293986 against the indigo back #3f53a3 is 1.47:1 (the leaf computed 1.07 to 1.9 across the hues and tones); re-read again at this plan's head before anything is built, a point that no longer holds is recorded, not built.) (a) Both marks check hue, tone and size against the closed lists of components-identity.adoc and draw the refusal tile for a value outside them, the same refusal the letters already have; a test per component passes a hue, a tone and a size outside the list (including a string that would break out of a style attribute) and asserts the refusal tile and that no style string carries the value, and fails when the check is removed. (b) A mark takes a decorative prop that sets aria-hidden and drops role and label, and a row that shows the name beside the mark passes it; the component test asserts both forms and the placement plan's rows use the decorative form where the name follows. (c) The epic's front tile is separated from the back tile by a ring in the page's surface colour (not an identity colour: the colour rule of the document holds), a test reads the ring's declaration from the component style through stylesheetOf and fails when it is removed, and the document states the ring. The landing report names, per point, the removal that turned the test red; (Provenance: folded in 2026-12-21 from Open Defects G8 (the D6 browser captures of PLAN-9 and PLAN-14, two shots re-viewed by the orchestrator) and G10 items 3 and 4 (PLAN-11); re-read at c65a6abd by the cleanup's locator: `projectRow` (`ProjectExplorerView.svelte:972-1041`) puts three controls (toggle, Add plan, row menu) beside the name, and in `matrix-project-1440-de-dark` the names are cut to `plan-m…`; the heading template (`:1278-1280`) carries the space and `ProjectExplorerView.test.ts:1290` asserts it, but `.section-title` is `display:flex` (`:1922-1930`), where a leading space of a flex item is probably collapsed, so the lane REPRODUCES the missing space in the browser before it changes anything (hypothesis); `onboarding.en.properties:136,138,140` and the German file give `choose.title`, `check.title` and `unavailable.title` the same text, pinned by `Plan26PolishTextsTest.java:100-115` (it passes `store` to a text with no placeholder), `GermanCatalogueTest.java:90-98` and `OnboardingCatalogueTest.java:56`; `CredentialEntry.svelte:19` calls `secretInput?.focus()` on load and `:155-162` draws the ring on `:focus-visible`, which a programmatic focus matches, while `CredentialEntry.test.ts:13-19`, titled never on load, reads the CSS text only (the same in `SecretField.svelte:249` and `SecretField.test.ts:307-310`).) (a) At 1440 px in `de` a project row shows its name at a width the e2e measures (the name is not narrower than the first twelve characters of the longest seeded name, or the acts move to a second line or into the row menu) and the three acts stay reachable; the heading's rendered text reads with its space in `de` and `en` (measured in the browser, not read from the source), or the lane records that it does not reproduce. (b) `onboard.store.unavailable.title` states that the store is unavailable and names `{store}`, differs from the choose and check titles in `en` and `de`, and the three pinning tests assert it and fail at c65a6abd. (c) A credential or secret field focused by the page on load draws no ring until the person uses the keyboard, measured by an e2e or a browser-mode test with the real focus call and not by reading the CSS text; the two CSS-text tests are replaced or marked as what they are (evidence order: `test-first`); (Provenance: folded in 2026-12-21 from the landing analysis of PLAN-15, PR #908 merged as 0cc30c5e, the first major of Open Defects G16 (the grep over every `*.test.ts` was run by the orchestrator at 0cc30c5e) and from G8 (the unit code of `designer-1024-de-dark-drawer`, confirmed by sight); re-read at c65a6abd by the cleanup's locator: no `*.test.ts` or e2e spec names `lastValidatedProject` (`ProcessDesigner.svelte:165,947,1006,1062,1102,1426,1948,1988,2114`), `applyCursorToTextarea` (`:1549`), `selectPhoneTab` (`:1565`) or `selectLineFromBand` (`:1599`), the code the two review-fix commits `da9b1252` and `b6649944` added; `<code class="designer__unit-id">` (`:2990`) sits inside `.designer__unit-name` (`:3603-3611`), a `display:flex` box with `text-overflow: ellipsis`, which does not apply to the text of a flex item, so the code is hard-clipped.) Four tests, each failing at c65a6abd when its line is removed and passing with the code as it stands: (a) the cached quiet answer is restored into the marks only for the project it was validated in (the same text in another project requests a validation); (b) on the phone, the Text tab applies the pending cursor once the textarea exists (`selectPhoneTab`, `applyCursorToTextarea`); (c) a gutter line chosen from the band puts the cursor on that line (`selectLineFromBand`); (d) the unit code of the unit panel ends in an ellipsis when it does not fit, measured by the e2e at 1024 px in `de` (the code element carries its own `overflow` and `text-overflow`), not by reading the CSS. The `b6649944` code had no CodeRabbit review; the lane records whether any line of it is wrong while it writes the tests (evidence order: `test-first`).

## Standing Constraints

- **Svelte standards (the operator, 2026-11-29).** Before the first change to a `.svelte` file or a Svelte module, load the skill `svelte-core-bestpractices` and apply it beside `pm-dev-frontend`. It is a global skill without a bundle, deliberately NOT on the `Skills:` lines (the lane would stop with `named_skill_not_found`). A harness that cannot load it is a blocker reported to the operator. Where it and this repository disagree, the repository wins. The landing report states `skills added: svelte-core-bestpractices, modern-web-guidance, reason: operator standing rule 2026-11-29`.
- **Modern Web Guidance (the operator, 2026-11-29).** Before the first change to HTML, CSS or client-side code of `pm-web-app`, also load the global skill `modern-web-guidance` (`pm-web-app/doc/developer/modern-web-guidance.adoc`); use only its `search` and `retrieve`, with `DISABLE_TELEMETRY=1`; never `legacy-scan`, `set-allow-volatile-features` or `set-allow-origin-trials`, never commit a `.mwgrc`. Adapt a guide to Svelte, never paste it, never let it add a dependency. Name the guides applied in the landing report.
- **The scheme is decided.** § The Agreed Scheme is the operator's decision of 2026-12-13 (item 8 and 9 of 2026-12-14); it is not reopened at outline. A conflict with core's answer (§ Core's Answer) or with the design documents is reported to the operator, not resolved by changing the scheme.
- **Emitted only on core's answer.** This plan is not emitted before § Core's Answer is filled; it builds to that answer. Until core's plan has landed, the real runtime sends no mark and the clients show the kind icon and print no brackets.
- **Uses PLAN-6's components.** `ProjectMark`, `EpicMark`, the identity tokens and the glyph set are PLAN-6's; this plan places and drives them and does not redraw or re-token them. PLAN-6's `components-identity.adoc` states, as the components' own contract, that the letters are always present and never empty (§ The Agreed Scheme, _Letters_, first sentence; PLAN-6 numbers its own copy of the scheme differently, so it is named, not numbered); the uniqueness, its refusal and the fields that carry them are this plan's, and are not written into PLAN-6's document.
- **Nothing leaves the machine but the pull requests.** The boards under `.plan/temp/1_plans_epics/` are never committed, uploaded or published (the operator, 2026-12-13); the plan's own pull requests in `pm-mcp-clients` are the only things this plan pushes (core's ledger pull request is the orchestrator's).
- Order: Deliverable 1 first (the wire, the mock and the terminal), then 2 and 3.
- Build and test through Maven only: the module builds, `PM_MOCK_WEB_PORT=20280 PM_WEB_PORT=20281 ./mvnw -pl pm-web-e2e verify -Pe2e -am`, the full `./mvnw verify` and `./mvnw verify -Ppre-commit` at the head. Ports: mock web `20280`, app `20281` (`AGENTS.md`: `20000 + 10 × NN`; the operator, 2026-12-14: no two plans share a pair).
- **No new dependency or plugin.** Java 25, no generic `Exception`/`RuntimeException` caught or thrown in production code, JUnit 5 only, input test data from `Generators` with `@EnableGeneratorController`, contract values literal. No `{@html}` with model or engine text, no timer wait in a test. Pre-1.0: no shim, no deprecation cycle.
- ZERO Sonar findings on the new code of the pull request; state `sonar_open_new_issues=N` in the landing message (`unknown` for a failed read, never `0`). No `NOSONAR`; a dismissal only on the operator's selection.
- The merge rule (`CLAUDE.md`, Git Workflow): the run merges its own pull request once every review thread has a reply and is resolved, every review-body item is answered, some head has had one CodeRabbit review, the build and Sonar are green. The pull request body states thread count, resolved count and review-body items from `ci pr comments`. Commits end with `Co-Authored-By: plan-marshall <noreply@cuioss.de>`; no generator footer. Above 100 files or 20 000 lines, split the pull request (Deliverable 1 and 2–3) so it gets a bot review.
- Write-set discipline: the main checkouts are never edited; work only in the session's own worktree and branch; core's ledger worktree is never touched by this plan. Other plans run at the same time: never stop or reuse a process this worktree did not start.

## Claim Labels

- OBSERVED: the project and epic kind icons stand first in every row and object head, tinted `--color-kind-project` and `--color-kind-epic` (`doc/design/web-app/components-tags.adoc:153-258`) — read at `29d2a8dae`
  - verdict: corroborated | checked_at: c65a6abd9f857dd627555d85de184c7e65b73501 | by: ui-improvements-2/cleanup | rescoped: n/a | evidence: components-tags.adoc:167,172,221,226 carry the kind tokens; ProjectMark and EpicMark used only in routes/dev/components/+page.svelte:732, in no row
- OBSERVED: the project onboarding has ten steps, ② Identity (`project.identity`) proposing the id and the display name (`doc/design/shared/project-onboarding.adoc:17-29`); the epic's ② Ready (`start-epic.ready`) holds the title and id (`doc/design/shared/starting-work.adoc:28`) — read at `29d2a8dae`
  - verdict: corroborated | checked_at: c65a6abd9f857dd627555d85de184c7e65b73501 | by: ui-improvements-2/cleanup | rescoped: n/a | evidence: project-onboarding.adoc:29 project.identity, starting-work.adoc:28 start-epic.ready
- OBSERVED: core's inbox takes orchestrator messages from this repository: `ui-improvements-orchestrator-001` landed through core's ledger as #874 and is archived at `.plan/orchestrator/pm-mcp-core-closure/inbox/archive/ui-improvements-orchestrator/` — read at core `d4220884`
  - verdict: unverifiable | checked_at: c65a6abd9f857dd627555d85de184c7e65b73501 | by: ui-improvements-2/cleanup | rescoped: n/a | evidence: core inbox, another repository
- OBSERVED: core's store schemas are `doc/specification/store-schemas/` in `pm-mcp-core` (enrolment store `11-enrolment-store.adoc`, project configuration `07-project-configuration.adoc`, epic ledger `04-epic-and-change-ledger.adoc`) — listed at core `d4220884`
  - verdict: unverifiable | checked_at: c65a6abd9f857dd627555d85de184c7e65b73501 | by: ui-improvements-2/cleanup | rescoped: n/a | evidence: core store schemas, another repository
- OBSERVED (the cleanup of 2026-12-15; this REPLACES the hypothesis that the named records are every place): the seven records named in Deliverable 1 are not every place the wire names a project or an epic for display: `git grep -lE "projectId|epicId|project_id|epic_id|displayName" -- pm-api/src/main/java` returns 58 files. Deliverable 1's own grep at the outline decides the full list (verify-at-outline)
  - verdict: corroborated | checked_at: c65a6abd9f857dd627555d85de184c7e65b73501 | by: ui-improvements-2/cleanup | rescoped: n/a | evidence: git grep -l over pm-api/src/main/java gives 58 files
- OBSERVED (the cleanup of 2026-12-15; this REPLACES the hypothesis of a data URL): the content security policy is `img-src 'self' blob:` (`doc/specification/cli-and-security/03-web-server.adoc:66` in `plan-marshall-documentation`), so a `data:` URL icon is blocked and a generated `blob:` URL is admitted; the cited `03-web-app.adoc#web-app` is in this repository and carries no policy text. HYPOTHESIS: the tab's icon can be set per route without a dependency by a generated `blob:` URL in `<link rel="icon">` — confirm at outline; if the policy forbids it, keep the app's icon and report
  - verdict: corroborated | checked_at: c65a6abd9f857dd627555d85de184c7e65b73501 | by: ui-improvements-2/cleanup | rescoped: n/a | evidence: brand-mark-mascot.adoc:76 says img-src self blob:; the 03-web-server.adoc half is in another repository and not read
- Verify-first clause: before Deliverable 1, read core's `pm-mcp-core-closure` plans and inbox (live and archive) for the request of § The Request to Core and an answer to it, and check that § Core's Answer records it.
  - verdict: unverifiable | checked_at: c65a6abd9f857dd627555d85de184c7e65b73501 | by: ui-improvements-2/cleanup | rescoped: n/a | evidence: procedural verify-first clause

## Expected Surface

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
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/ProjectsCommand.java` (the projects listing: `[CL]`)
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/EpicCommand.java` (the epic lines: `[RH]`)
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/overview/` (`ProjectsOverviewLevel.java`, `ProjectWorkLevel.java`, `EndedWorkLevel.java`, `OverviewFormatting.java`)
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/epicview/` (`EpicViewFormatting.java`, `EpicViewLevel.java`)
- OBSERVED: `pm-web-app/src/lib/components/KindMark.svelte`
- OBSERVED: `pm-web-app/src/lib/favicon.ts`, `pm-web-app/src/lib/favicon.test.ts` and `pm-web-app/src/app.html` (the `<link rel="icon">`): PLAN-6 delivers the favicon drawing only and leaves these three to this plan, which wires the drawing into the per-route tab icon (Deliverable 2)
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
- OBSERVED: `pm-web-app/src/lib/views/StartView.svelte` (the epic's ② Ready, `:282`)
- OBSERVED: `pm-web-app/src/lib/components/EpicSettingsDialog.svelte` (PLAN-16's dialog; this plan adds the mark)
- OBSERVED: `pm-web-app/src/lib/api/client.ts`
- HYPOTHESIS: the decisions view, find and the favourites (`ProjectExplorerView.svelte:380-485` holds the favourites; the others confirmed at outline) (verify-at-outline)
- OBSERVED: `pm-web-e2e/tests/onboarding.spec.js`
- OBSERVED: `doc/design/shared/project-onboarding.adoc` (the uniqueness and machine-local rules of the mark, written here, no longer by PLAN-6)
- OBSERVED: `doc/design/shared/starting-work.adoc` (the same rules for the epic)
- OBSERVED: `doc/design/shared/starting-work-texts.adoc` (the texts of the epic's ② Ready)
- OBSERVED: `pm-web-app/src/lib/views/EpicView.test.ts`
- OBSERVED: `pm-web-app/src/lib/views/OverviewView.test.ts`
- OBSERVED: `pm-web-app/src/lib/stores/attention.ts`
- OBSERVED: `pm-web-app/src/lib/stores/attention.test.ts`
- OBSERVED: `pm-web-app/src/lib/views/InboxView.test.ts`
- OBSERVED: `pm-web-app/src/lib/components/ProjectMark.svelte`
- OBSERVED: `pm-web-app/src/lib/components/ProjectMark.test.ts`
- OBSERVED: `pm-web-app/src/lib/components/EpicMark.svelte`
- OBSERVED: `pm-web-app/src/lib/components/EpicMark.test.ts`
- OBSERVED: `doc/design/web-app/components-identity.adoc` (named by the Deliverables; added by the cleanup of 2026-12-21)
- OBSERVED: `pm-web-app/src/lib/views/ProjectExplorerView.test.ts`
- OBSERVED: `pm-web-e2e/tests/projects.spec.js`
- OBSERVED: `pm-web-app/src/lib/components/CredentialEntry.svelte`
- OBSERVED: `pm-web-app/src/lib/components/CredentialEntry.test.ts`
- OBSERVED: `pm-web-app/src/lib/components/SecretField.svelte`
- OBSERVED: `pm-web-app/src/lib/components/SecretField.test.ts`
- OBSERVED: `pm-api/src/main/resources/messages/onboarding.en.properties`
- OBSERVED: `pm-api/src/main/resources/messages/onboarding.de.properties`
- OBSERVED: `pm-api/src/test/java/de/planmarshall/api/message/Plan26PolishTextsTest.java`
- OBSERVED: `pm-api/src/test/java/de/planmarshall/api/message/GermanCatalogueTest.java`
- OBSERVED: `pm-api/src/test/java/de/planmarshall/api/message/OnboardingCatalogueTest.java`
- OBSERVED: `pm-web-app/src/lib/views/ProcessDesigner.svelte`
- OBSERVED: `pm-web-app/src/lib/views/ProcessDesigner.test.ts`
- OBSERVED: `pm-web-e2e/tests/designer.spec.js`

## Dependencies and Sequencing

- Depends on: PLAN-6, PLAN-16, PLAN-8, PLAN-10, PLAN-21
- Note on the list above: the plan runs after PLAN-21, 2026-12-15, whose terminal overview it prints the marks into.
- **Emit only after core's answer to the filed request (`ui-improvements-orchestrator-002`) is recorded in this spec (§ Core's Answer); build to core's answer.** Until then the real runtime sends no mark and clients show the kind icon / print no brackets.
- PLAN-6 lands the `ProjectMark` and `EpicMark` components, the identity tokens, the glyph set and the style guides this plan places and drives.
- PLAN-16 builds _Epic settings…_ with the epic's existing values; Deliverable 3 adds the mark to it (the operator, 2026-12-14).
- PLAN-8 rewrites the trail and `chain.ts` that Deliverable 2 adds marks to; PLAN-10 shares `ProjectOnboardingView.svelte` with Deliverable 3.
- Overlaps with (measured with `corpus cross-check`, 2026-12-13, for the surface this plan took over): PLAN-5 (five code files: `WorkListColumn.svelte`, `EpicView.svelte`, `InboxView.svelte`, `ProjectExplorerView.svelte`, `ReportsView.svelte` — five shared code files, so the two do not run at once; PLAN-5 changes how rows are separated, this plan what stands first in them; whichever runs second re-reads the other's merge), PLAN-7 (four code files: `OverviewView.svelte`, `ProjectExplorerView.svelte`, `EpicView.svelte`, `WorkListColumn.svelte`: PLAN-7 changes how rows are counted, this plan what stands first in them: run one after the other, or take the hunks as two), PLAN-3 parked (five code files: `MockRuntimeEngine.java`, `api/client.ts`, `EpicView.svelte`, `OverviewView.svelte`, `ProjectOnboardingView.svelte`; it is parked, so no conflict while it stays parked), PLAN-4 (`common.en/de.properties`, `onboarding.spec.js`: different keys and steps), PLAN-2 (`ObjectPage.svelte`: one code file), PLAN-25 (no shared code file after the correction of 2026-12-15: Deliverable 1 prints the project mark `[CL]` in `ProjectsCommand.java`, while PLAN-25's TE-207 changes `project release --yes` in `ProjectCommand.java`; the terminal files of the mark, `overview/*`, `epicview/*` and `EpicCommand.java`, are shared with PLAN-21 and the other terminal plans that change those files, and this plan, which runs after PLAN-21, re-reads their merges).
- Overlap with PLAN-29 (run order, no new dependency): this plan prints marks into terminal overview rows that PLAN-29 also changes (`overview/*`); this plan runs after PLAN-21 and, where PLAN-29 is staged as well, after PLAN-29; whichever file both touch is re-read at the head the plan starts from.
- PLAN-5 and PLAN-7 stay run-time gates ("not at once", above), not entries of the dependency list above.
- Adjacent to: core's answer to the request (a plan of `pm-mcp-core-closure`) — the real runtime sends the mark only once it lands; the daemon (`plan-marshall-mcp`) passes the fields through.

## Hand-Off Command

```text
/plan-marshall-runbook-lane plan=.plan/orchestrator/ui-improvements-2/plans/PLAN-28-identity-marks-wire-and-choice.md
```

## Write-Boundary

The plan implementing this spec touches only its own repository source and tests; it writes nothing in `pm-mcp-core` (the request to core is the
orchestrator's, the operator 2026-12-14). It creates and edits NO file under this repository's `.plan/orchestrator/` other than its own `inbox/{sender}-{seq}`
message — the orchestrator owns every other ledger write — and reports its outcome through its PR and its inbox message. The inbox exception's
qualifiers and the sole sanctioned write mechanism are stated in `persona-plan-orchestrator/standards/orchestration-model.md` § Ledger
Write-Boundary.
