# PLAN-11: Colour and face at rest, and the German interface

epic: ui-improvements-2
workstream: WS-03

> Staged plan spec, one shippable unit. Staged 2026-12-13 from PLAN-1's visual assessment (`doc/claude_review/ux/visual-assessment-2026-12.adoc`, PR #829),
> inbox messages `claude-ui-visual-assessment-007` (cluster CL-7, colour and face at rest) and `-008` (cluster CL-8, German and wording), kind `finding`, drained the same day.
> The operator chose "merge by area, keep everything": the eight deliverables of the two clusters are combined into six. This spec is SELF-SUFFICIENT. **It adds no dependency.**
> Six deliverables, the cap. Findings are PLAN-1's reading at `1d1e0295`; each binds here only after the same fact is read at HEAD.
> Fifth grill run (2026-12-15): this plan HOSTS the shared German rule set (Standing Constraints, "The German rule set") that every plan that adds a `de` string cites; the retry sort, the heading list and the pinned key list are written into this spec now (section "Closed Lists") and the lane only verifies them; the source of "Schritt 2 von 10: Identity" and of "Prüfe die Findings" is traced; PLAN-26 follows this plan.

## Objective

The web app uses colour and words where the design says it should not. A failed check on the epic decomposition paints the whole card edge red; paths and ids in five places are set in
Courier instead of the app's mono face; the brand colour marks a count, a marker and the system banners beside the bar's brand primary; the focus ring is drawn on load on the report title and the secret
field; an untrusted PR's paths are listed in the attention colour; "in my own words" on a decision is centred ghost text with labels in mixed case. The German interface shows English ("Deliverables",
"Schritt 2 von 10: Identity", "4 von 4 Tasks", "Prüfe die Findings", the runtime's setup summaries unlabelled), full sentences and instructions that are not the _du_ imperative, two words for retry, headings written as questions, and
a bottom bar that hyphenates "Entscheidun-gen". Fix them with a test that fails first for each.

## Deliverables

1. **Danger and attention colour on the icon, brand only for the primary, focus and selection, and no undefined badge class**
   - What: a failed check on the epic decomposition paints the whole card edge red and the sentence in the danger colour: the colour sits on the icon only (`README.adoc:396`); an untrusted PR's paths are listed in the attention colour: the text colour. The brand colour marks a count ("4 unread reports"), a marker ("this one" as a brand pill) and, on a draining System, the Cleanup banner and the Update box beside the bar's brand primary: brand only for the primary, focus and selection (`components.adoc:28`, `components-tags.adoc:66,131`). The act menu's "Cancel" in the danger text colour is by design (`components.adoc:172`) and stays. The task rows of `NodeNarrative` (`NodeNarrative.svelte:181`) and the activity log's `tool-failed` marker (`PlanView.svelte:2122`, a tool-call row, not a task row) carry the classes `badge`, `badge--state`, `badge--state-*`, `badge--warning` and `badge--danger` that no stylesheet defines (DE-32 outside the process tree and the outline, from PLAN-12): they use the app's state label instead. **Site ownership, one owner per site (the operator, 2026-12-14):** PLAN-13 owns everything INSIDE the plan's process tree and the outline: the rail, the leaf-task rows (`PlanView.svelte:1944,1948`, rebuilt with `StatusLabel` by PLAN-13 Deliverable 4), the running node's colour (`--color-brand` to `--color-running`) and DE-32 there; PLAN-11 does not touch them. PLAN-11 owns every site OUTSIDE the tree and the outline, `PlanView.svelte` (the `tool-failed` marker near `:2122`) and `NodeNarrative.svelte:181` included.
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css, pm-dev-frontend:jest-testing
   - Done when: component tests assert by markup or class that the decomposition's failed check puts the danger colour on its icon only and not on the card edge or the sentence, and the `<style>` source read through `stylesheetOf` holds no danger colour rule on the card edge or the sentence; the untrusted paths use the text colour class, and the `<style>` rule of the reports count, the access marker and the system banners names no brand colour (a rule read from the source, never a computed colour: jsdom loads no component CSS); a `NodeNarrative` test asserts that no task row carries, and a `PlanView` test that the `tool-failed` marker does not carry, a class no stylesheet defines (`badge`, `badge--state`, `badge--state-*`, `badge--warning`, `badge--danger`) and that the app's state label is used; the colours themselves are read in the browser check (evidence order: `test-first`).
2. **The mono face, the focus ring and the decision's own-words act**
   - What: paths and ids in five places are set in the generic `monospace` (Courier) instead of `var(--font-mono)` (`README.adoc:340`). The focus ring is drawn on load on the report title and the secret field: it shows for keyboard focus only (`:focus-visible`). "In my own words" on a decision is centred ghost text and its labels mix cases: an option or a button, labels in sentence case.
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css, pm-dev-frontend:jest-testing
   - Done when: `git grep -n "font-family: monospace" -- pm-web-app/src` is empty and the five places use `var(--font-mono)`; the `<style>` source read through `stylesheetOf` draws the ring under `:focus-visible` only, with no `:focus` rule that draws it on load, and the five places' rules name `var(--font-mono)` (a rule from the source, never a computed style or a computed outline); a component test asserts by markup that "In my own words" is an option or a button and its labels are in sentence case; the ring on load and the face are shown in the browser check (evidence order: `test-first`).
3. **Catalogue German, acts and headings, and the restored draft's notice**
   - What: no German value named below stays English: the report heading "Deliverables" (`reports.de.properties:57`), "Schritt 2 von 10: Identity", "4 von 4 Tasks" (`overview.de.properties:69`; the German kind word is "Aufgabe", `components-tags.adoc:208`), "Prüfe die Findings" on the epic. **Sources traced (2026-12-15):** "Prüfe die Findings" is the value of `control.epic.findings_review` (`control.de.properties:99`) and of `control.archive.review_findings` (`:122`); "Schritt 2 von 10: Identity" is `project.adding.step` (`projects.de.properties:13`, "Schritt {step} von {total}: {name}") fed the wire's `current_step` verbatim (`ProjectExplorerView.svelte:1162-1166`; the wire serves "Identity", e.g. `ProjectCommandTest.java:211`), while the catalogue already holds `project.step.identity=Identität` (`projects.de.properties:76`): the client maps the wire step name (lower-cased) to the `project.step.*` keys (the same ten keys `ProjectOnboardingView.svelte:290-316` uses through `stepKey`), one shared helper for `ProjectExplorerView` and `ProjectOnboardingView.svelte:641`, and shows the raw name only for a name the catalogue lacks. **The glossary of the German rule set (Standing Constraints) is applied catalogue-wide** to every `de` value outside the `operator.` prefix (the terminal's, PLAN-26): the section "Closed Lists" pins each key with its literal expected value. **The German imperative rule (the operator, 2026-12-14):** the infinitive stays on standard buttons ("Speichern" at `common.de.properties:274`, "Abbrechen", "Geheimnis speichern" in `entry.de.properties`: none of them is a defect); the _du_ imperative applies to full sentences and instructions only. Retry is one wording per kind of text, the same in every place: a retry button is a standard button and reads "Erneut versuchen" (the infinitive), a retry sentence or instruction reads "Versuche es erneut". Today `common.de.properties:85,273,303` read "Erneut versuchen" beside "Versuche es erneut" at `projects.de`, `system.de` and `start.de` (`texts-and-languages.adoc:98-99`): the orchestrator has sorted each site into button or sentence by its drawing site and written the sorted list into this spec ("Closed Lists", A); the lane verifies it. The design text `texts-and-languages.adoc:98-99` ("_Retry_ is … "Versuche es erneut" everywhere", every other act the _du_ imperative) is amended to this rule. The headings written as questions (`README.adoc:342`: "A heading is a statement, not a question") become statements: the closed list is "Closed Lists", B; a confirmation dialog's title stays the act's question by design (`components.adoc:319`) and a field's legend or prompt is not a heading. The English catalogues change where a key's English text must change too. The designer's restored-draft notice ("Your draft from {time} is back.") is a full-width band in the danger tone with a red discard title (DE-21, from PLAN-12): it becomes the neutral notice with a plain title.
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css, pm-dev-frontend:jest-testing
   - Done when: the catalogue test passes and no `de` value named above is English; a new `GermanCatalogueTest` (`pm-api/src/test/java/de/planmarshall/api/message/`) asserts each key of "Closed Lists", C, against its literal expected value in `de` (the expectation is literal, never derived), each key of A against "Erneut versuchen" / "Jetzt erneut versuchen" (buttons) and the sentences listed there against "Versuche es erneut", each key of B in `en` and `de` against its literal statement and none of them ending in `?`, and that no `de` value outside the `operator.` prefix holds `Task`, `Tasks`, `Finding`, `Findings`, `Role`, `Roles` or `Deliverable(s)` as a word; a `ProjectExplorerView` test asserts the setup line of a project being added reads "Schritt 2 von 10: Identität" in `de` for the wire name "Identity" and the raw name for an unknown step; "Tasks" reads "Aufgaben"; every `de` full sentence and instruction that PLAN-11 changes is a _du_ imperative while the standard buttons keep the infinitive; a `ProcessDesigner` test asserts the neutral notice for "Your draft from {time} is back." by its class or `role` (the neutral notice's, not the danger one's) and a plain title of the discard question, never by a computed colour, which a test environment without the component's CSS cannot show (the tone itself is read in the browser check) (evidence order: `test-first`).
4. **The runtime's setup summaries, labelled as the runtime's**
   - What: `SettingsView.svelte:1157` shows the runtime's setup summaries verbatim ("English, models English", "4 models on 2 harnesses") in the German interface (the operator, 2026-12-14): they stay the runtime's own text, not rebuilt from the catalogue, and are LABELLED as the runtime's on screen (a catalogue string in `en` and `de`). The possible localisation of the summary by the engine is a lead for `pm-mcp-core`, recorded in the landing report and not written into that repository from here.
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css, pm-dev-frontend:jest-testing
   - Done when: a `SettingsView` test asserts by markup that an aspect's summary is shown as the runtime's text with the label that names it the runtime's, in `en` and `de`; the landing report records the engine lead (evidence order: `test-first`).
5. **The bottom bar and the casing**
   - What: the bottom bar hyphenates "Entscheidun-gen": `hyphens: none` on its labels; sentence case for the heading "alongside"; "last used since 12:13" reads "last used at 12:13" (`en` and `de`).
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css, pm-dev-frontend:jest-testing
   - Done when: a `BottomBar` component test asserts the labels' class and the `<style>` source read through `stylesheetOf` holds `hyphens: none` on it (jsdom hyphenates nothing; the unbroken "Entscheidungen" is shown in the browser check at 390 px); a catalogue test asserts the sentence case and "last used at" (evidence order: `test-first`).
6. **Browser check**
   - What: the decomposition's failed check, the five mono places, the reports count, the draining System, the focus ring on load, the decision, the German Settings, report, epic and bottom bar, the designer's restored-draft notice and the task rows and the `tool-failed` marker with the app's state label, at 1440, 1024 and 390 px, `en` and `de`, light and dark.
   - Persona: plan-marshall:persona-integration-tester
   - Skills: pm-dev-frontend:javascript
   - Done when: the landing report names each place checked and what was seen (evidence order: `none`).
7. The roles-proposal screen built for a state the catalogue does not have is removed
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:jest-testing
   - Persona: plan-marshall:persona-implementer
8. A person with no stored credential can add one from Settings, and the rotate and replace act keeps its one place
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:jest-testing
   - Persona: plan-marshall:persona-implementer

Done when: (Provenance: folded in 2026-12-17 from the landing analysis of PLAN-19, PR #876 merged as 279de317, finding L2-8 of landings/PLAN-19.md, and the operator's decision of 2026-12-17 at handle-open ("remove it"); read by the orchestrator's leaf and re-read by the orchestrator at 05e053dc: the screens.ts rule roles-propose claims the state roles.propose at :339-341, the mock serves it as an operator wait at onboarding.json:1779, and the catalogue has it as a job leading to roles.consent (state-catalogue/19-onboarding-aspects-models-providers.adoc:108-110); re-read again at this plan's head before anything is removed: when the mock still serves roles.propose as an operator wait, the removal is recorded as not yet possible and the landing report says why, nothing is removed.) RolesProposeScreen.svelte, RolesProposeScreen.test.ts and the roles-propose rule with its import in screens.ts are gone, a test of screens.ts asserts that a state with no rule renders the generic screen and not an error, and no file under pm-web-app/src names RolesProposeScreen. The message key onboard.roles.origin.rejected, which only this screen used, is removed from the en and de catalogues in the same change, and the key onboard.roles.review.reject_departure stays because RolesReview.svelte uses it; a grep of pm-web-app/src and pm-operator/src for each removed key finds nothing, and the en and de catalogues keep the same key set. The landing report states the grep and the run of the web tests; (Provenance: folded in 2026-12-17 from the landing analysis of PLAN-9, PR #879 merged as 99f59e90, finding L1-1 (major, a premise the spec did not cover) of landings/PLAN-9.md; read by the orchestrator's leaf and re-read by the orchestrator at that merge: SettingsView.svelte at 99f59e90 shows the Credentials tab with the empty text web.settings.credentials.none and no entry for a credential, while the base at 99f59e90^1 had CredentialEntry credentialKey="github" in its own section; the lane built what PLAN-9 D5 says, so this is a gap of the spec and not of the lane; re-read again at this plan's head before anything is built, a point that no longer holds is recorded, not built.) With no stored credential the Credentials tab offers the act that adds one, through the existing CredentialEntry, at the place where the list is empty, and with a stored credential the credential's own row carries rotate and replace and no second copy of an add act stands beside it (the rule of PLAN-9 D5 stays: one place per act). A SettingsView test with an empty credential list asserts the add act is present and posts the credential, and fails when the empty-state entry is removed; a test with one stored credential asserts there is no second entry for the same key and fails when one is added (evidence order: mutation-after, one removal run per case). The Playwright case of entry.spec.js that re-pointed the Change test away from the removed link is read at this plan's head: it still drives a path a person can take. The landing report names the test that went red and the removal that did it.

## Closed Lists

Written by the orchestrator on 2026-12-15 from the catalogue at HEAD (`pm-api/src/main/resources/messages/`, file:line as read there); the lane only verifies each entry by grep and records a deviation in the landing report, and no entry is added by the lane. Values are shown decoded (the files carry unicode escapes).

**A. Retry wording, sorted by drawing site.** Buttons (a standard button reads the infinitive): `common.action.retry` (`common.de:273`), `web.frame.live.retry` (`:303`) and `dev.error.act` (`:85`) already read "Erneut versuchen" and stay; to change to "Erneut versuchen": `project.repair.retry` (`projects.de:87`, "Versuche es erneut"; no drawing site in `pm-web-app/src` at HEAD, the key follows the rule), `start.source.retry` (`start.de:38`; `Button` at `SourceList.svelte:153` and `ConfinedFilePicker.svelte:176`), `system.upgrade.try_again` (`system.de:137`; `Button` at `SystemView.svelte:869`), `designer.place.retry` (`designer.de:94`, "Versuch es erneut"; `Button` at `ProcessDesigner.svelte:1679`); and `control.hold.act.retry` (`control.de:172`, "Versuche es jetzt erneut"; the hold dialogue's act button, `HoldResolutionModal.svelte:28`) becomes "Jetzt erneut versuchen" (en "Retry now" stays). Sentences and instructions that already read "Versuche es erneut" and stay: `dev.error.message` (`common.de:84`), `common.error.timeout.fix` (`:213`), `common.error.network_offline.fix` (`:216`), `common.error.invalid_response.fix` (`:225`), `common.field.store_failed` (`:452`), `control.epic.next_unreadable` (`control.de:236`), `web.pair.page.offline` (`pairing.de:10`). Not touched (the terminal's prompt options, PLAN-26): `start.source.try_again` and `start.adopt.failed.retry` (`start.de:195,237`).

**B. Headings written as questions, to become statements** (each is drawn as a heading element; `en` and `de` both change; none ends in `?` afterwards):

| Key (de file:line) | `en` statement | `de` statement |
| --- | --- | --- |
| `project.checkout.title` (`projects.de:88`; `ProjectOnboardingView.svelte:717`) | The project's checkout | Der Checkout des Projekts |
| `project.identity.title` (`projects.de:95`; `ProjectOnboardingView.svelte:756`) | The project's name | Der Name des Projekts |
| `start.choose.title` (`start.de:17`; `StartView.svelte:1124`) | The plan to start | Der Plan, der gestartet wird |
| `start.recipe.choose.title` (`start.de:66`; `StartView.svelte:1160`) | The recipe | Das Rezept |
| `start.sources.title` (`start.de:27`; `StartView.svelte:1322`, `EpicAdoptView.svelte:40`) | What the {kind, select, plan {plan} other {epic}} starts from | Wovon {kind, select, plan {der Plan} other {das Epic}} ausgeht |
| `web.settings.cleanup.title` (`settings.de:39`; `SettingsView.svelte:1531`) | Retention of ended work | Aufbewahrung beendeter Arbeit |
| `onboard.store.choose.title`, `onboard.store.check.title`, `onboard.store.unavailable.title` (`onboarding.de:136,138,140`) | Where this machine keeps its tokens | Wo diese Maschine ihre Tokens aufbewahrt |
| `onboard.defaults.review.title`, `onboard.defaults.validate.title` (`onboarding.de:158,159`) | How plans run on this machine | Wie Pläne auf dieser Maschine laufen |
| `onboard.settings.documents.title` (`onboarding.de:187`) | How documents are taken into a plan | Wie Dokumente in einen Plan übernommen werden |
| `onboard.settings.documents-mode.title` (`onboarding.de:428`) | How documents are taken into a plan | Wie Dokumente in einen Plan gelangen |
| `onboard.settings.plan-defaults.title` (`onboarding.de:429`) | How plans run | Wie Pläne laufen |
| `onboard.settings.cleanup-durations.title` (`onboarding.de:430`) | How long work is kept | Wie lange Arbeit aufbewahrt wird |
| `lesson_source.choose.title` (`lesson_source.de:2`) | The lesson the plan starts from | Die Lesson, von der der Plan ausgeht |

The `onboard.*` and `lesson_source.*` keys are served to the page by the wire's own key names (no static `$t('…')` site in `pm-web-app/src`): the lane confirms in the browser check that each is drawn as a heading and, for a key drawn as a dialog title, keeps the question and records it. Kept as questions by design: every confirmation dialog's title (`components.adoc:319`: `web.confirm.destructive.title`, `common.consent.withdraw.title`, `web.form.unsaved.title`, `control.pause.title`, `control.end.title`, `control.archive.title`, `control.cancel_epic.title`, `control.chat.new_confirm.title`, `designer.confirm.title`, `designer.remove.title`, `devices.revoke.*`, `devices.listener_off.confirm_title`, every `*.consent.title`, `system.confirm.title_upgrade`, `system.cleanup.confirm.title`, `project.release.*`, `project.enrolment.title`, `project.commit.title`, `project.adding.abandon_title`, `start.entry.abandon_title`, `start.issue.grant.title`); the field prompts and legends `decomposition.instruct.title` (`decomposition.de:11`), `start.decomposition.instruct.title` (`start.de:83`), `start.documents.mode.title` (`start.de:138`), `web.settings.documents.title` (`settings.de:44`; a legend).

**C. Pinned `de` values of the glossary and the named English leftovers** (Task = Aufgabe, Finding = Befund, Role = Rolle; "Deliverable" = Liefergegenstand, a wording the operator may change in review before the lane starts). Only the changed word is the edit; every other word of the value stays as at HEAD. Inflections follow the German noun: die Aufgabe/Aufgaben, der Befund/die Befunde, die Rolle/Rollen.

| Key (file:line) | Expected `de` value |
| --- | --- |
| `report.completion.deliverables` (`reports.de:57`) | Liefergegenstände |
| `report.completion.deliverables_none` (`:59`) | noch keine Liefergegenstände: er endete in {phase} |
| `report.completion.deliverables_none_no_phase` (`:60`) | noch keine Liefergegenstände |
| `report.tokens.all_measured` (`:84`) | {total} von {total} Aufgaben gemessen |
| `report.tokens.waste_tasks` (`:95`) | {count, plural, one {# Aufgabe} other {# Aufgaben}} |
| `intent.criteria.no_deliverable` (`intent.de:14`) | noch kein Liefergegenstand |
| `intent.outline.missing_deliverable` (`:55`) | fehlender Liefergegenstand {number} |
| `overview.progress.tasks` (`overview.de:69`) | {done} von {total} Aufgaben |
| `overview.state.pausing` (`:54`) and `control.plan.state.pausing` (`control.de:27`) | hält {point, select, task {nach der Aufgabe} other {nach der Phase}} an |
| `overview.needs.short.findings` (`:29`) | Befunde |
| `overview.needs.findings` (`:34`) | neue Befunde |
| `overview.epic.findings` (`epic_view.de:22`) | Befunde |
| `overview.epic.new_findings` (`:29`) | {count, plural, one {# neuer Befund} other {# neue Befunde}} |
| `overview.epic.tokens_scope` (`:31`) | {plans, plural, one {# Plan} other {# Pläne}} und die eigenen Aufgaben des Epics |
| `overview.epic.tokens_own` (`:33`) and `epic.views.tokens_own` (`:64`) | die eigenen Aufgaben des Epics |
| `epic.views.not_measured` (`:43`) | {count, plural, one {# Aufgabe nicht gemessen} other {# Aufgaben nicht gemessen}} |
| `control.epic.findings_review` (`control.de:99`) and `control.archive.review_findings` (`:122`) | Prüfe die Befunde |
| `control.epic.findings_review.title` (`:100`) | Lies die Befunde des Epics und entscheide jeden einzelnen |
| `control.archive.open_findings` (`:117`) | offene, noch nicht entschiedene Befunde |
| `control.archive.carried` (`:121`) | kommen mit ins Archiv: {findings, plural, one {# behaltener Befund} other {# behaltene Befunde}} · {watches, plural, one {# Beobachtung} other {# Beobachtungen}} |
| `control.review.title` (`:137`) | {epic} · {register, select, findings {Prüfung der Befunde} other {Prüfung der Beobachtungen}} |
| `control.review.keep_finding` (`:145`) | {register, select, findings {Behalte es als Befund} other {Verschiebe es zu den Befunden}} |
| `control.pause.after_task` (`:36`) | Nach der laufenden Aufgabe |
| `control.chat.at_boundary` (`:250`) | gilt nach der laufenden Aufgabe |
| `control.end.what_ends` (`:45`) | die laufende Arbeit: {jobs, plural, one {# Job} other {# Jobs}}, {tasks, plural, one {# Aufgabe} other {# Aufgaben}} |
| `control.chat.starter.plan` (`:289`) | {n, select, 1 {Welche offene Aufgabe ist am riskantesten?} 2 {Schlag einen zusätzlichen Test vor.} other {Warum ist er in dieser Phase?}} |
| `control.chat.knows.item` (`:312`) | the value at HEAD with `tasks {{count} Tasks}` replaced by `tasks {{count} Aufgaben}` |
| `control.chat.line.decision_opened` (`:324`) | the value at HEAD with `task {: blockiert einen Task}` replaced by `task {: blockiert eine Aufgabe}` |
| `decision.blocks.task` (`decisions.de:8`) | blockiert eine Aufgabe; der Plan läuft weiter |
| `designer.validate.findings` (`designer.de:63`) | {count, plural, one {# Befund} other {# Befunde}}: Sie kann nicht platziert werden. |
| `designer.place.project_findings` (`:86`) | {project}: {count, plural, one {# Befund} other {# Befunde}} |
| `error.unit_invalid.cause` (`error.de:163`) | Die Prüfung hat Befunde gefunden, die behoben werden müssen. |
| `error.unit_invalid.fix` (`:164`) | Öffne die Befunde, behebe sie und prüfe die Einheit erneut. |
| `common.tokens.coverage` (`common.de:241`) | {unmeasured} von {total, plural, one {# Aufgabe} other {# Aufgaben}} nicht gemessen{reason, select, none {} other {: {reason}}} |
| `common.consent.kind.model_cost` (`:202`) | die Tokens einer Aufgabe einer Rolle freigeben |
| `plan.node.kind.tasks` (`plan_view.de:27`) | Aufgaben |
| `plan.node.child_tasks` (`:33`) | Aufgaben in diesem Teil |
| `plan.node.no_activity` (`:38`) | Dieser Teil hat keine Aktivität auf Aufgabenebene. Zustand und Dauer stehen oben. |
| `plan.leaf.tasks_done` (`:44`) | {done} von {total} Aufgaben fertig |
| `plan.activity.loading` (`:143`) | Aufgabenaktivität wird geladen… |
| `project.step.roles` (`projects.de:82`) | Rollen |
| `project.setup.operator_files` (`:128`) | die Operator-Datei und das Rollen-Set sind gültig |
| `project.qualify.consent.title` (`:140`) | Die Rollen für {project} qualifizieren? |
| `project.qualify.consent.runs` (`:141`) | eine Qualifizierungsaufgabe pro Rolle auf ihrem zugewiesenen Modell: {count, plural, one {# Aufgabe} other {# Aufgaben}} |
| `project.qualify.consent.never` (`:142`) | ändert die Zuweisung der Rollen |
| `project.qualify.consent.if_not` (`:143`) | die Rollen bleiben unqualifiziert und ihre Aufgaben nehmen ihren vorsichtigen Fallback; ein späterer Lauf der Einrichtung bietet es wieder an |
| `project.qualify.progress` (`:144`) | Die Rollen werden qualifiziert: {done} von {total} fertig |
| `project.enrich.consent.runs` (`:146`) | eine Aufgabe der Rolle enrich pro Modul: {count, plural, one {# Aufgabe} other {# Aufgaben}} |
| `project.chat.waiting` (`:228`) | Die Rolle antwortet… |
| `project.chat.disabled.no_role` (`:230`) | Für diese Fragen ist keine Planungsrolle eingerichtet. |
| `onboard.roles.review.title`, `onboard.roles.validate.title` (`onboarding.de:88,92`) | Gib jeder Rolle ein Harness und ein Modell |
| `system.work.tasks_console` (`system.de:25`) | Aufgaben  {running} laufen · {queued} in der Warteschlange |
| `system.confirm.what` (`:68`) | the value at HEAD with `{tasks, plural, =0 {} one { · # Task} other { · # Tasks}}` replaced by `{tasks, plural, =0 {} one { · # Aufgabe} other { · # Aufgaben}}` |
| `system.confirm.drain_explain` (`:72`) | Nichts Neues startet. Jede laufende Aufgabe und jeder Job wird fertig, dann stoppt die Runtime. |
| `system.confirm.now_explain` (`:74`) | Laufende Aufgaben werden zurückgezogen und Jobs gestoppt. Alles geht beim nächsten Start vom letzten gespeicherten Stand weiter. |
| `system.cleanup.residue.step` (`:205`) | the value at HEAD with `tasks {Einträge beendeter Tasks}` replaced by `tasks {Einträge beendeter Aufgaben}` |
| `project.adding.step` (`projects.de:13`) | Schritt {step} von {total}: {name} (unchanged; the `{name}` argument is the catalogue's step name, see Deliverable 3) |

Not here (PLAN-26): every key with the prefix `operator.` (`operator.de.properties` and `operator.plan.tokens.coverage`, `plan_view.de:181`), the terminal's German texts.

## Standing Constraints

- **The German rule set (the operator, 2026-12-14 and 2026-12-15; hosted HERE, cited by name by every plan that adds a `de` string, never repeated there).** (1) Full sentences and instructions use the _du_ imperative; the standard buttons keep the infinitive ("Speichern", "Abbrechen", "Erneut versuchen"); a retry sentence reads "Versuche es erneut". (2) The glossary applies to the whole catalogue, in a sentence and in a compound: Task = Aufgabe, Finding = Befund, Role = Rolle; no English noun stands inside a German sentence (Plan, Epic, Job and Harness are the product's own words and stay). (3) Text served by the runtime stays the runtime's and is labelled as the runtime's on screen (Deliverable 4). (4) A key this plan changes is pinned with its literal expected value ("Closed Lists", C); every new `de` string of any plan is covered the same way, by a literal expectation in the plan's own catalogue test, and passes the glossary check of `GermanCatalogueTest`. A conflict between a plan's string and this rule is decided by the rule.
- **Svelte standards (the operator, 2026-11-29).** Before the first change to a `.svelte` file or a Svelte module, load the skill `svelte-core-bestpractices` and apply it beside `pm-dev-frontend`. It is a global skill without a bundle, deliberately NOT on the `Skills:` lines (the lane would stop with `named_skill_not_found`). A harness that cannot load it is a blocker reported to the operator. Where it and this repository disagree, the repository wins. The landing report states `skills added: svelte-core-bestpractices, modern-web-guidance, reason: operator standing rule 2026-11-29`.
- **Modern Web Guidance (the operator, 2026-11-29).** Before the first change to HTML, CSS or client-side code of `pm-web-app`, also load the global skill `modern-web-guidance` (`pm-web-app/doc/developer/modern-web-guidance.adoc`); use only its `search` and `retrieve`, with `DISABLE_TELEMETRY=1`; never `legacy-scan`, `set-allow-volatile-features` or `set-allow-origin-trials`, never commit a `.mwgrc`. Adapt a guide to Svelte, never paste it, never let it add a dependency. Name the guides applied in the landing report.
- **Layout evidence (the operator, 2026-12-14).** The component tests run in jsdom with no component CSS and no layout (`vite.config.ts:162-194`; every geometry unit test today mocks its numbers), so a claim about geometry (one line, wraps, cut, an edge, fits, a width) is never asserted by a component test or a computed style there, and neither is a colour, a face or a ring: no assertion of a computed colour or computed style in jsdom. A MAJOR finding's geometry is asserted first-failing in Playwright at its named width (`boundingBox`, `scrollWidth <= clientWidth`, a height against the line height; the helpers `expectNoHorizontalOverflow` and `expectWithinViewport` of `pm-web-e2e/tests/mobile.spec.js:31-42` are the pattern). Every other claim about how a thing is drawn is asserted by markup or class in the component test plus the component's `<style>` rule read through `stylesheetOf` (`pm-web-app/src/lib/test/stylesheet.ts`), and shown in the browser check.
- Build and test through Maven only: the module builds, `PM_MOCK_WEB_PORT=20110 PM_WEB_PORT=20111 ./mvnw -pl pm-web-e2e verify -Pe2e -am`, the full `./mvnw verify` and `./mvnw verify -Ppre-commit` at the head. Ports: mock web `20110`, app `20111` (`AGENTS.md`: `20000 + 10 × NN`; the operator, 2026-12-14: no two plans share a pair).
- **No new dependency or plugin, and no new component** (a new component is the operator's decision: stop and report). Java 25, no generic `Exception`/`RuntimeException` caught or thrown in production code, JUnit 5 only, input test data from `Generators` with `@EnableGeneratorController`, contract values literal. No `{@html}` with model or engine text, no timer wait in a test. No raw `button`/`input` where the component vocabulary has the piece (`vocabularyLint`). Pre-1.0: no shim.
- ZERO Sonar findings on the new code of the pull request; state `sonar_open_new_issues=N` in the landing message (`unknown` for a failed read, never `0`). No `NOSONAR`; a dismissal only on the operator's selection.
- The merge rule (`CLAUDE.md`, Git Workflow): the run merges its own pull request once every review thread has a reply and is resolved, every review-body item is answered, some head has had one CodeRabbit review, the build and Sonar are green. The pull request body states thread count, resolved count and review-body items from `ci pr comments`. Commits end with `Co-Authored-By: plan-marshall <noreply@cuioss.de>`; no generator footer.
- Write-set discipline: the main checkout is never edited; work only in the session's own worktree and branch. Other plans run at the same time: never stop or reuse a process this worktree did not start.

## Claim Labels

- HYPOTHESIS (read by PLAN-1's session at `1d1e0295`; verify-at-outline): cluster CL-7, findings VA-38 to VA-43 and VA-55 (colour and face at rest; VA-41 to VA-43 are polish); cluster CL-8, findings VA-44 to VA-47 (German and wording; VA-44 is the major one, VA-47 polish); which VA number belongs to which sentence is in the assessment document
  - verdict: corroborated | checked_at: dd782ddc7d4a412ad38f92042360220cbe03aa5d | by: ui-improvements-2/cleanup | rescoped: n/a | evidence: visual-assessment-2026-12.adoc:792-793 gives CL-7 and CL-8 with the stated membership; severities match; the visual state after PLAN-6, 9 and 10 was not re-observed
- OBSERVED: the assessment document is in PLAN-1's pull request #829; the screenshot names are in inbox messages `claude-ui-visual-assessment-007` and `-008`; the German message keys are named with file and line in the second one
  - verdict: corroborated | checked_at: dd782ddc7d4a412ad38f92042360220cbe03aa5d | by: ui-improvements-2/cleanup | rescoped: n/a | evidence: assessment added by commit 7741bacd (#829); archived inbox -007 and -008 name screenshots and the German keys with file:line
- HYPOTHESIS: the English catalogue files named in `-008` change only where the English text itself must change; the register's `OD 30` (`L3-12`, German texts of the TERMINAL client) is a different client and is not merged here
  - verdict: corroborated | checked_at: dd782ddc7d4a412ad38f92042360220cbe03aa5d | by: ui-improvements-2/cleanup | rescoped: n/a | evidence: -008 lists the English files; L3-12 and OD 30 are the terminal German option texts, a different client; the change-only-where-needed half is a plan intention

## Expected Surface

- OBSERVED: `pm-web-app/src/lib/views/EpicDecompositionView.svelte`
- OBSERVED: `pm-web-app/src/lib/views/PlanView.svelte`
- OBSERVED: `pm-web-app/src/lib/components/NodeNarrative.svelte`
- OBSERVED: `pm-web-app/src/lib/components/LocalChangesDiffPreview.svelte`
- OBSERVED: `pm-web-app/src/lib/views/ReportsView.svelte`
- OBSERVED: `pm-web-app/src/lib/views/SettingsView.svelte`
- OBSERVED: `pm-web-app/src/lib/views/SystemView.svelte`
- OBSERVED: `pm-web-app/src/lib/views/CompletionReportView.svelte`
- OBSERVED: `pm-web-app/src/lib/components/CredentialEntry.svelte`
- OBSERVED: `pm-web-app/src/lib/components/SourceList.svelte`
- OBSERVED: `pm-web-app/src/lib/views/DecisionView.svelte`
- OBSERVED: `pm-web-app/src/lib/shell/BottomBar.svelte`
- OBSERVED: `pm-api/src/main/resources/messages/reports.de.properties`
- OBSERVED: `pm-api/src/main/resources/messages/overview.de.properties`
- OBSERVED: `pm-api/src/main/resources/messages/overview.en.properties`
- OBSERVED: `pm-api/src/main/resources/messages/common.de.properties`
- OBSERVED: `pm-api/src/main/resources/messages/entry.de.properties`
- OBSERVED: `pm-api/src/main/resources/messages/projects.en.properties`
- OBSERVED: `pm-api/src/main/resources/messages/projects.de.properties`
- OBSERVED: `pm-api/src/main/resources/messages/settings.en.properties`
- OBSERVED: `pm-api/src/main/resources/messages/settings.de.properties`
- OBSERVED: `pm-api/src/main/resources/messages/start.en.properties`
- OBSERVED: `pm-api/src/main/resources/messages/start.de.properties`
- OBSERVED: `pm-api/src/main/resources/messages/system.de.properties`
- OBSERVED: `pm-web-app/src/lib/views/ProcessDesigner.svelte`
- OBSERVED: `pm-web-app/src/lib/views/ProcessDesigner.test.ts`
- OBSERVED: `pm-web-app/src/lib/views/PlanView.test.ts`
- OBSERVED: `pm-web-app/src/lib/views/ProjectExplorerView.svelte` (the setup line `project.adding.step`, `:1162-1166`)
- OBSERVED: `pm-web-app/src/lib/views/ProjectOnboardingView.svelte` (`stepKey`, `:315`; the step headings)
- OBSERVED: `pm-web-app/src/lib/views/StartView.svelte`, `pm-web-app/src/lib/views/EpicAdoptView.svelte`, `pm-web-app/src/lib/components/SourceList.svelte` and `ConfinedFilePicker.svelte` (the headings and the retry buttons of the closed lists)
- OBSERVED: `pm-web-app/src/lib/components/HoldResolutionModal.svelte` (the hold dialogue's retry act)
- OBSERVED: `pm-api/src/main/resources/messages/control.en.properties` and `control.de.properties`, `plan_view.de.properties`, `epic_view.de.properties`, `decisions.de.properties`, `designer.en.properties` and `designer.de.properties`, `error.de.properties`, `intent.de.properties`, `onboarding.en.properties` and `onboarding.de.properties`, `lesson_source.en.properties` and `lesson_source.de.properties` (the closed lists)
- OBSERVED: `pm-api/src/test/java/de/planmarshall/api/message/GermanCatalogueTest.java` (new; the pinned values and the glossary check)
- OBSERVED: `doc/design/shared/texts-and-languages.adoc` (the retry rule at `:98-99`, amended to the operator rule)
- OBSERVED: `pm-web-app/src/lib/views/onboarding/RolesProposeScreen.svelte`
- OBSERVED: `pm-web-app/src/lib/views/onboarding/RolesProposeScreen.test.ts`
- OBSERVED: `pm-web-app/src/lib/views/onboarding/screens.ts`
- OBSERVED: `pm-api/src/main/resources/messages/onboarding.de.properties`
- OBSERVED: `pm-api/src/main/resources/messages/onboarding.en.properties`
- OBSERVED: `pm-web-app/src/lib/views/SettingsView.test.ts`
- OBSERVED: `pm-web-e2e/tests/entry.spec.js`

## Dependencies and Sequencing

- Depends on: PLAN-6, PLAN-10, PLAN-13
- It runs last of the WS-03 view plans, after the declared edges PLAN-6, PLAN-10 and PLAN-13 (PLAN-7, 8, 9, 10 precede it through PLAN-10; the first wave 4, 5, 16 precedes them), and PLAN-13 owns the process tree and the outline sites (see Deliverable 1, site ownership). PLAN-26 (the terminal's colour, degradation and German) is no longer ordered after this plan (the edge was lifted on 2026-12-15): it states the same German rule set itself and shares message catalogues with this plan. Overlaps with: PLAN-2 (`SettingsView.svelte`, `DecisionView.svelte`), PLAN-5 (`ReportsView`, `SettingsView`, `SystemView`, `CompletionReportView`, `SourceList`, `DecisionView`), PLAN-8, PLAN-9 and PLAN-10 (view files) and PLAN-2's new `shortcuts.*.properties` catalogue (measured with `corpus cross-check` after staging). Mostly small hunks in files the others restyle, each taking the merge of the plan before it. The running node's colour, the leaf-task badges and DE-32 inside the process tree and the outline are PLAN-13's alone (Deliverable 4); PLAN-11 owns every site outside them.
- Adjacent to: the German texts of the terminal client (register A, `OD 30`), a different client.

## Hand-Off Command

```text
/plan-marshall-runbook-lane plan=.plan/orchestrator/ui-improvements-2/plans/PLAN-11-web-colour-and-german.md
```

## Write-Boundary

The plan implementing this spec touches only its own repository source and tests. It creates and edits NO file under `.plan/orchestrator/` other than
its own `inbox/{sender}-{seq}` message — the orchestrator owns every other ledger write — and reports its outcome through its PR and its inbox
message. The inbox exception's qualifiers and the sole sanctioned write mechanism are stated in
`persona-plan-orchestrator/standards/orchestration-model.md` § Ledger Write-Boundary.
