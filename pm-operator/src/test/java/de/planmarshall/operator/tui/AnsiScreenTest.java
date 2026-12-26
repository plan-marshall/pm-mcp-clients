/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.operator.tui;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.params.provider.Arguments.arguments;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

/**
 * The shared ANSI parser: the same subset the full-screen view emits, parsed identically for the
 * in-memory terminal and the real pseudo-terminal.
 */
@DisplayName("AnsiScreen")
@EnableGeneratorController
class AnsiScreenTest {

    @Test
    @DisplayName("writes plain text line by line and wraps a line longer than the screen")
    void writesAndWraps() {
        var screen = AnsiScreen.parse("abc\r\ndef", 4, 3);

        assertAll(
                            () -> assertEquals("abc", screen.lines().get(0)),
                            () -> assertEquals("def", screen.lines().get(1)),
                            () -> assertEquals("abcd", AnsiScreen.parse("abcdef", 4, 2).lines().get(0)),
                            () -> assertEquals("ef", AnsiScreen.parse("abcdef", 4, 2).lines().get(1))
        );
    }

    @Test
    @DisplayName("addresses a cursor, erases the line and the display, and marks inverse rows")
    void addressesErasesAndInverts() {
        var screen = AnsiScreen.parse("\u001b[2;3HX\u001b[1;1Hleft\u001b[7mY\u001b[0m", 10, 3);

        assertAll(
                            () -> assertEquals("leftY", screen.lines().get(0)),
                            () -> assertEquals("  X", screen.lines().get(1)),
                            () -> assertEquals(Set.of(0), screen.invertedRows()),
                            () -> assertEquals("", AnsiScreen.parse("abc\u001b[2K", 10, 2).lines().get(0)),
                            () -> assertEquals("", AnsiScreen.parse("abc\u001b[2J", 10, 2).lines().get(0))
        );
    }

    @ParameterizedTest(name = "cell attributes of {0}")
    @MethodSource("cellAttributeCases")
    void cellAttributes(String ansi, List<String> expected) {
        var screen = AnsiScreen.parse(ansi, 4, 1);

        var row = screen.cellStyles().getFirst();

        for (int index = 0; index < expected.size(); index++) {
            var style = expected.get(index);
            int cell = index;
            assertEquals(style, row.get(cell).text(), "cell " + cell);
        }
    }

    private static Stream<Arguments> cellAttributeCases() {
        return Stream.of(
                            arguments("\u001b[1;2;7;31mA\u001b[0mB\u001b[94mC",
                                                List.of("bdrc1", "-", "c12")),
                            arguments("\u001b[1mA\u001b[0m\u001b[38;5;1mB",
                                                List.of("b", "c1")),
                            arguments("\u001b[1mA\u001b[1;mB",
                                                List.of("b", "-")),
                            arguments("\u001b[1m\u4e2dB",
                                                List.of("b", "b"))
        );
    }

    @Test
    @DisplayName("counts alternate-screen entries and exits and tracks the cursor")
    void countsAlternationAndCursor() {
        var active = AnsiScreen.parse("\u001b[?1049h\u001b[?25lRunning work", 40, 4);
        var left = AnsiScreen.parse("\u001b[?1049hRunning work\u001b[?1049l\u001b[?25h", 40, 4);

        assertAll(
                            () -> assertTrue(active.alternateScreenActive()),
                            () -> assertFalse(active.cursorVisible()),
                            () -> assertEquals(1, active.alternation().entries()),
                            () -> assertEquals(0, active.alternation().exits()),
                            () -> assertFalse(left.alternateScreenActive()),
                            () -> assertTrue(left.cursorVisible()),
                            () -> assertEquals(1, left.alternation().exits())
        );
    }

    @Test
    @DisplayName("leaving the alternate screen shows the main screen and its cursor as they were")
    void leavingTheAlternateScreenRestoresTheMainScreen() {
        var before = Generators.letterStrings(3, 8).next();
        var view = Generators.letterStrings(9, 20).next();
        var after = Generators.letterStrings(3, 8).next();
        var bold = "\u001b[1m" + before + "\u001b[0m";

        var active = AnsiScreen.parse(bold + "\u001b[?1049h\u001b[H" + view, 40, 4);
        var left = AnsiScreen.parse(bold + "\u001b[?1049h\u001b[2;5H" + view + "\u001b[?1049l" + after, 40, 4);

        assertAll(
                            () -> assertEquals(List.of(view, "", "", ""), active.lines(), "the view starts empty"),
                            () -> assertEquals(List.of(before + after, "", "", ""), left.lines()),
                            () -> assertTrue(left.cellStyles().getFirst().getFirst().bold(), "the attributes came back"));
    }

    @Test
    @DisplayName("keeps a wide glyph in one column and drops the continuation cell")
    void keepsWideGlyphs() {
        var screen = AnsiScreen.parse("\u4e2d\u6587 ok", 10, 2);

        assertEquals("\u4e2d\u6587 ok", screen.lines().get(0));
    }

    @Test
    @DisplayName("skips OSC and string introducers")
    void skipsOscAndStrings() {
        var screen = AnsiScreen.parse("\u001b]0;a title\u0007ok\u001b]9;notify\u0007!\u001bPignored\u001b\\?", 10, 2);

        assertEquals("ok!?", screen.lines().get(0));
    }

    @Test
    @DisplayName("records extended foreground colours and preserves an indexed background")
    void recordsExtendedColours() {
        var foreground = AnsiScreen.parse("\u001b[38;5;1mabc\u001b[0m", 3, 1);
        var background = AnsiScreen.parse("\u001b[48;5;1mA", 1, 1);

        assertAll(
                            () -> assertEquals(1, foreground.cellStyles().getFirst().get(0).colour()),
                            () -> assertEquals(-1, foreground.cellStyles().getFirst().get(0).background()),
                            () -> assertTrue(foreground.cellStyles().getFirst().stream()
                                                .allMatch(cell -> cell.colour() == 1)),
                            () -> assertEquals(1, background.cellStyles().getFirst().get(0).background()),
                            () -> assertEquals("g1", background.cellStyles().getFirst().get(0).text())
        );
    }

    @Test
    @DisplayName("moves a cell's background colour when the screen scrolls and clears the new row")
    void movesBackgroundOnScroll() {
        var screen = AnsiScreen.parse("A\r\n\u001b[41mB\u001b[0m\r\nC", 2, 2);

        assertAll(
                            () -> assertEquals("B", screen.lines().get(0)),
                            () -> assertEquals(1, screen.cellStyles().get(0).get(0).background()),
                            () -> assertEquals("C", screen.lines().get(1)),
                            () -> assertEquals(-1, screen.cellStyles().get(1).get(0).background())
        );
    }

    /** JLine redraws a changed frame with these commands instead of writing every line again. */
    @ParameterizedTest(name = "{0}")
    @MethodSource("shiftCases")
    @DisplayName("inserts and deletes lines and cells the way the terminal does")
    void insertsAndDeletes(String name, String ansi, List<String> expected) {
        var screen = AnsiScreen.parse(ansi, 4, 3);

        assertEquals(expected, screen.lines(), name);
    }

    private static Stream<Arguments> shiftCases() {
        var text = Generators.letterStrings(4, 4);
        var first = text.next();
        var second = text.next();
        var third = text.next();
        var typed = text.next();
        var rows = first + "\r\n" + second + "\r\n" + third;
        return Stream.of(
                            arguments("insert one line", rows + "\u001b[2;1H\u001b[L" + typed,
                                                List.of(first, typed, second)),
                            arguments("insert more lines than are left", rows + "\u001b[2;1H\u001b[9L",
                                                List.of(first, "", "")),
                            arguments("delete one line", rows + "\u001b[1;1H\u001b[M", List.of(second, third, "")),
                            arguments("delete two lines", rows + "\u001b[1;1H\u001b[2M", List.of(third, "", "")),
                            arguments("insert cells", rows + "\u001b[1;2H\u001b[2@" + typed.substring(0, 2),
                                                List.of(first.charAt(0) + typed.substring(0, 2) + first.charAt(1), second,
                                                                    third)),
                            arguments("delete cells", rows + "\u001b[2;2H\u001b[2P",
                                                List.of(first, second.substring(0, 1) + second.charAt(3), third)),
                            arguments("erase cells", rows + "\u001b[3;1H\u001b[2X",
                                                List.of(first, second, "  " + third.substring(2))));
    }

    /** A terminal never shows half a glyph: what is left of a wide one that loses a cell turns blank. */
    @ParameterizedTest(name = "{0}")
    @MethodSource("halfGlyphCases")
    @DisplayName("blanks what is left of a wide glyph that loses one of its cells")
    void blanksHalfGlyphs(String name, String ansi, List<String> expected) {
        var screen = AnsiScreen.parse(ansi, 4, 2);

        assertEquals(expected, screen.lines(), name);
    }

    private static Stream<Arguments> halfGlyphCases() {
        var pair = Generators.letterStrings(2, 2).next();
        var typed = Generators.letterStrings(1, 1).next();
        var glyphFirst = "\u4e2d" + pair;
        return Stream.of(
                            arguments("an insertion pushes its second cell out", pair + "\u4e2d\u001b[1;1H\u001b[@",
                                                List.of(" " + pair, "")),
                            arguments("an insertion falls between its cells", glyphFirst + "\u001b[1;2H\u001b[@",
                                                List.of("   " + pair.charAt(0), "")),
                            arguments("a deletion takes its second cell", glyphFirst + "\u001b[1;2H\u001b[P",
                                                List.of(" " + pair, "")),
                            arguments("an erasure takes its first cell", glyphFirst + "\u001b[1;1H\u001b[X",
                                                List.of("  " + pair, "")),
                            arguments("the line is erased from its second cell", glyphFirst + "\u001b[1;2H\u001b[K",
                                                List.of("", "")),
                            arguments("a letter is written over its first cell", glyphFirst + "\u001b[1;1H" + typed,
                                                List.of(typed + " " + pair, "")),
                            arguments("a letter is written over its second cell", glyphFirst + "\u001b[1;2H" + typed,
                                                List.of(" " + typed + pair, "")),
                            arguments("only one cell is left in the line", pair + typed + "\u4e2d",
                                                List.of(pair + typed, "\u4e2d")));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("blankCellCases")
    @DisplayName("a blank cell takes the active background")
    void blankCellsTakeTheActiveBackground(String name, String command, int row, int column) {
        var text = Generators.letterStrings(4, 4);

        var screen = AnsiScreen.parse(text.next() + "\r\n" + text.next() + "\u001b[41m" + command, 4, 2);

        assertEquals("g1", screen.cellStyles().get(row).get(column).text(), name);
    }

    private static Stream<Arguments> blankCellCases() {
        return Stream.of(
                            arguments("erased cell", "\u001b[1;2H\u001b[X", 0, 1),
                            arguments("inserted cell", "\u001b[1;2H\u001b[@", 0, 1),
                            arguments("cell behind a deleted one", "\u001b[1;2H\u001b[P", 0, 3),
                            arguments("inserted line", "\u001b[1;1H\u001b[L", 0, 0),
                            arguments("line behind a deleted one", "\u001b[1;1H\u001b[M", 1, 0),
                            arguments("erased line", "\u001b[1;2H\u001b[K", 0, 1),
                            arguments("erased display", "\u001b[1;1H\u001b[J", 1, 3));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("inverseRowCases")
    @DisplayName("the inverse rows are those that show an inverse cell now")
    void inverseRowsFollowTheScreen(String name, String command, Set<Integer> expected) {
        var selected = Generators.letterStrings(3, 3).next();

        var screen = AnsiScreen.parse("\u001b[7m" + selected + "\u001b[0m" + command, 4, 3);

        assertEquals(expected, screen.invertedRows(), name);
    }

    private static Stream<Arguments> inverseRowCases() {
        return Stream.of(
                            arguments("a line is inserted above it", "\u001b[1;1H\u001b[L", Set.of(1)),
                            arguments("the line is erased", "\u001b[1;1H\u001b[K", Set.of()),
                            arguments("the line is written again without it",
                                                "\u001b[1;1H" + Generators.letterStrings(3, 3).next(), Set.of()));
    }

    @Test
    @DisplayName("moves the cursor up, down, forward, back, and to an absolute column and row")
    void movesTheCursor() {
        var screen = AnsiScreen.parse("abcd\u001b[2D\u001b[s", 10, 2);

        assertEquals("abcd", screen.lines().get(0));
        assertEquals("ab", AnsiScreen.parse("abcd\u001b[2D\u001b[K", 10, 2).lines().get(0));
        assertEquals("x", AnsiScreen.parse("   \u001b[3Gx", 10, 2).lines().get(0).stripLeading());
        assertEquals("m", AnsiScreen.parse("\u001b[2d\u001b[2Gm", 10, 3).lines().get(1).strip());
    }
}
