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

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;


import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import de.cuioss.test.generator.Generators;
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

    @Test
    @DisplayName("keeps the declared order of many links, so a randomized map never passes this guard")
    void shouldKeepManyDeclaredLinksInOrder() {
        // Two keys are too few: under a randomized map a two-key order survives about half the runs,
        // so the guard would miss the regression it exists for. Many generated keys make the order
        // discriminating in every run.
        var links = new LinkedHashMap<String, LinkDefinition>();
        var declared = new ArrayList<String>();
        for (var index = 0; index < 32; index++) {
            var key = "link-" + index + "-" + Generators.letterStrings(6, 10).next();
            links.put(key, LinkDefinition.of("state-" + index));
            declared.add(key);
        }

        var state = new StateDefinition(Map.of(), links, List.of(), null);

        assertEquals(declared, List.copyOf(state.links().keySet()));
    }
}
