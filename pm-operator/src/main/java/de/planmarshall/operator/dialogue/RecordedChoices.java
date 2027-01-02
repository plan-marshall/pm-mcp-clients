/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.operator.dialogue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import lombok.experimental.UtilityClass;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.json.JsonTree;
import de.planmarshall.api.message.MessageCatalogue;
import de.planmarshall.operator.TerminalSanitizer;
import de.planmarshall.operator.tui.Glyphs;

/**
 * What a later run of the models, the roles or the providers set, read from the answer that was sent and
 * the state it answered: a total alone is the same before and after.
 */
@UtilityClass
public class RecordedChoices {

    private static final String MODELS = "models";
    private static final String ROLES = "roles";
    private static final String PROVIDERS = "providers";
    private static final String DEPARTURES = "departures";
    private static final String DEPARTURE = "departure";
    private static final String DEFAULT = "default";
    private static final String ROLE = "role";
    private static final String HARNESS_ID = "harness_id";
    private static final String MODEL_ID = "model_id";
    private static final String NAME = "name";
    private static final String PROVIDER = "provider";

    /**
     * One choice that was recorded.
     *
     * @param label what it is for: a role, the models, the providers
     * @param value what it is set to, for a role with what it replaces
     */
    public record Choice(String label, String value) {
    }

    /**
     * @param locale the interface locale
     * @param facts  the facts of the state that was answered
     * @param answer the answer that was sent
     * @return the choices it set, in the order of the state
     */
    public static List<Choice> of(String locale, Map<String, Object> facts, Map<String, Object> answer) {
        var choices = new ArrayList<Choice>();
        addNamed(choices, locale, MODELS, answer.get(answer.containsKey(MODELS) ? MODELS : "allow"), List.of());
        addNamed(choices, locale, PROVIDERS, answer.get(PROVIDERS), rows(facts.get(PROVIDERS)));
        for (var role : rows(facts.get(ROLES))) {
            addRole(choices, locale, facts, answer, role);
        }
        return List.copyOf(choices);
    }

    private static void addNamed(List<Choice> choices, String locale, String field, @Nullable Object value,
                        List<Map<String, Object>> rows) {
        var ids = idsOf(value);
        if (!ids.isEmpty()) {
            choices.add(new Choice(MessageCatalogue.format(locale, "onboard.field." + field, Map.of()), ids.stream()
                                .map(id -> rows.stream().filter(row -> id.equals(row.get(PROVIDER)))
                                                    .map(row -> JsonTree.string(row, NAME)).filter(Objects::nonNull)
                                                    .findFirst().orElse(id))
                                .map(TerminalSanitizer::sanitizeLine).collect(Collectors.joining(", "))));
        }
    }

    private static List<String> idsOf(@Nullable Object value) {
        if (value instanceof List<?> list) {
            // A provider is sent as its id, or as a row that names it with its variant.
            return list.stream().map(item -> item instanceof Map<?, ?> row ? row.get(PROVIDER) : item)
                                .filter(Objects::nonNull).map(String::valueOf).toList();
        }
        return value instanceof String text && !text.isBlank() ? List.of(text.split(",")) : List.of();
    }

    private static void addRole(List<Choice> choices, String locale, Map<String, Object> facts, Map<String, Object> answer,
                        Map<String, Object> role) {
        var named = JsonTree.string(role, ROLE);
        var id = named == null ? "" : named;
        var assigned = named(rows(answer.get(ROLES)), id);
        var decided = named(rows(answer.get(DEPARTURES)), id);
        var typed = Stream.of(String.valueOf(answer.getOrDefault("set", "")).split(",")).map(String::strip)
                            .filter(part -> part.startsWith(id + "=")).map(part -> part.substring(id.length() + 1))
                            .findFirst().orElse(null);
        var before = partOf(role, DEFAULT);
        String value = null;
        if (!assigned.isEmpty()) {
            value = assignment(locale, facts, assigned.getFirst());
        } else if (typed != null) {
            value = typed;
        } else if (!decided.isEmpty() && "accept".equals(decided.getFirst().get("decision"))) {
            value = assignment(locale, facts, partOf(role, DEPARTURE));
        } else if (!decided.isEmpty()) {
            choices.add(new Choice(TerminalSanitizer.sanitizeLine(id), assignment(locale, facts, before) + Glyphs.SEP
                                + MessageCatalogue.format(locale, "onboard.roles.propose.rejected", Map.of())));
        }
        if (value != null) {
            var old = assignment(locale, facts, before);
            choices.add(new Choice(TerminalSanitizer.sanitizeLine(id), TerminalSanitizer.sanitizeLine(value)
                                + (old.isEmpty() ? "" : " " + Glyphs.ARROW_LEFT + " " + old)));
        }
    }

    /** An assignment a role's row carries beside its own, or the row itself where it carries none. */
    private static Map<String, Object> partOf(Map<String, Object> role, String field) {
        var part = JsonTree.asObject(role.get(field));
        return part == null ? role : part;
    }

    private static String assignment(String locale, Map<String, Object> facts, Map<String, Object> row) {
        var harness = Objects.requireNonNullElse(JsonTree.string(row, HARNESS_ID), "");
        var name = rows(facts.get("harnesses")).stream().filter(entry -> harness.equals(entry.get(HARNESS_ID)))
                            .map(entry -> JsonTree.string(entry, NAME)).filter(Objects::nonNull).findFirst().orElse(harness);
        var effort = Objects.requireNonNullElse(JsonTree.string(row, "effort"), "");
        var key = "onboard.value." + effort;
        return Stream.of(name, Objects.requireNonNullElse(JsonTree.string(row, MODEL_ID), ""),
                            MessageCatalogue.hasKey(locale, key) ? MessageCatalogue.format(locale, key, Map.of()) : effort)
                            .filter(part -> !part.isBlank()).map(TerminalSanitizer::sanitizeLine)
                            .collect(Collectors.joining(Glyphs.SEP));
    }

    private static List<Map<String, Object>> named(List<Map<String, Object>> rows, String role) {
        return rows.stream().filter(row -> role.equals(row.get(ROLE))).toList();
    }

    private static List<Map<String, Object>> rows(@Nullable Object value) {
        var rows = new ArrayList<Map<String, Object>>();
        if (value instanceof List<?> items) {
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
