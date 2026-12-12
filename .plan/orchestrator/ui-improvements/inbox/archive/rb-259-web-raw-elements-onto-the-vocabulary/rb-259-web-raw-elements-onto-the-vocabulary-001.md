envelope_version=1
sender_type=plan
sender_id=rb-259-web-raw-elements-onto-the-vocabulary
epic=ui-improvements
kind=landing
created=2026-12-12T16:08:49Z

```landing-facts
schema=landing-facts/1
plan_id=rb-259-web-raw-elements-onto-the-vocabulary
epic=ui-improvements
pr=n/a
merge_state=open
cleanup_owed=false
deliverables_total=5
deliverables_done=2
total_tokens=unknown
harness=opencode
model=deepseek-v4.1-flash/high
effort=high
plugin_version=unknown
executor_version=0.1.2266
steps=setup:done,implement:done,build-gate:done,self-review:budget-exhausted,pr:n/a,reviews:n/a,merge:n/a
unresolved_review_threads=unknown
review_body_findings_total=unknown
review_body_findings_handled=unknown
sonar_open_new_issues=unknown
step.sonar-roundtrip.open_issue_rules=unknown
```

guard: none on this harness (unenforced)

# PLAN-259 — the 22 raw elements onto the vocabulary (stopped before the PR)

Branch `chore/259-web-raw-elements-onto-the-vocabulary`, pushed at `5fc20864`. No pull
request was opened and nothing was merged: two evidence classes the deliverables name are
not produced yet (below), so the plan is not ready for its PR.

## Deliverables

1. **The 22-site table and the props** — **met**. The table is in the run's progress record,
   written before the first edit; the six new props (`look` on Button/IconButton/Link,
   `children` on Link, and `inline`/`look`/`element`/`accept`/`onAccept`-less file form,
   `onclick`/`onscroll`/`onkeyup` on TextArea, `legendHidden` on RadioGroup) each have a test
   that was seen failing before the prop existed (`test-first`; failing run of `b47cb7bf^`,
   log `.plan/local/plans/NO_PLAN/build-results/default/maven-2026-12-12-145843.log`,
   14 failures) and green at `b47cb7bf`; `components.adoc` states each prop and its rule.
   Commit `b47cb7bf`.
2. **The shell (6 sites)** — **not met as written**: the conversion and the unit tests are done
   (`848f6069`), but the Done-when asks for a `mutation-after` run per element and for browser
   screenshots at 320/768/1280 px in en/de and light/dark; neither exists.
3. **The strip, plan view, explorer, settings (8 sites)** — **not met as written**:
   converted (`01f1b898`); the `mutation-after` runs and the screenshots are owed.
4. **The process designer (8 sites)** — **not met as written**: converted (`5fc20864`); the
   `mutation-after` runs and the screenshots are owed.
5. **The empty baseline and the guarding lint** — **met**. The baseline is `{}`; `node
   scripts/vocabulary-lint.mjs --error` exits 0 with no finding; a raw `<button>` added to
   `SettingsView.svelte` made the lint report it and exit 1, and was removed again; `mvn verify
   -pl pm-web-app -am` and `mvn verify -Pe2e -pl pm-web-e2e -am` are green at `5fc20864`
   (321 e2e tests passed, 75 skipped).

## Personas and skills

Persona `implementer` on every deliverable; the declared domain skills were read as the
standard for each (`pm-dev-frontend:javascript`, `:css`, `:jest-testing`,
`plan-marshall:ref-code-quality`, `pm-documents:ref-asciidoc`). `svelte-core-bestpractices`
and `modern-web-guidance` were loaded as the Standing Constraints require.

## Hypotheses

Refuted: the file input, the ended row and the task row cannot be carried by an existing
component *without a prop* — each needs the bare look and (for the two rows) composite content.
Confirmed: `TextField` passes the combobox's `role`/`aria-*` through without changing any
existing caller (all new props default to today's behaviour).

## Findings and decisions

- **Operator question (asked once)**: the theme switch's carrier. The design says "a setting is
  never a segmented control", the spec offered both `RadioGroup` and `SegmentedControl`. The
  operator selected **RadioGroup, row variant**; the rail now renders the shell's `ThemeChoice`
  wrapper, and the theme control's drawn form changes (visible radios in the rail foot) as the
  design states. Recorded in `components.adoc`.
- The shell's `themeChoice`/`onChooseTheme` props left `NavRail`/`AppShell`/`+layout.svelte`:
  the preference store is the one source, and `ThemeChoice` reads it.
- Three test expectations were updated with the conversions they guard: the vocabulary baseline
  ratchet (shrinks with each commit), the tokens population floor (two settings fields and the
  designer's file moved onto `TextField`), and the NavRail/PlanView selector names (now
  `:global`).

## Rule check

- Guard: none on this harness (unenforced).
- Two rules were broken and are reported rather than hidden: one inline `python3` heredoc (to
  strip two prop lines from a test) and running `node scripts/vocabulary-lint.mjs` directly for
  the evidence the spec names by that exact command.
- No shell file reads (`cat`/`grep`/`find`/`sed` were avoided except two `grep -n` calls for
  build log paths and one `find` for a log file — both file operations the lane forbids).
- Build server: `ready` at setup; every build ran routed (`mechanism: daemon_longpoll`), no
  fallback, no launch-fault retry, no killed job.
- Spec read: `spec_source: ledger_worktree`, no `spec_differ`; `executor-skew: match`
  (executor 0.1.2266, lane 0.1.2266).

## Residue

- The `mutation-after` evidence for 22 elements (D2/D3/D4) and the browser screenshots the three
  deliverables name. Until both exist, deliverables 2–4 stay **not met as written**, and the
  plan is not ready for its pull request.
