envelope_version=1
sender_type=plan
sender_id=rb-223-web-onboarding-chat-dialog
epic=ui-improvements
kind=landing
created=2026-12-02T07:33:55Z

```landing-facts
schema=landing-facts/1
plan_id=rb-223-web-onboarding-chat-dialog
epic=ui-improvements
pr=#673
merge_state=merged
cleanup_owed=false
deliverables_total=3
deliverables_done=3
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

# PLAN-223 landing — the setup chat opens in Dialog (UA-002, UA-021 input)

Merged as merge commit `f3f83a8dc5c546c19e3518792e620ab5288808c2` (PR #673). Final head before the merge: `85a5ea10` (a merge of `origin/main`).

## 1. Deliverables

Every Done-when is met as written. `order` is the block's evidence order. The failing runs were taken at the base head `c25cd485` with the tests already present (tests commit `32f39195`, fix commit `77f5fe0e`).

| Done-when | Test | order | failing run | commit |
|---|---|---|---|---|
| D1a focus in; role/aria-modal/name | `opens the chat in the Dialog, taking the focus in and naming itself from its title` | test-first | `c25cd485`, `maven-2026-12-01-103905.log` | `77f5fe0e` |
| D1b Tab/Shift-Tab wrap, never the opener | `keeps Tab inside the chat, wrapping from its last control to its first` | test-first | `c25cd485`, `maven-2026-12-01-103905.log` | `77f5fe0e` |
| D1c Escape closes + focus returns; Close the same | `closes the chat on Escape and returns the focus to the opener`; `closes the chat from Close and returns the focus to the opener` (the Close test is the mouse-click/Safari path, red on a revert) | test-first | `c25cd485`, `maven-2026-12-01-103905.log` (Escape half) | `77f5fe0e`, `f072d763` |
| D1d backdrop click leaves it open | `keeps the chat open on a click on the backdrop` | test-first | `c25cd485`, `maven-2026-12-01-103905.log` | `77f5fe0e`, `f072d763` |
| D1e allowlist drops the view; scan fails on `z-index: 100` | `no longer allowlists the onboarding view for a numeric z-index`; `ensures no numeric z-index exists outside the allowlist` | test-first | `c25cd485`, `maven-2026-12-01-103905.log`; the scan fails when the drawer returns: `maven-2026-12-01-112739.log` (`snippet: "...z-index: 100..."`) | `77f5fe0e` |
| D1f turns + untrusted mark still found | existing `shows the setup chat turns and marks an untrusted one` (unchanged) | none | n/a | unchanged test |
| D2 labelled field, no placeholder, Send calls `chat` | `labels the chat field and sends the typed question` | test-first | `c25cd485`, `maven-2026-12-01-103905.log` | `77f5fe0e` |
| D3a keyboard case fails with the drawer restored | `keeps the focus and the keyboard inside the chat dialog` | mutation-after | drawer restored, `maven-2026-12-01-112629.log` (`the focus did not move into the dialog`); head `maven-2026-12-01-154206.log` ✓ | `f0235168` |
| D3b layout passes in 8 combinations, 16 screenshots | `fits the viewport in both widths, languages and themes, and writes the screenshots` | mutation-after | drawer restored with the base catalogue, `maven-2026-12-01-152628.log` (`the field has no locale label`); head `maven-2026-12-01-154206.log` ✓ | `f0235168` |

The sixteen screenshots `223-chat-dialog-{1440|390}-{en|de}-{light|dark}-{before|after}.png` exist under `.plan/temp/playwright-mcp/` (preserved there before the worktree removal). The eight `before` shots were taken with the view **and both catalogue files** reverted (no missing-key fallback).

Per-head test runs (pushed heads): `5d8317b8` — full `verify` green (job `1062129c75fc4ac1a3cd6e4f487ba78a`), `-Ppre-commit` green (`96f266d6da78457db6a302b3d90523ed`), full `-Pe2e` green 484 passed (`maven-2026-12-01-154206.log`); `b9e85787` — full `verify` green (`574c060c652c42e6ac947cb96dca1593`), `-Ppre-commit` green (`129b2a1c034c4e3daaa3a7db0f818e77`); `85a5ea10` — full `verify` green (`maven-2026-12-02-052513.log`, 5658 tests), `-Ppre-commit` green (`d532aa80a21b44c18d83d5f510ad01b6`), `-Pe2e` 483 passed with the two new cases green (`maven-2026-12-02-060339.log`).

## 2. Personas and skills

- D1: `plan-marshall:persona-implementer`; skills `pm-dev-frontend:javascript`, `pm-dev-frontend:css`, `pm-dev-frontend:jest-testing`, `pm-documents:ref-asciidoc`.
- D2: `plan-marshall:persona-implementer`; skills `pm-dev-frontend:javascript`, `pm-dev-frontend:jest-testing`.
- D3: `plan-marshall:persona-implementer`; skills `pm-dev-frontend:javascript`.
- Self-review: `plan-marshall:persona-code-reviewer` as a standard, applied adversarially across three rounds.
- `skills added: svelte-core-bestpractices, modern-web-guidance, reason: operator standing rule 2026-11-29`. Guides applied: `dialog` (native-modal guidance deferred to the later `web-dialog-native` plan; the repo's `Dialog` is used untouched per the spec) and `forms` (a visible `<label for>` is the name, never a placeholder). Modern-web-guidance `search`/`retrieve` ran with `DISABLE_TELEMETRY=1`.

## 3. Hypotheses

- "the chat is hand-built with no focus handling and a backdrop close" — confirmed, `ProjectOnboardingView.svelte:937-1001`, CSS `:1341-1426`, `z-index:100` at `:1347`.
- "the field is a bare input named only by a placeholder" — confirmed, `:979-985`; `TextField.svelte:31`.
- "`TextField` binds its value" — confirmed, `TextField.svelte:70` (`value = $bindable('')`).
- "the vocabulary lint asks for the baseline to shrink" — refuted; the shrink is demanded by the ratchet `vocabularyLint.test.ts:95-105`, and the baseline moved `input: 2 → 1`.
- "`plan-marshall`'s row offers _Continue the setup_ in `projects-and-start`" — confirmed, `projects-and-start.json:63-76`, `byState.ts:478-483`.
- "the mock serves no project setup with a project id" — confirmed; the e2e answers `**/api/v1/projects/plan-marshall/onboarding` with `page.route`.

## 4. Findings

- Self-review round 1: 7 findings. Fixed: Close-test independence + Safari path, the backdrop locator (`dialog.parentElement`), the stale `110` in `components.adoc`, before-screenshots against the true base catalogue, the home literal in the e2e fixture. F1 (a scoped log that was not green because of unrelated `/dev/components` timeouts) corrected in this record. F6 (the turns area no longer scrolls internally) refuted as a preference: the spec keeps `Dialog` untouched, the e2e proves fit, nothing load-bearing depends on the pin.
- Self-review round 2: 2 low items. Fixed: the stale project-explorer clause in `components.adoc`; the after-shots predated the fixture change and were regenerated at the head. Round 3: `open_findings: 0`.
- CI: two pm-api `EntryRecordsTest.runtimeEntryResourceRefusesAMalformedLegacyPort` seed-dependent failures (seeds `-7307878515141808826`, `-8719960794940319007`) — a base-branch generated-data flake, not this change; a workflow rerun went green. The merge-group run `46831194979` succeeded.
- PR comments: CodeRabbit rate-limited at first, then reviewed (see §5); Sourcery refused on its own budget (optional). No actionable review finding was filed.

## 5. Reviewers

- `coderabbit` (required, quota-limited, `review_complete_after_handling`): first trigger `16:55Z` refused on quota; re-triggered after the 90-minute floor at `18:56Z`, reviewed `5d8317b8` with 0 findings; after the merges it published a `kind=unchanged_files_carry_forward` marker, which the gate does not accept, so its own escalated `@coderabbitai full review` was posted twice (on `b9e85787` and `85a5ea10`) and produced a qualifying `kind=reviewed` marker; final `review-gate --required-reviewer coderabbit` = `merge_allowed: true`, 0 unresolved threads, 0 body findings. Heads reviewed: `5d8317b8` and `85a5ea10`.
- `sourcery` (optional): refused twice on its 250k diff-char weekly budget; not gating.

## 6. Operator questions

none asked. No free-text operator messages were exchanged.

## 7. Rule check

- Shell file operations the run issued beyond the file tools: `cp` of the sixteen screenshots into the main checkout's `.plan/temp/playwright-mcp/` before the worktree was removed (a binary-artifact copy with no file-tool equivalent), and `lsof`/`ps`/`kill` for the leftover vite dev server on `22231` that this worktree's own timed-out e2e run had started (AGENTS.md § Ports permits stopping a process this worktree started; no foreign process was touched).
- Temp-only edits, restored before commit: the mutation runs reverted `ProjectOnboardingView.svelte` (via a `git apply -R` patch) and the two catalogue files, then restored them; `test.only` was added for the diagnostic e2e runs and removed before the commits. The worktree was clean at every commit and at removal.
- Surface error: resolve's literal `inbox read --plan-id 223-web-onboarding-chat-dialog` is refused as `invalid_target_plan` (digit-leading id). The mailbox was read through the sender address `rb-223-web-onboarding-chat-dialog`; it reports `mailbox_state: no_mailbox`, `delivery_state: never_delivered`, `count: 0`. No delivered item existed, so no disposition was owed.
- `sonar-facts --rules none` at a confirmed zero was refused as `confirmed_zero_with_rules`; the flag was omitted and the verb renders `open_issue_rules=none` itself.
- Build gate deviations recorded: the routed `verify` hit the daemon's 1217s bound once (killed mid `pm-web-app`), then passed with the bound raised; three later merge-head runs failed on the base-branch `/dev/components` 20s timeout flake or a pm-operator TUI flake under contention, and passed on retry. The daemon was unreachable for one run (degraded to in-process, `reason=unreachable`) and the run passed.
- Server restart: the lane text was re-read and re-bound; `executor-skew` = `match` (0.1.2210 = 0.1.2210).
- Guard: `none` on this harness (unenforced); no guard-log line exists for the run.
- Spec read: `spec_source: ledger_worktree`; no `spec_differ` marker. `executor-skew` verdict: `match`.
- No build, commit or push was skipped for budget; no `git stash`, `git restore`, `git checkout -- <path>`, `git rebase` or forced push was used.

## 8. Build server

- Setup preflight: `ready`.
- Mechanisms: mostly `daemon_longpoll`; one full `verify` degraded to `in_process` (`reason=unreachable`, daemon down) and the `-Pe2e` runs used `in_process` deliberately so the plan's ports (`PM_MOCK_WEB_PORT=22230`, `PM_WEB_PORT=22231`) reach the suite.
- Bound: one routed `verify` hit `timeout` at `timeout_used_seconds: 1217` (`timeout_source: explicit`); the split/raised-bound retry passed (`--timeout 5400`, and the final one ran in-process). No `killed` job. Two routed builds queued behind other plans' jobs for ~17–35 minutes each; the wait was the sanctioned `build_server wait`, never a backgrounded build.
- Runtime stamp: `plugin_version: unknown` (the seam returned no value).

## 9. Residue

- Base-branch flakes, not this change: the heavy `/dev/components` fixture tests time out at 20s under load (seen on `main`-derived runs); `onboarding.spec.js` "a fresh browser opens in German…" (main's PLAN-206 area, failed on the merged head under load); `pairing.spec.js` "hides the hero…" once; and the pm-api generated-data port test in CI. The PR's own CI and merge-group run are green.
- CodeRabbit publishes a `kind=unchanged_files_carry_forward` marker after a base merge, which `review-gate --required-reviewer` does not credit; the reviewer's escalated `full review` is the working path. Worth a tooling fix upstream.
- The resolve-emitted `inbox read` command is unusable for a digit-leading plan id (`invalid_target_plan`); the sender-address read is the working path.
