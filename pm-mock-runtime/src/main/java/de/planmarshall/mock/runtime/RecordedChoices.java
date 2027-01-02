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
 * The models a later run of the machine's setup recorded, and what the next later run proposes from
 * them. Until a run recorded some, the scenario's own rows are the proposal. What was answered about
 * the roles is kept by {@link RoleAnswers}.
 * <p>
 * Each client answers in its own form: the web app sends rows ({@code models}), the terminal's dialogue
 * the ids of its list under the same name, and the terminal's option words ({@code allow} as
 * {@code harness:model}), several of them divided by commas.
 */
final class RecordedChoices {

    private static final String FACT_MODELS = "models";
    private static final String FACT_ALLOW = "allow";
    private static final String FACT_HARNESSES = "harnesses";
    private static final String MEMBER_HARNESS = "harness_id";
    private static final String MEMBER_MODEL = "model_id";
    private static final String MEMBER_SOURCE = "source";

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
            if (harness == null || model == null) {
                return null;
            }
            var source = JsonTree.string(row, MEMBER_SOURCE);
            return new AllowedModel(harness, model, source == null ? "probe" : source);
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

    /** The allowed models, or {@code null} until a later run recorded them. */
    private @Nullable List<AllowedModel> models;

    /** Forgets every recorded choice, as a new seed of the machine does. */
    synchronized void clear() {
        models = null;
    }

    /**
     * Records the models a later run allowed. An answer that names none keeps what is recorded.
     *
     * @param body     the step's request body
     * @param declared the facts the scenario declares for the state, whose rows give a bare id its harness
     */
    synchronized void recordModels(Map<String, Object> body, Map<String, Object> declared) {
        var offered = new LinkedHashMap<>(declared);
        proposeModels(offered);
        var ids = idsOf(body);
        var named = new ArrayList<AllowedModel>();
        rowsOf(body, FACT_MODELS).stream().map(AllowedModel::of).filter(Objects::nonNull).forEach(named::add);
        rowsOf(offered, FACT_MODELS).stream().map(AllowedModel::of).filter(Objects::nonNull)
                .filter(model -> ids.contains(model.id())).forEach(named::add);
        words(body, FACT_ALLOW).stream().map(AllowedModel::ofWord).filter(Objects::nonNull).forEach(named::add);
        if (!named.isEmpty()) {
            models = List.copyOf(named);
        }
    }

    /**
     * @param declared the number the scenario's own rows stand for
     * @return the number of models plans may use: of the recorded ones, else the declared
     */
    synchronized int countModels(int declared) {
        var recorded = models;
        return recorded == null ? declared : recorded.size();
    }

    /**
     * @param declared the number the scenario's own rows stand for
     * @return the number of harnesses that run a model plans may use: of the recorded ones, else the declared
     */
    synchronized int countHarnesses(int declared) {
        var recorded = models;
        return recorded == null ? declared : (int) recorded.stream().map(AllowedModel::harness).distinct().count();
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
     * Says in each row of the harnesses how many roles use it ({@code used_by_roles}).
     *
     * @param facts the facts of the harnesses' later run, completed in place
     * @param roles the roles as they are assigned now; none where the scenario lists none
     */
    static void countRoles(Map<String, Object> facts, List<Map<String, Object>> roles) {
        if (roles.isEmpty()) {
            return;
        }
        var counts = roles.stream()
                .collect(Collectors.groupingBy(row -> String.valueOf(row.get(MEMBER_HARNESS)),
                        Collectors.summingInt(_ -> 1)));
        facts.put(FACT_HARNESSES, rowsOf(facts, FACT_HARNESSES).stream().map(row -> {
            var counted = new LinkedHashMap<>(row);
            counted.put("used_by_roles", counts.getOrDefault(String.valueOf(row.get(MEMBER_HARNESS)), 0));
            return counted;
        }).toList());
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

    /** The models a body names by their id alone. */
    private static List<String> idsOf(Map<String, Object> body) {
        var items = JsonTree.asArray(body.get(FACT_MODELS));
        return items == null ? List.of()
                : items.stream().filter(String.class::isInstance).map(String.class::cast).toList();
    }

    private static List<String> words(Map<String, Object> body, String member) {
        if (!(body.get(member) instanceof String text)) {
            return List.of();
        }
        return List.of(text.split(",")).stream().map(String::strip).filter(word -> !word.isEmpty()).toList();
    }
}
