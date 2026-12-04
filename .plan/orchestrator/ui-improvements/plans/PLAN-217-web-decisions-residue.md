# PLAN-217: The Decisions Page's Residue

epic: ui-improvements
workstream: WS-03

> Staged plan spec, one shippable unit of work, for the `runbook` lane. Staged 2026-11-30 on the operator's decision of 2026-11-29 (handle-open, the operator: "1, but use skip-bot-review as pr label") on the Open Defect "PLAN-51 landed (2026-11-17, #469, `deee9290`)" (epic.md, its `→ DECIDED 2026-11-29` marker (b): "a small runbook plan `web-decisions-residue`"), from `landings/PLAN-51.md` L3-1, L3-2 and L3-4 and the reported preselection gap. It also takes PLAN-196 L3-1, routed here on 2026-11-29 (epic.md "PLAN-196 landed (2026-11-27, #594", `→ ROUTED`). Grounded at `origin/main` `0dad9a66`.
> This spec is SELF-SUFFICIENT. **It adds no dependency** and changes no `pm-api` contract. Line numbers are at `0dad9a66`.

> **Cleanup 2026-12-03 at `52683fc1`** (full corpus cleanup: a read-only review of this spec against `origin/main`; binds over the body and the earlier sections where they differ; line anchors in the body are stale unless this note gives a new one: re-ground them at emit).
>
> - Verdict KEEP; nothing blocks it (it was only unemitted). Overlap with the running PLAN-213 is `DecisionView.test.ts` only, additive on both sides (213 D3 adds a "no `blocks`" case): merge main, no ordering conflict. The stale `skip-bot-review` note at `epic.md` (2026-11-26 entry) is overruled by the later decision (the Amendment removes the label).
> - D4 is not a one-line change: the base fixture `mockDecision` (`DecisionView.test.ts:~25-62`) is reversible with a `clear_majority` recommendation `rebase`, so preselection changes what it renders; the existing tests assume no option is chosen at start (e.g. "answers nothing on Enter while no option is chosen", `:664`) and the e2e `decisions.spec.js:133-141` clicks the option that would already be checked. Name the affected tests and fixtures in D4; add a fixture without a preselecting recommendation (`split`, or an irreversible one). D1's test ("Enter on the chosen radio `rebase`") becomes trivial after D4: order D1 then D4, or give D1 a non-preselected fixture.
> - Open: D1 `DecisionView.svelte:1336-1352` (an Enter on a radio is dropped; masks `DecisionView.test.ts:652-662`, `decisions.spec.js:139-141`), D2 `:1181-1220`, D3 `:857,918,957,971`, `:404-415`, `:573`, D5 `:423`, `client.ts:1195-1196`. The "recommendation without a quorum" hypothesis is still unverifiable (`DecisionOption.quorum_support` is optional): settle at outline.
> - Open for the operator: preselection reaches every reversible decision whose recommended option lacks `quorum_support` (a literal reading of the design table `decisions.adoc:80-95`): accept, or restrict to the bands `unanimous` and `clear_majority`?

> **Operator decision 2026-12-03** (handle-open, the operator: "do it all as proposed"; binds over the body and the cleanup note above): the preselection reads the design table literally (`shared/decisions.adoc:84-86`): the preselected answer is shown without a quorum.

> **Landing note 2026-12-03 (PLAN-192 landed, #700 `44afd776`; `landings/PLAN-192.md`):** the plan and epic pages host the chat in `ObjectPage`'s side column (`chat=open` reader and per-subject store in `chat/registry.ts` are done), PLAN-192 is no longer running: drop it from any overlap or gate line, and re-read every anchor in `PlanView`, `EpicView`, `ObjectPage`, `WorkControlPanel` (chat block moved from `:1166-1200`), `ChatPanel` and `AppShell` at emit. PLAN-192 left `ChatPanel`'s CSS alone (its `max-width: 768px` site is still there).

> **Landing note 2026-12-03 (PLAN-213 landed, #699 `1be53b58`; `landings/PLAN-213.md`):** an absent `blocks` reads as unknown in both clients (`NeedsOperatorItem`/`DecisionEnvelope.blocksOf`, `blockWordText`, `AnswerCommand`, `NeedsCommand`); PLAN-213 is no longer running, so its overlap and "run after 213" lines are closed (`client.ts`, `DecisionView.test.ts`, `DecisionRecordsTest`, `NeedsAndFindContractTest`, `AnswerCommand`, `QuestionsCommand`, `ConsoleNotice` are on `main`): re-read the anchors at emit. Its deliverable 5 (the mock's `ChatRegistry.blocksOf`) was NOT taken and `ChatRegistry.java` is untouched.

> **Emit note 2026-12-04** (the operator: "analyze, land and emit"; gates at emit: surface declarative, 0 files shared with the running PLAN-204, 214 and 235, spec-skills `emit_allowed`, 0 done-when findings, no blocking verdict row; shares `DecisionView.svelte` and its test with the staged PLAN-236 D4, which waits): since the cleanup note of 2026-12-03 PLAN-213 (#699) has merged (its "absent blocks reads as unknown" case in `DecisionView.test.ts` is on `main`), PLAN-211 (#708) changed the 767 breakpoint and the spinners, PLAN-207 (#710) moved the modals onto `Dialog`: merge main, re-read every `DecisionView.svelte` anchor at start (verify-first, the anchors of the cleanup note are stale), and keep PLAN-213's "absent blocks = unknown" reading in `isBlocking`.

## Objective

- **Enter does nothing from the chosen option (L3-1):**
- `onDetailKeydown` returns for any target inside `button, a, input, textarea, select, summary` (`pm-web-app/src/lib/views/DecisionView.svelte:1336-1352`, `:1340-1345`). The option the operator chose is an `input type=radio` of `RadioGroup` (`:1730`), so `Enter` there is dropped.
- Two tests mask it. The unit test fires on the legend (`DecisionView.test.ts:652-662`, `:656`), and the e2e test moves the focus to the title by hand (`pm-web-e2e/tests/decisions.spec.js:139-141`).
- The design: `Enter` "in Decisions … decides a decision with a chosen option" (`doc/design/web-app/navigation.adoc:251-252`), and `Enter` submits a form of one line (`components-fields.adoc:85`).
- **The busy-marker test does not pin the per-decision change (L3-2):** `DecisionView.test.ts:1181-1220` releases the first decision's turn first (`:1215`). One token slot passes that order too. The per-decision map is `chatBusy` (`:117`, `:1054-1061`, `:1927`).
- **The reload can beat `decision.answered` (L3-4):**
- After an answer the view reloads (`loadDecisions(true)`, `:857`, `:918`, `:957`, `:971`).
- If the reload lands first, the close effect (`:404-415`) closes the detail. The event then finds no decision, and `optionLabelOf` returns the raw option key (`:565-575`, `:634-637`): "Decided: 2" instead of "Decided: Rebase onto main". It also no longer advances (`:665`).
- With the stream down, the reload alone removes the decision with no outcome line.
- **Preselection is not delivered:** the design preselects the recommendation of a reversible decision whose votes are `unanimous` or a `clear majority`, or of a recommendation without a quorum. `Enter` and the primary button then take it (`doc/design/shared/decisions.adoc:84-86`). No preselection for `split`/`no consensus` (`:88-90`) or for costly or irreversible decisions (`:92-94`). Today `answerOf` (`:754-756`) starts empty. The mock's `Q-007` is reversible and `clear_majority` with recommendation `2` (`pm-mock-runtime/src/main/resources/scenarios/running-work.json:2985-3061`).
- **The in-place decision closes itself (PLAN-196 L3-1):** inside the plan page the effect closes the column unless `dec.plan === inPlace.planId` (`DecisionView.svelte:421-425`). The envelope's `plan` is optional (`client.ts:1195-1196`), so an envelope without it closes at once.

## Deliverables

1. **`Enter` on the chosen option decides (L3-1)**
 - What:
 - `onDetailKeydown` (`:1336-1352`) treats a radio of the decision's options as part of the decision's own surface: `Enter` there decides once every part is answered (`allPartsAnswered`).
 - A button, a link, a text area (the own words), a select and a summary keep their own `Enter`, as `DecisionView.test.ts:672-681` pins for the Decide button.
 - The e2e presses `Enter` on the option it clicked, not on the title (`decisions.spec.js:139-141`).
 - Persona: plan-marshall:persona-implementer
 - Skills: pm-dev-frontend:javascript, pm-dev-frontend:jest-testing
 - Done when:
 - `DecisionView.test.ts`: `Enter` fired on the chosen radio `rebase` posts the answer once. `Enter` in the own-words text area posts nothing. It fails on a revert (evidence order: `test-first`).
 - `decisions.spec.js` (`-Pe2e`): after a click on "Rebase onto main", `Enter` with the focus on that option names the answer and selects the next decision. It fails on a revert (evidence order: `test-first`).
2. **The busy marker of one decision survives the other's turn, in the order that tells one slot from many (L3-2)**
 - What:
 - Beside `DecisionView.test.ts:1181-1220`, a test releases the second decision's turn first, then switches back to the first decision while its turn is still in flight. One token slot clears the busy mark when the latest token finishes; the per-decision map (`:1054-1061`) keeps it.
 - No production change is expected. If the test finds a defect, the fix belongs here.
 - Persona: plan-marshall:persona-module-tester
 - Skills: pm-dev-frontend:jest-testing
 - Done when: the new test passes at the head and fails with `chatBusy` replaced by one token slot, the failing run cited (evidence order: `mutation-after`).
3. **The answer is named whatever arrives first (L3-4)**
 - What:
 - A decision this client answered keeps its envelope, or the label of the chosen option, until its `decision.answered`, its `decision.closed`, or the reload that drops it is handled. `optionLabelOf` (`:565-575`) then names the option's label, never its key.
 - **A reload that drops an own answered decision before its event:**
   - writes the own outcome line (`decision.outcome.answered`);
   - advances to the next decision by a replace, as the event path does (`removeDecision`, `:665`, `:989-1020`);
   - takes no second outcome from the late event.
 - With the stream down, the reload alone does the same.
 - No timer.
 - Persona: plan-marshall:persona-implementer
 - Skills: pm-dev-frontend:javascript, pm-dev-frontend:jest-testing
 - Done when:
 - `DecisionView.test.ts`: the reload after an answer resolves without `dec-101` before `decision.answered` arrives. The outcome reads "Decided: Rebase onto main", never the key, and the next decision is selected by a replace. It fails on a revert (evidence order: `test-first`).
 - `DecisionView.test.ts`: with no event at all, the reload alone shows the same outcome and advance. It fails on a revert (evidence order: `test-first`).
4. **The recommendation is preselected where the design says so**
 - What:
 - When a decision opens with no answer of the operator's yet, each part's answer starts as its `recommendation` when:
   - the decision is `reversible`, and
   - the recommended option's `quorum_support.band` is `unanimous` or `clear_majority`, or the recommendation carries no quorum (`decisions.adoc:84-86`).
 - No preselection for `split`/`no_consensus` (`:88-90`) or for `costly`/`irreversible` (`:92-94`, `:1167-1170`).
 - The operator's own choice always wins over the preselection, also after a reload of the list.
 - `Enter` and Decide then take the preselected option.
 - Persona: plan-marshall:persona-implementer
 - Skills: pm-dev-frontend:javascript, pm-dev-frontend:jest-testing
 - Done when:
 - `DecisionView.test.ts`: a reversible `clear_majority` decision opens with its recommended radio checked, and Decide posts it. A `split` one and an `irreversible` one open with none checked. A choice the operator made stays after a list reload. It fails on a revert (evidence order: `test-first`).
 - Browser check (Playwright MCP), scenario `running-work`:
   - `Q-007` opens with "Rebase onto main" checked, and `Enter` on it decides.
   - The split decision opens with none checked.
   - Check in `de` and `en`, dark and light, at 1440 × 900 and 390 × 844 (evidence order: `mutation-after`).
5. **The in-place decision stays open when its envelope names no plan (PLAN-196 L3-1)**
 - What: the effect at `:421-425` matches the in-place decision by id. It compares the plan only where the envelope names one, so an envelope without `plan` is not closed.
 - Persona: plan-marshall:persona-implementer
 - Skills: pm-dev-frontend:javascript, pm-dev-frontend:jest-testing
 - Done when: `DecisionView.test.ts`, rendered with `inPlace` for a decision whose envelope has no `plan`: the detail stays and `onClose` is not called. With an envelope naming another plan, `onClose` is called. It fails on a revert (evidence order: `test-first`).

## Dropped at Grounding

- **The German answered-elsewhere line** (L3-3): fixed by the trivial-change PR #646 (open, `skip-bot-review`; it changes `pm-api/src/main/resources/messages/decisions.de.properties`, today `:57-58` "beantwortet in {channel}"). This plan does not touch those lines.
- **`request_id` on the answer and its echo:** stays with `briefs/engine-request-id-work-package.md` (the operator, 2026-11-18 and 2026-11-29).

## Standing Constraints

- **No `skip-bot-review` label:** open the pull request without it (the operator, 2026-11-30, question 7).
- **Svelte standards (the operator, 2026-11-29).** Before the first change to a `.svelte` file or a Svelte module (`*.svelte.ts`, a store, a rune-based module), load the skill `svelte-core-bestpractices` and apply it as a standard beside `pm-dev-frontend`. It is a global skill without a bundle (`~/.agents/skills/svelte-core-bestpractices`, linked from `~/.claude/skills/`), so it is deliberately NOT on the `Skills:` lines: the lane probes those as `bundle:skill` in its own install and would stop with `named_skill_not_found`. A harness that cannot load it is a blocker reported to the operator, never a silent skip. Where it and this repository disagree, the repository wins (`CLAUDE.md` Web Standards, the design of `doc/design/`, no new dependency). The landing report states `skills added: svelte-core-bestpractices, modern-web-guidance, reason: operator standing rule 2026-11-29`.
- **Modern Web Guidance (the operator, 2026-11-29).** Before the first change to HTML, CSS or client-side code of `pm-web-app`, also load the global skill `modern-web-guidance` (`~/.agents/skills/modern-web-guidance`, installed with `npx skills add GoogleChrome/modern-web-guidance -g` at the vetted commit `2b4aa13`; `pm-web-app/doc/developer/modern-web-guidance.adoc`). For the same reason, it is not on the `Skills:` lines.
- Use only its `search` and `retrieve`, and run every call with the telemetry off: `DISABLE_TELEMETRY=1 npx -y modern-web-guidance@latest search "<query>" …`.
- Never run `legacy-scan`, `set-allow-volatile-features` or `set-allow-origin-trials`, and never commit a `.mwgrc`.
- A guide is a pattern for plain HTML: adapt it to Svelte, never paste it. It never adds a dependency or overrules `CLAUDE.md`, the design of `doc/design/` or the web app's objective checks.
- Name the guides applied in the landing report, with the id and one line each.
- A harness that cannot load the skill or run its search is a blocker reported to the operator, never a silent skip.
- **Build and test through Maven only** (`CLAUDE.md`). At the head:
- `./mvnw -pl pm-web-app verify`;
- `PM_MOCK_WEB_PORT=22170 PM_WEB_PORT=22171 ./mvnw -pl pm-web-e2e verify -Pe2e -am`;
- the full `./mvnw verify`;
- `./mvnw verify -Ppre-commit`, with every rewrite reviewed and committed.
- Run that command yourself, as written. The build server's `quality-gate` canonical runs plain `./mvnw verify` without `-Ppre-commit` (Open Defect PLAN-198 L3-1), so a green `quality-gate` job is not this gate; name the job or log of the `-Ppre-commit` run in the landing report.
- **Ports of this plan:** mock web port `22170`, app port `22171` (`AGENTS.md` § Ports). An assigned port in use is a blocker. Never stop or reuse a process this worktree did not start.
- **Browser check** of the rendered output with the Playwright MCP server of `opencode.json`, following `AGENTS.md` § Browser checks:
1. Start the mock (`./pm-mock-runtime/start.sh --scenario running-work --web-port 22170`; not a bare `exec:java`), then the app (`PM_MOCK_WEB_PORT=22170 ./pm-web-app/start.sh -p 22171`).
2. Pair afresh each session (`POST http://127.0.0.1:22170/mock/pairing`, then `<app>/pair#code=<CODE>`).
3. Take snapshots before and after, plus one screenshot per target, named `{plan}-{target}-{before|after}`, under `.plan/temp/playwright-mcp/`.
4. Stop the app and the mock afterwards.

Without the MCP server, the browser Done-when is NOT met: a blocker, never replaced by a unit test.
- **No new dependency or plugin, and no `pm-api` contract change:** `request_id` stays as it is. Web standards of `CLAUDE.md`: no timer wait in a test; text only through text-treating sinks; no `{@html}`. Pre-1.0: no compatibility shim.
- **Tests never read documentation** (ADR 002): no test reads a `.adoc` file.
- **Keep the change minimal:**
- Change `DecisionView.svelte`, `DecisionView.test.ts` and `decisions.spec.js` only.
- These stay untouched:
  - `decisions.de.properties:57-58` (#646's);
  - `ChatPanel.svelte` and the chat block (PLAN-192's and PLAN-202's);
  - `PlanView.svelte`.
- **ZERO Sonar findings** on the new code of the pull request (SonarCloud `plan-marshall_pm-mcp-clients`), read at the head after the push:
- State `sonar_open_new_issues=N` in the landing message (`unknown` for a failed read, never `0`).
- No `NOSONAR`.
- **The merge rule** (`CLAUDE.md`, Git Workflow): the plan merges its own pull request once the gates hold:
- every review thread replied to and resolved;
- build and Sonar green.
- one CodeRabbit review, re-triggered once on a quota refusal and never waited on beyond that (the operator, 2026-11-30); every review that arrives is answered.
- Commits end with `Co-Authored-By: plan-marshall <noreply@cuioss.de>`; no generator footer.
- **Commit each red test before its fix**, review fixes included, so the test-first order shows in the history and not only in a local log.
- **Other plans:** whichever merges second merges `main` and keeps both changes. Never touch another plan's branch.
- **The landing message** states every claim with line numbers re-read at the merged tree.

## Claim Labels

- OBSERVED: `Enter` is dropped inside any `input`, a radio included — read at `pm-web-app/src/lib/views/DecisionView.svelte:1336-1352`; options are a `RadioGroup` at `:1730`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: DecisionView.svelte:1336-1352 onDetailKeydown returns when the target is inside button, a, input, textarea, select or summary. Options are a RadioGroup at :1730.
- OBSERVED: the unit test fires on the legend, and the e2e moves focus to the title — read at `DecisionView.test.ts:652-662`, `pm-web-e2e/tests/decisions.spec.js:133-141`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: DecisionView.test.ts:652-662 fires keyDown on getByText('Select merge strategy') (the legend). decisions.spec.js:139-141 focuses .decision-title and presses Enter.
- OBSERVED: the design's `Enter` in Decisions and in a one-line form — read at `doc/design/web-app/navigation.adoc:251-252`, `components-fields.adoc:85`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: navigation.adoc:251-252: Enter decides a decision with a chosen option in Decisions. components-fields.adoc:85: every form is a form; Enter submits a one-line form.
- OBSERVED: the busy-marker test releases the first turn first — read at `DecisionView.test.ts:1181-1220`; the map at `DecisionView.svelte:117,1054-1061,1927`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: DecisionView.test.ts:1181-1220 releases releases[0] (the first turn) first, then asserts the second chat is still busy. chatBusy map at DecisionView.svelte:117, holdChatBusy at :1053-1061, busy prop at :1927.
- OBSERVED: the reload after an answer, the close effect, and the key fallback — read at `DecisionView.svelte:404-415,565-575,623-666,857,918,957,971`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: loadDecisions(true) after answers at DecisionView.svelte:857,918,957,971. Close effect at :407-415. The decision.answered handler at :623-669 uses optionLabelOf, whose key fallback is at :573 (return option?.label || optionKey).
- OBSERVED: the preselection table — read at `doc/design/shared/decisions.adoc:80-95`; no preselection in `answerOf` at `DecisionView.svelte:754-756`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: decisions.adoc:80-95 table (reversible with unanimous or clear majority preselected). answerOf at DecisionView.svelte:754-756 returns the partAnswers entry or empty string, no preselection.
- OBSERVED: `Q-007` is reversible, `clear_majority`, recommendation `2` — read at `pm-mock-runtime/src/main/resources/scenarios/running-work.json:2985-3061`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: running-work.json now has Q-007 at :3040-3118 (drifted from 2985-3061): reversibility reversible, both quorum options band clear_majority, recommendation 2.
- OBSERVED: the in-place close compares the envelope's optional `plan` — read at `DecisionView.svelte:421-425`, `pm-web-app/src/lib/api/client.ts:1195-1196`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: DecisionView.svelte:421-425 closes in place unless decisions.some(dec.id === inPlace.id && dec.plan === inPlace.planId). client.ts:1195-1196 declares plan as an optional member.
- OBSERVED: the German line is in #646 (open) — read at `decisions.de.properties:57-58`, `gh pr view 646`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: decisions.de.properties:57-58 hold the answered_elsewhere lines. gh pr diff 646 lists decisions.de.properties; the PR state is OPEN (docs: trivial fixes from the ui-improvements handle-open run).
- HYPOTHESIS: a recommendation "without a quorum" is an option whose `quorum_support` is absent — confirm/refute at the producer contract (verify-at-outline); if the contract marks it otherwise, follow the contract
  - verdict: unverifiable | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: Hypothesis, verify-at-outline. pm-api DecisionOption.java:27,62 treats quorum_support as optional (if voted upon), but no spec in pm-mcp-core or the documentation defines a recommendation without a quorum.
- HYPOTHESIS: deliverable 2 needs no production change — confirm by the mutation run; a defect found is fixed here
  - verdict: unverifiable | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: Needs the mutation run (a test run); reading does not settle it.

## Expected Surface

- OBSERVED: `pm-web-app/src/lib/views/DecisionView.svelte` — present at `0dad9a66`
- OBSERVED: `pm-web-app/src/lib/views/DecisionView.test.ts` — present at `0dad9a66`
- OBSERVED: `pm-web-e2e/tests/decisions.spec.js` — present at `0dad9a66`

## Dependencies and Sequencing

- **Depends on:** nothing that must land first. #646 (open) changes `decisions.de.properties` only.
- **Overlaps** (code files; none reaches 5):
- PLAN-140 (staged): 0. It changes the decisions packs, not the view.
- PLAN-192 and PLAN-202 (staged): 0 by their declared surfaces. Both work on the chat, which this plan does not touch.
- PLAN-179 (running, #644): 0.

## Amendment 2026-11-30 (the operator's answers to the open questions)

On the operator's answers of 2026-11-30 (epic.md, Decisions 2026-11-30 "OPEN QUESTIONS 1 TO 10 ANSWERED"). **This section binds over the body where they differ.**
- **No `skip-bot-review` label** (question 7). D-49's label meant the trivial German-line change (#646). This pull request is opened without it and follows the normal review rule: one CodeRabbit review, re-triggered once on a quota refusal and never waited on beyond that. The two label lines of the body are replaced accordingly.

## Hand-Off Command

Lane: `runbook` (run with opencode).

```text
/plan-marshall-runbook-lane plan=.plan/orchestrator/ui-improvements/plans/PLAN-217-web-decisions-residue.md
```

## Write-Boundary

The session touches only its own repository source and tests. It creates NO file under `.plan/orchestrator/` other than its own `inbox/{sender}-{seq}` message; the orchestrator owns every other ledger write.
