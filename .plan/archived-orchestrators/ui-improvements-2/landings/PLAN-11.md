# Landing Analysis: PLAN-11 — Web colour and the German interface

epic: ui-improvements-2
workstream: WS-03
pr: #899 (merge commit `fc6bf93a`, head `b254dbfa`, 95 files, +1253 −398), merged 2026-12-20 through the merge queue

> Landing record for one shipped plan, analysed 2026-12-20 on the operator's word ("analyze"), from the inbox message `rb-11-web-colour-and-german-001` (kind `landing`, a lead, corroborated below against git and the PR) and one read-only three-layer leaf over the merged diff. Every point recorded as checked was re-read by the orchestrator at `fc6bf93a`; the rest is marked leaf-only. The lane's `landing-facts` block reads `deliverables_done=8` of 8, `unresolved_review_threads=0`, `sonar_open_new_issues=0`, `total_tokens=unknown`, `plugin_version=unknown`, `harness=opencode`, `model=deepseek-v4.1-flash/high`.

## Deliverable Fidelity vs Spec

| Deliverable (spec) | Verdict | Evidence |
|--------------------|---------|----------|
| D1 — Colour on the right places | met, one leftover | the danger colour sits on a new `.plan__status-icon--danger` span, `plan--error` and the danger conflict text are gone (`EpicDecompositionView.svelte`), the unread count is secondary, `badge*` is replaced by `StatusLabel` in `NodeNarrative` and `PlanView`. Left: `PrAdoptPanel.svelte:123` still carries `badge badge--{screening}`, which no stylesheet defines (L3-3, checked). |
| D2 — Mono face, focus ring, own-words act | met in source, the ring is unproven | the three generic `monospace` rules are fixed, the report title ring is `:focus-visible` only, the own-words act is a secondary left-aligned button. The secret field and the credential entry now use `:focus-visible`, which a text input matches on every focus (L2-2). |
| D3 — German catalogue | met, one regression | `GermanCatalogueTest` pins Closed Lists A, B and C literally and the glossary catalogue-wide over a real merged map, so it is not vacuous; the step label reads `Schritt 2 von 10: Identität` and keeps an unknown step raw. A regression: L3-1. |
| D4 — The runtime's summaries | met | `SettingsView.svelte:1194-1199,1482-1487` shows the summary verbatim under `From the runtime:` / `Von der Runtime:`; tested in both languages. |
| D5 — Bottom bar, Alongside, last used at | met | `hyphens: none` and `overflow-wrap: normal` (`BottomBar.svelte:285-286`), `overview.group.alongside`, `devices.list.last_used_at`; the geometry is evidenced by a screenshot, not a Playwright test. |
| D6 — The browser check | partly evidenced | the 12-combination matrix exists in the primary checkout (`.plan/temp/rb-11-web-colour-and-german/screens/`, 186 PNG; the leaf viewed eight and they match); no capture of the ring on load, none of the empty credentials add act, none of Closed List B headings; several 390 px shots predate the last fix (L2-3). |
| D7 — The retired screen | met, with a behaviour change | `RolesProposeScreen` and its test are gone, the registry test scans `../../..`; because the key was also used by `RolesReview`, a rejected departure now reads `Default` (L3-5). |
| D8 — The credentials entry | met | `CredentialEntry` is rendered in the empty state and reloads on `saved`; the two mutation runs are claimed in the report and could not be read. |

## Three-Layer Analysis

### Layer 1 — Specified

- **L1-1 (spec defect).** D2 says five generic-monospace places; there were three at `fc6bf93a^1` (`LocalChangesDiffPreview`, `NodeNarrative`, `EpicDecompositionView`, checked). The test and the PR text still say five and pad the count with a string check and a base rule that were already true; the deviation is not recorded (L2-1).
- **L1-2 (spec defect).** Closed List B puts `onboard.store.unavailable.title`, a statement, into a list of questions; following it forced L3-1. Two keys with the same English text (`How documents are taken into a plan`) get two German texts in the list, and the new statements are still indirect questions.
- **L1-3 (spec defect).** D2's "the ring is not shown on load" cannot be shown by reading a stylesheet; D7's premise that only the retired screen used `onboard.roles.origin.rejected` was false.

### Layer 2 — Implemented

- **L2-1 (checked).** `monoFace.test.ts:25-27` asserts a `task-meta mono` source string and the base `.mono` rule, both true before the PR; the other assertions carry the fail-first, so the test as a whole can still fail.
- **L2-2 (cannot-fail test, hypothesis).** `SecretField.test.ts` and `CredentialEntry.test.ts` read the CSS text for `:focus-visible`; a text input matches `:focus-visible` on every focus, so the ring on load (`CredentialEntry` focuses its input on mount on a loopback session) is probably still drawn, and no test or measurement shows otherwise. `SecretField.svelte:249` was re-read (`:focus-visible` with the focus ring and a brand border).
- **L2-3.** D6's final state is evidenced only by the recaptured bottom-bar and decision shots; the 390 px settings shots predate `034f56bf` and show `Entscheidunge/n` split (leaf-only), so "seen across the matrix" overstates what the shipped screenshots show.
- **L2-4 (leaf-only).** `SourceList.test.ts` accepts any `--color-text-*` token; the glossary regex of `GermanCatalogueTest` matches whole capitalised words only (`Taskliste` passes); the neutral-notice test covers the restored-draft path, not the other seven reset sites.

### Layer 3 — Correct

- **L3-1 (major, checked).** `onboard.store.unavailable.title` changed from `{store} ist gerade nicht verfügbar` to `Wo diese Maschine ihre Tokens aufbewahrt`, the same title as the choose and check states (`onboarding.de.properties:136,138,140`). The unavailable state no longer says the store is unavailable or which store; the lane edited PLAN-26's pinned test and the transcripts to match. It reverses a deliberate PLAN-26 text in a key the terminal shares.
- **L3-2 (major, hypothesis).** The secret-field ring on load (L2-2).
- **L3-3 (checked).** `badge badge--*` remains at `PrAdoptPanel.svelte:123`; brand-coloured `.notice-text` and a brand `changed` pill remain in `SettingsView`, `WorkControlPanel`, `ProjectExplorerView` and `LanListenerModal` (leaf-only), so D1's "no undefined class" holds only for the named sites.
- **L3-4.** `CredentialEntry` in the empty Credentials tab takes keyboard focus into its input on mount on a loopback session (checked, `CredentialEntry.svelte:18-19`).
- **L3-5.** `RolesReview.svelte:214-217` returns `default` for a rejected departure, so a rejection leaves no visible trace (leaf-only; the lane recorded the deviation).
- **L3-6.** German has two words for "deliverable": `Ergebnisse` (`decomposition.de.properties:43`, `start.de.properties:100`) and `Liefergegenstand` (`reports.de.properties:57`, `intent.de.properties`) (leaf-only); the catalogue test forbids only the English word.
- **L3-7.** `overview.group.without_epic` is still lowercase (`without epic`, checked at `overview.en.properties:12`) beside the sentence-case `alongside` in the same list; `devices.list.this_one` is now unused; retry sentences read `noch einmal` where the list names `Versuche es erneut`, which the test checks for the named keys only.
- **L3-8 (hypothesis, in flight).** PLAN-11 added a `noticeNeutral` flag that every `notice =` assignment in `ProcessDesigner.svelte` must reset (seven sites); PLAN-15 is not merged and rewrites the same file. A new assignment in PLAN-15 that does not reset the flag would show a real error as a calm status. See Open Defects G10.

## Overlap check (the three accepted overlaps)

- PLAN-26 (merged before): PLAN-11 changed two non-`operator.` keys in `operator.de.properties` and `onboard.store.unavailable.title` with `Plan26PolishTextsTest` and the transcripts (L3-1); every other `operator.*` key is untouched.
- PLAN-21 (merged after): its message-pack diff over `fc6bf93a` adds or changes its own keys only; none of PLAN-11's German keys was reverted, and at `origin/main` no German value holds `Task`, `Finding`, `Role` or `Deliverable` as a word.
- PLAN-30 (open #898): touches the operator packs only and reports `MERGEABLE`.
- PLAN-15 (launched): no pushed branch, worktree or pull request was visible, so its diff could not be read.

## Conformance to the Project's Own Rules

| Rule | Verdict | Evidence |
|------|---------|----------|
| Web skills in the spec | conforms | the report names `svelte-core-bestpractices` and `modern-web-guidance` as added by the standing rule. |
| No `innerHTML` / `{@html}`, no timer wait | not shown by reading | not searched by the leaf. |
| Test-first, mutation after for D8 | reported, not read | job logs lived in the removed lane worktree. |
| Zero Sonar findings | lane value only | `sonar_open_new_issues=0`, quality gate `ok`; not re-read (the SonarQube connector is down). |
| Review state | conforms | 5 CodeRabbit threads, 5 resolved (re-counted through GraphQL 2026-12-20); `merge_allowed` was true at merge. |

## Metrics and Anomalies

- 8 of 8 deliverables reported met; this record reads 6 met, 1 met with a regression, 1 partly evidenced. 6375 tests in the lane's full verify and 334 e2e passed (reported, not re-read). `total_tokens` unknown, `model` `deepseek-v4.1-flash/high`.

## Routing and Merge Behaviour

One PR through the merge queue. `cleanup_owed=false`; the lane worktree is gone (the leaf found no `rb-11` worktree, only the screens in the primary checkout).

## Reconciliation Actions

- Queue row PLAN-11: `running` to `shipped`; `pr` `899`; `landing` `landings/PLAN-11.md`; `plan_marshall_plan_id` `rb-11-web-colour-and-german` (the sender the lane carries).
- Plan profile `default`: no blocker; two majors (L3-1, L3-2) and the minors above. The majors are reported to the operator in the turn that recorded them and become a spec only on the operator's word; every minor and info stays in this record.
- Parallelization: the accepted overlap with PLAN-15 is open until PLAN-15 lands (L3-8); PLAN-11 and PLAN-21 merged without a conflict in the German packs.
