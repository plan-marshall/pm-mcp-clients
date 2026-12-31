# PLAN-UI3-28: The page of a plan: what the code audit found, and its changes by commit

epic: ui-improvements-3
workstream: WS-05

> Staged plan spec for the runbook lane, divided from its first plan on 2026-12-30 on the operator's word ("at most 6 deliverables (sof-cap). If necessary create additional plan").
> Sources: the two reviews in `.plan/archived-orchestrators/ui-improvements-2/reviews/`, the agreed design in `doc/design/`, the decisions in `.plan/orchestrator/ui-improvements-3/epic.md`. Where each finding sits in the code: `.plan/orchestrator/ui-improvements-3/located/`.

## Objective

The acts of a plan and an epic follow the state while the page stays open, a failed read says so, and the changes can be read commit by commit. Cut out of PLAN-UI3-7 on 2026-12-30.

## Deliverables

1. **What the code audit found in these files**
   - What: findings of `/ui-audit web code full` (2026-12-27, read at `fbf90c2ef`), given to this plan because it changes these files anyway. Each one in full, with lines, reason and expected behaviour: `.plan/orchestrator/ui-improvements-3/reviews/2026-12-27-web-code/findings.md`. Blockers and majors passed a second look; minor and polish were read once.
   - Findings:
     - WC-007 (major): The act bar of a plan or an epic is read once and never again while the page stays open
     - WC-008 (major): A failed read of the acts leaves "…" standing, with no way to try again
     - WC-011 (major): The common-files dialog sends an empty or negative number with Save enabled, and the control dialogs draw raw inputs whose hints are not tied to them
     - WC-012 (major): A failed read of a task's activity is shown as "No activity entries yet."
     - WC-013 (major): Token breakdown: a failed read says "not reported yet", and the answer is not bound to the plan it was asked for
     - WC-055 (minor): `WizardPage` moves the focus where its two sibling templates deliberately do not, and has no fallback when the chat hides. Of the same kind: `StartView.hideStartChat` (`:558-562`) does not return the focus on a wide window; PLAN-UI3-11 repairs it if it runs first.
     - WC-062 (minor): `ObjectPage` draws a pill around the id slot
     - WC-082 (minor): Empty terms in the hold's list of facts
     - WC-083 (minor): OutlineTree's ARIA departs from its specification
     - WC-084 (minor): Intent sections draw a heading over an empty list
     - WC-085 (minor): The default address of a decided question is the old one
     - WC-086 (minor): A criterion link of the outline is a hand-built plan address that drops the lens's keys
     - WC-087 (minor): Rows that are controls have no 44 px target on the phone
     - WC-088 (minor): State and brand colours used outside their one meaning
     - WC-089 (minor): The settings dialogue shows "…" where it has no record
     - WC-090 (minor): A failed read hands the exception's message to `ErrorState` as its code
     - WC-091 (minor): State reset and state sync done in effects
     - WC-092 (minor): Focus return looks up controls by test id across the whole document
     - WC-093 (minor): Row links are built by hand
     - WC-094 (minor): Untrusted titles and task labels reach text sinks without `stripControlSequences`
     - WC-095 (minor): The route pane's widths differ from the design's
     - WC-096 (minor): Lists without a key, and the activity feed keyed by position
     - WC-097 (minor): Behaviour hangs on `data-testid` and on other components' private class names
     - WC-098 (minor): A queued revision "after task" without a task id prints an open sentence
     - WC-099 (minor): Tab panels and regions: names not tied to their tab, a name used twice, a control pointing at an absent element
     - WC-101 (minor): The label of an act the table does not know fits only plans and epics
     - WC-103 (minor): Values that bypass the tokens
     - WC-104 (minor): Lists keyed by index or not keyed
     - WC-265 (polish): An unknown hold act shows its raw id; `show_pr` without a URL reads "#0"
     - WC-266 (polish): Dead and doubled style and markup
     - WC-267 (polish): Addresses and small texts written by hand
     - WC-268 (polish): Physical properties beside logical ones
     - WC-270 (polish): Small markup details
   - Left by PLAN-UI3-6, `.plan/orchestrator/ui-improvements-3/landings/PLAN-UI3-6.md`:
     - **Major:** a decision or report opened in place beside the plan takes `min(560px, 45vw)` and does not shrink (`PlanView.svelte:3736-3745`): with the rail open the plan keeps about 330 px at 1024 and 190 px at 768. Below the width for two columns the object stands alone, as `plan-view-interaction.adoc` says; the test runs at 768, 1024 and 1280, not only at 1440. It is what is left of WR2-001.
     - When the archive check cannot be read, the dialog says so twice: in its body and beside the grey act (`WorkControlPanel.svelte:1188,1211` at `f1ad6ba00`); `showReason={false}` is missing.
     - The runtime's English reason for an act now stands visibly on a German page (`byState.ts` `withAvailability`): the client words the reasons it knows by their key and shows none it does not know.
     - While an epic is still being read, the reason beside _Next plan_ appears and goes again (`WorkControlPanel.svelte:241-251` at `f1ad6ba00`).
     - While a decision is open in place, its one-column window takes the bracket keys and does nothing.
     - `components.adoc:154` names two callers of `showReason={false}`, the compact `ActionBar` is a third; the table of tones in `components-tags.adoc` lacks `landing` and `shipped`.
   - From the landing of PLAN-UI3-14 and the open points decided on 2026-12-29:
     - (major) The epic's settings show _Plans at once_ read-only and send the person to the project's settings, which count for later epics only. The design has it as a number field of at least 1, saved with `PUT /api/v1/epics/{epic_id}/settings` (`work-actions.adoc#epic-settings`; the mock serves it). Build the field; `control.epic.settings.scope_ways` goes.
     - With a plan that can start and an unknown count of running plans the design starts it and asks nothing; the web app always asks (`WorkControlPanel.chooseEpic`), the terminal does it right.
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css
   - Persona: plan-marshall:persona-implementer
   - Done when: each blocker, major and minor finding with a visible or reachable effect has a test that fails before its repair and passes after it; one of pure form is repaired where the plan changes the file; each one not repaired stands in the landing with its reason (evidence order: `test-first`).
2. **The changes of a plan by commit, and a task that waits for a usage limit**
   - What: Follow-ups 5 and 7 of the T3 Code comparison (#1028), the web app's part: `plan-view.adoc#by-commit` and _A Leaf_ there. Records, words and mock come from the last deliverable of PLAN-UI3-4.
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css
   - Persona: plan-marshall:persona-implementer
   - Done when: choosing a commit shows its files and names it in the head; one commit offers no choice; a chosen commit stays chosen on `plan.change_captured`, and one a rebase replaced returns to all changes and says so; a task at the usage limit names the harness and the time, carries no `!` and leads to the role's settings (evidence order: `test-first`).
3. **A task's activity says what gave way**
   - What: from the landing of PLAN-UI3-4, both clients, read at `0488d4c84`:
     - **Major:** `plan.activity.gap` counts only the positions before the lowest `seq` held (`ActivityPages.gap`, `PlanView.svelte` `activityGap`). The journal drops its oldest `text` entries and never a server entry (core, `16-task-queue.adoc:63`), and a missing `seq` between two entries shows what gave way (`02-local-api-resources.adoc#task-activity`), so the notice counts too few or is missing. It counts every position missing below the highest one held, on its one line above the entries. `plan-view.adoc:217` states the narrower rule since #1065 and follows.
     - The last page is dropped with its entries where it carries no `next_cursor` (`ActivityPages.furtherPage`, `readActivityPages`): its entries are taken, and the reading ends.
     - The mock answers a reconnect of the activity stream with `reset` and sends from the first cursor again (`MockRuntimeEngine.java:9959`): it goes on from the journal, as the contract says.
     - After an announcement that carries a new head only, the mock keeps the old commits, and `?commit=` answers the old `head` (`MockRuntimeEngine.java:3604,10669`): list and commit name the same head.
     - Stale sentences: `16-plan-view.adoc:145`, the Javadoc of `WorkerActivityStream`, the comment at `PlanView.svelte:1534`.
     - Tests that are missing: a refused further page, a change of the view during the reading, pages that overlap; `shouldAnnounceOneEventForAllReportsOfAMarking` has no `@Timeout`.
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-dev-frontend:javascript
   - Persona: plan-marshall:persona-implementer
   - Done when: a journal that keeps `seq` 1, 2, 5 and 9 says that five entries gave way, in both clients, and one without a hole says nothing; a last page without a cursor shows its entries; the mock's stream goes on after the last entry without `reset`; each missing test is there (evidence order: `test-first`).

### Settle first

- `plan.changes.commit.row` is `{title} · {deliverable} · {size}`, and the newest commit of the mock's `fix-relay` has no deliverable, only a remediation: the part that is missing goes with its point, as _whole or not at all_ says. The terminal's side in PLAN-UI3-32 does the same.

- Changes by commit: a commit that is none of the plan's is refused with `target_not_found`, no longer `not_found` (documentation #304); so a client notices that a rebase replaced the chosen commit.
- PLAN-UI3-6 has moved the page onto the shared columns: keep that.
- Since PLAN-UI3-6 plan, task and list are levels of the column engine (`columnLevels`), `.plan-view__levels` is gone, tones come from `stateTone` only, and `Button` prints its `disabledReason` by default (`showReason={false}` where the sentence already stands).
- `plan-view.adoc` says a binary file shows only its row; since PLAN-UI3-6 an opened one is named as a text file is. The sentence follows the app.
- The columns slide in at a lower opacity: an accessibility check right after a change of the width runs under reduced motion. The console's "ResizeObserver loop" line may come from a missing `scrollbar-gutter: stable` on `.triage-page__column` and `.app-body` (a lead, unproven); the re-measuring of the plan's column has no test yet.

## Standing Constraints

- **Runner (the operator, 2026-12-30):** the runbook lane, `/plan-marshall-runbook-lane`; its contract governs setup, builds, gates, reviews, merge and landing. It does not say two things, so they stand here:
  - **More than one pull request.** Where this spec names several, or the count passes the limit below, each part is a pull request of its own that builds alone and passes every gate before it merges. The next one is a new branch from the `origin/main` that holds the one before, in the same worktree. The landing message is filed once, after the last part, and names every pull request. How to cut: `.claude/skills/land-spec/SKILL.md`, _Setup_, the passage on the limit of files.
  - **The browser suite.** Where `pm-web-app` or `pm-web-e2e` changed, `verify -Pe2e -pl pm-web-e2e -am` is a gate too, with the ports of this spec as goals (`-Dpm.mock.webPort=… -Dpm.web.port=…`): the build server drops environment variables.
- **At most 90 changed files** in a pull request; the estimate is 75, one pull request. Count at the setup and again before the pull request; above 90, split by deliverable so that each part builds alone.
- **The located lines are leads.** They were read at `a279b859f`, before other plans of this epic landed: read each place again, and look at the screen in both languages before repairing what was only read. A finding that is already repaired is named in the landing with the line that proves it.
- **A decision wins over a finding's proposal:** _The collected questions, answered_ and _From the landing of PLAN-43_ in `epic.md`. What the design does not say is a question to the operator, not a choice of the run.
- **The client writes the words,** the runtime serves a key with its values. Where only the mock was changed because a real runtime does not serve it yet, the landing lists the member as an ask to core or the daemon; nothing is filed there without the operator's word.
- **Texts belong to both clients:** a changed key is searched in `pm-web-app` and `pm-operator`, and the tests of both follow. German acts in the du form; words for leaving stay.
- **Ports:** mock web `21280`, app `21281`. Never stop or reuse a process this worktree did not start.
- **No new dependency or plugin.** Java 25, no generic exception caught or thrown, JUnit 5 only, input from `Generators`; no timer wait in a test; `svelte/store` stays the state model; no shim and no second spelling.
- **The theme audit runs on `main` only,** so no check of a pull request sees it break (#1017 did, #1019 repaired it). Run `npm run test:theme` in `pm-web-e2e` before each pull request that changes a view's layout, its first screen or its colours, and correct its steps in the same pull request.
- **Zero open Sonar findings** on the new code; `sonar_open_new_issues=N` in the landing message (`unknown` for a failed read, never `0`). A dismissal only on the operator's selection.
- **Web skills (the operator, 2026-11-29):** load `svelte-core-bestpractices` before the first change to a Svelte file and `modern-web-guidance` before the first change to HTML, CSS or client code (only `search` and `retrieve`, with `DISABLE_TELEMETRY=1`). Where they disagree with this repository, the repository wins.
- **Parts copied by `cui-workflow`** (rule 7 of the epic) that change here are named in the landing, each with its finding or decision.
- The main checkouts are never edited; work only in the session's own worktree and branch. Other plans run at the same time.

## Claim Labels

- HYPOTHESIS: the findings of the code audit — read at `fbf90c2ef`, not run; confirm at the lines each finding names (verify-at-outline)
- HYPOTHESIS: the pull request stays at about 75 files — confirm by counting at the setup (verify-at-outline)

## Expected Surface

The unit test beside each named part belongs to it. New files are named in the deliverables.

- HYPOTHESIS: `pm-web-app/src/lib/components/PlanChanges.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/PlanChanges.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/components/EpicSettingsDialog.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/EpicSettingsDialog.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/components/WorkControlPanel.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/WorkControlPanel.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/views/PlanView.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/PlanView.test.ts`
- HYPOTHESIS: `pm-web-e2e/tests/plan-view.spec.js`
- HYPOTHESIS: `pm-web-e2e/tests/control.spec.js`
- HYPOTHESIS: `pm-api/src/main/resources/messages/plan_view.en.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/plan_view.de.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/control.en.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/control.de.properties`
- HYPOTHESIS: `doc/design/web-app/components.adoc`
- HYPOTHESIS: `doc/design/web-app/components-tags.adoc`
- HYPOTHESIS: `doc/design/web-app/plan-view-interaction.adoc`
- HYPOTHESIS: `doc/design/shared/plan-view.adoc`
- HYPOTHESIS: `doc/design/shared/work-actions.adoc`
- HYPOTHESIS: `pm-web-app/src/lib/actions/byState.ts`
- HYPOTHESIS: `pm-web-app/src/lib/api/client.ts`
- HYPOTHESIS: `pm-web-app/src/lib/components/EpicIntentPanel.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/FilterInput.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/FindingsReviewModal.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/FlowRail.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/HoldResolutionModal.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/IconButton.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/IdentityMarkField.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/KeyValueList.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/LanListenerModal.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/LanguageChoice.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/LessonPicker.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/Link.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/ModelsChoice.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/NodeNarrative.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/OutlinePanel.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/OutlineTree.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/PlanIntentPanel.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/PlanSettingsModal.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/SourceList.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/Tabs.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/WorkListColumn.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/WorkflowValidationResults.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/display/activity.ts`
- HYPOTHESIS: `pm-web-app/src/lib/templates/ObjectPage.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/templates/TriagePage.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/templates/WizardPage.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/ProjectOnboardingView.svelte`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/planview/ActivityPages.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/planview/ActivityPagesTest.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/overview/WorkerActivityStream.java`
- OBSERVED: `pm-mock-runtime/src/main/java/de/planmarshall/mock/runtime/MockRuntimeEngine.java`
- OBSERVED: `pm-mock-runtime/src/test/java/de/planmarshall/mock/ReportsScenarioTest.java`
- OBSERVED: `pm-mock-runtime/src/test/java/de/planmarshall/mock/PlanChangesScenarioTest.java`

## Dependencies and Sequencing

- Depends on: PLAN-UI3-4, PLAN-UI3-7
- PLAN-UI3-4 brings the records, the words and the mock of the changes by commit and of the usage limit. PLAN-UI3-7 changes the same views first; PLAN-UI3-8 and PLAN-UI3-24 follow this plan.

## Hand-Off Command

```text
/plan-marshall-runbook-lane plan=.plan/orchestrator/ui-improvements-3/plans/PLAN-UI3-28-plan-page-audit-and-changes-by-commit.md
```

## Write-Boundary

The plan implementing this spec edits repository source and ITS OWN plan directory only. It never creates, edits, or deletes any file under `.plan/orchestrator/`, with the one exception of its own `inbox/{sender}-{seq}` message through the inbox verb; the exception's qualifiers and the sole sanctioned write mechanism are stated in `persona-plan-orchestrator/standards/orchestration-model.md` § Ledger Write-Boundary.
