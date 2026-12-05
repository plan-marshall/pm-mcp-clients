# Landing Analysis: PLAN-44 (run as 44a) — Style, Glyphs, the raw-escape guard and the literal migration

epic: ui-improvements
workstream: WS-05
pr: #733 (merged to `main` as `0a8609d43c46d0c75f748a716b8546cb6ecbafa6`, merge-group run 47568501844, success)

> Landing record for one shipped plan, the FIRST HALF of the split the operator approved on 2026-12-03 (44a: Style, Glyphs absorbing `NodeState`'s table, the raw-escape guard, the literal migration, the doc fixes; 44b: roles applied, the brand line, the styled-segment row model). Runbook lane (sender `rb-44-cli-colour-roles-and-brand`, message `rb-44-cli-colour-roles-and-brand-001.md`, drained 2026-12-05). Written by the `analyze` verb after verifying claims against ground truth (the PR through `ci pr queue-state`, the merge diff and the merged code through `git`, the provider's review numbers through `runbook_lane review-gate`).

## Deliverable Fidelity vs Spec

The spec has six deliverables; the Emit note of 2026-12-05 took D1 to D3 and the doc fixes (D4 shipped with PLAN-02, D5 and D6 are 44b). The lane reports `deliverables_done=3` of `deliverables_total=6`.

| Deliverable (spec) | Verdict | Evidence |
|--------------------|---------|----------|
| D1 Style | shipped as specified for the class; its terminal-check clause is vacuous | `tui/Style.java` (record, five roles and two weights, switch-off by no TTY, `NO_COLOR`, `TERM=dumb`) and `StyleTest`; `Style` has no production consumer (`git grep` finds only `Style.java:75`), so the `NO_COLOR=1` / `TERM=dumb` captures cannot differ from the default ones until D5 applies the roles |
| D2 Glyphs (absorbing `NodeState`'s table) | PARTIAL — the table exists, the ASCII fallback reaches the full-screen app only, and `NodeState`'s table was not absorbed | `tui/Glyphs.java` (43 constants, UTF-8 and ASCII tables, `asciiMode` precedence `LC_ALL` > `LC_CTYPE` > `LANG`); `Glyphs.asciiMode` has ONE production caller, `OverviewFullScreenApp.java:327`, which feeds `TuiLayout.text()` (`:88`); `NodeState.asciiGlyph()` has no production caller (only `ProcessTreeTest:640-642`) and `PlanViewLevel:615,624,676-683` and `PlanCommand:703` still call `NodeState.glyph()` |
| D3 Guard | shipped as specified; the guard can fail, with gaps | `RawEscapeGuardTest` (a glyph escape or literal, a raw `ESC[` in any form, a char literal or a text block trips it; a planted-literal control exists); the gaps are under layer 3 |
| Doc fixes (DS-4) | shipped | `03-dialogues.adoc:320` (`console.colour` removed), `:322` (no byte above `0x7F`), `:349` (check mark `+`); `plan-overview.adoc:114-124` (no kind tint); `15-overview.adoc:54` (greeting kept, brand line in the headers) |

All 64 changed files are explained: 47 are the literal migration (`Glyphs.*` constants), 3 are docs, 4 are new classes and tests plus the capture set, `TuiCapabilityIT`, and `TuiLayout`/`TuiKeyRegistry`/`TuiScreenDriver`/`OverviewFullScreenApp` for the D2 plumbing. Nothing of 44b leaked: `TuiRow` and `TuiScreen` are not in the diff, no view applies a `Style` role, no brand line or row model exists. No `pom.xml` or dependency change; no pre-existing test assertion was removed (`git diff 8d5b47f5 0a8609d4 -- pm-operator/src/test` has no `-` line).

## Three-Layer Analysis

The landing was read on three layers — the spec, the deliverable trace, and the merged code — by one read-only leaf (`execution-context-level-3`, `standards/three-layer-analysis.md`), and the orchestrator re-read the points recorded below as re-read. The reading is **by reading, no build, no test run, no write**: what only a run could show is tagged `not shown by reading`.

- **Dispatch:** one read-only leaf for this landing, a second read-only leaf in the same firing re-grounded PLAN-238 (not part of this record).
- **Re-read by the orchestrator at `0a8609d4`:** `OverviewFullScreenApp.java:327` and `TuiLayout.java:88` (the only `Glyphs.asciiMode` consumer chain); `NodeState.java:28-45` and `git grep asciiGlyph` (no production caller); `PlanViewLevel.java:615,624,676-683` and `PlanCommand.java:703` (`NodeState.glyph()`); `Glyphs.java:32,34,148` (`·` maps to `-`); `Style.java:75` and the absence of a consumer. Not re-read, taken from the leaf as unverified leads: the guard's gaps, the `?` mapping, the widening list, the conformance deviations, and every claim of the commit order.
- **Verdict:** layer 1 findings (minor); layer 2 findings (two major, three minor); layer 3 findings (minor and info; no defect that needs a run to be a defect).

### Layer 1 — Specified

| Finding | Claim | Verdict | Polarity | Evidence (file:line) |
|---------|-------|---------|----------|----------------------|
| L1-1 | D1 Done-when "terminal check with `NO_COLOR` and `TERM=dumb` shows the change" | checked | refutes | no deliverable of 44a consumes `Style`, so the check can only be the unit test; vacuous before D5 |
| L1-2 | "Glyphs absorbing `NodeState`'s table" | checked | refutes | `NodeState` lives in `pm-api`, which `pm-operator` depends on; `Glyphs` cannot absorb it without moving the table or reading `NodeState.asciiGlyph`; the spec does not say which |

No claim of the spec was contradicted by `main`; no verdict stamp is made.

**Layer 1 verdict:** findings — 2 (minor)

### Layer 2 — Implemented

| Deliverable | Code trace | Test that can fail | Unexplained file / unborne claim | Verdict |
|-------------|------------|--------------------|---------------------------------|---------|
| D1 | `tui/Style.java:75` | `StyleTest` (parameterised over the roles; each switch-off rule) | the "NO_COLOR / TERM=dumb captures" cannot differ from the default (no consumer) | checked |
| D2 | `tui/Glyphs.java`, `TuiLayout.text()` | `GlyphsTest`; `TuiCapabilityIT#langCRendersAscii` (an `*IT`, two full-screen views, English only) | the narrative's "every view writes no byte above `0x7F`" is borne for the full-screen app only | L2-1 major, L2-2 major |
| D3 | `RawEscapeGuardTest` | itself, with a planted-literal control | none | checked |

| Finding | Severity | File:line | What |
|---------|----------|-----------|------|
| L2-1 | major | `OverviewFullScreenApp.java:327` | The ASCII fallback is wired into the full-screen path only. The printed and console paths (`PlanCommand` tree, `ConsoleNotice`, `StatusCommand`, `ChoicePrompt`, `QrCodeRenderer`) were migrated to `Glyphs` constants but never pass through `Glyphs.ascii`, so under `LANG=C` they still emit `✓`, `·`, `›` and the like. DS-4 decisions (1) and (2) say "the client draws ASCII only". Whether JLine's `LANG=C` encoding turns them into `?` is not shown by reading. |
| L2-2 | major | `NodeState.java:15`, `PlanViewLevel.java:615,624,676-683`, `PlanCommand.java:703` | The `NodeState` table was not absorbed: it keeps its own glyph and `asciiGlyph` columns and `asciiGlyph()` has no production caller. Under `LANG=C` the plan view renders `NodeState` glyphs through `Glyphs.ascii`, so `NOT_IN_PLAN` `·` becomes `-` (`Glyphs.java:148`) where `NodeState` and `shared/plan-view.adoc:104` say `.`, and `NOT_TAKEN` `–` is also `-`, so two states collide in ASCII. The docs disagree too: `03-dialogues.adoc:368-370` has `·` → `-`, `plan-view.adoc:104` has `·` → `.`. |
| L2-3 | minor | `Style.java:75` | `Style` has no consumer; consistent with D5 being 44b, but its terminal-check clause proves nothing (L1-1). |
| L2-4 | minor | `TuiLayoutTest` | The new ASCII layout behaviour (`TuiLayout(locale, true)`, the `truncate(text, max, suffix)` overload, `padLine`/`fitLine`, `TuiKeyRegistry.footer(..., true)`) has no unit test; only the `*IT` covers it, and only the final screen of two views. The no-high-byte check is on `screenText()`, not on the byte stream. |
| L2-5 | minor | `StyleTest.java:44` | Test-first is not shown by history: `e70c5719` carries `Style`, `Glyphs`, the layout changes and the three tests together; `TuiCapabilityIT#langCRendersAscii` arrives in `bbde3e30`, after the implementation. "`StyleTest` failing at `3766e9c4`" is a compile failure (package missing), not an assertion. The red-then-green exists as the lane's report only. |

**Layer 2 verdict:** findings — 2 major, 3 minor

### Layer 3 — Correct

| Defect | File:line | Triggering input | Effect | Severity |
|--------|-----------|------------------|--------|----------|
| L3-1 guard scope and exemptions | `RawEscapeGuardTest.java:57` | (a) it scans `pm-operator` main only, so `NodeState`'s literals are outside it; (b) the glyph population is `Glyphs.utf8Table()`, so a non-table literal passes (`PlanCommand.java:712` `×`, `QrCodeRenderer.java:78,81,84` block characters stay above `0x7F` under `LANG=C`); (c) the exemption is by simple file name (`Glyphs.java`, `Style.java`) in any package, and `INPUT_KEY_CSI` by literal text in every file; (d) not detected: `'\u001b' + "[31m"`, the C1 `'\u009b'`, `uu` escapes, int and char code points; (e) the planted-literal control calls `scan()`, a parallel path, so the exemption wiring and the file walk are not proved | a glyph or escape the guard does not name can be added without a failure | minor |
| L3-2 `?` for non-table characters | `Glyphs.java:194` | `LANG=C` with locale `de`: `Prüfen` becomes `Pr?fen`; an untrusted title with a wide character becomes one `?` | information is lost where DS-4 (2) calls German text "outside the guard" and D2 says no byte above `0x7F`; the spec picked `?` by silence; the IT runs English only | minor |
| L3-3 the alignment residue is wider than reported | `PlanViewLevel.java:694` | multi-character fallbacks widen a cell the level already padded: `↳` → `\->` (+2), `◇` → `<>` (+1), `≥` → `>=` (+1), `‖` → `\|\|` (+1), the `…` → `...` (+2) | later columns shift right and `padLine` cuts the row tail with `...`; the lane named only truncated cells; exact rows not shown by reading | minor (not shown by reading) |
| L3-4 Glyphs/Style/TuiLayout checked | `Glyphs.java:114`, `Style.java:75`, `TuiLayout.java:132` | — | every `FALLBACK` value is `<= 0x7F`; the check mark is `+`, the ellipsis `...`, precedence `LC_ALL` > `LC_CTYPE` > `LANG`, blank skipped; the five roles carry colours 33/36/32/31 and weights 2/1/7, no background; the UTF-8 path of `padLine`/`fitLine` equals the old `pad`; untrusted text is still sanitised after `text()`; no width regression for UTF-8 found | info |
| L3-5 coupling and drift | `TuiKeyRegistry.java:117`, `Glyphs.java` | `UP`/`DOWN`/`LEFT`/`RIGHT` triggers alias `Glyphs.ARROW_*`; no test enforces that all 43 constants have a `FALLBACK` entry (a missing one renders `?`); without a TTY or with `NO_COLOR` the output still carries bold, dim and reverse SGR (matches `03-dialogues:320` and `StyleTest`; dim is not named in the doc) | no defect today | info |

**Layer 3 not shown by reading:** build, Sonar, coverage and the behaviour of JLine under `LANG=C` are run outputs.

**Layer 3 verdict:** findings — 5 (3 minor, 2 info); the two majors of this landing are layer 2.

### Conformance to the Project's Own Rules

| Rule source | Rule | Verdict | Evidence |
|-------------|------|---------|----------|
| CLAUDE.md Code Standards | JUnit 5 only, `@DisplayName`, `@Nested`, AAA, `@ParameterizedTest` for 3+ variants | deviates (minor) | `GlyphsTest.documentedFallbacks` (15 asserts) and `localeSelectsAscii` (7) are one method each; no `@Nested` in the new classes; `StyleTest` uses `@ParameterizedTest` properly |
| CLAUDE.md Code Standards | input from `Generators`, `@EnableGeneratorController` | deviates (minor) | the three new tests use hand-written literals as input (`'text'`, `'café'`, environment maps); the existing `tui` tests do the same |
| CLAUDE.md Code Standards | no Mockito/PowerMock/Hamcrest, no generic `Exception`, no `System.out`, `CuiLogger` | conforms | none in the new or edited code |
| CLAUDE.md Code Standards | every public type documented, `@NullMarked`, Lombok | conforms | `Style` (record, enum `Role`) and `Glyphs` (`@UtilityClass`) carry Javadoc; `tui/package-info.java` keeps `@NullMarked` but its text does not mention `Style` or `Glyphs` (drift) |
| CLAUDE.md Dependencies | no dependency or plugin without asking | conforms | no POM change |
| CLAUDE.md Build | import order (the gate rewrites it) | deviates (minor) | about 45 migrated files add `import de.planmarshall.operator.tui.Glyphs;` ahead of `java.*`; whether `-Ppre-commit` ran is not shown by reading |
| CLAUDE.md Build | compiler `failOnWarning`, coverage 80 %, Sonar zero | not_shown_by_reading | run outputs; the unit suite does not execute the ASCII layout path (L2-4) |

## Minors kept here (no deliverable)

| Finding | Severity | File:line |
|---------|----------|-----------|
| L1-1 / L2-3 the D1 terminal check is vacuous before D5 | minor | `Style.java:75` |
| L1-2 "absorbing `NodeState`" unsound as worded (cross-module) | minor | spec text |
| L2-4 no unit test for the ASCII layout path | minor | `TuiLayoutTest` |
| L2-5 test-first not shown by history | minor | `StyleTest.java:44` |
| L3-1 guard scope, exemptions and detection gaps (a to e) | minor | `RawEscapeGuardTest.java:57` |
| L3-2 `?` for non-table characters | minor | `Glyphs.java:194` |
| L3-3 the alignment residue is wider than reported | minor | `PlanViewLevel.java:694` |
| conventions: `@ParameterizedTest`, `@Nested`, `Generators`, import order, `tui/package-info.java` text | minor | the three new test classes, about 45 files |
| the `U+270E` changed-line marker has no `Glyphs` constant; `LiteralTextGuardTest:133` keeps two stale exemptions; `doc/claude_review/cli/visual-design/proposals.adoc:56` still names `console.colour=false` | info | the named lines |

## Metrics and Anomalies

- Tokens: `unknown` (the harness `opencode` measured none; recorded as unobserved, not zero). Model `deepseek-v4.1-flash/high`, effort `high`, executor `0.1.2241`, plugin version `unknown`.
- Duration: not recorded in the landing.
- Anomalies: the landing is INCOMPLETE under `inbox landing-check` — `missing_keys`: `total_tokens`, `plugin_version` (the fourth landing in a row; recorded with the existing Open Defect). The lane DISCLOSED four rule breaks: the mandatory self-review sub-agent was not dispatched (`self-review:budget-exhausted`); the first worktree came from a stale `origin/main` (`3766e9c4`, because `git fetch origin main` wrote only `FETCH_HEAD`) and a merge corrected it; the base-evidence builds ran `in_process_fallback` against a detached base tree; `rm` and `cp` cleaned its copied fixture. `spec_differ=true`: the main-checkout copy of the spec lacked the Emit note (the lane read the ledger worktree's copy). The CI re-runs: one `quarkus-alignment` HTTP 429, and the flaky `EntryRecordsTest` (owner PLAN-238).

## Routing and Merge Behavior

- Review: CodeRabbit (required) reviewed `19cec0c2` and the later heads; Sourcery (optional) refused on its monthly quota (resumes 21 December 2026). Re-read at analysis time: `runbook_lane review-gate --pr-number 733 --required-reviewer coderabbit` gives `unresolved_review_threads: 0`, `review_body_findings_total: 0`, `merge_allowed: true`, equal to the landing's numbers. No difference to classify.
- CI/merge: merged through the merge queue; `ci pr queue-state` reports `pr_state: merged`, `merge_commit_sha 0a8609d4…`, merge-group run `47568501844` `completed` with `success`; `main` is one commit after the ledger land #734.
- Sonar: the landing reports `sonar_open_new_issues: 0` (S2583, S2637, S1479, S1068 fixed in the PR). Not re-measured here; the figure is the lane's claim.
- Collisions: none observed; the 64 files are the spec's surface plus the files the Emit note named as understated.

## Reconciliation Actions

- [x] row `status` → `shipped` — `orchestrator queue --transition PLAN-44 --status shipped`
- [x] row `pr` stamped — `--set-row PLAN-44 --field pr --value 733`
- [x] row `landing` stamped — `--set-row PLAN-44 --field landing --value landings/PLAN-44.md`
- [x] row `plan_marshall_plan_id` stamped — `--set-row PLAN-44 --field plan_marshall_plan_id --value rb-44-cli-colour-roles-and-brand`
- [x] epic.md narrative reconciled: Open Defects for the landing (L2-1, L2-2, the minors) and for the incomplete landing message; STATE and annotations updated; the second half is staged as PLAN-240
- [x] inbox message archived, then `archive-plan --plan-id PLAN-44`
- [x] `queue-view.md` regenerated

## Follow-Ups

Routing per the `default` plan profile (`standards/plan-profiles/default.md` § Handling leftovers): a layer-3 or a major defect is reported to the operator at once and never fixed inline; it becomes a staged fix-plan spec only on the operator's word. Minors and infos stay in this record.

- **The second half is staged, not a follow-up of this analysis:** the operator approved the split on 2026-12-03 ("44b after PLAN-213, before PLAN-50"); PLAN-240 `cli-roles-applied-and-brand-line` carries D5, D6 and the styled-segment row model, and PLAN-50 and PLAN-63 now depend on it.
- **L2-1 and L2-2 (major): reported, NOT staged.** Candidate: fold into PLAN-240 as two deliverables (the ASCII fallback on the printed and console paths; absorb `NodeState`'s table with one `·` mapping), or one small plan. The operator's word decides.
- L1-1 to L3-5 and the minors: stay in this record.
