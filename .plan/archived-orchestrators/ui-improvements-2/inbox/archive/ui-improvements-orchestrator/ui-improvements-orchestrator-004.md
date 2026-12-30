envelope_version=1
sender_type=orchestrator
sender_id=ui-improvements-orchestrator
epic=ui-improvements-2
kind=finding
created=2026-12-13T13:58:42Z

# Finding cluster: four open items the old epic's handle-open found that the register does not carry

Source: `handle-open` over the epic `ui-improvements` on 2026-12-13, before its final close (one read-only analysis leaf over 37 open items; the points marked checked were re-read at `origin/main` `41ae8ba3`). Every other open item of the old epic is carried by a line of this epic's register (sections A to F, the watches, or the inbox messages `ui-improvements-orchestrator-001` to `-003`). These four are not.

**Findings.**
1. **`pm-api` branch coverage is below the gate (minor, lead; old Open Defect 4 (c), PLAN-159).** The record says `pm-api` branch coverage is 0.72 to 0.73 against the 0.80 minimum. It is in this repository, not owed to the engine, the documentation or the daemon, and it was filed under "owned outside" by mistake. It was not re-measured (no coverage report on disk); re-measure with `./mvnw verify -Pcoverage -pl pm-api -am` before staging. It belongs with the held `pm-api-test-residue` family (the `nonEmptyStrings` sweep, `junit-platform.properties` with concurrent classes).
2. **Documents with no owner (minor, lead; old Open Defect 25, PLAN-63).** The `|Key |English |German` tables are still in 34 files under `doc/design` (ADR 002 bounds the conversion), `needs-and-find` is not converted, and `VoiceInput` is documented in `doc/design/web-app` but built nowhere in `pm-web-app/src`. Documents only.
3. **The opt-in brand-shots spec fails (minor, lead; old Open Defect 27 R-1, PLAN-253).** `pm-web-e2e/tests/brand-s12-screenshots.spec.js` is skipped unless `PM_E2E_BRAND_SHOTS=1`; with it, 16 of 17 cases fail per `doc/claude_review/verification-results/verify-web-design-system.adoc:168,276-281`. Repair the cases or delete the spec; whether they still fail at HEAD was not run (needs `-Pe2e`).
4. **`Toast` has no caller in the app (info, checked; old Watch, PLAN-03 residue).** `pm-web-app/src/lib/components/Toast.svelte` is imported only by its test and `pm-web-app/src/routes/dev/components/+page.svelte`.

**Also stale in the register (checked).** Section B names "`RowLayout.cut` pinned by explorer tests only (if PLAN-261 did not take it)": PLAN-261 D4 took the `index == 0` path (`RowLayoutTest.java`), and only the `index > 0` keep path remains (it is in `ui-improvements-orchestrator-002`, finding 4). The register's text for `CC-V-04` (tab titles show ids) may also be out of date: the analysis found `namedTitle` in `routes.ts:215-275` using names; the register says to re-ground an item before staging it, and this one needs it.

**What a person sees.** Nothing today; these are the small leftovers that would otherwise stay in a closed epic's record and be lost.

**Proposed handling.** Items 1 and 3 and 4 are one specialised leftover plan's contents (a coverage re-measure, a spec repair, a one-line watch); item 2 is a documents task for the next documents plan. Under this epic's own standing rule for leftovers (only majors, false claims and cannot-fail tests become deliverables) none of the four is a deliverable: record them in the register's section E and re-read them at the next cleanup.

**Decision owner.** None.
