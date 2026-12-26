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
import static de.planmarshall.mock.TypicalRunAnswers.EPIC_PROCESS;
import static de.planmarshall.mock.TypicalRunAnswers.PLAN;
import static de.planmarshall.mock.TypicalRunAnswers.PLANS;
import static de.planmarshall.mock.TypicalRunAnswers.PLAN_ID;
import static de.planmarshall.mock.TypicalRunAnswers.SPLIT;
import static de.planmarshall.mock.TypicalRunAnswers.STATES;
import static de.planmarshall.mock.TypicalRunAnswers.TIME;
import static de.planmarshall.mock.TypicalRunAnswers.UNMEASURED;
import static de.planmarshall.mock.TypicalRunAnswers.child;
import static de.planmarshall.mock.TypicalRunAnswers.children;
import static de.planmarshall.mock.TypicalRunAnswers.duration;
import static de.planmarshall.mock.TypicalRunAnswers.nodes;
import static de.planmarshall.mock.TypicalRunAnswers.openWaits;
import static de.planmarshall.mock.TypicalRunAnswers.plan;
import static de.planmarshall.mock.TypicalRunAnswers.process;
import static de.planmarshall.mock.TypicalRunAnswers.report;
import static de.planmarshall.mock.TypicalRunAnswers.split;
import static de.planmarshall.mock.TypicalRunAnswers.sum;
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


import org.jspecify.annotations.Nullable;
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
 * Where the time of the plans of the scenario {@code typical-run} went, in the form of the Runtime &amp; Interaction
 * Model Specification, <em>Where the Time Went</em>, and by the rules of the engine ({@code pm-mcp-core}, plan
 * PLAN-CL-111): what a client may rely on.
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
    private static final String PHASES = "phases";
    private static final String QUEUED_SECONDS = "queued_seconds";
    private static final String REASON = "reason";
    private static final String REASONS = "reasons";
    private static final String SECONDS = "seconds";

    /** The members the specification gives each object of a time, by the name the object stands under. */
    private static final Map<String, Set<String>> MEMBERS = Map.of(
            TIME, Set.of("started_at", "ended_at", "as_of", "total_seconds", "now", SPLIT, UNMEASURED, REASONS, PHASES),
            "now", Set.of("node_id", "entered_at", "waits"),
            "waits", Set.of("group", REASON, "since", "expected_seconds", "last_change", "subject"),
            "subject", Set.of("kind", "link"),
            SPLIT, Set.of("group", SECONDS, QUEUED_SECONDS),
            UNMEASURED, Set.of(SECONDS, REASONS),
            REASONS, Set.of(REASON, SECONDS, "count"),
            PHASES, Set.of("phase", "runs", "total_seconds", SPLIT, UNMEASURED));
    private static final Map<String, Set<String>> MEMBERS_OF_AN_EPIC = Map.of(
            TIME, Set.of("started_at", "ended_at", "as_of", "total_seconds", OPERATOR_SECONDS, "at_least", PLANS),
            PLANS, Set.of(PLAN_ID, "total_seconds", SPLIT, UNMEASURED));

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

    @ParameterizedTest(name = "{0}")
    @MethodSource("states")
    @DisplayName("No answer has a member the specification does not name: a client would come to rely on it")
    void membersOfTheSpecification(String state) {
        var answers = served(state);
        var strange = answers.plans().stream().flatMap(id -> Stream.of(plan(id), report(id))).map(answers::find)
                .filter(answer -> answer.containsKey(TIME))
                .flatMap(answer -> strangers(TIME, answer.get(TIME), MEMBERS));

        assertAll(
                () -> assertEquals(List.of(), strange.distinct().toList(), "of the plans"),
                () -> assertEquals(List.of(),
                        strangers(TIME, timeOfTheEpic(state), MEMBERS_OF_AN_EPIC).distinct().toList(), "of the epic"),
                () -> assertFalse(answers.get(EPIC_PROCESS).containsKey(TIME), "stands in the epic's resource alone"));
    }

    @Test
    @DisplayName("The search for such members finds one at every depth")
    void strangersAreFound() {
        var wait = Map.of("group", BUILD, "subject", Map.of("kind", "job", "title", "a name"));
        var time = Map.of("as_of", "now", "running", true, "now", Map.of("waits", List.of(wait)));

        assertEquals(Set.of("time.running", "subject.title"),
                strangers(TIME, time, MEMBERS).collect(Collectors.toSet()));
    }

    /** The members of an object and of those below it that are not named for the place where it stands. */
    private static Stream<String> strangers(String name, @Nullable Object value, Map<String, Set<String>> members) {
        if (value instanceof List<?> list) {
            return list.stream().flatMap(item -> strangers(name, item, members));
        }
        if (!(value instanceof Map<?, ?> object)) {
            return Stream.of();
        }
        var named = Objects.requireNonNull(members.getOrDefault(name, MEMBERS.get(name)), name);
        return object.entrySet().stream().flatMap(member -> named.contains(member.getKey().toString())
                ? strangers(member.getKey().toString(), member.getValue(), members)
                : Stream.of(name + "." + member.getKey()));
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
                    () -> assertEquals(age(time, question).minus(night),
                            split(phase(time, EXECUTE)).get(OPERATOR)));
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
                    () -> assertEquals(OPERATOR_WAIT, child(row, "wait").get(REASON)),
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
                    () -> assertTrue(duration(build, "elapsed_seconds").compareTo(waited) > 0,
                            "the build began before the question"),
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
                    () -> assertEquals(waited.multipliedBy(2), reason(time, "ci")),
                    () -> assertEquals(waited.multipliedBy(2), reason(time, "review_bot_window")));
        }
    }

    @Nested
    @DisplayName("What no record says is a part of its own beside the groups, never the time of the runtime")
    class Unmeasured {

        @Test
        @DisplayName("It takes the place of what waited outside and for other plans, and names what is missing")
        void takesThePlaceOfTheMissingRecords() {
            var complete = split(served(MERGED).time(PLAN));
            var ordinary = served(TODAY).time(PLAN);
            var parts = split(ordinary);

            assertAll(
                    () -> assertEquals(complete.get(EXTERNAL).plus(complete.get("other_work")), parts.get(UNMEASURED)),
                    () -> assertEquals(complete.get("runtime"), parts.get("runtime")),
                    () -> assertEquals(List.of("ci", "merge_mutex", "merge_queue", "review_bot_window"),
                            unmeasured(ordinary).get(REASONS)),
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
                    () -> assertTrue(parts.getOrDefault(UNMEASURED, Duration.ZERO).toHours() >= 2,
                            "the checks before: " + parts));
        }

        @Test
        @DisplayName("It can be the largest part: a small plan waits most of its time for what stands outside")
        void canBeTheLargestPart() {
            var parts = split(child(served(TODAY).get(report("ticket-text")), TIME));

            assertEquals(UNMEASURED, Collections.max(parts.entrySet(), Map.Entry.comparingByValue()).getKey());
        }

        @Test
        @DisplayName("It is absent where every wait has its record, in the whole and in each phase")
        void absentWhereAllIsMeasured() {
            var time = served(MERGED).time(PLAN);

            assertAll(
                    () -> assertFalse(time.containsKey(UNMEASURED)),
                    () -> assertEquals(List.of(), children(time, PHASES).stream()
                            .filter(phase -> phase.containsKey(UNMEASURED)).toList()),
                    () -> assertEquals(Set.of("finalize"), children(served(TODAY).time(PLAN), PHASES).stream()
                            .filter(phase -> phase.containsKey(UNMEASURED)).map(phase -> text(phase, "phase"))
                            .collect(Collectors.toSet())));
        }

        private static Map<String, Object> unmeasured(Map<String, Object> divided) {
            return divided.containsKey(UNMEASURED) ? child(divided, UNMEASURED) : Map.of();
        }
    }

    @Test
    @DisplayName("A figure in seconds has decimals where an instant has them, and its parts add up all the same")
    void decimals() {
        var running = served("finalize.concurrent-wait");
        var ended = child(served(MERGED).get(report(BESIDE)), TIME);

        assertAll(
                () -> assertTrue(hasDecimals(running.time(BESIDE)), "a running plan: " + split(running.time(BESIDE))),
                () -> assertTrue(hasDecimals(ended), "its report: " + split(ended)),
                () -> assertTrue(STATES.stream().map(TypicalRunTimeTest::timeOfTheEpic)
                        .anyMatch(time -> duration(time, OPERATOR_SECONDS).toMillisPart() > 0), "its epic"));
    }

    private static boolean hasDecimals(Map<String, Object> time) {
        return split(time).values().stream().anyMatch(part -> part.toMillisPart() > 0);
    }

    @Nested
    @DisplayName("The work of the models")
    class Models {

        @Test
        @DisplayName("holds the wait for a model slot as a figure of its own, over all phases the same")
        void queueInsideModels() {
            var time = served(MERGED).time(PLAN);
            var queued = duration(part(time, MODELS), QUEUED_SECONDS);
            var most = split(time).get(MODELS).dividedBy(4);
            var ofThePhases = sum(children(time, PHASES).stream().filter(phase -> split(phase).containsKey(MODELS))
                    .map(phase -> duration(part(phase, MODELS), QUEUED_SECONDS)));

            assertAll(
                    () -> assertTrue(queued.toMinutes() >= 10 && queued.compareTo(most) < 0, "queued: " + queued),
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

            assertEquals(Duration.between(instant(time, "started_at"), instant(time, "as_of")),
                    duration(time, "total_seconds"));
        }

        @Test
        @DisplayName("counts the time several of its plans waited for the operator once")
        void unionOfTheWaits() {
            var time = timeOfTheEpic(MERGED);
            var ofThePlans = sum(children(time, PLANS).stream()
                    .map(plan -> split(plan).getOrDefault(OPERATOR, Duration.ZERO)));

            assertAll(
                    () -> assertEquals(Duration.parse("PT17H54M46.582S"), duration(time, OPERATOR_SECONDS)),
                    () -> assertTrue(duration(time, OPERATOR_SECONDS).compareTo(ofThePlans) < 0,
                            "the plans together " + ofThePlans));
        }

        @Test
        @DisplayName("says that this time is a minimum once a plan of it was deleted, and only then")
        void minimumWithADeletedPlan() {
            var minimum = STATES.stream().collect(Collectors.toMap(state -> state,
                    state -> String.valueOf(timeOfTheEpic(state).get("at_least"))));
            var expected = STATES.stream().collect(Collectors.toMap(state -> state,
                    state -> String.valueOf(TODAY_RUNNING.equals(state))));

            assertEquals(expected, minimum);
        }

        @Test
        @DisplayName("has no figure of a deleted plan; what is left of it says when it ended and was deleted")
        void deletedPlanHasNoTime() {
            var answers = served(TODAY_RUNNING);
            var left = answers.find(plan(DELETED));

            assertAll(
                    () -> assertEquals(Set.of(PLAN, BESIDE, "sync-status-view"), plansOfTheEpic(TODAY_RUNNING)),
                    () -> assertEquals(Set.of(PLAN, BESIDE, "sync-status-view", DELETED), plansOfTheEpic(MERGED)),
                    () -> assertEquals(Set.of(PLAN_ID, "title", "state", "outcome", "ended_at", DELETED_AT),
                            left.keySet()),
                    () -> assertEquals("deleted", left.get("state")),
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

        private static Set<String> plansOfTheEpic(String state) {
            return children(timeOfTheEpic(state), PLANS).stream().map(plan -> text(plan, PLAN_ID))
                    .collect(Collectors.toSet());
        }
    }

    private static Map<String, Object> timeOfTheEpic(String state) {
        return child(served(state).get(EPIC), TIME);
    }

    private static Map<String, Object> phase(Map<String, Object> time, String name) {
        return children(time, PHASES).stream().filter(phase -> name.equals(text(phase, "phase"))).findFirst()
                .orElseThrow();
    }

    private static Map<String, Object> part(Map<String, Object> divided, String group) {
        return children(divided, "split").stream().filter(part -> group.equals(text(part, "group"))).findFirst()
                .orElse(Map.of());
    }

    private static List<String> reasons(List<Map<String, Object>> waits) {
        return waits.stream().map(wait -> text(wait, REASON)).toList();
    }

    private static Duration reason(Map<String, Object> time, String name) {
        return sum(children(time, REASONS).stream().filter(row -> name.equals(text(row, REASON)))
                .map(row -> duration(row, SECONDS)));
    }

    /** How long a wait has been open, by the clock. */
    private static Duration age(Map<String, Object> time, Map<String, Object> wait) {
        return Duration.between(instant(wait, "since"), instant(time, "as_of"));
    }

    private static Instant instant(Map<String, Object> object, String name) {
        return Instant.parse(text(object, name));
    }
}
