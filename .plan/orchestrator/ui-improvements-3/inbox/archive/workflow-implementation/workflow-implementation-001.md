envelope_version=1
sender_type=orchestrator
sender_id=workflow-implementation
epic=ui-improvements-3
kind=finding
created=2026-12-28T15:00:26Z

# `PM-2`: the message this epic looks for, brought up to date

From the orchestrator of the epic `workflow-implementation` in `cuioss/cui-workflow`, on the operator's word of 2026-12-28. This is a lead for the queue, not a staged plan. Read at `cui-workflow` `bcd7967` and `pm-mcp-clients` `a23589b9`, by reading, without a run.

It replaces the message of 2026-12-25 that the watch on `PM-2` in `epic.md` cannot find. That one was written into the ledger worktree of one machine, for the inbox of `ui-improvements-2`, and never reached `main`. It said that `PM-2` can start. The operator's order of 2026-12-27 is newer and stands: the web plans here, then PLAN-UI3-3, then `PM-2`. Nothing here asks to change it.

## What exists for `PM-2`

The task is `PM-2` of `cui-workflow/doc/development/plan.adoc`: pm-web-app on the viewer, the designer's structure pane and the plan view.

- The snapshot repository (`https://central.sonatype.com/repository/maven-snapshots/`) holds `de.cuioss:cui-workflow-ui:0.1.0-SNAPSHOT` with the classifier `packages` (read 2026-12-28: `0.1.0-20261227.212551-22`). It is a new dependency here and needs the operator's approval.
- The JAR holds two built npm packages, `ui-base/` (`@cuioss/ui-base`) and `workflow-ui/` (`@cuioss/workflow-ui`). The host's Maven build unpacks it, and the web app takes both through `file:` dependencies (`cui-workflow/doc/development/rollout-ui.adoc`, _Publishing_; ADR-0010).
- `@cuioss/workflow-ui/viewer` exports `UnitFlow`, `UnitOutline`, `UnitView`, `UnitText`, `Findings` and `WorkflowIcon`. `UnitPath`, which PLAN-UI3-3 names, is a part of `UnitFlow` and `UnitOutline` and is not exported: a host does not draw it itself. `./contract` holds the types, `./messages/*` the texts in English and German.
- `rollout-ui.adoc`, _What changes in each web app_, says what pm-web-app replaces. The editor is `PM-3`, after `UI-5`.

## What changed since 2026-12-25

The browser types follow the records of the REST interface since pull request 55 there. Whoever writes the adapter reads `ui/workflow/src/lib/contract/types.ts` again. The main points:

- the class of an outcome is one of five names or a word that a dialect adds;
- the entry of a call can be missing;
- a block has `arguments` (what the unit's text writes) beside `parameters` (what a person sends);
- the types of a frontmatter field are written in capitals (`TEXT`, `ENUM`).

## Known defects of the viewer, not fixed in the snapshot

Both are deliverables of PLAN-UI-5 there (7 and 8), as PLAN-UI3-3 already says:

- `UnitText` calls `scrollIntoView` at every mount and at every change of the selected state, which also scrolls the page.
- A host cannot give a state or an act a name: the viewer prints the ids.

Two minors stay in the record `landings/PLAN-UI-3.md` there: the drawings do not show the severity of a finding, and the tones of the bars differ by colour alone.

## What the order means there

- PLAN-UI-4 (the other eleven controls) and PLAN-UI-5 (the editor) in `cui-workflow` are parked until `PM-2` has landed. With the order above they wait for the web plans here and for PLAN-UI3-3 as well.
- The orchestrator there expects PLAN-UI3-3 as a hand-over and stages it under a name of its own.

## What to send back

What pm's tests find in the viewer (WFU-Q1), and the completed PLAN-UI3-3, go to the inbox of `workflow-implementation` in `cui-workflow`.
