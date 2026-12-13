envelope_version=1
sender_type=orchestrator
sender_id=ui-improvements-orchestrator
epic=ui-improvements-2
kind=finding
created=2026-12-13T13:22:09Z

# Finding cluster: three tests of PLAN-261 prove less than they say

Source: landing analysis of PLAN-261 (#827, `41ae8ba3`) of the closing epic `ui-improvements`, `landings/PLAN-261.md` there. The first three points were re-read at `origin/main` by the orchestrator; the rest is a lead.

**Findings.**
1. **The fixture test misses the figure the web reads (minor, checked).** `FixtureConsistencyTest.java:203-214` checks the `/api/v1/epics` list item (`fully-onboarded.json:153`) against the epic resource's rows. It never reads the project detail's `running_plans_count` (`:216`), which is what the web reads; reverting `:216` to 3 leaves the test green. Its name says "one running and one paused plan" and it asserts only the running count.
2. **The matchMedia restore is checked by nothing (minor, checked).** `WorkListColumn.test.ts:285-316`: `installMatchMedia` has one caller, so the start-of-case `expect(window.matchMedia).toBe(originalMatchMedia)` cannot fail; the end-of-case `not.toBe` proves only that the stub was installed; removing the `afterEach` restore (`:70-72`) turns no test red. The order-dependence is gone and so is the check that guarded it.
3. **`lastScrollKey` has no test that reddens when it is removed (minor, checked by the lane).** The effect keys on `rowSignature`, the resolved open id and `$narrowLayout`, so a re-render with equal props never runs it; the case can only be reached by a change of the keys. The spec accepted it.
4. **The `index > 0` keep path of the row layout has one test (minor, lead).** `RowLayoutTest.java:106-122` covers the `index == 0` fallback (mutating `RowLayout.java:536` turns it red); the keep path `:538-542` with several facts segments is covered only by `ProjectsExplorerLevelTest:186`.
5. **The repeated-text rule's dangling-hint alternative would flag `plan(s)` (minor, lead).** `pm-web-e2e/tests/helpers/textGuard.js:55-58`: the lookbehind `(?<=^|[\s·|(])[d-zD-Z]\)(?=\s|$)` matches a plural or optional suffix such as `plan(s) done` or `(i) text` as a key hint. The 48 real views read 0 findings, so there is no present defect; the header documents only the a/b/c enumerators.

**What a person sees.** Nothing: no present defect. A later change can break the figure in the project detail, the restore of the window function, or the row layout without a test turning red.

**Proposed deliverables (one plan, three deliverables).**
1. The fixture test reads every place the fixture counts — Done when: `FixtureConsistencyTest` reverts red when `fully-onboarded.json:216` says 3, and the name states what it asserts (mutation-after).
2. The web test guards the restore — Done when: a case that fails when the `afterEach` restore is removed, and the case that installs the stub starts from a function the test itself controls (mutation-after).
3. The row layout and the guard rule — Done when: a test covers the `index > 0` keep path with several facts segments, and `plan(s) done` does not fail the guard while `a) b) c)` does (test-first).

**Expected surface** (read at `41ae8ba3`):
- `pm-mock-runtime/src/test/java/de/planmarshall/mock/runtime/FixtureConsistencyTest.java`
- `pm-mock-runtime/src/main/resources/scenarios/fully-onboarded.json`
- `pm-web-app/src/lib/components/WorkListColumn.test.ts`
- `pm-operator/src/test/java/de/planmarshall/operator/tui/RowLayoutTest.java`
- `pm-web-e2e/tests/helpers/textGuard.js`
- `pm-web-e2e/tests/text-guard.spec.js`

**Decision owner.** None; all three are the plan's own work.
