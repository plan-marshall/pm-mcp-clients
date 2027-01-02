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

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;


import org.jspecify.annotations.Nullable;

import de.planmarshall.api.interaction.OperatorStateResource;
import de.planmarshall.api.json.JsonTree;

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
    private static final String HARNESS = "harness_id";
    private static final String MODEL = "model_id";
    private static final String EFFORT = "effort";
    private static final List<String> ASSIGNMENT = List.of(HARNESS, MODEL, EFFORT);

    private static final Set<String> EFFORTS = Set.of("low", "medium", "high");

    /** The roles whose departure was decided, each as it is assigned since. */
    private final Map<String, Map<String, Object>> decisions = new LinkedHashMap<>();
    private final Map<String, Map<String, Object>> assignments = new LinkedHashMap<>();
    /** Every role an answered overview listed: a later one may list fewer. */
    private final Map<String, Map<String, Object>> known = new LinkedHashMap<>();
    /** The roles that were answered in the run, also those put back since. */
    private final Set<String> everAnswered = new HashSet<>();

    /** Forgets every answer. */
    synchronized void reset() {
        forget();
        known.clear();
        everAnswered.clear();
    }

    /** An assignment as an option of the verb names it: {@code role=harness:model[:effort]}; a model may hold a colon. */
    private void keepTyped(String typed) {
        var named = typed.split("=", 2);
        var parts = named.length < 2 ? new String[0] : named[1].split(":", 2);
        if (parts.length < 2) {
            return;
        }
        var colon = parts[1].lastIndexOf(':');
        var effort = EFFORTS.contains(parts[1].substring(colon + 1)) ? parts[1].substring(colon + 1) : "";
        var model = effort.isEmpty() ? parts[1] : parts[1].substring(0, colon);
        assign(named[0], effort.isEmpty() ? Map.of(HARNESS, parts[0], MODEL, model)
                : Map.of(HARNESS, parts[0], MODEL, model, EFFORT, effort));
    }

    /**
     * Keeps an assignment. One that says nothing of the effort keeps the effort the role has on the same
     * model; an empty effort is an answer, the model without an effort setting.
     */
    private void assign(String role, Map<String, Object> row) {
        var assigned = new LinkedHashMap<>(row);
        var listed = known.get(role);
        if (listed != null && row.get(EFFORT) == null) {
            var before = answered(listed);
            if (Objects.equals(before.get(HARNESS), row.get(HARNESS))
                    && Objects.equals(before.get(MODEL), row.get(MODEL))) {
                assigned.put(EFFORT, Objects.requireNonNullElse(before.get(EFFORT), ""));
            }
        }
        assignments.put(role, assigned);
    }

    private void forget() {
        decisions.clear();
        assignments.clear();
    }

    private void putBack(Map<String, Object> body) {
        if (isSet(body, "reset_all") || isSet(body, "defaults")) {
            forget();
        }
        var role = JsonTree.string(body, "reset");
        if (role != null) {
            decisions.remove(role);
            assignments.remove(role);
        }
    }

    private static boolean isSet(Map<String, Object> body, String field) {
        return Boolean.parseBoolean(String.valueOf(body.get(field)));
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
     * Records the decisions and the changed roles of an answer, after the roles it puts back.
     *
     * @param facts the facts of the overview that was answered
     * @param body  the body of the step
     */
    synchronized void keep(@Nullable Map<String, Object> facts, Map<String, Object> body) {
        putBack(body);
        for (var served : rows(facts, ROLES)) {
            var role = JsonTree.string(served, ROLE);
            if (role != null) {
                known.put(role, served);
            }
        }
        for (var row : rows(body, DEPARTURES)) {
            var role = JsonTree.string(row, ROLE);
            var accepted = ACCEPT.equals(JsonTree.string(row, DECISION));
            rows(facts, ROLES).stream().filter(served -> Objects.equals(role, JsonTree.string(served, ROLE)))
                    .findFirst().ifPresent(served -> decisions.put(role, decided(served, accepted)));
        }
        for (var row : rows(body, ROLES)) {
            var role = JsonTree.string(row, ROLE);
            if (role != null) {
                assign(role, row);
            }
        }
        for (var part : String.valueOf(body.getOrDefault("set", "")).split(",")) {
            keepTyped(part.strip());
        }
        everAnswered.addAll(decisions.keySet());
        everAnswered.addAll(assignments.keySet());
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
                || everAnswered.isEmpty()) {
            return;
        }
        var served = new LinkedHashMap<String, Object>(facts);
        served.put(ROLES, answeredRoles(facts));
        representation.put(OperatorStateResource.FIELD_FACTS, served);
    }

    /**
     * @param facts the facts of the overview, or {@code null}
     * @return its roles as they were answered, and those answered before that it leaves out
     */
    synchronized List<Map<String, Object>> answeredRoles(@Nullable Map<String, Object> facts) {
        var answered = new ArrayList<Map<String, Object>>();
        for (var row : rows(facts, ROLES)) {
            answered.add(answered(row));
        }
        var listed = rows(facts, ROLES).stream().map(row -> JsonTree.string(row, ROLE)).toList();
        known.forEach((role, row) -> {
            if (!listed.contains(role) && everAnswered.contains(role)) {
                answered.add(answered(row));
            }
        });
        return answered;
    }

    private static Map<String, Object> decided(Map<String, Object> served, boolean accepted) {
        var decided = new LinkedHashMap<String, Object>();
        var taken = JsonTree.asObject(served.get(accepted ? DEPARTURE : "default"));
        take(taken == null ? served : taken, decided);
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
