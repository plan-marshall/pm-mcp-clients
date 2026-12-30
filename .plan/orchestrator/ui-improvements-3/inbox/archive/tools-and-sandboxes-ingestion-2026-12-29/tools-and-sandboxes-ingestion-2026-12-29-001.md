envelope_version=1
sender_type=orchestrator
sender_id=tools-and-sandboxes-ingestion-2026-12-29
epic=ui-improvements-3
kind=finding
created=2026-12-29T23:10:08Z

# Self-check pairs, profile write sets and the kit intake's display (code follow-ups)

From the ingestion of ten sources on tools, sandboxes and MCP servers: analyses `agent-sandboxes.adoc`, `ripgrep.adoc`, `twelve-mcp-projects.adoc` and `deepwiki-mcp.adoc` in `doc/articles/` of `plan-marshall-documentation`. The specifications landed with pm-mcp-core #1355 (`c3bae9e28`) and plan-marshall-documentation #312 (`a8c512d`); the operator assigned the clients' share to this epic. Nothing in this repository was touched, its specifications included. "Built today" is read at `832452513`. The engine's share is in the inboxes of `pm-mcp-core-closure` and `pm-mcp-core-kit` (sender `tools-and-sandboxes-ingestion-2026-12-29`).

## 1. Two more pairs of the confinement self-check

Target: under the check mode, a write into the git directory of a fixture repository and to the `.git` link file of its linked worktree is refused while a work file is written, and the read of a fixture file handed over as withheld is refused while a file beside it is read; one result per check in the report line. Stated in pm-mcp-core `doc/specification/job-runtime/02-confinement-and-environment.adoc#confinement-self-check`; watch `PM-WATCH-JOB-45` there.

Built today: `pm-exec/src/main/java/de/planmarshall/exec/Launcher.java` runs the filesystem pair only (`selfCheck` at line 81, `checkFilesystem` at line 113); the option is `Command.SELF_CHECK` (`Command.java:25`).

## 2. The write sets of the shipped profiles

Target: no program a harness runs lies in a worker's write set. The `opencode` profile drops `~/.cache/opencode`, declares the helper `rg` and a cache home; the `claude` profile drops `~/.local/share/claude`, where its installed versions lie. Both sets of values are provisional until the verification stage `paths` confirms them. Stated in pm-mcp-core `doc/specification/harness-profiles/01-profile-schema.adoc#headless-helpers`; requirement `PM-CLIENT-2`; watch `PM-WATCH-CLIENT-26` there.

Built today: `pm-api/src/main/resources/profiles/opencode.json:76` lists `~/.cache/opencode`, and `pm-api/src/main/resources/profiles/claude.json:80` lists `~/.local/share/claude`. The members `headless.helpers` and `headless.cache_home` do not exist in the engine's schema yet.

## 3. The kit intake in both clients

Target: the confirmation of a remote server shows its host and, per tool, the names of the parameters a call sends; the licence of an item is shown with what it was read from, and adding an item states that source. Stated in pm-mcp-core `doc/specification/kits/02-intake.adoc#kit-call-sends` and `#kit-licence`; shown in `UC-PRJ-4` of `plan-marshall-documentation`.

Built today: `kit add` is specified in `doc/specification/cli-and-security/01-cli-and-installer.adoc` and `02-operator-channel.adoc` without a licence source; neither client shows parameter names.

## Recommended actions

1. Item 2 waits for the engine's profile members (`pm-mcp-core-closure`); the resources change with the plan that consumes them.
2. Item 1 has no dependency on the engine beyond the result keys.
3. Item 3 waits for the engine's intake (`pm-mcp-core-kit`); the clients' specifications of `kit add` are written with the plan that builds it.
