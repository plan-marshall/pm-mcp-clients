/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.operator.dialogue;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import org.jline.reader.LineReader;
import org.jline.reader.Reference;
import org.jline.terminal.impl.DumbTerminal;

import de.planmarshall.operator.tui.VirtualScreenTerminal;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** The line reader of every dialogue takes a typed line as it was typed (PLAN-UI3-15, deliverable 8). */
@EnableGeneratorController
@DisplayName("the one factory of line readers")
class LineReadersTest {

    private final String word = Generators.letterStrings(4, 8).next();
    private final String first = Generators.letterStrings(4, 8).next();

    private static DumbTerminal typing(String typed) throws IOException {
        return new DumbTerminal(new ByteArrayInputStream(typed.getBytes(StandardCharsets.UTF_8)),
                            new ByteArrayOutputStream());
    }

    @Test
    @DisplayName("a backslash stays in the line")
    void keepsTheBackslash() throws Exception {
        var path = "C:\\temp\\" + word;
        var reader = LineReaders.on(typing("fix " + path + "\n"));

        var line = reader.readLine();

        assertEquals("fix " + path, line);
    }

    @Test
    @DisplayName("!! is no reference to the line before")
    void keepsTheExclamationMarks() throws Exception {
        var reader = LineReaders.on(typing(first + "\n" + word + " !!\n"));

        var before = reader.readLine();
        var line = reader.readLine();

        assertAll(
                            () -> assertEquals(first, before),
                            () -> assertEquals(word + " !!", line));
    }

    @Test
    @DisplayName("the reader with the console's settings carries the same rule beside them")
    void theSettingsKeepTheRule() throws Exception {
        var reader = LineReaders.on(typing(""), settings -> settings.setVariable(LineReader.BELL_STYLE, word));

        assertAll(
                            () -> assertTrue(reader.isSet(LineReader.Option.DISABLE_EVENT_EXPANSION)),
                            () -> assertEquals(word, reader.getVariable(LineReader.BELL_STYLE)));
    }

    @Test
    @DisplayName("the sequence the terminal sends for its mouse key stays bound")
    void theSentMouseKeyStaysBound() throws Exception {
        try (var virtual = VirtualScreenTerminal.create(80, 24)) {
            var reader = LineReaders.on(virtual.terminal());

            var bound = reader.getKeyMaps().get(LineReader.MAIN).getBound("\u001b[M");

            assertEquals(new Reference(LineReader.MOUSE), bound);
        }
    }

    @ParameterizedTest(name = "[{0}]")
    @ValueSource(strings = {"C:\\temp\\E%s", "C:\\temp\\%s", "%s\\E", "\\E[M%s"})
    @DisplayName("a backslash stays in the line on a terminal that names a mouse key, also before E")
    void keepsTheBackslashBeforeTheMouseKey(String pattern) throws Exception {
        var path = pattern.formatted(word);
        try (var virtual = VirtualScreenTerminal.create(80, 24)) {
            virtual.type("fix " + path + "\n" + first + "\n");
            virtual.endOfInput();
            var reader = LineReaders.on(virtual.terminal());

            var line = reader.readLine();
            var next = reader.readLine();

            assertAll(
                                () -> assertEquals("fix " + path, line),
                                () -> assertEquals(first, next));
        }
    }
}
