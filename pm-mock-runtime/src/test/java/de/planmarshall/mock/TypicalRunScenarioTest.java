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

import static de.planmarshall.mock.TypicalRunAnswers.EPIC;
import static de.planmarshall.mock.TypicalRunAnswers.EPIC_PROCESS;
import static de.planmarshall.mock.TypicalRunAnswers.NEEDS_OPERATOR;
import static de.planmarshall.mock.TypicalRunAnswers.NODE_ID;
import static de.planmarshall.mock.TypicalRunAnswers.PLAN;
import static de.planmarshall.mock.TypicalRunAnswers.REPORTS;
import static de.planmarshall.mock.TypicalRunAnswers.SPLIT;
import static de.planmarshall.mock.TypicalRunAnswers.STATES;
import static de.planmarshall.mock.TypicalRunAnswers.TIME;
import static de.planmarshall.mock.TypicalRunAnswers.TIMELINE;
import static de.planmarshall.mock.TypicalRunAnswers.UNMEASURED;
import static de.planmarshall.mock.TypicalRunAnswers.child;
import static de.planmarshall.mock.TypicalRunAnswers.children;
import static de.planmarshall.mock.TypicalRunAnswers.duration;
import static de.planmarshall.mock.TypicalRunAnswers.links;
import static de.planmarshall.mock.TypicalRunAnswers.node;
import static de.planmarshall.mock.TypicalRunAnswers.nodes;
import static de.planmarshall.mock.TypicalRunAnswers.openWaits;
import static de.planmarshall.mock.TypicalRunAnswers.plan;
import static de.planmarshall.mock.TypicalRunAnswers.process;
import static de.planmarshall.mock.TypicalRunAnswers.report;
import static de.planmarshall.mock.TypicalRunAnswers.seconds;
import static de.planmarshall.mock.TypicalRunAnswers.split;
import static de.planmarshall.mock.TypicalRunAnswers.sum;
import static de.planmarshall.mock.TypicalRunAnswers.tasksOfThePlan;
import static de.planmarshall.mock.TypicalRunAnswers.text;
import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;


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
import de.planmarshall.api.process.ProcessTree;
import de.planmarshall.mock.TypicalRunAnswers.Answers;

/**
 * The scenario {@code typical-run}: one large plan at the depth and the length of a real one, in the states a design is
 * judged by. It is checked against the engine's own list of states and against itself, because a design drawn from a
 * run the engine cannot take proves nothing.
 */
@DisplayName("TypicalRunScenario")
@EnabledOnOs({OS.MAC, OS.LINUX})
@EnableGeneratorController
class TypicalRunScenarioTest {

    private static final String EARLY = "execute.early";
    private static final String BUILD_RUNS_BESIDE = "decision.while-build-runs";
    private static final String CHECKS = "finalize.concurrent-wait";
    private static final String MERGED = "ended.merged";
    private static final String MUTEX = "merge.mutex";
    private static final String EXTERNAL = "external";
    private static final String OPERATOR = "operator";
    private static final String PAUSED = "paused";
    private static final String BUILD = "build";
    private static final String KIND = "kind";
    private static final String LANDING = "phases.finalize";
    private static final String NODES = "nodes";
    private static final String RUNNING = "running";
    private static final String ENTRIES = "entries";
    private static final String STATE = "state";
    private static final String OUTCOME = "outcome";
    private static final String PHASES = "phases";
    private static final String TOTAL = "total_seconds";
    private static final String RUN_COUNT = "run_count";
    private static final String REASON = "reason";
    private static final String LEAF_TASKS = "leaf_tasks";
    private static final String NOW = "now";

    /** The groups a time is divided into. What nobody recorded is none of them. */
    private static final Set<String> GROUPS = Set.of("asleep", OPERATOR, PAUSED, EXTERNAL, BUILD, "other_work",
            "models", "runtime");
    /** What stops a plan wherever it stands. Every other wait is one of the state the plan stands in. */
    private static final Set<String> IN_ANY_STATE = Set.of("asleep", PAUSED, "integrity_hold");

    /** What the plan leaves out from its start: what it was set to go without, and the variants it does not take. */
    private static final List<String> LEFT_OUT = """
            finalize.land-files plan_default phase-6-finalize
            finalize.adr-propose posture phase-6-finalize
            finalize.adr-author posture phase-6-finalize
            finalize.plan-retrospective posture phase-6-finalize
            outline.review plan_default phase-3-outline
            phases.ask/ask.every-phase plan_default ask.every-phase
            phases.ask/ask.key-points plan_default ask.key-points
            plan.order-tasks/method.tests-after plan_default method.tests-after
            """.lines().toList();
    /** What it leaves out besides once its outline stands: the parts of the ways it did not take. */
    private static final List<String> OTHER_LANE = """
            phases.execute-land other_lane plan
            phases.finalize-adopt other_lane plan
            phases.outline-light other_lane plan
            phases.outline-rework-light other_lane plan
            phases.plan-light other_lane plan
            phases.execute-light other_lane plan
            phases.execute-reentry-light other_lane plan
            phases.sanity-check-light other_lane plan
            phases.finalize-light other_lane plan
            phases.ask-light other_lane plan
            phases.route-light other_lane plan
            outline.light other_lane phase-3-outline
            outline.light-gate other_lane phase-3-outline
            execute.land other_lane phase-5-execute
            finalize.adopt-pr other_lane phase-6-finalize
            finalize.adopt-blocked other_lane phase-6-finalize
            """.lines().toList();

    private static final Map<String, Answers> BY_STATE = new LinkedHashMap<>();

    @BeforeAll
    static void readEveryState() throws Exception {
        BY_STATE.clear();
        BY_STATE.putAll(TypicalRunAnswers.readEveryState());
    }

    static Stream<String> states() {
        return STATES.stream();
    }

    static Stream<String> endedStates() {
        return STATES.stream().filter(state -> served(state).byPath().containsKey(report(PLAN)));
    }

    private static Answers served(String state) {
        return Objects.requireNonNull(BY_STATE.get(state), state);
    }

    @Test
    @DisplayName("The scenario has every state the design is judged by")
    void statesOfTheDesign() {
        var judgedBy = List.of("execute.early", "execute.build-running", "decision.while-build-runs",
                "finalize.concurrent-wait", "plan.paused", "plan.paused-with-question", "loop-back.third",
                "machine.slept", "plan.held", "merge.mutex", "ended.merged", "ended.handed-back", "time.unmeasured",
                "time.unmeasured-running");

        assertEquals(List.of(), judgedBy.stream().filter(state -> !STATES.contains(state)).toList());
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("states")
    @DisplayName("Every address a client can follow answers, those of a deleted plan and those an answer names too")
    void everyAddressAnswers(String state) {
        assertEquals(List.of(), served(state).unanswered());
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("states")
    @DisplayName("The parts of the time add up to the whole and to each phase, for every plan and every report")
    void partsAddUp(String state) {
        assertEquals(List.of(), partsThatDoNotAddUp(served(state)));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("states")
    @DisplayName("Every open wait has its open node in the process of its plan and its entry in the timeline")
    void openWaitsAreShown(String state) {
        assertEquals(List.of(), openWaitsNotShown(served(state)));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("states")
    @DisplayName("The timeline names the phase of each step, the worker of each attempt and each version of the plan")
    void timelineIsWrittenAsByTheEngine(String state) {
        assertEquals(List.of(), EngineCatalogue.writtenOtherwise(served(state).get(TIMELINE)));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("states")
    @DisplayName("The timeline names no other page, because the scenario has one")
    void timelineHasOnePage(String state) {
        var timeline = served(state).get(TIMELINE);

        assertAll(
                () -> assertEquals(1, seconds(timeline, "page")),
                () -> assertEquals(1, seconds(timeline, "total_pages")),
                () -> assertEquals(false, timeline.get("has_newer")),
                () -> assertEquals(false, timeline.get("has_older")));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("states")
    @DisplayName("Every state of every process is one of the engine's, in its unit, with its kind, outcomes and roles")
    void statesAreOfTheCatalogue(String state) {
        var answers = served(state);
        var process = answers.get(process(PLAN));
        var leftOut = leftOut(process).stream().map(part -> part.split(" ")[0]).collect(Collectors.toSet());

        assertAll(
                () -> assertEquals(List.of(), ofEveryPlan(answers, EngineCatalogue::strangers)),
                () -> assertEquals(List.of(), EngineCatalogue.incomplete(process, leftOut)));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("states")
    @DisplayName("Every plan goes from state to state as the engine does")
    void stepsFollowTheCatalogue(String state) {
        var answers = served(state);

        assertAll(
                () -> assertEquals(List.of(), ofEveryPlan(answers, EngineCatalogue::lostPassages)),
                () -> assertEquals(List.of(), EngineCatalogue.lostSteps(answers.get(TIMELINE))));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("states")
    @DisplayName("What the plan leaves out stands behind its process, with the reason and the unit it belongs to")
    void leftOutPartsStandLast(String state) {
        var expected = "plan.paused-with-question".equals(state) ? LEFT_OUT
                : Stream.concat(LEFT_OUT.stream(), OTHER_LANE.stream()).toList();

        assertEquals(expected, leftOut(served(state).get(process(PLAN))));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("states")
    @DisplayName("The epic answers one state in both places: it runs while a plan of it waits for the operator")
    void epicHasOneState(String state) {
        assertEquals(List.of(RUNNING, RUNNING), statesOfTheEpic(served(state)));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("states")
    @DisplayName("Every plan that has ended has its report, and the report opens how the plan went")
    void endedPlansAreReported(String state) {
        var answers = served(state);
        var ended = answers.plans().stream().filter(id -> !answers.rows().containsKey(id));

        assertEquals(ended.map(TypicalRunAnswers::report).sorted().toList(), openedByReports(answers));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("states")
    @DisplayName("The process decodes with the contract's codec")
    void processDecodes(String state) throws Exception {
        assertEquals(List.of(), decodedOtherwise(served(state).get(process(PLAN))));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("endedStates")
    @DisplayName("The last run of finalize leaves by the way the plan ended")
    void finalizeLeavesAsThePlanEnded(String state) {
        assertEquals(List.of(), endThatDiffers(served(state).get(process(PLAN))));
    }

    @Test
    @DisplayName("The plan has the size of a real one")
    void sizeOfARealPlan() {
        var process = served(MERGED).get(process(PLAN));
        var origins = tasksOfThePlan(process).stream()
                .collect(Collectors.groupingBy(task -> text(task, "origin").split(" ")[0], Collectors.counting()));
        var deliverables = tasksOfThePlan(process).stream().map(task -> text(task, "deliverable")).distinct().count();
        var hours = duration(served(MERGED).time(PLAN), TOTAL).toHours();

        assertAll(
                () -> assertEquals(Map.of("plan", 15L, BUILD, 1L, "round", 29L), origins, "45 tasks by their origin"),
                () -> assertEquals(8, deliverables, "deliverables"),
                () -> assertEquals(7, runsOfTheLanding(process, ""), "runs of the landing"),
                () -> assertEquals(10, runsOfTheLanding(process, "/finalize.concurrent-wait"), "rounds of the checks"),
                () -> assertEquals(3, runsOfTheLanding(process, "/finalize.remediate-ci"), "failed checks"),
                () -> assertEquals(3, runsOfTheLanding(process, "/finalize.remediate-review"), "review comments"),
                () -> assertEquals(3, runsOfTheLanding(process, "/finalize.remediate-analysis"), "analysis findings"),
                () -> assertEquals(1, runsOfTheLanding(process, "/finalize.merge-queue-exit"), "exits from the queue"),
                () -> assertEquals(6, seconds(node(process, "phases.execute-reentry"), RUN_COUNT), "loop-backs"),
                () -> assertTrue(hours >= 29 && hours <= 33, "about thirty hours, but " + hours),
                () -> assertTrue(nodes(process).size() > 500, "hundreds of nodes"));
    }

    @Test
    @DisplayName("Each state shows what it is named for")
    void statesShowTheirSubject() {
        var external = List.of(EXTERNAL, EXTERNAL, EXTERNAL, EXTERNAL);
        var thirdLoopBack = node(served("loop-back.third").get(process(PLAN)), "phases.execute-reentry");
        var ordinary = split(served("time.unmeasured").time(PLAN));

        assertAll(
                () -> assertEquals(List.of("models"), openGroups(EARLY)),
                () -> assertEquals(List.of(BUILD), openGroups("execute.build-running")),
                () -> assertEquals(List.of(OPERATOR), openGroups(BUILD_RUNS_BESIDE)),
                () -> assertEquals(List.of(BUILD), kindsOfRunningJobs(BUILD_RUNS_BESIDE)),
                () -> assertEquals(external, openGroups(CHECKS)),
                () -> assertEquals(behind(PAUSED, external), openGroups("plan.paused"), "what ends is not seen yet"),
                () -> assertEquals(List.of(OPERATOR, PAUSED), openGroups("plan.paused-with-question")),
                () -> assertEquals(3, seconds(thirdLoopBack, "current_run")),
                () -> assertTrue(split(served("machine.slept").time(PLAN)).get("asleep").toHours() >= 6),
                () -> assertEquals("integrity_hold", firstReason("plan.held")),
                () -> assertEquals(behind(OPERATOR, external), openGroups("plan.held"), "nor while a hold stands"),
                () -> assertEquals("merge_mutex", firstReason(MUTEX)),
                () -> assertEquals("merged", outcomeOf(MERGED)),
                () -> assertEquals("handed_back", outcomeOf("ended.handed-back")),
                () -> assertTrue(ordinary.getOrDefault(UNMEASURED, Duration.ZERO).toHours() >= 3,
                        "not measured: " + ordinary),
                () -> assertEquals(List.of(), openGroups("time.unmeasured-running"), "no wait names what nobody recorded"),
                () -> assertEquals(Boolean.TRUE,
                        child(served("time.unmeasured-running").time(PLAN), NOW).get(UNMEASURED)));
    }

    /** A check that never fails proves nothing: each one is shown a fault planted into the served answers. */
    @Nested
    @DisplayName("Each check finds a planted fault")
    class PlantedFaults {

        private final int fault = Generators.integers(1, 3600).next();
        private final Duration tooLong = Duration.ofSeconds(fault);
        private final String invented = Generators.letterStrings(5, 12).next() + ".invented";

        @Test
        @DisplayName("an address an answer names: of what waits, of a report, of a task's work and of what is awaited")
        void namedAddress() {
            var named = Stream.of("item", "report", "task", "wait").map(what -> "/api/v1/" + what + "/" + invented)
                    .toList();
            var answers = served(EARLY)
                    .with(NEEDS_OPERATOR, list -> children(list, "items").getFirst().put("link", named.getFirst()))
                    .with(REPORTS, list -> children(list, "items").getFirst().put("detail", named.get(1)))
                    .with(process(PLAN), process -> runningTask(process).put("activity_link", named.get(2)))
                    .with(plan(PLAN), plan -> child(openWaits(child(plan, TIME)).getFirst(), "subject")
                            .put("address", named.getLast()));

            assertEquals(Set.copyOf(named),
                    links(answers).stream().filter(link -> link.endsWith(invented)).collect(Collectors.toSet()));
        }

        @Test
        @DisplayName("a report that opens nothing")
        void reportWithoutItsView() {
            var answers = served(EARLY)
                    .with(REPORTS, list -> children(list, "items").getFirst().remove("detail"));

            assertEquals(List.of("null"), openedByReports(answers));
        }

        @Test
        @DisplayName("a part of the whole that is too long")
        void split() {
            var answers = served(CHECKS).with(plan(PLAN),
                    plan -> lengthen(children(child(plan, TIME), SPLIT).getFirst()));

            assertEquals(List.of("the whole of %s is %s off".formatted(plan(PLAN), tooLong)),
                    partsThatDoNotAddUp(answers));
        }

        @Test
        @DisplayName("a part nobody recorded that stands among the groups, and one without a reason")
        void unmeasured() {
            var group = served(CHECKS).with(plan(PLAN),
                    plan -> children(child(plan, TIME), SPLIT).getFirst().put("group", UNMEASURED));
            var withoutReason = served("time.unmeasured").with(plan(PLAN),
                    plan -> child(child(plan, TIME), UNMEASURED).put("reasons", List.of()));

            assertAll(
                    () -> assertEquals(1, partsThatDoNotAddUp(group).size()),
                    () -> assertEquals(List.of("the whole of " + plan(PLAN) + " does not say what is unmeasured"),
                            partsThatDoNotAddUp(withoutReason)));
        }

        @Test
        @DisplayName("a part of a phase that is too long, in the report of a plan beside the large one")
        void phase() {
            var report = report("conflict-rules");
            var answers = served(MERGED).with(report, ended -> lengthen(
                    children(children(child(ended, TIME), PHASES).getFirst(), SPLIT).getFirst()));

            assertEquals(List.of("the phase init of %s is %s off".formatted(report, tooLong)),
                    partsThatDoNotAddUp(answers));
        }

        @Test
        @DisplayName("a time without its phases")
        void noPhases() {
            var answers = served(EARLY).with(plan(PLAN), plan -> child(plan, TIME).remove(PHASES));

            assertEquals(1, partsThatDoNotAddUp(answers).size());
        }

        @Test
        @DisplayName("an open wait without an entry in the timeline")
        void waitWithoutEntry() {
            var answers = served(MUTEX).with(TIMELINE, timeline -> timeline.put(ENTRIES,
                    children(timeline, ENTRIES).stream().filter(entry -> !entry.containsKey("open")).toList()));

            assertEquals(List.of("merge_mutex has no open entry in the timeline"), openWaitsNotShown(answers));
        }

        @Test
        @DisplayName("an open wait whose node the plan has left")
        void waitAtAClosedNode() {
            var node = "phases.finalize/finalize.merge-lease";
            var answers = served(MUTEX).with(process(PLAN), process -> node(process, node).put(STATE, "done"));

            assertEquals(List.of("merge_mutex of %s stands in %s, no open state that waits".formatted(PLAN, node)),
                    openWaitsNotShown(answers));
        }

        @Test
        @DisplayName("an open wait in a state the engine goes through without waiting")
        void waitBetweenTwoSteps() {
            var answers = served(MUTEX).with(plan(PLAN),
                    plan -> child(child(plan, TIME), NOW).put(NODE_ID, LANDING));

            assertEquals(List.of("merge_mutex of %s stands in %s, no open state that waits".formatted(PLAN, LANDING),
                    "merge_mutex has no open entry in the timeline"), openWaitsNotShown(answers));
        }

        @Test
        @DisplayName("an entry for a wait that is not open")
        void entryWithoutWait() {
            var answers = served(EARLY).with(TIMELINE, timeline -> {
                var entries = new ArrayList<>(children(timeline, ENTRIES));
                entries.add(entries.stream().filter(entry -> entry.containsKey("open")).findFirst().orElseThrow());
                timeline.put(ENTRIES, entries);
            });

            assertEquals(List.of("2 open entries for 1 open waits"), openWaitsNotShown(answers));
        }

        @Test
        @DisplayName("a state the engine does not have")
        void unknownState() {
            var answers = served(EARLY).with(process(PLAN),
                    process -> children(process, NODES).getFirst().put(NODE_ID, invented));

            assertEquals(List.of(invented + " is no state of plan"), ofEveryPlan(answers, EngineCatalogue::strangers));
        }

        @Test
        @DisplayName("an outcome, a kind and a role the state does not have")
        void unknownFacts() {
            var id = "phases.outline/outline.qgate";
            var answers = served(EARLY).with(process(PLAN), process -> {
                var node = node(process, id);
                node.put(OUTCOME, invented);
                node.put(KIND, "job");
                children(node, "leaf_tasks").getFirst().put("role", invented);
            });

            assertEquals(List.of(id + " is served as job", id + " is served done with " + invented,
                    id + " works as " + invented), ofEveryPlan(answers, EngineCatalogue::strangers));
        }

        @Test
        @DisplayName("the states of a unit in another order")
        void otherOrder() {
            var process = served(MERGED).with(process(PLAN), served -> {
                var plan = node(served, "phases.sanity-check/sanity.check");
                plan.put("sub_nodes", children(plan, "sub_nodes").reversed());
            }).get(process(PLAN));

            assertEquals(List.of("phases.sanity-check/sanity.check"), EngineCatalogue.incomplete(process, Set.of())
                    .stream().filter(id -> id.startsWith("phases.sanity-check")).toList());
        }

        @Test
        @DisplayName("an outcome that leads elsewhere than the plan went")
        void wrongWay() {
            var id = "phases.outline/outline.awaiting_answers/decision.open";
            var answers = served(EARLY).with(process(PLAN), process -> node(process, id).put(OUTCOME, "decided"));

            assertEquals(List.of(id + " leaves with decided and nothing follows"),
                    ofEveryPlan(answers, EngineCatalogue::lostPassages));
        }

        @Test
        @DisplayName("a step of the timeline that does not follow")
        void wrongStep() {
            var timeline = served(EARLY).with(TIMELINE, page -> children(page, ENTRIES).stream()
                    .filter(entry -> "history.left".equals(text(entry, KIND))).findFirst().orElseThrow()
                    .put(OUTCOME, invented)).get(TIMELINE);

            assertEquals(1, EngineCatalogue.lostSteps(timeline).size());
        }

        @Test
        @DisplayName("a step in a phase the plan does not have, an attempt without its worker and a version left out")
        void otherEntries() {
            var timeline = served("execute.build-running").with(TIMELINE, page -> {
                first(page, "history.left").put("detail", invented);
                first(page, "queue_attempt").remove("generation_id");
                page.put(ENTRIES, children(page, ENTRIES).stream()
                        .filter(entry -> !"history.instance".equals(text(entry, KIND))).toList());
            }).get(TIMELINE);

            var found = EngineCatalogue.writtenOtherwise(timeline);

            assertAll(
                    () -> assertEquals(3, found.size(), found.toString()),
                    () -> assertEquals("history.left falls into the phase " + invented, found.getFirst()),
                    () -> assertTrue(found.get(1).endsWith("the generation null"), found.get(1)),
                    () -> assertEquals("no new version behind phases.execute/execute.verify-sweep", found.getLast()));
        }

        @Test
        @DisplayName("a process of another plan, and a running one that stands nowhere")
        void otherProcess() throws Exception {
            var other = served(EARLY).with(process(PLAN), process -> process.put("plan_id", invented));
            var nowhere = served(EARLY).with(process(PLAN), process -> process.put("current_position_path", List.of()));

            var decoded = Stream.concat(decodedOtherwise(other.get(process(PLAN))).stream(),
                    decodedOtherwise(nowhere.get(process(PLAN))).stream()).toList();

            assertEquals(List.of("decodes as the plan " + invented, "decodes with the position []"), decoded);
        }

        @Test
        @DisplayName("a part left out for another reason")
        void otherReason() {
            var process = served(EARLY).with(process(PLAN),
                    served -> children(served, NODES).getLast().put("prune_reason", invented)).get(process(PLAN));

            assertEquals("finalize.adopt-blocked %s phase-6-finalize".formatted(invented), leftOut(process).getLast());
        }

        @Test
        @DisplayName("an epic with two states")
        void twoStates() {
            var answers = served(EARLY).with(EPIC, epic -> epic.put(STATE, invented));

            assertEquals(List.of(RUNNING, invented), statesOfTheEpic(answers));
        }

        @Test
        @DisplayName("a landing that leaves otherwise than the plan ended")
        void otherEnd() {
            var process = served(MERGED).with(process(PLAN),
                    served -> node(served, LANDING).put(OUTCOME, "handed_back")).get(process(PLAN));

            assertEquals(List.of("the plan ended merged, its landing handed_back"), endThatDiffers(process));
        }

        private void lengthen(Map<String, Object> part) {
            part.put("seconds", seconds(part, "seconds") + fault);
        }

        private static Map<String, Object> runningTask(Map<String, Object> process) {
            return nodes(process).stream().flatMap(node -> children(node, LEAF_TASKS).stream())
                    .filter(task -> task.containsKey("activity_link")).findFirst().orElseThrow();
        }

        private static Map<String, Object> first(Map<String, Object> page, String kind) {
            return children(page, ENTRIES).stream().filter(entry -> kind.equals(text(entry, KIND))).findFirst()
                    .orElseThrow();
        }
    }

    private static List<String> partsThatDoNotAddUp(Answers answers) {
        return answers.plans().stream().flatMap(id -> Stream.of(plan(id), report(id)))
                .filter(path -> answers.find(path).containsKey(TIME))
                .flatMap(path -> partsThatDoNotAddUp(path, child(answers.get(path), TIME)).stream()).toList();
    }

    private static List<String> partsThatDoNotAddUp(String path, Map<String, Object> time) {
        var found = new ArrayList<String>();
        var phases = children(time, PHASES);
        divided("the whole of " + path, time, found);
        phases.forEach(phase -> divided("the phase " + text(phase, "phase") + " of " + path, phase, found));
        var together = sum(phases.stream().map(phase -> duration(phase, TOTAL)));
        if (!together.equals(duration(time, TOTAL))) {
            found.add("the phases of %s cover %s of %s".formatted(path, together, duration(time, TOTAL)));
        }
        return found;
    }

    private static void divided(String what, Map<String, Object> divided, List<String> found) {
        var groups = children(divided, SPLIT).stream().map(part -> text(part, "group")).toList();
        if (!GROUPS.containsAll(groups) || new HashSet<>(groups).size() != groups.size()) {
            found.add(what + " has the groups " + groups);
            return;
        }
        if (divided.containsKey(UNMEASURED) && (split(divided).get(UNMEASURED).isZero()
                || !(child(divided, UNMEASURED).get("reasons") instanceof List<?> reasons) || reasons.isEmpty())) {
            found.add(what + " does not say what is unmeasured");
        }
        var off = sum(split(divided).values().stream()).minus(duration(divided, TOTAL));
        if (!off.isZero()) {
            found.add(what + " is " + off + " off");
        }
    }

    /** Every plan is asked for the place of its waits; a timeline is served of the large one alone. */
    private static List<String> openWaitsNotShown(Answers answers) {
        var found = new ArrayList<String>();
        answers.rows().keySet().forEach(id -> found.addAll(waitsWithoutAPlace(id, answers)));
        var open = children(answers.get(TIMELINE), ENTRIES).stream()
                .filter(entry -> "wait".equals(text(entry, KIND)) && Boolean.TRUE.equals(entry.get("open"))).toList();
        var waits = openWaits(answers.time(PLAN));
        waits.stream().filter(wait -> open.stream().noneMatch(entry -> isEntryOf(entry, wait, answers.time(PLAN))))
                .map(wait -> text(wait, REASON) + " has no open entry in the timeline").distinct().forEach(found::add);
        if (found.isEmpty() && open.size() != waits.size()) {
            found.add(open.size() + " open entries for " + waits.size() + " open waits");
        }
        return found;
    }

    private static List<String> waitsWithoutAPlace(String planId, Answers answers) {
        var place = node(answers.get(process(planId)), standsAt(answers.time(planId)));
        var isOpen = Set.of(RUNNING, "waiting_for_operator").contains(text(place, STATE));
        return openWaits(answers.time(planId)).stream().map(wait -> text(wait, REASON)).distinct()
                .filter(reason -> !isOpen || !IN_ANY_STATE.contains(reason) && !EngineCatalogue.canWait(place))
                .map(reason -> "%s of %s stands in %s, no open state that waits".formatted(reason, planId,
                        text(place, NODE_ID)))
                .toList();
    }

    private static boolean isEntryOf(Map<String, Object> entry, Map<String, Object> wait, Map<String, Object> time) {
        return text(wait, REASON).equals(text(entry, REASON)) && text(wait, "since").equals(text(entry, "at"))
                && standsAt(time).equals(text(entry, NODE_ID));
    }

    /** The node a running plan stands at. */
    private static String standsAt(Map<String, Object> time) {
        return text(child(time, NOW), NODE_ID);
    }

    /** What the codec of the contract reads otherwise: the plan, and where it stands, unless it has ended. */
    private static List<String> decodedOtherwise(Map<String, Object> process) throws IOException {
        var tree = ProcessTree.fromMap(process);
        var found = new ArrayList<String>();
        if (!PLAN.equals(tree.planId())) {
            found.add("decodes as the plan " + tree.planId());
        }
        if (tree.currentPositionPath().isEmpty() != process.containsKey("ended")) {
            found.add("decodes with the position " + tree.currentPositionPath());
        }
        return found;
    }

    private static List<String> ofEveryPlan(Answers answers, Function<Map<String, Object>, List<String>> check) {
        return answers.plans().stream().flatMap(id -> check.apply(answers.get(process(id))).stream()).toList();
    }

    /** What stands behind the parts of the plan; a part of it among them would show up here as well. */
    private static List<String> leftOut(Map<String, Object> process) {
        return children(process, NODES).stream().dropWhile(EngineCatalogue::isPart)
                .map(node -> "%s %s %s".formatted(text(node, NODE_ID), node.get("prune_reason"), node.get("unit")))
                .toList();
    }

    private static List<String> statesOfTheEpic(Answers answers) {
        return List.of(text(answers.get(EPIC_PROCESS), STATE), text(answers.get(EPIC), STATE));
    }

    private static List<String> endThatDiffers(Map<String, Object> process) {
        var ended = text(child(process, "ended"), OUTCOME);
        var left = text(node(process, LANDING), OUTCOME);
        return ended.equals(left) ? List.of() : List.of("the plan ended " + ended + ", its landing " + left);
    }

    /** What the reports open, as the text of the address: a report that opens nothing shows up as null. */
    private static List<String> openedByReports(Answers answers) {
        return children(answers.get(REPORTS), "items").stream().map(report -> String.valueOf(report.get("detail")))
                .sorted().toList();
    }

    private static String outcomeOf(String state) {
        return text(child(served(state).get(process(PLAN)), "ended"), OUTCOME);
    }

    private static long runsOfTheLanding(Map<String, Object> process, String below) {
        return seconds(node(process, LANDING + below), RUN_COUNT);
    }

    private static List<String> behind(String first, List<String> others) {
        return Stream.concat(Stream.of(first), others.stream()).toList();
    }

    private static List<String> openGroups(String state) {
        return openWaits(served(state).time(PLAN)).stream().map(wait -> text(wait, "group")).toList();
    }

    private static String firstReason(String state) {
        return text(openWaits(served(state).time(PLAN)).getFirst(), REASON);
    }

    private static List<String> kindsOfRunningJobs(String state) {
        return children(child(served(state).get(plan(PLAN)), "bounds"), "running_jobs").stream()
                .map(job -> text(job, KIND)).toList();
    }
}
