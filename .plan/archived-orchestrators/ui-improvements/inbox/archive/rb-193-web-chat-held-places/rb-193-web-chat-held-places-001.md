envelope_version=1
sender_type=plan
sender_id=rb-193-web-chat-held-places
epic=ui-improvements
kind=landing
created=2026-12-08T20:47:01Z

# Landing: rb-193-web-chat-held-places (PLAN-193)

```landing-facts
schema=landing-facts/1
plan_id=rb-193-web-chat-held-places
epic=ui-improvements
pr=n/a
merge_state=n/a
cleanup_owed=false
deliverables_total=4
deliverables_done=0
total_tokens=unknown
harness=opencode
model=deepseek-v4.1-flash/high
effort=high
plugin_version=unknown
executor_version=0.1.2266
steps=setup:blocked,implement:blocked,build-gate:not-run,self-review:not-run,pr:not-run,reviews:not-run,merge:not-run
unresolved_review_threads=unknown
review_body_findings_total=unknown
review_body_findings_handled=unknown
sonar_open_new_issues=unknown
step.sonar-roundtrip.open_issue_rules=unknown
```

## 1. Deliverables

- **D1 — The project setup's chat: not met.** Blocked before the code by the spec's own
  emit-scope gate ("Open for the D1 outline … If it does not, the outline stops and reports before
  the code", spec `:36`). Test: none written — `order: none`; no failing output, no commit; no PR
  body exists, so no Test evidence section.
- **D2 — The decomposition chat and the epic review chat: not started** (held by the emit scope;
  contract-blocked, no runtime address — `ChatRoutes.java:27-28`).
- **D3 — Ended work and the follow-up plan: not started** (held; contract open —
  `StartRegistry.openFollowUp` is a boolean, `chat/store.ts` refuses in archive mode).
- **D4 — `ChatPanel` and the old chat client are gone: not started** (held; after D1–D3).
- Per-head test runs (`module-tests` / `test-compile`): none — no head was pushed.

## 2. Personas and skills

- Personas applied: none. The run stopped inside the D1 gate, a read-only contract check, before
  any production-code, test or documentation step; no worktree and no build.
- D1's declared domain skills — `pm-dev-frontend:javascript`, `pm-dev-frontend:jest-testing` —
  declared by the spec, not loaded (no implementation started).
- The Standing Constraints' operator rule of 2026-11-29 would have added
  `svelte-core-bestpractices` and `modern-web-guidance` at the first `.svelte`/HTML/CSS change;
  neither was loaded, because no change was made.
- Surface drift: none (no module touched).

## 3. Hypotheses

- **Emit-scope gate (2026-12-07): "does the onboarding run carry the setup question's id
  (`ChatRoutes.workspaceDecision(projectId, questionId)`)?" — refuted.**
  - `pm-web-app/src/lib/api/client.ts:216-242` — `ProjectOnboardingState` carries
    `chat_available` (`:229`), `chat_disabled_reason` (`:230`) and `chat` (`:231`), and no
    question or decision id.
  - `pm-web-app/src/lib/views/ProjectOnboardingView.svelte:597-607` — `sendChat` posts through
    `applyStep('chat', { text })` (`:603`), a step of the run, not a chat subject.
  - `pm-mock-runtime/src/main/java/de/planmarshall/mock/runtime/MockRuntimeEngine.java:11527-11545`
    — `projectSetupState` publishes `project_id`, `state`, `total_steps`, `step`, `id`, `name`,
    `pilot`, `links`; no chat fields and no question id.
  - `pm-api/src/main/java/de/planmarshall/api/chat/ChatRoutes.java:22-29,45-67,116-132` — the chat
    subjects are a plan, an epic, an entry, a decision below plan/epic/entry/workspace/machine, and
    ended work; there is no subject for a project's setup run, and `workspaceDecision(projectId,
    questionId)` requires a question id.
  - `pm-mcp-core/doc/specification/state-catalogue/06-setup-epic-other.adoc:15` — a question the
    setup raises is a decision of the workspace scope (class `setup`); its id lives in the decision
    record, not in the run's state.
- **Claim Labels re-checked for D1** (read at HEAD `5545f4bb`): "the setup chat is a `Dialog`" —
  corroborated (`ProjectOnboardingView.svelte:956-1004`, `Dialog` `:958`); "`chatOffered`" —
  corroborated (`:113`); "the chat goes through `applyStep('chat')`" — corroborated (`:603`).
  The verify-first clause is procedural and states no testable claim.

## 4. Findings

- **Blocker (the gate finding):** the setup run carries no setup question's id, and `ChatRoutes`
  names no chat subject for a project setup run, so the setup step cannot show the question's
  decision chat in a `WizardPage` side column as D1's What requires. Disposition: reported; the
  operator selected "Stop and report (Recommended)".
- Self-review, CI and PR-comment findings: none — no PR, no worktree, no build.

## 5. Reviewers

| Reviewer | Required | Outcome | Head | Trigger and wait history |
|---|---|---|---|---|
| `coderabbit` | yes | not triggered | — | no PR |
| `sourcery` | no (optional) | not triggered | — | no PR |

Standing review authorization: not reached (no quota-limited re-trigger, no PR).

## 6. Operator questions

1. Text: "PLAN-193's only live deliverable (D1, the setup chat) is gated by its own emit-scope note:
   'does the onboarding run carry the setup question's id? If it does not, the outline stops and
   reports before the code.' Reading the code, the answer is no — … `ChatRoutes` has no chat subject
   for a project setup run — `workspaceDecision(projectId, questionId)` needs a question id … The
   setup's question is nevertheless listable today via `GET /api/v1/decisions?project=` … How should
   this run proceed?"
   Options: "Stop and report (Recommended)"; "Build D1 from the decisions list"; "Stop; have the epic
   re-ground D1".
   **Selected: "Stop and report (Recommended)".**
- Free-text operator messages: none.

## 7. Rule check

`guard: none on this harness (unenforced)` — the resolve result reported `guard: none`, and no
guard log line can exist for a harness with no guard.

The run's own actions (not a guard-log count):

- **Shell rule (not kept).** The run's file searches and directory listings went through the shell
  (`rg`, `ls`, one `sed` pager) instead of the Grep/Glob/Read tools — about 25 read-class shell
  calls, plus one broken `rg -rn` invocation (the `-r` was read as a replacement flag and garbled
  one output; it was re-run correctly). No shell write, redirect, heredoc, command chain or loop;
  nothing under a system temp directory.
- **Stay-inside-the-repository rule (not kept, by the letter).** The run read documentation outside
  this checkout: `pm-mcp-core/doc/specification/state-catalogue/06-setup-epic-other.adoc`,
  `15-project-onboarding.adoc`, `workflow-dsl/02-units-jobs-decisions.adoc`, the
  `plan-marshall-documentation` use case, and the installed skill standard
  `landing-payload-spec.md`. No credential file, config directory or environment dump was read. The
  engine-side setup-state contract the gate depends on lives only in `pm-mcp-core`, and `CLAUDE.md`
  directs reading the documentation repository before work.
- **Not done:** no worktree, no branch, no commit, no push, no build, no CI call, no Sonar read, no
  write under `.plan/orchestrator/`. The run's only writes are
  `.plan/temp/rb-193-web-chat-held-places/progress.md` and this landing file.
- **Spec read:** `spec_source: ledger_worktree`; `spec_differ` not reported — both copies were
  identical, re-checked at the ledger copy `:36`.
- **`executor-skew`: `match`** — executor 0.1.2266, lane 0.1.2266.
- Guard refusals: none (no guard installed).

## 8. Build server

- Setup preflight: not run — the worktree was never created because the run stopped at the D1 gate;
  `resolve` reported `build_server: ready` for the project root.
- Builds: none (0 `daemon_longpoll`, 0 `in_process_fallback`); fallbacks: none.
- `killed` jobs: none.
- `runtime_stamp_reason`: not reported by `resolve`.

## 9. Residue

- No worktree, branch, PR or merge: `merge_state=n/a`, `pr=n/a`, `cleanup_owed=false`.
- Mailbox: `mailbox_state: no_mailbox`, `never_delivered` — not an empty mailbox; there was no
  delivered item to dispose of.
- **Open for the epic:** D1's premise moved. The setup question is listable today from
  `GET /api/v1/decisions?project=` (`client.ts:3958-3969`), and its chat is addressable at the
  workspace decision route (`ChatRoutes.workspaceDecision`; `chat/routes.ts:62-68`; the existing
  `DecisionView` path, `DecisionView.svelte:1458-1471`). But a project's setup run has no chat
  subject of its own in `ChatRoutes`, and the run carries no question id. D1 therefore needs a
  re-grounding decision before another emit: (a) read the setup question from the decisions list, or
  (b) extend the contract — a question id on the run's state, or a chat subject for the setup run.
- Progress file: `.plan/temp/rb-193-web-chat-held-places/progress.md`.
