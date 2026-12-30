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
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;


import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import de.planmarshall.api.MachineApiPaths;
import de.planmarshall.api.http.HttpRequest;
import de.planmarshall.api.http.HttpResponse;
import de.planmarshall.api.http.UnixSocketHttpClient;
import de.planmarshall.api.json.JsonTree;
import de.planmarshall.api.project.ProjectReleaseRequest;
import de.planmarshall.api.start.StartState;
import de.planmarshall.api.start.StartStateResource;
import de.planmarshall.mock.scenario.Scenario;
import de.planmarshall.mock.scenario.StateDefinition;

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
    private static final String MARKED = StandardScenarios.RUNNING_WORK + "#identity.marks-chosen";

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

    /** @return the mark of the project in the project list, or {@code null} where it carries none */
    private static Object markOfProject(Mock mock, String projectId) throws IOException {
        var response = mock.get("/api/v1/projects");
        var listed = body(response);
        // The explorer of projects-and-start answers all_projects, the running-work list projects.
        var all = JsonTree.asArray(listed.getOrDefault("all_projects", listed.get("projects")));
        assertNotNull(all, response.bodyText());
        for (var entry : all) {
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

    @Test
    @DisplayName("the create link of an epic's entry takes the chosen mark, and refuses one in use and creates nothing")
    void entryCreateTakesTheMark() throws Exception {
        try (var mock = Mock.start()) {
            var chosen = mark(epicLetters(), tone());
            var first = openEpicEntry(mock);
            var second = openEpicEntry(mock);
            var request = new LinkedHashMap<String, Object>();
            request.put("title", "Xq " + Generators.letterStrings(6, 12).next());
            request.put("mark", chosen);

            var created = mock.send("POST", "/api/v1/entries/" + first + "/links/create", request);
            var refused = mock.send("POST", "/api/v1/entries/" + second + "/links/create", request);

            assertEquals(200, created.status(), created.bodyText());
            var row = epicOfProject(mock, "pm-mcp-clients",
                    StartStateResource.fromJson(created.bodyText()).entry().planId());
            assertNotNull(row, "the started epic is not among the project's epics");
            var kept = StartStateResource.fromJson(mock.get("/api/v1/entries/" + second).bodyText());
            assertAll(
                    () -> assertEquals(chosen, row.get("mark"), "the mark came with the start"),
                    () -> assertEquals(409, refused.status(), refused.bodyText()),
                    () -> assertEquals("identity_mark_in_use", body(refused).get("error")),
                    () -> assertEquals(chosen.get("letters"), body(refused).get("pair")),
                    () -> assertNotEquals(StartState.EPIC_COMMITTED, kept.entry().state(),
                            "a start refused for its mark creates nothing"));
        }
    }

    @Test
    @DisplayName("the create link refuses a mark the runtime cannot keep and creates nothing")
    void entryCreateRefusesAnUnusableMark() throws Exception {
        try (var mock = Mock.start()) {
            var entryId = openEpicEntry(mock);
            var request = new LinkedHashMap<String, Object>();
            request.put("title", Generators.letterStrings(6, 12).next());
            // One letter is no pair, and a generated word is no hue: neither is a mark the runtime keeps.
            request.put("mark", mark(Generators.letterStrings(1, 1).next().toLowerCase(),
                    "hue-" + Generators.letterStrings(4, 8).next().toLowerCase()));

            var refused = mock.send("POST", "/api/v1/entries/" + entryId + "/links/create", request);

            var kept = StartStateResource.fromJson(mock.get("/api/v1/entries/" + entryId).bodyText());
            assertAll(
                    () -> assertEquals(400, refused.status(), refused.bodyText()),
                    () -> assertEquals("invalid_arguments", body(refused).get("error")),
                    () -> assertNotEquals(StartState.EPIC_COMMITTED, kept.entry().state()));
        }
    }

    /** @return the id of an epic's entry opened in pm-mcp-clients, which stands at its sources with one */
    private static String openEpicEntry(Mock mock) throws IOException {
        var opened = mock.send("POST", "/api/v1/projects/pm-mcp-clients/entries",
                Map.of("kind", "epic", "objective", Generators.letterStrings(8, 20).next()));
        assertEquals(201, opened.status(), opened.bodyText());
        return StartStateResource.fromJson(opened.bodyText()).entryId();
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

    @Test
    @DisplayName("an epic another device ended keeps its mark: a change is refused")
    void epicEndedByEventKeepsItsMark() throws Exception {
        try (var mock = Mock.start(StandardScenarios.RUNNING_WORK + "#control.ready")) {
            var path = "/api/v1/epics/relay-hardening";
            var chosen = mock.send("PUT", path + "/mark", mark("HD", "tone:2"));
            var ended = mock.send("POST", "/mock/broadcast", Broadcasts.sorted(Map.of("event", "scope.ended", "data",
                    Map.of("epic_id", "relay-hardening", "project_id", "pm-mcp-clients", "outcome", "completed"))));

            var refused = mock.send("PUT", path + "/mark", mark("RN", "tone:3"));

            assertAll(
                    () -> assertEquals(200, chosen.status(), chosen.bodyText()),
                    () -> assertEquals(200, ended.status(), ended.bodyText()),
                    () -> assertEquals(409, refused.status(), refused.bodyText()),
                    () -> assertEquals("act_not_available", body(refused).get("error")));
        }
    }

    @Test
    @DisplayName("a started epic takes no id of a seeded one, so the ended epic keeps its mark")
    void startedEpicTakesNoSeededId() throws Exception {
        try (var mock = Mock.start(StandardScenarios.RUNNING_WORK + "#control.ready")) {
            var path = "/api/v1/epics/relay-hardening";
            mock.send("PUT", path + "/mark", mark("HD", "tone:2"));
            mock.send("POST", path + "/cancel", Map.of("reason", Generators.letterStrings(4, 12).next()));
            var request = new LinkedHashMap<String, Object>();
            request.put("title", "Relay Hardening");
            request.put("objective", Generators.letterStrings(8, 20).next());
            request.put("mark", mark("RN", "tone:3"));

            var started = mock.send("POST", "/api/v1/projects/pm-mcp-clients/epics/start", request);

            assertAll(
                    () -> assertEquals(201, started.status(), started.bodyText()),
                    () -> assertNotEquals("relay-hardening", body(started).get("id")),
                    () -> assertEquals(mark("HD", "tone:2"), body(mock.get(path)).get("mark")));
        }
    }

    /** @return the row of the epic among the epics of the project's detail, or {@code null} */
    private static @Nullable Map<String, Object> epicOfProject(Mock mock, String projectId, Object epicId)
            throws IOException {
        var detail = body(mock.get("/api/v1/projects/" + projectId));
        var epics = JsonTree.asArray(detail.get("epics"));
        assertNotNull(epics, detail.toString());
        for (var entry : epics) {
            var epic = JsonTree.asObject(entry);
            if (epicId.equals(epic.get("epic_id"))) {
                return epic;
            }
        }
        return null;
    }

    /** @return the number of active epics the project list counts for the project */
    private static int activeEpicsOf(Mock mock, String projectId) throws IOException {
        var listed = body(mock.get("/api/v1/projects"));
        var all = JsonTree.asArray(listed.getOrDefault("all_projects", listed.get("projects")));
        assertNotNull(all, listed.toString());
        for (var entry : all) {
            var project = JsonTree.asObject(entry);
            if (projectId.equals(project.get("project_id"))) {
                var count = JsonTree.number(project, "active_epics_count");
                return count == null ? 0 : count.intValue();
            }
        }
        throw new AssertionError("project not listed: " + projectId);
    }

    private static Map<String, Object> epicRequest(String title, String letters, String colour) {
        var request = new LinkedHashMap<String, Object>();
        request.put("title", title);
        request.put("objective", Generators.letterStrings(8, 20).next());
        request.put("mark", mark(letters, colour));
        return request;
    }

    /** @return letters no project or epic of the scenarios holds, for an epic */
    private static String epicLetters() {
        return Generators.fixedValues("XQ", "QX", "ZQ", "QZ").next();
    }

    /** @return letters no project or epic of the scenarios holds, for a project */
    private static String projectLetters() {
        return Generators.fixedValues("QY", "ZV", "XW", "VY").next();
    }

    private static String tone() {
        return Generators.fixedValues("tone:1", "tone:2", "tone:3", "tone:4", "tone:5", "tone:6").next();
    }

    private static String hue() {
        return Generators.fixedValues("pine", "moss", "ochre", "ocean", "lagoon").next();
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = {"projects-and-start#projects.explorer", "running-work#control.ready", "running-work"})
    @DisplayName("an epic started in the run stands in its project's detail with its title and mark, and is counted")
    void startedEpicStandsInTheProjectsDetail(String state) throws Exception {
        try (var mock = Mock.start(state)) {
            var title = "Xq " + Generators.letterStrings(6, 12).next();
            var countedBefore = activeEpicsOf(mock, "pm-mcp-clients");
            var listedBefore = JsonTree.asArray(body(mock.get("/api/v1/projects/pm-mcp-clients")).get("epics")).size();

            var chosen = mark(epicLetters(), tone());

            var started = mock.send("POST", "/api/v1/projects/pm-mcp-clients/epics/start",
                    epicRequest(title, (String) chosen.get("letters"), (String) chosen.get("colour")));

            assertEquals(201, started.status(), started.bodyText());
            var row = epicOfProject(mock, "pm-mcp-clients", body(started).get("id"));
            assertNotNull(row, "the started epic is not among the project's epics");
            var listedAfter = JsonTree.asArray(body(mock.get("/api/v1/projects/pm-mcp-clients")).get("epics")).size();
            assertAll(
                    () -> assertEquals(title, row.get("title")),
                    () -> assertEquals(chosen, row.get("mark")),
                    () -> assertNotNull(row.get("running_since"), "the row is dated, so it sorts as the newest"),
                    () -> assertEquals(listedBefore + 1, listedAfter),
                    () -> assertEquals(countedBefore + 1, activeEpicsOf(mock, "pm-mcp-clients")),
                    () -> assertNull(epicOfProject(mock, "pm-mcp-core", body(started).get("id")),
                            "the epic belongs to one project"));
        }
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = {"Relay Hardening", "Storage Migration", "Platform Setup"})
    @DisplayName("an epic started under a title the scenario's detail may list already is counted as often as it is a new row")
    void countAndRowsAgreeForATitleOfTheScenario(String title) throws Exception {
        try (var mock = Mock.start()) {
            var countedBefore = activeEpicsOf(mock, "pm-mcp-clients");
            var listedBefore = JsonTree.asArray(body(mock.get("/api/v1/projects/pm-mcp-clients")).get("epics")).size();

            var started = mock.send("POST", "/api/v1/projects/pm-mcp-clients/epics/start",
                    epicRequest(title, epicLetters(), tone()));

            assertEquals(201, started.status(), started.bodyText());
            var listedAfter = JsonTree.asArray(body(mock.get("/api/v1/projects/pm-mcp-clients")).get("epics")).size();
            assertEquals(listedAfter - listedBefore, activeEpicsOf(mock, "pm-mcp-clients") - countedBefore);
        }
    }

    @ParameterizedTest(name = "{0}: {1}")
    @CsvSource(textBlock = """
            projects-and-start#projects.explorer, storage-migration
            running-work,                         relay-docs-epic
            running-work,                         relay-hardening
            """)
    @DisplayName("an entry created under an id the scenario names is counted as often as it becomes a row of the detail")
    void createdEpicIsCountedWhereItIsARow(String state, String named) throws Exception {
        try (var mock = Mock.start(state)) {
            // The project list of projects-and-start is the explorer, the one of running-work the
            // scenario's list: both count what the detail lists.
            var countedBefore = activeEpicsOf(mock, "pm-mcp-clients");
            var listedBefore = JsonTree.asArray(body(mock.get("/api/v1/projects/pm-mcp-clients")).get("epics")).size();
            var opened = mock.send("POST", "/api/v1/projects/pm-mcp-clients/entries",
                    Map.of("kind", "epic", "objective", Generators.letterStrings(8, 20).next()));
            assertEquals(201, opened.status(), opened.bodyText());
            var entryId = StartStateResource.fromJson(opened.bodyText()).entryId();

            var created = mock.send("POST", "/api/v1/entries/" + entryId + "/links/create",
                    Map.of("epic_slug", named, "title", Generators.letterStrings(8, 20).next()));

            assertEquals(200, created.status(), created.bodyText());
            var listedAfter = JsonTree.asArray(body(mock.get("/api/v1/projects/pm-mcp-clients")).get("epics")).size();
            assertEquals(listedAfter - listedBefore, activeEpicsOf(mock, "pm-mcp-clients") - countedBefore);
        }
    }

    @Test
    @DisplayName("an entry opens in a ready project enrolled by the enrol verb")
    void entryOpensInAProjectOfTheEnrolVerb() throws Exception {
        try (var mock = Mock.start()) {
            var checkout = "rate-" + Generators.letterStrings(4, 10).next().toLowerCase();
            var enrolled = mock.send("POST", "/api/v1/enrol", Map.of("path", "~/git/" + checkout));

            var entry = mock.send("POST", "/api/v1/projects/" + checkout + "/entries",
                    Map.of("kind", "epic", "objective", Generators.letterStrings(8, 20).next()));

            assertAll(
                    () -> assertTrue(enrolled.status() == 200 || enrolled.status() == 201, enrolled.bodyText()),
                    () -> assertEquals(201, entry.status(), entry.bodyText()));
        }
    }

    @Test
    @DisplayName("the act that completes a setup names the project it enrolled")
    void completedSetupNamesItsProject() throws Exception {
        try (var mock = Mock.start()) {
            var checkout = "done-" + Generators.letterStrings(4, 10).next().toLowerCase();
            mock.send("POST", "/api/v1/project-onboardings", Map.of("path", "~/git/" + checkout));

            var completed = mock.send("POST", "/api/v1/entries/ent-" + checkout + "/links/set",
                    Map.of("mark", mark(projectLetters(), hue())));

            assertEquals(200, completed.status(), completed.bodyText());
            assertAll(
                    () -> assertEquals("project.completed", body(completed).get("state")),
                    () -> assertEquals(checkout, body(completed).get("project_id")));
        }
    }

    @Test
    @DisplayName("an epic starts in a project added in the run, and stands in its detail with its mark")
    void epicStartsInAProjectAddedInTheRun() throws Exception {
        try (var mock = Mock.start()) {
            var checkout = "rate-" + Generators.letterStrings(4, 10).next().toLowerCase();
            var title = "Xq " + Generators.letterStrings(6, 12).next();
            mock.send("POST", "/api/v1/project-onboardings", Map.of("path", "~/git/" + checkout));
            var chosen = mark(epicLetters(), tone());
            var enrolled = mock.send("POST", "/api/v1/entries/ent-" + checkout + "/links/set",
                    Map.of("mark", mark(projectLetters(), hue())));

            var started = mock.send("POST", "/api/v1/projects/" + checkout + "/epics/start",
                    epicRequest(title, (String) chosen.get("letters"), (String) chosen.get("colour")));

            assertEquals(200, enrolled.status(), enrolled.bodyText());
            assertEquals(201, started.status(), started.bodyText());
            var row = epicOfProject(mock, checkout, body(started).get("id"));
            assertNotNull(row, "the started epic is not among the project's epics");
            var entry = mock.send("POST", "/api/v1/projects/" + checkout + "/entries",
                    Map.of("kind", "epic", "objective", Generators.letterStrings(8, 20).next()));
            var unenrolled = mock.send("POST", "/api/v1/projects/" + checkout + "/unenrol", Map.of());
            assertAll(
                    () -> assertEquals(title, row.get("title")),
                    () -> assertEquals(chosen, row.get("mark")),
                    () -> assertEquals(1, activeEpicsOf(mock, checkout)),
                    // The start dialogue opens its entry in the added project too.
                    () -> assertEquals(201, entry.status(), entry.bodyText()),
                    // The started epic is work that runs: the project is not unenrolled under it.
                    () -> assertEquals(409, unenrolled.status(), unenrolled.bodyText()),
                    () -> assertEquals("scope_active", body(unenrolled).get("error")));
        }
    }

    @Test
    @DisplayName("a start is refused as before in a project that is not ready and in one that is not enrolled")
    void startStaysRefusedWhereItWas() throws Exception {
        try (var mock = Mock.start()) {
            var unknown = "none-" + Generators.letterStrings(4, 10).next().toLowerCase();
            var request = epicRequest("Xq " + Generators.letterStrings(6, 12).next(), epicLetters(), tone());

            var notReady = mock.send("POST", "/api/v1/projects/plan-marshall/epics/start", request);
            var notEnrolled = mock.send("POST", "/api/v1/projects/" + unknown + "/epics/start", request);

            assertAll(
                    () -> assertEquals(409, notReady.status(), notReady.bodyText()),
                    () -> assertEquals("act_not_available", body(notReady).get("error")),
                    () -> assertEquals("project_not_ready", body(notReady).get("reason")),
                    () -> assertEquals(404, notEnrolled.status(), notEnrolled.bodyText()),
                    () -> assertEquals("project_not_enrolled", body(notEnrolled).get("error")));
        }
    }

    @Test
    @DisplayName("adding a checkout named like an enrolled project is refused and changes no mark")
    void checkoutNamedLikeAnEnrolledProjectChangesNoMark() throws Exception {
        try (var mock = Mock.start()) {
            var held = mark(projectLetters(), hue());
            mock.send("PUT", "/api/v1/projects/pm-mcp-core/mark", held);
            var folder = "~/" + Generators.letterStrings(4, 10).next().toLowerCase() + "/pm-mcp-core";
            mock.send("POST", "/api/v1/project-onboardings", Map.of("path", folder));
            var act = "/api/v1/entries/ent-pm-mcp-core/links/set";

            var withMark = mock.send("POST", act, Map.of("mark", mark(epicLetters(), hue())));
            var withoutMark = mock.send("POST", act, Map.of());

            assertAll(
                    () -> assertEquals(409, withMark.status(), withMark.bodyText()),
                    () -> assertEquals("enrolment_root_conflict", body(withMark).get("error")),
                    () -> assertEquals("pm-mcp-core", body(withMark).get("project_id")),
                    () -> assertEquals(409, withoutMark.status(), withoutMark.bodyText()),
                    () -> assertEquals(held, markOfProject(mock, "pm-mcp-core")),
                    // The run stays where it was: the step can be left or sent for another checkout.
                    () -> assertEquals(200, mock.get("/api/v1/entries/ent-pm-mcp-core").status()));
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
    @DisplayName("an epic of the epic list takes a mark, shows it there and holds its letters")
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
    @DisplayName("the marked state of running work shows the chosen marks")
    void markedStateShowsTheMarks() throws Exception {
        try (var mock = Mock.start(MARKED)) {
            var anchored = mark("CR", "ocean");
            anchored.put("glyph", "anchor");

            var needs = mock.get(MachineApiPaths.NEEDS_OPERATOR);

            assertAll(
                    () -> assertEquals(mark("CL", "indigo"), markOfProject(mock, "pm-mcp-clients")),
                    () -> assertEquals(anchored, markOfProject(mock, "pm-mcp-core")),
                    () -> assertEquals(mark("RH", "tone:1"), listedEpic(mock, "relay-hardening").get("mark")),
                    () -> assertEquals(Set.of(mark("CL", "indigo")), marksOfPlaces(needs, "pm-mcp-clients"),
                            needs.bodyText()));
        }
    }

    @Test
    @DisplayName("a decision found by name names its project, with the project's mark")
    void foundDecisionNamesItsProjectWithTheMark() throws Exception {
        try (var mock = Mock.start(MARKED)) {
            var found = mock.get("/api/v1/find?q=WR-2");

            var decision = JsonTree.asArray(body(found).get("matches")).stream()
                    .map(JsonTree::asObject)
                    .filter(match -> "decision".equals(match.get("kind")) && "WR-2".equals(match.get("id")))
                    .findFirst()
                    .orElseThrow(() -> new AssertionError(found.bodyText()));
            var project = JsonTree.asObject(decision.get("project"));
            assertNotNull(project, decision.toString());
            assertAll(decision.toString(),
                    () -> assertEquals("pm-mcp-clients", project.get("id")),
                    () -> assertEquals(mark("CL", "indigo"), project.get("mark")),
                    () -> assertEquals("fix-relay", JsonTree.asObject(decision.get("plan")).get("id")));
        }
    }

    @Test
    @DisplayName("the marked state refuses a pair in use, on the act and on its scripted link")
    void markedStateRefusesATakenPair() throws Exception {
        try (var mock = Mock.start(MARKED)) {
            var scripted = mock.runtime().currentScenario().state("identity.marks-chosen").links()
                    .get("take_project_pair");

            var refused = mock.send(scripted.method(), scripted.href(), mark("CL", "brick"));

            var message = (String) body(refused).get("message");
            assertAll(
                    () -> assertEquals(409, scripted.status()),
                    () -> assertEquals("identity_mark_in_use", scripted.error()),
                    () -> assertEquals(409, refused.status(), refused.bodyText()),
                    () -> assertEquals("identity_mark_in_use", body(refused).get("error")),
                    () -> assertTrue(message.matches(
                                    "pm-mcp-clients uses CL\\. Free pairs: [A-Z0-9]{2}, [A-Z0-9]{2}, [A-Z0-9]{2}\\."),
                            message));
        }
    }

    @Test
    @DisplayName("the settings change the marked state scripts stays open after that state is left")
    void scriptedSettingsChangeStaysOpen() throws Exception {
        try (var mock = Mock.start(MARKED)) {
            mock.runtime().goToState("work.twenty-running");

            var changed = mock.send("PUT", "/api/v1/projects/plan-marshall/mark", mark("PM", "slate"));

            assertEquals(200, changed.status(), changed.bodyText());
        }
    }

    @Test
    @DisplayName("a reset and a jump drop a chosen mark and seed the marks of the state they enter")
    void chosenMarkDoesNotOutliveItsState() throws Exception {
        try (var mock = Mock.start(MARKED)) {
            var projectId = "pm-mcp-clients";

            var changed = mock.send("PUT", "/api/v1/projects/" + projectId + "/mark", mark("HD", "pine"));
            mock.runtime().reset();
            var afterReset = markOfProject(mock, projectId);
            mock.runtime().goToState("work.twenty-running");
            var inAnUnmarkedState = markOfProject(mock, projectId);
            mock.runtime().goToState("identity.marks-chosen");
            var backInTheMarkedState = markOfProject(mock, projectId);

            assertAll(
                    () -> assertEquals(200, changed.status(), changed.bodyText()),
                    () -> assertEquals(mark("CL", "indigo"), afterReset),
                    () -> assertNull(inAnUnmarkedState),
                    () -> assertEquals(mark("CL", "indigo"), backInTheMarkedState));
        }
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource(textBlock = """
            a project's lower case letters, projects, cr, indigo
            a colour no epic takes,         epics,    RH, orange
            """)
    @DisplayName("a state declaring a mark the mock cannot keep is refused")
    void unusableDeclaredMarkIsRefused(String description, String holders, String letters, String colour) {
        var id = Generators.letterStrings(4, 10).next();
        var facts = Map.of("runtime", Map.of("identity_marks", Map.of(holders, Map.of(id, mark(letters, colour)))));
        var state = new StateDefinition(Map.of("facts", facts), Map.of(), List.of(), null);
        var scenario = new Scenario(1, "marks-" + id, null, "declared", null, Map.of(), Map.of("declared", state));
        var config = MockRuntimeConfig.builder().initialScenario(scenario).build();

        assertThrows(IllegalStateException.class, () -> startAndClose(config), description);
    }

    private static void startAndClose(MockRuntimeConfig config) throws IOException {
        MockRuntime.start(config).close();
    }

    @Test
    @DisplayName("an unenrolled project gives its mark up: enrolled again it does not come back with it")
    void unenrolledProjectGivesItsMarkUp() throws Exception {
        try (var mock = Mock.start()) {
            var checkout = "rate-" + Generators.letterStrings(4, 10).next().toLowerCase();
            var onboarding = Map.<String, Object>of("path", "~/git/" + checkout);
            var act = "/api/v1/entries/ent-" + checkout + "/links/set";
            mock.send("POST", "/api/v1/project-onboardings", onboarding);
            var first = mock.send("POST", act, Map.of("mark", mark("RT", "pine")));

            var unenrolled = mock.send("POST", "/api/v1/projects/" + checkout + "/unenrol", Map.of());
            var taken = mock.send("PUT", "/api/v1/projects/pm-mcp-core/mark", mark("RT", "ocean"));
            mock.send("POST", "/api/v1/project-onboardings", onboarding);
            var again = mock.send("POST", act, Map.of());

            var returned = JsonTree.asObject(markOfProject(mock, checkout));
            assertAll(
                    () -> assertEquals(200, first.status(), first.bodyText()),
                    () -> assertEquals(200, unenrolled.status(), unenrolled.bodyText()),
                    () -> assertEquals(200, taken.status(), taken.bodyText()),
                    () -> assertEquals(200, again.status(), again.bodyText()),
                    () -> assertNotEquals("RT", returned == null ? null : returned.get("letters")));
        }
    }

    @Test
    @DisplayName("the proposal for an epic that holds a mark leaves its own pair and tone out of the taken ones")
    void proposalForAnEpicThatHoldsAMark() throws Exception {
        try (var mock = Mock.start()) {
            // The title whose letters the rule proposes as RH, and the mark the epic is started with.
            var title = Generators.fixedValues("Relay Hardening").next();
            var held = mark(Generators.fixedValues("RH").next(), Generators.fixedValues("tone:1").next());
            var request = new LinkedHashMap<String, Object>();
            request.put("title", title);
            request.put("objective", Generators.letterStrings(8, 20).next());
            request.put("mark", held);
            var started = mock.send("POST", "/api/v1/projects/pm-mcp-clients/epics/start", request);
            var query = "/api/v1/identity-mark/proposal?project_id=pm-mcp-clients&title="
                    + title.replace(" ", "%20");

            var own = mock.get(query + "&epic_id=" + body(started).get("id"));
            var another = mock.get(query);

            assertAll(
                    () -> assertEquals(201, started.status(), started.bodyText()),
                    () -> assertEquals(200, own.status(), own.bodyText()),
                    () -> assertEquals(mark("RH", "tone:1"), body(own)),
                    // Without the epic's id the read is for one not started yet: RH and the tone are held.
                    () -> assertEquals(200, another.status(), another.bodyText()),
                    () -> assertNotEquals("RH", body(another).get("letters"), another.bodyText()),
                    () -> assertEquals("tone:2", body(another).get("colour"), another.bodyText()));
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
