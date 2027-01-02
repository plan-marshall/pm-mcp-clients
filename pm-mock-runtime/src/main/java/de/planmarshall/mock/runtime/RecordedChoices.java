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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;


import org.jspecify.annotations.Nullable;

import de.planmarshall.api.json.JsonTree;

/**
 * The models and the role assignments a later run of the machine's setup recorded, and what the
 * next later run proposes from them. Until a run recorded something, the scenario's own rows are
 * the proposal.
 * <p>
 * Both clients answer in their own form: the web app sends rows ({@code models}, {@code roles},
 * {@code departures}), the terminal the words of its options ({@code allow} as
 * {@code harness:model}, {@code set} as {@code role=harness:model[:effort]}, {@code reset},
 * {@code reset_all}, {@code defaults}), several of them divided by commas.
 */
final class RecordedChoices {

    private static final String FACT_MODELS = "models";
    private static final String FACT_ROLES = "roles";
    private static final String FACT_ALLOW = "allow";
    private static final String FACT_HARNESSES = "harnesses";
    private static final String MEMBER_HARNESS = "harness_id";
    private static final String MEMBER_MODEL = "model_id";
    private static final String MEMBER_SOURCE = "source";
    private static final String MEMBER_ROLE = "role";
    private static final String MEMBER_EFFORT = "effort";
    private static final String MEMBER_DEFAULT = "default";

    /**
     * One allowed model.
     *
     * @param harness the harness that runs it
     * @param id      the model's id
     * @param source  where the row came from, {@code probe} or {@code operator}
     */
    private record AllowedModel(String harness, String id, String source) {

        static @Nullable AllowedModel of(Map<String, Object> row) {
            var harness = JsonTree.string(row, MEMBER_HARNESS);
            var model = JsonTree.string(row, MEMBER_MODEL);
            var source = JsonTree.string(row, MEMBER_SOURCE);
            return harness == null || model == null ? null
                    : new AllowedModel(harness, model, source == null ? "probe" : source);
        }

        static @Nullable AllowedModel ofWord(String word) {
            var divider = word.indexOf(':');
            return divider <= 0 ? null
                    : new AllowedModel(word.substring(0, divider), word.substring(divider + 1), "operator");
        }

        boolean names(Map<String, Object> row) {
            return harness.equals(row.get(MEMBER_HARNESS)) && id.equals(row.get(MEMBER_MODEL));
        }

        Map<String, Object> toRow() {
            var row = new LinkedHashMap<String, Object>();
            row.put(MEMBER_HARNESS, harness);
            row.put(MEMBER_MODEL, id);
            row.put(MEMBER_SOURCE, source);
            return row;
        }
    }

    /**
     * What one role runs on.
     *
     * @param harness the harness
     * @param model   the model's id
     * @param effort  the effort, or {@code null} where the answer named none
     */
    private record Assignment(String harness, String model, @Nullable String effort) {

        static @Nullable Assignment of(@Nullable Map<String, Object> row) {
            var harness = row == null ? null : JsonTree.string(row, MEMBER_HARNESS);
            var model = row == null ? null : JsonTree.string(row, MEMBER_MODEL);
            return harness == null || model == null ? null
                    : new Assignment(harness, model, JsonTree.string(row, MEMBER_EFFORT));
        }

        /** An assignment that names no effort leaves the one the role has. */
        boolean matches(@Nullable Assignment other) {
            return other != null && harness.equals(other.harness) && model.equals(other.model)
                    && (effort == null || effort.equals(other.effort));
        }
    }

    /** The allowed models, or {@code null} until a later run recorded them. */
    private @Nullable List<AllowedModel> models;
    private final Map<String, Assignment> roles = new LinkedHashMap<>();

    /** Forgets every recorded choice, as a new seed of the machine does. */
    synchronized void clear() {
        models = null;
        roles.clear();
    }

    /**
     * Records the models a later run allowed. An answer that names none keeps what is recorded.
     *
     * @param body the step's request body
     */
    synchronized void recordModels(Map<String, Object> body) {
        var named = new ArrayList<AllowedModel>();
        rowsOf(body, FACT_MODELS).stream().map(AllowedModel::of).filter(Objects::nonNull).forEach(named::add);
        words(body, FACT_ALLOW).stream().map(AllowedModel::ofWord).filter(Objects::nonNull).forEach(named::add);
        if (!named.isEmpty()) {
            models = List.copyOf(named);
        }
    }

    /**
     * Records the assignments a later run changed: the decided departures of the steward, the changed
     * roles, and the roles set back to their default.
     *
     * @param body  the step's request body
     * @param facts the facts of the state that was answered, or {@code null}
     */
    synchronized void recordRoles(Map<String, Object> body, @Nullable Map<String, Object> facts) {
        if (isTrue(body, "reset_all") || isTrue(body, "defaults")) {
            roles.clear();
        }
        words(body, "reset").forEach(roles::remove);
        var rows = facts == null ? List.<Map<String, Object>>of() : rowsOf(facts, FACT_ROLES);
        rowsOf(body, "departures").forEach(departure -> decide(departure, rows));
        rowsOf(body, FACT_ROLES).forEach(row -> assign(JsonTree.string(row, MEMBER_ROLE), Assignment.of(row)));
        words(body, "set").forEach(this::assignWord);
    }

    private void decide(Map<String, Object> departure, List<Map<String, Object>> rows) {
        var decided = "accept".equals(departure.get("decision")) ? "departure" : MEMBER_DEFAULT;
        rows.stream()
                .filter(row -> Objects.equals(row.get(MEMBER_ROLE), departure.get(MEMBER_ROLE)))
                .forEach(row -> assign(JsonTree.string(row, MEMBER_ROLE),
                        Assignment.of(JsonTree.asObject(row.get(decided)))));
    }

    private void assignWord(String word) {
        var divider = word.indexOf('=');
        var parts = word.substring(divider + 1).split(":", 3);
        if (divider > 0 && parts.length > 1) {
            assign(word.substring(0, divider),
                    new Assignment(parts[0], parts[1], parts.length > 2 ? parts[2] : null));
        }
    }

    private void assign(@Nullable String role, @Nullable Assignment assignment) {
        if (role == null || assignment == null) {
            return;
        }
        var before = roles.get(role);
        // The same model named without an effort keeps the effort that was recorded for it.
        roles.put(role, before != null && assignment.matches(before) ? before : assignment);
    }

    /**
     * @param declared the number the scenario's own rows stand for
     * @return the number of models plans may use: of the recorded ones, else the declared
     */
    synchronized String countModels(String declared) {
        var recorded = models;
        return recorded == null ? declared : String.valueOf(recorded.size());
    }

    /**
     * Proposes the recorded models: every offered row says by its {@code recommended} whether it is
     * preselected, which the recorded ones are and the others are not, and a recorded model the
     * state does not offer is a row of its own.
     *
     * @param facts the facts of the later run's state, completed in place
     */
    synchronized void proposeModels(Map<String, Object> facts) {
        var recorded = models;
        if (recorded == null) {
            return;
        }
        var offered = rowsOf(facts, FACT_MODELS);
        var rows = new ArrayList<Map<String, Object>>();
        for (var row : offered) {
            rows.add(preselected(row, recorded.stream().anyMatch(model -> model.names(row))));
        }
        recorded.stream().filter(model -> offered.stream().noneMatch(model::names))
                .forEach(model -> rows.add(preselected(model.toRow(), true)));
        facts.put(FACT_MODELS, rows);
        facts.put(FACT_ALLOW, recorded.stream().map(model -> model.harness() + ":" + model.id())
                .collect(Collectors.joining(",")));
    }

    private static Map<String, Object> preselected(Map<String, Object> row, boolean allowed) {
        var proposed = new LinkedHashMap<>(row);
        proposed.put("recommended", allowed);
        return proposed;
    }

    /**
     * Proposes the recorded assignments in the rows of their roles. A row whose recorded assignment
     * is not the scenario's default says that the operator chose it, and keeps that default beside it.
     *
     * @param facts the facts of the later run's state, completed in place
     */
    synchronized void proposeRoles(Map<String, Object> facts) {
        facts.put(FACT_ROLES, rowsOf(facts, FACT_ROLES).stream().map(this::withRecorded).toList());
    }

    private Map<String, Object> withRecorded(Map<String, Object> row) {
        var recorded = roles.get(String.valueOf(row.get(MEMBER_ROLE)));
        var declared = Assignment.of(row);
        if (recorded == null || recorded.matches(declared)) {
            return row;
        }
        var proposed = new LinkedHashMap<>(row);
        if (declared != null) {
            var standard = new LinkedHashMap<String, Object>();
            standard.put(MEMBER_HARNESS, declared.harness());
            standard.put(MEMBER_MODEL, declared.model());
            if (declared.effort() != null) {
                standard.put(MEMBER_EFFORT, declared.effort());
            }
            proposed.putIfAbsent(MEMBER_DEFAULT, standard);
        }
        proposed.put(MEMBER_HARNESS, recorded.harness());
        proposed.put(MEMBER_MODEL, recorded.model());
        if (recorded.effort() != null) {
            proposed.put(MEMBER_EFFORT, recorded.effort());
        }
        proposed.put("origin", "changed");
        return proposed;
    }

    /**
     * Says in each row of the harnesses how many roles use it ({@code used_by_roles}).
     *
     * @param facts      the facts of the harnesses' later run, completed in place
     * @param rolesFacts the facts of the roles' later run, whose rows are counted, or {@code null}
     */
    synchronized void countRoles(Map<String, Object> facts, @Nullable Map<String, Object> rolesFacts) {
        if (rolesFacts == null) {
            return;
        }
        var counts = rowsOf(rolesFacts, FACT_ROLES).stream().map(this::withRecorded)
                .collect(Collectors.groupingBy(row -> String.valueOf(row.get(MEMBER_HARNESS)),
                        Collectors.summingInt(_ -> 1)));
        facts.put(FACT_HARNESSES, rowsOf(facts, FACT_HARNESSES).stream().map(row -> {
            var counted = new LinkedHashMap<>(row);
            counted.put("used_by_roles", counts.getOrDefault(String.valueOf(row.get(MEMBER_HARNESS)), 0));
            return counted;
        }).toList());
    }

    private static boolean isTrue(Map<String, Object> body, String member) {
        return Boolean.parseBoolean(String.valueOf(body.get(member)));
    }

    private static List<Map<String, Object>> rowsOf(Map<String, Object> holder, String member) {
        var rows = JsonTree.asArray(holder.get(member));
        if (rows == null) {
            return List.of();
        }
        var objects = new ArrayList<Map<String, Object>>();
        for (var item : rows) {
            var row = JsonTree.asObject(item);
            if (row != null) {
                objects.add(row);
            }
        }
        return objects;
    }

    private static List<String> words(Map<String, Object> body, String member) {
        if (!(body.get(member) instanceof String text)) {
            return List.of();
        }
        return List.of(text.split(",")).stream().map(String::strip).filter(word -> !word.isEmpty()).toList();
    }
}
