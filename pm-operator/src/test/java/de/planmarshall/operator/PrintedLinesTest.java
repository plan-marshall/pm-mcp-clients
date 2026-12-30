/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.operator;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("a printed line is broken between its words")
@EnableGeneratorController
class PrintedLinesTest {

    @Test
    @DisplayName("a line that fits is one row, whatever its columns")
    void fits() {
        var line = "  " + Generators.letterStrings(5, 20).next() + "     " + Generators.letterStrings(5, 20).next();

        assertEquals(List.of(line), PrintedLines.wrap(line, 80));
    }

    @Test
    @DisplayName("a width below one means that none is known, and the line stays whole")
    void noWidth() {
        var word = Generators.letterStrings(8, 8).next();
        var line = (word + " ").repeat(12).strip();

        assertAll(
                            () -> assertEquals(List.of(line), PrintedLines.wrap(line, 0)),
                            () -> assertEquals(2, PrintedLines.wrap(line, 80).size()));
    }

    @Test
    @DisplayName("a word wider than the terminal stays whole on a row of its own")
    void keepsALongWord() {
        var address = "https://" + Generators.letterStrings(60, 60).next();

        var rows = PrintedLines.wrap("Open " + address + " now", 30);

        assertEquals(List.of("Open", address, "now"), rows);
    }

    @Test
    @DisplayName("the blanks between two columns stay where a row holds both")
    void keepsColumns() {
        var rows = PrintedLines.wrap("name     state     " + "a".repeat(30), 30);

        assertEquals(List.of("name     state", "a".repeat(30)), rows);
    }

    @Test
    @DisplayName("a command between backticks stays whole")
    void keepsAQuotedCommand() {
        var rows = PrintedLines.wrap("To see what waits run `needs --all --page 2` in the console.", 34);

        assertEquals(List.of("To see what waits run", "`needs --all --page 2` in the", "console."), rows);
    }

    @Test
    @DisplayName("a command wider than a row is broken between its words")
    void breaksACommandNoRowCanHold() {
        var rows = PrintedLines.wrap("pm-operator plan resolve fix-relay --act end_plan --reason replaced", 30);

        assertAll(
                            () -> assertEquals(List.of("pm-operator plan resolve", "fix-relay --act end_plan",
                                                "--reason replaced"), rows),
                            () -> rows.forEach(row -> assertTrue(PrintedLines.cells(row) <= 30, row)));
    }

    @Test
    @DisplayName("a deep indentation gives way where it would leave too little room for the text")
    void indentationGivesWay() {
        var rows = PrintedLines.wrap(" ".repeat(20) + "one two three four five six seven", 30);

        assertAll(
                            () -> assertEquals(" ".repeat(20) + "one two", rows.getFirst()),
                            () -> assertTrue(rows.get(1).startsWith("three"), rows.toString()));
    }

    @Test
    @DisplayName("an indentation behind the paint a line begins with is read: the further rows stand below it (CRB-2)")
    void indentationBehindTheLeadingPaint() {
        var words = (Generators.letterStrings(6, 6).next() + " ").repeat(8).strip();

        var rows = PrintedLines.wrap("\u001b[1m  " + words + "\u001b[0m", 30);

        assertAll(
                            () -> assertTrue(rows.size() > 1, rows.toString()),
                            () -> assertTrue(rows.getFirst().startsWith("\u001b[1m  "), rows.toString()),
                            () -> rows.stream().skip(1).forEach(row -> assertTrue(row.startsWith("  ")
                                                && !row.startsWith("   "), rows.toString())));
    }

    @Test
    @DisplayName("a link and a colour take no cell")
    void escapesTakeNoCell() {
        var link = "\u001b]8;;https://example.org/pull/214\u001b\\#214\u001b]8;;\u001b\\";

        assertAll(
                            () -> assertEquals(4, PrintedLines.cells(link)),
                            () -> assertEquals(6, PrintedLines.cells("\u001b[1mheader\u001b[0m")),
                            () -> assertEquals(2, PrintedLines.cells("\u4e2d")));
    }
}
