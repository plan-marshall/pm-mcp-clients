# Findings

389 findings, numbered once and never renumbered. Severities: `blocker` unusable or unreadable; `major` a person is misled, or cannot do the task;
`minor` rough; `polish` a detail. Pictures lie in `.plan/temp/02_second_ui_review/` on the operator's machine; "rows" are the rows of [coverage.md](coverage.md).

## Blocker (1)

### WR2-001 · Running work, the columns: worst on a task's page (/plans/fix-relay/tasks/TASK-3)

- **Dimension:** bugs · **Severity:** blocker · **reproduced twice**
- **Where:** Running work, the columns: worst on a task's page (/plans/fix-relay/tasks/TASK-3) · **Width:** 1024 on a task; 768 on the project; 1440 with the plan's chat · **Language:** both · **Theme:** both
- **Rows:** `task-running`, `overview`, `filter-none`, `chat-plan`, `revoked-listener-off`, `stream-offline`, `overview-by-epic`, `overview-ended`, `overview-project`, `overview-running-work`, `overview-setup-only`, `overview-plan-ending`, `overview-needs-changed`, `overview-needs-resolved`, `work-long-list`, `work-twenty-running`, `marks-overview`, `task-failed-tool`, `task-off-track`, `task-ended`, `overview-row-menu`, `overview-filter-match`, `ended-filter`, `task-no-activity`, `decision-in-plan`
- **What a person sees:** At 1024 three columns stand beside the expanded rail, which is how the page opens, and the task gets about 230 px. Its activity breaks into one or two letters a line ("Re / ad / in / g") over up to 4800 px of height and cannot be read. After collapsing the rail the text can be read, but nothing hints at that. At 768 the button "Einen Pull Request übernehmen" sticks out of the project's column. At 1440 the open chat takes the plan's whole column although both would fit.
- **Why it is wrong:** navigation.adoc:95: object column "at least `480 px`"; its width table gives one column at 768, two with a strip of marks at 1024, and "list `236` · object `480` · chat `400`" at 1440. The decision's chat (row `chat-decision`) does it right.
- **Picture:** `task-running__1024__en__light.png`
- **Proposed change:** Give the object at least 480 px: one column at 768, at 1024 one list beside the task, and the plan beside its chat at 1440.
- **Old id:** PLAN-260 ended chat

## Major (34)

### WR2-002 · Settings, Access, paired devices

- **Dimension:** completeness · **Severity:** major · **reproduced twice**
- **Where:** Settings, Access, paired devices · **Width:** 390 · **Language:** both · **Theme:** both
- **Rows:** `settings-access`, `device-rename`, `listener-off`
- **What a person sees:** On the phone the list shows only the name and the acts. When a device was paired, from where, and when it was last used are missing, and nothing leads to them.
- **Why it is wrong:** README.adoc:278: on the phone "a table becomes a list of rows, each row a labelled pair"; shared/paired-devices.adoc: "A device: its label, when it was paired and from where, when it was last used". These facts tell a lost or foreign device from a known one before "Revoke".
- **Picture:** `settings-access__390__en__light.png`
- **Proposed change:** Under each name show "paired 20 Sept · from loopback" and "last used 2 months ago".
- **Old id:** none

### WR2-003 · /overview?mode=ended, the table of ended work

- **Dimension:** bugs · **Severity:** major · **reproduced twice**
- **Where:** /overview?mode=ended, the table of ended work · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `overview-ended`, `ended-filter`
- **What a person sees:** At 1440 the last column reads "Completion repo". From 1024 down the titles are cut to four or five letters ("relay…" twice, "fix-r…") and no hover shows them whole; date and report lie outside the box, which scrolls sideways without a sign of it. At 768 the page itself is 917 px wide.
- **Why it is wrong:** components.adoc:483 "the page itself never scrolls sideways"; plan-overview.adoc:151 names title, outcome, pull request and end for each row. The person cannot tell which plan is which.
- **Picture:** `overview-ended__768__en__dark.png`
- **Proposed change:** Below 1440 show each ended plan as a row of two lines, whole title first, then outcome, pull request, date and the report; keep any sideways scroll inside the box.
- **Old id:** none

### WR2-004 · /overview, a project whose setup waits

- **Dimension:** completeness · **Severity:** major · **reproduced twice**
- **Where:** /overview, a project whose setup waits · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `overview-setup-only`
- **What a person sees:** "setup needs you" stands in the list and in the head, but choosing the project does not lead to its setup and nothing on the page does. "Start the plan" and "Start the epic" are grey; their reason shows on hover and to screen readers only.
- **Why it is wrong:** plan-overview.adoc:50 "selecting it opens what waits: a decision of the setup … or its run". The person is told to act and finds no act.
- **Picture:** `overview-setup-only__1440__en__light.png`
- **Proposed change:** Put the way to the waiting setup as the one filled act into the head, and say under the grey buttons that the setup comes first.
- **Old id:** VA-11

### WR2-005 · Head of a plan or an epic, menu "⋯"

- **Dimension:** bugs · **Severity:** major · **reproduced twice**
- **Where:** Head of a plan or an epic, menu "⋯" · **Width:** 390 (plan), 768 and 1024 (epic) · **Language:** en · **Theme:** both
- **Rows:** `plan-more`, `epic-more`, `epic-menu-disabled`, `project-more`
- **What a person sees:** On the phone in English the menu of a plan leaves the window on the left. Readable is "t", "settings" and a red "cel" for the act that ends the plan. In German it stays inside. The menu of an epic is whole, but lies over the navigation at 768 and, in English, over the list column at 1024.
- **Why it is wrong:** components.adoc:203 "none of its entries lies beyond the viewport".
- **Picture:** `plan-more__390__en__light.png`
- **Proposed change:** Turn the menu to the side where it fits, at every width and in both languages.
- **Old id:** none

### WR2-006 · /plans/fix-relay?tab=changes

- **Dimension:** bugs · **Severity:** major · **reproduced twice**
- **Where:** /plans/fix-relay?tab=changes · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `plan-changes`, `plan-change-row`, `plan-changes-hunks`
- **What a person sees:** Every long path is cut at its end, so the file name is gone at every width: four rows read "pm-api/src/main/java/de/pl…". The full path shows only on hover with a mouse or above the code of an opened text file; an opened binary file shows "binary" and no name.
- **Why it is wrong:** plan-view.adoc:229-234 shortens in the middle and keeps the name ("pm-relay/src/test/java/…/TransportTest.java"). The person cannot tell which file changed.
- **Picture:** `plan-changes__1440__en__light.png`
- **Proposed change:** Shorten in the middle and keep the file name; name an opened binary file as a text file is named.
- **Old id:** none

### WR2-007 · /epics/relay-hardening/decomposition

- **Dimension:** completeness · **Severity:** major · **reproduced twice**
- **Where:** /epics/relay-hardening/decomposition · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `decomposition`, `decomposition-add`, `decomposition-edit`, `epic-decompose-again`
- **What a person sees:** A card shows id, title, surface and dependencies and does not open. The objective of the plan and the description of its workstream are served and not shown, and "Chat" is missing.
- **Why it is wrong:** starting-work.adoc:214-222 "A plan opens to its objective, deliverables, expected surface, dependencies, and order", the intent above and the source points below. The person agrees to a cut without seeing what the plans are for. Deliverables, order, the epic's intent and the points of the sources are not served by the mock here, so their absence is a limit of the mock and not part of this finding.
- **Picture:** `decomposition__1440__en__light.png`
- **Proposed change:** Show the epic's intent at the top, objective and deliverables in each plan, the source points below, and add Chat.
- **Old id:** none

### WR2-008 · plan that is pausing

- **Dimension:** correctness · **Severity:** major · **reproduced twice**
- **Where:** plan that is pausing · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `control-pause`
- **What a person sees:** After Pause the head of the plan still says "running"; the only change is that "Pause" became "Start". The runtime answers "pausing", point "task". The row in the list says "running" too, but there the mock itself still serves "running".
- **Why it is wrong:** work-actions.adoc:76 "its row says where it will hold and what still runs (`pausing after the task · build · 2 min`)". Nothing tells that the pause was taken, and "Start" on a running plan is not to be understood.
- **Picture:** `control-pause__1440__en__light.png`
- **Proposed change:** Show "pausing after the task" in head and row, and say what "Start" does there.
- **Old id:** none

### WR2-009 · "Edit" of a finding

- **Dimension:** correctness · **Severity:** major · **reproduced twice**
- **Where:** "Edit" of a finding · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `epic-findings-edit`
- **What a person sees:** "Edit" on a finding opens a field that asks "What should change in the drafted plan?" ("Was soll sich am Entwurf des Plans ändern?"). There is no drafted plan.
- **Why it is wrong:** work-actions.adoc:377 "_Edit_ asks what to adapt or add, in the operator's words", about the finding's statement and rules; the plan's question belongs to the draft (:376). The operator changes something else than the field says.
- **Picture:** `epic-findings-edit__1440__en__dark.png`
- **Proposed change:** Ask "What should change in this finding?".
- **Old id:** none

### WR2-010 · opened decision that someone answers elsewhere

- **Dimension:** ux · **Severity:** major · **reproduced twice**
- **Where:** opened decision that someone answers elsewhere · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `decision-answered-open`
- **What a person sees:** The opened decision vanishes and another one stands in its place, its title in focus, its recommended options chosen and "Decide" ready. Right above its title: "answered in the console, terminal-01: Deprecate them, delete in 0.11".
- **Why it is wrong:** decisions.adoc:182 closes the answered decision; it does not open another one. decisions.adoc:149 "Nothing is answered by accident". The line reads as the answer to "How should the new store be introduced?", which still blocks its plan; a click meant for the old decision answers the new one.
- **Picture:** `decision-answered-open__1440__en__light.png`
- **Proposed change:** Keep the decision on screen, closed, with who answered what and where; open the next one on a click.
- **Old id:** none

### WR2-011 · /projects, Release the project

- **Dimension:** ambiguity · **Severity:** major · **reproduced twice**
- **Where:** /projects, Release the project · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `project-release-confirm`
- **What a person sees:** Under the red title "Release …?" stand two red points: "3 plans, each ended as released …" and "the repository: branches, worktrees, pull requests, and .marshall/ …, as they are". The labels "What ends" and "What stays" are missing, so what is kept reads as part of what ends. That the project can be enrolled again is not said.
- **Why it is wrong:** project-explorer.adoc:112-130 draws "What ends", "What stays", "Reason", "Afterwards"; the texts exist (project-explorer.adoc:287, :311, :323-328).
- **Picture:** `project-release-confirm__1440__en__light.png`
- **Proposed change:** Two labelled parts, "What ends" in red and "What stays" in the normal colour, then "Afterwards: … can be enrolled again".
- **Old id:** none

### WR2-012 · /projects and onboarding, Abandon

- **Dimension:** ambiguity · **Severity:** major · **reproduced twice**
- **Where:** /projects and onboarding, Abandon · **Width:** all · **Language:** de · **Theme:** both
- **Rows:** `project-abandon-confirm`, `project-setup-abandon`
- **What a person sees:** German: the title asks "Hinzufügen von ~/git/cui-parent abbrechen?", and the button "Abbrechen" does the opposite: it closes the question and keeps the entry. The act is called "Verwirf es". In English the line below repeats the title word for word.
- **Why it is wrong:** Row project-setup-abandon 390 de: title and button use the same word for opposite things.
- **Picture:** `project-setup-abandon__390__de__dark.png`
- **Proposed change:** Title "Hinzufügen von ~/git/cui-parent verwerfen?", buttons "Behalte es" and "Verwirf es"; below only "Es wurde nichts registriert."
- **Old id:** none

### WR2-013 · /entries/{id}, a flagged pull request

- **Dimension:** correctness · **Severity:** major · **reproduced twice**
- **Where:** /entries/{id}, a flagged pull request · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `pr-flagged`
- **What a person sees:** The pull request is "flagged" and "Use it anyway" is still open, but "Continue" is filled. It leads to the last step, where the flag is no longer mentioned, and "Start the plan" reports the plan as started without having asked for an acceptance or a reason. For a pull request that is not open "Continue" is grey.
- **Why it is wrong:** starting-work.adoc:54 Continue only when every source is "stored, screened or accepted (a flagged one with its reason …)". A person can start work on a flagged source without noticing. That the start then succeeds is the mock's answer; that it is offered is the app.
- **Picture:** `pr-flagged__1440__en__light.png`
- **Proposed change:** Keep "Continue" and "Chat" closed until the source is accepted with a reason or removed, and say so beside them.
- **Old id:** none

### WR2-014 · choice of the harnesses, first and later run

- **Dimension:** completeness · **Severity:** major · **reproduced twice**
- **Where:** choice of the harnesses, first and later run · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `onb-harness-choose`, `onb-harness-reconfigure`
- **What a person sees:** The runtime serves the act to add a harness that is not listed, and the first run does not show it. Who has another harness finds no way to it here. No word says what the default is for. "Look again" is missing too, but the mock does not serve it.
- **Why it is wrong:** onboarding.adoc:169-197 and machine-settings.adoc (harnesses) promise "Look again" and "Advanced: add a harness that is not listed" below the list.
- **Picture:** `onb-harness-choose__1440__en__light.png`
- **Proposed change:** Show the two acts below the list and one sentence on the default.
- **Old id:** none

### WR2-015 · harness list after all checks failed

- **Dimension:** correctness · **Severity:** major · **reproduced twice**
- **Where:** harness list after all checks failed · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `onb-harness-all-failed`
- **What a person sees:** OpenCode 0.9.2 reads "supported"/"unterstützt", but its box cannot be ticked and no reason is given.
- **Why it is wrong:** The mock, state harness.all-failed: harnesses[1].supported is false (worker_eligible is true). onboarding.adoc:194 "greyed with the reason"; :265.
- **Picture:** `onb-harness-all-failed__1440__en__light.png`
- **Proposed change:** Say "version 0.9.2 is not supported" and which version is needed.
- **Old id:** none

### WR2-016 · Add a harness that is not listed

- **Dimension:** completeness · **Severity:** major · **reproduced twice**
- **Where:** Add a harness that is not listed · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `onb-harness-add`
- **What a person sees:** The page has no field. Name and path are plain text, and the served id and starting profile are not shown. Nobody can enter or correct a harness here. The call settings and Back are missing too; those two the mock does not serve.
- **Why it is wrong:** onboarding.adoc:300-320 executable, name, id, "start from", the call. The mock, state harness.add, serves client_id and start_from, which are not shown; its link `submit` names no params.
- **Picture:** `onb-harness-add__1440__en__light.png`
- **Proposed change:** Build the form of the design.
- **Old id:** none

### WR2-017 · verification of an unknown harness

- **Dimension:** completeness · **Severity:** major · **reproduced twice**
- **Where:** verification of an unknown harness · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `onb-harness-verify-profile`
- **What a person sees:** A ring, the sentence "You can leave this page; …" and "Edit these settings", which leads to a page without fields. The runtime serves nine stages, one of them failed; none is on the screen, so a failed check looks like one that still runs.
- **Why it is wrong:** onboarding.adoc:339-356: one line per stage, the ✗ names its finding and leads to the field. Served: state harness.verify-profile, facts.verification.stages, `usage` is "failed".
- **Picture:** `onb-harness-verify-profile__1440__en__light.png`
- **Proposed change:** Show the stages with ✓, ✗ and "not run", and the way back to the settings.
- **Old id:** none

### WR2-018 · SonarCloud needs a token

- **Dimension:** completeness · **Severity:** major · **reproduced twice**
- **Where:** SonarCloud needs a token · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `onb-sonar-key`, `onb-providers-credentials`
- **What a person sees:** The page asks for a token and has no field. It offers an outlined "Store the SonarCloud token", which only shows the same page again without a message, and a filled "Continue", which goes on to the check of the providers without a token. On the screen for the same token in Settings there is only "Record this choice"; there the mock serves no field either.
- **Why it is wrong:** onboarding-steps-4-7.adoc (Providers and credentials): "Token [ •••• ]" and :257 "no link to skip the provider". The runtime serves the act with a text field for the token and as the preselected one.
- **Picture:** `onb-providers-credentials__1440__en__light.png`
- **Proposed change:** Show the masked field with one act "Store and check it".
- **Old id:** none

### WR2-019 · later run of the credential store

- **Dimension:** completeness · **Severity:** major · **reproduced twice**
- **Where:** later run of the credential store · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `onb-store-reconfigure`
- **What a person sees:** "The credential store runs again with the recorded values as the proposal", then "Record this choice" and "Back to the settings". Neither the stores nor the present one are on the page: nothing can be chosen, and what the click records is not said, before or after it.
- **Why it is wrong:** machine-settings.adoc:68 "the current values as the proposal. The screens are those of the first run". Served by the mock, state store.reconfigure: facts.current "os" and the link `set` with params.current enum[os\|file].
- **Picture:** `onb-store-reconfigure__1440__en__light.png`
- **Proposed change:** Show both stores as in the first run, the present one chosen.
- **Old id:** none

### WR2-020 · Settings, Credentials, store and providers

- **Dimension:** completeness · **Severity:** major · **reproduced twice**
- **Where:** Settings, Credentials, store and providers · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `settings-credentials`
- **What a person sees:** Credentials and Providers have no Change, while all five aspects on the Setup tab have one. There is no list of the providers, no Check and no Check all. Only the token of SonarCloud can be replaced here.
- **Why it is wrong:** machine-settings.adoc:29-41 (Change on ⑤ and ⑥, Check, Check all) and #providers. Served: the links reconfigure:credentials and reconfigure:providers in the state settings.choose (both setup scenarios of the mock). The state of the picture, showroom.active, serves no change links at all, and the five aspects on Setup have Change there all the same. Not served anywhere: a link to check a provider, its result and its time.
- **Picture:** `settings-credentials__1440__en__light.png`
- **Proposed change:** Give both rows Change. The providers' list with Check needs the runtime to serve result and time first.
- **Old id:** none

### WR2-021 · Settings, Setup, when the settings cannot be loaded

- **Dimension:** correctness · **Severity:** major · **reproduced twice**
- **Where:** Settings, Setup, when the settings cannot be loaded · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `settings-failed`
- **What a person sees:** The server answers with a failure and the page says "No aspect is recorded yet." / "Noch kein Aspekt aufgezeichnet.". No error, no cause, no "Try again". A machine that is set up looks as if it were not. The documents choice is gone without a word.
- **Why it is wrong:** ux/proposals.adoc #UX-P-08: one error pattern with title, cause, what to do and an act; components.adoc:373 "_Retry_ is _Try again_ everywhere". Another view: settings-setup has five aspects.
- **Picture:** `settings-failed__1440__en__light.png`
- **Proposed change:** Show the error pattern with "Try again"; keep the empty sentence for a machine that really has nothing recorded.
- **Old id:** none

### WR2-022 · Settings, Retention, leaving with a change that is not saved

- **Dimension:** completeness · **Severity:** major · **reproduced twice**
- **Where:** Settings, Retention, leaving with a change that is not saved · **Width:** 1440, 1024, 768 · **Language:** both · **Theme:** both
- **Rows:** `retention-unsaved-leave`
- **What a person sees:** "Keep finished work for" was changed to 45 and not saved. A click on Projects in the rail opens Projects at once: no question, no word on the change.
- **Why it is wrong:** components-fields.adoc:115 "leaving a changed form — a route change, closing, a reload — asks first. Every form keeps its own changed state and guards its leaving". Whether 45 stands there on the way back is not pictured.
- **Picture:** `retention-unsaved-leave__1440__en__light.png`
- **Proposed change:** Ask before leaving, with a way to stay.
- **Old id:** none

### WR2-023 · /reports, every report row and the trail of an opened report

- **Dimension:** completeness · **Severity:** major · **reproduced twice**
- **Where:** /reports, every report row and the trail of an opened report · **Width:** all · **Language:** de · **Theme:** both
- **Rows:** `reports`, `reports-unread`, `reports-all-read`, `report-0142`, `report-0139`, `report-0120`, `report-raw`, `report-row-menu`, `report-text`, `reports-filtered`
- **What a person sees:** The German page shows every subject in English: "relay-token-store started by relay-hardening (2 of 3 at once)", "ended: merged (#214)", "Cleanup is due: 12 candidates from 3 projects". The trail reads "Berichte / ended: merged (#214)".
- **Why it is wrong:** reports.adoc:21 says a subject is written from the catalogue in the client's language "whatever language was set when it was written". The mock serves the kind and the subject's parameters for each report.
- **Picture:** `reports__1024__de__light.png`
- **Proposed change:** Write each subject from its kind and parameters in the chosen language, in the list and in the trail.
- **Old id:** none

### WR2-024 · completion report, section Decisions

- **Dimension:** completeness · **Severity:** major · **reproduced twice**
- **Where:** completion report, section Decisions · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `report-0142`, `completion-landed`, `completion-aborted`, `completion-failed`, `report-raw`
- **What a person sees:** The list shows the question but never the answer: "Q-011 Withdraw the plan? (you, cli, mbp-oliver)", "Q-021 Return to execute? (you, web, …)", "Q-005 Pick transport (delegated)". What was decided cannot be read anywhere in the report.
- **Why it is wrong:** completion-report.adoc:55 "each with its id, the answer, and how it was taken". The mock serves the answers "withdraw", "return", "sse".
- **Picture:** `completion-failed__1440__en__light.png`
- **Proposed change:** Show the answer after the question.
- **Old id:** none

### WR2-025 · completion report, Tokens

- **Dimension:** ux · **Severity:** major · **reproduced twice**
- **Where:** completion report, Tokens · **Width:** 390, 768, 1024; the report beside a plan also at 1440 · **Language:** both · **Theme:** both
- **Rows:** `completion-landed`, `completion-aborted`, `completion-failed`, `report-0142`, `report-raw`
- **What a person sees:** Tables break inside words and figures: "Co/ver/ag/e", "1 not me/as/ure/d", "3 nich/t gem/ess/en", "≥ 1 / k out)", at 1440 beside a plan too ("Abdecku/ng"). At 768 beside a plan the waste figure "9.0 k" runs over the card's edge and its cause is gone.
- **Why it is wrong:** Old finding VA-17: "Let the token tables wrap by cell, never inside a figure, and fit the card". WCAG 1.4.10 Reflow: no loss of content.
- **Picture:** `completion-failed__768__en__dark.png`
- **Proposed change:** On narrow widths set each role or model as a small block with labelled lines, and keep words and figures whole.
- **Old id:** VA-17

### WR2-026 · /system/cleanup, summary line against the button

- **Dimension:** correctness · **Severity:** major · **reproduced twice**
- **Where:** /system/cleanup, summary line against the button · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `cleanup-preview`, `cleanup-kept-items`, `cleanup-items-25`, `cleanup-delete-confirm`, `report-0145`, `cleanup-none-checked`, `cleanup-deleting`, `cleanup-postponed`, `cleanup-ignored`, `cleanup-item-open`
- **What a person sees:** All items are checked and the line counts plans, epics, logs, read reports and an unenrolled project, but button and confirmation name only "3 plans · 1 epic · 1 log" and leave out the read reports and the unenrolled project of 1.1 GB. "frees" sums the visible rows only: the question says 206 MB, the result 779 MB. Nothing says that only a part of the items is listed (the mock serves 3 of 12 plans).
- **Why it is wrong:** cleanup.adoc:125-139: the summary is of the whole job, the button names "the counts of what is checked", checks act on every item of the job, "a kind with none is left out". A deletion for good must not say less than it does.
- **Picture:** `cleanup-kept-items__1440__en__light.png`
- **Proposed change:** Button, summary and space from the same set; when only some rows are loaded, say "12 plans, 3 shown".
- **Old id:** none

### WR2-027 · /system, tables Workers and Models

- **Dimension:** ux · **Severity:** major · **reproduced twice**
- **Where:** /system, tables Workers and Models · **Width:** 1024, 768, 390; German also 1440 · **Language:** both · **Theme:** both
- **Rows:** `system-running`, `system-draining`, `system-draining-signal`, `system-restarting`, `system`, `system-stop`, `system-upgrade`, `system-stop-now`, `system-restart`, `system-stopping`
- **What a person sees:** Columns are hidden without any sign that more is there; the table scrolls sideways inside its card. At 1024 Workers ends cleanly after Model, so State and Current item seem not to exist; at 768 only Role and Harness are seen; at 390 the models table ends at "Aufru". At 1440 in German the head reads "Aktueller Eint".
- **Why it is wrong:** view-layouts.adoc:41-69: on the phone the parts stack. WCAG 1.4.10 Reflow. What a worker does now is the reason to open the table.
- **Picture:** `system-running__390__de__dark.png`
- **Proposed change:** Turn each row into a small block when the card is narrow, as the lists of the other pages do.
- **Old id:** none

### WR2-028 · /system, a stop that came by a signal

- **Dimension:** correctness · **Severity:** major · **reproduced twice**
- **Where:** /system, a stop that came by a signal · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `system-draining-signal`
- **What a person sees:** The line is the same as for a stop from the app. It does not say "by a signal", and it offers "Withdraw the stop" as the main act; pressed, it answers "The stop could not be withdrawn".
- **Why it is wrong:** system.adoc:241-251: a drain of a signal "shows `by a signal` and no _Keep it running_". The mock serves the origin "a signal" and that it cannot be withdrawn.
- **Picture:** `system-draining-signal__1440__en__light.png`
- **Proposed change:** Write "by a signal" and leave the act out.
- **Old id:** none

### WR2-029 · /system/cleanup after "Ask me again in 3 days" and after "Ignore"

- **Dimension:** ambiguity · **Severity:** major · **reproduced twice**
- **Where:** /system/cleanup after "Ask me again in 3 days" and after "Ignore" · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `cleanup-postponed`, `cleanup-ignored`
- **What a person sees:** The line says "Nothing was deleted. The same items come back in 3 days." (or "3 items are kept for good"), but below it the whole job stays as it was: "due since 2 Sep", all boxes checked, "Ask me again", "Ignore" and "Delete 3 plans" ready to press. After Ignore the tab still counts 4 kept items, not 7.
- **Why it is wrong:** cleanup.adoc:169 "Deciding closes the job"; :172 with no job open the page says when the next check is. The mock closes the job on both acts. After Delete the page does change (cleanup-deleting). Nobody can tell whether the decision counted, and what was just kept can still be deleted.
- **Picture:** `cleanup-postponed__1440__en__light.png`
- **Proposed change:** Close the job on the page as after Delete: the result, then the date it comes back.
- **Old id:** none

### WR2-030 · A project that has finished its setup is asked to start it again

- **Dimension:** correctness · **Severity:** major · **reproduced twice**
- **Where:** Projects, set up a project, after "Record the identity" (`/projects/onboarding/ent-cui`) · **Width:** 1440 · **Language:** en · **Theme:** light
- **Rows:** `project-setup-done`
- **What a person sees:** The act answers "ent-cui is ready" (step 10 of 10). The page then shows "Set up a project", step 1 "Checkout", with the path still in the field and no word that it worked; the project is listed as ready under Projects. A second start is one click away.
- **Why it is wrong:** The runtime said the project is complete; the person is told to begin again and can enrol it a second time.
- **Picture:** `walk/project-setup-after-identity__1440__en__light.png`
- **Proposed change:** After the last step show that the project is ready, with one act to the project.
- **Old id:** none

### WR2-031 · A command to copy holds a placeholder

- **Dimension:** correctness · **Severity:** major · **reproduced twice**
- **Where:** Project, tab Setup, the enrolment file was changed outside the app (twice on the page) · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `project-onboarding-tampered`
- **What a person sees:** "Review the change, then accept it: pm-operator accept-edit enrolment {project_id}."
- **Why it is wrong:** The command does not run as it stands, and the screen does not say which id belongs there.
- **Picture:** `project-onboarding-tampered__1440__en__light.png`
- **Proposed change:** Put the id of the project into the command.
- **Old id:** none

### WR2-032 · The chat does not follow the conversation

- **Dimension:** ux · **Severity:** major · **reproduced twice**
- **Where:** /plans/{id}?chat=open · **Width:** all, worst at 390 px · **Language:** both · **Theme:** both
- **Rows:** `chat-reply`, `chat-plan`
- **What a person sees:** The chat opens at its beginning, and nothing moves after a message is sent, also when the person was at the very end. After every turn the field for the message lies 130 to 420 px below the window (at 390 px at 1,225 of 844, at 1440 px at 1,211 of 900). After the first message the proposal with "Accept" and "Reject" is out of sight; from the second on the reply itself starts at the lower edge or below it. Nothing says that a reply came.
- **Why it is wrong:** chat.adoc:190 and 193: the chat opens at its end, stays at the bottom while the reader is there, and shows "New reply" otherwise. On a phone sending looks as if nothing happened.
- **Picture:** `walk/chat-after-reply__390__en__light.png`
- **Proposed change:** Give the chat its own scroll area with the field always in view, open it at its end, follow new replies, and show the "New reply" pill when the reader has scrolled up.
- **Old id:** none

### WR2-033 · What was typed is lost without a question

- **Dimension:** ux · **Severity:** major · **reproduced twice**
- **Where:** the note of a decision; "What is the work?" of a start; a plan's settings · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `decision-q-012`, `start-sources`, `plan-settings`
- **What a person sees:** The description of new work is gone after another view and Back, and after a reload. When a second source is added beside it, its field disappears without a word and "Continue" leads on without the text; "Add a source", "Description" brings it back. A note on a decision is gone after another view and after a reload. The settings of a plan close with Escape although a value was changed; the value is still there on opening them again and is lost after another view. Nothing asks in any of these places. The designer and the chat keep their text.
- **Why it is wrong:** components-fields.adoc:115: "leaving a changed form — a route change, closing, a reload — asks first. Every form keeps its own changed state and guards its leaving". A description of new work is the longest text a person types here.
- **Picture:** `walk/plan-settings-changed__1440__en__light.png`
- **Proposed change:** Keep typed text as the designer does, or ask before it is dropped; never drop it inside the same form.
- **Old id:** none

### WR2-382 · "Chat" in a review opens behind the dialog

- **Dimension:** bugs · **Severity:** major · **reproduced twice**
- **Where:** /epics/{id}, Findings review, "Chat" beside an item · **Width:** 1440, 390 · **Language:** en · **Theme:** both
- **Rows:** `epic-findings`
- **What a person sees:** Nothing visible happens on the press. The chat opens on the page behind the dialog, below the end of the window, where it can be neither read nor typed into. After the dialog is closed it stands under the list of plans and is headed with the epic, not with the item.
- **Why it is wrong:** work-actions.adoc:414 lets an accepted proposal of this chat change "the item's disposition or rewrite". A person cannot talk about the item, and does not learn that a chat was opened.
- **Picture:** `walk/seen-review-chat__1440__en__light.png`
- **Proposed change:** Open the chat inside the review, about the item, with the field in view.
- **Old id:** none

### WR2-387 · An answer that cannot be undone is sent on the first press

- **Dimension:** correctness · **Severity:** major · **reproduced twice**
- **Where:** /decisions/{id}, "Decide" on a decision that cannot be undone or has several parts · **Width:** 1440, 390 · **Language:** en · **Theme:** both
- **Rows:** `decision-q-009`, `decision-q-012`
- **What a person sees:** The page says "cannot be undone". One press on "Decide" records "Delete them now" at once, and the next decision opens. Nothing restates the answer or what follows from it, and there is no way back. A decision in three parts is sent on one press too.
- **Why it is wrong:** shared/decisions.adoc:92-94: for a costly or irreversible decision "the answer goes to decision.confirm, which restates what follows"; :104: it "shows every part with its answer and what follows from it; the operator confirms the whole, or goes back to a part". Pausing a plan asks; deleting published endpoints does not.
- **Picture:** `walk/irreversible-chosen__1440__en__light.png`
- **Proposed change:** Restate the answer and what follows from it before it is sent, for what is costly, cannot be undone or has several parts.
- **Old id:** none

## Minor (253)

### WR2-034 · an address the app does not know

- **Dimension:** correctness · **Severity:** minor · **lowered on the second look: the rail and the bottom bar still lead on**
- **Where:** an address the app does not know · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `missing-address`, `kit`
- **What a person sees:** A bare "404" and "Not Found" stand glued to the top-left corner of the content, the top of the digits touching the header line. The words are English in the German app too. The rail and the trail say "What waits" / "Was wartet" although that view is not shown. The page itself has no sentence and no act; only the rail or the bottom bar leads on.
- **Why it is wrong:** README.adoc:502: "A route that is not one of these opens the overview for a paired, onboarded browser … it never opens a blank page". The marked rail entry tells the person that they are in What waits.
- **Picture:** `missing-address__768__de__light.png`
- **Proposed change:** Open the overview, or show the app's own page: "There is no such page", one sentence, one act to the overview, in the reader's language, with no rail entry marked.
- **Old id:** none

### WR2-035 · What waits, every row with a reason

- **Dimension:** bugs · **Severity:** minor
- **Where:** What waits, every row with a reason · **Width:** 1024, 768, 390 · **Language:** both · **Theme:** both
- **Rows:** `waits-running-work`, `waits-setup-only`, `waits-needs-changed`, `waits-needs-resolved`, `waits-overdue`, `waits-320`, `waits-marks`, `decisions-running-work`, `decisions`, `decision-q-007`, `decision-q-009`, `decision-q-012`, `decision-q-031`, `decision-wr-2`, `decision-wr-3`, `decision-q-015`, `decision-q-016`, `decision-own-words`, `decision-chosen`, `control-holds`, `decision-later`, `decision-arrives`
- **What a person sees:** The reason tag falls to a line of its own under the act: "Relay Hardening … Triage", below it "! new findings". At 1024 about 400 px between title and act stay empty. At 1440 the same reason stands left of the act.
- **Why it is wrong:** components-tags.adoc:290-294 puts the reason before the act and the acts last in the row. The order turns round below 1440 and each row grows by a line, so fewer waiting items fit on the screen.
- **Picture:** `waits-running-work__1024__de__light.png`
- **Proposed change:** Keep the reason left of the act on the first line wherever both fit; on the phone put the reason first on the second line.
- **Old id:** none

### WR2-036 · What waits, decision rows

- **Dimension:** ambiguity · **Severity:** minor
- **Where:** What waits, decision rows · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `waits-running-work`, `waits-setup-only`, `waits-overdue`, `waits-320`, `waits-marks`, `control-holds`
- **What a person sees:** A decision row carries the mark of its plan, epic or project and the plan's title, with no reason and no question. Three rows read "Drop the legacy endpoints"; only the act "Decide" tells that two of them are decisions. One row alone (Q-016) shows the diamond.
- **Why it is wrong:** components-tags.adoc:117: "A row that is itself the decision (a row of kind Decision) carries no `! decision`: its kind already says what it is". Here the kind mark says plan, so nothing says it.
- **Picture:** `waits-running-work__1440__en__light.png`
- **Proposed change:** Give every decision row the decision's diamond and its question as title; name the plan in the second line.
- **Old id:** VA-26

### WR2-037 · address of an object that does not exist

- **Dimension:** consistency · **Severity:** minor
- **Where:** address of an object that does not exist · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `missing-plan`, `missing-epic`, `missing-project`, `missing-decision`, `epic-legacy-ended`, `decomposition-storage`, `report-0143`, `report-0120`
- **What a person sees:** Four pages say the same in four ways. Plan: "This entry does not exist" with "Back to the plans list". Epic: the same text, but the only act is "Try again". Project: "There is no such project" with "All projects". Decision: "There is no such decision" with "Back".
- **Why it is wrong:** For the epic the text says "pick the entry from the list again" and the button cannot do that; trying again can never succeed. No list is called "plans list": the rail says "Running work". components.adoc:366: "a page has no Back of its own".
- **Picture:** `missing-epic__1440__en__light.png`
- **Proposed change:** One pattern: "There is no such epic", one sentence, one act named like the rail entry ("Running work", "All projects", "All decisions").
- **Old id:** VA-09

### WR2-038 · trail in the top bar on the phone

- **Dimension:** bugs · **Severity:** minor
- **Where:** trail in the top bar on the phone · **Width:** 390, 320 · **Language:** both · **Theme:** both
- **Rows:** `missing-plan`, `missing-epic`, `missing-project`, `missing-decision`, `missing-report`, `settings-access`, `settings-browser`, `device-rename`, `device-revoke-others`, `lan-details`, `listener-off`, `waits-320`, `overview-320`, `device-revoke`, `device-revoke-this`, `help-single-off`, `overview-project`, `work-long-list`, `work-long-list-plan`, `work-twenty-running`, `plan`, `plan-running`, `plan-more`, `plan-phase-init`, `plan-phase-refine`, `plan-phase-outline`, `plan-phase-plan`, `plan-phase-execute`, `plan-phase-sanity-check`, `plan-phase-finalize`, `plan-loopback`, `plan-nested-3-deep`, `plan-new-version`, `plan-tokens-complete`, `plan-tokens-none`, `plan-tokens-not-measured`, `plan-pruned-lane`, `plan-ended`, `task-failed-tool`, `task-off-track`, `task-ended`, `task-running`, `plan-node`, `plan-intent`, `plan-intent-none`, `plan-intent-relay-metrics`, `plan-intent-relay-auth-v2`, `plan-changes`, `plan-changes-unavailable`, `plan-waiting`, `plan-paused`, `plan-auth`, `plan-storage-v2`, `plan-session-log`, `epic`, `epic-intent`, `epic-landings`, `epic-reviews`, `epic-events`, `epic-running-work`, `epic-tokens`, `epic-legacy-ended`, `epic-plan-in-place`, `epic-platform-setup`, `decomposition`, `decomposition-storage`, `plan-outline`, `plan-node-refine`, `plan-head-open`, `epic-more`, `epic-tokens-split`, `epic-plan-row-open`, `decomposition-add`, `decomposition-edit`, `plan-change-row`, `plan-intent-not-read`, `plan-loading`, `plan-failed`, `plan-320`, `ended-none`, `task-no-activity`, `epic-filter`, `plan-changes-hunks`, `decision-answered-elsewhere`, `hold-relay-cursor-order`, `hold-retried`, `chat-plan`, `review`, `epic-next`, `decision-withdrawn`, `control-ready`, `control-pause-withdrawn`, `decision-none-fits`, `control-overdue`, `control-overdue-clears`, `decisions-loading`, `decisions-failed`, `decision-arrives`, `decision-answered-open`, `decision-320`, `epic-menu-disabled`, `epic-automatic-off`, `epic-decompose-again`, `decision-read-back`, `chat-answered`, `chat-reply-lost`, `chat-reply-too-long`, `chat-not-sent`, `chat-other-device`, `chat-accepted`, `chat-rejected`, `chat-composer-reference`, `chat-composer-long`, `project`, `project-setup`, `project-core`, `project-no-plans`, `project-unenrolled`, `project-onboarding`, `project-onboarding-run`, `project-onboarding-run-showroom`, `project-setup-done`, `sources-git`, `start-project`, `start-showroom`, `start-sources`, `start-chat`, `start-documents`, `start-follow-up`, `start-issue-failed`, `start-lesson`, `start-rate-limited`, `start-recipe`, `start-refused`, `start-unscreened`, `start-epic`, `start-epic-adopt`, `project-ended`, `start-add-menu`, `start-add-issue`, `start-add-pr`, `start-add-documents`, `start-add-lesson`, `start-described`, `start-proposal`, `start-recipe-chosen`, `source-local-panel`, `source-local-added`, `source-pr-added`, `source-grant-refused`, `source-grant-issue-added`, `source-ready`, `source-started`, `source-lesson-added`, `sources-lessons`, `start`, `start-entry-continue`, `start-local-changes`, `start-pull-request`, `start-pull-request-not-open`, `start-pull-request-flagged`, `start-local-changes-captured`, `project-add`, `start-choice`, `source-lesson-panel`, `project-setup-identity`, `project-more`, `pr-taken`, `pr-not-open`, `pr-flagged`, `local-not-offered`, `local-captured`, `start-chat-open`, `epic-ready`, `epic-started`, `recipe-audit`, `onb-settings-choose`, `set-settings-choose`, `set-settings-reduced-aspects`, `settings-setup`, `settings-credentials`, `settings-consents`, `settings-retention`, `change-language`, `change-harness`, `change-catalogue`, `change-roles`, `change-defaults`, `consent-withdrawn`, `retention-invalid`, `retention-saved`, `onb-settings-store-credential`, `onb-settings-verify-providers`, `onb-settings-conflict`, `onb-settings-withdraw`, `onb-settings-documents-mode`, `onb-settings-plan-defaults`, `onb-settings-cleanup-durations`, `onb-settings-record`, `set-language-reconfigure`, `set-harness-reconfigure-consent`, `set-harness-reconfigure`, `set-catalogue-reconfigure`, `set-roles-reconfigure`, `set-roles-speech`, `set-roles-speech-consent`, `set-roles-speech-check`, `set-roles-speech-write`, `set-store-reconfigure`, `set-settings-store-credential`, `set-settings-verify-providers`, `set-providers-verified`, `set-providers-reconfigure`, `set-defaults-reconfigure`, `settings-failed`, `settings-machine`, `reports`, `reports-unread`, `reports-all-read`, `reports-empty`, `report-0143`, `report-0144`, `report-0145`, `report-0146`, `report-0131`, `report-0120`, `completion-landed`, `completion-nothing`, `completion-aborted`, `completion-failed`, `report-chat`, `system-running`, `system-draining`, `system-draining-signal`, `system-stopped`, `system-restarting`, `system`, `system-stop`, `system-upgrade`, `cleanup-idle`, `cleanup-preview`, `cleanup-kept-items`, `cleanup-items-25`, `cleanup-delete-confirm`, `cleanup-kept`, `designer-ready`, `report-row-menu`, `report-text`, `reports-loading`, `reports-failed`, `reports-filtered`, `cleanup-none-checked`, `cleanup-deleting`, `cleanup-postponed`, `cleanup-ignored`, `cleanup-item-open`, `cleanup-release-all`, `designer-unit-menu`, `designer-blocks`, `designer-about`, `designer-paste`, `designer-template`, `designer-outline`, `designer-upload`
- **What a person sees:** The trail is cut hard in the middle of letters with no sign of it: "Laufenc / does-", "Proje / does-not", "Maschin / Einstellunge", "Aufzeichnung / Bericht". At 320 the names of the lists are cut too: "Work / What wai", "Laufende Arbe". On a plan only icons with "F" and "l" stay.
- **Why it is wrong:** navigation.adoc:268 and README.adoc:158 want the path "shortened in the middle". At 390 the machine name beside it keeps its full width although it matters less here; at 320 it is shortened with "…", the trail is not.
- **Picture:** `missing-plan__390__de__dark.png`
- **Proposed change:** On the phone show only the last segment (with the way up) and end a shortened word with "…".
- **Old id:** VA-02

### WR2-039 · page "This screen is not available in the web app"; the ten rows that show the same screen have it too; the page of an ended pairing

- **Dimension:** bugs · **Severity:** minor
- **Where:** page "This screen is not available in the web app"; the ten rows that show the same screen have it too; the page of an ended pairing · **Width:** 1440, 1024, 768 in German; 768 in English; the ended pairing at 390 in both · **Language:** both · **Theme:** both
- **Rows:** `entry-ready`, `revoked-by-device`, `revoked-in-terminal`, `revoked-expired`, `entry-paired`, `entry-lan-open`, `entry-unonboarded`, `entry-onboarding`, `entry-web-app`, `web-paired`, `wait-choose`, `wait-check`, `wait-moved`, `wait-cancelled`, `decision-q-012`, `decision-q-031`, `decision-wr-2`, `decision-wr-3`, `decision-q-016`, `decision-none-fits`, `onb-onboard-mode`, `onb-language-choose`, `onb-harness-choose`, `onb-harness-tokens-complete`, `onb-harness-tokens-partial`, `onb-harness-tokens-not-reported`, `onb-harness-probe-failed`, `onb-harness-enrol`, `onb-harness-unknown`, `onb-catalogue-models`, `onb-catalogue-select`, `onb-roles-review`, `onb-roles-propose`, `onb-roles-speech-check`, `onb-roles-speech-write`, `onb-roles-validate`, `onb-store-choose`, `onb-store-check`, `onb-providers-select`, `onb-sonar-key`, `onb-providers-failed`, `onb-defaults-review`, `onb-defaults-validate`, `onb-defaults-record`, `onb-onboard-summary`, `onb-store-reconfigure`, `onb-providers-verified`, `onb-defaults-reconfigure`, `change-language`, `change-harness`, `change-catalogue`, `change-roles`, `change-defaults`
- **What a person sees:** The two lines of the heading "Dieser Bildschirm ist in der Web-App nicht verfügbar" run into each other: the descenders of the first line touch the capitals of the second.
- **Why it is wrong:** Overlapping text. The heading of the page `unreachable` wraps at 768 in German with a proper distance.
- **Picture:** `entry-ready__768__de__light.png`
- **Proposed change:** Give the heading the line height of the other page headings.
- **Old id:** none

### WR2-040 · page before the onboarding is complete; page of an ended pairing

- **Dimension:** ux · **Severity:** minor
- **Where:** page before the onboarding is complete; page of an ended pairing · **Width:** 390 · **Language:** both · **Theme:** both
- **Rows:** `entry-ready`, `revoked-by-device`, `revoked-in-terminal`, `revoked-expired`, `entry-paired`, `entry-lan-open`, `entry-unonboarded`, `entry-onboarding`, `entry-web-app`, `web-paired`, `wait-choose`, `wait-check`, `wait-moved`, `wait-cancelled`, `project-onboarding`, `project-onboarding-run`, `project-onboarding-run-showroom`, `project-setup-done`, `project-setup-abandon`, `project-add`, `project-setup-identity`, `onb-onboard-mode`, `onb-auto-consent`, `onb-auto-scan`, `onb-auto-result`, `onb-language-choose`, `onb-harness-consent`, `onb-harness-choose`, `onb-harness-not-logged-in`, `onb-harness-tokens-complete`, `onb-harness-tokens-partial`, `onb-harness-tokens-not-reported`, `onb-harness-probe-consent`, `onb-harness-probe`, `onb-harness-blocked`, `onb-harness-all-failed`, `onb-harness-probe-failed`, `onb-harness-scan`, `onb-harness-none`, `onb-harness-confirm`, `onb-harness-enrol`, `onb-harness-unknown`, `onb-harness-add`, `onb-harness-add-consent`, `onb-harness-verify-profile`, `onb-harness-add-confirm`, `onb-harness-install-profile`, `onb-catalogue-consent`, `onb-catalogue-models`, `onb-catalogue-advise`, `onb-catalogue-select`, `onb-catalogue-record`, `onb-roles-review`, `onb-roles-consent`, `onb-roles-speech`, `onb-roles-propose`, `onb-roles-speech-consent`, `onb-roles-speech-check`, `onb-roles-speech-write`, `onb-roles-validate`, `onb-store-choose`, `onb-store-consent`, `onb-store-check`, `onb-store-record`, `onb-providers-consent`, `onb-providers-select`, `onb-github-consent`, `onb-github-check`, `onb-sonar-consent`, `onb-sonar-key`, `onb-providers-credentials`, `onb-providers-verify-consent`, `onb-providers-verify`, `onb-providers-failed`, `onb-providers-record`, `onb-defaults-review`, `onb-defaults-validate`, `onb-defaults-record`, `onb-onboard-summary`, `onb-language-reconfigure`, `onb-harness-reconfigure-consent`, `onb-harness-reconfigure`, `onb-catalogue-reconfigure`, `onb-roles-reconfigure`, `onb-store-reconfigure`, `onb-providers-verified`, `onb-providers-reconfigure`, `onb-defaults-reconfigure`, `change-language`, `change-harness`, `change-catalogue`, `change-roles`, `change-defaults`
- **What a person sees:** The brand floats beside a tall column of three theme choices and the language button. The page's own content starts about 400 px down. On the page of an ended pairing the card opens with "Design: Hell, Dunkel, System" and "EN"; that the pairing is over comes after them, about 460 px down.
- **Why it is wrong:** The pairing page (row `pair`, 390) now puts the task first and these choices after it; the same fault stayed here.
- **Picture:** `entry-ready__390__de__dark.png`
- **Proposed change:** Brand in one line at the top, then the task; theme and language after it, as on the pairing page.
- **Old id:** VA-56

### WR2-041 · pairing page, the two terminal commands

- **Dimension:** completeness · **Severity:** minor
- **Where:** pairing page, the two terminal commands · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `pair`, `pair-typed`, `pair-refused`, `pair-short`, `revoked-unknown`, `entry`
- **What a person sees:** The two commands "pm-operator web open --pair" and the SSH one stand as plain text; no "Copy" is offered.
- **Why it is wrong:** entry.adoc:40-41 draws `pm-operator web open --pair [ Copy ]`. The page "The runtime is stopped." (row `system-stopped`) offers "Copy the command" beside its command.
- **Picture:** `pair__1440__en__light.png`
- **Proposed change:** Put "Copy the command" beside each command.
- **Old id:** none

### WR2-042 · page "plan-marshall is not reachable on this machine"

- **Dimension:** completeness · **Severity:** minor
- **Where:** page "plan-marshall is not reachable on this machine" · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `unreachable`
- **What a person sees:** The page has only text and a command; there is no mascot.
- **Why it is wrong:** entry.adoc (#listener-off): "The figure: … the mascot, full figure, 160-200 px, in the pose `searching` … the page that says the runtime is not reachable carries the same figure".
- **Picture:** `unreachable__1440__en__light.png`
- **Proposed change:** Add the searching mascot beside the text, or strike the sentence from the design.
- **Old id:** none

### WR2-043 · machine name in the top bar

- **Dimension:** correctness · **Severity:** minor
- **Where:** machine name in the top bar · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `unreachable`
- **What a person sees:** The machine is called "local-machine"; every other view calls it "mock-machine".
- **Why it is wrong:** Nothing answered, so the app shows a name nobody told it. A person with several machines is given a wrong name exactly when one of them fails.
- **Picture:** `unreachable__1440__en__light.png`
- **Proposed change:** Show the last known name, or no name while none is known.
- **Old id:** none

### WR2-044 · address of a report that does not exist

- **Dimension:** correctness · **Severity:** minor
- **Where:** address of a report that does not exist · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `missing-report`
- **What a person sees:** "does-not-exist is no report of this machine; reports lists the unread ones." / "reports listet die ungelesenen."
- **Why it is wrong:** "reports" is the command of the terminal client (terminal-client/24-reports.adoc:249). In the web app the sentence has no meaning, and in German an English word opens the clause.
- **Picture:** `missing-report__390__de__dark.png`
- **Proposed change:** "There is no report does-not-exist. The unread reports are below."
- **Old id:** none

### WR2-045 · Settings, Access, a device being renamed

- **Dimension:** bugs · **Severity:** minor
- **Where:** Settings, Access, a device being renamed · **Width:** all, worst at 1024 and 390 · **Language:** both · **Theme:** both
- **Rows:** `device-rename`
- **What a person sees:** While the name is edited, "Rename" and "⋯" of the same row stay beside "Save" and "Cancel". At 1024 "Cancel" falls to a second line, at 390 in German both do, and the "⋯" of all rows leave the visible part of the card; at 768 in German "Benenne es um" is cut by the card's edge in every row.
- **Why it is wrong:** components-fields.adoc:88: "keeps the field, Save and Cancel on one line …; the row's other acts are hidden while it edits".
- **Picture:** `device-rename__390__de__dark.png`
- **Proposed change:** Hide the other acts of the row while it is edited and keep field, Save and Cancel together.
- **Old id:** none

### WR2-046 · Settings, Access, the line of the network listener

- **Dimension:** ambiguity · **Severity:** minor
- **Where:** Settings, Access, the line of the network listener · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `settings-access`, `device-rename`, `device-revoke-others`, `lan-details`, `listener-off`, `device-revoke`, `device-revoke-this`
- **What a person sees:** "Network listener: on.", then "Network access" as bare text, then "Turn the network listener off". "Network access" is an act that opens a dialog but looks like a label. In its dialog the red act is "Turn the network access off". In German the head says "Netzwerkzugang an" and the line "Netzwerk-Listener: an."
- **Why it is wrong:** One thing has two names, and one act has two labels; components.adoc:375 asks for one label per act. A person cannot tell whether two switches exist.
- **Picture:** `settings-access__1440__en__light.png`
- **Proposed change:** One name everywhere ("Network listener"), and "Show the addresses…" for the act that opens the dialog.
- **Old id:** none

### WR2-047 · Settings, Access, revoke all other devices

- **Dimension:** ambiguity · **Severity:** minor
- **Where:** Settings, Access, revoke all other devices · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `device-revoke-others`, `project-unenrol-confirm`, `project-released-running`
- **What a person sees:** The title says "Revoke 3 devices other than this one (Mock Browser)?", the text "It is signed out at once; its open pages close", the buttons "Keep it" and "Revoke it". The name to type is that of the device that stays.
- **Why it is wrong:** Three devices are named "it". Typing "Mock Browser" and pressing "Revoke it" reads as if Mock Browser were revoked.
- **Picture:** `device-revoke-others__1440__en__light.png`
- **Proposed change:** "They are signed out at once", "Keep them", "Revoke 3 devices", and list the three names.
- **Old id:** none

### WR2-048 · Settings, the tabs

- **Dimension:** ux · **Severity:** minor
- **Where:** Settings, the tabs · **Width:** 390, and 768 in German · **Language:** both · **Theme:** both
- **Rows:** `settings-access`, `settings-browser`, `device-rename`, `device-revoke-others`, `lan-details`, `listener-off`, `device-revoke`, `device-revoke-this`, `help-single-off`, `epic`, `epic-intent`, `epic-landings`, `epic-reviews`, `epic-events`, `onb-settings-choose`, `set-settings-choose`, `set-settings-reduced-aspects`, `settings-setup`, `settings-credentials`, `settings-consents`, `settings-retention`, `consent-withdrawn`, `retention-invalid`, `retention-saved`, `onb-settings-store-credential`, `onb-settings-verify-providers`, `onb-settings-conflict`, `onb-settings-withdraw`, `onb-settings-documents-mode`, `onb-settings-plan-defaults`, `onb-settings-cleanup-durations`, `onb-settings-record`, `set-language-reconfigure`, `set-harness-reconfigure-consent`, `set-harness-reconfigure`, `set-catalogue-reconfigure`, `set-roles-reconfigure`, `set-roles-speech`, `set-roles-speech-consent`, `set-roles-speech-check`, `set-roles-speech-write`, `set-store-reconfigure`, `set-settings-store-credential`, `set-settings-verify-providers`, `set-providers-verified`, `set-providers-reconfigure`, `set-defaults-reconfigure`, `settings-failed`, `settings-machine`
- **What a person sees:** The tabs run out of the picture. In German the phone shows "Einrichtung Zugang Zugangsdaten Zustimmungen" and ends cleanly, so nothing tells that "Aufbewahrung" and "Dieser Browser" follow.
- **Why it is wrong:** Hidden content needs a sign. On the phone "This browser" is the only place for theme and language, because the rail's foot is missing there.
- **Picture:** `settings-access__390__de__light.png`
- **Proposed change:** Fade the edge or show an arrow while more tabs follow, or let the tabs wrap.
- **Old id:** OD 16/18/23

### WR2-049 · foot of the collapsed rail

- **Dimension:** bugs · **Severity:** minor
- **Where:** foot of the collapsed rail · **Width:** 1440, 1024, 768 · **Language:** both · **Theme:** both
- **Rows:** `rail-collapsed`
- **What a person sees:** The labels of the theme choice are cut by the narrow rail: "Syste", "Dunk"; "Dark" touches the edge.
- **Why it is wrong:** README.adoc:146: "collapsible to 64 px (icons with their labels as tooltips)". Overtaken since: language and theme leave the rail (operator, 2026-12-25, PLAN-43).
- **Picture:** `rail-collapsed__768__de__dark.png`
- **Proposed change:** None in the rail. The new places come with PLAN-43.
- **Old id:** PLAN-259 rendered checks of the rail

### WR2-050 · Running work, filter with text

- **Dimension:** bugs · **Severity:** minor
- **Where:** Running work, filter with text · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `filter-none`, `overview-filter-match`, `ended-filter`, `epic-filter`, `project-filter-none`, `project-filter-match`, `reports-filtered`
- **What a person sees:** Two clear crosses stand side by side in the filter field, a blue one and a grey one.
- **Why it is wrong:** view-density-and-filtering.adoc:59-72 knows one clear control. The find panel's field shows one.
- **Picture:** `filter-none__1440__en__light.png`
- **Proposed change:** Keep only the app's own cross.
- **Old id:** none

### WR2-051 · find panel with matches

- **Dimension:** completeness · **Severity:** minor
- **Where:** find panel with matches · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `palette-results`, `palette-marks`
- **What a person sees:** The headings "epic" and "plan" come twice; the second pair holds ended work, which only the grey word "ended" behind each title tells. At 1440 the visible list ends in the bare heading "epic" (at 1024 "report", at 390 "Plan"), with no sign that more follows. Epics, decisions and reports show no place; one epic is shown by its id "relay-docs-epic".
- **Why it is wrong:** shared/needs-and-find.adoc names each kind once, sets the ended matches after the running ones and shows "epic Relay Hardening pm-mcp-clients".
- **Picture:** `palette-results__1440__en__light.png`
- **Proposed change:** Head the second part "ended", show the place on every match, use the title, and show that the list scrolls.
- **Old id:** VA-06

### WR2-052 · dialog of the shortcuts

- **Dimension:** ambiguity · **Severity:** minor
- **Where:** dialog of the shortcuts · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `shortcut-help`, `help-single-off`
- **What a person sees:** "/" stands twice with two meanings: "Focus filter" and "Focus filter or open find". "Open command palette" / "Öffne Befehlspalette" names something the app calls "Search" / "Suche". The dialog opens with a violet frame that other dialogs do not have.
- **Why it is wrong:** A help that names one key twice leaves open what it does; a person looks for a "palette" that no screen shows.
- **Picture:** `shortcut-help__1440__en__light.png`
- **Proposed change:** One line for "/": "Filter the list, or search where there is none"; "Open the search" for the other.
- **Old id:** none

### WR2-053 · phone, More

- **Dimension:** completeness · **Severity:** minor
- **Where:** phone, More · **Width:** 390 · **Language:** both · **Theme:** both
- **Rows:** `bottom-more`
- **What a person sees:** The sheet "All destinations" / "Alle Ziele" has no visible close. "More" carries a "7", but in the sheet neither Reports nor another entry shows a number.
- **Why it is wrong:** README.adoc:158: "the same list the rail carries", :146: "A destination that carries a count shows it beside its label". The 7 cannot be traced to its place, and a phone has no Esc key.
- **Picture:** `bottom-more__390__en__light.png`
- **Proposed change:** Show the counts beside Reports, What waits and Decisions, and a "Close" in the head of the sheet.
- **Old id:** none

### WR2-054 · Running work, levels hidden on the left

- **Dimension:** completeness · **Severity:** minor
- **Where:** Running work, levels hidden on the left · **Width:** 1440, 1024 · **Language:** both · **Theme:** both
- **Rows:** `task-running`, `plan`, `task-failed-tool`, `task-no-activity`
- **What a person sees:** On a task the lens and project levels are hidden, on a plan too, but no strip with their marks and names stands at the left. Only the trail in the top bar leads back.
- **Why it is wrong:** navigation.adoc, The Gap Strip: "When levels are hidden on the left, a narrow strip at the left edge shows them … with their names visible". The peek at a hidden level depends on it. Minor because the trail offers the same steps.
- **Picture:** `task-running__1440__en__light.png`
- **Proposed change:** Draw the strip as designed, or strike it from the design and name the trail as the way back.
- **Old id:** none

### WR2-055 · Settings, Retention, a number out of range

- **Dimension:** ux · **Severity:** minor
- **Where:** Settings, Retention, a number out of range · **Width:** 1440 · **Language:** en · **Theme:** light
- **Rows:** `retention-invalid`
- **What a person sees:** With "-5" in "Keep finished work for" the message "At least 7 days, or never." stands at the top of the page, above the heading. The field keeps its normal border and "Keep these durations" stays pressable.
- **Why it is wrong:** components-fields.adoc:106: "An error that belongs to one field stands under it … Never at the top of the page"; :89: "Invalid is the danger border and a `FieldError`".
- **Picture:** `retention-invalid__1440__en__light.png`
- **Proposed change:** Red border on the field and the message under it.
- **Old id:** none

### WR2-056 · page of an ended pairing, the reason

- **Dimension:** correctness · **Severity:** minor
- **Where:** page of an ended pairing, the reason · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `revoked-by-device`, `revoked-in-terminal`
- **What a person sees:** The moment stands in the form of the machine: "It was revoked from Safari on iPad 2026-10-16T16:30:00Z.", "Er wurde 2026-10-16T16:30:00Z im Terminal entfernt." On the phone it breaks inside the date.
- **Why it is wrong:** shared/texts-and-languages.adoc:257: "No ISO string, ever"; entry.adoc:89 draws "It was revoked from iPad (Safari) 14:32." The time is that of UTC, so a person in another zone reads a wrong hour. What waits writes "16 Oct, 16:25".
- **Picture:** `revoked-by-device__1440__en__light.png`
- **Proposed change:** "It was revoked from Safari on iPad on 16 Oct, 18:30.", in the person's own time.
- **Old id:** none

### WR2-057 · page of an ended pairing, pairing expired

- **Dimension:** completeness · **Severity:** minor
- **Where:** page of an ended pairing, pairing expired · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `revoked-expired`
- **What a person sees:** The runtime ends the pairing with the reason "expired", the page says only "Its pairing is no longer accepted." / "Seine Kopplung wird nicht mehr akzeptiert." That it ran out because the browser was not used stays unsaid.
- **Why it is wrong:** entry.adoc:94-95: expired reads "It expired after not being used since yesterday."; the line shown is the one for "no reason known" (:97). The event sent for the picture named the reason but no date; a person may take the end for a revocation.
- **Picture:** `revoked-expired__1440__en__light.png`
- **Proposed change:** "It expired because it was not used for a long time.", with the date where it is known.
- **Old id:** none

### WR2-058 · /overview opened with a pairing the runtime no longer accepts

- **Dimension:** completeness · **Severity:** minor
- **Where:** /overview opened with a pairing the runtime no longer accepts · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `revoked-unknown`
- **What a person sees:** The browser lands on the plain page "Pair this browser" with the big waving mascot, as on a first visit. No word says that it was paired and no longer is.
- **Why it is wrong:** entry.adoc:63: "a page opened later gets the refusal on its first request. Either way the app … shows the pairing page with the reason above it"; :97 the line "Its pairing is no longer accepted." Row `revoked-expired` shows that line.
- **Picture:** `revoked-unknown__1440__en__light.png`
- **Proposed change:** The page "This browser is no longer paired" with "Its pairing is no longer accepted."
- **Old id:** none

### WR2-059 · page of an ended pairing, the way back

- **Dimension:** completeness · **Severity:** minor
- **Where:** page of an ended pairing, the way back · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `revoked-by-device`, `revoked-in-terminal`, `revoked-expired`
- **What a person sees:** The page has no field for a code and no command. It says "run pm-operator in a terminal of this machine", in plain type and broken at its hyphen ("pm- / operator"); the command that gives a code appears only after "Pair this browser".
- **Why it is wrong:** entry.adoc:66-80 draws the field "Code" and the two commands `pm-operator web open --pair` and `pm-operator web pair` on this page. shared/paired-devices.adoc:65-72 draws the page as it is now: the two documents contradict each other.
- **Picture:** `revoked-in-terminal__1024__de__light.png`
- **Proposed change:** The reason above the code form with its two commands, on one page; and one of the two drawings struck.
- **Old id:** none

### WR2-060 · first view after pairing

- **Dimension:** completeness · **Severity:** minor
- **Where:** first view after pairing · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `pair-done`
- **What a person sees:** The app opens What waits. No word says that the pairing worked or under which name this browser is now listed, and no "Rename" is offered.
- **Why it is wrong:** entry.adoc:22: "then the app opens with the note `Paired as Firefox on mbp-oliver` and a link _Rename_ to the paired devices"; texts :185-190. The name is what a person needs later to revoke the right device.
- **Picture:** `pair-done__1440__en__light.png`
- **Proposed change:** One line above the view: "Paired as Firefox on mbp-oliver · Rename".
- **Old id:** none

### WR2-061 · find panel after a failed search

- **Dimension:** completeness · **Severity:** minor
- **Where:** find panel after a failed search · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `find-failed`
- **What a person sees:** Under the typed "relay" stands only the button "Try again" / "Erneut versuchen". No word says that the search failed.
- **Why it is wrong:** Named rule (visibility of the system's state; WCAG 3.3.1 names the error in text). needs-and-find.adoc:56 asks for the button only, but every other failed read says what happened (row `waits-failed`), and no match is said in words (row `palette-none`).
- **Picture:** `find-failed__1440__en__light.png`
- **Proposed change:** "The search did not work." before "Try again".
- **Old id:** none

### WR2-062 · What waits after a failure inside the server (500, `internal_error`)

- **Dimension:** ambiguity · **Severity:** minor
- **Where:** What waits after a failure inside the server (500, `internal_error`) · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `waits-failed`, `waits-failed-details`, `overview-failed`, `plan-intent-not-read`, `plan-failed`, `reports-failed`, `system-failed`, `epic-findings-promote`, `decisions-failed`, `projects-failed`
- **What a person sees:** "The runtime refused the request. Update the client and try again; if the refusal stays, look at the details." The details say "The refusal carries a code this client does not know." and `internal_error`.
- **Why it is wrong:** Nothing was refused: the server failed. A person is sent to update a client, a word the web app does not explain, instead of waiting or looking at the runtime. components.adoc:503: the title "says what happened", the sentence "is the fix". The shared fallback is by design; its words do not fit a server failure. The same words in WR2-062 and WR2-152.
- **Picture:** `waits-failed-details__1440__en__light.png`
- **Proposed change:** "plan-marshall could not answer. Try again; if it stays, look at System." for every failure of the server.
- **Old id:** none

### WR2-063 · notice above the view after the live connection is lost

- **Dimension:** ambiguity · **Severity:** minor
- **Where:** notice above the view after the live connection is lost · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `stream-offline`
- **What a person sees:** The notice says "The event stream is offline" / "Der Ereignisstrom ist offline". It does not say that the rows below may be old; they go on saying "running", "waiting for you" and "! 18".
- **Why it is wrong:** Named rule (plain words; say what the state means for the person). "Event stream" is a word of the technique that no other view uses. components.adoc:503: the title "says what happened"; the sentence that helps is missing in the one-line form. What "Details" holds was not pictured.
- **Picture:** `stream-offline__1440__en__light.png`
- **Proposed change:** "No live connection. What you see may be out of date." with "Try again".
- **Old id:** none

### WR2-064 · /overview?mode=ended, column Outcome

- **Dimension:** consistency · **Severity:** minor
- **Where:** /overview?mode=ended, column Outcome · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `overview-ended`, `ended-filter`, `project-ended`
- **What a person sees:** "cancelled" and "abandoned" carry the red dot of a failure.
- **Why it is wrong:** components-tags.adoc:97 lists "ended, cancelled" as neutral; components-tags.adoc:89 keeps danger for "failed, landing failed".
- **Picture:** `overview-ended__1440__en__light.png`
- **Proposed change:** Give cancelled and abandoned the neutral dot.
- **Old id:** none

### WR2-065 · Filter of Running work, of ended work and of an epic's plans

- **Dimension:** ambiguity · **Severity:** minor
- **Where:** Filter of Running work, of ended work and of an epic's plans · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `overview`, `overview-by-epic`, `overview-ended`, `overview-project`, `overview-running-work`, `overview-plan-ending`, `overview-needs-changed`, `overview-needs-resolved`, `work-twenty-running`, `marks-overview`, `epic`, `epic-running-work`, `epic-tokens`, `epic-plan-in-place`, `overview-row-menu`, `epic-more`, `epic-tokens-split`, `decisions-running-work`, `decisions`, `decision-q-007`, `decision-q-009`, `decision-q-012`, `decision-q-031`, `decision-wr-2`, `decision-wr-3`, `decision-q-015`, `decision-q-016`, `decision-answered-elsewhere`, `decision-own-words`, `decision-chosen`, `decision-decided`, `decision-withdrawn`, `decision-later`, `decision-none-fits`, `decision-arrives`, `epic-automatic-off`
- **What a person sees:** Under an empty filter field stands "3 matches" / "11 Treffer"; in the view by epic it says "1 match" above one epic and three plans.
- **Why it is wrong:** view-density-and-filtering.adoc:67 "The region is always in the document, empty while no filter is active".
- **Picture:** `overview-by-epic__1440__en__light.png`
- **Proposed change:** Show the count only while something is typed.
- **Old id:** none

### WR2-066 · /overview?group=epic, the epic's row

- **Dimension:** completeness · **Severity:** minor
- **Where:** /overview?group=epic, the epic's row · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `overview-by-epic`
- **What a person sees:** The epic row says only "1 running · 3 staged". State, since when it runs and how many plans shipped are missing.
- **Why it is wrong:** plan-overview.adoc:81-86: "since when it runs" and "plans shipped of all (`4 of 9 plans`)".
- **Picture:** `overview-by-epic__1440__en__light.png`
- **Proposed change:** Add the time and the shipped plans of all to the epic row; the state where the runtime serves it.
- **Old id:** none

### WR2-067 · Running work, plan rows

- **Dimension:** completeness · **Severity:** minor
- **Where:** Running work, plan rows · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `overview`, `overview-project`, `overview-running-work`, `overview-plan-ending`, `overview-needs-changed`, `overview-needs-resolved`, `marks-overview`, `overview-row-menu`, `overview-filter-match`
- **What a person sees:** A row shows one time ("70 d 4 h"). It is not said whether that is the plan or the phase.
- **Why it is wrong:** plan-overview.adoc:81 "since when it runs, and since when it is in the current phase (`2 h 10 min · in execute 25 min`)".
- **Picture:** `overview__1440__en__light.png`
- **Proposed change:** Show both times in the words of the design; on the phone the plan's time may go to the second line.
- **Old id:** none

### WR2-068 · /overview, nothing runs; ended work of a project with nothing ended

- **Dimension:** completeness · **Severity:** minor
- **Where:** /overview, nothing runs; ended work of a project with nothing ended · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `overview-empty`, `ended-none`
- **What a person sees:** One grey sentence in the list column, the rest of the page blank: no figure, no title, no act. Ended work without entries is one bare sentence too: "Nothing in plan-marshall has ended yet."
- **Why it is wrong:** components.adoc:494: icon or mascot, "a title, one sentence and one act"; it names "no running work" among the states with the mascot. Compare rows waits-empty and reports-empty, which have the figure.
- **Picture:** `overview-empty__1440__en__light.png`
- **Proposed change:** Use the shared empty state with a title and the act "Open the projects".
- **Old id:** none

### WR2-069 · List column beside an open plan or task

- **Dimension:** consistency · **Severity:** minor
- **Where:** List column beside an open plan or task · **Width:** 1440, 1024 · **Language:** both · **Theme:** both
- **Rows:** `plan-pruned-lane`, `plan-ended`, `task-failed-tool`, `task-off-track`, `task-ended`, `task-running`, `plan-intent`, `plan-intent-none`, `plan-intent-relay-metrics`, `plan-intent-relay-auth-v2`, `plan-changes`, `plan-changes-unavailable`, `plan-waiting`, `plan-auth`, `plan-storage-v2`, `plan-session-log`, `plan-tokens`, `plan-outline`, `plan-execute-open`, `plan-node-refine`, `epic-plan-row-open`, `plan-change-row`, `plan-intent-not-read`, `task-no-activity`, `epic-filter`, `plan-changes-hunks`, `control-pause`, `hold-relay-docs`, `hold-storage-v2`, `chat-plan`, `chat-epic`, `review`, `epic-next`, `epic-automatic-off`, `system-running`, `system-draining`, `system-draining-signal`, `system`, `system-stopping`
- **What a person sees:** In the column "paused" has the amber dot and "waiting for you" the grey one. In Running work and in the head it is the other way round.
- **Why it is wrong:** components-tags.adoc:85 (attention: "waiting for you"), :97 (neutral: "paused"), :315 "The list and the detail show the same tags".
- **Picture:** `plan-waiting__1440__en__light.png`
- **Proposed change:** Use the same colour table in the column as everywhere else.
- **Old id:** none

### WR2-070 · Head of a plan and of an epic without a next act

- **Dimension:** consistency · **Severity:** minor
- **Where:** Head of a plan and of an epic without a next act · **Width:** 390 · **Language:** both · **Theme:** both
- **Rows:** `work-long-list-plan`, `plan`, `plan-running`, `plan-more`, `plan-phase-init`, `plan-phase-refine`, `plan-phase-outline`, `plan-phase-plan`, `plan-phase-execute`, `plan-phase-sanity-check`, `plan-phase-finalize`, `plan-loopback`, `plan-nested-3-deep`, `plan-new-version`, `plan-tokens-complete`, `plan-tokens-none`, `plan-tokens-not-measured`, `plan-pruned-lane`, `plan-ended`, `plan-node`, `plan-intent`, `plan-intent-none`, `plan-intent-relay-auth-v2`, `plan-changes`, `plan-changes-unavailable`, `plan-waiting`, `plan-auth`, `plan-storage-v2`, `plan-session-log`, `epic-tokens`, `plan-outline`, `plan-node-refine`, `plan-head-open`, `epic-plan-row-open`, `plan-change-row`, `plan-intent-not-read`, `plan-320`, `plan-changes-hunks`, `control-pause`, `control-ready`, `control-pause-withdrawn`, `settings-access`, `device-rename`, `listener-off`
- **What a person sees:** On the phone the first act is filled violet ("Pause", "Chat"); at other widths the same act is outlined.
- **Why it is wrong:** interaction-affordances.adoc:125 "A state that asks for nothing (a running plan) has none"; components-tags.adoc:323 keeps violet for "the one primary act of a screen".
- **Picture:** `plan-running__390__en__light.png`
- **Proposed change:** Draw the act on the phone in the same weight as at 1440.
- **Old id:** none

### WR2-071 · Head of a running or ended plan, state sentence

- **Dimension:** bugs · **Severity:** minor
- **Where:** Head of a running or ended plan, state sentence · **Width:** 390, 320 · **Language:** both · **Theme:** both
- **Rows:** `work-long-list-plan`, `plan`, `plan-running`, `plan-more`, `plan-phase-init`, `plan-phase-refine`, `plan-phase-outline`, `plan-phase-plan`, `plan-phase-execute`, `plan-phase-sanity-check`, `plan-phase-finalize`, `plan-loopback`, `plan-nested-3-deep`, `plan-new-version`, `plan-tokens-complete`, `plan-tokens-none`, `plan-tokens-not-measured`, `plan-ended`, `plan-node`, `plan-intent`, `plan-changes`, `plan-storage-v2`, `plan-session-log`, `plan-outline`, `plan-node-refine`, `plan-head-open`, `plan-change-row`, `plan-intent-not-read`, `plan-320`, `plan-changes-hunks`, `control-pause`, `hold-relay-auth-v2`, `hold-relay-metrics`, `hold-fix-relay`, `control-ready`, `control-pause-withdrawn`, `control-overdue`, `control-overdue-clears`
- **What a person sees:** "for 2 h 10 min · task 3 of 3" is cut to "s", "sei…" or "seit 10 min · …"; in English a running plan with a pull request shows nothing of it. At 320 the word "running" is gone too and only half of its dot is left.
- **Why it is wrong:** components-tags.adoc:302-306 puts the state sentence into the head; the design has no cut for it.
- **Picture:** `plan-running__390__de__dark.png`
- **Proposed change:** Let the sentence wrap to its own line on the phone.
- **Old id:** VA-14

### WR2-072 · Head of a plan, related places

- **Dimension:** consistency · **Severity:** minor
- **Where:** Head of a plan, related places · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `work-long-list-plan`, `plan`, `plan-running`, `plan-more`, `plan-phase-init`, `plan-phase-refine`, `plan-phase-outline`, `plan-phase-plan`, `plan-phase-execute`, `plan-phase-sanity-check`, `plan-phase-finalize`, `plan-loopback`, `plan-nested-3-deep`, `plan-new-version`, `plan-tokens-complete`, `plan-tokens-none`, `plan-tokens-not-measured`, `plan-pruned-lane`, `plan-ended`, `plan-node`, `plan-intent`, `plan-intent-none`, `plan-intent-relay-metrics`, `plan-intent-relay-auth-v2`, `plan-changes`, `plan-changes-unavailable`, `plan-waiting`, `plan-paused`, `plan-auth`, `plan-storage-v2`, `plan-session-log`, `plan-tokens`, `plan-outline`, `plan-execute-open`, `plan-node-refine`, `plan-head-open`, `epic-plan-row-open`, `plan-change-row`, `plan-intent-not-read`, `plan-320`, `plan-changes-hunks`, `control-pause`, `hold-relay-cursor-order`, `control-ready`, `control-pause-withdrawn`, `report-0142`, `report-0139`, `completion-landed`, `completion-nothing`, `completion-aborted`, `completion-failed`
- **What a person sees:** "Design process" and, for a waiting plan, "Open the decision" stand among the buttons as bare text, worded as acts. "Open the decision", the one thing the plan needs, is the weakest element of the head. In German both fall to a line of their own from 1024 down.
- **Why it is wrong:** components.adoc:363 "The related places are links in the head's id line", among them the process designer and a waiting plan's decision; :244 "A link names its destination as a noun".
- **Picture:** `plan-waiting__1440__en__light.png`
- **Proposed change:** Move both into the id line with the look of a link; name the first "Process designer".
- **Old id:** none

### WR2-073 · Head of every plan

- **Dimension:** completeness · **Severity:** minor
- **Where:** Head of every plan · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `work-long-list-plan`, `plan`, `plan-running`, `plan-more`, `plan-phase-init`, `plan-phase-refine`, `plan-phase-outline`, `plan-phase-plan`, `plan-phase-execute`, `plan-phase-sanity-check`, `plan-phase-finalize`, `plan-loopback`, `plan-nested-3-deep`, `plan-new-version`, `plan-tokens-complete`, `plan-tokens-none`, `plan-tokens-not-measured`, `plan-pruned-lane`, `plan-ended`, `plan-node`, `plan-intent`, `plan-intent-none`, `plan-intent-relay-metrics`, `plan-intent-relay-auth-v2`, `plan-changes`, `plan-changes-unavailable`, `plan-waiting`, `plan-paused`, `plan-auth`, `plan-storage-v2`, `plan-session-log`, `plan-tokens`, `plan-outline`, `plan-execute-open`, `plan-node-refine`, `plan-head-open`, `epic-plan-row-open`, `plan-change-row`, `plan-intent-not-read`, `plan-320`, `plan-changes-hunks`, `control-pause`, `hold-relay-auth-v2`, `hold-relay-metrics`, `hold-storage-v2`, `control-ready`, `control-pause-withdrawn`
- **What a person sees:** There is no way to the plan's timeline: no link in the head, no entry in the menu, no page. The mock serves no timeline either.
- **Why it is wrong:** plan-view.adoc:55 and :60 name the timeline as a head link; what happened before a hold can therefore not be read. Known: the archived epic ui-improvements gives it to the liveness design, which waits for the engine; lowered to minor for that reason. It is known and not staged: the timeline belongs to the liveness design, which waits for the engine (archived epic ui-improvements, epic.md:98-106).
- **Picture:** `plan-running__1440__en__light.png`
- **Proposed change:** Add the link and the timeline view, or take it out of the design until the runtime serves it.
- **Old id:** liveness design (archived epic.md:104)

### WR2-074 · Tokens line of plans and epics

- **Dimension:** ambiguity · **Severity:** minor
- **Where:** Tokens line of plans and epics · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `work-long-list-plan`, `plan`, `plan-running`, `plan-more`, `plan-phase-init`, `plan-phase-refine`, `plan-phase-outline`, `plan-phase-plan`, `plan-phase-execute`, `plan-phase-sanity-check`, `plan-phase-finalize`, `plan-loopback`, `plan-nested-3-deep`, `plan-new-version`, `plan-tokens-complete`, `plan-tokens-none`, `plan-tokens-not-measured`, `plan-pruned-lane`, `plan-ended`, `plan-node`, `plan-intent`, `plan-changes`, `plan-storage-v2`, `plan-session-log`, `epic`, `epic-intent`, `epic-landings`, `epic-reviews`, `epic-events`, `epic-running-work`, `epic-tokens`, `epic-plan-in-place`, `plan-tokens`, `plan-outline`, `plan-execute-open`, `plan-node-refine`, `plan-head-open`, `epic-more`, `epic-tokens-split`, `epic-plan-row-open`, `plan-change-row`, `plan-intent-not-read`, `plan-320`, `epic-filter`, `plan-changes-hunks`, `control-pause`, `hold-relay-auth-v2`, `review`, `epic-next`, `control-ready`, `control-pause-withdrawn`, `epic-automatic-off`, `report-0144`
- **What a person sees:** The line is in mono type; its switch "By phase and role" / "Per plan" looks like more of the text and stands 4 px lower. The epic's line ends in a loose "·". On the phone the switch "Tokens und Änderung" stands below what it opened and looks the same open and closed.
- **Why it is wrong:** Rule: a control must be recognisable as one and show its state (WCAG 4.1.2; Nielsen, visibility of status). components-chat.adoc:41 uses "a disclosure `Button`" for the same act.
- **Picture:** `plan-head-open__390__de__light.png`
- **Proposed change:** Give the switch the look of a disclosure with an arrow, on the text's base line and above what it opens; drop the last "·".
- **Old id:** none

### WR2-075 · Process tab, "Tasks in this part"

- **Dimension:** bugs · **Severity:** minor
- **Where:** Process tab, "Tasks in this part" · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `work-long-list-plan`, `plan`, `plan-running`, `plan-more`, `plan-phase-init`, `plan-phase-refine`, `plan-phase-outline`, `plan-phase-plan`, `plan-phase-execute`, `plan-phase-sanity-check`, `plan-phase-finalize`, `plan-loopback`, `plan-nested-3-deep`, `plan-new-version`, `plan-tokens-complete`, `plan-tokens-none`, `plan-tokens-not-measured`, `plan-storage-v2`, `plan-session-log`, `plan-tokens`, `plan-outline`, `plan-execute-open`, `plan-head-open`, `plan-320`, `control-pause`, `hold-relay-auth-v2`, `control-ready`, `control-pause-withdrawn`
- **What a person sees:** Task rows break at a different place in each row: one has the model beside the name, the next below it; "25 k" stands alone on a line. The rail beside it takes 420 px at 1440.
- **Why it is wrong:** plan-view-interaction.adoc:42 "280" to 360 px for the rail; components-tags.adoc:102 (fixed place for the state).
- **Picture:** `plan-running__1440__en__light.png`
- **Proposed change:** Keep the rail within 360 px and give name, state, time and tokens fixed places, the rest on a second line in every row.
- **Old id:** VA-13

### WR2-076 · Head of a plan off track

- **Dimension:** completeness · **Severity:** minor
- **Where:** Head of a plan off track · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `work-long-list-plan`, `plan`, `plan-running`, `plan-loopback`, `plan-new-version`, `plan-tokens-complete`, `plan-tokens-none`, `plan-tokens-not-measured`, `plan-node`, `plan-tokens`, `plan-outline`, `plan-execute-open`, `plan-node-refine`, `plan-head-open`, `plan-change-row`, `plan-intent-not-read`, `plan-320`, `plan-changes-hunks`, `hold-storage-v2`, `control-ready`, `control-pause-withdrawn`
- **What a person sees:** The banner says "off track: repeating" and nothing else: not which task, and it leads nowhere.
- **Why it is wrong:** plan-overview.adoc:97 "leading to the task's activity"; plan-view-interaction.adoc:23.
- **Picture:** `plan-running__1440__en__light.png`
- **Proposed change:** Name the task in the banner and make it a link to its activity.
- **Old id:** none

### WR2-077 · /overview on the phone

- **Dimension:** ux · **Severity:** minor
- **Where:** /overview on the phone · **Width:** 390 · **Language:** both · **Theme:** both
- **Rows:** `overview`, `overview-by-epic`, `overview-ended`, `overview-project`, `overview-running-work`, `overview-setup-only`, `overview-plan-ending`, `overview-needs-changed`, `overview-needs-resolved`, `work-long-list`, `work-twenty-running`, `marks-overview`, `overview-row-menu`, `overview-filter-match`, `ended-none`, `ended-filter`
- **What a person sees:** The list of projects and the opened project stand below each other in one page; the first plan starts at about 700 px.
- **Why it is wrong:** navigation.adoc:268: on the phone one column with Up.
- **Picture:** `overview__390__de__dark.png`
- **Proposed change:** Show the project alone with Up to the list once one is chosen.
- **Old id:** PLAN-243 D6

### WR2-078 · Running work, a plan off track

- **Dimension:** ambiguity · **Severity:** minor
- **Where:** Running work, a plan off track · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `overview`, `overview-by-epic`, `overview-project`, `overview-running-work`, `overview-plan-ending`, `overview-needs-changed`, `overview-needs-resolved`, `work-twenty-running`, `marks-overview`, `overview-row-menu`, `overview-filter-match`
- **What a person sees:** "off track: repeating" has an amber dot like a state and stands beside "● running": two dots in one row, amber elsewhere means that something waits.
- **Why it is wrong:** components-tags.adoc:73 one state per row; plan-overview.adoc:97 "apart from what needs the operator".
- **Picture:** `overview__1440__en__light.png`
- **Proposed change:** Draw the signal without the dot, with the warning icon of the banner.
- **Old id:** none

### WR2-079 · Running work, plan rows

- **Dimension:** bugs · **Severity:** minor
- **Where:** Running work, plan rows · **Width:** 768, 390; 1440 in German · **Language:** both · **Theme:** both
- **Rows:** `overview`, `overview-by-epic`, `overview-project`, `overview-running-work`, `overview-plan-ending`, `overview-needs-changed`, `overview-needs-resolved`, `work-twenty-running`, `marks-overview`, `overview-row-menu`, `overview-filter-match`
- **What a person sees:** The title gives way first: "Fix Relay Tr…", "Drop the leg…"; with twenty plans every row at 768 reads "Twenty run…". In German "Fix Relay Tr…" is cut at 1440 too. The lines below have room.
- **Why it is wrong:** components-tags.adoc:290-300: the title leads the row. A name that is cut to the same letters names nothing.
- **Picture:** `work-twenty-running__768__en__dark.png`
- **Proposed change:** Let the title use the whole first line and wrap before it is cut.
- **Old id:** none

### WR2-080 · List column beside a plan or an epic

- **Dimension:** completeness · **Severity:** minor
- **Where:** List column beside a plan or an epic · **Width:** 1440, 1024 · **Language:** both · **Theme:** both
- **Rows:** `work-long-list-plan`, `plan`, `plan-running`, `plan-phase-init`, `plan-phase-refine`, `plan-phase-outline`, `plan-phase-plan`, `plan-phase-execute`, `plan-phase-sanity-check`, `plan-phase-finalize`, `plan-loopback`, `plan-nested-3-deep`, `plan-new-version`, `plan-tokens-complete`, `plan-tokens-none`, `plan-tokens-not-measured`, `plan-pruned-lane`, `plan-ended`, `task-failed-tool`, `task-off-track`, `task-ended`, `task-running`, `plan-node`, `plan-intent`, `plan-intent-none`, `plan-intent-relay-metrics`, `plan-changes`, `epic`, `epic-running-work`, `epic-tokens`, `epic-plan-in-place`, `epic-platform-setup`, `plan-tokens`, `plan-outline`, `plan-execute-open`, `plan-node-refine`, `epic-more`, `epic-tokens-split`, `epic-plan-row-open`, `plan-change-row`, `plan-intent-not-read`, `plan-320`, `task-no-activity`, `epic-filter`, `plan-changes-hunks`, `control-ready`, `control-pause-withdrawn`
- **What a person sees:** The epic or project as a column is one link, the words "Running work" and the running plans. No state of the epic, no workstreams, no plans that are not running.
- **Why it is wrong:** epic-view.adoc:68 "the compact head and its plans grouped by workstream".
- **Picture:** `plan-running__1440__en__light.png`
- **Proposed change:** Show the compact epic head and all its plans under their workstreams.
- **Old id:** none

### WR2-081 · Process tab, box of the rail

- **Dimension:** ux · **Severity:** minor
- **Where:** Process tab, box of the rail · **Width:** 1024, 768 · **Language:** both · **Theme:** both
- **Rows:** `work-long-list-plan`, `plan`, `plan-running`, `plan-phase-init`, `plan-phase-refine`, `plan-phase-outline`, `plan-phase-plan`, `plan-phase-execute`, `plan-phase-sanity-check`, `plan-phase-finalize`, `plan-loopback`, `plan-nested-3-deep`, `plan-new-version`, `plan-tokens-complete`, `plan-tokens-none`, `plan-tokens-not-measured`, `plan-pruned-lane`, `plan-ended`, `plan-node`, `plan-changes-unavailable`, `plan-waiting`, `plan-paused`, `plan-auth`, `plan-session-log`, `plan-tokens`, `plan-outline`, `plan-node-refine`, `epic-plan-row-open`, `control-ready`, `control-pause-withdrawn`
- **What a person sees:** The box of the rail ends above the running or waiting phase, or cuts a phase or "Öffne ›" in half, though the page has room below. On a short plan "not in this plan" is out of sight.
- **Why it is wrong:** plan-view.adoc:289 "with the path to the current position open down to the running phase".
- **Picture:** `plan-phase-execute__768__en__dark.png`
- **Proposed change:** Let the rail grow with its content when it stands above the narrative, or scroll it to the running part.
- **Old id:** none

### WR2-082 · Menus of plan, epic and row

- **Dimension:** consistency · **Severity:** minor
- **Where:** Menus of plan, epic and row · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `plan-more`, `plan-paused`, `overview-row-menu`, `epic-more`, `plan-cancel-confirm`, `epic-cancel-confirm`, `epic-menu-disabled`
- **What a person sees:** The act that ends the work is called "Cancel" / "Brich den Plan ab". "Plan settings" and "Archive" have no "…" though a dialog follows; "Epic settings…" has it.
- **Why it is wrong:** components.adoc:375 "The plan's end is _End the plan…_ and the epic's _End the epic…_, so _Cancel_ in a dialog means only 'close without acting'"; :374 for the "…".
- **Picture:** `epic-more__390__en__light.png`
- **Proposed change:** Use the design's words and the "…" for every act that asks for more.
- **Old id:** none

### WR2-083 · Process tab, outline

- **Dimension:** bugs · **Severity:** minor
- **Where:** Process tab, outline · **Width:** 390, 320, 1024 · **Language:** both · **Theme:** both
- **Rows:** `plan-phase-execute`, `plan-loopback`, `plan-nested-3-deep`, `plan-node`, `plan-session-log`, `plan-outline`, `plan-node-refine`, `plan-head-open`, `plan-320`
- **What a person sees:** State mark, word and time of one row fall on different lines, the state starts left of its name and even of its parent. At 320 "module-tester · claude sonnet · attempt" runs over the edge of its box.
- **Why it is wrong:** Rule: a tree shows its depth by the indent of its rows (WAI-ARIA tree view); here a state stands left of the row it belongs to and the depth can no longer be read.
- **Picture:** `plan-phase-execute__390__de__dark.png`
- **Proposed change:** Keep mark, name and state on one line; when it wraps, start under the name.
- **Old id:** PLAN-259; PLAN-259 rendered checks

### WR2-084 · Process tab, narrative of a phase

- **Dimension:** completeness · **Severity:** minor
- **Where:** Process tab, narrative of a phase · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `plan`, `plan-running`, `plan-phase-init`, `plan-phase-refine`, `plan-phase-outline`, `plan-phase-plan`, `plan-phase-execute`, `plan-phase-sanity-check`, `plan-phase-finalize`, `plan-loopback`, `plan-nested-3-deep`, `plan-new-version`, `plan-tokens-complete`, `plan-tokens-none`, `plan-tokens-not-measured`, `plan-pruned-lane`, `plan-node`, `plan-tokens`, `plan-outline`, `plan-execute-open`, `plan-node-refine`, `control-ready`, `control-pause-withdrawn`
- **What a person sees:** The narrative names phase, state and time, not the unit the phase comes from, and does not open it. The mock serves no such field.
- **Why it is wrong:** plan-view.adoc:134 "a phase or a sub-workflow names the unit it comes from and the level in force".
- **Picture:** `plan-running__1440__en__light.png`
- **Proposed change:** Add the line with the unit, its level and the link once the runtime serves it.
- **Old id:** none

### WR2-085 · /plans/session-log-merged, head

- **Dimension:** ambiguity · **Severity:** minor
- **Where:** /plans/session-log-merged, head · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `plan-ended`
- **What a person sees:** The link to the completion report is called "Show the details" / "Zeige die Details".
- **Why it is wrong:** plan-view.adoc:55 and :315 name it Completion report; row overview-ended does as well.
- **Picture:** `plan-ended__1440__en__light.png`
- **Proposed change:** Name it "Completion report".
- **Old id:** none

### WR2-086 · List column beside a plan or epic that is not in it

- **Dimension:** completeness · **Severity:** minor
- **Where:** List column beside a plan or epic that is not in it · **Width:** 1440, 1024 · **Language:** both · **Theme:** both
- **Rows:** `plan-pruned-lane`, `plan-ended`, `plan-intent-relay-metrics`, `plan-intent-relay-auth-v2`, `plan-waiting`, `plan-paused`, `plan-auth`, `plan-storage-v2`, `epic-tokens`, `epic-plan-row-open`, `hold-relay-auth-v2`, `hold-relay-metrics`, `hold-storage-v2`, `hold-retried`, `chat-ended`, `chat-new`, `epic-menu-disabled`, `report-chat`
- **What a person sees:** An ended, waiting, paused or staged plan is open, but the list beside it neither holds nor marks it.
- **Why it is wrong:** navigation.adoc:78 (the pinned row, labelled `ended`).
- **Picture:** `plan-ended__1440__en__light.png`
- **Proposed change:** Pin the opened object at the top of the list, selected, with its state.
- **Old id:** none

### WR2-087 · /plans/…/tasks/…, the plan's column

- **Dimension:** bugs · **Severity:** minor
- **Where:** /plans/…/tasks/…, the plan's column · **Width:** 1440, 1024 · **Language:** both · **Theme:** both
- **Rows:** `task-failed-tool`, `task-off-track`, `task-ended`, `task-running`, `task-no-activity`
- **What a person sees:** The phases start far below the plan's head: about 100 px at 1440, 1000 to 2000 px at 1024. On the first screen the column looks empty.
- **Why it is wrong:** plan-view-interaction.adoc:25: "the compact head … and the process rail … as its list"; the list is out of sight on the first screen.
- **Picture:** `task-running__1024__en__dark.png`
- **Proposed change:** Start the phases right under the head and scroll each column by itself.
- **Old id:** VA-19

### WR2-088 · Intent tab of a plan with little in it

- **Dimension:** ambiguity · **Severity:** minor
- **Where:** Intent tab of a plan with little in it · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `plan-intent-relay-metrics`, `plan-intent-relay-auth-v2`
- **What a person sees:** "Choices", "Open questions" and "Deferred" stand as headings with nothing below, while "Non-goals" says "none stated".
- **Why it is wrong:** intent-and-outline.adoc:104 "the section then says so"; row plan-intent shows that the sections normally hold something.
- **Picture:** `plan-intent-relay-metrics__1440__en__light.png`
- **Proposed change:** Say "none" in each empty section or leave the heading out.
- **Old id:** none

### WR2-089 · Intent tab, builder check

- **Dimension:** ambiguity · **Severity:** minor
- **Where:** Intent tab, builder check · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `plan-intent`
- **What a person sees:** The question that "needs you" carries "✓ recommended" without saying what is recommended. It looks answered and stands last and small.
- **Why it is wrong:** intent-and-outline.adoc:150-165 `recommended: <answer>`, "marked as the builder's". The contract serves only yes or no.
- **Picture:** `plan-intent__1440__en__light.png`
- **Proposed change:** Put what needs the operator first and show the recommended answer; until it is served, leave the check mark out.
- **Old id:** none

### WR2-090 · Process tab of a waiting or paused plan

- **Dimension:** ux · **Severity:** minor
- **Where:** Process tab of a waiting or paused plan · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `plan-changes-unavailable`, `plan-paused`, `plan-auth`
- **What a person sees:** The page opens on "init", the first finished part. The part that waits is not selected and at 768 out of sight.
- **Why it is wrong:** plan-view.adoc:289 and :108 (the way to the current position); plan-view-interaction.adoc:86 names only running parts, the design has a gap there.
- **Picture:** `plan-paused__768__en__dark.png`
- **Proposed change:** Select the waiting part first and add it to the order in the design.
- **Old id:** none

### WR2-091 · /epics/relay-hardening?open=plan:…

- **Dimension:** bugs · **Severity:** minor
- **Where:** /epics/relay-hardening?open=plan:… · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `epic-plan-in-place`
- **What a person sees:** The plan named in the address is not opened and nothing says so. The epic loses tabs and tokens, its head sticks to the column's or window's edge.
- **Why it is wrong:** web-app/README.adoc:502 "On any address of a lens, `open={kind}:{id}` opens an object in place"; navigation.adoc:202.
- **Picture:** `epic-plan-in-place__1440__en__light.png`
- **Proposed change:** Open the plan beside the epic, or lead such an address to the plan's page; keep the epic whole.
- **Old id:** none

### WR2-092 · Epic, plan rows in German

- **Dimension:** correctness · **Severity:** minor
- **Where:** Epic, plan rows in German · **Width:** all · **Language:** de · **Theme:** both
- **Rows:** `epic`, `epic-running-work`, `epic-tokens`, `epic-plan-in-place`, `epic-more`, `epic-tokens-split`, `epic-filter`
- **What a person sees:** A staged plan is "vorgemerkt" in the rows and "vorgesehen" in the counts. A plan that was handed back reads "zurückgegeben", which the design uses for "returned". "angehalten" lacks "von dir".
- **Why it is wrong:** epic-view.adoc:128-134: vorgesehen, "von dir angehalten", "übergeben", "zurückgegeben".
- **Picture:** `epic-tokens__390__de__dark.png`
- **Proposed change:** Use the words of the design in rows and counts.
- **Old id:** none

### WR2-093 · Epic, plan rows

- **Dimension:** completeness · **Severity:** minor
- **Where:** Epic, plan rows · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `epic`, `epic-running-work`, `epic-plan-in-place`, `epic-more`, `epic-tokens-split`, `epic-filter`, `report-0144`
- **What a person sees:** The plan that can start says only "staged"; the paused plan does not say by whom. The runtime serves that nothing holds the first one.
- **Why it is wrong:** epic-view.adoc:20-34 "staged · can start"; :49 "a paused plan is always paused by the operator and says so"; :168.
- **Picture:** `epic__1440__en__light.png`
- **Proposed change:** Write "can start" and "paused by you".
- **Old id:** none

### WR2-094 · Epic, plan rows

- **Dimension:** bugs · **Severity:** minor
- **Where:** Epic, plan rows · **Width:** 1024, 768, 390 · **Language:** both · **Theme:** both
- **Rows:** `epic`, `epic-running-work`, `epic-plan-in-place`, `epic-more`, `epic-tokens-split`, `epic-filter`, `report-0144`
- **What a person sees:** The state falls to the middle of a second line, the reason starts left of the name. The reason repeats the row: "relay-docs relay-docs waits: overlap with …".
- **Why it is wrong:** components-tags.adoc:298 (no repeated fact) and :102; epic-view.adoc:136-170 "waits: overlap with {plan}" without the plan's own name.
- **Picture:** `epic-running-work__1024__en__dark.png`
- **Proposed change:** Keep the state in its place at the right of the name, the reason below the name and without repeating it.
- **Old id:** VA-21

### WR2-095 · /epics/platform-setup

- **Dimension:** correctness · **Severity:** minor
- **Where:** /epics/platform-setup · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `epic-platform-setup`
- **What a person sees:** An epic without workstreams says "Nothing matches the filter." with no filter on the page. The head does not say that its setup waits, the list calls the state "unknown".
- **Why it is wrong:** epic-view.adoc:48 (what waits stands in the head); a filter that is not there cannot be cleared.
- **Picture:** `epic-platform-setup__1440__en__light.png`
- **Proposed change:** Say that no plan is there yet, and name the waiting setup in the head with its link.
- **Old id:** VA-11

### WR2-096 · Epic, tokens per plan

- **Dimension:** ambiguity · **Severity:** minor
- **Where:** Epic, tokens per plan · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `epic-tokens-split`
- **What a person sees:** Open, the split shows 120 k and 1.40 M under a total of "≥ 3.86 M" and does not say which plans are missing. The plan is no link. The switch still says "Per plan".
- **Why it is wrong:** epic-view.adoc:51 "the figure per plan and the epic's own, each plan leading to its plan view"; the plan's switch changes to "Hide breakdown".
- **Picture:** `epic-tokens-split__1440__en__light.png`
- **Proposed change:** List every plan, with "not measured" where so, as links; rename the switch while it is open.
- **Old id:** none

### WR2-097 · Decomposition in German

- **Dimension:** correctness · **Severity:** minor
- **Where:** Decomposition in German · **Width:** all · **Language:** de · **Theme:** both
- **Rows:** `decomposition`, `decomposition-add`, `decomposition-edit`, `epic-decompose-again`
- **What a person sees:** "draft" stands untranslated beside German words.
- **Why it is wrong:** Every other state word is translated; German catalogue rule of the design (epic-view.adoc:128-134).
- **Picture:** `decomposition__390__de__dark.png`
- **Proposed change:** Write "Entwurf".
- **Old id:** none

### WR2-098 · Decomposition, trail and title

- **Dimension:** ux · **Severity:** minor
- **Where:** Decomposition, trail and title · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `decomposition`, `epic-decompose-again`
- **What a person sees:** The trail ends with the epic drawn as the current page, "decomposition" is not in it, and there is no Up. The title names the epic by its id "relay-hardening".
- **Why it is wrong:** navigation.adoc:174-175 (Up and trail).
- **Picture:** `decomposition__1440__en__light.png`
- **Proposed change:** End the trail with "Decomposition", make the epic a link, use its title.
- **Old id:** none

### WR2-099 · Decomposition, dialog of "Add a plan…" and "Edit…"

- **Dimension:** correctness · **Severity:** minor
- **Where:** Decomposition, dialog of "Add a plan…" and "Edit…" · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `decomposition-add`, `decomposition-edit`
- **What a person sees:** "Add a plan…" asks "What should change in the new plan?", in German "Was soll sich an der neue Plan ändern?", which is wrong grammar. The field is one line for a wish of several sentences; the send arrow stands off the middle of its button.
- **Why it is wrong:** starting-work.adoc:218 and the add act of :214 ask for a new plan in words; nothing exists yet that could change.
- **Picture:** `decomposition-add__390__de__dark.png`
- **Proposed change:** Ask "What should the new plan do?" / "Was soll der neue Plan leisten?", with a field of several lines and a centred arrow.
- **Old id:** none

### WR2-100 · /overview, a plan ends while it is open

- **Dimension:** correctness · **Severity:** minor
- **Where:** /overview, a plan ends while it is open · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `overview-plan-ending`
- **What a person sees:** The ended plan stays in the list with "! decision" and "ended"; the head still counts "3 plans". The mock serves the row this way.
- **Why it is wrong:** plan-overview.adoc:155 "A plan that ends while the operator looks at Running Work leaves it and appears at the top of its project's ended work".
- **Picture:** `overview-plan-ending__1440__en__light.png`
- **Proposed change:** Take a plan whose state is ended out of the list and the count at once.
- **Old id:** none

### WR2-101 · Process tab, a branch not taken

- **Dimension:** consistency · **Severity:** minor
- **Where:** Process tab, a branch not taken · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `plan-phase-execute`
- **What a person sees:** "not taken" / "nicht genommen" has the empty circle of "planned"; only the grey text differs.
- **Why it is wrong:** plan-view.adoc:97-100 gives a part not taken the sign "–".
- **Picture:** `plan-phase-execute__1440__en__light.png`
- **Proposed change:** Use the dash for "not taken".
- **Old id:** none

### WR2-102 · /overview?mode=ended, filter

- **Dimension:** ambiguity · **Severity:** minor
- **Where:** /overview?mode=ended, filter · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `ended-filter`
- **What a person sees:** "4 matches" stands beside "page 1 of 3". Only the loaded page is searched and nothing says so.
- **Why it is wrong:** view-density-and-filtering.adoc:51 "Loaded data only"; the reports say it under their list: "Only the reports loaded so far are searched." An ended plan on page 2 seems not to exist.
- **Picture:** `ended-filter__1440__en__light.png`
- **Proposed change:** Say that only this page is searched, with the words the reports use.
- **Old id:** none

### WR2-103 · /overview?mode=ended

- **Dimension:** ux · **Severity:** minor
- **Where:** /overview?mode=ended · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `overview-ended`, `ended-none`, `ended-filter`
- **What a person sees:** Nothing on the page of ended work leads back to the running work of the project: no Up, no switch where "Ended work" was pressed. The trail says "Running work" or "Running work / plan-marshall" and never "Ended work".
- **Why it is wrong:** navigation.adoc:174-175: Up "sits at a fixed place in the head of the first visible column", the breadcrumb names the place.
- **Picture:** `ended-none__1440__en__light.png`
- **Proposed change:** Keep the act in its place as "Running work" and name "Ended work" in the trail.
- **Old id:** none

### WR2-104 · /plans/{id}?tab=changes, opened file

- **Dimension:** bugs · **Severity:** minor
- **Where:** /plans/{id}?tab=changes, opened file · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `plan-changes-hunks`
- **What a person sees:** Lines of code are cut at the right edge at every width, on the phone after about 22 characters, and nothing shows that they go on. An empty column for old line numbers takes 50 to 80 px, on the phone too.
- **Why it is wrong:** Rule: content that goes on outside its box needs a visible sign (scroll bar, fade or wrap). The picture cannot tell whether the box scrolls.
- **Picture:** `plan-changes-hunks__390__de__dark.png`
- **Proposed change:** Wrap the lines on narrow windows or show that the box scrolls; leave out the column of old numbers for a new file.
- **Old id:** none

### WR2-105 · /overview, first read

- **Dimension:** completeness · **Severity:** minor
- **Where:** /overview, first read · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `overview-loading`
- **What a person sees:** While the list of projects is read, the page has only its title "Running work". List column and page beside it are blank: no grey bars, no word.
- **Why it is wrong:** components.adoc:525 "a first read draws them in place of what is missing"; What waits, Projects, Decisions and a plan show the bars. A blank list can be taken for "nothing runs".
- **Picture:** `overview-loading__1440__en__light.png`
- **Proposed change:** Show the row bars in the list column until the first answer is there.
- **Old id:** none

### WR2-106 · list row beside or without an opened decision

- **Dimension:** consistency · **Severity:** minor
- **Where:** list row beside or without an opened decision · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `decisions-running-work`, `decisions`, `decision-q-007`, `decision-q-009`, `decision-q-012`, `decision-q-031`, `decision-wr-2`, `decision-wr-3`, `decision-q-015`, `decision-q-016`, `decision-answered-elsewhere`, `decision-own-words`, `decision-chosen`, `decision-decided`, `hold-relay-docs`, `chat-ended`, `chat-decision`, `epic-findings`, `epic-archive-confirm`, `decision-arrives`, `decision-read-back`, `decision-withdrawn`, `decision-later`, `decision-chat`, `report-0146`
- **What a person sees:** The project stands in the group head and again in line two; the plan stands in the tag and in "pm-mcp-clients › fix-relay". At 1024 beside a decision a row is about 150 px high and the title is cut: "How should the new store …".
- **Why it is wrong:** Named rule: say a fact once. VA-27 asked that a row does not cut its facts; the repeated ones take the room of the title.
- **Picture:** `decision-q-007__1024__de__light.png`
- **Proposed change:** Under a project group show the plan once, drop the project from line two, let the title wrap.
- **Old id:** VA-27

### WR2-107 · subject tag and evidence of a decision; words in dialogs and chat

- **Dimension:** consistency · **Severity:** minor
- **Where:** subject tag and evidence of a decision; words in dialogs and chat · **Width:** all · **Language:** de · **Theme:** both
- **Rows:** `decisions-running-work`, `decisions`, `decision-q-007`, `decision-q-009`, `decision-q-012`, `decision-q-031`, `decision-wr-2`, `decision-wr-3`, `decision-q-015`, `decision-q-016`, `decision-answered-elsewhere`, `decision-in-plan`, `decision-own-words`, `decision-chosen`, `decision-decided`, `chat-decision`, `decision-none-fits`, `decision-arrives`, `decision-320`, `epic-decompose-again`, `decision-read-back`, `decision-withdrawn`, `decision-later`, `decision-chat`, `report-0146`
- **What a person sees:** The German page shows "plan fix-relay", "setup of pm-mcp-clients", "machine mock-machine" and, under "Belege", "Lines", "Summary", "File", "Run", "Test", "Coverage", "Target". Likewise "cancelled" in "seinen archivierten Verlauf, cancelled", "11 shipped · 1 cancelled", "waits: overlap with relay-auth-v2 (2 files)".
- **Why it is wrong:** Other views say "Plan" and "Epic" in German (row plan-running: "Plan"). The kind word and the key names are served in English and shown as they are.
- **Picture:** `decision-q-007__390__de__dark.png`
- **Proposed change:** Take the kind word and the known evidence keys from the texts of the app.
- **Old id:** none

### WR2-108 · options with votes

- **Dimension:** ambiguity · **Severity:** minor
- **Where:** options with votes · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `decision-q-007`, `decision-q-009`, `decision-in-plan`, `decision-own-words`, `decision-chosen`, `decision-decided`, `chat-decision`, `decision-none-fits`, `decision-320`, `decision-read-back`, `decision-chat`
- **What a person sees:** "clear majority" stands on both options, also on the one with 1 of 3 votes; in Q-009 "split" stands three times.
- **Why it is wrong:** decisions.adoc:70 "Band beside the counts for the whole part". On an option it reads as a verdict on that option.
- **Picture:** `decision-q-007__1440__en__light.png`
- **Proposed change:** Show the band once for the part, the counts at each option.
- **Old id:** none

### WR2-109 · recommended option, the reason against it

- **Dimension:** correctness · **Severity:** minor
- **Where:** recommended option, the reason against it · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `decision-q-007`, `decision-q-009`, `decision-in-plan`, `decision-own-words`, `decision-chosen`, `decision-decided`, `chat-decision`, `decision-none-fits`, `decision-320`, `decision-read-back`, `decision-chat`
- **What a person sees:** Above the options "Recommended by implement: Rebase onto main", in the option "Against it (implement): the branch was pushed…". The runtime serves this reason as the vote of quorum-b; implement voted for the option.
- **Why it is wrong:** The served votes (running-work, Q-007 and Q-009) contradict the role named. The operator is told that the role argues against its own recommendation.
- **Picture:** `decision-q-007__1440__en__light.png`
- **Proposed change:** Name the role whose vote the reason is, or no role.
- **Old id:** none

### WR2-110 · options with votes

- **Dimension:** completeness · **Severity:** minor
- **Where:** options with votes · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `decision-q-007`, `decision-q-009`, `decision-in-plan`, `decision-own-words`, `decision-chosen`, `decision-decided`, `decision-none-fits`, `decision-320`, `decision-read-back`
- **What a person sees:** Who voted, with which model, reason and own estimate is served but nowhere to be opened.
- **Why it is wrong:** decisions.adoc:72 "a detail of that vote (`?` on the vote, expanded in the web app)".
- **Picture:** `decision-q-009__1440__en__light.png`
- **Proposed change:** Show the votes of an option on request.
- **Old id:** none

### WR2-111 · acts of a decision and of the plan settings

- **Dimension:** ux · **Severity:** minor
- **Where:** acts of a decision and of the plan settings · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `decision-q-009`, `decision-q-015`, `decision-q-016`, `decision-own-words`, `decision-decided`, `plan-settings`, `epic-settings`, `decision-read-back`, `chat-composer-long`, `token-rotate`, `token-replace`, `designer-ready`, `cleanup-none-checked`, `designer-unit-menu`, `designer-removed-done`
- **What a person sees:** "Decide" is grey while no option is chosen or own words are not read back; "Save" in the plan settings is grey too. No line says why. The waiver does say "Give your reason first."
- **Why it is wrong:** components-fields.adoc:105 "the submit button is disabled with its reason … and the same reason stands in the form's FormStatus line".
- **Picture:** `decision-q-009__1440__en__light.png`
- **Proposed change:** Show the reason as a line beside the acts, as the waiver does.
- **Old id:** DE-23

### WR2-112 · "Chat about it first"

- **Dimension:** completeness · **Severity:** minor
- **Where:** "Chat about it first" · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `decision-q-015`, `decision-q-016`
- **What a person sees:** On the epic's and on the machine's decision the button is grey and nothing says why.
- **Why it is wrong:** decisions.adoc:125 "Chat is offered disabled with that reason".
- **Picture:** `decision-q-015__1440__en__light.png`
- **Proposed change:** Show the reason as a visible line.
- **Old id:** none

### WR2-113 · decision of the machine

- **Dimension:** correctness · **Severity:** minor
- **Where:** decision of the machine · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `decision-q-016`
- **What a person sees:** "None fits: let the plan think again" though no plan asks; the machine's question also stands in the group and path of pm-mcp-clients (served so).
- **Why it is wrong:** decisions.adoc:184 names the outcome "by its subject". The epic's and the setup's decision do so.
- **Picture:** `decision-q-016__1440__en__light.png`
- **Proposed change:** Word the act for a machine's decision, or do not offer it.
- **Old id:** none

### WR2-114 · decision in three parts

- **Dimension:** ux · **Severity:** minor
- **Where:** decision in three parts · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `decision-q-012`, `decision-answered-open`
- **What a person sees:** All three parts stand open at once, 900 to 1300 px long, each preselected; no line of the answers so far.
- **Why it is wrong:** decisions.adoc:102 "shows them one at a time … with a line of where the operator is and the answers so far".
- **Picture:** `decision-q-012__1440__en__light.png`
- **Proposed change:** Open one part at a time, or change the sentence of the design if the long form is wanted.
- **Old id:** none

### WR2-115 · head of a setup's decision

- **Dimension:** completeness · **Severity:** minor
- **Where:** head of a setup's decision · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `decision-q-031`
- **What a person sees:** Only "setup of pm-mcp-clients" and the time; the step that asks is missing. The runtime serves it (descriptions, enrich).
- **Why it is wrong:** decisions.adoc:140 "with the setup's step that asks in place of a phase".
- **Picture:** `decision-q-031__1440__en__light.png`
- **Proposed change:** Show the step where a plan's decision shows its phase.
- **Old id:** none

### WR2-116 · list column beside an opened decision

- **Dimension:** bugs · **Severity:** minor
- **Where:** list column beside an opened decision · **Width:** 1440, 1024 · **Language:** both · **Theme:** both
- **Rows:** `decision-none-fits`
- **What a person sees:** At 1440 the German violet button is cut: "Erlaube Benachrichtigunger", over the edge of its card. At 1024 the column is 216 px wide: the count beside "Entscheidungen" is cut away, and of the violet "Allow notifications" only "Allow notificatio" stays, cut at the column's edge.
- **Why it is wrong:** Named rule: a control's label is never cut (WCAG 1.4.10, reflow).
- **Picture:** `decision-none-fits__1024__en__light.png`
- **Proposed change:** Let the buttons and the count wrap below, or give the list more width.
- **Old id:** none

### WR2-117 · line after a decision

- **Dimension:** ambiguity · **Severity:** minor
- **Where:** line after a decision · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `decision-decided`
- **What a person sees:** After deciding, the next decision opens at once and "Decided: Merge main into the branch" stands directly over its title "Delete published v1 endpoints?". The line does not say which decision it means.
- **Why it is wrong:** Named rule: a status names its object (WCAG 4.1.3 is met by role only). It reads as the answer to the decision below, which cannot be undone.
- **Picture:** `decision-decided__1440__en__light.png`
- **Proposed change:** Name the decision in the line and set it off from the next one.
- **Old id:** none

### WR2-118 · decision answered elsewhere

- **Dimension:** ambiguity · **Severity:** minor
- **Where:** decision answered elsewhere · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `decision-answered-elsewhere`, `decision-answered-open`, `decision-withdrawn`
- **What a person sees:** The line reads "answered in the web app: 2", over the list or over another decision. The decision is never named. The option has its name only when the decision was open before ("…: Deprecate them, delete in 0.11", row decision-answered-open).
- **Why it is wrong:** decisions.adoc:182 wants the channel named; "2" is the option's id. Row decision-decided names the option.
- **Picture:** `decision-answered-elsewhere__1024__en__dark.png`
- **Proposed change:** Say "Resolve rebase conflict was answered in the web app: Rebase onto main".
- **Old id:** none

### WR2-119 · link to a decision that was answered

- **Dimension:** correctness · **Severity:** minor
- **Where:** link to a decision that was answered · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `decision-answered-elsewhere`, `decision-withdrawn`
- **What a person sees:** Opened after it was answered, Q-007 shows a red cross and "There is no such decision".
- **Why it is wrong:** In the same state another picture says that it was answered in the web app. decisions.adoc:183 "the client shows where and how the decision was answered".
- **Picture:** `decision-answered-elsewhere__1440__en__light.png`
- **Proposed change:** Say that it was answered, where and how; keep the present text for an id that never existed.
- **Old id:** VA-08

### WR2-120 · after "None fits"

- **Dimension:** completeness · **Severity:** minor
- **Where:** after "None fits" · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `decision-none-fits`
- **What a person sees:** The new decision "(asked anew)" opens without a word that the old one was closed. The offer to notify appears at the same moment.
- **Why it is wrong:** decisions.adoc:184 "then shown as `you asked the plan to think again`"; row decision-decided has such a line.
- **Picture:** `decision-none-fits__1440__en__light.png`
- **Proposed change:** Show the outcome line.
- **Old id:** none

### WR2-121 · plan that holds

- **Dimension:** ux · **Severity:** minor
- **Where:** plan that holds · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `hold-relay-cursor-order`, `hold-relay-docs`, `hold-fix-relay`, `chat-reply`, `control-overdue`, `control-overdue-clears`
- **What a person sees:** Opening the plan throws a dialog over it at once. Once closed, only the button "Resolve the hold" is left: the head says "running", "staged" or "waiting for you", never what holds.
- **Why it is wrong:** work-actions.adoc:308 "shows its hold where the decision would be … and first in its view".
- **Picture:** `hold-fix-relay__1440__en__light.png`
- **Proposed change:** Show the hold with cause and acts as the first block of the view; no dialog without a click.
- **Old id:** none

### WR2-122 · plan with several holds

- **Dimension:** completeness · **Severity:** minor
- **Where:** plan with several holds · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `hold-fix-relay`
- **What a person sees:** The dialog says "fix-relay is stalled" and nothing else. The runtime serves three holds for the plan: stalled, a condition, a failed landing with its pull request.
- **Why it is wrong:** work-actions.adoc:308; the served fact. After "Retry now" the operator believes the plan is free.
- **Picture:** `hold-fix-relay__1440__en__light.png`
- **Proposed change:** List all holds, or say "1 of 3".
- **Old id:** none

### WR2-123 · title and facts of a hold

- **Dimension:** ambiguity · **Severity:** minor
- **Where:** title and facts of a hold · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `hold-relay-cursor-order`, `hold-relay-docs`, `hold-fix-relay`, `hold-accept`, `chat-reply`
- **What a person sees:** "relay-docs holds: a held item", in German "wird durch einen aufgehaltenen Eintrag aufgehalten"; the button says "Hemmnis", the title "Sperre". Sizes are bare numbers "4812 · 3f9a…", and "Tried once" has no label.
- **Why it is wrong:** Named rule: say the matter, not the kind. The cause below ("overlap with relay-auth-v2") is what the title should say; work-actions.adoc:346 "size and SHA-256 digest".
- **Picture:** `hold-relay-docs__390__de__dark.png`
- **Proposed change:** Title from the cause; one German word for hold; "4812 bytes", labels for every line.
- **Old id:** none

### WR2-124 · confirmation of an act on a hold

- **Dimension:** ux · **Severity:** minor
- **Where:** confirmation of an act on a hold · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `hold-accept`, `hold-abort`, `hold-end-plan`
- **What a person sees:** The title is the button's text with its dots: "Accept the change…", "Abort the plan…", and so is the final red button. Neither plan nor file is named; the recorded and current sizes are gone.
- **Why it is wrong:** work-actions.adoc:346 "after a confirmation that shows the same facts"; row plan-cancel-confirm asks "Cancel fix-relay?" and its button has no dots.
- **Picture:** `hold-accept__1440__en__light.png`
- **Proposed change:** Ask by name ("Accept the changed references.json of relay-cursor-order?"), repeat the facts, no dots on the final act.
- **Old id:** none

### WR2-125 · ending a plan from its hold

- **Dimension:** consistency · **Severity:** minor
- **Where:** ending a plan from its hold · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `hold-abort`, `hold-end-plan`
- **What a person sees:** "End the plan…" and "Abort the plan…" are red and ready with an empty "Reason for this act". From the menu the same end is locked until a reason is given.
- **Why it is wrong:** work-actions.adoc:96 "The reason is required; it goes to the plan's archive, to the epic, and to the pull request's closing comment"; :98 "_Abort_ is the same dialogue".
- **Picture:** `hold-end-plan__1440__en__light.png`
- **Proposed change:** One dialog for the end of a plan, with the required reason.
- **Old id:** none

### WR2-126 · pause dialog

- **Dimension:** completeness · **Severity:** minor
- **Where:** pause dialog · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `pause-confirm`
- **What a person sees:** Three bare choices "Now", "After the current task", "After the current phase" with gaps where a line would stand. That "Now" withdraws what runs is not said, nor that the epic is told.
- **Why it is wrong:** work-actions.adoc:74 "Each point carries one fixed line of what it means".
- **Picture:** `pause-confirm__1440__en__light.png`
- **Proposed change:** Add the three lines and the line of the epic.
- **Old id:** none

### WR2-127 · dialog that ends or abandons a plan

- **Dimension:** completeness · **Severity:** minor
- **Where:** dialog that ends or abandons a plan · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `plan-cancel-confirm`, `plan-abandon-confirm`
- **What a person sees:** Missing: what ends (jobs, tasks) and that the epic is told. "#214 is open" is plain text. "Give a reason first." stands twice, in the field and under it.
- **Why it is wrong:** work-actions.adoc:87-97 "What ends the running work: 1 job, 2 tasks", "Its epic relay-hardening is told", "`#214` is a link".
- **Picture:** `plan-cancel-confirm__1440__en__light.png`
- **Proposed change:** Add both lines, link the pull request, drop the placeholder.
- **Old id:** none

### WR2-128 · plan settings

- **Dimension:** ux · **Severity:** minor
- **Where:** plan settings · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `plan-settings`, `settings-retention`
- **What a person sees:** Name and value run together: "Posture standard", "Provider issues GitHub", "Role implement Claude Code – sonnet-5.5". Five rows have no field and do not say why; "Use the inherited value" does not say which value that is. State of the plan and the line of the epic are missing.
- **Why it is wrong:** work-actions.adoc:150-163 has a name column, a value column, "execute · running" and "relay-hardening is told of a change"; :164 gives every aspect a dialogue for its value.
- **Picture:** `plan-settings__1440__en__light.png`
- **Proposed change:** Two columns for name and value, a reason where a value cannot be changed here, the inherited value in the act.
- **Old id:** none

### WR2-129 · line after "Retry now"

- **Dimension:** ambiguity · **Severity:** minor
- **Where:** line after "Retry now" · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `hold-retried`, `epic-automatic-off`
- **What a person sees:** "relay-docs goes on" stands in a violet box among Chat and "Design process", where "Resolve the hold" was, and looks like a button. The head still says "staged" (served so).
- **Why it is wrong:** Named rule: what is no control does not look like one. WR2-290 says the same of the done line in the settings.
- **Picture:** `hold-retried__1440__en__light.png`
- **Proposed change:** Put the outcome as a status line above the view, not in the row of acts.
- **Old id:** none

### WR2-130 · last line of the archive check

- **Dimension:** bugs · **Severity:** minor
- **Where:** last line of the archive check · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `epic-archive-confirm`
- **What a person sees:** Raw pattern on the screen: "carried into the archive: {findings, plural, one {# kept finding} other {# kept findings}} · {watches, plural, …". It has a check sign of its own, and the right sentence follows twice below it.
- **Why it is wrong:** work-actions.adoc:282 "· carried into the archive 3 kept findings · 5 watches": one line, no check.
- **Picture:** `epic-archive-confirm__1440__en__light.png`
- **Proposed change:** One line with the numbers, without the check sign.
- **Old id:** none

### WR2-131 · "Edit" of a finding, its field

- **Dimension:** ux · **Severity:** minor
- **Where:** "Edit" of a finding, its field · **Width:** 1024 and 390, 1440 in German · **Language:** both · **Theme:** both
- **Rows:** `epic-findings-edit`
- **What a person sees:** The field opens at the end of the scrolling part, under the always open "Why do you drop it?". At 1024 and 390 nothing visible happens after the click; the field does not get the focus.
- **Why it is wrong:** Named rule: the effect of an act is visible, and the focus follows it (WCAG 2.4.3).
- **Picture:** `epic-findings-edit__1024__de__light.png`
- **Proposed change:** Open the field at the button, focus it, and show the drop field only after "Drop".
- **Old id:** none

### WR2-132 · identity mark in the epic's settings

- **Dimension:** bugs · **Severity:** minor
- **Where:** identity mark in the epic's settings · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `epic-settings`, `epic-ready`
- **What a person sees:** The preview is an empty grey bar. No colour is marked as chosen, and "Other colours" is the only group. The letters read "HR" for Relay Hardening.
- **Why it is wrong:** work-actions.adoc:257 shows the tile in _Preview_ and a chosen tone; starting-work.adoc:180 has a colour proposed. "Save the mark" would save what nobody can see.
- **Picture:** `epic-settings__1440__en__light.png`
- **Proposed change:** Draw the tile, or say what is missing for it; mark the proposed colour; call the only group just "Colour".
- **Old id:** none

### WR2-133 · ending an epic: its plans

- **Dimension:** completeness · **Severity:** minor
- **Where:** ending an epic: its plans · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `epic-cancel-confirm`
- **What a person sees:** "1 plan runs", while the epic behind it has one running, one paused and one plan waiting for you. The preselected "Cancel them too" ends these as well.
- **Why it is wrong:** work-actions.adoc:296 "Its plans 3 running · 1 paused".
- **Picture:** `epic-cancel-confirm__1440__en__light.png`
- **Proposed change:** Count every plan that would end, by state.
- **Old id:** none

### WR2-134 · "Next plan" with nothing to start

- **Dimension:** ux · **Severity:** minor
- **Where:** "Next plan" with nothing to start · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `epic-next`
- **What a person sees:** After the last startable plan was started, "Next plan" stays the filled first act but names no plan. No line tells which plan was just started, and none why nothing can start.
- **Why it is wrong:** work-actions.adoc:223 "With none launchable it is disabled and says why per row".
- **Picture:** `epic-next__1440__en__light.png`
- **Proposed change:** Disable it with its reason and say "relay-reconnect-metrics started".
- **Old id:** none

### WR2-135 · chat of a plan and of an epic

- **Dimension:** ux · **Severity:** minor
- **Where:** chat of a plan and of an epic · **Width:** 1440 and 1024 · **Language:** both · **Theme:** both
- **Rows:** `chat-plan`, `chat-epic`, `chat-ended`, `chat-new`, `chat-answered`, `chat-reply-lost`, `chat-reply-too-long`, `chat-not-sent`, `chat-other-device`, `chat-accepted`, `chat-rejected`, `chat-composer-reference`, `chat-composer-long`, `start-chat-open`, `report-chat`
- **What a person sees:** The chat takes the whole object column; plan or epic is gone. At 1440 the one line of text runs over 840 px beside an empty list, at 1024 the list stays instead of the object.
- **Why it is wrong:** navigation.adoc:304 (1440 px) "list 236 · object 480 · chat 400"; chat.adoc:40 "a side column beside the object". Row chat-decision does it right at 1440. A change to the plan is judged without seeing the plan.
- **Picture:** `chat-plan__1440__en__light.png`
- **Proposed change:** Dock the chat beside the plan and the epic as beside a decision.
- **Old id:** PLAN-260 ended chat

### WR2-136 · notice of a lost reply

- **Dimension:** bugs · **Severity:** minor
- **Where:** notice of a lost reply · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `chat-reply-lost`
- **What a person sees:** "The reply was lost: {reason}", in German "Die Antwort ging verloren: {reason}". The placeholder stands where the cause belongs.
- **Why it is wrong:** chat.adoc:102 "The reply was lost: <reason> · Try again". The runtime sends a reason with the turn. The same kind as WR2-130: a template is no text for a person.
- **Picture:** `chat-reply-lost__1440__en__light.png`
- **Proposed change:** Give the cause in words, or leave the colon and the placeholder out when there is none.
- **Old id:** none

### WR2-137 · acts of a decision on the smallest width

- **Dimension:** ux · **Severity:** minor
- **Where:** acts of a decision on the smallest width · **Width:** 320 · **Language:** de · **Theme:** both
- **Rows:** `decision-320`
- **What a person sees:** "Nichts passt: lass den Plan neu überlegen" is wider than the content and cut at the right edge of the window.
- **Why it is wrong:** WCAG 1.4.10 Reflow asks for 320 px without loss; in English and at 390 the button fits.
- **Picture:** `decision-320__320__de__dark.png`
- **Proposed change:** Let the label wrap inside the button.
- **Old id:** none

### WR2-138 · menu of an epic that is landing

- **Dimension:** completeness · **Severity:** minor
- **Where:** menu of an epic that is landing · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `epic-menu-disabled`
- **What a person sees:** "Archive" is grey and nothing in the menu says why.
- **Why it is wrong:** interaction-affordances.adoc:128 "An act that cannot run stays in the menu with its reason"; work-actions.adoc:216 gives it: "the ledger is landing". The same gap as WR2-148.
- **Picture:** `epic-menu-disabled__1440__en__light.png`
- **Proposed change:** A second line under the act: "the ledger is landing".
- **Old id:** none

### WR2-139 · "Decompose again" of an epic

- **Dimension:** completeness · **Severity:** minor
- **Where:** "Decompose again" of an epic · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `epic-decompose-again`
- **What a person sees:** The act opens the decomposition at once. Nobody asks what should be cut differently.
- **Why it is wrong:** work-actions.adoc:226 "asks for the instruction (`split the auth workstream; drop the docs plan`) and opens the decomposition with it".
- **Picture:** `epic-decompose-again__1440__en__light.png`
- **Proposed change:** Ask for the instruction first, then open the decomposition.
- **Old id:** none

### WR2-140 · answer in own words, the read-back

- **Dimension:** completeness · **Severity:** minor
- **Where:** answer in own words, the read-back · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `decision-read-back`
- **What a person sees:** "I understood: Rebase onto main", but the words of the person are gone from the page. The words sent here were "Merge, but keep the branch history readable" (the mock always understands the same); that the two differ cannot be seen before the violet "Correct".
- **Why it is wrong:** decisions.adoc:114 "one sentence of what was understood, beside the operator's words with the passages it rests on marked".
- **Picture:** `decision-read-back__1440__en__light.png`
- **Proposed change:** Show the own words above the sentence, with the passages marked.
- **Old id:** none

### WR2-141 · dialog of an overdue wait

- **Dimension:** consistency · **Severity:** minor
- **Where:** dialog of an overdue wait · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `control-overdue`, `control-overdue-clears`
- **What a person sees:** The acts read "Observe now" and "Cancel run", in the German dialog too. "Cancel run" has no dots, though it cannot be undone.
- **Why it is wrong:** work-actions.adoc:326 "_Check again now_, _Cancel the CI run…_"; :348 the cancel confirms first. The act beside them is German: "Beende den Plan…".
- **Picture:** `control-overdue__390__de__dark.png`
- **Proposed change:** Use the agreed texts in both languages.
- **Old id:** none

### WR2-142 · dialog of an overdue wait

- **Dimension:** completeness · **Severity:** minor
- **Where:** dialog of an overdue wait · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `control-overdue`, `control-overdue-clears`
- **What a person sees:** Only the cause is there. What the plan waits for, since when, how long it was expected to take and the way to pull request #214 are missing.
- **Why it is wrong:** work-actions.adoc:343 "Awaits the checks of #214 · no change for 47 min · expected 15 min". The runtime serves the wait, its start, 900 seconds, the last change and the address of the pull request.
- **Picture:** `control-overdue__1440__en__light.png`
- **Proposed change:** Add the line "Awaits" and the link to the pull request.
- **Old id:** none

### WR2-143 · chat, a second proposal

- **Dimension:** completeness · **Severity:** minor
- **Where:** chat, a second proposal · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `chat-answered`
- **What a person sees:** The first proposal ("a test per transport", with its diff and its acts) disappears when the second one comes. No line says so; only its summary stays as a bare turn.
- **Why it is wrong:** chat.adoc:106 "`The earlier proposal was replaced.` when a new proposal replaces an open one". The operator had not decided on it.
- **Picture:** `chat-answered__1440__en__light.png`
- **Proposed change:** Fold the old card into that line.
- **Old id:** none

### WR2-144 · chat, a message sent from another device

- **Dimension:** completeness · **Severity:** minor
- **Where:** chat, a message sent from another device · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `chat-other-device`
- **What a person sees:** "Sent from the phone." stands under "You" like a message typed here.
- **Why it is wrong:** chat.adoc:82 "its head naming the device in muted text (`You · iPad`)". The message arrives without a device, in the mock as in the event's contract, so the web app cannot know it.
- **Picture:** `chat-other-device__1440__en__light.png`
- **Proposed change:** Carry the device with the message and show it, or take the sentence out of the design.
- **Old id:** none

### WR2-145 · chat, reference list after "#"

- **Dimension:** completeness · **Severity:** minor
- **Where:** chat, reference list after "#" · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `chat-composer-reference`
- **What a person sees:** "See #" gives "Refer to / Nothing matches." although nothing was typed to match and the plan has tasks (TASK-001 to 003 in its view, TASK-4 in the chat). The list stands above the field.
- **Why it is wrong:** chat.adoc:180 "typing `#` offers the subject's tasks, files and decisions in a list under the field".
- **Picture:** `chat-composer-reference__1440__en__light.png`
- **Proposed change:** Offer the tasks, files and decisions of the plan at once; the empty line only after letters that match nothing.
- **Old id:** none

### WR2-146 · /projects

- **Dimension:** consistency · **Severity:** minor
- **Where:** /projects · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `projects`, `projects-explorer`, `projects-ready`, `projects-being-added`, `projects-long-id`, `project-row-menu`, `project-sorted-used`, `report-0131`
- **What a person sees:** "Being added" is the first group; "Favourites" comes second.
- **Why it is wrong:** project-explorer.adoc:38 Favourites are "always first"; the drawing project-explorer.adoc:19-34 has "Being added" after "Recent".
- **Picture:** `projects-explorer__1440__en__light.png`
- **Proposed change:** Put "Being added" after "Recent", so Favourites are first.
- **Old id:** none

### WR2-147 · /projects, rows without work

- **Dimension:** correctness · **Severity:** minor
- **Where:** /projects, rows without work · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `projects`, `projects-explorer`, `projects-ready`, `project-row-menu`, `project-row-menu-setup`, `project-sorted-used`, `project-filter-match`
- **What a person sees:** Idle projects say "0 plans · 0 epics" / "0 Pläne · 0 Epics" with a time.
- **Why it is wrong:** project-explorer.adoc:73 the count of running work: "nothing when none runs".
- **Picture:** `projects-explorer__1440__en__light.png`
- **Proposed change:** Leave the count out when nothing runs.
- **Old id:** none

### WR2-148 · /projects and project page, projects that are not ready or released

- **Dimension:** ambiguity · **Severity:** minor
- **Where:** /projects and project page, projects that are not ready or released · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `projects`, `projects-explorer`, `projects-ready`, `projects-attention`, `projects-unenrolled`, `project-plan-marshall-setup`, `project-attention-setup`, `project-unenrolled`, `project-row-menu`, `project-row-menu-setup`, `project-sorted-used`, `report-0131`
- **What a person sees:** "Add a plan" is grey with no reason to be seen. On the released row it is the only act; "Enrol again" stands only on the project page. The hidden reason there says "legacy-portal is not ready: setup" although the project is released. "Add an epic" in the menu of such a row is grey without a reason too.
- **Why it is wrong:** project-explorer.adoc:36 "shown disabled, with its reason"; project-explorer.adoc:99 a released project offers "Enrol again first". Same family as WR2-004.
- **Picture:** `projects-unenrolled__1440__en__light.png`
- **Proposed change:** Show the reason beside the grey act; give a released row "Enrol again" in its place.
- **Old id:** none

### WR2-149 · /projects below 1440 and the list beside a project

- **Dimension:** ux · **Severity:** minor
- **Where:** /projects below 1440 and the list beside a project · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `projects`, `projects-explorer`, `projects-ready`, `projects-attention`, `projects-being-added`, `projects-unenrolled`, `projects-long-id`, `project`, `project-core`, `project-row-menu`, `project-row-menu-setup`, `project-sorted-used`, `project-filter-match`, `report-0131`
- **What a person sees:** The row falls apart: the state stands alone on a line in the middle, the acts on the next, the web address below. Beside an open project each row has three lines in a column of about 320 px. Six projects fill about 2270 px on the phone.
- **Why it is wrong:** components-tags.adoc:284-298 each tag has one place in the row; project-explorer.adoc:50-81 the row's elements.
- **Picture:** `projects__390__de__dark.png`
- **Proposed change:** One fixed order for the narrow row: name and state on line one, tag and count on line two, acts in the menu; leave the address out.
- **Old id:** VA-15

### WR2-150 · /projects "Being added", onboarding step

- **Dimension:** consistency · **Severity:** minor
- **Where:** /projects "Being added", onboarding step · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `projects`, `projects-explorer`, `projects-ready`, `projects-being-added`, `project-onboarding-run`, `project-setup-identity`, `project-onboarding-run-showroom`, `project-setup-abandon`, `project-abandon-confirm`, `project-row-menu`, `project-row-menu-setup`, `project-sorted-used`
- **What a person sees:** "Abandon" / "Verwirf es" is a visible button beside "Continue" and has no dots, though a question follows.
- **Why it is wrong:** interaction-affordances.adoc:127 destructive acts "are entries of the menu … labelled with …".
- **Picture:** `projects-being-added__1440__en__light.png`
- **Proposed change:** "Abandon…" in the row's and the step's menu.
- **Old id:** none

### WR2-151 · /projects/{id}, Running work

- **Dimension:** consistency · **Severity:** minor
- **Where:** /projects/{id}, Running work · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `project`, `project-core`, `project-ended`, `project-more`
- **What a person sees:** "waiting for you", "running" and "paused" all have the same blue dot.
- **Why it is wrong:** components-tags.adoc:79-97 and :320: waiting is amber, paused neutral. In Running work the same plans have amber, blue and grey dots (see WR2-069).
- **Picture:** `project__1440__en__light.png`
- **Proposed change:** Use the same dots as in Running work.
- **Old id:** none

### WR2-152 · /projects/{id}?tab=setup

- **Dimension:** ambiguity · **Severity:** minor
- **Where:** /projects/{id}?tab=setup · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `project-setup`, `project-plan-marshall-setup`, `project-attention-setup`, `project-onboarding-digest`, `project-onboarding-tampered`, `decisions-failed`
- **What a person sees:** "The runtime refused the request" stands twice, each time about 300 px high. The first has no heading, so what was refused stays open; both only say "Update the client and try again". At 1440 the text stands left of the middle of its box.
- **Why it is wrong:** That it refuses is a limit of the mock (404 for settings and onboarding). What the page says about it is not: a person learns neither what is missing nor what still works. components.adoc:503 the title "says what happened".
- **Picture:** `project-setup__1440__en__light.png`
- **Proposed change:** One short line per part, under the part's heading: "The setup steps could not be read" with "Try again".
- **Old id:** none

### WR2-153 · /projects/{id}?tab=setup

- **Dimension:** consistency · **Severity:** minor
- **Where:** /projects/{id}?tab=setup · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `project-setup`, `project-plan-marshall-setup`, `project-attention-setup`, `project-onboarding-digest`, `project-onboarding-tampered`
- **What a person sees:** Parts are glued together: "Identity mark" touches "Letters", "Process" stands right under "Save the mark", "Colour" touches its ring. At 1440 and 1024 the card scrolls inside and cuts the form. Process rows break in two. "Finalize" and "CI Failure" stay English in German.
- **Why it is wrong:** Row project-setup against project-onboarding-run: the same mark form has air there.
- **Picture:** `project-setup__1024__de__dark.png`
- **Proposed change:** The spacing of the onboarding form; let the page scroll, not the card.
- **Old id:** none

### WR2-154 · /projects/onboarding, step Identity

- **Dimension:** ambiguity · **Severity:** minor
- **Where:** /projects/onboarding, step Identity · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `project-onboarding-run`, `project-setup-identity`, `project-onboarding-run-showroom`
- **What a person sees:** "Record the identity" (filled), "Continue" and "Abandon" stand side by side; what "Continue" does before the identity is recorded is not said. On the phone the order is "Verwirf es", "Setze fort", then the main act, and the question about the step last.
- **Why it is wrong:** components.adoc#hierarchy: one main act per step; on the phone the act that throws the work away comes first.
- **Picture:** `project-onboarding-run__390__de__dark.png`
- **Proposed change:** One act "Record and continue" first; the rest in the menu.
- **Old id:** VA-31

### WR2-155 · /projects/onboarding, step Identity

- **Dimension:** completeness · **Severity:** minor
- **Where:** /projects/onboarding, step Identity · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `project-onboarding-run`, `project-setup-identity`, `project-onboarding-run-showroom`
- **What a person sees:** "No build environment captured yet: run pm-operator project add in a terminal of this machine." stands as plain text at the end of the identity step. The command cannot be copied and it is not said whether it is needed now.
- **Why it is wrong:** project-onboarding.adoc:30 and :75-82 place the build environment in step 3, Enrolment. For the missing copy see WR2-041.
- **Picture:** `project-onboarding-run__1440__en__light.png`
- **Proposed change:** Move it to Enrolment, with the command in a copy field.
- **Old id:** none

### WR2-156 · /start without a project

- **Dimension:** correctness · **Severity:** minor
- **Where:** /start without a project · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `sources-git`, `sources-lessons`, `start`
- **What a person sees:** "There is no project to start work in" although projects exist; only none was chosen. The act beside it, "Choose a project", shows that.
- **Why it is wrong:** starting-work.adoc:25 "a start that names no project at all" offers "Choose a project" as its one act.
- **Picture:** `sources-git__1440__en__light.png`
- **Proposed change:** "Which project should the work start in?" with "Choose a project".
- **Old id:** none

### WR2-157 · /start and /entries/{id}

- **Dimension:** completeness · **Severity:** minor
- **Where:** /start and /entries/{id} · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `sources-git`, `sources-lessons`, `start`, `start-project`, `start-choice`, `start-showroom`, `start-sources`, `start-chat`, `start-entry-continue`, `start-documents`, `start-follow-up`, `start-issue-failed`, `start-lesson`, `start-local-changes`, `start-pull-request`, `start-pull-request-not-open`, `start-pull-request-flagged`, `start-local-changes-captured`, `start-rate-limited`, `start-recipe`, `start-refused`, `start-unscreened`, `start-epic`, `start-epic-adopt`, `start-add-menu`, `start-add-issue`, `start-add-pr`, `start-add-lesson`, `source-lesson-panel`, `start-described`, `start-proposal`, `start-recipe-chosen`, `source-local-panel`, `source-local-added`, `source-pr-added`, `source-grant-refused`, `source-grant-issue-added`, `source-ready`, `source-started`, `source-lesson-added`, `pr-taken`, `pr-not-open`, `pr-flagged`, `local-not-offered`, `local-captured`, `start-chat-open`, `epic-ready`, `epic-started`, `recipe-audit`
- **What a person sees:** The page has no title. "Start a plan in pm-mcp-clients" stands only in the top bar; on the phone it is cut to "Einen Plan in pm-", so the project cannot be read anywhere.
- **Why it is wrong:** starting-work.adoc:37 and :155 draw "Start a plan in pm-mcp-clients" as the title over the steps. The cut itself is WR2-038.
- **Picture:** `start-described__390__de__dark.png`
- **Proposed change:** Show the title above the steps, as the onboarding does.
- **Old id:** none

### WR2-158 · /entries/{id}, an epic

- **Dimension:** correctness · **Severity:** minor
- **Where:** /entries/{id}, an epic · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `start-epic`, `start-epic-adopt`, `epic-ready`, `epic-started`
- **What a person sees:** While an epic is started the top bar says "Start a plan in pm-mcp-clients" / "Einen Plan in pm-mcp-clients starten"; the card says "What the epic starts from".
- **Why it is wrong:** Rows start-epic, epic-ready, epic-started: wrong on every step. The served title is "Start an epic in pm-mcp-clients".
- **Picture:** `start-epic__1440__en__light.png`
- **Proposed change:** "Start an epic in pm-mcp-clients" in the top bar and as the title.
- **Old id:** none

### WR2-159 · /entries/{id}, list of sources

- **Dimension:** consistency · **Severity:** minor
- **Where:** /entries/{id}, list of sources · **Width:** 768|390 · **Language:** both · **Theme:** both
- **Rows:** `start-showroom`, `start-chat`, `start-entry-continue`, `start-documents`, `start-follow-up`, `start-issue-failed`, `start-lesson`, `start-rate-limited`, `start-unscreened`, `start-epic`, `start-described`, `source-local-added`, `source-pr-added`, `source-grant-issue-added`, `source-lesson-added`, `pr-taken`, `pr-not-open`, `pr-flagged`, `local-captured`
- **What a person sees:** State, tag and acts take another place in each row and at each width: "Remove it" on a line of its own, indented; on the phone it stands behind "stored" and about 12 px lower; at 768 in German the state goes to line two, in English the act.
- **Why it is wrong:** starting-work.adoc:36-44 draws one line: kind, what, state, acts at the right end.
- **Picture:** `start-described__390__de__dark.png`
- **Proposed change:** Fixed places: kind and state on line one, content on line two, acts at the right end or in the row's menu.
- **Old id:** none

### WR2-160 · /entries/{id}, changed files

- **Dimension:** bugs · **Severity:** minor
- **Where:** /entries/{id}, changed files · **Width:** 768|390 · **Language:** both · **Theme:** both
- **Rows:** `start-showroom`, `start-unscreened`, `source-pr-added`, `source-local-panel`, `pr-taken`, `pr-flagged`
- **What a person sees:** Long paths run over the edge of the card and are cut without a sign; the file name is what is lost: "…/api/start/SourceRe", "…/planmarshall/operator/Gi".
- **Why it is wrong:** Row source-local-panel 390 and 768, row source-pr-added 390.
- **Picture:** `source-local-panel__390__de__dark.png`
- **Proposed change:** Let the path wrap, or shorten it in the middle so that the file name stays.
- **Old id:** G8

### WR2-161 · /entries/{id}, step Sources

- **Dimension:** ambiguity · **Severity:** minor
- **Where:** /entries/{id}, step Sources · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `start-showroom`, `start-sources`, `start-local-changes`, `start-pull-request`, `start-pull-request-not-open`, `start-pull-request-flagged`, `start-local-changes-captured`, `start-documents`, `start-issue-failed`, `start-lesson`, `start-rate-limited`, `start-add-menu`, `start-add-issue`, `start-add-pr`, `start-add-lesson`, `source-lesson-panel`, `source-local-panel`, `source-grant-refused`, `pr-not-open`, `local-not-offered`
- **What a person sees:** "waits for 1 source" stands beside "Chat", also where Chat can be used. It explains the grey "Continue" at the other end of the card, which has no reason beside it.
- **Why it is wrong:** starting-work.adoc:46 draws "[Continue] (waits for 1 source)"; :54 Chat is disabled "with that reason", its own.
- **Picture:** `start-sources__1440__en__light.png`
- **Proposed change:** Put the sentence beside "Continue"; give Chat its own reason.
- **Old id:** none

### WR2-162 · /entries/{id}, an issue without a credential

- **Dimension:** completeness · **Severity:** minor
- **Where:** /entries/{id}, an issue without a credential · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `start-rate-limited`
- **What a person sees:** "no credential for GitHub; add one to read it" does not say where and leads nowhere.
- **Why it is wrong:** starting-work.adoc:93 "naming where a credential is added".
- **Picture:** `start-rate-limited__1440__en__light.png`
- **Proposed change:** Link "Add a credential" to Settings, Credentials.
- **Old id:** none

### WR2-163 · /entries/{id}, a source not screened

- **Dimension:** ambiguity · **Severity:** minor
- **Where:** /entries/{id}, a source not screened · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `start-unscreened`
- **What a person sees:** The source was already accepted as untrusted, "Continue" is ready, yet the row keeps the clock icon and still offers "Accept it as untrusted". The recorded reason stands there without a label and "Try again" is missing.
- **Why it is wrong:** starting-work.adoc:99 "Try again, Remove it, or Accept it as untrusted"; the mock serves the source with the acceptance recorded.
- **Picture:** `start-unscreened__1440__en__light.png`
- **Proposed change:** After acceptance: a tick, "accepted as untrusted: {reason}" and only "Remove it". Before it: all three acts.
- **Old id:** none

### WR2-164 · /start, a recipe

- **Dimension:** ux · **Severity:** minor
- **Where:** /start, a recipe · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `start-recipe`
- **What a person sees:** Every button says "Choose a recipe" / "Ein Rezept wählen". The first is filled, the others outlined, each at another place. The origin is a bare "domain" or "project", in German too.
- **Why it is wrong:** starting-work.adoc:195 name, one line, and where it comes from.
- **Picture:** `start-recipe__1440__en__light.png`
- **Proposed change:** "Use {recipe}", all outlined, at the right edge; "from the domain" / "aus der Domäne".
- **Old id:** none

### WR2-165 · /entries/{id}, adding a source

- **Dimension:** consistency · **Severity:** minor
- **Where:** /entries/{id}, adding a source · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `start-sources`, `start-local-changes`, `start-pull-request`, `start-pull-request-not-open`, `start-pull-request-flagged`, `start-local-changes-captured`, `start-add-menu`, `start-add-issue`, `start-add-pr`, `start-add-lesson`, `source-lesson-panel`, `source-local-panel`, `source-grant-refused`
- **What a person sees:** After choosing "Issue" the empty description stays open above it: two forms and two "Add" buttons on one card. With empty fields one "Add" is grey, the other is not. Issue, pull request and lesson have no way to close the panel; local changes have "Not now".
- **Why it is wrong:** starting-work.adoc:73 the web app has "one Add a source menu" and the description as a card "with one Add".
- **Picture:** `start-add-issue__1440__en__light.png`
- **Proposed change:** Show only the chosen form, under its name, with "Add" and "Not now".
- **Old id:** none

### WR2-166 · /entries/{id}, Add a source open

- **Dimension:** bugs · **Severity:** minor
- **Where:** /entries/{id}, Add a source open · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `start-add-menu`, `local-not-offered`
- **What a person sees:** The menu hangs at the right edge of the card, its button stands at the left: about 380 px apart at 1440. It covers the description field.
- **Why it is wrong:** components.adoc:203 "The menu opens at its trigger … never in a panel elsewhere on the page".
- **Picture:** `start-add-menu__1440__en__light.png`
- **Proposed change:** Open the menu right below "Add a source".
- **Old id:** none

### WR2-167 · /projects, the three questions

- **Dimension:** consistency · **Severity:** minor
- **Where:** /projects, the three questions · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `project-release-confirm`, `project-unenrol-confirm`, `project-abandon-confirm`, `project-setup-abandon`, `project-row-menu`, `project-released-running`
- **What a person sees:** Release and unenrol are left with "Keep it" / "Behalte es", abandoning with "Cancel". German calls one act by two names: "austragen?" and "Hebe die Registrierung des Projekts auf"; "abgeben?" and "Grund für die Freigabe des Projekts". The menu says "Freigeben…" for what the dialogue calls "abgeben"; the refusal adds a third word, "gib … ab".
- **Why it is wrong:** project-explorer.adoc:132 and :161 the dialogues' "Cancel" is one shared text.
- **Picture:** `project-unenrol-confirm__768__de__light.png`
- **Proposed change:** One word for leaving a question; one German word per act in title, field and button.
- **Old id:** none

### WR2-168 · /entries/{id}, Documents

- **Dimension:** ambiguity · **Severity:** minor
- **Where:** /entries/{id}, Documents · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `start-add-documents`
- **What a person sees:** The note "only on this machine: a move deletes your files, and your home directory is not shown to other devices" is shown at the machine itself, beside an open "your home directory". The chosen place is a filled button like a main act. The folder "doc" stands twice, once to open and once to tick, without saying so.
- **Why it is wrong:** starting-work.adoc:76 the note is the reason of the disabled choices "on a device of the network".
- **Picture:** `start-add-documents__1440__en__light.png`
- **Proposed change:** Show the note only on other devices; draw the two places as a switch; one row per folder with a tick and "Open".
- **Old id:** none

### WR2-169 · /entries/{id}, Ready

- **Dimension:** correctness · **Severity:** minor
- **Where:** /entries/{id}, Ready · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `source-ready`
- **What a person sees:** The title is empty, the id reads "started-work" with "← from the title", and "Start the plan" is ready. Nothing asks for a title.
- **Why it is wrong:** starting-work.adoc:164-169 title proposed from the sources, id from the title. For local changes alone no proposal is defined, so the empty title may be right; the hint is not.
- **Picture:** `source-ready__1440__en__light.png`
- **Proposed change:** Mark the empty title ("Give the plan a title") and drop "from the title" until there is one.
- **Old id:** none

### WR2-170 · /entries/{id}, Local changes

- **Dimension:** ambiguity · **Severity:** minor
- **Where:** /entries/{id}, Local changes · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `source-local-panel`
- **What a person sees:** The heading of the list is only "2 · main".
- **Why it is wrong:** starting-work.adoc:112 what the checkout "has changed against its branch, as files with their counts of lines".
- **Picture:** `source-local-panel__1440__en__light.png`
- **Proposed change:** "2 files changed against main".
- **Old id:** none

### WR2-171 · /entries/{id}, Lesson

- **Dimension:** completeness · **Severity:** minor
- **Where:** /entries/{id}, Lesson · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `start-add-lesson`, `source-lesson-panel`
- **What a person sees:** The list has no heading and shows only titles: not that these are the open lessons of the project, nor when each was recorded. "Add" stands right behind each title, so at another place in each row.
- **Why it is wrong:** starting-work.adoc:104 "newest first, each with its title and when it was recorded".
- **Picture:** `start-add-lesson__1440__en__light.png`
- **Proposed change:** Heading "Lessons no plan has taken yet"; the date in each row; "Add" at the right edge.
- **Old id:** none

### WR2-172 · /projects, Unenrol while work runs

- **Dimension:** correctness · **Severity:** minor · **lowered on the second look: the refusal is clear and nothing is lost**
- **Where:** /projects, Unenrol while work runs · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `project-unenrol-confirm`, `project-released-running`
- **What a person sees:** The question is offered although plans run. After the red button the same dialogue still says "Its enrolment is removed" and below, in red, "cannot be unenrolled while work runs. End them first, or release the project". The plans are not named, the red button stays active, and no button leads to the release, which stands above "Unenrol…" in the row menu.
- **Why it is wrong:** project-explorer.adoc:135-147 "the dialogue lists the running plans and epics instead", each a link, with "Close" and "Release the project…". The refusal names both ways out and nothing is lost; the person has to find them alone.
- **Picture:** `project-released-running__1440__en__light.png`
- **Proposed change:** Replace the question by the list of running work with "Close" and "Release the project…", at the latest after the refusal.
- **Old id:** none

### WR2-173 · /entries/{id}, menu "Add a source"

- **Dimension:** ambiguity · **Severity:** minor · **lowered on the second look: the reason exists as a hover text**
- **Where:** /entries/{id}, menu "Add a source" · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `local-not-offered`
- **What a person sees:** "+ Local changes" is grey. Its reason ("Local changes need a landing that commits; this project's landing is landing.files") is a hover text only: on a touch screen nothing is said, and no way leads to the setting that causes it.
- **Why it is wrong:** starting-work.adoc:188 the line shows the reason with the way to the project's settings; :53 "each unavailable kind naming its reason". The reason also names a technical id instead of "Files only".
- **Picture:** `local-not-offered__1440__en__light.png`
- **Proposed change:** Show the reason under the grey entry, with the link to the project's settings.
- **Old id:** none

### WR2-174 · /entries/{id}, Ready of an epic

- **Dimension:** correctness · **Severity:** minor
- **Where:** /entries/{id}, Ready of an epic · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `epic-ready`
- **What a person sees:** The source is "Bring the relay to a second transport"; the proposed title is "Start an epic in pm-mcp-clients", the id "start-an-epic-in-pm-mcp-clients", the letters "SA".
- **Why it is wrong:** starting-work.adoc:169 "The title is proposed from the first description". The mock serves this title; still the name of the page is offered as the name of the epic, and "Start the epic" is ready with it. Compare WR2-169 for a plan.
- **Picture:** `epic-ready__1440__en__light.png`
- **Proposed change:** Propose the title from the first description, never from the entry's own name.
- **Old id:** none

### WR2-175 · /entries/{id}, Ready of an epic

- **Dimension:** completeness · **Severity:** minor
- **Where:** /entries/{id}, Ready of an epic · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `epic-ready`
- **What a person sees:** Only "Starts its plans: by itself (from the project)" is shown. How many plans run at once and how many files may overlap is missing. The sentence sits directly on the rule below it.
- **Why it is wrong:** starting-work.adoc:171 the ready step shows epic.auto_start "beside the scope and overlap_max_files in force". The mock serves both (2 and 3).
- **Picture:** `epic-ready__1024__de__light.png`
- **Proposed change:** Show the three values together, with space to the rule.
- **Old id:** none

### WR2-176 · start screen of the onboarding

- **Dimension:** completeness · **Severity:** minor
- **Where:** start screen of the onboarding · **Width:** 1440, 1024, 768 · **Language:** both · **Theme:** both
- **Rows:** `onb-onboard-mode`
- **What a person sees:** The list of the seven steps stands alone. The only mascot is the pale one in the rail, which every other state shows too.
- **Why it is wrong:** onboarding.adoc:101 "beside the list of steps stands the mascot, full figure, about `240` px"; onboarding.adoc:53 "every other state carries none".
- **Picture:** `onb-onboard-mode__1440__en__light.png`
- **Proposed change:** Set the full figure beside the list from 768 px up and leave the rail's one out while the onboarding runs.
- **Old id:** none

### WR2-177 · start screen, sentence under the promise

- **Dimension:** correctness · **Severity:** minor
- **Where:** start screen, sentence under the promise · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `onb-onboard-mode`
- **What a person sees:** "Enter at the prompt, or the web app, continues where you stopped." / "Enter am Prompt oder die Web-App setzt dort fort" stands in the browser, where there is no prompt.
- **Why it is wrong:** onboarding-texts.adoc:201 "the next visit, here or in pm-operator, continues where you stopped".
- **Picture:** `onb-onboard-mode__1440__en__light.png`
- **Proposed change:** Use the web app's own sentence.
- **Old id:** none

### WR2-178 · every state in which the machine works

- **Dimension:** completeness · **Severity:** minor
- **Where:** every state in which the machine works · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `onb-auto-scan`, `onb-harness-probe`, `onb-harness-scan`, `onb-harness-enrol`, `onb-harness-verify-profile`, `onb-harness-install-profile`, `onb-catalogue-models`, `onb-catalogue-record`, `onb-roles-propose`, `onb-roles-speech-check`, `onb-roles-speech-write`, `onb-roles-validate`, `onb-store-check`, `onb-store-record`, `onb-github-check`, `onb-providers-verify`, `onb-providers-record`, `onb-defaults-validate`, `onb-defaults-record`
- **What a person sees:** A ring in an otherwise empty grey box and a general sentence. What runs, for which harness, store or provider, and which check is done is not said. The German sentence is shorter than the English one: "die Arbeit läuft im Hintergrund weiter".
- **Why it is wrong:** onboarding.adoc:52 "beside the line that says what runs" and "each item of a check list keeps its own until it turns to ✓ or ✗"; onboarding-texts.adoc:226. The checks of store and providers are served.
- **Picture:** `onb-store-check__1440__en__light.png`
- **Proposed change:** Show one line per item with its own mark, and the whole sentence in German.
- **Old id:** none

### WR2-179 · sentence under the heading of nearly every step; values of the settings

- **Dimension:** consistency · **Severity:** minor
- **Where:** sentence under the heading of nearly every step; values of the settings · **Width:** all · **Language:** mostly de · **Theme:** both
- **Rows:** `onb-onboard-mode`, `onb-auto-consent`, `onb-auto-scan`, `onb-auto-result`, `onb-language-choose`, `onb-harness-consent`, `onb-harness-choose`, `onb-harness-not-logged-in`, `onb-harness-tokens-complete`, `onb-harness-tokens-partial`, `onb-harness-tokens-not-reported`, `onb-harness-probe-consent`, `onb-harness-probe`, `onb-harness-blocked`, `onb-harness-all-failed`, `onb-harness-probe-failed`, `onb-harness-scan`, `onb-harness-none`, `onb-harness-confirm`, `onb-harness-enrol`, `onb-harness-unknown`, `onb-harness-add`, `onb-harness-add-consent`, `onb-harness-verify-profile`, `onb-harness-add-confirm`, `onb-harness-install-profile`, `onb-catalogue-consent`, `onb-catalogue-models`, `onb-catalogue-advise`, `onb-catalogue-select`, `onb-catalogue-record`, `onb-roles-review`, `onb-roles-consent`, `onb-roles-speech`, `onb-roles-propose`, `onb-roles-speech-check`, `onb-roles-speech-write`, `onb-roles-validate`, `onb-store-choose`, `onb-store-consent`, `onb-store-check`, `onb-store-record`, `onb-providers-consent`, `onb-providers-select`, `onb-github-consent`, `onb-github-check`, `onb-sonar-consent`, `onb-sonar-key`, `onb-providers-credentials`, `onb-providers-verify-consent`, `onb-providers-verify`, `onb-providers-failed`, `onb-providers-record`, `onb-defaults-review`, `onb-defaults-validate`, `onb-defaults-record`, `onb-onboard-summary`, `onb-settings-choose`, `onb-language-reconfigure`, `onb-harness-reconfigure-consent`, `onb-harness-reconfigure`, `onb-catalogue-reconfigure`, `onb-roles-reconfigure`, `onb-store-reconfigure`, `onb-providers-verified`, `onb-providers-reconfigure`, `onb-defaults-reconfigure`, `set-settings-choose`, `set-settings-reduced-aspects`, `settings-setup`, `settings-credentials`, `onb-settings-store-credential`, `onb-settings-verify-providers`, `onb-settings-conflict`, `onb-settings-withdraw`, `onb-settings-documents-mode`, `onb-settings-plan-defaults`, `onb-settings-cleanup-durations`, `onb-settings-record`, `set-language-reconfigure`, `set-harness-reconfigure-consent`, `set-harness-reconfigure`, `set-catalogue-reconfigure`, `set-roles-reconfigure`, `set-roles-speech`, `set-roles-speech-consent`, `set-roles-speech-check`, `set-roles-speech-write`, `set-store-reconfigure`, `set-settings-store-credential`, `set-settings-verify-providers`, `set-providers-verified`, `set-providers-reconfigure`, `set-defaults-reconfigure`, `settings-machine`
- **What a person sees:** Under "Wähle deine Sprachen" stands "Choose your languages"; also "Checking 2 harnesses", "Tokens are kept in the macOS Keychain", "31 roles assigned", and in the settings "English, models English", "4 models on 2 harnesses", "SonarCloud not available". In English the same sentence repeats the heading: "How plans run on this machine" / "How should plans run on this machine?".
- **Why it is wrong:** onboarding.adoc:47 the summary "is not printed when it repeats the heading". The runtime sends these sentences in English only, so the client has to take its own words from the known state.
- **Picture:** `onb-language-choose__390__de__dark.png`
- **Proposed change:** Leave the runtime's sentence out where the state has its own heading, and build the settings' values from the served figures in the chosen language.
- **Old id:** VA-44

### WR2-180 · consents that cannot be remembered

- **Dimension:** ux · **Severity:** minor
- **Where:** consents that cannot be remembered · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `onb-auto-consent`, `onb-harness-add-consent`, `onb-roles-speech-consent`
- **What a person sees:** One lone round button, already chosen ("Yes", for dictation "Yes, and don't ask again"), with nothing to choose beside it. On the consent for the automatic run "List every action", "This consent is for this run only." and the line "fetches" are missing too.
- **Why it is wrong:** onboarding.adoc:131 and consents.adoc:32 "Where it is not offered, `This consent is for this run only.` stands in its place"; onboarding-steps-4-7.adoc:352, 366, 382.
- **Picture:** `onb-auto-consent__1440__en__light.png`
- **Proposed change:** Leave the lone button out where there is one answer; add the sentence and the list of the actions to the automatic run.
- **Old id:** none

### WR2-181 · step bar

- **Dimension:** correctness · **Severity:** minor
- **Where:** step bar · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `onb-auto-consent`, `onb-auto-scan`, `onb-auto-result`, `onb-github-consent`, `onb-github-check`, `onb-sonar-consent`, `onb-sonar-key`, `onb-onboard-summary`, `change-harness`, `change-catalogue`, `change-roles`, `change-defaults`
- **What a person sees:** The bar fills "1 Language" on screens of other steps: the automatic run, the GitHub and SonarCloud screens of step 6, and the summary after all steps. After Change on Harnesses, Models, Roles or Defaults two steps are marked: 1 is filled, the chosen one is underlined.
- **Why it is wrong:** onboarding.adoc:45 "The bar shows where the process is"; onboarding-steps-4-7.adoc:388 "the step bar moving".
- **Picture:** `change-harness__1440__en__light.png`
- **Proposed change:** Mark the step the state belongs to, one mark only, and tick the done ones.
- **Old id:** epic UX-P-03

### WR2-182 · result of the automatic run

- **Dimension:** correctness · **Severity:** minor
- **Where:** result of the automatic run · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `onb-auto-result`
- **What a person sees:** The act that ends the run is "Continue"/"Weiter". Every reason is the one word "detected". The line that no model was asked, and where one can ask later, is missing.
- **Why it is wrong:** onboarding-steps-4-7.adoc:430-446 ("Finish", a reason per row); onboarding-texts.adoc:316.
- **Picture:** `onb-auto-result__1440__en__light.png`
- **Proposed change:** Name the act "Finish", show the reason in words and add the line about the model.
- **Old id:** none

### WR2-183 · result of the automatic run, table head

- **Dimension:** bugs · **Severity:** minor
- **Where:** result of the automatic run, table head · **Width:** 390 · **Language:** both · **Theme:** both
- **Rows:** `onb-auto-result`
- **What a person sees:** Words break inside: "Wer / t", "Waru / m", "Valu / e".
- **Why it is wrong:** Usability rule: a label is not broken inside a short word.
- **Picture:** `onb-auto-result__390__de__dark.png`
- **Proposed change:** Stack each row on the phone: step, value, reason, act.
- **Old id:** none

### WR2-184 · choice of the languages

- **Dimension:** completeness · **Severity:** minor
- **Where:** choice of the languages · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `onb-language-choose`
- **What a person sees:** "Why?" and the hint where the proposal comes from are missing.
- **Why it is wrong:** onboarding-step-1.adoc:22-38 "from your system (de_DE)" and "Why?".
- **Picture:** `onb-language-choose__1440__en__light.png`
- **Proposed change:** Add the hint at the proposed language and the explanation that opens in place.
- **Old id:** none

### WR2-185 · harness rows, right side

- **Dimension:** ambiguity · **Severity:** minor
- **Where:** harness rows, right side · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `onb-harness-choose`, `onb-harness-not-logged-in`, `onb-harness-reconfigure`
- **What a person sees:** Both rows carry the word "Default"/"Vorgabe". Only the violet outline against the grey chip tells which one is the default. The two-letter signs differ from the design too (C, O, A).
- **Why it is wrong:** onboarding.adoc:169-190 has one column "default" with a round button; WCAG 1.4.1 no meaning by colour alone.
- **Picture:** `onb-harness-reconfigure__390__de__dark.png`
- **Proposed change:** Use one round button per row under the heading "default".
- **Old id:** none

### WR2-186 · command that repairs a harness

- **Dimension:** completeness · **Severity:** minor
- **Where:** command that repairs a harness · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `onb-harness-blocked`, `onb-harness-probe-failed`
- **What a person sees:** "opencode auth login" and "claude login" stand without Copy and without a word that they belong in another terminal.
- **Why it is wrong:** onboarding.adoc:254-256 shows the command with Copy; the same gap as WR2-041.
- **Picture:** `onb-harness-blocked__1440__en__light.png`
- **Proposed change:** Add Copy and "Run this in a terminal of this machine".
- **Old id:** none

### WR2-187 · scan, verification of a profile, proposal of the steward

- **Dimension:** ux · **Severity:** minor
- **Where:** scan, verification of a profile, proposal of the steward · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `onb-harness-scan`, `onb-harness-verify-profile`, `onb-roles-propose`
- **What a person sees:** While the machine works a filled act stands below: "Continue", "Edit these settings", "Submitted".
- **Why it is wrong:** onboarding.adoc:51 a state the server is working in "shows progress instead and no link".
- **Picture:** `onb-harness-scan__1440__en__light.png`
- **Proposed change:** Leave the act out until the state offers one.
- **Old id:** none

### WR2-188 · harness check failed

- **Dimension:** correctness · **Severity:** minor
- **Where:** harness check failed · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `onb-harness-probe-failed`
- **What a person sees:** "The harnesses could not be checked" though both were checked and failed. Below it still says "Checking 2 harnesses", and one sentence stands in command type.
- **Why it is wrong:** onboarding.adoc:254-265: each failure with cause and fix.
- **Picture:** `onb-harness-probe-failed__1440__en__light.png`
- **Proposed change:** Say "No harness passed its check", drop the old sentence and set only commands in command type.
- **Old id:** none

### WR2-189 · no harness found

- **Dimension:** ux · **Severity:** minor
- **Where:** no harness found · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `onb-harness-none`
- **What a person sees:** The text says "Install one of them, then check again", but the filled act is "Add a harness that is not listed".
- **Why it is wrong:** onboarding.adoc:205-215: Check again is the main act.
- **Picture:** `onb-harness-none__1440__en__light.png`
- **Proposed change:** Make "Check again" the filled act.
- **Old id:** none

### WR2-190 · confirmation of the harnesses

- **Dimension:** completeness · **Severity:** minor
- **Where:** confirmation of the harnesses · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `onb-harness-confirm`
- **What a person sees:** Only "Default: claude" and the button "Enrol them"/"Sie einschreiben". Which harnesses are recorded is not said.
- **Why it is wrong:** onboarding.adoc:270-292: name, path, version, digest, and a button that names them. The mock does not serve path, version and digest.
- **Picture:** `onb-harness-confirm__1440__en__light.png`
- **Proposed change:** List the chosen harnesses and name number and default on the button.
- **Old id:** none

### WR2-191 · states that report something recorded

- **Dimension:** ambiguity · **Severity:** minor
- **Where:** states that report something recorded · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `onb-harness-enrol`, `onb-harness-install-profile`, `onb-catalogue-record`, `onb-roles-validate`, `onb-store-check`, `onb-store-record`, `onb-providers-record`, `onb-defaults-validate`, `onb-defaults-record`
- **What a person sees:** A finished sentence ("2 harnesses enrolled", "31 roles assigned", "Plan defaults recorded") stands beside a turning ring and "the work continues". Done and still running are said at once.
- **Why it is wrong:** onboarding.adoc:52 the ring stands beside the line that says what runs; a done item turns to ✓.
- **Picture:** `onb-roles-validate__1440__en__light.png`
- **Proposed change:** Show the ✓ with the finished sentence and no ring.
- **Old id:** none

### WR2-192 · Install the harness profile

- **Dimension:** completeness · **Severity:** minor
- **Where:** Install the harness profile · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `onb-harness-add-confirm`
- **What a person sees:** A heading and two buttons. That the harness can run workers and what it reports of its usage is served and not shown.
- **Why it is wrong:** onboarding.adoc:362-378.
- **Picture:** `onb-harness-add-confirm__1440__en__light.png`
- **Proposed change:** Show id, path, workers and usage before the act.
- **Old id:** none

### WR2-193 · unknown harness

- **Dimension:** ambiguity · **Severity:** minor
- **Where:** unknown harness · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `onb-harness-unknown`
- **What a person sees:** "A harness the binary does not know": which binary is meant is not said. There is no way back, and the button does not name Aider.
- **Why it is wrong:** Usability rule: speak the person's language and offer a way out; README.adoc:337 a button is labelled with what it does and its object.
- **Picture:** `onb-harness-unknown__1440__en__light.png`
- **Proposed change:** Say "plan-marshall does not know Aider", add Back, name Aider on the button.
- **Old id:** none

### WR2-194 · consent for models and advice

- **Dimension:** correctness · **Severity:** minor
- **Where:** consent for models and advice · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `onb-catalogue-consent`
- **What a person sees:** The question also asks to have a model advise, and "No, without advice" stands beside the filled act. But the frame has one block only, with "Tokens: none", and the filled act says "List the models": that it includes the advice, and that this uses tokens, is not said.
- **Why it is wrong:** onboarding.adoc:389-420 two consents, each with its own tokens, and the act "List the models and ask the steward". Not served: state catalogue.consent has only kind `probe_harness_models`, runs and tokens "none"; nothing on model_advice. Served is the link `no_advice`, from which the act's words follow.
- **Picture:** `onb-catalogue-consent__1440__en__light.png`
- **Proposed change:** Show both consents with their own tokens, and "no, without advice" for the second.
- **Old id:** none

### WR2-195 · listing of the models and the steward's advice

- **Dimension:** completeness · **Severity:** minor
- **Where:** listing of the models and the steward's advice · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `onb-catalogue-models`, `onb-catalogue-advise`
- **What a person sees:** While models are listed the page says "Choose the models plans may use", and nothing can be chosen. While the steward works neither the elapsed time nor "Continue without the advice" is there.
- **Why it is wrong:** onboarding.adoc:424-440.
- **Picture:** `onb-catalogue-advise__1440__en__light.png`
- **Proposed change:** Give both states their own heading, a line per harness, the time, and the way on without the advice.
- **Old id:** none

### WR2-196 · choice of the models

- **Dimension:** consistency · **Severity:** minor
- **Where:** choice of the models · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `onb-catalogue-select`
- **What a person sees:** The groups are called "Claude" and "Opencode", elsewhere "Claude Code" and "OpenCode". The default is not marked and Back is missing.
- **Why it is wrong:** Another view: onb-harness-choose; onboarding.adoc #catalogue-select.
- **Picture:** `onb-catalogue-select__1440__en__light.png`
- **Proposed change:** Use the names of the harness list, mark the default and add Back.
- **Old id:** none

### WR2-197 · overview of the roles

- **Dimension:** correctness · **Severity:** minor
- **Where:** overview of the roles · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `onb-roles-review`
- **What a person sees:** "The default assignment is applied to all 4 roles." while one role is open and one departs from the default. Accept and Reject on qgate change nothing one can see, because the served proposal equals the value.
- **Why it is wrong:** Served facts of the same page; onboarding-steps-4-7.adoc:45.
- **Picture:** `onb-roles-review__1440__en__light.png`
- **Proposed change:** Count what is applied, open and changed.
- **Old id:** none

### WR2-198 · consent to ask the steward

- **Dimension:** completeness · **Severity:** minor
- **Where:** consent to ask the steward · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `onb-roles-consent`
- **What a person sees:** Neither harness nor model is named though both are served, and the question is asked twice.
- **Why it is wrong:** consents.adoc:27 "a consent that calls a model names the role, the harness, and the model"; onboarding.adoc:132.
- **Picture:** `onb-roles-consent__1440__en__light.png`
- **Proposed change:** Add "steward on Claude Code · <model>" to the line "runs".
- **Old id:** none

### WR2-199 · proposal of the steward

- **Dimension:** completeness · **Severity:** minor · **lowered on the second look: the decision follows on the next page**
- **Where:** proposal of the steward · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `onb-roles-propose`
- **What a person sees:** "The steward proposes 2 departures", then a ring as if work were still running, and one button "Submitted"/"Übermittelt". The two served proposals and their reasons are not shown here. The decision follows on the next page, in the list of roles.
- **Why it is wrong:** onboarding-steps-4-7.adoc:45: each departure with its reason, Accept and Reject. The person presses a button whose word says that it is already done, without knowing what follows.
- **Picture:** `onb-roles-propose__1440__en__light.png`
- **Proposed change:** List the departures with reason, Accept and Reject.
- **Old id:** none

### WR2-200 · German words of the onboarding and the settings

- **Dimension:** consistency · **Severity:** minor
- **Where:** German words of the onboarding and the settings · **Width:** all · **Language:** de · **Theme:** both
- **Rows:** `onb-harness-none`, `onb-harness-confirm`, `onb-harness-unknown`, `onb-harness-add`, `onb-catalogue-consent`, `onb-catalogue-advise`, `onb-roles-review`, `onb-roles-consent`, `onb-store-choose`, `onb-store-consent`, `onb-providers-consent`, `onb-github-consent`, `onb-sonar-consent`, `onb-sonar-key`, `onb-providers-credentials`, `onb-providers-verify-consent`, `onb-providers-verify`, `onb-providers-failed`, `onb-defaults-review`, `onb-settings-choose`, `onb-harness-reconfigure-consent`, `onb-roles-reconfigure`, `onb-defaults-reconfigure`, `set-settings-choose`, `set-settings-reduced-aspects`, `settings-setup`, `onb-settings-store-credential`, `onb-settings-verify-providers`, `onb-settings-conflict`, `onb-settings-withdraw`, `onb-settings-documents-mode`, `onb-settings-plan-defaults`, `onb-settings-cleanup-durations`, `onb-settings-record`, `set-language-reconfigure`, `set-harness-reconfigure-consent`, `set-harness-reconfigure`, `set-catalogue-reconfigure`, `set-roles-reconfigure`, `set-roles-speech`, `set-roles-speech-consent`, `set-roles-speech-check`, `set-roles-speech-write`, `set-store-reconfigure`, `set-settings-store-credential`, `set-settings-verify-providers`, `set-providers-verified`, `set-providers-reconfigure`, `set-defaults-reconfigure`, `settings-failed`, `settings-machine`
- **What a person sees:** "steward" and "Steward"; "Eintragen" and "einschreiben"; "Anbieter" and "Provider"; "einen Token" and "ein Token"; acts in two forms ("Prüfe die Provider", "Ändere" beside "Ändern", "Speichern", "2 Provider verwenden"); "Merge" and "Zusammenführen".
- **Why it is wrong:** components.adoc:372 and README.adoc:337 ask for the du imperative on acts, texts-and-languages.adoc:91 and 97 for the infinitive on a standard button. The screens mix both, and one thing has two words.
- **Picture:** `onb-roles-reconfigure__390__de__dark.png`
- **Proposed change:** Decide which of the two rules holds, correct the other page, then one pass over the German words with one word per term.
- **Old id:** VA-45

### WR2-201 · greyed harness rows

- **Dimension:** bugs · **Severity:** minor
- **Where:** greyed harness rows · **Width:** all · **Language:** both · **Theme:** light
- **Rows:** `onb-harness-choose`, `onb-harness-not-logged-in`, `onb-harness-all-failed`
- **What a person sees:** The grey 12 px text that holds the reason has a contrast of 2.76:1.
- **Why it is wrong:** WCAG 1.4.3; the measurement axe color-contrast on these rows. The text is the only explanation of the row.
- **Picture:** `onb-harness-not-logged-in__1440__en__light.png`
- **Proposed change:** Keep the reason in the normal secondary text colour; grey only the box and the name.
- **Old id:** none

### WR2-202 · consent for a dictation method

- **Dimension:** consistency · **Severity:** minor
- **Where:** consent for a dictation method · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `onb-roles-speech-consent`
- **What a person sees:** Where the audio goes is labelled "Runs"/"Führt aus". The text says "these methods" though there is one, and "nicht mehr fragen" where other consents say "nicht wieder fragen".
- **Why it is wrong:** consents.adoc:186 and onboarding-texts.adoc:168-170 "Sends"/"Sendet".
- **Picture:** `onb-roles-speech-consent__1440__en__light.png`
- **Proposed change:** Use the label "Sends", the singular and one wording for the remembered answer.
- **Old id:** none

### WR2-203 · choice of the credential store

- **Dimension:** completeness · **Severity:** minor
- **Where:** choice of the credential store · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `onb-store-choose`
- **What a person sees:** Twice per store: "Protects a secret against: not reported for this store" and "Does not protect against: not reported…". The person has to choose without the difference. That a later change moves the tokens is not said.
- **Why it is wrong:** onboarding-steps-4-7.adoc:125, 139: the known general lines, for example "Readable by every program you run (mode 0600)".
- **Picture:** `onb-store-choose__1440__en__light.png`
- **Proposed change:** Show the general lines where the runtime reports nothing, and add the sentence on a later change.
- **Old id:** none

### WR2-204 · choice of the providers

- **Dimension:** completeness · **Severity:** minor
- **Where:** choice of the providers · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `onb-providers-select`
- **What a person sees:** SonarCloud reads "available" only, though the runtime serves that its token is missing. The variant (native or gh) and the sentence on the projects are missing.
- **Why it is wrong:** onboarding-steps-4-7.adoc:226-240 "✗ token missing", the variants, "These are the defaults for every project…".
- **Picture:** `onb-providers-select__1440__en__light.png`
- **Proposed change:** Show "token missing", the variant and the sentence.
- **Old id:** none

### WR2-205 · consents for one provider

- **Dimension:** consistency · **Severity:** minor
- **Where:** consents for one provider · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `onb-github-consent`, `onb-sonar-consent`
- **What a person sees:** The act reads "Check the providers" under "Check the GitHub CLI?" and under "Enter the SonarCloud token?". The latter has one line only, "Tokens: none".
- **Why it is wrong:** README.adoc:337 "A button is labelled with what it does".
- **Picture:** `onb-sonar-consent__1440__en__light.png`
- **Proposed change:** Name the act after the question: "Check the GitHub CLI", "Enter the token".
- **Old id:** none

### WR2-206 · provider check failed

- **Dimension:** ux · **Severity:** minor
- **Where:** provider check failed · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `onb-providers-failed`
- **What a person sees:** After a refused token the filled act is "Continue without"/"Ohne fortfahren"; "Enter the token again" is outlined and stands apart.
- **Why it is wrong:** onboarding-steps-4-7.adoc #providers-verify: the fix comes first.
- **Picture:** `onb-providers-failed__1440__en__light.png`
- **Proposed change:** Fill "Enter the token again"; leave going on without as the quiet act.
- **Old id:** none

### WR2-207 · a change from the settings, step bar and page head

- **Dimension:** correctness · **Severity:** minor
- **Where:** a change from the settings, step bar and page head · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `onb-language-reconfigure`, `onb-harness-reconfigure-consent`, `onb-harness-reconfigure`, `onb-catalogue-reconfigure`, `onb-roles-reconfigure`, `onb-store-reconfigure`, `onb-providers-reconfigure`, `onb-defaults-reconfigure`, `change-language`, `change-harness`, `change-catalogue`, `change-roles`, `change-defaults`
- **What a person sees:** Change on one aspect opens "Set up this machine for plan-marshall" with all seven steps and "Done". It looks as if the whole setup started again.
- **Why it is wrong:** machine-settings.adoc:68 "the step bar showing only that aspect".
- **Picture:** `onb-language-reconfigure__1440__en__light.png`
- **Proposed change:** Show only the aspect in the bar and "Settings" in the head.
- **Old id:** none

### WR2-208 · end of the provider check

- **Dimension:** completeness · **Severity:** minor
- **Where:** end of the provider check · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `onb-providers-verified`
- **What a person sees:** "The provider check is done" and one act. Which provider was checked, whether it passed, and the plan that goes on are not there.
- **Why it is wrong:** machine-settings.adoc:241 "1 plan that waited for it goes on: fix-relay". The plan is served.
- **Picture:** `onb-providers-verified__1440__en__light.png`
- **Proposed change:** Show the result per provider and the line about the plan.
- **Old id:** none

### WR2-209 · later run of the harnesses, consent

- **Dimension:** completeness · **Severity:** minor
- **Where:** later run of the harnesses, consent · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `onb-harness-reconfigure-consent`
- **What a person sees:** Question, answers and act, but no line on what is looked for, where, what never happens and the tokens. The first run's same consent has them.
- **Why it is wrong:** consents.adoc:24-27; another view: onb-harness-consent. The mock serves only the kind here; the texts of a known kind belong to the client's catalogue.
- **Picture:** `onb-harness-reconfigure-consent__1440__en__light.png`
- **Proposed change:** Fill the lines from the kind.
- **Old id:** none

### WR2-210 · Settings, Setup, last aspect

- **Dimension:** consistency · **Severity:** minor
- **Where:** Settings, Setup, last aspect · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `onb-settings-choose`, `set-settings-choose`, `settings-setup`, `onb-settings-store-credential`, `onb-settings-verify-providers`, `onb-settings-conflict`, `onb-settings-withdraw`, `onb-settings-documents-mode`, `onb-settings-plan-defaults`, `onb-settings-cleanup-durations`, `onb-settings-record`, `set-language-reconfigure`, `set-harness-reconfigure-consent`, `set-harness-reconfigure`, `set-catalogue-reconfigure`, `set-roles-reconfigure`, `set-roles-speech`, `set-roles-speech-consent`, `set-roles-speech-check`, `set-roles-speech-write`, `set-store-reconfigure`, `set-settings-store-credential`, `set-settings-verify-providers`, `set-providers-verified`, `set-providers-reconfigure`, `set-defaults-reconfigure`, `settings-machine`
- **What a person sees:** The row is called "Defaults", in German too. The onboarding, the step bar and the design call it "Plans"/"Pläne". Another grey "default" stands two rows above, for the harness.
- **Why it is wrong:** machine-settings.adoc:31 "⑦ Plans"; another view: change-defaults underlines "Plans".
- **Picture:** `settings-setup__1440__en__light.png`
- **Proposed change:** Call it "Plans"/"Pläne".
- **Old id:** none

### WR2-211 · Settings, Setup, documents

- **Dimension:** correctness · **Severity:** minor
- **Where:** Settings, Setup, documents · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `onb-settings-choose`, `set-settings-choose`, `set-settings-reduced-aspects`, `settings-setup`, `onb-settings-store-credential`, `onb-settings-verify-providers`, `onb-settings-conflict`, `onb-settings-withdraw`, `onb-settings-documents-mode`, `onb-settings-plan-defaults`, `onb-settings-cleanup-durations`, `onb-settings-record`, `set-language-reconfigure`, `set-harness-reconfigure-consent`, `set-harness-reconfigure`, `set-catalogue-reconfigure`, `set-roles-reconfigure`, `set-roles-speech`, `set-roles-speech-consent`, `set-roles-speech-check`, `set-roles-speech-write`, `set-store-reconfigure`, `set-settings-store-credential`, `set-settings-verify-providers`, `set-providers-verified`, `set-providers-reconfigure`, `set-defaults-reconfigure`, `settings-machine`
- **What a person sees:** "Move is not offered on the network: it deletes your files." stands on a browser of the machine itself, where Move can be chosen. What Copy, Move and Ask mean is not said.
- **Why it is wrong:** machine-settings.adoc #documents: "On a device of the network _Move_ is disabled with its reason", and one line of meaning per choice.
- **Picture:** `settings-setup__1440__en__light.png`
- **Proposed change:** Show the sentence only where Move is disabled; add the three meanings.
- **Old id:** none

### WR2-212 · Settings, Setup, Roles

- **Dimension:** completeness · **Severity:** minor
- **Where:** Settings, Setup, Roles · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `onb-settings-choose`, `set-settings-choose`, `settings-setup`, `onb-settings-store-credential`, `onb-settings-verify-providers`, `onb-settings-conflict`, `onb-settings-withdraw`, `onb-settings-documents-mode`, `onb-settings-plan-defaults`, `onb-settings-cleanup-durations`, `onb-settings-record`, `set-language-reconfigure`, `set-harness-reconfigure-consent`, `set-harness-reconfigure`, `set-catalogue-reconfigure`, `set-roles-reconfigure`, `set-roles-speech`, `set-roles-speech-consent`, `set-roles-speech-check`, `set-roles-speech-write`, `set-store-reconfigure`, `set-settings-store-credential`, `set-settings-verify-providers`, `set-providers-verified`, `set-providers-reconfigure`, `set-defaults-reconfigure`, `settings-machine`
- **What a person sees:** The row has only Change. "Ask the steward…" is missing.
- **Why it is wrong:** machine-settings.adoc:28 and 71: "_Ask the steward…_ is the later run of the roles opened directly at the steward's consent", after the automatic run the first place to ask a model.
- **Picture:** `settings-setup__1440__en__light.png`
- **Proposed change:** Add the act beside Change.
- **Old id:** none

### WR2-213 · Settings, values of the aspects

- **Dimension:** ambiguity · **Severity:** minor
- **Where:** Settings, values of the aspects · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `onb-settings-choose`, `set-settings-choose`, `set-settings-reduced-aspects`, `settings-setup`, `settings-credentials`, `onb-settings-store-credential`, `onb-settings-verify-providers`, `onb-settings-conflict`, `onb-settings-withdraw`, `onb-settings-documents-mode`, `onb-settings-plan-defaults`, `onb-settings-cleanup-durations`, `onb-settings-record`, `set-language-reconfigure`, `set-harness-reconfigure-consent`, `set-harness-reconfigure`, `set-catalogue-reconfigure`, `set-roles-reconfigure`, `set-roles-speech`, `set-roles-speech-consent`, `set-roles-speech-check`, `set-roles-speech-write`, `set-store-reconfigure`, `set-settings-store-credential`, `set-settings-verify-providers`, `set-providers-verified`, `set-providers-reconfigure`, `set-defaults-reconfigure`, `settings-machine`
- **What a person sees:** Every value begins with "From the runtime:"/"Von der Runtime:". What the runtime is and what else a value could come from is not explained.
- **Why it is wrong:** machine-settings.adoc:24-33 shows the value alone.
- **Picture:** `settings-setup__1440__en__light.png`
- **Proposed change:** Leave the words out.
- **Old id:** none

### WR2-214 · Settings, Credentials, token that expires soon

- **Dimension:** completeness · **Severity:** minor
- **Where:** Settings, Credentials, token that expires soon · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `settings-credentials`
- **What a person sees:** "token expires in 9 days" stands in the same grey text as "no expiry known".
- **Why it is wrong:** machine-settings.adoc:43 "⚠ expires in 9 days" and :222 "expires within 14 days is marked `⚠`".
- **Picture:** `settings-credentials__1440__en__light.png`
- **Proposed change:** Add the mark and its colour.
- **Old id:** none

### WR2-215 · Settings, act of a row

- **Dimension:** consistency · **Severity:** minor
- **Where:** Settings, act of a row · **Width:** 768, 390 · **Language:** both · **Theme:** both
- **Rows:** `set-settings-choose`, `set-settings-reduced-aspects`, `settings-setup`, `settings-credentials`, `settings-consents`, `set-language-reconfigure`, `set-harness-reconfigure-consent`, `set-harness-reconfigure`, `set-catalogue-reconfigure`, `set-roles-reconfigure`, `set-roles-speech`, `set-roles-speech-consent`, `set-roles-speech-check`, `set-roles-speech-write`, `set-store-reconfigure`, `set-settings-store-credential`, `set-settings-verify-providers`, `set-providers-verified`, `set-providers-reconfigure`, `set-defaults-reconfigure`, `settings-machine`
- **What a person sees:** The act stands left below its row in Setup, right in Credentials, and within one list at both places: Consents at 768 en has the first "Withdraw" at the right, the second at the left below. At 390 de the two tokens differ too.
- **Why it is wrong:** Another view of the same page: at 1440 all acts stand at the right edge.
- **Picture:** `settings-consents__768__en__light.png`
- **Proposed change:** One place per width for the act of a row, whatever the length of the text.
- **Old id:** VA-23

### WR2-216 · Settings, Retention

- **Dimension:** completeness · **Severity:** minor
- **Where:** Settings, Retention · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `settings-retention`, `retention-invalid`, `retention-saved`
- **What a person sees:** "Keep finished work for 30 days" and the reminder. Epics, logs, reports and projects no longer enrolled have no figure, and nothing says that the 30 days are only for plans.
- **Why it is wrong:** machine-settings.adoc #cleanup: five kinds and the reminder. The same section says further down that the page writes only the plans' figure and the reminder, so the design contradicts itself. The runtime serves the whole record.
- **Picture:** `settings-retention__1440__en__light.png`
- **Proposed change:** Show the five kinds, or name the field "Archived plans" and correct the design.
- **Old id:** none

### WR2-217 · Settings, Consents, Withdraw

- **Dimension:** ux · **Severity:** minor
- **Where:** Settings, Consents, Withdraw · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `consent-withdrawn`
- **What a person sees:** One click withdraws at once. The message "Withdrawn: you will be asked again next time." stands above the heading and does not say which consent it was.
- **Why it is wrong:** machine-settings.adoc #consents: _Withdraw_ asks in place with _Keep it_ or _Withdraw_, and "the line is replaced by" the message.
- **Picture:** `consent-withdrawn__1440__en__light.png`
- **Proposed change:** Ask in place, and put the message in the place of the line.
- **Old id:** none

### WR2-218 · dialog for a new token

- **Dimension:** correctness · **Severity:** minor
- **Where:** dialog for a new token · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `token-rotate`, `token-replace`
- **What a person sees:** Under the working field stands "On the network listener the token is entered in a terminal of the machine: pm-operator credentials rotate github". For Replace it names "rotate" too.
- **Why it is wrong:** machine-settings.adoc:242 "On the LAN listener the input is replaced by the command": one or the other. For Replace the command is `credentials set`.
- **Picture:** `token-rotate__1440__en__light.png`
- **Proposed change:** Show the sentence only on the network, without the field, with the command that fits the act.
- **Old id:** none

### WR2-219 · dialog for a new token, words

- **Dimension:** consistency · **Severity:** minor
- **Where:** dialog for a new token, words · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `token-rotate`, `token-replace`
- **What a person sees:** The kind stands twice ("Fine-grained", "now Fine-grained"). In Replace the choice of the kind has no arrow and looks like a text field; it says "user token" also in German, beside "Benutzer-Token". "Replace the token SonarCloud". Where the token is kept is not said.
- **Why it is wrong:** machine-settings.adoc:226-237 "now fine-grained, expires in 9 days" once and "Stored in the macOS Keychain".
- **Picture:** `token-replace__390__de__dark.png`
- **Proposed change:** Say the kind once, give the choice its arrow and translated words, and add where the token is kept.
- **Old id:** none

### WR2-220 · Change in the settings, scenario running-work

- **Dimension:** correctness · **Severity:** minor
- **Where:** Change in the settings, scenario running-work · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `change-language`, `change-harness`, `change-catalogue`, `change-roles`, `change-defaults`
- **What a person sees:** Every Change ends at "This screen is not available in the web app. This step is answered in the terminal of this machine." The same steps have their screen in the web app.
- **Why it is wrong:** Another view: onb-language-reconfigure and the other later runs. onboarding.adoc:50 keeps this message for states without a web screen. The cause in the picture is the mock, which has no settings states in this scenario; the sentence is false all the same.
- **Picture:** `change-language__1440__en__light.png`
- **Proposed change:** When the step cannot be opened, say that and offer to try again; keep the terminal sentence for steps that belong there.
- **Old id:** none

### WR2-221 · later run of Models and of Providers with an empty proposal

- **Dimension:** ambiguity · **Severity:** minor
- **Where:** later run of Models and of Providers with an empty proposal · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `onb-catalogue-reconfigure`, `onb-providers-reconfigure`
- **What a person sees:** The page promises "the recorded values as the proposal" and shows none. Models: "Allow 0 models", grey, without a reason. Providers: a filled "Use 0 providers"; whether a click takes GitHub away cannot be told.
- **Why it is wrong:** machine-settings.adoc:68. The empty list is the mock's limit: state catalogue.reconfigure serves allow "", providers.reconfigure use "" and without "". That an act is offered on nothing, one of them filled, is the client's.
- **Picture:** `onb-providers-reconfigure__1440__en__light.png`
- **Proposed change:** With no list say that the recorded values could not be read, and offer only the way back.
- **Old id:** none

### WR2-222 · /reports, reports of an ended plan

- **Dimension:** ambiguity · **Severity:** minor
- **Where:** /reports, reports of an ended plan · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `reports`, `reports-unread`, `reports-all-read`, `report-0142`, `report-0139`, `report-0120`, `report-raw`, `report-row-menu`, `report-text`, `reports-filtered`
- **What a person sees:** The bold line says only "ended: merged (#214)" or "ended: no change". Which plan ended stands two lines lower, small, as the last part of the path. The top bar says "Reports / ended: no change" and names no plan at all.
- **Why it is wrong:** reports.adoc:32 "the row's own cell names the plan". The other subjects start with the plan ("relay-docs waits: …").
- **Picture:** `report-0139__1440__en__light.png`
- **Proposed change:** Begin the subject with the plan: "docs-typo ended: no change", also in the trail.
- **Old id:** none

### WR2-223 · /reports on the phone; the list beside an opened report

- **Dimension:** ux · **Severity:** minor
- **Where:** /reports on the phone; the list beside an opened report · **Width:** 390, 1024, 1440 beside a report · **Language:** both · **Theme:** both
- **Rows:** `reports`, `reports-unread`, `reports-all-read`, `report-0142`, `report-0120`, `report-raw`, `report-row-menu`, `report-text`, `reports-filtered`
- **What a person sees:** The path breaks after each part with wide gaps between the lines ("pm-mcp-clients ›", "relay-hardening ›", "fix-relay"). At 1024 in German "⋯" stands alone on a line with a loose upright rule, so one report is about 260 px high. State and time break apart as well.
- **Why it is wrong:** view-layouts.adoc:16-28 draws a report as few short lines with "[Show the details] [⋯ Report actions]" on one line. Old finding VA-22 asked for the path as one line of text.
- **Picture:** `report-0142__1024__de__light.png`
- **Proposed change:** Let the path wrap like normal text, and keep state, time and "⋯" on one line.
- **Old id:** VA-22

### WR2-224 · completion report, Tokens, "Show raw components"

- **Dimension:** bugs · **Severity:** minor · **lowered on the second look: only a part that is missing reads NaN; a part that is served is written right**
- **Where:** completion report, Tokens, "Show raw components" · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `report-raw`
- **What a person sees:** Under "execute" stands "input NaN M · cache read NaN M · cache write NaN M · output NaN M · reasoning NaN M", in German "Eingabe NaN Mio. · …". The mock serves no parts there; a part that is served is written right, and only a missing one reads "NaN".
- **Why it is wrong:** completion-report.adoc:62-97 promises the raw components of a phase. For "execute" the mock answers with an empty set of parts; the page should say that nothing was recorded, and "NaN" is no figure. The other phases show nothing and do not say so either.
- **Picture:** `report-raw__1440__en__light.png`
- **Proposed change:** Leave a missing part out, and say "parts not recorded" where a phase has none.
- **Old id:** none

### WR2-225 · completion report, German words

- **Dimension:** completeness · **Severity:** minor
- **Where:** completion report, German words · **Width:** all · **Language:** de · **Theme:** both
- **Rows:** `report-0142`, `report-raw`, `completion-landed`, `completion-failed`
- **What a person sees:** Between German labels stand English codes: "Pick transport (delegated)", "2 tasks", "retryable 1 · stall 1", "returned with findings 1", "their worker was terminated". "(delegated)" is a raw code in English too.
- **Why it is wrong:** completion-report.adoc:165-166 has "left to the plan" / "dem Plan überlassen" for delegated. The rest is text the runtime serves in English; a German reader cannot use the reasons of the waste.
- **Picture:** `report-0142__1024__de__light.png`
- **Proposed change:** Translate the known codes from the catalogue; ask for codes instead of finished words for the waste.
- **Old id:** none

### WR2-226 · /reports, "Show the details" of "Q-009 was answered on the iPad"

- **Dimension:** ambiguity · **Severity:** minor
- **Where:** /reports, "Show the details" of "Q-009 was answered on the iPad" · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `report-0146`
- **What a person sees:** The report leads to the plain list "Decisions" with three other questions. Q-009 is not there, and no line says where it is or how it was answered.
- **Why it is wrong:** reports.adoc:195 "opening it reads the report and shows that view"; :198-199 want a line or a disabled detail when the subject has ended. completion-report.adoc:55 "opening one shows it as recorded".
- **Picture:** `report-0146__1440__en__light.png`
- **Proposed change:** Open the answered decision as recorded, or say in one line that Q-009 was answered and by whom.
- **Old id:** none

### WR2-227 · completion report of a plan without deliverables

- **Dimension:** correctness · **Severity:** minor
- **Where:** completion report of a plan without deliverables · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `report-0139`, `completion-nothing`
- **What a person sees:** A plan that has ended says "no deliverables yet" / "noch keine Liefergegenstände", as if some could still come.
- **Why it is wrong:** completion-report.adoc:52 and :148 "no deliverables yet: it ended in {phase}". The mock does not serve the phase; without it the "yet" is wrong.
- **Picture:** `report-0139__1440__en__light.png`
- **Proposed change:** Add the phase; without one say "no deliverables".
- **Old id:** none

### WR2-228 · completion report, "Ran" and Tokens

- **Dimension:** completeness · **Severity:** minor
- **Where:** completion report, "Ran" and Tokens · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `report-0142`, `report-0139`, `completion-landed`, `completion-aborted`, `completion-failed`, `report-raw`
- **What a person sees:** "Ran" shows only the duration ("2 h 30 min"). From when to when, and that the plan was paused for 10 minutes by you, is missing. The count of workers and models is missing under Tokens.
- **Why it is wrong:** completion-report.adoc:51 "from its start to its end, and how long it was paused by the operator" and :58 "the workers, the models". The mock serves the start, the end, the pause of 600 seconds and both counts.
- **Picture:** `completion-failed__1440__en__light.png`
- **Proposed change:** Write "2 h 30 min, 14 Oct 15:00 to 17:30 · paused 10 min by you" and add workers and models.
- **Old id:** none

### WR2-229 · completion report of a failed plan

- **Dimension:** correctness · **Severity:** minor
- **Where:** completion report of a failed plan · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `completion-failed`
- **What a person sees:** The state in the head is a red dot with the word "ended" / "beendet"; that it failed is said by colour only. In Deliverables the failed one has the same empty circle as "not started" in relay-aborted.
- **Why it is wrong:** WCAG 1.4.1 Use of Color. completion-report.adoc:50 "the outcome in words"; :52 keeps "○" for not done. The mock serves the outcome "failed".
- **Picture:** `completion-failed__1440__en__light.png`
- **Proposed change:** Say "failed" in the head and give a failed deliverable its own mark.
- **Old id:** none

### WR2-230 · /system/cleanup in German

- **Dimension:** consistency · **Severity:** minor
- **Where:** /system/cleanup in German · **Width:** all · **Language:** de · **Theme:** both
- **Rows:** `cleanup-preview`, `cleanup-kept-items`, `cleanup-items-25`, `cleanup-delete-confirm`, `report-0145`, `cleanup-idle`, `cleanup-kept`, `cleanup-none-checked`, `cleanup-deleting`, `cleanup-postponed`, `cleanup-ignored`, `cleanup-item-open`, `cleanup-release-all`
- **What a person sees:** English parts in German sentences: "fällig seit today 03:00", "Die nächste Prüfung ist tomorrow 03:00.", "merged (#214)", "no change", "logs of relay-docs", "plan kept until 24 Oct", "3 read reports", group "unenrolled", "the console". Sizes use a point ("1.3 GB") while tokens on /system use a comma. An unenrolled project is "ausgetragenes Projekt" here and "nicht mehr registriertes Projekt" on /system.
- **Why it is wrong:** cleanup-texts.adoc has the German text for these: "Protokolle von {plan}", "Plan bleibt bis {date}", "gelesene Berichte", "nicht mehr registriertes Projekt".
- **Picture:** `cleanup-idle__390__de__dark.png`
- **Proposed change:** Take the texts of the catalogue; format dates and sizes for the language.
- **Old id:** none

### WR2-231 · heads of /system/cleanup and /system

- **Dimension:** consistency · **Severity:** minor
- **Where:** heads of /system/cleanup and /system · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `cleanup-preview`, `cleanup-kept-items`, `cleanup-items-25`, `cleanup-delete-confirm`, `report-0145`, `cleanup-idle`, `cleanup-kept`, `system-running`, `system-draining`, `system`, `cleanup-none-checked`, `cleanup-deleting`, `cleanup-postponed`, `cleanup-ignored`, `cleanup-item-open`, `cleanup-release-all`
- **What a person sees:** The lines of the head touch each other: "System", "Cleanup" and "due since …" have no space between them, on the phone "System" sits right under the bar. When idle, the whole sentence "Nothing is due. …" is set as a heading and its two lines touch on the phone.
- **Why it is wrong:** Reports, Projects and Settings leave about 24 px above the title and 16 px below it.
- **Picture:** `cleanup-idle__390__de__dark.png`
- **Proposed change:** Use the page head of the other pages; set the sentence as text.
- **Old id:** VA-33

### WR2-232 · /system/cleanup, the acts

- **Dimension:** consistency · **Severity:** minor
- **Where:** /system/cleanup, the acts · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `cleanup-preview`, `cleanup-kept-items`, `cleanup-items-25`, `cleanup-delete-confirm`, `report-0145`, `cleanup-postponed`, `cleanup-ignored`, `cleanup-item-open`
- **What a person sees:** "Delete 3 plans" is the filled violet button, the strongest thing on the page, and has no "…" although a confirmation follows.
- **Why it is wrong:** view-layouts.adoc:72-97: Delete… only in the overflow menu, in danger text. interaction-affordances.adoc:127: destructive acts "are never primary".
- **Picture:** `cleanup-preview__1440__en__light.png`
- **Proposed change:** "Ask me again in 3 days" and "Ignore" visible, "Delete …" in the menu.
- **Old id:** none

### WR2-233 · /system/cleanup, rows of a job

- **Dimension:** completeness · **Severity:** minor
- **Where:** /system/cleanup, rows of a job · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `cleanup-preview`, `cleanup-kept-items`, `cleanup-items-25`, `report-0145`, `cleanup-none-checked`, `cleanup-postponed`, `cleanup-ignored`
- **What a person sees:** A plan's row does not say how many logs go with it. The mark of the kind stands beside the size, not beside the name, and logs, reports and projects have none. "Open" is offered also for logs, read reports and the unenrolled project.
- **Why it is wrong:** cleanup.adoc:132-141: a plan "with its logs counted `6 logs`"; Open only for a plan or an epic. The mock serves the count of logs.
- **Picture:** `cleanup-kept-items__1440__en__light.png`
- **Proposed change:** Mark before the name for every kind, "6 logs" in the row, Open for plans and epics only.
- **Old id:** none

### WR2-234 · /system/cleanup

- **Dimension:** completeness · **Severity:** minor
- **Where:** /system/cleanup · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `cleanup-idle`, `cleanup-kept-items`, `cleanup-kept`, `cleanup-deleting`
- **What a person sees:** With no job open the page is a single sentence. How long things are kept, and what the daily check removes by itself, appear on no picture of the page.
- **Why it is wrong:** cleanup.adoc (No job open): "with the durations, the kept list, and the residue figures below". The scenario of cleanup-residues serves figures for them.
- **Picture:** `cleanup-idle__1440__en__light.png`
- **Proposed change:** Show the durations with Change and the list "Removed by itself" under the sentence.
- **Old id:** none

### WR2-235 · /system/cleanup, the kept list

- **Dimension:** completeness · **Severity:** minor
- **Where:** /system/cleanup, the kept list · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `cleanup-kept`
- **What a person sees:** The rows do not name the project, a kept plan or epic cannot be opened, and the kind is a small mark for some rows and a word for others ("3 read reports Read reports"). "Release 0 selected" is grey and sticks to "Release all".
- **Why it is wrong:** cleanup.adoc kept list: "`▸ pm-mcp-core › token-usage left out of a delete 13 Oct · the console`", and "A plan or an epic opens read-only as in the job".
- **Picture:** `cleanup-kept__1440__en__light.png`
- **Proposed change:** Row as in the design; show "Release selected" only when something is selected.
- **Old id:** none

### WR2-236 · /system, the cards at 768

- **Dimension:** bugs · **Severity:** minor · **lowered on the second look: every word can be read after scrolling**
- **Where:** /system, the cards at 768 · **Width:** 768 · **Language:** both · **Theme:** both
- **Rows:** `system-running`, `system-draining`, `system-draining-signal`, `system-restarting`, `system`, `system-stop`, `system-upgrade`, `system-restart`, `system-stopping`
- **What a person sees:** Two cards of about 230 px stand side by side. "wartet auf dich", "3 projects with running work", "Versionshinweise" and "127.0.0.1:20410" run over the edge of their card, and the page is wider than the window (835 to 847 px). Every word can still be read after scrolling sideways.
- **Why it is wrong:** WCAG 1.4.10 Reflow; view-layouts.adoc:41-69 has cards of the same width whose content fits.
- **Picture:** `system-draining__768__en__dark.png`
- **Proposed change:** One column of cards below about 900 px.
- **Old id:** none

### WR2-237 · /system, cards of the runtime, store and cleanup

- **Dimension:** completeness · **Severity:** minor
- **Where:** /system, cards of the runtime, store and cleanup · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `system-running`, `system-draining`, `system-draining-signal`, `system`, `system-stopping`
- **What a person sees:** It reads "measured not available" / "gemessen nicht verfügbar". Since when the runtime runs is missing. The cleanup line has neither the number of items kept for good nor the last sweep.
- **Why it is wrong:** system.adoc:62-66 "Running since", with uptime; :116 kept count and last sweep. The mock serves "today 08:14", the uptime and the time of the measurement "13:40".
- **Picture:** `system-running__1440__en__light.png`
- **Proposed change:** Show "running since 08:14 · 6 h 12 min" and "measured 13:40", and the second cleanup line.
- **Old id:** none

### WR2-238 · /system, the line while the runtime stops

- **Dimension:** completeness · **Severity:** minor
- **Where:** /system, the line while the runtime stops · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `system-draining`, `system-stop-now`, `system-stopping`
- **What a person sees:** What is left is told twice in one line and since when and by whom is missing. In German the items stay English: "execute task of fix-relay". The act is called "Withdraw the stop".
- **Why it is wrong:** system.adoc:228-251 "since 14:02 · by the console [Stop now] [Keep it running]". The mock serves time and origin.
- **Picture:** `system-draining__1440__en__light.png`
- **Proposed change:** One list of what is left, then "since 14:02 by the console"; name the act "Keep it running".
- **Old id:** VA-55

### WR2-239 · /system, choice in the head

- **Dimension:** ambiguity · **Severity:** minor
- **Where:** /system, choice in the head · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `system-running`, `system-draining`, `system-draining-signal`, `system-restarting`, `system`, `system-stop`, `system-upgrade`, `system-failed`, `system-loading`, `system-restart`, `system-stopping`
- **What a person sees:** The select reads "Per project: All" / "Pro Projekt: Alle". It is not clear whether it splits the figures by project or picks one.
- **Why it is wrong:** system.adoc:86-91 has a switch between all work and the same lines once per project.
- **Picture:** `system-running__1440__en__light.png`
- **Proposed change:** Two named choices: "Together" and "Per project".
- **Old id:** none

### WR2-240 · /system, card Jobs

- **Dimension:** correctness · **Severity:** minor
- **Where:** /system, card Jobs · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `system-running`, `system-draining`, `system-draining-signal`, `system-restarting`, `system`, `system-stopping`
- **What a person sees:** The count beside the title Jobs is 3. The card lists one build that runs and one that waits; 3 is the number of locks.
- **Why it is wrong:** system.adoc:99-102 counts jobs by kind and the locks on their own. A count beside a title counts what the title says (Workers 5: five rows).
- **Picture:** `system-running__1440__en__light.png`
- **Proposed change:** Count the jobs only; give the locks their own count.
- **Old id:** none

### WR2-241 · page while the runtime is stopped

- **Dimension:** ambiguity · **Severity:** minor
- **Where:** page while the runtime is stopped · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `system-stopped`
- **What a person sees:** "Reconnecting …" / "Verbinde erneut …" is a filled violet button, so a state looks like the act to press. Who stopped the runtime and when is not said. On the phone the command to start it breaks.
- **Why it is wrong:** system.adoc:253-257: who and when, the command with a copy button, "tries again every five seconds, quietly".
- **Picture:** `system-stopped__1440__en__light.png`
- **Proposed change:** A quiet line "Trying again every five seconds" and a line "Stopped 14:05 by the console".
- **Old id:** VA-54

### WR2-242 · /system, confirmation of Stop

- **Dimension:** completeness · **Severity:** minor
- **Where:** /system, confirmation of Stop · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `system-stop`, `system-restart`
- **What a person sees:** The dialog names "4 tasks · 3 projects" only. The page behind it shows 3 running plans, 1 running epic, 1 build and 5 workers, of which 3 are busy.
- **Why it is wrong:** system.adoc:204-227 "Running now: 3 plans · 1 epic · 4 tasks · 2 jobs (1 build, 1 test) · 5 workers, 3 busy". The mock serves all of them.
- **Picture:** `system-stop__1440__en__light.png`
- **Proposed change:** Use the full line; name the plans that would stop.
- **Old id:** none

### WR2-243 · /system, confirmation of Upgrade

- **Dimension:** ambiguity · **Severity:** minor
- **Where:** /system, confirmation of Upgrade · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `system-upgrade`
- **What a person sees:** Title and button are danger red although an upgrade deletes nothing. Under "Before upgrading" a tick stands before "3 workers are busy" and "1 build runs", so something that is in the way reads as a passed check. The release date, a link to the release notes and "Running now" are missing.
- **Why it is wrong:** system.adoc:281-301 (date, release notes, running now, the Afterwards line). interaction-affordances.adoc:127 keeps the danger colour for destructive acts.
- **Picture:** `system-upgrade__1440__en__light.png`
- **Proposed change:** Normal colours; "waits for 3 busy workers" with a clock instead of a tick.
- **Old id:** none

### WR2-244 · /system, confirmation of Stop now

- **Dimension:** ambiguity · **Severity:** minor
- **Where:** /system, confirmation of Stop now · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `system-stop-now`
- **What a person sees:** The dialog offers "Keep it running" and "Stop now". A person reads the first as "do not stop"; it only closes the dialog and the runtime still stops when the work is done. The act that withdraws the stop is on the page behind it, under another name.
- **Why it is wrong:** system.adoc:228-251: "*Keep it running* withdraws the stop".
- **Picture:** `system-stop-now__1024__en__light.png`
- **Proposed change:** Call the closing act "Back" here.
- **Old id:** none

### WR2-245 · /designer, pane Structure

- **Dimension:** completeness · **Severity:** minor
- **Where:** /designer, pane Structure · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `designer-ready`, `designer-blocks`, `designer-about`, `designer-new-recipe`, `designer-paste`, `designer-template`, `designer-outline`, `designer-upload`, `designer-blocks-empty`, `designer-remove-confirm`, `designer-unit-menu`, `designer-removed-done`
- **What a person sees:** After a unit is opened the pane that should draw it holds only "—", in Flow and in Outline. No word says that it needs Validate first.
- **Why it is wrong:** process-designer.adoc:108-111: the flow of the open unit is drawn, and the app asks for the structure itself. An empty place says why it is empty.
- **Picture:** `designer-outline__1440__en__light.png`
- **Proposed change:** Draw the opened unit at once; until then say "Validate to see the structure".
- **Old id:** DE-03

### WR2-246 · /designer, text that does not parse

- **Dimension:** correctness · **Severity:** minor
- **Where:** /designer, text that does not parse · **Width:** 768, 1024, 1440 · **Language:** both · **Theme:** both
- **Rows:** `designer-invalid`
- **What a person sees:** "The text does not parse from line 1: the structure shows its last parse." stands over a pane that shows only "—". The title Structure jumps below the note and the text moves 8 px to the right when the mark appears.
- **Why it is wrong:** process-designer.adoc:111 "the structure keeps its last parse, marked out of date".
- **Picture:** `designer-invalid__1440__en__light.png`
- **Proposed change:** Without a last parse say "nothing to show yet"; keep the title and the text in place.
- **Old id:** none

### WR2-247 · /designer below the wide layout

- **Dimension:** ambiguity · **Severity:** minor
- **Where:** /designer below the wide layout · **Width:** 1024, 768, 390 · **Language:** both · **Theme:** both
- **Rows:** `designer-ready`, `designer-paste`, `designer-template`, `designer-upload`, `designer-validated`, `designer-invalid`, `designer-outline`, `designer-composed`, `designer-removed-done`
- **What a person sees:** With "Start from an installed unit" chosen the text says "Choose an installed unit on the left", but nothing stands on the left. In every state the units are behind the plain word "Units" / "Einheiten", which looks like a label, not like something to press.
- **Why it is wrong:** process-designer.adoc:35 ff.: units in a drawer opened from the head of the text. WCAG 1.3.3: an instruction does not rest on a position.
- **Picture:** `designer-ready__1024__de__light.png`
- **Proposed change:** Say "Open Units and choose one"; give Units the look of a button with a menu mark.
- **Old id:** none

### WR2-248 · /designer, tab About

- **Dimension:** ambiguity · **Severity:** minor
- **Where:** /designer, tab About · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `designer-about`
- **What a person sees:** Type, entries and exits cannot be changed but are drawn as fields; the reason is a small "kept: …" below. Exits and Modified are empty boxes without a word. The icon and the description of the entry have another, grey field, the latter one line high. The tabs scroll away with the fields. On the phone the same fields stand right under the note "Edit and place it on a wider screen.", so nothing there can be edited and everything looks as if it could.
- **Why it is wrong:** process-designer.adoc:118-144: these are shown "read only with the reason". A thing that cannot be edited does not look like a field.
- **Picture:** `designer-about__390__de__dark.png`
- **Proposed change:** Plain text for what is read only, "none" where nothing is set, one style of field.
- **Old id:** none

### WR2-249 · /designer, dialog Place, choice of the target

- **Dimension:** completeness · **Severity:** minor
- **Where:** /designer, dialog Place, choice of the target · **Width:** 768, 1024, 1440 · **Language:** both · **Theme:** both
- **Rows:** `designer-place`, `designer-place-no-project`
- **What a person sees:** The choice of a project does not say that this writes a file of the team, committed and pushed, nor which copy is in force there now. The choice of the machine and of a project look equal.
- **Why it is wrong:** process-designer.adoc place: "the team's file …, committed and pushed as a short landing" and "Now in force in pm-mcp-clients: the project's copy (revision 4)."
- **Picture:** `designer-place__1440__en__light.png`
- **Proposed change:** Add the two lines under each project.
- **Old id:** none

### WR2-250 · /designer, dialog Place without an enrolled project

- **Dimension:** completeness · **Severity:** minor
- **Where:** /designer, dialog Place without an enrolled project · **Width:** 768, 1024, 1440 · **Language:** both · **Theme:** both
- **Rows:** `designer-place-no-project`
- **What a person sees:** The last check is "not run" / "nicht ausgeführt" without a reason, right beside the green "Valid: the runtime would load it.". A person cannot tell why it did not run or whether to go on.
- **Why it is wrong:** process-designer.adoc: composition "is `not run` and says why"; text "No project is enrolled: the composition is not run.". (That six projects can still be chosen comes from the copied scenario.)
- **Picture:** `designer-place-no-project__1440__en__light.png`
- **Proposed change:** Write the reason behind "not run".
- **Old id:** none

### WR2-251 · /designer, dialog Place, comparison and result

- **Dimension:** consistency · **Severity:** minor
- **Where:** /designer, dialog Place, comparison and result · **Width:** 768, 1024, 1440 · **Language:** both · **Theme:** both
- **Rows:** `designer-compare`, `designer-place-done`, `designer-place-project`
- **What a person sees:** German: "gegenüber die Kopie dieser Maschine" (wrong case) and "−1 Zeilen"; English: "−1 lines", "0 keep their own copy". The amber line "Replaces this machine's copy at the target." repeats the line above it. After placing, on this machine or in a project, the dialog is still titled "Place…" and the result stands in it and again on the page.
- **Why it is wrong:** Counts elsewhere have their singular ("1 project"). A finished act is named as finished.
- **Picture:** `designer-compare__768__de__dark.png`
- **Proposed change:** Correct the case and the singular, leave out zero counts, title the result "Placed".
- **Old id:** none

### WR2-252 · /designer, From a file

- **Dimension:** consistency · **Severity:** minor
- **Where:** /designer, From a file · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `designer-upload`
- **What a person sees:** The control to choose a file is the browser's own: grey, in another form than every button, and in the language of the browser, here "Datei auswählen / Keine ausgewählt" on the English page. On the phone it is about 22 px high, beside controls of 44 px.
- **Why it is wrong:** Every other file of the app is picked with the app's own controls (start-add-documents); the page speaks one language.
- **Picture:** `designer-upload__1440__en__light.png`
- **Proposed change:** A button of the app with the chosen name beside it.
- **Old id:** none

### WR2-253 · /designer, confirmation of Remove

- **Dimension:** ambiguity · **Severity:** minor
- **Where:** /designer, confirmation of Remove · **Width:** 768, 1024, 1440 · **Language:** both · **Theme:** both
- **Rows:** `designer-remove-confirm`
- **What a person sees:** The dialog says "No copy is in force afterwards." It does not say what that means: whether plans that land with this unit still can, or what they use instead. The dialog Place says "else the compiled default". The German title starts in lower case: "die Kopie dieser Maschine von landing.pull-request entfernen?".
- **Why it is wrong:** process-designer.adoc remove "names the act and the level that takes over". Only the machine's copy is served, so the sentence is true, but it names no consequence.
- **Picture:** `designer-remove-confirm__1440__en__light.png`
- **Proposed change:** "This unit is then gone from this machine; a process that calls it does not validate." and a capital letter.
- **Old id:** none

### WR2-254 · /system/cleanup, Kept for good, "Release all"

- **Dimension:** completeness · **Severity:** minor
- **Where:** /system/cleanup, Kept for good, "Release all" · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `cleanup-release-all`
- **What a person sees:** One press on "Release all" gives all 4 kept items back at once: no question before, no way back after. The result is hard to read: "4 items go back to the cleanup; due at the next check where past its duration."
- **Why it is wrong:** cleanup.adoc:189: "_Release all_ every one after a short confirmation"; the text for it is there: "Give all 4 kept items back to the cleanup?" (cleanup-texts.adoc:221).
- **Picture:** `cleanup-release-all__1440__en__light.png`
- **Proposed change:** Ask first. Result: "4 items are no longer kept. The next check offers those that are old enough."
- **Old id:** none

### WR2-255 · /system/cleanup, a plan opened from the job

- **Dimension:** completeness · **Severity:** minor
- **Where:** /system/cleanup, a plan opened from the job · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `cleanup-item-open`
- **What a person sees:** The opened plan shows only "ended 12 Sep", "Detail merged (#214)" and "Space it frees 84 MB", all of which stood in its row. It takes the place of the list, while "Delete 3 plans" stays below it as if it were about this plan. Its title stands higher than the words beside it.
- **Why it is wrong:** cleanup.adoc:137: the plan opens read only "as ended work opens it", "as a column beside the job". The page itself says "opening an item decides nothing". Whoever opens a plan wants to know what would be lost.
- **Picture:** `cleanup-item-open__1440__en__light.png`
- **Proposed change:** Open the ended plan beside the list; leave the acts of the job out of that column.
- **Old id:** none

### WR2-256 · /system/cleanup, rows without a check

- **Dimension:** ux · **Severity:** minor
- **Where:** /system/cleanup, rows without a check · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `cleanup-none-checked`
- **What a person sees:** Rows without a check fade as if they were switched off: name, end, size and "Open" are grey on grey, although each can be checked and opened.
- **Why it is wrong:** WCAG 1.4.3 asks for 4.5:1; measured 4.31:1 for the names in light and 3.65:1 for the second line in dark. An unchecked item is one that is kept, not one that is unavailable.
- **Picture:** `cleanup-none-checked__390__de__dark.png`
- **Proposed change:** Keep the text colours; the empty box says enough, or write "is kept" in the row.
- **Old id:** none

### WR2-257 · /designer, the composed process

- **Dimension:** ambiguity · **Severity:** minor
- **Where:** /designer, the composed process · **Width:** 768, 1024, 1440 · **Language:** both · **Theme:** both
- **Rows:** `designer-composed`
- **What a person sees:** It is titled "If a plan started now in this machine's projects" and shows one process: six phases, each "planned". No project is named and none can be chosen, and nothing marks where the unit being designed would run.
- **Why it is wrong:** process-designer.adoc:221: with no project chosen "the composed process shown per project with a choice among them"; :218: left-out nodes in a group with their reasons. The mock serves the six phases only, so the missing unit is its limit; the missing name and choice are not.
- **Picture:** `designer-composed__1440__en__light.png`
- **Proposed change:** Name the project and offer the choice; mark the node that uses this unit.
- **Old id:** DE-05

### WR2-258 · /designer, the opened result band

- **Dimension:** ux · **Severity:** minor
- **Where:** /designer, the opened result band · **Width:** 768, 1024, 1440 · **Language:** both · **Theme:** both
- **Rows:** `designer-composed`
- **What a person sees:** The opened process pushes the work away. At 1024 text and structure shrink to a strip of about 20 px in which only the tops of the words are to be seen, at 768 four lines stay. "Show the composed process" is still offered though it is shown, and two buttons "Close" stand one below the other.
- **Why it is wrong:** process-designer.adoc:216: the band opens and closes beside the text it is about; one place, one Close.
- **Picture:** `designer-composed__1024__de__light.png`
- **Proposed change:** Limit the band to half of the height and let it scroll; turn the act into "Hide"; one Close.
- **Old id:** none

### WR2-259 · /designer, result of placing in a project

- **Dimension:** completeness · **Severity:** minor
- **Where:** /designer, result of placing in a project · **Width:** 768, 1024, 1440 · **Language:** both · **Theme:** both
- **Rows:** `designer-place-project`
- **What a person sees:** The unit was placed in the project API-Sheriff, but neither the dialog nor the line on the page names the project: only "written to .marshall/config/landing.pull-request.pmwf". The head behind goes on saying "this machine's copy".
- **Why it is wrong:** process-designer.adoc (place): the question names the project ("Place phase-6-finalize in pm-mcp-clients?"); every project has a file of that name. A thing that was committed and landed must say where.
- **Picture:** `designer-place-project__1440__en__light.png`
- **Proposed change:** "Placed in API-Sheriff: Landing Pull Request …".
- **Old id:** none

### WR2-260 · /designer after Remove

- **Dimension:** completeness · **Severity:** minor
- **Where:** /designer after Remove · **Width:** 768, 1024, 1440 · **Language:** both · **Theme:** both
- **Rows:** `designer-removed-done`
- **What a person sees:** After "Remove it" the page shows another unit, "Commit and push", without a word. That the unit was removed is to be seen only by its absence from the list, and at 1024 and 768 the list is closed.
- **Why it is wrong:** Placing has its line ("Placed: …") on the same page. A deletion for good says that it happened.
- **Picture:** `designer-removed-done__1024__de__light.png`
- **Proposed change:** A line "Removed: this machine's copy of landing.pull-request", and no other unit opened by itself.
- **Old id:** none

### WR2-261 · /designer on the phone, Units, tab Building blocks

- **Dimension:** bugs · **Severity:** minor
- **Where:** /designer on the phone, Units, tab Building blocks · **Width:** 390 · **Language:** both · **Theme:** both
- **Rows:** `designer-blocks`
- **What a person sees:** The tab opens an empty panel: no list, no search, no word. At 768 and wider the same tab lists the blocks.
- **Why it is wrong:** An empty place says why it is empty (designer-blocks-empty does). process-designer.adoc, phone: the drawer is there "as a list of units to open and read".
- **Picture:** `designer-blocks__390__de__dark.png`
- **Proposed change:** Leave the tab out on the phone, or list the blocks to read.
- **Old id:** none

### WR2-262 · /designer below the wide layout, "A new recipe"

- **Dimension:** ux · **Severity:** minor
- **Where:** /designer below the wide layout, "A new recipe" · **Width:** 768, 1024 · **Language:** both · **Theme:** both
- **Rows:** `designer-new-recipe`
- **What a person sees:** After "A new recipe" the drawer stays open and covers the text that was just made; only "1 format 1" looks out beside it.
- **Why it is wrong:** process-designer.adoc:86: the drawer closes after a unit row's Open, Read or Copy; a new recipe opens a text as well.
- **Picture:** `designer-new-recipe__1024__de__light.png`
- **Proposed change:** Close the drawer and put the cursor into the text.
- **Old id:** none

### WR2-263 · figures in German

- **Dimension:** correctness · **Severity:** minor
- **Where:** figures in German · **Width:** all · **Language:** de · **Theme:** both
- **Rows:** `system`, `cleanup-kept-items`, `epic`
- **What a person sees:** Sizes are written with a point ("1.9 GB", "2.3 GB"), tokens on the same page with a comma ("2,02 Mio.").
- **Why it is wrong:** One page, two decimal signs; in German the point separates thousands. Compared across the rows system, cleanup-kept-items and epic.
- **Picture:** `system__1440__de__light.png`
- **Proposed change:** Write every figure in the form of the chosen language: "1,9 GB".
- **Old id:** none

### WR2-264 · The rail and the top bar scroll away with the page

- **Dimension:** bugs · **Severity:** minor
- **Where:** every view longer than the window, from 768 px up · **Width:** from 768 px · **Language:** both · **Theme:** both
- **Rows:** `plan`, `decision-q-012`
- **What a person sees:** The whole page scrolls: after 408 px on a decision the trail, the search and all of the rail but its last lines are gone. To go somewhere else the person scrolls back to the top.
- **Why it is wrong:** web-app/README.adoc:190-197: the rail stays, and there is "one scroll container; in a lens, one per column". Measured: page 408 px down, head and rail 408 px above the window.
- **Picture:** `walk/rail-scrolled-decision__1440__en__light.png`
- **Proposed change:** Let the content scroll beside a rail and a top bar that stay.
- **Old id:** none

### WR2-265 · After opening something the keyboard starts again at the top of the page

- **Dimension:** bugs · **Severity:** minor
- **Where:** opening a plan, a task or a project from a list; `g` and a number; Start after a pause; deleting in the cleanup; every step of starting a plan; choosing a kind in "Add a source" · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `plan`, `task-running`, `project`, `overview`
- **What a person sees:** The focus is on nothing: the next Tab goes to "Skip to main content". Decisions, the details of a report, every step of the machine setup and a match of the search put it on the new heading.
- **Why it is wrong:** navigation.adoc:260-261: "the focus moves to the heading of the column that is now in view" and "The focus never falls to the page". On a plan it takes 20 presses to reach its first act.
- **Picture:** `walk/focus-lost-plan-opened__1440__en__light.png`
- **Proposed change:** Put the focus on the heading of what was opened, as Decisions does, and into the new field after choosing a kind of source.
- **Old id:** none

### WR2-266 · Nothing says that a plan was ended

- **Dimension:** completeness · **Severity:** minor
- **Where:** /plans/{id} after More, "End the plan…", a reason and "Cancel the plan" · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `plan-cancel-confirm`, `plan`
- **What a person sees:** After the act the dialog closes, "Pause" and most of the menu are gone, and no line says that the plan was ended or where to find it now. A refused act does get a line. The head goes on saying "running"; that part comes from the test runtime, which answers with the plan ended and its phase still running.
- **Why it is wrong:** work-actions.adoc, "The Epic Is Told", lets the row say for a moment that the epic was told; after "Retry now" the app says "fix-relay goes on". Whether the end worked is left to guess.
- **Picture:** `walk/plan-ended-still-running__1440__en__light.png`
- **Proposed change:** Say "fix-relay was ended" at the place of the acts, with the way to the ended work.
- **Old id:** none

### WR2-267 · Back from an opened report leaves the reports

- **Dimension:** bugs · **Severity:** minor
- **Where:** /reports, "Show the details", then the browser's Back · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `report-0142`, `reports`
- **What a person sees:** Back goes to the view that was open before the reports (System in the test), from a new tab out of the app. The list the report was opened from is skipped. Decisions, plans and projects go back to their list.
- **Why it is wrong:** navigation.adoc:214: opening a child is a step of its own in the history. On the phone, where the report covers the list, Back is the usual way.
- **Picture:** `walk/report-back__390__en__light.png`
- **Proposed change:** Make opening a report a step in the history like every other object.
- **Old id:** none

### WR2-268 · The keys for the columns work in the reports only

- **Dimension:** completeness · **Severity:** minor
- **Where:** Decisions, Projects, plan, epic and cleanup; keys `[`, `]`, Ctrl with the arrows · **Width:** 1440 and 1024 · **Language:** both · **Theme:** both
- **Rows:** `shortcut-help`, `decision-q-012`, `project`, `plan`
- **What a person sees:** In Reports the keys move between list and detail. In Decisions, Projects, a plan, an epic and the cleanup they do nothing, and the help does not list them there.
- **Why it is wrong:** navigation.adoc:235-245 and keyboard.adoc:104-121 bind them for every view with columns. In Projects 48 stops lie between the first control of the list and the first tab of the project, and no key jumps over them.
- **Picture:** `walk/focus-lost-plan-opened__1440__en__light.png`
- **Proposed change:** Bind the keys in every view with a list and a detail.
- **Old id:** VA-51

### WR2-269 · An empty issue field is answered with a wrong reason

- **Dimension:** correctness · **Severity:** minor
- **Where:** /entries/{id}, Add a source, Issue, "Add" with nothing typed · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `start-sources`
- **What a person sees:** "not a forge this machine knows" stands under the empty field. The "Add" of the description above is grey while its field is empty, the one of the issue is not.
- **Why it is wrong:** The reason names a fault that is not there; components-fields.adoc keeps an act waiting until its field is filled.
- **Picture:** `walk/issue-empty__1440__en__light.png`
- **Proposed change:** Keep "Add" waiting while the field is empty, as beside it, and say "Type a number or an address" where a reason is needed.
- **Old id:** none

### WR2-270 · On the phone the bottom bar covers the control that has the focus

- **Dimension:** ux · **Severity:** minor
- **Where:** What waits, Running work, epic, report, System, Cleanup, Settings · **Width:** 390 · **Language:** both · **Theme:** both
- **Rows:** `waits`, `overview`, `epic`, `report-0142`, `system`, `cleanup-preview`, `settings-access`
- **What a person sees:** Moving with Tab, the focused row or act stops under the bottom bar and cannot be seen: "Relay metrics" at 775 to 795 px behind a bar that starts at 769 px. Seven of fourteen views tried.
- **Why it is wrong:** The person does not see what Enter would press (WCAG 2.1, 2.4.7 Focus Visible).
- **Picture:** `walk/focus-under-bar__390__en__light.png`
- **Proposed change:** Keep room for the bar when a control is scrolled into view.
- **Old id:** none

### WR2-271 · The number of a pull request is sent as the number of an issue

- **Dimension:** correctness · **Severity:** minor
- **Where:** /entries/{id}, Add a source, Pull request, a number typed · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `start-sources`
- **What a person sees:** For "214" the app sends ".../pm-mcp-clients/issues/214" to the runtime. The mock takes it and shows the pull request.
- **Why it is wrong:** The address names another kind of thing than the person chose. Whether the real runtime accepts it could not be tested here.
- **Picture:** `walk/source-plan-pull-request__1440__en__light.png`
- **Proposed change:** Send the address of a pull request, or the number with its kind.
- **Old id:** none

### WR2-272 · A role takes any text as its model

- **Dimension:** correctness · **Severity:** minor
- **Where:** machine setup, step 4, Change on a role · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `onb-roles-review`, `change-roles`
- **What a person sees:** The models were chosen one step before, yet "Model" is an empty text field. "no-such-model" is taken, the act turns to "Save 4 roles" and sends it. With a coding agent chosen and no model yet the row already reads "Changed", while the act below still counts it as open.
- **Why it is wrong:** The person has to remember and type an exact id that the page knows; a typing error shows only when the runtime refuses it. onboarding-steps-4-7.adoc:42 calls a role open while no chosen model meets it.
- **Picture:** `walk/role-without-model__1440__en__light.png`
- **Proposed change:** Offer the models allowed for the chosen agent, and keep the row "Open" until one is chosen.
- **Old id:** none

### WR2-273 · A setup step answered elsewhere changes without a word

- **Dimension:** completeness · **Severity:** minor
- **Where:** machine setup open in two tabs · **Width:** 1440 · **Language:** en · **Theme:** both
- **Rows:** `onb-language-choose`
- **What a person sees:** The step is answered in one tab; the other moves on to the next question. No line says what was answered or where. An answered decision does say it: "answered in the web app, dev-1: Rebase onto main".
- **Why it is wrong:** onboarding.adoc:54 asks for the line "Answered elsewhere: …".
- **Picture:** `walk/two-tabs-onb__1440__en__light.png`
- **Proposed change:** Show the line in the setup too.
- **Old id:** none

### WR2-274 · Finished steps of the machine setup are not ticked and cannot be opened

- **Dimension:** completeness · **Severity:** minor
- **Where:** machine setup, step bar · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `onb-harness-consent`, `onb-onboard-summary`
- **What a person sees:** After step 1 the bar still shows a plain "1 Language", and so for every finished step up to the summary; none can be pressed. The setup of a project and the start of a plan do tick what is done.
- **Why it is wrong:** onboarding.adoc:45-46: "done steps are ticked and can be opened to look at". How far the setup is cannot be read from the bar.
- **Picture:** `walk/setup-step-2-no-tick__1440__en__light.png`
- **Proposed change:** Tick finished steps and let them be opened to read.
- **Old id:** none

### WR2-275 · The app opens on an error when the last plan is gone

- **Dimension:** bugs · **Severity:** minor
- **Where:** / in a new tab, the plan opened last no longer exists · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `overview`
- **What a person sees:** The app opens the remembered plan and says "This entry does not exist. Check the id or pick the entry from the list again." The person typed no id.
- **Why it is wrong:** plan-overview.adoc, "Where the Operator Left It": a remembered plan falls back to its project, a project to the list. The cleanup deletes plans regularly.
- **Picture:** `walk/remembered-plan-gone__1440__en__light.png`
- **Proposed change:** Fall back to the project or the list without a message.
- **Old id:** none

### WR2-276 · After a break of 18 seconds the app stops trying to reconnect

- **Dimension:** ux · **Severity:** minor
- **Where:** every view, live connection lost and back · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `stream-offline`
- **What a person sees:** The app tries for 18 s without a word, then shows "The event stream is offline" and stops. The connection came back in the test and 35 s later the notice and the old rows still stood there; "Try again" worked at once. The notice for an unreachable machine says "This page reconnects on its own".
- **Why it is wrong:** A laptop that slept shows old states until someone presses the button. README.adoc:165 has the stream give up, but says of the notice that it "disappears by itself when the stream is connected again"; nothing makes that happen.
- **Picture:** `walk/change-dropped__1440__en__light.png`
- **Proposed change:** Go on trying at longer intervals and when the window gets the focus again.
- **Old id:** none

### WR2-277 · The acts of a plan jump when one is refused

- **Dimension:** bugs · **Severity:** minor
- **Where:** /plans/{id}, a refused act · **Width:** 1440 · **Language:** en · **Theme:** both
- **Rows:** `plan`
- **What a person sees:** The acts stand at the right of the title. When the red line "The action did not go through: …" appears, "Pause", "Chat" and "More" move to the left edge below the title, and "Design process" stands alone beside the message.
- **Why it is wrong:** The button just pressed is no longer where the pointer is; the next click can hit something else.
- **Picture:** `walk/change-refused-409__1440__en__light.png`
- **Proposed change:** Show the refusal without moving the acts.
- **Old id:** none

### WR2-278 · A plan that is gone stays on the page below the message

- **Dimension:** correctness · **Severity:** minor
- **Where:** /plans/{id} while the plan is deleted elsewhere · **Width:** 1440 · **Language:** en · **Theme:** both
- **Rows:** `plan`
- **What a person sees:** "This entry does not exist" appears at the top with "Try again". Below it the whole plan stays, "running", with "Pause" ready to be pressed.
- **Why it is wrong:** navigation.adoc:79: an object deleted while it is shown falls back to its parent with one line. Page and message contradict each other. (Tried with an answer "not found" to the next read.)
- **Picture:** `walk/plan-gone-while-open__1440__en__light.png`
- **Proposed change:** Go back to the list with one line that the plan is gone.
- **Old id:** none

### WR2-279 · "Not now" gets no answer

- **Dimension:** completeness · **Severity:** minor
- **Where:** machine setup, a question for consent, "Not now" · **Width:** 1440 · **Language:** en · **Theme:** both
- **Rows:** `onb-harness-consent`
- **What a person sees:** The page looks the same as before the press, for the harnesses and for the models. After "Decide everything for me" it leads back to the start, without a word there too. The runtime received the answer.
- **Why it is wrong:** onboarding.adoc:129: "the screen stays and shows 'Nothing was done.' under the title". Without it the button seems broken.
- **Picture:** `walk/consent-not-now__1440__en__light.png`
- **Proposed change:** Show the sentence.
- **Old id:** none

### WR2-280 · A stop that was withdrawn goes without a word

- **Dimension:** completeness · **Severity:** minor
- **Where:** /system, "Withdraw the stop" · **Width:** 1440 · **Language:** en · **Theme:** both
- **Rows:** `system-stopping`
- **What a person sees:** The line about the stop vanishes and nothing takes its place.
- **Why it is wrong:** system.adoc:242: every client says "The runtime keeps running; the stop was withdrawn." The person has to conclude it from the missing line.
- **Picture:** `walk/stop-withdrawn__1440__en__light.png`
- **Proposed change:** Say the sentence for a moment where the line stood.
- **Old id:** none

### WR2-281 · A unit of the designer does not open on a press

- **Dimension:** ux · **Severity:** minor
- **Where:** /designer, list Units · **Width:** 1440 · **Language:** en · **Theme:** both
- **Rows:** `designer-ready`
- **What a person sees:** The page says "Choose an installed unit on the left". A press on a unit there does nothing; it opens only through "⋯" and "Open".
- **Why it is wrong:** Every other list of the app opens on a press on the row. The sentence asks for something that has no effect.
- **Picture:** `walk/designer-unit-open-clean__1440__en__light.png`
- **Proposed change:** Open the unit on a press on its row.
- **Old id:** none

### WR2-383 · Decision log, kit and diagrams are promised and not there

- **Dimension:** completeness · **Severity:** minor
- **Where:** /plans/{id}, the setup of a project, the start of an epic · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `plan`, `project`, `start-epic`
- **What a person sees:** No page shows the decisions a plan took, the skills and tools it works with (its "kit"), or a diagram of its workflow or its changes. The word kit is on none of the English pages.
- **Why it is wrong:** Use cases 03-plans.adoc:28, :32 and :34, 04-projects.adoc:170 and 05-starting-work.adoc:136 promise them; the design of the kit is agreed (shared/kit.adoc: a page of the machine settings, a step and a page of a project, a step of the start of an epic, the plan view, the ecosystems in the onboarding), and Milestone 14 of the roadmap builds it, a part of it earlier. The log and the diagrams have no place in the design yet (question 6 in clusters.md).
- **Picture:** `plan__1440__en__light.png`
- **Proposed change:** Build the kit with its milestone. For the log and the diagrams decide where they belong, or say in the use cases that the web app does not show them yet.
- **Old id:** none

### WR2-384 · The locks are counted and cannot be opened

- **Dimension:** completeness · **Severity:** minor
- **Where:** /system, card Jobs · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `system-running`
- **What a person sees:** "Locks 3 held" is plain text. Which plans or projects hold them, and since when, is shown nowhere.
- **Why it is wrong:** system.adoc:102: "one step away, each lock with what holds it". A person who waits for a lock cannot find out for whom.
- **Picture:** `system-running__1440__en__light.png`
- **Proposed change:** Make the count open the list of locks with their holders.
- **Old id:** none

### WR2-386 · "Running work" does not answer while the server is slow

- **Dimension:** ux · **Severity:** minor
- **Where:** rail, "Running work", from another view · **Width:** 1440 · **Language:** en · **Theme:** both
- **Rows:** `overview-loading`
- **What a person sees:** After the press the old view stays, the old entry stays marked and nothing says that something is on its way, until the first answer comes. "Decisions" opens at once in the same case.
- **Why it is wrong:** A person presses again or thinks the entry is broken. (Tried with the first answer held back for 2.5 seconds.)
- **Picture:** `walk/running-work-slow__1440__en__light.png`
- **Proposed change:** Open the view at once and load inside it, as Decisions does.
- **Old id:** none

### WR2-388 · A refresh of System that fails says nothing

- **Dimension:** ambiguity · **Severity:** minor
- **Where:** /system, the button "Refresh system view" · **Width:** 1440 · **Language:** en · **Theme:** both
- **Rows:** `system-running`
- **What a person sees:** When the server answers with a failure, the old figures stay and look like new ones. Nothing says that the page is reading, and nothing says that it did not work. Only a cut connection is told.
- **Why it is wrong:** components.adoc:525: a refresh "says it is reading in a quiet in-place cue", and one that fails keeps the content and shows the error beside it. (Tried with an answer 503 after two seconds.)
- **Picture:** `walk/system-refresh-failed__1440__en__light.png`
- **Proposed change:** Say quietly that the page is reading, and show the failure with the time of the figures beside them.
- **Old id:** none

### WR2-389 · System says nothing about the cleanup while nothing is due

- **Dimension:** completeness · **Severity:** minor
- **Where:** /system, the line of the cleanup · **Width:** 1440 · **Language:** en · **Theme:** both
- **Rows:** `system-running`
- **What a person sees:** With nothing due the line of the cleanup is not there. Neither the time of the next check nor the items kept for good can be found on this page, and with the line the way to the cleanup is gone.
- **Why it is wrong:** shared/system.adoc:116: "with no job open, `nothing due` and the time of the next check. Below it the count of items kept for good".
- **Picture:** `walk/system-nothing-due__1440__en__light.png`
- **Proposed change:** Keep the line: "Cleanup · nothing due · next check tomorrow 03:00", leading to its page.
- **Old id:** none

## Polish (101)

### WR2-282 · What waits, machine rows

- **Dimension:** consistency · **Severity:** polish
- **Where:** What waits, machine rows · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `waits-running-work`, `waits-setup-only`, `waits-needs-changed`, `waits-needs-resolved`, `waits-overdue`, `waits-320`, `waits-marks`, `control-holds`
- **What a person sees:** The machine rows say one word up to three times: "Aufräumen · ! Aufräumen fällig · Aufräumen", "credential · ! credential". The English titles "cleanup", "credential" and "decision" are lower case beside titled rows.
- **Why it is wrong:** The design's own example row is `machine [! credential]`; README.adoc asks for sentence case.
- **Picture:** `waits-needs-resolved__390__de__dark.png`
- **Proposed change:** Title the row "This machine" or by what it concerns ("GitHub token"), in sentence case.
- **Old id:** none

### WR2-283 · every list of rows

- **Dimension:** bugs · **Severity:** polish
- **Where:** every list of rows · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `waits`, `waits-running-work`, `waits-setup-only`, `waits-needs-changed`, `waits-needs-resolved`, `waits-overdue`, `missing-project`, `missing-decision`, `rail-collapsed`, `pair-done`, `waits-320`, `waits-marks`, `overview`, `overview-by-epic`, `overview-running-work`, `marks-projects`, `overview-filter-match`, `decisions-running-work`, `decisions`, `decision-q-007`, `decision-q-009`, `decision-q-012`, `decision-q-031`, `decision-wr-2`, `decision-wr-3`, `decision-q-015`, `decision-q-016`, `decision-own-words`, `decision-chosen`, `control-holds`, `decision-later`, `epic-automatic-off`, `projects`, `projects-explorer`, `projects-attention`, `projects-being-added`, `projects-unenrolled`, `projects-long-id`, `project`, `project-core`, `projects-ready`, `project-row-menu`, `project-row-menu-setup`, `project-sorted-used`, `project-filter-match`, `project-more`, `reports`
- **What a person sees:** The thin rule under a row bends upwards at both ends, like the lower edge of a rounded box, and the row's text stands nearer to the rule above than to its own (about 15 px against 25 px in "What runs").
- **Why it is wrong:** components.adoc:530 and :539: "a 1px rule under every row … fixed row rhythm".
- **Picture:** `waits__1440__en__light.png`
- **Proposed change:** Draw the rule straight over the full width and centre the row's text between two rules.
- **Old id:** none

### WR2-284 · pairing page

- **Dimension:** bugs · **Severity:** polish
- **Where:** pairing page · **Width:** 768 · **Language:** both · **Theme:** both
- **Rows:** `pair`, `pair-typed`, `pair-refused`, `revoked-unknown`, `entry`
- **What a person sees:** The card touches the left column and the right edge of the window; at 1024 and 1440 it has a margin.
- **Why it is wrong:** The same card has a margin at every other width (row `pair`).
- **Picture:** `pair__768__en__dark.png`
- **Proposed change:** Keep the page margin at 768.
- **Old id:** none

### WR2-285 · Settings, Access, column "Action"

- **Dimension:** bugs · **Severity:** polish
- **Where:** Settings, Access, column "Action" · **Width:** 1024, 768 · **Language:** both · **Theme:** both
- **Rows:** `settings-access`, `device-rename`, `listener-off`, `device-revoke`, `device-revoke-this`
- **What a person sees:** "⋯" falls under "Rename", so every row is twice as high.
- **Why it is wrong:** The row menu stands last in the row (components-tags.adoc:290-294); at 1440 and at 390 it stands beside the button.
- **Picture:** `settings-access__1024__de__dark.png`
- **Proposed change:** Keep the button and "⋯" on one line.
- **Old id:** none

### WR2-286 · rail and the button in the head of Settings

- **Dimension:** consistency · **Severity:** polish
- **Where:** rail and the button in the head of Settings · **Width:** all · **Language:** en · **Theme:** both
- **Rows:** `settings-access`, `settings-browser`, `device-rename`, `device-revoke-others`, `lan-details`, `listener-off`, `device-revoke`, `device-revoke-this`, `help-single-off`, `onb-settings-choose`, `set-settings-choose`, `set-settings-reduced-aspects`, `settings-setup`, `settings-credentials`, `settings-consents`, `settings-retention`, `consent-withdrawn`, `retention-invalid`, `retention-saved`, `onb-settings-store-credential`, `onb-settings-verify-providers`, `onb-settings-conflict`, `onb-settings-withdraw`, `onb-settings-documents-mode`, `onb-settings-plan-defaults`, `onb-settings-cleanup-durations`, `onb-settings-record`, `set-language-reconfigure`, `set-harness-reconfigure-consent`, `set-harness-reconfigure`, `set-catalogue-reconfigure`, `set-roles-reconfigure`, `set-roles-speech`, `set-roles-speech-consent`, `set-roles-speech-check`, `set-roles-speech-write`, `set-store-reconfigure`, `set-settings-store-credential`, `set-settings-verify-providers`, `set-providers-verified`, `set-providers-reconfigure`, `set-defaults-reconfigure`, `settings-failed`, `settings-machine`
- **What a person sees:** The rail says "Process Designer", the button and the page itself "Process designer".
- **Why it is wrong:** process-designer-texts.adoc:25 and README.adoc:498 write "Process designer". The button itself goes with PLAN-43: a place of the rail is not offered a second time as a button.
- **Picture:** `settings-access__1440__en__light.png`
- **Proposed change:** "Process designer" in the rail too.
- **Old id:** none

### WR2-287 · collapsed rail, What waits

- **Dimension:** bugs · **Severity:** polish
- **Where:** collapsed rail, What waits · **Width:** 1440, 1024, 768 · **Language:** both · **Theme:** both
- **Rows:** `rail-collapsed`
- **What a person sees:** The mark "! 18" covers the upper part of the icon.
- **Why it is wrong:** The icon is the only sign of the entry in this state; the other counts leave their icons readable.
- **Picture:** `rail-collapsed__1440__en__light.png`
- **Proposed change:** Set the count to the corner outside the icon.
- **Old id:** none

### WR2-288 · rows of Running work, Projects and side jobs

- **Dimension:** bugs · **Severity:** polish
- **Where:** rows of Running work, Projects and side jobs · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `rail-collapsed`, `filter-none`, `missing-project`, `palette`, `revoked-listener-off`, `stream-offline`, `overview-320`, `rail-short`, `overview`, `overview-by-epic`, `overview-project`, `overview-running-work`, `overview-plan-ending`, `overview-needs-changed`, `overview-needs-resolved`, `marks-overview`, `marks-projects`, `epic`, `epic-running-work`, `epic-tokens`, `epic-plan-in-place`, `overview-row-menu`, `epic-more`, `epic-tokens-split`, `overview-filter-match`, `projects`, `projects-explorer`, `projects-attention`, `projects-unenrolled`, `projects-long-id`, `project`, `project-core`, `project-ended`, `projects-ready`, `project-row-menu`, `project-row-menu-setup`, `project-sorted-used`, `project-filter-match`, `project-more`, `report-0144`, `report-0131`
- **What a person sees:** The state word stands about 5 px lower than its dot and the rest of the line: "● waiting for you", "● ready", "● failed".
- **Why it is wrong:** components.adoc:539: elements of a row stand on one common line.
- **Picture:** `overview__1440__en__light.png`
- **Proposed change:** Set dot and word on the line of the title.
- **Old id:** none

### WR2-289 · find panel, empty field

- **Dimension:** bugs · **Severity:** polish
- **Where:** find panel, empty field · **Width:** 390 · **Language:** de · **Theme:** both
- **Rows:** `palette`
- **What a person sees:** The hint is cut: "Ein Teil einer Kennung oder eines Titels, oder eir". That a pull request number works stays unsaid.
- **Why it is wrong:** The hint is the only place that names what can be typed. In English only the last letter is cut.
- **Picture:** `palette__390__de__dark.png`
- **Proposed change:** A shorter German hint: "Kennung, Titel oder PR-Nummer".
- **Old id:** none

### WR2-290 · Settings, Access, the line after the act; the same on Retention ("Saved")

- **Dimension:** consistency · **Severity:** polish
- **Where:** Settings, Access, the line after the act; the same on Retention ("Saved") · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `listener-off`, `hold-retried`, `retention-saved`
- **What a person sees:** The done line stands in violet, like a link. On Retention "Saved" even stands twice, violet at the top and green at the bottom.
- **Why it is wrong:** README.adoc keeps the brand colour for the primary act, the focus ring and the selected item.
- **Picture:** `listener-off__1440__en__light.png`
- **Proposed change:** Done lines in the success colour, once.
- **Old id:** VA-40

### WR2-291 · What waits, the page's title

- **Dimension:** consistency · **Severity:** polish
- **Where:** What waits, the page's title · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `waits`, `waits-running-work`, `waits-empty`, `waits-setup-only`, `waits-needs-changed`, `waits-needs-resolved`, `waits-overdue`, `waits-loading`, `waits-failed`, `waits-failed-details`, `pair-done`, `waits-320`, `waits-marks`, `entry-paired-browser`, `entry-ssh-session`, `entry-fresh-code`, `entry-lan-conflict`, `entry-lan-credentials`, `entry-device-lifecycle`, `entry-stream-close`, `status-only`, `control-holds`, `onb-onboard-completed`
- **What a person sees:** "What waits" is about 18 px high; "Settings", "Projects", "Reports" and "Decisions" are 28 px.
- **Why it is wrong:** README.adoc: `--text-2xl` 28 px is "The page's <h1>".
- **Picture:** `waits-empty__1440__en__light.png`
- **Proposed change:** The same title size as the other pages.
- **Old id:** none

### WR2-292 · trail of What waits, Projects, Decisions and Reports

- **Dimension:** consistency · **Severity:** polish
- **Where:** trail of What waits, Projects, Decisions and Reports · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `waits`, `waits-running-work`, `waits-empty`, `waits-setup-only`, `waits-needs-changed`, `waits-needs-resolved`, `waits-overdue`, `missing-report`, `waits-loading`, `waits-failed`, `waits-failed-details`, `pair-done`, `waits-320`, `waits-marks`, `entry-paired-browser`, `entry-ssh-session`, `entry-fresh-code`, `entry-lan-conflict`, `entry-lan-credentials`, `entry-device-lifecycle`, `entry-stream-close`, `status-only`, `control-holds`, `onb-onboard-completed`
- **What a person sees:** The trail reads "Work / What waits" and "Work / Projects" without a mark, but "Running work" has a mark and no group, and one level deeper "Projects / …" drops the group again.
- **Why it is wrong:** README.adoc:155 starts the trail with the lens. The first segment changes when a person goes one step down.
- **Picture:** `waits__1440__en__light.png`
- **Proposed change:** Start every trail of Work and Records with the lens and its mark.
- **Old id:** VA-01

### WR2-293 · Running work, Alongside

- **Dimension:** consistency · **Severity:** polish
- **Where:** Running work, Alongside · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `filter-none`, `rail-collapsed`, `revoked-listener-off`, `stream-offline`, `overview-320`, `rail-short`, `overview`, `overview-by-epic`, `overview-running-work`, `overview-row-menu`, `overview-filter-match`
- **What a person sees:** A side job says its state twice: "landing CI failure · failed" and "● failed"; "removing 2 moved documents from git · running" and "● running".
- **Why it is wrong:** components-tags.adoc:298: "a side job that failed says `failed` once".
- **Picture:** `overview__1440__en__light.png`
- **Proposed change:** Drop the state from the title.
- **Old id:** none

### WR2-294 · Projects with an object beside the list

- **Dimension:** bugs · **Severity:** polish
- **Where:** Projects with an object beside the list · **Width:** 1440, 1024 · **Language:** both · **Theme:** both
- **Rows:** `missing-project`, `project`, `project-setup`, `project-core`, `project-plan-marshall-setup`, `project-no-plans`, `project-unenrolled`, `project-attention-setup`, `project-onboarding-digest`, `project-onboarding-tampered`, `project-ended`, `project-more`, `report-0131`
- **What a person sees:** The list touches the card of the object; "+ Add a project" ends exactly at the card's edge.
- **Why it is wrong:** Row `missing-decision` keeps a gap between the same two columns.
- **Picture:** `missing-project__1440__en__light.png`
- **Proposed change:** The same gap as in Decisions.
- **Old id:** none

### WR2-295 · onboarding, "The steward is advising"

- **Dimension:** consistency · **Severity:** polish
- **Where:** onboarding, "The steward is advising" · **Width:** 1440 · **Language:** en · **Theme:** light
- **Rows:** `onb-catalogue-advise`, `onb-auto-scan`, `onb-harness-probe`, `onb-harness-scan`, `onb-harness-enrol`, `onb-harness-verify-profile`, `onb-harness-install-profile`, `onb-catalogue-models`, `onb-catalogue-record`, `onb-roles-propose`, `onb-roles-speech-check`, `onb-roles-speech-write`, `onb-roles-validate`, `onb-store-check`, `onb-store-record`, `onb-github-check`, `onb-providers-verify`, `onb-providers-record`, `onb-defaults-validate`, `onb-defaults-record`
- **What a person sees:** A long wait on a model shows the plain spinning ring, not the clipboard whose lines are ticked.
- **Why it is wrong:** brand-mark.adoc:224 puts the waiting mark on "an onboarding state the server works in … or a model at work"; the spinner is for waits under 1-2 s.
- **Picture:** `onb-catalogue-advise__1440__en__light.png`
- **Proposed change:** The clipboard mark beside "steward is working on Claude Code".
- **Old id:** none

### WR2-296 · page of an ended pairing, top bar

- **Dimension:** ux · **Severity:** polish
- **Where:** page of an ended pairing, top bar · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `revoked-by-device`, `revoked-in-terminal`, `revoked-expired`
- **What a person sees:** The top bar still offers "Search" / "Suche", though the browser may no longer read anything. The rail beside it is empty.
- **Why it is wrong:** The pairing page (row `revoked-unknown`) has no top bar and no search; shared/work-actions.adoc:57: an act that cannot run now "is disabled with its reason". What a click does was not tried.
- **Picture:** `revoked-by-device__768__en__dark.png`
- **Proposed change:** No search on this page.
- **Old id:** none

### WR2-297 · /pair with a code in the address, while the code is redeemed

- **Dimension:** correctness · **Severity:** polish
- **Where:** /pair with a code in the address, while the code is redeemed · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `pair-redeeming`
- **What a person sees:** An empty page with a ring in the middle. The words that belong to the ring, read by a screen reader and shown with reduced motion, are "Initializing application…" / "Anwendung wird initialisiert…", not the pairing.
- **Why it is wrong:** entry.adoc:22: "While it redeems it shows one line, `Pairing this browser …`"; :55 the same words for the spinner. The missing visible word itself is settled. The words were read from the measurement of the picture.
- **Picture:** `pair-redeeming__1440__en__light.png`
- **Proposed change:** "Pairing this browser …" as the words of the ring.
- **Old id:** none

### WR2-298 · pairing page after a refused code

- **Dimension:** ambiguity · **Severity:** polish
- **Where:** pairing page after a refused code · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `pair-refused`
- **What a person sees:** Under the red line "A code works once. Get a fresh one in a terminal of the machine." the QR code of the refused code still stands, with "Scan it from a device that can reach this page".
- **Why it is wrong:** entry.adoc:57: this is "A code that does not work", so the QR code sends a second device into the same refusal. Two sentences on one page contradict each other.
- **Picture:** `pair-refused__1440__en__light.png`
- **Proposed change:** Take the QR code away until another code is typed.
- **Old id:** none

### WR2-299 · What waits, the panel of a failed read

- **Dimension:** bugs · **Severity:** polish
- **Where:** What waits, the panel of a failed read · **Width:** 1440, 1024 · **Language:** both · **Theme:** both
- **Rows:** `waits-failed`, `waits-failed-details`
- **What a person sees:** Sign, title, sentence and button stand in the left part of the wide panel, centred on a column of about 500 px; the right half stays empty. At 768 and 390 they stand in the middle.
- **Why it is wrong:** The same block is centred at the two smaller widths (row `waits-failed`). WR2-152 notes the same shift in the setup of a project.
- **Picture:** `waits-failed__1440__en__light.png`
- **Proposed change:** Centre the block in its panel, or make the panel as wide as the block.
- **Old id:** none

### WR2-300 · find panel, marks and icons of the matches

- **Dimension:** bugs · **Severity:** polish
- **Where:** find panel, marks and icons of the matches · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `palette-marks`, `palette-project`
- **What a person sees:** The project's tile stands lower than the title and the kind icon higher, about 7 px apart, so "CL", icon and "Fix Relay Transport" make steps. At 390 a report's tile and icon stand alone on a line and the title starts below them. Project icons also stand a little above their names.
- **Why it is wrong:** In What waits (row `waits-marks`) tile, icon and title of the same rows stand on one line.
- **Picture:** `palette-marks__1440__en__light.png`
- **Proposed change:** Tile, icon and title on one line; a long title wraps beside its icon.
- **Old id:** none

### WR2-301 · find panel, a decision among the matches

- **Dimension:** consistency · **Severity:** polish
- **Where:** find panel, a decision among the matches · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `palette-marks`
- **What a person sees:** Plans and reports lead with the project's tile "CL"; the decision "fix-relay asks for a waiver" of the same project shows only the diamond.
- **Why it is wrong:** components-identity.adoc:57: "For every other kind, the project's mark alone and then the kind icon". The match names no project in words either.
- **Picture:** `palette-marks__1440__en__light.png`
- **Proposed change:** The project's tile before the diamond.
- **Old id:** none

### WR2-302 · notice above the view after the live connection is lost

- **Dimension:** consistency · **Severity:** polish
- **Where:** notice above the view after the live connection is lost · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `stream-offline`
- **What a person sees:** The notice is a line in the normal text colour on the page's ground, without a sign. It looks like a heading of the page.
- **Why it is wrong:** components.adoc:503 sets the block "in the danger role"; the large form (row `waits-failed`) carries the red sign.
- **Picture:** `stream-offline__390__de__dark.png`
- **Proposed change:** The red sign before the sentence, as in the large form.
- **Old id:** none

### WR2-303 · Process tab, inside execute

- **Dimension:** ambiguity · **Severity:** polish
- **Where:** Process tab, inside execute · **Width:** all but 390 · **Language:** both · **Theme:** both
- **Rows:** `plan-execute-open`
- **What a person sees:** A part carries a bare "3" under "running 6 min".
- **Why it is wrong:** plan-view-interaction.adoc:75 "where it holds leaf tasks, their count"; a figure without its word can be anything.
- **Picture:** `plan-execute-open__1440__en__light.png`
- **Proposed change:** Write "3 tasks".
- **Old id:** none

### WR2-304 · Plan and task

- **Dimension:** consistency · **Severity:** polish
- **Where:** Plan and task · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `plan`, `plan-running`, `plan-phase-init`, `plan-phase-refine`, `plan-phase-outline`, `plan-phase-plan`, `plan-phase-execute`, `plan-phase-sanity-check`, `plan-phase-finalize`, `plan-loopback`, `plan-nested-3-deep`, `plan-new-version`, `plan-tokens-complete`, `plan-tokens-none`, `plan-tokens-not-measured`, `plan-pruned-lane`, `task-failed-tool`, `task-off-track`, `task-running`, `plan-node`, `plan-storage-v2`, `plan-session-log`, `plan-tokens`, `plan-execute-open`, `plan-node-refine`, `task-no-activity`, `control-ready`, `control-pause-withdrawn`
- **What a person sees:** "Open ›", "Back to Fix Relay Transport" and the tool names "read", "bash" are in brand violet.
- **Why it is wrong:** components-tags.adoc:323 keeps the violet for the primary act, the focus ring and the selected item; components.adoc:244 "never brand-coloured" for links.
- **Picture:** `task-running__1440__en__light.png`
- **Proposed change:** Use the text colour; tool names keep their weight only.
- **Old id:** none

### WR2-305 · /plans/…/tasks/…, the plan's column

- **Dimension:** completeness · **Severity:** polish
- **Where:** /plans/…/tasks/…, the plan's column · **Width:** 1440, 1024 · **Language:** both · **Theme:** both
- **Rows:** `task-failed-tool`, `task-off-track`, `task-ended`, `task-running`, `task-no-activity`
- **What a person sees:** No part is marked as the one the open task belongs to.
- **Why it is wrong:** components-tags.adoc:323 "the selected item"; every other list marks what is open.
- **Picture:** `task-running__1440__en__light.png`
- **Proposed change:** Select the part of the open task.
- **Old id:** none

### WR2-306 · Intent tab, criteria

- **Dimension:** consistency · **Severity:** polish
- **Where:** Intent tab, criteria · **Width:** 1440 · **Language:** both · **Theme:** both
- **Rows:** `plan-intent`
- **What a person sees:** The verdicts end at two right edges, 1403 and 1416 px.
- **Why it is wrong:** components-tags.adoc:102 one fixed place for the state.
- **Picture:** `plan-intent__1440__en__light.png`
- **Proposed change:** Align all verdicts to one edge.
- **Old id:** none

### WR2-307 · Intent of plans and epics

- **Dimension:** bugs · **Severity:** polish
- **Where:** Intent of plans and epics · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `plan-intent`, `plan-intent-relay-metrics`, `plan-intent-relay-auth-v2`, `epic-intent`
- **What a person sees:** Paths break after "pm-" and inside "ja/va"; lists have no space after the comma: "relay,2 · Keep", "AC-001,AC-004".
- **Why it is wrong:** Rule: a path is broken at its slashes; compare the task's activity, which shortens in the middle.
- **Picture:** `epic-intent__1024__en__dark.png`
- **Proposed change:** Break paths at slashes only and put a space after each comma.
- **Old id:** none

### WR2-308 · Head of an epic

- **Dimension:** consistency · **Severity:** polish
- **Where:** Head of an epic · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `epic`, `epic-intent`, `epic-landings`, `epic-reviews`, `epic-events`, `epic-running-work`, `epic-plan-in-place`, `epic-more`, `epic-tokens-split`, `epic-filter`, `review`, `epic-findings`, `epic-watches`, `epic-automatic-off`, `report-0144`
- **What a person sees:** "Next plan: relay-reconnect-metrics" stands twice, as text and right below as button. On the phone the German button is cut at "relay-reconnect…"; at 768 in English the long button pushes "…" alone to a second line.
- **Why it is wrong:** components-tags.adoc:298 (no fact twice in one place).
- **Picture:** `epic__1440__en__light.png`
- **Proposed change:** Keep the button, drop the text; let the button wrap on the phone.
- **Old id:** none

### WR2-309 · Head of the epic relay-hardening

- **Dimension:** consistency · **Severity:** polish
- **Where:** Head of the epic relay-hardening · **Width:** 1440 · **Language:** both · **Theme:** both
- **Rows:** `epic`, `epic-intent`, `epic-landings`, `epic-reviews`, `epic-events`, `epic-running-work`, `epic-plan-in-place`, `epic-more`, `epic-tokens-split`, `epic-filter`
- **What a person sees:** Its acts stand below the head at the left; those of the other epics and of plans stand at the right of the title.
- **Why it is wrong:** interaction-affordances.adoc:123 "at the right of its head"; row epic-tokens.
- **Picture:** `epic__1440__en__light.png`
- **Proposed change:** Keep the bar at the right, shorten the long act or move acts into the menu.
- **Old id:** none

### WR2-310 · /epics/relay-hardening?tab=landings

- **Dimension:** bugs · **Severity:** polish
- **Where:** /epics/relay-hardening?tab=landings · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `epic-landings`
- **What a person sees:** "Landings alongside the epic" is glued to the rule above, the sentence about the missing analysis to the box above. The job reads "remediation.ci-failure · done", also in German.
- **Why it is wrong:** Rows epic-reviews and epic-events keep a distance before a heading; the job's text is served raw.
- **Picture:** `epic-landings__1440__en__light.png`
- **Proposed change:** Use the distance of the other tabs; show the job by a name from the catalogue.
- **Old id:** none

### WR2-311 · Decomposition, a check that fails

- **Dimension:** consistency · **Severity:** polish
- **Where:** Decomposition, a check that fails · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `decomposition`, `decomposition-add`, `decomposition-edit`, `epic-decompose-again`
- **What a person sees:** The reason stands twice in each card and once more in the banner; the mark and the red dot say the same.
- **Why it is wrong:** components-tags.adoc:298 (no repeated fact); starting-work.adoc:220 one mark with the reason.
- **Picture:** `decomposition__1440__en__light.png`
- **Proposed change:** One mark with its reason on the plan concerned.
- **Old id:** none

### WR2-312 · Acts in German

- **Dimension:** consistency · **Severity:** polish
- **Where:** Acts in German · **Width:** all · **Language:** de · **Theme:** both
- **Rows:** `overview`, `overview-by-epic`, `overview-project`, `overview-running-work`, `overview-setup-only`, `overview-plan-ending`, `overview-needs-changed`, `overview-needs-resolved`, `work-long-list`, `work-twenty-running`, `marks-overview`, `plan-changes-unavailable`, `plan-waiting`, `epic-platform-setup`, `decomposition-lens`, `overview-row-menu`, `plan-tokens`, `overview-filter-match`
- **What a person sees:** "Einen Pull Request übernehmen", "Die Epics öffnen", "Entscheidung öffnen" and "Aufschlüsselung ausblenden" are infinitives beside "Starte den Plan".
- **Why it is wrong:** Settled decision of the operator: German acts are du-imperatives.
- **Picture:** `overview__390__de__dark.png`
- **Proposed change:** "Übernimm einen Pull Request", "Öffne die Epics", "Öffne die Entscheidung", "Blende die Aufschlüsselung aus".
- **Old id:** none

### WR2-313 · Epic, tab Intent, "Sources"

- **Dimension:** completeness · **Severity:** polish
- **Where:** Epic, tab Intent, "Sources" · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `epic-intent`, `start-showroom`, `start-chat`, `start-documents`, `start-recipe-chosen`, `source-local-added`, `source-ready`, `start-entry-continue`, `pr-flagged`, `local-captured`, `recipe-audit`
- **What a person sees:** The sources are two lines "2 documents" and "1 issue": how many, not which, and no link. In German they stay English. The mock serves these words.
- **Why it is wrong:** epic-view.adoc:64 "the sources at its top, as stored".
- **Picture:** `epic-intent__768__de__light.png`
- **Proposed change:** Name each document and issue with its link; let the client write the counts.
- **Old id:** none

### WR2-314 · Running work, filter with matches

- **Dimension:** ambiguity · **Severity:** polish
- **Where:** Running work, filter with matches · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `overview-filter-match`
- **What a person sees:** "relay" gives "2 matches", but four rows stay: the two side jobs under "Alongside" do not contain the word.
- **Why it is wrong:** view-density-and-filtering.adoc:127 "Group headings follow their items: a project, epic, or workstream with no match disappears".
- **Picture:** `overview-filter-match__1440__en__light.png`
- **Proposed change:** Filter the side jobs too, or place them so that the field clearly does not cover them.
- **Old id:** none

### WR2-315 · Ended task and ended plan

- **Dimension:** ambiguity · **Severity:** polish
- **Where:** Ended task and ended plan · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `plan-ended`, `task-ended`, `epic-plan-row-open`, `task-no-activity`
- **What a person sees:** Finished work speaks as if it went on: "No activity entries yet." and "18 k tokens so far" on a task that is done, "tokens so far" on a plan that has ended.
- **Why it is wrong:** The row of the same task in the plan says "No activity recorded" (plan-view-interaction.adoc:233). "Yet" and "so far" promise more to come.
- **Picture:** `task-no-activity__1440__en__light.png`
- **Proposed change:** For ended work say "No activity recorded" and "18 k tokens".
- **Old id:** none

### WR2-316 · costly or irreversible decision

- **Dimension:** ux · **Severity:** polish
- **Where:** costly or irreversible decision · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `decision-q-009`, `decision-q-015`, `decision-answered-elsewhere`, `decision-decided`, `decision-answered-open`, `decision-withdrawn`
- **What a person sees:** "Show the recommendation" and its sentence stand above the options.
- **Why it is wrong:** decisions.adoc:93 "the options first, then the recommendation on request".
- **Picture:** `decision-q-009__1440__en__light.png`
- **Proposed change:** Put the disclosure below the options.
- **Old id:** none

### WR2-317 · waiver request

- **Dimension:** consistency · **Severity:** polish
- **Where:** waiver request · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `decision-wr-2`, `decision-wr-3`
- **What a person sees:** The heading starts in lower case with the kind word: "plan fix-relay asks for a waiver". Its labels end in a colon, the evidence below has none; "Seine Begründung:" pushes its value out of the column.
- **Why it is wrong:** decisions.adoc:162 "fix-relay asks for a waiver"; every other heading of a decision starts with a capital.
- **Picture:** `decision-wr-2__1024__de__light.png`
- **Proposed change:** Use the plan's title, one style of labels, one column width.
- **Old id:** none

### WR2-318 · own words

- **Dimension:** ambiguity · **Severity:** polish
- **Where:** own words · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `decision-own-words`
- **What a person sees:** "In my own words" stands twice in a row, as button and as label. The act is called "Read back", in German "Zurücklesen", which does not say what happens.
- **Why it is wrong:** Named rule: a label says what the act does. The design speaks of the client showing what it understood (decisions.adoc:113).
- **Picture:** `decision-own-words__768__de__light.png`
- **Proposed change:** Name the act by its result, for example "Show what was understood".
- **Old id:** none

### WR2-319 · option cards at 1440

- **Dimension:** ux · **Severity:** polish
- **Where:** option cards at 1440 · **Width:** 1440 · **Language:** both · **Theme:** both
- **Rows:** `decision-q-012`, `decision-answered-open`, `decision-320`, `decision-read-back`
- **What a person sees:** "recommended" takes half of the card's first line; the label breaks into three lines: "At the first / start of the / new release". With two options the third column stays empty.
- **Why it is wrong:** Named rule: the label is what is chosen and goes first; at 1024 and 390 it fits on one line.
- **Picture:** `decision-q-012__1440__en__light.png`
- **Proposed change:** Put the mark below the label and let two options share the width.
- **Old id:** none

### WR2-320 · phase and role in rows and heads

- **Dimension:** ambiguity · **Severity:** polish
- **Where:** phase and role in rows and heads · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `decisions-running-work`, `decisions`, `decision-q-007`, `decision-q-009`, `decision-q-012`, `decision-q-031`, `decision-wr-2`, `decision-wr-3`, `decision-q-015`, `decision-q-016`, `decision-own-words`, `decision-chosen`, `decision-answered-open`, `decision-later`, `report-0146`
- **What a person sees:** "outline · outline": phase and role have the same word and no label.
- **Why it is wrong:** Named rule: two values that can be equal need a name each.
- **Picture:** `decision-q-012__1440__en__light.png`
- **Proposed change:** Say "asked by outline" for the role.
- **Old id:** none

### WR2-321 · long German act in the hold dialogs

- **Dimension:** ux · **Severity:** polish
- **Where:** long German act in the hold dialogs · **Width:** 390 · **Language:** de · **Theme:** both
- **Rows:** `hold-abort`
- **What a person sees:** "Brich den Plan wegen der Integritätssperre ab…" is wider than the dialog's content and reaches 6 px out to the left.
- **Why it is wrong:** Every other control keeps the dialog's margin.
- **Picture:** `hold-abort__390__de__dark.png`
- **Proposed change:** Shorten to "Brich den Plan ab…"; the title already names the reason.
- **Old id:** none

### WR2-322 · radio buttons and check boxes in dialogs

- **Dimension:** consistency · **Severity:** polish
- **Where:** radio buttons and check boxes in dialogs · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `pause-confirm`, `plan-cancel-confirm`, `epic-cancel-confirm`, `onb-auto-consent`, `onb-harness-consent`, `onb-harness-probe-consent`, `onb-harness-add-consent`, `onb-catalogue-consent`, `onb-roles-consent`, `onb-roles-speech-consent`, `onb-store-choose`, `onb-store-consent`, `onb-providers-consent`, `onb-github-consent`, `onb-sonar-consent`, `onb-providers-verify-consent`, `onb-language-reconfigure`, `onb-harness-reconfigure-consent`
- **What a person sees:** The chosen radio is bright blue; everywhere else the app is violet. In the dark theme the empty boxes are light grey-brown.
- **Why it is wrong:** Rows decision-chosen and every rail (theme choice) show the violet radio.
- **Picture:** `pause-confirm__1440__en__light.png`
- **Proposed change:** Use the app's accent colour for native controls.
- **Old id:** none

### WR2-323 · common files allowed at 0

- **Dimension:** ambiguity · **Severity:** polish
- **Where:** common files allowed at 0 · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `epic-settings`, `epic-common-files`
- **What a person sees:** "a plan starts beside a running one only while they share at most no file", "solange sie höchstens keine Datei teilen". In the small dialog the title is repeated as the field's label.
- **Why it is wrong:** Named rule: a sentence has to read as language; "at most no" does not.
- **Picture:** `epic-common-files__1440__en__light.png`
- **Proposed change:** For 0: "only while they share no file"; label "Files".
- **Old id:** none

### WR2-324 · spaces in the chat

- **Dimension:** consistency · **Severity:** polish
- **Where:** spaces in the chat · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `chat-plan`, `chat-epic`, `chat-ended`, `chat-reply`, `chat-decision`, `chat-new`, `chat-answered`, `chat-reply-lost`, `chat-reply-too-long`, `chat-not-sent`, `chat-other-device`, `chat-accepted`, `chat-rejected`, `chat-composer-reference`, `chat-composer-long`, `decision-chat`, `start-chat-open`, `report-chat`
- **What a person sees:** "Hide the chat" stands alone in a row of 90 px above the head, not in it. Under every turn 40 to 60 px are empty, inside the grey bubble too. The arrow and the square of the send button sit left of its middle.
- **Why it is wrong:** chat.adoc:44 draws "[Hide the chat] [New chat]" side by side in the head.
- **Picture:** `chat-epic__390__de__dark.png`
- **Proposed change:** Both acts in the head, no reserved row under a turn, icon in the middle.
- **Old id:** none

### WR2-325 · chat of a decision

- **Dimension:** consistency · **Severity:** polish
- **Where:** chat of a decision · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `chat-decision`, `decision-chat`
- **What a person sees:** The chat's head says "Q-007" and again "decision Q-007", never "Resolve rebase conflict". Beside the open chat the line says "Open the chat" and the button "Chat about it first".
- **Why it is wrong:** chat.adoc:69: the head shows "the subject's KindMark and title"; the trail and the decision use the title.
- **Picture:** `chat-decision__1440__en__light.png`
- **Proposed change:** Title in the head; leave "Open the chat" out while it is open.
- **Old id:** none

### WR2-326 · card of a proposed change

- **Dimension:** completeness · **Severity:** polish
- **Where:** card of a proposed change · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `chat-plan`, `chat-decision`, `chat-answered`, `chat-reply-lost`, `chat-reply-too-long`, `chat-not-sent`, `chat-other-device`, `chat-composer-reference`, `chat-composer-long`, `decision-chat`, `report-chat`
- **What a person sees:** "a test per transport" stands as a turn and again in the card right below it. That the epic is told is missing on the card.
- **Why it is wrong:** chat.adoc:61 "Its epic relay-hardening is told [Reject] [Accept]".
- **Picture:** `chat-plan__1440__en__light.png`
- **Proposed change:** Show the summary once, add the line of the epic.
- **Old id:** none

### WR2-327 · review of the watches

- **Dimension:** ambiguity · **Severity:** polish
- **Where:** review of the watches · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `epic-watches`
- **What a person sees:** With everything decided one item says "watch", the other "kept". The right half holds only "Choose an item", and "Accept the remaining 0 proposals" is still there in grey.
- **Why it is wrong:** Named rule: one word for one state; both items stay watches.
- **Picture:** `epic-watches__1440__en__light.png`
- **Proposed change:** One word for a kept watch, open the first item, hide the act at 0.
- **Old id:** none

### WR2-328 · what the role knows

- **Dimension:** consistency · **Severity:** polish
- **Where:** what the role knows · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `chat-plan`, `chat-epic`, `chat-ended`, `chat-reply`, `chat-decision`, `chat-new`, `chat-answered`, `chat-reply-lost`, `chat-reply-too-long`, `chat-not-sent`, `chat-other-device`, `chat-accepted`, `chat-rejected`, `chat-composer-reference`, `chat-composer-long`, `decision-chat`, `start-chat-open`, `report-chat`
- **What a person sees:** "as of 12:00:00", "Stand 20:35:12": the only times of the app with seconds beside times like "16:02".
- **Why it is wrong:** chat.adoc:182 "version 7 · as of 10:42".
- **Picture:** `chat-new__1440__en__light.png`
- **Proposed change:** Show the time without seconds.
- **Old id:** none

### WR2-329 · facts of a finding

- **Dimension:** consistency · **Severity:** polish
- **Where:** facts of a finding · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `epic-findings`, `epic-findings-drop`, `epic-findings-edit`, `epic-findings-promote`, `review-untrusted`
- **What a person sees:** The text of "Rules" starts 8 px lower than its label and has a line under it, "Origin" and "Proposal" have neither. The cards at the left have a border and a line below as well.
- **Why it is wrong:** Named rule: rows of one list share one alignment.
- **Picture:** `epic-findings__1440__en__light.png`
- **Proposed change:** Same line and distance for all facts; no line under a bordered card.
- **Old id:** none

### WR2-330 · chat after Accept

- **Dimension:** ambiguity · **Severity:** polish
- **Where:** chat after Accept · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `chat-accepted`
- **What a person sees:** Two lines say the same: "applies after the current task" and "Revision from the chat queued · applies after TASK-3". That it was accepted is not said. At 1440 the line and the card stand side by side, below that one over the other.
- **Why it is wrong:** chat.adoc:107 "accepted: applies after the current task"; row chat-rejected does say "rejected: nothing changed".
- **Picture:** `chat-accepted__1440__en__light.png`
- **Proposed change:** One line with the word: "accepted: applies after TASK-3", with "Open it".
- **Old id:** none

### WR2-331 · /projects, star

- **Dimension:** ambiguity · **Severity:** polish
- **Where:** /projects, star · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `projects`, `projects-explorer`, `projects-ready`, `projects-attention`, `project-sorted-used`
- **What a person sees:** A marked favourite differs from an unmarked one only by a small star inside the star and a light tint.
- **Why it is wrong:** project-explorer.adoc:36 marked ★, unmarked ☆.
- **Picture:** `projects-explorer__1440__en__light.png`
- **Proposed change:** Fill the star when it is marked.
- **Old id:** none

### WR2-332 · /projects, heading Favourites

- **Dimension:** ux · **Severity:** polish
- **Where:** /projects, heading Favourites · **Width:** 390 · **Language:** both · **Theme:** both
- **Rows:** `projects`, `projects-explorer`, `projects-ready`, `projects-attention`, `projects-long-id`, `project-row-menu`, `project-row-menu-setup`, `project-sorted-used`, `report-0131`
- **What a person sees:** The hint "Ziehe einen Favoriten … oder drücke Alt mit den Pfeiltasten" takes three lines on the phone and names keys a phone does not have.
- **Why it is wrong:** Row projects, 390 de.
- **Picture:** `projects__390__de__dark.png`
- **Proposed change:** On the phone leave the hint out.
- **Old id:** none

### WR2-333 · /projects without a project

- **Dimension:** ambiguity · **Severity:** polish
- **Where:** /projects without a project · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `projects-empty`
- **What a person sees:** The sentence says "+ add a project starts one", in German "Mit + add legst du eines an."; the button is called "Add a project" / "Füge ein Projekt hinzu".
- **Why it is wrong:** Row projects-empty: sentence and button beside each other.
- **Picture:** `projects-empty__390__de__dark.png`
- **Proposed change:** Name the button as it is written, in both languages.
- **Old id:** none

### WR2-334 · /projects/{id}, head

- **Dimension:** consistency · **Severity:** polish
- **Where:** /projects/{id}, head · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `project`, `project-setup`, `project-core`, `project-no-plans`, `project-unenrolled`, `project-onboarding-digest`, `project-more`
- **What a person sees:** "Setup" stands as a button and as a tab right below it. On a released project "Ended work" stands twice.
- **Why it is wrong:** Row project-unenrolled 1440: "Ended work" in the head and under the list.
- **Picture:** `project-unenrolled__1440__en__light.png`
- **Proposed change:** Drop the button where the tab is in sight.
- **Old id:** none

### WR2-335 · /projects/{id}, head on narrow windows

- **Dimension:** ux · **Severity:** polish
- **Where:** /projects/{id}, head on narrow windows · **Width:** 1024|768|390 · **Language:** both · **Theme:** both
- **Rows:** `project`, `project-setup`, `project-core`, `project-plan-marshall-setup`, `project-no-plans`, `project-unenrolled`, `project-attention-setup`, `project-more`, `report-0131`
- **What a person sees:** The star (390, 1024) or "⋯" (768 German) falls alone onto a line of its own.
- **Why it is wrong:** Row project-core 1024.
- **Picture:** `project-core__1024__en__dark.png`
- **Proposed change:** Keep the star beside the name and "⋯" beside the first act.
- **Old id:** none

### WR2-336 · /projects/onboarding, step bar

- **Dimension:** consistency · **Severity:** polish
- **Where:** /projects/onboarding, step bar · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `project-onboarding`, `project-add`, `project-onboarding-run`, `project-setup-identity`, `project-onboarding-run-showroom`, `project-setup-done`
- **What a person sees:** The ten steps wrap to two or three lines, each step with its own short underline, inside a white band. On the phone the bar ends after step 4 with a fade; "Schritt 2 von 10" helps there.
- **Why it is wrong:** Row project-onboarding 768 de: three lines.
- **Picture:** `project-setup-done__768__de__light.png`
- **Proposed change:** No underline per step once the bar wraps.
- **Old id:** VA-29

### WR2-337 · /start, card frame

- **Dimension:** consistency · **Severity:** polish
- **Where:** /start, card frame · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `sources-git`, `sources-lessons`, `start`, `start-project`, `start-choice`, `start-recipe`, `start-refused`, `start-epic-adopt`, `source-started`, `epic-started`
- **What a person sees:** A rule runs along the top of the card with nothing above it, or along the bottom with nothing below. "from sources / a recipe" has only a lone "⋯" in the foot. On the started card "Back to the project" stands indented in the body, "Follow it" in the foot.
- **Why it is wrong:** components.adoc:430 a card has "an optional head that carries the title"; the sources card has head and foot filled.
- **Picture:** `source-started__1440__en__light.png`
- **Proposed change:** Draw a rule only where head or foot hold something; put both ways on into the foot.
- **Old id:** VA-32

### WR2-338 · /entries/{id}, list of sources

- **Dimension:** consistency · **Severity:** polish
- **Where:** /entries/{id}, list of sources · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `start-showroom`, `start-documents`, `start-issue-failed`, `start-lesson`, `start-rate-limited`, `start-unscreened`, `source-pr-added`, `pr-taken`, `pr-not-open`, `pr-flagged`
- **What a person sees:** Small repeats: "untrusted" as a tag and again in "1 changed file · untrusted"; "rate limited until 20 Oct, 16:40" followed by "20 Oct, 16:40". A failed source has a black cross and a grey cause, so it looks almost like a stored one.
- **Why it is wrong:** Rows source-pr-added, start-rate-limited, start-issue-failed. The text "· untrusted" itself is the design's (starting-work.adoc:125).
- **Picture:** `start-rate-limited__768__en__dark.png`
- **Proposed change:** Say each fact once; the cause of a failure in the colour of a failure.
- **Old id:** none

### WR2-339 · /projects, filter in use

- **Dimension:** bugs · **Severity:** polish
- **Where:** /projects, filter in use · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `project-filter-none`, `project-filter-match`
- **What a person sees:** The focus ring of the filter field is cut at its left edge, on the phone at both edges.
- **Why it is wrong:** Row project-filter-none 1024 and 390.
- **Picture:** `project-filter-none__1024__en__dark.png`
- **Proposed change:** Leave room for the ring.
- **Old id:** none

### WR2-340 · /entries/{id}, issue of another repository

- **Dimension:** consistency · **Severity:** polish
- **Where:** /entries/{id}, issue of another repository · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `source-grant`, `source-grant-refused`
- **What a person sees:** The answers read "No", "for this project", "this time": two start in lower case, all other buttons do not. After "No" the field is red with "not granted", as if something went wrong.
- **Why it is wrong:** starting-work.adoc:92 names the three answers and the cause; the spelling of buttons follows every other dialog.
- **Picture:** `source-grant__1440__en__light.png`
- **Proposed change:** "Only this time", "For this project"; after "No": "You did not allow reading cuioss/cui-http."
- **Old id:** none

### WR2-341 · /entries/{id}, adopting an epic

- **Dimension:** consistency · **Severity:** polish
- **Where:** /entries/{id}, adopting an epic · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `start-epic-adopt`
- **What a person sees:** Each epic is a box inside the card. Of two equal offers the first is filled, as if it were the better one.
- **Why it is wrong:** components.adoc:430 "A card inside a card is refused: a nested part draws a divider".
- **Picture:** `start-epic-adopt__1440__en__light.png`
- **Proposed change:** Two rows with dividers, both acts outlined.
- **Old id:** VA-30

### WR2-342 · /projects/{id}, Ended work on the phone

- **Dimension:** ux · **Severity:** polish
- **Where:** /projects/{id}, Ended work on the phone · **Width:** 390 · **Language:** both · **Theme:** both
- **Rows:** `project-ended`
- **What a person sees:** Three narrow columns: ids, outcome and time break into two or three lines, "Integritätssperr / e abgebrochen" inside the word. The rows have no plan or epic icon, the running ones above have.
- **Why it is wrong:** Row project-ended 390 de.
- **Picture:** `project-ended__390__de__dark.png`
- **Proposed change:** Name on line one; outcome and time on line two; the icon as in Running work.
- **Old id:** PLAN-259

### WR2-343 · /start, project not ready

- **Dimension:** consistency · **Severity:** polish
- **Where:** /start, project not ready · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `start-refused`
- **What a person sees:** The heading "Sources" stands over a refusal. The act is called "Continue the project's onboarding"; the project page calls it "Continue the setup".
- **Why it is wrong:** starting-work.adoc:24 names this act; project-explorer.adoc:99 names the other. Two names for one way.
- **Picture:** `start-refused__1440__en__light.png`
- **Proposed change:** Heading "This project is not ready yet"; one name for the act in both places.
- **Old id:** none

### WR2-344 · /projects/onboarding

- **Dimension:** consistency · **Severity:** polish
- **Where:** /projects/onboarding · **Width:** all · **Language:** en · **Theme:** both
- **Rows:** `project-onboarding`, `project-add`, `project-onboarding-run`, `project-setup-identity`, `project-onboarding-run-showroom`, `project-setup-done`
- **What a person sees:** English mixes two words: "Set up a project", "Start the setup", but "Enter the checkout path on this machine to begin onboarding."
- **Why it is wrong:** Row project-setup-done: title, sentence and button on one card. German says "Einrichtung" throughout.
- **Picture:** `project-setup-done__1440__en__light.png`
- **Proposed change:** "… to begin the setup."
- **Old id:** none

### WR2-345 · /entries/{id}, chat beside the sources

- **Dimension:** ux · **Severity:** polish
- **Where:** /entries/{id}, chat beside the sources · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `start-chat-open`
- **What a person sees:** One proposal is announced four times: "An addition to the description" as a turn and in the card, "Change to the description" as its title and in the bar above the field. "Chat" still stands beside the open chat. At 1440 the chat touches the card.
- **Why it is wrong:** Row start-chat-open 1440 and 768.
- **Picture:** `start-chat-open__1440__en__light.png`
- **Proposed change:** Drop the turn before the card; hide or mark "Chat" while it is open; a gap between card and chat.
- **Old id:** none

### WR2-346 · start screen, list of steps

- **Dimension:** consistency · **Severity:** polish
- **Where:** start screen, list of steps · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `onb-onboard-mode`
- **What a person sees:** The list touches the left edge of its grey box; the other three sides have room.
- **Why it is wrong:** Every other box of the onboarding has the same room on all sides (row onb-onboard-summary).
- **Picture:** `onb-onboard-mode__1440__en__light.png`
- **Proposed change:** Give the box the same inner space at the left.
- **Old id:** none

### WR2-347 · lines above the acts or a section

- **Dimension:** consistency · **Severity:** polish
- **Where:** lines above the acts or a section · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `onb-harness-tokens-complete`, `onb-harness-tokens-partial`, `onb-harness-tokens-not-reported`, `onb-harness-blocked`, `onb-harness-probe-failed`, `onb-harness-none`, `onb-harness-unknown`, `onb-harness-add`, `onb-roles-review`, `onb-sonar-key`, `onb-providers-credentials`, `onb-onboard-summary`, `onb-roles-reconfigure`
- **What a person sees:** Two horizontal lines follow each other with nothing or only a gap between them.
- **Why it is wrong:** Other steps have one line there (row onb-store-choose).
- **Picture:** `onb-roles-review__1440__en__light.png`
- **Proposed change:** Draw one line.
- **Old id:** none

### WR2-348 · button "Einen Harness hinzufügen, der nicht gelistet ist"

- **Dimension:** bugs · **Severity:** polish
- **Where:** button "Einen Harness hinzufügen, der nicht gelistet ist" · **Width:** 390 · **Language:** de · **Theme:** both
- **Rows:** `onb-harness-none`, `onb-harness-unknown`
- **What a person sees:** The button is about 3 px wider than the content of its card.
- **Why it is wrong:** Other buttons end with the content (row onb-harness-blocked).
- **Picture:** `onb-harness-none__390__de__dark.png`
- **Proposed change:** Let the text wrap or shorten it.
- **Old id:** none

### WR2-349 · dictation, local model

- **Dimension:** consistency · **Severity:** polish
- **Where:** dictation, local model · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `onb-roles-speech`
- **What a person sees:** "not looked for yet"/"noch nicht gesucht" starts at the left edge, below and left of the text it belongs to.
- **Why it is wrong:** onboarding-steps-4-7.adoc:96: the state stands in the row of the method.
- **Picture:** `onb-roles-speech__1440__en__light.png`
- **Proposed change:** Indent it with the row's text.
- **Old id:** none

### WR2-350 · later runs, place of "Back to the settings"

- **Dimension:** consistency · **Severity:** polish
- **Where:** later runs, place of "Back to the settings" · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `onb-language-reconfigure`, `onb-harness-reconfigure`, `onb-catalogue-reconfigure`, `onb-providers-reconfigure`
- **What a person sees:** On Language, Harnesses, Models and Providers the way back has a line and a row of its own below the act; on Roles, Credentials and Plans it stands on the act's row.
- **Why it is wrong:** machine-settings.adoc #documents and #cleanup: way back left, act right, on one row.
- **Picture:** `onb-language-reconfigure__1440__en__light.png`
- **Proposed change:** One row for both everywhere.
- **Old id:** none

### WR2-351 · later runs, sentence under the heading

- **Dimension:** ambiguity · **Severity:** polish
- **Where:** later runs, sentence under the heading · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `onb-language-reconfigure`, `onb-harness-reconfigure`, `onb-catalogue-reconfigure`, `onb-roles-reconfigure`, `onb-store-reconfigure`, `onb-providers-reconfigure`, `onb-defaults-reconfigure`
- **What a person sees:** "How plans run runs again with the recorded values as the proposal" and the like: a sentence one reads twice. In German it is English too.
- **Why it is wrong:** Usability rule: plain sentences. The runtime sends the sentence.
- **Picture:** `onb-defaults-reconfigure__1440__en__light.png`
- **Proposed change:** "Change what you want. Your present values are filled in."
- **Old id:** none

### WR2-352 · Settings, Setup, documents

- **Dimension:** consistency · **Severity:** polish
- **Where:** Settings, Setup, documents · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `onb-settings-choose`, `set-settings-choose`, `set-settings-reduced-aspects`, `settings-setup`, `onb-settings-store-credential`, `onb-settings-verify-providers`, `onb-settings-conflict`, `onb-settings-withdraw`, `onb-settings-documents-mode`, `onb-settings-plan-defaults`, `onb-settings-cleanup-durations`, `onb-settings-record`, `set-language-reconfigure`, `set-harness-reconfigure-consent`, `set-harness-reconfigure`, `set-catalogue-reconfigure`, `set-roles-reconfigure`, `set-roles-speech`, `set-roles-speech-consent`, `set-roles-speech-check`, `set-roles-speech-write`, `set-store-reconfigure`, `set-settings-store-credential`, `set-settings-verify-providers`, `set-providers-verified`, `set-providers-reconfigure`, `set-defaults-reconfigure`, `settings-machine`
- **What a person sees:** The section's heading is a question: "How should documents be taken into a plan?"; all other sections have a statement.
- **Why it is wrong:** README.adoc:337 "A heading is a statement, not a question."
- **Picture:** `settings-setup__1440__en__light.png`
- **Proposed change:** "Documents taken into a plan".
- **Old id:** VA-46

### WR2-353 · Settings, Setup, "Design a unit"

- **Dimension:** bugs · **Severity:** polish
- **Where:** Settings, Setup, "Design a unit" · **Width:** 1440, 1024, 768 · **Language:** both · **Theme:** both
- **Rows:** `onb-settings-choose`, `set-settings-choose`, `set-settings-reduced-aspects`, `settings-setup`, `onb-settings-store-credential`, `onb-settings-verify-providers`, `onb-settings-conflict`, `onb-settings-withdraw`, `onb-settings-documents-mode`, `onb-settings-plan-defaults`, `onb-settings-cleanup-durations`, `onb-settings-record`, `set-language-reconfigure`, `set-harness-reconfigure-consent`, `set-harness-reconfigure`, `set-catalogue-reconfigure`, `set-roles-reconfigure`, `set-roles-speech`, `set-roles-speech-consent`, `set-roles-speech-check`, `set-roles-speech-write`, `set-store-reconfigure`, `set-settings-store-credential`, `set-settings-verify-providers`, `set-providers-verified`, `set-providers-reconfigure`, `set-defaults-reconfigure`, `settings-failed`, `settings-machine`
- **What a person sees:** The outlined button runs over the whole page and ends 16 px before the lines above it. All other acts are as wide as their text.
- **Why it is wrong:** Other views and the row's own lines end at the page's right edge.
- **Picture:** `settings-setup__1440__en__light.png`
- **Proposed change:** A button as wide as its text.
- **Old id:** none

### WR2-354 · Settings, Retention, line beside the acts

- **Dimension:** bugs · **Severity:** polish
- **Where:** Settings, Retention, line beside the acts · **Width:** 768 · **Language:** mostly de · **Theme:** both
- **Rows:** `settings-retention`
- **What a person sees:** "Noch nichts geändert." is squeezed onto three lines beside the two wide buttons, in English onto two.
- **Why it is wrong:** The same line stands on one line in every other width.
- **Picture:** `settings-retention__768__de__light.png`
- **Proposed change:** Put the sentence above the buttons when the row is too narrow.
- **Old id:** none

### WR2-355 · /reports, report rows

- **Dimension:** ux · **Severity:** polish
- **Where:** /reports, report rows · **Width:** 1440 · **Language:** both · **Theme:** both
- **Rows:** `reports`, `reports-unread`, `reports-all-read`, `report-0142`, `report-row-menu`, `report-text`
- **What a person sees:** "Show the details" takes a line of its own at the lower left, "⋯" stands at the upper right. Each report is about 117 px high at 1440, although its text fills one line and a half.
- **Why it is wrong:** view-layouts.adoc:16-28 puts "[Show the details] [⋯ Report actions]" beside each other at the end of the row.
- **Picture:** `reports-unread__1440__en__light.png`
- **Proposed change:** Put the act beside "⋯" in the row.
- **Old id:** none

### WR2-356 · /reports, head of the list

- **Dimension:** consistency · **Severity:** polish
- **Where:** /reports, head of the list · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `reports`, `reports-unread`, `report-0142`, `report-0139`, `report-raw`, `report-row-menu`, `report-text`, `reports-filtered`
- **What a person sees:** The count of unread reports floats between title and button at 1440, stands at the right beside an open report and under the title in German at 1024. The button moves with it. "Mark all shown read" is also there when no report is unread.
- **Why it is wrong:** view-layouts.adoc:16-19 "Reports · 5 unread reports" as one head line; compare reports-empty, where the act is left out.
- **Picture:** `report-0139__1440__en__light.png`
- **Proposed change:** Join the count to the title and show the button only while something is unread.
- **Old id:** none

### WR2-357 · /reports, a report with a longer text

- **Dimension:** ambiguity · **Severity:** polish
- **Where:** /reports, a report with a longer text · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `reports-unread`, `report-raw`, `report-row-menu`, `report-text`
- **What a person sees:** "Show the text" / "Text anzeigen" stands centred in plain letters under a text that starts at the left. It looks like a remark, not like an act.
- **Why it is wrong:** interaction-affordances.adoc: an act must look like one; the button "Show the details" right below it has a border. WCAG 1.4.1 and the usual rule of visible affordance.
- **Picture:** `report-raw__1440__en__light.png`
- **Proposed change:** Set it at the left below the text and in the look of the other small acts.
- **Old id:** none

### WR2-358 · /reports, group "This machine"

- **Dimension:** correctness · **Severity:** polish
- **Where:** /reports, group "This machine" · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `reports`, `report-0142`
- **What a person sees:** The report "Cleanup is due: 12 candidates from 3 projects" stands under "This machine" but carries the path "pm-mcp-clients", as if it belonged to that project.
- **Why it is wrong:** reports.adoc:145 keeps reports of the machine in their own group whatever project the wire names; the cleanup is for three projects.
- **Picture:** `reports__1440__en__light.png`
- **Proposed change:** Leave the path out for a report of the machine.
- **Old id:** none

### WR2-359 · /reports, time of a report

- **Dimension:** ambiguity · **Severity:** polish
- **Where:** /reports, time of a report · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `reports`, `reports-unread`, `reports-all-read`, `report-0142`, `report-raw`, `report-row-menu`, `report-text`, `reports-filtered`
- **What a person sees:** Every row says "2 months ago", though the reports are hours and a day apart. One row mixes both forms: "2 months ago · sent 16 Oct, 11:40".
- **Why it is wrong:** reports.adoc:110 gives near times in words ("today 11:20", "3 d ago"); for older ones a date is the usual rule and other views show "16 Oct, 13:20" (completion-landed).
- **Picture:** `reports-unread__1440__en__light.png`
- **Proposed change:** Show the date and time once a report is older than a week.
- **Old id:** none

### WR2-360 · completion report, Tokens

- **Dimension:** consistency · **Severity:** polish
- **Where:** completion report, Tokens · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `completion-landed`, `completion-failed`, `completion-aborted`, `report-0142`, `report-raw`
- **What a person sees:** Three forms for the same kind of figure: phases in mono type without a head row, roles and models in a table in the normal type, waste in mono again and larger. The tables repeat their heading as the first column ("By role" over "By role", "By model").
- **Why it is wrong:** Compare the tables of one card with each other; components.adoc uses the mono type for code and ids. A column is named after what is in it.
- **Picture:** `report-0142__1440__en__light.png`
- **Proposed change:** One table form and one type for all four parts; name the columns "Role" and "Model".
- **Old id:** none

### WR2-361 · cards of reports and of the completion report

- **Dimension:** bugs · **Severity:** polish
- **Where:** cards of reports and of the completion report · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `reports`, `reports-unread`, `reports-all-read`, `report-0142`, `report-0139`, `report-0120`, `completion-landed`, `completion-nothing`, `completion-aborted`, `completion-failed`, `report-raw`, `report-row-menu`, `report-text`, `reports-filtered`
- **What a person sees:** The last row of each card has a rule below it with nothing after it, a few px above the card's edge: two lines close together at the end of every card.
- **Why it is wrong:** A rule separates two rows. The groups of the cleanup page end without one (report-0145).
- **Picture:** `report-0142__1440__en__light.png`
- **Proposed change:** Leave the rule out after the last row.
- **Old id:** none

### WR2-362 · an opened completion report

- **Dimension:** consistency · **Severity:** polish
- **Where:** an opened completion report · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `report-0142`, `report-0139`, `completion-landed`, `completion-nothing`, `completion-aborted`, `completion-failed`, `report-0120`, `decision-answered-open`
- **What a person sees:** When a report opens, its title stands in a drawn box ("fix-relay" in violet); on the page that does not exist the box is blue. It looks like a field and vanishes after the next click (report-raw).
- **Why it is wrong:** components-tags.adoc:323 has one colour for the focus ring. A title that takes the focus by program is no control; WCAG 2.4.7 asks for the mark on controls reached by keyboard.
- **Picture:** `report-0142__1440__en__light.png`
- **Proposed change:** No box on a title that only takes the focus; one colour for all focus rings.
- **Old id:** none

### WR2-363 · /reports, filter field beside an opened report; on the phone in full width

- **Dimension:** ux · **Severity:** polish
- **Where:** /reports, filter field beside an opened report; on the phone in full width · **Width:** 390, 1024, 1440 · **Language:** both · **Theme:** both
- **Rows:** `report-0142`, `report-0139`, `report-0120`, `report-raw`
- **What a person sees:** The hint in the field is cut: "Filter by project, plan, subject, body, c", "Nach Projekt, Plan, Betreff, T".
- **Why it is wrong:** Same cause as WR2-289 in the find panel: a hint that does not fit says less than a short one.
- **Picture:** `report-0142__1440__en__light.png`
- **Proposed change:** Use a short hint ("Filter reports") when the column is narrow.
- **Old id:** none

### WR2-364 · /system, the newer version

- **Dimension:** consistency · **Severity:** polish
- **Where:** /system, the newer version · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `system-running`, `system`, `system-stop`, `system-restart`
- **What a person sees:** That 0.10.0 is available is told twice with the same two acts: in a banner above the cards and in the row Update of the first card.
- **Why it is wrong:** system.adoc:62-66 has one place for the version and what is newer. Two equal acts make a person look for the difference.
- **Picture:** `system-running__1440__en__light.png`
- **Proposed change:** Keep the row in the card; show the banner only while an upgrade runs.
- **Old id:** none

### WR2-365 · /system, rows of the cards

- **Dimension:** consistency · **Severity:** polish
- **Where:** /system, rows of the cards · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `system-running`, `system-draining`, `system-draining-signal`, `system-restarting`, `system`, `system-stopping`
- **What a person sees:** The values do not start on one line: "3 projects with running work" and the chips stand 13 px right of "4 running", and the longer label "Speicherbereich" pushes its value to the right.
- **Why it is wrong:** Labels and values of one card form two columns (Settings, tab Setup: all values start at 412 px).
- **Picture:** `system-running__1440__en__light.png`
- **Proposed change:** One fixed label column per card.
- **Old id:** none

### WR2-366 · /system, steps of an upgrade

- **Dimension:** ambiguity · **Severity:** polish
- **Where:** /system, steps of an upgrade · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `system-restarting`
- **What a person sees:** The step that is under way is written as done: a clock before "fetched" / "geholt".
- **Why it is wrong:** system.adoc:304-319: ticks for what is done, "waiting for …" for the step under way.
- **Picture:** `system-restarting__1440__de__light.png`
- **Proposed change:** Write "fetching" while it runs.
- **Old id:** none

### WR2-367 · /designer, a node of the flow

- **Dimension:** bugs · **Severity:** polish
- **Where:** /designer, a node of the flow · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `designer-validated`, `designer-place`, `designer-compare`, `designer-place-done`, `designer-composed`, `designer-place-project`
- **What a person sees:** The frame of the node has no left side; the box is open towards the line.
- **Why it is wrong:** The nodes of a plan's flow have all four sides (plan-nested-3-deep).
- **Picture:** `designer-validated__1440__en__light.png`
- **Proposed change:** Close the frame.
- **Old id:** none

### WR2-368 · /designer, list of units

- **Dimension:** ux · **Severity:** polish
- **Where:** /designer, list of units · **Width:** all; below 1440 in the opened drawer · **Language:** both · **Theme:** both
- **Rows:** `designer-ready`, `designer-validated`, `designer-outline`, `designer-place`, `designer-compare`, `designer-unit-menu`, `designer-composed`, `designer-removed-done`, `designer-new-recipe`, `designer-remove-confirm`
- **What a person sees:** The code of a unit is cut: "landing.pu…", "git.c…". The list shows the full code nowhere.
- **Why it is wrong:** Codes are what a workflow text calls. G8 of the ledger names the same place; it now ends in "…" instead of a hard cut.
- **Picture:** `designer-ready__1440__en__light.png`
- **Proposed change:** Put the code on a line of its own.
- **Old id:** VA-20; G8 item: unit code cut at 1024

### WR2-369 · /designer, head

- **Dimension:** ambiguity · **Severity:** polish
- **Where:** /designer, head · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `designer-ready`, `designer-blocks`, `designer-about`, `designer-new-recipe`, `designer-paste`, `designer-template`, `designer-outline`, `designer-upload`, `designer-blocks-empty`, `designer-remove-confirm`, `designer-validated`, `designer-invalid`, `designer-unit-menu`, `designer-composed`, `designer-place-project`, `designer-removed-done`
- **What a person sees:** The head reads "checked against this machine's projects" before anything was checked, and the choice beside it repeats the words. With a unit open, choice and acts stand on a second line at the left, with a new recipe at the right of the first.
- **Why it is wrong:** process-designer.adoc layout: unit and level at the left, "checked against [select] [Validate] [Place…]" at the right.
- **Picture:** `designer-ready__1440__en__light.png`
- **Proposed change:** "Check against" as the label of the choice; one place for the acts.
- **Old id:** none

### WR2-370 · /designer, tab Building blocks

- **Dimension:** bugs · **Severity:** polish
- **Where:** /designer, tab Building blocks · **Width:** 1024, 1440 · **Language:** de · **Theme:** both
- **Rows:** `designer-blocks`
- **What a person sees:** "Füge ein" does not stand in one column: it moves 7 px from row to row and passes the edge of the list at git.commit_and_push.
- **Why it is wrong:** In English "Insert" stands at one place in every row.
- **Picture:** `designer-blocks__1440__de__dark.png`
- **Proposed change:** A fixed column for the act.
- **Old id:** none

### WR2-371 · /designer, start of a text

- **Dimension:** ambiguity · **Severity:** polish
- **Where:** /designer, start of a text · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `designer-new-recipe`, `designer-paste`
- **What a person sees:** After "A new recipe" the choice "Start from an installed unit" stays selected, and "A new recipe" itself looks like a unit in the list. "Open pasted text" can be pressed while the box is empty.
- **Why it is wrong:** The selected choice tells what is open. Other acts without input are grey (project-onboarding, "Start the setup").
- **Picture:** `designer-new-recipe__1440__en__light.png`
- **Proposed change:** Make the new recipe one of the choices; hold the act until there is text.
- **Old id:** none

### WR2-372 · /settings, Setup, "Workflow units of this machine"

- **Dimension:** correctness · **Severity:** polish
- **Where:** /settings, Setup, "Workflow units of this machine" · **Width:** 1440 · **Language:** both · **Theme:** both
- **Rows:** `settings-setup`
- **What a person sees:** The list also holds "epic", which has no copy on this machine; the designer calls it "compiled only", "read only". Nothing in the row says so.
- **Why it is wrong:** process-designer.adoc:53: the list "lists the machine's copies and recipes".
- **Picture:** `settings-setup__1440__en__light.png`
- **Proposed change:** Leave compiled units out, or write "read only" in the row.
- **Old id:** none

### WR2-373 · /reports and /system when the load fails

- **Dimension:** consistency · **Severity:** polish
- **Where:** /reports and /system when the load fails · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `reports-failed`, `system-failed`
- **What a person sees:** The same failure has two forms: on System a large red panel, on Reports bare text in the middle of the page. The mark, the words and the button are the same.
- **Why it is wrong:** One message has one form in the app; the two pages stand one below the other in the menu.
- **Picture:** `system-failed__390__de__dark.png`
- **Proposed change:** One form for "the page could not load"; the quiet one is enough.
- **Old id:** none

### WR2-374 · /system, "The request took too long"

- **Dimension:** bugs · **Severity:** polish
- **Where:** /system, "The request took too long" · **Width:** all · **Language:** de · **Theme:** dark
- **Rows:** `system-loading`
- **What a person sees:** In dark the red cross above the message is missing; an empty gap stands in its place. The light picture and the other failure (system-failed) have it.
- **Why it is wrong:** The same message in light shows the mark (system-loading, 1024 de light).
- **Picture:** `system-loading__390__de__dark.png`
- **Proposed change:** Show the mark in both themes.
- **Old id:** none

### WR2-375 · /system, confirmation of Restart

- **Dimension:** ambiguity · **Severity:** polish
- **Where:** /system, confirmation of Restart · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `system-restart`
- **What a person sees:** The two choices speak of a stop only: "When what runs is done – … then the runtime stops". That it starts again is only to be guessed from "Every client connects again by itself". The act that keeps it as it is reads "Keep it running", though a restart also ends with it running.
- **Why it is wrong:** system.adoc:259-264: the dialog has its own title and buttons because the act is another one.
- **Picture:** `system-restart__1440__en__light.png`
- **Proposed change:** "… then the runtime restarts"; call the closing act "Cancel".
- **Old id:** none

### WR2-376 · /designer on the phone, the drawer Units

- **Dimension:** ux · **Severity:** polish
- **Where:** /designer on the phone, the drawer Units · **Width:** 390 · **Language:** both · **Theme:** both
- **Rows:** `designer-unit-menu`, `designer-blocks`
- **What a person sees:** Two rows of tabs stand one below the other: Input, Text, Flow, About and Units, Building blocks, About, the last one twice. The drawer covers 272 of 390 px and leaves a strip of text that nobody can read. Between tabs and content is an empty band of 40 px, on every tab.
- **Why it is wrong:** process-designer.adoc, phone: four tabs stand "in their place"; the drawer is a list of units.
- **Picture:** `designer-unit-menu__390__de__dark.png`
- **Proposed change:** A list of units over the full width, without its own tabs; no band.
- **Old id:** none

### WR2-377 · head of a plan, the acts

- **Dimension:** consistency · **Severity:** polish
- **Where:** head of a plan, the acts · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `plan-auth`, `hold-relay-auth-v2`, `plan-running`
- **What a person sees:** A running plan offers "Pause", "Chat"; a plan that waits for a person offers "Chat", "Pause". The two buttons change places from plan to plan.
- **Why it is wrong:** Same object, same acts, two orders (rows plan-running and plan-auth). A person who pauses by place opens the chat.
- **Picture:** `plan-auth__1440__en__light.png`
- **Proposed change:** Keep one order; show what a waiting plan needs by the filled act alone.
- **Old id:** none

### WR2-378 · foot of the dialogs

- **Dimension:** consistency · **Severity:** polish
- **Where:** foot of the dialogs · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `epic-findings`, `epic-watches`, `plan-settings`, `hold-fix-relay`, `control-overdue`
- **What a person sees:** "Close" stands first in the settings and in the reviews of findings and watches, and last in the dialogs of a hold.
- **Why it is wrong:** Same act, two places (rows plan-settings and hold-fix-relay); in the hold dialogs the red "End the plan…" stands where "Close" stands elsewhere.
- **Picture:** `hold-fix-relay__1440__en__light.png`
- **Proposed change:** Give the way out one place in every dialog.
- **Old id:** none

### WR2-379 · a worker and its model

- **Dimension:** consistency · **Severity:** polish
- **Where:** a worker and its model · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `plan-running`, `system`, `report-0142`
- **What a person sees:** The same kind of worker is "implement · claude sonnet · attempt 1" on the plan, "implementer / claude / sonnet-4.5" in three columns on System and "implementer claude:sonnet-5.5 · medium" in the completion report.
- **Why it is wrong:** One thing, three forms (rows plan-running, system, report-0142). Whether they are the same role has to be guessed. Part of the words is served by the mock.
- **Picture:** `report-0142__1440__en__light.png`
- **Proposed change:** One name for a role and one form for harness and model in all views.
- **Old id:** none

### WR2-380 · Enter does nothing in the path of a new project

- **Dimension:** consistency · **Severity:** polish
- **Where:** /projects/onboarding, "Path of the checkout" · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `project-onboarding`
- **What a person sees:** With a path typed and "Start the setup" ready, Enter does nothing. Enter works for the pairing code, an issue, the search and the chat.
- **Why it is wrong:** The page has one field and one act; the hand is on the keyboard already.
- **Picture:** `walk/path-enter__1440__en__light.png`
- **Proposed change:** Let Enter press the act.
- **Old id:** none

### WR2-381 · A slow act gives no sign that it is on its way

- **Dimension:** ux · **Severity:** polish
- **Where:** /plans/{id}, Pause with an answer after 4 s · **Width:** 1440 · **Language:** en · **Theme:** both
- **Rows:** `pause-confirm`
- **What a person sees:** The dialog closes at once. "Pause" is grey, the state says "running", and nothing says that the plan is being paused until the answer comes.
- **Why it is wrong:** components-fields.adoc:116: the act shows that it is busy while it runs. A double click is safe: one request was sent.
- **Picture:** `walk/act-under-way__1440__en__light.png`
- **Proposed change:** Show the act as busy until the answer is there.
- **Old id:** none

### WR2-385 · The title of a report is framed as the page loads

- **Dimension:** bugs · **Severity:** polish
- **Where:** /reports/{id}, opened by its address · **Width:** all · **Language:** both · **Theme:** both
- **Rows:** `report-0142`
- **What a person sees:** The name of the plan at the head of the report stands in a violet frame, although nobody has touched a key.
- **Why it is wrong:** The first review named it (VA-41): the frame is for the keyboard. Without a key press it looks like a mark or a selected word.
- **Picture:** `report-0142__1440__en__light.png`
- **Proposed change:** Move the focus to the title without drawing the frame, unless the keyboard was used.
- **Old id:** VA-41
