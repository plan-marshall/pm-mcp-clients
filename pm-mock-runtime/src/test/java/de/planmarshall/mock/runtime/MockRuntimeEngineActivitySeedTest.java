/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.mock.runtime;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;


import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import de.planmarshall.mock.MockRuntime;
import de.planmarshall.mock.StandardScenarios;

/**
 * The activity seed of the mock runtime: a task whose explicit activity route is empty must not
 * receive the synthetic live event, so the web app can show the empty feed.
 */
@DisplayName("MockRuntimeEngine activity seeding")
@EnabledOnOs({OS.MAC, OS.LINUX})
@EnableGeneratorController
class MockRuntimeEngineActivitySeedTest {

    @Test
    @DisplayName("recognises an explicit empty activity route and leaves a populated one alone")
    void explicitEmptyRoute() throws Exception {
        try (var runtime = MockRuntime.start(StandardScenarios.RUNNING_WORK)) {
            var engine = runtime.engine();
            var unknownTask = "TASK-" + Generators.letterStrings(4, 8).next().toUpperCase();

            assertTrue(engine.hasEmptyActivityRoute("session-log", "TASK-002"));
            assertTrue(engine.hasEmptyActivityRoute("fix-relay", "TASK-002"));
            assertFalse(engine.hasEmptyActivityRoute("session-log", "TASK-003"));
            assertFalse(engine.hasEmptyActivityRoute("session-log", unknownTask));
        }
    }

    @Test
    @DisplayName("continues the journal at the position of its last entry, not at the count of its entries")
    void continuesTheJournalsPosition() {
        var first = Generators.integers(2, 10_000).next();
        var trimmed = Map.<String, Object>of("entries", List.of(
                Map.of("seq", first, "kind", "text"), Map.of("seq", first + 1, "kind", "turn")));

        assertAll(
                () -> assertEquals(first + 1L, MockRuntimeEngine.lastActivityPosition(trimmed)),
                () -> assertEquals(0L, MockRuntimeEngine.lastActivityPosition(Map.of("entries", List.of()))),
                () -> assertEquals(0L, MockRuntimeEngine.lastActivityPosition(Map.of("entries", List.of(Map.of())))),
                () -> assertEquals(0L, MockRuntimeEngine.lastActivityPosition(Map.of())),
                () -> assertEquals(0L, MockRuntimeEngine.lastActivityPosition(null)));
    }
}
