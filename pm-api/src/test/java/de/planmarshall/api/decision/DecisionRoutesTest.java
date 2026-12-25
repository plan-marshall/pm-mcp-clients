/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.api.decision;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;

@DisplayName("A decision is addressed below its scope")
@EnableGeneratorController
class DecisionRoutesTest {

    @ParameterizedTest(name = "{0}")
    @CsvSource({"PLAN, /api/v1/plans/%s/decisions/%s", "EPIC, /api/v1/epics/%s/decisions/%s",
            "ENTRY, /api/v1/entries/%s/decisions/%s",
            "PROJECT_SETUP, /api/v1/projects/%s/workspace/decisions/%s"})
    @DisplayName("each scope names its own path")
    void belowItsScope(DecisionScope scope, String expected) {
        var scopeId = Generators.letterStrings(3, 12).next();
        var id = Generators.letterStrings(3, 12).next();

        assertEquals(expected.formatted(scopeId, id), DecisionRoutes.decision(scope, scopeId, id));
    }

    @Test
    @DisplayName("the machine's decision names no scope id, of which there is one; the list names no scope")
    void machineAndList() {
        var id = Generators.letterStrings(3, 12).next();

        assertAll(
                () -> assertEquals("/api/v1/machine/decisions/" + id,
                        DecisionRoutes.decision(DecisionScope.MACHINE, "machine", id)),
                () -> assertEquals("/api/v1/decisions", DecisionRoutes.LIST));
    }

    @Test
    @DisplayName("an id is encoded as one path segment")
    void encodes() {
        assertEquals("/api/v1/plans/a%2Fb/decisions/c%20d",
                DecisionRoutes.decision(DecisionScope.PLAN, "a/b", "c d"));
    }

    @ParameterizedTest(name = "\"{0}\"")
    @ValueSource(strings = {"", " ", ".", ".."})
    @DisplayName("a blank id and a dot segment are refused")
    void refusesNoId(String none) {
        var id = Generators.letterStrings(3, 12).next();

        assertAll(
                () -> assertThrows(IllegalArgumentException.class,
                        () -> DecisionRoutes.decision(DecisionScope.PLAN, none, id)),
                () -> assertThrows(IllegalArgumentException.class,
                        () -> DecisionRoutes.decision(DecisionScope.PLAN, id, none)));
    }
}
