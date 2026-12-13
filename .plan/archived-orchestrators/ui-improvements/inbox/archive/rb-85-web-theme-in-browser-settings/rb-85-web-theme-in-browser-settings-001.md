envelope_version=1
sender_type=plan
sender_id=rb-85-web-theme-in-browser-settings
epic=ui-improvements
kind=landing
created=2026-12-05T16:23:52Z

```landing-facts
schema=landing-facts/1
plan_id=rb-85-web-theme-in-browser-settings
epic=ui-improvements
pr=#729
merge_state=merged
cleanup_owed=false
deliverables_total=3
deliverables_done=1
total_tokens=unknown
harness=opencode
model=deepseek-v4.1-flash/high
effort=high
plugin_version=unknown
executor_version=0.1.2241
steps=setup:done,implement:done,build-gate:done,self-review:clear,pr:done,reviews:done,merge:done
unresolved_review_threads=0
review_body_findings_total=0
review_body_findings_handled=0
sonar_open_new_issues=0
step.sonar-roundtrip.open_issue_rules=none
```

guard: none on this harness (unenforced)

# PLAN-85 landing

## Deliverables

**D1 — the controls on the entry pages, off the phone bar**
- Component tests: met — `PairingView.test.ts` / `RevokedView.test.ts` "offers the theme and language choices and applies them at once" (dark applied, German texts); order `none` (the controls are new; no pre-fix failing run). The rail clause is superseded by 4a; the More-sheet inversion is in `BottomBar.test.ts`.
- `pairing.spec.js` / `chrome.spec.js`: met — "chooses dark and German on the phone pairing page and keeps both through pairing and a reload"; order `none` (new e2e). The "rail has no control" clause is superseded by 4a.
- Helpers/contrast: met — rail test ids unchanged, `setTheme` still writes `pm_theme`; `-Pe2e` green including `theme-readability`.
- Browser check: **partly met / not fully evidenced** — after screenshots exist (`85-pairing-phone-light-after.png`, `85-pairing-phone-dark-after.png`, `85-more-sheet-phone-after.png`, More sheet has no theme/language); the baseline (before) snapshots were **not captured**. This Done-when is not counted as fully met.
- Commit: d413027e (plus 4dbfe8fd, b89c587c).

**D2 — "This browser" in Settings**
- `BrowserSettingsView.test.ts` (4 tests, plus a rejected-catalogue case): met in the tree; order `none` (new component).
- e2e: met — `chrome.spec.js` "reaches This browser from the Settings destination and keeps light and German through a reload"; order `none` (new e2e).
- Browser check: **partly met** — screenshots `85-browser-settings-phone-dark-en-after.png`, `...-phone-dark-de-after.png`, `...-phone-light-de-after.png`, `...-desktop-light-de-after.png`, `...-desktop-dark-en-after.png`; baseline missing.
- Design docs: met as re-scoped by 2026-11-30 (rail foot keeps the controls); README / machine-settings / theme-readability updated; the body's "no document says rail foot" is superseded by 4a.
- Commit: d8eba0af (plus 37277c24, fa7baa49, 6bf77446, b89c587c).

**D3 — the entry pages show what the wire sends**
- `RevokedView` fed `device_revoked` / `device_expired` as the wire sends them: met with order `mutation-after` — reverting to the old `device` key fails 4 tests at `4dbfe8fd` (`maven-2026-12-05-124126.log`); restored green.
- `shellGone`: met with order `mutation-after` — removing the guard fails `layout.test.ts` "does not start the runtime when the shell unmounts while the catalogue loads" at `d75f2d19` (`maven-2026-12-05-114226.log`, `expected true to be false`); restored green.
- PLAN-03 residue (Amendment 2026-11-28): met with order `mutation-after` — the old `36 roles` input fails `SettingsView.scenarios` (`maven-2026-12-05-124126.log`); `31 roles` green.
- Commit: d75f2d19 (plus 4dbfe8fd, b89c587c, 61dc36de).

`deliverables_done=1`: only D3 has every Done-when evidenced. D1 and D2 are functionally complete and merged, but their browser-check Done-whens lack the baseline half, and their new-test orders are `none` rather than the requested `test-first`, so I do not count them as fully met as written.

## Personas and skills
- Per deliverable: `plan-marshall:persona-implementer` (D1, D2, D3); `persona-code-reviewer` for the self-review and PR triage; `persona-module-tester` method for the Vitest work.
- Domain skills named by the spec: `pm-dev-frontend:javascript`, `pm-dev-frontend:css`, `pm-dev-frontend:jest-testing`, `pm-dev-frontend:javascript-security` (D1/D2), `pm-documents:ref-asciidoc` (D2).
- Skills added for surface drift: `svelte-core-bestpractices`, `modern-web-guidance` (operator standing rule 2026-11-29; guides applied: `browser-ui-theming`, `brand-consistent-forms`); `pm-dev-java:junit-core` (pm-operator guard test, because `web.settings.tab.browser` makes `browser` a catalogue key leaf).

## Hypotheses and claims
- Claim 5 (entry views outside the frame): refuted — they render inside `AppShell` (`+layout.svelte:334-400`); the page controls therefore show only below 768 px.
- Claims 1 (`pm_theme`), 4 (`pm_locale`), 7 (invented revoked keys), 8 (`shellGone`) — confirmed at the code; the invented-key claim was the D3 fix.
- Claim 2 (MachineSettingsView) and claim 6 (`setTheme`) — already refuted by the spec's earlier re-groundings; not re-opened.

## Findings
- Self-review round 1 (subagent, persona-code-reviewer): 6 findings (missing D1 component tests, vacuous D2 e2e theme assertion, dead `web.frame.bottom.frame`, 4b `Texts to add`, PLAN-03 residue, doc lies) — all fixed in `4dbfe8fd`; also the `device_expired` no-time fallback and the `/settings/browser` + reconnect tests. No second round was dispatched before the merge; the post-fix bot reviews raised only the terminal-actor refinement, fixed in `61dc36de`.
- PR threads: 12 handled — 9 fixed (`b89c587c` / `61dc36de`: terminal actor, project-onboarding phone header, radio sync, onboarding padding, no-time revocation, terminal time), 3 with stated reasons (toggle failure affordance → PLAN-16; unreachable-page placement → open design choice; guard-test sample literals → contract self-test). All resolved; `review-gate` reports `all_handled`.

## Reviewers
- coderabbit (required; `quota_limited`, `review_complete_after_handling`): reviewed; reviewed `4dbfe8fd`, re-reviewed `b89c587c`; `CodeRabbit` check SUCCESS. The re-review opened one thread (substring terminal matching), fixed in `61dc36de`. No re-trigger was needed for later heads under the flag; the flag's review is on record.
- sourcery (optional): reviewed `4dbfe8fd`; six findings, all handled; no re-review after the later heads (its check went SKIPPED). Its resolved "still applies" thread was mechanically discharged when CodeRabbit confirmed the fix on the thread.

## Operator questions
- None asked. The superseded rail/placement clauses were resolved from the spec's own binding re-grounding (2026-11-30 4a), not by bending a rule.

## Rule check
- guard: none on this harness (unenforced). No guard log line exists.
- Spec copy read: `spec_source=ledger_worktree`, no `spec_differ`.
- executor-skew: `match` (executor 0.1.2241 = lane 0.1.2241).
- Builds: all through the build seam; default routing (`daemon_longpoll`) except the `-Pe2e` run, which ran `in_process_fallback` so the plan's ports 20850/20851 reached the Playwright servers. One transient `npm run build` abort (exit 134) on the first merge-head run; the retry passed. One daemon bound expiry (856 s) on the pre-merge full verify; re-run at 1500 s green.
- Base-sha evidence: none was needed; the two "fails at" Done-whens were proved by mutation on the committed tree (mutation-after), not a base clone.
- Shell file operations: no shell `cat`/`grep`/`find` for repository reads; reads used the file tools. Index/status via `git status --porcelain` only.

## Build server
- Setup preflight: `ready` (registered).
- Per-mechanism: `daemon_longpoll` for the module-tests / verify builds; `in_process_fallback` for the `-Pe2e` run (the only deliberate degraded run, for the assigned ports). No launch-fault retries; no killed jobs.

## Residue
- Browser-check baseline (before) snapshots are not captured; D1/D2 browser Done-whens are partly evidenced.
- `revoked_at` is treated as display-ready per the spec; the engine's real format was not verified here.
- Interactive controls sit inside the listener-off page's `role="alert"` region (the page's pre-existing contract).
- No open review thread, no open Sonar issue, no dangling worktree.
