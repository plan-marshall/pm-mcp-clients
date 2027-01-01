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

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;

/** The roles as the overview serves them after one answer decided and changed them. */
@DisplayName("The answers at the overview of the roles")
@EnableGeneratorController
class RoleAnswersTest {

    private static final String STATE = "roles.review";

    private static String model() {
        return "model-" + Generators.letterStrings(4, 8).next();
    }

    private static Map<String, Object> assignment(String model) {
        return Map.of("harness_id", "claude", "model_id", model, "effort", "high");
    }

    private static Map<String, Object> proposed(String role, String current, String departure) {
        var row = new LinkedHashMap<String, Object>(assignment(departure));
        row.putAll(Map.of("role", role, "origin", "steward", "default", assignment(current), "departure", assignment(departure)));
        return row;
    }

    @Test
    @DisplayName("one answer accepts a departure, rejects another and changes a role")
    void decidesInOneAnswer() {
        var kept = model() + "-kept";
        var wanted = model() + "-wanted";
        var changed = model() + "-changed";
        Map<String, Object> facts = Map.of("roles", List.of(proposed("qgate", model(), wanted),
                proposed("refine", kept, model()), Map.of("role", "screener", "origin", "unmet")));
        var answers = new RoleAnswers();

        var change = new LinkedHashMap<String, Object>(assignment(changed));
        change.put("role", "screener");
        answers.record(facts, Map.of("departures", List.of(Map.of("role", "qgate", "decision", "accept"),
                Map.of("role", "refine", "decision", "reject")), "roles", List.of(change)));
        var representation = new LinkedHashMap<Object, Object>(Map.of("facts", facts));
        answers.represent(STATE, representation);

        var served = ((Map<?, ?>) representation.get("facts")).get("roles");
        assertAll(
                () -> assertEquals(row("qgate", "accepted", wanted), withoutDefault(served, 0)),
                () -> assertEquals(row("refine", "default", kept), withoutDefault(served, 1)),
                () -> assertEquals(row("screener", "changed", changed), withoutDefault(served, 2)));
    }

    private static Map<String, Object> row(String role, String origin, String model) {
        var row = new LinkedHashMap<String, Object>(assignment(model));
        row.put("role", role);
        row.put("origin", origin);
        return row;
    }

    private static Map<Object, Object> withoutDefault(Object roles, int index) {
        var row = new LinkedHashMap<Object, Object>((Map<?, ?>) ((List<?>) roles).get(index));
        row.remove("default");
        return row;
    }
}
