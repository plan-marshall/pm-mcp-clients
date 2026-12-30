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
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Stream;


import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import de.planmarshall.api.http.HttpExchange;
import de.planmarshall.api.http.HttpRequest;
import de.planmarshall.api.http.HttpResponse;
import de.planmarshall.api.http.SseEvent;
import de.planmarshall.api.http.SseReader;
import de.planmarshall.api.http.UnixSocketHttpClient;
import de.planmarshall.api.json.JsonTree;
import de.planmarshall.api.start.StartPlanRequest;
import de.planmarshall.mock.scenario.ScenarioLoader;
import de.planmarshall.mock.scenario.ScenarioValidationException;

/**
 * The events the mock sends for an operator's act are the catalogue's
 * ({@code doc/specification/runtime-model/06-event-catalogue.adoc}): each act is made over HTTP and its
 * event is read from the runtime-wide stream, with the catalogue's name and the catalogue's members
 * beside the envelope's own ({@code event}, {@code at}, {@code scope}) and no other.
 */
@DisplayName("The mock sends the catalogue's events for an operator's act")
@EnabledOnOs({OS.MAC, OS.LINUX})
@Timeout(value = 30, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
@EnableGeneratorController
class CatalogueEventsOverHttpTest {

    private static final String AUTHORIZATION = "Authorization";
    private static final String RUNTIME_STREAM = "/api/v1/events";
    private static final String CONTROL = StandardScenarios.RUNNING_WORK + "#control.ready";
    private static final String PLAN = "fix-relay";
    private static final Set<String> ENVELOPE = Set.of("event", "at", "scope");

    /** One act over HTTP and the first event the runtime-wide stream carries after it. */
    private static final class Runtime implements AutoCloseable {

        private final MockRuntime runtime;
        private final UnixSocketHttpClient client;
        private final String auth;

        Runtime(String scenario) throws IOException {
            runtime = MockRuntime.start(scenario);
            client = new UnixSocketHttpClient(runtime.socketPath());
            auth = "Bearer " + runtime.token();
        }

        int act(String method, String path, String body) throws IOException {
            return client.send(HttpRequest.json(method, path, body).withHeader(AUTHORIZATION, auth)).status();
        }

        /** Sends the body to {@code POST /mock/broadcast}, as it stands. */
        HttpResponse broadcast(Map<String, Object> body) throws IOException {
            return client.send(HttpRequest.json("POST", "/mock/broadcast", JsonTree.write(body))
                    .withHeader(AUTHORIZATION, auth));
        }

        HttpExchange stream() throws IOException {
            return client.open(HttpRequest.get(RUNTIME_STREAM).withHeader(AUTHORIZATION, auth));
        }

        @Override
        public void close() {
            runtime.close();
        }
    }

    private static Map<String, Object> dataOf(SseEvent event) throws IOException {
        var data = JsonTree.asObject(JsonTree.parse(event.data()));
        assertNotNull(data, "the event's data is an object");
        return data;
    }

    private static Set<String> payloadMembers(Map<String, Object> data) {
        var members = new LinkedHashSet<>(data.keySet());
        members.removeAll(ENVELOPE);
        return members;
    }

    private static SseEvent next(SseReader events) throws IOException {
        var event = events.next();
        assertNotNull(event, "the stream carries an event");
        return event;
    }

    @Nested
    @DisplayName("a plan's control acts")
    class Control {

        @Test
        @DisplayName("a pause is activity.changed with pausing and the point")
        void pause() throws Exception {
            var point = Generators.fixedValues("task", "phase").next();
            try (var runtime = new Runtime(CONTROL); var exchange = runtime.stream()) {
                var events = exchange.events();

                assertEquals(200, runtime.act("POST", "/api/v1/plans/" + PLAN + "/actions/pause",
                        JsonTree.write(Map.of("point", point))));

                var event = next(events);
                var data = dataOf(event);
                assertAll(
                        () -> assertEquals("activity.changed", event.event()),
                        () -> assertEquals(PLAN, JsonTree.string(data, "plan_id")),
                        () -> assertEquals("pausing", JsonTree.string(data, "activity")),
                        () -> assertEquals(point, JsonTree.string(data, "point")),
                        () -> assertEquals(Set.of("plan_id", "activity", "point"), payloadMembers(data)),
                        () -> assertEquals("plan", JsonTree.string(JsonTree.object(data, "scope"), "kind")),
                        () -> assertEquals(PLAN, JsonTree.string(JsonTree.object(data, "scope"), "id")));
            }
        }

        @Test
        @DisplayName("a start of a pausing plan is activity.changed with running and no point")
        void start() throws Exception {
            try (var runtime = new Runtime(CONTROL)) {
                assertEquals(200, runtime.act("POST", "/api/v1/plans/" + PLAN + "/actions/pause", "{}"));
                try (var exchange = runtime.stream()) {
                    var events = exchange.events();

                    assertEquals(200, runtime.act("POST", "/api/v1/plans/" + PLAN + "/actions/start", "{}"));

                    var event = next(events);
                    var data = dataOf(event);
                    assertAll(
                            () -> assertEquals("activity.changed", event.event()),
                            () -> assertEquals(PLAN, JsonTree.string(data, "plan_id")),
                            () -> assertEquals("running", JsonTree.string(data, "activity")),
                            () -> assertEquals(Set.of("plan_id", "activity"), payloadMembers(data)));
                }
            }
        }

        @Test
        @DisplayName("an end is scope.ended with the plan, its terminal reason and the operator's reason")
        void end() throws Exception {
            var reason = Generators.letterStrings(4, 12).next();
            try (var runtime = new Runtime(CONTROL); var exchange = runtime.stream()) {
                var events = exchange.events();

                assertEquals(200, runtime.act("POST", "/api/v1/plans/" + PLAN + "/actions/cancel",
                        JsonTree.write(Map.of("reason", reason))));

                var event = next(events);
                var data = dataOf(event);
                assertAll(
                        () -> assertEquals("scope.ended", event.event()),
                        () -> assertEquals("plan", JsonTree.string(data, "kind")),
                        () -> assertEquals(PLAN, JsonTree.string(data, "id")),
                        () -> assertEquals("cancelled", JsonTree.string(data, "terminal_reason")),
                        () -> assertEquals(reason, JsonTree.string(data, "reason")),
                        () -> assertEquals(Set.of("kind", "id", "terminal_reason", "reason"),
                                payloadMembers(data)));
            }
        }
    }

    @Test
    @DisplayName("a started plan is scope.started with its kind, id, project and title")
    void startedPlan() throws Exception {
        var title = "Add " + Generators.letterStrings(5, 9).next().toLowerCase() + " provider";
        try (var runtime = new Runtime(StandardScenarios.PROJECTS_AND_START + "#start.sources");
             var exchange = runtime.stream()) {
            var events = exchange.events();

            assertEquals(201, runtime.act("POST", "/api/v1/projects/pm-mcp-clients/plans/start",
                    new StartPlanRequest("pm-mcp-clients", title, null, Map.of(), List.of(), false, null, null)
                            .toJson()));

            var event = next(events);
            var data = dataOf(event);
            assertAll(
                    () -> assertEquals("scope.started", event.event()),
                    () -> assertEquals("plan", JsonTree.string(data, "kind")),
                    () -> assertEquals(title.toLowerCase().replace(' ', '-'), JsonTree.string(data, "id")),
                    () -> assertEquals("pm-mcp-clients", JsonTree.string(data, "project_id")),
                    () -> assertEquals(title, JsonTree.string(data, "title")),
                    () -> assertEquals(Set.of("kind", "id", "project_id", "title"), payloadMembers(data)));
        }
    }

    @Test
    @DisplayName("a changed order of the favourites is favourites.changed with the projects in their order")
    void favourites() throws Exception {
        var order = Generators.fixedValues(
                List.of("pm-mcp-core", "pm-mcp-clients", "cui-http"),
                List.of("cui-http", "pm-mcp-core"),
                List.of("pm-mcp-clients")).next();
        try (var runtime = new Runtime(StandardScenarios.PROJECTS_AND_START + "#projects.explorer");
             var exchange = runtime.stream()) {
            var events = exchange.events();

            assertEquals(200, runtime.act("PUT", "/api/v1/explorer/favourites",
                    JsonTree.write(Map.of("project_ids", order))));

            var event = next(events);
            var data = dataOf(event);
            assertAll(
                    () -> assertEquals("favourites.changed", event.event()),
                    () -> assertEquals(order, JsonTree.asArray(data.get("project_ids"))),
                    () -> assertEquals("cli", JsonTree.string(data, "channel")),
                    () -> assertEquals(Set.of("project_ids", "channel"), payloadMembers(data)));
        }
    }

    @Test
    @DisplayName("a machine setting is settings.changed with the level machine, the key and the new revision")
    void machineSetting() throws Exception {
        var value = Generators.fixedValues("copy", "move").next();
        try (var runtime = new Runtime(StandardScenarios.ONBOARDING); var exchange = runtime.stream()) {
            var events = exchange.events();

            assertEquals(200, runtime.act("PUT", "/api/v1/machine/settings",
                    JsonTree.write(Map.of("key", "documents_mode", "value", value, "revision", 4))));

            var event = next(events);
            var data = dataOf(event);
            assertAll(
                    () -> assertEquals("settings.changed", event.event()),
                    () -> assertEquals("machine", JsonTree.string(data, "level")),
                    () -> assertEquals(List.of("documents_mode"), JsonTree.asArray(data.get("keys"))),
                    () -> assertEquals(5, JsonTree.integer(data, "revision")),
                    () -> assertEquals("cli", JsonTree.string(data, "channel")),
                    () -> assertEquals(Set.of("level", "keys", "revision", "channel"), payloadMembers(data)));
        }
    }

    @Test
    @DisplayName("a completed step of the onboarding is progress.changed with the steps done of all eight")
    void onboardingStep() throws Exception {
        var language = Generators.fixedValues("de", "en").next();
        try (var runtime = new Runtime(StandardScenarios.ONBOARDING)) {
            assertEquals(200, runtime.act("POST", "/api/v1/onboarding/step", "{\"link\":\"begin\"}"));
            try (var exchange = runtime.stream()) {
                var events = exchange.events();

                assertEquals(200, runtime.act("POST", "/api/v1/onboarding/step", JsonTree.write(Map.of(
                        "link", "set", "language_interface", language, "language_model", language))));

                var event = next(events);
                var data = dataOf(event);
                assertAll(
                        () -> assertEquals("progress.changed", event.event()),
                        () -> assertEquals(1, JsonTree.integer(data, "done")),
                        () -> assertEquals(8, JsonTree.integer(data, "of")),
                        () -> assertEquals(Set.of("done", "of"), payloadMembers(data)),
                        () -> assertEquals("machine", JsonTree.string(JsonTree.object(data, "scope"), "kind")));
            }
        }
    }

    @Nested
    @DisplayName("a state that changes what a plan waits for")
    class PlanWait {

        private static void assertWaitChanged(SseEvent event, String planId, String stateEnteredAt,
                Map<String, Object> wait) throws IOException {
            var data = dataOf(event);
            assertAll(
                    () -> assertEquals("plan.wait_changed", event.event()),
                    () -> assertEquals(planId, JsonTree.string(data, "plan_id")),
                    () -> assertEquals(stateEnteredAt, JsonTree.string(data, "state_entered_at")),
                    () -> assertEquals(wait.isEmpty() ? null : wait, JsonTree.object(data, "wait")),
                    () -> assertEquals(wait.isEmpty() ? Set.of("plan_id", "state_entered_at")
                            : Set.of("plan_id", "state_entered_at", "wait"), payloadMembers(data)),
                    () -> assertEquals("plan", JsonTree.string(JsonTree.object(data, "scope"), "kind")),
                    () -> assertEquals(planId, JsonTree.string(JsonTree.object(data, "scope"), "id")));
        }

        @Test
        @DisplayName("is plan.wait_changed with the plan, its state's start and the wait that opened, for that plan alone")
        void opened() throws Exception {
            var marker = "p-" + Generators.letterStrings(4, 9).next().toLowerCase();
            try (var runtime = new Runtime(StandardScenarios.TYPICAL_RUN + "#finalize.concurrent-wait");
                 var exchange = runtime.stream()) {
                var events = exchange.events();

                assertEquals(200, runtime.act("POST", "/mock/goto/plan.held", "{}"));
                assertEquals(200, runtime.broadcast(Map.of("event", "project.changed",
                        "data", Map.of("project_id", marker))).status());

                assertWaitChanged(next(events), "offline-queue", "2026-11-03T08:51:46Z", Map.of(
                        "group", "operator", "reason", "integrity_hold", "since", "2026-11-03T08:54:46Z"));
                assertEquals(marker, JsonTree.string(dataOf(next(events)), "project_id"),
                        "the plans whose wait stayed send nothing");
            }
        }

        @Test
        @DisplayName("is plan.wait_changed without a wait where the plan's wait closed")
        void closed() throws Exception {
            try (var runtime = new Runtime(StandardScenarios.TYPICAL_RUN + "#plan.held");
                 var exchange = runtime.stream()) {
                var events = exchange.events();

                assertEquals(200, runtime.act("POST", "/mock/goto/merge.mutex", "{}"));

                assertWaitChanged(next(events), "offline-queue", "2026-11-03T12:27:48Z", Map.of(
                        "group", "other_work", "reason", "merge_mutex", "since", "2026-11-03T12:27:48Z"));
                assertWaitChanged(next(events), "conflict-rules", "2026-11-03T12:23:53Z", Map.of());
            }
        }

        @Test
        @DisplayName("says unmeasured, and names no wait, where the plan's state waits for something nobody recorded")
        void unrecorded() throws Exception {
            try (var runtime = new Runtime(StandardScenarios.TYPICAL_RUN + "#finalize.concurrent-wait");
                 var exchange = runtime.stream()) {
                var events = exchange.events();

                assertEquals(200, runtime.act("POST", "/mock/goto/time.unmeasured-running", "{}"));

                var changed = new LinkedHashMap<String, Map<String, Object>>();
                for (var count = 0; count < 3; count++) {
                    var event = next(events);
                    assertEquals("plan.wait_changed", event.event());
                    changed.put(JsonTree.string(dataOf(event), "plan_id"), dataOf(event));
                }
                var checks = changed.get("offline-queue");
                assertAll(
                        () -> assertEquals(Set.of("offline-queue", "conflict-rules", "sync-status-view"),
                                changed.keySet()),
                        () -> assertEquals(Boolean.TRUE, checks.get("unmeasured")),
                        () -> assertEquals("2026-11-03T10:53:30Z", JsonTree.string(checks, "state_entered_at")),
                        () -> assertEquals(Set.of("plan_id", "state_entered_at", "unmeasured"), payloadMembers(checks)),
                        () -> assertEquals(Boolean.TRUE, changed.get("sync-status-view").get("unmeasured")),
                        () -> assertFalse(changed.get("conflict-rules").containsKey("unmeasured"),
                                "a plan whose wait has a record names the wait"));
            }
        }

        @Test
        @DisplayName("is not announced by a reset, whose own event tells a client to read again")
        void reset() throws Exception {
            var marker = "p-" + Generators.letterStrings(4, 9).next().toLowerCase();
            try (var runtime = new Runtime(StandardScenarios.TYPICAL_RUN + "#plan.held")) {
                assertEquals(200, runtime.act("POST", "/mock/goto/merge.mutex", "{}"));
                try (var exchange = runtime.stream()) {
                    var events = exchange.events();

                    assertEquals(200, runtime.act("POST", "/mock/reset", "{}"));
                    assertEquals(200, runtime.broadcast(Map.of("event", "project.changed",
                            "data", Map.of("project_id", marker))).status());

                    var event = next(events);
                    while ("reset".equals(event.event())) {
                        event = next(events);
                    }
                    assertEquals(marker, JsonTree.string(dataOf(event), "project_id"));
                }
            }
        }
    }

    @Nested
    @DisplayName("POST /mock/broadcast")
    class Broadcast {

        /** Sends a body that is refused, then an event that is sent: the stream carries the second alone. */
        private static void assertRefusedAndNotSent(Map<String, Object> body, String named) throws IOException {
            var marker = "p-" + Generators.letterStrings(4, 9).next().toLowerCase();
            try (var runtime = new Runtime(CONTROL); var exchange = runtime.stream()) {
                var events = exchange.events();

                var refused = runtime.broadcast(body);
                var sent = runtime.broadcast(Map.of("event", "project.changed", "data", Map.of("project_id", marker)));

                var answer = JsonTree.asObject(JsonTree.parse(refused.bodyText()));
                var first = next(events);
                var data = dataOf(first);
                assertAll(
                        () -> assertEquals(400, refused.status(), refused.bodyText()),
                        () -> assertEquals("invalid_arguments", JsonTree.string(answer, "error")),
                        () -> assertTrue(String.valueOf(JsonTree.string(answer, "message")).contains(named),
                                refused.bodyText()),
                        () -> assertEquals(200, sent.status(), sent.bodyText()),
                        () -> assertEquals("project.changed", first.event()),
                        () -> assertEquals(marker, JsonTree.string(data, "project_id")));
            }
        }

        static Stream<Arguments> factsAClientWouldBeSent() {
            return Stream.of(
                    Arguments.of("decision.answered", "channel"),
                    Arguments.of("activity.changed", "activity"),
                    Arguments.of("runtime.draining", "asked_by"),
                    Arguments.of("project.changed", "event"),
                    Arguments.of("project.changed", "at"),
                    Arguments.of("project.changed", "scope"),
                    Arguments.of("project.changed", "$internal"),
                    Arguments.of("project.changed", "$mock"));
        }

        @ParameterizedTest(name = "{0}: {1}")
        @MethodSource("factsAClientWouldBeSent")
        @DisplayName("refuses a fact of the mock's own that a client would be sent as the event's member")
        void refusesOwnFactsOfTheWire(String event, String member) throws Exception {
            var value = Generators.letterStrings(3, 9).next();

            assertRefusedAndNotSent(Map.of("event", event, "data", Map.of(), "mock", Map.of(member, value)), member);
        }

        @Test
        @DisplayName("sends no member of the mock's own facts to a client")
        void sendsNoOwnFact() throws Exception {
            var plan = "p-" + Generators.letterStrings(4, 9).next().toLowerCase();
            var harness = Generators.letterStrings(3, 9).next();
            try (var runtime = new Runtime(CONTROL); var exchange = runtime.stream()) {
                var events = exchange.events();

                assertEquals(200, runtime.broadcast(Map.of("event", "check.result", "data", Map.of("check_id", "c-1"),
                        "mock", Map.of("plan_id", plan, "harness", harness))).status());

                var data = dataOf(next(events));
                assertAll(
                        () -> assertEquals(Set.of("check_id"), payloadMembers(data)),
                        () -> assertEquals(plan, JsonTree.string(JsonTree.object(data, "scope"), "id")));
            }
        }

        @ParameterizedTest(name = "{0}")
        @ValueSource(strings = {"project.changed", "activity"})
        @DisplayName("refuses data that is no object")
        void refusesDataThatIsNoObject(String event) throws Exception {
            var data = Generators.<Object>fixedValues(List.of("x"), Generators.letterStrings(2, 8).next(), 7, true).next();

            assertRefusedAndNotSent(Map.of("event", event, "data", data), "data");
        }

        static Stream<Arguments> nestedMembers() {
            return Stream.of(
                    Arguments.of("plan.wait_changed", Map.of("plan_id", "p", "state_entered_at", "2026-11-03T08:51:46Z",
                            "wait", Map.of("group", "operator", "reason", "integrity_hold", "x_age", 3)), "wait.x_age"),
                    Arguments.of("report.sent", Map.of("report_id", "r-1", "kind", "summary",
                            "from", Map.of("project_id", "p", "x_age", 3)), "from.x_age"),
                    Arguments.of("needs_operator.changed", Map.of("kind", "plan", "id", "p",
                                    "needs_operator", Map.of("count", 0, "items", List.of(), "x_age", 3)),
                            "needs_operator.x_age"),
                    Arguments.of("needs_operator.changed", Map.of("kind", "plan", "id", "p", "needs_operator",
                                    Map.of("count", 1, "items", List.of(Map.of("kind", "decision", "x_age", 3)))),
                            "needs_operator.items.x_age"));
        }

        @ParameterizedTest(name = "{0}: {2}")
        @MethodSource("nestedMembers")
        @DisplayName("refuses a member the catalogue does not give an object inside the event")
        void refusesNestedMembers(String event, Map<String, Object> data, String member) throws Exception {
            assertRefusedAndNotSent(Map.of("event", event, "data", data), member);
        }

        @Test
        @DisplayName("refuses a chat event with a member its record does not know")
        void refusesAChatEventsUnknownMember() throws Exception {
            var member = "x_" + Generators.letterStrings(3, 8).next().toLowerCase();

            assertRefusedAndNotSent(Map.of("event", "chat.turn.delta", "data", Map.of("chat_id", "C-0004",
                    "turn_id", "T-1", "text", Generators.letterStrings(2, 8).next(), member, "x")), member);
        }
    }

    @Nested
    @DisplayName("a scenario file")
    class ScenarioFile {

        private static String scenario(String state, String event, String payloadMembers) {
            return """
                    {"format_version":1,"name":"x","start":"%1$s",
                     "states":{"%1$s":{"representation":{"scope":{"kind":"machine"},
                      "state":{"state_id":"%1$s","kind":"operator_wait"},"links":[]},
                      "events":[{"after_ms":1,"event":"%2$s","data":{"event":"%2$s","at":"2026-11-10T18:00:00Z",
                       "scope":{"kind":"machine"},%3$s}}]}}}
                    """.formatted(state, event, payloadMembers);
        }

        @Test
        @DisplayName("with a member the catalogue does not give the event does not load: file, state and member")
        void refusesAnUnknownMember(@TempDir Path directory) throws Exception {
            var state = "s" + Generators.letterStrings(3, 8).next().toLowerCase();
            var member = "x_" + Generators.letterStrings(3, 8).next().toLowerCase();
            var file = directory.resolve(Generators.letterStrings(4, 9).next().toLowerCase() + ".json");
            Files.writeString(file, scenario(state, "runtime.stopping",
                    "\"then\":\"exit\",\"" + member + "\":\"" + Generators.letterStrings(2, 6).next() + "\""));

            var refusal = assertThrows(ScenarioValidationException.class, () -> ScenarioLoader.load(file));

            assertAll(
                    () -> assertTrue(refusal.getMessage().contains(file.getFileName().toString()),
                            refusal.getMessage()),
                    () -> assertEquals(state, refusal.state()),
                    () -> assertTrue(refusal.getMessage().contains("'" + state + "'"), refusal.getMessage()),
                    () -> assertTrue(refusal.getMessage().contains(member), refusal.getMessage()),
                    () -> assertTrue(refusal.getMessage().contains("runtime.stopping"), refusal.getMessage()));
        }

        @Test
        @DisplayName("with data that is no object does not load: file, state and field")
        void refusesDataThatIsNoObject(@TempDir Path directory) throws Exception {
            var state = "s" + Generators.letterStrings(3, 8).next().toLowerCase();
            var event = Generators.fixedValues("runtime.stopping", "activity").next();
            var data = Generators.fixedValues("[\"x\"]", "\"x\"", "7", "true").next();
            var file = directory.resolve("no-object.json");
            Files.writeString(file, """
                    {"format_version":1,"name":"x","start":"%1$s",
                     "states":{"%1$s":{"representation":{"scope":{"kind":"machine"},
                      "state":{"state_id":"%1$s","kind":"operator_wait"},"links":[]},
                      "events":[{"after_ms":1,"event":"%2$s","data":%3$s}]}}}
                    """.formatted(state, event, data));

            var refusal = assertThrows(ScenarioValidationException.class, () -> ScenarioLoader.load(file));

            assertAll(
                    () -> assertEquals(state, refusal.state()),
                    () -> assertTrue(refusal.getMessage().contains("events[0].data"), refusal.getMessage()),
                    () -> assertTrue(refusal.getMessage().contains("the data of an event is an object"),
                            refusal.getMessage()));
        }

        @Test
        @DisplayName("with a member the catalogue does not give an object inside the event does not load")
        void refusesANestedMember(@TempDir Path directory) throws Exception {
            var state = "s" + Generators.letterStrings(3, 8).next().toLowerCase();
            var member = "x_" + Generators.letterStrings(3, 8).next().toLowerCase();
            var file = directory.resolve("nested.json");
            Files.writeString(file, scenario(state, "report.sent",
                    "\"report_id\":\"r-1\",\"from\":{\"project_id\":\"p\",\"" + member + "\":1}"));

            var refusal = assertThrows(ScenarioValidationException.class, () -> ScenarioLoader.load(file));

            assertAll(
                    () -> assertEquals(state, refusal.state()),
                    () -> assertTrue(refusal.getMessage().contains("from." + member), refusal.getMessage()));
        }

        @ParameterizedTest(name = "{0} without {2}")
        @CsvSource(delimiter = '|', value = {
                "runtime.draining | \"asked_by\":\"operator\",\"then\":\"exit\" | withdrawable",
                "report.sent | \"report_id\":\"r-1\",\"from\":{\"project_id\":\"p\"} | kind",
                "decision.changed | \"address\":\"p/Q-1\" | revision",
                "activity.changed | \"plan_id\":\"p\" | activity",
                "hold.cleared | \"hold_id\":\"h-1\",\"kind\":\"integrity\" | cleared_by",
                "hold.opened | \"hold_id\":\"h-1\" | kind",
                "hold.changed | \"kind\":\"integrity\" | hold_id"})
        @DisplayName("with an event that lacks a member its record requires does not load: state, event and member")
        void refusesAMissingRequiredMember(String event, String members, String missing, @TempDir Path directory)
                throws Exception {
            var state = "s" + Generators.letterStrings(3, 8).next().toLowerCase();
            var file = directory.resolve("incomplete.json");
            Files.writeString(file, scenario(state, event, members));

            var refusal = assertThrows(ScenarioValidationException.class, () -> ScenarioLoader.load(file));

            assertAll(
                    () -> assertEquals(state, refusal.state()),
                    () -> assertTrue(refusal.getMessage().contains("events[0].data"), refusal.getMessage()),
                    () -> assertTrue(refusal.getMessage().contains(event), refusal.getMessage()),
                    () -> assertTrue(afterTheEvent(refusal.getMessage(), event).contains(missing),
                            "the member is named, apart from the event's own name: " + refusal.getMessage()));
        }

        private static String afterTheEvent(String message, String event) {
            return message.substring(message.indexOf(event) + event.length());
        }

        @Test
        @DisplayName("with the catalogue's members loads")
        void loadsTheCataloguesMembers(@TempDir Path directory) throws Exception {
            var state = "s" + Generators.letterStrings(3, 8).next().toLowerCase();
            var file = directory.resolve("known.json");
            Files.writeString(file, scenario(state, "runtime.stopping", "\"then\":\"restart\""));

            var loaded = ScenarioLoader.load(file);

            assertEquals("runtime.stopping", Objects.requireNonNull(loaded.state(state)).events().getFirst().event());
        }
    }
}
