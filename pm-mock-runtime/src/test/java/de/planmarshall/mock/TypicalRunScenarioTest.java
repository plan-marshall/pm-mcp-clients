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

import static de.planmarshall.mock.TypicalRunAnswers.ENDED;
import static de.planmarshall.mock.TypicalRunAnswers.EPIC;
import static de.planmarshall.mock.TypicalRunAnswers.EPIC_PROCESS;
import static de.planmarshall.mock.TypicalRunAnswers.NODE_ID;
import static de.planmarshall.mock.TypicalRunAnswers.PLAN;
import static de.planmarshall.mock.TypicalRunAnswers.SPLIT;
import static de.planmarshall.mock.TypicalRunAnswers.STATES;
import static de.planmarshall.mock.TypicalRunAnswers.TIME;
import static de.planmarshall.mock.TypicalRunAnswers.TIMELINE;
import static de.planmarshall.mock.TypicalRunAnswers.UNMEASURED;
import static de.planmarshall.mock.TypicalRunAnswers.child;
import static de.planmarshall.mock.TypicalRunAnswers.children;
import static de.planmarshall.mock.TypicalRunAnswers.duration;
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

    /** The groups a time is divided into. What nobody recorded is none of them. */
    private static final Set<String> GROUPS = Set.of("asleep", OPERATOR, PAUSED, EXTERNAL, BUILD, "other_work",
            "models", "runtime");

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
        return STATES.stream().filter(ENDED::contains);
    }

    private static Answers served(String state) {
        return Objects.requireNonNull(BY_STATE.get(state), state);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("states")
    @DisplayName("Every address a client can follow answers; only the report of a deleted plan is gone")
    void everyAddressAnswers(String state) {
        assertEquals("time.unmeasured-running".equals(state) ? List.of(report("seat-cache")) : List.of(),
                served(state).unanswered());
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("states")
    @DisplayName("The parts of the time add up to the whole and to each phase, for every plan and every report")
    void partsAddUp(String state) {
        assertEquals(List.of(), partsThatDoNotAddUp(served(state)));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("states")
    @DisplayName("Every open wait has its open node in the process and its entry in the timeline")
    void openWaitsAreShown(String state) {
        assertEquals(List.of(), openWaitsNotShown(served(state)));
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
    @DisplayName("The process decodes with the contract's codec")
    void processDecodes(String state) throws Exception {
        var tree = ProcessTree.fromMap(served(state).get(process(PLAN)));

        assertAll(
                () -> assertEquals(PLAN, tree.planId()),
                () -> assertEquals(ENDED.contains(state), tree.currentPositionPath().isEmpty()));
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
                () -> assertEquals(PAUSED, openGroups("plan.paused").getFirst()),
                () -> assertEquals(List.of(OPERATOR, PAUSED), openGroups("plan.paused-with-question")),
                () -> assertEquals(3, seconds(thirdLoopBack, "current_run")),
                () -> assertTrue(split(served("machine.slept").time(PLAN)).get("asleep").toHours() >= 6),
                () -> assertEquals("integrity_hold", firstReason("plan.held")),
                () -> assertEquals("merge_mutex", firstReason(MUTEX)),
                () -> assertEquals("merged", outcomeOf(MERGED)),
                () -> assertEquals("handed_back", outcomeOf("ended.handed-back")),
                () -> assertTrue(ordinary.getOrDefault(UNMEASURED, Duration.ZERO).toHours() >= 3,
                        "not measured: " + ordinary),
                () -> assertEquals(external, openGroups("time.unmeasured-running")));
    }

    /** A check that never fails proves nothing: each one is shown a fault planted into the served answers. */
    @Nested
    @DisplayName("Each check finds a planted fault")
    class PlantedFaults {

        private final int fault = Generators.integers(1, 3600).next();
        private final Duration tooLong = Duration.ofSeconds(fault);
        private final String invented = Generators.letterStrings(5, 12).next() + ".invented";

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

            assertEquals(List.of("merge_mutex has no open node " + node), openWaitsNotShown(answers));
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

    private static List<String> openWaitsNotShown(Answers answers) {
        var found = new ArrayList<String>();
        var openNodes = nodes(answers.get(process(PLAN))).stream()
                .filter(node -> Set.of(RUNNING, "waiting_for_operator").contains(text(node, STATE)))
                .map(node -> text(node, NODE_ID)).collect(Collectors.toSet());
        var open = children(answers.get(TIMELINE), ENTRIES).stream()
                .filter(entry -> "wait".equals(text(entry, KIND)) && Boolean.TRUE.equals(entry.get("open"))).toList();
        var waits = openWaits(answers.time(PLAN));
        for (var wait : waits) {
            var reason = text(wait, REASON);
            var entries = open.stream().filter(entry -> reason.equals(text(entry, REASON))
                    && text(wait, "since").equals(text(entry, "at"))).toList();
            if (entries.isEmpty()) {
                found.add(reason + " has no open entry in the timeline");
            }
            entries.stream().map(entry -> text(entry, NODE_ID)).filter(id -> !openNodes.contains(id)).distinct()
                    .forEach(id -> found.add(reason + " has no open node " + id));
        }
        if (found.isEmpty() && open.size() != waits.size()) {
            found.add(open.size() + " open entries for " + waits.size() + " open waits");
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

    private static String outcomeOf(String state) {
        return text(child(served(state).get(process(PLAN)), "ended"), OUTCOME);
    }

    private static long runsOfTheLanding(Map<String, Object> process, String below) {
        return seconds(node(process, LANDING + below), RUN_COUNT);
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
