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

import static de.planmarshall.mock.TypicalRunAnswers.STATES;
import static de.planmarshall.mock.TypicalRunAnswers.child;
import static de.planmarshall.mock.TypicalRunAnswers.children;
import static de.planmarshall.mock.TypicalRunAnswers.openWaits;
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

    private static final String DELETED = "seat-cache";

    private static final Map<String, Answers> SERVED = new LinkedHashMap<>();

    @BeforeAll
    static void readEveryState() throws Exception {
        SERVED.clear();
        SERVED.putAll(TypicalRunAnswers.readEveryState());
    }

    static Stream<String> states() {
        return STATES.stream();
    }

    private static Answers served(String state) {
        return Objects.requireNonNull(SERVED.get(state), state);
    }

    @Nested
    @DisplayName("An instant counts once, in the first group that covers it")
    class CountingOrder {

        @Test
        @DisplayName("The sleep of the machine comes before a question that stays open over the night")
        void sleepBeforeQuestion() {
            var time = child(plan("machine.slept", "conflict-rules"), "time");
            var question = openWaits(time).getFirst();
            var night = reason(time, "asleep");

            assertAll(
                    () -> assertEquals("operator_wait", text(question, "reason")),
                    () -> assertEquals(night, split(time).get("asleep")),
                    () -> assertEquals(age(time, question) - night, split(phase(time, "execute")).get("operator")));
        }

        @Test
        @DisplayName("A question comes before the pause: the plan waits for the operator")
        void questionBeforePause() {
            var answers = served("plan.paused-with-question");
            var waits = openWaits(answers.time());

            assertAll(
                    () -> assertEquals(List.of("operator_wait", "paused"),
                            waits.stream().map(wait -> text(wait, "reason")).toList()),
                    () -> assertEquals("waiting_for_you", text(answers.row(), "phase_state")),
                    () -> assertEquals("operator_wait", text(child(child(answers.row(), "time"), "wait"), "reason")),
                    () -> assertEquals(age(answers.time(), waits.getLast()), reason(answers.time(), "paused")),
                    () -> assertFalse(split(answers.time()).containsKey("paused"), "the pause has no share of its own"));
        }

        @Test
        @DisplayName("A question comes before the build that runs beside it")
        void questionBeforeBuild() {
            var time = served("decision.while-build-runs").time();
            var question = openWaits(time).getFirst();

            assertEquals(reason(time, "build") - age(time, question), split(time).get("build"));
        }

        @Test
        @DisplayName("A pause comes before the checks that run on")
        void pauseBeforeChecks() {
            var time = served("plan.paused").time();
            var pause = openWaits(time).getFirst();

            assertAll(
                    () -> assertEquals("paused", text(pause, "reason")),
                    () -> assertEquals(age(time, pause), split(time).get("paused")));
        }
    }

    @Nested
    @DisplayName("What no record says is a part of its own, never the time of the runtime")
    class Unmeasured {

        @Test
        @DisplayName("It takes the place of what waited outside and for other plans, and names what is missing")
        void takesThePlaceOfTheMissingRecords() {
            var complete = split(served("ended.merged").time());
            var ordinary = served("time.unmeasured").time();
            var parts = split(ordinary);

            assertAll(
                    () -> assertEquals(complete.get("external") + complete.get("other_work"), parts.get("unmeasured")),
                    () -> assertEquals(complete.get("runtime"), parts.get("runtime")),
                    () -> assertEquals(List.of("ci", "merge_mutex", "merge_queue", "review_bot_window"),
                            part(ordinary, "unmeasured").get("reasons")),
                    () -> assertEquals(Set.of("operator_wait", "integrity_hold", "paused", "asleep", "model_job", "build",
                            "git"), children(ordinary, "reasons").stream().map(row -> text(row, "reason"))
                            .collect(Collectors.toSet())));
        }

        @Test
        @DisplayName("A wait that is open is known without a record, the ones before it are not")
        void openWaitIsKnown() {
            var time = served("time.unmeasured-running").time();
            var checks = openWaits(time).getFirst();

            assertAll(
                    () -> assertEquals("ci", text(checks, "reason")),
                    () -> assertEquals(age(time, checks), split(time).get("external")),
                    () -> assertTrue(split(time).getOrDefault("unmeasured", 0L) > 2 * 3600L, "the checks of seven rounds"));
        }

        @Test
        @DisplayName("It can be the largest part: a small plan waits most of its time for what stands outside")
        void canBeTheLargestPart() {
            var report = Objects.requireNonNull(served("time.unmeasured").completions().get("ticket-text"));
            var parts = split(child(report, "time"));

            assertEquals("unmeasured", Collections.max(parts.entrySet(), Map.Entry.comparingByValue()).getKey());
        }
    }

    @Nested
    @DisplayName("The work of the models")
    class Models {

        @Test
        @DisplayName("holds the wait for a model slot as a figure of its own, over all phases the same")
        void queueInsideModels() {
            var time = served("ended.merged").time();
            var models = part(time, "models");
            var queued = seconds(models, "queued_seconds");
            var ofThePhases = children(time, "phases").stream().filter(phase -> split(phase).containsKey("models"))
                    .mapToLong(phase -> seconds(part(phase, "models"), "queued_seconds")).sum();

            assertAll(
                    () -> assertTrue(queued > 600 && queued < seconds(models, "seconds") / 4, "queued " + queued + " s"),
                    () -> assertEquals(queued, ofThePhases));
        }

        @Test
        @DisplayName("holds the build a model runs in its task, which is no build of the runtime")
        void buildOfATask() {
            var answers = served("execute.early");
            var calls = answers.activity().stream().filter(entry -> entry.containsKey("tool"))
                    .map(entry -> text(child(entry, "tool"), "target")).toList();

            assertAll(
                    () -> assertTrue(calls.contains("./gradlew :app:testBooking"), "the model builds: " + calls),
                    () -> assertEquals(List.of("model_job"),
                            openWaits(answers.time()).stream().map(wait -> text(wait, "reason")).toList()));
        }
    }

    @Nested
    @DisplayName("An epic")
    class Epic {

        @ParameterizedTest(name = "{0}")
        @MethodSource("de.planmarshall.mock.TypicalRunTimeTest#states")
        @DisplayName("has its own span, whatever its plans took")
        void ownSpan(String state) {
            var time = child(served(state).epicProcess(), "time");

            assertEquals(Duration.between(instant(time, "started_at"), instant(time, "as_of")).toSeconds(),
                    seconds(time, "total_seconds"));
        }

        @Test
        @DisplayName("counts the time several of its plans waited for the operator once")
        void unionOfTheWaits() {
            var time = child(served("ended.merged").epicProcess(), "time");
            var ofThePlans = children(time, "plans").stream()
                    .mapToLong(plan -> split(plan).getOrDefault("operator", 0L)).sum();

            assertAll(
                    () -> assertEquals(14 * 3600L + 42 * 60 + 15, seconds(time, "operator_seconds")),
                    () -> assertTrue(seconds(time, "operator_seconds") < ofThePlans, "the plans together " + ofThePlans));
        }

        @Test
        @DisplayName("says that this time is a minimum once a plan of it was deleted, and only then")
        void minimumWithADeletedPlan() {
            var floors = STATES.stream()
                    .filter(state -> Boolean.TRUE.equals(child(served(state).epicProcess(), "time").get("operator_is_floor")))
                    .toList();

            assertEquals(List.of("time.unmeasured-running"), floors);
        }

        @Test
        @DisplayName("names a deleted plan without a figure, and nothing else of the plan is left")
        void deletedPlanHasNoTime() {
            var answers = served("time.unmeasured-running");
            var entry = children(child(answers.epicProcess(), "time"), "plans").stream()
                    .filter(plan -> DELETED.equals(text(plan, "plan_id"))).findFirst().orElseThrow();

            assertAll(
                    () -> assertEquals(List.of("plan_id", "deleted_at"), List.copyOf(entry.keySet())),
                    () -> assertFalse(answers.plans().containsKey(DELETED), "its resource"),
                    () -> assertFalse(answers.completions().containsKey(DELETED), "its report"),
                    () -> assertFalse(children(answers.ended(), "items").stream()
                            .anyMatch(item -> DELETED.equals(text(item, "id"))), "its place in the ended work"));
        }
    }

    private static Map<String, Object> plan(String state, String planId) {
        return Objects.requireNonNull(served(state).plans().get(planId), planId);
    }

    private static Map<String, Object> phase(Map<String, Object> time, String name) {
        return children(time, "phases").stream().filter(phase -> name.equals(text(phase, "phase"))).findFirst()
                .orElseThrow();
    }

    private static Map<String, Object> part(Map<String, Object> divided, String group) {
        return children(divided, "split").stream().filter(part -> group.equals(text(part, "group"))).findFirst()
                .orElse(Map.of());
    }

    private static long reason(Map<String, Object> time, String name) {
        return children(time, "reasons").stream().filter(row -> name.equals(text(row, "reason")))
                .mapToLong(row -> seconds(row, "seconds")).sum();
    }

    /** How long a wait has been open, by the clock. */
    private static long age(Map<String, Object> time, Map<String, Object> wait) {
        return Duration.between(instant(wait, "since"), instant(time, "as_of")).toSeconds();
    }

    private static Instant instant(Map<String, Object> object, String name) {
        return Instant.parse(text(object, name));
    }
}
