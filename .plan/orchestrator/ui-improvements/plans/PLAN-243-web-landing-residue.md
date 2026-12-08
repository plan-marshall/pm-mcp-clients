# PLAN-243: The web views keep their rows on a failed read, say the truth about a cut list, and close the dialog and form gaps the landings left

epic: ui-improvements
workstream: WS-03

> Staged plan spec, runbook lane. It carries the user-visible residue of seven web landings that no staged plan owns: PLAN-216 (`landings/PLAN-216.md`), PLAN-214, PLAN-221, PLAN-207, PLAN-218 and PLAN-211, each of which said "no fix plan staged" under rule R22. Staged 2026-12-06 on the operator's word (handle-open, decision (j), proposal 1: "1"). The nits, the evidence gaps and the process notes of those landings stay in their records and are NOT taken here.
> This spec is SELF-SUFFICIENT: the emitted command is a one-line pointer and carries no brief.

> **Staged 2026-12-06, not re-grounded for emit; queued behind the running web plans.** Every anchor below was read at `main` `b53ed47c`, except where a claim is labelled OBSERVED, by a read-only leaf at the landing of its plan and not re-read: the code has moved since (PLAN-236 landed in `OverviewView.svelte`, `PlanView.svelte` and `StartView.svelte`). The plan re-reads each file at its own head before the first edit, confirms or refutes every claim, and drops a claim that no longer holds; it records each in its progress record. The orchestrator re-grounds this spec (a read-only leaf, one `corpus spec-skills`, `corpus cross-check`) at emit. It shares `pm-web-app` files with the running PLAN-137 and PLAN-204 and with the staged PLAN-209, 72, 73, 215 and 239: the cross-check at emit decides the order.

> **Re-grounding 2026-12-07** (cleanup, read-only, at `main` `616e64c6`; NOT an emit; binds over the body and the earlier notes where they differ; the claim verdicts are stamped `by ui-improvements/cleanup`). The claim of the dropped focus-return assertions is contradicted: `control.spec.js:408-431` already asserts that focus returns to the row's menu trigger after the pause dialog and after the chat panel close, and `:246`, `:336` do it for the hold and archive dialogs, so that item is dropped from D1 unless the outline finds a dialog those four do not cover. `StartView.svelte` anchors moved by PLAN-137 (#744): `projectRemoteRead` `:100`, awaited `:746`, `submitPullRequest` `:790-799`, which does NOT await `projectRemoteRead` and has no re-entry or busy guard (the PLAN-218 questions are settled). Two hypotheses cannot be settled by reading (the double load per act, `WorkControlPanel.svelte:611-614`; a stale `intentAnnounced` banner, `PlanView.svelte:671-675`): the verify-first clause governs, a claim that no failing test can pin at the outline is dropped and named in the progress record. The Expected Surface additions below are certain. Its dependencies are now declared (PLAN-72, 73, 226).

## Objective

Seven web plans shipped and left small defects that a user can see and no plan owns: a failed background read blanks the overview rows, a pinned project's detail goes stale, the plan changes list says "0 more files not shown" for a list the terminal refuses, a failed first read of a plan's outline shows nothing and offers no retry, an adopt completing after Escape shows a stale panel, and a form can submit twice. This plan fixes each, with a test that fails before the fix, so that none of them is left standing as an unowned minor.

## Deliverables

1. **The overview and the control panel keep what they show** (PLAN-216 minors). A failed background refresh of the rows leaves the rows it already shows and says the read failed, instead of replacing them (`OverviewView.svelte`, the catch of the background refresh near `:481` and the earlier catch the landing named at `:445-449`); a pinned project's detail is re-read when the project list refreshes, so it does not go stale (`:468-482`); an act loads its availability once, not twice (`WorkControlPanel.svelte:613-614`, `loadRowAvailability` `:535`); the focus-return assertions of the two dialogs that PLAN-216 dropped are back in `control.spec.js` (`:408-428`). Done-when: a unit test per behaviour fails before its fix and passes after it (a refused background read keeps the rows; a refresh re-reads the pinned detail; one availability request per act, counted on the client), and the e2e spec asserts the focus lands on the opening control after each of the two dialogs closes (evidence order: `test-first`); a claim the head refutes is dropped and named in the progress record.
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:jest-testing
   - Persona: implementer
2. **The plan view tells the truth about a cut list and a failed read** (PLAN-214 and PLAN-221 minors). `PlanChanges.svelte:404` renders `answer.files_omitted ?? 0` in `plan.changes.list_truncated`, so a cut list without a count says "0 more files not shown" while the terminal refuses it: the text is not shown without a count, and the same rule holds in the terminal's catalogue wording; `totalsOf` overflow branch gets a test; `PlanViewCatalogueTest` (`pm-api` and `pm-operator`) pins the new text. A failed first outline read in `PlanView.svelte` (`outlineError`, `:582-663`, rendered at `:2530`) is announced and offers a retry; "the record changed" no longer fires on a tab reopen; the tab spinner label names the tab by its full phrase, not the bare noun "Intent" (`intent.tab.title`, PLAN-211 L3-3). Done-when: a test per behaviour fails before its fix and passes after it, including one that feeds a cut list without a count and asserts the page does not print "0 more files" (evidence order: `test-first`); `git grep -n 'files_omitted ?? 0' pm-web-app/src` is empty.
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:jest-testing, pm-dev-java:junit-core
   - Persona: implementer
3. **The dialogs and the forms close their gaps** (PLAN-207, PLAN-218 and PLAN-211 minors). An adopt or a capture completing after Escape shows no stale "adopted" panel on the next open (`GitSourceIntakeModal.svelte`, `adopted` at `:50`); the archive dialog shows a named error, not a bare "…", after a failed check read; a popover outside the box that holds focus under a dialog is not pulled back by the `MutationObserver`; `submitPullRequest` (`StartView.svelte:672`) has no re-entry guard today and awaits `projectRemoteRead` (`:95`, `:628`) so a bare `#12` is not sent as `unknown_forge`; the noun labels that show bare under reduced motion carry their phrase. Done-when: a test per behaviour fails before its fix and passes after it (Escape then a late adopt leaves the panel absent on reopen; a double submit sends one request; a bare `#12` waits for the remote read and is resolved), and the archive dialog's failed-read state is asserted by its test id (evidence order: `test-first`).
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:jest-testing
   - Persona: implementer
4. An own web answer posts no answered-elsewhere notice (PLAN-137 L3-1)
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:jest-testing
   - Persona: implementer

Done when: When the operator answers a decision in this web app while its chat is open, the `decision.answered` event of that own answer posts no answered-elsewhere notice and does not close the chat a second time; an answer given on another device or channel still posts the notice and ends the chat (the gate in the event handler at `DecisionView.svelte:884-926` tests `own`, as the `kept` words already do, before `endChatOf`). `DecisionView.test.ts` holds a case that emits `decision.answered` carrying the own `request_id` with the chat open and asserts that no notice with the id `<decision>-chat` is shown, and it fails on a revert; the existing foreign-answer case at `DecisionView.test.ts:1913-1928` stays and still passes (evidence order: test-first, the failing run before the fix is named in the progress record). The other PLAN-137 minors (L2-2, L2-6, L3-3) stay in `landings/PLAN-137.md`.

5. **The epic switch of the decomposition view is tested where it can fail, and the design says what Discard does** (PLAN-215 major and minor; folded 2026-12-08 by the orchestrator, confidence 80, `landings/PLAN-215.md` L2-1 and L2-2). PLAN-215 (#772) added `resetForSwitch` to `EpicDecompositionView.svelte` (`:77-90`) so a switch clears the previous epic's action error, read-back, load error, committed banner and dialog. Its test `shows neither the previous cut, its banner nor its error after a switch` (`EpicDecompositionView.test.ts:561`) cannot fail: it never releases the new epic's resource read, so the skeleton (`{#if isLoading}`) hides everything on the old code too, and removing the resets of `errorMessage`, `readBack` or `loadError` from `resetForSwitch` breaks no test; only the banner and the dialog are proven (`:516`). Make the test release the new epic's read and assert that the previous epic's action error, read-back and load error are absent from the new epic's rendered cut, and that `busy` of the previous epic's pending request does not disable the new epic's Agree and Send (`resetForSwitch` does not reset `busy`, `:77-90`; fix it if the head still shows it). Also correct the design sentence `doc/design/shared/starting-work.adoc:206` ("_Discard_ (back to the review, the plan as it was)"): `StartView.discardReadBack` reloads a cut the server already holds instructed, and the Epic view's Discard only nulls the read-back (`EpicDecompositionView.svelte:273-275`), so the sentence is false for an added, rewritten or removed plan; state what Discard does today (it returns to the review with the cut the server holds), and leave the rollback to the daemon owner. Done-when: each of the three resets named above, taken out of `resetForSwitch` one at a time, fails the new test; the equal-cut guard test (`:362`) may stay; the design sentence matches the code at the head (evidence order: `mutation-after` for the first clause, `none` for the sentence).
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:jest-testing
   - Persona: implementer

## Standing Constraints

- **Svelte standards (the operator, 2026-11-29).** Before the first change to a `.svelte` file or a Svelte module (`*.svelte.ts`, a store, a rune-based module), load the skill `svelte-core-bestpractices` and apply it as a standard beside `pm-dev-frontend`. It is a global skill without a bundle, so it is deliberately NOT on the `Skills:` lines: the lane probes those as `bundle:skill` in its own install and would stop on it.
- **Modern Web Guidance (the operator, 2026-11-29).** Before the first change to HTML, CSS or client-side code of `pm-web-app`, also load the global skill `modern-web-guidance` (`pm-web-app/doc/developer/modern-web-guidance.adoc`); not on the `Skills:` lines for the same reason.
  - Use only its `search` and `retrieve`, with the telemetry off: `DISABLE_TELEMETRY=1 npx -y modern-web-guidance@latest search "<query>" …`.
  - Never run `legacy-scan`, `set-allow-volatile-features` or `set-allow-origin-trials`, and never commit a `.mwgrc`.
  - A guide is a pattern for plain HTML: adapt it to Svelte, never paste it. It never adds a dependency or overrules `CLAUDE.md`, the design of `doc/design/` or the web app's objective checks. Name the guides applied in the landing report, with the id and one line each. A harness that cannot load the skill or run its search is a blocker reported to the operator, never a silent skip.
- **Build and test through Maven only** (`CLAUDE.md`). At the head: `./mvnw -pl pm-web-app verify`; `PM_MOCK_WEB_PORT=22430 PM_WEB_PORT=22431 ./mvnw -pl pm-web-e2e verify -Pe2e -am`; the full `./mvnw verify`; `./mvnw verify -Ppre-commit`, with every rewrite reviewed and committed. Run the `-Ppre-commit` command yourself, as written, and name its log in the landing report.
- **Ports of this plan:** mock web port `22430`, app port `22431` (`AGENTS.md` § Ports). An assigned port in use is a blocker. Never stop or reuse a process this worktree did not start.
- **Browser check** of the rendered output with the Playwright MCP server of `opencode.json`, following `AGENTS.md` § Browser checks: start the mock (`./pm-mock-runtime/start.sh --scenario <scenario> --web-port 22430`) and the app (`PM_MOCK_WEB_PORT=22430 ./pm-web-app/start.sh -p 22431`), pair afresh, take a snapshot before and after plus one screenshot per target named `{plan}-{target}-{before|after}` under `.plan/temp/playwright-mcp/`, then stop both. Targets: the overview after a refused background read, a plan's changes tab with a cut list, a plan opened with a refused outline read. Without the MCP server the browser Done-when is NOT met: a blocker, never replaced by a unit test.
- **Web standards of `CLAUDE.md`:** no timer wait in a test (wait on the condition the code produces); text only through text-treating sinks, no `{@html}`; no new dependency or plugin; pre-1.0, no compatibility shim. Every new web text goes through the catalogue in en and de. Tests never read documentation (ADR 002). A test is fed with what the engine sends: no `page.route` rewrite that invents a wire value.
- **ZERO Sonar findings** on the new code of the pull request (SonarCloud `plan-marshall_pm-mcp-clients`), read at the head after the push; state `sonar_open_new_issues=N` in the landing message (`unknown` for a failed read, never `0`); no `NOSONAR`; a dismissal only on the operator's selection.
- **The merge rule** (`CLAUDE.md`, Git Workflow): the plan merges its own pull request once the reviews are handled (every thread replied to and resolved, one CodeRabbit review on some head) and the build and Sonar are green. If CodeRabbit refuses on quota, wait out the window and trigger it once more.
- **Commit each red test before its fix**, so the test-first order shows in the history. Commits end with `Co-Authored-By: plan-marshall <noreply@cuioss.de>`; no generator footer.
- **Other plans:** whichever merges second merges `main` and keeps both changes; never touch another plan's branch.
- **Landing message complete:** the final inbox message states `total_tokens`, `plugin_version`, the skills applied per deliverable and `sonar_open_new_issues`, and is written into the LEDGER worktree's inbox, not the main checkout's.

## Claim Labels

- OBSERVED: `PlanChanges.svelte:404` renders `$t('plan.changes.list_truncated', { files: answer.files_omitted ?? 0 })` — read at `pm-web-app/src/lib/components/PlanChanges.svelte` at `b53ed47c` by the orchestrator
  - verdict: corroborated | checked_at: 616e64c6 | by: ui-improvements/cleanup | rescoped: n/a | evidence: PlanChanges.svelte:404 files_omitted ?? 0; PlanChanges.java:72-74 refuses a cut list without a count
- OBSERVED: `StartView.svelte` declares `projectRemoteRead` (`:95`), awaits it at `:628` and defines `submitPullRequest` at `:672` — read at `b53ed47c` by the orchestrator (whether `submitPullRequest` awaits it is the claim of PLAN-218; the outline settles it)
  - verdict: corroborated | checked_at: 616e64c6 | by: ui-improvements/cleanup | rescoped: n/a | evidence: StartView.svelte:100,746,790-799; submitPullRequest does not await projectRemoteRead (anchors moved by PLAN-137)
- OBSERVED: `OverviewView.svelte` has a fail-soft catch of the background refresh at `:481` and `loadRowAvailability` at `:535` — read at `b53ed47c` by the orchestrator
  - verdict: corroborated | checked_at: 616e64c6 | by: ui-improvements/cleanup | rescoped: n/a | evidence: OverviewView.svelte:481 fail-soft catch; loadRowAvailability :535
- HYPOTHESIS: a failed background read replaces the rows (`OverviewView.svelte:445-449` at the landing; the code has moved) — taken from `landings/PLAN-216.md`, not re-read
  - verdict: corroborated | checked_at: 616e64c6 | by: ui-improvements/cleanup | rescoped: n/a | evidence: OverviewView.svelte:445-449 a failed background read blanks the rows
- HYPOTHESIS: a pinned project's detail goes stale (`:472-479` at the landing), a double load per act (`WorkControlPanel.svelte:613-614`) and the dropped focus-return assertions (`control.spec.js:408-428`; the test name was not found by the re-read of 2026-12-06) — taken from the landing, not re-read
  - verdict: contradicted | checked_at: 616e64c6 | by: ui-improvements/cleanup | rescoped: yes | evidence: focus-return assertions already exist (control.spec.js:408-431, :246, :336); pinned detail stale confirmed (OverviewView.svelte:468-482); double load per act not settled by reading; absorbed by the Re-grounding 2026-12-07 note
- HYPOTHESIS: a failed first outline read has no retry and no announcement, and "the record changed" fires on a tab reopen (`PlanView.svelte`, `landings/PLAN-221.md`) — not re-read
  - verdict: unverifiable | checked_at: 616e64c6 | by: ui-improvements/cleanup | rescoped: n/a | evidence: first outline read has no retry confirmed (PlanView.svelte:2530-2531); the reopen banner is a request-timing claim not settled by reading
- HYPOTHESIS: an adopt or capture completing after Escape shows a stale "adopted" panel, the archive dialog shows a bare "…" after a failed check read, and a popover under a dialog is pulled back by the `MutationObserver` (`landings/PLAN-207.md`) — not re-read
  - verdict: corroborated | checked_at: 616e64c6 | by: ui-improvements/cleanup | rescoped: n/a | evidence: GitSourceIntakeModal.svelte:45-58 late adopt; WorkControlPanel.svelte:1107-1157,1155 bare ellipsis; Dialog.svelte:84-96 MutationObserver pull-back
- HYPOTHESIS: `submitPullRequest` has no re-entry guard (`landings/PLAN-218.md`) — not re-read
  - verdict: corroborated | checked_at: 616e64c6 | by: ui-improvements/cleanup | rescoped: n/a | evidence: StartView.svelte:790-799 no re-entry guard; act() :615-638 busy never tested
- Verify-first clause: before each deliverable, re-read the named files at the current HEAD and confirm or refute every claim above; a refuted claim re-scopes the deliverable and the plan says so in the progress record.
  - verdict: unverifiable | checked_at: 616e64c6 | by: ui-improvements/cleanup | rescoped: n/a | evidence: procedural verify-first clause

## Expected Surface

- OBSERVED: `pm-web-app/src/lib/views/OverviewView.svelte` — present at `b53ed47c`
- OBSERVED: `pm-web-app/src/lib/components/WorkControlPanel.svelte` — present at `b53ed47c`
- OBSERVED: `pm-web-e2e/tests/control.spec.js` — present at `b53ed47c`
- OBSERVED: `pm-web-app/src/lib/components/PlanChanges.svelte` — present at `b53ed47c`
- OBSERVED: `pm-web-app/src/lib/views/PlanView.svelte` — present at `b53ed47c`
- OBSERVED: `pm-web-app/src/lib/views/StartView.svelte` — present at `b53ed47c`
- OBSERVED: `pm-web-app/src/lib/components/GitSourceIntakeModal.svelte` — present at `b53ed47c`
- OBSERVED: `pm-api/src/main/resources/messages/plan_view.en.properties` — present at `b53ed47c`
- OBSERVED: `pm-api/src/main/resources/messages/plan_view.de.properties` — present at `b53ed47c`
- OBSERVED: `pm-api/src/test/java/de/planmarshall/api/message/PlanViewCatalogueTest.java` — present at `b53ed47c`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/planview/PlanViewCatalogueTest.java` — present at `b53ed47c`
- HYPOTHESIS: the archive dialog and the popover pull-back live in `pm-web-app/src/lib/components/` and `pm-web-app/src/lib/views/ProcessDesigner.svelte` (the landing did not name the file; the outline finds it by `git grep`); the tests sit beside each file as `*.test.ts`.
- OBSERVED: `pm-web-app/src/lib/components/Dialog.svelte` — present at `616e64c6` (cleanup 2026-12-07)
- OBSERVED: `pm-api/src/main/java/de/planmarshall/api/changes/PlanChanges.java` — present at `616e64c6` (cleanup 2026-12-07)
- OBSERVED: `pm-api/src/main/resources/messages/intent.en.properties` — present at `616e64c6` (cleanup 2026-12-07)
- OBSERVED: `pm-api/src/main/resources/messages/intent.de.properties` — present at `616e64c6` (cleanup 2026-12-07)
- OBSERVED: `pm-api/src/main/resources/messages/control.en.properties` — present at `616e64c6` (cleanup 2026-12-07)
- OBSERVED: `pm-api/src/main/resources/messages/control.de.properties` — present at `616e64c6` (cleanup 2026-12-07)
- OBSERVED: `pm-web-app/src/lib/views/DecisionView.svelte`
- OBSERVED: `pm-web-app/src/lib/views/DecisionView.test.ts`
- OBSERVED: `pm-web-app/src/lib/views/EpicDecompositionView.svelte`, `pm-web-app/src/lib/views/EpicDecompositionView.test.ts`, `doc/design/shared/starting-work.adoc` — present at `b6d150c3` (deliverable 5, folded 2026-12-08)


## Dependencies and Sequencing

- Depends on: PLAN-72, PLAN-73, PLAN-226
- Dependency notes (cleanup 2026-12-07): the plan carries the residue of PLAN-216, 214, 221, 207, 218, 211 and 236 (all shipped), so nothing it fixes waits on them; PLAN-72, 73 and 226 are declared because they share 5 to 8 code files with it (the overlap line below) and it emits only after they have landed.
- Overlaps with (`corpus cross-check` at staging, shared code files): PLAN-72 (8) and PLAN-73 (8), PLAN-226 (5), PLAN-193 parked (5), PLAN-209 (3), and one each with the running PLAN-137 (`StartView.svelte`) and the staged PLAN-215, 239 and PLAN-50. Five or more shared code files may block: emit AFTER PLAN-72, 73 and 226 have landed (and PLAN-193 only if it is un-parked); whichever merges second merges `main` and keeps both changes. The running PLAN-204 names none of these files.
- Adjacent to: PLAN-236 D6 owns the StartView spinner and is shipped; the nits of the seven landings stay in their records.

## Hand-Off Command

```text
/plan-marshall-runbook-lane plan=.plan/orchestrator/ui-improvements/plans/PLAN-243-web-landing-residue.md
```

## Write-Boundary

The plan implementing this spec touches only its own repository source and tests. It creates and edits NO file under `.plan/orchestrator/` other than its own `inbox/{sender}-{seq}` message — the orchestrator owns every other ledger write — and reports its outcome through its PR and its inbox message.
