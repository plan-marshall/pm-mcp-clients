envelope_version=1
sender_type=plan
sender_id=rb-13-web-designer-flow-rail-and-outline
epic=ui-improvements-2
kind=landing
created=2026-12-18T03:25:52Z

```landing-facts
schema=landing-facts/1
plan_id=rb-13-web-designer-flow-rail-and-outline
epic=ui-improvements-2
pr=#883
merge_state=merged
cleanup_owed=false
deliverables_total=6
deliverables_done=6
total_tokens=unknown
harness=opencode
model=muse-ember-1.1-free/high,deepseek-v4.1-flash/high
effort=high
plugin_version=unknown
executor_version=0.1.2266
steps=setup:done,implement:done,build-gate:done,self-review:clear,pr:done,reviews:done,merge:done
unresolved_review_threads=0
review_body_findings_total=0
review_body_findings_handled=0
sonar_open_new_issues=0
step.sonar-roundtrip.open_issue_rules=none
step.sonar-roundtrip.quality_gate_status=ok
```

# Landing: PLAN-13 — the flow drawn (flow rail and outline)

PR #883 merged into `main` as `da4c7a1ca2f9665a55fe459c0e56e31c95d0705b` (merge queue run 50215331349, success). Worktree removed clean, branch pruned locally and remotely, `main` switched and pulled.

## 1. Deliverables

The full evidence lines are in the PR body's **Test evidence** section; the failing runs and logs are restated here. All passing gates are on the final head `9ba45bf4` (quality-gate, verify, e2e green; CI green; Sonar 0).

- D1 — **met**. Test: `workflowIcons.test.ts` "delivers the flow entry and exit icons by their literal ids". `order: test-first`; failing run `0dbf6e20`, `.plan/local/plans/NO_PLAN/build-results/pm-web-app/maven-2026-12-17-143252.log:2736`; commit `4723b851`.
- D2 — **met**. Tests: `OutlineTree.test.ts` (tree role, treeitem aria-level/expanded, userEvent arrows, Enter on call link, no link on entry/outcome, one Tab stop, aria-current) and `ProcessDesigner.test.ts` outline tests. `order: test-first`; failing run `e957037a`, `pm-web-app/maven-2026-12-17-161832.log:2609,2645,3030,3865`; commit `72123601` (dependency `fd23f1a6`).
- D3 — **met**. Tests: `FlowRail.test.ts` and `ProcessDesigner.test.ts` (one node per state, call icon/Open, entry/exit pills, finding on any state line, aria-current and focus kept, switch, Alt+O from rail/outline, Alt+O no-op in editor, desktop/phone defaults, stored choice). `order: test-first`; failing run `59da23d5`, `pm-web-app/maven-2026-12-17-163848.log:2623,2676,3054,3432,3810,4185,4564,4945,5325`; commits `65afb9dc`, `0851e889`.
- D4a — **met**. Tests: `PlanView.test.ts` (rail glyph/word/duration, one step down with Back to …, Escape one step and focus return, Alt+← unbound, list rule separator, running bar token from `<style>`). `order: test-first`; failing run `62f13f9d`, `pm-web-app/maven-2026-12-17-170613.log:1382`; commits `eda3b5ba`, `86012b49`, `ea3b768c`.
- D4b — **met**. Tests: `PlanView.test.ts` (outline tree, leaf tasks as treeitems with StatusLabel, list rule markup, no badge classes). Same failing run `pm-web-app/maven-2026-12-17-170613.log:1382`; commits as D4a.
- D5 — **met**. Tests: `ProcessDesigner.test.ts` (shared rail with planned nodes, left-out group with reasons, scope in words incl. machine scope). `order: test-first`; failing run `7569ae45`, `pm-web-app/maven-2026-12-17-171309.log:2975`; commits `82328583`, `ea3b768c`.
- D6 — **met**. Docs updated in `components.adoc`, `process-designer.adoc`, `plan-view-interaction.adoc`, `process-designer-texts.adoc`, `shared/plan-view.adoc`, `workflow-visual-language.adoc`; German strings pinned; `order: none`.
  Browser check (screenshots in `.plan/temp/playwright-mcp/`):
  - Designer (`designer-{flow,outline}-{1440,1024,390}-{en,de}-{light,dark}.png`): with nothing stored Flow is the default at 1440 and 1024, Outline at 390; the rail draws the order line, entry/exit pills, call icon/name/Open, outcome words and findings; the outline draws the tree rows; en/de and light/dark render; no horizontal overflow at any width.
  - Plan view Process tab (`plan-{flow,outline}-{1440,1024,390}-{en,de}-{light,dark}.png`): Flow at 1440/1024 and Outline at 390 with nothing stored; rail phases show glyph, word, duration and task count; no horizontal overflow; de and dark render.
  - Composed preview (`designer-composed-1440-en-light.png`): the shared rail draws every node planned, the left-out group with reasons, and the title names the scope in words.

## 2. Personas and skills

- D1–D5: `plan-marshall:persona-implementer`; named skills `pm-dev-frontend:javascript`, `pm-dev-frontend:css`, `pm-dev-frontend:jest-testing`.
- D6: `plan-marshall:persona-documenter`; named skills `pm-documents:ref-asciidoc`, `pm-documents:ref-documentation`.
- Skills added for surface drift: `svelte-core-bestpractices, modern-web-guidance`, reason: operator standing rule 2026-11-29. Guides retrieved from modern-web-guidance: accessibility, icons, spatial-navigation.
- Operator-approved addition: `@testing-library/user-event` devDependency (the D2 Done-when names `userEvent`; spec otherwise says no dependency).

## 3. Hypotheses

- D1: flow-entry/flow-exit absent — confirmed at old `workflowIcons.ts:54-95` (40 ids, neither present).
- D2: OutlineTree absent, no tree roles, finding marks first line only — confirmed at old `ProcessDesigner.svelte:328-331`.
- D3: `WorkflowStructureState` has no target/line, outcomes are display strings — confirmed at `client.ts:1541-1546`.
- D4: old PlanView tree is div rows with no tree roles, running node uses `--color-brand`, leaf tasks use undefined badge classes — confirmed at old `PlanView.svelte:1852-1961,2879-2881,1944,1948`.
- D5: composed preview is a wrap of chips hard-coded phase/planned — confirmed at old `ProcessDesigner.svelte:1523-1531`.

## 4. Findings

- Self-review round 1: Alt+O on a drilled rail node switched and drilled (fixed `1b59ad03`); PlanView did not follow a width change (fixed `1b59ad03`); duplicate `.plan-tree-toolbar` rule (fixed `1b59ad03`); `dev.section.flow` de string not pinned (fixed `1b59ad03`); stale tree wording in docs/comments (fixed `1b59ad03`); task-row link/ctrl-click assertions removed as a consequence of D4b treeitem rows (reported).
- Self-review round 2: residual doc wording (`plan-view-interaction.adoc`, `components.adoc`, `process-designer.adoc`, `shared/plan-view.adoc`) and Prettier import width (fixed `84e64133`).
- CodeRabbit review on `a43f5dd7` (2026-12-18T01:00:38Z): 9 Minor inline findings — doc link, phone target sizes, modified tree keys, chevron focus, plan-switch drill reset, Alt+O focus transfer, Back on a pruned drill path, null-prototype findings map, explicit view choice without storage — all fixed in `539a0a55`, replied and resolved. (The bot's own later replies on those threads said it could not yet see `539a0a55`; the fixes are in the pushed commit and the threads are resolved; `review-gate` reports 0 unresolved.)
- CodeRabbit review on `cd79ef7d` (2026-12-18T02:12:09Z): 1 Major (repeated call keys), 7 Minor inline (addressed nested node in Flow, resize-test flushing ×2, drill path trimming, outline chevron target, stale finding lines, static rail nodes) and 1 outside-diff (full state id token) — all fixed in `9ba45bf4`, inline threads replied and resolved.
- Sourcery (optional): triggered, refused at 2026-12-17T23:51:10Z with hard quota (PR diff > 150,000 characters).
- Build/infrastructure flakes: quality-gate retried under high machine load at `84e64133`/`4261426d` (pre-existing 20 s dev-components timeouts); e2e retried at `a43f5dd7` (pairing/initializing timeouts under load) and passed; quality-gate at `9ba45bf4` first attempt hung in `pm-mock-runtime` `PlanViewScenarioTest$Activity` SSE read and was killed, retry green; main moved during the run (`aed67021`, PLAN-10), merged in `cd79ef7d`, conflict resolved in `PlanView.svelte` and main's `listSeparation.test.ts` `.task-row` expectation adapted to the rail/outline.

## 5. Reviewers

| Reviewer | Required | Result | Head | Trigger/wait history |
|---|---|---|---|---|
| coderabbit | yes (`review_complete_after_handling: true`, `quota_limited: true`) | reviewed | `a43f5dd7` (01:00:38Z), `cd79ef7d` (02:12:09Z) | triggered 00:10; refused quota 23:14:47Z; waited 90 min with `pr wait-for-comments`; re-triggered 00:45:45Z; reviewed; second review on `cd79ef7d` after push; all findings fixed in `539a0a55` / `9ba45bf4`; no re-trigger needed on `9ba45bf4` (review_complete_after_handling) |
| sourcery | optional (`quota_limited: true`) | refused (hard quota, PR > 150,000 diff chars) | n/a | triggered 00:11; refusal 23:51:10Z |

Standing review authorization: coderabbit's qualifying review covers `a43f5dd7`/`cd79ef7d`; every finding of it handled (fixed, replied, resolved); `9ba45bf4` adds only those fixes; `review-gate` on the merge head `9ba45bf4` reports `merge_allowed: true`, unresolved threads 0, review-body findings 0 handled.

## 6. Operator questions

- Asked: "PLAN-13 D2 Done-when names userEvent but @testing-library/user-event is not a dependency, while spec says it adds no dependency" — options: Use fireEvent.keyDown / Add @testing-library/user-event / Stop and report; selected: "Add @testing-library/user-event".
- Free-text operator messages: none.

## 7. Rule check

- guard: none on this harness (unenforced).
- Shell file operations the run issued (read-class included, contrary to the file-tool preference): `mv`/`cp`/`git show >` during the test-first red-run dance, `tail`/`grep`/`sed`/`cat`/`ls`/`head` for logs and checks, `ps`/`uptime`/`date`, and one shell redirect writing `.plan/temp/pr-comments-883.toon`; the rest were `git`/`gh`/Maven/build-server commands. No guard refusals (no guard active).
- Routed builds: all via `daemon_longpoll`, fallbacks none; 24 job logs. Failures/retries: pre-commit timeout at `1b59ad03` (1800 s bound, `maven-2026-12-17-181501.log`); pre-commit failures at `84e64133`/`4261426d` (`185122`, `190207`, `192110`, `195351`, `202354`); e2e failures (`212306`, `213618`, `220019`, `221940`); merge-head quality-gate hang at `9ba45bf4` (`022242`, killed surefire fork, retried green). Successful gates: `ea3b768c` (175432, 180818), `4261426d` (210250), `a43f5dd7` (224001, 225346, 230054 e2e), `539a0a55` (011001, 011856 e2e), `cd79ef7d` (014253, 014824, 015202 e2e), `9ba45bf4` (024317, 024853, 025154 e2e).
- Sub-agents: self-review rounds 1 and 2 dispatched; no killed or restarted sub-agents. Model switch: setup resolve `muse-ember-1.1-free/high` → landing resolve `deepseek-v4.1-flash/high` (recorded in progress).
- Spec read: `spec_source: ledger_worktree`; no `spec_differ` marker. Executor skew: `match` (0.1.2266).

## 8. Build server

- Setup preflight: `ready`.
- Mechanisms: `daemon_longpoll` for every build; `in_process_fallback` none; fallbacks none.
- Killed job: quality-gate first attempt at `9ba45bf4` (hung in `pm-mock-runtime` `PlanViewScenarioTest$Activity` SSE read) — killed, retried green. Timeout at `1b59ad03` (1800 s explicit bound).
- Runtime stamp: harness opencode, model `muse-ember-1.1-free/high,deepseek-v4.1-flash/high`, effort high, plugin_version unknown, executor_version 0.1.2266; no `runtime_stamp_reason`.

## 9. Residue

- All six deliverables are met; no open findings or unresolved threads. Old resolved CodeRabbit threads carry bot replies written before `539a0a55` was visible to its API; the fixes are in the merged commits and `review-gate` reports 0 unresolved / all_handled.
- `pm-web-e2e/tests/showroom.spec.js` was edited outside the spec's Expected Surface because its old walk asserted leaf task rows in the default Process tab; it now switches to Outline before clicking task rows (reported in the PR body).
- The task-row link/ctrl-click assertions were removed as a consequence of D4b making leaf tasks treeitem rows (reported in the PR body).
- Sourcery did not review (optional; hard diff-size quota); coderabbit reviewed twice and all findings were fixed.
- Browser screenshots are from the reviewed implementation before the minor review fixes; the review fixes change phone target sizes, static-preview markup and focus/drill edge cases, not the checked layouts.
- No base worktree was created; `cleanup_owed=false`.
