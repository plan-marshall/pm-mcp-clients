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
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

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
        answers.keep(facts, Map.of("departures", List.of(Map.of("role", "qgate", "decision", "accept"),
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

    private static Object servedAfter(RoleAnswers answers, Map<String, Object> facts) {
        var representation = new LinkedHashMap<Object, Object>(Map.of("facts", facts));
        answers.represent(STATE, representation);
        return ((Map<?, ?>) representation.get("facts")).get("roles");
    }

    private static Map<String, Object> changed(String role, String model) {
        var change = new LinkedHashMap<String, Object>(assignment(model));
        change.put("role", role);
        return change;
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource({"reset, outline, true", "reset_all, true, false", "defaults, true, false", "reset_all, false, true"})
    @DisplayName("a role that is put back loses its stored assignment, and no other one does")
    void putsRolesBack(String field, String value, boolean otherStays) {
        var own = model() + "-own";
        var given = model() + "-given";
        Map<String, Object> facts = Map.of("roles", List.of(row("outline", "default", own), row("qgate", "default", own)));
        var answers = new RoleAnswers();
        answers.keep(facts, Map.of("roles", List.of(changed("outline", given), changed("qgate", given))));

        answers.keep(facts, Map.of(field, value));

        var served = servedAfter(answers, facts);
        assertAll(
                () -> assertEquals("false".equals(value) ? row("outline", "changed", given) : row("outline", "default", own),
                        withoutDefault(served, 0)),
                () -> assertEquals(otherStays ? row("qgate", "changed", given) : row("qgate", "default", own),
                        withoutDefault(served, 1)));
    }

    @Test
    @DisplayName("a role that was answered is listed by a later overview that leaves it out")
    void listsAnAnsweredRoleLater() {
        var own = model() + "-own";
        var given = model() + "-given";
        var answers = new RoleAnswers();
        answers.keep(Map.of("roles", List.of(row("outline", "default", own), row("screener", "default", own),
                row("qgate", "default", own))), Map.of("roles", List.of(changed("screener", given))));

        var served = servedAfter(answers, Map.of("roles", List.of(row("outline", "default", own))));

        assertEquals(List.of(row("outline", "default", own), row("screener", "changed", given)), served);
    }

    @Test
    @DisplayName("an assignment typed as an option is kept, with a colon in the name of its model")
    void keepsATypedAssignment() {
        var given = model() + ":32b";
        Map<String, Object> facts = Map.of("roles", List.of(row("outline", "default", model()), row("qgate", "default", model())));
        var answers = new RoleAnswers();

        answers.keep(facts, Map.of("set", "outline=claude:" + given + ":high, qgate=claude:" + given));

        var plain = new LinkedHashMap<>(row("qgate", "changed", given));
        plain.put("effort", "");
        assertEquals(List.of(row("outline", "changed", given), plain), servedAfter(answers, facts));
    }

    @Test
    @DisplayName("a role a later overview leaves out stays listed once it is put back")
    void listsARolePutBack() {
        var own = model() + "-own";
        var answers = new RoleAnswers();
        answers.keep(Map.of("roles", List.of(row("screener", "default", own))), Map.of("roles", List.of(changed("screener", model()))));

        answers.keep(Map.of("roles", List.of()), Map.of("reset", "screener"));

        assertEquals(List.of(row("screener", "default", own)), servedAfter(answers, Map.of("roles", List.of())));
    }
}
