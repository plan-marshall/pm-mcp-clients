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

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

import de.planmarshall.api.http.HttpResponse;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("What a full-screen level says when its read did not answer")
@EnableGeneratorController
class LoadRefusalTest {

    private final String level = Generators.letterStrings(4, 10).next();

    @Test
    @DisplayName("a runtime that does not answer is said to be gone, with the command that starts it (CR2-042)")
    void unreachableSaysTheRuntimeDoesNotAnswer() {
        var refusal = LoadRefusal.unreachable("en", level);

        assertAll(
                            () -> assertEquals("The runtime does not answer", refusal.title()),
                            () -> assertEquals("It is not running, or it is starting or stopping.", refusal.cause()),
                            () -> assertEquals("pm-operator runtime start starts it.", refusal.fix()),
                            () -> assertEquals("\u2717 The runtime does not answer. It is not running, or it is starting or stopping.",
                                                refusal.line())
        );
    }

    @Test
    @DisplayName("the German text says the same (CR2-042)")
    void unreachableInGerman() {
        var refusal = LoadRefusal.unreachable("de", level);

        assertAll(
                            () -> assertEquals("Die Runtime antwortet nicht", refusal.title()),
                            () -> assertEquals("Sie läuft nicht, oder sie startet oder stoppt gerade.", refusal.cause()),
                            () -> assertEquals("pm-operator runtime start startet sie.", refusal.fix())
        );
    }

    @Test
    @DisplayName("a code this client does not know is shown with its status, and no details are promised (CR2-272)")
    void unknownCodeIsShown() {
        var code = "x_" + Generators.letterStrings(5, 15).next().toLowerCase(Locale.ROOT);
        var response = new HttpResponse(409, "application/json",
                            ("{\"error\":\"" + code + "\"}").getBytes(StandardCharsets.UTF_8));

        var refusal = LoadRefusal.of("en", response, level);

        assertAll(
                            () -> assertEquals("The runtime refused the request", refusal.title()),
                            () -> assertEquals("Its code is " + code + " (status 409); this client does not know it.",
                                                refusal.cause()),
                            () -> assertFalse(refusal.fix().contains("details"), refusal.fix())
        );
    }
}
