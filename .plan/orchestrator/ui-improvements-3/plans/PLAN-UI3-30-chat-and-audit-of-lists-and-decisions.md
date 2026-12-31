# PLAN-UI3-30: The chat, and what the code audit found in lists, reports and decisions

epic: ui-improvements-3
workstream: WS-05

> Staged plan spec for the runbook lane, divided from its first plan on 2026-12-30 on the operator's word ("at most 6 deliverables (sof-cap). If necessary create additional plan").
> Sources: the two reviews in `.plan/archived-orchestrators/ui-improvements-2/reviews/`, the agreed design in `doc/design/`, the decisions in `.plan/orchestrator/ui-improvements-3/epic.md`. Where each finding sits in the code: `.plan/orchestrator/ui-improvements-3/located/`.

## Objective

A chat keeps what was proposed and who wrote it, its reply keeps the focus while it streams, and the lists of work, epics and reports refresh and count truly. Cut out of PLAN-UI3-8 and PLAN-UI3-9 on 2026-12-30.

## Deliverables

1. **The chat**
   - What: What became of a proposal, who wrote, and what can be named.
   - Findings:
     - WR2-143 (minor): chat, a second proposal: The first proposal ("a test per transport", with its diff and its acts) disappears when the second one comes.
     - WR2-144 (minor): chat, a message sent from another device: "Sent from the phone." stands under "You" like a message typed here.
     - WR2-145 (minor): chat, reference list after "#": "See #" gives "Refer to / Nothing matches." although nothing was typed to match and the plan has tasks (TASK-001 to 003 in its view, TASK-4 in the chat).
     - WR2-324 (polish): spaces in the chat: "Hide the chat" stands alone in a row of 90 px above the head, not in it.
     - WR2-325 (polish): chat of a decision: The chat's head says "Q-007" and again "decision Q-007", never "Resolve rebase conflict".
     - WR2-326 (polish): card of a proposed change: "a test per transport" stands as a turn and again in the card right below it.
     - WR2-330 (polish): chat after Accept: Two lines say the same: "applies after the current task" and "Revision from the chat queued · applies after TASK-3".
     - WR2-136 (minor): notice of a lost reply: "The reply was lost: {reason}", in German "Die Antwort ging verloren: {reason}".
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css
   - Persona: plan-marshall:persona-implementer
   - Done when: each finding above has a test that fails before its repair and passes after it, or one line in the landing that says why none can or that the finding is not true; the documents of the design say what the client shows (evidence order: `test-first`).
2. **What the code audit found in these files**
   - What: findings of `/ui-audit web code full` (2026-12-27, read at `fbf90c2ef`), given to this plan because it changes these files anyway. Each one in full, with lines, reason and expected behaviour: `.plan/orchestrator/ui-improvements-3/reviews/2026-12-27-web-code/findings.md`. Blockers and majors passed a second look; minor and polish were read once.
   - Findings:
     - WC-021 (major): Confirming own words and "none fits" can be sent twice, and the own answer is then told as answered elsewhere
     - WC-048 (major): A streaming reply loses the focus and the selection inside it on every delta, because its lists are keyed by token objects
     - WC-049 (major): A task or file chip of a chat that is not a plan's chat links to an address the app does not know
     - WC-132 (minor): A dependent part shows the wire value of the earlier answer
     - WC-133 (minor): Every reload of the decisions replaces the list by the skeleton
     - WC-134 (minor): The chat effect subscribes inside tracked reads and writes the state it reads
     - WC-136 (minor): Values that bypass the tokens
     - WC-137 (minor): More than one primary act can stand on the decisions page
     - WC-138 (minor): `localStorage` is written without a guard, and the DOM is found by test ids
     - WC-139 (minor): The reason a report of the address did not open is never taken away
     - WC-140 (minor): A reload of the list drops the older reports that were shown
     - WC-141 (minor): "Mark all shown read" stays active when the filter shows nothing
     - WC-142 (minor): A failed "mark read" after opening a report's plan, epic or project is never shown
     - WC-143 (minor): A departure this client caused is announced as "resolved in another client", and a page-1 re-read after "Show more" names a wrong item
     - WC-210 (minor): The button that loads earlier turns is labelled "Show it"
     - WC-211 (minor): The `#` reference list claims `listbox`/`option` but has none of their keys
     - WC-212 (minor): `Chat` keeps each store snapshot in deep `$state`
     - WC-213 (minor): Effects that only set state
     - WC-214 (minor): Values that bypass the tokens
     - WC-215 (minor): Words that do not come from the catalogue
     - WC-216 (minor): Scroll areas of a reply's code block and table are no keyboard stop
     - WC-217 (minor): Escape hides the chat without checking for an open composition. Left for `Chat.svelte`; the review dialog checks `isComposing` already.
   - From the landing of PLAN-3 of `ui-improvements-2` (#1040, read there at `f1ad6ba00`, not run):
     - (minor) `Chat.svelte:577-598`: when another item is chosen whose chat has an open proposal, it is announced as new, because `proposalSeeded` is not reset with the store.
     - (polish) `proposalAcceptLabel` and `proposalRejectLabel` have no caller; `acceptProposal` reads `/plans/{item id}` in vain (`chat/store.ts:383-391`, `:1455`); each item chosen with the chat open opens a chat on the server; `components-chat.adoc:32` lists `store` twice, names a `microphone` that does not exist and leaves out `project`; the comment at `EpicView.svelte:242-247` is stale; at 390 px the notice of a failed read lies under the chat.
     - To look at on the screen, with WC-049: the chips of a reply in the chat of a review or a draft; the chip of a plan may open behind the dialog.
   - The code audit, continued:
     - WC-218 (minor): An applied snapshot drops the older pages of a chat already loaded
     - WC-219 (minor): `loadOlder` repeats `fetchOlderPage` with a different end rule
     - WC-273 (polish): Small things in markup and words
     - WC-282 (polish): Leftovers
     - WC-283 (polish): Smaller deviations, one line each
     - WC-284 (polish): Two generators of the client turn id, one without the fallback the other documents
   - Handed over by `ui-improvements-2` on 2026-12-29, read again in the code at `fea1e09e3`:
     - Nine message keys of the decisions are read by no code and go: the list is finding L2-5 in `.plan/archived-orchestrators/ui-improvements-2/landings/PLAN-40.md` and the message it names. `decision.outcome.withdrawn` is read and stays. Search each in both clients first.
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css
   - Persona: plan-marshall:persona-implementer
   - Done when: each blocker, major and minor finding with a visible or reachable effect has a test that fails before its repair and passes after it; one of pure form is repaired where the plan changes the file; each one not repaired stands in the landing with its reason (evidence order: `test-first`).
3. **What the code audit found in these files**
   - What: findings of `/ui-audit web code full` (2026-12-27, read at `fbf90c2ef`), given to this plan because it changes these files anyway. Each one in full, with lines, reason and expected behaviour: `.plan/orchestrator/ui-improvements-3/reviews/2026-12-27-web-code/findings.md`. Blockers and majors passed a second look; minor and polish were read once.
   - Findings:
     - WC-004 (major): A moment of an earlier year is shown without its year
     - WC-010 (major): The work list column never refreshes its rows
     - WC-017 (major): Ended work: the pagination disappears when the filter matches nothing on the page
     - WC-018 (major): By epic: the filter's count says "No matches" while plans without an epic are listed
     - WC-019 (major): The epic's plan rows never show the staged plan's detail or the files in common, yet the filter matches on them
     - WC-075 (minor): Byte sizes ignore the interface language
     - WC-100 (minor): Font weights and one colour pair bypass the tokens; physical borders beside logical ones
     - WC-102 (minor): Results and errors that appear after an act are not announced
     - WC-106 (minor): A failed preview of the local changes has no way to read again
     - WC-107 (minor): A refused epic mark is named "!"
     - WC-108 (minor): The pull request panel shows a raw timestamp, sends a fixed bypass reason and names a class with no rule
     - WC-110 (minor): Two instruction panels of the start's decomposition share one text
     - WC-112 (minor): An epic without workstreams says "Nothing matches the filter." with no filter on screen
     - WC-113 (minor): A workstream opened by the filter still says it is folded
     - WC-114 (minor): By plan: the epic a plan belongs to is text, not a link
     - WC-115 (minor): By plan says "No active work in this project." while epics are active
     - WC-116 (minor): A background refresh of Ended work can drop a page click and blanks the rows on failure
     - WC-117 (minor): `ended` and `resource.state` decide the same thing differently
     - WC-118 (minor): The review chat's answers are not checked against the epic on screen; a failed process re-read is silent. The first half no longer applies: PLAN-3 (#1040) removed its three functions.
     - WC-119 (minor): `<main>` nested inside the shell's `<main>`
     - WC-120 (minor): Lists drawn as `div`s, an `aria-label` on a roleless `div`, headings out of order
     - WC-121 (minor): Row click is built a second time around `RowLink`, and the row's `href` is not the address the click writes
     - WC-122 (minor): The ended-work table has no phone form
     - WC-123 (minor): Values that bypass the tokens, and brand colour on a pull request
     - WC-124 (minor): A chip built by hand beside `Chip`
     - WC-125 (minor): Unkeyed `{#each}` over served lists
     - WC-126 (minor): State written inside effects where a derived value or the handler would do
     - WC-135 (minor): The completion report draws a second path in its body
     - WC-263 (polish): Small deviations in development and test support
     - WC-271 (polish): A button inside `role="status"`, and a status inside a status
     - WC-272 (polish): Literals on screen that are not catalogue texts
   - Left by PLAN-UI3-6, `.plan/orchestrator/ui-improvements-3/landings/PLAN-UI3-6.md`:
     - After an act of a row's menu in Running work the notice or failure stands at the bottom edge of the window, not under the project's head (`OverviewView.svelte:1878`, `WorkControlPanel.svelte:983` at `f1ad6ba00`).
     - Running work on the phone: the bottom bar fills in the remembered project and opens it instead of the list, and Back from a chosen project leaves the lens (`rememberedPlace.ts:235`, `OverviewView.svelte:939`). The list counts, as _The Phone_ in `navigation.adoc` says; line 225 of it follows, and choosing a project there pushes an entry.
     - An epic that cannot be loaded gets no focus: `epic-error` is missing in `findOpenedHeading`.
     - `navigation.adoc` says a list column draws no ground and no rule of its own; the overview's list and the plan beside its task draw both. Make one of them true.
     - "All three columns at 1440" has no browser test for a task's page; the plan and the epic ask for two or more only.
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css
   - Persona: plan-marshall:persona-implementer
   - Done when: each blocker, major and minor finding with a visible or reachable effect has a test that fails before its repair and passes after it; one of pure form is repaired where the plan changes the file; each one not repaired stands in the landing with its reason (evidence order: `test-first`).

### Settle first

- **A chip for a task or file without its plan is plain text;** the contract lets the runtime send the subject with it since documentation #314 (PLAN-UI3-29, deliverable 1). The link to `/plans?open=task:` goes with its test (WC-049).
- Since PLAN-UI3-6 `SideColumn` no longer scrolls: its content needs `flex: 1 1 auto; min-block-size: 0`.
- **The chat of a review, `ChatPanel` and WC-220 are done** by PLAN-3 of `ui-improvements-2` (#1040). WR2-382 is settled there: check it, build nothing twice.
- Since PLAN-UI3-6 the rows of an epic are `RowLink` with a `detail` line (test ids `epic-row-*`), and `WorkListColumn` has neither a width nor a media query of its own.

## Standing Constraints

- **Runner (the operator, 2026-12-30):** the runbook lane, `/plan-marshall:runbook-lane`; its contract governs setup, builds, gates, reviews, merge and landing. It does not say two things, so they stand here:
  - **More than one pull request.** Where this spec names several, or the count passes the limit below, each part is a pull request of its own that builds alone and passes every gate before it merges. The next one is a new branch from the `origin/main` that holds the one before, in the same worktree. The landing message is filed once, after the last part, and names every pull request. How to cut: `.claude/skills/land-spec/SKILL.md`, _Setup_, the passage on the limit of files.
  - **The browser suite.** Where `pm-web-app` or `pm-web-e2e` changed, `verify -Pe2e -pl pm-web-e2e -am` is a gate too, with the ports of this spec as goals (`-Dpm.mock.webPort=… -Dpm.web.port=…`): the build server drops environment variables.
- **At most 90 changed files** in a pull request; the estimate is 110, so **two pull requests**: deliverables 1 and 2 (about 65), then 3 (about 45). Count at the setup and again before the pull request; above 90, split by deliverable so that each part builds alone.
- **The located lines are leads.** They were read at `a279b859f`, before other plans of this epic landed: read each place again, and look at the screen in both languages before repairing what was only read. A finding that is already repaired is named in the landing with the line that proves it.
- **A decision wins over a finding's proposal:** _The collected questions, answered_ and _From the landing of PLAN-43_ in `epic.md`. What the design does not say is a question to the operator, not a choice of the run.
- **The client writes the words,** the runtime serves a key with its values. Where only the mock was changed because a real runtime does not serve it yet, the landing lists the member as an ask to core or the daemon; nothing is filed there without the operator's word.
- **Texts belong to both clients:** a changed key is searched in `pm-web-app` and `pm-operator`, and the tests of both follow. German acts in the du form; words for leaving stay.
- **Ports:** mock web `21300`, app `21301`. Never stop or reuse a process this worktree did not start.
- **No new dependency or plugin.** Java 25, no generic exception caught or thrown, JUnit 5 only, input from `Generators`; no timer wait in a test; `svelte/store` stays the state model; no shim and no second spelling.
- **The theme audit runs on `main` only,** so no check of a pull request sees it break (#1017 did, #1019 repaired it). Run `npm run test:theme` in `pm-web-e2e` before each pull request that changes a view's layout, its first screen or its colours, and correct its steps in the same pull request.
- **Zero open Sonar findings** on the new code; `sonar_open_new_issues=N` in the landing message (`unknown` for a failed read, never `0`). A dismissal only on the operator's selection.
- **Web skills (the operator, 2026-11-29):** load `svelte-core-bestpractices` before the first change to a Svelte file and `modern-web-guidance` before the first change to HTML, CSS or client code (only `search` and `retrieve`, with `DISABLE_TELEMETRY=1`). Where they disagree with this repository, the repository wins.
- **Parts copied by `cui-workflow`** (rule 7 of the epic) that change here are named in the landing, each with its finding or decision.
- The main checkouts are never edited; work only in the session's own worktree and branch. Other plans run at the same time.

## Claim Labels

- OBSERVED: each finding was seen on a screen by the review of 2026-12-26 — read in `findings.md` of the review (deliverable 1)
- HYPOTHESIS: the cause and the files of each finding — read by sub-agents at `a279b859f`, not run; confirm at the lines in `located/` (verify-at-outline)
- HYPOTHESIS: the findings of the code audit — read at `fbf90c2ef`, not run; confirm at the lines each finding names (verify-at-outline)
- HYPOTHESIS: the plan is about 110 files in two parts, each below 90 — confirm by counting at the setup (verify-at-outline)

## Expected Surface

The unit test beside each named part belongs to it. New files are named in the deliverables.

- HYPOTHESIS: `pm-web-app/src/lib/components/Chat.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/Chat.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/components/ChatTranscript.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/ChatTurn.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/ChatTurn.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/components/ProposalCard.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/ProposalCard.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/components/Compose.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/Compose.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/chat/store.ts`
- HYPOTHESIS: `pm-web-app/src/lib/chat/store.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/chat/messages.ts`
- HYPOTHESIS: `pm-web-app/src/lib/stores/attention.ts`
- HYPOTHESIS: `pm-web-app/src/lib/stores/attention.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/routes.ts`
- HYPOTHESIS: `pm-web-app/src/lib/routes.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/api/client.ts`
- HYPOTHESIS: `pm-web-app/src/lib/api/client.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/views/DecisionView.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/DecisionView.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/views/InboxView.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/InboxView.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/views/ReportsView.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/ReportsView.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/views/OverviewView.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/OverviewView.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/views/EpicView.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/EpicView.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/views/CompletionReportView.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/CompletionReportView.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/components/WorkListColumn.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/WorkListColumn.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/components/PrAdoptPanel.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/PrAdoptPanel.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/components/LocalChangesDiffPreview.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/LocalChangesDiffPreview.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/components/EpicMark.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/EpicMark.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/display/format.ts`
- HYPOTHESIS: `pm-web-app/src/lib/display/format.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/navigation/rememberedPlace.ts`
- HYPOTHESIS: `pm-web-app/src/lib/navigation/rememberedPlace.test.ts`
- HYPOTHESIS: `pm-web-e2e/tests/chat.spec.js`
- HYPOTHESIS: `pm-web-e2e/tests/decisions.spec.js`
- HYPOTHESIS: `pm-web-e2e/tests/overview.spec.js`
- HYPOTHESIS: `pm-web-e2e/tests/epic-view.spec.js`
- HYPOTHESIS: `pm-web-e2e/tests/reports.spec.js`
- HYPOTHESIS: `pm-api/src/main/resources/messages/decisions.en.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/decisions.de.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/overview.en.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/overview.de.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/epic_view.en.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/epic_view.de.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/reports.en.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/reports.de.properties`
- HYPOTHESIS: `doc/design/web-app/chat.adoc`
- HYPOTHESIS: `doc/design/web-app/components-chat.adoc`
- HYPOTHESIS: `doc/design/web-app/navigation.adoc`
- HYPOTHESIS: `pm-api/src/main/resources/messages/control.en.properties`
- HYPOTHESIS: `pm-web-app/src/lib/chat/client.ts`
- HYPOTHESIS: `pm-web-app/src/lib/chat/markdown.ts`
- HYPOTHESIS: `pm-web-app/src/lib/components/ActMenu.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/BlockPalette.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/Button.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/ChatMarkdown.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/ChatStatusCard.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/CodeField.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/CredentialEntry.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/Dialog.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/GitSourceIntakeModal.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/LanListenerModal.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/dev/ChatFixture.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/dev/ColumnEngineFixture.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/shell/AppShell.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/BrowserSettingsView.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/CleanupView.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/DecompositionReviewView.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/EpicAdoptView.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/EpicDecompositionView.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/ListenerOffView.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/OnboardingView.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/PairingView.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/PlanView.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/ProjectOnboardingView.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/StartView.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/SystemView.svelte`
- HYPOTHESIS: `pm-web-app/src/routes/+layout.svelte`
- HYPOTHESIS: `pm-web-app/src/routes/dev/components/+page.svelte`
- HYPOTHESIS: `pm-web-app/src/styles/tokens.css`

## Dependencies and Sequencing

- Depends on: PLAN-UI3-8, PLAN-UI3-9, PLAN-UI3-29
- PLAN-UI3-29 brings the members a chat and its references need (its deliverable 1). PLAN-UI3-13, the last look at every web view, follows this plan.

## Hand-Off Command

```text
/plan-marshall:runbook-lane plan=.plan/orchestrator/ui-improvements-3/plans/PLAN-UI3-30-chat-and-audit-of-lists-and-decisions.md
```

## Write-Boundary

The plan implementing this spec edits repository source and ITS OWN plan directory only. It never creates, edits, or deletes any file under `.plan/orchestrator/`, with the one exception of its own `inbox/{sender}-{seq}` message through the inbox verb; the exception's qualifiers and the sole sanctioned write mechanism are stated in `persona-plan-orchestrator/standards/orchestration-model.md` § Ledger Write-Boundary.
