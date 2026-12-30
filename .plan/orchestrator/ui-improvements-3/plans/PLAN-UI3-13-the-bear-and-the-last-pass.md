# PLAN-UI3-13: The bear in its places, the German acts, and the last pass over the web app

epic: ui-improvements-3
workstream: WS-05

> Staged plan spec for `/land-spec`, cut on 2026-12-27 on the operator's word ("yes" to cutting and staging the web and terminal plans).
> Sources: the two reviews in `.plan/archived-orchestrators/ui-improvements-2/reviews/`, the agreed design in `doc/design/`, the decisions in `.plan/orchestrator/ui-improvements-3/epic.md`. Where each finding sits in the code: `.plan/orchestrator/ui-improvements-3/located/`.

## Objective

Plan B of the design review, and the pass that needs everything else in place: the operator's decision for the du form in German acts, one size for heads, one edge for acts.

## Deliverables

1. **The poses**
   - What: Each place gets its own pose. The 36 files (`source` and eight poses, whole and bust, `1x` and `2x`) are in `pm-web-app/src/lib/assets/mascot/` since PLAN-UI3-2, and every pose draws `source` today. `MASCOT_POSES` gets `confused` and `questioning`, and each pose its own files with their own width. The bear of the rail stays `source`. The tests that expect `source` for every pose change, and the size test covers every row.
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css
   - Persona: plan-marshall:persona-implementer
   - Done when: each statement above has a test that fails before the change and passes after it; what no test can show is named in the landing; the documents of the design say what is built (evidence order: `test-first`).
2. **One place chooses the pose**
   - What: By the code of the error; the 37 places of the table show theirs, the other 109 stay without. `heldFigure.ts` holds the whole `searching` figure only; the design asks for its bust too.
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css
   - Persona: plan-marshall:persona-implementer
   - Done when: each statement above has a test that fails before the change and passes after it; what no test can show is named in the landing; the documents of the design say what is built (evidence order: `test-first`).
3. **German acts in the du form**
   - What: "Speichere", "Starte den Plan"; the words for leaving stay ("Abbrechen", "Zurück", "Schließen", "Später"). `texts-and-languages.adoc:93,99,100` and `GermanCatalogueTest` follow, "Erneut versuchen" too. The catalogues are shared, so the terminal's screens and tests follow in this pull request.
   - Findings:
     - WR2-200 (minor): German words of the onboarding and the settings: "steward" and "Steward"; "Eintragen" and "einschreiben"; "Anbieter" and "Provider"; "einen Token" and "ein Token"; acts in two forms ("Prü…
     - WR2-312 (polish): Acts in German: "Einen Pull Request übernehmen", "Die Epics öffnen", "Entscheidung öffnen" and "Aufschlüsselung ausblenden" are infinitives beside "Starte den Plan".
     - WR2-092 (minor): Epic, plan rows in German: A staged plan is "vorgemerkt" in the rows and "vorgesehen" in the counts.
     - WR2-286 (polish): rail and the button in the head of Settings: The rail says "Process Designer", the button and the page itself "Process designer".
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css
   - Persona: plan-marshall:persona-implementer
   - Done when: each finding above has a test that fails before its repair and passes after it, or one line in the landing that says why none can or that the finding is not true; the documents of the design say what the client shows (evidence order: `test-first`).
4. **The last places**
   - What: Acts at one edge in the settings. Then a look at every view this epic changed, in both languages, at 390 and 1440: what the plans broke between them is repaired here. `brand-s12-screenshots.spec.js` fails in two cases on `main`: *revoked device* looks for the tab `Access`, which is `Zugang` in German, and *rail-foot bear* expects the bear on `fully-onboarded`, where What waits draws its own figure and hides him.
   - Findings:
     - WR2-215 (minor): Settings, act of a row: The act stands left below its row in Setup, right in Credentials, and within one list at both places: Consents at 768 en has the first "Withdraw" at the right, the…
   - Handed over by `ui-improvements-2` on 2026-12-29, read again in the code at `fea1e09e3`:
     - `pm-web-e2e/tests/visual.spec.js` (VD-V-07) does not exist: one screenshot for each view and theme at 1440 and 390 px, and more than 0.5 % of changed pixels fails. The operator decided on 2026-12-15 that it comes after the web plans, so that its first pictures show the final screens. The pictures do not count into the 90 files; say so in the pull request.
     - Seen in pictures only, at 390 px in German: the tables _By role_ and _By model_ of the report crushed; `Erneuere` and `Ersetze` about 20 px high; the opener of the designer's units below 44 px; pages wider than the screen. Look first, then repair.
     - Not read again: the gutter line of the designer and the rename of a device have no test; `RadioGroup` and `Button` pass a style on to older callers; `TextArea` `onkeyup` and `ThemeChoice` `legendHidden` are missing in `components.adoc`.
   - From the document review handed over by `ui-improvements-2` on 2026-12-29: UC-ONB-11, UC-PLN-7 and UC-PLN-8 are built and `not verified` in the review's matrix (#1041). This pass walks the three in Chrome against their use cases and writes the verdict into `doc/claude_review/use-cases/analysis.adoc`. With them it walks the paragraph _Don't ask again_ of UC-SYS-1 (documentation #308), built by PLAN-UI3-12.
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css
   - Persona: plan-marshall:persona-implementer
   - Done when: each finding above has a test that fails before its repair and passes after it, or one line in the landing that says why none can or that the finding is not true; the documents of the design say what the client shows (evidence order: `test-first`).
5. **The list for PLAN-UI3-3**
   - What: Every copied part that changed in the web plans of this epic, with its finding or decision, as rule 7 of the epic asks.
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css
   - Persona: plan-marshall:persona-implementer
   - Done when: each statement above has a test that fails before the change and passes after it; what no test can show is named in the landing; the documents of the design say what is built (evidence order: `test-first`).
6. **Back and Forward ask before typed text is lost**
   - What: The operator, 2026-12-30: the web app asks at the browser's Back and Forward too, as at every other leave of a changed form. Today the shell adopts the address in its `popstate` listener (`routes/+layout.svelte:329`) whatever a guard answers, and `UnsavedChangesGuard.svelte:99` lets a navigation of that type pass. Every entry the app writes carries its position (`writeAddress` in `navigation/history.ts`, the one writer; `writeEndedPage` and the two other `replaceState` calls keep it). A step over a changed form is taken back by the difference of the positions, the app's own dialog asks, _Stay_ leaves page, address, text and the history as they were, _Leave_ takes the same step once.
   - Not asked: a form without changes, an entry the app did not write (no position, so nothing can be taken back), a step out of the app (the browser's own prompt has it).
   - The design says the opposite today and follows: `components-fields.adoc:115`, `project-onboarding.adoc:52`, `starting-work.adoc:232`.
   - Skills: pm-dev-frontend:javascript
   - Persona: plan-marshall:persona-implementer
   - Done when: browser tests press Back and Forward over a changed form of the start, of a project's setup and of the settings: _Stay_ keeps text and address, and a second Back asks again; _Leave_ arrives where the step led, and Forward still leads back; a step over several entries (the list behind the Back button) and two quick presses end on one question and the right entry; an unchanged form is left without a question; the page of Ended work is still found by Back (evidence order: `test-first`).

### Settle first

- Deliverable 6: SvelteKit keeps its own index in the state of an entry and steps back itself when a `popstate` navigation is cancelled; the comment in `UnsavedChangesGuard.svelte:24-30` (read at `0210c599f`, after #1059) says why that was not used. Read it first, and use one mechanism, not both: the guard #1059 left, with its one question for several forms and its `canLeave`.
- Settled by PLAN-UI3-2: a bear, "the marshal", eight poses and `source`. `thumbs-up` and `hat-off` are spare and have no files in the app.
- **A trap:** `NavRail.test.ts:434-440` compares the rail with `mascotFiles('welcome', 'bust')`. Once `welcome` has its own files it fails; compare with `source`, do not change the CSS.
- Each bust is drawn by the model: `source` ends at the shoulders, the poses at the chest or lower. `brand-mark-mascot.adoc:79` says "head and shoulders" for all, `components-brand.adoc:45` names eight poses; both follow the code. The comment in `routes/dev/components/+page.test.ts:12` names a limit that no longer holds.
- Three places are missing in the table of `brand-mark-mascot-places.adoc`: `SourceList`, `DecompositionReviewView` and one in `SystemView`, all without a bear.

## Standing Constraints

- **Runner:** `/land-spec`; `.claude/skills/land-spec/SKILL.md` governs setup, builds, gates, reviews, merge and landing.
- **At most 90 changed files** in a pull request; the estimate is about 112, so **two pull requests**: deliverables 1, 2 and 6 (about 62), then 3 to 5 (about 50). Count at the setup and again before the pull request; above 90, split by deliverable so that each part builds alone.
- **The located lines are leads.** They were read at `a279b859f`, before other plans of this epic landed: read each place again, and look at the screen in both languages before repairing what was only read. A finding that is already repaired is named in the landing with the line that proves it.
- **A decision wins over a finding's proposal:** _The collected questions, answered_ and _From the landing of PLAN-43_ in `epic.md`. What the design does not say is a question to the operator, not a choice of the run.
- **The client writes the words,** the runtime serves a key with its values. Where only the mock was changed because a real runtime does not serve it yet, the landing lists the member as an ask to core or the daemon; nothing is filed there without the operator's word.
- **Texts belong to both clients:** a changed key is searched in `pm-web-app` and `pm-operator`, and the tests of both follow. German acts in the du form; words for leaving stay.
- **Ports:** mock web `21130`, app `21131`. Never stop or reuse a process this worktree did not start.
- **No new dependency or plugin.** Java 25, no generic exception caught or thrown, JUnit 5 only, input from `Generators`; no timer wait in a test; `svelte/store` stays the state model; no shim and no second spelling.
- **The theme audit runs on `main` only,** so no check of a pull request sees it break (#1017 did, #1019 repaired it). Run `npm run test:theme` in `pm-web-e2e` before each pull request that changes a view's layout, its first screen or its colours, and correct its steps in the same pull request.
- **Zero open Sonar findings** on the new code; `sonar_open_new_issues=N` in the landing message (`unknown` for a failed read, never `0`). A dismissal only on the operator's selection.
- **Web skills (the operator, 2026-11-29):** load `svelte-core-bestpractices` before the first change to a Svelte file and `modern-web-guidance` before the first change to HTML, CSS or client code (only `search` and `retrieve`, with `DISABLE_TELEMETRY=1`). Where they disagree with this repository, the repository wins.
- **Parts copied by `cui-workflow`** (rule 7 of the epic) that change here are named in the landing, each with its finding or decision.
- The main checkouts are never edited; work only in the session's own worktree and branch. Other plans run at the same time.

## Claim Labels

- OBSERVED: each finding was seen on a screen by the review of 2026-12-26 — read in `findings.md` of the review
- HYPOTHESIS: the cause and the files of each finding — read by sub-agents at `a279b859f`, not run; confirm at the lines in `located/` (verify-at-outline)
- HYPOTHESIS: the pull request is about 112 files in two parts, each below 90 — confirm by counting at the setup (verify-at-outline)

## Expected Surface

The unit test beside each named part belongs to it. New files are named in the deliverables.

- HYPOTHESIS: `pm-web-app/src/lib/assets/mascot/mascotFiles.ts`
- HYPOTHESIS: `pm-web-app/src/lib/components/MascotFigure.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/MascotFigure.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/components/ErrorState.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/ErrorState.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/components/EmptyState.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/EmptyState.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/stores/heldFigure.ts`
- HYPOTHESIS: `pm-web-app/src/lib/stores/heldFigure.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/views/SettingsView.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/SettingsView.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/shell/NavRail.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/shell/NavRail.test.ts`
- HYPOTHESIS: `pm-api/src/test/java/de/planmarshall/api/message/GermanCatalogueTest.java`
- HYPOTHESIS: `pm-api/src/test/java/de/planmarshall/api/message/MessageCatalogueTest.java`
- HYPOTHESIS: `pm-web-app/src/lib/i18n/catalogue.test.ts`
- HYPOTHESIS: `pm-web-app/src/routes/dev/components/+page.svelte`
- HYPOTHESIS: `pm-web-app/src/routes/dev/components/+page.test.ts`
- HYPOTHESIS: `pm-web-e2e/tests/brand-s12-screenshots.spec.js`
- HYPOTHESIS: `pm-web-e2e/tests/text-guard.spec.js`
- HYPOTHESIS: `pm-api/src/main/resources/messages/onboarding.en.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/onboarding.de.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/common.en.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/common.de.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/settings.en.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/settings.de.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/operator.en.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/operator.de.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/enrolment.en.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/enrolment.de.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/control.en.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/control.de.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/decomposition.en.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/decomposition.de.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/plan_view.en.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/plan_view.de.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/git_sources.en.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/git_sources.de.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/projects.en.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/projects.de.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/epic_view.en.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/epic_view.de.properties`
- HYPOTHESIS: `doc/design/shared/texts-and-languages.adoc`
- HYPOTHESIS: `doc/design/web-app/brand-mark-mascot.adoc`
- HYPOTHESIS: `doc/design/web-app/brand-mark-mascot-places.adoc`
- HYPOTHESIS: `doc/design/web-app/components-brand.adoc`
- HYPOTHESIS: `pm-web-app/src/lib/views/CleanupView.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/CompletionReportView.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/DecisionView.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/EpicDecompositionView.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/EpicView.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/InboxView.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/OverviewView.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/PlanView.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/ProjectExplorerView.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/ProjectOnboardingView.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/ReportsView.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/StartView.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/SystemView.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/OnboardingView.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/PairingView.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/onboarding/MissingScreen.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/onboarding/CompletedScreen.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/onboarding/ModeScreen.svelte`
- HYPOTHESIS: `pm-web-e2e/tests/pairing.spec.js`
- HYPOTHESIS: `pm-web-e2e/tests/visual.spec.js`
- HYPOTHESIS: `doc/claude_review/use-cases/analysis.adoc`
- OBSERVED: `pm-web-app/src/lib/navigation/history.ts`
- OBSERVED: `pm-web-app/src/lib/forms/UnsavedChangesGuard.svelte`
- OBSERVED: `pm-web-app/src/lib/forms/index.ts`
- OBSERVED: `pm-web-app/src/lib/stores/runtime.ts`
- OBSERVED: `pm-web-app/src/routes/+layout.svelte`
- HYPOTHESIS: `pm-web-e2e/tests/navigation.spec.js`
- OBSERVED: `doc/design/web-app/components-fields.adoc`
- OBSERVED: `doc/design/shared/project-onboarding.adoc`
- OBSERVED: `doc/design/shared/starting-work.adoc`

## Dependencies and Sequencing

- Depends on: PLAN-UI3-2, PLAN-UI3-5, PLAN-UI3-7, PLAN-UI3-8, PLAN-UI3-9, PLAN-UI3-10, PLAN-UI3-11, PLAN-UI3-12, PLAN-UI3-24, PLAN-UI3-25, PLAN-UI3-26, PLAN-UI3-27
- It runs last among the web plans that change what a person sees; PLAN-UI3-23 follows with the syntax: words and pictures touch every view. It then hands PLAN-UI3-3 the list of changed originals.

## Hand-Off Command

```text
/land-spec .plan/orchestrator/ui-improvements-3/plans/PLAN-UI3-13-the-bear-and-the-last-pass.md
```

## Write-Boundary

The plan implementing this spec edits repository source and ITS OWN plan directory only. It never creates, edits, or deletes any file under `.plan/orchestrator/`, with the one exception of its own `inbox/{sender}-{seq}` message through the inbox verb; the exception's qualifiers and the sole sanctioned write mechanism are stated in `persona-plan-orchestrator/standards/orchestration-model.md` § Ledger Write-Boundary.
