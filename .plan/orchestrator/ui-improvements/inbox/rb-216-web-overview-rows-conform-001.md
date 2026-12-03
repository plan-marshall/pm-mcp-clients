envelope_version=1
sender_type=plan
sender_id=rb-216-web-overview-rows-conform
epic=ui-improvements
kind=landing
created=2026-12-03T15:24:20Z

```landing-facts
schema=landing-facts/1
plan_id=rb-216-web-overview-rows-conform
epic=ui-improvements
pr=#695
merge_state=merged
cleanup_owed=false
deliverables_total=4
deliverables_done=2
total_tokens=unknown
harness=opencode
model=deepseek-v4.1-flash/high
effort=high
plugin_version=unknown
executor_version=0.1.2232
steps=setup:done,implement:done,build-gate:done,self-review:clear,pr:done,reviews:done,merge:done
unresolved_review_threads=0
review_body_findings_total=0
review_body_findings_handled=0
sonar_open_new_issues=0
step.sonar-roundtrip.open_issue_rules=none
```

guard: none on this harness (unenforced).

## Deliverables

### D1 — Every running-work row is a RowLink with its acts in a RowMenu
- **Unit `test-first` — met.** `OverviewView.test.ts` "gives every running row one link to its object and a subject-named row menu, with no acts panel"; failing at test commit `9e052092` (log `maven-2026-12-03-085601.log`, 18 failed), passed at `b471bcdb`.
- **Unit `test-first` — met.** "runs the act a row menu entry names"; same failing run, passed at `b471bcdb`.
- **E2E `test-first` — NOT EVIDENCED.** `overview.spec.js` "opens a plan row link in a new tab on a middle click, and its menu at the row by keyboard" is green at `142f839b` (295 passed), but no red e2e run against the old code was captured. The detached base worktree reported `executor_in_worktree: absent`; the red run was taken in a branch worktree for the unit suite only.
- D1 is therefore **not fully met**.
- Commit `b471bcdb` (with `229ed57d`, `01a1dd4f`, `7163a7cc`, `142f839b` review fixes).

### D2 — The project list is a list, a lost selection stays pinned, a background refresh keeps the rows
- **Unit `test-first` — met.** "never renders the project list as tabs, and names the selected link current"; failing `9e052092`, passed `b471bcdb`.
- **Unit `test-first` — met.** "keeps a selected project the refreshed list lacks as one pinned row labelled ended, and reads no other project"; failing `9e052092`, passed `b471bcdb`.
- **Unit `test-first` — met.** "keeps the rows and the focused row while a background detail read is pending"; failing `9e052092`, passed `b471bcdb`.
- D2 fully met.

### D3 — No plain text button, no acting link, no state pill
- **Unit `test-first` — met.** "draws no bare text button, no badge class and no href=\"#\" in the plan, epic, ended and alongside rows"; failing `9e052092`, passed `b471bcdb`.
- The epic's counts stay text (not a `CountBadge`): `components-tags.adoc` states the counts of an epic's plans are text, and the Done-when forbids the `badge` class.
- D3 fully met.

### D4 — The minors and the browser check
- **Unit `test-first` — met.** "keeps a plan under its epic when the query matches the plan's phase"; failing `9e052092`, passed `b471bcdb`.
- **Unit `test-first` — met.** "reads no active work for an empty project, once with no project, and only the error after a failed read"; failing `9e052092`, passed `b471bcdb`.
- **Unit `test-first` — met.** "shows the since column as the duration alone, without the phase token"; failing `9e052092`, passed `b471bcdb`.
- **Ended page — behaviour met, NOT EVIDENCED as `test-first`.** The unit test "writes the ended page into the history entry and restores it on a fresh mount of that entry" passes; the real Back path is covered by the e2e "returns to the ended page it left on Back" (green at `142f839b`), added with its fix (order `none`).
- **Browser check — `mutation-after` NOT EVIDENCED.** Playwright MCP on ports 22160/22161, scenario `running-work`, at `7163a7cc`: screenshots `.plan/temp/playwright-mcp/216-web-overview-rows-conform-{de-light-running-plan,en-light-running-plan,en-light-epic-menu,en-light-ended,en-dark-ended,en-dark-phone}-after.png`. Verified en/de and light/dark at 1440×900 and 390×844; the epic row menu opens by keyboard with resolved labels (no message templates); a broadcast `project.changed` keeps the same focused row and renders no skeleton; no horizontal overflow at 390. The check was not re-run against a reverted tree, and predates the last two commits (`142f839b`, the `803f1178` merge).
- D4 is therefore **not fully met**.

## Personas and skills
- Persona `plan-marshall:persona-implementer` applied for the production code; `plan-marshall:persona-module-tester` for the unit tests; `plan-marshall:persona-code-reviewer` for the self-review and PR triage.
- Declared domain skills loaded as standards: `pm-dev-frontend:javascript`, `pm-dev-frontend:css`, `pm-dev-frontend:jest-testing`.
- `skills added: svelte-core-bestpractices, modern-web-guidance, reason: operator standing rule 2026-11-29`. Modern Web Guidance guides consulted: `menu` (menu-button keyboard model) and `accessibility` (semantic rows, focus); the existing `ActMenu`/`RowLink` already implement the pattern, so the change reuses them rather than adding a new implementation.

## Hypotheses
- "The row's menu can run every act through `actsFor` and the client's act calls, opening the existing dialogues where an act needs one, without the side panel" — **confirmed**. `WorkControlPanel.runAct` (with `hideBar`) is the one runner; the plan page's `decision` act and the epic's parameterised-label acts are excluded because the runner cannot route them or their labels need values a summary does not carry (`OverviewView.svelte` `rowMenuItems`, `handledActIds`).
- "The history entry's state can hold the ended page across Back" — **confirmed**. `readEndedPage`/`writeEndedPage` in `navigation/history.ts`; the e2e Back-to-page-2 test is green.

## Findings
- CodeRabbit (229ed57d): act for one subject can run on another — fixed `01a1dd4f`; stale pin on selection change — fixed `01a1dd4f`; alongside hidden by the plan/epic empty guard — fixed `01a1dd4f`; row menus offer unavailable acts — fixed `01a1dd4f` (`runAct` gates on `actions.actions`).
- CodeRabbit (fc290090, incremental): late actions response overwrites the current row — fixed `142f839b` (load generation); ended-page completion writes to the wrong entry — fixed `7163a7cc` (entry-path guard); filter blank after the last item ends — fixed `142f839b` (filter stays while a query is set).
- Self-review round 1: raw ICU templates for epic acts — fixed by excluding parameterised-label acts from row menus (`7163a7cc`); unroutable `decision` act — fixed by `handledActIds` (`7163a7cc`); PR chip unreachable behind the stretched link — moved to the raised `acts` slot (`7163a7cc`); off-track rendered as a second needs pill — now a `StatusLabel` with its signal (`7163a7cc`); stale query/pin on address change and ended background refresh — fixed `7163a7cc`; headless hold button — hidden with `hideBar` (`7163a7cc`).

## Reviewers
- `coderabbit` (required, quota-limited, `review_complete_after_handling`): reviewed `229ed57d` (formal COMMENTED review; summary marker source=covered=`229ed57d`, kind=reviewed) and `fc290090` (incremental). All six findings handled; all threads replied to and resolved. The `review_complete_after_handling` exemption was applied to the later heads; no re-trigger was required.
- `sourcery` (optional): refused on its budget at first, then reviewed `7163a7cc` — "Approved".

## Operator questions
None asked.

## Rule check
- guard: `none` on this harness (unenforced); no guard log exists for this run.
- Spec read: `spec_source: ledger_worktree`; no `spec_differ` marker.
- `executor-skew`: `match` (0.1.2232 / 0.1.2232).
- Rule breaks by the run itself: repo files were read with shell `sed`, `grep`, `wc`, `head` and `tail` (design docs, properties, logs) instead of the file tools, and `lsof` was used for the port check. These are shell file-operation reads; no write was made outside the worktree, `.plan/temp/` and the one `ci` body slot.
- No `gh`/`glab` direct call; every CI action went through `ci`. No direct build wrapper; every build went through the `maven run` seam. No `git grep`, `git stash`, `git rebase` or forced push. No base-copy falsification was used (the detached base tree had no executor and was removed).
- Shell operations outside the shell rule: none beyond the reads above.

## Build server
- Setup preflight: `ready`.
- Builds, all `daemon_longpoll` (routed): pm-web-app module-tests (green), full `verify` (one bound expiry at 1165 s, re-run with `--timeout 2400`, green), `verify -Ppre-commit` (green, no rewrites), Playwright `-Pe2e` (294 and 295 passed), theme-readability (192 passed), pm-api+pm-web-app after the merge (green). No launch-fault retries; no `killed` job.
- `runtime_stamp_reason`: the landing-time `resolve` re-run failed `build_command_unresolvable` after `main` advanced, so the stamp is the setup-time one (`plugin_version: unknown`).

## Residue
- D1's e2e and D4's ended-page/browser evidence carry `not evidenced` for their required `test-first`/`mutation-after` orders, so `deliverables_done` is 2 of 4.
- The landing-time resolve failure (`build_command_unresolvable`) on the updated `main` is a framework/config issue to file, not a plan defect.
- `main` advanced twice during the run (ledger and message changes); each move was merged before enqueue. The queue merged the final head `ec2b07cc` as `8fdf5ca5`.
