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
import static de.planmarshall.mock.TypicalRunAnswers.EPIC_PROCESS;
import static de.planmarshall.mock.TypicalRunAnswers.PLAN;
import static de.planmarshall.mock.TypicalRunAnswers.PLANS;
import static de.planmarshall.mock.TypicalRunAnswers.PLAN_ID;
import static de.planmarshall.mock.TypicalRunAnswers.STATES;
import static de.planmarshall.mock.TypicalRunAnswers.TIME;
import static de.planmarshall.mock.TypicalRunAnswers.child;
import static de.planmarshall.mock.TypicalRunAnswers.children;
import static de.planmarshall.mock.TypicalRunAnswers.nodes;
import static de.planmarshall.mock.TypicalRunAnswers.openWaits;
import static de.planmarshall.mock.TypicalRunAnswers.plan;
import static de.planmarshall.mock.TypicalRunAnswers.process;
import static de.planmarshall.mock.TypicalRunAnswers.report;
import static de.planmarshall.mock.TypicalRunAnswers.seconds;
import static de.planmarshall.mock.TypicalRunAnswers.split;
import static de.planmarshall.mock.TypicalRunAnswers.text;
import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.time.Instant;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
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

import de.planmarshall.mock.TypicalRunAnswers.Answers;

/**
 * Where the time of the plans of the scenario {@code typical-run} went, by the rules the engine has answered
 * ({@code pm-mcp-core}, plan PLAN-CL-111): what a client may rely on, whatever form the wire gives it.
 */
@DisplayName("TypicalRunTime")
@EnabledOnOs({OS.MAC, OS.LINUX})
class TypicalRunTimeTest {

    private static final String BESIDE = "conflict-rules";
    private static final String DELETED = "seat-cache";
    private static final String BUILD_RUNS_BESIDE = "decision.while-build-runs";
    private static final String MERGED = "ended.merged";
    private static final String TODAY = "time.unmeasured";
    private static final String TODAY_RUNNING = "time.unmeasured-running";

    private static final String ASLEEP = "asleep";
    private static final String BUILD = "build";
    private static final String DELETED_AT = "deleted_at";
    private static final String EXECUTE = "execute";
    private static final String EXTERNAL = "external";
    private static final String MODELS = "models";
    private static final String OPERATOR = "operator";
    private static final String OPERATOR_SECONDS = "operator_seconds";
    private static final String OPERATOR_WAIT = "operator_wait";
    private static final String PAUSED = "paused";
    private static final String QUEUED_SECONDS = "queued_seconds";
    private static final String REASON = "reason";
    private static final String REASONS = "reasons";
    private static final String UNMEASURED = "unmeasured";

    private static final Map<String, Answers> BY_STATE = new LinkedHashMap<>();

    @BeforeAll
    static void readEveryState() throws Exception {
        BY_STATE.clear();
        BY_STATE.putAll(TypicalRunAnswers.readEveryState());
    }

    static Stream<String> states() {
        return STATES.stream();
    }

    private static Answers served(String state) {
        return Objects.requireNonNull(BY_STATE.get(state), state);
    }

    @Nested
    @DisplayName("An instant counts once, in the first group that covers it")
    class CountingOrder {

        @Test
        @DisplayName("The sleep of the machine comes before a question that stays open over the night")
        void sleepBeforeQuestion() {
            var time = served("machine.slept").time(BESIDE);
            var question = openWaits(time).getFirst();
            var night = reason(time, ASLEEP);

            assertAll(
                    () -> assertEquals(OPERATOR_WAIT, text(question, REASON)),
                    () -> assertEquals(night, split(time).get(ASLEEP)),
                    () -> assertEquals(age(time, question) - night, split(phase(time, EXECUTE)).get(OPERATOR)));
        }

        @Test
        @DisplayName("A question comes before the pause: the plan waits for the operator")
        void questionBeforePause() {
            var answers = served("plan.paused-with-question");
            var time = answers.time(PLAN);
            var row = Objects.requireNonNull(answers.rows().get(PLAN));

            assertAll(
                    () -> assertEquals(List.of(OPERATOR_WAIT, PAUSED), reasons(openWaits(time))),
                    () -> assertEquals("waiting_for_you", text(row, "phase_state")),
                    () -> assertEquals(OPERATOR_WAIT, text(child(child(row, TIME), "wait"), REASON)),
                    () -> assertEquals(age(time, openWaits(time).getLast()), reason(time, PAUSED)),
                    () -> assertFalse(split(time).containsKey(PAUSED), "the pause has no share of its own"));
        }

        @Test
        @DisplayName("A question comes before the build a model started: it runs on beside it and has no share")
        void questionBeforeBuild() {
            var answers = served(BUILD_RUNS_BESIDE);
            var time = answers.time(PLAN);
            var waited = age(time, openWaits(time).getFirst());
            var build = children(child(answers.get(plan(PLAN)), "bounds"), "running_jobs").getFirst();

            assertAll(
                    () -> assertEquals(waited, split(phase(time, EXECUTE)).get(OPERATOR)),
                    () -> assertTrue(seconds(build, "elapsed_seconds") > waited, "the build began before the question"),
                    () -> assertEquals(reason(time, BUILD), split(time).get(BUILD)));
        }

        @Test
        @DisplayName("A pause comes before the checks that run on")
        void pauseBeforeChecks() {
            var time = served("plan.paused").time(PLAN);
            var pause = openWaits(time).getFirst();

            assertAll(
                    () -> assertEquals(PAUSED, text(pause, REASON)),
                    () -> assertEquals(age(time, pause), split(time).get(PAUSED)));
        }

        @Test
        @DisplayName("A build that waits for its slot counts as a build from the start")
        void buildInTheQueue() {
            var time = served(BUILD_RUNS_BESIDE).time(BESIDE);
            var build = openWaits(time).getFirst();

            assertAll(
                    () -> assertEquals(BUILD, text(build, REASON)),
                    () -> assertEquals(age(time, build), split(phase(time, EXECUTE)).get(BUILD)));
        }

        @Test
        @DisplayName("Each reason keeps a sum of its own: checks and reviews that wait at once exceed their part")
        void reasonsOverlap() {
            var time = served("finalize.concurrent-wait").time(PLAN);
            var waited = age(time, openWaits(time).getFirst());

            assertAll(
                    () -> assertEquals(waited, split(time).get(EXTERNAL)),
                    () -> assertEquals(2 * waited, reason(time, "ci")),
                    () -> assertEquals(2 * waited, reason(time, "review_bot_window")));
        }
    }

    @Nested
    @DisplayName("What no record says is a part of its own, never the time of the runtime")
    class Unmeasured {

        @Test
        @DisplayName("It takes the place of what waited outside and for other plans, and names what is missing")
        void takesThePlaceOfTheMissingRecords() {
            var complete = split(served(MERGED).time(PLAN));
            var ordinary = served(TODAY).time(PLAN);
            var parts = split(ordinary);

            assertAll(
                    () -> assertEquals(complete.get(EXTERNAL) + complete.get("other_work"), parts.get(UNMEASURED)),
                    () -> assertEquals(complete.get("runtime"), parts.get("runtime")),
                    () -> assertEquals(List.of("ci", "merge_mutex", "merge_queue", "review_bot_window"),
                            part(ordinary, UNMEASURED).get(REASONS)),
                    () -> assertEquals(
                            Set.of(OPERATOR_WAIT, "integrity_hold", PAUSED, ASLEEP, "model_job", BUILD, "git"),
                            Set.copyOf(reasons(children(ordinary, REASONS)))));
        }

        @Test
        @DisplayName("A wait that is open is known without a record, the ones before it are not")
        void openWaitIsKnown() {
            var time = served(TODAY_RUNNING).time(PLAN);
            var checks = openWaits(time).getFirst();
            var parts = split(time);

            assertAll(
                    () -> assertEquals("ci", text(checks, REASON)),
                    () -> assertEquals(age(time, checks), parts.get(EXTERNAL)),
                    () -> assertTrue(parts.getOrDefault(UNMEASURED, 0L) > 2 * 3600L, "the checks before: " + parts));
        }

        @Test
        @DisplayName("It can be the largest part: a small plan waits most of its time for what stands outside")
        void canBeTheLargestPart() {
            var parts = split(child(served(TODAY).get(report("ticket-text")), TIME));

            assertEquals(UNMEASURED, Collections.max(parts.entrySet(), Map.Entry.comparingByValue()).getKey());
        }
    }

    @Nested
    @DisplayName("The work of the models")
    class Models {

        @Test
        @DisplayName("holds the wait for a model slot as a figure of its own, over all phases the same")
        void queueInsideModels() {
            var time = served(MERGED).time(PLAN);
            var models = part(time, MODELS);
            var queued = seconds(models, QUEUED_SECONDS);
            var ofThePhases = children(time, "phases").stream().filter(phase -> split(phase).containsKey(MODELS))
                    .mapToLong(phase -> seconds(part(phase, MODELS), QUEUED_SECONDS)).sum();

            assertAll(
                    () -> assertTrue(queued > 600 && queued < seconds(models, "seconds") / 4, "queued: " + queued),
                    () -> assertEquals(queued, ofThePhases));
        }

        @Test
        @DisplayName("holds the build a model runs in its task, which is no build of the runtime")
        void buildOfATask() {
            var answers = served("execute.early");
            var link = nodes(answers.get(process(PLAN))).stream()
                    .flatMap(node -> children(node, "leaf_tasks").stream()).map(task -> task.get("activity_link"))
                    .filter(Objects::nonNull).map(Object::toString).findFirst().orElseThrow();
            var calls = children(answers.get(link), "entries").stream().filter(entry -> entry.containsKey("tool"))
                    .map(entry -> text(child(entry, "tool"), "target")).toList();

            assertAll(
                    () -> assertTrue(calls.contains("./gradlew :app:testBooking"), "the model builds: " + calls),
                    () -> assertEquals(List.of("model_job"), reasons(openWaits(answers.time(PLAN)))));
        }
    }

    @Nested
    @DisplayName("An epic")
    class Epic {

        @ParameterizedTest(name = "{0}")
        @MethodSource("de.planmarshall.mock.TypicalRunTimeTest#states")
        @DisplayName("has its own span, whatever its plans took")
        void ownSpan(String state) {
            var time = timeOfTheEpic(state);

            assertEquals(Duration.between(instant(time, "started_at"), instant(time, "as_of")).toSeconds(),
                    seconds(time, "total_seconds"));
        }

        @Test
        @DisplayName("counts the time several of its plans waited for the operator once")
        void unionOfTheWaits() {
            var time = timeOfTheEpic(MERGED);
            var ofThePlans = children(time, PLANS).stream()
                    .mapToLong(plan -> split(plan).getOrDefault(OPERATOR, 0L)).sum();

            assertAll(
                    () -> assertEquals(17 * 3600L + 54 * 60 + 47, seconds(time, OPERATOR_SECONDS)),
                    () -> assertTrue(seconds(time, OPERATOR_SECONDS) < ofThePlans, "the plans together " + ofThePlans));
        }

        @Test
        @DisplayName("says that this time is a minimum once a plan of it was deleted, and only then")
        void minimumWithADeletedPlan() {
            var floors = STATES.stream()
                    .filter(state -> Boolean.TRUE.equals(timeOfTheEpic(state).get("operator_is_floor"))).toList();

            assertEquals(List.of(TODAY_RUNNING), floors);
        }

        @Test
        @DisplayName("names a deleted plan without a figure; what is left of it says when it ended and was deleted")
        void deletedPlanHasNoTime() {
            var answers = served(TODAY_RUNNING);
            var entry = children(timeOfTheEpic(TODAY_RUNNING), PLANS).stream()
                    .filter(plan -> DELETED.equals(text(plan, PLAN_ID))).findFirst().orElseThrow();
            var left = answers.find(plan(DELETED));

            assertAll(
                    () -> assertEquals(Set.of(PLAN_ID, DELETED_AT), entry.keySet()),
                    () -> assertEquals(Set.of(PLAN_ID, "title", "state", "outcome", "ended_at", DELETED_AT),
                            left.keySet()),
                    () -> assertEquals("deleted", left.get("state")),
                    () -> assertEquals(entry.get(DELETED_AT), left.get(DELETED_AT)),
                    () -> assertEquals(left, withoutVersion(answers.find(process(DELETED)))),
                    () -> assertFalse(children(answers.get(ENDED_WORK), "items").stream()
                            .anyMatch(item -> DELETED.equals(text(item, "id"))), "its place in the ended work"));
        }

        /** The mock gives whatever the address of a process answers an instance version, a deleted plan's too. */
        private static Map<String, Object> withoutVersion(Map<String, Object> process) {
            var answer = new LinkedHashMap<>(process);
            answer.remove("instance_version");
            return answer;
        }

        private static Map<String, Object> timeOfTheEpic(String state) {
            return child(served(state).get(EPIC_PROCESS), TIME);
        }
    }

    private static Map<String, Object> phase(Map<String, Object> time, String name) {
        return children(time, "phases").stream().filter(phase -> name.equals(text(phase, "phase"))).findFirst()
                .orElseThrow();
    }

    private static Map<String, Object> part(Map<String, Object> divided, String group) {
        return children(divided, "split").stream().filter(part -> group.equals(text(part, "group"))).findFirst()
                .orElse(Map.of());
    }

    private static List<String> reasons(List<Map<String, Object>> waits) {
        return waits.stream().map(wait -> text(wait, REASON)).toList();
    }

    private static long reason(Map<String, Object> time, String name) {
        return children(time, REASONS).stream().filter(row -> name.equals(text(row, REASON)))
                .collect(Collectors.summingLong(row -> seconds(row, "seconds")));
    }

    /** How long a wait has been open, by the clock. */
    private static long age(Map<String, Object> time, Map<String, Object> wait) {
        return Duration.between(instant(wait, "since"), instant(time, "as_of")).toSeconds();
    }

    private static Instant instant(Map<String, Object> object, String name) {
        return Instant.parse(text(object, name));
    }
}
