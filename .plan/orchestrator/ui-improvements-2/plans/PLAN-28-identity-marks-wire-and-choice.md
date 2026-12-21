# PLAN-28: The mark of a project and an epic on the wire, in the mock and in the terminal

epic: ui-improvements-2
workstream: WS-03

> Staged plan spec, one shippable unit (28a). Staged 2026-12-14 as one plan with three deliverables, split from PLAN-6 on the operator's word; split again on 2026-12-21 on the operator's word ("1" at `handle-open` item 2: the rule of 2026-12-15 that the plan is staged as two once core's reply is recorded, and the cap of six deliverables): this plan is **28a**, the wire, the mock and the terminal, and **PLAN-32** is **28b**, the web. The scheme is the operator's decision of 2026-12-13 (two rounds of design boards, written out in PLAN-6 and, for the parts this plan builds, in § The Agreed Scheme below); the boards are a visual reference only, local files of the operator's machine, git-ignored, never committed and never published. This spec is SELF-SUFFICIENT for what it builds. **It adds no dependency.** Three deliverables: the wire, the mock and the terminal (1), and the two leftovers of the PLAN-31 landing (2 and 3, Open Defects G18, folded in on 2026-12-21).
>
> **Core's answer to the filed request (`ui-improvements-orchestrator-002` in `pm-mcp-core-closure`) is recorded in § Core's Answer (2026-12-21); this plan builds to it.** The terminal only prints marks, choosing one is web-only; a restored archived project whose pair is taken is refused until a free pair is chosen, ended marks stay as stored.

## Objective

Today nothing tells two projects or two epics apart at a glance, and the operator rated quick identification "a most critical feature". PLAN-6 states the scheme in the style guides and builds the two marks as components. This plan makes the mark real on the wire: the runtime keeps it, so both clients and every browser show the same one; the mock proposes it, refuses a pair in use and accepts the values; the terminal prints it. PLAN-32 draws it in the web and lets the operator choose it.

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

**The split (2026-12-15, done 2026-12-21 on the operator's word, "1" at `handle-open` item 2).** The reply is recorded here first, and this spec is staged as two plans: **28a**, this plan (PLAN-28), is Deliverable 1 (the wire, the mock, the terminal; no web); **28b** is PLAN-32 (the web: the places, the operator's choice and the web leftovers folded in since, seven deliverables). 28b follows 28a and carries its own port pair and the Expected Surface of its deliverables.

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
   - HYPOTHESIS (verify-at-outline, found by the orchestrator's check of the grilling): PLAN-32's form prefills "with the proposal" for a project or an epic that does not exist yet, but this deliverable names no wire field that carries a proposal before the record exists (`project/BeingAddedProject` is listed; `start/StartReadyResource` (`start-epic.ready`) is not). At the outline the plan reads where the proposal travels (a field of those two resources, or a read the form calls) and states it in § Core's Answer; if none exists the mock's proposal and the form's prefill have no wire to meet on, and that is reported to the operator, not invented. SETTLED 2026-12-21 by § Core's Answer: the proposal travels as a read the form calls, not as a member of those two records.
   - Done when: the derivation rule is tested with the examples of § The Agreed Scheme, _Letters_ (expected values literal) and generated ids
     (`Generators`); a mock test proves a taken pair is refused with alternatives and an archived project's pair is accepted; a terminal test
     pins `[CL]` in the overview line and no brackets for a project the wire sends without a mark (the web's kind-icon fallback is asserted by PLAN-32, whose skills are the web's); `./mvnw verify -pl pm-api,pm-mock-runtime,pm-operator -am` passes (evidence order: `test-first`).
2. The launcher reports an outcome the runtime reads (G18 item 1)
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
   - Persona: plan-marshall:persona-implementer
3. Three tests that prove what they claim (G18 items 2 to 4)
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
   - Persona: plan-marshall:persona-implementer
4. The accepted follow-up names the entry it opened (PLAN-3 Deliverable 3, the pm-api and mock half)
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
   - Persona: plan-marshall:persona-implementer

Done when: `Launcher.checkFilesystem` never prints `not_established`: when the outside path cannot be established the filesystem outcome is `control_failed`, a value of the runtime's closed set (`enforced`, `not_refusing`, `control_failed`, `not_applicable`; `pm-mcp-core/pm-runtime/.../SelfCheckResult.java:114-123`, read at the outline and its line quoted in the landing report), `LauncherTest` pins the literal wire value for the unwritable-outside case and fails at dc76f1b9 where the line prints `not_established`, the enum carries no `NOT_ESTABLISHED`, `package-info.java` names the four values, and the landing report states the value chosen and that no request to the owner of `pm-mcp-core` was needed (evidence order: test-first); `StartScriptTest.backgroundRunWritesPidFile` destroys only a process whose command line contains `PmOperator`, or only the handle the test spawned, and still waits for its exit; the count-form test of `ShortNeedKindTest` asserts the whole count text for the words that fit and a trailing `…` for the words that do not (or the count form is shortened and the test pins it), fails when the cell is cut and the assertion expects the whole word, and its Javadoc says what the cell does; the TE-225 assertions (`ReportsD4Test`, `ReportsTimeColumnD4Test`) and the TE-220 assertions (`OperatorD4FindingsTest`) are each run against `b33f492c^` and rewritten so they fail there, or the landing report records, per assertion, the commit that really closed it (evidence order: mutation-after); `ChatProposal` and `ChatProposalEvent` carry a nullable `entry_id`, a known member of their strict readers (`KNOWN_FIELDS`) and absent on every proposal that opened no entry; the mock's `StartRegistry.openFollowUp` returns the opened entry's id and not a boolean, and the mock sets it on the applied proposal and on the `chat.proposal` event; `ChatProposalsTest` and `StartRegistryTest` assert with literal expected values that an accepted follow-up names its entry, that a proposal of another kind carries none and that a record without the member reads unchanged; the landing report states that the wire form is the clients' CANDIDATE contract of core's `state-catalogue.adoc` (lines 139 and 224) until the daemon owner confirms it (evidence order: test-first)

## Standing Constraints

- **The scheme is decided.** § The Agreed Scheme is the operator's decision of 2026-12-13 (item 8 and 9 of 2026-12-14); it is not reopened at outline. A conflict with core's answer (§ Core's Answer) or with the design documents is reported to the operator, not resolved by changing the scheme.
- **Built to core's answer.** § Core's Answer records it (2026-12-21); the wire form is a CANDIDATE contract of `pm-api` and `pm-mock-runtime` until the daemon owner confirms it, and the landing report says so. Until core's plan reaches the daemon, the real runtime sends no mark and the clients show the kind icon and print no brackets.
- **Nothing leaves the machine but the pull requests.** The boards under `.plan/temp/1_plans_epics/` are never committed, uploaded or published (the operator, 2026-12-13); the plan's own pull requests in `pm-mcp-clients` are the only things this plan pushes (core's ledger pull request is the orchestrator's).
- Build and test through Maven only: the module builds, `./mvnw verify -pl pm-api,pm-mock-runtime,pm-operator,pm-exec -am` (no browser suite: this plan changes no web file), the full `./mvnw verify` and `./mvnw verify -Ppre-commit` at the head. Ports: mock web `20280`, app `20281` (`AGENTS.md`: `20000 + 10 × NN`; the operator, 2026-12-14: no two plans share a pair).
- **No new dependency or plugin.** Java 25, no generic `Exception`/`RuntimeException` caught or thrown in production code, JUnit 5 only, input test data from `Generators` with `@EnableGeneratorController`, contract values literal. No `{@html}` with model or engine text, no timer wait in a test. Pre-1.0: no shim, no deprecation cycle.
- ZERO Sonar findings on the new code of the pull request; state `sonar_open_new_issues=N` in the landing message (`unknown` for a failed read, never `0`). No `NOSONAR`; a dismissal only on the operator's selection.
- The merge rule (`CLAUDE.md`, Git Workflow): the run merges its own pull request once every review thread has a reply and is resolved, every review-body item is answered, some head has had one CodeRabbit review, the build and Sonar are green. The pull request body states thread count, resolved count and review-body items from `ci pr comments`. Commits end with `Co-Authored-By: plan-marshall <noreply@cuioss.de>`; no generator footer. Above 100 files or 20 000 lines, split the pull request so it gets a bot review.
- Write-set discipline: the main checkouts are never edited; work only in the session's own worktree and branch; core's ledger worktree is never touched by this plan. Other plans run at the same time: never stop or reuse a process this worktree did not start.

## Claim Labels

- OBSERVED: the project onboarding has ten steps, ② Identity (`project.identity`) proposing the id and the display name (`doc/design/shared/project-onboarding.adoc:17-29`); the epic's ② Ready (`start-epic.ready`) holds the title and id (`doc/design/shared/starting-work.adoc:28`) — read at `29d2a8dae`
  - verdict: corroborated | checked_at: c65a6abd9f857dd627555d85de184c7e65b73501 | by: ui-improvements-2/cleanup | rescoped: n/a | evidence: project-onboarding.adoc:29 project.identity, starting-work.adoc:28 start-epic.ready
- OBSERVED: core's inbox takes orchestrator messages from this repository: `ui-improvements-orchestrator-001` landed through core's ledger as #874 and is archived at `.plan/orchestrator/pm-mcp-core-closure/inbox/archive/ui-improvements-orchestrator/` — read at core `d4220884`
  - verdict: unverifiable | checked_at: c65a6abd9f857dd627555d85de184c7e65b73501 | by: ui-improvements-2/cleanup | rescoped: n/a | evidence: core inbox, another repository
- OBSERVED: core's store schemas are `doc/specification/store-schemas/` in `pm-mcp-core` (enrolment store `11-enrolment-store.adoc`, project configuration `07-project-configuration.adoc`, epic ledger `04-epic-and-change-ledger.adoc`) — listed at core `d4220884`
  - verdict: unverifiable | checked_at: c65a6abd9f857dd627555d85de184c7e65b73501 | by: ui-improvements-2/cleanup | rescoped: n/a | evidence: core store schemas, another repository
- OBSERVED (the cleanup of 2026-12-15; this REPLACES the hypothesis that the named records are every place): the seven records named in Deliverable 1 are not every place the wire names a project or an epic for display: `git grep -lE "projectId|epicId|project_id|epic_id|displayName" -- pm-api/src/main/java` returns 58 files. Deliverable 1's own grep at the outline decides the full list (verify-at-outline)
  - verdict: corroborated | checked_at: c65a6abd9f857dd627555d85de184c7e65b73501 | by: ui-improvements-2/cleanup | rescoped: n/a | evidence: git grep -l over pm-api/src/main/java gives 58 files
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
- OBSERVED: `pm-exec/src/main/java/de/planmarshall/exec/Launcher.java`
- OBSERVED: `pm-exec/src/main/java/de/planmarshall/exec/package-info.java`
- OBSERVED: `pm-exec/src/test/java/de/planmarshall/exec/LauncherTest.java`
- OBSERVED: `pm-exec/src/test/java/de/planmarshall/exec/PmExecIT.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/StartScriptTest.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/overview/ShortNeedKindTest.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/OperatorD4FindingsTest.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/ReportsD4Test.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/reports/ReportsTimeColumnD4Test.java`
- OBSERVED: `pm-api/src/main/java/de/planmarshall/api/chat/ChatProposal.java`
- OBSERVED: `pm-api/src/main/java/de/planmarshall/api/chat/ChatProposalEvent.java`
- OBSERVED: `pm-mock-runtime/src/main/java/de/planmarshall/mock/runtime/StartRegistry.java`
- OBSERVED: `pm-mock-runtime/src/test/java/de/planmarshall/mock/ChatProposalsTest.java`
- OBSERVED: `pm-mock-runtime/src/test/java/de/planmarshall/mock/runtime/StartRegistryTest.java`

## Dependencies and Sequencing

- Depends on: PLAN-21
- Note on the list above: PLAN-21 and PLAN-29 (both shipped) changed the terminal overview this plan prints the marks into; the plan re-reads their merges at the head it starts from.
- Core's answer to the filed request (`ui-improvements-orchestrator-002`) is recorded in § Core's Answer (2026-12-21); the plan builds to it.
- Overlap: the terminal files of the mark (`overview/*`, `epicview/*`, `EpicCommand.java`, `ProjectsCommand.java`) are shared with the other terminal plans that change them (staged PLAN-24 and PLAN-27); whichever runs second re-reads the other's merge. `ProjectCommand.java` is not touched here, and PLAN-25's `project release --yes` change in it has shipped.
- Adjacent to: core's plan `PLAN-CL-97` (landed, #1072) and the daemon (`plan-marshall-mcp`), which has not mapped the act and the events yet; the wire form is the clients' candidate contract.
- PLAN-32 (28b, the web) follows this plan.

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
