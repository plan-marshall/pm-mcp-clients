# WS-03: The visual polish of the web app

epic: ui-improvements-2

> Charter document for one workstream — a coherent slice of the epic with its own goal
> and surface. Lives at `workstreams/WS-03-ui-polish.md` and is tracked in the
> `workstreams[]` field of the epic header, `status.json`. See
> `persona-plan-orchestrator/standards/orchestration-model.md` for the tier contract.

## Charter

Opened 2026-12-13 on the operator's word. The web app (`pm-web-app`) is looked at in the browser, as a person sees it, and what that shows is
fixed: one assessment of the whole UI (PLAN-1, a direct Claude Code session, no lane), and the plans that follow from it. Three items were
named by the operator before the assessment: the live/connection badge goes (PLAN-4), the list types do not separate their elements enough
(PLAN-5, with the Audit Notary web app as the visual reference), and the keyboard shortcuts are not consistent (PLAN-2, from the Audit Notary
plan `plan-12-keyboard-shortcuts`, drained from the inbox the same day).

Widened 2026-12-13 on the operator's word: **projects and epics get a mark of their own** (PLAN-6). The operator decided the scheme over two
rounds of design boards the same day (a tile with two letters or a picked glyph in one of ten identity colours for a project; a stacked tile for an
epic, its front in a tone of the project's colour unless the operator chose another, its back always the project's colour). The mark is kept by
the runtime, so the plan asks core for it through `pm-mcp-core-closure`'s inbox and lands that message itself; it also brings the style guides
(`doc/design/`) to the scheme. The boards are local files of the operator's machine (`.plan/temp/1_plans_epics/` of the main checkout, git-ignored)
and are never committed or published.

## Scope

- In scope: what a person sees and does in `pm-web-app` — layout, density, separation, colour, motion, the keyboard; the design documents
  under `doc/design/web-app/` that state it; the Playwright specs that guard it. For the identity marks (PLAN-6) only, also: the shared and
  terminal design documents that name a project's or an epic's mark, the wire records and the mock that carry it, the terminal client's `[CL]`,
  and one inbox message to core's `pm-mcp-core-closure` with the ledger land that carries it (the operator's word, 2026-12-13).
- Out of scope: the engine and the daemon (their owners answer through the inbox; core's store schema for the mark is asked by PLAN-6 and built
  by core), the terminal client beyond the marks' letters, and the chat's held places (WS-01).

## Plans

| Plan | Status | Notes |
|------|--------|-------|
| PLAN-1 | shipped | The visual assessment. Claude Code only: a direct session, never emitted as a lane. Delivered as PR #829 (`doc/claude_review/ux/visual-assessment-2026-12.adoc`, VA-01 to 56), merged 2026-12-13 as `7741bacd`; landing record `landings/PLAN-1.md`; its ten finding messages were drained into PLAN-2, PLAN-5 and PLAN-8 to PLAN-11. Its follow-up on telling projects and epics apart became PLAN-6. |
| PLAN-2 | staged | Keyboard shortcuts: one registry, one help, the existing keys moved in. |
| PLAN-4 | staged | The live/connection badge is removed. First wave with PLAN-5 and PLAN-16 (the operator, 2026-12-15); gains a stream-only hook in the mock for the offline check. |
| PLAN-5 | staged | Every list type separates its elements; inventory first. First wave with PLAN-4 and PLAN-16. Then PLAN-7, 8, 9, 10, 6, 11 run serially after it; PLAN-13 and PLAN-14 follow its list rule (Deliverable 2). Contrast basis: structural only, no new token (the operator, 2026-12-15). |
| PLAN-6 | staged | Identity marks, the first half (three deliverables): the style guides, the two mark components with tokens and the glyph set, and a browser check. After PLAN-5, 8 and 10; before PLAN-11. The wire, the places and the operator's choice are PLAN-28. Lane `runbook`. |
| PLAN-8 | staged | The shell and the missing, empty and stopped places (assessment clusters CL-1, CL-2). Six deliverables (DE-17 is folded into Deliverable 4). After PLAN-4 and PLAN-5; PLAN-9 reuses the list column's bound it states. |
| PLAN-9 | staged | Plan, report and list columns at every width, and the phone (CL-3, CL-4). Seven deliverables (+ DE-30). |
| PLAN-10 | staged | Row anatomy, step bars, cards and page heads (CL-5, CL-6). Six deliverables. |
| PLAN-11 | staged | Colour and face at rest, and the German interface (CL-7, CL-8). Seven deliverables (+ DE-21, DE-32). |
| PLAN-12 | shipped (PR #836, landing `landings/PLAN-12.md`) | The process designer, analysed in full with the design skills, and a re-design modelled as boards in rounds and decided with the operator. Claude Code only, like PLAN-1: a direct session, never emitted as a lane; changes no source, writes one document and the messages that stage the plans that build the decided design. Six deliverables. |
| PLAN-13 | staged | The flow drawn: the flow rail and the outline tree in the designer and the plan view, two icons (from PLAN-12, cluster DR-1). Six deliverables. After PLAN-5 (hard: its list rule). |
| PLAN-14 | staged | The designer's ways in, the left panel with three tabs and the head (DR-2). Six deliverables; depends on nothing (the operator, 2026-12-14: the designer's units, VA-20, are this plan's). |
| PLAN-15 | staged | The designer's text, validation band, placing and the phone (DR-3). Six deliverables. |
| PLAN-16 | staged | _Epic settings…_: the epic's settings dialog beside _Plan settings…_, web only, designed from the style guide (the operator, 2026-12-14, second grilling). Four deliverables. First wave with PLAN-4 and PLAN-5. The act is client-only (the operator, 2026-12-14); it adds nothing about the mark. PLAN-28 follows it. |
| PLAN-28 | staged | Identity marks, the second half (three deliverables): the mark on the wire, in the mock and in the terminal, the places where projects and epics are named, and the operator's choice of the mark. After PLAN-6, 16, 8 and 10; emitted only on core's answer to `ui-improvements-orchestrator-002`. Lane `runbook`. |

The assessment's keyboard cluster (CL-9) is folded into PLAN-2 and its list cluster (CL-10) into PLAN-5. The five view plans share three to eleven code files pairwise: one at a time, order suggested in `epic.md`'s queue annotations.
