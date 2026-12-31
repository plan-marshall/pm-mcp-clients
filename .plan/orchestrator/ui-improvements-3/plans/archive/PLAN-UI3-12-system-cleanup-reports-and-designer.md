# PLAN-UI3-12: System, cleanup, the list of reports, and the process designer

epic: ui-improvements-3
workstream: WS-05

> Staged plan spec for `/land-spec`, cut on 2026-12-27 on the operator's word ("yes" to cutting and staging the web and terminal plans).
> Sources: the two reviews in `.plan/archived-orchestrators/ui-improvements-2/reviews/`, the agreed design in `doc/design/`, the decisions in `.plan/orchestrator/ui-improvements-3/epic.md`. Where each finding sits in the code: `.plan/orchestrator/ui-improvements-3/located/`.

## Objective

The runtime serves the facts, the screens leave them out: who asked for a stop, what goes with a cleaned plan, what a report is about, and why the designer draws nothing.

## Deliverables

1. **System**
   - What: Whose figures, since when, which count; old figures are marked; one plain failure.
   - Findings:
     - WR2-237 (minor): /system, cards of the runtime, store and cleanup: It reads "measured not available" / "gemessen nicht verfügbar".
     - WR2-239 (minor): /system, choice in the head: The select reads "Per project: All" / "Pro Projekt: Alle".
     - WR2-240 (minor): /system, card Jobs: The count beside the title Jobs is 3.
     - WR2-384 (minor): The locks are counted and cannot be opened: "Locks 3 held" is plain text.
     - WR2-389 (minor): System says nothing about the cleanup while nothing is due: With nothing due the line of the cleanup is not there.
     - WR2-388 (minor): A refresh of System that fails says nothing: When the server answers with a failure, the old figures stay and look like new ones.
     - WR2-373 (polish): /reports and /system when the load fails: The same failure has two forms: on System a large red panel, on Reports bare text in the middle of the page.
     - WR2-366 (polish): /system, steps of an upgrade: The step that is under way is written as done: a clock before "fetched" / "geholt".
     - WR2-365 (polish): /system, rows of the cards: The values do not start on one line: "3 projects with running work" and the chips stand 13 px right of "4 running", and the longer label "Speicherbereich" push…
     - WR2-364 (polish): /system, the newer version: That 0.10.0 is available is told twice with the same two acts: in a banner above the cards and in the row Update of the first card.
     - WR2-231 (minor): heads of /system/cleanup and /system: The lines of the head touch each other: "System", "Cleanup" and "due since …" have no space between them, on the phone "System" sits right under the …
     - WR2-027 (major): /system, tables Workers and Models: Columns are hidden without any sign that more is there; the table scrolls sideways inside its card.
     - WR2-236 (minor): /system, the cards at 768: Two cards of about 230 px stand side by side.
     - WR2-263 (minor): figures in German: Sizes are written with a point ("1.9 GB", "2.3 GB"), tokens on the same page with a comma ("2,02 Mio.").
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css
   - Persona: plan-marshall:persona-implementer
   - Done when: each finding above has a test that fails before its repair and passes after it, or one line in the landing that says why none can or that the finding is not true; the documents of the design say what the client shows (evidence order: `test-first`).
2. **Stop, restart and withdraw**
   - What: What runs, who asked and when, one sentence for each act, and a withdrawal that is confirmed in words.
   - Findings:
     - WR2-028 (major): /system, a stop that came by a signal: The line is the same as for a stop from the app.
     - WR2-238 (minor): /system, the line while the runtime stops: What is left is told twice in one line and since when and by whom is missing.
     - WR2-244 (minor): /system, confirmation of Stop now: The dialog offers "Keep it running" and "Stop now".
     - WR2-280 (minor): A stop that was withdrawn goes without a word: The line about the stop vanishes and nothing takes its place.
     - WR2-241 (minor): page while the runtime is stopped: "Reconnecting …" / "Verbinde erneut …" is a filled violet button, so a state looks like the act to press.
     - WR2-242 (minor): /system, confirmation of Stop: The dialog names "4 tasks · 3 projects" only.
     - WR2-243 (minor): /system, confirmation of Upgrade: Title and button are danger red although an upgrade deletes nothing.
     - WR2-375 (polish): /system, confirmation of Restart: The two choices speak of a stop only: "When what runs is done – … then the runtime stops".
   - Handed over by `ui-improvements-2` on 2026-12-29, read again in the code at `fea1e09e3`:
     - (major) The tab that asked for the stop loses the count and the items of the drain when `runtime.draining` arrives before the answer: the answer moves the epoch on and the running read of the status is dropped (`SystemView.svelte:365-375`, `runtime.ts:1953-1961`).
     - (major) A stream that comes back reads no status (`runtime.ts:589-600`), so a drain that ended meanwhile can stay in the banner with _Stop now_, which would then stop a runtime that works.
     - (major) The System view ignores `reset` (`SystemView.svelte:241-300`): an upgrade can stand at its progress, and the old web app stays loaded.
     - _Withdraw the stop_ is offered for every drain, also one by a signal or the service manager, where it can only be refused (`+layout.svelte:479-490`).
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css
   - Persona: plan-marshall:persona-implementer
   - Done when: each finding above has a test that fails before its repair and passes after it, or one line in the landing that says why none can or that the finding is not true; the documents of the design say what the client shows (evidence order: `test-first`).
3. **Cleanup**
   - What: The operator's decision: the button stands on the page, plain, and only the confirmation is red. All kinds are known and counted, what goes with an item is listed, the job closes after an answer, instants and words come from the client.
   - Findings:
     - WR2-026 (major): /system/cleanup, summary line against the button: All items are checked and the line counts plans, epics, logs, read reports and an unenrolled project, but button and confirmation name on…
     - WR2-029 (major): /system/cleanup after "Ask me again in 3 days" and after "Ignore": The line says "Nothing was deleted.
     - WR2-232 (minor): /system/cleanup, the acts: "Delete 3 plans" is the filled violet button, the strongest thing on the page, and has no "…" although a confirmation follows.
     - WR2-233 (minor): /system/cleanup, rows of a job: A plan's row does not say how many logs go with it.
     - WR2-234 (minor): /system/cleanup: With no job open the page is a single sentence.
     - WR2-235 (minor): /system/cleanup, the kept list: The rows do not name the project, a kept plan or epic cannot be opened, and the kind is a small mark for some rows and a word for others ("3 read reports R…
     - WR2-254 (minor): /system/cleanup, Kept for good, "Release all": One press on "Release all" gives all 4 kept items back at once: no question before, no way back after.
     - WR2-255 (minor): /system/cleanup, a plan opened from the job: The opened plan shows only "ended 12 Sep", "Detail merged (#214)" and "Space it frees 84 MB", all of which stood in its row.
     - WR2-256 (minor): /system/cleanup, rows without a check: Rows without a check fade as if they were switched off: name, end, size and "Open" are grey on grey, although each can be checked and opened.
     - WR2-230 (minor): /system/cleanup in German: English parts in German sentences: "fällig seit today 03:00", "Die nächste Prüfung ist tomorrow 03:00.", "merged (#214)", "no change", "logs of relay-docs", "pl…
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css
   - Persona: plan-marshall:persona-implementer
   - Done when: each finding above has a test that fails before its repair and passes after it, or one line in the landing that says why none can or that the finding is not true; the documents of the design say what the client shows (evidence order: `test-first`).
4. **Reports**
   - What: The client writes the subject from its kind and values; the row names the plan; opening one keeps the way back.
   - Findings:
     - WR2-222 (minor): /reports, reports of an ended plan: The bold line says only "ended: merged (#214)" or "ended: no change".
     - WR2-023 (major): /reports, every report row and the trail of an opened report: The German page shows every subject in English: "relay-token-store started by relay-hardening (2 of 3 at once)", "ended: merg…
     - WR2-363 (polish): /reports, filter field beside an opened report; on the phone in full width: The hint in the field is cut: "Filter by project, plan, subject, body, c", "Nach Projekt, Plan, Betreff, T".
     - WR2-223 (minor): /reports on the phone; the list beside an opened report: The path breaks after each part with wide gaps between the lines ("pm-mcp-clients ›", "relay-hardening ›", "fix-relay").
     - WR2-356 (polish): /reports, head of the list: The count of unread reports floats between title and button at 1440, stands at the right beside an open report and under the title in German at 1024.
     - WR2-357 (polish): /reports, a report with a longer text: "Show the text" / "Text anzeigen" stands centred in plain letters under a text that starts at the left.
     - WR2-267 (minor): Back from an opened report leaves the reports: Back goes to the view that was open before the reports (System in the test), from a new tab out of the app.
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css
   - Persona: plan-marshall:persona-implementer
   - Done when: each finding above has a test that fails before its repair and passes after it, or one line in the landing that says why none can or that the finding is not true; the documents of the design say what the client shows (evidence order: `test-first`).
5. **Designer: the structure and its results**
   - What: A unit is checked when it opens, its structure is drawn or the page says why not, one band for results, one choice of the project. A unit of more than twelve steps is a list in the order of its template.
   - Findings:
     - WR2-245 (minor): /designer, pane Structure: After a unit is opened the pane that should draw it holds only "—", in Flow and in Outline.
     - WR2-246 (minor): /designer, text that does not parse: "The text does not parse from line 1: the structure shows its last parse." stands over a pane that shows only "—".
     - WR2-257 (minor): /designer, the composed process: It is titled "If a plan started now in this machine's projects" and shows one process: six phases, each "planned".
     - WR2-258 (minor): /designer, the opened result band: The opened process pushes the work away.
     - WR2-250 (minor): /designer, dialog Place without an enrolled project: The last check is "not run" / "nicht ausgeführt" without a reason, right beside the green "Valid: the runtime would load it.".
     - WR2-248 (minor): /designer, tab About: Type, entries and exits cannot be changed but are drawn as fields; the reason is a small "kept: …" below.
     - WR2-368 (polish): /designer, list of units: The code of a unit is cut: "landing.pu…", "git.c…".
     - WR2-370 (polish): /designer, tab Building blocks: "Füge ein" does not stand in one column: it moves 7 px from row to row and passes the edge of the list at git.commit_and_push.
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css
   - Persona: plan-marshall:persona-implementer
   - Done when: each finding above has a test that fails before its repair and passes after it, or one line in the landing that says why none can or that the finding is not true; the documents of the design say what the client shows (evidence order: `test-first`).
6. **Designer: placing, removing, and small windows**
   - What: Each act names its target and its effect; a press opens a unit; on the phone the list of units has the whole width and no tabs, so WR2-261 falls away.
   - Findings:
     - WR2-249 (minor): /designer, dialog Place, choice of the target: The choice of a project does not say that this writes a file of the team, committed and pushed, nor which copy is in force there now.
     - WR2-251 (minor): /designer, dialog Place, comparison and result: German: "gegenüber die Kopie dieser Maschine" (wrong case) and "−1 Zeilen"; English: "−1 lines", "0 keep their own copy".
     - WR2-253 (minor): /designer, confirmation of Remove: The dialog says "No copy is in force afterwards." It does not say what that means: whether plans that land with this unit still can, or what they use in…
     - WR2-259 (minor): /designer, result of placing in a project: The unit was placed in the project API-Sheriff, but neither the dialog nor the line on the page names the project: only "written to .marshall/co…
     - WR2-260 (minor): /designer after Remove: After "Remove it" the page shows another unit, "Commit and push", without a word.
     - WR2-247 (minor): /designer below the wide layout: With "Start from an installed unit" chosen the text says "Choose an installed unit on the left", but nothing stands on the left.
     - WR2-252 (minor): /designer, From a file: The control to choose a file is the browser's own: grey, in another form than every button, and in the language of the browser, here "Datei auswählen / Keine ausge…
     - WR2-261 (minor): /designer on the phone, Units, tab Building blocks: The tab opens an empty panel: no list, no search, no word.
     - WR2-262 (minor): /designer below the wide layout, "A new recipe": After "A new recipe" the drawer stays open and covers the text that was just made; only "1 format 1" looks out beside it.
     - WR2-281 (minor): A unit of the designer does not open on a press: The page says "Choose an installed unit on the left".
     - WR2-376 (polish): /designer on the phone, the drawer Units: Two rows of tabs stand one below the other: Input, Text, Flow, About and Units, Building blocks, About, the last one twice.
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css
   - Persona: plan-marshall:persona-implementer
   - Done when: each finding above has a test that fails before its repair and passes after it, or one line in the landing that says why none can or that the finding is not true; the documents of the design say what the client shows (evidence order: `test-first`).

7. **What the code audit found in these files**
   - What: findings of `/ui-audit web code full` (2026-12-27, read at `fbf90c2ef`), given to this plan because it changes these files anyway. Each one in full, with lines, reason and expected behaviour: `.plan/orchestrator/ui-improvements-3/reviews/2026-12-27-web-code/findings.md`. Blockers and majors passed a second look; minor and polish were read once.
   - Findings:
     - WC-023 (major): The cleanup states a next check, a reminder date and a number of days that are literals of the source
     - WC-024 (major): Focus falls to the page when the cleanup preview opens or closes and when a decision is left
     - WC-025 (major): An item of the cleanup does not open as the design says: no column, no address, three facts
     - WC-028 (major): After "Withdraw the upgrade" the System view offers no runtime act until it is left
     - WC-029 (major): The runtime card says "newer version not checked" whenever no newer version is known, also right after a check
     - WC-030 (major): A snapshot read that fails while figures are shown is silent, and the old figures stand under the new window or project
     - WC-031 (major): Snapshot reads carry no order: an older read can overwrite a newer one
     - WC-038 (major): The first keystroke in a unit's text displaces the caret by the length the stamp adds to or takes from the frontmatter
     - WC-039 (major): An opened unit shows no structure until the text is edited or Validate is pressed
     - WC-040 (major): After a placing conflict the "new difference" and the next digest come from the units the client already holds
     - WC-041 (major): The placing confirmation states which projects get the unit and how many keep their own copy without knowing either
     - WC-047 (major): An edit of the frontmatter deletes indented lines below a scalar field
     - WC-148 (minor): The cleanup's _Delete_ is a visible primary button, the kept items are a tab, and _Release all_ asks nothing
     - WC-149 (minor): The cleanup does not follow the cleanup's own events
     - WC-150 (minor): Lists without a key, and one keyed by a text that can repeat
     - WC-151 (minor): `||` where zero is a value, and a failed read told as "nothing kept"
     - WC-152 (minor): A stale failure stays beside a success, and the acts stay live after the decision
     - WC-153 (minor): Hand-made cards, notices, tags and a table beside the components that exist
     - WC-164 (minor): Values that bypass the tokens, and one weight outside the type scale
     - WC-165 (minor): The Copy button of the stopped page does nothing over plain HTTP and never reports a failure
     - WC-166 (minor): The stopped page promises to connect again by itself, but SystemView has no retry and its button is labelled "Reconnecting …"
     - WC-167 (minor): Whole panels with headings and buttons are live regions
     - WC-168 (minor): Words and figures of the System view that bypass the catalogue and the locale
     - WC-169 (minor): Font weights and sizes that bypass the tokens; physical properties; viewport queries on parts
     - WC-170 (minor): SystemView draws cards, notices and a key-value list of its own, and a filled danger button outside ConfirmDialog
     - WC-171 (minor): The reload after an upgrade does not release itself when the text is sent or its field goes away
     - WC-193 (minor): Lists without a key or keyed by index
     - WC-194 (minor): A group toggle of the block palette does nothing while a search is active, and ArrowLeft then closes the group for later
     - WC-195 (minor): `O` opens nothing in the process designer's rail
     - WC-196 (minor): Inserting a block as the first change does not stamp the frontmatter or drop the signature
     - WC-197 (minor): The landing lines name the wrong file for a recipe and an empty commit
     - WC-204 (minor): Results the operator waits for are not status messages, or their region is created together with its text
     - WC-205 (minor): State is mirrored through effects where a derived value or a plain variable is meant
     - WC-206 (minor): API payloads that are only reassigned are deeply reactive state
     - WC-207 (minor): Lists without a key, window listeners in `onMount`, and two event syntaxes on one component
     - WC-208 (minor): Field, empty-state and alert looks are rebuilt beside the components, one through an unscoped global class
     - WC-209 (minor): Values that bypass a token, a focus ring of another build, and viewport queries for parts of a column
     - WC-275 (polish): Small leftovers
     - WC-276 (polish): Leftovers in the start and pairing path of `runtime.ts`
     - WC-280 (polish): Small markup points
     - WC-281 (polish): The designer's first read has no loading or failure state of its own
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css
   - Persona: plan-marshall:persona-implementer
   - Done when: each blocker, major and minor finding with a visible or reachable effect has a test that fails before its repair and passes after it; one of pure form is repaired where the plan changes the file; each one not repaired stands in the landing with its reason (evidence order: `test-first`).
8. **A disk that is almost full**
   - What: Follow-up 3 of the T3 Code comparison (#1028): the kind `disk_short` in `pm-api` and the mock, and the web app's side; `needs-and-find.adoc#reasons` and `system.adoc`. `NeedsOperatorKind` has no such kind, and `RuntimeMetrics` knows one disk. With it the kind `kit_refused`, which the documents have since #1041 and no client knows: contract, mock, and the web app's row and words (`overview.needs.kit_refused`). The page it leads to waits for the plan of `kit`; until then the row says the command. The terminal's side is in PLAN-UI3-17.
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-dev-frontend:javascript
   - Persona: plan-marshall:persona-implementer
   - Done when: against a mock scenario with a short disk that recovers: the item stands in the list of what waits with the machine's mark and leads to the disk, changes no count of a plan, an epic or a project, and goes when the disk recovers; the system view shows each other disk with an enrolled project and, on a short disk, how many jobs wait, with _Clean up_ beside it (evidence order: `test-first`).
9. **_Mark read_ can be taken back**
   - What: Follow-up 4 of the T3 Code comparison (#1028): `reports.adoc#undo-read`; `POST /api/v1/reports/unread` and the event `report.unread` (`06-event-catalogue.adoc`) in `pm-api` and the mock, and the web app's side with `report.action.undo_read`. Built today: only the read routes. The terminal's side is in PLAN-UI3-17.
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-dev-frontend:javascript
   - Persona: plan-marshall:persona-implementer
   - Done when: exactly the marked ids are unread again in a second client; a report that arrived meanwhile is untouched; the act is still in the list's head after the toast is gone and leaves with the list or the next marking; opening a detail offers no undo (evidence order: `test-first`).
10. **Consents to updates: the contract, the mock and the web app**
   - What: #1044 and core's `01-startup-recovery-drain.adoc#unattended-upgrade`, read at `150e2a6f0`; the design is `consents.adoc#updates`, `system.adoc#upgrade-remember`, `reports.adoc#kinds`. No code knows any of it yet.
     - `ConsentKind`: `update_kit_skill`, `update_kit_server`, `update_project_skill`, `check_kit_updates`, `install_release`, each only remembered (`Remembering.ONLY`), with the five titles of `consents.adoc#texts` in both languages.
     - `ReportKind`: `kit.updated` and `system.upgraded`, with the two subjects of `reports.adoc`; the mock serves both, and the failed upgrade.
     - The confirmation of an upgrade carries the unchecked choice `system.upgrade.remember` and sends `remember: true`; without the consent `check_updates` it says `system.upgrade.remember_needs_check`. Today `client.ts:4451` sends `when` and `version` only, and the mock's `handlePostUpgradeRuntime` reads `version` only.
     - The report `system.upgraded` opens the system view: `viewOfDetail` (`reportDetail.ts:34`) answers null for the system itself. `kit.updated` is shown and leads nowhere until `kit` is built.
     - `SettingsView.svelte:1607` calls a consent's title without values; the title of `update_project_skill` needs `project`. PLAN-UI3-10 works in this file and lands first.
     - One consent of an unknown kind makes the whole settings record unreadable for the terminal: `ConsentRecord.fromMap` throws, and `MachineSettingsRecord.fromMap` reads its list through it. The record stays readable with such a consent in it.
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-dev-frontend:javascript
   - Persona: plan-marshall:persona-implementer
   - Done when: against the mock, an upgrade confirmed with the choice leaves `install_release` in the list of remembered consents and withdrawing it removes it; without the choice nothing is remembered; without `check_updates` the choice says what it needs; both reports and the failed upgrade with its reason are shown in both languages, and `system.upgraded` opens the system view; a settings record with a consent of an unknown kind is read with all its other values, and the web app lists that consent with its technical name and can withdraw it (evidence order: `test-first`).

### Settle first

- **PLAN-UI3-10 has landed** (#1049, #1054, #1059, 2026-12-30). `SettingsView.svelte` and `MockRuntimeEngine.java` have changed much: the lines named here are older than that. The settings withdraw a consent by its kind for every project; PLAN-UI3-27 moves that to `DELETE /api/v1/machine/consents/{consent_id}`. Deliverable 10 adds its kinds to the list as it is and does not rebuild the withdrawal.
- **Order of the parts:** deliverable 10 goes into the first pull request, or one of its own before the others: its kinds should be on `main` before the engine sends them.
- **A consent of an unknown kind in the list** is decided (the operator, 2026-12-29, in the session of `ui-improvements-2`: "agreed: a row with its technical name"): it is a row with its wire name that can be withdrawn, in both clients. Leaving it out would hide a permission that was given. Deliverable 10 writes the rule into `consents.adoc#remembered` and builds the web app's row; the terminal's is in PLAN-UI3-18, deliverable 6.
- The parameters of the two report subjects are the contract's since documentation #314 (`02-local-api-resources.adoc#reports`): `item` and `release` (a pin travels in `release`), and `result` with `version` or `reason`. The row of the upgrade's route names `remember` too. Neither is an ask any more.
- **A cleanup decided elsewhere** (#1062, `cleanup.adoc:225`): `cleanup.decided` carries the decision alone, so the line names nobody (`This cleanup was decided elsewhere: deleted.`). `system.cleanup.decided_elsewhere` needs `{who}` today. The line for the event loses it in both languages; the refusal of a decision sent too late still names who took it, where known, and gets a key of its own. The terminal uses the old key there (`CleanupCommand.java:1312`) and follows in the same change. It belongs to deliverable 3, with WC-149.
- Deliverable 8: the mark of a reason in the web app is `ReasonBadge.svelte`; it gets both kinds.
- Workers in the system view are busy, idle **or waiting on a harness's usage limit, with its reset time** (UC-SYS-2, documentation #303); `system.adoc#workers` knows the first two only and gets the line in the same change, in the words of `common.time.state.usage_limit`. The record and its mock come from PLAN-UI3-4. The terminal shows it with PLAN-UI3-17.
- The step names of `system.cleanup.residue.step` differ from the design (from the document review, open at `2319826aa`): they follow it.
- Kept items are no longer "released" (WR2-235, WR2-254): "let go" / "loslassen", in `cleanup-texts.adoc`.
- The upgrade stands in one place (WR2-364): the row _Update_ in `system.adoc:62`; the banner goes.
- The subject of a report stays as designed (`ended: merged (#214)`); the row and the trail name the plan more clearly (WR2-222).
- Holders of locks, their instants and figures per project are not served by a real runtime (WR2-239, WR2-384, WR2-235): built against the mock, listed in the landing as an ask.
- **_Delete_ on the cleanup page stays on the page, plain,** red only in the confirmation: the operator's answer of 2026-12-27 wins over the proposal in WC-148. The width is the template's 1440.
- Since PLAN-UI3-6 `SystemView` has no table of tones of its own.
- Already repaired by PLAN-UI3-5 (#1032), read at `fea1e09e3`: WC-165 (`StoppedView.svelte` uses `CopyCommand`) and WC-166 (`StoppedView.svelte:17-22`). WC-149 is open and also in the hand-over: `CleanupView.svelte:58-64` follows neither `cleanup.decided` nor `cleanup.done`.
- Left by PLAN-UI3-11 (2026-12-30, read at `b2952754c`): the cleanup leaves for the system view by a timer of 1.5 seconds after a decision (`CleanupView.svelte:96`), without the head of the leaving guard; an opened report marks its item for the cleanup before the change of the page is decided (`ReportsView.svelte:1165`), so _Stay_ leaves the mark behind. Both go through the guard as other changes of the page do.

## Standing Constraints

- **Runner:** `/land-spec`; `.claude/skills/land-spec/SKILL.md` governs setup, builds, gates, reviews, merge and landing.
- **At most 90 changed files** in a pull request; the estimate is 75, and about 108 with deliverable 7: then deliverable 7 is a pull request of its own, and deliverables 8 and 9 (about 15 files more) go with it; deliverable 10 adds about 12. Count at the setup and again before the pull request; above 90, split by deliverable so that each part builds alone.
- **The located lines are leads.** They were read at `a279b859f`, before other plans of this epic landed: read each place again, and look at the screen in both languages before repairing what was only read. A finding that is already repaired is named in the landing with the line that proves it.
- **A decision wins over a finding's proposal:** _The collected questions, answered_ and _From the landing of PLAN-43_ in `epic.md`. What the design does not say is a question to the operator, not a choice of the run.
- **The client writes the words,** the runtime serves a key with its values. Where only the mock was changed because a real runtime does not serve it yet, the landing lists the member as an ask to core or the daemon; nothing is filed there without the operator's word.
- **Texts belong to both clients:** a changed key is searched in `pm-web-app` and `pm-operator`, and the tests of both follow. German acts in the du form; words for leaving stay.
- **Ports:** mock web `21120`, app `21121`. Never stop or reuse a process this worktree did not start.
- **No new dependency or plugin.** Java 25, no generic exception caught or thrown, JUnit 5 only, input from `Generators`; no timer wait in a test; `svelte/store` stays the state model; no shim and no second spelling.
- **The theme audit runs on `main` only,** so no check of a pull request sees it break (#1017 did, #1019 repaired it). Run `npm run test:theme` in `pm-web-e2e` before each pull request that changes a view's layout, its first screen or its colours, and correct its steps in the same pull request.
- **Zero open Sonar findings** on the new code; `sonar_open_new_issues=N` in the landing message (`unknown` for a failed read, never `0`). A dismissal only on the operator's selection.
- **Web skills (the operator, 2026-11-29):** load `svelte-core-bestpractices` before the first change to a Svelte file and `modern-web-guidance` before the first change to HTML, CSS or client code (only `search` and `retrieve`, with `DISABLE_TELEMETRY=1`). Where they disagree with this repository, the repository wins.
- **Parts copied by `cui-workflow`** (rule 7 of the epic) that change here are named in the landing, each with its finding or decision.
- The main checkouts are never edited; work only in the session's own worktree and branch. Other plans run at the same time.

## Claim Labels

- OBSERVED: each finding was seen on a screen by the review of 2026-12-26 — read in `findings.md` of the review
- HYPOTHESIS: the cause and the files of each finding — read by sub-agents at `a279b859f`, not run; confirm at the lines in `located/` (verify-at-outline)
- HYPOTHESIS: the pull request stays at about 75 files — confirm by counting at the setup (verify-at-outline)

## Expected Surface

The unit test beside each named part belongs to it. New files are named in the deliverables.

- HYPOTHESIS: `pm-web-app/src/lib/views/SystemView.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/SystemView.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/views/CleanupView.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/CleanupView.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/views/ReportsView.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/ReportsView.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/views/ProcessDesigner.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/ProcessDesigner.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/components/WorkflowValidationResults.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/WorkflowValidationResults.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/components/BlockPalette.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/BlockPalette.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/components/DataTable.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/DataTable.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/actions/byState.ts`
- HYPOTHESIS: `pm-web-app/src/lib/actions/byState.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/stores/runtime.ts`
- HYPOTHESIS: `pm-web-app/src/lib/stores/runtime.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/api/client.ts`
- HYPOTHESIS: `pm-web-app/src/lib/api/client.test.ts`
- HYPOTHESIS: `pm-web-app/src/routes/+layout.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/display/format.ts`
- HYPOTHESIS: `pm-web-app/src/lib/display/format.test.ts`
- HYPOTHESIS: `pm-mock-runtime/src/main/java/de/planmarshall/mock/runtime/MockRuntimeEngine.java`
- HYPOTHESIS: `pm-mock-runtime/src/main/resources/scenarios/reports-and-system.json`
- HYPOTHESIS: `pm-mock-runtime/src/main/resources/scenarios/designer.json`
- HYPOTHESIS: `pm-api/src/test/java/de/planmarshall/api/system/SystemRecordsTest.java`
- HYPOTHESIS: `pm-mock-runtime/src/test/java/de/planmarshall/mock/ReportsScenarioTest.java`
- HYPOTHESIS: `pm-web-e2e/tests/system.spec.js`
- HYPOTHESIS: `pm-web-e2e/tests/reports.spec.js`
- HYPOTHESIS: `pm-web-e2e/tests/designer.spec.js`
- HYPOTHESIS: `pm-api/src/main/resources/messages/system.en.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/system.de.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/reports.en.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/reports.de.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/designer.en.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/designer.de.properties`
- HYPOTHESIS: `doc/design/shared/system.adoc`
- HYPOTHESIS: `doc/design/shared/system-texts.adoc`
- HYPOTHESIS: `doc/design/shared/cleanup.adoc`
- HYPOTHESIS: `doc/design/shared/cleanup-texts.adoc`
- HYPOTHESIS: `doc/design/shared/reports.adoc`
- HYPOTHESIS: `doc/design/web-app/process-designer.adoc`
- HYPOTHESIS: `doc/design/web-app/process-designer-texts.adoc`
- HYPOTHESIS: `doc/design/web-app/view-layouts.adoc`
- HYPOTHESIS: `pm-api/src/main/java/de/planmarshall/api/event/EventName.java`
- HYPOTHESIS: `pm-web-app/src/lib/chat/client.ts`
- HYPOTHESIS: `pm-web-app/src/lib/components/Breadcrumb.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/Card.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/ChatMarkdown.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/ChatTurn.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/Dialog.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/FlowRail.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/TextArea.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/stores/unsentInput.ts`
- HYPOTHESIS: `pm-web-app/src/lib/templates/TriagePage.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/utils/frontmatter.ts`
- HYPOTHESIS: `pm-web-app/src/lib/views/CompletionReportView.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/DecisionView.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/DecompositionReviewView.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/EpicDecompositionView.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/ProjectExplorerView.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/RecipeReadyView.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/SettingsView.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/StartView.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/UnreachableView.svelte`
- OBSERVED: `pm-api/src/main/java/de/planmarshall/api/overview/NeedsOperatorKind.java`
- OBSERVED: `pm-api/src/main/java/de/planmarshall/api/event/EventKind.java`
- OBSERVED: `pm-api/src/main/java/de/planmarshall/api/system/RuntimeMetrics.java`
- OBSERVED: `pm-api/src/test/java/de/planmarshall/api/overview/NeedsAndFindContractTest.java`
- OBSERVED: `pm-api/src/test/java/de/planmarshall/api/message/OverviewCatalogueTest.java`
- OBSERVED: `pm-web-app/src/lib/views/InboxView.svelte`
- OBSERVED: `pm-web-app/src/lib/views/InboxView.test.ts`
- OBSERVED: `pm-api/src/main/resources/messages/overview.en.properties`
- OBSERVED: `pm-api/src/main/resources/messages/overview.de.properties`
- OBSERVED: `doc/design/shared/needs-and-find.adoc`
- OBSERVED: `pm-api/src/test/java/de/planmarshall/api/event/EventCatalogueGuardTest.java`
- OBSERVED: `pm-api/src/main/java/de/planmarshall/api/report/ReadReportsRequest.java`
- OBSERVED: `pm-api/src/main/java/de/planmarshall/api/report/ReadReportsResponse.java`
- OBSERVED: `pm-api/src/test/java/de/planmarshall/api/report/ReportRecordsTest.java`
- OBSERVED: `pm-api/src/main/java/de/planmarshall/api/onboarding/ConsentKind.java`
- OBSERVED: `pm-api/src/main/java/de/planmarshall/api/onboarding/ConsentRecord.java`
- OBSERVED: `pm-api/src/main/java/de/planmarshall/api/onboarding/MachineSettingsRecord.java`
- OBSERVED: `pm-api/src/test/java/de/planmarshall/api/onboarding/OnboardingRecordsTest.java`
- OBSERVED: `pm-api/src/main/java/de/planmarshall/api/report/ReportKind.java`
- OBSERVED: `pm-api/src/test/java/de/planmarshall/api/message/ReportCatalogueTest.java`
- OBSERVED: `pm-api/src/main/resources/messages/common.en.properties`
- OBSERVED: `pm-api/src/main/resources/messages/common.de.properties`
- OBSERVED: `pm-web-app/src/lib/utils/reportDetail.ts`

## Dependencies and Sequencing

- Depends on: PLAN-UI3-6, PLAN-UI3-10
- PLAN-UI3-10 changes `SettingsView.svelte`, whose list of consents deliverable 10 needs.
- PLAN-UI3-7 builds the same list of steps for a plan and changes `FlowRail`: the later of the two uses the other's part.

## Hand-Off Command

```text
/land-spec .plan/orchestrator/ui-improvements-3/plans/PLAN-UI3-12-system-cleanup-reports-and-designer.md
```

## Write-Boundary

The plan implementing this spec edits repository source and ITS OWN plan directory only. It never creates, edits, or deletes any file under `.plan/orchestrator/`, with the one exception of its own `inbox/{sender}-{seq}` message through the inbox verb; the exception's qualifiers and the sole sanctioned write mechanism are stated in `persona-plan-orchestrator/standards/orchestration-model.md` § Ledger Write-Boundary.
