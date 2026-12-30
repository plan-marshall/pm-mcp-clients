# PLAN-1: The visual assessment of the whole web app, and the plans that follow from it

epic: ui-improvements-2
workstream: WS-03

> Staged plan spec, **CLAUDE CODE ONLY**. Staged 2026-12-13 on the operator's word: neither a `/plan-marshall` plan nor a runbook lane. It is a direct
> Claude Code session in its own worktree, because the work is looking at the running app in a browser and judging it, which a lane cannot do. The
> queue row is `parked` on purpose: `next` never emits a parked row, and the queue's `lane` vocabulary (`plan-marshall`, `runbook`) has no
> value for this form, so the row's `lane` field is not meaningful here (see `epic.md` § Queue annotations). This spec is SELF-SUFFICIENT.
> **It changes no source file of the web app**: its outputs are one document and the inbox messages that make the orchestrator stage plans.

## Objective

Look at the current web app as a person sees it, in the browser, and assess it in full: layout and hierarchy, density, how elements are
separated, colour and contrast, typography, spacing and alignment, the empty, loading and error states, the responsive behaviour, the language
(`en` and `de`, text that overflows or breaks), and consistency with the design under `doc/design/web-app/`. In addition, answer three named questions
the operator has already put: the live/connection badge (PLAN-4 removes it: check what the top bar looks like without it), the list types and
how they separate their elements (PLAN-5 fixes them: feed it every list found, with the Audit Notary web app at `http://127.0.0.1:5173/` as the
visual reference, page `…/isms/documents/01JZB3E5G7J9M1P3R5T7W9Y1B4`), and the keyboard (PLAN-2: what a person can and cannot do without a mouse).
Every finding that deserves work leaves as a message to the orchestrator, which stages one plan per cluster of findings.

## Deliverables

1. **The app is running, and the walk is planned**
   - What: start the mock runtime and the web app on the standing ports (`pm-mock-runtime/start.sh`; mock web `21930`, app `21931`; never stop or reuse a process this session did not start, port `5173` belongs to the Audit Notary app while it runs); list every route of the app from `pm-web-app/src/routes` and `lib/shell/nav.ts` (the rail, the bottom bar, the palette's destinations, the routes only a link reaches) into the walk list; use a scenario of the mock that has content for each view (`pm-mock-runtime` scenarios; the `showroom` view and `showroom.spec.js` show the pieces side by side). Use the browser tools (Claude in Chrome) to look; save screenshots only under `.plan/temp/ui-visual-assessment/`, which is not tracked.
   - Persona: plan-marshall:persona-integration-tester
   - Skills: none
   - Done when: the walk list in the document has one row per route with the scenario used; a route that cannot be reached with the mock is named with the reason (evidence order: `none`).
2. **The general walk: every route, three widths, two languages, two themes**
   - What: each route at 1440, 1024 and 390 px, in `en` and `de`, light and dark, loaded, empty and in an error where the mock can produce one. For each: what is wrong or weak, where (a view and what is on screen), how bad (`blocker` — unusable or unreadable; `major` — a person is confused or cannot tell things apart; `minor` — rough; `polish`), and a screenshot name. Judge against the design (`doc/design/web-app/*.adoc`, `theme-readability.adoc` for contrast) AND against plain reading: a design that says so and a screen that looks wrong are both findings; say which. Do not report a taste as a defect: a finding names what a person cannot do, cannot tell, or has to guess.
   - Persona: plan-marshall:persona-integration-tester
   - Skills: none
   - Done when: every walk-list row has a verdict of `ok` or one or more findings, and the count of rows, findings and screenshots is stated (evidence order: `none`).
3. **The three named questions**
   - What: (a) the badge: where it sits today, what the top bar looks like at each width, and what its removal leaves (gaps, the machine chip, the search button); (b) the lists: every list type of the app (markup families and their views: the reports' groups and cards, the work list columns, tables, key-value lists, settings rows, the explorer, the inbox, the palette's results, the chat transcript), how each separates its elements today, and the Audit Notary reference page as the benchmark: what makes it read as separate; (c) the keyboard: with the mouse put aside, the path of a workday (open the app, search, open an item, act on it, close it, switch lens) and where it breaks: what has a visible focus, what has none, what a Tab reaches in what order, what Escape does. These answers do not duplicate PLAN-4, PLAN-5 and PLAN-2: they are the observed ground the three plans are checked against; a list type or a binding the plans missed becomes a finding.
   - Persona: plan-marshall:persona-integration-tester
   - Skills: none
   - Done when: each of (a), (b), (c) has its own section with screenshots named and one verdict: "the plan covers it" or the gap it leaves (evidence order: `none`).
4. **The assessment document**
   - What: write `doc/claude_review/ux/visual-assessment-2026-12.adoc` (new; the folder holds the other reviews and links in its `README.adoc`): scope and method, the walk list, the findings table (id `VA-NN`, view, severity, finding, evidence, proposed fix in one sentence, files it would touch), the three named sections, and a summary of how many findings per severity and per view. Findings are numbered once and never renumbered. State plainly what was not looked at and why.
   - Persona: plan-marshall:persona-documenter
   - Skills: pm-documents:ref-asciidoc
   - Done when: every finding of the walk is in the table with an id; the document validates against the AsciiDoc rules of the repository (evidence order: `none`).
5. **The plans follow: findings go to the orchestrator**
   - What: group the findings into clusters that a plan of at most 6 deliverables can fix (by view or by kind, not by severity alone; a `blocker` or a `major` is in a cluster of its own or leads one). For each cluster, write ONE message with the orchestrator's inbox verb (`orchestrator inbox write --slug ui-improvements-2 --sender-type plan --sender-id claude-ui-visual-assessment --kind finding --payload-file …`, the payload staged with the `Write` tool first): the cluster's name, the finding ids, what a person sees, the proposed deliverables with their `Done when`, the expected surface (full repo-relative paths, swept against the tree), and the evidence. Findings already owned by PLAN-2, PLAN-3, PLAN-4 or PLAN-5 are named there and not repeated; a finding that belongs to a plan's spec is sent as a fold into it. Findings the register of `epic.md` already holds (`doc/claude_review` ids, the open defects A to F) are cross-referenced, never re-filed. The orchestrator drains the messages with `analyze` and stages the plans; this session stages nothing itself.
   - Persona: plan-marshall:persona-implementer
   - Skills: none
   - Done when: `orchestrator inbox list --slug ui-improvements-2` shows one `valid` live message per cluster, and the document of Deliverable 4 maps each finding id to its cluster message (evidence order: `none`).
6. **The pull request**
   - What: commit the document and its README row from the session's own worktree (branch from `origin/main`), open the pull request; it contains no source of the web app, so the build gate is `./mvnw verify -Ppre-commit` only for the document rules. The merge follows `CLAUDE.md` (Git Workflow): outside a `/plan-marshall` or runbook run the operator's word merges.
   - Persona: plan-marshall:persona-documenter
   - Skills: pm-documents:ref-asciidoc
   - Done when: the pull request is open, green, and its body names the finding counts and the cluster messages (evidence order: `none`).

## Standing Constraints

- **Claude Code only.** This plan is run by a Claude Code session started by the operator in its own worktree (`.plan/local/worktrees/1-ui-visual-assessment`, created from `origin/main` upfront, with `.plan/execute-script.py` copied in). It is never emitted as `/plan-marshall` or a runbook lane, and `next` does not select it. The operator starts it and says when it is running.
- **Looking, not fixing.** No file of `pm-web-app`, `pm-api` or `pm-web-e2e` is changed; a fix, even a one-line one, is a finding. The only repository files written are the document and its README row.
- **Evidence.** Every finding names the route, the width, the language, the theme and a screenshot file name in `.plan/temp/ui-visual-assessment/`. A finding that only one setting shows says which. A claim of the design is quoted with its file and line.
- **The reference is another project's app.** The Audit Notary web app is looked at, never read for code and never modified; if `127.0.0.1:5173` is not that app when the session runs (check the page title and the route), say so in the document and use the operator's description of it instead. Never submit a form, never change data there.
- **Own processes only.** Stop only the mock and the dev server this session started, by process id; never the port `5173` process.
- **Language.** The document is English; German strings are quoted as they appear.
- The merge rule and the commit trailer of `CLAUDE.md`: commits end with `Co-Authored-By: plan-marshall <noreply@cuioss.de>`; no generator footer in the pull request body. ZERO Sonar findings is moot (no code), and is stated as `sonar_open_new_issues=n/a`.
- Write-set discipline: the main checkout is never edited; work only in the session's own worktree. Under `.plan/orchestrator/` this session writes only its own inbox messages, through the inbox verb.

## Claim Labels

- OBSERVED: the web app's routes live under `pm-web-app/src/routes` and its navigation in `pm-web-app/src/lib/shell/nav.ts` and `NavRail.svelte`; the views are `pm-web-app/src/lib/views/*.svelte` (about 25 of them) — read at `1d1e0295`
- OBSERVED: the design of the web app is `doc/design/web-app/*.adoc` (index `README.adoc`); contrast is `theme-readability.adoc`; earlier reviews are `doc/claude_review/ux/` (`analysis`, `findings`, `plan`, `proposals`, `verification`) — read at `1d1e0295`
- OBSERVED: a Vite server listens on `127.0.0.1:5173` on the operator's machine (`lsof` at `1d1e0295`); the operator names it as the Audit Notary web app
- HYPOTHESIS: the mock runtime has a scenario with content for every view; a view with none cannot be assessed filled — confirm in `pm-mock-runtime/src/main/resources` scenarios and `StandardScenariosTest` (verify-at-outline); a missing scenario is a stated gap, never a reason to guess
- HYPOTHESIS: the browser tools can drive both themes and both languages from the app's own controls (the rail foot) without a code change — confirm in the first route walked
- Verify-first clause: before Deliverable 5, re-read the register in `epic.md` § Open Defects (items B and C) and the specs PLAN-2, PLAN-4 and PLAN-5: a finding they already hold is cross-referenced, not filed again.

## Expected Surface

- OBSERVED: `doc/claude_review/ux/visual-assessment-2026-12.adoc` (new)
- OBSERVED: `doc/claude_review/ux/README.adoc` [append]

## Dependencies and Sequencing

- Depends on: none
- Overlaps with: none on the surface (it changes no source). It reads the app as PLAN-2, PLAN-4 and PLAN-5 will change it: run it BEFORE they land to see the current state, or after to see the result, and say which in the document's method section; the operator decides the order.
- Adjacent to: the earlier reviews in `doc/claude_review/ux/` (not re-done; cross-referenced).

## Hand-Off

Not a command of a lane. The operator opens a Claude Code session in a new worktree and gives it this spec's path:

```text
.plan/orchestrator/ui-improvements-2/plans/PLAN-1-ui-visual-assessment.md
```

The orchestrator never emits this plan and never launches it; the row stays `parked` until the operator says it is running, and is transitioned to `shipped` by `analyze` when the session's landing message arrives.

## Write-Boundary

The session implementing this spec touches only the files its Expected Surface names. It creates and edits NO file under `.plan/orchestrator/` other than its own
`inbox/{sender}-{seq}` messages — the orchestrator owns every other ledger write — and reports its outcome through its PR and its inbox
messages. The inbox exception's qualifiers and the sole sanctioned write mechanism are stated in
`persona-plan-orchestrator/standards/orchestration-model.md` § Ledger Write-Boundary.
