envelope_version=1
sender_type=plan
sender_id=rb-2-web-keyboard-shortcuts
epic=ui-improvements-2
kind=landing
created=2026-12-21T22:16:06Z

```landing-facts
schema=landing-facts/1
plan_id=rb-2-web-keyboard-shortcuts
epic=ui-improvements-2
pr=#914
merge_state=merged
cleanup_owed=false
deliverables_total=8
deliverables_done=8
total_tokens=unknown
harness=antigravity
model=unknown
effort=unknown
plugin_version=0.1.0
executor_version=0.1.2304
steps=setup:done,implement:done,build-gate:done,self-review:clear,pr:done,reviews:done,merge:done
unresolved_review_threads=0
review_body_findings_total=0
review_body_findings_handled=0
sonar_open_new_issues=0
step.sonar-roundtrip.open_issue_rules=none
step.sonar-roundtrip.quality_gate_status=ok
```

guard: none on this harness (unenforced)
merge commit: `eaa8b2419e38ff23001abc9f467c779af9007305` (PR `#914`, branch `feature/2-web-keyboard-shortcuts` removed locally and remotely, `main` pulled to `eaa8b241`).
mailbox: all 3 reads returned `mailbox_state: no_mailbox` (`delivery_state: never_delivered`, `count: 0`) — not an observed empty mailbox.

## 1. Deliverables

All eight deliverables (D1–D8) are **met**. Per-deliverable evidence orders are also recorded in PR `#914`'s **Test evidence** section (survives the squash merge).

- **D1 — Keyboard design (`doc/design/web-app/keyboard.adoc`, `README.adoc`, `navigation.adoc`)** — `order: none` — met; validated via `asciidoc validate` (0 errors, 0 warnings) and `verify-links` (10/10 valid); committed at `3519966b`, updated at `3805e5a4` and `2e8c3108` (`Alt+PageUp/PageDown` pagination).
- **D2 — Scoped registry & tests (`shortcuts.ts`, `shortcuts.test.ts`)** — `order: test-first` — met; failing run at `3519966b` (`maven-2026-12-21-134824.log:1272-1273`, missing `./shortcuts`); passed at `be631f7a`, `3805e5a4`, `2e8c3108`, and `2d12b5d6` (`isStepReserved` `Mod` expansion for `Mod+[`/`Mod+]`).
- **D3 — Move existing handlers + VA-48 / VA-49 / VA-50** — `order: test-first` — met; failing run at `be631f7a` (`maven-2026-12-21-135351.log:1423-1551`, skip link, `/` filter vs palette, VA-49 heading focus, physical `KeyK`); passed at `4ac8040b`, `f615edec` (`TriagePage` frame-containment + `CommandPalette` async `MutationObserver`), `3805e5a4`, `2e8c3108`, and `2d12b5d6` (`[data-testid="plan-error"] .error-state__title`).
- **D4 — Help dialog, hints, palette entry, browser-local toggle, `shortcuts.{en,de}.properties`** — `order: test-first` — met; failing run at `4ac8040b` (`maven-2026-12-21-140217.log:1411-1744`); passed at `369105c5`, `3805e5a4`, and `2e8c3108` (`MessageCatalogue.SUPPORTED_AREAS` + `MessageCatalogueTest.shouldServeTheShortcutsArea`).
- **D5 — Core lens acts (`g 1`–`g 8`, `c`, `Mod+Enter`, `1`–`9` UX-P-06, `Alt+PageUp/PageDown`)** — `order: test-first` — met; failing run at `369105c5` (`maven-2026-12-21-141035.log`); passed at `3fc2beb3`, `3805e5a4`, and `2e8c3108` (pagination moved from `Alt+ArrowLeft/Right` to `Alt+PageUp/PageDown` with `Alt+ArrowLeft/Right` reserved; `SettingsView` `disabledReason` focusable `aria-disabled="true"` Save buttons).
- **D6 — E2E workday path & Q7 single-Escape guard (`pm-web-e2e/tests/keyboard.spec.js`, `chrome.spec.js`)** — `order: none` — met; first run at `dd292584` (`maven-2026-12-21-152453.log`, 5 failed: `chrome.spec.js:374` VA-48, `chrome.spec.js:522` Tab walk, `column-window.spec.js:320` x2 `TriagePage` multi-instance, `keyboard.spec.js:68` testid); second run (`maven-2026-12-21-153735.log`, 2 failed: `chrome.spec.js:376` top-bar hydration race, `keyboard.spec.js:87` async `EpicView` heading focus); passed at `8887546e` (`maven-2026-12-21-155121.log`, 343 passed, 75 skipped, 0 failed), `3805e5a4` (`maven-2026-12-21-170045.log`, 343/343), and `2e8c3108` (`maven-2026-12-21-181410.log`, 343/343).
- **D7 — Machine chip focus ring, `Chip` `aria-describedby` order, `TopBar.test.ts` `.sr-only`, `routeTitles.test.ts` (PLAN-8)** — `order: test-first` (chip ring, `Chip` order) / `order: mutation-after` (`.sr-only`, `routeTitles.test.ts`) — met; test-first failing run at `369105c5` (`maven-2026-12-21-141035.log:1499-1514,1677-1695`); mutation-after failing run at `3805e5a4` (`maven-2026-12-21-165550.log:2204-2248`); visually verified unclipped chip screenshots at 1440, 1024, 390 px (`.plan/temp/playwright-mcp/d7-chip-{1440,1024,390}.png`, captured before worktree removal).
- **D8 — `Tabs` focus-ring room/resize scroll + `ActionBar` host-scoped restore (PLAN-9)** — `order: test-first` (D8b resize scroll) / `order: mutation-after` (D8a padding/scroll-padding, D8c host restore) — met; D8b failing run at `369105c5` (`maven-2026-12-21-141035.log:1699-1708`); D8a & D8c mutation-after failing run at `3805e5a4` (`maven-2026-12-21-165550.log:2250-2296`); passed at `dd292584`, `3805e5a4`, `2e8c3108`, and `2d12b5d6` (`scrollActiveTabHorizontally` uses `host.scrollLeft` on resize/`loadingdone`). **D8(a) 6 `Tabs` call sites:** `PlanView`, `EpicView`, `ProjectExplorerView`, `SettingsView`, `CleanupView`, `GitSourceIntakeModal`.

**Per-head test runs:**
- `8887546e`: Java 6 modules 6,700/6,700 (`maven-2026-12-21-160041.log`); e2e 343 passed, 75 skipped, 0 failed (`maven-2026-12-21-155121.log`).
- `3805e5a4`: Java 6 modules 6,700/6,700 (`maven-2026-12-21-172016.log`); `pm-web-app,pm-web-e2e` green (`cd47c924c8754968ab25d237b97aefc6.log`); e2e 343 passed, 75 skipped, 0 failed (`maven-2026-12-21-170045.log`).
- `2e8c3108`: `pm-api` 1,643/1,643 (`maven-2026-12-21-175745.log`); `pm-web-app -am` green (`32efe23924444f79b816c877f804b2dc.log`); e2e 343 passed, 75 skipped, 0 failed (`maven-2026-12-21-181410.log`).
- `46d2c5f1` (merged `origin/main` `9d6a38cf`): local `verify -Ppre-commit` timed out at 1500s under load (2,873 surefire passed, 0 failed; `maven-2026-12-21-182425.log`); GitHub CI 21/21 green (`50868735843`, `50868735689`, `50868735010`).
- `29345986` (operator-requested `PmConsole`/`TuiInputTest` flake fix): local `verify -Ppre-commit -pl pm-operator` green (`3867/3867`, `maven-2026-12-21-193148.log`); GitHub CI 21/21 green (`50881999311`, `50881998968`, `50881997776`).
- `2f463ceb` (merged `origin/main` `dc76f1b9`, PLAN-31 `#915`): local `verify -Ppre-commit -pl pm-api,pm-operator` green (`5548/5548`, `38129c39037749d39787248f813a2eaf.log`); GitHub CI 21/21 green (`50884734294`, `50884734238`, `50884733402`).
- `2d12b5d6` (3 CodeRabbit fixes): local `verify -Ppre-commit -pl pm-web-app` green (`58039cc8c7684cc3b459f97fc1e0d1ab.log`); GitHub CI 20/21 green (`quarkus-alignment` hit transient Maven Central HTTP 429 on `quarkus-bom-3.40.1.pom`).
- `14735bf0` (merged ledger-only `origin/main` `712b4160`, `#916`): GitHub CI 21/21 green (`50895039887`, `50895039495`, `50895038109`).
- `ea750528` (operator-requested `ProjectsFullScreenTest` flake fix): local `verify -Ppre-commit -pl pm-api,pm-operator` green (`5548/5548`, `a2569a044265466bb15a69105d50be14.log`); GitHub CI 21/21 green (`50904156839`, `50904156768`, `50904156197` after rerun).

## 2. Personas and skills

- Personas applied: `plan-marshall:persona-documenter` (D1), `plan-marshall:persona-implementer` (D2–D5, D7–D8, flake fixes), `plan-marshall:persona-integration-tester` (D6), `plan-marshall:persona-code-reviewer` (self-review rounds 1–2 and PR comment triage).
- Declared skills loaded: `pm-documents:ref-asciidoc` (D1), `pm-dev-frontend:javascript` (D2–D8), `pm-dev-frontend:jest-testing` (D2–D5, D7–D8), `pm-dev-frontend:css` (D7–D8).
- skills added: `svelte-core-bestpractices`, `modern-web-guidance`, reason: operator standing rule 2026-11-29. Guides applied: `overflow-clipping-control`, `ime-safe-enter-submit` (`accessibility` was stored outside the repo and therefore not read).

## 3. Hypotheses

- Catalogue file `pm-api/src/main/resources/messages/shortcuts.{en,de}.properties` — **confirmed** (and registered in `MessageCatalogue.SUPPORTED_AREAS` in `2e8c3108` with `MessageCatalogueTest.shouldServeTheShortcutsArea`).
- VA-48 (`/` filter vs palette), VA-49 (palette heading focus including async skeleton), VA-50 (skip link), VA-51 (SC 2.1.4 single-key toggle) — **corroborated** and implemented.
- **Product requirement lead:** `plan-marshall-documentation` owns the D1 choices recorded for `navigation.adoc:236-258`:
  - `Ctrl+←/→` = **bound**
  - `[`/`]` = **bound**
  - `j`/`k` = **amended away**
- **D3 key-handler sweep list:**
  - **Moved:** `CommandPalette.svelte:382`, `FilterInput.svelte:68`, `Dialog.svelte:230`, `ActMenu.svelte:186`, `ObjectPage.svelte:186`, `WizardPage.svelte:112`, `TriagePage.svelte:514`, `GapStrip.svelte:148`, `ProcessDesigner.svelte:1705,1741` (`Alt+O`), `PlanView.svelte:1582` (`Alt+O`), `DecisionView.svelte:1928` (`Enter`).
  - **Stays (explicit spec instruction):** `ChatPanel.svelte:85` (`Escape`).
  - **Stays (element-level widget keys):** `Tabs.svelte:139`, `BlockPalette.svelte:217,226`, `Chat.svelte:613`, `ChatPanel.svelte:171`, `OutlineTree.svelte:321`, `FlowRail.svelte:237`, `SegmentedControl.svelte:89`, `Compose.svelte:166`, `NumberField.svelte:252`, `ModelsChoice.svelte:418`, `TextField`/`TextArea`/`SecretField`/`CodeField` forwarded props, `CheckField.svelte:84`, `RadioGroup.svelte:141`, `ActMenu.svelte:198`, `FilterInput.svelte:87`, `ProcessDesigner.svelte:1716,2950`, `ProjectExplorerView.svelte:984`, `RecipeReadyView.svelte:105,117`, `StartView.svelte:1415,1425,1447,1478,1508`, `DemoFormFixture.svelte:92,113`, `CommandPalette.svelte:396`. Non-key hits: `ProcessDesigner.svelte:2813` (`onclick`), `ReportsView.svelte:1146` (`onresize`).

## 4. Findings

- **Self-review Round 1 (`9f2c4e39-9f26-4636-ae38-2ea356ec30c7`):** 13 findings (4 major, 4 medium, 3 minor, 2 trivial); fixed in `3805e5a4`.
- **Self-review Round 2:** D1–D8 all `met`, 0 major, 0 medium, 0 regressions.
- **SonarCloud on `3805e5a4`:** 6 code smells in `shortcuts.ts` (`S7755`, `S3358`, `S7747`, 3× `S3776`) — fixed in `2e8c3108`; all subsequent heads confirmed `0` open issues, `0` hotspots, gate `OK` (`88.0%` coverage, `0.0%` duplication at `14735bf0`/`ea750528`).
- **CodeRabbit review on `3805e5a4`:** 17 inline threads + 1 architecture finding (`modal-isolation` / `palette.escape`) — all fixed in `2e8c3108`, replied, and resolved.
- **CodeRabbit auto-review on `2f463ceb`:** 3 inline threads (`PRRT_kwDOVBOtss7HMdnf` `Mod` reservation expansion, `PRRT_kwDOVBOtss7HMdnn` `Tabs` horizontal-only resize scroll, `PRRT_kwDOVBOtss7HMdnv` `plan-error` title focus) — all fixed in `2d12b5d6`, replied, and resolved.
- **Merge-queue dequeue #1 (`46d2c5f1`, run `50873888606`):** `TuiInputTest.filterBackspaceRemovesSupplementaryCharacterWhole` failed with `IllegalStateException: Terminal has been closed` thrown by an unjoined `pm-console-sse` daemon thread (`PmConsole.printReconnected:1295`) from `PmConsoleBehaviourTest`/`PmConsoleEventsTest`/`PmConsoleTest`. Fixed at operator request in `29345986` (`PmConsole.stopAndJoin`, `printAboveIfOpen`, post-stop guards in `followEventStream` and `refreshBadgesNow`, updated teardowns, regression test).
- **Merge-queue dequeue #2 (`14735bf0`, run `50898093392`):** `ProjectsFullScreenTest.notReadyProjectActions:287` failed due to a torn mid-frame read on `VirtualScreenTerminal`. Fixed at operator request in `ea750528` (`awaitScreen` across all seven screen/menu assertions).
- **Transient CI issues resolved:** Maven Central HTTP 429 on `quarkus-bom-3.40.1.pom` at `2d12b5d6` (passed on `14735bf0`); `native-image` PTY flake `TuiCapabilityIT.rolesReachTheViews:584` on `ea750528` run `50904156197` (passed on rerun in 732s).

## 5. Reviewers

- **`coderabbit` (required, `quota_limited: true`, `review_complete_after_handling: true`):** reviewed `3805e5a4` (17 inline + 1 architecture finding, all handled in `2e8c3108`) and auto-reviewed `2f463ceb` (3 inline findings, all handled in `2d12b5d6`). Final `review-gate` on `ea750528`: `merge_allowed: true`, `reason: all_handled`, `unresolved_review_threads: 0`, `review_body_findings_total: 0`, `review_body_findings_handled: 0`.
- **`sourcery` (optional, `quota_limited: true`, `review_complete_after_handling: false`):** refused on `3805e5a4` (`3,518` changed lines > `2,500` OSS limit).

## 6. Operator questions

1. **After merge-queue dequeue #1 (`46d2c5f1`, `TuiInputTest`):** options `["(Recommended) Re-enqueue PR #914 into the merge queue now (same head 46d2c5f1)", "Stop here and leave PR #914 open for manual investigation of TuiInputTest"]` — operator responded with free text: `"analyze and fix the flakiness"` (executed in `29345986`).
2. **After merge-queue dequeue #2 (`14735bf0`, `ProjectsFullScreenTest`):** options `["(Recommended) Re-enqueue PR #914 into the merge queue now (same head 14735bf0)", "Analyze and fix ProjectsFullScreenTest.notReadyProjectActions flakiness too", "Stop here and leave PR #914 open"]` — operator selected `"Analyze and fix ProjectsFullScreenTest.notReadyProjectActions flakiness too"` (executed in `ea750528`).

## 7. Rule check

- `guard: none on this harness (unenforced)`
- `spec_source: ledger_worktree`
- `executor-skew: match` (`0.1.2304` vs `0.1.2304`)
- Searches used `rg` via shell because this harness does not expose a dedicated Grep tool.
- All 3 mailbox reads returned `mailbox_state: no_mailbox`.
- PR `#914` was pushed and merged through the GitHub merge queue (`eaa8b2419e38ff23001abc9f467c779af9007305`), worktree removed without force, local & remote feature refs pruned, and `main` updated via `switch-and-pull`.

## 8. Build server

- Setup preflight: `ready`.
- Routed `daemon_longpoll` builds succeeded across `pm-api`, `pm-operator`, `pm-web-app`, and `pm-web-e2e`.
- Fallbacks / retries:
  - `3805e5a4` `quality-gate`: launch-fault retry (`execution_failed`, job `b0a4af2237ea4638b1581d4b0ade3c57`, 0s) → retried once `in_process` (6 Java modules passed 6,700/6,700; timed out at 900s in `pm-web-app`, then `pm-web-app,pm-web-e2e` passed via `daemon_longpoll` `cd47c924c8754968ab25d237b97aefc6.log`).
  - `46d2c5f1` `quality-gate`: `daemon_longpoll` timed out at 1500s under heavy machine load (2,873 surefire passed, 0 failed; `maven-2026-12-21-182425.log`); GitHub CI passed 21/21.
  - `2f463ceb`: initial `-pl pm-operator` run without `-am` failed on 5 new `pm-api` catalogue keys brought in from `origin/main` `dc76f1b9`; re-ran `-pl pm-api,pm-operator` and passed 5,548/5,548 (`38129c39037749d39787248f813a2eaf.log`).

## 9. Residue

- `CommandPalette` same-route `h1` edge (when opening a different object on the same route, the existing `h1` is focused immediately before the new record loads).
- D3/D5 per-key unit tests beyond `Mod+K`/`/`/`?`/`coreShortcuts.test.ts` (covered end-to-end by `keyboard.spec.js`).
- PR `#914` description body still names `Alt+ArrowLeft/Right` in two places from before commit `2e8c3108` moved pagination to `Alt+PageUp/PageDown` (docs, code, and tests are all updated).
- `TuiCapabilityIT.rolesReachTheViews:584` (`no unselected row holds !`) flaked once on `native-image` run `50904156197` and passed on rerun (732s); candidate follow-up for `pm-operator` IT stability.
