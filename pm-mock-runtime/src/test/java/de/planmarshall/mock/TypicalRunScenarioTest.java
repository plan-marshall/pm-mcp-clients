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

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;


import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import de.planmarshall.api.http.HttpRequest;
import de.planmarshall.api.http.UnixSocketHttpClient;
import de.planmarshall.api.json.JsonTree;
import de.planmarshall.api.process.ProcessTree;

/**
 * The scenario {@code typical-run}: one large plan at the depth and the length of a real one, in the states a design is
 * judged by. Its answers are checked against each other, because a design drawn from figures that contradict each other
 * proves nothing.
 */
@DisplayName("TypicalRunScenario")
@EnabledOnOs({OS.MAC, OS.LINUX})
@EnableGeneratorController
class TypicalRunScenarioTest {

    private static final String PLAN = "offline-queue";
    private static final String PLAN_PATH = "/api/v1/plans/" + PLAN;
    private static final String EPIC_PATH = "/api/v1/epics/offline-bookings";
    private static final List<String> STATES = List.of("execute.early", "execute.build-running",
            "decision.while-build-runs", "finalize.concurrent-wait", "plan.paused", "loop-back.third", "machine.slept",
            "plan.held", "merge.mutex", "ended.merged", "ended.handed-back", "time.unmeasured");
    private static final Set<String> ENDED = Set.of("ended.merged", "ended.handed-back", "time.unmeasured");
    private static final Set<String> GROUPS = Set.of("operator", "paused", "asleep", "models", "build", "external",
            "other_work", "runtime");
    /** Why a composition leaves a part of its template out, in the engine's words. */
    private static final Set<String> PRUNE_REASONS = Set.of("posture", "provider_unconfigured", "local_only", "land_lane",
            "adopt", "other_lane", "merge_by_operator", "plan_default", "returned", "handed_back", "empty_harvest",
            "no_code_delta", "no_production_delta");

    private static final Map<String, Answers> SERVED = new LinkedHashMap<>();
    /** The state the epic's process and the epic itself answer, in this order. */
    private static final Map<String, List<String>> EPIC_STATES = new LinkedHashMap<>();

    /** What the mock answers about the large plan in one state. */
    private record Answers(Map<String, Object> plan, Map<String, Object> process, Map<String, Object> timeline,
    Map<String, Object> needsOperator, Map<String, Object> project, @Nullable Map<String, Object> completion) {

        Map<String, Object> time() {
            return child(plan, "time");
        }
    }

    @BeforeAll
    static void readEveryState() throws Exception {
        SERVED.clear();
        EPIC_STATES.clear();
        try (var runtime = MockRuntime.start("typical-run")) {
            for (var state : STATES) {
                runtime.goToState(state);
                SERVED.put(state, new Answers(get(runtime, PLAN_PATH), get(runtime, PLAN_PATH + "/process"),
                        get(runtime, PLAN_PATH + "/timeline"), get(runtime, "/api/v1/machine/needs-operator"),
                        get(runtime, "/api/v1/projects/ferry-booking"),
                        ENDED.contains(state) ? get(runtime, PLAN_PATH + "/completion") : null));
                EPIC_STATES.put(state, List.of(text(get(runtime, EPIC_PATH + "/process"), "state"),
                        text(get(runtime, EPIC_PATH), "state")));
            }
        }
    }

    static Stream<String> states() {
        return STATES.stream();
    }

    private static Answers served(String state) {
        return Objects.requireNonNull(SERVED.get(state), state);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("states")
    @DisplayName("The parts of the time add up to the whole, for the plan and for each phase")
    void partsAddUp(String state) {
        var time = served(state).time();

        assertAll(
                () -> assertEquals(List.of(), partsThatDoNotAddUp(time)),
                () -> assertEquals(List.of(), phasesThatDoNotAddUp(time)));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("states")
    @DisplayName("Every open wait has its node in the process and its entry in the timeline")
    void openWaitsAreShown(String state) {
        assertEquals(List.of(), openWaitsNotShown(served(state)));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("states")
    @DisplayName("Every state name of the process is one of the engine's catalogue")
    void statesAreOfTheCatalogue(String state) throws Exception {
        assertEquals(List.of(), statesOutsideTheCatalogue(served(state).process()));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("states")
    @DisplayName("What the plan leaves out stands after its process, with the reason and the unit it belongs to")
    void leftOutPartsStandLast(String state) {
        assertEquals(List.of(), leftOutPartsThatStandWrong(served(state).process()));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("states")
    @DisplayName("The figures of the plan, its process, its row, its bounds and what waits for the operator agree")
    void figuresAgree(String state) {
        assertEquals(List.of(), figuresThatDisagree(served(state)));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("states")
    @DisplayName("The epic answers one state in both places: it runs while a plan of it waits for the operator")
    void epicHasOneState(String state) {
        assertEquals(List.of("running", "running"), EPIC_STATES.get(state));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("states")
    @DisplayName("The process decodes with the contract's codec")
    void processDecodes(String state) throws Exception {
        var tree = ProcessTree.fromMap(served(state).process());

        assertAll(
                () -> assertEquals(PLAN, tree.planId()),
                () -> assertEquals(ENDED.contains(state), tree.currentPositionPath().isEmpty()));
    }

    @Test
    @DisplayName("The plan has the size of a real one")
    void sizeOfARealPlan() {
        var ended = served("ended.merged");
        var tasks = tasksOfThePlan(ended.process());
        var fromLoopBacks = tasks.stream().filter(task -> !"plan".equals(text(task, "origin"))).count();
        var hours = seconds(ended.time(), "total_seconds") / 3600;

        assertAll(
                () -> assertEquals(45, tasks.size(), "tasks"),
                () -> assertEquals(30, fromLoopBacks, "tasks of loop-backs"),
                () -> assertEquals(8, tasks.stream().map(task -> text(task, "deliverable")).distinct().count()),
                () -> assertEquals(10, seconds(node(ended.process(), "phases.finalize"), "run_count")),
                () -> assertEquals(9, seconds(node(ended.process(), "phases.execute-reentry"), "run_count")),
                () -> assertTrue(hours >= 29 && hours <= 33, "about thirty hours, but " + hours),
                () -> assertTrue(nodes(ended.process()).size() > 500, "hundreds of nodes"));
    }

    @Test
    @DisplayName("Each state shows what it is named for")
    void statesShowTheirSubject() {
        assertAll(
                () -> assertEquals(List.of("models"), openGroups("execute.early")),
                () -> assertEquals(List.of("build"), openGroups("execute.build-running")),
                () -> assertEquals(List.of("operator", "build"), openGroups("decision.while-build-runs")),
                () -> assertEquals(List.of("external", "external", "external", "external"),
                        openGroups("finalize.concurrent-wait")),
                () -> assertEquals("paused", openGroups("plan.paused").getFirst()),
                () -> assertEquals(3, seconds(node(served("loop-back.third").process(), "phases.execute-reentry"),
                        "current_run")),
                () -> assertTrue(split(served("machine.slept").time()).get("asleep") > 6 * 3600L),
                () -> assertEquals(List.of("operator"), openGroups("plan.held")),
                () -> assertEquals(List.of("other_work"), openGroups("merge.mutex")),
                () -> assertEquals("merged", text(child(served("ended.merged").process(), "ended"), "outcome")),
                () -> assertEquals("handed_back", text(child(served("ended.handed-back").process(), "ended"), "outcome")),
                () -> assertFalse(split(served("time.unmeasured").time()).containsKey("asleep")),
                () -> assertTrue(children(served("time.unmeasured").time(), "split").stream()
                        .anyMatch(part -> Boolean.TRUE.equals(part.get("unmeasured")))));
    }

    /** A check that never fails proves nothing: each one is shown a fault planted into the served answers. */
    @Nested
    @DisplayName("Each check finds a planted fault")
    class PlantedFaults {

        private final int fault = Generators.integers(1, 3600).next();

        @Test
        @DisplayName("a part of the split that is too long")
        void split() {
            var time = copy(served("finalize.concurrent-wait").time());
            lengthen(children(time, "split").getFirst());

            assertEquals(List.of("split is " + fault + " s off"), partsThatDoNotAddUp(time));
        }

        @Test
        @DisplayName("a part of a phase that is too long")
        void phase() {
            var time = copy(served("finalize.concurrent-wait").time());
            lengthen(children(children(time, "phases").getFirst(), "split").getFirst());

            assertEquals(List.of("phase init is " + fault + " s off"), phasesThatDoNotAddUp(time));
        }

        @Test
        @DisplayName("an open wait without an entry in the timeline")
        void waitWithoutEntry() {
            var answers = served("merge.mutex");
            var timeline = copy(answers.timeline());
            timeline.put("entries", children(timeline, "entries").stream()
                    .filter(entry -> !"wait".equals(text(entry, "kind"))).toList());

            assertEquals(List.of("merge_mutex has no open entry in the timeline"),
                    openWaitsNotShown(new Answers(answers.plan(), answers.process(), timeline, answers.needsOperator(),
                            answers.project(), null)));
        }

        @Test
        @DisplayName("an open wait without a node in the process")
        void waitWithoutNode() {
            var answers = served("merge.mutex");
            var process = copy(answers.process());
            process.put("nodes", List.of());

            assertEquals(List.of("merge_mutex has no node phases.finalize/finalize.merge-lease"),
                    openWaitsNotShown(new Answers(answers.plan(), process, answers.timeline(), answers.needsOperator(),
                            answers.project(), null)));
        }

        @Test
        @DisplayName("a state the engine does not have")
        void unknownState() throws Exception {
            var process = copy(served("execute.early").process());
            var invented = Generators.letterStrings(5, 12).next() + ".invented";
            children(process, "nodes").getFirst().put("node_id", invented);

            assertEquals(List.of(invented), statesOutsideTheCatalogue(process));
        }

        @Test
        @DisplayName("a part left out for a reason the engine does not have")
        void unknownReason() {
            var process = copy(served("execute.early").process());
            var part = children(process, "nodes").getLast();
            part.put("prune_reason", Generators.letterStrings(5, 12).next() + "-invented");

            assertEquals(List.of(text(part, "node_id")), leftOutPartsThatStandWrong(process));
        }

        @Test
        @DisplayName("a duration of the process that is not the plan's")
        void disagreement() {
            var answers = served("execute.early");
            var process = copy(answers.process());
            process.put("duration_seconds", seconds(process, "duration_seconds") + fault);

            assertEquals(List.of("the process and the plan differ in the duration"),
                    figuresThatDisagree(new Answers(answers.plan(), process, answers.timeline(), answers.needsOperator(),
                            answers.project(), null)));
        }

        @Test
        @DisplayName("a row that counts more tasks done than the process shows")
        void doneTasks() {
            var answers = served("execute.early");
            var project = copy(answers.project());
            var row = children(project, "plans").stream().filter(plan -> PLAN.equals(text(plan, "plan_id")))
                    .findFirst().orElseThrow();
            row.put("tasks_done", 2 + fault);

            assertEquals(List.of("the row counts %d of 15 tasks, the process 2 of 15".formatted(2 + fault)),
                    figuresThatDisagree(new Answers(answers.plan(), answers.process(), answers.timeline(),
                            answers.needsOperator(), project, null)));
        }

        @Test
        @DisplayName("a counter that misses a loop-back")
        void missedLoopBack() {
            var answers = served("plan.paused");
            var plan = copy(answers.plan());
            var counter = children(child(plan, "bounds"), "counters").stream()
                    .filter(entry -> "remediation.ci-failure.fix".equals(text(entry, "counter")))
                    .findFirst().orElseThrow();
            counter.put("value", 1 + fault);

            assertEquals(List.of("the counters hold %d loop-backs, the process 1".formatted(1 + fault)),
                    figuresThatDisagree(new Answers(plan, answers.process(), answers.timeline(),
                            answers.needsOperator(), answers.project(), null)));
        }

        private void lengthen(Map<String, Object> part) {
            part.put("seconds", seconds(part, "seconds") + fault);
        }
    }

    private static List<String> partsThatDoNotAddUp(Map<String, Object> time) {
        var found = new ArrayList<String>();
        var off = sum(time) - seconds(time, "total_seconds");
        if (off != 0) {
            found.add("split is " + off + " s off");
        }
        var groups = children(time, "split").stream().map(part -> text(part, "group")).toList();
        if (!GROUPS.containsAll(groups) || new HashSet<>(groups).size() != groups.size()) {
            found.add("groups " + groups);
        }
        return found;
    }

    private static List<String> phasesThatDoNotAddUp(Map<String, Object> time) {
        return children(time, "phases").stream()
                .filter(phase -> sum(phase) != seconds(phase, "total_seconds"))
                .map(phase -> "phase " + text(phase, "phase") + " is " + (sum(phase) - seconds(phase, "total_seconds"))
                        + " s off")
                .toList();
    }

    private static List<String> openWaitsNotShown(Answers answers) {
        var found = new ArrayList<String>();
        var nodeIds = nodes(answers.process()).stream().map(node -> text(node, "node_id")).collect(Collectors.toSet());
        var open = children(answers.timeline(), "entries").stream()
                .filter(entry -> "wait".equals(text(entry, "kind")) && Boolean.TRUE.equals(entry.get("open"))).toList();
        var waits = openWaits(answers.time());
        for (var wait : waits) {
            var reason = text(wait, "reason");
            var entries = open.stream().filter(entry -> reason.equals(text(entry, "reason"))
                    && text(wait, "since").equals(text(entry, "at"))).toList();
            if (entries.isEmpty()) {
                found.add(reason + " has no open entry in the timeline");
            }
            entries.stream().map(entry -> text(entry, "node_id")).filter(id -> !nodeIds.contains(id)).distinct()
                    .forEach(id -> found.add(reason + " has no node " + id));
        }
        if (found.isEmpty() && open.size() != waits.size()) {
            found.add(open.size() + " open entries for " + waits.size() + " open waits");
        }
        return found;
    }

    private static List<String> statesOutsideTheCatalogue(Map<String, Object> process) throws IOException {
        var catalogue = catalogue();
        return nodes(process).stream().map(node -> text(node, "node_id"))
                .map(id -> id.substring(id.lastIndexOf('/') + 1)).distinct()
                .filter(name -> !catalogue.contains(name)
                        && !catalogue.contains(name.replaceFirst("^remediation-[a-z]+\\.", "remediation.")))
                .toList();
    }

    /** The engine lists what it left out behind the root's own states and by the bare name of each part. */
    private static List<String> leftOutPartsThatStandWrong(Map<String, Object> process) {
        var leftOut = nodes(process).stream().filter(node -> "not_in_plan".equals(text(node, "state"))).toList();
        var roots = children(process, "nodes");
        if (leftOut.isEmpty() || !leftOut.equals(roots.subList(Math.max(0, roots.size() - leftOut.size()), roots.size()))) {
            return List.of("the parts left out are not the last ones of the root");
        }
        return leftOut.stream()
                .filter(node -> !PRUNE_REASONS.contains(text(node, "prune_reason")) || !node.containsKey("unit"))
                .map(node -> text(node, "node_id")).toList();
    }

    private static List<String> figuresThatDisagree(Answers answers) {
        var found = new ArrayList<String>();
        var time = answers.time();
        if (seconds(answers.process(), "duration_seconds") != seconds(time, "total_seconds")) {
            found.add("the process and the plan differ in the duration");
        }
        var jobsOfProcess = nodes(answers.process()).stream().filter(node -> node.containsKey("leaf_job"))
                .map(node -> child(node, "leaf_job")).filter(job -> !job.containsKey("outcome"))
                .map(job -> text(job, "job_id")).collect(Collectors.toSet());
        // An ended plan has no bounds, because nothing of it runs against one.
        var bounds = answers.plan().containsKey("bounds") ? child(answers.plan(), "bounds") : Map.<String, Object>of();
        var jobsOfBounds = children(bounds, "running_jobs").stream()
                .map(job -> text(job, "job_id")).collect(Collectors.toSet());
        if (!jobsOfProcess.equals(jobsOfBounds)) {
            found.add("running jobs " + jobsOfProcess + " and " + jobsOfBounds);
        }
        var completion = answers.completion();
        if (completion != null) {
            if (!completion.containsKey("time")) {
                found.add("the completion report carries no time");
            } else if (!children(time, "split").equals(children(child(completion, "time"), "split"))) {
                found.add("the completion report and the plan differ in the split");
            }
            if (seconds(completion, "duration_seconds") != seconds(time, "total_seconds")) {
                found.add("the completion report and the plan differ in the duration");
            }
            return found;
        }
        var row = children(answers.project(), "plans").stream()
                .filter(plan -> PLAN.equals(text(plan, "plan_id"))).findFirst().orElseThrow();
        var now = child(time, "now");
        if (!text(row, "running_since").equals(text(time, "started_at"))
                || !text(child(row, "time"), "state_entered_at").equals(text(now, "entered_at"))) {
            found.add("the row and the plan differ in an instant");
        }
        var tasks = tasksOfThePlan(answers.process());
        var done = tasks.stream().filter(task -> "done".equals(text(task, "status"))).count();
        if (seconds(row, "tasks_done") != done || seconds(row, "tasks_total") != tasks.size()) {
            found.add("the row counts %d of %d tasks, the process %d of %d".formatted(seconds(row, "tasks_done"),
                    seconds(row, "tasks_total"), done, tasks.size()));
        }
        // Each way back from the landing to `execute` is one use of the unit that asked for it.
        var counted = children(bounds, "counters").stream()
                .filter(counter -> text(counter, "counter").startsWith("remediation."))
                .mapToLong(counter -> seconds(counter, "value")).sum();
        var loopBacks = nodes(answers.process()).stream()
                .filter(node -> "phases.execute-reentry".equals(text(node, "node_id")))
                .mapToLong(node -> seconds(node, "run_count")).sum();
        if (counted != loopBacks) {
            found.add("the counters hold %d loop-backs, the process %d".formatted(counted, loopBacks));
        }
        var path = (List<?>) Objects.requireNonNull(answers.process().get("current_position_path"));
        if (!text(now, "node_id").equals(path.getLast())) {
            found.add("the current state " + now.get("node_id") + " does not end the path " + path);
        }
        var asked = openWaits(time).stream().filter(wait -> "operator".equals(text(wait, "group")))
                .map(wait -> text(wait, "since")).toList();
        var shown = children(answers.needsOperator(), "items").stream()
                .filter(item -> item.containsKey("plan") && PLAN.equals(text(child(item, "plan"), "id")))
                .map(item -> text(item, "since")).toList();
        if (!asked.equals(shown)) {
            found.add("the plan waits for the operator since " + asked + ", the list says " + shown);
        }
        return found;
    }

    /** The tasks of the plan and its loop-backs, without the questions the engine asks a model on its own. */
    private static List<Map<String, Object>> tasksOfThePlan(Map<String, Object> process) {
        return nodes(process).stream().flatMap(node -> children(node, "leaf_tasks").stream())
                .filter(task -> text(task, "task_id").startsWith("TASK-")).toList();
    }

    private static List<String> openGroups(String state) {
        return openWaits(served(state).time()).stream().map(wait -> text(wait, "group")).toList();
    }

    private static List<Map<String, Object>> openWaits(Map<String, Object> time) {
        return time.containsKey("now") ? children(child(time, "now"), "waits") : List.of();
    }

    private static Map<String, Long> split(Map<String, Object> time) {
        return children(time, "split").stream().filter(part -> part.containsKey("seconds"))
                .collect(Collectors.toMap(part -> text(part, "group"), part -> seconds(part, "seconds")));
    }

    private static long sum(Map<String, Object> divided) {
        return split(divided).values().stream().mapToLong(Long::longValue).sum();
    }

    private static List<Map<String, Object>> nodes(Map<String, Object> process) {
        var found = new ArrayList<Map<String, Object>>();
        collect(children(process, "nodes"), found);
        return found;
    }

    private static void collect(List<Map<String, Object>> level, List<Map<String, Object>> found) {
        for (var node : level) {
            found.add(node);
            collect(children(node, "sub_nodes"), found);
        }
    }

    private static Map<String, Object> node(Map<String, Object> process, String id) {
        return nodes(process).stream().filter(node -> id.equals(text(node, "node_id"))).findFirst().orElseThrow();
    }

    private static Set<String> catalogue() throws IOException {
        try (var stream = Objects.requireNonNull(
                TypicalRunScenarioTest.class.getResourceAsStream("/engine-state-catalogue.txt"))) {
            return new String(stream.readAllBytes(), StandardCharsets.UTF_8).lines()
                    .filter(line -> !line.startsWith("#")).collect(Collectors.toSet());
        }
    }

    private static Map<String, Object> copy(Map<String, Object> tree) {
        try {
            return object(JsonTree.parse(JsonTree.write(tree)));
        } catch (IOException e) {
            throw new AssertionError("a served answer is no JSON", e);
        }
    }

    private static Map<String, Object> child(Map<String, Object> parent, String name) {
        return object(parent.get(name));
    }

    private static List<Map<String, Object>> children(Map<String, Object> parent, String name) {
        return parent.get(name) instanceof List<?> list
                ? list.stream().map(TypicalRunScenarioTest::object).toList()
                : List.of();
    }

    @SuppressWarnings("unchecked") // a JSON object has text keys, and the tests change the copy in place
    private static Map<String, Object> object(@Nullable Object tree) {
        return (Map<String, Object>) Objects.requireNonNull(tree, "a JSON object");
    }

    private static String text(Map<String, Object> object, String name) {
        return Objects.requireNonNull(JsonTree.string(object, name), name);
    }

    private static long seconds(Map<String, Object> object, String name) {
        return Objects.requireNonNull(JsonTree.number(object, name), name).longValue();
    }

    private static Map<String, Object> get(MockRuntime runtime, String path) throws Exception {
        var response = new UnixSocketHttpClient(runtime.socketPath())
                .send(HttpRequest.get(path).withHeader("Authorization", "Bearer " + runtime.token()));
        assertEquals(200, response.status(), path + " in " + runtime.currentStateName() + ": " + response.bodyText());
        return object(JsonTree.parse(response.bodyText()));
    }
}
