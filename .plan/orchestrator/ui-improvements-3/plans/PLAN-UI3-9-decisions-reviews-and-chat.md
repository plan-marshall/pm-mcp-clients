# PLAN-UI3-9: Decisions, reviews and what waits

epic: ui-improvements-3
workstream: WS-05

> Staged plan spec for the runbook lane, cut on 2026-12-27 on the operator's word ("yes" to cutting and staging the web and terminal plans).
> Sources: the two reviews in `.plan/archived-orchestrators/ui-improvements-2/reviews/`, the agreed design in `doc/design/`, the decisions in `.plan/orchestrator/ui-improvements-3/epic.md`. Where each finding sits in the code: `.plan/orchestrator/ui-improvements-3/located/`.

## Objective

The screens where a person answers. Today the question can change under the hand, votes come without their reasons, and a review can stage a plan under the wrong item.

## Deliverables

1. **A decision that ends while it is open**
   - What: It stays, says who answered what, and the next one comes on a click. The report of a closed decision opens that decision; the addresses of a project's, a start's and the machine's decision are known.
   - Findings:
     - WR2-010 (major): opened decision that someone answers elsewhere: The opened decision vanishes and another one stands in its place, its title in focus, its recommended options chosen and "Decide" ready.
     - WR2-117 (minor): line after a decision: After deciding, the next decision opens at once and "Decided: Merge main into the branch" stands directly over its title "Delete published v1 endpoints?".
     - WR2-118 (minor): decision answered elsewhere: The line reads "answered in the web app: 2", over the list or over another decision.
     - WR2-120 (minor): after "None fits": The new decision "(asked anew)" opens without a word that the old one was closed.
     - WR2-119 (minor): link to a decision that was answered: Opened after it was answered, Q-007 shows a red cross and "There is no such decision".
     - WR2-226 (minor): /reports, "Show the details" of "Q-009 was answered on the iPad": The report leads to the plain list "Decisions" with three other questions.
   - Handed over by `ui-improvements-2` on 2026-12-29, read again in the code at `fea1e09e3`:
     - A decision that ended `cancelled`, because its scope ended, is told as answered (`DecisionView.svelte:1151-1164` knows `withdrawn` only).
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css
   - Persona: plan-marshall:persona-implementer
   - Done when: each finding above has a test that fails before its repair and passes after it, or one line in the landing that says why none can or that the finding is not true; the documents of the design say what the client shows (evidence order: `test-first`).
2. **What a decision is about**
   - What: Title and mark in the row and the head, the votes with their reasons, evidence with the client's words from a closed list of keys.
   - Findings:
     - WR2-036 (minor): What waits, decision rows: A decision row carries the mark of its plan, epic or project and the plan's title, with no reason and no question.
     - WR2-106 (minor): list row beside or without an opened decision: The project stands in the group head and again in line two; the plan stands in the tag and in "pm-mcp-clients › fix-relay".
     - WR2-107 (minor): subject tag and evidence of a decision; words in dialogs and chat: The German page shows "plan fix-relay", "setup of pm-mcp-clients", "machine mock-machine" and, under "Belege", "Lines", …
     - WR2-108 (minor): options with votes: "clear majority" stands on both options, also on the one with 1 of 3 votes; in Q-009 "split" stands three times.
     - WR2-109 (minor): recommended option, the reason against it: Above the options "Recommended by implement: Rebase onto main", in the option "Against it (implement): the branch was pushed…".
     - WR2-110 (minor): options with votes: Who voted, with which model, reason and own estimate is served but nowhere to be opened.
     - WR2-113 (minor): decision of the machine: "None fits: let the plan think again" though no plan asks; the machine's question also stands in the group and path of pm-mcp-clients (served so).
     - WR2-115 (minor): head of a setup's decision: Only "setup of pm-mcp-clients" and the time; the step that asks is missing.
     - WR2-317 (polish): waiver request: The heading starts in lower case with the kind word: "plan fix-relay asks for a waiver".
     - WR2-318 (polish): own words: "In my own words" stands twice in a row, as button and as label.
     - WR2-137 (minor): acts of a decision on the smallest width: "Nichts passt: lass den Plan neu überlegen" is wider than the content and cut at the right edge of the window.
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css
   - Persona: plan-marshall:persona-implementer
   - Done when: each finding above has a test that fails before its repair and passes after it, or one line in the landing that says why none can or that the finding is not true; the documents of the design say what the client shows (evidence order: `test-first`).
3. **Decisions in parts and in own words**
   - What: One part at a time with the answers so far, the recommendation below the options, own words kept beside the reading, and a decision that cannot be undone is restated first.
   - Findings:
     - WR2-114 (minor): decision in three parts: All three parts stand open at once, 900 to 1300 px long, each preselected; no line of the answers so far.
     - WR2-140 (minor): answer in own words, the read-back: "I understood: Rebase onto main", but the words of the person are gone from the page.
     - WR2-316 (polish): costly or irreversible decision: "Show the recommendation" and its sentence stand above the options.
     - WR2-319 (polish): option cards at 1440: "recommended" takes half of the card's first line; the label breaks into three lines: "At the first / start of the / new release".
     - WR2-387 (major): An answer that cannot be undone is sent on the first press: The page says "cannot be undone".
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css
   - Persona: plan-marshall:persona-implementer
   - Done when: each finding above has a test that fails before its repair and passes after it, or one line in the landing that says why none can or that the finding is not true; the documents of the design say what the client shows (evidence order: `test-first`).
4. **Reviews**
   - What: _Edit_ names the finding, the field is seen, the chat about a finding opens inside the review, and a drafted plan is staged only under its own item.
   - Findings:
     - WR2-009 (major): "Edit" of a finding: "Edit" on a finding opens a field that asks "What should change in the drafted plan?" ("Was soll sich am Entwurf des Plans ändern?").
     - WR2-131 (minor): "Edit" of a finding, its field: The field opens at the end of the scrolling part, under the always open "Why do you drop it?".
     - WR2-327 (polish): review of the watches: With everything decided one item says "watch", the other "kept".
     - WR2-329 (polish): facts of a finding: The text of "Rules" starts 8 px lower than its label and has a line under it, "Origin" and "Proposal" have neither.
     - WR2-382 (major): "Chat" in a review opens behind the dialog: Nothing visible happens on the press. Built by PLAN-3 (#1040); only the proof is left.
   - From the landing of PLAN-3 of `ui-improvements-2` (#1040, read there at `f1ad6ba00`, not run):
     - (minor) Replies that arrive while the chat of a review is hidden are not counted on its act, against `chat.adoc:72`: `FindingsReviewModal.svelte` never calls `setVisible`, and its act has no `CountBadge`.
     - (minor) A read of the review after _Accept_ in the chat has no order against an act (`EpicView.svelte:987-990`, `:826-835`): _Keep_ or _Drop_ pressed meanwhile shows as open again until the next read.
     - (minor) The mark `changed in the chat` is lost when the review is closed (`FindingsReviewModal.svelte:177-178`, `:278`), against `chat.adoc:168`. The contract has the member since documentation #314: PLAN-UI3-29, deliverable 1.
     - (minor) The mock: the third reply of every chat of an epic proposes a change of the draft, in a review too; the chat of an item proposes `watch` without a trigger, against `work-actions.adoc:375`.
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css
   - Persona: plan-marshall:persona-implementer
   - Done when: each finding above has a test that fails before its repair and passes after it, or one line in the landing that says why none can or that the finding is not true; the documents of the design say what the client shows (evidence order: `test-first`).
5. **What waits**
   - What: One row, one reason; the ways to a credential and to a bundle of the machine; an error and a title of the right size.
   - Findings:
     - WR2-282 (polish): What waits, machine rows: The machine rows say one word up to three times: "Aufräumen · !
     - WR2-291 (polish): What waits, the page's title: "What waits" is about 18 px high; "Settings", "Projects", "Reports" and "Decisions" are 28 px.
     - WR2-299 (polish): What waits, the panel of a failed read: Sign, title, sentence and button stand in the left part of the wide panel, centred on a column of about 500 px; the right half stays empty.
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css
   - Persona: plan-marshall:persona-implementer
   - Done when: each finding above has a test that fails before its repair and passes after it, or one line in the landing that says why none can or that the finding is not true; the documents of the design say what the client shows (evidence order: `test-first`).
6. **A typed answer is not lost without a question**
   - What: Left by PLAN-UI3-10 (WR2-033, read at `0210c599f`): the guard of the decision view knows the notes only (`DecisionView.svelte:835`, `noteUnsent` over `partNotes`), so an answer typed under "In your own words" (`ownWordsTexts`) goes with the next click in the rail. And _Close_ of a decision opened in place on a plan's page (`PlanView.svelte`, `closeInPlace`) asks nobody, although `components-fields.adoc:115` says that closing asks.
   - Skills: pm-dev-frontend:javascript
   - Persona: plan-marshall:persona-implementer
   - Done when: with a typed answer, with a typed note, and with both, leaving by the rail and by _Close_ in place asks once; _Stay_ keeps the text, _Leave_ goes on once; an answered decision asks nothing (evidence order: `test-first`).

### Settle first

- **A closed decision can be read** (D-1, answered by documentation #303, `01-processes-and-transport.adoc`): `GET` of a decision goes on answering `200`, read only, with `status` (`answered`, `withdrawn`, `cancelled`), its parts, options, closure reason and closing `answer`. The page shows the question, the answer, who answered and when; the id alone only after `target_not_found` (deleted by cleanup) or `scope_not_found` (an entry no longer pending). The mock serves closed decisions.
- **The machine has no decision any more** (#303): `/api/v1/machine/decisions` goes from the mock (`MockRuntimeEngine.java:3288`, `running-work.json:173,9330`) and from `client.test.ts:452` and `attention.test.ts:144`; deliverable 1 loses "the machine's". `reports.adoc:202` and `04-console.adoc:167` follow. A chat below `/machine` stays refused.
- Which item a drafted plan belongs to is served since documentation #314 (PLAN-UI3-29, deliverable 1): the act is off only where an answer names no item.
- The address of a decision does not name the kind of its scope, so a plan and an epic of one id share it: the web app's own address gets the kind.
- Since PLAN-UI3-6 `SideColumn` no longer scrolls: its content needs `flex: 1 1 auto; min-block-size: 0`.
- **The chat of a review, `ChatPanel` and WC-220 are done** by PLAN-3 of `ui-improvements-2` (#1040). WR2-382 is settled there: check it, build nothing twice.

## Standing Constraints

- **Runner (the operator, 2026-12-30):** the runbook lane, `/plan-marshall:runbook-lane`; its contract governs setup, builds, gates, reviews, merge and landing. It does not say two things, so they stand here:
  - **More than one pull request.** Where this spec names several, or the count passes the limit below, each part is a pull request of its own that builds alone and passes every gate before it merges. The next one is a new branch from the `origin/main` that holds the one before, in the same worktree. The landing message is filed once, after the last part, and names every pull request. How to cut: `.claude/skills/land-spec/SKILL.md`, _Setup_, the passage on the limit of files.
  - **The browser suite.** Where `pm-web-app` or `pm-web-e2e` changed, `verify -Pe2e -pl pm-web-e2e -am` is a gate too, with the ports of this spec as goals (`-Dpm.mock.webPort=… -Dpm.web.port=…`): the build server drops environment variables.
- **At most 90 changed files** in a pull request; the estimate is 55, one pull request. Count at the setup and again before the pull request; above 90, split by deliverable so that each part builds alone.
- **The located lines are leads.** They were read at `a279b859f`, before other plans of this epic landed: read each place again, and look at the screen in both languages before repairing what was only read. A finding that is already repaired is named in the landing with the line that proves it.
- **A decision wins over a finding's proposal:** _The collected questions, answered_ and _From the landing of PLAN-43_ in `epic.md`. What the design does not say is a question to the operator, not a choice of the run.
- **The client writes the words,** the runtime serves a key with its values. Where only the mock was changed because a real runtime does not serve it yet, the landing lists the member as an ask to core or the daemon; nothing is filed there without the operator's word.
- **Texts belong to both clients:** a changed key is searched in `pm-web-app` and `pm-operator`, and the tests of both follow. German acts in the du form; words for leaving stay.
- **Ports:** mock web `21090`, app `21091`. Never stop or reuse a process this worktree did not start.
- **No new dependency or plugin.** Java 25, no generic exception caught or thrown, JUnit 5 only, input from `Generators`; no timer wait in a test; `svelte/store` stays the state model; no shim and no second spelling.
- **The theme audit runs on `main` only,** so no check of a pull request sees it break (#1017 did, #1019 repaired it). Run `npm run test:theme` in `pm-web-e2e` before each pull request that changes a view's layout, its first screen or its colours, and correct its steps in the same pull request.
- **Zero open Sonar findings** on the new code; `sonar_open_new_issues=N` in the landing message (`unknown` for a failed read, never `0`). A dismissal only on the operator's selection.
- **Web skills (the operator, 2026-11-29):** load `svelte-core-bestpractices` before the first change to a Svelte file and `modern-web-guidance` before the first change to HTML, CSS or client code (only `search` and `retrieve`, with `DISABLE_TELEMETRY=1`). Where they disagree with this repository, the repository wins.
- **Parts copied by `cui-workflow`** (rule 7 of the epic) that change here are named in the landing, each with its finding or decision.
- The main checkouts are never edited; work only in the session's own worktree and branch. Other plans run at the same time.

## Claim Labels

- OBSERVED: each finding was seen on a screen by the review of 2026-12-26 — read in `findings.md` of the review
- HYPOTHESIS: the cause and the files of each finding — read by sub-agents at `a279b859f`, not run; confirm at the lines in `located/` (verify-at-outline)
- HYPOTHESIS: the size is as the Standing Constraints estimate it: about 55 files — confirm by counting at the setup (verify-at-outline)

## Expected Surface

The unit test beside each named part belongs to it. New files are named in the deliverables.

- HYPOTHESIS: `pm-web-app/src/lib/views/DecisionView.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/DecisionView.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/views/InboxView.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/InboxView.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/views/EpicView.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/EpicView.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/views/PlanView.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/PlanView.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/views/ReportsView.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/ReportsView.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/components/RadioGroup.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/RadioGroup.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/components/CheckGroup.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/CheckGroup.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/components/EvidenceView.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/EvidenceView.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/components/FindingsReviewModal.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/FindingsReviewModal.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/stores/attention.ts`
- HYPOTHESIS: `pm-web-app/src/lib/stores/attention.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/utils/reportDetail.ts`
- HYPOTHESIS: `pm-web-app/src/lib/api/decisionAddress.ts`
- HYPOTHESIS: `pm-web-app/src/lib/routes.ts`
- HYPOTHESIS: `pm-web-app/src/lib/routes.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/api/client.ts`
- HYPOTHESIS: `pm-web-app/src/lib/api/client.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/stores/runtime.ts`
- HYPOTHESIS: `pm-web-app/src/lib/stores/runtime.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/utils/reviewProposal.ts`
- HYPOTHESIS: `pm-web-app/src/lib/utils/reviewProposal.test.ts`
- HYPOTHESIS: `pm-mock-runtime/src/main/java/de/planmarshall/mock/runtime/MockRuntimeEngine.java`
- HYPOTHESIS: `pm-mock-runtime/src/test/java/de/planmarshall/mock/DecisionsScenarioTest.java`
- HYPOTHESIS: `pm-mock-runtime/src/main/resources/scenarios/running-work.json`
- HYPOTHESIS: `pm-mock-runtime/src/main/resources/scenarios/reports-and-system.json`
- HYPOTHESIS: `pm-web-e2e/tests/decisions.spec.js`
- HYPOTHESIS: `pm-web-e2e/tests/inbox.spec.js`
- HYPOTHESIS: `pm-web-e2e/tests/control.spec.js`
- HYPOTHESIS: `pm-api/src/main/resources/messages/decisions.en.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/decisions.de.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/control.en.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/control.de.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/overview.en.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/overview.de.properties`
- HYPOTHESIS: `doc/design/shared/decisions.adoc`
- HYPOTHESIS: `doc/design/shared/work-actions.adoc`
- HYPOTHESIS: `doc/design/shared/reports.adoc`
- HYPOTHESIS: `doc/design/shared/needs-and-find.adoc`
- HYPOTHESIS: `doc/design/web-app/navigation.adoc`

## Dependencies and Sequencing

- Depends on: PLAN-UI3-4, PLAN-UI3-6, PLAN-UI3-29
- PLAN-UI3-29 brings the members deliverables 1 and 4 build on. The chat and the code audit's findings are in PLAN-UI3-30.
- It may run beside PLAN-UI3-7: they share five common files (`PlanView.svelte`, `client.ts`, `runtime.ts`, `routes.ts`, the mock engine), each in other places. Shares `DecisionView` and `runtime.ts` with PLAN-40, which has landed before PLAN-UI3-4 starts.
- PLAN-3 of `ui-improvements-2`, which changed the same views, has landed (#1040).

## Hand-Off Command

```text
/plan-marshall:runbook-lane plan=.plan/orchestrator/ui-improvements-3/plans/PLAN-UI3-9-decisions-reviews-and-chat.md
```

## Write-Boundary

The plan implementing this spec edits repository source and ITS OWN plan directory only. It never creates, edits, or deletes any file under `.plan/orchestrator/`, with the one exception of its own `inbox/{sender}-{seq}` message through the inbox verb; the exception's qualifiers and the sole sanctioned write mechanism are stated in `persona-plan-orchestrator/standards/orchestration-model.md` § Ledger Write-Boundary.
