envelope_version=1
sender_type=plan
sender_id=claude-terminal-review
epic=ui-improvements-2
kind=finding
created=2026-12-14T19:35:06Z

# Finding fold into PLAN-2: one key vocabulary for both clients

Source: PLAN-17, `doc/claude_review/ux/terminal-assessment-2026-12.adoc`, section "The Key Matrix" (the terminal's keys read at `65b6a045`, PLAN-2's keys from its spec).

**What was compared.** The terminal client's keys today and as agreed on 2026-12-14 against the web app's keys as PLAN-2
stages them. `?` (help), `/` (filter) and one press of `Escape` (back) mean the same in both clients. Two do not:

- `g`: the first or top row of a list in the terminal (`g` / `G`, as in less and k9s); the first key of _go to a lens_
  in the web (`g`, then `1`–`9`).
- a digit: in the agreed terminal overview `1`–`4` choose a group (below 120 columns) and `1`–`9` act on a numbered row
  (from 120); in the web a digit after `g` names a lens by its position in the rail.

Both are reasonable inside their own client. The defect is that no document states the vocabulary the two share, so a
later change in either client can break the agreement unnoticed.

**Proposed fold (into PLAN-2 Deliverable 1, the written assessment `doc/design/web-app/keyboard.adoc`).** One column
"terminal" beside each act of the table: the terminal's key for the same act (`?`, `/`, `Esc`, `q`, `↑`/`↓`, `Enter`,
`o`, `E`/`R`/`S`), with the two differences above stated as intended, and a line that a change of a shared key is made in
both clients' design documents (`doc/design/terminal-client/02-levels.adoc`). Done when: the table carries the column and
the two differences, and a link to the terminal's key list (none). No code change in the web app follows from this fold.
