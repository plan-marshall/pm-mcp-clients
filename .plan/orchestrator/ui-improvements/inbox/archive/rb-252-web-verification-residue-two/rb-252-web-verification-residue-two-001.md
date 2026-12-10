envelope_version=1
sender_type=plan
sender_id=rb-252-web-verification-residue-two
epic=ui-improvements
kind=landing
created=2026-12-09T21:47:31Z

```landing-facts
schema=landing-facts/1
plan_id=rb-252-web-verification-residue-two
epic=ui-improvements
pr=#802
merge_state=open
cleanup_owed=false
deliverables_total=6
deliverables_done=0
total_tokens=unknown
harness=opencode
model=deepseek-v4.1-flash/high
effort=high
plugin_version=unknown
executor_version=0.1.2266
steps=setup:done,implement:partial,build-gate:done,self-review:open,pr:done,reviews:n/a,merge:n/a
unresolved_review_threads=unknown
review_body_findings_total=unknown
review_body_findings_handled=unknown
sonar_open_new_issues=unknown
step.sonar-roundtrip.open_issue_rules=unknown
```

# PLAN-252 run report — stopped before merge

guard: none on this harness (unenforced). executor-skew: match (executor 0.1.2266, lane 0.1.2266), recorded. Spec read from the ledger worktree (`spec_source: ledger_worktree`), no `spec_differ`.

The run did not merge: deliverables 1, 4, 5 and 6 are not fully met (details below), and the spec's merge rule forbids merging with an unmet Done-when. Pull request #802 is open for review.

## 1. Deliverables

- **D1.1 — not met as written.** `npm run lint:vocabulary` fell 31 → 25; `--error` still exits 1 (target 0 not reached). Order `none`. Six converted: ProjectExplorer sort `select`→`SelectField`, ProjectOnboarding checkout `input`→`TextField`, PlanView tokens/change-size `button`→`Button`, DecisionView notice `button`→`Button`, EpicView landing `a`→`ExternalLink`. The 25 remaining, reason + missing prop:
  - `BottomBar.svelte:136` button (More): icon+label+badge column; Button wraps content in `.btn__content` — missing a content-layout-free column variant.
  - `CommandPalette.svelte:392` input: combobox (`role=combobox`, `aria-activedescendant`, listbox) — named in the spec; TextField has no combobox/listbox prop.
  - `NavRail.svelte:111,177,206` buttons: collapsed-rail brand/language/toggle — named in the spec; missing icon-only/text rail variants.
  - `NavRail.svelte:191` input: visually hidden theme radio — named; missing a visually-hidden RadioGroup option.
  - `GapStrip.svelte:153,187` buttons: KindMark+name in one control — missing a content-layout-free rich button.
  - `EpicView.svelte:1298` a (workstream PR link): `ExternalLink` has no `testid` prop for `epic-pr-{plan}`.
  - `PlanView.svelte:1875` button: tree disclosure twisty (▾/▸) — missing an icon-only disclosure variant.
  - `PlanView.svelte:1899` button: rich selectable node row — missing a row-button variant.
  - `PlanView.svelte:1938` a: rich task row with `onactivate` — `Link` renders a label only; missing rich children.
  - `ProcessDesigner.svelte:1173,1376,1555,1571` inputs: file input, inline frontmatter fields, radio group — missing file/inline/visually-hidden variants.
  - `ProcessDesigner.svelte:1234,1293,1459` buttons: unit row, gutter line, structure row — missing row/gutter variants.
  - `ProcessDesigner.svelte:1305` textarea: code editor (`bind:this`, `onscroll`, `data-code-editor`) — TextArea lacks `onscroll`/`bind:this`.
  - `ProjectExplorerView.svelte:1432` button: ended-work rich row — missing a row-button variant.
  - `ProjectExplorerView.svelte:1553,1569` select/input: settings aspect row — missing a label-less, aria-labelled field variant.
  - `SettingsView.svelte:1277,1661` inputs: inline rename / replace-kind — named in the spec; missing label-less inline variants.
- **D1.2 — not met.** Converted-view unit tests pass; `npm run test:theme` and `-Pe2e` were **not run**; no screenshots.
- **D2.1 — met.** `test-first`; `OverviewView.test.ts` pending-switch notice; failing run 11750256, passed 256e8b13.
- **D2.2 — met.** `test-first`; rejecting-switch error; failing run 11750256, passed 256e8b13.
- **D2.3 — not met as written.** The PlanView `announceCarried` switch was tested and **not reproduced**; `intentSettled` is reset on a switch and `changedRevision` is null for a first read, so the spurious notice cannot occur; left unchanged per the fourth clause.
- **D2.4 — met** (the item is reported `not reproduced` here and in the progress record).
- **D3.1 — met.** `test-first`; `pageWidth.test.ts` Settings measure; failing run aea5e083, passed 5e3ba714.
- **D3.2 — met.** `test-first`; `layout.test.ts` decomposition title (en/de and count); failing run 4929c984 against the view fix reverted, passed 5e3ba714.
- **D3.3 — met.** `test-first`; `ProjectExplorerView.test.ts` announcement; failing run ffb27f1b, passed 5e3ba714.
- **D3.4 — not met.** The 1440 px browser check (Settings table, decomposition title) was **not run**.
- **D4.1 — not met as written.** `mutation-after` for the navigation act (failing output "expected 'project' to be 'projects'"), the German `decomposition.discard` (failing output "Discard"), and the catalogue `read_back.hint` (failing output "Key 'decomposition.read_back.hint' must exist"). The GitSourceIntakeModal item is kept as pre-existing and its two `Promise.resolve` flushes remain — the clause forbade them.
- **D4.2 — met.** `npm run test:ci` green; no timer wait added.
- **D5.1–D5.2 — not met.** The `-Pe2e` suite and the Playwright screenshots were not run.
- **D5.3 — met.** `grep -n "names widths only\|maps kinds"` finds the appended finding at `view-density-and-filtering.adoc:40`.
- **D5.4 — not met.** No Sonar read was taken (no push to a reviewed head).
- **D6.1–D6.2 — not met.** Not implemented. The first step found a state *can* feed the work list (`GET /api/v1/projects/{id}` overridden under `facts.runtime.routes`), so it is not blocked — the work simply was not done.

## 2. Personas and skills

- Persona: `persona-implementer` for all six deliverables (the spec's `Persona: implementer`).
- Domain skills per deliverable: D1/D2/D4 `pm-dev-frontend:javascript`, `plan-marshall:ref-code-quality`; D3/D5 those plus `pm-documents:ref-asciidoc`, `pm-documents:ref-documentation`; D6 plus `pm-dev-java:java-core`, `pm-dev-java:junit-core` (not exercised).
- Standing Constraint skills: `svelte-core-bestpractices` loaded and applied; `modern-web-guidance` loaded but its `search`/`retrieve` were **not run** (rule not kept, see §7).

## 3. Hypotheses

- The vocabulary lint still counts 31 findings in 11 files — **confirmed** at the head (`npm run lint:vocabulary`: 31 in 11 files).
- The overview `selectProject` resets `endedError` but not `detailRefreshError`, and one `refreshing` flag is shared — **confirmed**, `OverviewView.svelte:776-813`, `:481-514`.
- The `.settings-section` cap squeezes the devices table — **confirmed**, `SettingsView.svelte:1782-1790`.
- `EpicView` clears `currentEpicTitle` on destroy and the decomposition never sets it — **confirmed**, `EpicView.svelte:424-428`, `EpicDecompositionView` load.
- The unknown-project state uses `announce={false}` — **confirmed**, `ProjectExplorerView.svelte:1261-1268`.
- `announceCarried` announces a spurious change on the next plan — **refuted**; not reproducible.

## 4. Findings

- Self-review round 1: (a) `EpicView:1080` external link was convertible — converted to `ExternalLink` (baseline 26→25); (b) a stale comment at `SettingsView:1772` — corrected; (c) deleting the thin PlanView test lost the positive cross-project coverage — replaced with a stronger test that asserts the new project's row is listed; (d) `layout.test.ts` import formatting — wrapped. The `#settings-panel-browser` panel cap is pre-existing and consistent with a form panel. The GitSourceIntakeModal flush item remains open (D4.1).
- No PR comments or CI reviews were handled (no review cycle was started).

## 5. Reviewers

- `coderabbit` (required): not triggered — the run stopped before the review cycle.
- `sourcery` (optional): not triggered.

## 6. Operator questions

none asked.

## 7. Rule check

- **`modern-web-guidance` not used**: `search`/`retrieve` were not run before the CSS changes, though the skill was loaded. This is a Standing Constraint rule not kept.
- **GitSourceIntakeModal `Promise.resolve` flushes** remain, against D4's explicit instruction.
- Shell file operations: `git show` was used twice (read-only) and one `grep` ran via the shell for message-pack keys; the rest used the file tools. The `tail` of build logs used the shell.
- Every routed build is counted in §8; no build was backgrounded.
- Guard: none on this harness (unenforced), so no guard log lines exist.

## 8. Build server

- Setup preflight: `ready`.
- Shared `verify` builds: three submissions, mechanism `daemon_longpoll` each. Job 04d2c2a9659f4f8fa407c750ade6cbce failed on `tokens.test.ts` focus-ring floor (fixed in cdcc89f4); job 359aaca097d34351937fbb88c0b17ef2 green at cdcc89f4; job 472ecd254fca4418819660f14fd5ce5a green at 7d42b55b (6119 tests). Fallbacks: none (queued waits on the daemon, not in-process fallbacks). `runtime_stamp_reason`: none.
- No `killed` job.

## 9. Residue

- D1: 25 baseline entries with their reasons above; `--error` cannot pass until they are converted or the operator extends the vocabulary.
- D2: the PlanView `announceCarried` item not reproduced.
- D4: the GitSourceIntakeModal flush and its pre-existing guard.
- D5: `-Pe2e`, the Playwright screenshots, and the Sonar read.
- D6: the long work-list mock state, the two Java test edits, and the new `work-list.spec.js` case.
- No `-Ppre-commit` log is named; that Standing Constraint command was not run.
