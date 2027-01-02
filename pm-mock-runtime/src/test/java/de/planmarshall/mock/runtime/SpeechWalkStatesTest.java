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

import java.util.Set;
import java.util.TreeSet;
import java.util.function.Predicate;
import java.util.stream.Collectors;


import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import de.planmarshall.api.json.JsonTree;
import de.planmarshall.mock.StandardScenarios;
import de.planmarshall.mock.scenario.ScenarioLoader;
import de.planmarshall.mock.scenario.StateDefinition;

/**
 * Holds the walk of the speech role as the registry classifies it against the scenarios: the states a
 * scenario serves under {@code roles.speech} are the states of the walk, and no others.
 * {@code SetupStatesCatalogueTest} picks the waits that owe the operator {@code step_out} by that id,
 * so a state only one of the two knows would escape it. The states of the walk that are no wait, its
 * jobs, ask the operator nothing.
 */
@DisplayName("The states of the speech walk")
class SpeechWalkStatesTest {

    @ParameterizedTest(name = "in {0}")
    @ValueSource(strings = {StandardScenarios.ONBOARDING, StandardScenarios.FULLY_ONBOARDED})
    @DisplayName("are the states the scenario serves under roles.speech, its waits among them")
    void shouldBeTheStatesOfTheSpeechRole(String name) {
        var states = ScenarioLoader.load(name).states();

        var walk = keysOf(states.keySet(), SpeechRegistry::isWalkState);
        var served = keysOf(states.keySet(), key -> key.startsWith("roles.speech"));
        var waits = keysOf(walk, key -> isWait(states.get(key)));

        assertAll(
                () -> assertEquals(walk, served),
                () -> assertEquals(Set.of(SpeechRegistry.STATE_CHOOSE, SpeechRegistry.STATE_CONSENT), waits,
                        "the waits of the walk"));
    }

    private static Set<String> keysOf(Set<String> keys, Predicate<String> chosen) {
        return keys.stream().filter(chosen).collect(Collectors.toCollection(TreeSet::new));
    }

    private static boolean isWait(StateDefinition definition) {
        var representation = JsonTree.asObject(definition.representation());
        var state = representation == null ? null : JsonTree.object(representation, "state");
        return state != null && "operator_wait".equals(JsonTree.string(state, "kind"));
    }
}
