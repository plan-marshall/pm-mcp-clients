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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.BufferedReader;
import java.io.PrintWriter;
import java.io.StringReader;
import java.io.StringWriter;
import java.util.List;
import java.util.Map;

import de.planmarshall.api.resource.ApiErrorCode;
import de.planmarshall.operator.dialogue.ChoicePrompt;
import de.planmarshall.operator.tui.Glyphs;
import de.planmarshall.operator.tui.Style;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("the console and dialogue output under a non-UTF-8 locale")
class AsciiOutputTest {

    private static boolean hasHighByte(String text) {
        return text.codePoints().anyMatch(codePoint -> codePoint > 0x7F);
    }

    @Test
    @DisplayName("renders every glyph through the ASCII table, the escape sequences included as they are")
    void rendersTheAsciiTable() {
        var buffer = new StringWriter();
        var out = AsciiOutput.of(new PrintWriter(buffer, true), Map.of("LANG", "C"));

        out.println(Glyphs.CHECK + " done" + Glyphs.SEP + "runtime " + Glyphs.CHEVRON);
        out.flush();

        assertAll(
                            () -> assertEquals("+ done - runtime >\n", buffer.toString()),
                            () -> assertFalse(hasHighByte(buffer.toString()), buffer.toString()),
                            () -> assertTrue(buffer.toString().contains(" - "), buffer.toString())
        );
    }

    @Test
    @DisplayName("keeps a UTF-8 terminal's writer untouched")
    void keepsUtf8() {
        var buffer = new StringWriter();
        var writer = new PrintWriter(buffer, true);

        var out = AsciiOutput.of(writer, Map.of("LANG", "en_US.UTF-8"));

        assertSame(writer, out);
    }

    @Test
    @DisplayName("leaves the SGR sequences of a role untouched and converts the text inside them")
    void keepsEscapes() {
        var buffer = new StringWriter();
        var out = AsciiOutput.of(new PrintWriter(buffer, true), Map.of("LANG", "C"));

        out.print("\u001b[32m" + Glyphs.CHECK + "\u001b[0m");
        out.flush();

        assertEquals("\u001b[32m+\u001b[0m", buffer.toString());
    }

    @Test
    @DisplayName("a dialogue's prompt and its choices reach the screen in ASCII under LANG=C")
    void dialogueIsAscii() {
        var buffer = new StringWriter();
        var out = AsciiOutput.of(new PrintWriter(buffer, true), Map.of("LANG", "C"));
        var prompt = new ChoicePrompt(
                            new BufferedReader(new StringReader("1\n")), out, "en", "state")
                            .title("Choose " + Glyphs.CHECK)
                            .addChoice("1", "keep " + Glyphs.SEP + "done")
                            .addChoice("2", "leave");

        var choice = prompt.ask();

        assertAll(
                            () -> assertEquals("1", choice.key()),
                            () -> assertFalse(hasHighByte(buffer.toString()), buffer.toString()),
                            () -> assertTrue(buffer.toString().contains("+"), buffer.toString())
        );
    }

    @Test
    @DisplayName("the prompt's question carries the place weight when the terminal allows it")
    void promptQuestionIsBold() {
        var buffer = new StringWriter();
        var prompt = new ChoicePrompt(new BufferedReader(new StringReader("1\n")), new PrintWriter(buffer, true),
                            "en", "state")
                            .style(Style.enabled())
                            .title("Choose one")
                            .addChoice("1", "keep")
                            .addChoice("2", "leave");

        prompt.ask();

        assertTrue(buffer.toString().contains("\u001b[1mChoose one\u001b[0m"), buffer.toString());
    }

    @Test
    @DisplayName("a refusal paints its title in the danger role and writes no high byte under LANG=C")
    void refusalIsDangerAndAscii() {
        var utf8 = new StringWriter();
        RefusalRenderer.render(new PrintWriter(utf8, true), "en", ApiErrorCode.CONFLICT, null, Map.of(),
                            Style.enabled());
        var ascii = new StringWriter();
        RefusalRenderer.render(AsciiOutput.of(new PrintWriter(ascii, true), Map.of("LANG", "C")), "en",
                            ApiErrorCode.CONFLICT, null, Map.of(), Style.enabled());

        assertAll(
                            () -> assertTrue(utf8.toString().contains("\u001b[31m" + Glyphs.CROSS),
                                                utf8.toString()),
                            () -> assertFalse(hasHighByte(ascii.toString()), ascii.toString()),
                            () -> assertTrue(ascii.toString().contains("x "), ascii.toString())
        );
    }

    @Test
    @DisplayName("a single-character write is converted as well")
    void singleCharacterWriteIsConverted() {
        var buffer = new StringWriter();
        var out = AsciiOutput.of(new PrintWriter(buffer, true), Map.of("LANG", "C"));

        out.write(Glyphs.CHECK.charAt(0));
        out.print(Glyphs.CROSS.charAt(0));
        out.flush();

        assertEquals("+x", buffer.toString());
    }

    @Test
    @DisplayName("a machine-readable run keeps its writer: a JSON document is never glyph-substituted")
    void machineReadableKeepsTheWriter() {
        var buffer = new StringWriter();
        var writer = new PrintWriter(buffer, true);

        assertAll(
                            () -> assertSame(writer, AsciiOutput.of(writer, Map.of("LANG", "C"), true)),
                            () -> assertNotSame(writer, AsciiOutput.of(writer, Map.of("LANG", "C"), false))
        );
    }

    @Test
    @DisplayName("draws a QR code in ASCII under LANG=C and in the half blocks otherwise")
    void qrCodeIsAscii() {
        var ascii = QrCodeRenderer.render("https://example.test/pair", List.of("code"), true);
        var utf8 = QrCodeRenderer.render("https://example.test/pair", List.of("code"));

        assertAll(
                            () -> assertFalse(hasHighByte(ascii), ascii),
                            () -> assertTrue(ascii.contains("##"), ascii),
                            () -> assertTrue(hasHighByte(utf8), "the UTF-8 code keeps its half blocks"),
                            () -> assertEquals(utf8, QrCodeRenderer.render("https://example.test/pair", List.of("code"),
                                                false))
        );
    }
}
