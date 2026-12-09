# Landing Analysis: PLAN-24 — operator-channel-sandbox-first (shipped, 3 of 6; D2's clause, D4 and D5 owed)

epic: ui-improvements
workstream: WS-05
pr: #791 (merged 2026-12-09, merge commit `0f39fc63`)

> Landing record of the lane run `rb-24-cli-proof-of-presence-decision` (message `rb-24-cli-proof-of-presence-decision-002.md`, created 2026-12-09T13:59:17Z, harness opencode, `deepseek-v4.1-flash/high`). Documents only: 11 files, +269 −33. `self-review:clear` after three rounds; CodeRabbit reviewed `968bbc59` (three findings, all fixed in `6b7fb81f`, no re-trigger needed), Sourcery raised nothing. `cleanup_owed=false`. Sonar `unknown` (documentation only, no PR analysis); nothing in the documents claims Sonar passed.
> **The split between the lane and the spec is the orchestrator's error, not the lane's.** The spec put six deliverables in one lane run, but D4 (`plan-marshall-documentation`) and D5 (`pm-mcp-core`) live in sibling repositories the lane cannot write, and D2's `doc-review` clause needs a skill that lives in the sibling repository. The lane asked the operator before any edit and the operator chose "proceed, report D2/D4/D5 not met"; it kept to that. A spec that names a sibling repository's file as a deliverable needs a lane run in that repository, never this one.

## Deliverable Fidelity vs Spec

| Deliverable (spec) | Verdict | Evidence |
|--------------------|---------|----------|
| D1 decision record | done | `doc/adr/003-operator-channel-sandbox-first.adoc` has status, date, context, decision, alternatives (passphrase and session, OS presence and a second keychain token rejected; device roles with step-up deferred; keeping the residual risk), consequences, sources and "What This Plan Does Not Do" (`:171-193`: the sandbox manifest element and its install, the "is the sandbox on" diagnostic, the open questions); README row `doc/adr/README.adoc:31-35`. Nothing the decision forbids appears: passphrase, session and presence appear only as rejected alternatives |
| D2 client specifications | done in substance, the `doc-review` clause NOT met | `02-operator-channel.adoc:139-140` (checks as the accidental-invocation guard, the boundary is the sandbox where on and configured, no passphrase, session or presence proof planned, device roles deferred), `01-cli-and-installer.adoc:354`, `02-bundle-manifest.adoc:327-347` (recommended sandbox setting per harness, NO new element kind, install named a follow-up; the manifest example `:283-285` still holds only the three `permission_rule` entries). The lane's substitute evidence (`asciidoc validate`, `docs review`, `verify-links`) could not be re-run by the leaf; links and anchors resolve by reading |
| D3 review documents | done | `plan.adoc:58-69`, `proposals.adoc:97-132` ("Narrow It Now, No Replacement"), `findings.adoc:126-152`, `analysis.adoc:41-48`, `verification.adoc:58-61` (CLI-CC-V-08 worded as PLAN-63 expects); a repo-wide grep finds no statement that a proof of presence is planned. CLI-CC-V-08 is a check definition with no status column, so it states nothing false, but it CANNOT pass today (see Defect M1) |
| D4 requirements and concept documents | NOT met | sibling repository `plan-marshall-documentation` |
| D5 engine specification pointer | NOT met | sibling repository `pm-mcp-core` |
| D6 follow-up record | done | ADR `:171-193` and the PR body name the sandbox element, the diagnostic and the three open questions |

Landing facts: `pr=#791`, `merge_state=merged`, `deliverables_done=3` of 6, `cleanup_owed=false`, `self-review:clear`, `unresolved_review_threads=0`, `review_body_findings_total=0`, `sonar_open_new_issues=unknown`, `total_tokens` and `plugin_version` `unknown` (unobserved by the lane, owe no paste). The one operator question the lane asked (before any edit) is recorded in the message; the free-text "continue" was correctly not taken as an option. One rule broken by the lane, by its own account: about eleven shell `grep` calls instead of the file tools; harmless here. One surface drift, disclosed in the PR body: `doc/design/terminal-client/README.adoc` (the idle-lock open point, see Defect m5).

## Three-Layer Analysis

Dispatch: one read-only leaf (general-purpose) over `git show 0f39fc63`, the diff to `7811d888`, the whole repository for stale remainder, both sibling checkouts and the public vendor pages. It ran no tool of the lane (`asciidoc`, `doc-review`, `verify-links`) and used no `gh`.

### Layer 1 — Specified
D1, D2, D3 and D6 say what the spec asked and nothing the decision forbids. Not honoured: the D2 `doc-review` clause (reported), D4 and D5 (reported). No contradiction between the ADR and the three specs.

### Layer 2 — Implemented (stale remainder)
**This repository: no stale promise remains.** The catalogue and code agree with the decision (`OperatorGate.java:22-27`, `operator.en.properties:720-722`, `operator.de.properties:720`, `pm-operator/README.md:11`). The remaining hits are rejected alternatives, deferred device roles or unrelated keyring "unlock" texts.

**The sibling repositories still say what the decision contradicts** (D4 and D5, read at `plan-marshall-documentation` `364da47` and `pm-mcp-core` `origin/main` `2269182b`):

1. `later-improvements.adoc` L-1: `:18` title, `:20`, `:22` (the accepted limitation names no sandbox), `:24` the operator passphrase with PBKDF2 and `:25` OS user presence as open `[ ]` items (`:26` device roles and step-up stay).
2. `requirements/08-security.adoc:60` PM-SEC-3 "a user proof the model cannot produce is deferred (L-1)"; `:57` and `:164` are consistent.
3. `Requirements.adoc:447-448`: the operator proof is "the own checks of `pm-operator`" and "a user proof the model cannot produce is deferred (L-1)".
4. `roadmap.adoc:208` misattributes the accepted limitation to L-1 once L-1 shrinks; `:763` stays valid.
5. `runtime-model/01-processes-and-transport.adoc:112` names only the CLI checks and links the stale L-1.
6. `cli-and-security/03-web-server.adoc:151` omits the sandbox; `:126` is consistent.
7. `pm-mcp-core` `job-runtime/02-confinement-and-environment.adoc:37` needs the decided boundary, ADR 003 and a re-pointed L-1 link.

The `plan-marshall-documentation` checkout is on `main`, clean, and can be branched. **The `pm-mcp-core` checkout at `/Users/oliver/git/pm-mcp-core` is on `chore/167-retarget-moved-spec-links` with four modified files and an upstream that is gone: it is not a safe base, D5 needs a fresh worktree off `origin/main`.**

### Layer 3 — Correct (the ADR's and the specs' factual claims, checked against the vendors' own pages)
- **Claude Code: verified verbatim** that a Bash rule matches the command text and "isn't a security boundary", the sandbox is off by default, native Windows is unsandboxed, MCP servers and hooks run outside it, `allowUnsandboxedCommands: false` disables the retry, the seccomp filter is optional. The macOS Unix-socket default is not stated by the page (the ADR correctly leaves it open).
- **Claude Code: CONTRADICTED in part (m1).** ADR `:47-48` and `:91` say the unsandboxed retry "is a human-answered prompt": the page says it depends on the permission mode (`bypassPermissions` runs it with no prompt, manual and `acceptEdits` prompt, auto mode has a classifier judge it, `dontAsk` denies it); and with the retry off, commands in `excludedCommands` still run unsandboxed, which the ADR does not list.
- **Codex: CONTRADICTED or outdated (m3).** The ADR (`:64-69`) and `02-bundle-manifest.adoc:337` say no Codex setting that denies reads is recorded; Codex's config reference now documents `permissions.<name>.filesystem.<path-or-glob>` with `"read" | "write" | "deny"` ("deny" denies reads). The cited `developers.openai.com/codex/security` page now answers 308 to a page that only points elsewhere. The protected paths and seccomp the ADR mentions are unverified.
- **Gemini CLI: verified**: the enable methods, the Seatbelt profile names (`permissive-open` default, `strict-open`, `strict-proxied` among six), "Sandboxing reduces but doesn't eliminate all risks". Missing in the spec (m9): the profiles are macOS-only and chosen by `SEATBELT_PROFILE`, and their effect on `<PM_MCP_BASE>` and the socket is unknown.
- **OpenCode:** the page shows allow/ask/deny rules and "the shell runs with the host user's filesystem, process, and network authority" and mentions no sandbox; the ADR hedges ("as far as the research found") but `02-bundle-manifest.adoc:338` and ADR `:91` drop the hedge (m2). **Cursor and Antigravity:** the ADR marks both "primary pages not read" and the bundle spec omits them (m4).
- Internal paths verified: `runtime.sock` and `runtime.token` mode 0600 at `MachinePaths.java:124,129`; the deny rules at `02-bundle-manifest.adoc:283-285`; the relay needs the socket (`03-relay.adoc:22,25`).

The harness reported that the leaf's output matched an instruction-shaped pattern (`bypass-permissions`): the string is Claude Code's own permission-mode name quoted from the vendor page, not an instruction; nothing in the report was acted on as one.

## Defects

**Major**
- **M1 — an interim cross-repository contradiction until D4 and D5 land.** The specification text and review documents here link L-1 and say passphrase and presence are not planned (`02-operator-channel.adoc:140`, `findings.adoc:128-129`, `proposals.adoc:130`, ADR `:141-143`), while L-1 still lists them as open items and PM-SEC-3 and `Requirements.adoc:448` still say a user proof is "deferred". CLI-CC-V-08 therefore cannot pass, and ADR `:141-143` says `PM-SEC-3` and `L-1` "state the same boundary", which is untrue today. **Until D4 lands the ledger must not mark CLI-CC-V-08 verified, and PLAN-63 must read its fail as expected, not as a defect.**

**Minor** (each with the smallest fix)
- m1 ADR `:47-48,91` "human answers" is wrong (see Layer 3): say the retry is answered by a prompt, a classifier or no one depending on the permission mode, and list `excludedCommands` among the gaps.
- m2 `02-bundle-manifest.adoc:338` and ADR `:91` state "OpenCode: no sandbox" flatly: add "as far as the page read states".
- m3 `02-bundle-manifest.adoc:337` and ADR `:64-69`: read the Codex pages again, update the row (a read-deny exists in permission profiles), re-label the redirected link, name "the Codex repository's `docs/sandbox.md`" unambiguously.
- m4 `02-bundle-manifest.adoc:334-338` omits Antigravity (a product harness id) and does not map "Gemini CLI" to it: add "Antigravity: primary page not read".
- m5 `doc/design/terminal-client/README.adoc:77-84` cites ADR 003 for closing the idle-lock open point, but the ADR never mentions an idle lock; the closure is the lane's inference worded as the operator's decision, and a closed item stays in the "open points" list: add one sentence to the ADR's consequences, move the closed point out of the list, word the README "follows from".
- m6 ADR `:74-77` cites the step-up literature (WorkOS, MojoAuth) without URLs and outside the "read" list `:159-164`: link or mark not re-read.
- m7 ADR `:14-16` omits the pm-exec confinement of runtime-launched worker shells (their read set excludes `<PM_MCP_BASE>`): scope the decision to the operator's coding-agent harness and note PM-SEC-5.
- m8 `Requirements.adoc:447-448` and `runtime-model/01-processes-and-transport.adoc:112` still name only the CLI checks: part of D4, not new work.
- m9 `02-bundle-manifest.adoc:336` (Gemini) recommends the strict profiles as if they met the read-denial condition: add macOS-only, `SEATBELT_PROFILE`, and the unknown effect on `<PM_MCP_BASE>` and the socket.

**Nit:** n1 ADR `:149` stale link label "The Proof of Presence"; n2 `02-bundle-manifest.adoc:329-347` hard-wrapped; n3 ADR `:67-68` "Read-only there means writes are denied" is confusing; n4 `analysis.adoc:48` "the real control" has no replacement control; n5 ADR `:147-150` Source lacks the PR number and work package link; n6 `02-operator-channel.adoc:140` carries research status ("the macOS socket default is unread") inside normative text and will rot.

## Reconciliation

- Status: `shipped` (3 of 6) with Open Defect 21 carrying D2's clause, D4, D5 and the defects above; PLAN-24 is NOT a clean ship and no summary may say it is.
- PLAN-63: its dependency on PLAN-24 stands as shipped; its `CLI-CC-V-08` will fail until D4 lands (note added to the spec); its claims are stale since `09d0fa49` and are re-stamped at its own emit.
- The Sonar watch "Sonar gate on documentation-only plans" is unchanged: the merge carried no Sonar analysis.
- Open for the operator (not staged): how D4, D5 and the corrections are carried (Open Defect 21).
