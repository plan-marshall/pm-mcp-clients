# PLAN-256: The work list keeps the user's scroll, the thin tests can fail, and the merged head of PLAN-252 is measured

epic: ui-improvements
workstream: WS-03
 
> Staged plan spec, runbook lane. Web code, tests and one design page, one repository. It carries the residue of the merged PLAN-252 (PR #802, `e325288e`; `landings/PLAN-252.md` Layer 3 D-1 to D-9, `epic.md` Open Defect 29), found by a read-only analysis of 2026-12-10. Staged 2026-12-10 on the standing rule "emit after a landing". Five deliverables.
> **Left out on purpose, each waits for the operator and is NOT built here:** the 22 raw elements that need new vocabulary (`Button` without content layout, icon-only and tree-row variants, `TextField` with `ariaLabel` and label-less inline use, code-editor and file variants of the ProcessDesigner): an operator decision on the component vocabulary, and the lint stays red for them; the web final verification PLAN-75.
> **Read before the first edit:** `landings/PLAN-252.md`. Every anchor below was read at `main` `e325288e` by a read-only leaf on 2026-12-10 and re-read by the orchestrator where the spec says so; the plan re-reads each at its own head, confirms or refutes it, drops one that no longer holds and records each in its progress record. A claim in a landing message is a lead, not a fact.
> This spec is SELF-SUFFICIENT: the emitted command is a one-line pointer and carries no brief.

## Objective

PLAN-252 merged with 3 of 6 deliverables met. What it left is small and concrete: a work list that pulls the user back to the open row on every live refresh, a height rule that copies a number from three hosts, three tests that cannot fail or are missing a half, two vocabulary conversions whose stated reason is wrong, and a head that was never measured (the full browser suite, Sonar issues and hotspots, `-Ppre-commit`). This plan fixes those and measures the head, so that the web final verification reads a tree whose last change was proven.

## Deliverables

Specification: `pm-web-app/src/lib/components/WorkListColumn.svelte` and its test, `pm-web-app/src/lib/views/{PlanView,ProjectExplorerView,SettingsView,EpicView}.svelte` and their tests, `pm-web-app/src/lib/components/ExternalLink.svelte`, `pm-web-app/scripts/vocabulary-baseline.json`, `pm-web-e2e/tests/work-list.spec.js`, `doc/design/web-app/README.adoc`.

1. **The work list scrolls to the open row only when the open row or the rows change (D-2, D-3)**
 - Skills: pm-dev-frontend:javascript, pm-dev-frontend:jest-testing, plan-marshall:ref-code-quality
 - Persona: implementer
 - What: `WorkListColumn.svelte:230-233` re-scrolls on every child, text or `aria-current` mutation through a `MutationObserver`, so a user who scrolled away from the open row is pulled back on every live refresh. Replace it with the idiomatic form (an `$effect` keyed on the current id and on the identity of the row list, or the smallest keying that does the same), keep the scroll to the row `work-item-{id}`, and remove the observer. Then remove the copied height: `WorkListColumn.svelte:328` has `max-block-size: calc(100vh - 4rem)` while `EpicView.svelte:1377`, `PlanView.svelte:2688` and `OverviewView.svelte:1699` have `min-height: calc(100vh - 4rem)`; give the number one home (a custom property the hosts set, or the host rule the column inherits) so a change of the top bar changes one place. Browser-check the work list in `/projects/{id}` and the plan view at 1440 px and 390 px after the change.
 - Order: `test-first` for the scroll (a unit test in `WorkListColumn.test.ts`: scroll the list away from the open row, re-render the same rows, assert the scroll position is kept; with the row list changed or the open row changed, assert the scroll moves), run red against the observer at the head, then green. The height rule is `mutation-after`: name the mutated line.
 - Done when:
   - the unit test is red at the head before the change and green after (run ids in the progress record) (evidence order: `test-first`).
   - `grep -n "MutationObserver" pm-web-app/src/lib/components/WorkListColumn.svelte` finds nothing; `grep -rn "100vh - 4rem" pm-web-app/src` shows one definition (evidence order: `none`).
   - the existing `work-list.spec.js` case still passes; the mutation of the height rule is named and fails a case (evidence order: `mutation-after`).

2. **Three thin tests can fail (D-1, D-6 and the unmutated D4.1 test)**
 - Skills: pm-dev-frontend:javascript, pm-dev-frontend:jest-testing, plan-marshall:ref-code-quality
 - Persona: implementer
 - What:
   - `PlanView.test.ts` "does not carry an announcement…": the reverted line still passes, and the test is not the spec's pending-read-then-switch scenario. Write that scenario (a pending read for plan A, a switch to B, A's read resolves, assert B carries no announcement), and `PlanView.svelte` the flag reset in the early return if the test is red without it; if the test cannot be made red against the pre-fix code (the defect `announceCarried` is not reproducible), delete the empty test and say so, never keep a test that cannot fail.
   - `PlanView` cross-project test (asserts `work-item-core-plan`): run its mutation (the line that selects the project) and name the line and the run; if it passes with the line mutated, make it fail.
   - `layout.test.ts`: the tab-title test has `en` only; add the German title (the catalogue key of the decomposition title), red-first against a title that is not localised.
 - Order: `mutation-after` for the cross-project test and for the `announceCarried` test (the behaviour pre-exists); `test-first` for the German title.
 - Done when:
   - each of the three tests has a named mutated line and a run that fails with the mutation and passes restored (evidence order: `mutation-after`).
   - the German title test is red before and green after (evidence order: `test-first`).
   - `grep -n "announceCarried" pm-web-app/src/lib/views/PlanView.test.ts` shows only a test that has a recorded failing mutation (evidence order: `none`).

3. **Two vocabulary conversions whose stated reason was wrong (D-4)**
 - Skills: pm-dev-frontend:javascript, plan-marshall:ref-code-quality
 - Persona: implementer
 - What:
   - `SettingsView.svelte:1661` (`replace-kind` input) has a plain visible text label; the baseline said "label-less inline variant". Convert it to `TextField label=` if the `dt/dd` layout allows it; if it does not, correct the baseline reason to the real one.
   - `EpicView.svelte:1298` (workstream PR link `epic-pr-{plan}`): `ExternalLink` has no `testid` prop. Add the prop (forwarded to the anchor as `data-testid`, as the other vocabulary components do), convert the element, keep every selector the e2e specs use.
   - `ProjectExplorerView.svelte:~1552`: `SelectField ariaLabel={value.aspect}` overrides the surrounding `<label for>` whose text carries the origin chip, so the accessible name loses the origin text, and the aspect id is a raw string. Give the select the accessible name the label carries (the label text with the origin), through the vocabulary the component already has, or through the catalogue key of the aspect.
   - Shrink `scripts/vocabulary-baseline.json` by what was converted; `vocabulary-lint.mjs --error` must not report a new finding.
 - Done when:
   - the lint count at the head (24) falls by the number converted and no new finding appears (run output in the progress record) (evidence order: `none`).
   - the accessible name of the aspect select contains the origin text (read in a test with `getByRole('combobox', {name})`) (evidence order: `test-first`).
   - every changed view is browser-checked at 1440 px and one screenshot of each converted element is attached to the progress record (evidence order: `none`).

4. **The merged head is measured (D-7, D-8, the `showroom.spec.js:92` failure)**
 - Skills: pm-dev-frontend:javascript, plan-marshall:ref-code-quality
 - Persona: implementer
 - What: run, at the head this plan branches from and again at its own head, the full browser suite (`./mvnw verify -Pe2e -pl pm-web-e2e -am` with the plan's ports) and `./mvnw verify -Ppre-commit`; read the Sonar issues AND the hotspots of the pull request and of `main` through the Sonar MCP and `gh`. `showroom.spec.js:92` ("opens the start entry's refinement chat", `chat-panel` absent) failed once in PLAN-252: run it on `main` without this plan's change and record red or green. Red on `main`: read the code path (`SourceList.svelte`, `StartView.svelte`, `ChatPanel.svelte`) and fix it if the cause is a web defect with a clear fix (test-first), otherwise file a finding to the inbox with the cause as read; never mark it as flaky without two runs. Take a screenshot of the PlanView tokens and change-size buttons at 1440 px (D-5: the mono font and the brand link look were replaced by a 28 px ghost `Button`) and attach it; say whether the look is intended.
 - Done when:
   - the progress record has the full `-Pe2e` result at `main` and at this plan's head, the `-Ppre-commit` result, and Sonar issues and hotspots counts for the pull request (evidence order: `none`).
   - `showroom.spec.js:92` has a recorded result on `main` and, if red there, a fix or a filed finding (evidence order: `test-first` for a fix).

5. **The design page names what is built (D-9)**
 - Skills: pm-documents:ref-asciidoc, pm-documents:ref-documentation
 - Persona: documenter
 - What: `doc/design/web-app/README.adoc` (the review-status section) still lists `navigation.adoc` as `AGREED` for "the column scrolling", which PLAN-252 D6 built. Read `navigation.adoc` at the head, say what the column does now (height bound, its own scroll, the open row kept in view when it changes), and set the `Status::` lines the code now meets, by the rule in `doc/design/README.adoc` (`FINAL` once its implementation is complete). PLAN-253 (running) edits the same README; whichever merges second merges `main` and keeps both changes.
 - Done when:
   - the README no longer lists the column scrolling as an open part (read) (evidence order: `none`).
   - the changed files pass `asciidoc validate` and `verify-links` (evidence order: `none`).

## Standing Constraints

- **svelte-core-bestpractices:** load `svelte-core-bestpractices` before any `.svelte` or `.svelte.ts` edit and apply it (runes, `$effect` cleanup and keying, event handling, styling); a Standing Constraint, not a `Skills:` line.
- **modern-web-guidance:** load `modern-web-guidance` before any CSS edit and run its search and retrieve for the technique used (scroll targeting, viewport units, container sizing); apply what it returns.
- **Web Standards** of `CLAUDE.md`: no `{@html}`, no timer wait in a test (wait on the condition), flat ESLint, the npm scripts stay.
- **Mock corpus rule:** `StandardScenariosTest` pins six primary scenarios; no new scenario file; additive state is the PLAN-250 and PLAN-252 precedent. This plan adds none.
- **Ports of this plan:** mock web port `22560`, app port `22561` (`AGENTS.md` § Ports); stop only what you started.
- **Test-change exception:** `work-list.spec.js` and the unit tests named above change in this plan; no other e2e spec changes unless a deliverable says so.
- **Order of evidence:** as stated per deliverable.
- **ZERO Sonar findings:** the pull request carries 0 open new-code issues and the hotspots to review are read; state both numbers in the landing message.
- **The merge rule** (`CLAUDE.md`, Git Workflow): the plan merges its own pull request once the reviews are handled (every thread replied to and resolved, one CodeRabbit review on some head) and the build and the gate are green. If CodeRabbit refuses on quota, wait out the window and trigger it once more; Sourcery is out of quota to 2026-12-21.
- **Commits end with** `Co-Authored-By: plan-marshall <noreply@cuioss.de>`; no generator footer.
- **Landing message complete:** the final inbox message states `total_tokens`, `plugin_version`, the skills applied per deliverable, `sonar_open_new_issues`, the mutated line per test, the `-Pe2e` result at `main` and at the head, and every unmet Done-when. It is written into the LEDGER worktree's inbox, not the main checkout's.

## Claim Labels

- OBSERVED: `WorkListColumn.svelte:230-233` observes every child, text and attribute mutation and re-scrolls — read at `pm-web-app/src/lib/components/WorkListColumn.svelte:230-233`
  - verdict: corroborated | checked_at: e325288e | by: ui-improvements/staging | rescoped: n/a | evidence: `grep -n MutationObserver` shows `:230,233` at e325288e (orchestrator) and a read-only leaf's reading
- OBSERVED: `WorkListColumn.svelte:328` has `max-block-size: calc(100vh - 4rem)` and the hosts have `min-height: calc(100vh - 4rem)` — read at `WorkListColumn.svelte:328`, `EpicView.svelte:1377`, `PlanView.svelte:2688`, `OverviewView.svelte:1699`
  - verdict: corroborated | checked_at: e325288e | by: ui-improvements/staging | rescoped: n/a | evidence: `grep -rn "calc(100vh - 4rem)" pm-web-app/src` at e325288e (orchestrator)
- OBSERVED: the `PlanView.test.ts` test "does not carry an announcement…" passes with the reverted line, and the German half of the tab-title test is absent — read at `PlanView.test.ts`, `layout.test.ts`
  - verdict: corroborated | checked_at: e325288e | by: ui-improvements/staging | rescoped: n/a | evidence: the landing message of PLAN-252 admits the first; the leaf read `layout.test.ts` (en only); re-read by the plan before the first edit
- OBSERVED: `ExternalLink` has no `testid` prop; `SettingsView.svelte:1661` has a visible text label — read at `pm-web-app/src/lib/components/ExternalLink.svelte`, `SettingsView.svelte:1661`
  - verdict: corroborated | checked_at: e325288e | by: ui-improvements/staging | rescoped: n/a | evidence: a read-only leaf's reading of the merge diff and the baseline reasons at e325288e
- HYPOTHESIS: `showroom.spec.js:92` is red on `main` independent of PLAN-252 (the chat files are not in the merge diff) — confirm or refute by running it on `main` (verify-at-outline)
- OBSERVED: `doc/design/web-app/README.adoc` still lists the column scrolling of `navigation.adoc` as an open part — read at `doc/design/web-app/README.adoc` (review-status section)
  - verdict: unverifiable | checked_at: e325288e | by: ui-improvements/staging | rescoped: n/a | evidence: cited by a leaf at `:507`, which is a link line at e325288e; re-read the section at the head
- Verify-first clause: line numbers drift; PLAN-253 edits the web design README; re-read every anchor at the head before scoping.
  - verdict: unverifiable | checked_at: e325288e | by: ui-improvements/staging | rescoped: n/a | evidence: procedural verify-first clause

## Expected Surface

- OBSERVED: `pm-web-app/src/lib/components/WorkListColumn.svelte`
- OBSERVED: `pm-web-app/src/lib/components/WorkListColumn.test.ts`
- OBSERVED: `pm-web-app/src/lib/components/ExternalLink.svelte`
- OBSERVED: `pm-web-app/src/lib/views/PlanView.svelte`
- OBSERVED: `pm-web-app/src/lib/views/PlanView.test.ts`
- OBSERVED: `pm-web-app/src/lib/views/EpicView.svelte`
- OBSERVED: `pm-web-app/src/lib/views/OverviewView.svelte`
- OBSERVED: `pm-web-app/src/lib/views/SettingsView.svelte`
- OBSERVED: `pm-web-app/src/lib/views/ProjectExplorerView.svelte`
- OBSERVED: `pm-web-app/src/routes/layout.test.ts`
- OBSERVED: `pm-web-app/scripts/vocabulary-baseline.json`
- OBSERVED: `pm-web-e2e/tests/work-list.spec.js`
- OBSERVED: `doc/design/web-app/README.adoc`
- OBSERVED: `doc/design/web-app/navigation.adoc`

## Dependencies and Sequencing

- Depends on: none
- Overlaps with (`corpus cross-check` at emit): the running PLAN-253 edits `doc/design/web-app/README.adoc` and `navigation.adoc` (documents only, never a block); PLAN-254 edits terminal code only; every other hit is an archived plan.
- Adjacent to: the web final verification PLAN-75, which reads these files and should run after this plan has merged.

## Hand-Off Command

```text
/plan-marshall-runbook-lane plan=.plan/orchestrator/ui-improvements/plans/PLAN-256-web-residue-three.md
```

## Write-Boundary

The plan implementing this spec touches only its own repository source and documents. It creates and edits NO file under `.plan/orchestrator/` other than its own `inbox/{sender}-{seq}` message — the orchestrator owns every other ledger write — and reports its outcome through its PR and its inbox message.
