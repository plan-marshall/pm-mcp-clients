# Landing Analysis: PLAN-22 — Terminal keys, footers and the help overlay

epic: ui-improvements-2
workstream: WS-04
pr: #902 (merge commit `809ff2d8`, 64 files, +3309 −503), merged 2026-12-20 through the merge queue

> Landing record for one shipped plan, analysed 2026-12-20 on the operator's word ("analyze, land and emit"), from the inbox message `rb-22-terminal-keys-footers-help-001` (kind `landing`, a lead, corroborated below against git and the PR) and one read-only three-layer leaf. The orchestrator re-read the main points at `809ff2d8`; what it did not re-read is marked leaf-only or hypothesis. Sonar was not re-read: the connector is down, so `sonar_open_new_issues=0` with quality gate `ok` is the lane's own value. GraphQL read by the orchestrator: 20 review threads, 0 unresolved.

## Deliverable Fidelity vs Spec

The lane counts 5 of 7 deliverables done and names D5 and D7 "not met as written". Both claims hold. D7's gap is larger than the lane reported (L3-1).

| Deliverable (spec) | Verdict | Evidence |
|--------------------|---------|----------|
| D1 — Back is back | met | `TuiKeyRegistry` binds Esc, ← and h to BACK on every level; `handleBack` never folds or closes and does nothing on a root; `BackKeyContractTest` (8 tests). Leaf-only for the line numbers. |
| D2 — Footers from the registry | met, circular | the hand-built plan/epic footers are deleted and the footers come from the registry. The "design" literals of `FooterDesignTest` come from a table the lane added to `15-overview.adoc` in the same PR (the table did not exist at `8b1ab34b`), so the test copies the lane's own output (L2-1). |
| D3 — No silent mnemonic drop | met | `ActionMenus` throws on a collision; `MnemonicCollisionTest` builds the real en and de menus. The leaf walked the real key tables and found none. |
| D4 — The help overlay | met | `HelpGroup.VIEWS`, `TuiLayout.helpBox`, the display reset on a help toggle; `HelpOverlayTest` and the `PLAN-22.txt` captures. |
| D5 — Keys on every level, open never toggles | met against the design; spec wording not met | TE-120 "below the selected row" contradicts `16-plan-view.adoc` ("`a` opens the plan's actions below the header"), which said so before the PR. The lane asked the operator and followed the design. A spec defect (L1-1). |
| D6 — `/` in the view, `Ctrl+Z`, `Ctrl+C`, `Alt`, paging | met, with edge defects | `TuiScreenDriver` filter and suspend paths, Alt+letter ignored, `pageRows`. Edge defects L3-3 to L3-5. |
| D7 — Two links of one state never share a key | partly met | letters changed in `operator.en/de.properties`, design page 03 updated, consent line and Keys help show the leave key. The design-read clause is a spec defect (L1-2). The per-state uniqueness test cannot fail (L3-1), and one English duplicate remains in the catalogue (L3-2). |

## Three-Layer Analysis

### Layer 1 — Specified

- **L1-1 (spec defect).** D5's TE-120 wording "below the selected row" contradicts the design page that stood at the base. The lane's choice, the design, is right; the spec should have said "below the header".
- **L1-2 (spec defect).** D7's Done-when "read from there by the test" asks for a test that reads `doc/design/…`; ADR 002 (`doc/adr/002:38`, "A test never reads a file below `doc/`") forbids it. The lane kept the ADR and the test carries the literal letters. The same defect as PLAN-30's L1-1: a spec that asks a test to read a document.

### Layer 2 — Implemented

- **L2-1 (leaf-only).** `FooterDesignTest.java:43-80` takes its literals from a table written in the same PR and calls `TuiKeyRegistry.footer` directly, so it never goes through `planFooter()` or the layout fit; `activityFooter` and `systemFooter` run branches it bypasses. It can fail on a registry change, not on a drift between the design and the screen.
- **L2-2 (leaf-only).** `TuiKeyRegistry.validateAll` checks that a footer action is bound, not that the displayed key is bound to that action. That is PLAN-27's TE-269.
- **L2-3 (leaf-only).** `TuiInputTest.pageMovesAScreenPage` calls `stack.page(1, pageRows(30))` itself; nothing asserts that the app's PAGE_DOWN uses `pageRows`.

### Layer 3 — Correct

- **L3-1 (major, checked).** `OnboardingKeySetTest.everyStateOffersUniqueKeysInEveryLanguage` (`:61-95`, read by the orchestrator at `809ff2d8`) iterates the states of the mock scenario, and in the leaf's listing no state offers two relations of any of the five duplicate groups (German a, b, w; English d, k). Only `designLetterSetMatchesCatalogue` can go red, and it pins literals. The Done-when "fails when two links of a state share a letter" is not delivered; the lane's own mutation note ("not red because no state offers `edit` and `keep`") holds for all five groups. Whether the mock lists the states is leaf-only; the loop's shape is checked.
- **L3-2 (major in the catalogue, checked; the live co-offer a hypothesis).** `operator.en.properties:514-515` has `operator.key.choose_another=o` and `operator.key.choose_again=o`; the German pair is `o` and `n`. The design table of `03-dialogues.adoc:99-110` lists both for `harness.blocked` and `store.unavailable`. If one state offers both links, the English prompt has the very duplicate the plan set out to remove. The test cannot see it (L3-1).
- **L3-3 (minor, checked).** `TuiScreenDriver.java:446-460`: `filterEscapeTurn` sets `filterMode = false` and calls `handler.filter("")`. The buffer starts from the current filter and each key applies live, so Esc clears a previously committed filter instead of restoring it.
- **L3-4 (minor, partly checked).** `TuiLayout.pageRows(24)` is 20, while `viewport` shows `height - 2` rows when the indicators are on (`TuiLayout.java:918,977`): a page skips two never-displayed rows, and pinned filter and menu lines are not counted. Rows with a detail line page past one screen. This is the CodeRabbit follow-up "rendered-height paging", left open by the lane with a stated reason. Real, small.
- **L3-5 (minor, leaf-only).** Footers advertise keys that do nothing: a plan opened by name shows `Esc back` while `handleBack` does nothing at depth 1; the completion footer offers `Enter open` and OPEN returns true with no effect; `systemFooter` lost its ROOT-section condition (whether w, b, p act on a sub-section is a hypothesis).
- **L3-6 (minor, hypothesis).** Detail scrolling inside an opened activity entry taller than `height - 2` (about 1300 characters at 80 columns) cannot be reached (CodeRabbit follow-up, open). A menu collision outside the tested combinations throws an uncaught `IllegalStateException` out of the key handler. TE-120's joined inverse block is fixed for `Kind.PLAN` only; the epic, ended and overview menus still draw below the inverse row (`TuiLayout.rowLines:628`).
- **L3-7 (minor, checked).** `PlanViewLevel.closeRow` (`:308`) and `EpicViewLevel.closeRow` (`:298`) have no production caller (`git grep closeRow 809ff2d8 -- pm-operator/src/main`: the two definitions only); `operator.plan.keys.details` and `operator.epic.keys.open|actions|project` have no Java reference (leaf-only).
- **L3-8 (hypothesis).** A char-26 Ctrl+Z on a real tty may race with the SIGTSTP path; `WorkerActivityLevel.rows` computes `entryKey` per entry at every poll, a possible O(n²) cost on a large journal.

## Cross-cutting checks

- **Scope (leaf, checked by the leaf).** Outside `pm-operator` and `doc/design`: `doc/Traceability.adoc` and eight `pm-api` message catalogues (`operator`, `overview`, `plan_view`, `system`; en, de). No Java, wire or IPC change in `pm-api`, `pm-relay` or `pm-exec`. `git diff 097c9a9c 809ff2d8 -- pm-api pm-relay pm-exec` shows only those catalogues; no PLAN-30 content was reverted. The Harness Integration Table and `doc/specification` are untouched.
- **Review threads (orchestrator).** 20 of 20 resolved. Sourcery refused the PR (2,926 lines over its 2,500 limit); CodeRabbit reviewed.
- **Open-for-the-running-plans overlap (leaf).** PLAN-29 (high): #902 split `OverviewFullScreenApp.buildScreen` into `visibleRowsWithStatus` and `currentMenu`, added `TuiLayout.body`/`pinnedLines`, changed `TuiLayout.render` signatures and gave `TuiScreen` a `filterEditing` component, so PLAN-29 D1 and D5 land on the same code and every `new TuiScreen(...)` changes; `overview.*.properties` and `15-overview.adoc` are shared. PLAN-23 (medium): `TuiScreenDriver` (the width check moved, `run` gained `readInput`), `TuiLayout`, `ChoicePrompt` (+2 lines), `operator.*.properties`, the `SystemLevel` footer. Both plans rebase onto `809ff2d8`.

## Conformance to the Project's Own Rules

- Landing facts: `merge_state=merged`, `cleanup_owed=false`, `unresolved_review_threads=0`, `sonar_open_new_issues=0` and gate `ok` (the lane's value, not re-read), new-code coverage 84.8% (the lane's value).
- The lane's rule check records read-class shell commands instead of the dedicated tools; every write used the write tools; no `gh`, no `javac`. The guard was unenforced on this harness.
- No sub-agent was dispatched by the lane; no restart.

## Metrics and Anomalies

- The lane's quality-gate and module-test runs timed out twice on a `pm-mock-runtime` hang (`PlanViewScenarioTest.emptyActivityDoesNotSeed`) and were retried green without a code change; the cause is not found. `NativeTranscriptIT.statusMatchesRecordedTranscript` depends on the clock (`StatusCommand.renderPlanRow`, the duration fits or drops at 80 columns) and was retried: a pre-existing time-of-day flake, not this plan's.
- Harness `opencode`, model `deepseek-v4.1-flash/high`, executor `0.1.2304`.

## Routing and Merge Behaviour

- Merged through the merge queue as `809ff2d8` (parent `8b1ab34b`), branch and worktree pruned, main checkout updated by the lane. Nothing is owed by the lane.

## Reconciliation Actions

- Row PLAN-22: `pr 902`, `landing landings/PLAN-22.md`, status `running` → `shipped`; the pair archived by `archive-plan`; the inbox message archived.
- Open Defects G13 records the majors L3-1 and L3-2 and the minors above. PLACEMENT: none; waits on the operator's word. PLAN-24 (terminal decisions, holds, start, chat) is held by PLAN-23 and PLAN-27 by the terminal plans; a leftover plan for the terminal keys would be PLAN-27's field (the test guards, TE-269) or one shared leftover plan.
- PLAN-23 and PLAN-29 (running) rebase onto `809ff2d8`; reported in the anchor.
