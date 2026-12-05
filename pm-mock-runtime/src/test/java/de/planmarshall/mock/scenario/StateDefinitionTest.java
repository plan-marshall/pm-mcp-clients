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

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;


import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import de.cuioss.test.generator.junit.EnableGeneratorController;

@DisplayName("StateDefinition")
@EnableGeneratorController
class StateDefinitionTest {

    @Test
    @DisplayName("keeps the scenario's link order, so the last link stays the primary act")
    void shouldKeepLinkOrder() {
        var links = new LinkedHashMap<String, LinkDefinition>();
        links.put("back", LinkDefinition.of("settings.choose"));
        links.put("set", LinkDefinition.of("auto.result"));

        var state = new StateDefinition(Map.of(), links, List.of(), null);

        assertEquals(List.of("back", "set"), List.copyOf(state.links().keySet()));
    }
}
