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
    void insertsAndDeletes(String name, String command, List<String> expected) {
        var screen = AnsiScreen.parse("abcd\r\nefgh\r\nijkl" + command, 4, 3);

        assertEquals(expected, screen.lines(), name);
    }

    private static Stream<Arguments> shiftCases() {
        return Stream.of(
                            arguments("insert one line", "\u001b[2;1H\u001b[Lnew", List.of("abcd", "new", "efgh")),
                            arguments("insert more lines than are left", "\u001b[2;1H\u001b[9L", List.of("abcd", "", "")),
                            arguments("delete one line", "\u001b[1;1H\u001b[M", List.of("efgh", "ijkl", "")),
                            arguments("delete two lines", "\u001b[1;1H\u001b[2M", List.of("ijkl", "", "")),
                            arguments("insert cells", "\u001b[1;2H\u001b[2@xy", List.of("axyb", "efgh", "ijkl")),
                            arguments("delete cells", "\u001b[2;2H\u001b[2P", List.of("abcd", "eh", "ijkl")),
                            arguments("erase cells", "\u001b[3;1H\u001b[2X", List.of("abcd", "efgh", "  kl")));
    }

    @Test
    @DisplayName("moves the inverse row with an inserted line")
    void insertedLineMovesTheInverseRow() {
        var screen = AnsiScreen.parse("\u001b[7msel\u001b[0m\u001b[1;1H\u001b[L", 4, 3);

        assertEquals(Set.of(1), screen.invertedRows());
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
