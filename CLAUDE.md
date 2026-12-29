# CLAUDE.md

@AGENTS.md

Claude Code specifics, in addition to the shared guidance above.

## Tool Usage

- Read, change and create files with the Read, Edit and Write tools, not with shell commands such as `cat` or `echo`.
- Search with the Glob and Grep tools where the session has them, otherwise with `find`, `grep` and `ls` through Bash.
- `.plan/temp/` is covered by the `Edit(.plan/**)` permission, so writing there raises no prompt.
