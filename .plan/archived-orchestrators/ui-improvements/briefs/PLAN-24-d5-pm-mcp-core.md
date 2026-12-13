# Brief: PLAN-24 deliverable 5 — the engine's confinement page names the operator-channel decision (a lane run in `pm-mcp-core`)

epic: ui-improvements
written: 2026-12-09 (the orchestrator, on the operator's word: "1", carrying D4 and D5 as two lane runs in the sibling checkouts)
status: NOT a queued plan of this epic. A self-sufficient spec for ONE lane run started by the operator in a checkout of `plan-marshall/pm-mcp-core`. **Do not use `/Users/oliver/git/pm-mcp-core` as it stands:** on 2026-12-09 it was on `chore/167-retarget-moved-spec-links` (`cd05e7ab`) with four modified files and an upstream that is gone. Make a fresh worktree off `origin/main` (`2269182b` on 2026-12-09). The caveat of the sibling brief applies: whether the runbook lane accepts a spec path outside its repository is not confirmed; if it does not, copy this file into the repository's work-package folder.

**Update 2026-12-10 (the orchestrator, before the operator starts this run):** PLAN-251 is merged in `pm-mcp-clients` (#800, `cd7cb489`), so ADR 003 on `main` already carries its corrections; read it at that commit. `origin/main` of `pm-mcp-core` moved (`2269182b` when the line below was read, `cf5762d9` on 2026-12-10): make the fresh worktree off the CURRENT `origin/main` and re-read `job-runtime/02-confinement-and-environment.adoc:37` there before editing. Run this after the `plan-marshall-documentation` run merged, so the L-1 link points at the reduced entry.

## Why

PLAN-24 (#791, `landings/PLAN-24.md` in `pm-mcp-clients`) recorded the operator's decision of 2026-12-09: sandbox first, no local proof of presence. The engine's confinement page still points at `L-1` of `plan-marshall-documentation` as the home of the accepted risk, and `L-1` shrinks to device roles and step-up (the sibling brief `PLAN-24-d4-plan-marshall-documentation.md` carries that change). The decision and its record: `pm-mcp-clients` `doc/adr/003-operator-channel-sandbox-first.adoc` (merge `0f39fc63`); read it first.

**The decision (binding, not reopened):** the boundary between a model's shell and the operator endpoints is the harness's OS-level sandbox where it is on and configured; the checks of `pm-operator` and the permission rules a bundle installs are defence in depth and the guard against accidental invocation, never a boundary; no operator passphrase, session or presence prompt; device roles with step-up for the web adapter stay deferred and undecided.

## Deliverable

1. **`job-runtime/02-confinement-and-environment.adoc:37`** (read at `origin/main` `2269182b`)
   - Today: "Only on Linux without Landlock ... can a job read `<PM_MCP_BASE>`, the token included, like any process of the user; this lies within the same-user boundary accepted for the operator channel (link:...later-improvements.adoc#L-1[Later Improvements, L-1])."
   - Do: keep the factual part (the whole of `<PM_MCP_BASE>` is outside every job's read set, the job-private directory is excepted, the worker socket list exists; that paragraph was read accurate on 2026-12-09), and replace the closing clause so that it says the case lies within the same-user boundary the operator-channel decision accepts, name the decided boundary (the harness's sandbox where on and configured, for the operator's coding-agent harness; worker shells the runtime launches are confined by pm-exec itself and are a different matter), link ADR 003 and re-point the L-1 link to what L-1 holds after the sibling change (device roles and step-up only). Do not state that a harness sandbox confines the workers; do not state anything about a harness the page does not already name.
   - Search the whole repository for `L-1`, `proof of presence`, `passphrase`, `operator session` and `user presence` and report each remaining hit as stale, rejected alternative, or deferred device role; fix the stale ones in this run.

## Done when

- `grep -n "L-1" doc/specification/job-runtime/02-confinement-and-environment.adoc` shows a link that matches the sibling repository's L-1 after its change, and the sentence names the decided boundary and ADR 003.
- Every link and anchor of the changed file resolves (the repository's own link check and doc review), summarised in the landing report; the landing report names the hits of the repository search that were left and why.

## Constraints

Follow that repository's `CLAUDE.md` and project setup (branch, review, merge). Documents only; one pull request; commits end with `Co-Authored-By: plan-marshall <noreply@cuioss.de>`; no generator footer. Run this after, or together with, the sibling brief so that the L-1 link points at the reduced entry.
