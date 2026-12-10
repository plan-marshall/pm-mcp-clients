# Brief: PLAN-24 deliverable 4 — the requirements and concept documents state the operator-channel decision (a lane run in `plan-marshall-documentation`)

epic: ui-improvements
written: 2026-12-09 (the orchestrator, on the operator's word: "1", carrying D4 and D5 as two lane runs in the sibling checkouts)
status: NOT a queued plan of this epic. A self-sufficient spec for ONE lane run started by the operator in a checkout of `plan-marshall/plan-marshall-documentation` (a branch off `origin/main`; the checkout at `/Users/oliver/git/plan-marshall-documentation` was on `main`, clean, at `364da47` on 2026-12-09). The orchestrator starts nothing and writes nothing in that repository. **Caveat for the operator:** whether the runbook lane accepts a spec path outside the repository it runs in is not confirmed; if it does not, copy this file into that repository's work-package folder and give the lane that path.

**Update 2026-12-10 (the orchestrator, before the operator starts this run):** PLAN-251 is merged in `pm-mcp-clients` (#800, `cd7cb489`), so ADR 003 on `main` already carries the corrections named below; read it at that commit. `origin/main` of this repository moved after the lines below were read (the checkout was at `364da47`, `origin/main` is `dc8a3c1` on 2026-12-10): start from a branch off `origin/main`, never from a stale checkout, and re-read every line anchor below at that head before editing; a hit that moved or no longer holds is reported, not fixed on a belief.

## Why

PLAN-24 (#791, `landings/PLAN-24.md`) recorded the operator's decision of 2026-12-09 in `pm-mcp-clients` (ADR 003, the client specifications, the review documents). Its deliverable 4 lives here and was not done because a lane cannot write a sibling repository. Until it lands the documents of this repository say the opposite of the decision: `L-1` lists an operator passphrase and OS user presence as open items, and `PM-SEC-3` says a user proof is deferred. The check `CLI-CC-V-08` of `pm-mcp-clients` cannot pass until then.

**The decision (binding, not reopened):** sandbox first, no local proof of presence. The boundary between a model's shell and the operator endpoints is the harness's OS-level sandbox where it is on and configured. The permission rules a bundle installs and the checks of `pm-operator` stay as defence in depth and as the guard against accidental invocation, and are never described as a boundary. The product adds no operator passphrase, no operator session and no OS user-presence prompt. Device roles with step-up for the web adapter stay deferred and undecided. Harness gaps are stated as gaps and never promised. The record is `doc/adr/003-operator-channel-sandbox-first.adoc` in `pm-mcp-clients` (merge `0f39fc63`); read it first.

**Facts to carry and facts NOT to carry.** Do not write that the unsandboxed retry of Claude Code is "a human-answered prompt" (it depends on the permission mode, and commands matching `excludedCommands` still run unsandboxed), and do not write that Codex has no setting that denies reads (it documents `permissions.<name>.filesystem.<path>` with `"deny"`); PLAN-251 of `pm-mcp-clients` corrects both statements in ADR 003. If the text you write has to name a harness, name only what ADR 003 records as read, and say "not read" for the rest.

## Deliverables

1. **`L-1` is reduced** — `doc/later-improvements.adoc:18-26`
   - Today: the title "L-1: Operator Proof Beyond the CLI Checks" (`:18`); `:20` "a proof against a model that deliberately defeats them needs a user secret or OS user presence, which the first iteration does not ask for"; `:22` the "Accepted limitation" names only the checks and the deny rule and no sandbox; `:24` `[ ]` an operator passphrase (PBKDF2-HMAC-SHA256 hash in `<PM_MCP_BASE>/state/operator.json`) exchanged for an operator session; `:25` `[ ]` OS user presence (macOS LocalAuthentication/Touch ID, Linux polkit); `:26` device roles and step-up for the web adapter.
   - Do: remove the passphrase and the OS-presence items (the decision rejects them; say so in one sentence with a link to ADR 003 in `pm-mcp-clients`), keep the device-role and step-up item as deferred and undecided, retitle the entry to what remains, keep the anchor `L-1` (other documents link it), and state the accepted limitation as the decision states it (the boundary is the harness sandbox where on and configured; the checks are defence in depth).
2. **`PM-SEC-3` and the requirements text** — `doc/requirements/08-security.adoc:57,60,164` and `doc/Requirements.adoc:447-448`
   - Today: `08-security.adoc:60` "a user proof the model cannot produce is deferred (link:later-improvements.adoc#L-1 ...)"; `:57` "No passphrase, operator session, or operator credential exists (L-1)"; `:164` "Roles and step-up are deferred (L-1)"; `Requirements.adoc:447` "The operator proof is the own checks of `pm-operator`" and `:448` "the checks and the harness rule ... guard against accidental and naive invocation ... and a user proof the model cannot produce is deferred (L-1)".
   - Do: state the decided boundary in `PM-SEC-3` and the two `Requirements.adoc` lines (the sandbox where on and configured; the checks and the deny rule as defence in depth; no passphrase, session or presence proof is planned), keep `:164` (device roles and step-up deferred), and re-point the L-1 links to what L-1 now holds.
3. **The roadmap and the runtime model** — `doc/roadmap.adoc:208,763`, `doc/specification/runtime-model/01-processes-and-transport.adoc:112`, `doc/specification/cli-and-security/03-web-server.adoc:126,151`
   - Today: `roadmap.adoc:208` "operator checks (link:later-improvements.adoc#L-1 ...)" attributes the accepted limitation to L-1; `:763` links L-1 for device roles (stays valid); `01-processes-and-transport.adoc:112` "On `/api/v1` it reaches the operator endpoints, whose proof is checked by `pm-operator` only; this is the accepted risk of the operator channel (...; L-1)"; `03-web-server.adoc:126` "Roles ... and step-up ... are deferred (L-1)" (consistent) and `:151` "Web access adds no boundary against processes of the same OS user: ... (L-1)".
   - Do: at `roadmap.adoc:208`, `01-processes-and-transport.adoc:112` and `03-web-server.adoc:151` name the sandbox as the boundary where on and configured and link ADR 003; stop attributing the accepted limitation to L-1; keep `roadmap.adoc:763` and `03-web-server.adoc:126`.
4. **Check the rest** — search the whole repository for `passphrase`, `operator session`, `PBKDF2`, `user presence`, `proof of presence`, `LocalAuthentication`, `polkit` and `L-1`, and report each remaining hit as stale, rejected alternative, or deferred device role; fix the stale ones in this run.

## Done when

- `grep -rn "PBKDF2\|LocalAuthentication\|polkit" doc/` finds nothing outside a sentence that names them as rejected; `grep -n "operator passphrase" doc/later-improvements.adoc` finds only that sentence.
- `grep -n "deferred (link:later-improvements.adoc#L-1" doc/requirements/08-security.adoc doc/Requirements.adoc` finds nothing in the sentence about a user proof the model cannot produce.
- Every link and anchor of the changed files resolves (the repository's `doc-review` and link check, as its `project-setup.adoc` states), and its output is summarised in the landing report.
- The landing report lists, per changed line, the file and line, and names the hits of item 4 that were left and why.

## Constraints

Follow that repository's `CLAUDE.md` and `doc/developer/project-setup.adoc` (branch, review, merge). Documents only; one pull request; commits end with `Co-Authored-By: plan-marshall <noreply@cuioss.de>`; no generator footer. A change to a requirement's wording is a change to a requirement: keep the requirement ids and their traceability rows intact.
