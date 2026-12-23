envelope_version=1
sender_type=plan
sender_id=rb-32-identity-marks-in-the-web
epic=ui-improvements-2
kind=landing
created=2026-12-23T22:03:00Z

```landing-facts
schema=landing-facts/1
plan_id=rb-32-identity-marks-in-the-web
epic=ui-improvements-2
pr=#944
merge_state=merged
cleanup_owed=false
deliverables_total=8
deliverables_done=6
total_tokens=unknown
harness=claude
model=claude-fable-5-2
effort=high
plugin_version=0.1.2304
steps=setup:done,implement:done,build-gate:done,self-review:clear,pr:done,reviews:done,merge:done
unresolved_review_threads=0
review_body_findings_total=17
review_body_findings_handled=17
sonar_open_new_issues=0
```

# Landing of PLAN-32: the marks stand where projects and epics are named, the operator chooses them, and the web leftovers

Pull request #944 (https://github.com/plan-marshall/pm-mcp-clients/pull/944), merged through the queue as `13ac091b` on 2026-12-23. Last head `44f21fd3`. 98 files against `main`. One pull request; no documentation pull request (see Decisions).

## Deliverables

1. **Marks placed — met.** `SubjectMark` in the project rows, the epic rows, the mixed rows (What waits, decisions, reports, find, cleanup), the breadcrumb, the heads, the favourites and the tab's icon. A unit test per place, a fallback test per place, a store test and a view test per mark event, e2e `identity-marks.spec.js` (three marks, the third set elsewhere and shown without a reload; the tab's icon). Browser check: overview, epic view and What waits at 1440, 1024 and 390 px, `en` and `de`, light and dark (36 measured, 4 looked at).
2. **The operator chooses the mark — met except one clause.** `IdentityMarkField`, `IdentityMarkChoice`, `IdentityMarkEditor` in ② Identity, ② Ready, the project's Setup tab and _Epic settings…_; 62 texts `common.mark.*` in `en` and `de` with `IdentityMarkCatalogueTest`; the two mock corrections, each with a test that was red before; the three design documents. ② Identity and ② Ready checked at 1440 and 390 px (16 measured, 3 looked at). **Not as written:** the e2e reads the started epic's mark in Find, opened on the overview, not in the overview's list: the mock's overview does not list an epic started in the run, and the mock refuses a start in a project added in the run. Both are Java of the mock the plan may not change.
3. **Wait text, compact row, running-work list — met.** A third line for the wait text; the compact row switches on its column's width (`@container`); one stated rule for the list's bound. False premise corrected: no bound existed at 768 px before (the container had no definite height), so the snap was unreachable at every width.
4. **Decision rows of one plan, act words from the wire — met except one clause.** Three decisions of one plan differ in the detail line and in the accessible name of their act; `attention.test.ts` reaches the act word of every wire kind without a cast. Arm removed: `integrity_pause` (`kindOf` turns it into `integrity_hold` before an item exists). The arm of `overdue` was removed while no wire kind existed and is back since the merge of #940, which made `overdue` a kind with the act word `Check`. **Not built:** the row that shows a served title. The needs-operator item carries no title and the spec leaves the field to the engine: question to the sibling repository.
5. **The marks check what they are given — met.** Closed lists for hue, tone and size, the decorative and the named form, the ring of the epic's front tile.
6. **Project names, the unavailable-store title, the quiet focus — met.** The missing heading space does not reproduce ("Alle Projekte (nach Name)", "All projects (by name)"); a second e2e pins both. No page focuses a `SecretField` on load, so that component is unchanged.
7. **The designer's review-fix code, the unit code's ellipsis — met.** Five unit tests, each red with its line removed; one e2e red without the CSS rule. No wrong line found in `b6649944`.
8. **The follow-up notice names the entry — met.** New key `control.chat.follow_up.opened_entry`; the old one stays for a record without an id and for the terminal.

Red runs: every test named in the pull request body was seen red without its fix; for fixes that existed already, by a mutation of one source at a time (40 mutations over six rounds, each restored). One test passed with its fix removed and was rewritten until it failed (reports view, a report read by its id).

Builds at `44f21fd3`: `verify -Ppre-commit` green (7245 Java tests, 5131 web unit tests, nothing rewritten); `verify -Pe2e -pl pm-web-e2e -am` on ports 20320 and 20321 green (351 passed, 75 skipped, none failed). CI green. Sonar: 0 open on new code, read at `44f21fd3`; quality gate OK. Sonar findings fixed on the way: `typescript:S7776` twice, `typescript:S6582`, `typescript:S3776`, `java:S3358` (found by the review before the pull request).

Skills added: `svelte-core-bestpractices`, `modern-web-guidance`, reason: operator standing rule 2026-11-29. Guides applied: `single-line-overflow`, `accessibility`, `size-aware-styling`, `forms`, `validate-input-after-interaction`.

## Hypotheses

- CSP `img-src 'self' blob:` — confirmed (`csp.test.ts:7`): the tab's icon is a blob URL.
- The onboarding posts ② Identity to `/api/v1/projects/{id}/onboarding/step` for an active project and the mock has no handler for that path — confirmed (only `/api/v1/onboarding/step` and `/projects/{id}/setup` exist in `MockRuntimeEngine.java`); the mark of a project being added is taken on `links/set`. The e2e goes through `links/set`; the gap is reported here.
- The decisions view, find and the favourites draw projects and epics — confirmed at outline; all three carry the marks.
- `kindOf` maps a wire kind `overdue` to `other` — held at the plan's start, no longer holds since #940.

## Findings

- **Contract gaps, for the engine's repository:**
  - The entry's `create` link carries no `mark`, so an epic's mark is a second write (`PUT /api/v1/epics/{id}/mark`) after the start. A lost answer of `create` strands the chosen mark; the epic's settings offer the fields afterwards.
  - The mark writes (`PUT …/projects/{id}/mark`, `PUT …/epics/{id}/mark`, the setup's `set`) carry no version and no condition. Every writer is last-write-wins: the retry of an owed mark can undo a newer edit, and the setup of a project without a mark can replace a first mark another save gave it meanwhile.
  - The proposal read takes `epic_id` in the mock since this plan; whether the engine's read does is to be confirmed there.
  - A decision title on the needs-operator item (Deliverable 4).
  - The glyph set: the web offers 24 glyphs for a project; an epic has none (core's `EpicMark` holds letters and a colour).
- **Mock, outside the plan's Java surface (all from #924):** `MockIdentityMarks.proposeEpic` proposes a tone for an epic of a project without a mark; `takeProjectMark` lets a checkout that is being added replace an enrolled project's mark; an epic's mark is keyed by an id two entries can share; the overview does not list an epic started in the run.
- **PLAN-33 (#940) landed first and conflicted.** The queue dropped #944 once. `overdue` became a kind of its own; two test files were resolved by hand and the arm restored in `attention.ts`. A fresh reviewer read the resolution; its one finding was a stale sentence in the pull request body, corrected.
- **Five Java files on `main` were rewritten by `verify -Ppre-commit`** until #942 (`IdentityMarkWireTest`, `ChatRegistry`, `CleanupCommandTest`, `IdentityMarkTerminalTest`, `ShortNeedKindTest`); the runs before that restored them, since they are not the plan's.
- **`src/routes/dev/components/+page.test.ts` times out at 20 s per test under machine load** (three times before the pull request, four times in one gate run at `c28ee4ad`); it passes alone and in the next run. The file is not changed by this plan.
- **The proposal for the scenario's `cui-parent` is PR**, not the spec's example CP, because `cui-http` shares the leading word: the rule's own outcome.

## Decisions taken without asking

- **No commit trailer and no attribution line**: the session's harness instruction excludes them, against `CLAUDE.md`'s `Co-Authored-By` line.
- **Executor 0.1.2304 against lane 0.1.2312** (last number only, distance 8): continued, as the runbook allows.
- **A mark is decorative where the name follows it, and its letters are the accessible name where it leads a mixed row.** An unknown colour or glyph from the wire draws no mark but the kind icon; so does an epic whose project has no mark.
- **An epic of a project without a mark is offered the ten colours and no tones.** A released project and an ended epic are offered no mark fields.
- **The new components are not added to the 64-name component vocabulary**; `components-identity.adoc` documents them.
- **No line of the specification, the implementation watch or the traceability changes**: the marks have no section in `doc/specification/` besides the two events, which #924 added. The design documents carry the rules.
- **A text beyond the spec's list:** `common.mark.held_failed`, for a held mark that could not be read at ② Identity. The test of the step's act row names its retry control as no act of the step.
- **An unedited held mark is not sent again at ② Identity**, and the design document says so (second review).
- **Review-body findings not changed, each answered:** the two mock limits, the mock's tone for an unmarked project, the lost answer of `create`, the missing version of the mark write, the first mark of an unmarked project, and the literal inventory of the runtime events in `runtime.test.ts`, which is older than the plan and literal on purpose.
- **`c28ee4ad`, `a32689e2` and `44f21fd3` were pushed before their local gate builds had ended**, so that CI ran beside them; each local build was green before the merge was enqueued.
- **The two local gate builds were not run again for the merge `0529919e`**, which brought one skill markdown file no build reads.
- **CodeRabbit reviewed three times** (`0529919e`, `c28ee4ad`, `a32689e2`); it started on its own each time and was never triggered. Its review counts as complete after handling. **The commit no reviewer reviewed is `44f21fd3`**: CodeRabbit read it to confirm the four threads of its third review as addressed, and raised nothing.
- **Sourcery refused the size** (optional reviewer).

## Questions asked

None.

## Residue

- The served decision title (Deliverable 4) and the started epic's mark in the overview's list (Deliverable 2) wait for the engine's field and for a change of the mock.
- The up link (`UpLink.svelte`: work list column, plan and epic heads, triage) still draws its parent's kind icon beside a breadcrumb that draws the mark. Not named by a "Done when"; left out for the 100-file limit.
- The running-work list's bound does not subtract the sidebar's head: the page scrolls by the head's height.
- `currentProjectMark` in the runtime store is never cleared on a route without a project (the tab's icon reads the route, so nothing shows wrongly today).
- A failed read of the choice's context (the project's mark and its neighbours') has no retry of its own.
- The editor's refusal line stays hidden after a free pair was taken from it.
- `justCreated` in `StartView` is not reset on an entry switch, and `ProjectOnboardingView` reads its run only when it is mounted (both older than the plan).
- The proposal is read on every keystroke of the title (load only).
- The design documents state nothing about the compact epic row, the narrow project row or the list bound of Deliverables 3 and 6; left out for the file limit.
- An epic's entry reloaded at `/entries/<id>` titles the page "Start a plan in …" (older than the plan).
- What this runbook missed or got wrong is in the closing note to the operator: the merge queue can drop a pull request for a conflict with the one ahead of it; a required reviewer that starts on its own reviews again after every push once its hourly allowance is back; a test written after its fix can pass without it.
