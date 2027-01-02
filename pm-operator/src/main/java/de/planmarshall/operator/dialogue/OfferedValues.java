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
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import lombok.experimental.UtilityClass;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.host.ProfileDocumentReader;
import de.planmarshall.api.host.ProfileDocumentReader.Profile;
import de.planmarshall.api.json.JsonTree;
import de.planmarshall.operator.tui.Glyphs;

/**
 * The values a state takes from the options of a verb. They are read from the state wherever it names
 * them, so that a value no runtime offers is refused before it is sent
 * ({@code 01-commands.adoc#direct-verbs}).
 */
@UtilityClass
class OfferedValues {

    /** The option that assigns roles, as {@code <role>=<harness>:<model>[:<effort>]}. */
    static final String SET = "set";

    private static final String HARNESS_ID = "harness_id";
    private static final String MODEL_ID = "model_id";
    private static final String HARNESSES = "harnesses";
    private static final String MODELS = "models";
    private static final String ROLES = "roles";
    private static final String PROVIDERS = "providers";
    private static final String PROVIDER = "provider";
    private static final String ROLE = "role";
    private static final String ENUM = "enum[";
    private static final Set<String> LANGUAGES = Set.of(Locale.getISOLanguages());
    private static final Set<String> COUNTRIES = Set.of(Locale.getISOCountries());
    private static final String ADD = "add";
    private static final String REMOVE = "remove";
    private static final String RESET = "reset";
    private static final String DEFAULT = "default";
    private static final Pattern LANGUAGE_TAG = Pattern.compile("([a-z]{2})(?:-[A-Za-z]{4})?(?:-(?:([A-Za-z]{2})|\\d{3}))?");
    /** The efforts an assignment can name. */
    static final List<String> EFFORTS = List.of("low", "medium", "high");

    /**
     * A value a state does not take.
     *
     * @param field   the fact the option answers
     * @param value   the value that is refused
     * @param allowed the values the state takes in its place
     */
    record Refused(String field, String value, List<String> allowed) {
    }

    /**
     * @param frame a state
     * @param facts the facts a verb answers states with
     * @return the first value the state asks for and does not take; {@code null} where it takes them all
     */
    static @Nullable Refused firstRefused(StateDialogue.Frame frame, Map<String, String> facts) {
        return facts.entrySet().stream().filter(entry -> frame.facts().containsKey(entry.getKey()))
                            .map(entry -> refused(frame, facts, entry.getKey(), entry.getValue()))
                            .filter(Objects::nonNull).findFirst().orElse(null);
    }

    /**
     * @param facts the facts a verb answers states with
     * @return the roles the verb assigns
     */
    static List<String> assignedRoles(Map<String, String> facts) {
        return parts(facts.getOrDefault(SET, "")).map(part -> part.split("=", 2)[0]).toList();
    }

    /**
     * @param facts the facts a verb answers states with
     * @param role  a role
     * @return whether the verb decides the role itself: it assigns it, or puts it or every role back
     */
    static boolean decides(Map<String, String> facts, String role) {
        return "true".equals(facts.get("reset_all")) || "true".equals(facts.get("defaults"))
                            || role.equals(facts.get(RESET)) || assignedRoles(facts).contains(role);
    }

    private static @Nullable Refused refused(StateDialogue.Frame frame, Map<String, String> facts, String field,
                        String value) {
        return switch (field) {
            case "model" -> isLanguage(value) || "same".equals(value) ? null
                                : new Refused(field, value, List.of("same", "en", "de", Glyphs.ELLIPSIS));
            case ADD -> unknownOfList(field, value, Stream.concat(ids(frame, HARNESSES, HARNESS_ID, _ -> true).stream(),
                                shippedHarnesses()).distinct().toList());
            case REMOVE -> refusedRemoval(frame, facts, value);
            case DEFAULT -> refusedDefault(frame, facts, value);
            case "allow" -> unknownOfAvailable(frame, MODELS, field, value, models(frame));
            case RESET -> unknown(field, value, ids(frame, ROLES, ROLE, _ -> true));
            case "use" -> unknownOfAvailable(frame, PROVIDERS, field, value, ids(frame, PROVIDERS, PROVIDER, OfferedValues::isAvailable));
            case "without" -> unknownOfList(field, value, ids(frame, PROVIDERS, PROVIDER, _ -> true));
            case SET -> parts(value).findAny().isEmpty() ? refusedAssignment(frame, value)
                                : parts(value).map(part -> refusedAssignment(frame, part)).filter(Objects::nonNull)
                                .findFirst().orElse(null);
            default -> unknown(field, value, closed(frame, field));
        };
    }

    /**
     * @param frame the overview of the roles
     * @param facts the facts of a verb, none of them refused
     * @return what the verb assigns each role it names: the harness, the model and the effort
     */
    static Map<String, Map<String, Object>> assignments(StateDialogue.Frame frame, Map<String, String> facts) {
        var assignments = new LinkedHashMap<String, Map<String, Object>>();
        parts(facts.getOrDefault(SET, "")).map(part -> part.split("=", 2)).filter(part -> part.length == 2)
                            .forEach(part -> offeredModel(frame, part[1]).ifPresent(model -> {
                                var effort = part[1].substring(model.length());
                                rows(frame, MODELS).stream().filter(row -> model.equals(modelName(row))).findFirst()
                                                    .ifPresent(row -> assignments.put(part[0], assignment(row, effort)));
                            }));
        return assignments;
    }

    /** An effort that was not named is not sent: an empty one would take the recorded effort away. */
    private static Map<String, Object> assignment(Map<String, Object> row, String effort) {
        var assignment = new LinkedHashMap<String, Object>();
        assignment.put(HARNESS_ID, String.valueOf(row.get(HARNESS_ID)));
        assignment.put(MODEL_ID, String.valueOf(row.get(MODEL_ID)));
        if (!effort.isEmpty()) {
            assignment.put("effort", effort.substring(1));
        }
        return assignment;
    }

    /**
     * @param row a model or a provider of a state
     * @return whether it can be chosen: the state does not mark it as not available
     */
    static boolean isAvailable(Map<String, Object> row) {
        return !Boolean.FALSE.equals(row.get("available"));
    }

    /**
     * @param frame the overview of the roles
     * @param facts the facts of a verb
     * @param field one of them
     * @return whether the answer of the overview says all of it: an assignment as a changed role, and a role
     *         that is put back by rejecting its departure, which one without a departure does not have
     */
    static boolean carriesRoles(StateDialogue.Frame frame, Map<String, String> facts, String field) {
        var departing = ids(frame, ROLES, ROLE, row -> row.get("departure") instanceof Map<?, ?>);
        return SET.equals(field) || (RESET.equals(field) ? departing.contains(facts.get(RESET))
                            : departing.containsAll(ids(frame, ROLES, ROLE, _ -> true)));
    }

    /** A model's id may hold a colon of its own, so the longest model that is offered is looked for. */
    private static Optional<String> offeredModel(StateDialogue.Frame frame, String assigned) {
        return models(frame).stream().filter(model -> assigned.equals(model) || assigned.startsWith(model + ":"))
                            .max(Comparator.comparingInt(String::length));
    }

    private static @Nullable Refused refusedAssignment(StateDialogue.Frame frame, String assignment) {
        var role = assignment.split("=", 2);
        var roles = ids(frame, ROLES, ROLE, _ -> true);
        if (role.length < 2 || !roles.contains(role[0])) {
            return new Refused(SET, role[0], roles);
        }
        var offered = offeredModel(frame, role[1]);
        if (offered.isEmpty()) {
            return new Refused(SET, role[1], models(frame));
        }
        var effort = role[1].substring(offered.get().length());
        return effort.isEmpty() || EFFORTS.contains(effort.substring(1)) ? null
                            : new Refused(SET, effort.substring(1), EFFORTS);
    }

    /** One value is taken as it stands: a comma in it makes it another value, not two of them. */
    private static @Nullable Refused unknown(String field, String value, List<String> allowed) {
        return allowed.isEmpty() || allowed.contains(value) ? null : new Refused(field, value, allowed);
    }

    private static @Nullable Refused unknownOfList(String field, String value, List<String> allowed) {
        if (parts(value).findAny().isEmpty()) {
            return unknown(field, value, allowed);
        }
        return allowed.isEmpty() ? null : parts(value).filter(part -> !allowed.contains(part)).findFirst()
                            .map(part -> new Refused(field, part, allowed)).orElse(null);
    }

    /** As {@link #unknownOfList}, and where the state lists rows of which none is available every value is refused. */
    private static @Nullable Refused unknownOfAvailable(StateDialogue.Frame frame, String fact, String field, String value,
                        List<String> available) {
        return available.isEmpty() && !rows(frame, fact).isEmpty() ? new Refused(field, value, available)
                            : unknownOfList(field, value, available);
    }

    /** A language with at most one script and one region, as {@code de}, {@code zh-Hans}, {@code de-AT}, {@code es-419}. */
    private static boolean isLanguage(String value) {
        var tag = LANGUAGE_TAG.matcher(value);
        return tag.matches() && LANGUAGES.contains(tag.group(1))
                            && (tag.group(2) == null || COUNTRIES.contains(tag.group(2).toUpperCase(Locale.ROOT)));
    }

    /** The default is one of the harnesses that stay: one the same verb removes never is. Where it removes all, the default stays. */
    private static @Nullable Refused refusedDefault(StateDialogue.Frame frame, Map<String, String> facts, String value) {
        var remaining = remaining(frame, facts);
        var enrolled = enrolled(frame);
        if (!remaining.isEmpty() || !enrolled.contains(value)) {
            return unknown(DEFAULT, value, remaining.isEmpty() ? enrolled : remaining);
        }
        return new Refused(REMOVE, value, enrolled.stream().filter(harness -> !harness.equals(value)).toList());
    }

    /** The recorded default is not removed unless the verb names another one; a default it names is checked as such. */
    private static @Nullable Refused refusedRemoval(StateDialogue.Frame frame, Map<String, String> facts, String value) {
        var enrolled = enrolled(frame);
        if (!facts.containsKey(DEFAULT) && frame.facts().get(DEFAULT) instanceof String recorded
                            && enrolled.contains(recorded) && parts(value).anyMatch(recorded::equals)) {
            return new Refused(REMOVE, recorded,
                                enrolled.stream().filter(harness -> !harness.equals(recorded)).toList());
        }
        return unknownOfList(REMOVE, value, enrolled);
    }

    /** The harnesses whose profiles are shipped: one that was not found yet is added by its id too. */
    private static Stream<String> shippedHarnesses() {
        return ProfileDocumentReader.readShippedProfiles().stream().map(Profile::clientId);
    }

    /** The harnesses that are enrolled once the verb has added and removed its own. */
    private static List<String> remaining(StateDialogue.Frame frame, Map<String, String> facts) {
        var removed = parts(facts.getOrDefault(REMOVE, "")).toList();
        return Stream.concat(enrolled(frame).stream(), parts(facts.getOrDefault(ADD, ""))).distinct()
                            .filter(harness -> !removed.contains(harness)).toList();
    }

    private static Stream<String> parts(String value) {
        return Stream.of(value.split(",")).map(String::strip).filter(part -> !part.isEmpty());
    }

    private static List<String> models(StateDialogue.Frame frame) {
        return rows(frame, MODELS).stream().filter(OfferedValues::isAvailable).map(OfferedValues::modelName).toList();
    }

    private static String modelName(Map<String, Object> row) {
        return row.get(HARNESS_ID) + ":" + row.get(MODEL_ID);
    }

    private static List<String> enrolled(StateDialogue.Frame frame) {
        return ids(frame, HARNESSES, HARNESS_ID, row -> !Boolean.FALSE.equals(row.get("enrolled")));
    }

    private static List<String> ids(StateDialogue.Frame frame, String fact, String id,
                        Predicate<Map<String, Object>> taken) {
        return rows(frame, fact).stream().filter(taken).map(row -> String.valueOf(row.get(id))).toList();
    }

    private static List<Map<String, Object>> rows(StateDialogue.Frame frame, String fact) {
        var rows = new ArrayList<Map<String, Object>>();
        if (frame.facts().get(fact) instanceof List<?> items) {
            for (var item : items) {
                var row = JsonTree.asObject(item);
                if (row != null) {
                    rows.add(row);
                }
            }
        }
        return rows;
    }

    /**
     * @param frame a state
     * @param field a field whose type is a plain text
     * @return the values the contract gives it, spelled as the state reports the present one; none where the
     *         set is not closed
     */
    static List<String> of(StateDialogue.Frame frame, String field) {
        var values = closed(frame, field);
        var present = frame.facts().get(field) instanceof String text ? text : "";
        var prefix = present.substring(0, present.lastIndexOf('.') + 1);
        return values.stream().map(value -> prefix + value).toList();
    }

    /** The values of a field with a closed set: those of the link that sends it, and those of the contract. */
    private static List<String> closed(StateDialogue.Frame frame, String field) {
        var primary = frame.primary();
        var type = primary == null ? null : primary.params().get(field);
        if (type != null && type.startsWith(ENUM) && type.contains("]")) {
            return List.of(type.substring(ENUM.length(), type.indexOf(']')).split("\\|"));
        }
        return switch (field) {
            case "interface" -> List.of("en", "de");
            case "landing" -> List.of("pull-request", "main", "files");
            case "method" -> List.of("test-first", "tests-after");
            case "asking" -> List.of("every-phase", "key-points", "questions-only");
            case "posture" -> List.of("minimal", "standard", "full", "unset");
            case "store", "current" -> StoreMove.STORES;
            default -> List.of();
        };
    }
}
