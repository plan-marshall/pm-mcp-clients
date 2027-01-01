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

import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import de.planmarshall.api.json.JsonTree;
import de.planmarshall.api.interaction.OperatorStateResource;

/**
 * What the operator answered at the overview of the roles ({@code roles.review}): a decision for each
 * departure the steward proposed ({@code departures[]} with {@code role} and {@code decision}) and the
 * roles given another assignment ({@code roles[]}). The overview serves the roles as they were answered.
 */
final class RoleAnswers {

    private static final String STATE = "roles.review";
    private static final String DEPARTURES = "departures";
    private static final String ROLES = "roles";
    private static final String ROLE = "role";
    private static final String DEPARTURE = "departure";
    private static final String DECISION = "decision";
    private static final String ACCEPT = "accept";
    private static final String ORIGIN = "origin";
    private static final List<String> ASSIGNMENT = List.of("harness_id", "model_id", "effort");

    /** The roles whose departure was decided, each as it is assigned since. */
    private final Map<String, Map<String, Object>> decisions = new LinkedHashMap<>();
    private final Map<String, Map<String, Object>> assignments = new LinkedHashMap<>();

    /** Forgets every answer. */
    synchronized void reset() {
        decisions.clear();
        assignments.clear();
    }

    /**
     * @param stateId  the state the step leaves
     * @param linkName the link the step takes
     * @return whether the step records the assignment of the roles
     */
    static boolean records(@Nullable String stateId, @Nullable String linkName) {
        return stateId != null && stateId.startsWith(STATE) && (ACCEPT.equals(linkName) || "set".equals(linkName));
    }

    /**
     * @param facts the facts of the overview
     * @param body  the body of the step that records it
     * @return why the body is refused, or {@code null} where every decision names a proposed departure and
     *         is {@code accept} or {@code reject}
     */
    static @Nullable String refusal(@Nullable Map<String, Object> facts, Map<String, Object> body) {
        var proposed = rows(facts, ROLES).stream().filter(row -> row.get(DEPARTURE) instanceof Map<?, ?>)
                .map(row -> JsonTree.string(row, ROLE)).toList();
        for (var row : rows(body, DEPARTURES)) {
            var decision = JsonTree.string(row, DECISION);
            if (!ACCEPT.equals(decision) && !"reject".equals(decision)) {
                return "A departure is answered with accept or reject";
            }
            if (!proposed.contains(JsonTree.string(row, ROLE))) {
                return "The steward proposed no departure for this role";
            }
        }
        return null;
    }

    /**
     * Records the decisions and the changed roles of an answer.
     *
     * @param facts the facts of the overview that was answered
     * @param body  the body of the step
     */
    synchronized void record(@Nullable Map<String, Object> facts, Map<String, Object> body) {
        for (var row : rows(body, DEPARTURES)) {
            var role = JsonTree.string(row, ROLE);
            var accepted = ACCEPT.equals(JsonTree.string(row, DECISION));
            rows(facts, ROLES).stream().filter(served -> Objects.equals(role, JsonTree.string(served, ROLE)))
                    .findFirst().ifPresent(served -> decisions.put(role, decided(served, accepted)));
        }
        for (var row : rows(body, ROLES)) {
            var role = JsonTree.string(row, ROLE);
            if (role != null) {
                assignments.put(role, row);
            }
        }
    }

    /**
     * Completes the overview with what was answered before.
     *
     * @param stateId        the state that is served
     * @param representation the representation to serve, completed in place
     */
    synchronized void represent(@Nullable String stateId, Map<Object, Object> representation) {
        var facts = JsonTree.asObject(representation.get(OperatorStateResource.FIELD_FACTS));
        if (stateId == null || !stateId.startsWith(STATE) || facts == null
                || decisions.isEmpty() && assignments.isEmpty()) {
            return;
        }
        var answered = new ArrayList<Map<String, Object>>();
        for (var row : rows(facts, ROLES)) {
            answered.add(answered(row));
        }
        var served = new LinkedHashMap<String, Object>(facts);
        served.put(ROLES, answered);
        representation.put(OperatorStateResource.FIELD_FACTS, served);
    }

    private static Map<String, Object> decided(Map<String, Object> served, boolean accepted) {
        var decided = new LinkedHashMap<String, Object>();
        take(Objects.requireNonNullElse(JsonTree.asObject(served.get(accepted ? DEPARTURE : "default")), served), decided);
        decided.put(ORIGIN, accepted ? "accepted" : "default");
        return decided;
    }

    private Map<String, Object> answered(Map<String, Object> served) {
        var row = new LinkedHashMap<String, Object>(served);
        var role = JsonTree.string(row, ROLE);
        var decision = decisions.get(role);
        if (decision != null) {
            row.remove(DEPARTURE);
            row.putAll(decision);
        }
        var assigned = assignments.get(role);
        if (assigned != null) {
            row.remove(DEPARTURE);
            row.put(ORIGIN, "changed");
            take(assigned, row);
        }
        return row;
    }

    private static void take(Map<String, Object> from, Map<String, Object> row) {
        for (var field : ASSIGNMENT) {
            row.put(field, Objects.requireNonNullElse(from.get(field), ""));
        }
    }

    private static List<Map<String, Object>> rows(@Nullable Map<String, Object> body, String field) {
        var rows = new ArrayList<Map<String, Object>>();
        if (body != null && body.get(field) instanceof List<?> items) {
            for (var item : items) {
                var row = JsonTree.asObject(item);
                if (row != null) {
                    rows.add(row);
                }
            }
        }
        return rows;
    }
}
