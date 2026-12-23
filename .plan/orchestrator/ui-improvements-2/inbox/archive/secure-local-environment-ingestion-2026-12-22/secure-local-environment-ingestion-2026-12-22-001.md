envelope_version=1
sender_type=orchestrator
sender_id=secure-local-environment-ingestion-2026-12-22
epic=ui-improvements-2
kind=finding
created=2026-12-22T20:29:08Z

# Withheld files in `pm-exec`, and a release age for npm packages (code follow-ups)

From the ingestion of an article on a stolen API key and the hardening of a workstation (analysis
`doc/articles/secure-local-environment.adoc` of plan-marshall-documentation), on the operator's decisions. The
specifications landed in pm-mcp-core #1181 (`7d7ba1382`), pm-mcp-clients #931 (`2c750cb0c`) and
plan-marshall-documentation #277 (`b41dc51`). No code was touched. Built today is read at `2c750cb0c`. This epic is the
only open one of the repository; neither item is UI work, so it may hold them in its register until the operator places
them.

## 1. A worker is refused the files the runtime names (Milestone 4, package `exec-hardening`)

- Target: `pm-exec` refuses a worker's read, write, rename and removal of each file the runtime names as withheld: on
  Linux by a mount without any permission bit in the worker's mount namespace, on macOS by the sandbox profile.
- Specification: `doc/specification/job-runtime/02-confinement-and-environment.adoc#withheld-files` and
  `#macos-confinement`. Watch: `PM-WATCH-JOB-54` of pm-mcp-core. The task is the last of the package's list.
- Built today: the launcher creates no mount namespace and applies no macOS sandbox profile; its report states
  `git_metadata: unenforced` as a constant (`pm-exec/src/main/java/de/planmarshall/exec/Launcher.java:285`,
  `package-info.java:82-86`). The option list (`Command.java:23-40`) has none for a withheld file.

## 2. A release age for the npm packages (package `npm-release-age`)

- Target: `pm-web-app` and `pm-web-e2e` get an npm entry with a cooldown in `.github/dependabot.yml` and
  `min-release-age` in an `.npmrc` each.
- Package: `doc/plans/npm-release-age.adoc`, `open`, no dependency. Setup rule: `doc/developer/project-setup.adoc`, _Not
  Set Up Yet_, of plan-marshall-documentation.
- Built today: `.github/dependabot.yml` has the ecosystems `maven` (`:17`) and `github-actions` (`:35`) only; neither
  module has an `.npmrc`.

## Recommended actions

1. Item 1 needs the worker's mount namespace, which the read-only git metadata needs as well: build both in one plan, with
   the option's name agreed with pm-mcp-core, whose epic `pm-mcp-core-closure` has the runtime's share.
2. The plan proves `PM-WATCH-JOB-54` in `PmExecIT`; the item itself lives in pm-mcp-core.
3. Item 2 is small and stands alone. It ends with a change in plan-marshall-documentation, which the package names.
