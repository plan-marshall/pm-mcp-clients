/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.mock;

import static de.planmarshall.mock.TypicalRunAnswers.NODE_ID;
import static de.planmarshall.mock.TypicalRunAnswers.children;
import static de.planmarshall.mock.TypicalRunAnswers.seconds;
import static de.planmarshall.mock.TypicalRunAnswers.text;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;


import lombok.experimental.UtilityClass;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.json.JsonTree;

/**
 * The states of the engine as {@code engine-state-catalogue.txt} lists them, and what in a served process or timeline
 * contradicts that list: a name, a place, a kind, an outcome, a role, or the way from one state to the next.
 */
@UtilityClass
class EngineCatalogue {

    private static final String PLAN = "plan";
    private static final String NODES = "nodes";
    private static final String SUB_NODES = "sub_nodes";
    private static final String STATE = "state";
    private static final String OUTCOME = "outcome";
    private static final String FIRST_ENTERED = "first_entered_at";
    private static final String FIRST_EXITED = "first_exited_at";
    private static final String LAST_ENTERED = "last_entered_at";
    private static final String LAST_EXITED = "last_exited_at";
    private static final String NO_WORD = "-";
    private static final String LEAVES = "=";
    private static final String CALL = "call";
    private static final String FAILED = "failed";
    private static final String FAILURE = "failure";
    private static final String KIND = "kind";
    private static final String JOB = "job";
    private static final String COMPOSITE_JOB = "composite_job";
    private static final String MODEL = "model";
    private static final String OPERATOR_WAIT = "operator_wait";
    private static final String HISTORY = "history.";
    private static final String ENTERED = "history.entered";

    /** Jobs of the engine that do nothing but wait and whose name does not say so. */
    private static final Set<String> WAITING_JOBS = Set.of("merge-lease", "adopt-blocked", "archive-unobserved");
    /** The kinds of the states the engine can wait in: it goes through all others in one step. */
    private static final Set<String> WAITING_KINDS = Set.of(JOB, COMPOSITE_JOB, MODEL, OPERATOR_WAIT);

    /** The states the engine composes a new version of the plan at, when it enters them. */
    private static final Set<String> COMPOSING = Set.of("execute.verify-sweep", "finalize.hand-back");
    /** The job of a worker, which is also the generation of its attempt. */
    private static final Pattern WORKER = Pattern.compile("l-[0-9a-f]{16}");

    private static final Map<String, List<String>> ENTRIES = new LinkedHashMap<>();
    private static final Map<String, State> STATES = read();
    /** The phases a line of the history can fall into: the units a plan calls that are one. */
    private static final Set<String> PHASES = STATES.values().stream().filter(state -> PLAN.equals(state.unit()))
            .map(State::detail).filter(unit -> unit.startsWith("phase-")).collect(Collectors.toUnmodifiableSet());

    /**
     * One state of the list.
     *
     * @param unit   the unit it belongs to
     * @param kind   what it is
     * @param detail the unit it calls, the roles that work in it, or the class of a terminal
     * @param exits  the states each outcome leads to; {@code =x} ends the unit with {@code x}
     */
    private record State(String unit, String kind, String detail, Map<String, List<String>> exits) {

        /** The units whose states stand below a node of this state. */
        List<String> units() {
            if (!CALL.equals(kind)) {
                return List.of();
            }
            return "decision".equals(detail) ? List.of("adjudicate.decisions", detail) : List.of(detail);
        }

        boolean allows(String served, @Nullable String outcome) {
            var ended = "done".equals(served) || FAILED.equals(served);
            var word = outcome == null ? NO_WORD : outcome;
            return switch (served) {
                case "waiting_for_operator" -> OPERATOR_WAIT.equals(kind);
                case "done", FAILED -> FAILURE.equals(detail) == FAILED.equals(served);
                default -> true;
            } && (ended ? exits.containsKey(word) : outcome == null);
        }
    }

    /**
     * @param process a served process
     * @return each node that is no state of the unit it stands in, or is served with another kind, an outcome the state
     *         cannot have or a role that does not work in it
     */
    static List<String> strangers(Map<String, Object> process) {
        var found = new ArrayList<String>();
        for (var node : children(process, NODES)) {
            if (isPart(node)) {
                compare(node, List.of(PLAN), "", found);
            }
        }
        return found;
    }

    private static void compare(Map<String, Object> node, List<String> units, String prefix, List<String> found) {
        var id = text(node, NODE_ID);
        var name = nameOf(node);
        var state = STATES.get(name);
        if (state == null || !units.contains(state.unit()) || !id.equals(prefix + name)) {
            found.add(id + " is no state of " + String.join(" or ", units));
            return;
        }
        if (!kindOf(name, state).equals(text(node, KIND))) {
            found.add(id + " is served as " + text(node, KIND));
        }
        var outcome = JsonTree.string(node, OUTCOME);
        if (!state.allows(text(node, STATE), outcome)) {
            found.add("%s is served %s with %s".formatted(id, text(node, STATE), outcome));
        }
        children(node, "leaf_tasks").stream().map(task -> text(task, "role"))
                .filter(role -> !List.of(state.detail().split(",")).contains(role)).distinct()
                .forEach(role -> found.add(id + " works as " + role));
        children(node, SUB_NODES).forEach(child -> compare(child, state.units(), id + "/", found));
    }

    /**
     * @param process a process served in full
     * @param leftOut the names the composition of the plan leaves out
     * @return each unit whose states are not all served, in the order of the list: the plan, or the call of the unit
     */
    static List<String> incomplete(Map<String, Object> process, Set<String> leftOut) {
        var parts = children(process, NODES).stream().filter(EngineCatalogue::isPart).toList();
        var found = new ArrayList<String>();
        if (!areAll(parts, List.of(PLAN), leftOut)) {
            found.add(PLAN);
        }
        TypicalRunAnswers.nodes(process).stream().filter(node -> node.containsKey(SUB_NODES))
                .filter(node -> !areAll(children(node, SUB_NODES), stateOf(node).units(), leftOut))
                .map(node -> text(node, NODE_ID)).forEach(found::add);
        return found;
    }

    private static boolean areAll(List<Map<String, Object>> served, List<String> units, Set<String> leftOut) {
        return units.stream().flatMap(EngineCatalogue::statesOf).filter(name -> !leftOut.contains(name)).toList()
                .equals(served.stream().map(EngineCatalogue::nameOf).toList());
    }

    /**
     * @param process a served process
     * @return each state the run entered or left in a way the list does not have: nothing that was left then leads to
     *         it, or nothing its outcome leads to was entered then
     */
    static List<String> lostPassages(Map<String, Object> process) {
        var found = new ArrayList<String>();
        followed(children(process, NODES), null, found);
        return found;
    }

    private static void followed(List<Map<String, Object>> level, @Nullable Map<String, Object> call,
            List<String> found) {
        var entered = level.stream().filter(node -> node.containsKey(LAST_ENTERED) && STATES.containsKey(nameOf(node)))
                .toList();
        for (var node : entered) {
            if (!isEntry(node) && entered.stream().noneMatch(before -> leadsTo(before, node))) {
                found.add(text(node, NODE_ID) + " is entered from nowhere");
            }
            if (node.containsKey(LAST_EXITED) && !goesOn(node, entered, call)) {
                found.add("%s leaves with %s and nothing follows".formatted(text(node, NODE_ID), node.get(OUTCOME)));
            }
            followed(children(node, SUB_NODES), node, found);
        }
    }

    private static boolean isEntry(Map<String, Object> node) {
        return Objects.requireNonNull(ENTRIES.get(stateOf(node).unit())).contains(nameOf(node));
    }

    private static boolean leadsTo(Map<String, Object> before, Map<String, Object> node) {
        return happenedAt(Instant.parse(text(node, FIRST_ENTERED)), before, FIRST_EXITED, LAST_EXITED)
                && stateOf(before).exits().values().stream().anyMatch(next -> next.contains(nameOf(node)));
    }

    /**
     * Whether a node was entered, or left, at an instant. The engine leaves one state and enters the next in one step,
     * at the same instant. Of a node only the first and the last time are served; what lies between them is open.
     */
    private static boolean happenedAt(Instant instant, Map<String, Object> node, String first, String last) {
        var from = instant(node, first);
        var to = instant(node, last);
        if (from == null || instant.equals(from) || instant.equals(to)) {
            return from != null;
        }
        return seconds(node, "run_count") > 2 && instant.isAfter(from) && (to == null || instant.isBefore(to));
    }

    private static @Nullable Instant instant(Map<String, Object> node, String name) {
        var instant = JsonTree.string(node, name);
        return instant == null ? null : Instant.parse(instant);
    }

    private static boolean goesOn(Map<String, Object> node, List<Map<String, Object>> entered,
            @Nullable Map<String, Object> call) {
        var left = Instant.parse(text(node, LAST_EXITED));
        var next = next(nameOf(node), JsonTree.string(node, OUTCOME));
        return entered.stream().filter(sibling -> next.contains(nameOf(sibling)))
                .anyMatch(sibling -> happenedAt(left, sibling, FIRST_ENTERED, LAST_ENTERED))
                || call != null && next.stream().anyMatch(name -> name.startsWith(LEAVES)) && endsWith(call, left);
    }

    /** Whether a call was left, or entered again, after the unit it called had ended. */
    private static boolean endsWith(Map<String, Object> call, Instant left) {
        return Stream.of(LAST_EXITED, LAST_ENTERED).filter(call::containsKey)
                .anyMatch(instant -> !Instant.parse(text(call, instant)).isBefore(left));
    }

    /**
     * @param timeline a page of a timeline
     * @return each step of its history that does not follow from the one before it
     */
    static List<String> lostSteps(Map<String, Object> timeline) {
        var history = history(timeline);
        var found = new ArrayList<String>();
        for (var index = 1; index < history.size(); index++) {
            var last = history.get(index - 1);
            var following = history.get(index);
            if ("history.left".equals(text(last, KIND)) && !follows(last, following)) {
                found.add("%s after %s[%s]".formatted(text(following, NODE_ID), text(last, NODE_ID),
                        last.get(OUTCOME)));
            }
        }
        return found;
    }

    private static boolean follows(Map<String, Object> last, Map<String, Object> following) {
        var next = next(nameOf(last), JsonTree.string(last, OUTCOME));
        return ENTERED.equals(text(following, KIND))
                ? next.contains(nameOf(following)) && parentOf(last).equals(parentOf(following))
                : "history.returned".equals(text(following, KIND)) && parentOf(last).equals(text(following, NODE_ID))
                && next.contains(LEAVES + following.get(OUTCOME));
    }

    private static List<Map<String, Object>> history(Map<String, Object> timeline) {
        return children(timeline, "entries").stream().filter(entry -> text(entry, KIND).startsWith(HISTORY)).toList();
    }

    /**
     * @param timeline a page of a timeline
     * @return what the engine writes otherwise: a line of the history or a wait that is over without its phase, an
     *         attempt without its worker, and a state that composes the plan anew without the new version behind it
     */
    static List<String> writtenOtherwise(Map<String, Object> timeline) {
        var entries = children(timeline, "entries");
        var phases = entries.stream()
                .filter(entry -> text(entry, KIND).startsWith(HISTORY) || isOver(entry))
                .filter(entry -> !PHASES.contains(String.valueOf(entry.get("detail"))))
                .map(entry -> text(entry, KIND) + " falls into the phase " + entry.get("detail"));
        var workers = entries.stream().filter(entry -> "queue_attempt".equals(text(entry, KIND)))
                .filter(entry -> !WORKER.matcher(String.valueOf(entry.get("job_id"))).matches()
                        || !Objects.equals(entry.get("job_id"), entry.get("generation_id")))
                .map(entry -> "an attempt has the worker %s and the generation %s".formatted(entry.get("job_id"),
                        entry.get("generation_id")));
        var history = history(timeline);
        var versions = IntStream.range(0, history.size()).filter(index -> composes(history.get(index)))
                .filter(index -> index + 1 == history.size()
                        || !isVersionOf(history.get(index), history.get(index + 1)))
                .mapToObj(index -> "no new version behind " + text(history.get(index), NODE_ID));
        return Stream.of(phases, workers, versions).flatMap(found -> found).distinct().toList();
    }

    private static boolean isOver(Map<String, Object> entry) {
        return "wait".equals(text(entry, KIND)) && !entry.containsKey("open");
    }

    private static boolean composes(Map<String, Object> entry) {
        return ENTERED.equals(text(entry, KIND)) && COMPOSING.contains(nameOf(entry));
    }

    /** Whether a line gives the plan a new version, at the same instant and in the unit of the state entered. */
    private static boolean isVersionOf(Map<String, Object> entered, Map<String, Object> line) {
        return "history.instance".equals(text(line, KIND)) && text(line, "at").equals(text(entered, "at"))
                && text(line, NODE_ID).equals(parentOf(entered) + "/" + PLAN);
    }

    /** Whether the engine can wait in the state of a node: for a job, for a model or for the operator. */
    static boolean canWait(Map<String, Object> node) {
        return WAITING_KINDS.contains(stateOf(node).kind());
    }

    private static List<String> next(String name, @Nullable String outcome) {
        var state = STATES.get(name);
        return state == null ? List.of() : state.exits().getOrDefault(outcome == null ? NO_WORD : outcome, List.of());
    }

    private static State stateOf(Map<String, Object> node) {
        return Objects.requireNonNull(STATES.get(nameOf(node)), nameOf(node));
    }

    /** Whether the engine has a unit of this name. */
    static boolean hasUnit(String unit) {
        return ENTRIES.containsKey(unit);
    }

    private static Stream<String> statesOf(String unit) {
        return STATES.entrySet().stream().filter(state -> unit.equals(state.getValue().unit())).map(Map.Entry::getKey);
    }

    /** What a node of a state is for the clients ({@code ProcessNode}): the engine's kind is not on the wire. */
    private static String kindOf(String name, State state) {
        return switch (state.kind()) {
            case CALL -> state.detail().startsWith("phase-") ? "phase" : "sub_workflow";
            case MODEL -> "tasks";
            case OPERATOR_WAIT -> "waits";
            case JOB, COMPOSITE_JOB -> onlyWaits(name.substring(name.indexOf('.') + 1)) ? "waits" : JOB;
            default -> STATE;
        };
    }

    private static boolean onlyWaits(String job) {
        return WAITING_JOBS.contains(job) || job.endsWith("-wait")
                || job.startsWith("await-") && !"await-build".equals(job);
    }

    /** Whether a node is a part of the plan and not one its composition left out. */
    static boolean isPart(Map<String, Object> node) {
        return !"not_in_plan".equals(text(node, STATE));
    }

    private static String nameOf(Map<String, Object> node) {
        var id = text(node, NODE_ID);
        return id.substring(id.lastIndexOf('/') + 1);
    }

    private static String parentOf(Map<String, Object> node) {
        var id = text(node, NODE_ID);
        return id.contains("/") ? id.substring(0, id.lastIndexOf('/')) : "";
    }

    private static Map<String, State> read() {
        var states = new LinkedHashMap<String, State>();
        var unit = "";
        for (var line : lines()) {
            var cells = line.split(" \\| ", -1);
            if (line.startsWith("unit ")) {
                unit = cells[0].substring("unit ".length());
                ENTRIES.put(unit, List.of(cells[1].split(" ")));
            } else {
                var what = cells[1].split(" ", 2);
                states.put(cells[0], new State(unit, what[0], what.length > 1 ? what[1] : "", exits(cells[2])));
            }
        }
        return states;
    }

    private static Map<String, List<String>> exits(String text) {
        var exits = new LinkedHashMap<String, List<String>>();
        for (var exit : text.split(" ; ")) {
            var arrow = exit.indexOf('>');
            exits.put(exit.substring(0, arrow), List.of(exit.substring(arrow + 1).split(",")));
        }
        return exits;
    }

    private static List<String> lines() {
        try (var stream = Objects.requireNonNull(
                     EngineCatalogue.class.getResourceAsStream("/engine-state-catalogue.txt"))) {
            return new String(stream.readAllBytes(), StandardCharsets.UTF_8).lines()
                    .filter(line -> !line.isBlank() && !line.startsWith("#")).toList();
        } catch (IOException e) {
            throw new UncheckedIOException("the list of the engine's states", e);
        }
    }
}
