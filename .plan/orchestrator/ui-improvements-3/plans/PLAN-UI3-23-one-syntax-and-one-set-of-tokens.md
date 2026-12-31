# PLAN-UI3-23: One syntax, one set of tokens, and an audit that sees every state

epic: ui-improvements-3
workstream: WS-05

> Staged plan spec for the runbook lane, on the operator's word of 2026-12-28 ("A plan of its own" for the older Svelte syntax).
> Sources: the code audit of 2026-12-27 in `.plan/orchestrator/ui-improvements-3/reviews/2026-12-27-web-code/`, the landing record `.plan/orchestrator/ui-improvements-3/landings/PLAN-UI3-1.md`, the decisions in `.plan/orchestrator/ui-improvements-3/epic.md`.

## Objective

About 77 Svelte files still use the syntax of Svelte 4 (`export let`, `$:`, `on:`, `<slot>`), several mixed with runes in one file. The same shared parts carry most of the leftovers in weights, sizes and colours. After the web plans have rewritten what they had to, this plan brings the rest into one form, and repairs the audit so that the next full run sees every state it names. Nothing a person sees changes, except where a finding says so.

## Deliverables

1. **The shared parts in runes syntax**
   - What: components, shell and templates (58 files at the cut): `$props`, `$derived`, `$effect` only where something outside is synchronized, event attributes, snippets for slots. `Button` and `Dialog` first, because every view uses them; callers follow in the same commit. `svelte/store` stays.
   - Skills: pm-dev-frontend:javascript
   - Persona: plan-marshall:persona-implementer
   - Done when: a search finds none of the four old forms in these files; every existing test passes with no assertion weakened; the browser suite is green (evidence order: `none`, the behaviour stays).
2. **The views in runes syntax**
   - What: what is left of the 19 views and pages when this plan starts; `StartView` last and in a commit of its own (2,142 lines of `$:` chains at the cut). Each chain that hides an order or a stale value gets a test before it is changed.
   - Skills: pm-dev-frontend:javascript
   - Persona: plan-marshall:persona-implementer
   - Done when: as deliverable 1, for all of `pm-web-app/src`; a lint rule or a test then fails for a file that brings an old form back (evidence order: `test-first` for that check).
3. **The shared components and the tokens**
   - What: findings of `/ui-audit web code full`, each in full in `.plan/orchestrator/ui-improvements-3/reviews/2026-12-27-web-code/findings.md`. "Disabled" uses the token colours everywhere, no opacity.
   - Findings:
     - WC-221 (minor): The Dialog is a hand-built `div role="dialog"`, not the native `<dialog>` the design decides
     - WC-222 (minor): Feature composites write raw inputs where the vocabulary has the field
     - WC-223 (minor): The file picker can show the listing of the directory left behind
     - WC-224 (minor): The file picker draws two brand-filled buttons, and its root choice is two `Button`s
     - WC-225 (minor): Two clipboard implementations, and the copy acts confirm differently
     - WC-226 (minor): A glyph literal is the label of a control; the filter's clear button has no phone target
     - WC-227 (minor): `MASCOT_POSES` is a closed set of six; the design's set is eight
     - WC-228 (minor): `ErrorState` has no `whole`
     - WC-229 (minor): Six UI icons are delivered and named by no view
     - WC-230 (minor): Two radio groups without a programmatic name
     - WC-231 (minor): Failed reads of the marks around the fields vanish
     - WC-232 (minor): Lists keyed by index, not keyed, or keyed by a value of the record that may repeat
     - WC-233 (minor): Two components and one export have no production caller
     - WC-234 (minor): Marker puts the option's label into `title`
     - WC-235 (minor): NumberField keeps derived state in two effects
     - WC-236 (minor): `Toast` has no production caller and lacks the agreed pause
     - WC-237 (minor): `Toggle` always shows its label as the tooltip, and an authored advisory can never show
     - WC-238 (minor): `SegmentedControl` throws from a reactive statement
     - WC-239 (minor): Literal weights and sizes where tokens exist
     - WC-240 (minor): Utility classes in markup that no stylesheet defines
     - WC-241 (minor): The global onboarding sheet's unprefixed classes leak into other views
     - WC-242 (minor): The project onboarding sets its own page width and rebuilds the wizard frame
     - WC-243 (minor): Brand colour spent on links, notices, tags and marks
     - WC-244 (minor): Layout inside column parts switches on the viewport
     - WC-245 (minor): Focusable elements without the design's focus ring
     - WC-246 (minor): Disabled is drawn three ways for button-like controls
     - WC-247 (minor): Font weights bypass the weight tokens, and 700 is outside the scale
     - WC-248 (minor): Literal type sizes and radii, and var() fallbacks that disagree with the token
     - WC-249 (minor): Control frames that bypass the control tokens
     - WC-250 (minor): Nine time tokens of the design's token contract are not in tokens.css
     - WC-251 (minor): Tokens defined and never used
     - WC-252 (minor): `scrollbar-width: none` without a fallback, below the browser target
     - WC-253 (minor): A spinner rebuilt in the reports view beside `Button` loading
     - WC-254 (minor): Tags drawn by classes outside the tag family
     - WC-285 (polish): Literal font weights and wrong token fallbacks
     - WC-286 (polish): RadioGroup rebuilds the arrow keys of native radios
     - WC-287 (polish): Small defects in ModelsChoice, ProposalCard, PairingQr, NavLink, PlanSettingsModal and NumberField
     - WC-288 (polish): Dead rules in the global sheets
     - WC-289 (polish): The visually-hidden helper and `.mono` are redefined locally
     - WC-291 (polish): Five places copy an array only to sort, reverse or search it from the end
   - Skills: pm-dev-frontend:css, pm-dev-frontend:javascript
   - Persona: plan-marshall:persona-implementer
   - Done when: each finding with a visible or reachable effect has a test that fails before its repair; every other is repaired or stands in the landing with its reason (evidence order: `test-first`).
4. **The audit sees every state it names**
   - What: defects of the skills found at the landing of PLAN-UI3-1:
     - Major: 32 of the 104 `wrong` rows in `rows/cli.json` carry the leave key `\c`. `ScreenCaptureIT.settled` then accepts the expected exit code 0 only, so a refusal waits 40 seconds and is counted as failed. About ten of the 24 rows marked `open` show the same.
     - Major: 21 rows in `rows/web.json` name states that pass by themselves after 250 to 900 ms (`wait-check`, `onb-auto-scan`, `onb-harness-enrol`, `set-roles-speech-check` and others). `capture.mjs` supports `held`, no row sets it, so from the second variant on the picture can show the next state under the old name.
     - Minor: no build and no workflow runs `check-rows`, so a new route or verb without a row is noticed only at the next audit.
     - Minor: `keys.mjs` reports "never reached" only for controls with a `data-testid`; `cli-visual.md` does not say how the binary for `--native` is built; `check-rows.mjs` skips the address of every row with the path `/`; `prepare.sh` does not reserve its ports; `new-board.mjs --ids` does not add the screens of a later round to `boards.js`; `kit/check.mjs` passes a round without boards.
   - Skills: pm-dev-frontend:javascript, pm-dev-java:junit-core
   - Persona: plan-marshall:persona-implementer
   - Done when: the rows named are captured, each picture showing the state in its name in all variants; `check-rows` runs in the build and was seen red once (evidence order: `test-first`).

### Settle first

- Where the row check runs: the tests of `pm-web-e2e` that need no browser are the obvious place; no new workflow.
- Files the web plans have rewritten since the cut may be converted already: count again at the setup, the numbers above are those of `09e6b7ab8`.

## Standing Constraints

- **Runner (the operator, 2026-12-30):** the runbook lane, `/plan-marshall-runbook-lane`; its contract governs setup, builds, gates, reviews, merge and landing. It does not say two things, so they stand here:
  - **More than one pull request.** Where this spec names several, or the count passes the limit below, each part is a pull request of its own that builds alone and passes every gate before it merges. The next one is a new branch from the `origin/main` that holds the one before, in the same worktree. The landing message is filed once, after the last part, and names every pull request. How to cut: `.claude/skills/land-spec/SKILL.md`, _Setup_, the passage on the limit of files.
  - **The browser suite.** Where `pm-web-app` or `pm-web-e2e` changed, `verify -Pe2e -pl pm-web-e2e -am` is a gate too, with the ports of this spec as goals (`-Dpm.mock.webPort=… -Dpm.web.port=…`): the build server drops environment variables.
- **At most 90 changed files** in a pull request; the estimate is about 170, so **three pull requests**: deliverables 1 and 4 (about 75), 2 (about 40), 3 (about 60). Count at the setup and again before each pull request.
- **The located lines are leads.** They were read at `fbf90c2ef`, before other plans of this epic landed: read each place again, and look at the screen in both languages before repairing what was only read. A finding that is already repaired is named in the landing with the line that proves it.
- **A decision wins over a finding's proposal:** _The collected questions, answered_ and _From the landing of PLAN-43_ in `epic.md`. What the design does not say is a question to the operator, not a choice of the run.
- **The client writes the words,** the runtime serves a key with its values. Where only the mock was changed because a real runtime does not serve it yet, the landing lists the member as an ask to core or the daemon; nothing is filed there without the operator's word.
- **Texts belong to both clients:** a changed key is searched in `pm-web-app` and `pm-operator`, and the tests of both follow. German acts in the du form; words for leaving stay.
- **Ports:** mock web `21230`, app `21231`. Never stop or reuse a process this worktree did not start.
- **No new dependency or plugin.** Java 25, no generic exception caught or thrown, JUnit 5 only, input from `Generators`; no timer wait in a test; `svelte/store` stays the state model; no shim and no second spelling.
- **The theme audit runs on `main` only,** so no check of a pull request sees it break (#1017 did, #1019 repaired it). Run `npm run test:theme` in `pm-web-e2e` before each pull request that changes a view's layout, its first screen or its colours, and correct its steps in the same pull request.
- **Zero open Sonar findings** on the new code; `sonar_open_new_issues=N` in the landing message (`unknown` for a failed read, never `0`). A dismissal only on the operator's selection.
- **Web skills (the operator, 2026-11-29):** load `svelte-core-bestpractices` before the first change to a Svelte file and `modern-web-guidance` before the first change to HTML, CSS or client code (only `search` and `retrieve`, with `DISABLE_TELEMETRY=1`). Where they disagree with this repository, the repository wins.
- **Parts copied by `cui-workflow`** (rule 7 of the epic) that change here are named in the landing, each with its finding or decision.
- The main checkouts are never edited; work only in the session's own worktree and branch. Other plans run at the same time.

## Claim Labels

- OBSERVED: 77 Svelte files (tests left out) hold at least one of the four old forms — counted by search at `09e6b7ab8`, 2026-12-28; single hits can be comments
- OBSERVED: `settled` accepts a finished process only with the expected exit code; no row of `rows/web.json` sets `held` — read at `09e6b7ab8`
- HYPOTHESIS: the findings of deliverable 3 — majors passed a second look, minor and polish were read once by sub-agents at `fbf90c2ef` (verify-at-outline)
- HYPOTHESIS: three pull requests, each below 90 files — confirm by counting at the setup (verify-at-outline)

## Expected Surface

The unit test beside each named part belongs to it.

- HYPOTHESIS: `pm-web-app/src/lib/components/ActMenu.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/ActionBar.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/AspectChoice.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/AttentionStrip.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/BlockPalette.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/Breadcrumb.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/Button.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/Card.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/Chip.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/ConfinedFilePicker.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/ConfirmDialog.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/ConsentBox.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/CountBadge.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/CredentialEntry.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/DataTable.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/Dialog.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/EmptyState.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/ErrorState.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/FindingsReviewModal.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/GitSourceIntakeModal.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/GrantModal.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/HarnessChoice.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/HoldResolutionModal.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/IconButton.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/IdentityMarkChoice.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/IdentityMarkEditor.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/KeyValueList.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/LanListenerModal.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/LanguageChoice.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/LessonPicker.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/LocalChangesDiffPreview.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/MarkdownPreview.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/ModelsChoice.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/PairingQr.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/PlanIntentPanel.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/PlanSettingsModal.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/PrAdoptPanel.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/PremiseEvidenceView.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/RowMenu.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/SegmentedControl.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/ShortcutHelp.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/Skeleton.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/SourceList.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/StatusLabel.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/StepBar.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/Tabs.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/Toast.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/Toggle.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/VoiceInput.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/WorkControlPanel.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/WorkflowValidationResults.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/shell/LocaleSwitch.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/templates/DashboardPage.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/templates/GapStrip.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/templates/ObjectPage.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/templates/WizardPage.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/BrowserSettingsView.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/DecompositionReviewView.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/EpicAdoptView.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/ListenerOffView.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/OnboardingView.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/OverviewView.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/PairingView.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/ProcessDesigner.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/ProjectExplorerView.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/ProjectOnboardingView.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/RecipeReadyView.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/SettingsView.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/StartView.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/onboarding/AutoResultScreen.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/onboarding/CompletedScreen.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/onboarding/MissingScreen.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/onboarding/ModeScreen.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/onboarding/ProvidersFailedScreen.svelte`
- HYPOTHESIS: `pm-web-app/src/routes/dev/components/+page.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/assets/mascot/mascotFiles.ts`
- HYPOTHESIS: `pm-web-app/src/lib/chat/client.ts`
- HYPOTHESIS: `pm-web-app/src/lib/chat/store.ts`
- HYPOTHESIS: `pm-web-app/src/lib/components/Chat.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/ChatMarkdown.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/ChatTurn.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/CheckGroup.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/Compose.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/EvidenceView.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/FilterInput.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/FlowRail.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/Link.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/Marker.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/MascotFigure.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/NavLink.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/NodeNarrative.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/NumberField.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/OutlinePanel.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/OutlineTree.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/PlanChanges.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/ProposalCard.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/RadioGroup.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/WorkListColumn.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/icons/uiIcons.ts`
- HYPOTHESIS: `pm-web-app/src/lib/shell/CommandPalette.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/shell/TopBar.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/CleanupView.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/CompletionReportView.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/DecisionView.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/EpicDecompositionView.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/EpicView.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/PlanView.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/ReportsView.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/SystemView.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/onboarding/screens.css`
- HYPOTHESIS: `pm-web-app/src/styles/base.css`
- HYPOTHESIS: `pm-web-app/src/styles/choice-screen.css`
- HYPOTHESIS: `pm-web-app/src/styles/lists.css`
- HYPOTHESIS: `pm-web-app/src/styles/tokens.css`
- HYPOTHESIS: `.claude/skills/ui-audit/rows/cli.json`
- HYPOTHESIS: `.claude/skills/ui-audit/rows/web.json`
- HYPOTHESIS: `.claude/skills/ui-audit/scripts/cli/capture.sh`
- HYPOTHESIS: `.claude/skills/ui-audit/scripts/web/capture.mjs`
- HYPOTHESIS: `.claude/skills/ui-audit/scripts/web/keys.mjs`
- HYPOTHESIS: `.claude/skills/ui-audit/scripts/check-rows.mjs`
- HYPOTHESIS: `.claude/skills/ui-audit/scripts/prepare.sh`
- HYPOTHESIS: `.claude/skills/ui-audit/references/cli-visual.md`
- HYPOTHESIS: `.claude/skills/ui-design/kit/new-board.mjs`
- HYPOTHESIS: `.claude/skills/ui-design/kit/check.mjs`
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/transcript/ScreenCaptureIT.java`
- HYPOTHESIS: `doc/design/web-app/components.adoc`

## Dependencies and Sequencing

- Depends on: PLAN-UI3-13
- PLAN-UI3-3 follows this plan, because `Button`, `StatusLabel` and other copied parts change their form here once more.

## Hand-Off Command

```text
/plan-marshall-runbook-lane plan=.plan/orchestrator/ui-improvements-3/plans/PLAN-UI3-23-one-syntax-and-one-set-of-tokens.md
```

## Write-Boundary

The plan implementing this spec edits repository source and ITS OWN plan directory only. It never creates, edits, or deletes any file under `.plan/orchestrator/`, with the one exception of its own `inbox/{sender}-{seq}` message through the inbox verb; the exception's qualifiers and the sole sanctioned write mechanism are stated in `persona-plan-orchestrator/standards/orchestration-model.md` § Ledger Write-Boundary.
