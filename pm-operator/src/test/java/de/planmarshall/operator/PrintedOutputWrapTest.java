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
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import de.planmarshall.operator.tui.Glyphs;
import de.planmarshall.operator.tui.TuiLayout;

import org.jline.terminal.Size;
import org.jline.terminal.impl.DumbTerminal;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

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

        out.println("The runtime is not running yet. Start it with pm-operator runtime start --now.");
        out.flush();

        var rows = rows(buffer);
        assertAll(
                            () -> rows.forEach(row -> assertTrue(TuiLayout.displayWidth(row) <= 40, row)),
                            () -> assertTrue(rows.stream().anyMatch(row -> row.contains("pm-operator runtime start --now.")),
                                                buffer.toString()));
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
        var out = AsciiOutput.of(new PrintWriter(buffer), Map.of("LANG", "C", "COLUMNS", "23"));

        out.println(line);
        out.flush();

        var rows = rows(buffer);
        assertAll(
                            () -> assertEquals(23, TuiLayout.displayWidth(line), "the line fits in UTF-8"),
                            () -> assertEquals(List.of("aaaa ... bbbb >= cccc", "-> dd"), rows));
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
    @DisplayName("without a width a line stays whole: piped and logged output is not wrapped")
    void keepsTheLineWithoutAWidth() {
        var line = String.join(" ", words(40));
        var buffer = new StringWriter();
        var out = AsciiOutput.of(new PrintWriter(buffer), Map.of("LANG", "en_US.UTF-8"));

        out.println(line);
        out.flush();

        assertEquals(line + "\n", buffer.toString());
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

    @Test
    @DisplayName("a row of two columns continues below its second column (the help of the console, a confirmation block)")
    void hangingRowContinuesBelowItsColumn() {
        var buffer = new StringWriter();
        var out = AsciiOutput.of(new PrintWriter(buffer), UTF8_40);

        AsciiOutput.printHanging(out, "  What ends      the plans of the project and the epics that still run", 17);
        out.flush();

        assertEquals(List.of("  What ends      the plans of the",
                            " ".repeat(17) + "project and the epics",
                            " ".repeat(17) + "that still run"), rows(buffer));
    }

    @Test
    @DisplayName("with LANG=C a column is padded and a hanging row is broken as they are written; a piped row stays whole")
    void hangingRowIsMeasuredAsWritten() {
        var plain = new StringWriter();
        var piped = new StringWriter();
        var plainOut = AsciiOutput.of(new PrintWriter(plain, true), Map.of("LANG", "C", "COLUMNS", "40"));
        var pipedOut = AsciiOutput.of(new PrintWriter(piped, true), Map.of("LANG", "en_US.UTF-8"));
        var value = "entfernt die Pl\u00e4ne und l\u00e4sst die \u00fcbrigen stehen";

        AsciiOutput.printHanging(plainOut, "  " + AsciiOutput.pad(plainOut, "l\u00f6schen", 15) + value, 17);
        AsciiOutput.printHanging(pipedOut, "  " + AsciiOutput.pad(pipedOut, "l\u00f6schen", 15) + value, 17);

        assertAll(
                            () -> assertEquals(List.of("  loeschen       entfernt die Plaene und",
                                                " ".repeat(17) + "laesst die uebrigen",
                                                " ".repeat(17) + "stehen"), rows(plain)),
                            () -> assertEquals("  l\u00f6schen        " + value + "\n", piped.toString()),
                            () -> assertEquals(8, AsciiOutput.cells(plainOut, "b\u00fcro \u25c7")),
                            () -> assertEquals(6, AsciiOutput.cells(pipedOut, "b\u00fcro \u25c7")),
                            () -> assertEquals("    b\u00fcro", AsciiOutput.padLeft(plainOut, "b\u00fcro", 9)));
    }

    @Test
    @DisplayName("CR2-126: a line end reaches a sanitizing writer as a line end, with and without LANG=C")
    void lineEndsSurviveTheSanitizingWriter() {
        var plain = new StringWriter();
        var utf8 = new StringWriter();
        var first = Generators.letterStrings(3, 9).next();
        var second = Generators.letterStrings(3, 9).next();

        for (var target : List.of(AsciiOutput.of(new SanitizingPrintWriter(new PrintWriter(plain)), Map.of("LANG", "C")),
                            AsciiOutput.of(new SanitizingPrintWriter(new PrintWriter(utf8)), Map.of("LANG", "en_US.UTF-8")))) {
            target.println(first);
            target.println(second);
            target.flush();
        }

        assertAll(
                            () -> assertEquals(first + "\n" + second + "\n", plain.toString()),
                            () -> assertEquals(first + "\n" + second + "\n", utf8.toString()));
    }

    @Test
    @DisplayName("a dialogue's writer wraps at the width of the terminal lent to the context, where COLUMNS names none (CR2-298)")
    void aDialogueWrapsAtTheContextsWidth(@TempDir Path home) throws Exception {
        var words = words(30);
        var buffer = new StringWriter();
        var context = new OperatorContext(Map.of("LANG", "en_US.UTF-8"), home, true);
        try (var terminal = new DumbTerminal(new ByteArrayInputStream(new byte[0]), new ByteArrayOutputStream())) {
            terminal.setSize(new Size(40, 24));
            context.useTerminal(terminal);
            var prompt = new StartPrompt(context, new PrintWriter(buffer), "en", true);

            prompt.raw(String.join(" ", words));
            prompt.out().flush();
            context.clearTerminal(terminal);
        }

        var rows = rows(buffer);
        assertAll(
                            () -> assertTrue(rows.size() > 1, buffer.toString()),
                            () -> rows.forEach(row -> assertTrue(TuiLayout.displayWidth(row) <= 40, row)),
                            () -> assertEquals(words, List.of(String.join(" ", rows).split(" "))));
    }
}
