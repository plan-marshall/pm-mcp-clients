envelope_version=1
sender_type=plan
sender_id=claude-designer-redesign
epic=ui-improvements-2
kind=finding
created=2026-12-13T22:02:45Z

# Addendum to DR-1 (`claude-designer-redesign-001`) and DR-4 (`claude-designer-redesign-004`)

The pull request's review (plan-marshall/pm-mcp-clients#836) found two gaps in the split between the first step and
the whole rail; the document `doc/claude_review/ux/designer-redesign-2026-12.adoc` is corrected (`#agreed-flow`,
`#agreed-outline`, `#clusters`). Read these lines together with the two messages.

## DR-1, the first step

- The cursor's node, the node of a finding (DE-09) and `Enter` on a node keep today's lookup of each state's first
  line: the state ids come from the runtime's structure, and the client finds the line that opens each of them
  (`pm-web-app/src/lib/views/ProcessDesigner.svelte:221-237`). It reads no outcome and no binding from the text. A
  finding marks the state whose range holds its line. Deliverable 3's `Done when` for DE-09 and DE-18 rests on that
  lookup and needs no field of core.
- The outline of the first step shows each outcome as its words without a link, and each entry by its name only.
  Deliverable 2's `Enter` on a link applies to the call's link (open the called unit) only; the links to a target state
  and to an entry's bound state move to DR-4.

## DR-4, the request to core and the client after it

- The request adds, for each entry, its bound state and the line of its binding (`entry start -> …`), from core's
  `entryBindings` and `SourceLocation`; the validate answer's `entries` are names only today
  (`pm-api/src/main/java/de/planmarshall/api/designer/WorkflowValidationResult.java:110-114`).
- The client part adds the outline's links to the target state of each outcome and to the bound state of each entry,
  with a `Done when`: an `OutlineTree` test asserts `Enter` on an outcome's link and on an entry's link moves the
  selection to the target state (test-first).
