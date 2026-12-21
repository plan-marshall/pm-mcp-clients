# Landing Analysis: PLAN-29 — Terminal overview rows minors

epic: ui-improvements-2
workstream: WS-04
pr: #905 (merge commit `685ef660`, 49 files, +1650 −271), merged 2026-12-21T01:45:14Z through the merge queue

> Landing record for one shipped plan, analysed 2026-12-21 on the operator's word ("analyze, land and emit"), from the inbox message `rb-29-terminal-overview-rows-minors-001` (kind `landing`, a lead, corroborated below against git and the PR) and one read-only three-layer leaf. The orchestrator re-read the main points at `685ef660`; what it did not re-read is marked leaf-only or hypothesis. Sonar was not re-read: the connector is down, so `sonar_open_new_issues=0` with quality gate `ok` is the lane's own value. GraphQL read by the orchestrator: 3 review threads, 0 unresolved; CodeRabbit reviewed `25b92c8a`, `2ee9f2c8`, `874fd1cd` and `f8ccad67`; the merge head `9f064c70` has no CodeRabbit review (CI state SUCCESS).

## Deliverable Fidelity vs Spec

The lane counts 5 of 5 deliverables done. Four hold. D2 is met on paper and changes nothing the person can see (L3-1).

| Deliverable (spec) | Verdict | Evidence |
|--------------------|---------|----------|
| D1 — Refusals stay in view (TE-61) | met | `buildScreen` hands the note to a new `TuiScreen.status` component; `TuiLayout.render` reserves one body line above the footer rule. `OverviewStatusRowTest` builds 60 plans at 80x24, 120x40, 200x50 with selection 0, 30, 59 and asserts the title inside the body frame; removing the reservation turns it red. The next-key clearing is old code, unchanged (leaf). It asserts the 25-character title only, and only for `not_found`. |
| D2 — Short kind word in the need cell (TE-72) | met on paper, no production effect | `ShortNeedKindTest` is sound (`@EnumSource` over all 13 `NeedsOperatorKind` values, expected value read from the catalogue, red when the method is reverted). But `OverviewFormatting.shortNeedsItemKind` (`:383`) has **no production caller**: `git grep` at `685ef660` finds the definition and the test only (checked). The need cell is drawn by `needText`, which used the short key before the PR, and `NeedColumnsTest` from #897 already expects `! steht` and `! stalled`. The two keys the PR added (`waiver`, `stalled`) read the same as the long words. TE-72 should have been recorded "no longer holds". |
| D3 — German columns in the printed forms (TE-73) | met at function level | `printedNeedsColumns` and `StatusCommand.statusColumns` size the columns once from the widest value; `Abschluss fehlgeschlagen` exists at `overview.de.properties:22` (the finding's `Landen fehlgeschlagen` is gone since PLAN-26, rename recorded by the lane). Production still passes 80 (`NeedsCommand:146`, `StatusCommand:209`) or 78 (`EpicCommand:153`) (checked), so the 120-column tests and captures exercise a width no command prints at (L3-2). |
| D4 — The selection marker is not the running glyph (TE-74) | met | `Glyphs.SELECTION` (`›`, ASCII `>`) is the cursor (`TuiLayout:99`, checked); no cursor use of `Glyphs.RUNNING` remains; mockups 15, 16, 17, 19, 24, 25 updated; `SelectionMarkerTest` builds the state-glyph set from the real tables and goes red when the cursor is reverted. |
| D5 — Scroll indicators with a direction (TE-76) | met | `{count} more above` / `below`, `{count} weitere oben` / `unten`, arrow forms below the fitting width (`TuiLayout.indicator`, `:1024-1033`, leaf). `ScrollIndicatorTest` goes red on the old text. The arrow branch is dead in production (L3-4). |

## Three-Layer Analysis

### Layer 1 — Specified

- **L1-1 (spec defect).** TE-72 was written from a view of the need cell that the code no longer matched at the base; the spec did not ask the lane to verify first and record "no longer holds". The lane followed "verify first" in its report and still counted it confirmed.
- **L1-2 (spec defect, disclosed by the lane).** The Expected Surface marks `03-dialogues.adoc` read-only (PLAN-26 amends it), yet D4 and D5 require the selection-marker and arrow rows to be stated there. The lane edited three hunks of the glyph table; lines 99-110 (the `harness.blocked` and `store.unavailable` keys PLAN-22 cites) are untouched (leaf).

### Layer 2 — Implemented

- **TuiScreen** gained a `status` record component; every constructor changed. `ProjectsOverviewLevel`, `EpicCommand` and `pm-mock-runtime` (`running-work.json`, +148, a new state `work.twenty-running`, `IntentScenarioTest` 44 → 45 states) are outside the Expected Surface (leaf).
- **Printed status tree.** Plan titles are now cut at `min(30, titleWidth)`; `OverviewCommandTest` assertions were loosened to match (`Console history of answers` became `Console history of a`) and the report does not say so (leaf). Project details are fetched for all projects before the first line prints (leaf).
- **Catalogues.** `operator.en/de.properties` were in the Expected Surface and are untouched; the work is in `overview.*.properties` (13 short keys each, complete in both languages). No duplicate key was added; the one duplicate, `operator.overview.keys.project` in `operator.*.properties:435` and `overview.*.properties:244`, is older than the PR (leaf scan).
- **Rebase.** `git diff 883a518b 685ef660` removes no #902 or #903 hunk, and the tests that stated the old texts were updated (leaf).

### Layer 3 — Correct

- **L3-1 (major).** D2 changes only a method nothing calls, and the test proves that dead method. The report calls TE-72 "confirmed at `8b78bebe`" because the method used the short key for one kind; the drawn need cell never went through it. Besides, the test bounds the word at 12 cells while the cell is `"! " + word`, so the true limit is 10; the count form `! 3 · word` is untested (leaf).
- **L3-2 (major, a claim the code does not carry).** The report cites "needs rows at 120x40" captures and `PrintedWideColumnsTest.needsRowsAlignAt120Columns`. Production never prints at 120 (checked), so the 120-column evidence is function-level and a terminal wider than 80 still prints the 80-column layout. The spec's "at 80 and 120" is met only for 80. In the same two test classes `assertEquals(80 - maxCommand, commandStart)` and its 120 twin compare test-local variables and cannot fail; the per-row substring assertions can (leaf).
- **L3-3 (minor).** The act cell is omitted when number and command leave no room: not in the spec, the lane's answer to a CodeRabbit finding, documented in the Javadoc; it is part of the 874fd1cd..9f064c70 delta that CodeRabbit never saw (`OverviewFormatting` +67 −35, `PrintedWideColumnsTest` +25, leaf). The lane's report names `874fd1cd` as the last reviewed head; GraphQL shows a CodeRabbit review at `f8ccad67` too, so the unreviewed delta is smaller than the lane says and was not measured by the orchestrator.
- **L3-4 (minor).** The arrow branch of the scroll indicators is unreachable in production: every full-screen check uses `TuiLayout.MIN_COLUMNS = 60` and `needed(View)` is a constant (G14 item 4); the longest German text is about 20 cells (leaf). The spec asked for it; the test reaches it at width 12.
- **L3-5 (minor).** The status row carries no colour role (hypothesis); a status is dropped when `bodyHeight <= 1`, unreachable at `MIN_ROWS` 20.
- **L3-6 (minor, design).** The marker `›` equals the prompt chevron (the spec allows it); ASCII `v` is shared by the expanded-node glyph and the scroll-below arrow, and the glyph table lists both (leaf).

## Cross-cutting checks

- **Scope (leaf).** Outside the Expected Surface: `pm-mock-runtime` (scenario and its test), `TuiScreen`, `ProjectsOverviewLevel`, `EpicCommand`, five mockups, `03-dialogues.adoc`; about 25 test files and two transcripts were touched for the marker and the columns. Listed and untouched: `operator.en/de.properties`, `RowLayout`.
- **Review threads (orchestrator).** 3 of 3 resolved, 0 unresolved. Sourcery refused on quota (not required). CodeRabbit is the required reviewer; the review gate at the merge head reported `all_handled` (the lane's value).
- **Interaction with the open leftovers.** G14 item 4 (`needed(view)` constant) makes L3-4 permanent until it is fixed; PLAN-25 D3 uses `needed(view)`. PLAN-22's G13 item 2 (the English `o` duplicate) is not touched by this PR.

## Conformance to the Project's Own Rules

- Landing facts: `merge_state=merged`, `cleanup_owed=false`, `unresolved_review_threads=0`, `sonar_open_new_issues=0` and gate `ok` (the lane's value, not re-read).
- The lane's rule check records read-class shell commands (`grep`, `head`, `tail`) and one `--timeout 330` bound that expired; every edit used the write tools. The guard was unenforced on this harness.
- No sub-agent was dispatched by the lane.

## Metrics and Anomalies

- Flakes retried green without a code change: `ChoicePromptTest.workingWaitInterruptAttributes` (CI build 25), a native-image wrapper download failure, `ProjectsFullScreenTest.filtersGroups` twice locally, `TuiCapabilityIT.rolesReachTheViews` once (a `✗ reconnecting` header race). One `test-compile` ran as `in_process_fallback` (`degraded`, `unreachable`).
- Five Sonar findings were fixed in the branch (S8786 twice, S1192 twice, S2583, S3457, S3776); the final read is the lane's value.
- Harness `opencode`, model `deepseek-v4.1-flash/high`, executor `0.1.2304`, effort `high`.

## Routing and Merge Behaviour

- Merged through the merge queue as `685ef660` (parent `883a518b`), branch and worktree pruned, main updated by the lane. Nothing is owed by the lane.

## Reconciliation Actions

- Row PLAN-29: `pr 905`, `landing landings/PLAN-29.md`, status `running` → `shipped`; the pair archived by `archive-plan`; the inbox message archived.
- Open Defects G15 records the majors L3-1 and L3-2 and the minors above. PLACEMENT: none; waits on the operator's word (candidates: PLAN-25 has 4 deliverables and room to 8, and is held by the operator; PLAN-27 is at the cap; or the one shared terminal leftover plan that G13 and G14 also wait for).
- PLAN-15 (running, a web plan, #908) must rebase onto `685ef660`; no overlap with this PR was measured.
