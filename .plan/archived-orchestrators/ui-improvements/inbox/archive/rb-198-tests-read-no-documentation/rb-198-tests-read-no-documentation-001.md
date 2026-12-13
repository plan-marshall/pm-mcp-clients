envelope_version=1
sender_type=plan
sender_id=rb-198-tests-read-no-documentation
epic=ui-improvements
kind=landing
created=2026-11-28T17:26:54Z

```landing-facts
schema=landing-facts/1
plan_id=rb-198-tests-read-no-documentation
epic=ui-improvements
pr=#611
merge_state=merged
cleanup_owed=false
deliverables_total=4
deliverables_done=4
total_tokens=unknown
harness=opencode
model=deepseek-v4.1-flash/high
effort=high
plugin_version=unknown
executor_version=0.1.2183
steps=setup:done,implement:done,build-gate:done,self-review:budget-exhausted,pr:done,reviews:done,merge:done
unresolved_review_threads=0
review_body_findings_total=3
review_body_findings_handled=3
sonar_open_new_issues=0
step.sonar-roundtrip.open_issue_rules=none
step.sonar-roundtrip.quality_gate_status=ok
```

guard: none on this harness (unenforced)

# PLAN-198 — tests read no documentation: landing

Merged as `aefa4b8722f1fd5bd5cac3ac5992b7b7942527f9` (#611). `main` was at `3676476` when the worktree was removed. The
branch and both refs are gone and the worktree was removed, so `cleanup_owed=false`.

## 1. Deliverables (each Done-when as written)

| Deliverable / Done-when | Verdict | Order | Evidence |
|---|---|---|---|
| **D1** ADR 002 exists, listed in `doc/adr/README.adoc`, names the 8 readers and the three decisions | met | none | `doc/adr/002-tests-read-no-documentation.adoc` (readers `:52-61`, decisions `:42-47`, incidents `:21-30`, rejected alternative `:69-76`); `doc/adr/README.adoc:27`; `doc/adr/001-…adoc:195-197` |
| **D1** validators 0 errors / 0 broken links over `doc/adr/` | met under the operator's ruling | none | `verify-links`: 13 links, 0 broken, 5 external URLs unchecked. `validate`: 20 errors, every one the generic `missing_header` class the repository's own `template.adoc` does not carry — 15 identical at base over the three pre-existing files, ADR 002 the same 5 as every ADR. The operator ruled this class the accepted measurement (see §6, question 2) |
| **D2** a test asserts every key of every area carries the same ICU arguments in en and de; fails when `{head}` is dropped from the German `plan.changes.title` | met, one documented exception by the operator's ruling | mutation-after | `MessageCatalogueTest.shouldAgreeOnTheIcuArgumentsOfEveryKey` reads every area's packs; its parser recurses into plural/select branch messages. Failing runs at `de3e0af8`: dropped `{trigger}` from the German replan branch, log `…/job-logs/607a59efb4ac4aea9e4ddeaf985838ca.log`; dropped `{head}` from the German `plan.changes.title`, log `…/job-logs/f8ac5b4c87844378a45cf75dfabd59ed.log`. The one exemption is `report.subject.epic_launchable`, whose `epic.launchable` event carries `plans` (the list the English names) and `count` (the number German's verb needs) — see §4 and §6 |
| **D2** intent en/de key sets equal and non-empty; `common` carries the 7 verdict words in both packs; fails on a key removed from one pack | met | mutation-after | `IntentCatalogueTest.shouldKeepTheIntentAreaKeySetsEqual`, `shouldCarryTheSevenVerdictWords`; failing run at `de3e0af8` with `intent.tab.title` removed from the German pack, log `…/job-logs/53d53a5b1b5a4eefbe7b2834e0ced955.log` |
| **D2** the 7 `plan.changes.*` texts are literal expectations; fails on one changed German text | met | mutation-after | `PlanViewCatalogueTest.shouldCarryTheChangesTextsVerbatim` (14 literal assertions); failing run at `de3e0af8` with the German `plan.changes.unplanned` changed, log `…/job-logs/68991ef2ce614895aad3fb74a498f35d.log` |
| **D2** `SpecificationTables.java` deleted; the grep has no hit that opens a file | met | none | file absent in the merged tree. `pm-api/src/test`, pattern `"doc"\|\.\./doc\|doc/design\|\.adoc"`: 19 hits, all fixture values (`ChangedFile`/`ConfinedFile` paths such as `doc/concepts/forgejo.adoc`); the readers are gone |
| **D3** registered verb names equal the test's literal set of 24; fails when a subcommand leaves `PmOperator.java:45-70` | met | mutation-after | `PmOperatorTest.CommandTree.registersTheContractVerbs`; failing run at `ca3e205f` with `FindCommand.class` removed, log `…/job-logs/25d0043988964d838ad255748de6893a.log` |
| **D3** every value of the three icon maps is in `WORKFLOW_ICON_IDS` and resolves through its resolver; fails on a value outside the list | met | mutation-after | `workflowIcons.test.ts` "maps only delivered ids…"; failing run at `ca3e205f` with `'land' → 'flow.nonexistent'`, log `…/job-logs/f8f3a162f7cc418d8764f1bfaa9c6312.log` |
| **D3** every non-pending vocabulary name has a source, a test and a `/dev/components` fixture; fails when one fixture is deleted | met | mutation-after | `vocabulary.test.ts` "every component of the literal vocabulary…"; failing run at `ca3e205f` with the `StepBar` fixture removed, log `…/job-logs/18957ae9878644019216880df6d91c2a.log` |
| **D3** the grep over `pm-operator/src/test` and `pm-web-app/src` has no hit that opens a file | met | none | 55 hits, all comments, Javadoc or fixture strings |
| **D4** no `\|Key \|English \|German` row restates a carried key; each text section links its en/de packs; every unbuilt key sits in a "Texts to add" table; per-document check | met | none | The seven documents carry no key table any more; each section links its packs (15-overview names the two pack pairs its keys live in). The only "Texts to add" table is in `plan-overview.adoc:183-194`, holding `overview.needs.integrity_hold`. `main` gained a `plan.signal.*` table in `plan-view.adoc` during the run; it was folded into the section's link in the merge |
| **D4** validators 0 errors / 0 broken links over the 10 documents; each catalogue/`workflowIcons.ts` link resolves at the head | met under the operator's ruling | none | Every new relative link resolves (`pm-api/src/main/resources/messages/*.{en,de}.properties`, `pm-web-app/src/lib/icons/workflowIcons.ts`). `validate` errors are only the same pre-existing `missing_header` class (e.g. `plan-view.adoc` 3 errors and 2 warnings at base and at head). The remaining reported "broken" links are the pre-existing `../../../../plan-marshall-documentation/…` and `../../../../pm-mcp-core/…` targets, which resolve in the main checkout but not from the worktree path; the one pre-existing broken anchor (`plan-view.adoc#overdue-waits`) is at base and unchanged |
| **D4** the landing message lists the keys of every "Texts to add" table | met | none | `overview.needs.integrity_hold` (see §9) |

Per-head test runs: `pm-api` 1529 tests green at `e8608590`, `de3e0af8`, `b9bde857`; 1522 after the second merge
(`e8d5d3b7`). `pm-operator` 78 green and `pm-web-app` green at `ca3e205f`, `a587b60f`, `e8d5d3b7`. The full gate ran at
`bb9b4630`, `301dae8a`, `b9bde857`, `a587b60f` and `e8d5d3b7`.

**Build gate at the final head `e8d5d3b7`:** `quality-gate` (`verify -Ppre-commit`) 769 s, `module-tests` (`package`)
894 s, `verify` 1005 s — all green, all through the build daemon.

## 2. Personas and skills

- D1 and D4: `plan-marshall:persona-documenter`, with `pm-documents:ref-asciidoc` and
  `pm-documents:ref-documentation`.
- D2 and D3: `plan-marshall:persona-module-tester`; D2 with `pm-dev-java:junit-core`, `pm-dev-java-cui:cui-testing`,
  `pm-dev-java:java-core`; D3 with those plus `pm-dev-frontend:javascript` and `pm-dev-frontend:jest-testing`.
- Every self-review round and the PR-comment triage: `plan-marshall:persona-code-reviewer`.
- Skills added for surface drift: none. `skills: none named` does not apply — every deliverable names its skills.

## 3. Hypotheses

- **HYPOTHESIS: the 7 #600 keys are still absent from the packs when the run starts — refuted.** The keys are present
  in `plan_view.{en,de}` (`plan.node.state.running_run_of`, `plan.leaf.job_running`, `plan.leaf.ci_wait`,
  `plan.view.replanned`, `plan.timeline.title`, `plan.timeline.open`) and `overview.{en,de}` (`overview.needs.overdue`),
  as the spec's amendment of 2026-11-27 already stated. Their design rows became links, not "Texts to add" rows.

## 4. Findings

**Self-review, 4 rounds (round 4 was operator-authorised):**
1. The first ICU helper compared only message-level placeholders, so an argument inside a plural/select branch was
   invisible (concrete escape: `{trigger}` in `report.subject.plan_revised`). Fixed by a recursive branch-aware parser.
2. The German text edit was outside the declared surface and left `reports.adoc:347` stale. Both settled; the text was
   later reverted (finding 5).
3. A leftover `// icon-catalogue:start` marker. Removed.
4. `OperatorVerbs`'s Javadoc claimed a comparison against the design. Retargeted.
5. A dangling "these" in `15-overview.adoc`, the `helpListsTheDesignVerbs` name, and the `plan-view.adoc` area name.
   Reworded.
6. Round 2: the area list still named `onboard`/`decision`/`project` and a non-existent `web`; two provenance sentences
   were stale. Fixed; the list now names `onboarding`, `pairing`, `decisions`, `projects`.
7. Round 3: the area-list header sentence still said `web`, a `relay` pack was listed that does not exist, and
   `15-overview.adoc` linked only the operator packs though 26 of its 30 texts live in `overview.{en,de}`. Fixed. At the
   round limit those fixes were reported open, which is why `steps` says `self-review:budget-exhausted`.
8. Round 4: two wording findings (the scoping clause read as exhaustive; the `operator.overview.*` glob overlapped its
   own exception). Fixed as suggested in `301dae8a`; no fifth round was run, so the state stays `budget-exhausted`.

**CI and PR comments:**
- CodeRabbit reviewed `a587b60f`: 3 inline findings, all minor:
  1. the key rule vs the `onboard` prefix — fixed (`b9bde857`), replied, resolved;
  2. the German plural selector must read `count`, not `plans` — confirmed against `MockRuntimeEngine.java:5195-5206`,
     the operator ruled, the text was restored and the parity check carries the documented exception (`b9bde857`),
     replied, resolved;
  3. accept whitespace before a placeholder's comma — fixed (`b9bde857`), replied, resolved.
- Sourcery refused on its quota (optional reviewer; see §5).
- `review-gate` on the merge head: 0 unresolved threads, 3 of 3 body findings handled, `merge_allowed: true`.

## 5. Reviewers

| Reviewer | Required? | Result | Head | History |
|---|---|---|---|---|
| coderabbit | yes (quota-limited, `review_complete_after_handling`) | reviewed | `a587b60f` | triggered at PR open (11:43Z, refused: rate limited), then reviewed; re-triggers after later heads answered "already reviewed the last commit" / rate limited. The review's marker names `a587b60f` (`kind=reviewed`), and its 3 findings are all handled, so the standing authorization covered the later heads (`b9bde857`, `e8d5d3b7`) |
| sourcery | optional | refused | — | refused on its 250k diff-character budget (both triggers); no gate impact |

## 6. Operator questions

1. "ICU asymmetry in reports.de" — options *fix the German text* / *exclude the key in the test* / *stop and report a
   blocker*; selected **fix the German text**. Later evidence (CodeRabbit, the mock engine) showed the German selector
   was right and the English text lacked the argument; question 4 superseded this one.
2. "Validator clauses unmeetable" — options *accept the measured result* / *restyle every doc header* / *grade them not
   met*; selected **accept the measured result**.
3. "Self-review round limit" — options *run a 4th round* / *accept as budget-exhausted*; selected **run a 4th round**.
4. "German plural selector" — options *restore the German and exempt the key* / *add `count` to English* / *reword both
   texts*; selected **restore the German and exempt the key**.

No free-text operator messages.

## 7. Rule check

- `guard: none on this harness (unenforced)` — nothing was enforced or refused by a guard; no guard log line exists.
- Spec read: `resolve` read the **ledger worktree** copy (`spec_source: ledger_worktree`), no `spec_differ` marker.
- `executor-skew`: `match` (`0.1.2183` both).
- Deviations, all recorded:
  - the resolved `inbox_read_command` names the plan id `198-tests-read-no-documentation`, which the inbox reader
    rejects (it must match `^[a-z][a-z0-9-]*$`); the read was made by the sender id
    `rb-198-tests-read-no-documentation`, which answers `no_mailbox` all three times;
  - `ci pr edit` refused the prepared body (it accepts only `--title`), so two stale claims in the PR description (the
    reverted German text and an earlier gate head) were corrected in a PR comment
    (`pull/611#issuecomment-7241895829`);
  - one routed `quality-gate` hit the daemon's 1012 s bound after 323 s queued behind three other plans' builds; it was
    re-run once with a raised bound (the lane's bound-expiry rule), and no further bound was hit;
  - `module-tests` failed twice on unrelated flakes — a 60 s Vitest timeout in the untouched
    `routes/dev/components/+page.test.ts` under concurrent builds (3576 of 3577 passed) and a generator-dependent case in
    the untouched `EntryRecordsTest` — then passed on re-run;
  - `ps`/`pgrep` was used once to see whether another build held the worktree lock (none did; the queue was the
    machine-global slot cap);
  - `main` moved twice during the run; both times the base was merged (`git merge`, never rebase/force-push).
- No shell file operation was used to read or edit a repository file; the file tools did all reading and editing.

## 8. Build server

Setup preflight `ready`. Every build of this run was routed and reported `mechanism=daemon_longpoll`:
`in_process_fallback` 0, `daemon_longpoll` 40 (targeted test runs plus every gate canonical). No launch-fault retry, no
killed job. One bound expiry (1012 s) on `quality-gate` at `301dae8a`, re-run at 1800 s and green. `runtime_stamp_reason`
was not present; `plugin_version` resolved as `unknown`.

## 9. Residue

- **"Texts to add" keys:** `overview.needs.integrity_hold` (`plan-overview.adoc`), the only key a design names that no
  pack carries. The plan that adds it deletes the row.
- **Pre-existing design prose vs the packs**, now invisible where a table used to show it: `control.plan.cancel` says
  _Cancel_ where the prose says "End the plan…"; `plan.leaf.task` no longer names the attempt total; `overview.needs.held`
  says _zurückgehalten_ not "aufgehalten"; `overview.ended.outcome` gained `completed`; the console appends the `…` the
  packs do not carry. Each is a follow-up for the plan that owns the text.
- **Test flakes observed, not of this plan:** the 60 s Vitest timeout in `routes/dev/components/+page.test.ts` under load
  and the generator-dependent `EntryRecordsTest` case.
- **Review-surface debt:** the PR description's CodeRabbit summary block remains appended; the two corrections live in
  the comment above.
