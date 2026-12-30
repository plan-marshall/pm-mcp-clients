/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.api.time;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import de.planmarshall.api.control.EpicResource;
import de.planmarshall.api.json.JsonFormatException;
import de.planmarshall.api.json.JsonNumber;
import de.planmarshall.api.json.JsonTree;
import de.planmarshall.api.overview.ActivePlanSummary;
import de.planmarshall.api.report.PlanCompletionReport;

/**
 * The time of a plan on the wire ({@code time} of the plan's resource, of its completion report and of an
 * epic, and the short form of a row): every member is read, a figure keeps its three decimals, and a
 * group, reason or kind of subject this client does not know is kept as text.
 */
@DisplayName("PlanTimeContractTest")
@EnableGeneratorController
class PlanTimeContractTest {

    private static final String RUNNING = """
            {"started_at":"2026-12-01T08:00:00Z","as_of":"2026-12-01T10:00:00Z","total_seconds":7200.125,
             "now":{"node_id":"execute/task-3","entered_at":"2026-12-01T09:40:00Z","waits":[
               {"group":"operator","reason":"operator_wait","since":"2026-12-01T09:45:00Z","expected_seconds":90.5,
                "last_change":"2026-12-01T09:50:00Z",
                "subject":{"kind":"decision","address":"/api/v1/decisions/d-1","label":"Which port?"}},
               {"group":"models","reason":"model_job","since":"2026-12-01T09:41:00Z",
                "subject":{"kind":"task","address":null},
                "usage_limit":{"harness":"claude","resets_at":"2026-12-01T12:00:00Z","text":"Limit reached"}}]},
             "split":[{"group":"operator","seconds":900},{"group":"models","seconds":5400.125,"queued_seconds":12.25},
                      {"group":"build","seconds":600}],
             "unmeasured":{"seconds":300,"reasons":["ci","review_bot_window"]},
             "reasons":[{"reason":"operator_wait","seconds":900,"count":2},{"reason":"ci","seconds":0.004,"count":1}],
             "phases":[{"phase":"execute","runs":2,"total_seconds":6000.125,
                        "split":[{"group":"models","seconds":5400.125}],"unmeasured":{"seconds":300,"reasons":["ci"]}},
                       {"phase":"outline","runs":1,"total_seconds":1200,"split":[{"group":"operator","seconds":900}]}]}
            """;

    private static final String ENDED = """
            {"started_at":"2026-12-01T08:00:00Z","ended_at":"2026-12-01T09:00:00Z","as_of":"2026-12-01T09:00:00Z",
             "total_seconds":3600,"split":[{"group":"models","seconds":3600}],"reasons":[],"phases":[]}
            """;

    @Nested
    @DisplayName("The time of a running plan")
    class Running {

        @Test
        @DisplayName("reads the span, with the total to the millisecond")
        void readsTheSpan() throws Exception {
            var time = PlanTime.fromJson(RUNNING);

            assertAll(() -> assertEquals(Instant.parse("2026-12-01T08:00:00Z"), time.startedAt()),
                    () -> assertNull(time.endedAt(), "a running plan has no end"),
                    () -> assertEquals(Instant.parse("2026-12-01T10:00:00Z"), time.asOf()),
                    () -> assertEquals(Duration.ofMillis(7_200_125), time.total()));
        }

        @Test
        @DisplayName("reads where the plan stands and every open wait in the order served")
        void readsTheOpenWaits() throws Exception {
            var now = PlanTime.fromJson(RUNNING).now();

            assertNotNull(now, "a running plan carries now");
            assertEquals("execute/task-3", now.nodeId());
            assertEquals(Instant.parse("2026-12-01T09:40:00Z"), now.enteredAt());
            assertEquals(2, now.waits().size());
            var first = now.waits().getFirst();
            assertAll(() -> assertEquals("operator", first.group()),
                    () -> assertEquals(TimeGroup.OPERATOR, first.knownGroup()),
                    () -> assertEquals("operator_wait", first.reason()),
                    () -> assertEquals(WaitReason.OPERATOR_WAIT, first.knownReason()),
                    () -> assertEquals(Instant.parse("2026-12-01T09:45:00Z"), first.since()),
                    () -> assertEquals(Duration.ofMillis(90_500), first.expected()),
                    () -> assertEquals(Instant.parse("2026-12-01T09:50:00Z"), first.lastChange()),
                    () -> assertEquals(new WaitSubject("decision", "/api/v1/decisions/d-1", "Which port?"),
                            first.subject()),
                    () -> assertNull(first.usageLimit()));
        }

        @Test
        @DisplayName("keeps the order the runtime serves: a hold, then one wait for each awaited reviewer")
        void keepsTheOrderServed() throws Exception {
            var first = Generators.letterStrings(4, 12).next();
            var second = Generators.letterStrings(4, 12).next();
            var served = JsonTree.asObject(JsonTree.parse("{\"node_id\":\"finalize\","
                    + "\"entered_at\":\"2026-12-01T09:40:00Z\",\"waits\":["
                    + "{\"group\":\"operator\",\"reason\":\"condition_hold\",\"since\":\"2026-12-01T09:50:00Z\","
                    + "\"subject\":{\"kind\":\"hold\",\"address\":null}},"
                    + "{\"group\":\"external\",\"reason\":\"review_bot_window\",\"since\":\"2026-12-01T09:42:00Z\","
                    + "\"subject\":{\"kind\":\"reviewer\",\"address\":null,\"label\":\"" + second + "\"}},"
                    + "{\"group\":\"external\",\"reason\":\"review_bot_window\",\"since\":\"2026-12-01T09:41:00Z\","
                    + "\"subject\":{\"kind\":\"reviewer\",\"address\":null,\"label\":\"" + first + "\"}}]}"));
            assertNotNull(served);

            var waits = TimeNow.fromMap(served).waits();

            assertAll(() -> assertEquals(3, waits.size()),
                    () -> assertEquals(WaitReason.CONDITION_HOLD, waits.getFirst().knownReason()),
                    () -> assertEquals(WaitSubjectKind.HOLD, waits.getFirst().subject().knownKind()),
                    () -> assertEquals(List.of(second, first),
                            waits.stream().skip(1).map(wait -> wait.subject().label()).toList(),
                            "a client reads the order and never sorts, also where a later wait is older"),
                    () -> assertEquals(WaitSubjectKind.REVIEWER, waits.get(1).subject().knownKind()));
        }

        @Test
        @DisplayName("reads a wait without an expectation, with a subject that has no address, and its usage limit")
        void readsTheSparseWait() throws Exception {
            var second = PlanTime.fromJson(RUNNING).now().waits().get(1);

            assertAll(() -> assertNull(second.expected()), () -> assertNull(second.lastChange()),
                    () -> assertEquals(new WaitSubject("task", null, null), second.subject()),
                    () -> assertEquals(WaitSubjectKind.TASK, second.subject().knownKind()),
                    () -> assertEquals(
                            new UsageLimit("claude", Instant.parse("2026-12-01T12:00:00Z"), "Limit reached"),
                            second.usageLimit()));
        }

        @Test
        @DisplayName("names the first wait as the one the present second counts in")
        void namesTheFirstWait() throws Exception {
            assertEquals("operator_wait", PlanTime.fromJson(RUNNING).firstWait().reason());
        }

        @Test
        @DisplayName("reads the split with the queued part of the models")
        void readsTheSplit() throws Exception {
            var split = PlanTime.fromJson(RUNNING).split();

            assertEquals(List.of(new TimeShare("operator", Duration.ofSeconds(900), null),
                    new TimeShare("models", Duration.ofMillis(5_400_125), Duration.ofMillis(12_250)),
                    new TimeShare("build", Duration.ofSeconds(600), null)), split);
        }

        @Test
        @DisplayName("reads that the state waits for something nobody recorded, and writes it only then")
        void readsThatTheStateWaitsUnrecorded() throws Exception {
            var node = Generators.letterStrings(4, 12).next();
            var served = "{\"node_id\":\"" + node + "\",\"entered_at\":\"2026-12-01T09:40:00Z\",%s\"waits\":[]}";

            var waiting = now(served.formatted("\"unmeasured\":true,"));
            var working = now(served.formatted(""));

            assertAll(() -> assertTrue(waiting.unmeasured()),
                    () -> assertTrue(waiting.waits().isEmpty(), "no wait names what nobody recorded"),
                    () -> assertEquals(Boolean.TRUE, waiting.toMap().get("unmeasured")),
                    () -> assertEquals(waiting, TimeNow.fromMap(waiting.toMap())),
                    () -> assertFalse(working.unmeasured()),
                    () -> assertFalse(working.toMap().containsKey("unmeasured"), "absent where the state works"),
                    () -> assertThrows(JsonFormatException.class,
                            () -> now(served.formatted("\"unmeasured\":\"yes\","))));
        }

        private static TimeNow now(String json) throws IOException {
            return TimeNow.fromMap(Objects.requireNonNull(JsonTree.asObject(JsonTree.parse(json))));
        }

        @Test
        @DisplayName("reads the states whose unmeasured wait has no known reason, written only where there are some")
        void readsTheStatesWithoutAKnownReason() throws Exception {
            var first = Generators.letterStrings(4, 12).next();
            var second = Generators.letterStrings(4, 12).next();

            var named = Unmeasured.fromMap(Map.of("seconds", 120L, "reasons", List.of(), "nodes",
                    List.of(first, second)));
            var plain = Unmeasured.fromMap(Map.of("seconds", 120L, "reasons", List.of("ci")));

            assertAll(() -> assertEquals(List.of(first, second), named.nodes()),
                    () -> assertEquals(List.of(first, second), named.toMap().get("nodes")),
                    () -> assertEquals(named, Unmeasured.fromMap(named.toMap())),
                    () -> assertTrue(plain.nodes().isEmpty()),
                    () -> assertFalse(plain.toMap().containsKey("nodes"), "absent where there is none"),
                    () -> assertThrows(JsonFormatException.class, () -> Unmeasured.fromMap(
                            Map.of("seconds", 120L, "reasons", List.of(), "nodes", List.of(7L)))));
        }

        @Test
        @DisplayName("reads what was not measured with its reasons")
        void readsUnmeasured() throws Exception {
            assertEquals(new Unmeasured(Duration.ofSeconds(300), List.of("ci", "review_bot_window"), List.of()),
                    PlanTime.fromJson(RUNNING).unmeasured());
        }

        @Test
        @DisplayName("reads the time and the count of each reason, a millisecond included")
        void readsTheReasons() throws Exception {
            assertEquals(List.of(new ReasonTime("operator_wait", Duration.ofSeconds(900), 2),
                    new ReasonTime("ci", Duration.ofMillis(4), 1)), PlanTime.fromJson(RUNNING).reasons());
        }

        @Test
        @DisplayName("reads each phase with its runs, its split and what was not measured")
        void readsThePhases() throws Exception {
            var phases = PlanTime.fromJson(RUNNING).phases();

            assertEquals(List.of(
                            new PhaseTime("execute", 2, Duration.ofMillis(6_000_125),
                                    List.of(new TimeShare("models", Duration.ofMillis(5_400_125), null)),
                                    new Unmeasured(Duration.ofSeconds(300), List.of("ci"), List.of())),
                            new PhaseTime("outline", 1, Duration.ofSeconds(1200),
                                    List.of(new TimeShare("operator", Duration.ofSeconds(900), null)), null)),
                    phases);
        }

        @Test
        @DisplayName("writes what it read, figure for figure")
        void roundTrips() throws Exception {
            var written = PlanTime.fromJson(RUNNING).toJson();

            assertEquals(JsonTree.write(JsonTree.parse(RUNNING)), written);
        }
    }

    @Nested
    @DisplayName("The time of an ended plan")
    class Ended {

        @Test
        @DisplayName("has its end and neither now nor an unmeasured part")
        void readsTheEnd() throws Exception {
            var time = PlanTime.fromJson(ENDED);

            assertAll(() -> assertEquals(Instant.parse("2026-12-01T09:00:00Z"), time.endedAt()),
                    () -> assertNull(time.now()), () -> assertNull(time.firstWait()),
                    () -> assertNull(time.unmeasured(), "no unmeasured time is absent, never zero"),
                    () -> assertFalse(time.toMap().containsKey("unmeasured")),
                    () -> assertFalse(time.toMap().containsKey("now")));
        }

        @Test
        @DisplayName("writes what it read")
        void roundTrips() throws Exception {
            assertEquals(JsonTree.write(JsonTree.parse(ENDED)), PlanTime.fromJson(ENDED).toJson());
        }
    }

    @Nested
    @DisplayName("What this client does not know")
    class Unknown {

        @Test
        @DisplayName("keeps an unknown group as text")
        void keepsTheGroup() throws Exception {
            var group = Generators.letterStrings(13, 20).next();

            var share = TimeShare.fromMap(JsonTree.asObject(
                    JsonTree.parse("{\"group\":\"" + group + "\",\"seconds\":1.5}")));

            assertEquals(group, share.group());
            assertNull(share.knownGroup());
            assertEquals(group, share.toMap().get("group"));
        }

        @Test
        @DisplayName("keeps an unknown reason and an unknown kind of subject as text")
        void keepsReasonAndKind() throws Exception {
            var reason = Generators.letterStrings(13, 20).next();
            var kind = Generators.letterStrings(13, 20).next();

            var wait = OpenWait.fromMap(JsonTree.asObject(JsonTree.parse("{\"group\":\"external\",\"reason\":\""
                    + reason + "\",\"since\":\"2026-12-01T09:45:00Z\",\"subject\":{\"kind\":\"" + kind
                    + "\",\"address\":null}}")));

            assertAll(() -> assertEquals(reason, wait.reason()), () -> assertNull(wait.knownReason()),
                    () -> assertEquals(kind, wait.subject().kind()), () -> assertNull(wait.subject().knownKind()),
                    () -> assertEquals(TimeGroup.EXTERNAL, wait.knownGroup()));
        }

        @Test
        @DisplayName("keeps an unknown reason of the time and of what was not measured")
        void keepsTheReasonOfATime() throws Exception {
            var reason = Generators.letterStrings(13, 20).next();

            var time = PlanTime.fromJson(ENDED.replace("\"reasons\":[]", "\"reasons\":[{\"reason\":\"" + reason
                    + "\",\"seconds\":2,\"count\":1}],\"unmeasured\":{\"seconds\":2,\"reasons\":[\"" + reason
                    + "\"]}"));

            assertEquals(reason, time.reasons().getFirst().reason());
            assertNull(time.reasons().getFirst().knownReason());
            assertEquals(List.of(reason), time.unmeasured().reasons());
        }
    }

    @Nested
    @DisplayName("A figure in seconds")
    class Figures {

        @Test
        @DisplayName("is read to the millisecond and written with the decimals it has")
        void keepsThreeDecimals() throws Exception {
            var millis = Generators.integers(1, 999).next();
            var seconds = Generators.integers(0, 1_000_000).next();
            var text = new BigDecimal("%d.%03d".formatted(seconds, millis)).stripTrailingZeros().toPlainString();

            var share = TimeShare.fromMap(JsonTree.asObject(
                    JsonTree.parse("{\"group\":\"build\",\"seconds\":" + text + "}")));

            assertEquals(Duration.ofSeconds(seconds).plusMillis(millis), share.seconds());
            assertEquals("{\"group\":\"build\",\"seconds\":" + text + "}", JsonTree.write(share.toMap()));
        }

        @Test
        @DisplayName("is written without decimals when it has none")
        void writesWholeSeconds() {
            var seconds = Generators.integers(0, 1_000_000).next();

            var written = JsonTree.write(new TimeShare("build", Duration.ofSeconds(seconds), null).toMap());

            assertEquals("{\"group\":\"build\",\"seconds\":" + seconds + "}", written);
        }

        @ParameterizedTest
        @ValueSource(strings = {"\"12\"", "true", "-1", "1e400", "{}"})
        @DisplayName("is refused when it is no number of seconds")
        void refusesWhatIsNoFigure(String value) {
            var map = assertDoesParse("{\"group\":\"build\",\"seconds\":" + value + "}");

            assertThrows(JsonFormatException.class, () -> TimeShare.fromMap(map));
        }

        private Map<String, Object> assertDoesParse(String json) {
            try {
                return JsonTree.asObject(JsonTree.parse(json));
            } catch (IOException e) {
                throw new AssertionError(e);
            }
        }
    }

    @Nested
    @DisplayName("A malformed time")
    class Malformed {

        @ParameterizedTest
        @ValueSource(strings = {"started_at", "as_of", "total_seconds"})
        @DisplayName("is refused without a member the contract requires")
        void refusesAMissingMember(String member) throws Exception {
            var map = new LinkedHashMap<>(JsonTree.asObject(JsonTree.parse(ENDED)));
            map.remove(member);

            var refusal = assertThrows(JsonFormatException.class, () -> PlanTime.fromMap(map));
            assertTrue(refusal.getMessage().contains(member), refusal.getMessage());
        }

        @Test
        @DisplayName("is refused when an instant is no instant")
        void refusesABrokenInstant() {
            assertThrows(JsonFormatException.class,
                    () -> PlanTime.fromJson(ENDED.replace("2026-12-01T08:00:00Z", "yesterday")));
        }

        @Test
        @DisplayName("is refused when the split is no array of objects")
        void refusesABrokenSplit() {
            assertThrows(JsonFormatException.class,
                    () -> PlanTime.fromJson(ENDED.replace("[{\"group\":\"models\",\"seconds\":3600}]", "[7]")));
        }

        @ParameterizedTest(name = "{0}: {1}")
        @CsvSource(delimiter = '|', textBlock = """
                wait | {"reason":"build","since":"2026-12-01T09:45:00Z"}
                wait | {"group":"build","since":"2026-12-01T09:45:00Z"}
                wait | {"group":"build","reason":"build"}
                wait | {"group":"build","reason":"build","since":5}
                wait | {"group":"build","reason":"build","since":"2026-12-01T09:45:00Z","subject":7}
                wait | {"group":"build","reason":"build","since":"2026-12-01T09:45:00Z","usage_limit":"soon"}
                wait | {"group":"build","reason":"build","since":"2026-12-01T09:45:00Z","subject":{"kind":"task","label":7}}
                wait | {"group":"build","reason":"build","since":"2026-12-01T09:45:00Z","subject":{"kind":"task","address":7}}
                reason | {"reason":"ci","seconds":5}
                reason | {"reason":"ci","seconds":5,"count":1.5}
                reason | {"reason":"ci","seconds":5,"count":"two"}
                phase | {"phase":"execute","total_seconds":1,"split":[]}
                unmeasured | {"seconds":5,"reasons":[7]}
                unmeasured | {"seconds":5,"reasons":"ci"}
                now | {"entered_at":"2026-12-01T09:40:00Z","waits":[]}
                now | {"node_id":"execute","waits":[]}
                now | {"node_id":"execute","entered_at":"2026-12-01T09:40:00Z","waits":{}}
                plan of an epic | {"total_seconds":5,"split":[]}
                usage limit | {"resets_at":"2026-12-01T12:00:00Z"}
                usage limit | {"harness":"claude"}
                epic | {"started_at":"2026-12-01T09:00:00Z","as_of":"2026-12-01T10:00:00Z","total_seconds":5,"operator_seconds":1,"at_least":"yes","plans":[]}
                plan | {"plan_id":"p","title":7}
                """)
        @DisplayName("is refused when a part lacks a member the contract names, or holds one of another kind")
        void refusesABrokenPart(String part, String json) throws Exception {
            var map = JsonTree.asObject(JsonTree.parse(json));

            assertNotNull(map, json);
            assertThrows(JsonFormatException.class, () -> readPart(part, map));
        }

        @ParameterizedTest(name = "{0}: {1}")
        @CsvSource(delimiter = '|', textBlock = """
                wait | {"group":"build","reason":"build","since":"2026-12-01T09:45:00Z"}
                reason | {"reason":"ci","seconds":5,"count":2}
                phase | {"phase":"execute","runs":1,"total_seconds":1,"split":[]}
                unmeasured | {"seconds":5,"reasons":["ci"]}
                now | {"node_id":"execute","entered_at":"2026-12-01T09:40:00Z","waits":[]}
                plan of an epic | {"plan_id":"p","total_seconds":5,"split":[]}
                usage limit | {"harness":"claude","resets_at":"2026-12-01T12:00:00Z","text":"Limit reached"}
                epic | {"started_at":"2026-12-01T09:00:00Z","as_of":"2026-12-01T10:00:00Z","total_seconds":5,"operator_seconds":1,"at_least":true,"plans":[]}
                plan | {"plan_id":"p","title":"Fix"}
                """)
        @DisplayName("is read when each of those parts is whole, so a refusal above is the one of its member")
        void readsEachWholePart(String part, String json) throws Exception {
            var map = JsonTree.asObject(JsonTree.parse(json));

            assertNotNull(map, json);
            assertNotNull(readPart(part, map));
        }

        private static Object readPart(String part, Map<String, Object> map) throws IOException {
            return switch (part) {
                case "wait" -> OpenWait.fromMap(map);
                case "reason" -> ReasonTime.fromMap(map);
                case "phase" -> PhaseTime.fromMap(map);
                case "unmeasured" -> Unmeasured.fromMap(map);
                case "now" -> TimeNow.fromMap(map);
                case "plan of an epic" -> EpicPlanTime.fromMap(map);
                case "usage limit" -> UsageLimit.fromMap(map);
                case "epic" -> EpicTime.fromMap(map);
                case "plan" -> PlanResource.fromMap(map);
                default -> throw new IllegalArgumentException(part);
            };
        }

        @Test
        @DisplayName("reads back the longest duration it writes, and refuses the millisecond after it")
        void readsBackTheLongestDuration() {
            var longest = new TimeShare(Generators.letterStrings(2, 12).next(), Duration.ofMillis(Long.MAX_VALUE),
                    null);
            var beyond = new LinkedHashMap<>(longest.toMap());
            beyond.put("seconds", new JsonNumber("9223372036854775.808"));

            assertAll(() -> assertEquals(longest, TimeShare.fromMap(longest.toMap())),
                    () -> assertThrows(JsonFormatException.class, () -> TimeShare.fromMap(beyond)));
        }

        @ParameterizedTest(name = "{0}")
        @ValueSource(strings = {"100e2147483647", "1e400", "1e19", "1.5", "0.5e-2147483000", "0.5e-2147483647",
                "-1"})
        @DisplayName("refuses a count that is no whole number a long holds, whatever its exponent")
        void refusesACountOutOfRange(String count) {
            var reason = new LinkedHashMap<String, Object>();
            reason.put("reason", Generators.letterStrings(2, 12).next());
            reason.put("seconds", new JsonNumber("5"));
            reason.put("count", new JsonNumber(count));

            assertThrows(JsonFormatException.class, () -> ReasonTime.fromMap(reason));
        }

        @ParameterizedTest(name = "{0} is {1} ms")
        @CsvSource({"1e-2147483647, 0", "0.0004, 0", "0.0005, 1", "0.001, 1", "1e2, 100000", "100, 100000"})
        @DisplayName("reads a figure of any exponent: below half a millisecond it is no time, else it is rounded")
        void readsAFigureOfAnyExponent(String seconds, long millis) throws Exception {
            var share = new LinkedHashMap<String, Object>();
            share.put("group", Generators.letterStrings(2, 12).next());
            share.put("seconds", new JsonNumber(seconds));

            assertEquals(Duration.ofMillis(millis), TimeShare.fromMap(share).seconds());
        }

        @ParameterizedTest(name = "{0}")
        @ValueSource(strings = {"1e2147483647", "1e400", "-0.001"})
        @DisplayName("refuses a figure of seconds no duration holds")
        void refusesAFigureOutOfRange(String seconds) {
            var share = new LinkedHashMap<String, Object>();
            share.put("group", Generators.letterStrings(2, 12).next());
            share.put("seconds", new JsonNumber(seconds));

            assertThrows(JsonFormatException.class, () -> TimeShare.fromMap(share));
        }

        @ParameterizedTest(name = "{0}")
        @ValueSource(strings = {"\"yesterday\"", "5", "true"})
        @DisplayName("refuses a row whose state_entered_at is no instant")
        void refusesARowWithABrokenInstant(String value) {
            var planId = Generators.letterStrings(4, 12).next();

            assertThrows(JsonFormatException.class, () -> ActivePlanSummary
                    .fromJson("{\"plan_id\":\"" + planId + "\",\"state_entered_at\":" + value + "}"));
        }

        @Test
        @DisplayName("is refused when it is no object")
        void refusesWhatIsNoObject() {
            assertThrows(JsonFormatException.class, () -> PlanTime.fromJson("[]"));
            assertThrows(JsonFormatException.class, () -> PlanResource.fromJson("7"));
        }
    }

    @Nested
    @DisplayName("The plan's resource")
    class ThePlan {

        @Test
        @DisplayName("carries the plan, its state and its time")
        void carriesTheTime() throws Exception {
            var planId = Generators.letterStrings(4, 12).next();

            var plan = PlanResource.fromJson("{\"plan_id\":\"" + planId + "\",\"title\":\"Fix\","
                    + "\"current_phase\":\"execute\",\"phase_state\":\"running\","
                    + "\"created_at\":\"2026-12-01T07:59:00Z\",\"phase_entered_at\":\"2026-12-01T09:00:00Z\","
                    + "\"time\":" + RUNNING + "}");

            assertAll(() -> assertEquals(planId, plan.planId()), () -> assertEquals("Fix", plan.title()),
                    () -> assertEquals("execute", plan.currentPhase()),
                    () -> assertEquals("running", plan.phaseState()),
                    () -> assertEquals(Instant.parse("2026-12-01T07:59:00Z"), plan.createdAt()),
                    () -> assertEquals(Instant.parse("2026-12-01T09:00:00Z"), plan.phaseEnteredAt()),
                    () -> assertEquals(PlanTime.fromJson(RUNNING), plan.time()),
                    () -> assertEquals(plan, PlanResource.fromJson(JsonTree.write(plan.toMap()))));
        }

        @Test
        @DisplayName("is read without a time")
        void isReadWithoutATime() throws Exception {
            var planId = Generators.letterStrings(4, 12).next();

            var plan = PlanResource.fromJson("{\"plan_id\":\"" + planId + "\"}");

            assertNull(plan.time());
            assertEquals("{\"plan_id\":\"" + planId + "\"}", JsonTree.write(plan.toMap()));
        }

        @Test
        @DisplayName("is refused without its id")
        void refusedWithoutId() {
            assertThrows(JsonFormatException.class, () -> PlanResource.fromJson("{\"title\":\"Fix\"}"));
        }

        @Test
        @DisplayName("has its path, with the id encoded")
        void hasItsPath() {
            assertEquals("/api/v1/plans/fix%20relay", PlanResource.path("fix relay"));
        }
    }

    @Nested
    @DisplayName("A row of running work")
    class TheRow {

        @Test
        @DisplayName("carries when the plan entered its state and the short form of its first wait")
        void carriesTheShortForm() throws Exception {
            var planId = Generators.letterStrings(4, 12).next();
            var row = ActivePlanSummary.fromJson("{\"plan_id\":\"" + planId + "\",\"phase_state\":\"waiting_for_you\","
                    + "\"state_entered_at\":\"2026-12-01T09:40:00Z\",\"wait\":{\"group\":\"operator\","
                    + "\"reason\":\"operator_wait\",\"since\":\"2026-12-01T09:45:00Z\"}}");

            assertEquals(Instant.parse("2026-12-01T09:40:00Z"), row.stateEnteredAt());
            assertEquals(new OpenWait("operator", "operator_wait", Instant.parse("2026-12-01T09:45:00Z")),
                    row.openWait());
            assertEquals(row, ActivePlanSummary.fromJson(JsonTree.write(row.toMap())));
        }

        @Test
        @DisplayName("says that the plan waits for something nobody recorded, which tells it from a plan that works")
        void saysThatThePlanWaitsUnrecorded() throws Exception {
            var planId = Generators.letterStrings(4, 12).next();
            var served = "{\"plan_id\":\"" + planId + "\",\"phase_state\":\"running\","
                    + "\"state_entered_at\":\"2026-12-01T09:40:00Z\"%s}";

            var waiting = ActivePlanSummary.fromJson(served.formatted(",\"unmeasured\":true"));
            var working = ActivePlanSummary.fromJson(served.formatted(""));

            assertAll(() -> assertTrue(waiting.unmeasured()),
                    () -> assertNull(waiting.openWait(), "no wait names what nobody recorded"),
                    () -> assertEquals(Boolean.TRUE, waiting.toMap().get("unmeasured")),
                    () -> assertEquals(waiting, ActivePlanSummary.fromJson(JsonTree.write(waiting.toMap()))),
                    () -> assertFalse(working.unmeasured()),
                    () -> assertFalse(working.toMap().containsKey("unmeasured")),
                    () -> assertThrows(JsonFormatException.class,
                            () -> ActivePlanSummary.fromJson(served.formatted(",\"unmeasured\":\"yes\""))));
        }

        @Test
        @DisplayName("has no wait while nothing waits")
        void hasNoWait() throws Exception {
            var planId = Generators.letterStrings(4, 12).next();
            var row = ActivePlanSummary.fromJson("{\"plan_id\":\"" + planId + "\",\"phase_state\":\"running\"}");

            assertNull(row.openWait());
            assertNull(row.stateEnteredAt());
            assertFalse(row.toMap().containsKey("wait"));
            assertFalse(row.toMap().containsKey("state_entered_at"));
        }

        @Test
        @DisplayName("keeps a group and a reason this client does not know")
        void keepsWhatItDoesNotKnow() throws Exception {
            var planId = Generators.letterStrings(4, 12).next();
            var group = Generators.letterStrings(13, 20).next();
            var reason = Generators.letterStrings(13, 20).next();

            var row = ActivePlanSummary.fromJson("{\"plan_id\":\"" + planId + "\",\"wait\":{\"group\":\"" + group
                    + "\",\"reason\":\"" + reason + "\",\"since\":\"2026-12-01T09:45:00Z\"}}");

            assertEquals(group, row.openWait().group());
            assertEquals(reason, row.openWait().reason());
        }

        @Test
        @DisplayName("gives the short form of a full wait")
        void shortensAFullWait() throws Exception {
            var full = PlanTime.fromJson(RUNNING).firstWait();

            assertEquals(new OpenWait("operator", "operator_wait", Instant.parse("2026-12-01T09:45:00Z")),
                    full.shortForm());
        }
    }

    @Nested
    @DisplayName("The time of an epic")
    class TheEpic {

        private static final String EPIC_TIME = """
                {"started_at":"2026-12-01T08:00:00Z","as_of":"2026-12-02T08:00:00Z","total_seconds":86400,
                 "operator_seconds":5400.5,"at_least":true,"plans":[
                   {"plan_id":"p-1","total_seconds":3600,"split":[{"group":"models","seconds":3000}],
                    "unmeasured":{"seconds":600,"reasons":["ci"]}},
                   {"plan_id":"p-2","total_seconds":10.001,"split":[]}]}
                """;

        @Test
        @DisplayName("has its own span, the operator's time and each plan's time")
        void readsTheEpicTime() throws Exception {
            var time = EpicTime.fromMap(JsonTree.asObject(JsonTree.parse(EPIC_TIME)));

            assertAll(() -> assertEquals(Instant.parse("2026-12-01T08:00:00Z"), time.startedAt()),
                    () -> assertNull(time.endedAt()),
                    () -> assertEquals(Duration.ofSeconds(86_400), time.total()),
                    () -> assertEquals(Duration.ofMillis(5_400_500), time.operator()),
                    () -> assertTrue(time.atLeast()),
                    () -> assertEquals(List.of(
                            new EpicPlanTime("p-1", Duration.ofSeconds(3600),
                                    List.of(new TimeShare("models", Duration.ofSeconds(3000), null)),
                                    new Unmeasured(Duration.ofSeconds(600), List.of("ci"), List.of())),
                            new EpicPlanTime("p-2", Duration.ofMillis(10_001), List.of(), null)), time.plans()),
                    () -> assertEquals(JsonTree.write(JsonTree.parse(EPIC_TIME)), JsonTree.write(time.toMap())));
        }

        @Test
        @DisplayName("is carried by the epic's resource")
        void isCarriedByTheEpic() throws Exception {
            var epic = EpicResource.fromJson("{\"epic_id\":\"e-1\",\"project_id\":\"p\",\"title\":\"E\","
                    + "\"time\":" + EPIC_TIME + "}");

            assertEquals(EpicTime.fromMap(JsonTree.asObject(JsonTree.parse(EPIC_TIME))), epic.time());
            assertEquals(JsonTree.parse(EPIC_TIME), JsonTree.parse(JsonTree.write(epic.toMap().get("time"))));
        }

        @Test
        @DisplayName("is absent on an epic that carries none")
        void isAbsent() throws Exception {
            var epic = EpicResource.fromJson("{\"epic_id\":\"e-1\",\"project_id\":\"p\",\"title\":\"E\"}");

            assertNull(epic.time());
            assertFalse(epic.toMap().containsKey("time"));
        }

        @Test
        @DisplayName("is refused without the operator's time")
        void refusedWithoutOperatorTime() throws Exception {
            var map = new LinkedHashMap<>(JsonTree.asObject(JsonTree.parse(EPIC_TIME)));
            map.remove("operator_seconds");

            assertThrows(JsonFormatException.class, () -> EpicTime.fromMap(map));
        }
    }

    @Nested
    @DisplayName("The completion report")
    class TheReport {

        @Test
        @DisplayName("carries the time of its plan")
        void carriesTheTime() throws Exception {
            var planId = Generators.letterStrings(4, 12).next();
            var report = PlanCompletionReport.fromJson("{\"plan_id\":\"" + planId + "\",\"time\":" + ENDED + "}");

            assertEquals(PlanTime.fromJson(ENDED), report.time());
            assertEquals(JsonTree.parse(ENDED), JsonTree.parse(JsonTree.write(report.toMap().get("time"))));
        }

        @Test
        @DisplayName("is read without a time")
        void isReadWithoutATime() throws Exception {
            var planId = Generators.letterStrings(4, 12).next();
            var report = PlanCompletionReport.fromJson("{\"plan_id\":\"" + planId + "\"}");

            assertNull(report.time());
            assertFalse(report.toMap().containsKey("time"));
        }
    }
}
