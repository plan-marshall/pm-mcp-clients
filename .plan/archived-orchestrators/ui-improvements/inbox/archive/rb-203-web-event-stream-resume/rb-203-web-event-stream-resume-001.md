envelope_version=1
sender_type=plan
sender_id=rb-203-web-event-stream-resume
epic=ui-improvements
kind=landing
created=2026-12-01T06:55:52Z

```landing-facts
schema=landing-facts/1
plan_id=rb-203-web-event-stream-resume
epic=ui-improvements
pr=#661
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
review_body_findings_total=1
review_body_findings_handled=1
sonar_open_new_issues=0
step.sonar-roundtrip.open_issue_rules=none
```

guard: none on this harness (unenforced)

PLAN-203 — the event stream resumes after a drop, opens once and keeps what it read

Merged as `04a1892b` (PR #661). The spec's `spec_source` was the ledger worktree, with no `spec_differ` marker;
`executor-skew` answered `match` (executor 0.1.2210, lane 0.1.2210).

Deliverables (each Done-when met as written; evidence order `test-first` unless stated)
--------------------------------------------------------------------------------------
D0a — one checked set of event names: the catalogue check, the carve-out check and the literal pin. Commit `9d307386`;
failing run `4662e36c` (`maven-2026-11-30-185358.log`, 3 failed).
D0b — the PLAN-49 residue, one test per item: moved `since` (judged by `departureIdentityOf`), a locally answered
decision, a locally withdrawn decision, a repeated later page, two rows differing only in `since` across pages, and
`resetAttention` on revoke. Commit `25b5673e` (tests), `25fb25e3` (fix), `7de63dea` and `bf8f703e` (review fixes);
failing run `25b5673e` (`maven-2026-11-30-201541.log`, 4 failed).
D0c — a run opened by its project keeps the project id in the address the layout writes. Commit `25fb25e3`.
D1 — `Last-Event-ID` per stream (in memory), a message without `data:` moving the id, an empty `id:` clearing it, the
reconnect/`reset` re-read, counts from a read with one coalesced burst and only the newest read writing. Commits
`d49e8df2` (tests), `25fb25e3` (implementation), `5e36947e` (review fixes). The e2e reconnect proof
`pm-web-e2e/tests/stream-resume.spec.js` is `mutation-after`: it first failed (`maven-2026-11-30-233033.log`) until
the cut was modelled as a refused request, then passed (`maven-2026-12-01-062353.log`, 482 passed). Browser matrix:
16 screenshots `.plan/temp/playwright-mcp/203-web-event-stream-resume-{1440x900,390x844}-{de,en}-{dark,light}-{before,after}.png`,
decisions badge 8→9, 9→10 … 15→16 with no reload; the list's own rows come from the mock's fixture list (claim 16
refuted), so that half is proven by the unit test.
D2 — Try again keeps a live stream (the indicator stays `connected`, including a second click), the frame split
handles every SSE line ending without cutting a CRLF pair, the listener is called once and outside the parse, and
`subscribeTaskActivity` runs on the shared reader with its retry, deadline, 401 and resume. Commits `25fb25e3`,
`5e36947e`, `01b500cb`.
D3 — guarded storage, "not paired" answers, `pair()` refusing an unkeepable pairing, the default storage resolved
inside the guard, the asked page surviving a change, the teardown-safe Cleanup timer. Commits `25fb25e3`, `5e36947e`.

Personas and skills
-------------------
`persona-implementer` for the implementation work; `pm-dev-frontend:javascript` and `pm-dev-frontend:jest-testing`
were named by every deliverable and loaded as standards. `skills added: svelte-core-bestpractices,
modern-web-guidance, reason: operator standing rule 2026-11-29` — both were loaded before the first `.svelte` and
client-side change. The guides applied: `js` (robust parsing: the hand-walked SSE frame split, and cancellation via
the abort signal the stream already owns) and `dark-mode-toggle` ("localStorage access can throw … try..catch" — the
guarded `browserStorage()` accessor). No guide overruled the repository; no dependency was added.

Hypotheses
----------
The Playwright MCP of `opencode.json` cannot cut `/api/v1/events` — confirmed as the spec's Re-Grounding states (the
pinned build has no `--caps=network`), so the reconnect is proven by the Playwright test above.
A broadcast decision appears in the attention list — refuted (the mock serves a fixture list), so the list half is
proven by the unit test; the decisions count is proven end to end.
"Some path needs `subscribeToEvents` to replace a live subscription" — confirmed for `pairBrowser()` after a
revocation; every other start replaces as before, and only `retryRuntime(true)` keeps one.

Findings
--------
Self-review round 1 (13 findings): the row identity had been loosened into the departure identity (major,
conditional) — fixed by separating `departureIdentityOf` and making the de-duplication multiset-aware; the
withdrawal mark, the asked page surviving a second supersession, and the mark's growth were fixed; two test
strengths, the Cleanup test parameterisation and the storage-read hoist were fixed. Declined with reasons: a
listener exception stays swallowed (the shared stream isolates its own listeners), the pairing-page "storage
unavailable" text is the plan's own follow-up, the duplicated catalogue helper, the design note on
`/projects/onboarding/{id}`, and clearing the cursor on `reset` (the runtime always frames a fresh id).
Round 2: the still-served branch consumed the local mark (a real hole) — fixed and capped at 64; a withdrawal test
added; the since-only guard moved through the de-duplicating path. Round 3: the cross-page guard now fails when
`identityOf` is reverted (log `maven-2026-12-01-014645.log`, 1 failed / 3 810 passed) and two comments corrected.
CodeRabbit's three reviews posted eleven findings; all are handled: the local-answer mark is taken before the
request and removed only on a failure (`5e36947e`), the frame split recognises every line ending (`5e36947e`), an
empty `id:` clears the cursor (`5e36947e`), both counts keep only the newest read (`5e36947e`), the Cleanup timer
records teardown and clears the timer it replaces (`5e36947e`), `resetAttention` invalidates a pending read
(`5e36947e`), the e2e resume cannot be satisfied by a replay (`ffc1dccc`), and Try again keeps the indicator on Live
(`01b500cb`). One finding is answered with a reason instead of a change: the literal event-name pin stays, because
the repository's own `refreshEvents.test.ts` states that a pin is what makes a removed member fail — deriving it
from the routing sets would compare the code with itself.

Reviewers
---------
coderabbit (required, quota-limited, review-complete-after-handling) — reviewed `38301f54`, then re-reviewed
`4816e574` and `63d96ead` on its own; the risk-coverage marker names `63d96ead`. Refused once on quota at
02:29:01Z ("next included review available in 31 minutes"); the window was not shortened and the review arrived
when the allowance reset. sourcery (optional) — refused on quota (own budget exhausted, next in two days); optional,
so it gated nothing.

Operator questions
------------------
1. "The build server is saturated: my job has been queued for 56 minutes with 2 in-flight and 4 queued jobs against
   a 2-slot cap, and the queue is not draining. How should this run proceed?" — options: keep waiting on the queue
   (selected), allow in-process builds for this run, stop the run as blocked. No rule was bent.

Rule check
----------
Every script, build and CI action ran through the executor, the build map and `ci`; no `gh`/`glab`, no bare Maven,
no `sleep`, no temporary-directory script, no repository file outside the worktree. Three shell file-read slips
occurred in this run: one `grep` of a build log, one `grep` of `runtime.ts`, and one `cp` of the PR body between two
`ci` body slots — all read-only or harness-body operations, recorded here as deviations from the file-tool rule.
The worktree was edited once while an e2e build was running (between `7de63dea` and `bf8f703e`); that run's
theme-readability failures are not attributable and the head was rerun cleanly. `guard: none` on this harness
(unenforced) — nothing was refused by a guard, and no "all kept" claim is made. `spec_source: ledger_worktree`, no
`spec_differ`. `executor-skew: match`.

Build server
------------
Setup preflight `ready`. Every build ran routed (`daemon_longpoll`); one bound expiry at 1208 s on the first e2e
attempt (the suite needs about 25 minutes; rerun with `--timeout 3000`), and one e2e run found the default ports
because the environment variables did not reach the daemon (rerun with `-Dpm.mock.webPort`/`-Dpm.web.port`). No
launch fault, no fallback, no killed job.

Residue
-------
- A "storage unavailable" state on the pairing page stays a design question (the plan's own follow-up): the shell
  initialises and lands on the pairing page, but a browser that blocks site data is told its code is invalid.
- The chat part of UA-047 remains with N10; the find list and the `SystemView` copy timer are untouched.
- Review fixes `098d0cb1` and `7de63dea` bundled their tests with the fix rather than as a red-then-fix pair; the
  implementation commits themselves are test-first.
