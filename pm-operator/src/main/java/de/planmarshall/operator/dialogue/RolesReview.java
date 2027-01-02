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
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.BiConsumer;
import java.util.function.Predicate;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.json.JsonTree;
import de.planmarshall.api.message.MessageCatalogue;
import de.planmarshall.operator.TerminalSanitizer;
import de.planmarshall.operator.tui.Glyphs;

/**
 * The answer to {@code roles.review} while it is given: which departures of the steward are rejected and
 * which roles get another harness, model and effort. It is sent as the web app sends it, every decision
 * and every change in the one body of the link that records the assignment.
 */
final class RolesReview {

    private static final String STATE = "roles.review";
    private static final String FACT_ROLES = "roles";
    private static final String ROLE = "role";
    private static final String DEPARTURE = "departure";
    private static final String HARNESS_ID = "harness_id";
    private static final String MODEL_ID = "model_id";
    private static final String EFFORT = "effort";
    private static final String NAME = "name";
    private static final String COUNT = "count";
    private static final String SPLIT = "[\\s,]+";
    /** The efforts of the menu: the harness's own one, and those an option of the verb takes. */
    private static final List<String> EFFORTS = Stream.concat(Stream.of(""), OfferedValues.EFFORTS.stream()).toList();
    /** The client's own mark on a role whose departure the verb rejected; no runtime serves it. */
    private static final String PUT_BACK = "put_back_by_verb";
    /** The client's own mark on a role the verb assigned, with the assignment; no runtime serves it. */
    private static final String ASSIGNED = "assigned_by_verb";

    private final StateDialogue dialogue;
    private final StateDialogue.Frame frame;
    private final StateDialogue.Link recording;
    private final List<Map<String, Object>> roles;
    private final Set<String> rejected = new HashSet<>();
    private final Map<String, Map<String, Object>> changed = new LinkedHashMap<>();

    private RolesReview(StateDialogue dialogue, StateDialogue.Frame frame, StateDialogue.Link recording,
                        List<Map<String, Object>> roles) {
        this.dialogue = dialogue;
        this.frame = frame;
        this.recording = recording;
        this.roles = roles;
        roles.stream().filter(row -> row.containsKey(PUT_BACK)).forEach(row -> rejected.add(text(row, ROLE)));
        for (var row : roles) {
            var assigned = JsonTree.asObject(row.get(ASSIGNED));
            if (assigned != null) {
                changed.put(text(row, ROLE), assigned);
            }
        }
    }

    /**
     * @param frame a state
     * @param decided  whether the verb decides a role itself, so that its departure is no proposal any more
     * @param assigned the roles the verb gives another assignment
     * @return the same state, which begins with those departures rejected and those roles changed
     */
    static StateDialogue.Frame begun(StateDialogue.Frame frame, Predicate<String> decided,
                        Map<String, Map<String, Object>> assigned) {
        var rows = rowsOf(frame, FACT_ROLES).stream().map(row -> {
            var role = text(row, ROLE);
            var marked = new LinkedHashMap<>(row);
            if (assigned.containsKey(role)) {
                marked.put(ASSIGNED, assigned.get(role));
            } else if (departs(row) && decided.test(role)) {
                marked.put(PUT_BACK, true);
            }
            return marked;
        }).toList();
        var facts = new LinkedHashMap<>(frame.facts());
        facts.put(FACT_ROLES, rows);
        return new StateDialogue.Frame(frame.stateId(), frame.kind(), frame.step(), frame.totalSteps(), frame.summary(),
                            facts, frame.links());
    }

    /**
     * @param dialogue the dialogue that asks
     * @param frame    a state
     * @return the answer to begin with, or {@code null} where the state is not the overview of the roles
     *         with the link that records them
     */
    static @Nullable RolesReview of(StateDialogue dialogue, StateDialogue.Frame frame) {
        var roles = rowsOf(frame, FACT_ROLES);
        if (!STATE.equals(frame.stateId()) || roles.isEmpty()) {
            return null;
        }
        return frame.links().stream().filter(link -> "accept".equals(link.id()) || "set".equals(link.id()))
                            .findFirst().map(link -> new RolesReview(dialogue, frame, link, roles)).orElse(null);
    }

    /**
     * @param frame    a state
     * @param accepted whether the departure of a role is accepted, so that it gives the role a model
     * @return the roles of the overview that have no harness or no model yet; none for any other state
     */
    static List<String> openRoles(StateDialogue.Frame frame, Predicate<String> accepted) {
        return STATE.equals(frame.stateId())
                            ? rowsOf(frame, FACT_ROLES).stream().filter(row -> isUnmet(row, accepted.test(text(row, ROLE))))
                            .map(row -> text(row, ROLE)).toList() : List.of();
    }

    /**
     * @param frame     a state
     * @param otherwise whether a role is decided otherwise, so that its departure is rejected
     * @return the decision on every departure of the overview; none for any other state
     */
    static List<Map<String, String>> decisions(StateDialogue.Frame frame, Predicate<String> otherwise) {
        if (!STATE.equals(frame.stateId())) {
            return List.of();
        }
        return rowsOf(frame, FACT_ROLES).stream().filter(RolesReview::departs).map(row -> text(row, ROLE))
                            .map(role -> Map.of(ROLE, role, "decision", otherwise.test(role) ? "reject" : "accept")).toList();
    }

    /** Whether a role has no model: an accepted departure gives it one, a rejected one leaves it what it replaces. */
    private static boolean isUnmet(Map<String, Object> row, boolean accepted) {
        if (!departs(row)) {
            return StateDialogue.roleUnmet(row);
        }
        return !accepted && StateDialogue.roleUnmet(replacedBy(row));
    }

    /** What a role runs on without its departure. */
    private static Map<String, Object> replacedBy(Map<String, Object> row) {
        var replaced = JsonTree.asObject(row.get("default"));
        return replaced == null ? row : replaced;
    }

    /**
     * @param row a role of the overview as it is shown
     * @return the key of the word for what the verb decided about it, or {@code null} where it decided nothing
     */
    static @Nullable String decidedByVerb(Map<?, ?> row) {
        if (row.containsKey(ASSIGNED)) {
            return "onboard.roles.origin.changed";
        }
        return row.containsKey(PUT_BACK) ? "onboard.roles.propose.rejected" : null;
    }

    /** @return the assignment the verb gave the role, or {@code null} where it gave none */
    static @Nullable Map<?, ?> assignedByVerb(Map<?, ?> row) {
        return row.get(ASSIGNED) instanceof Map<?, ?> assigned ? assigned : null;
    }

    private static boolean departs(Map<String, Object> row) {
        return row.get(DEPARTURE) instanceof Map<?, ?>;
    }

    private static List<Map<String, Object>> rowsOf(StateDialogue.Frame frame, String fact) {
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

    private static String text(Map<String, Object> row, String field) {
        return row.get(field) instanceof String value ? value : "";
    }

    /** @return the link that records the assignment */
    StateDialogue.Link recording() {
        return recording;
    }

    /**
     * Completes the keys of the prompt: what Enter records, or which roles are to be given a model first;
     * the numbers of the departures; and the way to choose for a role.
     *
     * @param keys  the keys to complete
     * @param label what the recording link is called where nothing was decided or changed
     * @return the keys
     */
    PromptKeys keys(PromptKeys keys, String label) {
        if (open() > 0) {
            keys.lead(openText());
        } else {
            keys.enter(action(label));
        }
        keys.numbers(departures().size(), format("onboard.roles.review.toggle", Map.of()));
        if (!harnessNames().isEmpty()) {
            keys.key(adjustKey(), StateDialogue.inLowerCase(format("onboard.roles.adjust.action", Map.of())));
        }
        return keys;
    }

    /**
     * @param label what the recording link is called
     * @return what the state needs, for a run that may not ask
     */
    String need(String label) {
        return open() > 0 ? openText() : action(label);
    }

    private String openText() {
        return format("onboard.roles.review.open_roles", Map.of(COUNT, open()));
    }

    private String action(String label) {
        var departures = departures().size();
        if (!changed.isEmpty()) {
            return format("onboard.roles.review.save", Map.of(COUNT, roles.size()));
        }
        if (departures == 0) {
            return label;
        }
        return rejected.isEmpty()
                            ? format("onboard.roles.propose.action_all", Map.of(COUNT, departures))
                            : format("onboard.roles.propose.action_some",
                            Map.of("accepted", departures - rejected.size(), "rejected", rejected.size()));
    }

    private long open() {
        return roles.stream().filter(this::isOpen).count();
    }

    /** A role is open until it is given a model: by the operator, or by a departure that is not rejected. */
    private boolean isOpen(Map<String, Object> row) {
        var role = text(row, ROLE);
        return !changed.containsKey(role) && isUnmet(row, !rejected.contains(role));
    }

    private List<String> departures() {
        return roles.stream().filter(RolesReview::departs).map(row -> text(row, ROLE)).toList();
    }

    /** @return the key that opens the choice for a role */
    String adjustKey() {
        return format("operator.key.edit", Map.of());
    }

    /**
     * Turns the decision on a departure.
     *
     * @param typed a key of the prompt
     * @return the line that says the decision, or {@code null} where the key is no number of a departure
     */
    @Nullable
    String toggled(String typed) {
        var departures = departures();
        if (typed.isEmpty() || !typed.chars().allMatch(Character::isDigit)) {
            return null;
        }
        var role = departures.get(Integer.parseInt(typed) - 1);
        // A role that was given another assignment has its departure rejected by it: accepting takes both back.
        var assigned = changed.remove(role) != null;
        var nowRejected = !assigned && rejected.add(role);
        if (!nowRejected) {
            rejected.remove(role);
        }
        return typed + ") " + TerminalSanitizer.sanitizeLine(role) + Glyphs.SEP
                            + format(nowRejected ? "onboard.roles.propose.rejected" : "onboard.roles.propose.accepted", Map.of());
    }

    /** @return every role with its number and what it runs on now */
    List<String> rows() {
        var rows = new ArrayList<String>();
        for (var index = 0; index < roles.size(); index++) {
            rows.add(row(index));
        }
        return rows;
    }

    /** @return the rows of the roles that have another assignment already: what the verb gave is seen before it is recorded */
    List<String> changedRows() {
        return IntStream.range(0, roles.size()).filter(index -> changed.containsKey(text(roles.get(index), ROLE)))
                            .mapToObj(index -> "- " + assignmentOf(index)).toList();
    }

    private String row(int index) {
        return (index + 1) + ") " + assignmentOf(index);
    }

    /** What a role runs on as it is decided now: a rejected departure leaves it what it replaces. */
    private Map<String, Object> runsOn(Map<String, Object> role) {
        return departs(role) && rejected.contains(text(role, ROLE)) ? replacedBy(role) : role;
    }

    private String assignmentOf(int index) {
        var role = roles.get(index);
        var change = changed.get(text(role, ROLE));
        var mark = change != null ? "   " + Glyphs.EDITABLE + " " + format("onboard.roles.origin.changed", Map.of()) : "";
        return TerminalSanitizer.sanitizeLine(text(role, ROLE)) + Glyphs.SEP
                            + dialogue.assignment(frame, change != null ? change : runsOn(role)) + mark;
    }

    /**
     * Asks which roles to give another assignment: numbers and ranges. Enter takes the open ones, and none
     * where no role is open.
     *
     * @param prompt  the prompt of the state
     * @param refused answers a line that names no role
     * @return the indexes of the chosen roles
     */
    Set<Integer> chosenRoles(ChoicePrompt prompt, BiConsumer<String, PromptKeys> refused) {
        var open = new TreeSet<Integer>();
        for (var index = 0; index < roles.size(); index++) {
            if (isOpen(roles.get(index))) {
                open.add(index);
            }
        }
        var keys = PromptKeys.of(dialogue.locale()).lead(format("onboard.roles.adjust.select", Map.of()))
                            .enter(open.isEmpty() ? format("operator.dialogue.enter_none", Map.of())
                                                : format("onboard.roles.adjust.open", Map.of(COUNT, open.size())))
                            .numbers(roles.size());
        while (true) {
            var line = prompt.readField(keys).trim();
            if (line.isEmpty()) {
                return open;
            }
            var chosen = indexesOf(line);
            if (!chosen.isEmpty()) {
                return chosen;
            }
            refused.accept(line, keys);
        }
    }

    /** @return the indexes a line of numbers and ranges names; none where a part of it names no role */
    private Set<Integer> indexesOf(String line) {
        var chosen = new TreeSet<Integer>();
        for (var part : line.split(SPLIT)) {
            var ends = part.split("-", 2);
            var first = numberOf(ends[0]);
            var last = ends.length == 1 ? first : numberOf(ends[1]);
            if (first < 1 || last < first || last > roles.size()) {
                return Set.of();
            }
            for (var number = first; number <= last; number++) {
                chosen.add(number - 1);
            }
        }
        return chosen;
    }

    private static int numberOf(String text) {
        try {
            return Integer.parseInt(text.trim());
        } catch (NumberFormatException _) {
            return -1;
        }
    }

    /** The models of the overview that can be given. */
    private Stream<Map<String, Object>> models() {
        return rowsOf(frame, "models").stream().filter(OfferedValues::isAvailable);
    }

    /** @return the harnesses a role can be given, each of them with a model plans may use */
    List<String> harnessNames() {
        return harnesses().keySet().stream().toList();
    }

    private Map<String, String> harnesses() {
        var named = new LinkedHashMap<String, String>();
        var ids = models().map(row -> text(row, HARNESS_ID)).distinct().toList();
        for (var id : ids) {
            var name = rowsOf(frame, "harnesses").stream().filter(row -> id.equals(text(row, HARNESS_ID)))
                                .map(row -> text(row, NAME)).filter(value -> !value.isBlank()).findFirst().orElse(id);
            named.put(name, id);
        }
        return named;
    }

    /**
     * @param harness the name of a harness
     * @return the models plans may use on it
     */
    List<String> modelsOf(String harness) {
        var id = harnesses().get(harness);
        return models().filter(row -> text(row, HARNESS_ID).equals(id))
                            .map(row -> text(row, MODEL_ID)).toList();
    }

    /** @return the efforts in words, the harness's own one first */
    List<String> effortNames() {
        return EFFORTS.stream().map(this::effortName).toList();
    }

    private String effortName(String effort) {
        return effort.isEmpty() ? format("onboard.roles.effort.none", Map.of()) : dialogue.effortText(effort);
    }

    /**
     * @param chosen  the indexes of the roles
     * @param harness the name of the harness they get
     * @param model   the model they get
     * @param effort  the effort in words
     * @return the rows of the changed roles
     */
    List<String> assign(Set<Integer> chosen, String harness, String model, String effort) {
        var value = Map.<String, Object>of(HARNESS_ID, String.valueOf(harnesses().get(harness)), MODEL_ID, model,
                            EFFORT, EFFORTS.get(effortNames().indexOf(effort)));
        var rows = new ArrayList<String>();
        for (var index : chosen) {
            changed.put(text(roles.get(index), ROLE), value);
            rows.add(row(index));
        }
        return rows;
    }

    /**
     * @return the body of the answer: a decision for every departure, and every role given another
     *         assignment, whose departure is then rejected
     */
    Map<String, Object> answer() {
        var body = new LinkedHashMap<String, Object>();
        var decisions = decisions(frame, role -> rejected.contains(role) || changed.containsKey(role));
        if (!decisions.isEmpty()) {
            body.put("departures", decisions);
        }
        var assigned = new ArrayList<Map<String, Object>>();
        changed.forEach((role, value) -> {
            var row = new LinkedHashMap<String, Object>();
            row.put(ROLE, role);
            row.putAll(value);
            assigned.add(row);
        });
        if (!assigned.isEmpty()) {
            body.put(FACT_ROLES, assigned);
        }
        return body;
    }

    private String format(String key, Map<String, ?> arguments) {
        return MessageCatalogue.format(dialogue.locale(), key, arguments);
    }
}
