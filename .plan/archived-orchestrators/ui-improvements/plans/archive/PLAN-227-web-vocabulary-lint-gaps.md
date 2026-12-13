# PLAN-227: Web: The Vocabulary Lint's Three Gaps

epic: ui-improvements
workstream: WS-03

> Staged plan spec, one shippable unit of work, for the `runbook` lane. Staged 2026-11-30 on the operator's decision of 2026-11-30 on PLAN-72's re-grounding: the operator chose option 1, "Split into three, and approve `postcss-html` as the stylelint companion". This plan is part 3 of the split proposed in `plans/PLAN-72-web-token-cleanup-lint.md` § Re-Grounding 2026-11-30 (at `ae80c281`).
> - Its source is the operator's decision D-57 of the handle-open run of 2026-11-29 (epic.md, "D-57 → PLAN-72"), which routed PLAN-151 L3-4 (`landings/PLAN-151.md`) to PLAN-72's Amendment of 2026-11-29.
> - Grounded at `origin/main` `90f915ef`. Line numbers are at `90f915ef`.
> This spec is SELF-SUFFICIENT. **It adds no dependency.**

## Objective

The vocabulary lint of PLAN-151 and PLAN-170 (`pm-web-app/scripts/vocabulary-lint.mjs`) misses three forms of what `components.adoc:26` forbids outside `lib/components`. The examples are those of PLAN-151 L3-4.
- **`<svelte:element>`:** `walkTemplate` checks `RegularElement` only (`:166-180`), so `<svelte:element this="button">` is no finding.
- **`outline: 0px`:** `isOutlineNone` accepts only the property `outline` with the value `none` or `0` (`:77-82`), so `outline: 0px`, `outline: 0 none` and `outline-style: none` pass.
- **An inline `style`:** only `<style>` blocks and `.css` files are read (`:199-201`, `:213-236`), so `style="outline:none"` and `style:outline="0"` pass.

The plan adds the three detections with fixtures. It records once whatever they find in the tree, in `scripts/vocabulary-baseline.json`. At `90f915ef` they find nothing outside `lib/components`: every `<svelte:element>` there is a heading, and no `outline: 0px`, `outline-style` or inline outline exists.

The `--error` flip is **not** in this plan. It stays a watch until the baseline holds zero findings; at `90f915ef` it holds 61 findings in 14 files.

## Deliverables

1. **`<svelte:element>` with a raw-element `this`**
 - What:
 - `walkTemplate` also visits `SvelteElement`. Its `tag` is a `Literal` for `this="button"`, or an expression such as a `ConditionalExpression`. When a string literal the `tag` can take names an element of `RAW_ELEMENTS` (`:40-44`), it is a finding:
   - the literal itself;
   - either arm of a conditional;
   - a template literal without expressions.
 - The finding takes that element's rule and component (`button` → `Button`, …), at the line of the element's name.
 - A `this` that names no raw element as a literal (`` `h${level}` ``, an identifier) is no finding.
 - The scope stays outside `src/lib/components/` (`:138-146`).
 - Persona: plan-marshall:persona-implementer
 - Skills: pm-dev-frontend:javascript, pm-dev-frontend:jest-testing, pm-dev-frontend:lint-config
 - Done when:
 - `vocabularyLint.test.ts`, with inline sources:
   - `<svelte:element this="button">` is a `button` finding at its line;
   - `this={'a'}` and `this={href ? 'a' : 'span'}` are `a` findings;
   - `` this={`h${level}`} `` and `this={tag}` are none;
   - the same source under `src/lib/components/` is none.
   - It fails on a revert (evidence order: `test-first`).
2. **Every form that removes the outline**
 - What:
 - `isOutlineNone` (`:77-82`) also flags:
   - `outline-style: none`;
   - `outline-width` with a zero length;
   - an `outline` whose every part is `none` or a zero length with any unit (`0`, `0px`, `0rem`, `0.0em`, `0 none`, `none 0`);
   - each of them with or without `!important`.
 - It never flags a non-zero width: `outline: 0.5px solid` (the existing case, `vocabularyLint.test.ts:288-…`) and `outline: 2px solid transparent`, PLAN-205's pattern.
 - The finding stays under the rule `outline: none`.
 - Persona: plan-marshall:persona-implementer
 - Skills: pm-dev-frontend:javascript, pm-dev-frontend:jest-testing, pm-dev-frontend:css
 - Done when:
 - `vocabularyLint.test.ts`, in a `<style>` block and in a `.css` source:
   - `outline: 0px`, `outline: 0 none`, `outline-style: none` and `outline-width: 0` are findings at their lines;
   - `outline: 2px solid transparent` and `outline: 0.5px solid` are none.
   - It fails on a revert (evidence order: `test-first`).
3. **An inline `style` that removes the outline**
 - What:
 - A `style` attribute whose static text holds an outline removal (deliverable 2's forms) is a finding of `outline: none` at the element's line. Examples: `style="outline: none"`, `style="color: inherit; outline:0"`.
 - So is a `style:outline`, `style:outline-style` or `style:outline-width` directive whose static value removes the outline. Examples: `style:outline="none"`, `style:outline={'0'}`.
 - The Svelte AST gives an `Attribute` named `style` with `Text` parts, and a `StyleDirective` named after the property.
 - A dynamic value (`style={expr}`) is no finding.
 - The scope stays outside `src/lib/components/`.
 - The header comment (`:6-26`) names the three new forms.
 - Persona: plan-marshall:persona-implementer
 - Skills: pm-dev-frontend:javascript, pm-dev-frontend:jest-testing
 - Done when:
 - `vocabularyLint.test.ts`:
   - `<div style="outline: none">` and `<div style:outline="0">` are findings at their lines;
   - `<div style="max-width: 1200px">`, `style:inline-size={w}` and `style={expr}` are none.
   - It fails on a revert (evidence order: `test-first`).
4. **The one-time baseline ratchet**
 - What:
 - Run the lint over the tree at the head. Each finding the three detections add (none expected at `90f915ef`) is recorded once in `scripts/vocabulary-baseline.json` by hand, under its file and rule. The PR body lists each added count with its line.
 - `--write-baseline` keeps refusing growth (`vocabulary-lint.mjs:438-457`). No flag that allows growth is added.
 - If nothing is added, the baseline is not touched.
 - The `--error` flip is not made. The landing report states the baseline's count at the head, the watch's figure.
 - Persona: plan-marshall:persona-implementer
 - Skills: pm-dev-frontend:javascript, pm-dev-frontend:jest-testing
 - Done when:
 - The ratchet test (`vocabularyLint.test.ts:548-559`) passes at the head against the committed baseline. It fails with any recorded addition taken out (evidence order: `none`).
 - The growth-refusal tests (`:320-…`, `:357-…`) pass unchanged (evidence order: `none`).

## Standing Constraints

- **Svelte standards (the operator, 2026-11-29).** Before the first change to a `.svelte` file or a Svelte module (`*.svelte.ts`, a store, a rune-based module), load the skill `svelte-core-bestpractices` and apply it as a standard beside `pm-dev-frontend`. It is a global skill without a bundle (`~/.agents/skills/svelte-core-bestpractices`, linked from `~/.claude/skills/`), so it is deliberately NOT on the `Skills:` lines: the lane probes those as `bundle:skill` in its own install and would stop with `named_skill_not_found`. A harness that cannot load it is a blocker reported to the operator, never a silent skip. Where it and this repository disagree, the repository wins (`CLAUDE.md` Web Standards, the design of `doc/design/`, no new dependency). The landing report states `skills added: svelte-core-bestpractices, modern-web-guidance, reason: operator standing rule 2026-11-29`.
- **Modern Web Guidance (the operator, 2026-11-29).** Before the first change to HTML, CSS or client-side code of `pm-web-app`, also load the global skill `modern-web-guidance` (`~/.agents/skills/modern-web-guidance`, installed with `npx skills add GoogleChrome/modern-web-guidance -g` at the vetted commit `2b4aa13`; `pm-web-app/doc/developer/modern-web-guidance.adoc`). For the same reason, it is not on the `Skills:` lines.
- Use only its `search` and `retrieve`, and run every call with the telemetry off: `DISABLE_TELEMETRY=1 npx -y modern-web-guidance@latest search "<query>" …`.
- Never run `legacy-scan`, `set-allow-volatile-features` or `set-allow-origin-trials`, and never commit a `.mwgrc`.
- A guide is a pattern for plain HTML: adapt it to Svelte, never paste it. It never adds a dependency or overrules `CLAUDE.md`, the design of `doc/design/` or the web app's objective checks.
- Name the guides applied in the landing report, with the id and one line each.
- A harness that cannot load the skill or run its search is a blocker reported to the operator, never a silent skip.
- **Build and test through Maven only** (`CLAUDE.md`). At the head:
- `./mvnw -pl pm-web-app verify`;
- `PM_MOCK_WEB_PORT=22270 PM_WEB_PORT=22271 ./mvnw -pl pm-web-e2e verify -Pe2e -am`;
- the full `./mvnw verify`;
- `./mvnw verify -Ppre-commit`, with every rewrite reviewed and committed.
- Run that command yourself, as written. The build server's `quality-gate` canonical runs plain `./mvnw verify` without `-Ppre-commit` (Open Defect PLAN-198 L3-1), so a green `quality-gate` job is not this gate; name the job or log of the `-Ppre-commit` run in the landing report.
- **Ports of this plan:** mock web port `22270`, app port `22271` (`AGENTS.md` § Ports). An assigned port in use is a blocker. Never stop or reuse a process this worktree did not start.
- **No browser check.** The plan changes the lint script, its test and possibly its baseline, and nothing rendered.
- **No new dependency or plugin.** The lint keeps using `svelte/compiler`'s `parse` and `parseCss` (`:4`). Web standards of `CLAUDE.md`: ES modules only; no timer wait in a test; text only through text-treating sinks; no `{@html}`. Pre-1.0: no compatibility shim.
- **Tests never read documentation** (ADR 002): no test reads a `.adoc` file. The fixtures are inline sources, as the existing cases are.
- **Keep the change minimal:**
- Change `vocabulary-lint.mjs` in `walkTemplate`, `isOutlineNone` and the header comment, plus its test, plus the baseline only for added findings.
- These stay out:
  - no `--error` flip;
  - no new rule or column in `RULES` (`:28-36`), so the baseline keeps its keys;
  - no `.badge`, ad-hoc class or `href="#"` rule (2026-11-06, not decided).
- `components.adoc:26` already forbids what the new detections find. No design edit.
- **ZERO Sonar findings** on the new code of the pull request (SonarCloud `plan-marshall_pm-mcp-clients`), read at the head after the push:
- State `sonar_open_new_issues=N` in the landing message (`unknown` for a failed read, never `0`).
- No `NOSONAR`.
- **The merge rule** (`CLAUDE.md`, Git Workflow): the plan merges its own pull request once the gates hold:
- every review thread replied to and resolved;
- one CodeRabbit review on some head;
- build and Sonar green.
- Commits end with `Co-Authored-By: plan-marshall <noreply@cuioss.de>`; no generator footer.
- If CodeRabbit refuses on quota, wait out the window and trigger it once more. Ask the operator only if it still refuses.
- **No commit after the pull request enters the merge queue** (lesson `2026-11-29-22-003`). A change needed after that takes the pull request out of the queue first.
- **Commit each red test before its fix**, review fixes included, so the test-first order shows in the history and not only in a local log.
- **Other plans:** whichever merges second merges `main` and keeps both changes. Never touch another plan's branch. After merging `main`, run the lint again. A plan that shrank the baseline meanwhile (PLAN-205, PLAN-223) is kept, and an addition of this plan is re-counted.
- **The landing message** states every claim with line numbers re-read at the merged tree.

## Claim Labels

- OBSERVED: `walkTemplate` checks `RegularElement` only — read at `pm-web-app/scripts/vocabulary-lint.mjs:166-193`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: vocabulary-lint.mjs walkTemplate :166-193 acts only when node.type === RegularElement (:169).
- OBSERVED: `isOutlineNone` accepts the property `outline` with `none` or `0` only — read at `vocabulary-lint.mjs:77-82`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: isOutlineNone :77-82 requires property outline and value none or 0 (after !important strip).
- OBSERVED: no inline-style check; `RULES` holds `button`, `a`, `input`, `textarea`, `select`, `outline: none`, `unparseable` — read at `vocabulary-lint.mjs:28-36,195-201`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: No inline-style check in lintSvelteSource :138-204; RULES :28-36 = button, a, input, textarea, select, outline: none, unparseable.
- OBSERVED: `--write-baseline` refuses a new file or a higher count — read at `vocabulary-lint.mjs:438-457`; tests at `pm-web-app/src/lib/vocabularyLint.test.ts:320-…,357-…`; the ratchet at `:548-559`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: --write-baseline refuses new file/higher count at :438-457; vocabularyLint.test.ts tests at :320 and :357; ratchet it() at :548-559.
- OBSERVED: the baseline holds 61 findings in 14 files (`button` 29, `input` 18, `outline: none` 6, `a` 4, `textarea` 2, `select` 2) — read at `pm-web-app/scripts/vocabulary-baseline.json`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: vocabulary-baseline.json recounted: 14 files, 61 findings = button 29, input 18, outline: none 6, a 4, textarea 2, select 2.
- OBSERVED: outside `src/lib/components/`, every `<svelte:element>` is a heading (`` this={`h${…}`} ``, `CompletionReportView.svelte:312-602`); no `outline: 0px`, `outline-style` or `outline-width`; no `style` attribute or `style:outline*` directive that removes an outline (`style:` directives only set sizes in `src/lib/templates/`) — read by `git grep` under `pm-web-app/src`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: Outside src/lib/components only CompletionReportView.svelte uses svelte:element (:312,350,535,576,600), all heading templates h${...}; no outline 0px/-style/-width; style: directives only size/inset in lib/templates; style= attributes only in test fixtures.
- OBSERVED: in the Svelte AST, `<svelte:element this="button">` is a `SvelteElement` whose `tag` is a `Literal`, a conditional `this` is a `ConditionalExpression`, `style="…"` is an `Attribute` with `Text` parts, and `style:outline="0"` is a `StyleDirective` — read by running `svelte/compiler` `parse(…, { modern: true })` in the local `pm-web-app/node_modules` (svelte 5.57.2; `package.json` `^5.57.1`)
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: Ran svelte/compiler parse(modern) in pm-web-app (svelte 5.57.2): svelte:element this=button -> SvelteElement tag Literal; conditional -> ConditionalExpression; style=... Attribute/Text; style:outline -> StyleDirective.
- OBSERVED: the rule the lint enforces — read at `doc/design/web-app/components.adoc:26`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: doc/design/web-app/components.adoc:26 the vocabulary is closed: no raw button/a/input/textarea/select, no outline: none outside lib/components, lint as warning.
- HYPOTHESIS: the three detections add no finding to the tree at the head — confirm with the first lint run at deliverable 4; any finding is recorded once and listed
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: By reading: git grep outside lib/components finds no svelte:element with a raw literal tag, no outline 0px/outline-style/outline-width and no inline outline style, so the new detections add no finding.

## Expected Surface

- OBSERVED: `pm-web-app/scripts/vocabulary-lint.mjs` — present at `90f915ef`
- OBSERVED: `pm-web-app/src/lib/vocabularyLint.test.ts` — present at `90f915ef`
- HYPOTHESIS: `pm-web-app/scripts/vocabulary-baseline.json` — present at `90f915ef`; changes only if the new detections find something at the head

## Dependencies and Sequencing

- **Depends on:** PLAN-205 merged. It shares `vocabulary-baseline.json`, and it turns the `outline: none` rules into the transparent outline that deliverable 2 must leave alone.
- **Overlaps** (files shared; none reaches 5, so none blocks):
- PLAN-205: 1 (`vocabulary-baseline.json`).
- PLAN-223: 1 (`vocabulary-baseline.json`; it lowers `ProjectOnboardingView` `input` 2 → 1).
- PLAN-72 (re-scoped) and PLAN-226: 0. PLAN-226 changes the `lint` script that runs this one.
- PLAN-85, 192, 202-204 and 206-222: 0.
- **Watch, not a deliverable:** the vocabulary lint's `--error` flip. It is made when `vocabulary-baseline.json` holds zero findings, by the plan whose landing brings it to zero, or by a trivial change on the operator's word.

## Hand-Off Command

Lane: `runbook` (run with opencode).

```text
/plan-marshall-runbook-lane plan=.plan/orchestrator/ui-improvements/plans/PLAN-227-web-vocabulary-lint-gaps.md
```

## Write-Boundary

The session touches only its own repository source and tests. It creates NO file under `.plan/orchestrator/` other than its own `inbox/{sender}-{seq}` message; the orchestrator owns every other ledger write.
