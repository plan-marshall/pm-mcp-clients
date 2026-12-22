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
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.io.IOException;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import de.planmarshall.api.MachineApiPaths;
import de.planmarshall.api.http.HttpRequest;
import de.planmarshall.api.http.HttpResponse;
import de.planmarshall.api.http.UnixSocketHttpClient;
import de.planmarshall.api.json.JsonTree;
import de.planmarshall.api.project.ProjectReleaseRequest;

/**
 * The mock proposes the identity mark, refuses a pair in use with free alternatives and accepts the
 * values where the operator chooses them: on {@code project.identity}, on the epic's start and as a
 * change in the settings.
 */
@DisplayName("Identity marks in the mock")
@EnabledOnOs({OS.MAC, OS.LINUX})
@EnableGeneratorController
class IdentityMarkScenarioTest {

    private static final String STATE = StandardScenarios.PROJECTS_AND_START + "#projects.explorer";

    /** One started mock and an operator client of it. */
    private record Mock(MockRuntime runtime, UnixSocketHttpClient client) implements AutoCloseable {

        static Mock start() throws IOException {
            return start(STATE);
        }

        static Mock start(String state) throws IOException {
            var runtime = MockRuntime.start(state);
            return new Mock(runtime, new UnixSocketHttpClient(runtime.socketPath()));
        }

        HttpResponse get(String path) throws IOException {
            return client.send(HttpRequest.get(path).withHeader("Authorization", "Bearer " + runtime.token()));
        }

        HttpResponse send(String method, String path, Map<String, Object> body) throws IOException {
            return client.send(HttpRequest.json(method, path, JsonTree.write(body))
                    .withHeader("Authorization", "Bearer " + runtime.token()));
        }

        @Override
        public void close() {
            runtime.close();
        }
    }

    private static Map<String, Object> mark(String letters, String colour) {
        var mark = new LinkedHashMap<String, Object>();
        mark.put("letters", letters);
        mark.put("colour", colour);
        return mark;
    }

    private static Map<String, Object> body(HttpResponse response) throws IOException {
        return JsonTree.asObject(JsonTree.parse(response.bodyText()));
    }

    /** @return the mark of the project in the explorer, or {@code null} where it carries none */
    private static Object markOfProject(Mock mock, String projectId) throws IOException {
        for (var entry : JsonTree.asArray(body(mock.get("/api/v1/projects")).get("all_projects"))) {
            var project = JsonTree.asObject(entry);
            if (projectId.equals(project.get("project_id"))) {
                return project.get("mark");
            }
        }
        throw new AssertionError("project not listed: " + projectId);
    }

    @Test
    @DisplayName("a taken pair is refused with the holder and three free alternatives")
    void takenPairIsRefused() throws Exception {
        try (var mock = Mock.start()) {
            var colour = Generators.fixedValues("indigo", "brick", "slate").next();

            var chosen = mock.send("PUT", "/api/v1/projects/pm-mcp-core/mark", mark("CR", colour));
            var refused = mock.send("PUT", "/api/v1/projects/pm-mcp-clients/mark", mark("CR", colour));

            assertAll(
                    () -> assertEquals(200, chosen.status(), chosen.bodyText()),
                    () -> assertEquals(409, refused.status(), refused.bodyText()),
                    () -> assertEquals("identity_mark_in_use", body(refused).get("error")),
                    () -> assertEquals("pm-mcp-core uses CR. Free pairs: CL, CN, CT.", body(refused).get("message")),
                    () -> assertEquals(mark("CR", colour), markOfProject(mock, "pm-mcp-core")),
                    () -> assertNull(markOfProject(mock, "pm-mcp-clients")));
        }
    }

    @Test
    @DisplayName("the pair of an archived project is accepted")
    void archivedPairIsAccepted() throws Exception {
        try (var mock = Mock.start()) {
            mock.send("PUT", "/api/v1/projects/pm-mcp-core/mark", mark("CR", "indigo"));
            var release = new ProjectReleaseRequest("pm-mcp-core", true, false, Generators.letterStrings(4, 12).next());
            var released = mock.send("POST", "/api/v1/projects/pm-mcp-core/release", release.toMap());

            var accepted = mock.send("PUT", "/api/v1/projects/pm-mcp-clients/mark", mark("CR", "ocean"));

            assertAll(
                    () -> assertEquals(200, released.status(), released.bodyText()),
                    () -> assertEquals(200, accepted.status(), accepted.bodyText()),
                    () -> assertEquals(mark("CR", "ocean"), markOfProject(mock, "pm-mcp-clients")));
        }
    }

    @Test
    @DisplayName("the proposal takes the letters by rule and the least used colour")
    void proposal() throws Exception {
        try (var mock = Mock.start()) {
            mock.send("PUT", "/api/v1/projects/pm-mcp-core/mark", mark("CR", "indigo"));

            var proposed = mock.get("/api/v1/identity-mark/proposal?project_id=pm-mcp-clients");

            assertAll(
                    () -> assertEquals(200, proposed.status(), proposed.bodyText()),
                    () -> assertEquals(mark("CL", "ocean"), body(proposed)));
        }
    }

    @Test
    @DisplayName("project.identity takes the chosen mark and refuses one in use")
    void projectIdentityStep() throws Exception {
        try (var mock = Mock.start()) {
            mock.send("PUT", "/api/v1/projects/pm-mcp-core/mark", mark("CR", "indigo"));
            var checkout = "rate-" + Generators.letterStrings(4, 10).next().toLowerCase();
            mock.send("POST", "/api/v1/project-onboardings", Map.of("path", "~/git/" + checkout));
            var act = "/api/v1/entries/ent-" + checkout + "/links/set";

            var refused = mock.send("POST", act, Map.of("mark", mark("CR", "pine")));
            var accepted = mock.send("POST", act, Map.of("mark", mark("RT", "pine")));

            assertAll(
                    () -> assertEquals(409, refused.status(), refused.bodyText()),
                    () -> assertEquals("identity_mark_in_use", body(refused).get("error")),
                    () -> assertEquals(200, accepted.status(), accepted.bodyText()),
                    () -> assertEquals(mark("RT", "pine"), markOfProject(mock, checkout)));
        }
    }

    @Test
    @DisplayName("the epic start takes the chosen mark and refuses one in use in the project")
    void epicStart() throws Exception {
        try (var mock = Mock.start()) {
            var start = "/api/v1/projects/pm-mcp-clients/epics/start";
            var request = new LinkedHashMap<String, Object>();
            request.put("title", "Relay Hardening");
            request.put("objective", Generators.letterStrings(8, 20).next());
            request.put("mark", mark("RH", "tone:1"));

            var first = mock.send("POST", start, request);
            var second = mock.send("POST", start, request);

            assertAll(
                    () -> assertEquals(201, first.status(), first.bodyText()),
                    () -> assertEquals(mark("RH", "tone:1"), body(first).get("mark")),
                    () -> assertEquals(409, second.status(), second.bodyText()),
                    () -> assertEquals("Relay Hardening uses RH. Free pairs: RR, RD, RN.",
                            body(second).get("message")));
        }
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource(textBlock = """
            a single letter,             C,  indigo, ''
            lower case letters,          cr, indigo, ''
            a colour outside the hues,   CR, orange, ''
            a tone for a project,        CR, tone:1, ''
            a glyph outside the set,     CR, indigo, gear
            """)
    @DisplayName("a mark the runtime cannot keep is refused as invalid arguments")
    void unusableMarkIsRefused(String description, String letters, String colour, String glyph) throws Exception {
        try (var mock = Mock.start()) {
            var mark = mark(letters, colour);
            if (!glyph.isEmpty()) {
                mark.put("glyph", glyph);
            }

            var refused = mock.send("PUT", "/api/v1/projects/pm-mcp-core/mark", mark);

            assertAll(
                    () -> assertEquals(400, refused.status(), refused.bodyText()),
                    () -> assertEquals("invalid_arguments", body(refused).get("error")),
                    () -> assertNull(markOfProject(mock, "pm-mcp-core")));
        }
    }

    @Test
    @DisplayName("a chosen mark is on the needs list, a read the fixtures serve")
    void chosenMarkOnTheNeedsList() throws Exception {
        try (var mock = Mock.start(StandardScenarios.RUNNING_WORK)) {
            var projectId = "pm-mcp-clients";

            var chosen = mock.send("PUT", "/api/v1/projects/" + projectId + "/mark", mark("HD", "pine"));
            var needs = mock.get(MachineApiPaths.NEEDS_OPERATOR);

            assertAll(
                    () -> assertEquals(200, chosen.status(), chosen.bodyText()),
                    () -> assertEquals(200, needs.status(), needs.bodyText()),
                    () -> assertEquals(Set.of(mark("HD", "pine")), marksOfPlaces(needs, projectId), needs.bodyText()));
        }
    }

    /** @return the marks on every place of the answer that names the project */
    private static Set<Object> marksOfPlaces(HttpResponse needs, String projectId) throws IOException {
        var marks = new HashSet<>();
        for (var entry : JsonTree.asArray(body(needs).get("items"))) {
            var project = JsonTree.asObject(JsonTree.asObject(entry).get("project"));
            if (project != null && projectId.equals(project.get("id"))) {
                marks.add(project.get("mark"));
            }
        }
        return marks;
    }

    @Test
    @DisplayName("an ended epic keeps its mark: a change is refused")
    void endedEpicKeepsItsMark() throws Exception {
        try (var mock = Mock.start(StandardScenarios.RUNNING_WORK + "#control.ready")) {
            var path = "/api/v1/epics/relay-hardening";
            var chosen = mock.send("PUT", path + "/mark", mark("HD", "tone:2"));
            var cancelled = mock.send("POST", path + "/cancel",
                    Map.of("reason", Generators.letterStrings(4, 12).next()));

            var refused = mock.send("PUT", path + "/mark", mark("RN", "tone:3"));

            assertAll(
                    () -> assertEquals(200, chosen.status(), chosen.bodyText()),
                    () -> assertEquals(200, cancelled.status(), cancelled.bodyText()),
                    () -> assertEquals(409, refused.status(), refused.bodyText()),
                    () -> assertEquals("act_not_available", body(refused).get("error")),
                    () -> assertEquals(mark("HD", "tone:2"), body(mock.get(path)).get("mark")));
        }
    }

    /** @return the row of the epic in the epic list */
    private static Map<String, Object> listedEpic(Mock mock, String epicId) throws IOException {
        for (var entry : JsonTree.asArray(body(mock.get("/api/v1/epics")).get("epics"))) {
            var epic = JsonTree.asObject(entry);
            if (epicId.equals(epic.get("id"))) {
                return epic;
            }
        }
        throw new AssertionError("epic not listed: " + epicId);
    }

    @Test
    @DisplayName("an epic only the list names takes a mark, shows it there and holds its letters")
    void listedEpicTakesItsMark() throws Exception {
        try (var mock = Mock.start(StandardScenarios.RUNNING_WORK)) {
            var proposal = "/api/v1/identity-mark/proposal?project_id=plan-marshall&title=Platform%20Setup";
            var free = (String) body(mock.get(proposal)).get("letters");

            var chosen = mock.send("PUT", "/api/v1/epics/platform-setup/mark", mark(free, "tone:2"));
            var next = body(mock.get(proposal)).get("letters");

            assertAll(
                    () -> assertEquals(200, chosen.status(), chosen.bodyText()),
                    () -> assertEquals(mark(free, "tone:2"), listedEpic(mock, "platform-setup").get("mark")),
                    () -> assertNotEquals(free, next));
        }
    }

    @Test
    @DisplayName("an epic's mark is changed in its settings")
    void epicSettingsChange() throws Exception {
        try (var mock = Mock.start()) {
            var request = new LinkedHashMap<String, Object>();
            request.put("title", "Relay Hardening");
            request.put("objective", Generators.letterStrings(8, 20).next());
            var started = mock.send("POST", "/api/v1/projects/pm-mcp-clients/epics/start", request);
            var epicId = body(started).get("id");

            var changed = mock.send("PUT", "/api/v1/epics/" + epicId + "/mark", mark("HD", "tone:2"));

            assertAll(
                    () -> assertNotNull(epicId, started.bodyText()),
                    () -> assertEquals(200, changed.status(), changed.bodyText()),
                    () -> assertEquals(mark("HD", "tone:2"), body(changed).get("mark")));
        }
    }
}
