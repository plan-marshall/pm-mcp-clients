# PLAN-24: Operator Channel: Sandbox First, No Local Proof of Presence (decision record and documentation)

epic: ui-improvements
workstream: WS-05

> Staged plan spec — one shippable unit of work, ready for hand-off on the `runbook` lane.
> This spec is SELF-SUFFICIENT: the emitted command is a one-line pointer and carries no brief.

> **Cleanup 2026-12-03 at `52683fc1`** (full corpus cleanup: a read-only review of this spec against `origin/main`; binds over the body and the earlier sections where they differ; line anchors in the body are stale unless this note gives a new one: re-ground them at emit).
>
> - Verdict KEEP, stays `parked`: the operator's hold of 2026-11-16 and 2026-11-18 stands. In the documentation repository `later-improvements.adoc` still lists L-1 as deferred and no roadmap item schedules it. Re-ground only when the operator plans an L-1 milestone or records a decision on L-1.
> - Still all open: D1 the ADR (clients `doc/adr/` holds 001 and 002, so this is 003), D2 the requirement edit (cross-repository), D3 `doc/plans/proof-of-presence.adoc` (absent). The spec's three options differ from L-1's own list in the documentation (operator passphrase with PBKDF2, OS presence, device roles / step-up): the ADR needs one reconciled option set.
> - PLAN-63's check CLI-CC-V-08 ("the decision exists") stays `not verified` while this is parked. No overlap with a running plan.

> **Operator decision 2026-12-03** (handle-open, the operator: "do it all as proposed"; binds over the body and the cleanup note above): the hold stands (decided 2026-11-18); nothing changes.

> **Re-grounding 2026-12-06 (cleanup, read-only, at `main` `89d3df45`; NOT an emit).** Verdicts stamped (`by: ui-improvements/cleanup`). The HOLD stands; no deliverable is done (`doc/adr/` holds 001, 002 only). Facts that bind over the body if it is ever emitted:
>
> - The ADR is `doc/adr/003-*.adoc` in THIS repository (binding notes of 2026-11-25 and 2026-11-28), not in the documentation repository; the body and the Standing Constraints still say the latter. Add the `doc/adr/README.adoc` row to the surface.
> - The option set must be reconciled with L-1 (`later-improvements.adoc:24-26`: operator passphrase PBKDF2, OS presence, device roles / step-up); the spec names paired-device, OS presence and keychain token. D2 also edits `02-operator-channel.adoc:140`.
> - The "HEAD c4dc9bb4" and "HEAD 3dea04b2" stamps are stale. No landed plan touches this spec.

> **Re-grounding 2026-12-07** (cleanup, read-only, at `main` `616e64c6`; NOT an emit; binds over the body and the earlier notes where they differ; the claim verdicts are stamped `by ui-improvements/cleanup`). HELD by the operator: L-1 stays deferred, no milestone is scheduled. The ADR location is contradictory: the body and the Standing Constraints say `plan-marshall-documentation`, the notes of 2026-11-25 and 2026-11-28 say `doc/adr/003-*.adoc` in THIS repository (the notes bind). The option set must be reconciled with L-1's three open bullets (`later-improvements.adoc:21-26`, read at the sibling repository's local ref, 2026-11-30).

## Objective

Record the operator's decision of 2026-12-09 and bring the specifications, the requirements and the review documents into line with it:

- **Sandbox first.** The boundary between a model's shell and the operator endpoints is the harness's OS-level sandbox, configured as part of the supported harness setup: it keeps the model's commands from reading `<PM_MCP_BASE>` (the runtime token `run/runtime.token`) and from reaching `run/runtime.sock`. The harness permission rules the bundles install (`Read`/`Edit` of the machine root, `Bash(pm-operator:*)`) stay as defence in depth and are never described as a boundary: the Claude Code documentation says such rules match the command text as written and "aren't a security boundary around the program".
- **No local proof of presence.** The product adds no operator passphrase, no operator session and no OS user-presence prompt (Touch ID, polkit). Reasons recorded in the ADR: there is no privilege boundary between the model and the user (a verifier file is writable by the same OS user, and a session token is readable by it); presence proves a human, not the intent of one act; the cost is friction on every operator act, a recovery path that is itself a bypass, a test seam and a mock-runtime bypass, and a false sense of security; and none of the harnesses studied (Claude Code, Codex, Gemini CLI, OpenCode) asks its user for one, they confine the model instead.
- **Nothing that is risky in the harnesses** (the operator, 2026-12-09). What the product states about a harness sandbox is limited to what it can verify. A gap is stated as a gap and never as a guarantee: the Claude Code sandbox is off by default, native Windows runs commands unsandboxed, Linux socket blocking needs the optional seccomp filter, hooks and MCP servers run outside it, and the model can ask for an unsandboxed retry (a human prompt, or off with `allowUnsandboxedCommands: false`); OpenCode has permission rules only, as far as the research found. The product changes no harness setting outside the existing operator-gated install flow, and this plan implements no setting.
- **Device roles and step-up for the web adapter stay deferred and undecided**: they answer a different threat (a lost or shared paired browser), so `L-1` shrinks to that one item.

Source of this plan (read before scoping):

- `doc/claude_review/cli/cross-cutting/plan.adoc#CLI-CC-S-06`
- `doc/claude_review/cli/cross-cutting/proposals.adoc#CLI-CC-P-05`
- the research of 2026-12-09 (harness documentation of Claude Code, Codex, Gemini CLI, OpenCode, and the step-up literature for agents), summarised in `## Operator Decision 2026-12-09` below.

## Deliverables

1. **Decision record**
   - What: `doc/adr/003-operator-channel-sandbox-first.adoc` in `pm-mcp-clients` (from `doc/adr/template.adoc`) and its row in `doc/adr/README.adoc`. It records the decision above, the alternatives (operator passphrase with session, OS user presence, device roles with step-up) with the reason each is rejected or deferred, how the harnesses studied handle the same problem (with their documentation as sources, and what was not read), the consequences and the gaps. It states only what the research read; a harness whose primary page was not read is listed as not read.
   - Persona: plan-marshall:persona-documenter
   - Skills: pm-documents:ref-asciidoc, pm-documents:ref-documentation
   - Done when:
     - The ADR exists, names the decision, the rejected and deferred alternatives and the gaps, and its row is in `doc/adr/README.adoc` (evidence order: `none`)
2. **Client specifications**
   - What: in `pm-mcp-clients`, `doc/specification/cli-and-security/02-operator-channel.adoc` items 2 and 3 (the CLI checks stand as the guard against accidental invocation; the accepted risk is stated against the sandbox: where the harness sandbox is on and configured, the model cannot reach the token or the socket, and where it is absent the residual risk of the first iteration stands; no passphrase, session or presence proof is planned; device roles and step-up stay deferred), `01-cli-and-installer.adoc` (the `L-1` sentence near line 354) and `doc/specification/harness-integration/02-bundle-manifest.adoc` (the recommended-permission-rules paragraph near line 327: a recommended sandbox setting per harness that has one, with the gaps listed; it adds no manifest element kind and the install of it is a follow-up).
   - Persona: plan-marshall:persona-documenter
   - Skills: pm-documents:ref-asciidoc, pm-documents:ref-documentation
   - Done when:
     - The three specification files state the decided boundary and link ADR 003, and `doc-review` reports no finding on them (evidence order: `none`)
3. **Review documents**
   - What: in `doc/claude_review/cli/cross-cutting/`, `plan.adoc` (`CLI-CC-S-06`), `proposals.adoc` (the "Replace It Later" part of `CLI-CC-P-05`) and `verification.adoc` (`CLI-CC-V-08`: the check becomes "ADR 003 exists, records the operator's decision, and `PM-SEC-3` and `L-1` state it"); the `findings.adoc` and `analysis.adoc` pointers to "replace the guard with a proof of presence" are re-read and changed where they say a proof of presence is planned.
   - Persona: plan-marshall:persona-documenter
   - Skills: pm-documents:ref-asciidoc, pm-documents:ref-documentation
   - Done when:
     - No review document of `cross-cutting/` says a proof of presence is planned, and `CLI-CC-V-08` states the new check (evidence order: `none`)
4. **Requirements and concept documents** (sibling repository `plan-marshall-documentation`, its own pull request)
   - What: `doc/later-improvements.adoc` `L-1` (heading and body reduced to device roles and step-up for the web adapter; the passphrase and OS-presence bullets removed with a "decided against, ADR 003" note and the anchor `#L-1` kept), `doc/Requirements.adoc` (the sentence near line 448), `doc/requirements/08-security.adoc` (`PM-SEC-3`, near lines 57, 60 and 164), `doc/roadmap.adoc` (near lines 208 and 763), `doc/specification/runtime-model/01-processes-and-transport.adoc` (near line 112) and `doc/specification/cli-and-security/03-web-server.adoc` (near lines 126 and 151).
   - Persona: plan-marshall:persona-documenter
   - Skills: pm-documents:ref-asciidoc, pm-documents:ref-documentation
   - Done when:
     - Those files state the decided boundary and none says a passphrase, an operator session or an OS-presence proof is deferred or planned, and its pull request is open with its review handled (evidence order: `none`)
5. **Engine specification pointer** (sibling repository `pm-mcp-core`, its own pull request)
   - What: `doc/specification/job-runtime/02-confinement-and-environment.adoc` near line 37 (the `L-1` link sentence) states the decided boundary and links ADR 003; the runtime token paragraph there is re-read.
   - Persona: plan-marshall:persona-documenter
   - Skills: pm-documents:ref-asciidoc, pm-documents:ref-documentation
   - Done when:
     - The sentence states the decided boundary and its pull request is open with its review handled (evidence order: `none`)
6. **Follow-up record**
   - What: the last section of ADR 003 names what this plan does NOT do and the operator has not staged: the sandbox setting as a bundle manifest element and its install, the doctor check that reports whether the harness sandbox is on, and the open questions below; the pull request body repeats it.
   - Persona: plan-marshall:persona-documenter
   - Skills: pm-documents:ref-asciidoc, pm-documents:ref-documentation
   - Done when:
     - The ADR section exists and names those three follow-ups (evidence order: `none`)

Open questions the lane records in the ADR and never answers by assumption: does `pm-mcp serve --job` (allowed for the model) need the runtime socket, so that it must be excluded from a sandbox; is a unix socket reachable from a sandboxed command by default on macOS (the Claude Code page does not say); what do the primary pages of Gemini CLI, OpenCode, Cursor and Antigravity say (not read).

## Standing Constraints

- ZERO Sonar findings (the operator, 2026-11-05): the pull request merges with 0 open new-code issues (SonarCloud project `plan-marshall_pm-mcp-clients`), read at the pull request head after the push (`unknown` for a failed read, never `0`); every open issue is fixed in a commit of THIS pull request, and a dismissal is made only on the operator's selection. State `sonar_open_new_issues=N` in the landing message. This is a merge gate, not a deliverable's Done-when.
- No new dependency or plugin unless this spec names it as approved by the operator.
- Three pull requests, one per repository, each with its own review handling: `pm-mcp-clients` (deliverables 1, 2, 3, 6), `plan-marshall-documentation` (deliverable 4) and `pm-mcp-core` (deliverable 5). The documentation repository and the engine repository follow their own `CLAUDE.md` and the `doc-review` of their checkout. The decision is recorded and is not re-opened by the lane: it asks the operator no question about the boundary.
- This project analyses its pull requests with SonarCloud (project `plan-marshall_pm-mcp-clients`, `.github/project.yml`; provider `plan-marshall:workflow-integration-sonar` and step `default:sonar-roundtrip` in `.plan/marshal.json`) — treat it as `sonar: configured` even where `runbook_lane resolve` reports `not_configured` (its `credentials_config` block is missing; see the epic's Watches). An open Sonar issue is fixed in a pushed commit, or dismissed with a stated reason recorded as `{issue-key}: {reason}` in the run's progress record and transmitted through the plan-less transition verb, `plan-marshall:workflow-integration-sonar:sonar_rest transition --issue-key {key} --transition {falsepositive|wontfix}`. A dismissal the run cannot transmit is a blocker, never a silent pass. The merge gate reads the open-issue count at the head — `0` confirmed, or every remaining issue dismissed — and an `undecidable` read blocks, with one exception. CI skips `build`, `quarkus-alignment` and `sonar-build` when every changed file of the pull request matches the organisation's docs-only ignore list (`**/*.adoc`, `**/*.md`, `doc/**`, `.plan/**` and the further globs of `build-paths-filter-spec`), because such files change nothing a build or an analysis produces. When the pull request's changed files all match that list, `build / conclusion` passed and `build / sonar-build` is skipped, the `undecidable` read is the expected outcome: record it as `undecidable (docs-only skip)` and it does not block. A changed file outside the list runs the full build, and the rule above applies unchanged.

## Claim Labels

- OBSERVED: the review of 2026-10-25 states this work in `doc/claude_review/cli/cross-cutting/plan.adoc#CLI-CC-S-06`, `doc/claude_review/cli/cross-cutting/proposals.adoc#CLI-CC-P-05` — read at `doc/claude_review/cli/cross-cutting/plan.adoc`
  - verdict: corroborated | checked_at: 09d0fa498a5495c2c5dc4ca43bc128f56b60254e | by: ui-improvements/cleanup | rescoped: n/a | evidence: cross-cutting/plan.adoc:58-59 CLI-CC-S-06; proposals.adoc:97-98 CLI-CC-P-05; verification.adoc:58 CLI-CC-V-08 (re-read at 09d0fa498a5495c2c5dc4ca43bc128f56b60254e after the 2026-12-09 re-scope)
- RESOLVED 2026-12-09 (was HOLD of the design audit 2026-11-02, inbox design-audit-001): the operator decided sandbox first and no local proof of presence; L-1 shrinks to device roles and step-up for the web adapter; this plan records the decision and updates the documents (the Operator Decision section).
  - verdict: corroborated | checked_at: 09d0fa498a5495c2c5dc4ca43bc128f56b60254e | by: ui-improvements/cleanup | rescoped: n/a | evidence: operator decision 2026-12-09 (sandbox first, no local proof of presence); later-improvements.adoc:17-26 at documentation 364da47; 02-operator-channel.adoc:138-140
- Verify-first clause: the review was written against HEAD `c4dc9bb4` and read code only to confirm causes. Before each deliverable, re-read the named files at the current HEAD and confirm or refute every HYPOTHESIS above; a refuted cause re-scopes the deliverable and is reported, never silently worked around.
  - verdict: unverifiable | checked_at: 09d0fa498a5495c2c5dc4ca43bc128f56b60254e | by: ui-improvements/cleanup | rescoped: n/a | evidence: procedural verify-first clause

- OBSERVED: the runtime token and socket are `<PM_MCP_BASE>/run/runtime.token` and `run/runtime.sock`, both mode 0600 — read at `pm-mcp-core/doc/specification/filesystem-layout/02-machine-runtime.adoc:97-98`
  - verdict: corroborated | checked_at: 09d0fa498a5495c2c5dc4ca43bc128f56b60254e | by: ui-improvements/cleanup | rescoped: n/a | evidence: pm-mcp-core filesystem-layout/02-machine-runtime.adoc:97-98 (runtime.token, runtime.sock, mode 0600), read 2026-12-09
- OBSERVED: the bundles install `Read`/`Edit` deny rules of `{pm_mcp_base}/**` and `Bash(pm-operator:*)` and no sandbox setting — read at `doc/specification/harness-integration/02-bundle-manifest.adoc:283-285,327`
  - verdict: corroborated | checked_at: 09d0fa498a5495c2c5dc4ca43bc128f56b60254e | by: ui-improvements/cleanup | rescoped: n/a | evidence: 02-bundle-manifest.adoc:283-285 (Read/Edit {pm_mcp_base}/** and Bash(pm-operator:*) deny rules) and :327; no sandbox kind in the manifest (grep sandbox returns none), read 2026-12-09
- OBSERVED: `L-1` lists three bullets (operator passphrase with PBKDF2, OS user presence, device roles with step-up) — read at `plan-marshall-documentation/doc/later-improvements.adoc:17-26`
  - verdict: corroborated | checked_at: 09d0fa498a5495c2c5dc4ca43bc128f56b60254e | by: ui-improvements/cleanup | rescoped: n/a | evidence: later-improvements.adoc:17-26 three bullets, read 2026-12-09 at documentation 364da47

## Expected Surface

- OBSERVED: `doc/adr/README.adoc` — present at HEAD cc65cc98
- OBSERVED: `doc/adr/003-operator-channel-sandbox-first.adoc` — absent at HEAD cc65cc98; created by this plan
- OBSERVED: `doc/specification/cli-and-security/02-operator-channel.adoc` — present at HEAD cc65cc98
- OBSERVED: `doc/specification/cli-and-security/01-cli-and-installer.adoc` — present at HEAD cc65cc98
- OBSERVED: `doc/specification/harness-integration/02-bundle-manifest.adoc` — present at HEAD cc65cc98
- OBSERVED: `doc/claude_review/cli/cross-cutting/plan.adoc` — present at HEAD cc65cc98
- OBSERVED: `doc/claude_review/cli/cross-cutting/proposals.adoc` — present at HEAD cc65cc98
- OBSERVED: `doc/claude_review/cli/cross-cutting/verification.adoc` — present at HEAD cc65cc98
- OBSERVED: `doc/claude_review/cli/cross-cutting/findings.adoc` — present at HEAD cc65cc98
- OBSERVED: `doc/claude_review/cli/cross-cutting/analysis.adoc` — present at HEAD cc65cc98

The files of the sibling repositories `plan-marshall-documentation` (deliverable 4) and `pm-mcp-core` (deliverable 5) are named in the deliverables and are not in this repository's Expected Surface by design.

## Dependencies and Sequencing

- Depends on: PLAN-14
- Dependency notes (moved out of the declaration by the cleanup of 2026-12-05, which holds plan ids only so that `corpus dependencies` can read it; the text is unchanged): `PLAN-14` (`cli-gate-scope`)
- Overlaps with: none known at staging
- Adjacent to: none

## Re-grounding 2026-11-07 (cleanup)

Checked at `aa3a9be3`. Still HELD (design audit 2026-11-02, milestone unplanned): the sibling repository `plan-marshall-documentation` has no ADR or option text for L-1 (it appears only in `doc/later-improvements.adoc` and `doc/requirements/08-security.adoc`); `doc/plans/proof-of-presence.adoc` is absent. The deliverables put the ADR and the requirement change in that sibling repository (`doc/Requirements.adoc`, `doc/requirements/08-security.adoc`, `doc/later-improvements.adoc`, the ADR file): they are not in this repository's Expected Surface by design. Emit only on an operator decision recorded on L-1.

## Re-grounding 2026-11-10 (cleanup, at `cc0d62af`)

This section supersedes the spec text and earlier notes where they differ.

- Claims 0 and 1 corroborated: the HOLD stands — L-1 stays deferred with no milestone (plan-marshall-documentation
  `doc/later-improvements.adoc:17-25`, `requirements/08-security.adoc:56,59`). PLAN-14 landed (#277).
- Gap if ever emitted: the ADR has no home (the documentation repository has no ADR directory for the product's own
  decisions); name the path or record the decision in the L-1 entry.
- Disposition: stays HELD (the operator's), re-ground again when the L-1 milestone is planned.


## Re-Grounding 2026-11-25

Re-grounded by the cleanup of 2026-11-25 (read-only sub-agent, contradictions spot-checked by the orchestrator) at `3dea04b2`, against the code and the design and specification changes since 2026-11-15: #570 (`20f971fe`: `over_size`, `epic.overlap_found`, `stale`→`unreadable`, the phase `sanity-check`), pm-mcp-core #607/#614 and plan-marshall-documentation #201/#202 ("observe facts instead of predicting them", two rounds), clients #578 (protected project configuration waits for the operator's decision) and the inbox messages `doc-review-2026-11-17-001` and `doc-review-2026-11-24-001`. **This section binds over the body where they differ.**

- No claim contradicted; stays held (L-1 deferred, no milestone).
- If ever emitted: the ADR goes to `pm-mcp-clients` `doc/adr/` (ADR 001; plan-marshall-documentation has no ADR directory), and D2 also changes `doc/specification/cli-and-security/02-operator-channel.adoc:140` item 3 (the client specifications moved here on 2026-11-18).

## Re-Grounding 2026-11-28 (at `33aed802`)

Re-grounded by the cleanup of 2026-11-28: a read-only leaf, with the verdicts stamped by the orchestrator. It covers #576 through #612, among them PLAN-55, PLAN-135 (web chat core), PLAN-199 (predictions and `over_size` removed), PLAN-198 (ADR 002: tests read no documentation, and design text sections are link-only) and PLAN-138 (terminal chat). **This section binds over the body and the earlier sections where they differ.**

- **Held, unchanged.** L-1 is still deferred, with no milestone (documentation `later-improvements.adoc:17-25`; the roadmap names no L-1).
- If it is ever emitted, its ADR is number **003**: `doc/adr/002-tests-read-no-documentation.adoc` exists (#611).

## Operator Decision 2026-12-09 (binds over every earlier section and note where they differ; supersedes the Re-Scope and Correction notes of the same day, which are removed)

The operator, after an adversarial review of the concept and a research of other harnesses: **"sandbox first, no local proof of presence. We can not do aspects that are risky in the harnesses. Update all plans and documentation accordingly."** The HOLD of 2026-11-16 and 2026-11-18 is lifted: the decision exists, and this plan records it and updates the documents. The Objective states it.

What the research of 2026-12-09 found (the lane re-reads it; the ADR cites only what it read):

- The specification: the CLI checks "guard against accidental and naive invocation" and any same-user process holding the runtime token can call the operator endpoints (`02-operator-channel.adoc` item 3; `L-1`). The token is `<PM_MCP_BASE>/run/runtime.token` (mode 0600, rewritten at every start) and the socket is `run/runtime.sock` (mode 0600).
- The bundles install only harness permission rules (`Read`/`Edit` of the machine root, `Bash(pm-operator:*)`) and no sandbox setting (`02-bundle-manifest.adoc:283-285,327`).
- Claude Code: the sandbox is OS-level (Seatbelt, bubblewrap), off by default, applies to the shell and its child processes; `sandbox.filesystem.denyRead` denies reads of a path, `network.allowUnixSockets` governs sockets, `failIfUnavailable` and `allowUnsandboxedCommands: false` keep it from being bypassed; Read/Edit deny rules cover the built-in tools and some recognised commands, "In Bash, some commands can still read or change a denied file"; a Bash deny rule matches the command text as written and "isn't a security boundary around the program"; hooks and MCP servers run outside the sandbox. Codex (Seatbelt, bwrap and seccomp; `.git`, `.codex`, `.agents` and `.aws` read-only in workspace-write) and Gemini CLI (Seatbelt or gVisor, trusted folders, a policy engine) confine the model the same way; OpenCode has allow, ask and deny rules (the research found no sandbox). None asks its user for a passphrase or a presence proof.
- The step-up literature for agents (WorkOS, MojoAuth: vendor blogs) puts approval on a channel the agent cannot originate or render, with a fresh credential bound to the exact act, single-use and short-lived, for a risk tier only; it names prompt-bombing and approval fatigue. That maps onto the paired web device and is the deferred part of `L-1`.

Consequences for the ledger: PLAN-63's check `CLI-CC-V-08` is "ADR 003 exists, records the decision, and `PM-SEC-3` and `L-1` state it" and can read `verified` once deliverable 1 and 4 have landed. The follow-ups named in deliverable 6 are NOT staged: the operator words every staging.

## Hand-Off Command

Lane: `runbook` (run with opencode).

```text
/plan-marshall-runbook-lane plan=.plan/orchestrator/ui-improvements/plans/PLAN-24-cli-proof-of-presence-decision.md
```

## Write-Boundary

The plan implementing this spec touches only its own repository source and tests (and, where a deliverable says so,
the sibling repository `plan-marshall-documentation`). It creates and edits NO file under `.plan/orchestrator/` other than its own
`inbox/{sender}-{seq}` message — the orchestrator owns every other ledger write — and reports
its outcome through its PR and its inbox message. The inbox exception's qualifiers and the
sole sanctioned write mechanism are stated in
`persona-plan-orchestrator/standards/orchestration-model.md` § Ledger Write-Boundary.

## Merge Rule (Amendment 2026-11-12)

Added by the orchestrator after PLAN-32 (#415) merged without an operator question because its spec had no merge clause. It supersedes
any text here that differs.

- The pull request is merged only after at least one CodeRabbit review of some head with its findings handled. A lane's "standing review
  authorization" does not replace it. If CodeRabbit refuses on quota, stop and ask the operator.
- The run merges only when every review thread has a reply and is resolved, and every review body item (outside-diff,
  nitpick, "additional comments") has a reply on the PR, not only a fix.
- The pull request body states the thread count, the resolved count and the review-body items with their count
  (`unresolved_review_threads=`, `review_body_findings_total=`, `review_body_findings_handled=`), read through `ci pr comments`.
- The run merges the pull request itself once these gates hold, without a further word of the operator (`CLAUDE.md`, Git Workflow, #423). Commits end with `Co-Authored-By: plan-marshall <noreply@cuioss.de>`. The pull
  request body carries no generator footer.
