envelope_version=1
sender_type=plan
sender_id=claude-terminal-review
epic=ui-improvements-2
kind=finding
created=2026-12-14T19:34:43Z

# Finding cluster TC-1: The native binary runs again, and CI proves it

Source: PLAN-17, `doc/claude_review/ux/terminal-assessment-2026-12.adoc` (walked at `65b6a045`, before PLAN-6 and PLAN-7 landed; written on `5391324c`). The findings table there holds every TE with its state, size, colour mode, language, capture file, design line and evidence; the captures stay on the operator's machine (`.plan/temp/terminal-review/caps/` of the PLAN-17 worktree, moved to the main checkout's `.plan/temp/`).

**Findings (2):** TE-01 (blocker), TE-02 (major).

**What a person sees.** The native `pm-operator`, the form the product ships, exits 1 in 0.02 s on every call, `--help` and `status` included: picocli reports `Could not inject spec`, caused by `UnsupportedFeatureError: Resource bundle lookup must be loaded during native image generation: class de.planmarshall.operator.EpicCommand$CatalogueBundle` (`EpicCommand.java:644`; `NextCommand.bindSpec` hands picocli a `ListResourceBundle` subclass), since #426 (2026-11-13). No CI workflow passes `-Pnative`, and `NativeTranscriptIT` and `NativeMeasurementsIT` skip themselves when the binary is absent, so nothing saw it for a month.

**The agreed design.** Decision 10 (the operator, 2026-12-14): this cluster goes first and alone, ahead of every other cluster.

**Proposed deliverables (one plan, 4 deliverables).** Every deliverable is test-first: the named test fails at the head the plan starts from and passes with the change; screens are proved by `ScreenCaptureIT` capture lines at 80×24, 120×40 and 200×50 in `en` and `de` (and 80×24 `NO_COLOR`, ASCII, `TERM=dumb` where the cluster touches degradation), read in the landing report.
1. A failing native check first. Done when: a native IT that runs the built binary with `--help` and `status` against the mock runtime fails at the head with the `Could not inject spec` exit (recorded in the landing report), with `-Pnative,integration-tests` and GraalVM 25.
2. The bundle fixed. Done when: the descriptions reach picocli without a `ListResourceBundle` subclass looked up at run time (or the bundle is registered for the image); the native IT of deliverable 1 passes; the JVM tests of `EpicCommand` and `next` pass unchanged.
3. CI builds and runs the native image. Done when: a workflow job builds `-Pnative` on every pull request that touches `pm-operator` or `pm-api` and runs the native ITs; the skip-when-absent of `NativeTranscriptIT` and `NativeMeasurementsIT` becomes a failure inside that job; the job is green on the final head.
4. A guard against the next bundle. Done when: a test fails when a class under `pm-operator/src/main` passes a `ResourceBundle` subclass to picocli that the native configuration does not register.

**Expected surface** (from the register, swept against the tree at `5391324c`; new files marked):
- `.github/workflows/integration-tests.yml`
- `pm-operator/pom.xml`
- `pm-operator/src/main/java/de/planmarshall/operator/EpicCommand.java`
- `pm-operator/src/test/java/de/planmarshall/operator/PmOperatorProcessIT.java`
- `pm-operator/src/test/java/de/planmarshall/operator/transcript/NativeMeasurementsIT.java`
- `pm-operator/src/test/java/de/planmarshall/operator/transcript/NativeTranscriptIT.java`

**Order.** First, alone (decision 10). It changes the build: the CI job is the operator's decision, taken on 2026-12-14.

**Not in this cluster.** Findings held elsewhere are cross-referenced in the document's section "Findings and Parts to Clusters" and not filed again.
