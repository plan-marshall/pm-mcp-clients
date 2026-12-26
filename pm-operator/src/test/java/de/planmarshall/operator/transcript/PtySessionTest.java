/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.operator.transcript;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;

import de.planmarshall.operator.tui.AnsiScreen;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

@DisplayName("a session on a pseudo-terminal")
@EnableGeneratorController
class PtySessionTest {

    @ParameterizedTest
    @ValueSource(strings = {"pm \u203a ", "pm > ", "pm ! 3 \u203a ", "pm [3] \u203a ", "pm (draining) \u203a "})
    @DisplayName("the console waits where its prompt is the last line")
    void promptAtTheEndIsTheConsoleWaiting(String prompt) {
        var above = Generators.letterStrings(3, 20).next();

        assertTrue(PtySession.atConsolePrompt(AnsiScreen.parse(above + "\r\n" + prompt, 60, 5)));
    }

    @Test
    @DisplayName("a prompt with a typed line, or with an answer below it, is not the console waiting")
    void answeredPromptIsNotTheConsoleWaiting() {
        var typed = Generators.letterStrings(3, 20).next();

        assertFalse(PtySession.atConsolePrompt(AnsiScreen.parse("pm \u203a " + typed, 60, 5)), "a typed line");
        assertFalse(PtySession.atConsolePrompt(AnsiScreen.parse("pm \u203a \r\n" + typed, 60, 5)), "an answer below");
    }
}
