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
import org.jline.terminal.impl.DumbTerminal;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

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
    void keepsTheBackslash() throws IOException {
        var path = "C:\\temp\\" + word;
        var reader = LineReaders.on(typing("fix " + path + "\n"));

        var line = reader.readLine();

        assertEquals("fix " + path, line);
    }

    @Test
    @DisplayName("!! is no reference to the line before")
    void keepsTheExclamationMarks() throws IOException {
        var reader = LineReaders.on(typing(first + "\n" + word + " !!\n"));

        var before = reader.readLine();
        var line = reader.readLine();

        assertAll(
                            () -> assertEquals(first, before),
                            () -> assertEquals(word + " !!", line));
    }

    @Test
    @DisplayName("the builder for the console carries the same rule")
    void theBuilderCarriesTheRule() throws IOException {
        var reader = LineReaders.builder(typing("")).build();

        assertTrue(reader.isSet(LineReader.Option.DISABLE_EVENT_EXPANSION));
    }
}
