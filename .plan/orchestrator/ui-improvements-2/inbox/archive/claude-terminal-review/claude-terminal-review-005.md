envelope_version=1
sender_type=plan
sender_id=claude-terminal-review
epic=ui-improvements-2
kind=finding
created=2026-12-14T19:34:55Z

# Finding cluster TC-5: Keys, footers and the help overlay

Source: PLAN-17, `doc/claude_review/ux/terminal-assessment-2026-12.adoc` (walked at `65b6a045`, before PLAN-6 and PLAN-7 landed; written on `5391324c`). The findings table there holds every TE with its state, size, colour mode, language, capture file, design line and evidence; the captures stay on the operator's machine (`.plan/temp/terminal-review/caps/` of the PLAN-17 worktree, moved to the main checkout's `.plan/temp/`).

**Findings (21):** TE-100 (major), TE-101 (major), TE-102 (major), TE-103 (major); minor and polish: TE-104, TE-105, TE-106, TE-107, TE-108, TE-109, TE-110, TE-111, TE-112, TE-113, TE-114, TE-115, TE-116, TE-117, TE-118, TE-119, TE-120.

**What a person sees.** In the plan view the physical `←` pops the level, or leaves the view, while the footer says `close`; the epic view advertises `← close` and binds none (shared root R3). Mnemonic collisions silently drop menu entries. The help overlay lists bare keys with no act. `S` and `R` are unbound on the explorer and the epic level; `/` leaves the alternate screen and `Esc` does not cancel it.

**The agreed design.** The agreed design, section _The Other Levels_ and the overview's keys: `Esc` `←` `h` one level back everywhere and never _close_; `→` `l` `Enter` open, never toggle; `E` `R` `S` on every level; footers from the registry only; the help overlay names each key with its act; `/` inside the view.

**Proposed deliverables (one plan, 6 deliverables).** Every deliverable is test-first: the named test fails at the head the plan starts from and passes with the change; screens are proved by `ScreenCaptureIT` capture lines at 80×24, 120×40 and 200×50 in `en` and `de` (and 80×24 `NO_COLOR`, ASCII, `TERM=dumb` where the cluster touches degradation), read in the landing report.
1. Back is back. Done when: a key test per level asserts `←` and `h` go one level back and no footer says _close_ (TE-100, TE-101, TE-109, TE-114 with the epic's §E item 2).
2. Footers from the registry. Done when: the plan and epic levels' hand-built footers removed; the registry guard's test tests the registry (with TC-10's TE-269).
3. No silent mnemonic drop. Done when: a test fails on any menu whose mnemonics collide in `en` or `de` (TE-102, TE-106).
4. The help overlay. Done when: a capture of `?` on every level shows each key with its act (TE-103).
5. Keys on every level, open never toggles. Done when: tests for `E`/`R`/`S`/`r` on the explorer and the epic level and for `→`/`Enter` (TE-104, TE-108).
6. `/` inside the view, `Ctrl+Z`. Done when: the filter field drawn in the view with `Esc` cancelling; `fg` redraws after `Ctrl+Z` (TE-105, TE-107).

**Expected surface** (from the register, swept against the tree at `5391324c`; new files marked):
- `doc/design/terminal-client/02-levels.adoc`
- `doc/design/terminal-client/15-overview.adoc`
- `pm-api/src/main/resources/messages/operator.de.properties`
- `pm-api/src/main/resources/messages/operator.en.properties`
- `pm-operator/src/main/java/de/planmarshall/operator/epicview/EpicViewLevel.java`
- `pm-operator/src/main/java/de/planmarshall/operator/overview/OverviewFullScreenApp.java`
- `pm-operator/src/main/java/de/planmarshall/operator/planview/PlanViewLevel.java`
- `pm-operator/src/main/java/de/planmarshall/operator/planview/WorkerActivityLevel.java`
- `pm-operator/src/main/java/de/planmarshall/operator/projects/ProjectsExplorerActions.java`
- `pm-operator/src/main/java/de/planmarshall/operator/tui/TuiKeyRegistry.java`
- `pm-operator/src/main/java/de/planmarshall/operator/tui/TuiLayout.java`
- `pm-operator/src/main/java/de/planmarshall/operator/tui/TuiScreenDriver.java`
- `pm-operator/src/main/java/de/planmarshall/operator/tui/TuiViewStack.java`
- `pm-operator/src/test/java/de/planmarshall/operator/actions/ActionsCatalogueTest.java`
- `pm-operator/src/test/java/de/planmarshall/operator/tui/TuiKeyRegistryTest.java`
- `pm-operator/src/test/java/de/planmarshall/operator/tui/TuiScreenDriverTest.java`

**Order.** With or after TC-4 (the overview's new keys).

**Not in this cluster.** Findings held elsewhere are cross-referenced in the document's section "Findings and Parts to Clusters" and not filed again.
