# PLAN-215: Keep in the Decomposition Review Keeps, and a Removal Is Read Back

epic: ui-improvements
workstream: WS-03

> Staged plan spec, one shippable unit of work, for the `runbook` lane. Staged 2026-11-30 on the operator's decision of 2026-11-29 (handle-open, the operator: "1") on the Open Defect "PLAN-187 landed" (epic.md, its `→ DECIDED 2026-11-29` marker: "a small runbook web plan `web-decomposition-keep-and-read-back` … after PLAN-204"), from `landings/PLAN-187.md` L3-1, L3-2, L3-3 and its test findings. Grounded at `origin/main` `0dad9a66` (pm-mcp-clients) and `3315b8a7` (pm-mcp-core).
> This spec is SELF-SUFFICIENT. **It adds no dependency** and changes no `pm-api` contract. Line numbers are at `0dad9a66`. It runs strictly after PLAN-204 lands, and the run re-reads every line number after that landing.

> **Cleanup 2026-12-03 at `52683fc1`** (full corpus cleanup: a read-only review of this spec against `origin/main`; binds over the body and the earlier sections where they differ; line anchors in the body are stale unless this note gives a new one: re-ground them at emit).
>
> - Verdict KEEP, waits for the running PLAN-204: a real semantic dependency, not a textual one (204 makes `EpicDecompositionView` resolve its project from `getEpicResource`, `:22` today is `selectedProjectId || 'pm-mcp-clients'`, so every new test of this plan needs that stub; 204 edits `:73,186,206,223,226` beside D2's `acceptReadBack` / `instructDecomposition` and `decomposition.spec.js:8,95` beside D3's `:80-107`). Re-ground every line after 204 has merged.
> - D0 is settled by the Amendment of 2026-11-30 (question 6, proposal 2): strike D0's stop-and-report text and record the amendment's landing line. Missed in the spec: `start.decomposition.keep` also labels the new-value row `<dt>` of the read-back (`DecompositionReviewView.svelte:127`): retiring the key in D1 leaves it without a label; D2 rewrites the same block (after becomes null for a removal). Orchestrator's default: a small new key in en and de with its Texts row (the alternative is reusing `start.decomposition.edit`). Rework the tests that assert Keep (`DecompositionReviewView.test.ts:85-111` and siblings); `catalogue.test.ts:28 RETIRED_ACT_KEYS` does not list the keys yet.
> - Open: D1 `EpicDecompositionView.svelte:407-410` (Keep button, no handler), `StartView:1156` `onKeep={() => {}}`; D2 `firstChangedPlan :276-291`, `StartView:840-845`; D3 `21-texts-starting.adoc:204`, the four vacuous `'dropped'` assertions (`DecompositionReviewView.test.ts:119`, `EpicDecompositionView.test.ts:344,406`, `StartView.test.ts:424`), `decomposition.spec.js:79-107`. StartView overlaps with PLAN-218 and 219 (other blocks).

> **Landing note 2026-12-04:** PLAN-218 (#709) landed: the 2-file overlap with PLAN-218 is closed; the decomposition block anchors (`StartView.svelte:815-870`, `:1150-1172`) shifted.

> **Landing note 2026-12-04:** PLAN-214 (#715 `bbbe0b4f`) landed: line shifts `client.ts` +10 after `:553`, `MockRuntimeEngine.java` +1 after about `:1580` and about +3 after `:9044`, `PlanChanges.svelte` about +19 after `:400`, `running-work.json` +2 after `:3608`; `fix-relay`'s `change` is now 16/340/27/2 (a cut list of 12 plus 4). `MockRuntimeEngine.java:5055` is about `:5056` (lines 90, 175, 176); `client.ts:2001-2005,3460-3572` is `:2011-2015,3470-3582` (lines 26, 159).

> **Re-grounding 2026-12-06 (cleanup, read-only, at `main` `89d3df45`; NOT an emit).** Verdicts stamped (claims 0 to 12 corroborated; D0 is moot, settled as proposal 2 on 2026-11-30). **Not ready: waits for PLAN-204's merge** (3 shared files: `EpicDecompositionView.svelte`, its test, `decomposition.spec.js`; semantic dependency on the project from `getEpicResource`; PLAN-204 is stale). `StartView.svelte` and its test overlap PLAN-137 in different blocks: merge after PLAN-137 or merge `main`. Facts that bind over the body:
>
> - Strike D0's stop-and-report text. Make the `decomposition.keep` and `start.decomposition.keep` property files OBSERVED (listed only as a hypothesis). Add to the surface: `doc/design/shared/starting-work-texts.adoc:309` and `pm-web-app/src/lib/i18n/catalogue.test.ts` (BOTH `RETIRED_ACT_KEYS` `:28-42` and the web-key list `:335`; `start.decomposition.keep` must leave `:335` too).
> - **D2 needs a label for the read-back `<dt>`**: `DecompositionReviewView.svelte:127` uses `start.decomposition.keep`, the before-row `:120` uses `start.decomposition.edit`; retiring the key leaves `:127` unlabelled, so a new key (en+de plus its Texts row) or reuse of `start.decomposition.edit` must be decided at emit.
> - Anchors: `StartView.svelte` instruct `:877-906`, read-back set `:898-900`, `DecompositionReviewView` call `:1213-1229`, `onKeep` `:1217`, `onChat` `:1231`; `StartView.test.ts:753`; `client.ts :2017` and `:3492-3601`; mock `MockRuntimeEngine.java:660-662`, `:5077`; `starting-work.adoc:206,:211`; `EpicDecompositionView.svelte:22` still `selectedProjectId || 'pm-mcp-clients'`. The 218 and 219 overlaps are closed (#709, #735).

> **Re-grounding 2026-12-07** (cleanup, read-only, at `main` `616e64c6`; NOT an emit; binds over the body and the earlier notes where they differ; the claim verdicts are stamped `by ui-improvements/cleanup`). The dependency PLAN-204 has landed (#692); `EpicDecompositionView` resolves its project through `getEpicResource` (`:88`). Every body anchor moved: `EpicDecompositionView.svelte` Keep `:403-410` is `:431-438`, `firstChangedPlan` `:276-291` is `:302-317` (the first-plan fallback `:316`), `:431` is `:457`; `StartView.svelte` `:1156` is `:1253` (call `:1249-1267`), the instruct block `:877-906` is `:917-946`, the read-back `:935-940`; `StartView.test.ts` `:424` and `:753` are `:750`; `EpicDecompositionView.test.ts` `:344` and `:406` are `:474` and `:536`; `DecompositionReviewView.test.ts:119`. PLAN-137 (#744) reshaped `StartView` and its tests: `DecompositionReviewView`'s `onChat` now opens the entry chat (`StartView.svelte:1267`). D0 is settled as proposal 2, so the Keep key definitions are certain, not hypothetical, and join the surface below. The read-back `<dt>` label (`DecompositionReviewView.svelte:127`, `start.decomposition.keep`) still has no decided key.

## Objective

- **Keep does nothing (L3-2):**
- The Epic view's Keep button has no handler (`pm-web-app/src/lib/views/EpicDecompositionView.svelte:403-410`).
- The Start wizard passes `onKeep={() => {}}` (`pm-web-app/src/lib/views/StartView.svelte:1156`) to the button of `DecompositionReviewView.svelte:203-210`.
- PLAN-187's own rule says "no client act without a wire act".
- **What the engine and the contract say about Keep (read in grounding):**
- The engine's state catalogue offers `keep`, `edit` and `drop` per plan in `decomposition.review`. `keep` and `drop` lead to `decomposition.check` (pm-mcp-core `doc/specification/state-catalogue/17-epic-decomposition-and-review.adoc:41-42`, and `:32` for the check's entries).
- The model-work specification says the operator "keeps, edits …, drops, or adds plans" (`model-work/08-epic-coordination.adoc:189`). The draft records `edited_by_operator` and the dropped plan ids, and a redraft is refused with `operator_edited` / `operator_dropped` (`:194`).
- The client contract has no `keep` or `drop` route. The web client reads `GET …/decomposition` and posts `/check`, `/instruct` (`action: 'edit' | 'add' | 'rewrite'`, `client.ts:2001-2005`) and `/commit` (`client.ts:3460-3572`). The mock serves the same three posts (`MockRuntimeEngine.java:646-648`).
- The terminal's `k` returns to the cut without a call (`pm-operator/.../EpicDecompositionDialogue.java:286-301`).
- The design offers _Keep_ and _Edit_ on a plan (`doc/design/shared/starting-work.adoc:207`).
- **A removal is not read back (L3-1):**
- The Epic view's `firstChangedPlan` walks only the new cut (`EpicDecompositionView.svelte:276-291`). A plan missing from it is never found, and the function falls back to the first plan (`:290`). `readBackRows` (`:241-264`) then shows no row, and the title reads `—` (`:431`).
- The Start wizard sets a read-back only when the instruction's plan is in the answer (`StartView.svelte:822-853`, `:842-847`). `DecompositionReviewView` types `after` as never null (`:15-19`).
- The design: "removing a plan is an instruction to the decomposition, read back before agreement" (`starting-work.adoc:207`). A removed plan does not come back on a redraft (`:212`).
- **Stale text and vacuous tests (L3-3 and the test findings):**
- The terminal design still lists `operator.start.decomposition.drop` "drop" / "verwirf" (`doc/design/terminal-client/21-texts-starting.adoc:204-206`).
- Four English `'dropped'` assertions check a card whose fixture plan is titled `relay-dropped`: `DecompositionReviewView.test.ts:119`, `EpicDecompositionView.test.ts:344,406`, `StartView.test.ts:424`. The ledger counted three; there are four at `0dad9a66`.
- The e2e test rewrites a GET answer to `status: 'dropped'` (`pm-web-e2e/tests/decomposition.spec.js:80-92`, asserted at `:103-107`). The mock never sends that status, although the contract defines it (`pm-api/src/main/java/de/planmarshall/api/decomposition/StagedPlanRecord.java:63`).

## Deliverables

0. **Settle which act Keep is (D0)**
 - What:
 - At the plan's start, re-read these sources:
   - the engine (`17-epic-decomposition-and-review.adoc:32,41-42`, `08-epic-coordination.adoc:189,194` in pm-mcp-core);
   - the daemon's route list for the epic's `…/decomposition` (plan-marshall-documentation `doc/specification/runtime-model/01-processes-and-transport.adoc:426`, and `plan-marshall/plan-marshall-mcp` where it states the routes);
   - `pm-api`'s decomposition classes.
 - Name the wire act Keep posts.
 - **If no client route carries the engine's `keep`:** stop and report before deliverable 1. Report the lines read and two proposals:
   1. Keep posts `…/decomposition/check`, the state the engine's `keep` leads to.
   2. Keep leaves both web views, as Drop did in #561, with the design line `starting-work.adoc:207` changed in the same pull request. The terminal's `k` stays its return to the cut.
 - **If a `keep` route exists in the daemon but not in `pm-api`:** that is a contract change. Stop and report.
 - The stop holds deliverable 1 only. Deliverables 2 and 3 go ahead.
 - Persona: plan-marshall:persona-implementer
 - Skills: pm-dev-frontend:javascript
 - Done when: the landing report names the act Keep posts with the engine and route lines read, or states the stop with the operator's answer quoted (evidence order: `none`).
1. **Keep acts on both views (L3-2), as D0 settled**
 - What:
 - **If D0 names a route:**
   - The Epic view's Keep (`EpicDecompositionView.svelte:403-410`) and the wizard's `onKeep` (`StartView.svelte:1156`) post it for the plan, busy while it is in flight.
   - The answer replaces the cut, as the read-back's accept does (`EpicDecompositionView.svelte:197-212`).
   - A failure shows through the existing `errorMessage` / `decompositionError`.
 - **If the operator chose proposal 2:**
   - Keep leaves both views.
   - `decomposition.keep` and `start.decomposition.keep` join `RETIRED_ACT_KEYS` (`pm-web-app/src/lib/i18n/catalogue.test.ts:40-41`) and leave the catalogue in en and de.
   - `starting-work.adoc:207` and its Texts rows say so.
 - Persona: plan-marshall:persona-implementer
 - Skills: pm-dev-frontend:javascript, pm-dev-frontend:jest-testing
 - Done when:
 - Route branch, `EpicDecompositionView.test.ts` and `StartView.test.ts`: a click on Keep of `relay-cursor-order` posts the act D0 named with the epic and the project, and the view shows the findings of its answer. It fails on a revert (evidence order: `test-first`).
 - Removal branch, both test files: neither view renders `plan-keep-*`, and the retired-key guard lists both keys. It fails on a revert (evidence order: `test-first`).
2. **A removal is read back before agreement (L3-1)**
 - What:
 - **One function, used by both views:** it names the plan an instruction changed by walking both cuts.
   - A plan of the old cut missing from the new one is a removal.
   - A plan of the new cut missing from the old one is an addition.
   - Otherwise it is the first plan whose objective, surface or dependencies changed.
   - With no change it names no plan: the fallback to the first plan (`EpicDecompositionView.svelte:290`) goes.
 - **The Epic view:** the read-back title names the removed plan (`:431`), and the rows show its old values against none.
 - **The Start wizard:**
   - A null-plan instruction (`add`, `rewrite`) sets the read-back for the plan it removed or added (`StartView.svelte:842-847`).
   - `DecompositionReviewView` accepts `after: null` (`:15-19`) and shows the removed plan's old line alone (`:118-133`).
 - **The switch from one epic to another (PLAN-204 L3-1, folded by handle-open 2026-12-07):** the epic effect (`EpicDecompositionView.svelte:58-66`) resets `cut`, `committed`, `readBack`, `errorMessage` and the resolved project when `epicId` changes, and closes an open instruct dialog, so `submitInstruct` (`:201-221`) never posts the old epic's project with the new epic's id.
 - No new catalogue key unless the outline shows one is needed. A needed key comes in en and de, with its design Texts row in the same pull request.
 - Persona: plan-marshall:persona-implementer
 - Skills: pm-dev-frontend:javascript, pm-dev-frontend:jest-testing
 - Done when:
 - `EpicDecompositionView.test.ts`: after a switch from epic A to epic B before B's resource read lands, the previous cut, banner and error are not shown and an instruct sent in that window carries B's project or is refused; it fails on a revert (evidence order: `test-first`).
 - `EpicDecompositionView.test.ts`: a draft-again instruction whose answer lacks `relay-auth-v2` shows a read-back titled with `relay-auth-v2`, with its old objective and no new one, never the first plan's. An answer equal to the cut shows no plan's rows. It fails on a revert (evidence order: `test-first`).
 - `StartView.test.ts`: a null-plan `rewrite` whose answer lacks a plan shows the read-back of that plan before Agree. It fails on a revert (evidence order: `test-first`).
 - Browser check (Playwright MCP), scenario `running-work`:
   - At `/epics/relay-hardening/decomposition`, Keep acts as D0 settled, and an Edit's read-back shows old against new.
   - The Start wizard of an epic reaches its decomposition (scenario `projects-and-start`) and shows the same.
   - The mock cannot remove a plan: a null plan rewrites the first open plan (`MockRuntimeEngine.java:5055`). So the removal stays with the unit tests, as stated in the PR.
   - Check in `de` and `en`, dark and light, at 1440 × 900 and 390 × 844 (evidence order: `mutation-after`).
3. **The stale drop key and the tests that cannot fail**
 - What:
 - The row `operator.start.decomposition.drop` leaves `doc/design/terminal-client/21-texts-starting.adoc:204-206`. No code defines `operator.start.*` keys, and the terminal offers no drop key.
 - **The four `'dropped'` assertions** (`DecompositionReviewView.test.ts:119`, `EpicDecompositionView.test.ts:344,406`, `StartView.test.ts:424`):
   - Each asserts the plan's status element: `plan-status-<id>` in the review view (`DecompositionReviewView.svelte:179-184`), and the `StatusLabel` of the check in the Epic view (`EpicDecompositionView.svelte:122-125,380`).
   - The fixture plan gets a title without the word.
 - **"Read once per epic" is counted (PLAN-204 L2-2, folded by handle-open 2026-12-07):** the test "reuses the epic's project on an event-driven reload" (`EpicDecompositionView.test.ts:187-202`) keeps its spy on `getEpicResource` and asserts it was called once across the first load and the event-driven reload, so a load that re-read the resource every time fails it (evidence order: `mutation-after`).
 - **The e2e rewrite to `status: 'dropped'`** (`decomposition.spec.js:80-92`) goes.
   - If a scenario can serve a wire-dropped plan (`StagedPlanRecord.STATUS_DROPPED`) in a decomposition that no other suite counts, the e2e reads it from there.
   - Otherwise the e2e keeps only its "no Drop act" checks (`:101-102`), and the dropped mark stays with the unit tests. The PR states which.
 - Persona: plan-marshall:persona-implementer
 - Skills: pm-dev-frontend:jest-testing
 - Done when:
 - Each of the four assertions fails when the dropped label is removed from its view, the failing run cited (evidence order: `mutation-after`).
 - `git grep -n "operator.start.decomposition.drop"` at the head finds no line outside `.plan/` (evidence order: `none`).
 - `decomposition.spec.js` holds no `page.route` that rewrites a decomposition (evidence order: `none`).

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
- `PM_MOCK_WEB_PORT=22150 PM_WEB_PORT=22151 ./mvnw -pl pm-web-e2e verify -Pe2e -am`;
- the full `./mvnw verify`;
- `./mvnw verify -Ppre-commit`, with every rewrite reviewed and committed.
- Run that command yourself, as written. The build server's `quality-gate` canonical runs plain `./mvnw verify` without `-Ppre-commit` (Open Defect PLAN-198 L3-1), so a green `quality-gate` job is not this gate; name the job or log of the `-Ppre-commit` run in the landing report.
- **Ports of this plan:** mock web port `22150`, app port `22151` (`AGENTS.md` § Ports). An assigned port in use is a blocker. Never stop or reuse a process this worktree did not start.
- **Browser check** of the rendered output with the Playwright MCP server of `opencode.json`, following `AGENTS.md` § Browser checks:
1. Start the mock (`./pm-mock-runtime/start.sh --scenario <scenario> --web-port 22150`; not a bare `exec:java`), then the app (`PM_MOCK_WEB_PORT=22150 ./pm-web-app/start.sh -p 22151`).
2. Pair afresh each session (`POST http://127.0.0.1:22150/mock/pairing`, then `<app>/pair#code=<CODE>`).
3. Take snapshots before and after, plus one screenshot per target, named `{plan}-{target}-{before|after}`, under `.plan/temp/playwright-mcp/`.
4. Stop the app and the mock afterwards.

Without the MCP server, the browser Done-when is NOT met: a blocker, never replaced by a unit test.
- **No new dependency or plugin, and no `pm-api` contract change.** A route D0 finds missing is reported, never added. The mock is not changed except for a scenario row of deliverable 3. Web standards of `CLAUDE.md`: no timer wait in a test; text only through text-treating sinks; no `{@html}`. Pre-1.0: no compatibility shim.
- **Tests never read documentation** (ADR 002): no test reads a `.adoc` file.
- **A test is fed with what the engine sends:** no `page.route` rewrite that invents a wire value.
- **Formatting:** every file this plan touches passes its module's `prettier --check`. `DecompositionReviewView.svelte` does not pass it today; this is the PLAN-53 L3-11 part on this surface.
- **Keep the change minimal:**
- Change the files of the Expected Surface only.
- `pm-api`, `MockRuntimeEngine.java`, `pm-operator` and the decomposition code of PLAN-204 stay untouched (the epic's own project, `EpicDecompositionView.svelte:22` before PLAN-204).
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

- OBSERVED: the Epic view's Keep button has no handler — read at `pm-web-app/src/lib/views/EpicDecompositionView.svelte:403-410`
  - verdict: corroborated | checked_at: 616e64c6 | by: ui-improvements/cleanup | rescoped: n/a | evidence: EpicDecompositionView.svelte:431-438 Keep has no onclick; Edit :439-446 has one (anchors +28 by PLAN-204)
- OBSERVED: the Start wizard passes a no-op Keep — read at `pm-web-app/src/lib/views/StartView.svelte:1156`, `DecompositionReviewView.svelte:203-210`
  - verdict: corroborated | checked_at: 616e64c6 | by: ui-improvements/cleanup | rescoped: n/a | evidence: StartView.svelte:1253 onKeep no-op; DecompositionReviewView.svelte:21,206-210
- OBSERVED: the engine offers `keep`, `edit`, `drop` per plan, with `keep` leading to `decomposition.check` — read at pm-mcp-core `3315b8a7` `doc/specification/state-catalogue/17-epic-decomposition-and-review.adoc:32,41-42`, `model-work/08-epic-coordination.adoc:189,194`
  - verdict: corroborated | checked_at: 616e64c6 | by: ui-improvements/cleanup | rescoped: n/a | evidence: pm-mcp-core 17-epic-decomposition-and-review.adoc:32,41,42; 08-epic-coordination.adoc:189 (local ref 3e377e87)
- OBSERVED: the client contract and the mock carry no `keep` or `drop` route — read at `pm-web-app/src/lib/api/client.ts:2001-2005,3460-3572`, `pm-mock-runtime/.../MockRuntimeEngine.java:646-648`
  - verdict: corroborated | checked_at: 616e64c6 | by: ui-improvements/cleanup | rescoped: n/a | evidence: client.ts:3497,3503,3545,3601 no keep or drop route; MockRuntimeEngine.java:660-662
- OBSERVED: the terminal's Keep returns to the cut without a call — read at `pm-operator/src/main/java/de/planmarshall/operator/EpicDecompositionDialogue.java:286-301`
  - verdict: corroborated | checked_at: 616e64c6 | by: ui-improvements/cleanup | rescoped: n/a | evidence: EpicDecompositionDialogue.java:301 KEEP and BACK to cut; PlanAct :73
- OBSERVED: the Epic view's read-back walks only the new cut and falls back to the first plan — read at `EpicDecompositionView.svelte:241-264,276-291,431`
  - verdict: corroborated | checked_at: 616e64c6 | by: ui-improvements/cleanup | rescoped: n/a | evidence: EpicDecompositionView.svelte:267-269,302-317,457 first-plan fallback at :316
- OBSERVED: the wizard sets no read-back for a plan missing from the answer, and the review view's `after` is never null — read at `StartView.svelte:822-853`, `DecompositionReviewView.svelte:15-19,114-133`
  - verdict: corroborated | checked_at: 616e64c6 | by: ui-improvements/cleanup | rescoped: n/a | evidence: StartView.svelte:935-940 read-back only if after; DecompositionReviewView.svelte:15-19,127-133
- OBSERVED: the design asks for a read-back of a removal and for Keep and Edit — read at `doc/design/shared/starting-work.adoc:207,212`
  - verdict: corroborated | checked_at: 616e64c6 | by: ui-improvements/cleanup | rescoped: n/a | evidence: doc/design/shared/starting-work.adoc:206,211 (spec says :207/:212)
- OBSERVED: the stale terminal key — read at `doc/design/terminal-client/21-texts-starting.adoc:204-206`
  - verdict: corroborated | checked_at: 616e64c6 | by: ui-improvements/cleanup | rescoped: n/a | evidence: 21-texts-starting.adoc:204 operator.start.decomposition.drop row; :200 keep stays
- OBSERVED: four `'dropped'` text assertions on `relay-dropped` cards — read at `DecompositionReviewView.test.ts:95-96,119`, `EpicDecompositionView.test.ts:261-262,344,386-387,406`, `StartView.test.ts:404-408,424`
  - verdict: corroborated | checked_at: 616e64c6 | by: ui-improvements/cleanup | rescoped: n/a | evidence: toHaveTextContent dropped at DecompositionReviewView.test.ts:119, EpicDecompositionView.test.ts:474,536, StartView.test.ts:750
- OBSERVED: the e2e rewrites the GET to a wire `dropped` — read at `pm-web-e2e/tests/decomposition.spec.js:80-107`; the contract defines it at `pm-api/src/main/java/de/planmarshall/api/decomposition/StagedPlanRecord.java:63`
  - verdict: corroborated | checked_at: 616e64c6 | by: ui-improvements/cleanup | rescoped: n/a | evidence: decomposition.spec.js:76-107 page.route rewrite to dropped; StagedPlanRecord.java:63
- OBSERVED: the mock rewrites the first open plan on a null plan id — read at `MockRuntimeEngine.java:5055`
  - verdict: corroborated | checked_at: 616e64c6 | by: ui-improvements/cleanup | rescoped: n/a | evidence: MockRuntimeEngine.java:5077,5168 targetId from instruct.planId or firstOpenPlanId
- HYPOTHESIS: no route of the daemon carries the engine's `keep` — confirm/refute in D0; a refutation that needs a `pm-api` change stops the plan before deliverable 1
  - verdict: unverifiable | checked_at: 616e64c6 | by: ui-improvements/cleanup | rescoped: n/a | evidence: client and mock halves read, no keep route; daemon half unreadable; settled by Amendment 2026-11-30 (D0 proposal 2)
- HYPOTHESIS: a scenario can serve a wire-dropped staged plan without changing another suite's counts — confirm/refute at outline (verify-at-outline); if refuted, the e2e keeps only its "no Drop act" checks
  - verdict: unverifiable | checked_at: 616e64c6 | by: ui-improvements/cleanup | rescoped: n/a | evidence: needs a scenario edit and the other suites' counts
- HYPOTHESIS: the `projects-and-start` epic start reaches the decomposition step in the browser (`StartView.test.ts:363`) — confirm at the browser check; if not, the wizard's Keep is shown by its unit test only, as stated in the PR
  - verdict: unverifiable | checked_at: 616e64c6 | by: ui-improvements/cleanup | rescoped: n/a | evidence: needs a browser run

## Expected Surface

- OBSERVED: `pm-web-app/src/lib/views/EpicDecompositionView.svelte` — present at `0dad9a66`
- OBSERVED: `pm-web-app/src/lib/views/EpicDecompositionView.test.ts` — present at `0dad9a66`
- OBSERVED: `pm-web-app/src/lib/views/StartView.svelte` — present at `0dad9a66`
- OBSERVED: `pm-web-app/src/lib/views/StartView.test.ts` — present at `0dad9a66`
- OBSERVED: `pm-web-app/src/lib/views/DecompositionReviewView.svelte` — present at `0dad9a66`
- OBSERVED: `pm-web-app/src/lib/views/DecompositionReviewView.test.ts` — present at `0dad9a66`
- OBSERVED: `pm-web-e2e/tests/decomposition.spec.js` — present at `0dad9a66`
- OBSERVED: `doc/design/terminal-client/21-texts-starting.adoc` — present at `0dad9a66`
- HYPOTHESIS: a shared read-back module beside the views (new, with its test), or the function kept in one view and imported — settled at outline
- HYPOTHESIS: `pm-mock-runtime/src/main/resources/scenarios/running-work.json` — present at `0dad9a66`, touched only for the dropped row of deliverable 3
- HYPOTHESIS: `pm-web-app/src/lib/i18n/catalogue.test.ts`, `pm-api/src/main/resources/messages/{start,decomposition}.{en,de}.properties` and `doc/design/shared/starting-work.adoc` — touched only on D0's proposal 2
- OBSERVED: `pm-api/src/main/resources/messages/decomposition.en.properties` — present at `616e64c6` (cleanup 2026-12-07)
- OBSERVED: `pm-api/src/main/resources/messages/decomposition.de.properties` — present at `616e64c6` (cleanup 2026-12-07)
- OBSERVED: `pm-api/src/main/resources/messages/start.en.properties` — present at `616e64c6` (cleanup 2026-12-07)
- OBSERVED: `pm-api/src/main/resources/messages/start.de.properties` — present at `616e64c6` (cleanup 2026-12-07)
- OBSERVED: `pm-web-app/src/lib/i18n/catalogue.test.ts` — present at `616e64c6` (cleanup 2026-12-07)
- OBSERVED: `doc/design/shared/starting-work-texts.adoc` — present at `616e64c6` (cleanup 2026-12-07)


## Dependencies and Sequencing

- Depends on: PLAN-204
- Dependency notes (moved out of the declaration by the cleanup of 2026-12-05, which holds plan ids only so that `corpus dependencies` can read it; the text is unchanged): PLAN-204 (staged). **It runs strictly after PLAN-204 lands** (the operator's decision). They share `EpicDecompositionView.svelte`, `EpicDecompositionView.test.ts` and `decomposition.spec.js` (3 code files). PLAN-204 drops `?project=` from `decomposition.spec.js:8,95` and resolves the epic's project at `EpicDecompositionView.svelte:22`. The run re-grounds every line after that landing.
- **D0 can stop deliverable 1.** The orchestrator may put D0's question to the operator before the emit, so that the run does not stop there.
- **Overlaps** (code files; none reaches 5):
- PLAN-218 (staged with this run): 2, `StartView.svelte` and `StartView.test.ts`, in different blocks (decomposition against sources).
- PLAN-219 (staged with this run): 1 if its check lands in `StartView.svelte`.
- PLAN-137 (parked) names `EpicDecompositionView.svelte`.
- PLAN-179 (running, #644): 0.

## Amendment 2026-11-30 (the operator's answers to the open questions)

On the operator's answers of 2026-11-30 (epic.md, Decisions 2026-11-30 "OPEN QUESTIONS 1 TO 10 ANSWERED"). **This section binds over the body where they differ.**
- **D0 is settled: proposal 2** (question 6). Keep leaves both web views, as Drop did in #561. Deliverable 1 takes its removal branch; `starting-work.adoc:207` and its Texts rows change in the same PR; `decomposition.keep` and `start.decomposition.keep` join `RETIRED_ACT_KEYS`. The terminal's `k` stays its return to the cut. D0 does not stop; its landing line quotes this answer.

## Hand-Off Command

Lane: `runbook` (run with opencode).

```text
/plan-marshall-runbook-lane plan=.plan/orchestrator/ui-improvements/plans/PLAN-215-web-decomposition-keep-and-read-back.md
```

## Write-Boundary

The session touches only its own repository source and tests. It creates NO file under `.plan/orchestrator/` other than its own `inbox/{sender}-{seq}` message; the orchestrator owns every other ledger write.
