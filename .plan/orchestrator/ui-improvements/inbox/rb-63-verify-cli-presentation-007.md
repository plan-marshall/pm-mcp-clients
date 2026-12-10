envelope_version=1
sender_type=plan
sender_id=rb-63-verify-cli-presentation
epic=ui-improvements
kind=finding
created=2026-12-10T07:06:01Z

# Finding: `CLI-VD-V-02` fails on two raw `ESC[` literals outside `Style` and `Glyphs`

**Check:** `CLI-VD-V-02` of `doc/claude_review/cli/visual-design/verification.adoc` — no raw `ESC[` and no glyph
literal outside `Style` and `Glyphs`.

**Verdict:** `fail`.

**Evidence:** `RawEscapeGuardTest` passes its four tests, and the glyph half holds: no glyph literal stands outside
`Glyphs.java`. The raw-CSI half does not hold as written. `RawEscapeGuardTest` exempts two literals of its own on top
of `Style.java` — `INPUT_KEY_CSI = {"\u001b[5~", "\u001b[6~"}` (`RawEscapeGuardTest.java:61-63`) — and those two raw
`ESC[` sequences stand in `pm-operator/src/main/java/de/planmarshall/operator/tui/TuiKeyRegistry.java:124-125` as
`PAGE_UP` and `PAGE_DOWN`.

The guard's own Javadoc gives the reason ("the input-key constants of the registry, which are keys and not styling"),
and that reasoning is sound; but it is the guard's widening of the check, not the check's wording. The check says
`outside Style and Glyphs`, without an exemption for key sequences.

**What the check does prove:** apart from those two constants no raw CSI sequence stands outside `Style`, the glyph
scan covers every source of `pm-operator/src/main`, and the negative controls (`the guard fails on a planted glyph and
a planted raw escape`) show the scan is not vacuous.

**Plan concerned:** PLAN-38 (`cli-style-and-glyphs`), which owns the `Style` and `Glyphs` classes and the literal
guard. The smallest remedy is either the check's wording (name the input-key exemption) or the constants' home (move
the two page keys into `Glyphs`), and that is the check owner's call.

**Nothing was fixed:** this plan verifies only.
