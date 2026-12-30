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

import static de.planmarshall.mock.TypicalRunAnswers.ENDED_WORK;
import static de.planmarshall.mock.TypicalRunAnswers.EPIC;
import static de.planmarshall.mock.TypicalRunAnswers.MACHINE;
import static de.planmarshall.mock.TypicalRunAnswers.NEEDS_OPERATOR;
import static de.planmarshall.mock.TypicalRunAnswers.NODE_ID;
import static de.planmarshall.mock.TypicalRunAnswers.PLAN;
import static de.planmarshall.mock.TypicalRunAnswers.PLANS;
import static de.planmarshall.mock.TypicalRunAnswers.PLAN_ID;
import static de.planmarshall.mock.TypicalRunAnswers.PROJECT;
import static de.planmarshall.mock.TypicalRunAnswers.PROJECTS;
import static de.planmarshall.mock.TypicalRunAnswers.SPLIT;
import static de.planmarshall.mock.TypicalRunAnswers.STATES;
import static de.planmarshall.mock.TypicalRunAnswers.STATUS;
import static de.planmarshall.mock.TypicalRunAnswers.TIME;
import static de.planmarshall.mock.TypicalRunAnswers.UNMEASURED;
import static de.planmarshall.mock.TypicalRunAnswers.actions;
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

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;


import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import de.planmarshall.api.overview.NeedsOperatorKind;
import de.planmarshall.mock.TypicalRunAnswers.Answers;

/**
 * The figures of the scenario {@code typical-run}: what one answer says about a plan, its epic or the machine holds in
 * every other answer of the same state, for the large plan and for those beside it.
 */
@DisplayName("TypicalRunFigures")
@EnabledOnOs({OS.MAC, OS.LINUX})
@EnableGeneratorController
class TypicalRunFiguresTest {

    private static final String ASKING_ROLE = "asking_role";
    private static final String BOUNDS = "bounds";
    private static final String BUDGET = "budget_seconds";
    private static final String CAP = "cap";
    private static final String CHANNEL = "channel";
    private static final String COUNTERS = "counters";
    private static final String CREATED_AT = "created_at";
    private static final String DECISION_RECORDS = "decision_records";
    private static final String DEVICE = "device";
    private static final String DURATION = "duration_seconds";
    private static final String ELAPSED = "elapsed_seconds";
    private static final String INPUT_TOKENS = "input_tokens";
    private static final String ITEMS = "items";
    private static final String KIND = "kind";
    private static final String LEAF_JOB = "leaf_job";
    private static final String LEAF_TASKS = "leaf_tasks";
    private static final String NAME = "name";
    private static final String NEEDS = "needs_operator";
    private static final String NEEDS_COUNT = "needs_operator_count";
    private static final String NEEDS_KIND = "needs_operator_kind";
    private static final String NOW = "now";
    private static final String OPERATOR_SECONDS = "operator_seconds";
    private static final String OUTCOME = "outcome";
    private static final String OUTPUT_TOKENS = "output_tokens";
    private static final String OWN_CALLS = "own_calls";
    private static final String PAUSED = "paused";
    private static final String PHASE_STATE = "phase_state";
    private static final String REASON = "reason";
    private static final String RUNNING = "running";
    private static final String RUNNING_JOBS = "running_jobs";
    private static final String RUNNING_SINCE = "running_since";
    private static final String RUN_COUNT = "run_count";
    private static final String SHORTCUT = "shortcut";
    private static final String SINCE = "since";
    private static final String SLOTS_USED = "build_slots_used";
    private static final String STATE = "state";
    private static final String STATE_ENTERED_AT = "state_entered_at";
    private static final String STATUS_OF = "status";
    private static final String TASKS_DONE = "tasks_done";
    private static final String TASKS_TOTAL = "tasks_total";
    private static final String TITLE = "title";
    private static final String TOKENS = "tokens_so_far";
    private static final String TOKEN_USAGE = "token_usage";
    private static final String TOTAL = "total_seconds";
    private static final String UNCAPPED = "uncapped_reason";
    private static final String UNMEASURED_REASON = "unmeasured_reason";
    private static final String VALUE = "value";
    private static final String WAIT = "wait";
    private static final String WORKERS = "workers_count";
    private static final String EARLY = "execute.early";
    private static final String BUILD_RUNS = "execute.build-running";
    private static final String BUILD_RUNS_BESIDE = "decision.while-build-runs";
    private static final String MERGED = "ended.merged";
    private static final String PAUSE = "plan.paused";

    /** The counters the engine keeps of every plan. One of a repair is there once the repair was needed. */
    private static final Set<String> ALWAYS_COUNTED = Set.of("watch_restarts", "outline_loop_backs", "replan_budget");
    private static final String FIXED_FOR_CI = "policy.ci-failure.fix_used";
    /** What a counter counts: the runs of the state that ends with this name. */
    private static final Map<String, String> COUNTED = Map.of(
            FIXED_FOR_CI, "/remediation-ci.fix-requested",
            "policy.review-findings.fix_used", "/remediation-review.fix-requested",
            "policy.build-failure.fix_used", "/remediation-build.fix-requested",
            "policy.qgate-findings.fix_used", "/remediation-qgate.fix-requested",
            "policy.analysis.fix_used", "/remediation-analysis.apply-fix",
            "policy.merge-conflict.fix_used", "/remediation-merge.apply-fix",
            "replan_budget", "/replan.gather");
    /** The kinds of the calls a plan makes on its own, in the order the runtime gives them. */
    private static final List<String> OWN_CALL_KINDS = List.of(SHORTCUT, "design");
    /** Why the engine has no tokens of a task. */
    private static final Set<String> UNMEASURED_REASONS = Set.of("not_reported_by_harness", "output_unparsed",
            "terminated");
    /** The parts a report divides its tokens into, each of them all tokens. */
    private static final List<String> TOKENS_BY = List.of("by_phase", "by_role", "by_model");
    /** The figures of a report's tokens, and what each is called in a line of a part. */
    private static final Map<String, String> TOKEN_FIGURES = Map.of("total_tokens", "tokens",
            INPUT_TOKENS, INPUT_TOKENS, OUTPUT_TOKENS, OUTPUT_TOKENS);

    private static final Map<String, Answers> BY_STATE = new LinkedHashMap<>();

    @BeforeAll
    static void readEveryState() throws Exception {
        BY_STATE.clear();
        BY_STATE.putAll(TypicalRunAnswers.readEveryState());
    }

    private static Answers served(String state) {
        return Objects.requireNonNull(BY_STATE.get(state), state);
    }

    static Stream<Arguments> checksOfEveryState() {
        var checks = new LinkedHashMap<String, Function<Answers, List<String>>>();
        checks.put("durations", TypicalRunFiguresTest::durations);
        checks.put("running jobs", TypicalRunFiguresTest::runningJobs);
        checks.put("slots and workers of the machine", TypicalRunFiguresTest::slotsAndWorkers);
        checks.put("rows of running work", TypicalRunFiguresTest::rows);
        checks.put(COUNTERS, TypicalRunFiguresTest::counters);
        checks.put("acts", TypicalRunFiguresTest::acts);
        checks.put("positions", TypicalRunFiguresTest::positions);
        checks.put("questions", TypicalRunFiguresTest::questions);
        checks.put("what needs the operator", TypicalRunFiguresTest::needs);
        checks.put("tokens", TypicalRunFiguresTest::tokens);
        checks.put("the parts of the tokens", TypicalRunFiguresTest::partsOfTheTokens);
        checks.put("the epic", TypicalRunFiguresTest::epic);
        checks.put("the time of the epic", TypicalRunFiguresTest::epicTime);
        checks.put("reports", TypicalRunFiguresTest::reports);
        checks.put("the records of a report", TypicalRunFiguresTest::records);
        return checks.entrySet().stream()
                .flatMap(check -> STATES.stream().map(state -> Arguments.of(check.getKey(), state, check.getValue())));
    }

    @ParameterizedTest(name = "{0} in {1}")
    @MethodSource("checksOfEveryState")
    @DisplayName("What one answer says holds in the others")
    void figuresAgree(String check, String state, Function<Answers, List<String>> disagreements) {
        assertEquals(List.of(), disagreements.apply(served(state)), check);
    }

    /** A check that never fails proves nothing: each one is shown a fault planted into the served answers. */
    @Nested
    @DisplayName("Each check finds a planted fault")
    class PlantedFaults {

        private static final String BESIDE = "conflict-rules";

        private final int fault = Generators.integers(1, 3600).next();
        private final String invented = Generators.letterStrings(5, 12).next();

        @Test
        @DisplayName("a process and a report that took longer than their plan")
        void longerDuration() {
            var answers = served(MERGED).with(process(PLAN), process -> add(process, DURATION))
                    .with(report(BESIDE), report -> add(report, DURATION));

            assertEquals(List.of(PLAN + ": the process takes " + fault + " s longer",
                    BESIDE + ": the report takes " + fault + " s longer"), durations(answers));
        }

        @Test
        @DisplayName("a time that does not run from its start to its end, of a plan that ended and of the epic")
        void otherSpan() {
            var answers = served(MERGED).with(plan(PLAN), plan -> child(plan, TIME).remove("ended_at"))
                    .with(report(PLAN), report -> child(report, TIME).remove("ended_at"))
                    .with(EPIC, epic -> add(child(epic, TIME), TOTAL));

            assertEquals(List.of(PLAN + ": the time does not run from its start to its end",
                    "the epic: the time does not run from its start to its end"), durations(answers));
        }

        @Test
        @DisplayName("a report that divides the time otherwise")
        void otherSplit() {
            var answers = served(MERGED).with(report(PLAN), report -> child(report, TIME).put(SPLIT, List.of()));

            assertEquals(List.of(PLAN + ": the report divides the time otherwise"), durations(answers));
        }

        @Test
        @DisplayName("a job that runs over its budget, and otherwise than its node says")
        void jobOverBudget() {
            var answers = served(BUILD_RUNS).with(plan(PLAN),
                    plan -> children(child(plan, BOUNDS), RUNNING_JOBS).getFirst().put(ELAPSED, 45 * 60 + fault));

            assertEquals(List.of(PLAN + ": build runs %d s of 2700".formatted(45 * 60 + fault),
                    PLAN + ": build differs from its node"), runningJobs(answers));
        }

        @Test
        @DisplayName("a job of the process that the bounds do not hold")
        void unboundJob() {
            var answers = served(BUILD_RUNS).with(plan(PLAN), plan -> child(plan, BOUNDS).remove(RUNNING_JOBS));

            assertEquals(List.of(PLAN + ": 1 job runs without a bound"), runningJobs(answers));
        }

        @Test
        @DisplayName("more builds and workers than there are")
        void moreBuilds() {
            var answers = served(BUILD_RUNS).with(STATUS, status -> {
                add(status, SLOTS_USED);
                add(status, WORKERS);
            });

            assertEquals(2, slotsAndWorkers(answers).size());
        }

        @Test
        @DisplayName("a build that waits for a slot while one is free")
        void freeSlot() {
            var answers = served(BUILD_RUNS_BESIDE).with(plan(PLAN), plan -> child(plan, BOUNDS).remove(RUNNING_JOBS))
                    .with(STATUS, status -> status.put(SLOTS_USED, 0));

            assertEquals(List.of("1 build waits for a slot, 0 of 1 are used"), slotsAndWorkers(answers));
        }

        @Test
        @DisplayName("a row that counts more tasks done than the process shows")
        void doneTasks() {
            var answers = served(EARLY).with(PROJECT, project -> add(row(project, PLAN), TASKS_DONE));

            assertEquals(List.of(PLAN + ": %d of 15 tasks, the process has 2 of 15".formatted(2 + fault)),
                    rows(answers));
        }

        @Test
        @DisplayName("a row that entered its state at another instant, and one with another phase")
        void otherInstant() {
            var answers = served(EARLY).with(PROJECT, project -> {
                row(project, PLAN).put(STATE_ENTERED_AT, invented);
                row(project, BESIDE).put("current_phase", invented);
            });

            assertEquals(Set.of(PLAN + ": other instants", BESIDE + ": another phase or state"),
                    Set.copyOf(rows(answers)));
        }

        @Test
        @DisplayName("a row that says another start than its plan, and an epic's that says two")
        void otherStart() {
            var answers = served(EARLY).with(PROJECT, project -> {
                row(project, BESIDE).put(CREATED_AT, invented);
                children(project, "epics").getFirst().put(CREATED_AT, invented);
            });

            assertAll(
                    () -> assertEquals(List.of(BESIDE + ": other instants"), rows(answers)),
                    () -> assertEquals(List.of("the epic started at two instants"), epic(answers)));
        }

        @Test
        @DisplayName("a row whose wait says more than the short form, and one without its wait")
        void otherWait() {
            var answers = served(EARLY).with(PROJECT, project -> {
                child(row(project, PLAN), WAIT).put("expected_seconds", fault);
                row(project, BESIDE).remove(WAIT);
            });

            assertEquals(Set.of(PLAN + ": another wait", BESIDE + ": another wait"), Set.copyOf(rows(answers)));
        }

        @Test
        @DisplayName("a counter that holds more repairs than there were")
        void otherCount() {
            var answers = served("machine.slept").with(plan(PLAN), plan -> add(counter(plan, FIXED_FOR_CI), VALUE));

            assertEquals(List.of(PLAN + ": %s counts %d, the process has 1".formatted(FIXED_FOR_CI, 1 + fault),
                            PLAN + ": %d loop-backs are counted, the process has 3".formatted(3 + fault)),
                    counters(answers).stream().filter(line -> !line.endsWith("above its cap")).toList());
        }

        @Test
        @DisplayName("a counter above its cap, one without any and one that also says why it has none")
        void otherCap() {
            var answers = served(PAUSE).with(plan(PLAN), plan -> {
                counter(plan, FIXED_FOR_CI).put(CAP, 0);
                counter(plan, "replan_budget").remove(CAP);
                counter(plan, "watch_restarts").put(UNCAPPED, invented);
            });

            assertEquals(Set.of(PLAN + ": " + FIXED_FOR_CI + " is above its cap",
                    PLAN + ": replan_budget says neither its cap nor why it has none",
                    PLAN + ": watch_restarts says its cap and why it has none"), Set.copyOf(counters(answers)));
        }

        @Test
        @DisplayName("a counter the engine does not have, one it always has, and one at a node of no process")
        void otherCounter() {
            var answers = served(PAUSE).with(plan(PLAN), plan -> {
                counter(plan, "watch_restarts").put(NAME, invented);
                counter(plan, FIXED_FOR_CI).put(NODE_ID, invented);
            });

            assertEquals(Set.of(PLAN + ": the engine has no counter " + invented, PLAN + ": watch_restarts is missing",
                    PLAN + ": " + FIXED_FOR_CI + " counts at " + invented), Set.copyOf(counters(answers)));
        }

        @Test
        @DisplayName("a task that runs and whose offers nothing counts")
        void uncountedTask() {
            var answers = served(EARLY).with(plan(PLAN), plan -> child(plan, BOUNDS).put(COUNTERS,
                    children(child(plan, BOUNDS), COUNTERS).stream()
                            .filter(counter -> !isOfATask(String.valueOf(counter.get(NAME)))).toList()));

            assertEquals(List.of(PLAN + ": 1 task runs, the offers of 0 are counted"), counters(answers));
        }

        @Test
        @DisplayName("a paused plan that can be paused, and one that says it is paused and runs")
        void otherActs() {
            var offered = served(PAUSE).with(actions(PLAN),
                    acts -> children(acts, "actions").getFirst().put("action", "pause"));
            var said = served(PAUSE).with(PROJECT, project -> row(project, BESIDE).put(PHASE_STATE, PAUSED));

            assertAll(
                    () -> assertEquals(List.of(PLAN + " is paused and offers [pause, abandon]"), acts(offered)),
                    () -> assertEquals(List.of(BESIDE + " runs, its row says paused"), acts(said)));
        }

        @Test
        @DisplayName("a position that the process has left")
        void otherPosition() {
            var answers = served(EARLY).with(process(PLAN),
                    process -> node(process, "phases.execute").put(STATE, "done"));

            assertEquals(List.of(PLAN + ": phases.execute is done"), positions(answers));
        }

        @Test
        @DisplayName("a position that is not where the plan stands")
        void otherPath() {
            var answers = served(EARLY).with(process(PLAN),
                    process -> process.put("current_position_path", List.of("phases.execute")));

            assertEquals(List.of(PLAN + ": stands at phases.execute/execute.envelope-ready, "
                    + "the path ends at phases.execute"), positions(answers));
        }

        @Test
        @DisplayName("a question that waits since another instant")
        void otherQuestion() {
            var answers = served(BUILD_RUNS_BESIDE).with(NEEDS_OPERATOR, list -> children(list, ITEMS).stream()
                    .filter(item -> PLAN.equals(text(child(item, "plan"), "id"))).findFirst().orElseThrow()
                    .put(SINCE, invented));

            assertEquals(1, questions(answers).size());
        }

        @Test
        @DisplayName("a question another role asks")
        void otherRole() {
            var answers = served(BUILD_RUNS_BESIDE).with(plan(PLAN) + "/decisions/Q-041",
                    decision -> decision.put(ASKING_ROLE, invented));

            assertEquals(List.of("Q-041 is asked by " + invented + " in execute.task-question"), questions(answers));
        }

        @Test
        @DisplayName("a question listed under another title, and a hold that has one")
        void otherTitle() {
            var question = served(BUILD_RUNS_BESIDE).with(NEEDS_OPERATOR,
                    list -> children(list, ITEMS).getFirst().put(TITLE, invented));
            var hold = served("plan.held").with(NEEDS_OPERATOR, list -> children(list, ITEMS).stream()
                    .filter(item -> "integrity_hold".equals(text(item, KIND))).findFirst().orElseThrow()
                    .put(TITLE, invented));

            assertAll(
                    () -> assertEquals(1, questions(question).size()),
                    () -> assertEquals(List.of("%s is listed as %s".formatted(plan(PLAN), invented)),
                            questions(hold)));
        }

        @Test
        @DisplayName("a machine that counts what waits in its plans as its own")
        void otherMachine() {
            var answers = served(EARLY).with(MACHINE, machine -> child(machine, NEEDS).put("count", fault));

            assertEquals(List.of("the machine itself needs the operator %d times".formatted(fault)), needs(answers));
        }

        @Test
        @DisplayName("an epic that names the wrong need, a plan that hides its need and a project that adds some")
        void hiddenNeeds() {
            var answers = served("plan.held").with(PROJECT, project -> {
                children(project, "epics").getFirst().put(NEEDS_KIND, "integrity_hold");
                row(project, BESIDE).remove(NEEDS_COUNT);
            }).with(PROJECTS, list -> add(children(list, "projects").getFirst(), NEEDS_COUNT));

            assertEquals(Set.of("the epic needs the operator for [decision, integrity_hold], it says otherwise",
                            BESIDE + " needs the operator for [decision], it says otherwise",
                            "the project needs the operator for [decision, integrity_hold], it says otherwise"),
                    Set.copyOf(needs(answers)));
        }

        @Test
        @DisplayName("tokens the tasks did not use")
        void otherTokens() {
            var answers = served(EARLY).with(process(PLAN), process -> add(child(process, TOKENS), "total"));

            assertEquals(List.of(PLAN + ": %d tokens more than its tasks".formatted(fault)), tokens(answers));
        }

        @Test
        @DisplayName("tokens of the epic that none of its plans used, and an epic that names no plan")
        void otherTokensOfTheEpic() {
            var more = served(MERGED).with(EPIC, epic -> add(
                    child(children(child(epic, "tokens"), "plans").getFirst(), "figure"), "total"));
            var none = served(MERGED).with(EPIC, epic -> child(epic, "tokens").put("plans", List.of()));

            assertAll(
                    () -> assertEquals(List.of("the epic: its plans and its own calls have " + fault
                            + " tokens more than its total"), partsOfTheTokens(more)),
                    () -> assertEquals(List.of("the epic: its tokens name no plan"), partsOfTheTokens(none)));
        }

        @Test
        @DisplayName("tokens that are neither input nor output, and a report whose parts leave some out")
        void otherParts() {
            var answers = served(MERGED).with(process(PLAN), process -> add(child(process, TOKENS), "input"))
                    .with(EPIC, epic -> add(child(child(epic, "tokens"), "total"), "output"))
                    .with(report(PLAN), report -> add(children(child(report, TOKEN_USAGE), "by_role").getFirst(),
                            INPUT_TOKENS));

            assertEquals(List.of(PLAN + ": its input and output are " + fault + " tokens more",
                            "the epic: its input and output are " + fault + " tokens more",
                            PLAN + ": by_role has " + fault + " input_tokens more than the report"),
                    partsOfTheTokens(answers));
        }

        @Test
        @DisplayName("an epic that counts a plan it does not have")
        void otherTotal() {
            var answers = served(EARLY).with(PROJECT,
                    project -> add(children(project, "epics").getFirst(), "plans_total"));

            assertEquals(List.of("the epic counts %d plans, its rows 5".formatted(5 + fault)), epic(answers));
        }

        @Test
        @DisplayName("an epic whose time leaves out a plan, has another length for one or adds up their waits")
        void otherTimeOfTheEpic() {
            var left = served(MERGED).with(EPIC, epic -> child(epic, TIME).put(PLANS,
                    children(child(epic, TIME), PLANS).stream().skip(1).toList()));
            var longer = served(MERGED).with(EPIC,
                    epic -> add(children(child(epic, TIME), PLANS).getFirst(), TOTAL));
            var added = served(MERGED).with(EPIC, epic -> child(epic, TIME).put(OPERATOR_SECONDS,
                    seconds(child(epic, TIME), TOTAL)));

            assertAll(
                    () -> assertEquals("the epic divides the time of 3 plans, it has 4", epicTime(left).getFirst()),
                    () -> assertEquals(List.of(PLAN + ": the epic divides its time otherwise"), epicTime(longer)),
                    () -> assertEquals(1, epicTime(added).size()));
        }

        @Test
        @DisplayName("a report without its decisions, and one with another outcome")
        void otherReport() {
            var answers = served(MERGED).with(report(PLAN), report -> report.put(DECISION_RECORDS, List.of()))
                    .with(report(BESIDE), report -> report.put(OUTCOME, invented));

            assertEquals(List.of(PLAN + ": 0 decisions, the process has 5",
                    BESIDE + ": ended " + invented + ", the list says merged"), reports(answers));
        }

        @Test
        @DisplayName("a report that counts more attempts without a product than there were")
        void otherWaste() {
            var answers = served(MERGED).with(report(PLAN), report -> add(
                    children(child(report, TOKEN_USAGE), "waste_records").getFirst(), "tasks_count"));

            assertEquals(List.of(PLAN + ": 3 attempts brought nothing, the report says " + (3 + fault)),
                    reports(answers));
        }

        @Test
        @DisplayName("a report whose decisions were answered elsewhere, and whose shortcut does not come first")
        void otherRecords() {
            var answers = served(MERGED).with(report(PLAN), report -> {
                decision(report, CHANNEL, "cli").put(DEVICE, invented);
                decision(report, CHANNEL, "web").remove(DEVICE);
                decision(report, "by", "quorum").put(CHANNEL, invented);
                report.put(OWN_CALLS, children(report, OWN_CALLS).reversed());
            });

            assertEquals(List.of(PLAN + ": Q-033 was answered where nobody answers",
                            PLAN + ": Q-036 was answered where nobody answers",
                            PLAN + ": Q-043 was answered where nobody answers",
                            PLAN + ": its own calls are [design, shortcut], not shortcuts and then design calls"),
                    records(answers));
        }

        @Test
        @DisplayName("a report with a decision, a call and a reason the runtime does not know, one without own calls")
        void unknownRecords() {
            var answers = served(MERGED).with(report(PLAN), report -> {
                decision(report, CHANNEL, "web").put(DEVICE, "");
                decision(report, "by", "quorum").put("by", invented);
                children(report, OWN_CALLS).getLast().put(KIND, invented);
                child(report, TOKEN_USAGE).put(UNMEASURED_REASON, invented);
            }).with(report(BESIDE), report -> report.remove(OWN_CALLS));

            assertEquals(List.of(PLAN + ": Q-036 was answered where nobody answers",
                    PLAN + ": Q-043 was answered where nobody answers",
                    PLAN + ": its own calls are [shortcut, " + invented + "], not shortcuts and then design calls",
                    PLAN + ": " + invented + " is no reason for a task without tokens",
                    BESIDE + ": its own calls are [], not shortcuts and then design calls"), records(answers));
        }

        private static Map<String, Object> decision(Map<String, Object> report, String name, String value) {
            return children(report, DECISION_RECORDS).stream().filter(one -> value.equals(one.get(name))).findFirst()
                    .orElseThrow();
        }

        private void add(Map<String, Object> object, String name) {
            object.put(name, seconds(object, name) + fault);
        }

        private static Map<String, Object> row(Map<String, Object> project, String planId) {
            return children(project, PLANS).stream().filter(row -> planId.equals(text(row, PLAN_ID))).findFirst()
                    .orElseThrow();
        }

        private static Map<String, Object> counter(Map<String, Object> plan, String name) {
            return children(child(plan, BOUNDS), COUNTERS).stream().filter(counter -> name.equals(counter.get(NAME)))
                    .findFirst().orElseThrow(() -> new AssertionError("the plan has no counter " + name));
        }
    }

    private static List<String> durations(Answers answers) {
        var found = new ArrayList<String>();
        for (var id : answers.plans()) {
            var time = answers.time(id);
            var runs = answers.rows().containsKey(id);
            if (!isItsSpan(time, runs) || time.containsKey(NOW) != runs) {
                found.add(id + ": the time does not run from its start to its end");
            }
            longer(id + ": the process", answers.get(process(id)), time, found);
            var report = answers.find(report(id));
            if (!report.isEmpty()) {
                longer(id + ": the report", report, time, found);
                if (!time.equals(child(report, TIME))) {
                    found.add(id + ": the report divides the time otherwise");
                }
            }
        }
        if (!isItsSpan(child(answers.get(EPIC), TIME), true)) {
            found.add("the epic: the time does not run from its start to its end");
        }
        return found;
    }

    /** Whether a time runs from its start up to now, or up to the end it then names, and is as long as that. */
    private static boolean isItsSpan(Map<String, Object> time, boolean runs) {
        var upTo = text(time, "as_of");
        return Duration.between(Instant.parse(text(time, "started_at")), Instant.parse(upTo))
                .equals(duration(time, TOTAL)) && Objects.equals(time.get("ended_at"), runs ? null : upTo);
    }

    private static void longer(String what, Map<String, Object> answer, Map<String, Object> time, List<String> found) {
        var more = seconds(answer, DURATION) - seconds(time, TOTAL);
        if (more != 0) {
            found.add("%s takes %d s longer".formatted(what, more));
        }
    }

    private static List<String> runningJobs(Answers answers) {
        var found = new ArrayList<String>();
        for (var id : answers.plans()) {
            var atNodes = nodes(answers.get(process(id))).stream().filter(node -> node.containsKey(LEAF_JOB))
                    .map(node -> child(node, LEAF_JOB)).filter(job -> RUNNING.equals(text(job, STATUS_OF)))
                    .collect(Collectors.toMap(job -> text(job, "job_id"), job -> job));
            for (var job : boundJobs(answers, id)) {
                var kind = id + ": " + text(job, KIND);
                if (seconds(job, ELAPSED) > seconds(job, BUDGET)) {
                    found.add("%s runs %d s of %d".formatted(kind, seconds(job, ELAPSED), seconds(job, BUDGET)));
                }
                var atNode = atNodes.remove(text(job, "job_id"));
                if (atNode != null && (seconds(atNode, DURATION) != seconds(job, ELAPSED)
                        || seconds(atNode, BUDGET) != seconds(job, BUDGET))) {
                    found.add(kind + " differs from its node");
                }
            }
            if (!atNodes.isEmpty()) {
                found.add("%s: %d job runs without a bound".formatted(id, atNodes.size()));
            }
        }
        return found;
    }

    private static List<Map<String, Object>> boundJobs(Answers answers, String id) {
        var plan = answers.get(plan(id));
        // An ended plan has no bounds, because nothing of it runs against one.
        return plan.containsKey(BOUNDS) ? children(child(plan, BOUNDS), RUNNING_JOBS) : List.of();
    }

    private static List<String> slotsAndWorkers(Answers answers) {
        var found = new ArrayList<String>();
        var status = answers.get(STATUS);
        var used = seconds(status, SLOTS_USED);
        var slots = seconds(status, "build_slots_total");
        var builds = answers.plans().stream().flatMap(id -> boundJobs(answers, id).stream())
                .filter(job -> "build".equals(text(job, KIND))).count();
        if (builds != used || used > slots) {
            found.add("%d builds run, %d of %d slots are used".formatted(builds, used, slots));
        }
        var queued = everyNode(answers).filter(node -> node.containsKey(LEAF_JOB))
                .filter(node -> "waits_slot".equals(text(child(node, LEAF_JOB), STATUS_OF))).count();
        if (queued > 0 && used < slots) {
            found.add("%d build waits for a slot, %d of %d are used".formatted(queued, used, slots));
        }
        var workers = everyNode(answers).flatMap(node -> children(node, LEAF_TASKS).stream())
                .filter(task -> RUNNING.equals(text(task, STATUS_OF))).count();
        if (workers != seconds(status, WORKERS)) {
            found.add("%d tasks run, %d workers are named".formatted(workers, seconds(status, WORKERS)));
        }
        return found;
    }

    private static Stream<Map<String, Object>> everyNode(Answers answers) {
        return answers.plans().stream().flatMap(id -> nodes(answers.get(process(id))).stream());
    }

    private static List<String> rows(Answers answers) {
        var found = new ArrayList<String>();
        for (var row : children(answers.get(PROJECT), PLANS)) {
            var id = text(row, PLAN_ID);
            var plan = answers.get(plan(id));
            var process = answers.get(process(id));
            var time = child(plan, TIME);
            var started = text(time, "started_at");
            if (!started.equals(row.get(CREATED_AT)) || !started.equals(row.get(RUNNING_SINCE))
                    || !text(child(time, NOW), "entered_at").equals(row.get(STATE_ENTERED_AT))) {
                found.add(id + ": other instants");
            }
            var first = openWaits(time).stream().findFirst().map(TypicalRunFiguresTest::shortForm);
            if (!Objects.equals(first.orElse(null), row.get(WAIT))) {
                found.add(id + ": another wait");
            }
            if (Stream.of("current_phase", PHASE_STATE).anyMatch(name -> !text(row, name).equals(text(plan, name))
                    || !text(row, name).equals(text(process, name)))) {
                found.add(id + ": another phase or state");
            }
            var tasks = tasksOfThePlan(process);
            var done = tasks.stream().filter(task -> "done".equals(text(task, STATUS_OF))).count();
            if (seconds(row, TASKS_DONE) != done || seconds(row, TASKS_TOTAL) != tasks.size()) {
                found.add("%s: %d of %d tasks, the process has %d of %d".formatted(id, seconds(row, TASKS_DONE),
                        seconds(row, TASKS_TOTAL), done, tasks.size()));
            }
        }
        return found;
    }

    /** An open wait as a row carries it: its group, its reason and since when, and nothing else. */
    private static Map<String, Object> shortForm(Map<String, Object> wait) {
        return Stream.of("group", REASON, SINCE).collect(Collectors.toMap(name -> name, name -> text(wait, name)));
    }

    /** The counters of every running plan are those the engine keeps, and they count what its process shows. */
    private static List<String> counters(Answers answers) {
        var found = new ArrayList<String>();
        for (var id : answers.rows().keySet()) {
            var process = answers.get(process(id));
            var counters = children(child(answers.get(plan(id)), BOUNDS), COUNTERS);
            var names = counters.stream().map(counter -> String.valueOf(counter.get(NAME))).toList();
            var wrong = new ArrayList<String>();
            counters.forEach(counter -> wrong.addAll(wrongWith(counter, process)));
            ALWAYS_COUNTED.stream().filter(name -> !names.contains(name)).map(name -> name + " is missing")
                    .forEach(wrong::add);
            COUNTED.forEach((name, state) -> {
                if (used(counters, name) != runs(process, state)) {
                    wrong.add("%s counts %d, the process has %d".formatted(name, used(counters, name),
                            runs(process, state)));
                }
            });
            // Each way back from the landing to execute is a fix for CI or for the reviewers.
            var loopBacks = used(counters, FIXED_FOR_CI) + used(counters, "policy.review-findings.fix_used");
            if (loopBacks != runs(process, "phases.execute-reentry")) {
                wrong.add("%d loop-backs are counted, the process has %d".formatted(loopBacks,
                        runs(process, "phases.execute-reentry")));
            }
            var working = nodes(process).stream().flatMap(node -> children(node, LEAF_TASKS).stream())
                    .filter(task -> RUNNING.equals(text(task, STATUS_OF))).count();
            var offered = names.stream().filter(TypicalRunFiguresTest::isOfATask).count();
            if (working != offered) {
                wrong.add("%d task runs, the offers of %d are counted".formatted(working, offered));
            }
            wrong.forEach(line -> found.add(id + ": " + line));
        }
        return found;
    }

    /** What a counter says of itself: a name of the engine, its cap or why it has none, and a node of the process. */
    private static List<String> wrongWith(Map<String, Object> counter, Map<String, Object> process) {
        var found = new ArrayList<String>();
        var name = String.valueOf(counter.get(NAME));
        if (!ALWAYS_COUNTED.contains(name) && !isOfATask(name) && !isOfARepair(name)) {
            found.add("the engine has no counter " + name);
        }
        if (counter.containsKey(CAP) == counter.containsKey(UNCAPPED)) {
            found.add(name + (counter.containsKey(CAP)
                    ? " says its cap and why it has none"
                    : " says neither its cap nor why it has none"));
        }
        if (counter.containsKey(CAP) && seconds(counter, VALUE) > seconds(counter, CAP)) {
            found.add(name + " is above its cap");
        }
        var place = counter.get(NODE_ID);
        if (place != null && nodes(process).stream().noneMatch(node -> place.equals(node.get(NODE_ID)))) {
            found.add(name + " counts at " + place);
        }
        return found;
    }

    /** Whether a counter is the one of a task in the queue: how often it was offered again. */
    private static boolean isOfATask(String name) {
        return name.startsWith("re_offers.qt-");
    }

    /** Whether a counter is one of the two the engine keeps of a repair, which is a unit of its own. */
    private static boolean isOfARepair(String name) {
        var parts = List.of(name.split("\\."));
        return parts.size() == 3 && "policy".equals(parts.getFirst())
                && EngineCatalogue.hasUnit("remediation." + parts.get(1))
                && Set.of("retry_used", "fix_used").contains(parts.getLast());
    }

    private static long used(List<Map<String, Object>> counters, String name) {
        return counters.stream().filter(counter -> name.equals(counter.get(NAME)))
                .mapToLong(counter -> seconds(counter, VALUE)).sum();
    }

    /** How often the plan was in the states whose id ends with a name; a plan beside the large one has only some. */
    private static long runs(Map<String, Object> process, String name) {
        return nodes(process).stream().filter(node -> text(node, NODE_ID).endsWith(name))
                .mapToLong(node -> seconds(node, RUN_COUNT)).sum();
    }

    /** A paused plan says so and can be started or given up; every other one that runs can be paused or cancelled. */
    private static List<String> acts(Answers answers) {
        var found = new ArrayList<String>();
        answers.rows().forEach((id, row) -> {
            var paused = openWaits(answers.time(id)).stream().anyMatch(wait -> PAUSED.equals(text(wait, REASON)));
            var state = paused ? " is paused" : " runs";
            if (paused != PAUSED.equals(text(row, PHASE_STATE))) {
                found.add("%s%s, its row says %s".formatted(id, state, text(row, PHASE_STATE)));
            }
            var offered = children(answers.get(actions(id)), "actions").stream().map(act -> text(act, "action"))
                    .filter(act -> !Set.of("chat", "settings").contains(act)).toList();
            if (!offered.equals(paused ? List.of("start", "abandon") : List.of("pause", "cancel"))) {
                found.add("%s%s and offers %s".formatted(id, state, offered));
            }
        });
        return found;
    }

    private static List<String> positions(Answers answers) {
        var found = new ArrayList<String>();
        for (var id : answers.rows().keySet()) {
            var process = answers.get(process(id));
            var path = (List<?>) Objects.requireNonNull(process.get("current_position_path"));
            var stands = text(child(answers.time(id), NOW), NODE_ID);
            if (!stands.equals(path.getLast())) {
                found.add("%s: stands at %s, the path ends at %s".formatted(id, stands, path.getLast()));
            }
            path.stream().map(step -> node(process, step.toString()))
                    .filter(step -> !List.of(RUNNING, "waiting_for_operator").contains(text(step, STATE)))
                    .forEach(step -> found.add("%s: %s is %s".formatted(id, text(step, NODE_ID), text(step, STATE))));
        }
        return found;
    }

    private static List<String> questions(Answers answers) {
        var found = new ArrayList<String>();
        var asked = answers.rows().keySet().stream().flatMap(id -> openWaits(answers.time(id)).stream()
                .filter(wait -> "operator".equals(text(wait, "group"))).map(wait -> id + " since " + text(wait, SINCE)))
                .collect(Collectors.toSet());
        var items = children(answers.get(NEEDS_OPERATOR), ITEMS);
        var shown = items.stream().map(item -> text(child(item, "plan"), "id") + " since " + text(item, SINCE))
                .collect(Collectors.toSet());
        if (!asked.equals(shown)) {
            found.add("the plans wait for the operator: " + asked + ", the list has " + shown);
        }
        var asksIn = Map.of("refine.awaiting_answers", "refine", "outline.awaiting_answers", "outline",
                "execute.task-question", "implement");
        // Only a decision has a title of its own; what else waits is named by its kind and its place.
        items.stream().filter(item -> !Objects.equals(item.get(TITLE), isDecision(item)
                ? text(answers.get(text(item, "link")), TITLE) : null))
                .forEach(item -> found.add("%s is listed as %s".formatted(text(item, "link"), item.get(TITLE))));
        items.stream().filter(TypicalRunFiguresTest::isDecision).forEach(item -> {
            var decision = answers.get(text(item, "link"));
            var place = text(child(answers.time(text(child(item, "plan"), "id")), NOW), NODE_ID).split("/")[1];
            var role = text(decision, ASKING_ROLE);
            if (!role.equals(asksIn.get(place))) {
                found.add("%s is asked by %s in %s".formatted(text(decision, "id"), role, place));
            }
        });
        return found;
    }

    private static boolean isDecision(Map<String, Object> item) {
        return "decision".equals(text(item, KIND));
    }

    /** What waits in a plan is said by its row, its epic and its project, and is nothing the machine itself needs. */
    private static List<String> needs(Answers answers) {
        var found = new ArrayList<String>();
        var items = children(answers.get(NEEDS_OPERATOR), ITEMS);
        var project = answers.get(PROJECT);
        for (var row : children(project, PLANS)) {
            var id = text(row, PLAN_ID);
            compareNeeds(id, items.stream().filter(item -> id.equals(text(child(item, "plan"), "id"))).toList(), row,
                    NEEDS_KIND, found);
        }
        compareNeeds("the epic", items.stream().filter(item -> item.containsKey("epic")).toList(),
                children(project, "epics").getFirst(), NEEDS_KIND, found);
        compareNeeds("the project", items, children(answers.get(PROJECTS), "projects").getFirst(),
                "needs_operator_summary", found);
        var own = child(answers.get(MACHINE), NEEDS);
        if (seconds(own, "count") != 0 || !children(own, ITEMS).isEmpty()) {
            found.add("the machine itself needs the operator %d times".formatted(seconds(own, "count")));
        }
        return found;
    }

    /** A row names the first kind of what waits below it, in the order of the contract, and how much waits. */
    private static void compareNeeds(String what, List<Map<String, Object>> items, Map<String, Object> row,
            String kind, List<String> found) {
        var kinds = items.stream().map(item -> text(item, KIND))
                .sorted(Comparator.comparing(NeedsOperatorKind::fromWireOrOther)).toList();
        var count = row.containsKey(NEEDS_COUNT) ? seconds(row, NEEDS_COUNT) : 0;
        if (count != kinds.size() || !Objects.equals(row.get(kind), kinds.isEmpty() ? null : kinds.getFirst())) {
            found.add("%s needs the operator for %s, it says otherwise".formatted(what, kinds));
        }
    }

    private static List<String> tokens(Answers answers) {
        var found = new ArrayList<String>();
        for (var id : answers.plans()) {
            var process = answers.get(process(id));
            var started = nodes(process).stream().flatMap(node -> children(node, LEAF_TASKS).stream())
                    .filter(task -> !"planned".equals(text(task, STATUS_OF))).toList();
            var measured = started.stream().filter(task -> task.containsKey(TOKENS)).toList();
            var figure = child(process, TOKENS);
            var more = seconds(figure, "total") - measured.stream().mapToLong(task -> seconds(task, TOKENS)).sum();
            if (more != 0) {
                found.add("%s: %d tokens more than its tasks".formatted(id, more));
            }
            var said = seconds(figure, "tasks_measured");
            if (seconds(figure, TASKS_TOTAL) != started.size() || said != measured.size()) {
                found.add("%s: %d of %d tasks are measured, the figure says %d of %d".formatted(id, measured.size(),
                        started.size(), said, seconds(figure, TASKS_TOTAL)));
            }
        }
        return found;
    }

    /** What was used is input or output, and a report says of the same tokens which phase, role and model used them. */
    private static List<String> partsOfTheTokens(Answers answers) {
        var found = new ArrayList<String>();
        for (var id : answers.plans()) {
            compareInputAndOutput(id, child(answers.get(process(id)), TOKENS), found);
        }
        var ofTheEpic = child(answers.get(EPIC), "tokens");
        compareInputAndOutput("the epic", child(ofTheEpic, "total"), found);
        var ofItsPlans = children(ofTheEpic, "plans");
        var beyond = ofItsPlans.stream().mapToLong(plan -> seconds(child(plan, "figure"), "total")).sum()
                + seconds(child(ofTheEpic, "own"), "total") - seconds(child(ofTheEpic, "total"), "total");
        if (ofItsPlans.isEmpty()) {
            found.add("the epic: its tokens name no plan");
        } else if (beyond != 0) {
            found.add("the epic: its plans and its own calls have %d tokens more than its total".formatted(beyond));
        }
        for (var item : children(answers.get(ENDED_WORK), ITEMS)) {
            var usage = child(answers.get(report(text(item, "id"))), TOKEN_USAGE);
            for (var part : TOKENS_BY) {
                TOKEN_FIGURES.forEach((figure, inTheLine) -> {
                    var more = children(usage, part).stream().mapToLong(line -> seconds(line, inTheLine)).sum()
                            - seconds(usage, figure);
                    if (more != 0) {
                        found.add("%s: %s has %d %s more than the report".formatted(text(item, "id"), part, more,
                                figure));
                    }
                });
            }
        }
        return found;
    }

    private static void compareInputAndOutput(String what, Map<String, Object> figure, List<String> found) {
        var more = seconds(figure, "input") + seconds(figure, "output") - seconds(figure, "total");
        if (more != 0) {
            found.add("%s: its input and output are %d tokens more".formatted(what, more));
        }
    }

    private static List<String> epic(Answers answers) {
        var found = new ArrayList<String>();
        var rows = children(answers.get(EPIC), "workstreams").stream()
                .flatMap(stream -> children(stream, "rows").stream()).map(row -> text(row, STATUS_OF)).toList();
        var summary = children(answers.get(PROJECT), "epics").getFirst();
        var over = count(rows, List.of("shipped", "handed back")::contains);
        var staged = count(rows, "staged"::equals);
        compare("plans", seconds(summary, "plans_total"), rows.size(), found);
        compare("plans done", seconds(summary, "plans_done"), over, found);
        compare("staged plans", seconds(summary, "staged_plans_count"), staged, found);
        compare("running plans", seconds(summary, "running_plans_count"), rows.size() - over - staged, found);
        compare("landings", seconds(answers.get(EPIC), "landings"), count(rows, "shipped"::equals), found);
        if (!text(summary, RUNNING_SINCE).equals(summary.get(CREATED_AT))) {
            found.add("the epic started at two instants");
        }
        return found;
    }

    /** The epic repeats how each of its plans divides its time, and what waited in two of them at once counts once. */
    private static List<String> epicTime(Answers answers) {
        var found = new ArrayList<String>();
        var time = child(answers.get(EPIC), TIME);
        var plans = children(time, PLANS);
        var ofTheEpic = answers.plans().stream().filter(id -> answers.get(plan(id)).containsKey("epic_id"))
                .collect(Collectors.toSet());
        if (!plans.stream().map(plan -> text(plan, PLAN_ID)).collect(Collectors.toSet()).equals(ofTheEpic)) {
            found.add("the epic divides the time of %d plans, it has %d".formatted(plans.size(), ofTheEpic.size()));
        }
        plans.stream().filter(plan -> Stream.of(TOTAL, SPLIT, UNMEASURED).anyMatch(
                name -> !Objects.equals(plan.get(name), answers.time(text(plan, PLAN_ID)).get(name))))
                .forEach(plan -> found.add(text(plan, PLAN_ID) + ": the epic divides its time otherwise"));
        var waited = plans.stream().map(plan -> split(plan).getOrDefault("operator", Duration.ZERO)).toList();
        var inAll = duration(time, OPERATOR_SECONDS);
        if (inAll.compareTo(Collections.max(waited)) < 0 || inAll.compareTo(sum(waited.stream())) > 0) {
            found.add("the plans of the epic waited %s for the operator, the epic %s".formatted(waited, inAll));
        }
        return found;
    }

    private static long count(List<String> rows, Predicate<String> status) {
        return rows.stream().filter(status).count();
    }

    private static void compare(String what, long counted, long inTheRows, List<String> found) {
        if (counted != inTheRows) {
            found.add("the epic counts %d %s, its rows %d".formatted(counted, what, inTheRows));
        }
    }

    private static List<String> reports(Answers answers) {
        var found = new ArrayList<String>();
        for (var item : children(answers.get(ENDED_WORK), ITEMS)) {
            var id = text(item, "id");
            var report = answers.get(report(id));
            var process = answers.get(process(id));
            if (!text(report, OUTCOME).equals(text(item, OUTCOME))) {
                found.add("%s: ended %s, the list says %s".formatted(id, text(report, OUTCOME), text(item, OUTCOME)));
            }
            var decided = nodes(process).stream().filter(node -> isDecided(text(node, NODE_ID)))
                    .mapToLong(node -> seconds(node, RUN_COUNT)).sum();
            var records = children(report, DECISION_RECORDS).size();
            if (records != decided) {
                found.add("%s: %d decisions, the process has %d".formatted(id, records, decided));
            }
            var withoutProduct = tasksOfThePlan(process).stream().mapToLong(task -> seconds(task, "attempt") - 1).sum();
            var wasted = children(child(report, TOKEN_USAGE), "waste_records").stream()
                    .filter(waste -> "no_product".equals(text(waste, "waste_class")))
                    .mapToLong(waste -> seconds(waste, "tasks_count")).sum();
            if (wasted != withoutProduct) {
                found.add("%s: %d attempts brought nothing, the report says %d".formatted(id, withoutProduct, wasted));
            }
        }
        return found;
    }

    /** What a report records of its plan, in the words, the form and the order the runtime gives them. */
    private static List<String> records(Answers answers) {
        var found = new ArrayList<String>();
        for (var item : children(answers.get(ENDED_WORK), ITEMS)) {
            var id = text(item, "id");
            var report = answers.get(report(id));
            children(report, DECISION_RECORDS).stream().filter(decision -> !namesItsPlace(decision)).forEach(decision ->
                    found.add("%s: %s was answered where nobody answers".formatted(id, text(decision, "id"))));
            var kinds = children(report, OWN_CALLS).stream().map(call -> text(call, KIND)).toList();
            var known = kinds.stream().filter(OWN_CALL_KINDS::contains)
                    .sorted(Comparator.comparingInt(OWN_CALL_KINDS::indexOf)).toList();
            if (!report.containsKey(OWN_CALLS) || !kinds.equals(known)) {
                found.add("%s: its own calls are %s, not shortcuts and then design calls".formatted(id, kinds));
            }
            var usage = child(report, TOKEN_USAGE);
            var reason = String.valueOf(usage.get(UNMEASURED_REASON));
            var complete = seconds(usage, "tasks_measured") == seconds(usage, TASKS_TOTAL);
            if (!complete && !UNMEASURED_REASONS.contains(reason)) {
                found.add("%s: %s is no reason for a task without tokens".formatted(id, reason));
            }
        }
        return found;
    }

    /** The operator answers in the terminal, which is no device, or on a paired device. Nobody else has a place. */
    private static boolean namesItsPlace(Map<String, Object> decision) {
        return switch (text(decision, "by")) {
            case "operator", "delegated" -> isAPlace(decision);
            case "quorum", "withdrawn" -> !decision.containsKey(CHANNEL) && !decision.containsKey(DEVICE);
            default -> false;
        };
    }

    private static boolean isAPlace(Map<String, Object> decision) {
        if ("cli".equals(decision.get(CHANNEL))) {
            return !decision.containsKey(DEVICE);
        }
        return "web".equals(decision.get(CHANNEL)) && decision.get(DEVICE) instanceof String name && !name.isBlank();
    }

    /** The places of a process an answer of the operator or of a quorum is recorded for. */
    private static boolean isDecided(String nodeId) {
        return Stream.of("/decision.closed", "/sanity.question", ".waiver-wait").anyMatch(nodeId::endsWith);
    }
}
