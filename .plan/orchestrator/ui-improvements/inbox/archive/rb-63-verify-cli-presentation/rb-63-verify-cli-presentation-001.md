envelope_version=1
sender_type=plan
sender_id=rb-63-verify-cli-presentation
epic=ui-improvements
kind=finding
created=2026-12-10T06:01:41Z

# Finding: `CLI-VD-V-01` fails its doc-review clause on one broken anchor

**Check:** `CLI-VD-V-01` of `doc/claude_review/cli/visual-design/verification.adoc` — the design documents state the
roles, the switch-off rules, the ASCII table, the grid and the brand line, and pass `doc-review`.

**Verdict:** `fail` (the subject clauses pass; the pass clause does not).

**Evidence:** the subject clauses hold — `doc/design/terminal-client/03-dialogues.adoc:282-330` states the five colour
roles, the switch-off rules and the ASCII table, `15-overview.adoc:48-56` the brand line, `15-overview.adoc:58-103` the
column grid. The three checks that replace `doc-review` (the spec's cleanup note) report: `docs review` 29 files, 0
issues; `asciidoc validate` 0 errors, 4 warnings (three pre-existing list-formatting warnings, one deprecated xref);
`verify-links` 864 links, 833 valid, **1 broken**:

```text
doc/design/terminal-client/04-console.adoc,27,"xref:15-overview.adoc#overview[The Overview]",broken,
Anchor 'overview' not found in 'doc/design/terminal-client/15-overview.adoc'
```

`15-overview.adoc` holds `[#overview-ways]`, `[#full-screen]`, `[#full-screen-layout]`, `[#full-screen-brand]`,
`[#full-screen-grid]`, `[#full-screen-project]` and no `overview` anchor. Running `verify-links` from the main checkout
(the four-levels-up cross-repository links resolve there) leaves exactly this one broken link, so it is not an
environment artefact.

**Plan concerned:** PLAN-07 (`cli-terminal-design-docs`). The xref and the missing anchor are the design corpus's; the
remedy is one anchor on the section the console document points at.

**Nothing was fixed:** this plan verifies only.
