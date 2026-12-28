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
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;
import org.junit.jupiter.api.io.TempDir;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import de.planmarshall.api.http.HttpExchange;
import de.planmarshall.api.http.HttpRequest;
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
    @DisplayName("a completed step of the onboarding is progress.changed with the steps done of all seven")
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
                        () -> assertEquals(7, JsonTree.integer(data, "of")),
                        () -> assertEquals(Set.of("done", "of"), payloadMembers(data)),
                        () -> assertEquals("machine", JsonTree.string(JsonTree.object(data, "scope"), "kind")));
            }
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
        void refusesAnUnknownMember(@TempDir Path directory) throws IOException {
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
        @DisplayName("with the catalogue's members loads")
        void loadsTheCataloguesMembers(@TempDir Path directory) throws IOException {
            var state = "s" + Generators.letterStrings(3, 8).next().toLowerCase();
            var file = directory.resolve("known.json");
            Files.writeString(file, scenario(state, "runtime.stopping", "\"then\":\"restart\""));

            var loaded = ScenarioLoader.load(file);

            assertEquals("runtime.stopping", Objects.requireNonNull(loaded.state(state)).events().getFirst().event());
        }
    }
}
