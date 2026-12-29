# Recorded harness output

The lines of a real run that hold one tool call and its result, for `ShippedProfileCallIdTest`. The session and
request ids are scrubbed; the ids of the call are as the harness wrote them.

- `claude.jsonl`: Claude Code 2.1.358, two lines (the call, the result), recorded with
  `claude -p "Run the shell command: echo recorded-line . Then say done." --output-format stream-json --verbose`
- `opencode.jsonl`: OpenCode 2.6.7, one line that holds the call and its completed result, recorded with
  `opencode run --format json "Run the shell command: echo recorded-line . Then say done."`
