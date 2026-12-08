/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.mock.scenario;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;


import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * The null contract of a scenario's optional members: an absent description stays absent, while the
 * pairing code and the two maps keep the defaults the compact constructor documents.
 */
@DisplayName("ScenarioNullContractTest")
class ScenarioNullContractTest {

    @Test
    @DisplayName("should keep an absent description null and default the rest")
    void shouldKeepAbsentDescriptionNull() {
        var scenario = new Scenario(1, "scenario", null, "start", null, null, null);
        assertAll(
                () -> assertNull(scenario.description(), "an absent description stays absent"),
                () -> assertEquals(Scenario.DEFAULT_PAIRING_CODE, scenario.pairingCode()),
                () -> assertEquals(Map.of(), scenario.routes()),
                () -> assertEquals(Map.of(), scenario.states()));
    }

    @Test
    @DisplayName("should keep a given description")
    void shouldKeepGivenDescription() {
        var scenario = new Scenario(1, "scenario", "what it shows", "start", "CODE", Map.of(), Map.of());
        assertAll(
                () -> assertEquals("what it shows", scenario.description()),
                () -> assertTrue(scenario.routes().isEmpty()));
    }
}
