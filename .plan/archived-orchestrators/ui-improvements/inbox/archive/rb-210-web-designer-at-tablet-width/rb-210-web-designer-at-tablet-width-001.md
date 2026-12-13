envelope_version=1
sender_type=plan
sender_id=rb-210-web-designer-at-tablet-width
epic=ui-improvements
kind=landing
created=2026-12-04T03:40:31Z

```landing-facts
schema=landing-facts/1
plan_id=rb-210-web-designer-at-tablet-width
epic=ui-improvements
pr=#711
merge_state=merged
cleanup_owed=false
deliverables_total=4
deliverables_done=4
total_tokens=unknown
harness=opencode
model=deepseek-v4.1-flash/high
effort=high
plugin_version=unknown
executor_version=0.1.2235
steps=setup:done,implement:done,build-gate:done,self-review:clear,pr:done,reviews:done,merge:done
unresolved_review_threads=0
review_body_findings_total=0
review_body_findings_handled=0
sonar_open_new_issues=0
step.sonar-roundtrip.open_issue_rules=none
```

guard: none on this harness (unenforced)

# PLAN-210 — The Designer at Tablet Width

Merged as #711, merge commit `760ad480388c4cd6b6156466bd816562a2a25770`, from
`feature/210-web-designer-at-tablet-width` (head `d47370ae`, a merge of `origin/main`).

## 1. Deliverables

**D1 — the workspace switches on its own width (UA-076, UA-087 designer part, UA-089 designer part, DQ-13)**

- *`ProcessDesigner.test.ts` with `stylesheetOf`/`blockOf`: the host sets `container-type: inline-size` with a name; the workspace's column rules stand in `@container` blocks; no `@media (max-width: 900px)` and no `639px`; `.designer` no longer sets `height: 100vh`* — **met**, order `test-first`. Test: `ProcessDesigner.test.ts` › *ProcessDesigner workspace: the panes switch on its own width (PLAN-210 D1)* (6 tests). Failing run `bbd4e4ad`, output identifier `maven-2026-12-03-215550.log` → `Tests 6 failed | 3971 passed`, archived as `.plan/temp/210-d1-red-run.log`; passes at `dc9adfa4`.
- *The phone mode is read from `matchMedia('(max-width: 767px)')` (the stub records the query)* — **met**, order `test-first`. Test: *reads the phone mode from the frame edge at 767 px*; same failing run (`6 failed`), passes at `dc9adfa4`.
- The height clause (`fails on a revert` is not named for it) is carried by D4's browser check and the `contain: size` mutation below. Commits: `dc9adfa4`, `5f340f86`, `9a2c9ca7` (review fix).

**D2 — a stage's result in words (UA-022, stages part)**

- *`WorkflowValidationResults.test.ts` (new): for passed, failed and not-run, each stage's accessible text names its result; fails on a revert* — **met**, order `test-first`. Test *names each stage result in words, never by its colour alone*. Failing run `c7145d40`, `maven-2026-12-03-220627.log` → `Tests 1 failed | 3977 passed`, `Unable to find an accessible element with the role "img" and name "passed"`, archived as `.plan/temp/210-d2-red-run.log`; passes at `091f09d1`.

**D3 — names that tell the controls apart, the current item, the dialog's group (UA-028, UA-032, UA-036 designer parts)**

- *`BlockPalette.test.ts`: two Insert buttons have different names, each with its block; the selected block's button is `aria-pressed="true"`, the others not; fails on a revert* — **met**, order `test-first`. Tests (3): *names each Insert with its block, so two rows are told apart*, *names the selected block's Insert with the block too*, *marks the selected block as pressed and the others as not*. Failing run `4b96743f`, `maven-2026-12-03-230334.log` → `Tests 5 failed | 3978 passed`, archived as `.plan/temp/210-d3-red-run.log`; passes at `3410b8eb`.
- *`ProcessDesigner.test.ts`: two units' Remove… buttons have different names; the open unit carries `aria-current`; the place dialog's radio group is found by `getByRole('group', { name: <the question> })`* — **met**, same order and runs; tests *names each removal with its unit, and marks the open unit as the current one* and *names the radio group of the place dialog with its question*. Commits: `3410b8eb`, `a177438f` (German label-in-name fix).

**D4 — the browser check, at every width the audit did not walk**

- *Editor at least 320 px at 1000, 1024 and 1279, rail expanded and collapsed* — **met**, order `mutation-after`: 568 / 400 px (1000), 592 / 424 (1024), 501 / 333 (1279).
- *Three panes stand at 1440* — **met**: `320px 694px 360px` (collapsed) / `320px 526px 360px` (expanded).
- *The page does not scroll vertically at 1000 × 900* — **met**: `documentElement.scrollHeight` 900 = `innerHeight` at every 900-high window.
- *The 767/768 edge switches the read-only mode* — **met**: 768 × 1024 editable with *Place…*; 767 × 1024 `readOnly=true` with the phone note.
- *It covers de and en, dark and light, with the snapshots and screenshots named below* — **met**: eight `210-{en,de}-{light,dark}-{1000,1440}-after.png`, the per-target `before`/`after` PNGs, `210-validation-after.yml` (img "passed", img "failed", "not run") and `210-blocks-after.yml` (button "Insert state", …).
- Mutation evidence (`.plan/temp/210-d4-mutation.log`): the three-pane threshold at `1px` gives 39 px (1000 collapsed) / 222 px (1000 expanded) / 63 / 246 px (1024) / 38 px (767) — the audit's failure; dropping `contain: size` makes the page scroll 2151 px. Screenshots of both mutated states: `210-<target>-before.png`, `210-1000-no-containment-before.png`.

Per-head test runs (module-tests, canonical `package`): the full reactor run at `5f340f86` (5718 tests, `maven-2026-12-03-234536.log`), the scoped `pm-web-app` run at `9a2c9ca7` (3983 tests, `maven-2026-12-04-020722.log`), and at the merge head `d47370ae` the `verify` runs below.

## 2. Personas and skills

- Persona for every deliverable: `plan-marshall:persona-implementer` (declared in the spec).
- D1 skills: `pm-dev-frontend:css`, `pm-dev-frontend:jest-testing`, `pm-documents:ref-asciidoc`.
- D2 and D3 skills: `pm-dev-frontend:javascript`, `pm-dev-frontend:jest-testing`.
- D4 skills: `pm-dev-frontend:javascript`.
- skills added: svelte-core-bestpractices, modern-web-guidance, reason: operator standing rule 2026-11-29 (the Svelte-Best-Practices and Modern-Web-Guidance constraints).
- Modern-web-guidance guides applied: `size-aware-styling` — define the named container first, then switch the panes with `@container` and keep the stacked layout as the default; `accessibility` — disambiguate identical controls by their accessible name, keep the visible words inside it, and use a visually hidden `legend`; `icons` — an icon that stands without a visible label carries the name (`role="img"`, `aria-label`), a decorative one stays `aria-hidden`.

## 3. Hypotheses

- `20rem` for the text pane with the current pane widths gives a usable editor at 1000 px — **confirmed in the browser**: editor 568 px (rail collapsed) / 400 px (rail expanded) at 1000, 592 / 424 at 1024, 501 / 333 at 1279.
- `Button` passes `aria-label` through to its `<button>` — **confirmed**, `pm-web-app/src/lib/components/Button.svelte:68` spreads `{...$$restProps}` onto the element.

## 4. Findings

Self-review round 1 (`persona-code-reviewer`):

- F1 German *Insert* name broke WCAG 2.5.3 Label in Name ("Füge state ein" does not contain "Füge ein") — **fixed** `a177438f`, now `Füge ein: {block}`; verified in the browser (`Füge ein: state` / visible "Füge ein").
- F2 no red-run log inside `.plan/temp/` for D1–D3 — **fixed**: the three Maven logs copied to `.plan/temp/210-d{1,2,3}-red-run.log` and cited in the PR body.
- F3 `contain: size` had no mutation — **fixed**: second mutation in `210-d4-mutation.log` (page scrolls 2151 px without it).
- F4 the editor dips below 320 px for host widths 1002–1034 (the grid column stays ≥ 20 rem) — **kept**: the rule is the 20 rem text *pane*; named as residue below.
- F5 trailing blank line in `BlockPalette.test.ts` — **fixed** `a177438f`.
- F6 the units pane's row overflows its 320 px column (horizontal scrollbar) — **pre-existing**, outside this diff; named as residue.

CodeRabbit, on `a177438f`:

- *Scale the thresholds with the pane widths* (Minor, Functional Correctness) — **fixed** `9a2c9ca7` (red test `d630f65f`): `calc(40rem + 1px)` / `calc(62.5rem + 2px)`; thread replied and resolved. Its re-review on `d47370ae` reported no actionable comments.

## 5. Reviewers

- **coderabbit** (required, quota-limited, `review_complete_after_handling`) — reviewed `a177438f` (1 Minor finding, fixed) and again `d47370ae` ("No actionable comments", marker `sourceCommitId`/`coveredCommitId` = `d47370ae`, `kind=reviewed`). No re-trigger needed after the merge; the thread was replied to and resolved.
- **sourcery** (optional, quota-limited) — **refused** on its own review budget ("used your own review budget of 250,000 diff characters for the last 7 days", next allowed in ~10 h); optional, so no gate impact and no wait.

## 6. Operator questions

None asked. The only free-text operator message is the invocation that started the lane (`plan=.plan/orchestrator/ui-improvements/plans/PLAN-210-web-designer-at-tablet-width.md`).

## 7. Rule check

- Guard: none on this harness (unenforced); `.plan/temp/guard.log` has no line for this run.
- The run's own deviations, counted by the run and not only from a log: shell file operations were issued that the Shell rule routes through the file tools — `ls` (directory listings), `grep` (four Maven log searches), `tail`/`sed` (two log excerpts), `find` (one empty listing), and `cp` (the three red-run logs into `.plan/temp/`). Two of them went through pipes (`ls … | sed`, `grep … | tail`). The sub-agent used `ls -la` and `tail -c | od -c` twice and declared it. No repository file was touched through a shell.
- Spec read: `resolve` read the ledger worktree copy (`spec_source: ledger_worktree`); no `spec_differ` marker, so the main checkout's copy was in step.
- `executor-skew`: `match` at the session start (executor `0.1.2235`, lane `0.1.2235`).
- `.plan/` writes: `.plan/temp/` only (progress, landing, mutation log, red-run logs, Playwright artifacts), the `ci` body slots the `prepare-*` verbs returned, and the one inbox message.

## 8. Build server

- Setup preflight: `ready` (project enrolled, daemon answering).
- Mechanisms: every build submitted and ran routed (`daemon_longpoll`) — full `package`, `verify -Ppre-commit` ×3, `verify` ×3, `verify -Pe2e -pl pm-web-e2e -am` ×3. No `in_process` fallback, no launch fault.
- One bound expiry: the first scoped `module-tests` run hit the daemon's learned bound at 338 s (`maven-2026-12-03-221731.log`, killed mid-suite); retried with `--timeout 900`. The retry then failed on artefact residue from the kill (`target/symlink-*`, `EEXIST` in `vocabularyLint.test.ts`, `maven-2026-12-03-223712.log`) and the next run was green. No `killed` job needed an operator decision.
- Green gates at the merge head `d47370ae`: `verify -Ppre-commit` and `verify` (green, 5718 Java tests each, `maven-2026-12-04-024501.log`, `maven-2026-12-04-025558.log`), `verify -Pe2e -pl pm-web-e2e -am` (303 Playwright tests, `maven-2026-12-04-030426.log`); CI green; Sonar quality gate passed with 0 new issues and 0 hotspots.
- `runtime_stamp_reason`: none carried; `plugin_version` resolved as `unknown`.

## 9. Residue

- For host widths 1002–1034 px the text *column* is ≥ 20 rem but the editor is 288–320 px (the line-number gutter takes 32 px). The rule as written names the text pane; the named Done-when widths all pass. A later plan may raise the threshold to `calc(65rem + 2px)` if the editor, not the pane, is to carry the minimum.
- The units pane's row overflows its 20 rem column with a horizontal scrollbar (pre-existing, unchanged by this plan; visible in `210-1440-expanded-after.png`).
- Sourcery's review is outstanding only because of its quota; CodeRabbit holds the required review and reported no actionable comments on the merge head.
