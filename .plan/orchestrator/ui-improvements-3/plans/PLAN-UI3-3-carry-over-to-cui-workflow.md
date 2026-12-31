# PLAN-UI3-3: The fixes and the new design reach the shared packages of cui-workflow

epic: ui-improvements-3
workstream: WS-03

> Staged plan spec, on the operator's word of 2026-12-27: "WE are currently on extrscting some of the ui to /Users/oliver/git/cui-workflow. SO if we are done with the new design / fixes, we need to do the same for the extractes stuff. create a separate plan for the" (the message ends there).
> **Parked:** it starts when the web plans of this epic have landed. Read at `cui-workflow` `a640374` and `pm-mcp-clients` `f4097ee1f`. The facts below are read again before the emit, and the list of Deliverable 1 is then filled from the landings.
> **It runs in `cuioss/cui-workflow`,** not here: `/land-spec` accepts only a spec of the repository it runs in (_Hand-Off Command_).

## Objective

`cui-workflow` holds copies of parts of `pm-web-app`, for this app and for Audit Notary. The reviews and the design review change the originals. Without this plan the web app would fall back to the old look and to repaired defects on the day it takes the shared packages.

### What is extracted today

| Package | Part | Copied from | Read at |
|---|---|---|---|
| `ui-base` | `CountBadge`, `Field`, `FieldError`, `TextArea` | `pm-web-app` | `4d4c56ba` |
| `ui-base` | `Icon`, `Button`, `StatusLabel`, `SegmentedControl` | Audit Notary, with some props of `pm-web-app` | `f1d2ea7` there |
| `ui-base` | `ids`, `portal`, `safeText`; `overlay` was written anew | `pm-web-app` | `4d4c56ba` |
| `ui-base` | the token names and the measures (`tokens.ts`, `structure.css`) | both apps | `4d4c56ba` |
| `workflow-ui` | `UnitFlow` | `FlowRail` | `9f6fede6` |
| `workflow-ui` | `UnitOutline`, `UnitPath` | `OutlineTree` and the switch | `9f6fede6` |
| `workflow-ui` | `Findings` | `WorkflowValidationResults` | `9f6fede6` |
| `workflow-ui` | `WorkflowIcon` with seven icons | `WorkflowIcon` | `9f6fede6` |
| both | a copy of the token values of `pm-web-app` for the gates (`src/test/tokens/pm-web-app.css`) | `pm-web-app` | `4d4c56ba` |

Not extracted yet: the editor (`ProcessDesigner`) and eleven controls, among them `Dialog`, `Tabs`, `RowMenu` and `Marker`.

## Deliverables

1. **The list: what changed in an original, and what becomes of it**
   - What: Compare each original from the commit it was copied at with `origin/main` of `pm-mcp-clients`, together with the styles and tokens it uses, its texts and its page of the design. Add every finding (`WR2-…`) and every decision of the design review (`DR-…`) that the landings of this epic's web plans name for such a part. One row each: what changed, why, and one of three answers: *carry over*; *already right or does not occur in the copy*, with the line; *stays the host's*, with the reason. The test for the last one is the package's own: does a second host need it? The four controls copied from Audit Notary are looked at for the same defect, not compared line by line.
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css
   - Persona: plan-marshall:persona-implementer
   - Done when: every extracted part of the table above has at least one row, also the unchanged ones; every row has an answer; the list stands in the body of the pull request, not in a page of the repository (evidence order: `none`).
2. **`ui-base`: controls, mechanisms and measures**
   - What: The rows *carry over* for the eight controls, the mechanisms, `tokens.ts` and `structure.css`. In the form of the package: runes, its tokens, its texts, its ports for icons and keys. A repair that changes a control's interface is written down as a change for both hosts.
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css
   - Persona: plan-marshall:persona-implementer
   - Done when: each carried repair has a test or a gate that fails before it; the word "workflow" occurs nowhere in `ui/base/src` and no import leaves `ui/base` (evidence order: `test-first`).
3. **`workflow-ui`: the viewer**
   - What: The rows *carry over* for `UnitFlow`, `UnitOutline`, `UnitPath`, `UnitText`, `UnitView`, `Findings` and `WorkflowIcon`. Expected from the agreed design: a unit of more than twelve steps is a list, in the order of its template (PLAN-43, plan C, 6); the ways of a unit and the folding of what only another outcome leads to (plan E, 6); the structure is drawn or says why not (WR2-245, WR2-246, WR2-257, WR2-258). What belongs to a plan of `pm-web-app` stays there: rounds, times, tasks, "Jump to now". Edges between states are outside the scope of the viewer today (`ui/workflow/doc/requirements.adoc`, _Out of scope_): if plan E 6 was built with them, this is a question to the operator before anything is built. The neutral example gets a unit of more than twelve steps, so that the tests and gates see one.
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css
   - Persona: plan-marshall:persona-implementer
   - Done when: each carried change has a test or a gate that fails before it; the word test finds no word of a host (evidence order: `test-first`).
4. **Texts, looks and gates**
   - What: (a) The texts of both packages, `en` and `de`, follow the words this epic settled, the form of German acts among them. (b) The two copies of the token values of `pm-web-app` are taken again from its `main`, with the new commit in the page that names it; `missingTokens` still finds none in either host. (c) The gates also look at the widths the web review found broken: `320`, `390`, `768` and `1024`, beside the ones there are.
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css
   - Persona: plan-marshall:persona-module-tester
   - Done when: the gates pass in both token sets, light and dark, at every width; a planted overflow at `390` fails them, shown once and not kept (evidence order: `test-first`).
5. **The pages, and the note for what is extracted next**
   - What: (a) The requirements, design and types pages of both packages say what is built; the tables _Where each control comes from_ and the donors' commits are brought up to date. (b) One message to the orchestrator of that repository, for its PLAN-UI-4, PLAN-UI-5 and `PM-2`: which originals changed that are not extracted yet (`ProcessDesigner`, `Dialog`, `Tabs`, `RowMenu` and the others), at which commit to read them, and which findings are already repaired there.
   - Skills: pm-documents:ref-asciidoc, pm-documents:ref-documentation
   - Persona: plan-marshall:persona-documenter
   - Done when: `verify-links` finds no broken link; each page names a commit that exists; the message is filed with the landing (evidence order: `none`).

## Standing Constraints

- **Runner:** `/land-spec` of `cui-workflow`; its `AGENTS.md`, `CLAUDE.md` and `.claude/skills/land-spec/SKILL.md` govern builds, gates, review and merge. Where this spec disagrees with them, they win.
- **`pm-mcp-clients` is read only,** with `git show origin/main:…` after a fetch. A defect found in the original is named in the landing message, not repaired there.
- **Not a copy of files.** The packages have their own interfaces; what is carried is the behaviour and the look.
- **Both hosts count.** Nothing is carried that makes Audit Notary's look worse; its token set runs in every gate.
- **Everything there is public under Apache-2.0,** and later goes to Maven Central. The originals are proprietary; the owner has allowed the user interface to leave (ADR-0003 there; _What leaves the product_ in `module-structure.adoc` of `plan-marshall-documentation`). Only parts of the two packages are carried: no mascot, no brand mark, no text or name of the product, no screenshot of the app.
- **Already owned by its PLAN-UI-5 and not done here:** `UnitText` scrolls the page (deliverable 7); the names of states and acts resolved by the host (8). Its PLAN-UI-4 owns the Tab boundary of the overlay.
- **From the owner of the viewer, 2026-12-28** (`inbox/archive/`, sender `workflow-implementation`): `UnitPath` is a part of `UnitFlow` and `UnitOutline` and not exported; the browser types follow the records of the REST interface since pull request 55 there (class of an outcome, a missing entry, `arguments` beside `parameters`, field types in capitals), so read `ui/workflow/src/lib/contract/types.ts` again. The orchestrator there takes this plan as a hand-over and stages it under a name of its own; the completed plan goes to the inbox of `workflow-implementation`.
- **No new dependency.** No release: `.github/project.yml` is not touched.
- **Web skills (the operator, 2026-11-29):** before the first change to a Svelte file load `svelte-core-bestpractices`, before the first change to HTML, CSS or client code `modern-web-guidance` (only `search` and `retrieve`, with `DISABLE_TELEMETRY=1`). The packages are runes only, so the exception of `pm-web-app` for stores does not hold there.
- At most 90 changed files in a pull request; the estimate is 60. Above it, Deliverable 2 with its part of 4 and 5 is one part, 3 with the rest the other.
- Zero open Sonar findings on the new code. Sonar reads no `.svelte` file there, so tests, lint and gates are what checks a component.

## Claim Labels

- OBSERVED: the parts, their originals and the commits in the table — read 2026-12-27 in `ui/base/doc/design.adoc` (_Where each control comes from_) and `ui/workflow/doc/types.adoc` (lines 16 to 18, 232 to 244)
- OBSERVED: since `4d4c56ba` `FlowRail.svelte` lost one key function and `TextArea.svelte` gained 18 lines for dictation; `OutlineTree`, `WorkflowValidationResults`, `CountBadge`, `Field` and `FieldError` are unchanged — `git diff` at `f4097ee1f`, 2026-12-27
- OBSERVED: `pm-web-app` uses no artifact of `cui-workflow` yet, and `PM-2` is staged in no epic of `pm-mcp-clients` — read 2026-12-27
- OBSERVED: their PLAN-UI-4 and PLAN-UI-5 are parked until `PM-2` has landed — `queue-view.md` there, 2026-12-27
- HYPOTHESIS: the changes of this epic to the extracted parts fit into 60 files — confirm from the list of Deliverable 1 (verify-at-outline)
- HYPOTHESIS: the list for large units is useful to a second host and so belongs into the viewer — confirm in Deliverable 1 with the test of the second host (verify-at-outline)

## Expected Surface

All paths are in `cuioss/cui-workflow`.

- OBSERVED: `ui/base/src/lib/`
- OBSERVED: `ui/base/src/catalogue/`
- OBSERVED: `ui/base/src/test/tokens/pm-web-app.css`
- OBSERVED: `ui/base/gates/catalogue.spec.ts`
- OBSERVED: `ui/base/doc/`
- OBSERVED: `ui/workflow/src/lib/`
- OBSERVED: `ui/workflow/src/pages/`
- OBSERVED: `ui/workflow/src/test/tokens/pm-web-app.css`
- OBSERVED: `ui/workflow/gates/pages.spec.ts`
- OBSERVED: `ui/workflow/doc/`

## Dependencies and Sequencing

- Depends on: PLAN-UI3-5, PLAN-UI3-6, PLAN-UI3-7, PLAN-UI3-8, PLAN-UI3-9, PLAN-UI3-10, PLAN-UI3-11, PLAN-UI3-12, PLAN-UI3-13, PLAN-UI3-23, PLAN-UI3-24, PLAN-UI3-28, PLAN-UI3-30, PLAN-UI3-31
- The web plans of this epic. PLAN-UI3-13 hands over the list of changed originals; PLAN-UI3-23 changes their syntax afterwards and adds to it.
- Before `PM-2`: then the web app takes packages that already look as it does, and each repair is made there once.

## Hand-Off Command

When the web plans have landed, this file is read again, completed and handed to the orchestrator of `cui-workflow`, which stages it in its epic `workflow-implementation` under a name of its own. The command is then given from there; no command is given from this repository.

## Write-Boundary

The plan implementing this spec edits source of `cui-workflow` only and nothing in `pm-mcp-clients`. It never creates, edits, or deletes any file under an `.plan/orchestrator/`, with the one exception of its own `inbox/{sender}-{seq}` message through the inbox verb; the exception's qualifiers and the sole sanctioned write mechanism are stated in `persona-plan-orchestrator/standards/orchestration-model.md` § Ledger Write-Boundary.
