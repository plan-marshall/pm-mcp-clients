# Landing Analysis: PLAN-15 — Designer: quiet validation, band, gutter, placing and the phone

epic: ui-improvements-2
workstream: WS-03
pr: #908 (merge commit `0cc30c5e`, 18 files, +2250 −570), merged 2026-12-21T11:50:22Z through the merge queue; #906 (same branch, head `0cd86053`) was closed unmerged after the reviewer's quota refusals

> Landing record for one shipped plan, analysed 2026-12-21 on the operator's word ("analyze, land and emit"), from the inbox message `rb-15-web-designer-text-validation-and-phone-001` (kind `landing`, amended twice, revision 2; a lead, corroborated below against git and the PR) and one read-only three-layer leaf. The orchestrator re-read the main points at `0cc30c5e`; what it did not re-read is marked leaf-only or hypothesis. Sonar was not re-read: the connector is down, so `sonar_open_new_issues=0` with quality gate `ok` is the lane's own value. GraphQL read by the orchestrator: 8 review threads, 0 unresolved.

## Deliverable Fidelity vs Spec

The lane counts 8 of 8 deliverables done. The count holds. The weakness is in what came after the lane's own tests (L3-1).

| Deliverable (spec) | Verdict | Evidence |
|--------------------|---------|----------|
| D1 — Quiet validation | met | one-second debounce restarted by a second key (`ProcessDesigner.svelte:1905-1911`), stale answer dropped by token (`:1978-1985`), no request for equal text (`:1948`), the quiet mode never writes `result` (`:1992-1996`). Tests use fake timers (`ProcessDesigner.test.ts:4073` and the four after it); each turns red when the line it names is removed. No `waitForTimeout` or time-only `setTimeout` in the new tests or `designer.spec.js` (leaf grep). |
| D2 — The gutter | met | one `--designer-line-height` for gutter, text and scroll (`:3329`, `:3666`, `:3678`, `:3710`), `white-space: pre`, gutter lines are bare buttons; unit tests read the style source and the buttons, and `designer.spec.js` measures the computed row step at 1440 and 390. |
| D3 — The band | met | the live region exists before the result and is empty, the toggle carries `aria-expanded`, `close()` returns the focus to the opener (`WorkflowValidationResults.svelte:55-59, 86, 108-118`); the focus test is red when the focus call is removed. |
| D4 — Placing | met | Compare validates against the target first, the baseline is the unit the header names with an exact-level digest, the notes say "replaces" or "creates" (`:2056-2102`, `:3185-3210`); the digest test uses two different digests and is red when the opened unit's digest is used. The drop-after-edit test (`:4445`) has two redundant guards, so removing one leaves it green. |
| D5 — The phone | met | four read-only tabs, the drawer a read-only units list, Outline first with the rail one switch away (`:2888-2912`); the e2e check compares boxes and clicks the preview button, so a null box fails. One assertion cannot fail: `frontmatter-add` is absent on the phone because the text already has frontmatter (`:4595`). |
| D6 — The design and a rendered check | met, not reviewable | the two `.adoc` files carry `#editor`, `#validate`, `#place`, `#phone` and the keys in en and de, pinned literally in `DesignerCatalogueTest`. The nine screenshots under `.plan/temp/` in the main checkout were not opened. |
| D7 — Folded PLAN-13 (a)–(d) | met | (a) `aria-labelledby` on the outline parent row, `toHaveAccessibleName`; (b) `role="group"` on the rail rows; (c) `overflow-wrap`, a CSS-text test plus an e2e overflow check; (d) padding on `.plan-content`, an ancestor with `overflow: hidden`, plus a walk of the rail's ancestors that models only the PlanView and FlowRail stylesheets. The "red under mutation" logs are not in the repository. |
| D8 — Folded PLAN-14 (a)–(e) | met | (a) `closeDrawerAfterAct` after Read, Open and Copy; (b), (c) the 44 px phone rule and the call-target level in force, a fixture with three levels that a first-level regression would fail; (d) the two document sentences; (e) the German tab labels pinned in the catalogue test. The e2e focus ring check fails on a missing element. |

## Three-Layer Analysis

### Layer 1 — Specified

- **L1-1 (none).** The spec and the lane agree on all eight Done-whens; the lane's one asked question (the operator's wait of 90 minutes) was answered by the operator.

### Layer 2 — Implemented

- **The `noticeNeutral` risk (re-read by the orchestrator at `0cc30c5e`).** Every `notice =` assignment in `ProcessDesigner.svelte` resets `noticeNeutral` on the next line (`:901, 984, 1432, 1967, 2006, 2186, 2320, 2380`), and the one that sets it to `true` is the draft-restored note (`:967-968`), which is intended. The risk carried from the PLAN-11 landing is closed.
- **Scope drift, all traced to a deliverable (leaf).** `PlanView.svelte` (D7d), `Tabs.svelte` (`flex: 0 0 auto` and a 4 px inset, a global style change for every Tabs user), `tokens.test.ts` (an allowlist entry), `DesignerCatalogueTest.java`, `FlowRail.test.ts`. No `{@html}`, `innerHTML`, `outerHTML` or `insertAdjacentHTML` in the 18 changed files (leaf grep).
- **Two review rounds on #908.** CodeRabbit reviewed `0cd86053`, `da9b1252` and `ad8f0af6`; its eight inline findings were fixed in `da9b1252` and `b6649944` and the threads resolved. The head `b6649944` carries a quota notice only, no review.

### Layer 3 — Correct

- **L3-1 (major).** About 120 production lines were added after the lane's own tests, in the two review-fix commits, and no test went with them: `da9b1252` (`ProcessDesigner.svelte` and `OutlineTree.svelte`, +86 −31 together) and `b6649944` (`ProcessDesigner.svelte` +35 −2, one file, no test). The behaviours with no test (checked by the orchestrator: no hit for these names in any `*.test.ts`): the cached quiet answer restored into the marks and the `lastValidatedProject` scope (nine uses in the source), `selectPhoneTab` and `applyCursorToTextarea` (the phone Text tab and the pending cursor), `selectLineFromBand` (the phone jump to a finding's line); leaf-only: the OutlineTree `aria-describedby` metadata and `resultProject` as the band's scope label. `b6649944` has no CodeRabbit review.
- **L3-2 (major, main's CI, not PLAN-15's code).** #908 was dequeued twice by flakes of `pm-operator` tests that PLAN-15 does not touch, and the next pull request will meet them. (1) `PmConsoleBehaviourTest.aReconnectReadsTheState` (`:304-310`) counts down on the title write, then `console.stop(); thread.interrupt()` and closes the `DumbTerminal` without joining the SSE thread, while `PmConsole.followEventStream` calls `printReconnected(reader)` right after `refreshBadges` (`PmConsole.java:1236-1240`, `reader.printAbove` at `:1295`, all checked). Interrupt does not stop a thread that is not blocked, so it writes to a closed terminal; CI run `50768921967` shows `IllegalStateException: Terminal has been closed` through `printReconnected:1295`, reported under `TuiInputTest.filterBackspaceRemovesSupplementaryCharacterWhole`. The `printReconnected` call came with #903 (PLAN-23, G14). (2) `StartScriptTest.backgroundRunWritesPidFile` calls `destroy()` without `waitFor` (`:111-114`), the stub's child `sleep` outlives its shell, and JUnit's `@TempDir` cleanup fails (`DirectoryNotEmptyException`, CI run `50788048752`; which file races is a hypothesis). Both are leaf-read; the log lines were read by the leaf.
- **L3-3 (minor).** Tests that cannot fail or are weak: the `frontmatter-add` absence (`:4595`), the two redundant guards of the Compare drop test (`:4445`), the e2e gutter test measuring rows 1–2 only, the head stacking and phone note wording unasserted, the quiet branch's restore of `lastValidatedResult` untested (part of L3-1).
- **L3-4 (minor).** `aria-controls="validation-body"` points at a node that is absent while the band is closed (`WorkflowValidationResults.svelte:113` against `:122`); the band's `open` state persists across results (the lane's own optional item); a new horizontal scrollbar of the textarea could shorten it against the gutter's `scrollTop` sync at the bottom (hypothesis); `Tabs.svelte`'s global style change has a wider blast radius than the plan.

## Cross-cutting checks

- **Review threads (orchestrator).** 8 of 8 resolved, 0 unresolved. Sourcery refused the line limit (2,641 > 2,500); CodeRabbit is the required reviewer and reviewed `0cd86053`, `da9b1252`, `ad8f0af6`; review gate at the merge head `all_handled` (the lane's value).
- **Residue for the runtime owner (the lane's).** Expected-absence enforcement at commit for a creates-new placement is recorded in the PR comment `7904952510`, not staged.
- **Interaction with the open leftovers.** G14 item 3 and G16's second item are both about tests that cannot be trusted; the three terminal plans (PLAN-24, 25, 27) are where terminal test fixes live. PLAN-25 (#910, running) is a `pm-operator` change and will meet the two flakes in its queue run.

## Conformance to the Project's Own Rules

- Landing facts: `merge_state=merged`, `cleanup_owed=false`, `unresolved_review_threads=0`, `sonar_open_new_issues=0` and gate `ok` (the lane's value, not re-read).
- The lane's rule check records shell reads and heredoc writes where the project asks for the file tools (all under `.plan/temp/`); the guard was unenforced on this harness. The lane asked the operator three times about the dequeue and followed the answers.
- One reviewer subagent ran two read-only rounds.

## Metrics and Anomalies

- #906 was closed after three CodeRabbit refusals and the retry after 90 minutes, then reopened as #908 at the same head; CodeRabbit then reviewed. The merge queue dequeued #908 twice (L3-2) and merged it on the third enqueue.
- Harness `opencode`, model `deepseek-v4.1-flash/high`, executor `0.1.2304`, effort `high`. One routed build fell back in-process after the build server's socket disappeared.

## Routing and Merge Behaviour

- Merged through the merge queue as `0cc30c5e` (parent `acade92d`), branch and worktree removed, main updated by the lane. Nothing is owed by the lane.

## Reconciliation Actions

- Row PLAN-15: `pr 908`, `landing landings/PLAN-15.md`, status `running` → `shipped`; the pair archived by `archive-plan`; the inbox message archived (it was kept live while the plan ran).
- Open Defects G16 records the two majors and the minors above. PLACEMENT: none; waits on the operator's word (candidates: the missing tests of L3-1 into PLAN-2, which now has its dependency shipped but is at the cap of 8, or one shared web leftover plan with G8 and G10 items 3 and 4; the two flakes of L3-2 as a small `pm-operator` test fix, which PLAN-25's queue run may need first).
- PLAN-2 (`web-keyboard-shortcuts`) loses its edge on PLAN-15.
