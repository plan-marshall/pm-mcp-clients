# Landing Analysis: PLAN-20 — Terminal settings, consents, credentials and devices (with the PLAN-19 leftovers)

epic: ui-improvements-2
workstream: WS-04
pr: #885 (merge commit `2df14f2d`, merged 2026-12-18 through the merge queue, 64 files, +5837 −1068, mostly `pm-operator` Java main and test, six `pm-api` message packs, three web onboarding files, one mock-runtime test)

> Landing record for one shipped plan, analysed 2026-12-18 from the lane's inbox message
> `rb-20-terminal-settings-consents-credentials-001` (a lead, corroborated below against git, the PR, the review threads and Sonar).
> The message's `landing-check` reads `complete: false` (`total_tokens`, `plugin_version` unknown): the harness-gap defect (Open Defects F, OD 1), a recurrence.

## Deliverable Fidelity vs Spec

| Deliverable (spec) | Verdict | Evidence |
|--------------------|---------|----------|
| D1 — `--project` on aspects, `.` | met, minors | `ConfigAspectProjectTest` can fail; `ProjectSelector.resolveDot` resolves `.` by the top-level directory name against id, display name or remote basename (the API has no project root: a look-alike checkout resolves wrong, an enrolled project cloned under another name is refused; accepted by the operator, landing §6); the refusal of a `.` outside every project is tested on the `--json` path only. |
| D2 — Current values, non-interactive runs | met | one test over all seven aspects, the `--yes` run asserts what changed, the no-input stop names the state and the answering option. |
| D3 — Credentials | met | `confirm()` stores only on `y`; the test is parameterised over n, q, ? and empty, end of input is its own test. |
| D4 — Consents | met, a test gap | machine-wide line and consequence print before the question; end of input fails closed; no test covers end of input at the withdraw confirmation. |
| D5 — Web devices | met, minors | list shows ids and the act on one line, en and de; `revoke <n>` resolves by position — against a fresh list (L3-6). |
| D6 — `config` screens and texts | met | ten named tests, transcripts changed, the German leave key is `v`. |
| D7 (a)-(d) | met | typed values reach the body and the link id survives; the `link` key is put last; enum, toggle and optional defaults, one test each. |
| D7 (e) — mock serves the catalogue states | met by literals | the scenario test compares literal id lists with the catalogue (about half re-checked by the leaf). The web change: `ConsentScreen` accepts `yes_remember`, `ConsentBox` gets `rememberedOnly`, `screens.ts` moves `roles.propose` and `roles.speech` to the working and status sets and **removes the `roles-propose` rule and its import**. |
| D8 (a) | partly | `SecretReaderTest` end of input, empty and I/O error can fail; no test names an exception for a field that is not read without echo and the report states no interim rule (L1-6). |
| D8 (b) | met | `isConsent` accepts yes and no without a kind; no Enter default. |
| D8 (c) | partly | the `--no-input` and linkless-state exits are tested; the closed-input exit only on a branch production cannot reach (L2-1, major). |
| D8 (d) | met | a fake clock holds the source past 60 s; the Ctrl+C test polls first. |
| D8 (e) | not shown by reading | whether `LineReader` on a `DumbTerminal` echoes was not settled. |

## Three-Layer Analysis

Read on three layers by one read-only leaf (`execution-context-level-3`, `orchestrator.analyze`), by reading, no build, no test run, no write, no credential file read; the orchestrator re-read the points marked `re-read` at `2df14f2d`. Git-ignored evidence (failing-run ids, mutation output, screen captures) was neither accepted nor rejected.

- **Dispatch:** one read-only leaf — reason: 64 files over the CLI, the catalogue packs and the web onboarding.
- **Verdict:** layer 1 (sound, one contradiction); layer 2 (built as specified; **one major**, a guard whose test cannot fail); layer 3 (secrets fail closed; minors).

### Layer 1 — Specified

- **L1-1 (minor, checked):** D8(c) wants a server that never advances to end the wait, D8(d) wants a wait with no time limit; the two contradict. `StateDialogue.run` has no deadline: a stuck `working` server on an open terminal hangs. The report does not say how it resolved this.
- **L1-2 (minor):** the `.` premise (git top level) is not in the API; see D1.
- **L1-3 (minor):** D7(e) says "against the catalogue's text", the catalogue lives in pm-mcp-core, so the test can only hold literals.
- **L1-4 (info):** the project-scoped consent listing (TE-18) is recorded as the leftover in the spec (lines 36 and 39): allowed, not a silent narrowing.
- **L1-5, L1-6 (minor):** the spec header says six deliverables while there are eight; six main files named in the Expected Surface are unchanged; the interim secret rule D8(a) asks for is not stated.

### Layer 2 — Implemented

- **L2-1 (major, checked, re-read):** `closedStdinEndsTheWorkingWait` (`DialogueSafetyTest`) drives `ChoicePrompt.bufferedCancelState` with a `StringReader`, whose `ready()` is always true; for a real input stream `ready()` is false at end of input, so that branch cannot fire in production. The production exit is `terminalCancelState` returning `INPUT_CLOSED` on end of input (`ChoicePrompt.java:1002-1011` at the merge); `git grep` for `INPUT_CLOSED`, `terminalCancelState` and `bufferedCancelState` in `pm-operator/src/test` finds nothing that exercises it. `ProjectCommandTest` changed an input from empty to `x` to avoid the behaviour. Deleting the end-of-input line fails no test, which breaks D8's own title ("cannot hang").
- **L2-2 (minor, checked):** `SecretReaderTest.readsWithoutEchoOrMask` cannot fail when the echo-off call is removed (a `DumbTerminal` never echoes); the echo guard is proven only at the attribute level.
- **L2-3 to L2-9 (minor):** the `.` tests use a fake `.git` directory, the human refusal text is untested; no test for end of input at the withdraw confirmation; hand-written literals as input in tests that declare `@EnableGeneratorController`; `kindBearingYesOnlyConsentNeverGrantsOnEnter` passes at the base; `revokeByPositionUsesListedDevice` serves a static list and pins the stale usage text; dead catalogue keys after `-i` went (`operator.devices.act_prompt`, `act_options`, `rename_or_revoke*`, `selected`, `revoke_others_title`, `revoke_this_confirm`); the report names failing-run ids and not the removal per point.
- **RolesProposeScreen present: yes** (re-read: the leaf read both files at the merge). `RolesProposeScreen.svelte` and `RolesProposeScreen.test.ts` still exist, the `roles-propose` rule and its import are gone from `screens.ts`: the component is orphaned, so PLAN-11 D7 keeps its deletion of both. The core catalogue makes `roles.propose` a job whose link `submitted` leads to `roles.review`; where the departures accept and reject now live on `roles.review` was not read.

### Layer 3 — Correct

- **Secrets, checked and fine:** a secret is never echoed or logged; end of input and an empty secret refuse; the buffer is cleared on I/O error and on Ctrl+C; credentials store only on `y`; consent has no Enter default; the withdraw text names the machine-wide effect; `--no-input` opens no terminal; the en and de packs have key parity (967, 488 and 239 keys); no credential in a transcript or capture set; no new `LogRecord`, no `System.out`, no generic `Exception`, no Mockito.
- **L3-1 (minor, checked, re-read; pre-existing code):** `SecretReader.fill` handles Backspace and Delete only when the buffer is not empty, so a Backspace on an empty buffer falls to the printable branch (127 is at least 32) and appends 0x7F to the secret; an escape sequence leaves its letters in it. A stored token is corrupted by a stray key.
- **L3-2 (minor, checked):** `new String(secret)` (`CredentialsCommand`, `ChoicePrompt`) and a `split` in `StateDialogue` put the secret in an uncleared String while two Javadocs say it never reaches one.
- **L3-3 to L3-6 (minor, checked):** `isSecret` is tested before list and enum in `askParam` and matches any name containing token, credential or password; the German prompt says `v verlassen` / `j speichern` while `leavesPlan` accepts only `q` and the confirm `y` only (both fail closed); `operator.de.properties:217-218` prints "abgelaufen an" when the hold count is unknown; `WebCommand.resolveTarget` resolves `<n>` against a fresh GET, `--all` and `--others` show no count, `revoke_usage` still says the device id.
- **L3-7 (minor, checked, re-read):** `credentials remove` deletes with no confirmation while `doc/Traceability.adoc:346` names "the confirmation of every act that cannot be undone" (a false claim of the traceability row, not a defect of the lane: the spec asked no confirmation for it).
- **L3-8 to L3-11 (minor):** a broken terminal in the working wait polls forever; shared `current` and `recommendation` facts default several enum fields to one value; the runtime's state id and fact text are printed unsanitised (trusted runtime); `--project` on `rotate` and `verify` is not applied to the status read (accepted, §9).
- **L3-12 (minor, not shown by reading, re-read):** `ConsentBox.svelte:36` `let remember = rememberedOnly;` is evaluated once and `ConsentScreen.svelte` uses it with no `{#key}`; whether the instance is re-created between consent states is not shown; if not, a remembered-only consent leaves the remember radio preselected on the next ordinary consent.

### Conformance to the Project's Own Rules

| Rule | Verdict | Evidence |
|------|---------|----------|
| JUnit 5 only; no Mockito, Hamcrest, `Thread.sleep` | conforms | none in the added tests. |
| Input from `Generators` | partly | L2-5: hand-written literals as input. |
| A test must be able to fail | partly | L2-1 (major), L2-2, L2-6. |
| `LogRecord` / no `System.out` / no generic `Exception` | conforms | none added. |
| Zero Sonar findings on new code | conforms | gate passed, 0 new issues, 0 hotspots, 81.4% new coverage, 0.0% duplication (SonarCloud comment of PR 885). |
| Reviews | conforms | 20 threads of 20 resolved; CodeRabbit reviewed five heads, not the last `c35df181`. |

## Minors kept here (no deliverable)

L1-1, L1-2, L1-3, L1-5, L1-6, L2-3 to L2-5, L2-8, L2-9, L3-3, L3-8 to L3-14 (L3-12 for PLAN-11's colour and German pass to read: the ConsentBox instance); L2-8's dead keys fold into PLAN-27 D5 ("the design keys no code references") by its own declaration.

## Metrics and Anomalies

- `landing-check`: `complete: false` (`total_tokens`, `plugin_version` unknown; opencode, `deepseek-v4.1-flash/high` and `muse-ember-1.1-free/high`): the harness gap, a recurrence.
- Eight deliverables, eight reported done; one review-body finding, handled.

## Routing and Merge Behavior

- 15 checks succeeded, 6 skipped; Sonar green; merged by the merge queue.

## Reconciliation Actions

- Row `PLAN-20`: `shipped`, `pr=885`, `landing=landings/PLAN-20.md`, `plan_marshall_plan_id=rb-20-terminal-settings-consents-credentials`; the pair archived.
- **Leftovers placed (`corpus append-deliverable`, determinate):** **PLAN-27 D7** the closed-input exit and the echo guards pinned by tests that can fail (L2-1 major, L2-2, L2-6, the D8(a) gap, L2-7's static list); **PLAN-27 D8** secret entry holds what was typed, `credentials remove` is confirmed, the secret's Javadoc is true (L3-1, L3-2, L3-7); **PLAN-23 D8** a device is revoked by the id the person saw, its usage text, the German leave keys and the expiry line (L3-4, L3-5, L3-6). PLAN-27 and PLAN-23 are both at the cap of eight now.
- Not a plan item: L1-1's contradiction (a wait with no limit against a server that never advances) is the operator's design decision: is a hang on a stuck `working` server acceptable?

## Follow-Ups

- PLAN-21 (staged, terminal) no longer waits for PLAN-20; its other edge is PLAN-26.
