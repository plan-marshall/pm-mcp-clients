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
import java.io.PrintWriter;
import java.io.StringWriter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import de.planmarshall.operator.tui.Glyphs;
import de.planmarshall.operator.tui.TuiLayout;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("the one writer of printed lines breaks a line between its words (CR2-298, CR2-264)")
@EnableGeneratorController
class PrintedOutputWrapTest {

    private static final Map<String, String> UTF8_40 = Map.of("LANG", "en_US.UTF-8", "COLUMNS", "40");

    private static List<String> words(int count) {
        var words = new ArrayList<String>();
        for (int index = 0; index < count; index++) {
            words.add(Generators.letterStrings(3, 9).next());
        }
        return words;
    }

    private static List<String> rows(StringWriter buffer) {
        return buffer.toString().lines().toList();
    }

    @Test
    @DisplayName("a line wider than the terminal is broken at blanks, and no word is lost or torn")
    void breaksBetweenWords() {
        var words = words(30);
        var buffer = new StringWriter();
        var out = AsciiOutput.of(new PrintWriter(buffer), UTF8_40);

        out.println(String.join(" ", words));
        out.flush();

        var rows = rows(buffer);
        assertAll(
                            () -> assertTrue(rows.size() > 1, buffer.toString()),
                            () -> rows.forEach(row -> assertTrue(TuiLayout.displayWidth(row) <= 40, row)),
                            () -> assertEquals(words, List.of(String.join(" ", rows).split(" "))));
    }

    @Test
    @DisplayName("every further row stands behind the indentation of its line")
    void keepsTheIndentation() {
        var buffer = new StringWriter();
        var out = AsciiOutput.of(new PrintWriter(buffer), UTF8_40);

        out.println("    " + String.join(" ", words(20)));
        out.flush();

        var rows = rows(buffer);
        assertAll(
                            () -> assertTrue(rows.size() > 1, buffer.toString()),
                            () -> rows.forEach(row -> assertTrue(row.startsWith("    ") && row.charAt(4) != ' ', row)));
    }

    @Test
    @DisplayName("a line that starts with a mark continues below its text")
    void continuesBelowTheTextOfAMark() {
        var buffer = new StringWriter();
        var out = AsciiOutput.of(new PrintWriter(buffer), UTF8_40);

        out.println(Glyphs.ARROW_RIGHT + " " + String.join(" ", words(20)));
        out.flush();

        var rows = rows(buffer);
        assertAll(
                            () -> assertTrue(rows.size() > 1, buffer.toString()),
                            () -> rows.subList(1, rows.size())
                                                .forEach(row -> assertTrue(row.startsWith("  ") && row.charAt(2) != ' ', row)));
    }

    @Test
    @DisplayName("a command stays whole on one row")
    void keepsACommandWhole() {
        var buffer = new StringWriter();
        var out = AsciiOutput.of(new PrintWriter(buffer), UTF8_40);

        out.println("The runtime is not running. Start it with pm-operator runtime start --now.");
        out.flush();

        var rows = rows(buffer);
        assertAll(
                            () -> rows.forEach(row -> assertTrue(TuiLayout.displayWidth(row) <= 40, row)),
                            () -> assertTrue(rows.contains("pm-operator runtime start --now."), buffer.toString()));
    }

    @Test
    @DisplayName("a line that fits keeps its columns, and a short line is not touched")
    void keepsALineThatFits() {
        var buffer = new StringWriter();
        var out = AsciiOutput.of(new PrintWriter(buffer), UTF8_40);

        out.println("name      state     since");
        out.flush();

        assertEquals("name      state     since\n", buffer.toString());
    }

    @Test
    @DisplayName("an ASCII terminal measures the line after the conversion, so the longer signs fit")
    void measuresAfterTheAsciiConversion() {
        var line = "aaaa " + Glyphs.ELLIPSIS + " bbbb " + Glyphs.GE + " cccc " + Glyphs.ARROW_RIGHT + " dd";
        var buffer = new StringWriter();
        var out = AsciiOutput.of(new PrintWriter(buffer), Map.of("LANG", "C", "COLUMNS", "20"));

        out.println(line);
        out.flush();

        var rows = rows(buffer);
        assertAll(
                            () -> assertEquals(20, TuiLayout.displayWidth(line), "the line fits in UTF-8"),
                            () -> assertEquals(List.of("aaaa ... bbbb >=", "cccc -> dd"), rows));
    }

    @Test
    @DisplayName("the colour of a glyph takes no cell")
    void escapesTakeNoCell() {
        var painted = "\u001b[32m" + Glyphs.CHECK + "\u001b[0m " + "a".repeat(38);
        var buffer = new StringWriter();
        var out = AsciiOutput.of(new PrintWriter(buffer), UTF8_40);

        out.println(painted);
        out.flush();

        assertEquals(painted + "\n", buffer.toString());
    }

    @Test
    @DisplayName("a prompt without a line end reaches the terminal when it is flushed")
    void passesAPromptOn() {
        var buffer = new StringWriter();
        var out = AsciiOutput.of(new PrintWriter(buffer), UTF8_40);

        out.print("Accept? [Enter]   r) reject   ?  " + Glyphs.CHEVRON + " ");
        out.flush();

        assertEquals("Accept? [Enter]   r) reject   ?  " + Glyphs.CHEVRON + " ", buffer.toString());
    }

    @Test
    @DisplayName("without a width the lines are wrapped to 80 columns")
    void defaultsToEighty() {
        var buffer = new StringWriter();
        var out = AsciiOutput.of(new PrintWriter(buffer), Map.of("LANG", "en_US.UTF-8"));

        out.println(String.join(" ", words(40)));
        out.flush();

        var rows = rows(buffer);
        assertAll(
                            () -> assertTrue(rows.size() > 1, buffer.toString()),
                            () -> rows.forEach(row -> assertTrue(TuiLayout.displayWidth(row) <= 80, row)));
    }

    @Test
    @DisplayName("a machine-readable document and a verbatim block are never wrapped")
    void leavesMachineReadableAlone() {
        var document = "{\"items\":[" + "\"aaaa bbbb\",".repeat(20) + "\"z\"]}";
        var json = new StringWriter();
        var verbatim = new StringWriter();
        var wrapped = AsciiOutput.of(new PrintWriter(verbatim), UTF8_40);

        var out = AsciiOutput.of(new PrintWriter(json), UTF8_40, true);
        out.println(document);
        out.flush();
        var raw = AsciiOutput.verbatim(wrapped);
        raw.println(document);
        raw.flush();

        assertAll(
                            () -> assertEquals(document + "\n", json.toString()),
                            () -> assertEquals(document + "\n", verbatim.toString()));
    }
}
