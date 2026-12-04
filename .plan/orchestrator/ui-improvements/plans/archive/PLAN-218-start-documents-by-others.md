# PLAN-218: Documents Written by Others at the Start, Part 1: The Start Page's Residue

epic: ui-improvements
workstream: WS-03

> Staged plan spec, one shippable unit of work, for the `runbook` lane. Staged 2026-11-30 on the operator's decision of 2026-11-29 (handle-open, the operator: "1") on the Open Defect "PLAN-53 residue not folded into PLAN-177" (epic.md, its `→ DECIDED 2026-11-29` marker: "the StartView residue becomes D0 of the blurt package `start-documents-by-others`"), from `landings/PLAN-53.md` (D2 Fields, L3-9, L3-11, L3-12). **Split:** the residue plus the package `doc/plans/start-documents-by-others.adoc` exceed five deliverables, so this is part 1 (218a, the residue). The package is PLAN-219 (218b), which runs after it. Grounded at `origin/main` `0dad9a66`.
> This spec is SELF-SUFFICIENT. **It adds no dependency** and changes no `pm-api` contract. Line numbers are at `0dad9a66`.

> **Cleanup 2026-12-03 at `52683fc1`** (full corpus cleanup: a read-only review of this spec against `origin/main`; binds over the body and the earlier sections where they differ; line anchors in the body are stale unless this note gives a new one: re-ground them at emit).
>
> - Verdict KEEP, retitled in this note only (the slug stays): this plan is NOT the "documents by others" behaviour. It is the StartView sources-step RESIDUE (the package's D0): no `by_others`, no contract change. The behaviour (contract, mock, terminal, web) is PLAN-219. "Runs before PLAN-219" is a soft preference only (the StartView regions are disjoint: this plan `:1222-1330`, the marks, `submitIssue`, `isOwnRepository`; 219 `addDocuments :547-557`, `SourceList`, `ConfinedFilePicker`). No running plan shares a file.
> - Claim 8 is refuted (`TextArea`, `TextField`, `RadioGroup`, `CheckField` do not forward `data-testid`; `RadioGroup` has it on the fieldset only): select options by role and name in the tests, or pass `documents-mode` / `documents-always` through the existing `testid` props, and keep "the field components stay untouched". Drop the PLAN-205 coordination (merged #659).
> - Open: D1 fields in forms (`StartView` has no `<form>`; raw `<textarea>` `:1226`, radios `chooseDocumentsMode :1306-1318`, checkbox `:1324`), D2 step marks (`stepNumber :212-216` gives 3 to both started and decomposition; marks `:950-968`), D3 own repository (`void resolveProjectRepository(...)` not awaited `:309`; `submitIssue :574-588`; `isOwnRepository :594-599`), D4 touch (`ActMenu.svelte:223-230`; formatting unverifiable by reading).

> **Emit note 2026-12-03** (the operator: "211 is running. Emit another plan"; gates at emit: surface declarative, 0 files shared with the running 192, 204, 211, 213; spec-skills `emit_allowed`; 0 done-when findings; all verdict rows admit): PLAN-216 (#695) changed one line of `start.spec.js` (the project list is a list of links now: `getByRole('link', { name: 'plan-marshall', exact: true })` replaces the `tab` locator at `:125`); `StartView.svelte` and `ActMenu.svelte` are untouched since the verdicts. Emitted as the fifth running plan (N=4 is exceeded on the operator's word); re-read the anchors at start.

## Objective

The start page's sources step still has raw controls and three smaller defects:
- **Raw fields without Enter-to-submit (PLAN-53 D2 Fields):**
- the description is a raw `<textarea>` (`pm-web-app/src/lib/views/StartView.svelte:1222-1245`);
- the issue reference and the pull request reference are raw `<input type="text">` (`:1251`, `:1282`);
- the documents' copy or move is two raw radios that act on click, plus a raw checkbox (`:1302-1330`).
- None is a `<form>`. The design:
  - "Every form is a `<form>`. `Enter` submits a form of one line. In a text area … `Ctrl+Enter` (`⌘+Enter`) submits" (`doc/design/web-app/components-fields.adoc:85`);
  - copy or move is a choice with _Copy_ preselected, _Always_, and _Add documents_ (`doc/design/shared/starting-work.adoc:80-88`, the key `start.documents.add` at `start.en.properties:141`).
- **The step marks are wrong past Started:**
- `stepNumber` gives 3 to both Started and the decomposition (`:212-216`).
- The ✓ mark is `--active` at the decomposition, and ③ Decomposition is never active (`:950-968`).
- The design: "① Sources ─ ② Ready ─ ✓ Started ─ ③ Decomposition" (`starting-work.adoc:19-22`).
- **The project's own repository can be taken for another (L3-9):**
- `resolveProjectRepository` is not awaited (`:309`, `:329`).
- `isOwnRepository` falls back to comparing the repository name with the project id (`:594-599`).
- So an issue submitted before the answer raises the grant question for the project's own repository when its name differs from the project id.
- **Formatting and touch (L3-11, L3-12):**
- `pm-web-e2e/tests/start.spec.js` fails its module's `prettier --check`; `StartView.svelte` passes it today.
- A disabled entry's reason in the add menu is an `aria-hidden` span shown on focus (`lib/components/ActMenu.svelte:198-231`, fed by `SourceList.svelte:29-37`). On touch it may never show.

## Deliverables

1. **The sources step's fields are the design's fields, each in a form (PLAN-53 D2 Fields)**
 - What:
 - **The description** (`:1222-1245`) is a `TextArea` in a `<form>`. `Ctrl+Enter` / `⌘+Enter` adds it, and `Enter` adds a line.
 - **The issue and pull request references** (`:1251`, `:1282`) are `TextField`s in a `<form>`. `Enter` adds them through `submitIssue` / `submitPullRequest`.
 - **Copy or move** (`:1302-1330`) is a `<form>` with:
   - a `RadioGroup` (_Copy_ preselected, _Move_), and a `CheckField` for _Always_;
   - an _Add documents_ `Button` (`start.documents.add`), which `Enter` also submits.
   - Choosing a radio no longer acts by itself.
 - Labels, hints and errors come from the fields (`Field.svelte`), not from `start-view__field` labels.
 - The test ids `description-input`, `issue-input`, `pr-input`, `documents-mode` and `documents-always` stay where tests and e2e select by them.
 - Persona: plan-marshall:persona-implementer
 - Skills: pm-dev-frontend:javascript, pm-dev-frontend:jest-testing
 - Done when:
 - `StartView.test.ts`:
   - `Enter` in the issue field adds the issue;
   - `Ctrl+Enter` in the description adds it, and `Enter` there adds none;
   - in the copy-or-move form a click on _Move_ posts nothing until _Add documents_ (or `Enter`) posts `documents_mode:move`, and with _Always_ checked it posts `documents_mode:move_always`.
   - It fails on a revert (evidence order: `test-first`).
2. **The step marks follow the steps**
 - What:
 - At ① and ② the ✓ mark carries neither `--done` nor `--active`.
 - At Started it is `--active`.
 - At the decomposition it is `--done` and ③ is `--active`.
 - `stepNumber` (`:212-216`) tells Started from the decomposition.
 - The marks stay `aria-hidden`. The step's name stays the text of `start-step` (`:950`).
 - Persona: plan-marshall:persona-implementer
 - Skills: pm-dev-frontend:javascript, pm-dev-frontend:jest-testing
 - Done when: `StartView.test.ts`, for an epic at the decomposition step, the ✓ mark is done and the ③ mark is active; at ① neither. It fails on a revert (evidence order: `test-first`).
3. **The project's own repository is never asked for (L3-9)**
 - What:
 - `submitIssue` (`:574-588`) waits for the pending repository read before it compares (`resolveProjectRepository`, `:309`, `:329`).
 - `isOwnRepository` (`:594-599`) no longer guesses from the project id. Where the project names no remote, the reference is checked as the design's grant step says (`starting-work.adoc:92`).
 - No timer.
 - Persona: plan-marshall:persona-implementer
 - Skills: pm-dev-frontend:javascript, pm-dev-frontend:jest-testing
 - Done when: `StartView.test.ts`, with the project's read pending and its remote `plan-marshall/pm-mcp-clients-code`: submitting `#212` raises no grant dialog and adds the issue once the read answers. It fails on a revert (evidence order: `test-first`).
4. **Formatting, touch, and the browser check (L3-11, L3-12)**
 - What:
 - `start.spec.js` and every file this plan touches pass their module's `prettier --check`.
 - At 390 × 844 with touch emulated, a tap on a disabled entry of the add menu (`SourceList.svelte:29-37`) shows its reason. If the browser shows that it does not, `ActMenu` shows the reason of the tapped disabled entry as it does on focus (`ActMenu.svelte:225-231`), coordinated with PLAN-205's change of that file.
 - Persona: plan-marshall:persona-implementer
 - Skills: pm-dev-frontend:javascript, pm-dev-frontend:jest-testing
 - Done when:
 - `npx prettier --check` of `pm-web-e2e` and of `pm-web-app` passes for every file the pull request changes, the run cited (evidence order: `none`).
 - If `ActMenu` changed: `ActMenu.test.ts` shows the reason after a pointer activation of a disabled entry. It fails on a revert (evidence order: `test-first`).
 - Browser check (Playwright MCP), scenario `projects-and-start`:
   - The plan start's sources step adds a description by `Ctrl+Enter`, an issue by `Enter`, and documents through copy or move with _Add documents_.
   - An epic reaches the decomposition with the marks as in deliverable 2.
   - The disabled add entry's reason shows on a tap at 390.
   - Check in `de` and `en`, dark and light, at 1440 × 900 and 390 × 844 (evidence order: `mutation-after`).

## Dropped at Grounding

- **Back at `start.sources`** (PLAN-53 L1-5), settled with the design: the engine offers no `back` at `start.sources` (pm-mcp-core `3315b8a7` `state-catalogue/09-bootstrap-and-lessons.adoc:46-48`), and the design names no Back at ① (`starting-work.adoc:28`). `backShown` (`StartView.svelte:231-234`) rightly leaves it out. No Back is added. The design wins over PLAN-53's Objective "Back on every step".
- **The description card standing beside stored sources:** the design asks for an editor that _Add_ stores, with `+ Description` among the adds (`starting-work.adoc:46,66-68`). The editor opens with no source or from the add menu (`StartView.svelte:1222`), which matches the design. The "card of its own" was PLAN-53's spec text, not the design's. Nothing to do unless the operator wants that design line.
- **`LessonSourceModal` and `stores/lessonSource.ts`:** PLAN-207's part (b) (decided 2026-11-29).

## Standing Constraints

- **Svelte standards (the operator, 2026-11-29).** Before the first change to a `.svelte` file or a Svelte module (`*.svelte.ts`, a store, a rune-based module), load the skill `svelte-core-bestpractices` and apply it as a standard beside `pm-dev-frontend`. It is a global skill without a bundle (`~/.agents/skills/svelte-core-bestpractices`, linked from `~/.claude/skills/`), so it is deliberately NOT on the `Skills:` lines: the lane probes those as `bundle:skill` in its own install and would stop with `named_skill_not_found`. A harness that cannot load it is a blocker reported to the operator, never a silent skip. Where it and this repository disagree, the repository wins (`CLAUDE.md` Web Standards, the design of `doc/design/`, no new dependency). The landing report states `skills added: svelte-core-bestpractices, modern-web-guidance, reason: operator standing rule 2026-11-29`.
- **Modern Web Guidance (the operator, 2026-11-29).** Before the first change to HTML, CSS or client-side code of `pm-web-app`, also load the global skill `modern-web-guidance` (`~/.agents/skills/modern-web-guidance`, installed with `npx skills add GoogleChrome/modern-web-guidance -g` at the vetted commit `2b4aa13`; `pm-web-app/doc/developer/modern-web-guidance.adoc`). For the same reason, it is not on the `Skills:` lines.
- Use only its `search` and `retrieve`, and run every call with the telemetry off: `DISABLE_TELEMETRY=1 npx -y modern-web-guidance@latest search "<query>" …`.
- Never run `legacy-scan`, `set-allow-volatile-features` or `set-allow-origin-trials`, and never commit a `.mwgrc`.
- A guide is a pattern for plain HTML: adapt it to Svelte, never paste it. It never adds a dependency or overrules `CLAUDE.md`, the design of `doc/design/` or the web app's objective checks.
- Name the guides applied in the landing report, with the id and one line each.
- A harness that cannot load the skill or run its search is a blocker reported to the operator, never a silent skip.
- **Build and test through Maven only** (`CLAUDE.md`). At the head:
- `./mvnw -pl pm-web-app verify`;
- `PM_MOCK_WEB_PORT=22180 PM_WEB_PORT=22181 ./mvnw -pl pm-web-e2e verify -Pe2e -am`;
- the full `./mvnw verify`;
- `./mvnw verify -Ppre-commit`, with every rewrite reviewed and committed.
- Run that command yourself, as written. The build server's `quality-gate` canonical runs plain `./mvnw verify` without `-Ppre-commit` (Open Defect PLAN-198 L3-1), so a green `quality-gate` job is not this gate; name the job or log of the `-Ppre-commit` run in the landing report.
- **Ports of this plan:** mock web port `22180`, app port `22181` (`AGENTS.md` § Ports). An assigned port in use is a blocker. Never stop or reuse a process this worktree did not start.
- **Browser check** of the rendered output with the Playwright MCP server of `opencode.json`, following `AGENTS.md` § Browser checks:
1. Start the mock (`./pm-mock-runtime/start.sh --scenario projects-and-start --web-port 22180`; not a bare `exec:java`), then the app (`PM_MOCK_WEB_PORT=22180 ./pm-web-app/start.sh -p 22181`).
2. Pair afresh each session (`POST http://127.0.0.1:22180/mock/pairing`, then `<app>/pair#code=<CODE>`).
3. Take snapshots before and after, plus one screenshot per target, named `{plan}-{target}-{before|after}`, under `.plan/temp/playwright-mcp/`.
4. Stop the app and the mock afterwards.

Without the MCP server, the browser Done-when is NOT met: a blocker, never replaced by a unit test.
- **No new dependency or plugin, and no `pm-api` contract change.** Web standards of `CLAUDE.md`: no timer wait in a test; text only through text-treating sinks; no `{@html}`. Pre-1.0: no compatibility shim. No new catalogue key: `start.documents.add` exists.
- **Tests never read documentation** (ADR 002): no test reads a `.adoc` file.
- **Keep the change minimal:**
- Change the files of the Expected Surface only.
- These stay untouched:
  - the decomposition block of `StartView.svelte` (`:815-870`, `:1150-1172`, PLAN-215's);
  - `ConfinedFilePicker.svelte` (PLAN-219's check);
  - the field components themselves.
- **ZERO Sonar findings** on the new code of the pull request (SonarCloud `plan-marshall_pm-mcp-clients`), read at the head after the push:
- State `sonar_open_new_issues=N` in the landing message (`unknown` for a failed read, never `0`).
- No `NOSONAR`.
- **The merge rule** (`CLAUDE.md`, Git Workflow): the plan merges its own pull request once the gates hold:
- every review thread replied to and resolved;
- one CodeRabbit review on some head;
- build and Sonar green.
- Commits end with `Co-Authored-By: plan-marshall <noreply@cuioss.de>`; no generator footer.
- If CodeRabbit refuses on quota, wait out the window and trigger it once more. Ask the operator only if it still refuses.
- **Commit each red test before its fix**, review fixes included, so the test-first order shows in the history and not only in a local log.
- **Other plans:** whichever merges second merges `main` and keeps both changes. Never touch another plan's branch.
- **The landing message** states every claim with line numbers re-read at the merged tree.

## Claim Labels

- OBSERVED: raw `textarea`, text inputs and radios with no `<form>`; the radios act on click — read at `pm-web-app/src/lib/views/StartView.svelte:1222-1245,1251,1282,1302-1330`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: StartView.svelte has no form element. Raw textarea at :1226, text inputs at :1251 and :1282, radios at :1305-1321 acting on on:click (chooseDocumentsMode copy/move).
- OBSERVED: the design's form rule and the copy-or-move form with _Add documents_ — read at `doc/design/web-app/components-fields.adoc:85`, `doc/design/shared/starting-work.adoc:80-88`, `pm-api/src/main/resources/messages/start.en.properties:141`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: components-fields.adoc:85 form rule; starting-work.adoc:81-88 sketch of the copy/move form with [Add documents]; start.en.properties:141 start.documents.add=Add documents.
- OBSERVED: the step numbering and marks — read at `StartView.svelte:212-216,950-968`, `starting-work.adoc:19-22`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: StartView.svelte:212-216 stepNumber (ready 2, started and decomposition 3, else 1); :950-968 marks with a fixed check for the third and an extra circled 3 for an epic; starting-work.adoc:19-22 lists a plan as 1, 2, started.
- OBSERVED: the unawaited repository read and the name fallback — read at `StartView.svelte:309,329,574-599`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: StartView.svelte:309 uses void resolveProjectRepository(...) (not awaited); :329-339 the read; :594-599 isOwnRepository falls back to repository.split('/').pop() === currentProject.
- OBSERVED: `start.spec.js` fails `prettier --check` with `pm-web-e2e`'s prettier, and `StartView.svelte` passes `pm-web-app`'s (run read-only at `0dad9a66`)
  - verdict: unverifiable | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: Result of a prettier --check run; running it is not permitted for this read-only pass.
- OBSERVED: the disabled reason is an `aria-hidden` span shown on focus — read at `pm-web-app/src/lib/components/ActMenu.svelte:198-231`, `SourceList.svelte:29-37`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: ActMenu.svelte:223-232 renders the disabled reason as a span with aria-hidden=true, made visible only when focusedId matches (:226). SourceList.svelte:29-37 builds disabledReason on unavailable offers.
- OBSERVED: the engine offers no `back` at `start.sources` — read at pm-mcp-core `3315b8a7` `doc/specification/state-catalogue/09-bootstrap-and-lessons.adoc:46-48`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: pm-mcp-core 09-bootstrap-and-lessons.adoc:46-48: start.sources links are add_*, remove, chat, start, abandon; back appears only for start.ready (:87-88).
- HYPOTHESIS: a tap on a disabled entry shows no reason on a touch device — confirm/refute in the browser at 390 (deliverable 4); `ActMenu` changes only if confirmed
  - verdict: unverifiable | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: Hypothesis needing a browser run at 390 px (a tap on a disabled entry).
- HYPOTHESIS: `TextArea`, `TextField`, `RadioGroup` and `CheckField` carry the test ids through (`data-testid` forwarded) — confirm at outline; otherwise the tests select by label
  - verdict: contradicted | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: yes | evidence: TextArea, TextField, RadioGroup and CheckField take a testid prop and render data-testid (TextArea.svelte:44,129; TextField.svelte:56,151; CheckField.svelte:25,82). None forwards a data-testid attribute (no restProps), and RadioGroup puts it on the fieldset only (:111), with no per-option id. (spec re-scoped: Re-Grounding 2026-11-30 cleanup)

## Re-Grounding 2026-11-30 (cleanup, at `46c6977d`)

- Claim 8 is refuted: `TextArea`, `TextField`, `RadioGroup` and `CheckField` take a `testid` prop and render `data-testid` from it (`TextArea.svelte:44,129`, `TextField.svelte:56,151`, `CheckField.svelte:25,82`). None forwards a `data-testid` attribute (no `restProps`), and `RadioGroup` puts the id on the fieldset only (`:111`), with no per-option id. A per-option test id is therefore a component change (a `testid` per option), or the test selects the option by its role and name; the spec states which.

## Expected Surface

- OBSERVED: `pm-web-app/src/lib/views/StartView.svelte` — present at `0dad9a66`
- OBSERVED: `pm-web-app/src/lib/views/StartView.test.ts` — present at `0dad9a66`
- OBSERVED: `pm-web-e2e/tests/start.spec.js` — present at `0dad9a66`
- HYPOTHESIS: `pm-web-app/src/lib/views/StartView.scenarios.test.ts` — present at `0dad9a66`, touched only where a selector moves
- HYPOTHESIS: `pm-web-app/src/lib/components/ActMenu.svelte`, `ActMenu.test.ts` — present at `0dad9a66`, touched only if the browser confirms the touch defect

## Dependencies and Sequencing

- **Depends on:** nothing that must land first.
- **Runs before:** PLAN-219 (part 2, the package), which extends the same sources step.
- **Overlaps** (code files; none reaches 5):
- PLAN-215 (staged with this run): 2, `StartView.svelte` and `StartView.test.ts`, in other blocks.
- PLAN-205 (staged): 1, `ActMenu.svelte`, only if deliverable 4 changes it. If PLAN-205 has not landed, this plan's edit is one rule beside its focus rules.
- PLAN-207 (staged): 0. It reads `StartView.svelte:507-508` and does not change it.
- PLAN-179 (running, #644): 0.

## Hand-Off Command

Lane: `runbook` (run with opencode).

```text
/plan-marshall-runbook-lane plan=.plan/orchestrator/ui-improvements/plans/PLAN-218-start-documents-by-others.md
```

## Write-Boundary

The session touches only its own repository source and tests. It creates NO file under `.plan/orchestrator/` other than its own `inbox/{sender}-{seq}` message; the orchestrator owns every other ledger write.
