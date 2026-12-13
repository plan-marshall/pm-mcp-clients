envelope_version=1
sender_type=plan
sender_id=rb-208-web-plan-tree-residue
epic=ui-improvements
kind=landing
created=2026-12-02T21:21:43Z

```landing-facts
schema=landing-facts/1
plan_id=rb-208-web-plan-tree-residue
epic=ui-improvements
pr=#671
merge_state=merged
cleanup_owed=false
deliverables_total=5
deliverables_done=5
total_tokens=unknown
harness=opencode
model=deepseek-v4.1-flash/high
effort=high
plugin_version=unknown
executor_version=0.1.2210
steps=setup:done,implement:done,build-gate:done,self-review:clear,pr:done,reviews:done,merge:done
unresolved_review_threads=0
review_body_findings_total=0
review_body_findings_handled=0
sonar_open_new_issues=0
step.sonar-roundtrip.open_issue_rules=none
step.sonar-roundtrip.quality_gate_status=ok
```

guard: none on this harness (unenforced)

PLAN-208, the plan tree's residue. Merged as `237edc93` on top of head `60cb8011`.

## Deliverables

All five met; every Done-when as written.

| # | Done-when | Order | Failing run | Commit |
|---|---|---|---|---|
| 1 | the feed survives a refresh; a plan switch with a failed read unsubscribes the old stream; the return picks the part the process is at | test-first | `a3cd3926` (`maven-2026-12-01-081847.log`: subscribe 2×, and "Received: execute") | `c931a126` |
| 2 | toggle names with `{name}`; task row is `href="/plans/fix-relay/tasks/TASK-003"`; plain vs ctrl click; the five CSS facts; narrative child-task link | test-first | `d97c1913` (`maven-2026-12-01-084314.log`, 10 failures) | `bd1662ca` |
| 3 | `node=execute/land` without `follow=on`; a fresh open drops the remembered node; `?tab=intent&node=execute` parses and returns; `UpLink` text without `title` | test-first, `follow` half mutation-after | `9fd76023` (`maven-2026-12-01-093218.log`); `follow`: reverted `delete address.follow` → "expected true to be false" (`maven-2026-12-01-143525.log`) | `b651ade3`, `b16752c7` |
| 4 | the kind word narrows to the id; the outline's kind is an icon and its name carries kind + state; OSC/DCS whole; jump name, reduced motion, the scrolled row, the `findRunningNode` fall-back | test-first | `cb340230` (`maven-2026-12-01-102136.log`) | `5ff3a01e` |
| 5 | the jump case fails without `scrollIntoView`; the row-name assertion fails on the raw title | mutation-after | no scroll → `toBeInViewport` at `plan-view.spec.js:95` (`maven-2026-12-01-112829.log`); raw title → `toHaveText` at `:71` (`maven-2026-12-01-110605.log`) | `f341a5a5` |
| 5 | the browser check | mutation-after | — | `f341a5a5` |

The browser check was run twice. The first pass was taken under forced colours and its hover shot showed the selection, so round 2 of self-review rejected it; the second pass (Playwright MCP, `forcedColors: none`, both apps freshly paired, the base from a detached `origin/main` worktree) produced: toggles 6×20 px named "Toggle node" before / 24×44 px named after the node after (390, en light and de dark, body `rgb(14,17,22)`); `#fff`-on-`#fff` hover before / `rgb(240,240,236)` on `rgb(255,255,255)` after (1440 light, pointer on a non-selected row); a refresh with 8 rows and scroll 300 unchanged; reduced motion with two equal `scrollTop` reads (765); a middle click into `/plans/fix-relay/tasks/TASK-003`; `?node=execute/execute.envelope` selected. Artifacts: `.plan/temp/playwright-mcp/208-web-plan-tree-residue-{toggle,task-row,hover}-{before,after}.png`, `-toggle-after-de-dark.png`, snapshots `-toggle-{before,after}.yml`.

Per-head local test runs: `pm-web-app` verify at `bd1662ca`, `b651ade3`, `5ff3a01e`, `c931a126`, `fe0a93d8`, `a9cbfd48`, `2156224f`, `7cef029a`; full `verify` 5658–5683 tests at `fe0a93d8`, `a9cbfd48`, `0c106f27`, `dcd88127`, `60cb8011`; `-Ppre-commit` at `a9cbfd48`, `0c106f27`, `dcd88127`, `1f4a3ab2`, `60cb8011`, and the final merged tree (5658 tests, `maven-2026-12-02-204630.log`); `-Pe2e` at `a9cbfd48`, `0c106f27`, `dcd88127`, `1f4a3ab2`, `7cef029a`, `60cb8011` and the merged tree (`maven-2026-12-02-211153.log`).

## Personas and skills

`persona-implementer` on every deliverable (the spec declares it on each), plus `persona-code-reviewer` for the three self-review rounds and for triaging every PR comment.

Declared skills per deliverable: D1 and D3 `pm-dev-frontend:javascript, pm-dev-frontend:jest-testing`; D2 `pm-dev-frontend:css` beside those; D4 also `pm-dev-frontend:javascript-security` and `pm-documents:ref-asciidoc`; D5 `pm-dev-frontend:javascript`.

`skills added: svelte-core-bestpractices, modern-web-guidance, reason: operator standing rule 2026-11-29`. Guides applied: `accessibility` (24×24 minimum via `min-block-size`/`min-inline-size`, 44 on touch), `form-factor-adaptation` (coarse-pointer target size), `motion` (`prefers-reduced-motion` for the jump's scroll), `single-line-overflow` (`white-space: nowrap` for the task id).

## Hypotheses

Every Claim Label the work leaned on was re-read at the branch base; none was refuted.

- `phaseNode` carries the address verbatim and `addressOfState`/`fieldsOfAddress`/`syncPath` rewrite it — confirmed, `runtime.ts:1933`, `:690`, `:2042`, `routes/+layout.svelte:275`; this is why the path is stored as the path and resolved in the view.
- The activity effect guards on `plan !== null` and every read reassigns `plan` — confirmed, `PlanView.svelte:835`, `:888`.
- The toggle is a bare button with `padding: 0` and a name naming no node — confirmed, `PlanView.svelte:1586-1602`, `:2631-2641`.
- `.node-item` clips and the task row wraps with `overflow-wrap: anywhere` — confirmed, `:2588-2593`, `:2718-2733`.
- The node hover resolves to `#ffffff` in light — confirmed, `tokens.css:87,134`.
- `openPlanView` keeps the remembered node for the same plan — confirmed, `runtime.ts:2287-2293`.
- The parser reads `node=` only with Process — confirmed, `routes.ts:597-601`.
- `UpLink` falls back to `#` and repeats its name as `title` — confirmed, `UpLink.svelte:16,36`.
- `getNodeDisplayName` strips any leading kind word — confirmed, `processNode.ts:44-72`.
- The jump scrolls smoothly regardless of motion — confirmed, `PlanView.svelte:1295`.
- Dropping `overflow: hidden` keeps the rounded corners clean — confirmed in the browser screenshots (`task-row-after.png`, `hover-after.png`).
- `selectPlanNode` can resolve the path from `currentProcessTree` — confirmed, `runtime.ts:165,250`; `PlanView` sets it at `:893`.

## Findings

Self-review round 1 (13 findings, 3 stale docs): F1 unfalsifiable `follow` assertion, F2 over-claiming `outputSafety` header, F3 two `href="#"` fallbacks, F4 `aria-label` on a generic span, F7 duplicate resolver, F9 collateral CSS, F12 dead `aria-current`, and the three false docs — fixed in `b16752c7`. F5 (corners) settled by the screenshots, F6 (bare-id fallback) self-healing through `syncStaleNode`, F8 (plain-click predicate ×3), F10 (type fix after the D5 test), F11 (plan-level refresh re-picks the default) and F13 (24 px toggle width) disclosed rather than changed. Round 2: the browser evidence was not good enough (forced colours, hover showing the selection, no German shot) and a blank line was missing — evidence redone at `a9cbfd48`, blank line restored. Round 3: nothing open.

CodeRabbit, four review passes: (1) the ESC-introduced OSC did not end at `0x9C`, the 8-bit introducers could rescan quadratically, and a failed activity read had no retry — fixed in `e5784aea`; (2) one removal could join a DCS into a new match, a BEL was treated as a DCS terminator, and the 8-bit DCS used different terminators — fixed in `8ffd4590`; (3) the final CSI filter judged the assembled text instead of the original — fixed in `2156224f`; every thread replied to with the commit and resolved. The title check stayed inconclusive (the title names the plan's own subject, "residue", which the spec uses).

Sonar: 2 issues on the first OSC/DCS regex (S8786, S5843) — fixed in `a213c160`; 1 (S3358) — `2c3a8ffa`; 6 on the scanner (S7758 ×4, S3776, S3358) — `7cef029a`. Final read at `60cb8011`: 0 open.

CI: green at `7cef029a`, `1f4a3ab2` (automated merge queue), and `60cb8011`; SonarCloud quality gate passed with 96% coverage on new code.

## Reviewers

- `coderabbit` (required): reviewed `a9cbfd48` (2 inline, 1 body), `dcd88127` (3 inline), `2c3a8ffa` (1 inline), and an incremental pass over later commits. All 7 findings fixed with a red test first, each thread replied to naming the commit and resolved. Standing authorization applied after the qualifying review: no re-trigger was posted for later heads, and `review-gate --required-reviewer coderabbit` answered `merge_allowed: true` with 0 unresolved threads and 0 undisposed body findings on the merge head.
- `sourcery` (optional): refused on its own review budget ("used your own review budget of 250,000 diff characters for the last 7 days"); not gating.

## Operator questions

1. "The e2e gate cannot go green on this branch for a reason outside PLAN-208 … how should I proceed?" — options: merge and record the inherited failure / merge after fixing that spec here / stop. Selected: **merge after fixing that spec here**. `pm-web-e2e/tests/onboarding.spec.js:168` had asserted an English heading on the screen that the step had just switched to German; the assertion now expects "Auf dieser Maschine nach Harnesses suchen?" (`1f4a3ab2`).
2. "GitHub is not creating workflow runs for the new heads …" — options: wait for Actions / merge with the admin path / stop. Selected: **wait for GitHub Actions to resume**. Runs resumed on their own; no override was used.

No free-text operator messages.

## Rule check

`guard: none on this harness (unenforced)`. Deviations and refusals, each disclosed:

- Pushes were batched rather than made after every deliverable: `c931a126`, `bd1662ca`, `b651ade3`, `5ff3a01e` and the review fixes accumulated locally and were pushed when the PR was opened. No rule required a push earlier; the lane's per-deliverable push step was not followed literally.
- `plan-view-interaction.adoc` got a second sentence corrected (`:135`, the remembered node's scope) beyond the spec's "one design edit" (`:66`): without it the design would have contradicted D3.
- `pm-web-app/src/styles/tokens.test.ts` allows the component-local `--toggle-size`, the mechanism the file already uses for four other local properties.
- `pm-web-e2e/tests/onboarding.spec.js` was edited outside the Expected Surface on the operator's explicit choice (question 1).
- `pm-web-e2e/tests/chrome.spec.js` was edited because the re-grounding said to update the jump-name assertion and to add its path.
- A review fix carrying a type error (`b651ade3`) was corrected four commits later (`fe0a93d8`), so the branch did not type-check in between.
- `pm-operator/.../OverviewChangesKeysTest.java` was reformatted by the `-Ppre-commit` profile after a merge; the rewrite was reviewed and committed (`60cb8011`).
- The spec was read from `spec_source: ledger_worktree`; no `spec_differ` marker was reported.
- `executor-skew` answered `match` (0.1.2210 both sides) at the start and after the server restart; the lane text was re-read at the restart.
- CLAUDE.md's rule for the local full check is "no `System.out` except where a CLI writes its own output"; nothing here writes output.
- The two forced-colours captures of the first browser pass were deleted rather than cited.
- The `dev/components` fixture test timed out locally at 20 s on five runs while the machine was saturated (3908/3909 passed each time); the same suite passed in CI at the same heads and locally when idle. It is not in this plan's surface.

## Build server

Setup `preflight: ready`, `executor_in_worktree: present`. Most builds were submitted (`mechanism: daemon_longpoll`); one routed `verify` hit the daemon's 1800 s bound (`timeout_used_seconds: 1800, timeout_source: explicit`) and the lane continued with in-process runs, which the e2e gate and every `-Ppre-commit` run used (`in_process_fallback`, directory-only serialization). No launch-fault retry was needed and no job was killed.

## Residue

- GitHub stopped creating workflow runs for this branch for roughly two hours (`pull-request runs` stayed at 40 across four pushes); it resumed on its own and the merge queue merged the PR automatically once CI went green at `60cb8011`. The queue then deleted the branch; a push after the merge re-created it and `git-workflow prune-local-and-remote-ref` removed the stray branch again.
- The build-result logs live in a directory shared by every worktree (`pm-web-app` and `pm-web-e2e` both write there), so a log listed by one session can belong to another; each build's `log_file` from its own payload was the one read.
- Debt left in place: the plain-click predicate now exists in three components; the `node=` bare form is still readable as a one-segment path (the pre-1.0 reading the spec allows).
