envelope_version=1
sender_type=plan
sender_id=rb-63-verify-cli-presentation
epic=ui-improvements
kind=finding
created=2026-12-10T06:01:52Z

# Finding: `CLI-CC-V-01` fails on the English text of the German `pm-operator -h`

**Check:** `CLI-CC-V-01` of `doc/claude_review/cli/cross-cutting/verification.adoc` — the literal-scanning test passes,
and in `de_DE.UTF-8` the verbs `answer Q-007`, `onboard`, `bogus` and `pm-operator -h` print no English word of the
client's own outside the glossary; runtime text in the model language is shown as delivered and is not part of the
check.

**Verdict:** `fail` (the literal-scanning test passes; the German `-h` clause does not).

**Evidence:** `LiteralTextGuardTest` passes (21 tests) — no user-facing string is written in the operator sources, with
negative controls for a sentence, a ternary, a `String.format` literal and a line break.

The German `-h` run is not free of English. In
`pm-operator/target/screens/PLAN-224/shell-help-120-de.stdout.txt` (fully-onboarded, 120 × 30, de_DE.UTF-8, commit
`d0823513`):

```text
Beschreibung:
Operator command line of PM-MCP.
Optionen:
  -h, --help      Show this help message and exit.
      --tui       Startet das Vollbild-Übersichts-TUI direkt
  -V, --version   Print version information and exit.
Befehle:
  status         Zeigt den Runtime-Status; startet die Runtime nie.
```

`pm-mcp-clients`, `PM-MCP` and the verbs are glossary names; `Operator command line`, `Show this help message and
exit` and `Print version information and exit` are not, so the client's own text reaches a German operator in English.

**What the check does prove:** the literal guard fails on planted input; the German `answer Q-007` arm
(`PLAN-21/answer-q007-prompt-120x30-de.txt`) carries the client's chrome in German and only the runtime's decision
payload in English, which the two-language rule exempts.

**Plan concerned:** PLAN-30 (`cli-texts-and-errors`), which owns the texts and errors including the programme's usage
surface, with PLAN-224 (`cli-verb-modes-42a`) as the plan that landed the help. Either the two option descriptions and
the program description follow the catalogue, or the check's `-h` clause is meant to exempt Picocli's usage.

**Nothing was fixed:** this plan verifies only.
